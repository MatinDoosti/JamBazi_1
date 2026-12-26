package com.example.game.golyapooch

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
 * پلاگین رسمی بازی #۲۲: «گل یا پوچ» (Gol ya Pooch)
 * شامل دوئل کلاسیک ۴ امتیازی، دوئل حرفه‌ای ۷ امتیازی با تک‌ضرب طلایی،
 * و نسخه تیمی اصیل ایرانی (۲×۲ و ۳×۳) با پوچ‌کنی و شاه‌گُل.
 */
class GolYaPoochGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_gol_ya_pooch
) : EngineBackedGamePlugin<GolYaPoochMatchState, GolYaPoochCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = GolYaPoochConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "گل یا پوچ",
        shortDescriptionFa = "بازی نوستالژیک ایرانی ذهن‌خوانی و بلوف با ۳ گونه (دوئل کلاسیک ۴، دوئل حرفه‌ای ۷ با تک‌ضرب ×۲ و تیمی اصیل ایرانی)، دست‌های انیمیشنی، هوش مصنوعی الگویاب و حالت‌های تک‌نفره، یک‌گوشی و شبکه محلی.",
        category = GameCategory.PARTY_ACTION,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = GolYaPoochConstants.MIN_PLAYERS,
            maxPlayers = GolYaPoochConstants.MAX_PLAYERS,
            allowedCounts = setOf(2, 4, 6),
            modeRestrictionsFa = "۲ نفره (دوئل کلاسیک/حرفه‌ای) یا ۴/۶ نفره (تیمی اصیل ایرانی ۲×۲ و ۳×۳)."
        ),
        guide = GameGuideFa(
            summaryFa = "یک نفر گُل طلایی را مخفیانه در یکی از مشت‌هایش پنهان می‌کند و طرف مقابل باید با خواندن ذهن و عادت‌ها، درست حدس بزند گُل کدام دست است!",
            objectiveFa = "اولین نفر یا تیمی باشید که به امتیاز هدف (۴ در دوئل کلاسیک، ۷ در دوئل حرفه‌ای و تیمی اصیل) می‌رسد.",
            basicRulesFa = listOf(
                "در دوئل کلاسیک ۴ امتیازی: پنهان‌کننده مخفیانه یکی از دو دست را برای گُل انتخاب می‌کند.",
                "حدس‌زننده یکی از مشت‌ها را لمس می‌کند: حدس درست (+۱ برای حدس‌زننده)، حدس اشتباه (+۱ برای پنهان‌کننده).",
                "بعد از هر حدس در حالت دوئل، جای پنهان‌کننده و حدس‌زننده عوض می‌شود!",
                "در دوئل حرفه‌ای ۷ امتیازی: هر بازیکن در کل بازی ۱ «تک‌ضرب طلایی ×۲» هنگام حدس زدن دارد.",
                "در تیمی اصیل ایرانی (۲×۲ یا ۳×۳): تیم حدس‌زننده می‌تواند دست‌های خالی را «پوچ‌کنی» کند و سپس «اعلام گُل!» بزند؛ امتیاز هفتم (شاه‌گُل) فقط با حدس یا دفاع مستقیم ثبت می‌شود."
            ),
            howPlayersParticipateFa = "در نقش پنهان‌کننده، دست مخفی را انتخاب کنید؛ در نقش حدس‌زننده، مشت مورد نظر را برای «اعلام گُل!» یا «پوچ‌کنی» لمس کنید.",
            winConditionFa = "رسیدن به امتیاز هدف (۴ یا ۷ امتیاز)؛ در حالت تیمی ثبت امتیاز آخر با قانون شاه‌گُل.",
            playerCountExplanationFa = "۲ بازیکن در دوئل‌های تک‌نفره/یک‌گوشی/LAN، یا ۴ و ۶ بازیکن در گونه تیمی اصیل ایرانی."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = GolYaPoochConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "حالت دوئل ۲ نفره یا تیمی اصیل ایرانی و امتیاز هدف را مشخص می‌کند.",
                gameplayEffectFa = "دوئل کلاسیک تا ۴ امتیاز، دوئل حرفه‌ای تا ۷ با تک‌ضرب طلایی، تیمی اصیل تا ۷ با پوچ‌کنی و شاه‌گُل.",
                recommendedValueFa = "دوئل کلاسیک ۴",
                constraintsFa = "یکی از ۳ گونه رسمی.",
                controlType = SettingControlType.SingleChoice(
                    options = GolYaPoochVariant.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}")
                    }
                )
            ),
            GameSettingSpec(
                key = GolYaPoochConstants.KEY_TEAM_SIZE,
                titleFa = "اندازه تیم (حالت تیمی)",
                whatItDoesFa = "تعداد نفرات هر تیم را در گونه تیمی اصیل ایرانی مشخص می‌کند.",
                gameplayEffectFa = "۲×۲ (۴ دست هم‌زمان) یا ۳×۳ (۶ دست هم‌زمان).",
                recommendedValueFa = "۲ به ۲",
                constraintsFa = "۲ یا ۳ نفر در هر تیم.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("2", "۲ به ۲ (۴ بازیکن)"),
                        SettingOptionFa("3", "۳ به ۳ (۶ بازیکن)")
                    )
                )
            )
        ),
        capabilities = setOf(PluginCapability.HIDDEN_INFORMATION),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Gol ya Pooch",
        descriptionEn = "Classic Iranian hand-guessing mind game featuring Classic Duel (4 pts), Pro Duel (7 pts with Tak-Zarb ×2), and Authentic Team Party (2v2/3v3 with Pooch-koni & Shah-Gol), sculpted animated Canvas hands, psychological Markov-1 AI, strict anti-leak redaction, and JBGP LAN wire codec.",
        commandSchemaVersion = GolYaPoochWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<GolYaPoochCommand> = GolYaPoochWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = GolYaPoochRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = GolYaPoochRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «گل یا پوچ» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<GolYaPoochMatchState, GolYaPoochCommand> {
        val parsed = GolYaPoochRulesConfig.fromRawConfigMap(rawConfig).getOrElse { GolYaPoochRulesConfig() }
        return GolYaPoochStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
