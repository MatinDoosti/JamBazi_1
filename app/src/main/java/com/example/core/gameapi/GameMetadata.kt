package com.example.core.gameapi

import androidx.annotation.DrawableRes
import com.example.core.util.PersianDigits

/**
 * قابلیت‌های اعلامی هر پلاگین بازی.
 * هسته برنامه بر اساس این قابلیت‌ها فقط بخش‌های مرتبط را در فازهای آینده فعال می‌کند.
 */
enum class PluginCapability {
    TIMED_PHASES,
    HIDDEN_INFORMATION,
    LOCAL_DRAFTS,
    TEAMS,
    LATE_JOIN,
    SPECTATORS
}

/**
 * وضعیت انتشار پلاگین.
 * فقط پلاگین‌های با وضعیت [PRODUCTION_READY] در فهرست عمومی کاربران نمایش داده می‌شوند.
 */
enum class PluginReleaseStatus {
    PRODUCTION_READY,
    EXPERIMENTAL_HIDDEN,
    TEST_ONLY
}

/**
 * محدوده تعداد بازیکنان مجاز برای یک بازی.
 * سقف [maxPlayers] هرگز نمی‌تواند از [GameConstants.ROOM_MAX_PLAYERS] (۱۲ بازیکن) بیشتر باشد.
 */
data class PlayerLimitSpec(
    val minPlayers: Int,
    val maxPlayers: Int,
    val allowedCounts: Set<Int>? = null,
    val modeRestrictionsFa: String? = null
) {
    fun isSupported(playerCount: Int): Boolean {
        if (playerCount !in minPlayers..maxPlayers) return false
        return allowedCounts == null || playerCount in allowedCounts
    }

    val badgeTextFa: String
        get() = PersianDigits.formatPlayerRange(minPlayers, maxPlayers)
}

/**
 * راهنمای کامل و فارسی بازی که پیش از شروع مسابقه و در صفحه جزئیات نمایش داده می‌شود.
 */
data class GameGuideFa(
    val summaryFa: String,
    val objectiveFa: String,
    val basicRulesFa: List<String>,
    val howPlayersParticipateFa: String,
    val winConditionFa: String,
    val playerCountExplanationFa: String
)

/**
 * گزینه فارسی برای تنظیمات تک‌انتخابی.
 */
data class SettingOptionFa(
    val value: String,
    val labelFa: String
)

/**
 * نوع کنترل رابط کاربری برای هر تنظیم بازی.
 */
sealed interface SettingControlType {
    data class Stepper(
        val min: Int,
        val max: Int,
        val step: Int = 1,
        val unitFa: String? = null
    ) : SettingControlType

    data class SingleChoice(
        val options: List<SettingOptionFa>
    ) : SettingControlType

    data class Toggle(
        val onLabelFa: String,
        val offLabelFa: String
    ) : SettingControlType

    data class CustomList(
        val itemNameFa: String
    ) : SettingControlType
}

/**
 * مشخصات توصیفی یک تنظیم بازی با توضیح کامل فارسی درباره کارکرد و اثر آن بر گیم‌پلی.
 */
data class GameSettingSpec(
    val key: String,
    val titleFa: String,
    val whatItDoesFa: String,
    val gameplayEffectFa: String,
    val recommendedValueFa: String,
    val constraintsFa: String? = null,
    val controlType: SettingControlType
)

/**
 * فراداده کامل و خودتوصیف هر پلاگین بازی.
 */
data class GameMetadata(
    val id: String,
    val contractVersion: Int,
    val configSchemaVersion: Int,
    val stateSchemaVersion: Int,
    val titleFa: String,
    val shortDescriptionFa: String,
    val category: GameCategory,
    @param:DrawableRes val cardImageRes: Int,
    val playerLimit: PlayerLimitSpec,
    val guide: GameGuideFa,
    val settingSpecs: List<GameSettingSpec>,
    val capabilities: Set<PluginCapability> = emptySet(),
    val releaseStatus: PluginReleaseStatus = PluginReleaseStatus.PRODUCTION_READY
)
