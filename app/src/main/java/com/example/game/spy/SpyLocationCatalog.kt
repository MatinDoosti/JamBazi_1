package com.example.game.spy

/**
 * یک مکان قابل بازی در «جاسوس» همراه با دسته‌بندی و نقش‌های موضوعی فارسی (برای حالت کلاسیک).
 */
data class SpyLocation(
    val id: String,
    val nameFa: String,
    val categoryFa: String,
    val rolesFa: List<String>,
    val isCustom: Boolean = false
) {
    init {
        require(id.isNotBlank()) { "Location id must not be blank" }
        require(nameFa.isNotBlank()) { "Location nameFa must not be blank" }
        require(categoryFa.isNotBlank()) { "Location categoryFa must not be blank" }
        require(rolesFa.isNotEmpty()) { "Location must have at least one role" }
    }
}

/**
 * کاتالوگ غنی ۳۲ مکان منتخب فارسی برای بازی «جاسوس» (با ۶ تا ۸ نقش موضوعی برای هر مکان)
 * به همراه سازنده مکان‌های سفارشی بازیکنان.
 */
object SpyLocationCatalog {

    val DEFAULT_CUSTOM_ROLES_FA: List<String> = listOf(
        "مسئول مکان",
        "مهمان ویژه",
        "کارمند باتجربه",
        "بازدیدکننده",
        "تازه‌وارد",
        "نگهبان",
        "مشتری دائمی"
    )

