package com.example.core.util

/**
 * ابزار تبدیل اعداد به ارقام فارسی (۰ تا ۹) جهت نمایش یکدست در سراسر رابط کاربری «جمع‌بازی».
 */
object PersianDigits {
    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun format(number: Int): String = toPersianDigits(number.toString())

    fun toPersianDigits(input: String): String {
        if (input.isEmpty()) return input
        val builder = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> builder.append(PERSIAN_DIGITS[ch - '0'])
                in '\u0660'..'\u0669' -> builder.append(PERSIAN_DIGITS[ch - '\u0660'])
                else -> builder.append(ch)
            }
        }
        return builder.toString()
    }

    fun formatPlayerRange(minPlayers: Int, maxPlayers: Int): String {
        return if (minPlayers == maxPlayers) {
            "${format(minPlayers)} نفر"
        } else {
            "${format(minPlayers)} تا ${format(maxPlayers)} نفر"
        }
    }
}
