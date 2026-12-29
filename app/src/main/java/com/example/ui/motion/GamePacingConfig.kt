package com.example.ui.motion

import com.example.domain.model.GameAnimationSpeed

/**
 * پیکربندی سراسری ریتم بازی، انیمیشن‌ها و مکث ربات‌ها در کل برنامه (Phase 51).
 *
 * مقداردهی‌ها به‌گونه‌ای تنظیم شده‌اند که حتی روی سرعت «متعادل» تمام حرکت‌های تاس،
 * پرش مهره‌ها، بالا رفتن از پله، سر خوردن از مار و چرخش کارت‌ها کاملاً خوانا و خوش‌ریتم باشند.
 * در تست‌های واحد می‌توان از [instantForTests] = `true` برای اجرای آنی و قطعی استفاده کرد.
 */
object GamePacingConfig {

    const val MIN_SPEED_PERCENT: Int = 15
    const val MAX_SPEED_PERCENT: Int = 200
    const val DEFAULT_SPEED_PERCENT: Int = 50

    /**
     * پنج پیش‌تنظیم خوانا از بسیار آرام (۱۵٪) تا سریع (۲۰۰٪).
     */
    val SPEED_PRESETS: List<Pair<Int, String>> = listOf(
        15 to "بسیار آرام",
        30 to "خیلی آرام",
        50 to "آرام",
        100 to "متعادل",
        200 to "سریع"
    )

    /**
     * پرچم مخصوص تست‌های واحد/Robolectric جهت حذف تاخیرهای انیمیشن UI.
     */
    @Volatile
    var instantForTests: Boolean = false

    /**
     * درصد سرعت سراسری انتخابی کاربر (`15..200`). وقتی `null` باشد، مقدار پایهٔ enum مستقیماً استفاده می‌شود
     * تا تمام قراردادهای تست واحد موجود بدون تغییر باقی بمانند.
     */
    @Volatile
    var globalSpeedPercent: Int? = null

    fun clampSpeedPercent(percent: Int): Int =
        percent.coerceIn(MIN_SPEED_PERCENT, MAX_SPEED_PERCENT)

    /**
     * ضریب کشش زمانی نسبت به سرعت متعادل ۱۰۰٪ (مثلاً ۱۵٪ → ۶٫۶۷×، ۵۰٪ → ۲×، ۲۰۰٪ → ۰٫۵×).
     * بدون سقف پنهان تا حالت بسیار آرام واقعاً آرام و خوانا اجرا شود.
     */
    fun timeStretchFactor(percent: Int): Float =
        100f / clampSpeedPercent(percent).toFloat()

    fun speedPresetLabelFa(percent: Int): String {
        val clamped = clampSpeedPercent(percent)
        return when {
            clamped <= 20 -> "بسیار آرام"
            clamped <= 38 -> "خیلی آرام"
            clamped <= 69 -> "آرام"
            clamped <= 139 -> "متعادل"
            else -> "سریع"
        }
    }

    private fun resolveMs(baseNormalMs: Long, fallbackByEnum: Long): Long {
        if (instantForTests) return 0L
        val pct = globalSpeedPercent ?: return fallbackByEnum
        return (baseNormalMs * timeStretchFactor(pct)).toLong().coerceAtLeast(1L)
    }

    private fun resolveIntMs(baseNormalMs: Int, fallbackByEnum: Int): Int {
        if (instantForTests) return 0
        val pct = globalSpeedPercent ?: return fallbackByEnum
        return (baseNormalMs * timeStretchFactor(pct)).toInt().coerceAtLeast(1)
    }

    fun scaleDurationMs(baseMs: Int, speedPercent: Int? = globalSpeedPercent): Int {
        if (instantForTests) return 0
        val pct = speedPercent ?: return baseMs.coerceAtLeast(1)
        return (baseMs * timeStretchFactor(pct)).toInt().coerceAtLeast(80)
    }

    fun scaleDelayMs(baseMs: Long, speedPercent: Int? = globalSpeedPercent): Long {
        if (instantForTests) return 0L
        val pct = speedPercent ?: return baseMs.coerceAtLeast(1L)
        return (baseMs * timeStretchFactor(pct)).toLong().coerceAtLeast(1L)
    }

