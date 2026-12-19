package com.example.data.remote

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.data.catalog.ProductImageCatalog
import com.example.data.model.GroceryCategory
import com.example.data.model.Product
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreProductDoc(
    @DocumentId val id: String = "",
    val nameBn: String = "",
    val categoryId: String = "essentials",
    val unitBn: String = "",
    val price: Long = 0L,
    val originalPrice: Long = 0L,
    val descriptionBn: String = "",
    val sourceBn: String = "",
    val freshnessNoteBn: String = "",
    val badgeBn: String? = null,
    val rating: Double = 4.8,
    val inStock: Boolean = true,
    val popular: Boolean = false,
    val todayDeal: Boolean = false,
    val cutOptionsBn: List<String> = emptyList(),
    val imageKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Product {
        val safePrice = price.toInt().coerceAtLeast(1)
        val safeOriginal = originalPrice.toInt().coerceAtLeast(safePrice)
        val cat = GroceryCategory.fromId(categoryId)
        val safeImageKey = imageKey.ifBlank { ProductImageCatalog.defaultKeyForCategory(cat.id) }
        return Product(
            id = id,
            nameBn = nameBn,
            category = cat,
            unitBn = unitBn,
            price = safePrice,
            originalPrice = safeOriginal,
            descriptionBn = descriptionBn,
            sourceBn = sourceBn,
            freshnessNoteBn = freshnessNoteBn,
            badgeBn = badgeBn?.takeIf { it.isNotBlank() },
            rating = rating.toFloat().coerceIn(4.0f, 5.0f),
            inStock = inStock,
            isPopular = popular,
            isTodayDeal = todayDeal,
            cutOptionsBn = cutOptionsBn.take(12),
            imageKey = safeImageKey,
            imageRes = ProductImageCatalog.resolve(safeImageKey, cat.id)
        )
    }
}

fun Product.toFirestoreCreateMap(): Map<String, Any> {
    val safePrice = price.coerceIn(1, 100_000)
    val safeOriginal = originalPrice.coerceIn(safePrice, 100_000)
    return mapOf(
        "nameBn" to nameBn.trim().take(120),
        "categoryId" to category.id,
        "unitBn" to unitBn.trim().take(60),
        "price" to safePrice,
        "originalPrice" to safeOriginal,
        "descriptionBn" to descriptionBn.trim().take(1000),
        "sourceBn" to sourceBn.trim().take(200),
        "freshnessNoteBn" to freshnessNoteBn.trim().take(300),
        "badgeBn" to badgeBn?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
        "rating" to rating.toDouble().coerceIn(1.0, 5.0),
        "inStock" to inStock,
        "popular" to isPopular,
        "todayDeal" to isTodayDeal,
        "cutOptionsBn" to cutOptionsBn.take(12),
        "imageKey" to imageKey.ifBlank { ProductImageCatalog.defaultKeyForCategory(category.id) }.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

fun Product.toFirestoreUpdateMap(): Map<String, Any> {
    val safePrice = price.coerceIn(1, 100_000)
    val safeOriginal = originalPrice.coerceIn(safePrice, 100_000)
    val base = mutableMapOf<String, Any?>(
        "nameBn" to nameBn.trim().take(120),
        "categoryId" to category.id,
        "unitBn" to unitBn.trim().take(60),
        "price" to safePrice,
        "originalPrice" to safeOriginal,
        "descriptionBn" to descriptionBn.trim().take(1000),
        "sourceBn" to sourceBn.trim().take(200),
        "freshnessNoteBn" to freshnessNoteBn.trim().take(300),
        "badgeBn" to badgeBn?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
        "rating" to rating.toDouble().coerceIn(1.0, 5.0),
        "inStock" to inStock,
        "popular" to isPopular,
        "todayDeal" to isTodayDeal,
        "cutOptionsBn" to cutOptionsBn.take(12),
        "imageKey" to imageKey.ifBlank { ProductImageCatalog.defaultKeyForCategory(category.id) }.take(80),
        "updatedAt" to FieldValue.serverTimestamp()
    )
    return base.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class FirestoreCartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val quantity: Long = 1L,
    val selectedOptionBn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val quantityInt: Int get() = quantity.toInt().coerceIn(1, 20)
}

@Keep
@Immutable
@IgnoreExtraProperties
data class FirestoreOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCodeBn: String = "",
    val customerNameBn: String = "",
    val customerPhone: String = "",
    val itemsSummaryBn: String = "",
    val itemIdsSerialized: String = "",
    val totalItemCount: Long = 0L,
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val discount: Long = 0L,
    val totalAmount: Long = 0L,
    val areaNameBn: String = "",
    val addressNote: String = "",
    val deliverySlotBn: String = "",
    val paymentMethodBn: String = "",
    val statusKey: String = "NEW",
    val statusBn: String = "নতুন অর্ডার",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalAmountInt: Int get() = totalAmount.toInt().coerceAtLeast(0)
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@Immutable
@IgnoreExtraProperties
data class FirestoreNotification(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val messageBn: String = "",
    val type: String = "FRESH",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}
