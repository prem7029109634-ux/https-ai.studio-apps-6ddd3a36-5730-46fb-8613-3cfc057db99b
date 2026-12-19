package com.example.data.catalog

import com.example.data.model.Coupon
import com.example.data.model.DeliveryArea
import com.example.data.model.GroceryCategory
import com.example.data.model.Product

object LocalCatalog {

    val deliveryAreas = listOf(
        DeliveryArea("berhampore", "বহরমপুর", "২৫-৩৫ মিনিট", "স্কোয়ার ফিল্ড বাজার হাব"),
        DeliveryArea("lalbagh", "লালবাগ", "৩০-৪০ মিনিট", "নবাবী ঘাট বাজার হাব"),
        DeliveryArea("jiaganj", "জিয়াগঞ্জ", "৩০-৪৫ মিনিট", "ভাগীরথী তীরবর্তী হাব"),
        DeliveryArea("kandi", "কান্দি", "৩৫-৪৫ মিনিট", "কান্দি নতুন বাজার হাব"),
        DeliveryArea("jangipur", "জঙ্গিপুর", "৩৫-৫০ মিনিট", "রঘুনাথগঞ্জ বাজার হাব"),
        DeliveryArea("farakka", "ফারাক্কা", "৪০-৫৫ মিনিট", "ফারাক্কা গঙ্গা হাব")
    )

    val coupons = listOf(
        Coupon(
            code = "TAJA50",
            titleBn = "₹৫০ তাৎক্ষণিক ছাড়",
            descriptionBn = "₹৫০০ বা তার বেশি বাজার করলে ₹৫০ ছাড়",
            minOrder = 500,
            discountAmount = 50,
            isPercentage = false
        ),
        Coupon(
            code = "BAZAR10",
            titleBn = "১০% উৎসব ছাড়",
            descriptionBn = "₹৩৫০ বা তার বেশি অর্ডারে ১০% ছাড় (সর্বোচ্চ ₹১০০)",
            minOrder = 350,
            discountAmount = 10,
            isPercentage = true
        ),
        Coupon(
            code = "SHAK25",
            titleBn = "₹২৫ সবজি বোনাস",
            descriptionBn = "₹২৫০ বা তার বেশি দৈনিক বাজারে ₹২৫ ছাড়",
            minOrder = 250,
            discountAmount = 25,
            isPercentage = false
        )
    )

