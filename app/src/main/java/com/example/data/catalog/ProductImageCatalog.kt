package com.example.data.catalog

import androidx.annotation.DrawableRes
import com.example.R

data class ImageOption(
    val key: String,
    val labelBn: String,
    val categoryId: String,
    @DrawableRes val resId: Int
)

object ProductImageCatalog {
    val options: List<ImageOption> = listOf(
        // Distinct Fish Photos
        ImageOption("fish_hilsa", "রুপালি ইলিশ", "fish", R.drawable.img_fish_hilsa_1797652677191),
        ImageOption("fish_rohu", "রুই মাছের পিস", "fish", R.drawable.img_fish_rohu_1797652678804),
        ImageOption("fish_katla", "কাতলা পেটি", "fish", R.drawable.img_fish_katla_1797652693977),
        ImageOption("fish_pabda", "দেশি পাবদা", "fish", R.drawable.img_fish_pabda_1797652678636),
        ImageOption("fish_chingri", "গলদা চিংড়ি", "fish", R.drawable.img_fish_chingri_1797652677877),
        ImageOption("fish_tilapia", "তেলাপিয়া মাছ", "fish", R.drawable.img_fish_tilapia_1797652678611),
        ImageOption("cat_fish", "মিশ্র তাজা মাছ", "fish", R.drawable.img_cat_fish_1797651874996),

        // Distinct Meat Photos
        ImageOption("meat_mutton", "দেশি খাসির মাংস", "meat", R.drawable.img_meat_mutton_1797652695758),
        ImageOption("meat_deshi_chicken", "দেশি মুরগি", "meat", R.drawable.img_meat_deshi_chicken_1797652695667),
        ImageOption("meat_broiler", "ব্রয়লার মুরগি", "meat", R.drawable.img_meat_broiler_1797652721058),
        ImageOption("meat_duck", "হাঁসের মাংস", "meat", R.drawable.img_meat_duck_1797652695603),
        ImageOption("meat_liver", "কলিজা ও গিলা", "meat", R.drawable.img_meat_liver_1797652692561),
        ImageOption("cat_meat", "তাজা মিশ্র মাংস", "meat", R.drawable.img_cat_meat_1797651875743),

        // Vegetables & Daily Essentials
        ImageOption("cat_vegetables", "টাটকা শাকসবজি", "vegetables", R.drawable.img_cat_vegetables_1797651872758),
        ImageOption("cat_essentials", "নিত্যপ্রয়োজনীয় মুদি", "essentials", R.drawable.img_cat_essentials_1797651876947)
    )

    private val byKey: Map<String, ImageOption> = options.associateBy { it.key }

    @DrawableRes
    fun resolve(imageKey: String, categoryId: String): Int {
        byKey[imageKey]?.let { return it.resId }
        return when (categoryId) {
            "fish" -> R.drawable.img_cat_fish_1797651874996
            "meat" -> R.drawable.img_cat_meat_1797651875743
            "vegetables" -> R.drawable.img_cat_vegetables_1797651872758
            else -> R.drawable.img_cat_essentials_1797651876947
        }
    }

    fun defaultKeyForCategory(categoryId: String): String = when (categoryId) {
        "fish" -> "cat_fish"
        "meat" -> "cat_meat"
        "vegetables" -> "cat_vegetables"
        else -> "cat_essentials"
    }
}