    /**
     * پروفایل کامل زمان‌بندی بر اساس تنظیم سرعت فعلی کاربر.
     */
    data class Profile(
        val speed: GameAnimationSpeed,
        val botBaseThinkDelayMs: Long,
        val botPostActionPauseMs: Long,
        val diceRollDurationMs: Int,
        val diceSettleHoldMs: Long,
        val pawnHopPerTileMs: Int,
        val ladderClimbMs: Int,
        val snakeSlideMs: Int,
        val cardFlyMs: Int,
        val trickTablePauseMs: Long,
        val trickSweepMs: Int,
        val boardSpecialCuePauseMs: Long,
        val captureArcMs: Int
    )

    fun forSpeed(speed: GameAnimationSpeed): Profile = Profile(
        speed = speed,
        botBaseThinkDelayMs = botBaseThinkDelayMs(speed),
        botPostActionPauseMs = botPostActionPauseMs(speed),
        diceRollDurationMs = diceRollDurationMs(speed),
        diceSettleHoldMs = diceSettleHoldMs(),
        pawnHopPerTileMs = pawnHopPerTileMs(speed),
        ladderClimbMs = ladderClimbMs(speed),
        snakeSlideMs = snakeSlideMs(speed),
        cardFlyMs = cardFlyMs(speed),
        trickTablePauseMs = trickTablePauseMs(),
        trickSweepMs = trickSweepMs(),
        boardSpecialCuePauseMs = boardSpecialCuePauseMs(),
        captureArcMs = captureArcMs(speed)
    )