    val BUILT_IN_LOCATIONS: List<SpyLocation> = listOf(
        SpyLocation(
            id = "hospital",
            nameFa = "بیمارستان",
            categoryFa = "درمانی",
            rolesFa = listOf("پزشک", "پرستار", "بیمار", "جراح", "داروساز", "نگهبان", "پذیرش", "تکنسین آزمایشگاه")
        ),
        SpyLocation(
            id = "airport",
            nameFa = "فرودگاه",
            categoryFa = "حمل‌ونقل",
            rolesFa = listOf("خلبان", "مهماندار", "مسافر", "مأمور گمرک", "کنترلر پرواز", "مأمور امنیت", "باربر")
        ),
        SpyLocation(
            id = "school",
            nameFa = "مدرسه",
            categoryFa = "آموزشی",
            rolesFa = listOf("معلم", "دانش‌آموز", "مدیر", "ناظم", "سرایدار", "مشاور", "کتابدار")
        ),
        SpyLocation(
            id = "restaurant",
            nameFa = "رستوران",
            categoryFa = "تفریحی",
            rolesFa = listOf("سرآشپز", "گارسون", "مشتری", "صندوقدار", "ظرف‌شور", "مدیر سالن", "منتقد غذا")
        ),
        SpyLocation(
            id = "bank",
            nameFa = "بانک",
            categoryFa = "خدمات",
            rolesFa = listOf("رئیس شعبه", "تحویلدار", "مشتری", "نگهبان", "کارشناس وام", "حسابرس", "مأمور حمل پول")
        ),
        SpyLocation(
            id = "metro",
            nameFa = "مترو",
            categoryFa = "حمل‌ونقل",
            rolesFa = listOf("راننده قطار", "مسافر", "مأمور بلیت", "نگهبان ایستگاه", "دستفروش", "تکنسین تعمیرات")
        ),
        SpyLocation(
            id = "cinema",
            nameFa = "سینما",
            categoryFa = "فرهنگی",
            rolesFa = listOf("اپراتور آپارات", "تماشاگر", "بلیت‌فروش", "فروشنده پاپ‌کورن", "کنترلچی", "منتقد فیلم")
        ),
        SpyLocation(
            id = "stadium",
            nameFa = "استادیوم",
            categoryFa = "ورزشی",
            rolesFa = listOf("بازیکن", "داور", "مربی", "تماشاگر", "گزارشگر", "عکاس ورزشی", "پزشک تیم")
        ),
        SpyLocation(
            id = "university",
            nameFa = "دانشگاه",
            categoryFa = "آموزشی",
            rolesFa = listOf("استاد", "دانشجو", "رئیس دانشکده", "پژوهشگر", "مسئول آموزش", "نگهبان در", "مسئول بوفه")
        ),
        SpyLocation(
            id = "train",
            nameFa = "قطار",
            categoryFa = "حمل‌ونقل",
            rolesFa = listOf("لوکوموتیوران", "رئیس قطار", "مسافر", "مهماندار کوپه", "آشپز واگن رستوران", "بلیت‌چک‌کن")
        ),
        SpyLocation(
            id = "hotel",
            nameFa = "هتل",
            categoryFa = "اقامتی",
            rolesFa = listOf("مدیر هتل", "مسئول پذیرش", "مسافر", "خدمتکار اتاق", "باربر", "سرآشپز", "نگهبان لابی")
        ),
        SpyLocation(
            id = "beach",
            nameFa = "ساحل",
            categoryFa = "طبیعت",
            rolesFa = listOf("نجات‌غریق", "شناگر", "فروشنده بستنی", "عکاس ساحلی", "قایق‌ران", "موج‌سوار")
        ),
        SpyLocation(
            id = "amusement_park",
            nameFa = "پارک تفریحی",
            categoryFa = "تفریحی",
            rolesFa = listOf("اپراتور ترن‌هوایی", "بازدیدکننده", "فروشنده بلیت", "دلقک", "فروشنده پشمک", "مسئول ایمنی")
        ),
        SpyLocation(
            id = "museum",
            nameFa = "موزه",
            categoryFa = "فرهنگی",
            rolesFa = listOf("راهنمای تور", "بازدیدکننده", "باستان‌شناس", "نگهبان تالار", "مرمت‌کار آثار", "مدیر موزه")
        ),
        SpyLocation(
            id = "library",
            nameFa = "کتابخانه",
            categoryFa = "فرهنگی",
            rolesFa = listOf("کتابدار", "پژوهشگر", "دانش‌آموز", "مسئول آرشیو", "نویسنده", "مرمت‌کار کتاب")
        ),
        SpyLocation(
            id = "barbershop",
            nameFa = "آرایشگاه",
            categoryFa = "خدمات",
            rolesFa = listOf("آرایشگر", "مشتری", "شاگرد آرایشگاه", "صندوقدار", "متخصص رنگ مو", "فروشنده لوازم")
        ),
        SpyLocation(
            id = "gym",
            nameFa = "باشگاه ورزشی",
            categoryFa = "ورزشی",
            rolesFa = listOf("مربی بدنسازی", "ورزشکار", "پذیرش باشگاه", "متخصص تغذیه", "فیزیوتراپیست", "مسئول بوفه")
        ),
        SpyLocation(
            id = "gas_station",
            nameFa = "پمپ بنزین",
            categoryFa = "خدمات",
            rolesFa = listOf("متصدی پمپ", "راننده", "صندوقدار", "مکانیک تعویض روغن", "راننده تانکر", "مدیر جایگاه")
        ),
        SpyLocation(
            id = "supermarket",
            nameFa = "فروشگاه بزرگ",
            categoryFa = "خرید",
            rolesFa = listOf("صندوقدار", "خریدار", "چیدمان‌کار قفسه", "قصاب", "نگهبان", "مدیر فروشگاه")
        ),
        SpyLocation(
            id = "pharmacy",
            nameFa = "داروخانه",
            categoryFa = "درمانی",
            rolesFa = listOf("دکتر داروساز", "نسخه‌پیچ", "بیمار", "ویزیتور دارو", "صندوقدار", "مشاور پوست")
        ),
        SpyLocation(
            id = "fire_station",
            nameFa = "ایستگاه آتش‌نشانی",
            categoryFa = "امدادی",
            rolesFa = listOf("فرمانده ایستگاه", "آتش‌نشان", "راننده خودرو اطفا", "اپراتور ۱۲۵", "امدادگر", "مکانیک تجهیزات")
        ),
        SpyLocation(
            id = "zoo",
            nameFa = "باغ‌وحش",
            categoryFa = "تفریحی",
            rolesFa = listOf("مراقب حیوانات", "دامپزشک", "بازدیدکننده", "راهنما", "عکاس حیات‌وحش", "فروشنده بلیت")
        ),
        SpyLocation(
            id = "factory",
            nameFa = "کارخانه",
            categoryFa = "صنعتی",
            rolesFa = listOf("مهندس تولید", "کارگر خط", "بازرس کیفیت", "مدیر کارخانه", "راننده لیفتراک", "انباردار")
        ),
        SpyLocation(
            id = "cruise_ship",
            nameFa = "کشتی کروز",
            categoryFa = "حمل‌ونقل",
            rolesFa = listOf("ناخدا", "ملوان", "مسافر", "سرآشپز کشتی", "پزشک کشتی", "نوازنده سالن", "مهماندار")
        ),
        SpyLocation(
            id = "space_station",
            nameFa = "ایستگاه فضایی",
            categoryFa = "علمی",
            rolesFa = listOf("فرمانده مأموریت", "فضانورد", "مهندس پرواز", "دانشمند آزمایشگاه", "پزشک فضا", "متخصص ارتباطات")
        ),
        SpyLocation(
            id = "submarine",
            nameFa = "زیردریایی",
            categoryFa = "دریایی",
            rolesFa = listOf("کاپیتان", "اپراتور سونار", "مهندس موتور", "ناوبر", "آشپز زیردریایی", "ملوان", "پزشک")
        ),
        SpyLocation(
            id = "circus",
            nameFa = "سیرک",
            categoryFa = "تفریحی",
            rolesFa = listOf("دلقک", "آکروبات‌باز", "شعبده‌باز", "مدیر برنامه", "تماشاگر", "نوازنده", "مسئول نور")
        ),
        SpyLocation(
            id = "courthouse",
            nameFa = "دادگاه",
            categoryFa = "حقوقی",
            rolesFa = listOf("قاضی", "وکیل مدافع", "دادستان", "متهم", "شاهد", "منشی دادگاه", "مأمور انتظامات")
        ),
        SpyLocation(
            id = "wedding_hall",
            nameFa = "تالار عروسی",
            categoryFa = "مراسم",
            rolesFa = listOf("عروس و داماد", "مهمان", "عکاس و فیلم‌بردار", "نوازنده", "مدیر تالار", "پذیرایی‌کننده", "گل‌آرا")
        ),
        SpyLocation(
            id = "mountain_camp",
            nameFa = "کمپ کوهنوردی",
            categoryFa = "طبیعت",
            rolesFa = listOf("سرپرست تیم", "کوهنورد", "راهنمای محلی", "امدادگر کوهستان", "عکاس طبیعت", "آشپز کمپ")
        ),
        SpyLocation(
            id = "theater",
            nameFa = "تئاتر",
            categoryFa = "فرهنگی",
            rolesFa = listOf("بازیگر", "کارگردان", "تماشاگر", "طراح صحنه", "مسئول نور و صدا", "گریمور")
        ),
        SpyLocation(
            id = "bakery",
            nameFa = "نانوایی",
            categoryFa = "خدمات",
            rolesFa = listOf("شاطر", "خمیرگیر", "مشتری", "نان‌درآر", "صندوقدار", "تأمین‌کننده آرد")
        )
    )

    val BUILT_IN_BY_ID: Map<String, SpyLocation> = BUILT_IN_LOCATIONS.associateBy { it.id }

    fun buildCustomLocation(index: Int, nameFa: String): SpyLocation = SpyLocation(
        id = "custom_$index",
        nameFa = nameFa.trim(),
        categoryFa = "سفارشی",
        rolesFa = DEFAULT_CUSTOM_ROLES_FA,
        isCustom = true
    )
}
