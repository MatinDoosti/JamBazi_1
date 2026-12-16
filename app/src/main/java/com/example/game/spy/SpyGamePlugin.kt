package com.example.game.spy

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
 * سومین پلاگین بازی واقعی «جمع‌بازی»: بازی استنتاج اجتماعی و نقش مخفی «جاسوس» (Spy)
 * با پشتیبانی از ۵ حالت محبوب: ساده، کلاسیک (بانقش)، جاسوس سیاه (کلانتر/جوکر)، جاسوس کور (کلمات مشابه/خبرچین) و مستر وایت.
 *
 * نخستین بازی با وضعیت مخفی واقعی روی خط‌لوله رمزنگاری HPKE (RFC 9180) با ضمانت
 * صفر بایت متن ساده در لاگ Raft، پایگاه‌داده SQLite و ترافیک شبکه، همراه با
 * راستی‌آزمایی قطعی SHA-256 در پایان هر راند.
 */
class SpyGamePlugin : EngineBackedGamePlugin<SpyMatchState, SpyCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = SpyConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 2,
        stateSchemaVersion = 2,
        titleFa = "جاسوس",
        shortDescriptionFa = "بازی استنتاج اجتماعی و نقش مخفی در ۵ حالت محبوب (ساده، کلاسیک، جاسوس سیاه، جاسوس کور و مستر وایت) با رمزنگاری اختصاصی HPKE.",
        category = GameCategory.HIDDEN_ROLE,
        cardImageRes = R.drawable.img_spy_game_1797365335240,
        playerLimit = PlayerLimitSpec(
            minPlayers = SpyConstants.MIN_PLAYERS,
            maxPlayers = SpyConstants.MAX_PLAYERS,
            modeRestrictionsFa = "حالت‌های ساده و کلاسیک برای ۳ تا ۱۲ نفر؛ حالت‌های جاسوس سیاه، جاسوس کور و مستر وایت برای ۴ تا ۱۲ بازیکن فعال."
        ),
        guide = GameGuideFa(
            summaryFa = "همه شهروندان مکان یا کلمه مخفی می‌گیرند؛ در حالت‌های پیشرفته کلانتر، جوکر، خبرچین، جاسوس کور و مستر وایت هم وارد میدان می‌شوند!",
            objectiveFa = "شهروندان باید نفوذی‌ها را شناسایی کنند و تیم جاسوس باید لو نرود یا کلمه/مکان را تشخیص دهد.",
            basicRulesFa = listOf(
                "در آغاز هر راند، کارت نقش هر بازیکن با رمزنگاری HPKE فقط برای دستگاه خودش مهروموم می‌شود و هیچ متن ساده‌ای در شبکه یا حافظه مشترک ثبت نمی‌شود.",
                "در حالت «جاسوس سیاه» (۴+ نفر)، کلانتر یک تیر مستقیم برای حذف مشکوک در گفتگو دارد و جوکر اگر با رأی یا تیر حذف شود بازی را به نفع تیم جاسوس می‌برد.",
                "در حالت «جاسوس کور» (۴+ نفر)، جاسوس کور به‌جای پیام جاسوس، یک کلمه نزدیک دریافت می‌کند و خودش هم نمی‌داند جاسوس است؛ خبرچین اختیاری او را می‌شناسد.",
                "در حالت «مستر وایت» (۴+ نفر)، حذف بازیکنان مرحله‌ای است و مستر وایت پس از حذف شدن یک فرصت حدس متنی کلمه شهروندان را دارد.",
                "در پایان هر راند، تمام نقش‌ها و کلمات/مکان‌ها همراه با تأیید رمزنگاری SHA-256 افشا و امتیازها ثبت می‌شوند (شهروندان ۲+ و شروع‌کننده اتهام موفق ۱+، تیم جاسوس ۴+)."
            ),
            howPlayersParticipateFa = "کارت نقش هر بازیکن روی صفحه گوشی خودش با سپر ضدنگاه‌کردن باز می‌شود و در حالت جاسوس کور، ظاهر کارت شهروند و جاسوس کور کاملاً یکسان است.",
            winConditionFa = "پس از پایان تمام راندها، بازیکنی که بیشترین امتیاز تجمعی را در رتبه‌بندی مسابقه‌ای (۱، ۱، ۳) کسب کرده باشد برنده است.",
            playerCountExplanationFa = "حالت ساده و کلاسیک: ۳ تا ۱۲ نفر؛ جاسوس سیاه، جاسوس کور و مستر وایت: ۴ تا ۱۲ نفر."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = SpyConstants.KEY_VARIANT_MODE,
                titleFa = "حالت بازی جاسوس",
                whatItDoesFa = "ساختار نقش‌ها و قواعد راند را بین ۵ حالت محبوب تغییر می‌دهد.",
                gameplayEffectFa = "ساده، کلاسیک بانقش، جاسوس سیاه (کلانتر و جوکر)، جاسوس کور (کلمات مشابه) یا مستر وایت (حذف مرحله‌ای و حدس متنی).",
                recommendedValueFa = "ساده (یا جاسوس سیاه برای جمع‌های ۴+ نفر)",
                constraintsFa = "حالت‌های ویژه نیازمند حداقل ۴ بازیکن فعال هستند.",
                controlType = SettingControlType.SingleChoice(
                    options = SpyVariantMode.entries.map { SettingOptionFa(it.wireCode, it.titleFa) }
                )
            ),
            GameSettingSpec(
                key = SpyConstants.KEY_SPY_COUNT,
                titleFa = "تعداد جاسوس / نفوذی",
                whatItDoesFa = "مشخص می‌کند در هر راند چند نفر نقش جاسوس یا نفوذی داشته باشند.",
                gameplayEffectFa = "تعداد بیشتر در جمع‌های بزرگ‌تر (۷ تا ۱۲ نفر) چالش استنتاج را دوچندان می‌کند.",
                recommendedValueFa = "۱ جاسوس (برای ۳ تا ۶ نفر) یا ۲ جاسوس (برای ۷ تا ۱۲ نفر)",
                constraintsFa = "از ۱ تا ۳ نفر و همواره کمتر از نصف بازیکنان فعال.",
                controlType = SettingControlType.Stepper(
                    min = SpyConstants.MIN_SPIES,
                    max = SpyConstants.MAX_SPIES,
                    step = 1,
                    unitFa = "نفر"
                )
            ),
            GameSettingSpec(
                key = SpyConstants.KEY_TOTAL_ROUNDS,
                titleFa = "تعداد راندها",
                whatItDoesFa = "تعداد دورهای مسابقه با مکان‌ها یا جفت‌کلمات غیرتکراری را مشخص می‌کند.",
                gameplayEffectFa = "راندهای بیشتر فرصت برابرتری برای همه نقش‌ها ایجاد می‌کند.",
                recommendedValueFa = "۳ راند",
                constraintsFa = "از ۱ تا ۱۰ راند.",
                controlType = SettingControlType.Stepper(
                    min = SpyConstants.MIN_ROUNDS,
                    max = SpyConstants.MAX_ROUNDS,
                    step = 1,
                    unitFa = "راند"
                )
            ),
            GameSettingSpec(
                key = SpyConstants.KEY_ROUND_DURATION_SEC,
                titleFa = "زمان گفتگو در هر راند",
                whatItDoesFa = "مهلت پرسش و پاسخ هر راند بر پایه ساعت منطقی اجماعی اتاق را تعیین می‌کند.",
                gameplayEffectFa = "با پایان زمان گفتگو، بازی به‌طور خودکار وارد رأی‌گیری نهایی می‌شود.",
                recommendedValueFa = "۵ دقیقه",
                constraintsFa = "۳، ۵، ۷ یا ۱۰ دقیقه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("180", "۳ دقیقه"),
                        SettingOptionFa("300", "۵ دقیقه"),
                        SettingOptionFa("420", "۷ دقیقه"),
                        SettingOptionFa("600", "۱۰ دقیقه")
                    )
                )
            ),
            GameSettingSpec(
                key = SpyConstants.KEY_SHOW_LOCATION_ROLES,
                titleFa = "نمایش نقش در مکان (حالت کلاسیک)",
                whatItDoesFa = "در حالت مکان‌محور، علاوه بر نام مکان، به هر شهروند یک نقش اختصاصی درون آن مکان می‌دهد.",
                gameplayEffectFa = "پرسش‌ها را هدفمندتر و واقعی‌تر می‌کند.",
                recommendedValueFa = "خاموش (حالت ساده)",
                constraintsFa = "در حالت‌های ساده و کلاسیک قابل تغییر است.",
                controlType = SettingControlType.Toggle(onLabelFa = "کلاسیک", offLabelFa = "ساده")
            ),
            GameSettingSpec(
                key = SpyConstants.KEY_SPIES_KNOW_EACH_OTHER,
                titleFa = "شناخت جاسوس‌ها از یکدیگر",
                whatItDoesFa = "در بازی‌های دارای بیش از یک جاسوس آگاه، نام هم‌تیمی در کارت مخفی آن‌ها نمایش داده می‌شود.",
                gameplayEffectFa = "همکاری پنهان میان جاسوس‌ها را ممکن می‌کند.",
                recommendedValueFa = "خاموش",
                constraintsFa = "موثر هنگام انتخاب ۲ یا ۳ جاسوس.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = SpyConstants.KEY_ALLOW_SPY_LAST_CHANCE_GUESS,
                titleFa = "فرصت حدس نهایی برای جاسوس",
                whatItDoesFa = "اگر جاسوس در رأی‌گیری شناسایی شود، یک فرصت ۳۰ ثانیه‌ای برای حدس دقیق مکان مخفی خواهد داشت.",
                gameplayEffectFa = "هیجان بازی را تا لحظه پایانی حفظ می‌کند.",
                recommendedValueFa = "روشن",
                constraintsFa = "در حالت‌های مکان‌محور قابل تنظیم است.",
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
        titleEn = "Spy",
        descriptionEn = "Social deduction hidden-role party game with 5 modes (Simple, Classic, Black Spy, Blind Spy, Mr. White), per-player HPKE sealed cards, and SHA-256 reveal commitments.",
        commandSchemaVersion = SpyBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<SpyCommand> = SpyBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> = SpyConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = SpyConfig.fromRawConfigMap(config)
        val cfg = parsed.getOrElse {
            return ConfigValidationResult.Invalid(
                listOf("مقادیر تنظیمات بازی «جاسوس» قالب معتبر ندارند.")
            )
        }
        return cfg.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<SpyMatchState, SpyCommand> {
        val parsed = SpyConfig.fromRawConfigMap(rawConfig).getOrElse { SpyConfig() }
        val resolvedMode = parsed.resolvedVariantMode
        val activeCount = participants.count { it.isActive }.coerceAtLeast(resolvedMode.minPlayers)
        val clampedSpy = if (resolvedMode == SpyVariantMode.MR_WHITE && !parsed.enableUndercoverInMrWhite) {
            parsed.spyCount.coerceIn(SpyConstants.MIN_SPIES, SpyConstants.MAX_SPIES)
        } else {
            parsed.effectiveSpyCount(activeCount)
        }
        val safeConfig = parsed.copy(
            variantMode = resolvedMode,
            spyCount = clampedSpy,
            totalRounds = parsed.totalRounds.coerceIn(SpyConstants.MIN_ROUNDS, SpyConstants.MAX_ROUNDS),
            roundDurationSeconds = if (parsed.roundDurationSeconds in SpyConstants.ALLOWED_ROUND_DURATIONS_SEC) {
                parsed.roundDurationSeconds
            } else {
                SpyConstants.DEFAULT_ROUND_DURATION_SEC
            }
        )
        return SpyStateMachine(
            config = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
