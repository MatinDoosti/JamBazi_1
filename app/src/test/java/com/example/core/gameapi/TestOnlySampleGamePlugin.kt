package com.example.core.gameapi

import com.example.R

/**
 * تنها پلاگین آزمایشی فاز ۱ (صرفاً در مجموعه آزمون و خارج از فهرست تولیدی کاربران).
 * برای اثبات عملکرد قرارداد [GamePlugin]، ثبت، کشف، اعتبارسنجی، مهاجرت پیکربندی
 * و قلاب‌های چرخه حیات بدون افزودن هیچ بازی واقعی در فاز ۱.
 */
class TestOnlySampleGamePlugin(
    id: String = "test_contract_sample",
    contractVersion: Int = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
    configSchemaVersion: Int = 1,
    stateSchemaVersion: Int = 1,
    titleFa: String = "بازی آزمایشی قرارداد",
    shortDescriptionFa: String = "پلاگین آزمایشی برای بررسی ثبت، کشف و اعتبارسنجی معماری ماژولار.",
    cardImageRes: Int = R.drawable.img_hub_hero,
    playerLimit: PlayerLimitSpec = PlayerLimitSpec(minPlayers = 2, maxPlayers = 8),
    guide: GameGuideFa = defaultGuide(),
    settingSpecs: List<GameSettingSpec> = defaultSettingSpecs(),
    releaseStatus: PluginReleaseStatus = PluginReleaseStatus.TEST_ONLY,
    private val defaultRounds: Int = 3,
    private val customConfigValidator: ((Map<String, String>, Int) -> ConfigValidationResult)? = null
) : GamePlugin {

    val recordedLifecycleEvents = mutableListOf<MatchLifecycleEvent>()

    override val metadata: GameMetadata = GameMetadata(
        id = id,
        contractVersion = contractVersion,
        configSchemaVersion = configSchemaVersion,
        stateSchemaVersion = stateSchemaVersion,
        titleFa = titleFa,
        shortDescriptionFa = shortDescriptionFa,
        category = GameCategory.PARTY_ACTION,
        cardImageRes = cardImageRes,
        playerLimit = playerLimit,
        guide = guide,
        settingSpecs = settingSpecs,
        capabilities = setOf(PluginCapability.TIMED_PHASES),
        releaseStatus = releaseStatus
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = false,
        supportsLocalPrivateDrafts = false
    )

    override val lifecycleHooks: GameLifecycleHooks = object : GameLifecycleHooks {
        override fun onLifecycleEvent(event: MatchLifecycleEvent) {
            recordedLifecycleEvents += event
        }
    }

    override fun defaultConfig(): Map<String, String> = mapOf(
        KEY_ROUNDS to defaultRounds.toString(),
        KEY_FAST_MODE to "false"
    )

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        customConfigValidator?.let { return it(config, playerCount) }
        val errors = mutableListOf<String>()
        if (!metadata.playerLimit.isSupported(playerCount)) {
            errors += "تعداد بازیکنان خارج از محدوده مجاز بازی است."
        }
        val rounds = config[KEY_ROUNDS]?.toIntOrNull()
        if (rounds == null || rounds !in 1..10) {
            errors += "تعداد دورها باید عددی بین ۱ تا ۱۰ باشد."
        }
        return if (errors.isEmpty()) {
            ConfigValidationResult.Valid
        } else {
            ConfigValidationResult.Invalid(errors)
        }
    }

    override fun migrateConfig(
        fromSchemaVersion: Int,
        rawConfig: Map<String, String>
    ): ConfigMigrationResult {
        return when {
            fromSchemaVersion == metadata.configSchemaVersion -> ConfigMigrationResult.Migrated(rawConfig)
            fromSchemaVersion == 0 && metadata.configSchemaVersion == 1 -> {
                val upgraded = rawConfig.toMutableMap().apply {
                    putIfAbsent(KEY_FAST_MODE, "false")
                }
                ConfigMigrationResult.Migrated(upgraded)
            }
            else -> super.migrateConfig(fromSchemaVersion, rawConfig)
        }
    }

    companion object {
        const val KEY_ROUNDS = "rounds"
        const val KEY_FAST_MODE = "fast_mode"

        fun defaultGuide(): GameGuideFa = GameGuideFa(
            summaryFa = "این بازی صرفاً برای آزمایش قرارداد پلاگین در فاز ۱ طراحی شده است.",
            objectiveFa = "بررسی صحت ثبت، اعتبارسنجی و چرخه حیات پلاگین در هسته برنامه.",
            basicRulesFa = listOf(
                "هر پلاگین باید فراداده کامل فارسی ارائه دهد.",
                "تنظیمات پیش‌فرض باید در بازه مجاز بازیکنان معتبر باشند."
            ),
            howPlayersParticipateFa = "در فازهای بعدی بازیکنان در اتاق محلی به این پلاگین متصل می‌شوند.",
            winConditionFa = "قبولی در تمامی بررسی‌های اعتبارسنجی قرارداد.",
            playerCountExplanationFa = "برای ۲ تا ۸ بازیکن تعریف شده است."
        )

        fun defaultSettingSpecs(): List<GameSettingSpec> = listOf(
            GameSettingSpec(
                key = KEY_ROUNDS,
                titleFa = "تعداد دورهای بازی",
                whatItDoesFa = "مشخص می‌کند مسابقه در چند دور انجام شود.",
                gameplayEffectFa = "افزایش تعداد دورها زمان کل مسابقه را طولانی‌تر می‌کند.",
                recommendedValueFa = "۳ دور",
                constraintsFa = "بین ۱ تا ۱۰ دور",
                controlType = SettingControlType.Stepper(min = 1, max = 10, step = 1, unitFa = "دور")
            ),
            GameSettingSpec(
                key = KEY_FAST_MODE,
                titleFa = "حالت سریع",
                whatItDoesFa = "مهلت هر دور را کوتاه‌تر می‌کند.",
                gameplayEffectFa = "ریتم مسابقه تندتر و هیجان‌انگیزتر می‌شود.",
                recommendedValueFa = "خاموش",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            )
        )
    }
}
