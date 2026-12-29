package com.example.game.tajershahr

import androidx.annotation.DrawableRes
import com.example.R
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameConstants
import com.example.core.gameapi.GameGuideFa
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameSettingSpec
import com.example.core.gameapi.GameUiSlotDescriptor
import com.example.core.gameapi.PlayerLimitSpec
import com.example.core.gameapi.PluginReleaseStatus
import com.example.core.gameapi.SettingControlType
import com.example.core.gameapi.SettingOptionFa
import com.example.game.core.EngineBackedGamePlugin
import com.example.game.core.GameCommandCodec
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GamePluginDescriptor
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.OpenInformationNoOpSealerHook
import com.example.game.core.toPluginDescriptor

/**
 * پلاگین بازی صفحه‌ای اقتصادی «مونوپولی» (نسخه کامل ۴۰‌خانه‌ای ایرانی — فاز ۶۴).
 */
class TajerShahrGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_tajer_shahr
) : EngineBackedGamePlugin<TajerShahrState, TajerShahrCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = TajerShahrConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 2,
        stateSchemaVersion = 2,
        titleFa = "مونوپولی",
        shortDescriptionFa = "بازی صفحه‌ای اقتصادی کلاسیک ۴۰ خانه‌ای برای ۲ تا ۶ نفر با ۲۲ شهر ایران، ۴ ایستگاه راه‌آهن، ۲ شرکت خدماتی، مزایده، معامله دوطرفه، ساخت خانه و هتل، رهن و ۱۶ کارت شانس و خزانه.",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = TajerShahrConstants.MIN_PLAYERS,
            maxPlayers = TajerShahrConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا برای ۲ تا ۶ بازیکن."
        ),
        guide = GameGuideFa(
            summaryFa = "تاس بریزید، شهرها و ایستگاه‌های ایران را خریداری یا در مزایده تصاحب کنید، با معامله دوطرفه انحصارهای رنگی بسازید، خانه و هتل بسازید و با مدیریت رهن و سرمایه برنده شوید.",
            objectiveFa = "باقی ماندن به‌عنوان آخرین تاجر یا کسب بیشترین دارایی خالص در پایان سقف دورهای بازی.",
            basicRulesFa = listOf(
                "صفحه کامل ۴۰ خانه‌ای شامل ۴ گوشه، ۲۲ شهر در ۸ گروه رنگی، ۴ ایستگاه قطار، ۲ شرکت خدماتی (برق و آب)، ۳ شانس، ۳ خزانه و ۲ مالیات است.",
                "در صورت نخریدن ملک، مزایده زنده بین همه بازیکنان برگزار می‌شود. همچنین امکان پیشنهاد معامله دوطرفه (املاک + نقد) وجود دارد.",
                "با مالکیت تمام شهرهای یک گروه رنگی، اجاره پایه ۲ برابر می‌شود و می‌توانید به‌صورت متوازن تا ۴ خانه و سپس هتل بسازید.",
                "جفت‌آوردن یک تاس جایزه می‌دهد اما ۳ جفت پیاپی بازیکن را مستقیم به زندان می‌فرستد."
            ),
            howPlayersParticipateFa = "در هر نوبت بازیکن فعال تاس می‌ریزد، ملک را می‌خرد یا به مزایده می‌گذارد، معامله یا مدیریت ساختمان/رهن انجام می‌دهد و نوبت را تحویل می‌دهد.",
            winConditionFa = "آخرین تاجر باقی‌مانده یا دارنده بالاترین دارایی خالص در پایان دور نهایی برنده است (رتبه‌بندی مشترک ۱، ۱، ۳ در تساوی).",
            playerCountExplanationFa = "مناسب برای ۲ تا ۶ بازیکن در دورهمی‌ها، Pass-and-Play، رقابت با ربات هوشمند و بازی شبکه محلی."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = TajerShahrConstants.KEY_STARTING_CASH,
                titleFa = "سرمایه اولیه",
                whatItDoesFa = "مقدار دلار اولیه هر بازیکن در شروع مسابقه را تعیین می‌کند.",
                gameplayEffectFa = "سرمایه بالاتر خریدهای اولیه را سریع‌تر و بازی را رقابتی‌تر می‌کند.",
                recommendedValueFa = "\u2066\$۱٬۵۰۰\u2069",
                constraintsFa = "\u2066\$۵۰۰\u2069 تا \u2066\$۵٬۰۰۰\u2069 دلار.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("1000", "\u2066\$۱٬۰۰۰\u2069 (تند و پرریسک)"),
                        SettingOptionFa("1500", "\u2066\$۱٬۵۰۰\u2069 (استاندارد)"),
                        SettingOptionFa("2000", "\u2066\$۲٬۰۰۰\u2069 (مرفه‌تر)")
                    )
                )
            ),
            GameSettingSpec(
                key = TajerShahrConstants.KEY_MAX_ROUNDS,
                titleFa = "سقف دورهای بازی",
                whatItDoesFa = "تعیین می‌کند بازی پس از چند دور کامل پایان یابد یا تا ورشکستگی بقیه ادامه پیدا کند.",
                gameplayEffectFa = "سقف دور برای دورهمی‌های سریع عالی است و حالت نامحدود کلاسیک‌تر است.",
                recommendedValueFa = "۲۰ دور",
                constraintsFa = "۰ (نامحدود) یا ۶ تا ۶۰ دور.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("10", "۱۰ دور (سریع)"),
                        SettingOptionFa("15", "۱۵ دور (متوسط)"),
                        SettingOptionFa("20", "۲۰ دور (استاندارد)"),
                        SettingOptionFa("30", "۳۰ دور (طولانی)"),
                        SettingOptionFa("0", "نامحدود (تا آخرین تاجر)")
                    )
                )
            ),
            GameSettingSpec(
                key = TajerShahrConstants.KEY_GO_SALARY,
                titleFa = "پاداش عبور از شروع",
                whatItDoesFa = "مبلغ دریافتی هنگام عبور یا فرود روی خانه شروع را مشخص می‌کند.",
                gameplayEffectFa = "پاداش بالاتر جریان نقدینگی بازی را روان‌تر نگه می‌دارد.",
                recommendedValueFa = "\u2066\$۲۰۰\u2069",
                constraintsFa = "\u2066\$۵۰\u2069 تا \u2066\$۵۰۰\u2069 دلار.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("150", "\u2066\$۱۵۰\u2069"),
                        SettingOptionFa("200", "\u2066\$۲۰۰\u2069 (استاندارد)"),
                        SettingOptionFa("300", "\u2066\$۳۰۰\u2069")
                    )
                )
            )
        ),
        capabilities = emptySet(),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Monopoly",
        descriptionEn = "2-6 player canonical 40-tile Iranian Monopoly engine with 22 cities, 4 stations, 2 utilities, live auctions, two-way trading, even house/hotel building & selling, 10% unmortgage interest, 16+16 Chance/Chest cards, JBTS v2 binary codec, and 3-tier deterministic AI.",
        commandSchemaVersion = TajerShahrCommandCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<TajerShahrCommand> = TajerShahrCommandCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = TajerRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = TajerRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «مونوپولی» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<TajerShahrState, TajerShahrCommand> {
        val parsed = TajerRulesConfig.fromRawConfigMap(rawConfig)
            .getOrElse { TajerRulesConfig() }
        return TajerShahrStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
