package com.example.data.repository

import com.example.data.catalog.LocalCatalog
import com.example.data.local.CartItemEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.OrderEntity
import com.example.data.local.toEntity
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.util.formatTaka
import com.example.util.toBengaliString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BazarRepository(private val dataSource: BazarDataSource) {
    val products: Flow<List<Product>> = dataSource.observeProducts()
        .map { entities -> entities.map { it.toDomain() } }

    val cartItems: Flow<List<CartItemEntity>> = dataSource.observeCartItems()
    val orders: Flow<List<OrderEntity>> = dataSource.observeOrders()
    val notifications: Flow<List<NotificationEntity>> = dataSource.observeNotifications()

    suspend fun ensureInitialData() {
        if (dataSource.getProductCount() == 0) {
            dataSource.insertProducts(LocalCatalog.products.map { it.toEntity() })
        }
        if (dataSource.getNotificationCount() == 0) {
            val now = System.currentTimeMillis()
            dataSource.insertNotifications(
                listOf(
                    NotificationEntity(
                        titleBn = "সকালের তাজা ইলিশ এসেছে!",
                        messageBn = "ভাগীরথী ও ফারাক্কার রুপালি ইলিশ এখন মুর্শিদাবাদ বাজারে পাওয়া যাচ্ছে। স্টক সীমিত!",
                        type = "FRESH",
                        isRead = false,
                        createdAt = now - 12 * 60_000L
                    ),
                    NotificationEntity(
                        titleBn = "₹৫০ ছাড়ের বিশেষ কুপন: TAJA50",
                        messageBn = "₹৫০০ বা তার বেশি বাজার করলে TAJA50 কুপন ব্যবহার করে পান তাৎক্ষণিক ₹৫০ ছাড়।",
                        type = "OFFER",
                        isRead = false,
                        createdAt = now - 95 * 60_000L
                    ),
                    NotificationEntity(
                        titleBn = "টাটকা শাকসবজি ও খাঁটি সরিষার তেল",
                        messageBn = "আজ ভোরের তোলা পালং শাক, দেশি টমেটো, কচি পটল ও কাঁচি ঘানি সরিষার তেল এখন ৩০ মিনিটে ডেলিভারি।",
                        type = "FRESH",
                        isRead = true,
                        createdAt = now - 4 * 60 * 60_000L
                    )
                )
            )
        }
    }

    // === Admin Product CRUD ===
    suspend fun upsertProduct(product: Product) {
        dataSource.upsertProduct(product.toEntity())
    }

    suspend fun setProductStock(productId: String, inStock: Boolean) {
        dataSource.updateProductStock(productId, inStock)
        if (!inStock) {
            // Remove out-of-stock item from active cart so customers can't checkout unavailable stock
            dataSource.deleteCartItem(productId)
        }
    }

    suspend fun deleteProduct(productId: String) {
        dataSource.deleteCartItem(productId)
        dataSource.deleteProduct(productId)
    }

    // === Cart Operations ===
    suspend fun addToCart(product: Product, optionBn: String = product.cutOptionsBn.firstOrNull().orEmpty()) {
        if (!product.inStock) return
        val existing = dataSource.getCartItem(product.id)
        if (existing != null) {
            dataSource.upsertCartItem(
                existing.copy(
                    quantity = (existing.quantity + 1).coerceAtMost(20),
                    selectedOptionBn = optionBn.ifBlank { existing.selectedOptionBn }
                )
            )
        } else {
            dataSource.upsertCartItem(
                CartItemEntity(
                    productId = product.id,
                    quantity = 1,
                    selectedOptionBn = optionBn
                )
            )
        }
    }

    suspend fun updateQuantity(productId: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            dataSource.deleteCartItem(productId)
        } else {
            val existing = dataSource.getCartItem(productId) ?: return
            dataSource.upsertCartItem(existing.copy(quantity = newQuantity.coerceAtMost(20)))
        }
    }

    suspend fun removeFromCart(productId: String) {
        dataSource.deleteCartItem(productId)
    }

    suspend fun clearCart() {
        dataSource.clearCart()
    }

    // === Orders ===
    suspend fun placeOrder(
        cartEntities: List<CartItemEntity>,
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
    ): OrderEntity {
        val summaryParts = cartEntities.mapNotNull { entity ->
            val p = productsById[entity.productId] ?: return@mapNotNull null
            "${p.nameBn} (${entity.quantity.toBengaliString()}টি)"
        }
        val serializedIds = cartEntities.joinToString(",") { "${it.productId}:${it.quantity}" }
        val orderNum = (1000..9999).random()
        val orderCode = "MB-${orderNum.toBengaliString()}"
        val totalItemCount = cartEntities.sumOf { it.quantity }

        val order = OrderEntity(
            orderCodeBn = orderCode,
            customerNameBn = customerNameBn.ifBlank { "সম্মানিত গ্রাহক" },
            customerPhone = customerPhone.ifBlank { "উল্লেখ নেই" },
            itemsSummaryBn = summaryParts.joinToString(" • "),
            itemIdsSerialized = serializedIds,
            totalItemCount = totalItemCount,
            subtotal = subtotal,
            deliveryFee = deliveryFee,
            discount = discount,
            totalAmount = totalAmount,
            areaNameBn = areaNameBn,
            addressNote = addressNote,
            deliverySlotBn = deliverySlotBn,
            paymentMethodBn = paymentMethodBn,
            statusKey = OrderStatus.NEW.key,
            statusBn = OrderStatus.NEW.labelBn
        )
        dataSource.insertOrder(order)
        dataSource.clearCart()
        dataSource.insertNotification(
            NotificationEntity(
                titleBn = "নতুন অর্ডার গৃহীত হয়েছে ($orderCode)",
                messageBn = "$areaNameBn এলাকায় আপনার ${formatTaka(totalAmount)}-র বাজারের অর্ডারটি গ্রহণ করা হয়েছে। ডেলিভারি সময়: $deliverySlotBn।",
                type = "ORDER",
                isRead = false
            )
        )
        return order
    }

    suspend fun updateOrderStatus(order: OrderEntity, newStatus: OrderStatus) {
        dataSource.updateOrderStatus(order.id, newStatus.key, newStatus.labelBn)
        dataSource.insertNotification(
            NotificationEntity(
                titleBn = "অর্ডার আপডেট • ${order.orderCodeBn}",
                messageBn = "আপনার অর্ডারের বর্তমান অবস্থা: ${newStatus.labelBn}।",
                type = "ORDER",
                isRead = false
            )
        )
    }

    suspend fun reorder(itemIdsSerialized: String, productsById: Map<String, Product>): Int {
        var addedCount = 0
        val pairs = itemIdsSerialized.split(",")
        for (pair in pairs) {
            val parts = pair.split(":")
            if (parts.size == 2) {
                val id = parts[0]
                val qty = parts[1].toIntOrNull() ?: 1
                val product = productsById[id] ?: continue
                if (!product.inStock) continue
                dataSource.upsertCartItem(
                    CartItemEntity(
                        productId = product.id,
                        quantity = qty.coerceIn(1, 20),
                        selectedOptionBn = product.cutOptionsBn.firstOrNull().orEmpty()
                    )
                )
                addedCount++
            }
        }
        return addedCount
    }

    suspend fun markNotificationRead(id: Int) = dataSource.markNotificationRead(id)

    suspend fun markAllNotificationsRead() = dataSource.markAllNotificationsRead()

    suspend fun deleteNotification(id: Int) = dataSource.deleteNotification(id)
}
