package com.example.game.haftkhabis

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
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.toPluginDescriptor

/**
 * ششمین پلاگین بازی واقعی «جمع‌بازی»: بازی کارتی محبوب ایرانی «هفت خبیث» (Haft Khabis)
 * بر پایه دسته‌کارت استاندارد ۵۲ برگی، محرمانگی دست روی HPKE (RFC 9180) و تعهد SHA-256 اسلات‌به‌اسلات.
 */
class HaftKhabisGamePlugin : EngineBackedGamePlugin<HaftKhabisMatchState, HaftKhabisCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = HaftKhabisConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "هفت خبیث",
        shortDescriptionFa = "بازی کارتی محبوب ایرانی با ۶ کارت ویژه (۷ خبیث، آس، ۱۰، سرباز، ۸ جایزه و ۲ جریمه انتخابی) و محرمانگی HPKE روی دسته‌کارت ۵۲ برگی.",
        category = GameCategory.CARD,
        cardImageRes = R.drawable.img_haft_khabis_game_1797499963161,
        playerLimit = PlayerLimitSpec(
            minPlayers = HaftKhabisConstants.MIN_PLAYERS,
            maxPlayers = HaftKhabisConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲ تا ۱۰ بازیکن با محرمانگی HPKE (دسته‌کارت ۵۲ برگی برای ۲ تا ۵ نفر و دسته دوبل ۱۰۴ برگی برای ۶ تا ۱۰ نفر)."
        ),
        guide = GameGuideFa(
            summaryFa = "در آغاز هر راند به هر بازیکن ۷ کارت استاندارد (۵۲ برگی) مهروموم‌شده با HPKE داده می‌شود. در نوبت خود کارتی هم‌خال یا هم‌رتبه با کارت رویی زمین بیندازید یا از کارت‌های ویژه استفاده کنید.",
            objectiveFa = "نخستین بازیکنی که تمام کارت‌های دست خود را تمام کند برنده راند می‌شود و در حالت امتیاز منفی، کمترین مجموع امتیاز منفی برنده نهایی مسابقه است.",
            basicRulesFa = listOf(
                "کارت ۷ (هفت خبیث): بازیکن بعدی باید ۲ کارت بکشد یا با گذاشتن ۷ دیگر جریمه را انباشته کند (+۴، +۶، +۸).",
                "کارت آس (A): بازیکن بعدی را پرش می‌کند (در بازی ۲ نفره نوبت دوباره به خودتان می‌رسد).",
                "کارت ۱۰: جهت چرخش نوبت را برعکس می‌کند (در بازی ۲ نفره مانند پرش عمل می‌کند).",
                "کارت سرباز (J): روی هر کارت غیرانباشتی قابل بازی است و خال فعال را به دلخواه عوض می‌کند. اگر با سرباز بازی را ببندید امتیاز منفی رقبا ۲ برابر می‌شود!",
                "کارت ۸ (در حالت استاندارد): یک نوبت جایزه بلافاصله به خودتان می‌دهد.",
                "کارت ۲ (در حالت استاندارد): یکی از حریفان را به انتخاب خود با +۱ کارت HPKE جریمه می‌کند.",
                "هنگام رسیدن به ۱ کارت دکمه «تک کارت!» را بزنید؛ وگرنه حریفان قبل از نوبت بعدی مچتان را می‌گیرند (+۱ کارت جریمه)."
            ),
            howPlayersParticipateFa = "در نوبت خود یکی از کارت‌های مجاز (برجسته‌شده با کادر طلایی) را لمس کنید یا از دسته یک کارت بکشید.",
            winConditionFa = "تخلیه کامل دست در بازی تک‌دستی، یا داشتن کمترین امتیاز منفی پس از رسیدن یک بازیکن به سقف امتیازی (۱۰۰ / ۱۵۰ / ۲۰۰).",
            playerCountExplanationFa = "مناسب برای ۲ تا ۱۰ بازیکن روی یک اتاق آفلاین (۵۲ برگی برای ۲–۵ نفر و ۱۰۴ برگی برای ۶–۱۰ نفر)."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_MODE,
                titleFa = "حالت بازی هفت خبیث",
                whatItDoesFa = "بین حالت استاندارد ایرانی (۶ کارت ویژه)، ساده خانوادگی و امتیاز منفی چندراندی انتخاب می‌کند.",
                gameplayEffectFa = "تنظیمات کارت‌های ویژه و نوع امتیازدهی راندها را مشخص می‌سازد.",
                recommendedValueFa = "استاندارد ایرانی (۶ کارت خبیث)",
                constraintsFa = "۲ تا ۱۰ بازیکن.",
                controlType = SettingControlType.SingleChoice(
                    options = HaftKhabisMode.entries.map { SettingOptionFa(it.wireCode, it.titleFa) }
                )
            ),
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_PENALTY_LIMIT,
                titleFa = "سقف امتیاز منفی",
                whatItDoesFa = "حداکثر امتیاز منفی مجاز پیش از پایان مسابقه چندراندی.",
                gameplayEffectFa = "۲..۱۰ = مقدار عددی، بی‌بی=۳، شاه=۴، آس=۱۱، سرباز=۲۰؛ پایان با سرباز جریمه رقبا را ۲ برابر می‌کند.",
                recommendedValueFa = "تک‌دستی یا ۱۰۰ امتیاز",
                constraintsFa = "تک‌دستی (۰)، ۱۰۰، ۱۵۰ یا ۲۰۰ امتیاز.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "تک‌دستی (۱ راند)"),
                        SettingOptionFa("100", "سقف ۱۰۰ امتیاز منفی"),
                        SettingOptionFa("150", "سقف ۱۵۰ امتیاز منفی"),
                        SettingOptionFa("200", "سقف ۲۰۰ امتیاز منفی")
                    )
                )
            ),
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_TURN_TIMER_SEC,
                titleFa = "تایمر هر نوبت",
                whatItDoesFa = "محدودیت زمانی برای هر نوبت روی ساعت منطقی اتاق.",
                gameplayEffectFa = "با اتمام زمان، به‌طور خودکار کارت کشیده یا جریمه پذیرفته می‌شود.",
                recommendedValueFa = "بدون تایمر",
                constraintsFa = "خاموش، ۱۵، ۲۰ یا ۳۰ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "بدون تایمر"),
                        SettingOptionFa("15", "۱۵ ثانیه"),
                        SettingOptionFa("20", "۲۰ ثانیه"),
                        SettingOptionFa("30", "۳۰ ثانیه")
                    )
                )
            ),
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_STACK_SEVENS,
                titleFa = "انباشتن ۷ خبیث",
                whatItDoesFa = "اجازه گذاشتن ۷ روی ۷ قبلی برای انتقال جریمه انباشتی (+۴، +۶، +۸).",
                gameplayEffectFa = "در صورت خاموش بودن، بازیکن هدف باید بلافاصله ۲ کارت بکشد.",
                recommendedValueFa = "روشن",
                constraintsFa = "قانون کلاسیک هفت خبیث.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_EIGHT_EXTRA_TURN,
                titleFa = "نوبت اضافه کارت ۸",
                whatItDoesFa = "با بازی کردن کارت ۸، همین بازیکن یک نوبت دیگر بلافاصله بازی می‌کند.",
                gameplayEffectFa = "در حالت ساده خانوادگی خاموش و در استاندارد ایرانی روشن است.",
                recommendedValueFa = "روشن",
                constraintsFa = "قابل تنظیم در همه حالت‌ها.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_TWO_TARGET_PENALTY,
                titleFa = "جریمه انتخابی کارت ۲",
                whatItDoesFa = "با بازی کردن ۲، یک حریف دلخواه را انتخاب می‌کنید تا +۱ کارت مخفی بگیرد.",
                gameplayEffectFa = "در حالت ساده خانوادگی خاموش و در استاندارد ایرانی روشن است.",
                recommendedValueFa = "روشن",
                constraintsFa = "قابل تنظیم در همه حالت‌ها.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = HaftKhabisConstants.KEY_ENFORCE_SINGLE_CALLOUT,
                titleFa = "اعلام «تک کارت!»",
                whatItDoesFa = "فراموشی زدن دکمه تک‌کارت هنگام رسیدن به ۱ کارت را با +۱ جریمه تنبیه می‌کند.",
                gameplayEffectFa = "حریفان پیش از حرکت بعدی می‌توانند مچ بازیکن با ۱ کارت را بگیرند.",
                recommendedValueFa = "روشن",
                constraintsFa = "پیشنهاد استاندارد هفت خبیث.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            )
        ),
        capabilities = setOf(
            PluginCapability.HIDDEN_INFORMATION,
            PluginCapability.TIMED_PHASES
        ),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Haft Khabis",
        descriptionEn = "Classic Iranian 52-card shedding game with 6 special cards, Jack-finish 2x multiplier, negative point scoring, and HPKE deck confidentiality.",
        commandSchemaVersion = HaftKhabisBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<HaftKhabisCommand> = HaftKhabisBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> = HaftKhabisConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = HaftKhabisConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «هفت خبیث» معتبر نیستند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<HaftKhabisMatchState, HaftKhabisCommand> {
        val parsed = HaftKhabisConfig.fromRawConfigMap(rawConfig).getOrElse { HaftKhabisConfig() }
        val safeLimit = if (parsed.penaltyLimit in HaftKhabisConstants.ALLOWED_PENALTY_LIMITS) {
            parsed.penaltyLimit
        } else {
            HaftKhabisConstants.DEFAULT_PENALTY_LIMIT
        }
        val safeTimer = if (parsed.turnTimerSeconds in HaftKhabisConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            HaftKhabisConstants.DEFAULT_TURN_TIMER_SEC
        }
        return HaftKhabisStateMachine(
            rawConfig = parsed.copy(
                penaltyLimit = safeLimit,
                turnTimerSeconds = safeTimer
            ),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
