package com.example.core.gameapi

/**
 * نتیجه اعتبارسنجی پیکربندی یک بازی پیش از شروع مسابقه یا هنگام تغییر تنظیمات لابی.
 */
sealed interface ConfigValidationResult {
    data object Valid : ConfigValidationResult
    data class Invalid(val errorsFa: List<String>) : ConfigValidationResult
}

/**
 * نتیجه مهاجرت نسخه پیکربندی بازی برای حفظ سازگاری با نسخه‌های قدیمی‌تر.
 */
sealed interface ConfigMigrationResult {
    data class Migrated(val config: Map<String, String>) : ConfigMigrationResult
    data class Incompatible(val reasonFa: String) : ConfigMigrationResult
}

/**
 * رویدادهای چرخه حیات مسابقه در سطح قرارداد.
 * در فاز ۱ هیچ موتور شبکه یا اجماع به این رویدادها متصل نیست و صرفاً نقطه اتصال ماژولار را تعریف می‌کنند.
 */
sealed interface MatchLifecycleEvent {
    data class MatchConfigured(
        val playerCount: Int,
        val config: Map<String, String>
    ) : MatchLifecycleEvent

    data class MatchStarted(
        val playerCount: Int
    ) : MatchLifecycleEvent

    data class HiddenRoundInterrupted(
        val roundNumber: Int,
        val reasonFa: String
    ) : MatchLifecycleEvent

    data class MatchEnded(
        val completedNormally: Boolean
    ) : MatchLifecycleEvent
}

/**
 * قلاب‌های چرخه حیات اختیاری برای پلاگین‌های بازی.
 */
interface GameLifecycleHooks {
    fun onLifecycleEvent(event: MatchLifecycleEvent) = Unit
}

object NoOpGameLifecycleHooks : GameLifecycleHooks

/**
 * توصیف جایگاه‌های رابط کاربری که یک پلاگین در پوسته «جمع‌بازی» استفاده می‌کند.
 */
data class GameUiSlotDescriptor(
    val hasRulesOverview: Boolean = true,
    val hasCustomSetupPanel: Boolean = false,
    val supportsLocalPrivateDrafts: Boolean = false
)

/**
 * قرارداد پایه و ماژولار برای افزودن هر بازی جدید به «جمع‌بازی» بدون تغییر هسته برنامه.
 */
interface GamePlugin {
    val metadata: GameMetadata

    val uiSlotDescriptor: GameUiSlotDescriptor
        get() = GameUiSlotDescriptor()

    val lifecycleHooks: GameLifecycleHooks
        get() = NoOpGameLifecycleHooks

    /**
     * مقادیر پیش‌فرض و معتبر تنظیمات بازی را برمی‌گرداند.
     */
    fun defaultConfig(): Map<String, String>

    /**
     * اعتبار تنظیمات انتخاب‌شده را نسبت به تعداد بازیکنان فعلی بررسی می‌کند.
     */
    fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult

    /**
     * مهاجرت پیکربندی ذخیره‌شده از نسخه قدیمی به نسخه فعلی [GameMetadata.configSchemaVersion].
     */
    fun migrateConfig(
        fromSchemaVersion: Int,
        rawConfig: Map<String, String>
    ): ConfigMigrationResult {
        return if (fromSchemaVersion == metadata.configSchemaVersion) {
            ConfigMigrationResult.Migrated(rawConfig)
        } else {
            ConfigMigrationResult.Incompatible(
                reasonFa = "نسخه تنظیمات بازی پشتیبانی نمی‌شود."
            )
        }
    }
}
