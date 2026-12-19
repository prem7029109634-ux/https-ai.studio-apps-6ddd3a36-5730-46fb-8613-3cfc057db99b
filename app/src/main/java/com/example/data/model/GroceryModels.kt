package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.data.catalog.ProductImageCatalog
import kotlin.math.roundToInt

enum class GroceryCategory(
    val id: String,
    val titleBn: String,
    val shortBn: String,
    val subtitleBn: String,
    @DrawableRes val imageRes: Int
) {
    FISH(
        id = "fish",
        titleBn = "তাজা মাছ",
        shortBn = "মাছ",
        subtitleBn = "ভাগীরথী ও স্থানীয় পুকুরের মাছ",
        imageRes = R.drawable.img_cat_fish_1797651874996
    ),
    MEAT(
        id = "meat",
        titleBn = "তাজা মাংস",
        shortBn = "মাংস",
        subtitleBn = "দেশি খাসি, মুরগি ও হাঁসের মাংস",
        imageRes = R.drawable.img_cat_meat_1797651875743
    ),
    VEGETABLES(
        id = "vegetables",
        titleBn = "টাটকা শাকসবজি",
        shortBn = "সবজি",
        subtitleBn = "সকালের তোলা স্থানীয় খেতের ফসল",
        imageRes = R.drawable.img_cat_vegetables_1797651872758
    ),
    ESSENTIALS(
        id = "essentials",
        titleBn = "নিত্যপ্রয়োজনীয়",
        shortBn = "মুদি",
        subtitleBn = "চাল, ডাল, সরিষার তেল ও মসলা",
        imageRes = R.drawable.img_cat_essentials_1797651876947
    );

    companion object {
        fun fromId(id: String): GroceryCategory =
            entries.find { it.id == id } ?: ESSENTIALS
    }
}

enum class OrderStatus(val key: String, val labelBn: String) {
    NEW("NEW", "নতুন অর্ডার"),
    PACKING("PACKING", "প্যাকিং চলছে"),
    DELIVERING("DELIVERING", "ডেলিভারিতে আছে"),
    COMPLETED("COMPLETED", "সম্পন্ন");

    companion object {
        fun fromKey(key: String): OrderStatus =
            entries.find { it.key == key } ?: NEW
    }
}

@Immutable
data class Product(
    val id: String,
    val nameBn: String,
    val category: GroceryCategory,
    val unitBn: String,
    val price: Int,
    val originalPrice: Int,
    val descriptionBn: String,
    val sourceBn: String,
    val freshnessNoteBn: String,
    val badgeBn: String? = null,
    val rating: Float = 4.8f,
    val inStock: Boolean = true,
    val isPopular: Boolean = false,
    val isTodayDeal: Boolean = false,
    val cutOptionsBn: List<String> = emptyList(),
    val imageKey: String = ProductImageCatalog.defaultKeyForCategory(category.id),
    @DrawableRes val imageRes: Int = ProductImageCatalog.resolve(imageKey, category.id)
) {
    val discountPercent: Int
        get() = if (originalPrice > price && originalPrice > 0) {
            (((originalPrice - price).toDouble() * 100.0) / originalPrice.toDouble()).roundToInt()
        } else 0
}

@Immutable
data class DeliveryArea(
    val id: String,
    val nameBn: String,
    val etaBn: String,
    val hubBn: String
)

enum class DeliverySlot(val titleBn: String, val detailBn: String) {
    EXPRESS("দ্রুত ডেলিভারি", "৩০ থেকে ৪৫ মিনিটের মধ্যে"),
    MORNING("সকালের স্লট", "সকাল ৭:০০ – ৯:৩০"),
    EVENING("বিকালের স্লট", "বিকাল ৪:৩০ – ৭:৩০")
}

enum class PaymentMethod(val titleBn: String, val subtitleBn: String) {
    COD("ক্যাশ অন ডেলিভারি", "পণ্য হাতে পেয়ে নগদ পরিশোধ"),
    UPI("ইউপিআই (UPI)", "ফোনপে, গুগল পে বা পেটিএম"),
    CARD("ডেবিট / ক্রেডিট কার্ড", "নিরাপদ অনলাইন পেমেন্ট")
}

enum class SortOption(val labelBn: String) {
    POPULAR("জনপ্রিয়"),
    PRICE_LOW("কম দাম"),
    PRICE_HIGH("বেশি দাম"),
    DISCOUNT("বেশি ছাড়")
}

@Immutable
data class Coupon(
    val code: String,
    val titleBn: String,
    val descriptionBn: String,
    val minOrder: Int,
    val discountAmount: Int,
    val isPercentage: Boolean = false
)

enum class AppDestination {
    HOME,
    CATEGORIES,
    CART,
    NOTIFICATIONS,
    ADMIN
}
