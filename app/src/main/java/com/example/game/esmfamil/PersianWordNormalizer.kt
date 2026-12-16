package com.example.game.esmfamil

import com.example.governance.PlayerId
import java.util.Locale

/**
 * نرمال‌ساز قطعی متن فارسی/انگلیسی، الفبای استاندارد «اسم فامیل» و موتور پیشنهاد امتیاز پایه `{0, 5, 10, 20}`.
 *
 * الفبای استاندارد منتخب (۲۷ حرف رایج و قابل بازی در «اسم فامیل»):
 * `ا، ب، پ، ت، ج، چ، ح، خ، د، ر، ز، س، ش، ص، ط، ع، غ، ف، ق، ک، گ، ل، م، ن، و، ه، ی`
 *
 * حروف نادر و بسیار دشوار در دسته‌بندی‌های متداول (`ث، ذ، ژ، ض، ظ`) عمداً از قرعه‌کشی استاندارد
 * حذف شده‌اند و حروف هم‌ارز (`آ/أ/إ/ٱ -> ا`، `ي/ى/ئ -> ی`، `ك -> ک`، `ة/ۀ -> ه`، `ؤ -> و`)
 * پیش از تطبیق حرف آغازین و تشخیص تکراری بودن یکسان‌سازی می‌شوند.
 */
object PersianWordNormalizer {

    /**
     * ۲۷ حرف منتخب و استاندارد فارسی برای بازی «اسم فامیل».
     * ظرفیت ۲۷ حرفی تضمین می‌کند تا سقف ۲۰ دور بدون تکرار حرف اجرا شود.
     */
    val STANDARD_PERSIAN_ALPHABET: List<String> = listOf(
        "ا", "ب", "پ", "ت", "ج", "چ", "ح", "خ", "د",
        "ر", "ز", "س", "ش", "ص", "ط", "ع", "غ", "ف",
        "ق", "ک", "گ", "ل", "م", "ن", "و", "ه", "ی"
    )

    /**
     * حروف فارسیِ کنار گذاشته‌شده از قرعه‌کشی استاندارد به‌دلیل کمبود واژه در دسته‌های رایج.
     */
    val EXCLUDED_RARE_LETTERS: List<String> = listOf("ث", "ذ", "ژ", "ض", "ظ")

    /**
     * نرمال‌سازی کاملاً قطعی و مستقل از Locale برای مقایسه واژه‌ها و تشخیص حرف آغازین:
     * - یکسان‌سازی ی/ک عربی و فارسی و انواع الف (`آ/أ/إ/ٱ -> ا`) و همزه/ه (`ة/ۀ -> ه`, `ؤ -> و`).
     * - حذف حرکات/اعراب/تشدید عربی و فارسی (`\u064B..\u065F`, `\u0670`, `\u06D6..\u06ED`) و کشیده (`ـ`).
     * - تبدیل نیم‌فاصله (`\u200C`) به فاصله واحد تا «سیب‌زمینی» و «سیب زمینی» یکسان تشخیص داده شوند.
     * - حذف کاراکترهای نامرئی (`\u200B`, `\u200D`, `\uFEFF`)، برش ابتدا/انتها و فشرده‌سازی فاصله‌های متوالی.
     * - کوچک‌سازی حروف لاتین با [Locale.ROOT] جهت پشتیبانی از دسته‌ها و واژه‌های انگلیسی.
     */
    fun normalize(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        var previousWasSpace = true

        for (ch in raw) {
            when {
                isIgnoredDiacriticOrControl(ch) -> Unit
                ch == '\u200C' || ch.isWhitespace() -> {
                    if (!previousWasSpace) {
                        sb.append(' ')
                        previousWasSpace = true
                    }
                }
                else -> {
                    sb.append(canonicalizeChar(ch))
                    previousWasSpace = false
                }
            }
        }

        val end = if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') sb.length - 1 else sb.length
        return sb.substring(0, end).lowercase(Locale.ROOT)
    }

