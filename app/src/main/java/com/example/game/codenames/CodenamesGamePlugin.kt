package com.example.game.codenames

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
 * چهارمین پلاگین بازی واقعی «جمع‌بازی»: بازی کارتی و تیمی استنتاج واژگان «کدنیمز» (Codenames)
 * با پشتیبانی کامل از حالت کلاسیک تیمی (۵×۵) و حالت همکاری دوئت (Duet) روی خط‌لوله رمزنگاری HPKE + تعهد SHA-256 کارت‌به‌کارت.
 */
class CodenamesGamePlugin : EngineBackedGamePlugin<CodenamesMatchState, CodenamesCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = CodenamesConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "کدنیمز",
        shortDescriptionFa = "نبرد تیمی واژگان و استنتاج سرنخ‌ها در شبکه ۵×۵ (حالت کلاسیک قرمز/آبی و حالت دوتایی همکاری) با نقشه کلید رمزنگاری‌شده HPKE.",
        category = GameCategory.STRATEGY,
        cardImageRes = R.drawable.img_codenames_game_1797433966922,
        playerLimit = PlayerLimitSpec(
            minPlayers = CodenamesConstants.MIN_PLAYERS,
            maxPlayers = CodenamesConstants.MAX_PLAYERS,
            modeRestrictionsFa = "حالت کلاسیک تیمی برای ۴ تا ۱۲ بازیکن؛ حالت دوتایی همکاری (Duet) برای ۲ تا ۴ بازیکن."
        ),
        guide = GameGuideFa(
            summaryFa = "۲۵ کارت کلمه فارسی روی صفحه ۵×۵ چیده می‌شود. سرگروه با یک کلمه و عدد، هم‌تیمی‌هایش را به سمت کارت‌های خودی هدایت می‌کند بی‌آنکه به کارت قاتل بخورند!",
            objectiveFa = "در حالت کلاسیک، هر تیمی که زودتر تمام کارت‌های رنگی خود (۹ یا ۸ کارت) را کشف کند برنده است؛ در حالت دوتایی، باید با همکاری هم هر ۱۵ مأمور سبز را پیدا کنید.",
            basicRulesFa = listOf(
                "نقشه کلید رنگی صفحه با رمزنگاری HPKE منحصراً برای سرگروه‌ها (یا طرف الف/ب در دوئت) مهروموم می‌شود و هیچ متن ساده‌ای روی شبکه یا حافظه ذخیره نمی‌گردد.",
                "سرگروه در نوبت خود یک سرنخ تک‌کلمه‌ای و عدد راهنما (۰ تا ۹ یا ∞ برای نامحدود) ثبت می‌کند. با ثبت سرنخ معتبر، تیم تا «تعداد + ۱» فرصت حدس دارد.",
                "هم‌تیمی‌ها می‌توانند کارت‌های مشکوک را برای هم علامت‌گذاری (پیشنهاد) کنند و سپس یکی را تأیید نهایی نمایند؛ افشای همان تک‌کارت با SHA-256 راستی‌آزمایی می‌شود.",
                "کشف کارت خودی ادامه نوبت را حفظ می‌کند؛ کارت شهروند یا تیم رقیب نوبت را می‌سوزاند؛ و انتخاب کارت «قاتل» فوراً باعث شکست می‌شود.",
                "در حالت دوتایی (Duet)، دو نقشه مجزا با ۳ مأمور مشترک و جمعاً ۱۵ مأمور سبز وجود دارد و پس از هر نوبت یک ژتون زمان کم می‌شود."
            ),
            howPlayersParticipateFa = "در ابتدای بازی هر بازیکن تیم و نقش خود (سرگروه یا بازیکن عادی، یا طرف الف/ب در دوئت) را برمی‌گزیند یا با یک لمس تقسیم خودکار تیم‌ها را انجام می‌دهد.",
            winConditionFa = "اولین تیمی که تمام مأموران خود را بیابد (یا رقیبش کارت قاتل را بزند) پیروز است؛ در حالت دوئت، یافتن هر ۱۵ مأمور سبز پیش از اتمام ژتون‌های نوبت پیروزی مشترک است.",
            playerCountExplanationFa = "کلاسیک تیمی: ۴ تا ۱۲ نفر (حداقل ۱ سرگروه و ۱ بازیکن در هر تیم)؛ دوئت همکاری: ۲ تا ۴ نفر."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = CodenamesConstants.KEY_MODE,
                titleFa = "حالت بازی کدنیمز",
                whatItDoesFa = "بین نبرد دو تیم قرمز/آبی و حالت همکاری دوئت جابه‌جا می‌شود.",
                gameplayEffectFa = "در حالت دوئت دو نقشه کلید نامتقارن با ۱۵ مأمور سبز و ۳ قاتل جایگزین تیم‌بندی کلاسیک می‌شود.",
                recommendedValueFa = "کلاسیک تیمی (برای ۴+ نفر) یا دوئت (برای ۲-۳ نفر)",
                constraintsFa = "کلاسیک: ۴ تا ۱۲ نفر؛ دوئت: ۲ تا ۴ نفر.",
                controlType = SettingControlType.SingleChoice(
                    options = CodenamesMode.entries.map { SettingOptionFa(it.wireCode, it.titleFa) }
                )
            ),
            GameSettingSpec(
                key = CodenamesConstants.KEY_TURN_TIMER_SEC,
                titleFa = "تایمر نوبت (اختیاری)",
                whatItDoesFa = "محدودیت زمانی هر مرحله سرنخ‌دادن و حدس‌زدن را روی ساعت منطقی اتاق تنظیم می‌کند.",
                gameplayEffectFa = "با پایان زمان، نوبت به‌طور خودکار به تیم بعدی منتقل می‌شود.",
                recommendedValueFa = "بدون تایمر (آرامش دورهمی)",
                constraintsFa = "بدون تایمر، ۶۰، ۹۰ یا ۱۲۰ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "بدون تایمر"),
                        SettingOptionFa("60", "۶۰ ثانیه"),
                        SettingOptionFa("90", "۹۰ ثانیه"),
                        SettingOptionFa("120", "۱۲۰ ثانیه")
                    )
                )
            ),
            GameSettingSpec(
                key = CodenamesConstants.KEY_ENFORCE_CLUE_CHECK,
                titleFa = "کنترل سخت‌گیرانه سرنخ روی صفحه",
                whatItDoesFa = "از ثبت سرنخی که با واژگان کشف‌نشده روی صفحه یکسان یا زیررشته آن‌ها باشد جلوگیری می‌کند.",
                gameplayEffectFa = "خطاهای ناخواسته سرنخ‌دادن و تقلب واژگانی را حذف می‌کند.",
                recommendedValueFa = "روشن",
                constraintsFa = "تک‌کلمه‌ای بودن سرنخ همواره بررسی می‌شود.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = CodenamesConstants.KEY_DUET_TIMER_TOKENS,
                titleFa = "تعداد ژتون‌های نوبت (حالت دوئت)",
                whatItDoesFa = "سقف تعداد نوبت‌های مجاز در حالت همکاری دوئت را مشخص می‌کند.",
                gameplayEffectFa = "۷ ژتون (دشوار)، ۹ ژتون (استاندارد) یا ۱۱ ژتون (آسان‌تر).",
                recommendedValueFa = "۹ ژتون",
                constraintsFa = "فقط در حالت دوئت اعمال می‌شود.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("7", "۷ ژتون (سخت)"),
                        SettingOptionFa("9", "۹ ژتون (استاندارد)"),
                        SettingOptionFa("11", "۱۱ ژتون (آسان)")
                    )
                )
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
        titleEn = "Codenames",
        descriptionEn = "Team word deduction party game (Classic 5x5 & Duet Co-op) with HPKE-sealed Spymaster keycards and per-card SHA-256 reveal commitments.",
        commandSchemaVersion = CodenamesBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<CodenamesCommand> = CodenamesBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> =
        CodenamesConfig(isAutoMode = true).toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = CodenamesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(
                listOf("تنظیمات بازی «کدنیمز» قالب معتبر ندارند.")
            )
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<CodenamesMatchState, CodenamesCommand> {
        val parsed = CodenamesConfig.fromRawConfigMap(rawConfig).getOrElse {
            CodenamesConfig(isAutoMode = true)
        }
        val activeCount = participants.count { it.isActive }
        val resolvedMode = parsed.resolveModeForPlayerCount(activeCount)
        val safeTimer = if (parsed.turnTimerSeconds in CodenamesConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            CodenamesConstants.DEFAULT_TURN_TIMER_SEC
        }
        val safeTokens = if (parsed.duetTimerTokens in CodenamesConstants.ALLOWED_DUET_TOKENS) {
            parsed.duetTimerTokens
        } else {
            CodenamesConstants.DEFAULT_DUET_TOKENS
        }
        val safeConfig = parsed.copy(
            mode = resolvedMode,
            turnTimerSeconds = safeTimer,
            duetTimerTokens = safeTokens,
            isAutoMode = false
        )
        return CodenamesStateMachine(
            rawConfig = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
