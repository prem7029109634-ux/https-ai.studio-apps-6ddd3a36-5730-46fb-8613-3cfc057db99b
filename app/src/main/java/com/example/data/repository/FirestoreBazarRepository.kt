package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.catalog.LocalCatalog
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.remote.FirestoreCartItem
import com.example.data.remote.FirestoreNotification
import com.example.data.remote.FirestoreOrder
import com.example.data.remote.FirestoreProductDoc
import com.example.data.remote.toFirestoreCreateMap
import com.example.data.remote.toFirestoreUpdateMap
import com.example.util.OperationType
import com.example.util.formatTaka
import com.example.util.handleFirestoreError
import com.example.util.toBengaliString
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreBazarRepository(
    private val db: FirebaseFirestore,
    private val currentUserId: String
) {
    private val auth = Firebase.auth
    private val idRegex = Regex("^[a-zA-Z0-9_\\-]+$")

    companion object {
        const val ADMIN_EMAIL = "prem7029109634@gmail.com"

        fun create(context: Context, userId: String): FirestoreBazarRepository {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            return FirestoreBazarRepository(db, userId)
        }
    }

    val isVerifiedAdminEmail: Boolean
        get() {
            val user = auth.currentUser ?: return false
            return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
        }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != currentUserId) {
            throw IllegalStateException("Google সাইন ইন করা নেই।")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String, fallbackPrefix: String = "item"): String {
        val trimmed = raw.trim()
        return if (trimmed.isNotEmpty() && trimmed.length <= 128 && idRegex.matches(trimmed)) {
            trimmed
        } else {
            "${fallbackPrefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
    }

    private fun logStreamError(error: Throwable, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // === Real-time Observers ===

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreProductDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    logStreamError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeCartItems(): Flow<List<FirestoreCartItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCartItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeOrders(isAdminView: Boolean): Flow<List<FirestoreOrder>> = flow {
        val uid = requireUserId()
        val path = "orders"
        val query = if (isAdminView && isVerifiedAdminEmail) {
            db.collection(path).orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            // Single-field filter aligns with `allow list: if existing().userId == request.auth.uid`
            // without requiring a composite index; sort descending in memory.
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    logStreamError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeNotifications(): Flow<List<FirestoreNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, path, uid)
                    throw error
                }
        )
    }

    // === Initial Seeding ===

    suspend fun checkIsAdminRecord(): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.success(false)
        if (isVerifiedAdminEmail) return Result.success(true)
        val path = "admins/$uid"
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            Result.success(doc.exists() && doc.getBoolean("active") == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.success(false)
        }
    }

    suspend fun ensureInitialData(isAdminUser: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            // Seed welcome notifications for new users (owner-scoped).
            val notifCol = db.collection("users").document(uid).collection("notifications")
            val existingNotifs = notifCol.limit(1).get().await()
            if (existingNotifs.isEmpty) {
                val batch = db.batch()
                val welcomeItems = listOf(
                    mapOf(
                        "titleBn" to "সকালের তাজা ইলিশ এসেছে!",
                        "messageBn" to "ভাগীরথী ও ফারাক্কার রুপালি ইলিশ এখন মুর্শিদাবাদ বাজারে পাওয়া যাচ্ছে। স্টক সীমিত!",
                        "type" to "FRESH",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    mapOf(
                        "titleBn" to "₹৫০ ছাড়ের বিশেষ কুপন: TAJA50",
                        "messageBn" to "₹৫০০ বা তার বেশি বাজার করলে TAJA50 কুপন ব্যবহার করে পান তাৎক্ষণিক ₹৫০ ছাড়।",
                        "type" to "OFFER",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    mapOf(
                        "titleBn" to "টাটকা শাকসবজি ও খাঁটি সরিষার তেল",
                        "messageBn" to "আজ ভোরের তোলা পালং শাক, দেশি টমেটো, কচি পটল ও কাঁচি ঘানি সরিষার তেল এখন ৩০ মিনিটে ডেলিভারি।",
                        "type" to "FRESH",
                        "read" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                welcomeItems.forEach { payload ->
                    batch.set(notifCol.document(), payload)
                }
                batch.commit().await()
            }

            // Seed shared product catalog only when signed in as verified admin.
            if (isAdminUser) {
                val productCol = db.collection("products")
                val existingProducts = productCol.limit(1).get().await()
                if (existingProducts.isEmpty) {
                    val batch = db.batch()
                    LocalCatalog.products.forEach { product ->
                        val docId = sanitizeDocId(product.id, "prod")
                        batch.set(productCol.document(docId), product.toFirestoreCreateMap())
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "initial_seed")
            Result.failure(e)
        }
    }

    // === Admin Product CRUD ===

    suspend fun upsertProduct(product: Product, isNew: Boolean): Result<Unit> {
        val docId = sanitizeDocId(product.id, "prod")
        val path = "products/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("products").document(docId)
            if (isNew) {
                docRef.set(product.toFirestoreCreateMap()).await()
            } else {
                val existing = docRef.get().await()
                if (existing.exists()) {
                    docRef.update(product.toFirestoreUpdateMap()).await()
                } else {
                    docRef.set(product.toFirestoreCreateMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProductStock(productId: String, inStock: Boolean): Result<Unit> {
        val docId = sanitizeDocId(productId, "prod")
        val path = "products/$docId"
        return try {
            val uid = requireUserId()
            db.collection("products").document(docId)
                .update(
                    mapOf(
                        "inStock" to inStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (!inStock) {
                try {
                    db.collection("users").document(uid).collection("cart")
                        .document(docId).delete().await()
                } catch (_: Exception) {
                    // Best-effort removal from admin's own cart
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docId = sanitizeDocId(productId, "prod")
        val path = "products/$docId"
        return try {
            val uid = requireUserId()
            db.collection("products").document(docId).delete().await()
            try {
                db.collection("users").document(uid).collection("cart")
                    .document(docId).delete().await()
            } catch (_: Exception) {
                // Best-effort cleanup
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Cart Operations ===

    suspend fun addToCart(
        product: Product,
        optionBn: String = product.cutOptionsBn.firstOrNull().orEmpty()
    ): Result<Unit> {
        if (!product.inStock) return Result.success(Unit)
        val prodId = sanitizeDocId(product.id, "prod")
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val path = "users/$uid/cart/$prodId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("cart").document(prodId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentQty = (existing.data?.get("quantity") as? Number)?.toLong() ?: 1L
                val nextQty = (currentQty + 1L).coerceIn(1L, 20L)
                val existingOpt = existing.getString("selectedOptionBn").orEmpty()
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "selectedOptionBn" to optionBn.ifBlank { existingOpt }.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to prodId,
                        "quantity" to 1L,
                        "selectedOptionBn" to optionBn.trim().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateQuantity(productId: String, newQuantity: Int): Result<Unit> {
        val prodId = sanitizeDocId(productId, "prod")
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val path = "users/$uid/cart/$prodId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("cart").document(prodId)
            if (newQuantity <= 0) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1, 20).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(productId: String): Result<Unit> {
        val prodId = sanitizeDocId(productId, "prod")
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val path = "users/$uid/cart/$prodId"
        return try {
            requireUserId()
            db.collection("users").document(uid).collection("cart").document(prodId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val path = "users/$uid/cart"
        return try {
            requireUserId()
            val snapshot = db.collection("users").document(uid).collection("cart").get().await()
            if (!snapshot.isEmpty) {
                val batch = db.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Orders ===

    suspend fun placeOrder(
        cartItems: List<FirestoreCartItem>,
        productsById: Map<String, Product>,
        customerNameBn: String,
        customerPhone: String,
        subtotal: Int,
        deliveryFee: Int,
        discount: Int,
        totalAmount: Int,
        areaNameBn: String,
        addressNote: String,
        deliverySlotBn: String,
        paymentMethodBn: String
    ): Result<FirestoreOrder> {
        val path = "orders"
        return try {
            val uid = requireUserId()
            val summaryParts = cartItems.mapNotNull { item ->
                val p = productsById[item.productId] ?: return@mapNotNull null
                "${p.nameBn} (${item.quantityInt.toBengaliString()}টি)"
            }
            val serializedIds = cartItems.joinToString(",") { "${it.productId}:${it.quantityInt}" }
            val orderNum = (1000..9999).random()
            val orderCode = "MB-${orderNum.toBengaliString()}"
            val totalItemCount = cartItems.sumOf { it.quantityInt }.coerceIn(1, 200)
            val safeName = customerNameBn.ifBlank { auth.currentUser?.displayName ?: "সম্মানিত গ্রাহক" }.take(120)
            val safePhone = customerPhone.ifBlank { "উল্লেখ নেই" }.take(30)
            val safeSummary = summaryParts.joinToString(" • ").ifBlank { "মুর্শিদাবাদ বাজার অর্ডার" }.take(2000)
            val safeSerialized = serializedIds.ifBlank { "empty:1" }.take(1000)
            val safeArea = areaNameBn.ifBlank { "বহরমপুর" }.take(100)
            val safeAddress = addressNote.take(300)
            val safeSlot = deliverySlotBn.ifBlank { "দ্রুত ডেলিভারি" }.take(120)
            val safePayment = paymentMethodBn.ifBlank { "ক্যাশ অন ডেলিভারি" }.take(100)

            val orderRef = db.collection("orders").document()
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            val cartSnap = db.collection("users").document(uid).collection("cart").get().await()

            val batch = db.batch()
            batch.set(
                orderRef,
                mapOf(
                    "userId" to uid,
                    "orderCodeBn" to orderCode,
                    "customerNameBn" to safeName,
                    "customerPhone" to safePhone,
                    "itemsSummaryBn" to safeSummary,
                    "itemIdsSerialized" to safeSerialized,
                    "totalItemCount" to totalItemCount,
                    "subtotal" to subtotal.coerceIn(0, 1_000_000),
                    "deliveryFee" to deliveryFee.coerceIn(0, 5_000),
                    "discount" to discount.coerceIn(0, 100_000),
                    "totalAmount" to totalAmount.coerceIn(0, 1_000_000),
                    "areaNameBn" to safeArea,
                    "addressNote" to safeAddress,
                    "deliverySlotBn" to safeSlot,
                    "paymentMethodBn" to safePayment,
                    "statusKey" to OrderStatus.NEW.key,
                    "statusBn" to OrderStatus.NEW.labelBn,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            cartSnap.documents.forEach { batch.delete(it.reference) }
            batch.set(
                notifRef,
                mapOf(
                    "titleBn" to "নতুন অর্ডার গৃহীত হয়েছে ($orderCode)".take(160),
                    "messageBn" to "$safeArea এলাকায় আপনার ${formatTaka(totalAmount)}-র বাজারের অর্ডারটি গ্রহণ করা হয়েছে। ডেলিভারি সময়: $safeSlot।".take(600),
                    "type" to "ORDER",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                FirestoreOrder(
                    id = orderRef.id,
                    userId = uid,
                    orderCodeBn = orderCode,
                    customerNameBn = safeName,
                    customerPhone = safePhone,
                    itemsSummaryBn = safeSummary,
                    itemIdsSerialized = safeSerialized,
                    totalItemCount = totalItemCount.toLong(),
                    subtotal = subtotal.toLong(),
                    deliveryFee = deliveryFee.toLong(),
                    discount = discount.toLong(),
                    totalAmount = totalAmount.toLong(),
                    areaNameBn = safeArea,
                    addressNote = safeAddress,
                    deliverySlotBn = safeSlot,
                    paymentMethodBn = safePayment,
                    statusKey = OrderStatus.NEW.key,
                    statusBn = OrderStatus.NEW.labelBn
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(order: FirestoreOrder, newStatus: OrderStatus): Result<Unit> {
        val docId = sanitizeDocId(order.id, "ord")
        val path = "orders/$docId"
        return try {
            requireUserId()
            db.collection("orders").document(docId)
                .update(
                    mapOf(
                        "statusKey" to newStatus.key,
                        "statusBn" to newStatus.labelBn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (order.userId.isNotBlank() && idRegex.matches(order.userId)) {
                try {
                    db.collection("users").document(order.userId)
                        .collection("notifications").document()
                        .set(
                            mapOf(
                                "titleBn" to "অর্ডার আপডেট • ${order.orderCodeBn}".take(160),
                                "messageBn" to "আপনার অর্ডারের বর্তমান অবস্থা: ${newStatus.labelBn}।".take(600),
                                "type" to "ORDER",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                } catch (_: Exception) {
                    // Best-effort notification delivery to customer
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reorder(itemIdsSerialized: String, productsById: Map<String, Product>): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val path = "users/$uid/cart"
        return try {
            requireUserId()
            var addedCount = 0
            val pairs = itemIdsSerialized.split(",")
            val cartCol = db.collection("users").document(uid).collection("cart")
            for (pair in pairs) {
                val parts = pair.split(":")
                if (parts.size == 2) {
                    val id = sanitizeDocId(parts[0], "prod")
                    val qty = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 20)
                    val product = productsById[parts[0]] ?: continue
                    if (!product.inStock) continue
                    val docRef = cartCol.document(id)
                    val existing = docRef.get().await()
                    if (existing.exists()) {
                        docRef.update(
                            mapOf(
                                "quantity" to qty.toLong(),
                                "selectedOptionBn" to product.cutOptionsBn.firstOrNull().orEmpty().take(120),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        docRef.set(
                            mapOf(
                                "productId" to id,
                                "quantity" to qty.toLong(),
                                "selectedOptionBn" to product.cutOptionsBn.firstOrNull().orEmpty().take(120),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    addedCount++
                }
            }
            Result.success(addedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // === Notifications ===

    suspend fun markNotificationRead(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val docId = sanitizeDocId(id, "notif")
        val path = "users/$uid/notifications/$docId"
        return try {
            requireUserId()
            db.collection("users").document(uid).collection("notifications").document(docId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val path = "users/$uid/notifications"
        return try {
            requireUserId()
            val unreadSnap = db.collection("users").document(uid).collection("notifications")
                .whereEqualTo("read", false).get().await()
            if (!unreadSnap.isEmpty) {
                val batch = db.batch()
                unreadSnap.documents.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "read" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("সাইন ইন করা নেই"))
        val docId = sanitizeDocId(id, "notif")
        val path = "users/$uid/notifications/$docId"
        return try {
            requireUserId()
            db.collection("users").document(uid).collection("notifications").document(docId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
