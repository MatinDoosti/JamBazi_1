package com.example.game.spy

/**
 * یک جفت کلمه شبیه هم برای حالت‌های «جاسوس کور / هویت مخفی» و «مستر وایت».
 *
 * شهروندان [citizenWordFa] و جاسوس کور/نفوذی [spyWordFa] را با ظاهری کاملاً یکسان
 * روی کارت خود می‌بینند بدون آنکه بدانند کدام گروه اقلیت است.
 */
data class SpyWordPair(
    val id: String,
    val citizenWordFa: String,
    val spyWordFa: String,
    val categoryFa: String,
    val isCustom: Boolean = false
)

/**
 * کاتالوگ درون‌برنامه‌ای ۴۰ جفت کلمه فارسی هم‌خانواده/نزدیک برای حالت‌های جاسوس کور و مستر وایت.
 */
object SpySimilarWordCatalog {

    val BUILT_IN_PAIRS: List<SpyWordPair> = listOf(
        SpyWordPair("pair_01", "مترو", "قطار", "حمل‌ونقل"),
        SpyWordPair("pair_02", "چای", "قهوه", "نوشیدنی"),
        SpyWordPair("pair_03", "دریا", "استخر", "آب و تفریح"),
        SpyWordPair("pair_04", "سینما", "تئاتر", "هنر و نمایش"),
        SpyWordPair("pair_05", "پیتزا", "برگر", "غذا"),
        SpyWordPair("pair_06", "بیمارستان", "درمانگاه", "پزشکی"),
        SpyWordPair("pair_07", "گیتار", "ویولن", "موسیقی"),
        SpyWordPair("pair_08", "برف", "باران", "آب‌وهوا"),
        SpyWordPair("pair_09", "هواپیما", "هلیکوپتر", "پرواز"),
        SpyWordPair("pair_10", "دانشگاه", "مدرسه", "آموزش"),
        SpyWordPair("pair_11", "فوتبال", "فوتسال", "ورزش"),
        SpyWordPair("pair_12", "کباب", "جوجه", "غذای ایرانی"),
        SpyWordPair("pair_13", "بستنی", "فالوده", "دسر"),
        SpyWordPair("pair_14", "کتابخانه", "کتاب‌فروشی", "مطالعه"),
        SpyWordPair("pair_15", "قایق", "کشتی", "دریانوردی"),
        SpyWordPair("pair_16", "تلفن همراه", "تبلت", "فناوری"),
        SpyWordPair("pair_17", "دوچرخه", "موتورسیکلت", "وسایل نقلیه"),
        SpyWordPair("pair_18", "پارک", "باغ", "طبیعت"),
        SpyWordPair("pair_19", "هتل", "مهمانسرا", "اقامت"),
        SpyWordPair("pair_20", "پنجره", "بالکن", "ساختمان"),
        SpyWordPair("pair_21", "عینک آفتابی", "عینک طبی", "پوشیدنی"),
        SpyWordPair("pair_22", "ساعت مچی", "ساعت دیواری", "زمان"),
        SpyWordPair("pair_23", "خورشید", "ماه", "نجوم"),
        SpyWordPair("pair_24", "رودخانه", "دریاچه", "طبیعت"),
        SpyWordPair("pair_25", "جنگل", "کوهستان", "طبیعت"),
        SpyWordPair("pair_26", "نوشابه", "دوغ", "نوشیدنی"),
        SpyWordPair("pair_27", "سوپ", "آش", "غذای ایرانی"),
        SpyWordPair("pair_28", "مداد", "خودکار", "نوشت‌افزار"),
        SpyWordPair("pair_29", "لپ‌تاپ", "رایانه رومیزی", "فناوری"),
        SpyWordPair("pair_30", "شیرینی‌پزی", "نانوایی", "مشاغل"),
        SpyWordPair("pair_31", "داروخانه", "عطاری", "سلامت"),
        SpyWordPair("pair_32", "موزه", "گالری نقاشی", "فرهنگ"),
        SpyWordPair("pair_33", "تاکسی", "اتوبوس", "حمل‌ونقل"),
        SpyWordPair("pair_34", "بالش", "پتو", "خانه"),
        SpyWordPair("pair_35", "چمدان", "کوله‌پشتی", "سفر"),
        SpyWordPair("pair_36", "دوربین عکاسی", "دوربین فیلم‌برداری", "هنر"),
        SpyWordPair("pair_37", "زعفران", "هل", "ادویه"),
        SpyWordPair("pair_38", "انار", "هندوانه", "میوه"),
        SpyWordPair("pair_39", "گربه", "سگ", "حیوانات"),
        SpyWordPair("pair_40", "آسانسور", "پله‌برقی", "ساختمان")
    )

    val BUILT_IN_BY_ID: Map<String, SpyWordPair> = BUILT_IN_PAIRS.associateBy { it.id }

    fun buildCustomPair(
        index: Int,
        citizenWordFa: String,
        spyWordFa: String,
        categoryFa: String = "سفارشی"
    ): SpyWordPair = SpyWordPair(
        id = "custom_pair_$index",
        citizenWordFa = citizenWordFa.trim(),
        spyWordFa = spyWordFa.trim(),
        categoryFa = categoryFa.trim().ifEmpty { "سفارشی" },
        isCustom = true
    )

    private const val FIELD_SEP: String = "~"

    fun encodeCustomPairs(pairs: List<Pair<String, String>>): String =
        pairs.joinToString("|") { (a, b) ->
            val cleanA = a.replace("|", " ").replace(FIELD_SEP, " ").trim()
            val cleanB = b.replace("|", " ").replace(FIELD_SEP, " ").trim()
            "$cleanA$FIELD_SEP$cleanB"
        }

    fun decodeCustomPairs(raw: String?): List<Pair<String, String>> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("|")
            .mapNotNull { entry ->
                val parts = entry.split(FIELD_SEP)
                if (parts.size < 2) return@mapNotNull null
                val a = parts[0].trim()
                val b = parts[1].trim()
                if (a.isEmpty() || b.isEmpty()) null else a to b
            }
    }
}
