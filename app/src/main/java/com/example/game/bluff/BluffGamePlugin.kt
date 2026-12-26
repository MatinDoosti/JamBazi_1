package com.example.game.bluff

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
 * پلاگین رسمی بازی #۲۰: «بلوف» (Bluff / Cheat / I Doubt It)
 * با ۳ گونه بازی (کلاسیک ایرانی، صعودی پشت‌سرهم، سریع ۳۲ کارتی)،
 * هوش مصنوعی شمارش کارت و بلوف‌زن احتمالی، و کدک باینری `JBBL` برای شبکه محلی.
 */
class BluffGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_bluff
) : EngineBackedGamePlugin<BluffMatchState, BluffCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = BluffConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "بلوف",
        shortDescriptionFa = "بازی کارتی پرهیجان فریب و حدس دروغ با ۳ گونه (کلاسیک ایرانی، صعودی پشت‌سرهم، سریع ۳۲ کارتی)، هوش مصنوعی شمارش کارت و نمایش سه‌بعدی رو شدن دست در تک‌نفره، یک‌گوشی و شبکه محلی.",
        category = GameCategory.CARD,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = BluffConstants.MIN_PLAYERS,
            maxPlayers = BluffConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲ تا ۶ بازیکن (تک‌نفره با ربات، یک‌گوشی با پرده حریم خصوصی، یا شبکه محلی)."
        ),
        guide = GameGuideFa(
            summaryFa = "کارت‌هایتان را به‌صورت رو‌به‌پایین روی میز بگذارید و ادعا کنید همگی از یک رتبه هستند. حریفان می‌توانند باور کنند، پاس بدهند یا فریاد بزنند: «بلوف!»",
            objectiveFa = "اولین بازیکنی باشید که تمام کارت‌های دستش را خالی می‌کند (و از آخرین چالش «بلوف!» جان سالم به در می‌برد).",
            basicRulesFa = listOf(
                "در گونه کلاسیک ایرانی، شروع‌کننده دور هر رتبه‌ای (آس تا شاه) را انتخاب می‌کند و ۱ تا ۴ کارت رو‌به‌پایین می‌گذارد.",
                "نفرات بعدی می‌توانند ۱ تا ۴ کارت با همان رتبه ادعاشده بگذارند، «پاس» بدهند، یا روی آخرین دسته «بلوف!» بزنند.",
                "اگر همه پاس بدهند، دسته وسط می‌سوزد و آخرین نفری که بازی کرده دور جدید را با هر رتبه‌ای شروع می‌کند.",
                "با «بلوف!» فقط آخرین دسته رو می‌شود: اگر حتی ۱ کارت ناهماهنگ باشد، دروغگو کل دسته وسط را برمی‌دارد؛ اگر همه درست باشند، چالش‌کننده کل دسته را برمی‌دارد!",
                "در دست آخر (وقتی کسی دستش خالی می‌شود)، نفر بعدی یک فرصت نهایی برای «بلوف!» زدن دارد."
            ),
            howPlayersParticipateFa = "۱ تا ۴ کارت از بادبزن دستتان انتخاب کنید، در صورت شروع دور رتبه را مشخص کنید و «ثبت ادعا»، «پاس» یا «بلوف!» را بزنید.",
            winConditionFa = "خالی کردن کامل دست بدون اینکه در آخرین دست بلوفتان لو برود.",
            playerCountExplanationFa = "مناسب برای ۲ تا ۶ بازیکن در حالت تک‌نفره (۱ تا ۵ ربات)، چندنفره روی یک گوشی با پرده حریم خصوصی و شبکه محلی کاملاً محرمانه."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = BluffConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "ترتیب رتبه‌ها و تعداد کارت‌های دسته‌کارت (۵۲ یا ۳۲ برگ) را تعیین می‌کند.",
                gameplayEffectFa = "کلاسیک ایرانی با انتخاب آزاد و پاس، صعودی با حرکت خودکار آس تا شاه، سریع با کارت‌های ۷ تا آس.",
                recommendedValueFa = "کلاسیک ایرانی",
                constraintsFa = "یکی از ۳ گونه رسمی.",
                controlType = SettingControlType.SingleChoice(
                    options = BluffVariant.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}")
                    }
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
        titleEn = "Bluff",
        descriptionEn = "High-tension 2–6 player card-bluffing game (Cheat / I Doubt It) with Classic Iranian, Ascending Sequence, and Fast 32-Card variants, card-counting AI, strict anti-leak redaction, dramatic 3D card-flip reveals, and JBBL LAN wire codec.",
        commandSchemaVersion = BluffWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<BluffCommand> = BluffWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = BluffRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = BluffRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «بلوف» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<BluffMatchState, BluffCommand> {
        val parsed = BluffRulesConfig.fromRawConfigMap(rawConfig).getOrElse { BluffRulesConfig() }
        return BluffStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
