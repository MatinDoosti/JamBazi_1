package com.example.domain.model

import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.AppThemeMode

enum class GameAnimationSpeed(
    val wireCode: String,
    val titleFa: String,
    val durationMultiplier: Float
) {
    SLOW("SLOW", "آرام", 1.80f),
    NORMAL("NORMAL", "متعادل", 1.15f),
    FAST("FAST", "سریع", 0.80f);

    fun scaleDurationMs(baseMs: Int): Int {
        if (GamePacingConfig.instantForTests) return 0
        val pct = GamePacingConfig.globalSpeedPercent
        return if (pct != null) {
            (baseMs * GamePacingConfig.timeStretchFactor(pct)).toInt().coerceAtLeast(80)
        } else {
            (baseMs * durationMultiplier).toInt().coerceAtLeast(80)
        }
    }

    fun toDefaultPercent(): Int = when (this) {
        SLOW -> 50
        NORMAL -> 100
        FAST -> 200
    }

    fun botDelayAfterDropMs(): Long = GamePacingConfig.botDelayAfterDropMs(this)

    fun botDelayAfterCaptureMs(): Long = GamePacingConfig.botDelayAfterCaptureMs(this)

    fun botDelayAfterWaveDealMs(): Long = GamePacingConfig.botDelayAfterWaveDealMs(this)

    fun botThinkDelayMs(): Long = GamePacingConfig.botBaseThinkDelayMs(this)

    companion object {
        fun fromWireCode(raw: String?): GameAnimationSpeed =
            entries.firstOrNull { it.wireCode == raw } ?: SLOW

        fun fromSpeedPercent(percent: Int): GameAnimationSpeed {
            val clamped = GamePacingConfig.clampSpeedPercent(percent)
            return when {
                clamped <= 69 -> SLOW
                clamped <= 139 -> NORMAL
                else -> FAST
            }
        }
    }
}

enum class BotDifficulty(
    val wireCode: String,
    val titleFa: String
) {
    EASY("EASY", "آسان"),
    MEDIUM("MEDIUM", "متوسط"),
    HARD("HARD", "حرفه‌ای");

    companion object {
        fun fromWireCode(raw: String?): BotDifficulty =
            entries.firstOrNull { it.wireCode == raw } ?: MEDIUM
    }
}

enum class TableThemeOverride(
    val wireCode: String,
    val titleFa: String
) {
    AUTO("AUTO", "خودکار (فرش سنتی)"),
    EMERALD_FELT("EMERALD_FELT", "فرش سنتی لاکی"),
    ROYAL_BURGUNDY("ROYAL_BURGUNDY", "زرشکی سلطنتی"),
    MIDNIGHT_TABLE("MIDNIGHT_TABLE", "ترمه لاجوردی"),
    NOCTURNAL_DARK("NOCTURNAL_DARK", "شبانه عمیق");

    companion object {
        fun fromWireCode(raw: String?): TableThemeOverride =
            entries.firstOrNull { it.wireCode == raw } ?: AUTO
    }
}

enum class GlobalCardBackTheme(
    val wireCode: String,
    val titleFa: String
) {
    CLASSIC_PERSIAN("CLASSIC_PERSIAN", "کلاسیک قرمز"),
    PERSIAN_ROYAL_EMERALD("PERSIAN_ROYAL_EMERALD", "زمرد سلطنتی"),
    ROYAL_GOLD("ROYAL_GOLD", "طلایی سلطنتی"),
    MIDNIGHT_GEOMETRIC("MIDNIGHT_GEOMETRIC", "شمسه لاجوردی"),
    CRIMSON_VELVET("CRIMSON_VELVET", "فیروزه‌ای ایرانی");

    companion object {
        fun fromWireCode(raw: String?): GlobalCardBackTheme =
            entries.firstOrNull { it.wireCode == raw } ?: CLASSIC_PERSIAN
    }
}

enum class CardBackStyle(
    val wireCode: String,
    val titleFa: String
) {
    CLASSIC_RED("CLASSIC_RED", "کلاسیک قرمز"),
    PERSIAN_ROYAL_EMERALD("PERSIAN_ROYAL_EMERALD", "زمرد سلطنتی"),
    NAVY_SHAMSEH("NAVY_SHAMSEH", "شمسه لاجوردی"),
    PERSIAN_TURQUOISE("PERSIAN_TURQUOISE", "فیروزه‌ای ایرانی"),
    ROYAL_GOLD("ROYAL_GOLD", "طلایی سلطنتی");

    companion object {
        fun fromWireCode(raw: String?): CardBackStyle =
            entries.firstOrNull { it.wireCode == raw } ?: CLASSIC_RED
    }
}

enum class ChaharBargTableStyle(
    val wireCode: String,
    val titleFa: String
) {
    CRIMSON_CARPET("CRIMSON_CARPET", "فرش سنتی لاکی"),
    NAVY_TERMEH("NAVY_TERMEH", "ترمه لاجوردی"),
    VELVET_BURGUNDY("VELVET_BURGUNDY", "مخمل زرشکی"),
    EMERALD_CLASSIC("EMERALD_CLASSIC", "مخمل زمردی کلاسیک");

    companion object {
        fun fromWireCode(raw: String?): ChaharBargTableStyle =
            entries.firstOrNull { it.wireCode == raw } ?: CRIMSON_CARPET
    }
}

/**
 * تنظیمات سطح برنامه که در DataStore Preferences ذخیره می‌شوند.
 * هیچ داده حساس بازی، کلید امنیتی یا راز اتاق در این مدل قرار نمی‌گیرد.
 */
data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tabletopAnimationsEnabled: Boolean = true,
    val animationSpeed: GameAnimationSpeed = GameAnimationSpeed.SLOW,
    val gameSpeedPercent: Int = GamePacingConfig.DEFAULT_SPEED_PERCENT,
    val cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_RED,
    val chaharBargTableStyle: ChaharBargTableStyle = ChaharBargTableStyle.CRIMSON_CARPET,
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val tableThemeOverride: TableThemeOverride = TableThemeOverride.AUTO,
    val cardBackTheme: GlobalCardBackTheme = GlobalCardBackTheme.CLASSIC_PERSIAN,
    val largeCardMode: Boolean = false,
    val playerStatsArchiveJson: String = "",
    val playerDisplayName: String = "",
    val playerAvatarToken: String = "",
    val savedPartyRostersJson: String = "",
    val partyTournamentArchiveJson: String = "",
    val onlineRelayEndpoint: String = ""
)
