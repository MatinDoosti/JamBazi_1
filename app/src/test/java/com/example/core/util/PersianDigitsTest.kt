package com.example.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianDigitsTest {

    @Test
    fun format_convertsZeroPositiveAndNegativeNumbers() {
        assertEquals("۰", PersianDigits.format(0))
        assertEquals("۱۲", PersianDigits.format(12))
        assertEquals("۲۰۴۸", PersianDigits.format(2048))
        assertEquals("-۷", PersianDigits.format(-7))
    }

    @Test
    fun toPersianDigits_replacesOnlyAsciiDigits() {
        assertEquals("فاز ۱ — نسخه ۰٫۱٫۰", PersianDigits.toPersianDigits("فاز 1 — نسخه 0٫1٫0"))
        assertEquals("۱۲ بازیکن", PersianDigits.toPersianDigits("12 بازیکن"))
    }

    @Test
    fun formatPlayerRange_formatsSingleCountAndRange() {
        assertEquals("۴ نفر", PersianDigits.formatPlayerRange(4, 4))
        assertEquals("۲ تا ۱۲ نفر", PersianDigits.formatPlayerRange(2, 12))
    }
}