    fun botBaseThinkDelayMs(speed: GameAnimationSpeed): Long = resolveMs(
        baseNormalMs = 1_100L,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 1_600L
            GameAnimationSpeed.NORMAL -> 1_100L
            GameAnimationSpeed.FAST -> 720L
        }
    )

    fun botPostActionPauseMs(speed: GameAnimationSpeed): Long = resolveMs(
        baseNormalMs = 1_250L,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 1_900L
            GameAnimationSpeed.NORMAL -> 1_250L
            GameAnimationSpeed.FAST -> 850L
        }
    )

    fun diceRollDurationMs(speed: GameAnimationSpeed): Int = resolveIntMs(
        baseNormalMs = 950,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 1_300
            GameAnimationSpeed.NORMAL -> 950
            GameAnimationSpeed.FAST -> 680
        }
    )

    fun diceSettleHoldMs(): Long = resolveMs(baseNormalMs = 750L, fallbackByEnum = 750L)

    fun pawnHopPerTileMs(speed: GameAnimationSpeed): Int = resolveIntMs(
        baseNormalMs = 250,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 350
            GameAnimationSpeed.NORMAL -> 250
            GameAnimationSpeed.FAST -> 175
        }
    )

    fun ladderClimbMs(speed: GameAnimationSpeed): Int = resolveIntMs(
        baseNormalMs = 1_000,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 1_450
            GameAnimationSpeed.NORMAL -> 1_000
            GameAnimationSpeed.FAST -> 680
        }
    )

    fun snakeSlideMs(speed: GameAnimationSpeed): Int = resolveIntMs(
        baseNormalMs = 1_100,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 1_600
            GameAnimationSpeed.NORMAL -> 1_100
            GameAnimationSpeed.FAST -> 750
        }
    )

    fun cardFlyMs(speed: GameAnimationSpeed): Int = resolveIntMs(
        baseNormalMs = 560,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 820
            GameAnimationSpeed.NORMAL -> 560
            GameAnimationSpeed.FAST -> 380
        }
    )

    fun trickTablePauseMs(): Long = resolveMs(baseNormalMs = 1_350L, fallbackByEnum = 1_350L)

    fun trickSweepMs(): Int = resolveIntMs(baseNormalMs = 750, fallbackByEnum = 750)

    /**
     * مکث کوتاه و هیجان‌انگیز پیش از بالا رفتن از پله یا لرزش روی سر مار.
     */
    fun boardSpecialCuePauseMs(): Long = resolveMs(baseNormalMs = 650L, fallbackByEnum = 650L)

    /**
     * زمان پرواز کمانی مهره زده‌شده به حیاط شروع در منچ.
     */
    fun captureArcMs(speed: GameAnimationSpeed): Int = resolveIntMs(
        baseNormalMs = 750,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 1_100
            GameAnimationSpeed.NORMAL -> 750
            GameAnimationSpeed.FAST -> 520
        }
    )

    /**
     * زمان مکث ربات پس از انداختن کارت معمولی (هم‌راستا با بازی‌های کارتی).
     */
    fun botDelayAfterDropMs(speed: GameAnimationSpeed): Long =
        botBaseThinkDelayMs(speed) + botPostActionPauseMs(speed)

    /**
     * زمان مکث ربات پس از جمع کردن کارت/تصاحب روی میز.
     */
    fun botDelayAfterCaptureMs(speed: GameAnimationSpeed): Long = resolveMs(
        baseNormalMs = 2_900L,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 4_400L
            GameAnimationSpeed.NORMAL -> 2_900L
            GameAnimationSpeed.FAST -> 2_000L
        }
    )

    /**
     * زمان مکث ربات پس از پخش دست جدید.
     */
    fun botDelayAfterWaveDealMs(speed: GameAnimationSpeed): Long = resolveMs(
        baseNormalMs = 3_000L,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 4_600L
            GameAnimationSpeed.NORMAL -> 3_000L
            GameAnimationSpeed.FAST -> 2_100L
        }
    )

    /**
     * زمان‌بندی ربات حکم با حفظ کامل ترتیب و دقت قراردادهای فاز ۲۷.
     */
    fun hokmDelayAfterEventMs(
        speed: GameAnimationSpeed,
        isTrumpSelection: Boolean,
        previousMoveCompletedTrick: Boolean
    ): Long {
        if (instantForTests) return 0L
        return when {
            previousMoveCompletedTrick -> resolveMs(
                baseNormalMs = 2_800L,
                fallbackByEnum = when (speed) {
                    GameAnimationSpeed.SLOW -> 4_200L
                    GameAnimationSpeed.NORMAL -> 2_800L
                    GameAnimationSpeed.FAST -> 1_900L
                }
            )
            isTrumpSelection -> resolveMs(
                baseNormalMs = 2_300L,
                fallbackByEnum = when (speed) {
                    GameAnimationSpeed.SLOW -> 3_400L
                    GameAnimationSpeed.NORMAL -> 2_300L
                    GameAnimationSpeed.FAST -> 1_550L
                }
            )
            else -> resolveMs(
                baseNormalMs = 2_000L,
                fallbackByEnum = when (speed) {
                    GameAnimationSpeed.SLOW -> 3_000L
                    GameAnimationSpeed.NORMAL -> 2_000L
                    GameAnimationSpeed.FAST -> 1_350L
                }
            )
        }
    }

    /**
     * زمان مکث پیش از جمع شدن دست در بازی‌های کارتی (حکم و چهاربرگ).
     */
    fun trickRevealAndSweepTotalMs(): Int =
        if (instantForTests) 0 else trickTablePauseMs().toInt() + trickSweepMs()

    /**
     * نمایش کارت شانس/خزانه در مونوپولی پس از فرود کامل مهره.
     */
    fun chanceCardDisplayMs(speed: GameAnimationSpeed): Long = resolveMs(
        baseNormalMs = 1_850L,
        fallbackByEnum = when (speed) {
            GameAnimationSpeed.SLOW -> 2_600L
            GameAnimationSpeed.NORMAL -> 1_850L
            GameAnimationSpeed.FAST -> 1_300L
        }
    )

    /**
     * تاخیر ربات منچ پیش از تاس ریختن (با در نظر گرفتن حرکت قبلی مهره در صورت نیاز).
     */
    fun menschDelayBeforeRollMs(speed: GameAnimationSpeed): Long =
        botBaseThinkDelayMs(speed)

    /**
     * تاخیر ربات منچ پیش از انتخاب مهره، پس از پایان چرخش و مکث تاس.
     */
    fun menschDelayBeforeMoveMs(speed: GameAnimationSpeed): Long =
        diceRollDurationMs(speed).toLong() + diceSettleHoldMs() + botPostActionPauseMs(speed)
}
