package com.example.game.esmfamil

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
 * اولین پلاگین بازی واقعی در «جمع‌بازی»: بازی محبوب دورهمی «اسم فامیل» (Name-Family-City).
 *
 * کاملاً سازگار با قرارداد [EngineBackedGamePlugin]، رجیستری کاتالوگ ([PluginVerifier])
 * و پل یکپارچه Raft + حاکمیت اتاق (`RoomAndGameStateMachine`).
 */
class EsmFamilGamePlugin : EngineBackedGamePlugin<EsmFamilMatchState, EsmFamilCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = EsmFamilConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "اسم فامیل",
        shortDescriptionFa = "واژه‌بازی کلاسیک دورهمی با حروف تصادفی فارسی، استاپ هم‌زمان، ستون‌های دلخواه و امتیازدهی ۵ و ۱۰ و ۲۰.",
        category = GameCategory.WORD,
        cardImageRes = R.drawable.img_esm_famil_1797354172028,
        playerLimit = PlayerLimitSpec(
            minPlayers = EsmFamilConstants.MIN_PLAYERS,
            maxPlayers = EsmFamilConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا در هر دو حالت «بدون میزبان (قفل آمادگی)» و «با میزبان انسانی»."
        ),
        guide = GameGuideFa(
            summaryFa = "در هر دور یک حرف فارسی به‌صورت قطعی و هم‌زمان برای همه انتخاب می‌شود و بازیکنان باید برای هر ستون واژه‌ای با همان حرف بنویسند.",
            objectiveFa = "نوشتن سریع‌تر و خلاقانه‌ترین واژه‌های معتبر فارسی برای کسب بیشترین مجموع امتیاز در پایان دورها.",
            basicRulesFa = listOf(
                "پیش‌نویس هر بازیکن در زمان نوشتن کاملاً محلی و خصوصی روی دستگاه خودش نگهداری می‌شود و پیش از استاپ نمایش داده نمی‌شود.",
                "با رسیدن تعداد دکمه‌های «استاپ» به حد نصاب تعیین‌شده (یا پایان زمان اختیاری دور)، دور به‌طور هم‌زمان برای همه قفل می‌شود.",
                "پس از قفل دور، پاسخ‌ها نرمال‌سازی شده و امتیاز پیشنهادی ۰ (خالی یا نادرست)، ۵ (تکراری)، ۱۰ (یکتا) و ۲۰ (تنها پاسخ صحیح ستون) محاسبه می‌شود.",
                "در مرحله بررسی، میزبان انسانی (در حالت با میزبان) یا اکثریت قاطع بازیکنان (در حالت بدون میزبان) می‌توانند امتیاز هر واژه را از میان ۰، ۵، ۱۰ یا ۲۰ نهایی کنند."
            ),
            howPlayersParticipateFa = "همه بازیکنان هم‌زمان در جدول ستون‌های خود می‌نویسند و پس از قفل دور در بررسی و تأیید امتیازها مشارکت می‌کنند.",
            winConditionFa = "بازیکنی که پس از پایان تمام دورها بیشترین امتیاز کل را کسب کند برنده است؛ امتیاز برابر به رتبه مشترک (۱، ۱، ۳) منجر می‌شود.",
            playerCountExplanationFa = "از ۲ تا ۱۲ نفر پشتیبانی می‌شود؛ هرچه تعداد بازیکنان بیشتر باشد رقابت برای نوشتن واژه‌های یکتا و گرفتن امتیاز ۱۰ یا ۲۰ هیجان‌انگیزتر است."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = EsmFamilConstants.KEY_CATEGORIES,
                titleFa = "ستون‌های بازی",
                whatItDoesFa = "فهرست دسته‌بندی‌هایی را که بازیکنان باید در هر دور پر کنند مشخص می‌کند (قابل افزودن، ویرایش، جابه‌جایی و حذف).",
                gameplayEffectFa = "تعداد بیشتر ستون‌ها زمان هر دور را طولانی‌تر و امتیاز هر دور را گسترده‌تر می‌کند.",
                recommendedValueFa = "۱۱ ستون کلاسیک (اسم، فامیل، شهر، کشور، میوه، غذا، رنگ، حیوان، اشیاء، شغل، ماشین)",
                constraintsFa = "حداقل ۱ و حداکثر ۱۵ ستون غیرتکراری و غیرخالی.",
                controlType = SettingControlType.CustomList(itemNameFa = "ستون")
            ),
            GameSettingSpec(
                key = EsmFamilConstants.KEY_TOTAL_ROUNDS,
                titleFa = "تعداد دورها",
                whatItDoesFa = "مشخص می‌کند مسابقه در چند دور با حروف فارسی برگزار شود.",
                gameplayEffectFa = "دورهای بیشتر فرصت جبران اختلاف امتیاز را افزایش می‌دهد و زمان کل بازی را طولانی‌تر می‌کند.",
                recommendedValueFa = "۵ دور",
                constraintsFa = "بین ۱ تا ۲۰ دور (با حروف غیرتکراری حداکثر ۲۰ دور از ۲۷ حرف استاندارد).",
                controlType = SettingControlType.Stepper(
                    min = EsmFamilConstants.MIN_ROUNDS,
                    max = EsmFamilConstants.MAX_ROUNDS,
                    step = 1,
                    unitFa = "دور"
                )
            ),
            GameSettingSpec(
                key = EsmFamilConstants.KEY_STOP_THRESHOLD,
                titleFa = "حد نصاب دکمه «استاپ»",
                whatItDoesFa = "تعیین می‌کند چند بازیکن باید دکمه «استاپ» را بزنند تا نوشتن برای همه قفل شود.",
                gameplayEffectFa = "مقدار ۱ سرعت و هیجان را به اوج می‌رساند و مقادیر بالاتر اجازه می‌دهد چند نفر جدول خود را تمام کنند. در صورت خروج بازیکن، حد نصاب به‌صورت خودکار با تعداد افراد فعال تطبیق می‌یابد.",
                recommendedValueFa = "۱ نفر (یا ۲ نفر در جمع‌های پرجمعیت)",
                constraintsFa = "بین ۱ تا تعداد بازیکنان فعال اتاق.",
                controlType = SettingControlType.Stepper(
                    min = 1,
                    max = EsmFamilConstants.MAX_PLAYERS,
                    step = 1,
                    unitFa = "نفر"
                )
            ),
            GameSettingSpec(
                key = EsmFamilConstants.KEY_ROUND_TIME_LIMIT_SEC,
                titleFa = "محدودیت زمان هر دور",
                whatItDoesFa = "سقف زمانی اختیاری برای پایان خودکار مرحله نوشتن (مقدار «بدون محدودیت» یعنی صرفاً با استاپ قفل می‌شود).",
                gameplayEffectFa = "فعال کردن تایمر از طولانی شدن بیش از حد دورها جلوگیری می‌کند و فشار زمانی متعادل ایجاد می‌کند.",
                recommendedValueFa = "بدون محدودیت (یا ۹۰ ثانیه)",
                constraintsFa = "بدون محدودیت (۰) یا بین ۳۰ تا ۶۰۰ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "بدون محدودیت زمانی"),
                        SettingOptionFa("60", "۶۰ ثانیه"),
                        SettingOptionFa("90", "۹۰ ثانیه"),
                        SettingOptionFa("120", "۱۲۰ ثانیه"),
                        SettingOptionFa("180", "۱۸۰ ثانیه")
                    )
                )
            ),
            GameSettingSpec(
                key = EsmFamilConstants.KEY_NON_REPEATING_LETTERS,
                titleFa = "حروف غیرتکراری",
                whatItDoesFa = "تضمین می‌کند در طول یک مسابقه هر حرف فارسی حداکثر یک بار انتخاب شود.",
                gameplayEffectFa = "تنوع دورها را حفظ می‌کند و مانع تکرار واژه‌های تکراری در دورهای متوالی می‌شود.",
                recommendedValueFa = "فعال",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "غیرتکراری",
                    offLabelFa = "مجاز به تکرار"
                )
            )
        ),
        capabilities = setOf(
            PluginCapability.TIMED_PHASES,
            PluginCapability.LOCAL_DRAFTS
        ),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = true
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Name-Family-City",
        descriptionEn = "Classic Persian party word game with deterministic letters, simultaneous STOP lock, custom categories, and {0, 5, 10, 20} scoring.",
        commandSchemaVersion = EsmFamilBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<EsmFamilCommand> = EsmFamilBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = EsmFamilConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = EsmFamilConfig.fromRawConfigMap(config)
        val cfg = parsed.getOrElse {
            return ConfigValidationResult.Invalid(
                listOf("مقادیر تنظیمات «اسم فامیل» قالب معتبر ندارند.")
            )
        }
        return cfg.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<EsmFamilMatchState, EsmFamilCommand> {
        val parsed = EsmFamilConfig.fromRawConfigMap(rawConfig).getOrElse { EsmFamilConfig() }
        val activeCount = participants.count { it.isActive }.coerceIn(
            EsmFamilConstants.MIN_PLAYERS,
            EsmFamilConstants.MAX_PLAYERS
        )
        val safeConfig = when (parsed.validate(activeCount)) {
            is ConfigValidationResult.Valid -> parsed
            is ConfigValidationResult.Invalid -> {
                val seenNormalized = HashSet<String>()
                val sanitizedCategories = parsed.categories
                    .map { it.trim().replace(EsmFamilConstants.CATEGORY_DELIMITER, " ").trim() }
                    .filter { cat ->
                        val norm = PersianWordNormalizer.normalize(cat)
                        cat.isNotEmpty() && norm.isNotEmpty() && seenNormalized.add(norm)
                    }
                    .take(EsmFamilConstants.MAX_CATEGORIES)
                    .ifEmpty { EsmFamilConstants.DEFAULT_CATEGORIES }
                val maxAllowedRounds = if (parsed.nonRepeatingLetters) {
                    minOf(EsmFamilConstants.MAX_ROUNDS, PersianWordNormalizer.STANDARD_PERSIAN_ALPHABET.size)
                } else {
                    EsmFamilConstants.MAX_ROUNDS
                }
                val sanitizedTimeLimitMs = parsed.roundTimeLimitMs?.let { rawMs ->
                    if (rawMs <= 0L) {
                        null
                    } else {
                        val clampedSec = (rawMs / 1_000L).coerceIn(
                            EsmFamilConstants.MIN_TIME_LIMIT_SEC.toLong(),
                            EsmFamilConstants.MAX_TIME_LIMIT_SEC.toLong()
                        )
                        clampedSec * 1_000L
                    }
                }
                val sanitizedLockGraceMs = parsed.lockFlushGraceMs.coerceIn(
                    EsmFamilConstants.MIN_LOCK_FLUSH_GRACE_MS,
                    EsmFamilConstants.MAX_LOCK_FLUSH_GRACE_MS
                )
                parsed.copy(
                    categories = sanitizedCategories,
                    stopThreshold = parsed.stopThreshold.coerceIn(1, activeCount),
                    totalRounds = parsed.totalRounds.coerceIn(
                        EsmFamilConstants.MIN_ROUNDS,
                        maxAllowedRounds
                    ),
                    roundTimeLimitMs = sanitizedTimeLimitMs,
                    lockFlushGraceMs = sanitizedLockGraceMs
                )
            }
        }
        return EsmFamilStateMachine(
            config = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
