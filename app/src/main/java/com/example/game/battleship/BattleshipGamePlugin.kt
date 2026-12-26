package com.example.game.battleship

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
 * پلاگین رسمی بازی #۱۸: «نبرد دریایی» (Battleship) با ۴ گونه بازی،
 * هوش مصنوعی Hunt-and-Target / Heatmap و کدک باینری `JBBS` برای شبکه محلی.
 */
class BattleshipGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_battleship
) : EngineBackedGamePlugin<BattleshipMatchState, BattleshipCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = BattleshipConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "نبرد دریایی",
        shortDescriptionFa = "جنگ تاکتیکی دو ناوگان با ۴ گونه (کلاسیک ۱۰×۱۰، سریع ۸×۸، رگباری Salvo و رادار سونار)، کشتی‌های طراحی‌شده، هوش مصنوعی هوشمند و حالت تک‌نفره، دو نفره و شبکه محلی.",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = BattleshipConstants.MIN_PLAYERS,
            maxPlayers = BattleshipConstants.MAX_PLAYERS,
            modeRestrictionsFa = "دقیقاً ۲ بازیکن (روبه‌روی ربات یا دوست)."
        ),
        guide = GameGuideFa(
            summaryFa = "ناوگان خود را مخفیانه روی اقیانوس بچینید و پیش از آنکه حریف کشتی‌های شما را غرق کند، ناوگان دشمن را کشف و منهدم کنید.",
            objectiveFa = "تمام کشتی‌های حریف را پیدا کرده و ۱۰۰٪ ناوگان دشمن را غرق کنید.",
            basicRulesFa = listOf(
                "ابتدا هر دو بازیکن ناوگان خود را به‌صورت افقی یا عمودی روی صفحه می‌چینند (در دو نفره یک‌گوشی با پرده حریم خصوصی).",
                "با لمس خانه‌های صفحه دشمن شلیک کنید. هر اصابت یک شلیک جایزه می‌دهد (در گونه Salvo رگبار هم‌زمان پرتاب می‌شود).",
                "با غرق شدن هر کشتی، بدنه کامل آن آشکار می‌شود و در حالت «بدون چسبیدن کشتی‌ها»، آب‌های اطراف آن به‌طور خودکار پاک‌سازی می‌شوند.",
                "در گونه «رادار سونار» هر بازیکن ۲ اسکن ۳×۳ دارد که تعداد خانه‌های دارای کشتی را بدون افشای مکان دقیق نشان می‌دهد."
            ),
            howPlayersParticipateFa = "در فاز چیدمان کشتی‌ها را قرار دهید و دکمه «آماده‌ام» را بزنید. در فاز نبرد، با شلیک دقیق و استفاده از رادار به ناوگان دشمن حمله کنید.",
            winConditionFa = "اولین بازیکنی که تمام کشتی‌های حریف را غرق کند یا حریف تسلیم شود.",
            playerCountExplanationFa = "طراحی‌شده برای دقیقاً ۲ بازیکن در سه حالت: تک‌نفره با هوش مصنوعی، دو نفره روی یک گوشی و شبکه محلی."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = BattleshipConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "اندازه صفحه، تعداد کشتی‌ها و قوانین ویژه مانند رگبار یا رادار سونار را تعیین می‌کند.",
                gameplayEffectFa = "سریع ۸×۸ کوتاه‌تر است، رگباری نوبت‌های چندشلیک دارد و رادار سونار ۲ اسکن ۳×۳ می‌دهد.",
                recommendedValueFa = "کلاسیک ۱۰×۱۰",
                constraintsFa = "یکی از ۴ گونه استاندارد.",
                controlType = SettingControlType.SingleChoice(
                    options = BattleshipVariant.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}")
                    }
                )
            ),
            GameSettingSpec(
                key = BattleshipConstants.KEY_NO_ADJACENT,
                titleFa = "بدون چسبیدن کشتی‌ها",
                whatItDoesFa = "از قرار گرفتن دو کشتی در کنار هم (حتی مورب) جلوگیری می‌کند.",
                gameplayEffectFa = "با غرق شدن هر کشتی، خانه‌های اطراف آن به‌صورت خودکار به‌عنوان آب خالی علامت‌گذاری می‌شوند.",
                recommendedValueFa = "روشن",
                constraintsFa = "روشن یا خاموش.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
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
        titleEn = "Battleship",
        descriptionEn = "Tactical 2-player Naval Battle with Classic 10x10, Quick 8x8, Salvo Volley, and Radar Sonar variants, Hunt-and-Target/Heatmap AI, illustrated hulls, strict confidentiality, and JBBS LAN wire codec.",
        commandSchemaVersion = BattleshipWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<BattleshipCommand> = BattleshipWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = BattleshipRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = BattleshipRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «نبرد دریایی» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<BattleshipMatchState, BattleshipCommand> {
        val parsed = BattleshipRulesConfig.fromRawConfigMap(rawConfig).getOrElse { BattleshipRulesConfig() }
        return BattleshipStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