    /**
     * Initial grocery seed catalog loaded into Room on first launch.
     * Strictly Fish, Meat, Vegetables, and Daily Essentials.
     * Every fish and meat card uses its own unique generated imageKey.
     */
    val products: List<Product> = listOf(
        // === তাজা মাছ (Fresh Fish — 6 distinct photos) ===
        Product(
            id = "fish_hilsa",
            nameBn = "রুপালি ইলিশ মাছ (বড়)",
            category = GroceryCategory.FISH,
            unitBn = "১ কেজি (প্রায়)",
            price = 1190,
            originalPrice = 1400, // Exact 15% off
            descriptionBn = "তেলতেলে ও সুস্বাদু রুপালি ইলিশ। সর্ষে ইলিশ, ভাপা কিংবা ইলিশ পোলাওয়ের জন্য একদম উপযুক্ত। বরফ ছাড়া একদম টাটকা অবস্থায় সরবরাহ করা হয়।",
            sourceBn = "ভাগীরথী ও ফারাক্কা নদী থেকে সংগৃহীত",
            freshnessNoteBn = "আজ ভোরে ধরা • কোনো ফর্মালিন নেই",
            badgeBn = "আজকের বিশেষ",
            rating = 4.9f,
            isPopular = true,
            isTodayDeal = true,
            cutOptionsBn = listOf("গোটা মাছ (আঁশ ছাড়ানো)", "গোল পিস করে কাটা", "পেটি ও গাদা আলাদা"),
            imageKey = "fish_hilsa"
        ),
        Product(
            id = "fish_rohu",
            nameBn = "জ্যান্ত রুই মাছ (বড়)",
            category = GroceryCategory.FISH,
            unitBn = "১ কেজি",
            price = 340,
            originalPrice = 400, // Exact 15% off
            descriptionBn = "স্থানীয় মিষ্টি জলের পুকুরের জ্যান্ত রুই মাছ। আলু-পটল দিয়ে ঝোল বা কালিয়া রান্নার জন্য দারুণ স্বাদের।",
            sourceBn = "বহরমপুর ও বেলডাঙার পুকুর থেকে",
            freshnessNoteBn = "অর্ডার পাওয়ার পর পরিষ্কার করে কাটা",
            badgeBn = "জনপ্রিয়",
            rating = 4.8f,
            isPopular = true,
            isTodayDeal = true,
            cutOptionsBn = listOf("মাঝারি ঝোলের পিস", "কালিয়া কাটিং", "মাথা ও লেজ সহ"),
            imageKey = "fish_rohu"
        ),
        Product(
            id = "fish_katla",
            nameBn = "তাজা কাতলা মাছ (পেটি)",
            category = GroceryCategory.FISH,
            unitBn = "৫০০ গ্রাম",
            price = 255,
            originalPrice = 300, // Exact 15% off
            descriptionBn = "মোটা পেটি ও কম কাঁটাযুক্ত কাতলা মাছের টুকরো। দই কাতলা ও ভুরিভোজের জন্য পরিবারের সবার প্রিয়।",
            sourceBn = "জিয়াগঞ্জ বড় পুকুর খামার",
            freshnessNoteBn = "সকালের প্রথম কাট • পরিষ্কার ও ধোয়া",
            rating = 4.8f,
            isPopular = true,
            cutOptionsBn = listOf("বড় পেটি পিস", "পেটি ও গাদা মিক্স"),
            imageKey = "fish_katla"
        ),
        Product(
            id = "fish_pabda",
            nameBn = "দেশি পাবদা মাছ",
            category = GroceryCategory.FISH,
            unitBn = "৫০০ গ্রাম",
            price = 288,
            originalPrice = 320, // Exact 10% off
            descriptionBn = "নরম ও সুস্বাদু দেশি পাবদা মাছ। কালোজিরে ও কাঁচা লঙ্কা দিয়ে পাতলা ঝোলে অসাধারণ স্বাদ পাওয়া যায়।",
            sourceBn = "কান্দি বিল ও জলাশয়",
            freshnessNoteBn = "বরফবিহীন টাটকা সরবরাহ",
            badgeBn = "নতুন স্টক",
            rating = 4.8f,
            isTodayDeal = true,
            cutOptionsBn = listOf("ভাল করে পরিষ্কার করা গোটা মাছ", "মাথা ছাড়া পরিষ্কার"),
            imageKey = "fish_pabda"
        ),
        Product(
            id = "fish_chingri",
            nameBn = "গলদা চিংড়ি (মাঝারি)",
            category = GroceryCategory.FISH,
            unitBn = "৫০০ গ্রাম",
            price = 450,
            originalPrice = 500, // Exact 10% off
            descriptionBn = "মিষ্টি স্বাদের তাজা গলদা চিংড়ি। চিংড়ি মালাইকারি, লাউ চিংড়ি বা ভুনা রান্নার জন্য একদম সেরা।",
            sourceBn = "মুর্শিদাবাদ ও সংলগ্ন নদীর খাঁড়ি",
            freshnessNoteBn = "খোসা ছাড়ানো বা গোটা — আপনার পছন্দমতো",
            rating = 4.9f,
            isPopular = true,
            cutOptionsBn = listOf("খোসা সহ পরিষ্কার", "খোসা ও শিরা ছাড়ানো"),
            imageKey = "fish_chingri"
        ),
        Product(
            id = "fish_tilapia",
            nameBn = "তাজা তেলাপিয়া মাছ",
            category = GroceryCategory.FISH,
            unitBn = "৫০০ গ্রাম",
            price = 120,
            originalPrice = 150, // Exact 20% off
            descriptionBn = "প্রতিদিনের ভাতের পাতের জন্য সাশ্রয়ী ও পুষ্টিকর তেলাপিয়া মাছ। কড়া করে ভাজা বা টক-ঝোলে দারুণ লাগে।",
            sourceBn = "স্থানীয় জৈব মৎস্য খামার",
            freshnessNoteBn = "আঁশ ও পেট পরিষ্কার করা",
            rating = 4.6f,
            cutOptionsBn = listOf("দুই টুকরো কাটা", "ভাজার জন্য দাগ কাটা"),
            imageKey = "fish_tilapia"
        ),

        // === তাজা মাংস (Meat — 5 distinct photos) ===
        Product(
            id = "meat_mutton",
            nameBn = "দেশি খাসির মাংস (রেওয়াজি)",
            category = GroceryCategory.MEAT,
            unitBn = "৫০০ গ্রাম",
            price = 450,
            originalPrice = 500, // Exact 10% off
            descriptionBn = "একদম নরম ও খাঁটি দেশি খাসির মাংস। রবিবারের আলু দিয়ে কষা মাংস বা লাল ঝোলের জন্য আদর্শ।",
            sourceBn = "লালবাগ ও কান্দির বিশ্বস্ত খামার",
            freshnessNoteBn = "সম্পূর্ণ স্বাস্থ্যসম্মত • হিমায়িত নয়",
            badgeBn = "সেরা মান",
            rating = 4.9f,
            isPopular = true,
            isTodayDeal = true,
            cutOptionsBn = listOf("ঝোলের মাঝারি পিস (সিনা সহ)", "কষা/বিরিয়ানি বড় পিস", "চর্বি কম পিস"),
            imageKey = "meat_mutton"
        ),
        Product(
            id = "meat_deshi_chicken",
            nameBn = "দেশি মুরগির মাংস",
            category = GroceryCategory.MEAT,
            unitBn = "৫০০ গ্রাম",
            price = 288,
            originalPrice = 320, // Exact 10% off
            descriptionBn = "মুক্ত পরিবেশে পালিত আসল দেশি মুরগি। হালকা ঝোল কিংবা কষা — স্বাদে ও পুষ্টিতে অনন্য।",
            sourceBn = "মুর্শিদাবাদের গ্রামীণ খামার",
            freshnessNoteBn = "চামড়া ছাড়া বা চামড়া সহ পাওয়া যায়",
            badgeBn = "খাঁটি দেশি",
            rating = 4.8f,
            isPopular = true,
            cutOptionsBn = listOf("চামড়া ছাড়া কারি কাট", "চামড়া সহ রোস্ট/কারি কাট"),
            imageKey = "meat_deshi_chicken"
        ),
        Product(
            id = "meat_broiler",
            nameBn = "ব্রয়লার মুরগি (ড্রেসড)",
            category = GroceryCategory.MEAT,
            unitBn = "১ কেজি",
            price = 220,
            originalPrice = 250, // Exact 12% off
            descriptionBn = "পরিষ্কারভাবে ড্রেস করা নরম ব্রয়লার মুরগির মাংস। চটজলদি কারি, তন্দুরি বা চিলি চিকেনের জন্য উপযুক্ত।",
            sourceBn = "বহরমপুর স্বাস্থ্যসম্মত পোল্ট্রি",
            freshnessNoteBn = "অর্ডার অনুযায়ী তাজা কাটা",
            rating = 4.7f,
            isTodayDeal = true,
            cutOptionsBn = listOf("কারি কাট (মাঝারি পিস)", "বোনলেস পিস (ফিলে)"),
            imageKey = "meat_broiler"
        ),
        Product(
            id = "meat_duck",
            nameBn = "দেশি হাঁসের মাংস",
            category = GroceryCategory.MEAT,
            unitBn = "১ কেজি",
            price = 540,
            originalPrice = 600, // Exact 10% off
            descriptionBn = "সুস্বাদু দেশি পাতিহাঁসের মাংস। আদা-রসুন-গরম মসলা দিয়ে ভুনা হাঁসের মাংসের আসল বাঙালি স্বাদ।",
            sourceBn = "নবগ্রাম গ্রামীণ খামার",
            freshnessNoteBn = "ভালোভাবে পরিষ্কার ও পশমমুক্ত",
            badgeBn = "সীমিত স্টক",
            rating = 4.8f,
            cutOptionsBn = listOf("হাড় সহ মাঝারি পিস", "বড় পিস"),
            imageKey = "meat_duck"
        ),
        Product(
            id = "meat_liver",
            nameBn = "মুরগির কলিজা ও গিলা",
            category = GroceryCategory.MEAT,
            unitBn = "৫০০ গ্রাম",
            price = 120,
            originalPrice = 150, // Exact 20% off
            descriptionBn = "আয়রন ও প্রোটিন সমৃদ্ধ তাজা মুরগির কলিজা ও গিলা। আলু ও পেঁয়াজ দিয়ে ভুনা রান্নার জন্য দারুণ।",
            sourceBn = "বহরমপুর পোল্ট্রি ইউনিট",
            freshnessNoteBn = "ভালোভাবে পরিষ্কার ও ধোয়া",
            rating = 4.6f,
            cutOptionsBn = listOf("ছোট ভুনা পিস", "মাঝারি পিস"),
            imageKey = "meat_liver"
        ),

        // === টাটকা শাকসবজি (Vegetables) ===
        Product(
            id = "veg_potato",
            nameBn = "জ্যোতি আলু (নতুন ফসল)",
            category = GroceryCategory.VEGETABLES,
            unitBn = "২ কেজি",
            price = 56,
            originalPrice = 70, // Exact 20% off
            descriptionBn = "মাঝারি সাইজের পরিষ্কার ও শুকনো জ্যোতি আলু। মাছের ঝোল, আলু ভাজা বা দম — প্রতিটি বাঙালি রান্নার অপরিহার্য উপাদান।",
            sourceBn = "মুর্শিদাবাদ ও বর্ধমানের খেত থেকে",
            freshnessNoteBn = "বাছাই করা নিখুঁত আলু",
            rating = 4.7f,
            isPopular = true,
            isTodayDeal = true,
            cutOptionsBn = listOf("গোটা আলু (২ কেজি)", "মাঝারি সাইজ বাছাই"),
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_tomato",
            nameBn = "পাকা দেশি টমেটো",
            category = GroceryCategory.VEGETABLES,
            unitBn = "৫০০ গ্রাম",
            price = 32,
            originalPrice = 40, // Exact 20% off
            descriptionBn = "টক-মিষ্টি স্বাদের লাল টুকটুকে দেশি টমেটো। চাটনি, ডাল কিংবা মাছের ঝোলে দারুণ রঙ ও স্বাদ আনে।",
            sourceBn = "ডোমকল স্থানীয় সবজি চাষী",
            freshnessNoteBn = "আজ সকালেই গাছ থেকে তোলা",
            badgeBn = "খেতের টাটকা",
            rating = 4.8f,
            isPopular = true,
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_brinjal",
            nameBn = "তাজা কালো বেগুন",
            category = GroceryCategory.VEGETABLES,
            unitBn = "৫০০ গ্রাম",
            price = 36,
            originalPrice = 45, // Exact 20% off
            descriptionBn = "কচি ও পোকা-মুক্ত চকচকে কালো বেগুন। বেগুন ভাজা, ভর্তা কিংবা ইলিশ-বেগুনের ঝোলের জন্য সেরা।",
            sourceBn = "লালগোলা স্থানীয় খেত",
            freshnessNoteBn = "হাতে বাছাই করা কচি বেগুন",
            rating = 4.6f,
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_palak",
            nameBn = "টাটকা পালং শাক",
            category = GroceryCategory.VEGETABLES,
            unitBn = "২ আঁটি (৫০০ গ্রাম)",
            price = 32,
            originalPrice = 40, // Exact 20% off
            descriptionBn = "সবুজ সতেজ ও পুষ্টিকর পালং শাক। পাঁচমিশালি সবজি, চচ্চড়ি বা ডাল পালং রান্নার জন্য দারুণ।",
            sourceBn = "হরিহরপাড়া জৈব বাগান",
            freshnessNoteBn = "ভোরের শিশিরভেজা টাটকা শাক",
            rating = 4.8f,
            isTodayDeal = true,
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_potol",
            nameBn = "কচি দেশি পটল",
            category = GroceryCategory.VEGETABLES,
            unitBn = "৫০০ গ্রাম",
            price = 40,
            originalPrice = 50, // Exact 20% off
            descriptionBn = "নরম দানাযুক্ত কচি দেশি পটল। পটল ভাজা, আলু-পটলের ডালনা বা দই পটলের জন্য একদম খাঁটি।",
            sourceBn = "বেলডাঙার পটল চাষীদের খেত",
            freshnessNoteBn = "রঙ ও রাসায়নিক মুক্ত",
            rating = 4.7f,
            isPopular = true,
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_onion",
            nameBn = "লাল দেশি পেঁয়াজ",
            category = GroceryCategory.VEGETABLES,
            unitBn = "১ কেজি",
            price = 48,
            originalPrice = 60, // Exact 20% off
            descriptionBn = "ঝাঁঝালো ও শুকনো লাল পেঁয়াজ। মাংস, মাছ বা যেকোনো রান্নায় দুর্দান্ত ঘ্রাণ আনে।",
            sourceBn = "স্থানীয় আড়ত (বাছাই করা)",
            freshnessNoteBn = "ভালোভাবে শুকানো • দীর্ঘদিন ভালো থাকে",
            rating = 4.7f,
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_chilli",
            nameBn = "তাজা কাঁচা লঙ্কা",
            category = GroceryCategory.VEGETABLES,
            unitBn = "১৫০ গ্রাম",
            price = 20,
            originalPrice = 25, // Exact 20% off
            descriptionBn = "সুগন্ধি ও ঝাল টাটকা সবুজ কাঁচা লঙ্কা। প্রতিটি ভাত-তরকারির স্বাদ বাড়াতে অপরিহার্য।",
            sourceBn = "রানীনগর স্থানীয় খেত",
            freshnessNoteBn = "সবুজ ডাঁটা সহ তাজা লঙ্কা",
            rating = 4.7f,
            imageKey = "cat_vegetables"
        ),
        Product(
            id = "veg_cauliflower",
            nameBn = "সতেজ ফুলকপি (মাঝারি)",
            category = GroceryCategory.VEGETABLES,
            unitBn = "১ টি (প্রায় ৭০০ গ্রাম)",
            price = 40,
            originalPrice = 50, // Exact 20% off
            descriptionBn = "দৃঢ় ও সাদা তাজা ফুলকপি। আলু-ফুলকপির রসা বা রুই মাছ দিয়ে ঝোলে অনবদ্য।",
            sourceBn = "জিয়াগঞ্জ সবজি বাগান",
            freshnessNoteBn = "পাতা সহ টাটকা প্যাকিং",
            rating = 4.7f,
            imageKey = "cat_vegetables"
        ),

        // === নিত্যপ্রয়োজনীয় (Daily Essentials) ===
        Product(
            id = "ess_gobindobhog",
            nameBn = "সুগন্ধি গোবিন্দভোগ চাল",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১ কেজি",
            price = 126,
            originalPrice = 150, // Exact 16% off
            descriptionBn = "মনমাতানো প্রাকৃতিক সুবাসযুক্ত খাঁটি গোবিন্দভোগ চাল। পোলাও, খিচুড়ি ও পায়েসের জন্য একদম সেরা।",
            sourceBn = "বাংলার ঐতিহ্যবাহী ধান মিল",
            freshnessNoteBn = "পুরনো শুকনো চাল • ঝরঝরে রান্না হয়",
            badgeBn = "সেরা পছন্দ",
            rating = 4.9f,
            isPopular = true,
            isTodayDeal = true,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_mustard_oil",
            nameBn = "খাঁটি কাঁচি ঘানি সরিষার তেল",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১ লিটার বোতল",
            price = 170,
            originalPrice = 200, // Exact 15% off
            descriptionBn = "ঝাঁঝালো ও ১০০% খাঁটি ঘানি ভাঙানো সরিষার তেল। ইলিশ ভাপা, শুক্তো বা আলু ভর্তায় আসল বাঙালি ঘ্রাণ এনে দেয়।",
            sourceBn = "মুর্শিদাবাদের স্থানীয় তেল ঘানি",
            freshnessNoteBn = "কোনো ভেজাল বা কৃত্রিম রঙ নেই",
            badgeBn = "১০০% খাঁটি",
            rating = 4.9f,
            isPopular = true,
            isTodayDeal = true,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_masoor_dal",
            nameBn = "দেশি মসুর ডাল",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১ কেজি",
            price = 112,
            originalPrice = 140, // Exact 20% off
            descriptionBn = "তাড়াতাড়ি সেদ্ধ হওয়া লাল দেশি মসুর ডাল। পাতিলেবু ও কাঁচা লঙ্কা দিয়ে পাতলা ডালে দারুণ স্বাদ।",
            sourceBn = "পরিষ্কার ও পলিশ-মুক্ত ডাল",
            freshnessNoteBn = "বায়ুরোধী প্যাকিং",
            rating = 4.7f,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_eggs",
            nameBn = "খাঁটি মুরগির ডিম (ফার্ম)",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১২ টি (১ ডজন)",
            price = 84,
            originalPrice = 96, // Exact 13% off
            descriptionBn = "টাটকা ও পুষ্টিকর প্রোটিনসমৃদ্ধ ডিম। সকালের জলখাবার কিংবা ডিমের ডালনার জন্য নিরাপদ প্যাকিং।",
            sourceBn = "বহরমপুর স্থানীয় খামার",
            freshnessNoteBn = "প্রতিটি ডিম যাচাই করা",
            rating = 4.8f,
            isPopular = true,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_milk",
            nameBn = "খাঁটি তাজা গরুর দুধ",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১ লিটার পাউচ",
            price = 63,
            originalPrice = 70, // Exact 10% off
            descriptionBn = "ঘন ও সুস্বাদু খাঁটি গরুর দুধ। চা, দই, ছানা কিংবা পায়েস তৈরির জন্য সম্পূর্ণ উপযোগী।",
            sourceBn = "কান্দি ও নবাবগঞ্জের গো-খামার",
            freshnessNoteBn = "সকালের দোহন করা তাজা দুধ",
            rating = 4.8f,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_turmeric",
            nameBn = "খাঁটি গুঁড়ো হলুদ",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "২০০ গ্রাম",
            price = 60,
            originalPrice = 75, // Exact 20% off
            descriptionBn = "উজ্জ্বল রঙ ও প্রাকৃতিক সুবাসযুক্ত খাঁটি হলুদ গুঁড়ো। রান্নায় সুন্দর রঙ ও স্বাস্থ্যগুণ যোগ করে।",
            sourceBn = "স্থানীয় মসলা চাক্কিতে ভাঙানো",
            freshnessNoteBn = "সম্পূর্ণ ভেজালমুক্ত",
            rating = 4.7f,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_sugar",
            nameBn = "সাদা চিনি (পরিষ্কার দানা)",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১ কেজি",
            price = 48,
            originalPrice = 55, // Exact 13% off
            descriptionBn = "প্রতিদিনের চা, শরবত ও মিষ্টান্ন তৈরির জন্য পরিষ্কার ও শুকনো দানার চিনি।",
            sourceBn = "বাছাই করা মানসম্মত চিনি",
            freshnessNoteBn = "সুরক্ষিত সিল করা প্যাক",
            rating = 4.6f,
            imageKey = "cat_essentials"
        ),
        Product(
            id = "ess_salt",
            nameBn = "আয়োডিনযুক্ত খাঁটি লবণ",
            category = GroceryCategory.ESSENTIALS,
            unitBn = "১ কেজি",
            price = 27,
            originalPrice = 30, // Exact 10% off
            descriptionBn = "ঝরঝরে ও স্বাস্থ্যসম্মত আয়োডিনযুক্ত খাবার লবণ। প্রতিদিনের রান্নার জন্য অপরিহার্য।",
            sourceBn = "বিশুদ্ধ ও যাচাইকৃত",
            freshnessNoteBn = "আর্দ্রতা-প্রতিরোধী প্যাক",
            rating = 4.7f,
            imageKey = "cat_essentials"
        )
    )
}
