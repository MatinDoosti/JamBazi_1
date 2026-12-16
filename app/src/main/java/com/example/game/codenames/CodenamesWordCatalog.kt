package com.example.game.codenames

import com.example.game.esmfamil.PersianWordNormalizer
import com.example.security.SecurityRandom

/**
 * فهرست رسمی و غنی واژگان فارسی بازی «کدنیمز» (حداقل ۲۲۰ واژه تک‌کلمه‌ای استاندارد بدون فاصله)
 * به همراه ابزارهای مدیریت کلمات سفارشی و نرمال‌سازی بدون تکرار.
 */
object CodenamesWordCatalog {

    const val REQUIRED_BOARD_WORDS: Int = 25

    val BUILT_IN_WORDS_FA: List<String> = listOf(
        // طبیعت و جغرافیا
        "آتش", "آب", "باد", "باران", "برف", "ابری", "طوفان", "رعد", "خورشید", "ماه",
        "ستاره", "کهکشان", "دریا", "اقیانوس", "رودخانه", "چشمه", "آبشار", "جنگل", "درخت", "برگ",
        "ریشه", "شکوفه", "گل", "کویر", "کوه", "قله", "آتشفشان", "غار", "جزیره", "ساحل",
        "موج", "صخره", "خاک", "طلا", "نقره", "الماس", "آهن", "سنگ", "یخ", "مه",
        // حیوانات
        "شیر", "ببر", "گرگ", "روباه", "عقاب", "شاهین", "کبوتر", "جغد", "طوطی", "کلاغ",
        "نهنگ", "کوسه", "دلفین", "ماهی", "هشت‌پا", "مار", "لاک‌پشت", "اسب", "آهو", "فیل",
        "زرافه", "میمون", "پروانه", "زنبور", "مورچه", "عنکبوت", "خرس", "پنگوئن", "شتر", "قو",
        // خوراکی و نوشیدنی
        "سیب", "انار", "پرتقال", "موز", "انگور", "هندوانه", "گیلاس", "لیمو", "خرما", "پسته",
        "بادام", "گردو", "نان", "پنیر", "عسل", "شیرینی", "کیک", "بستنی", "شکلات", "قهوه",
        "چای", "شربت", "زعفران", "فلفل", "نمک", "شکر", "سیر", "پیاز", "قارچ", "زیتون",
        // اشیا و ابزار روزمره
        "کلید", "قفل", "آینه", "شمع", "فانوس", "ساعت", "قطب‌نما", "ذربین", "تلسکوپ", "دوربین",
        "چتر", "کلاه", "عینک", "کفش", "کمربند", "دکمه", "سوزن", "نخ", "قیچی", "چکش",
        "اره", "طناب", "زنجیر", "کیف", "چمدان", "صندوق", "کارت", "پاکت", "تمبر", "نامه",
        "قلم", "مداد", "دفتر", "کتاب", "کاغذ", "نقشه", "پرچم", "سکه", "اسکناس", "کیسه",
        "فنجان", "لیوان", "چنگال", "بشقاب", "دیگ", "قاشق", "ترازو", "جارو", "فرش", "پرده",
        "بالش", "تخت", "صندلی", "میز", "پنجره", "در", "پله", "بام", "دیوار", "چراغ",
        // علم، فضا و فناوری
        "ربات", "موشک", "ماهواره", "سیاره", "مریخ", "کیهان", "شهاب", "آهنربا", "برق", "باتری",
        "لامپ", "رادیو", "آنتن", "تلفن", "رایانه", "کیبورد", "رمز", "کد", "شبکه", "داده",
        "میکروسکوپ", "اتم", "مولکول", "انرژی", "لیزر", "رادار", "موتور", "چرخ", "دنده", "فنر",
        // مکان‌ها و شهر
        "مدرسه", "دانشگاه", "کتابخانه", "موزه", "بیمارستان", "داروخانه", "فرودگاه", "بندر", "ایستگاه", "مترو",
        "بازار", "بانک", "هتل", "رستوران", "کافه", "سینما", "تئاتر", "ورزشگاه", "پارک", "باغ",
        "قصر", "قلعه", "برج", "پل", "تونل", "میدان", "کوچه", "پاساژ", "آزمایشگاه", "کارخانه",
        // حمل‌ونقل
        "قطار", "هواپیما", "بالگرد", "کشتی", "قایق", "زیردریایی", "اتوبوس", "دوچرخه", "موتورسیکلت", "تراکتور",
        // نقش‌ها، مشاغل و مفاهیم
        "پادشاه", "ملکه", "شوالیه", "جاسوس", "کارآگاه", "پلیس", "دزد", "خلبان", "ملوان", "فضانورد",
        "پزشک", "پرستار", "مهندس", "معمار", "نقاش", "نویسنده", "شاعر", "موسیقی", "ساز", "گیتار",
        "پیانو", "ویولن", "طبل", "تاج", "شمشیر", "سپر", "کمان", "تیر", "نیزه", "پرواز",
        "سایه", "نور", "رنگ", "صدا", "سکوت", "خواب", "رویا", "راز", "معما", "امید",
        "شادی", "خطر", "سرعت", "زمان", "تاریخ", "آینده", "گذشته", "شانس", "مسابقه", "جایزه",
        "تله", "پناهگاه", "ردپا", "مهر", "امضا", "سند", "پیمان", "اتحاد", "پیروزی", "معجزه"
    )

