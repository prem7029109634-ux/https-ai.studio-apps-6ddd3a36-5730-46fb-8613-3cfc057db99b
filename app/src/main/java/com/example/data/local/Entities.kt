package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.catalog.ProductImageCatalog
import com.example.data.model.GroceryCategory
import com.example.data.model.Product

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val nameBn: String,
    val categoryId: String,
    val unitBn: String,
    val price: Int,
    val originalPrice: Int,
    val descriptionBn: String,
    val sourceBn: String,
    val freshnessNoteBn: String,
    val badgeBn: String?,
    val rating: Float,
    val inStock: Boolean,
    val isPopular: Boolean,
    val isTodayDeal: Boolean,
    val cutOptionsCsv: String,
    val imageKey: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): Product {
        val cat = GroceryCategory.fromId(categoryId)
        val cuts = cutOptionsCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        return Product(
            id = id,
            nameBn = nameBn,
            category = cat,
            unitBn = unitBn,
            price = price,
            originalPrice = originalPrice.coerceAtLeast(price),
            descriptionBn = descriptionBn,
            sourceBn = sourceBn,
            freshnessNoteBn = freshnessNoteBn,
            badgeBn = badgeBn?.takeIf { it.isNotBlank() },
            rating = rating.coerceIn(4.0f, 5.0f),
            inStock = inStock,
            isPopular = isPopular,
            isTodayDeal = isTodayDeal,
            cutOptionsBn = cuts,
            imageKey = imageKey,
            imageRes = ProductImageCatalog.resolve(imageKey, categoryId)
        )
    }
}

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    nameBn = nameBn,
    categoryId = category.id,
    unitBn = unitBn,
    price = price,
    originalPrice = originalPrice.coerceAtLeast(price),
    descriptionBn = descriptionBn,
    sourceBn = sourceBn,
    freshnessNoteBn = freshnessNoteBn,
    badgeBn = badgeBn,
    rating = rating.coerceIn(4.0f, 5.0f),
    inStock = inStock,
    isPopular = isPopular,
    isTodayDeal = isTodayDeal,
    cutOptionsCsv = cutOptionsBn.joinToString("|"),
    imageKey = imageKey,
    updatedAt = System.currentTimeMillis()
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val quantity: Int,
    val selectedOptionBn: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderCodeBn: String,
    val customerNameBn: String,
    val customerPhone: String,
    val itemsSummaryBn: String,
    val itemIdsSerialized: String,
    val totalItemCount: Int,
    val subtotal: Int,
    val deliveryFee: Int,
    val discount: Int,
    val totalAmount: Int,
    val areaNameBn: String,
    val addressNote: String,
    val deliverySlotBn: String,
    val paymentMethodBn: String,
    val statusKey: String,
    val statusBn: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titleBn: String,
    val messageBn: String,
    val type: String, // "OFFER", "ORDER", "FRESH"
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
