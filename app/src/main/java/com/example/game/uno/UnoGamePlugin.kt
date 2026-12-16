package com.example.game.uno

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
 * پنجمین پلاگین بازی واقعی «جمع‌بازی»: بازی کارتی و مهیج «اونو» (UNO)
 * با خط‌لوله محرمانه HPKE روی دسته‌کارت مخفی (`com.example.game.carddeck.*`) و تعهد SHA-256 اسلات‌به‌اسلات.
 */
class UnoGamePlugin : EngineBackedGamePlugin<UnoMatchState, UnoCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = UnoConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "اونو",
        shortDescriptionFa = "بازی کارتی پرهیجان با ۵ حالت کلاسیک، دورهمی، فلیپ (دوطرفه)، بی‌رحم (No Mercy) و آل وایلد (تمام‌وحشی) با محرمانگی کامل دست بازیکنان روی HPKE.",
        category = GameCategory.CARD,
        cardImageRes = R.drawable.img_uno_game_1797435012738,
        playerLimit = PlayerLimitSpec(
            minPlayers = UnoConstants.MIN_PLAYERS,
            maxPlayers = UnoConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲ تا ۱۰ بازیکن با محرمانگی HPKE (دسته‌کارت ۱۰۸ تا ۱۱۲تایی استاندارد برای ۲–۶ نفر و دوبل برای ۷–۱۰ نفر)."
        ),
        guide = GameGuideFa(
            summaryFa = "در آغاز هر راند به هر بازیکن ۷ کارت محرمانه و مهروموم‌شده با HPKE داده می‌شود. علاوه بر اونو کلاسیک و دورهمی، می‌توانید حالت‌های فلیپ (دوطرفه)، بی‌رحم (No Mercy) و آل وایلد (تمام‌وحشی) را نیز تجربه کنید.",
            objectiveFa = "نخستین بازیکنی که تمام کارت‌های دست خود را خالی کند (یا در حالت بی‌رحم آخرین بازمانده باشد) برنده راند می‌شود و تا رسیدن به امتیاز هدف پیش می‌رود.",
            basicRulesFa = listOf(
                "کارت‌های دست هر بازیکن صرفاً برای کلید HPKE همان گوشی رمزگشایی می‌شوند و حتی در حافظه SQLite هم متن‌ساده ذخیره نمی‌شوند.",
                "در حالت «اونو فلیپ (دوطرفه)» هر کارت دو رو دارد: سمت روشن (+۱ و +۲ وحشی) و سمت تاریک (+۵، پرش همه و بکش تا رنگ)؛ کارت برگرداندن کل میز و دست‌ها را می‌چرخاند.",
                "در حالت «اونو بی‌رحم (No Mercy)» قانون حذف ۲۵+ کارت، انباشتن صعودی (+۲/+۴/+۶/+۱۰)، تخلیه هم‌رنگ، رولت رنگ و قانون اجباری ۷-۰ فعال است.",
                "در حالت «اونو آل وایلد (تمام‌وحشی)» همه کارت‌ها وحشی هستند و بدون نیاز به تطبیق یا انتخاب رنگ بازی می‌شوند؛ شامل پرش ۲ نفر، +۲ هدفمند و تعویض اجباری دست.",
                "هنگامی که به ۱ یا ۲ کارت می‌رسید دکمه «تک کارت!» را بزنید؛ اگر فراموش کنید، رقبا قبل از نوبت بعدی مچتان را می‌گیرند (+۲ جریمه)."
            ),
            howPlayersParticipateFa = "در نوبت خود کارت مجاز را لمس کنید (برای کارت‌های وحشی رنگ یا هدف را برگزینید) یا یک کارت از دسته بکشید.",
            winConditionFa = "اولین کسی که به امتیاز هدف برسد (یا تک‌راند را ببرد / آخرین بازمانده در بی‌رحم باشد) قهرمان مسابقه اونو خواهد بود.",
            playerCountExplanationFa = "مناسب برای ۲ تا ۱۰ بازیکن روی یک اتاق آفلاین بدون اینترنت."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = UnoConstants.KEY_MODE,
                titleFa = "حالت بازی اونو",
                whatItDoesFa = "بین ۵ حالت دورهمی، کلاسیک، فلیپ (دوطرفه)، بی‌رحم (No Mercy) و آل وایلد انتخاب می‌کند.",
                gameplayEffectFa = "هر حالت دسته کارت و قوانین ویژه خود را روی موتور HPKE و تعهد SHA-256 اجرا می‌کند.",
                recommendedValueFa = "اونو دورهمی (انباشتی)",
                constraintsFa = "۲ تا ۱۰ بازیکن.",
                controlType = SettingControlType.SingleChoice(
                    options = UnoMode.entries.map { SettingOptionFa(it.wireCode, it.titleFa) }
                )
            ),
            GameSettingSpec(
                key = UnoConstants.KEY_TARGET_SCORE,
                titleFa = "امتیاز هدف قهرمانی",
                whatItDoesFa = "سقف امتیازی که پس از پایان راندها باعث اتمام مسابقه می‌شود.",
                gameplayEffectFa = "می‌توانید تک‌دستی (یک راند)، ۱۰۰، ۲۵۰ یا ۵۰۰ امتیاز را برگزینید.",
                recommendedValueFa = "۲۵۰ امتیاز",
                constraintsFa = "تک‌دستی، ۱۰۰، ۲۵۰ یا ۵۰۰.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "تک‌دستی (۱ راند)"),
                        SettingOptionFa("100", "۱۰۰ امتیاز"),
                        SettingOptionFa("250", "۲۵۰ امتیاز"),
                        SettingOptionFa("500", "۵۰۰ امتیاز")
                    )
                )
            ),
            GameSettingSpec(
                key = UnoConstants.KEY_TURN_TIMER_SEC,
                titleFa = "تایمر هر نوبت",
                whatItDoesFa = "محدودیت زمانی برای هر نوبت روی ساعت منطقی اتاق.",
                gameplayEffectFa = "با اتمام زمان، به‌طور خودکار کارت کشیده یا جریمه پذیرفته می‌شود.",
                recommendedValueFa = "بدون تایمر (آرام)",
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
                key = UnoConstants.KEY_MERCY_LIMIT,
                titleFa = "سقف کارت حذف (حالت بی‌رحم)",
                whatItDoesFa = "حداکثر کارت مجاز در دست پیش از حذف خودکار بازیکن در حالت No Mercy.",
                gameplayEffectFa = "اگر تعداد کارت‌های بازیکن به این حد برسد بلافاصله از راند حذف می‌شود.",
                recommendedValueFa = "۲۵ کارت (استاندارد)",
                constraintsFa = "۲۰، ۲۵ یا ۳۰ کارت در حالت اونو بی‌رحم.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("20", "۲۰ کارت"),
                        SettingOptionFa("25", "۲۵ کارت"),
                        SettingOptionFa("30", "۳۰ کارت")
                    )
                )
            ),
            GameSettingSpec(
                key = UnoConstants.KEY_SEVEN_ZERO,
                titleFa = "قانون ۷-۰ (دورهمی / بی‌رحم)",
                whatItDoesFa = "بازی کردن کارت ۷ دست را با بازیکن دلخواه عوض می‌کند و کارت ۰ همه دست‌ها را می‌چرخاند.",
                gameplayEffectFa = "انتقال دست به‌طور کامل با رمزنگاری HPKE انجام می‌شود (در حالت بی‌رحم همیشه فعال است).",
                recommendedValueFa = "خاموش (در دورهمی)",
                constraintsFa = "در دورهمی اختیاری و در بی‌رحم اجباری است.",
                controlType = SettingControlType.Toggle(onLabelFa = "فعال", offLabelFa = "غیرفعال")
            ),
            GameSettingSpec(
                key = UnoConstants.KEY_ENFORCE_UNO_CALLOUT,
                titleFa = "الزام فریاد «تک کارت!»",
                whatItDoesFa = "فراموشی اعلام تک‌کارت را با جریمه +۲ کارت تنبیه می‌کند.",
                gameplayEffectFa = "رقبا می‌توانند مچ بازیکن با ۱ کارت را بگیرند.",
                recommendedValueFa = "روشن",
                constraintsFa = "پیشنهاد استاندارد بازی اونو.",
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
        titleEn = "UNO",
        descriptionEn = "Classic, Party Stacking, UNO Flip, No Mercy, and All Wild powered by reusable HPKE deck/hand confidentiality.",
        commandSchemaVersion = UnoBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<UnoCommand> = UnoBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> = UnoConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = UnoConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «اونو» معتبر نیستند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<UnoMatchState, UnoCommand> {
        val parsed = UnoConfig.fromRawConfigMap(rawConfig).getOrElse { UnoConfig() }
        val safeTarget = if (parsed.targetWinScore in UnoConstants.ALLOWED_TARGET_SCORES) {
            parsed.targetWinScore
        } else {
            UnoConstants.DEFAULT_TARGET_SCORE
        }
        val safeTimer = if (parsed.turnTimerSeconds in UnoConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            UnoConstants.DEFAULT_TURN_TIMER_SEC
        }
        val safeMercy = if (parsed.mercyHandLimit in UnoConstants.ALLOWED_MERCY_LIMITS) {
            parsed.mercyHandLimit
        } else {
            UnoConstants.DEFAULT_MERCY_LIMIT
        }
        return UnoStateMachine(
            rawConfig = parsed.copy(
                targetWinScore = safeTarget,
                turnTimerSeconds = safeTimer,
                mercyHandLimit = safeMercy
            ),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
