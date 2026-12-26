package com.example.game.trivia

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
 * پلاگین رسمی بازی #۲۱: «اطلاعات عمومی» (Trivia / General Knowledge Quiz)
 * با ۳۲۰ سوال تأییدشده فارسی در ۸ موضوع، ۴ گونه مسابقه، ۳ راهنمای کلاسیک
 * و کدک باینری `JBTR` برای شبکه محلی.
 */
class TriviaGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_trivia
) : EngineBackedGamePlugin<TriviaMatchState, TriviaCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = TriviaConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "اطلاعات عمومی",
        shortDescriptionFa = "مسابقه پرهیجان اطلاعات عمومی با ۳۲۰ سوال فارسی در ۸ دسته، ۴ گونه بازی، ۳ راهنمای کلاسیک (۵۰/۵۰، زمان اضافه، تعویض) و رقابت هم‌زمان در تک‌نفره، یک‌گوشی و شبکه محلی.",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = 2,
            maxPlayers = TriviaConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲ تا ۶ بازیکن (تک‌نفره با ۱ تا ۳ ربات، یک‌گوشی ۲ تا ۶ نفره نوبتی، یا شبکه محلی هم‌زمان)."
        ),
        guide = GameGuideFa(
            summaryFa = "در استیج طلایی مسابقه اطلاعات عمومی به سوال‌های ۴ گزینه‌ای در ۸ موضوع گوناگون پاسخ دهید، از ۳ راهنمای کلاسیک استفاده کنید و با سرعت و زنجیره پاسخ درست صدرنشین شوید!",
            objectiveFa = "بیشترین امتیاز را از پاسخ درست، سریع و پیاپی به دست آورید (یا در حالت بقا با ۳ جان، آخرین بازمانده باشید).",
            basicRulesFa = listOf(
                "هر پاسخ درست ۱۰۰ امتیاز پایه + تا +۵۰ امتیاز پاداش سرعت + پاداش زنجیره پاسخ درست (Streak Bonus) دارد.",
                "در گونه «سرعتی ۸ ثانیه‌ای» ۵ سوال آخر امتیاز دوبرابر دارند!",
                "در گونه «بقا با ۳ جان»، هر پاسخ غلط یا اتمام زمان یک قلب کم می‌کند و با تمام شدن قلب‌ها حذف می‌شوید.",
                "در گونه «انتخاب موضوعی»، بازیکن نوبتی هر دور موضوع سوال بعدی را از ۳ کارت تصادفی انتخاب می‌کند.",
                "هر بازیکن در کل مسابقه یک بار می‌تواند از ۵۰/۵۰، +۱۰ ثانیه و تعویض سوال استفاده کند."
            ),
            howPlayersParticipateFa = "گزینه درست را پیش از پایان تایمر بزنید؛ پاسخ سایر بازیکنان در شبکه محلی تا لحظه اعلام جواب مخفی می‌ماند.",
            winConditionFa = "بالاترین امتیاز در پایان سوالات (یا تنها بازمانده زنده در حالت بقا).",
            playerCountExplanationFa = "مناسب برای بازی تک‌نفره با ربات، مهمانی‌های یک‌گوشی نوبتی ۲ تا ۶ نفره و مسابقه هم‌زمان روی شبکه محلی."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = TriviaConstants.KEY_VARIANT,
                titleFa = "گونه مسابقه",
                whatItDoesFa = "تعداد سوال‌ها، تایمر و قوانین امتیازدهی یا بقا را مشخص می‌کند.",
                gameplayEffectFa = "کلاسیک ۱۰ سوالی، بقا با ۳ جان، سرعتی ۸ ثانیه‌ای با امتیاز دوبرابر آخر، یا انتخاب موضوعی.",
                recommendedValueFa = "کلاسیک ۱۰ سوالی",
                constraintsFa = "یکی از ۴ گونه رسمی.",
                controlType = SettingControlType.SingleChoice(
                    options = TriviaVariant.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}")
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
        titleEn = "General Knowledge Trivia",
        descriptionEn = "TV quiz show style Persian Trivia game with 320 curated offline questions across 8 categories, 4 variants (Classic 10, Survival 3 Lives, Speed Blitz, Category Pick), 3 lifelines (50/50, +10s, Skip/Swap), category-specialized AI rivals, and JBTR LAN wire codec.",
        commandSchemaVersion = TriviaWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<TriviaCommand> = TriviaWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = TriviaRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = TriviaRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات مسابقه اطلاعات عمومی نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<TriviaMatchState, TriviaCommand> {
        val parsed = TriviaRulesConfig.fromRawConfigMap(rawConfig).getOrElse { TriviaRulesConfig() }
        return TriviaStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
