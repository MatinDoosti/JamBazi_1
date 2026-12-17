package com.example.game.chaharbarg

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
 * هفتمین پلاگین بازی واقعی «جمع‌بازی»: بازی اصیل و راهبردی «چهاربرگ / پاسور» (Chahar Barg)
 * برای ۲ تا ۴ بازیکن (تک‌نفره یا تیمی ۲ به ۲) با محرمانگی موج‌به‌موج HPKE (RFC 9180) و تعهد اسلات‌به‌اسلات SHA-256.
 */
class ChaharBargGamePlugin : EngineBackedGamePlugin<ChaharBargMatchState, ChaharBargCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = ChaharBargConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "چهاربرگ / پاسور",
        shortDescriptionFa = "بازی اصیل جمع‌یازده ایرانی برای ۲، ۳ یا ۴ بازیکن (تیمی ۲ به ۲) با حالت‌های ۶۲، ۱۰۴ و روباز، سور و محرمانگی HPKE.",
        category = GameCategory.CARD,
        cardImageRes = R.drawable.img_chahar_barg_1797504497974,
        playerLimit = PlayerLimitSpec(
            minPlayers = ChaharBargConstants.MIN_PLAYERS,
            maxPlayers = ChaharBargConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲، ۳ یا ۴ بازیکن (در ۴ نفره به‌صورت تیمی ۲ به ۲ روبه‌رو) روی یک دسته‌کارت ۵۲ برگی و پخش ۴کارتی موج‌به‌موج."
        ),
        guide = GameGuideFa(
            summaryFa = "در آغاز هر دست ۴ کارت بدون سرباز روی زمین باز می‌شود و در هر موج به هر بازیکن ۴ کارت محرمانه HPKE داده می‌شود. باید کارت‌هایی از زمین جمع کنید که مجموعشان با کارت دست شما ۱۱ شود.",
            objectiveFa = "کسب بیشترین امتیاز از ۲۰ امتیاز پایه هر دست به علاوه +۵ امتیاز هر «سور» تا رسیدن به سقف امتیاز هدف (۶۲ یا ۱۰۴).",
            basicRulesFa = listOf(
                "جمع ۱۱: کارت‌های عددی (آس=۱ تا ۱۰) یک یا چند کارت عددی روی زمین را برمی‌دارند به شرطی که مجموعشان دقیقاً ۱۱ شود.",
                "بی‌بی (Q) فقط بی‌بی و شاه (K) فقط شاه را برمی‌دارد.",
                "سرباز (J) تمام کارت‌های عددی و سرباز روی زمین را جارو می‌کند ولی هرگز بی‌بی یا شاه را برنمی‌دارد.",
                "سور (+۵ امتیاز): اگر با یک کارت زمین را کامل خالی کنید سور می‌گیرید (به جز نوبت آخر دست، زدن با سرباز در حالت پیش‌فرض، یا پس از رسیدن به ۵۰ در بازی ۶۲).",
                "۲۰ امتیاز هر دست: بیشترین خاج/گشنیز (۷ امتیاز)، ۱۰ خشت (۳)، ۲ خاج (۲)، هر آس (۱) و هر سرباز (۱). در بازی ۳ نفره اگر دو نفر در خاج مساوی شوند، ۷ امتیاز به نفر سوم می‌رسد!",
                "باقی‌مانده کارت‌های زمین پس از آخرین نوبت دست به آخرین جمع‌کننده می‌رسد (بدون سور)."
            ),
            howPlayersParticipateFa = "در نوبت خود یکی از کارت‌های دستتان را لمس کنید؛ کارت‌های قابل‌انتخاب زمین روشن می‌شوند و می‌توانید ترکیب ۱۱ را جمع کنید یا یک کارت روی زمین بیندازید.",
            winConditionFa = "رسیدن به امتیاز هدف ۶۲ یا ۱۰۴ (یا بیشترین امتیاز در بازی تک‌دستی) و در پایان دست جاری.",
            playerCountExplanationFa = "۲ بازیکن: ۶ موج؛ ۳ بازیکن: ۴ موج؛ ۴ بازیکن: ۳ موج به صورت تیمی ۲ به ۲ (صندلی‌های ۱ و ۳ در برابر ۲ و ۴)."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = ChaharBargConstants.KEY_MODE,
                titleFa = "حالت بازی چهاربرگ",
                whatItDoesFa = "بین حالت کلاسیک ۶۲ امتیازی، رقابتی ۱۰۴ امتیازی و چهاربرگ روباز (پاسور روباز) انتخاب می‌کند.",
                gameplayEffectFa = "سقف هدف و وجود مرحله رو کردن ۱ کارت در آغاز هر موج را تعیین می‌کند.",
                recommendedValueFa = "کلاسیک ۶۲ امتیازی",
                constraintsFa = "۲ تا ۴ بازیکن.",
                controlType = SettingControlType.SingleChoice(
                    options = ChaharBargMode.entries.map { SettingOptionFa(it.wireCode, it.titleFa) }
                )
            ),
            GameSettingSpec(
                key = ChaharBargConstants.KEY_TARGET_WIN_SCORE,
                titleFa = "سقف امتیاز پایان مسابقه",
                whatItDoesFa = "تعداد امتیاز لازم برای برنده شدن در مسابقه چنددستی.",
                gameplayEffectFa = "در حالت ۶۲ امتیازی پس از رسیدن به ۵۰ امتیاز، ثبت سور متوقف می‌شود.",
                recommendedValueFa = "۶۲ امتیاز",
                constraintsFa = "تک‌دستی (۰)، ۶۲ یا ۱۰۴ امتیاز.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "تک‌دستی (۱ دست کامل)"),
                        SettingOptionFa("62", "۶۲ امتیازی (استاندارد)"),
                        SettingOptionFa("104", "۱۰۴ امتیازی (رقابتی)")
                    )
                )
            ),
            GameSettingSpec(
                key = ChaharBargConstants.KEY_TURN_TIMER_SEC,
                titleFa = "تایمر هر نوبت",
                whatItDoesFa = "محدودیت زمانی روی ساعت منطقی اتاق برای بازی یا انتخاب روباز.",
                gameplayEffectFa = "در صورت اتمام زمان، کمترین کارت مجاز به صورت خودکار بازی می‌شود.",
                recommendedValueFa = "بدون تایمر",
                constraintsFa = "خاموش، ۲۰، ۳۰ یا ۴۵ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "بدون تایمر"),
                        SettingOptionFa("20", "۲۰ ثانیه"),
                        SettingOptionFa("30", "۳۰ ثانیه"),
                        SettingOptionFa("45", "۴۵ ثانیه")
                    )
                )
            ),
            GameSettingSpec(
                key = ChaharBargConstants.KEY_ALLOW_JACK_SUR_TEN,
                titleFa = "سور سرباز (+۱۰ امتیاز)",
                whatItDoesFa = "اجازه می‌دهد خالی کردن زمین با سرباز ۱۰ امتیاز سور حساب شود.",
                gameplayEffectFa = "به‌طور استاندارد خاموش است و خالی کردن زمین با سرباز سور محسوب نمی‌شود.",
                recommendedValueFa = "خاموش",
                constraintsFa = "قانون اختیاری محفل‌ها.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = ChaharBargConstants.KEY_LIMIT_MAX_THREE_CAPTURE,
                titleFa = "سقف ۳ کارت در هر جمع عددی",
                whatItDoesFa = "حداکثر ۳ کارت عددی زمین را در یک حرکت (به جز سرباز) قابل جمع کردن می‌کند.",
                gameplayEffectFa = "برای سادگی جمع‌کردن یا رعایت رسم برخی مناطق به کار می‌رود.",
                recommendedValueFa = "خاموش",
                constraintsFa = "بر سرباز اعمال نمی‌شود.",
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
        titleEn = "Chahar Barg (Pasoor)",
        descriptionEn = "Classic Iranian 52-card fishing game (2p solo, 3p free-for-all, 4p 2v2 cross-table) with HPKE wave confidentiality, Sum-to-11 capture, Sur, Roubaz mode, and 20-point scoring.",
        commandSchemaVersion = ChaharBargBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<ChaharBargCommand> = ChaharBargBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> = ChaharBargConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = ChaharBargConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «چهاربرگ / پاسور» معتبر نیستند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<ChaharBargMatchState, ChaharBargCommand> {
        val parsed = ChaharBargConfig.fromRawConfigMap(rawConfig).getOrElse { ChaharBargConfig() }
        val safeScore = if (parsed.targetWinScore in ChaharBargConstants.ALLOWED_TARGET_SCORES) {
            parsed.targetWinScore
        } else {
            ChaharBargConstants.DEFAULT_TARGET_WIN_SCORE
        }
        val safeTimer = if (parsed.turnTimerSeconds in ChaharBargConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            ChaharBargConstants.DEFAULT_TURN_TIMER_SEC
        }
        return ChaharBargStateMachine(
            rawConfig = parsed.copy(
                targetWinScore = safeScore,
                turnTimerSeconds = safeTimer
            ),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