    /**
     * بررسی قطعی آغاز شدن پاسخ با حرف انتخاب‌شده دور (پس از نرمال‌سازی).
     * به‌عنوان نمونه، برای حرف `ا` پاسخ‌های `آبادان`، `ایران` و `  أحمد ` همگی معتبرند.
     */
    fun matchesStartingLetter(rawAnswer: String, roundLetter: String): Boolean {
        val normalizedLetter = normalize(roundLetter)
        if (normalizedLetter.isEmpty()) return false
        val normalizedAnswer = normalize(rawAnswer)
        if (normalizedAnswer.isEmpty()) return false
        return normalizedAnswer.startsWith(normalizedLetter)
    }

    /**
     * محاسبه قطعی امتیازهای پیشنهادی یک دسته‌بندی بر پایه قاعده استاندارد `{0, 5, 10, 20}`:
     * - `0`: پاسخ خالی یا مغایر با حرف آغازین دور.
     * - `5`: پاسخ معتبر که پس از نرمال‌سازی با حداقل یک بازیکن دیگر مشترک (تکراری) است.
     * - `10`: پاسخ معتبر و یکتا در حالی که حداقل یک بازیکن دیگر نیز پاسخ معتبر در همین دسته نوشته است.
     * - `20`: پاسخ معتبر و یکتا در حالی که هیچ بازیکن دیگری پاسخ معتبر در این دسته ننوشته است.
     */
    fun suggestCategoryScores(
        roundLetter: String,
        answersByPlayer: Map<PlayerId, String>
    ): Map<PlayerId, Int> {
        val normalizedValidByPlayer = LinkedHashMap<PlayerId, String?>(answersByPlayer.size)
        val frequency = LinkedHashMap<String, Int>()
        var validPlayerCount = 0

        for ((playerId, rawAnswer) in answersByPlayer) {
            if (matchesStartingLetter(rawAnswer, roundLetter)) {
                val norm = normalize(rawAnswer)
                normalizedValidByPlayer[playerId] = norm
                frequency[norm] = (frequency[norm] ?: 0) + 1
                validPlayerCount += 1
            } else {
                normalizedValidByPlayer[playerId] = null
            }
        }

        val suggestions = LinkedHashMap<PlayerId, Int>(answersByPlayer.size)
        for ((playerId, normalizedValid) in normalizedValidByPlayer) {
            val score = when {
                normalizedValid == null -> EsmFamilConstants.SCORE_INVALID
                (frequency[normalizedValid] ?: 0) >= 2 -> EsmFamilConstants.SCORE_DUPLICATE
                validPlayerCount == 1 -> EsmFamilConstants.SCORE_SOLO_UNIQUE
                else -> EsmFamilConstants.SCORE_UNIQUE
            }
            suggestions[playerId] = score
        }
        return suggestions
    }

    private fun isIgnoredDiacriticOrControl(ch: Char): Boolean {
        val code = ch.code
        return ch == '\u0640' || // Tatweel (کشیده)
            ch == '\u200B' || // Zero-width space
            ch == '\u200D' || // Zero-width joiner
            ch == '\uFEFF' || // BOM
            code in 0x064B..0x065F || // Arabic/Persian harakat & tashdid
            code == 0x0670 || // Superscript alef
            code in 0x06D6..0x06ED // Quranic/extended diacritics
    }

    private fun canonicalizeChar(ch: Char): Char = when (ch) {
        '\u064A', // Arabic Yeh ي
        '\u0649', // Alef Maksura ى
        '\u0626'  // Yeh with Hamza ئ
        -> '\u06CC' // Persian Yeh ی

        '\u0643', // Arabic Kaf ك
        '\u06AA'  // Swash Kaf
        -> '\u06A9' // Persian Kaf ک

        '\u0622', // Alef with Madda آ
        '\u0623', // Alef with Hamza above أ
        '\u0625', // Alef with Hamza below إ
        '\u0671'  // Alef Wasla ٱ
        -> '\u0627' // Alef ا

        '\u0629', // Teh Marbuta ة
        '\u06C0', // Heh with Yeh above ۀ
        '\u06C1'  // Heh Goal ہ
        -> '\u0647' // Heh ه

        '\u0624'  // Waw with Hamza ؤ
        -> '\u0648' // Waw و

        else -> ch
    }
}
