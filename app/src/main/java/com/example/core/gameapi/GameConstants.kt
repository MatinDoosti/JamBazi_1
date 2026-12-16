package com.example.core.gameapi

/**
 * ثابت‌های بنیادی قرارداد ماژولار «جمع‌بازی».
 * مقادیر این فایل با تصمیم‌های نهایی معماری فاز ۰ هم‌تراز هستند.
 */
object GameConstants {
    /** سقف سراسری ظرفیت هر اتاق شامل سازنده اتاق و هماهنگ‌کننده فنی */
    const val ROOM_MAX_PLAYERS: Int = 12

    /** حداقل تعداد مجاز بازیکن برای هر بازی دورهمی */
    const val GAME_MIN_PLAYERS: Int = 2

    /** نسخه فعلی قرارداد پایه میان هسته و پلاگین‌های بازی */
    const val CORE_PLUGIN_CONTRACT_VERSION: Int = 1

    /** الگوی شناسه یکتا و فنی هر بازی (فقط حروف کوچک انگلیسی، رقم و زیرخط) */
    val GAME_ID_REGEX: Regex = Regex("^[a-z][a-z0-9_]{1,47}$")
}
