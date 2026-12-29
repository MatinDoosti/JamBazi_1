package com.example.game.mensch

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
 * یازدهمین پلاگین بازی واقعی «جمع‌بازی»: بازی خاطره‌انگیز و دورهمی «منچ» (Mensch)
 * برای ۲ تا ۴ بازیکن روی صفحه کلاسیک ۴۰ خانه‌ای ایرانی.
 */
class MenschGamePlugin : EngineBackedGamePlugin<MenschMatchState, MenschCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = MenschConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "منچ",
        shortDescriptionFa = "بازی صفحه‌ای کلاسیک منچ ایرانی با صفحه ۴۰ خانه‌ای، تاس سه‌تایی هنگام خالی بودن، زدن مهره حریف و حالت‌های ۲ تا ۴ نفره.",
        category = GameCategory.STRATEGY,
        cardImageRes = R.drawable.img_mensch_game,
        playerLimit = PlayerLimitSpec(
            minPlayers = MenschConstants.MIN_PLAYERS,
            maxPlayers = MenschConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲ نفره (در گوشه‌های روبه‌رو)، ۳ نفره یا ۴ نفره کامل روی صفحه ۴۰ خانه‌ای."
        ),
        guide = GameGuideFa(
            summaryFa = "هر بازیکن ۴ مهره دارد که باید با آوردن تاس ۶ وارد زمین اصلی شوند، یک دور کامل صفحه ۴۰ خانه‌ای را ساعتگرد طی کنند و با عدد دقیق به ۴ خانه پایان رنگ خود برسند.",
            objectiveFa = "رساندن تمام ۴ مهره خود به خانه‌های پایان پیش از سایر بازیکنان.",
            basicRulesFa = listOf(
                "برای بیرون آوردن مهره از خانه مبدا به نقطه شروع، آوردن عدد ۶ الزامی است.",
                "در صورت خالی بودن کل زمین (۰ مهره روی مسیر و پایان)، بازیکن تا ۳ بار فرصت تاس ریختن برای آوردن ۶ دارد.",
                "با آوردن ۶ و حرکت دادن مهره، یک تاس جایزه می‌گیرید؛ مگر با فعال بودن قانون «۳ تا ۶ پیاپی» که نوبت را به نفر بعدی می‌سپارد.",
                "فرود آمدن روی خانه مهره حریف، آن مهره را می‌زند و به خانه مبدا بازمی‌گرداند (مگر خانه شروع حریف امن تنظیم شده باشد).",
                "دو مهره از یک بازیکن نمی‌توانند هم‌زمان روی یک خانه قرار بگیرند و برای ورود به خانه‌های پایان عدد دقیق تاس لازم است."
            ),
            howPlayersParticipateFa = "در نوبت خود دکمه «تاس بریز» را لمس کنید و سپس روی یکی از مهره‌های درخشان و مجاز خود ضربه بزنید تا حرکت کند.",
            winConditionFa = "نخستین بازیکنی که هر ۴ مهره خود را در خانه‌های پایان رنگ خودش قرار دهد برنده مسابقه است.",
            playerCountExplanationFa = "در حالت ۲ نفره، بازیکنان در گوشه‌های روبه‌روی هم (فاصله متقارن ۲۰ خانه) و در حالت ۳ و ۴ نفره به‌صورت ساعتگرد قرار می‌گیرند."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = MenschConstants.KEY_THREE_ROLLS_WHEN_EMPTY,
                titleFa = "۳ بار تاس در زمین خالی",
                whatItDoesFa = "اگر هیچ مهره‌ای روی مسیر یا خانه پایان ندارید، در هر نوبت تا ۳ بار فرصت آوردن ۶ خواهید داشت.",
                gameplayEffectFa = "شروع بازی و خروج مهره اول را بسیار روان‌تر و مطابق با رسم منچ ایرانی می‌کند.",
                recommendedValueFa = "فعال",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "فعال (تا ۳ تاس)",
                    offLabelFa = "غیرفعال (تک‌تاس)"
                )
            ),
            GameSettingSpec(
                key = MenschConstants.KEY_TRIPLE_SIX_FORFEITS_TURN,
                titleFa = "محدودیت ۳ تا ۶ پیاپی",
                whatItDoesFa = "آوردن سومین ۶ پیاپی پس از حرکت دادن مهره، به زنجیره تاس‌های جایزه پایان می‌دهد.",
                gameplayEffectFa = "از طولانی شدن غیرعادی یک نوبت جلوگیری می‌کند.",
                recommendedValueFa = "فعال",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "فعال",
                    offLabelFa = "غیرفعال"
                )
            ),
            GameSettingSpec(
                key = MenschConstants.KEY_SAFE_START_SQUARES,
                titleFa = "امن بودن خانه شروع حریف",
                whatItDoesFa = "تعیین می‌کند مهره‌ای که هنوز روی نقطه ورود رنگی خودش ایستاده قابل زدن باشد یا خیر.",
                gameplayEffectFa = "در منچ اصیل ایرانی این گزینه خاموش است و هر مهره‌ای در مسیر اصلی زده می‌شود.",
                recommendedValueFa = "غیرفعال (منچ کلاسیک ایرانی)",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "خانه شروع امن",
                    offLabelFa = "قابل زدن (کلاسیک)"
                )
            ),
            GameSettingSpec(
                key = MenschConstants.KEY_FAST_START_ONE_PAWN_OUT,
                titleFa = "شروع سریع با یک مهره بیرون",
                whatItDoesFa = "در ابتدای مسابقه، هر بازیکن یک مهره خود را روی خانه شروع دارد و نیازی به انتظار برای اولین ۶ نیست.",
                gameplayEffectFa = "سرعت و هیجان دورهمی‌های کوتاه را به‌طرز چشمگیری بالا می‌برد.",
                recommendedValueFa = "غیرفعال (کلاسیک)",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "یک مهره بیرون",
                    offLabelFa = "همه در حیاط"
                )
            ),
            GameSettingSpec(
                key = MenschConstants.KEY_BONUS_ROLL_ON_CAPTURE,
                titleFa = "تاس جایزه پس از زدن حریف",
                whatItDoesFa = "زدن مهره حریف یک تاس جایزه فوری می‌دهد و این جایزه در شمارش محدودیت ۳ تا ۶ پیاپی لحاظ نمی‌شود.",
                gameplayEffectFa = "حملات تاکتیکی و هیجان برگشت بازی را افزایش می‌دهد.",
                recommendedValueFa = "غیرفعال (کلاسیک)",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "فعال",
                    offLabelFa = "غیرفعال"
                )
            ),
            GameSettingSpec(
                key = MenschConstants.KEY_TURN_TIME_LIMIT_SEC,
                titleFa = "تایمر هر نوبت",
                whatItDoesFa = "زمان مجاز برای تاس ریختن یا حرکت دادن مهره در هر نوبت؛ پس از اتمام زمان نوبت به‌طور خودکار به نفر بعدی می‌رود.",
                gameplayEffectFa = "سرعت بازی‌های دورهمی را بالا نگه می‌دارد.",
                recommendedValueFa = "بدون محدودیت",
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
        titleEn = "Mensch",
        descriptionEn = "Classic deterministic 40-cell Persian Mensch board game for 2-4 players with 3-roll empty rule, opponent capture, and exact finish lane.",
        commandSchemaVersion = MenschBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<MenschCommand> = MenschBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = MenschConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = MenschConfig.fromRawConfigMap(config)
        val cfg = parsed.getOrElse {
            return ConfigValidationResult.Invalid(
                listOf("مقادیر تنظیمات «منچ» قالب معتبر ندارند.")
            )
        }
        return cfg.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<MenschMatchState, MenschCommand> {
        val parsed = MenschConfig.fromRawConfigMap(rawConfig).getOrElse { MenschConfig() }
        val safeTimer = if (parsed.turnTimerSeconds in MenschConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            MenschConstants.DEFAULT_TURN_TIMER_SEC
        }
        val safeConfig = parsed.copy(turnTimerSeconds = safeTimer)
        return MenschStateMachine(
            config = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
