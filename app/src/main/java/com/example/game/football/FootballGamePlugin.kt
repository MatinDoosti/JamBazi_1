package com.example.game.football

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
 * پلاگین رسمی بازی #۱۹: «فوتبال انگشتی» (Flick Football / Soccer Caps)
 * با موتور فیزیک دوبعدی ۱۰۰٪ قطعی Fixed-Point، ۴ گونه بازی، ۳ آرایش تیمی،
 * هوش مصنوعی مبتنی بر شبیه‌سازی پیش‌رو و کدک باینری `JBFB` برای شبکه محلی.
 */
class FootballGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_football
) : EngineBackedGamePlugin<FootballMatchState, FootballCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = FootballConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "فوتبال انگشتی",
        shortDescriptionFa = "مسابقه پرهیجان مهره‌ای با فیزیک دوبعدی قطعی، نشانه کششی تیروکمانی، ۴ گونه (کلاسیک، حرفه‌ای ۵مهره‌ای، ۲ دقیقه‌ای با گل طلایی و زمین یخی)، هوش مصنوعی هوشمند و حالت تک‌نفره، دو نفره و شبکه محلی.",
        category = GameCategory.PARTY_ACTION,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = FootballConstants.MIN_PLAYERS,
            maxPlayers = FootballConstants.MAX_PLAYERS,
            modeRestrictionsFa = "دقیقاً ۲ بازیکن (روبه‌روی ربات یا دوست)."
        ),
        guide = GameGuideFa(
            summaryFa = "یکی از مهره‌های تیم خود را به عقب بکشید، با خط هدف دقیقاً نشانه بگیرید و با رها کردن شوت بزنید تا توپ را وارد دروازه حریف کنید!",
            objectiveFa = "پیش از حریف به حد نصاب گل برسید یا در مسابقه ۲ دقیقه‌ای بیشترین گل را بزنید.",
            basicRulesFa = listOf(
                "مهره خود را به سمت مخالف جهت شوت بکشید؛ میزان کشش قدرت ضربه را کنترل می‌کند.",
                "گل زمانی ثبت می‌شود که تمام بدنه توپ از خط دروازه بین دو تیرک عبور کند.",
                "خطای گل مستقیم از ضربه شروع: در اولین ضربه شروع مسابقه (و پس از هر گل)، گل مستقیم حساب نمی‌شود، چیدمان ریست می‌شود و نوبت به حریف می‌رسد.",
                "نوبت فقط پس از توقف کامل توپ و تمام مهره‌ها به بازیکن مقابل منتقل می‌شود."
            ),
            howPlayersParticipateFa = "روی مهره تیم خود لمس کنید، به عقب بکشید و رها کنید. برای لغو ضربه، انگشت را روی مرکز مهره برگردانید.",
            winConditionFa = "کلاسیک و زمین یخی: ۲ گل، حرفه‌ای: ۳ گل، مسابقه‌ای: برتری در پایان ۲ دقیقه یا گل طلایی در تساوی.",
            playerCountExplanationFa = "طراحی‌شده برای دقیقاً ۲ بازیکن در سه حالت: تک‌نفره با هوش مصنوعی، دو نفره روی یک گوشی بدون پرده مزاحم، و شبکه محلی با شبیه‌سازی کاملاً همسان."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = FootballConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "تعداد مهره‌ها، تعداد گل قهرمانی، تایمر و اصطکاک زمین را تعیین می‌کند.",
                gameplayEffectFa = "حرفه‌ای با ۵ مهره، ۲ دقیقه‌ای با گل طلایی و زمین یخی با سر خوردن هیجان‌انگیز.",
                recommendedValueFa = "کلاسیک",
                constraintsFa = "یکی از ۴ گونه استاندارد.",
                controlType = SettingControlType.SingleChoice(
                    options = FootballVariant.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}")
                    }
                )
            ),
            GameSettingSpec(
                key = FootballConstants.KEY_FORMATION_P1,
                titleFa = "آرایش تیم",
                whatItDoesFa = "چیدمان اولیه مهره‌ها در ضربه شروع را مشخص می‌کند.",
                gameplayEffectFa = "متعادل ۱-۲-۱، تهاجمی ۱-۱-۲ یا دفاعی ۲-۱-۱.",
                recommendedValueFa = "متعادل ۱-۲-۱",
                constraintsFa = "یکی از ۳ آرایش تیمی.",
                controlType = SettingControlType.SingleChoice(
                    options = FootballFormation.entries.map {
                        SettingOptionFa(it.wireCode, it.titleFa)
                    }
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
        titleEn = "Flick Football",
        descriptionEn = "Deterministic 2D fixed-point physics Soccer Caps with pull-back slingshot aiming, 4 variants (Classic, Pro 5-cap, Timed 2-min Golden Goal, Ice Pitch), 3 formations, physics-rollout AI, and JBFB LAN wire codec.",
        commandSchemaVersion = FootballWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<FootballCommand> = FootballWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = FootballRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = FootballRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «فوتبال انگشتی» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<FootballMatchState, FootballCommand> {
        val parsed = FootballRulesConfig.fromRawConfigMap(rawConfig).getOrElse { FootballRulesConfig() }
        return FootballStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