    fun decodeCustomWords(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n', ',', '،', '|', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { PersianWordNormalizer.normalize(it) }
    }

    fun encodeCustomWords(words: List<String>): String =
        words.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { PersianWordNormalizer.normalize(it) }
            .joinToString("|")

    fun validateSingleWord(rawWord: String): String? {
        val trimmed = rawWord.trim()
        if (trimmed.length < 2) return "واژه باید حداقل ۲ حرف داشته باشد."
        if (trimmed.any { it.isWhitespace() }) return "هر کارت «کدنیمز» باید یک کلمه بدون فاصله باشد."
        if (trimmed.length > 24) return "طول واژه نباید بیشتر از ۲۴ حرف باشد."
        return null
    }

    /**
     * ساخت مخزن یکتای واژگان شامل کلمات سفارشی معتبر و واژگان پایه (بدون تکرار پس از نرمال‌سازی).
     */
    fun buildWordPool(customWords: List<String>): List<String> {
        val seenNorm = HashSet<String>()
        val result = ArrayList<String>(BUILT_IN_WORDS_FA.size + customWords.size)
        for (word in customWords) {
            val trimmed = word.trim()
            if (validateSingleWord(trimmed) != null) continue
            val norm = PersianWordNormalizer.normalize(trimmed)
            if (norm.isNotEmpty() && seenNorm.add(norm)) {
                result += trimmed
            }
        }
        for (word in BUILT_IN_WORDS_FA) {
            val trimmed = word.trim()
            val norm = PersianWordNormalizer.normalize(trimmed)
            if (norm.isNotEmpty() && seenNorm.add(norm)) {
                result += trimmed
            }
        }
        return result
    }

    /**
     * انتخاب ۲۵ واژه یکتا به‌صورت امن (با Fisher–Yates روی [SecurityRandom] در سمت پخش‌کننده).
     */
    fun pickBoardWords(
        customWords: List<String>,
        usedNormalizedWords: Set<String>,
        random: SecurityRandom
    ): List<String> {
        val allPool = buildWordPool(customWords)
        val unused = allPool.filter { PersianWordNormalizer.normalize(it) !in usedNormalizedWords }
        val source = if (unused.size >= REQUIRED_BOARD_WORDS) unused else allPool
        val mutable = source.toMutableList()
        for (i in mutable.lastIndex downTo 1) {
            val j = nextInt(random, i + 1)
            val tmp = mutable[i]
            mutable[i] = mutable[j]
            mutable[j] = tmp
        }
        return mutable.take(REQUIRED_BOARD_WORDS)
    }

    internal fun nextInt(random: SecurityRandom, bound: Int): Int {
        require(bound > 0) { "bound must be > 0" }
        val limit = Int.MAX_VALUE - (Int.MAX_VALUE % bound)
        while (true) {
            val b = random.nextBytes(4)
            val v = ((b[0].toInt() and 0x7F) shl 24) or
                ((b[1].toInt() and 0xFF) shl 16) or
                ((b[2].toInt() and 0xFF) shl 8) or
                (b[3].toInt() and 0xFF)
            if (v < limit) return v % bound
        }
    }
}
