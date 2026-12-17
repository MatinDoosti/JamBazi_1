package com.example.game.khafashi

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
 * هشتمین پلاگین بازی واقعی «جمع‌بازی»: بازی پرهیجان حافظه و عکس‌العمل «خفاشی» (Biss 20)
 * برای ۲ تا ۱۲ بازیکن با ۴ سطح دشواری، ۳۵ جنگولک فارسی، قوانین مخفی‌شونده و تایمر ۳ ثانیه‌ای.
 */
class KhafashiGamePlugin : EngineBackedGamePlugin<KhafashiMatchState, KhafashiCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = KhafashiConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "خفاشی",
        shortDescriptionFa = "شمارش سریع ۱ تا ۲۰ با قوانین مخفی‌شونده حافظه‌ای، ۳۵ جنگولک بامزه و تایمر ۳ ثانیه‌ای برای ۲ تا ۱۲ نفر.",
        category = GameCategory.PARTY_ACTION,
        cardImageRes = R.drawable.img_khafashi_game_1797509033334,
        playerLimit = PlayerLimitSpec(
            minPlayers = KhafashiConstants.MIN_PLAYERS,
            maxPlayers = KhafashiConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا در هر دو حالت بدون میزبان و با میزبان انسانی برای ۲ تا ۱۲ بازیکن هم‌زمان."
        ),
        guide = GameGuideFa(
            summaryFa = "در آغاز بازی، جای دو عدد به‌طور دائم با هم عوض می‌شود. بازیکنان به‌نوبت از ۱ تا ۲۰ می‌شمارند؛ هر بار شمارش بی‌نقص به ۲۰ برسد، یک عدد جدید جایگزین یک «جنگولک» خنده‌دار می‌شود و قوانین قبلی مخفی می‌شوند تا فقط حافظه نجاتتان دهد!",
            objectiveFa = "زنده ماندن در دورهای شمارش ۱ تا ۲۰ با کمترین اشتباه تا فتح کامل همه مأموریت‌های سطح انتخاب‌شده.",
            basicRulesFa = listOf(
                "جابه‌جایی اولیه: قبل از دور اول، دو عدد روی صفحه با هم عوض می‌شوند (مثلاً به‌جای ۴ باید بگویید ۱۳ و برعکس).",
                "شمارش ۱ تا ۲۰: هر بازیکن در نوبت خود در مهلت کوتاه (پیش‌فرض ۳ ثانیه) عدد یا جنگولک متناظر را اجرا کرده و دکمه «انجام دادم / نفر بعدی» را می‌زند.",
                "قانون حافظه (مخفی‌شدن قوانین قبلی): هر مأموریت جدید پس از دور اول آشکار می‌شود و همه قوانین قبلی به صورت رو‌به‌پایین مخفی می‌شوند!",
                "اشتباه و داوری: اگر کسی عدد را اشتباه بگوید، جنگولک را جا بیندازد یا زمانش تمام شود، بازی به صفحه داوری می‌رود و پاسخ دقیق نشان داده می‌شود.",
                "شروع از ۱ پس از خطا: با تأیید اشتباه (+۱ خطا)، هیچ مأموریت تازه‌ای اضافه نمی‌شود و فرد خطاکار شمارش را از شماره ۱ از نو آغاز می‌کند.",
                "رقابتی یا دوستانه: در حالت رقابتی کم‌خطاترین‌ها برنده می‌شوند؛ در حالت دوستانه اگر همه مأموریت‌ها تمام شود کل جمع برنده است و فقط رسیدن به سقف خطا یک بازنده می‌سازد."
            ),
            howPlayersParticipateFa = "روی موبایل بازیکن صاحب نوبت دکمه بزرگ شمارش فعال می‌شود و همه بازیکنان می‌توانند با دکمه قرمز «اشتباه شد!» خطای لحظه‌ای را به داوری ببرند.",
            winConditionFa = "فتح و گذر بی‌نقص از تمام مأموریت‌های سطح دشواری (۶ تا ۱۸ مأموریت) یا باقی ماندن با کمترین خطا هنگام پر شدن سقف خطای یک بازیکن.",
            playerCountExplanationFa = "برای ۲ تا ۱۲ بازیکن بهینه شده است؛ از جمع‌های دونفره صمیمی تا مهمانی‌های شلوغ ۱۲ نفره."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = KhafashiConstants.KEY_DIFFICULTY,
                titleFa = "سطح دشواری و تعداد مأموریت",
                whatItDoesFa = "تعداد جنگولک‌هایی که باید در طول بازی کشف و با موفقیت از آن عبور کنید را مشخص می‌کند.",
                gameplayEffectFa = "از ۶ مأموریت سبک («بچه شدی؟») تا ۱۸ مأموریت حرفه‌ای («مرد افکن» که تمام ۲۰ عدد را درگیر می‌کند).",
                recommendedValueFa = "نقی معمولی (۱۰ مأموریت)",
                constraintsFa = "۶، ۱۰، ۱۴ یا ۱۸ مأموریت.",
                controlType = SettingControlType.SingleChoice(
                    options = KhafashiDifficulty.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} (${it.subtitleFa})")
                    }
                )
            ),
            GameSettingSpec(
                key = KhafashiConstants.KEY_SCORING_MODE,
                titleFa = "حالت برد و باخت",
                whatItDoesFa = "بین رقابت فردی بر سر کمترین خطا (رقابتی) یا همکاری جمعی (دوستانه) انتخاب می‌کند.",
                gameplayEffectFa = "در حالت دوستانه، اتمام کل مأموریت‌ها برد دسته جمعی است.",
                recommendedValueFa = "رقابتی",
                constraintsFa = "رقابتی یا دوستانه.",
                controlType = SettingControlType.SingleChoice(
                    options = KhafashiScoringMode.entries.map {
                        SettingOptionFa(it.wireCode, it.titleFa)
                    }
                )
            ),
            GameSettingSpec(
                key = KhafashiConstants.KEY_MISTAKE_LIMIT,
                titleFa = "سقف خطای مجاز هر بازیکن",
                whatItDoesFa = "تعداد اشتباه‌هایی که رسیدن به آن باعث پایان بازی می‌شود.",
                gameplayEffectFa = "سقف پایین‌تر بازی را کوتاه‌تر و حساس‌تر می‌کند.",
                recommendedValueFa = "۴ خطا",
                constraintsFa = "۳، ۴ یا ۵ خطا.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("3", "۳ خطا (سریع)"),
                        SettingOptionFa("4", "۴ خطا (استاندارد)"),
                        SettingOptionFa("5", "۵ خطا (طولانی)")
                    )
                )
            ),
            GameSettingSpec(
                key = KhafashiConstants.KEY_TURN_TIMER_SEC,
                titleFa = "مهلت زمانی هر شماره",
                whatItDoesFa = "تایمر لحظه‌ای بر پایه ساعت منطقی اتاق برای هر شماره در شمارش ۱ تا ۲۰.",
                gameplayEffectFa = "اگر مهلت ۳ یا ۵ ثانیه‌ای تمام شود، داوری خطای تاخیر باز می‌شود.",
                recommendedValueFa = "۳ ثانیه (پیشنهادی خفاشی)",
                constraintsFa = "۳ ثانیه، ۵ ثانیه یا بدون تایمر.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("3", "۳ ثانیه (استاندارد هیجانی)"),
                        SettingOptionFa("5", "۵ ثانیه (فرصت بیشتر)"),
                        SettingOptionFa("0", "بدون تایمر")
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
        titleEn = "Khafashi (Biss 20)",
        descriptionEn = "Fast-paced 2-12 player Persian memory & party counting game (1..20) with 4 difficulty levels, 35+ custom Jangoolak missions, hidden face-down rules, referee review, and 3s logical turn timer.",
        commandSchemaVersion = KhafashiBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<KhafashiCommand> = KhafashiBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = KhafashiConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = KhafashiConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «خفاشی» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<KhafashiMatchState, KhafashiCommand> {
        val parsed = KhafashiConfig.fromRawConfigMap(rawConfig).getOrElse { KhafashiConfig() }
        val safeLimit = if (parsed.mistakeLimit in KhafashiConstants.ALLOWED_MISTAKE_LIMITS) {
            parsed.mistakeLimit
        } else {
            KhafashiConstants.DEFAULT_MISTAKE_LIMIT
        }
        val safeTimer = if (parsed.turnTimerSeconds in KhafashiConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            KhafashiConstants.DEFAULT_TURN_TIMER_SEC
        }
        return KhafashiStateMachine(
            config = parsed.copy(
                mistakeLimit = safeLimit,
                turnTimerSeconds = safeTimer,
                customMissions = parsed.sanitizedCustomMissions()
            ),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
