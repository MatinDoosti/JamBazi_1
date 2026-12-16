package com.example.game.dotsandboxes

import com.example.R
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameConstants
import com.example.core.gameapi.GameGuideFa
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameSettingSpec
import com.example.core.gameapi.GameUiSlotDescriptor
import com.example.core.gameapi.PlayerLimitSpec
import com.example.core.gameapi.PluginCapability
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
 * دومین پلاگین بازی واقعی در «جمع‌بازی»: بازی کلاسیک فکری و راهبردی «نقطه و خط» (Dots and Boxes).
 *
 * کاملاً سازگار با قرارداد [EngineBackedGamePlugin]، رجیستری کاتالوگ ([PluginVerifier])
 * و پل یکپارچه Raft + حاکمیت اتاق (`RoomAndGameStateMachine`).
 */
class DotsAndBoxesGamePlugin : EngineBackedGamePlugin<DotsAndBoxesMatchState, DotsAndBoxesCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = DotsAndBoxesConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "نقطه و خط",
        shortDescriptionFa = "بازی فکری کلاسیک اتصال نقاط با جایزه نوبت اضافه، صفحه‌های ۴×۴ تا ۸×۸ و رقابت ۲ تا ۶ نفره آفلاین.",
        category = GameCategory.STRATEGY,
        cardImageRes = R.drawable.dots_and_boxes_card_1797366222876,
        playerLimit = PlayerLimitSpec(
            minPlayers = DotsAndBoxesConstants.MIN_PLAYERS,
            maxPlayers = DotsAndBoxesConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا در هر دو حالت «بدون میزبان (قفل آمادگی)» و «با میزبان انسانی» برای ۲ تا ۶ بازیکن فعال."
        ),
        guide = GameGuideFa(
            summaryFa = "بازیکنان به‌نوبت یک خط افقی یا عمودی بین دو نقطه هم‌جوار می‌کشند و هر کس چهارمین ضلع یک مربع را ببندد، آن خانه را به نام خود ثبت کرده و یک نوبت اضافه می‌گیرد.",
            objectiveFa = "بستن بیشترین تعداد خانه‌ها روی صفحه و جلوگیری از دادن زنجیره‌های رایگان به حریفان.",
            basicRulesFa = listOf(
                "ترتیب نوبت بازیکنان در ابتدای مسابقه به‌صورت قطعی از بذر اجماعی اتاق تعیین می‌شود.",
                "در هر نوبت، بازیکن صاحب نوبت تنها یک ضلع آزاد (افقی یا عمودی) را لمس و ثبت می‌کند.",
                "اگر با یک خط، ۱ یا ۲ خانه هم‌زمان کامل شود، هر دو خانه به نام همان بازیکن ثبت شده و یک نوبت جایزه (Extra Turn) دریافت می‌کند.",
                "در صورت فعال بودن تایمر نوبت، اتمام زمان به‌صورت قطعی نوبت را به بازیکن بعدی واگذار (پاس خودکار) می‌کند.",
                "با پر شدن تمام خانه‌ها یا باقی ماندن کمتر از ۲ بازیکن فعال، مسابقه به پایان می‌رسد و جدول رتبه‌بندی (۱، ۱، ۳) نمایش داده می‌شود."
            ),
            howPlayersParticipateFa = "همه بازیکنان صفحه مشترک را به‌صورت هم‌زمان و رمزنگاری‌شده می‌بینند؛ فقط بازیکن صاحب نوبت می‌تواند ضلع بعدی را لمس کند.",
            winConditionFa = "بازیکنی که در پایان بازی بیشترین تعداد خانه‌های کامل‌شده را داشته باشد برنده است.",
            playerCountExplanationFa = "برای ۲ تا ۶ بازیکن بهینه شده است؛ برای جمع‌های بزرگ‌تر (۴ تا ۶ نفر) صفحه‌های ۶×۶ تا ۸×۸ پیشنهاد می‌شود."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = DotsAndBoxesConstants.KEY_GRID_SIZE,
                titleFa = "اندازه صفحه (تعداد نقاط)",
                whatItDoesFa = "تعداد نقاط و در نتیجه تعداد کل خانه‌های قابل تصاحب روی صفحه را مشخص می‌کند.",
                gameplayEffectFa = "صفحه ۴×۴ (۹ خانه) بازی سریع دو‌نفره می‌سازد و صفحه‌های ۷×۷ و ۸×۸ (۳۶ و ۴۹ خانه) برای رقابت چندنفره و تاکتیکی عالی هستند.",
                recommendedValueFa = "استاندارد ۵×۵ نقطه (۱۶ خانه)",
                constraintsFa = "از ۴×۴ تا ۸×۸ نقطه.",
                controlType = SettingControlType.SingleChoice(
                    options = DotsAndBoxesGridPreset.entries.map { preset ->
                        SettingOptionFa(
                            value = preset.dotsPerSide.toString(),
                            labelFa = "${preset.titleFa}: ${preset.summaryFa}"
                        )
                    }
                )
            ),
            GameSettingSpec(
                key = DotsAndBoxesConstants.KEY_TURN_TIME_LIMIT_SEC,
                titleFa = "محدودیت زمان هر نوبت",
                whatItDoesFa = "تایمر اختیاری برای هر نوبت بر پایه ساعت منطقی اجماعی اتاق؛ با اتمام زمان، نوبت به‌صورت خودکار به بازیکن بعدی منتقل می‌شود.",
                gameplayEffectFa = "فعال کردن تایمر از مکث طولانی جلوگیری کرده و ریتم بازی را پرهیجان نگه می‌دارد.",
                recommendedValueFa = "بدون محدودیت (یا ۳۰ ثانیه)",
                constraintsFa = "غیرفعال (۰) یا ۱۵، ۳۰، ۴۵ و ۶۰ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "بدون محدودیت زمانی"),
                        SettingOptionFa("15", "۱۵ ثانیه"),
                        SettingOptionFa("30", "۳۰ ثانیه"),
                        SettingOptionFa("45", "۴۵ ثانیه"),
                        SettingOptionFa("60", "۶۰ ثانیه")
                    )
                )
            )
        ),
        capabilities = setOf(PluginCapability.TIMED_PHASES),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Dots and Boxes",
        descriptionEn = "Classic deterministic turn-based grid strategy game for 2–6 players with bonus turns on box completion and optional logical turn timer.",
        commandSchemaVersion = DotsAndBoxesBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<DotsAndBoxesCommand> = DotsAndBoxesBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = DotsAndBoxesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = DotsAndBoxesConfig.fromRawConfigMap(config)
        val cfg = parsed.getOrElse {
            return ConfigValidationResult.Invalid(
                listOf("مقادیر تنظیمات «نقطه و خط» قالب معتبر ندارند.")
            )
        }
        return cfg.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<DotsAndBoxesMatchState, DotsAndBoxesCommand> {
        val parsed = DotsAndBoxesConfig.fromRawConfigMap(rawConfig).getOrElse { DotsAndBoxesConfig() }
        val safeDots = if (parsed.dotsRows in DotsAndBoxesConstants.ALLOWED_GRID_SIZES) {
            parsed.dotsRows
        } else {
            DotsAndBoxesConstants.DEFAULT_GRID_SIZE
        }
        val safeTimer = parsed.turnTimeLimitMs?.takeIf {
            it % 1_000L == 0L && (it / 1_000L).toInt() in listOf(15, 30, 45, 60)
        }
        val safeConfig = DotsAndBoxesConfig(
            dotsRows = safeDots,
            dotsCols = safeDots,
            turnTimeLimitMs = safeTimer
        )
        return DotsAndBoxesStateMachine(
            config = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
