package com.example.game.kahroba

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
 * پلاگین رسمی بازی #۲۴: «کهربا» (Kahroba / Splendor).
 */
class KahrobaGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_kahroba
) : EngineBackedGamePlugin<KahrobaMatchState, KahrobaCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = KahrobaConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "کهربا",
        shortDescriptionFa = "موتورسازی استراتژیک گوهرها با دسته دقیق ۹۰ کارتی، ۱۰ اشراف‌زاده، ژتون‌های سه‌بعدی، ۴ گونه (کلاسیک ۱۵، سریع ۱۲، حرفه‌ای ۱۸ و شهرهای کهربا) و پشتیبانی از تک‌نفره، یک‌گوشی و شبکه محلی.",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = KahrobaConstants.MIN_PLAYERS,
            maxPlayers = KahrobaConstants.MAX_PLAYERS,
            allowedCounts = setOf(2, 3, 4),
            modeRestrictionsFa = "۲ تا ۴ بازیکن در حالت تک‌نفره با هوش مصنوعی، یک‌گوشی و شبکه محلی (LAN)."
        ),
        guide = GameGuideFa(
            summaryFa = "نقش بازرگان جواهرات را بازی کنید! ژتون‌های گوهر بردارید، کارت‌های معدن، کاروان و کاخ بخرید تا تخفیف دائمی بسازید و اشراف‌زادگان را به دیدار خود بکشانید.",
            objectiveFa = "اولین بازیکنی باشید که به امتیاز هدف (۱۵، ۱۲ یا ۱۸ امتیاز، یا فتح یک شهر باستانی) می‌رسد و در پایان دور برابر بیشترین امتیاز را دارد.",
            basicRulesFa = listOf(
                "در هر نوبت دقیقاً یکی از ۴ حرکت مجاز را انجام دهید: برداشت ۳ گوهر متفاوت، برداشت ۲ گوهر هم‌رنگ (اگر حداقل ۴ عدد در بانک باشد)، رزرو کارت (+۱ طلا در صورت موجودی)، یا خرید کارت.",
                "تعداد ژتون‌های هر بازیکن سقف ۱۰ عدد دارد؛ اگر بیشتر شد باید اضافی را بلافاصله به بانک برگردانید.",
                "کارت‌های خریداری‌شده تخفیف دائمی می‌دهند و هیچ‌گاه مصرف نمی‌شوند؛ ژتون‌های طلا/کهربا نقش ژوکر هر گوهر را دارند.",
                "رزرو علنی از روی میز برای همه مشخص است؛ اما رزرو کور از بالای دسته فقط تا زمان خرید برای خودتان قابل مشاهده است.",
                "در پایان نوبت، فقط بر اساس کارت‌های دائمی (نه ژتون‌ها!) اگر واجد شرایط اشراف‌زاده شوید، به‌صورت خودکار ۳ امتیاز می‌گیرید (در صورت ۲+ گزینه، یکی را انتخاب می‌کنید)."
            ),
            howPlayersParticipateFa = "با لمس ژتون‌های سه‌بعدی بانک سهمیه نوبت خود را بردارید یا روی هر کارت بازار/رزرو ضربه بزنید تا جزئیات تخفیف، خرید یا رزرو را ببینید.",
            winConditionFa = "رسیدن به امتیاز هدف دور آخر را فعال می‌کند تا همه تعداد نوبت برابر داشته باشند؛ برنده بیشترین امتیاز است و در تساوی، کارت خریداری‌شده کمتر برنده می‌شود!",
            playerCountExplanationFa = "۲ تا ۴ نفره: ۲ نفره (۴ ژتون از هر رنگ)، ۳ نفره (۵ ژتون)، ۴ نفره (۷ ژتون) + همیشه ۵ ژتون طلا."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = KahrobaConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "امتیاز هدف و فعال بودن اشراف‌زادگان یا شهرهای کهربا را تعیین می‌کند.",
                gameplayEffectFa = "کلاسیک ۱۵، سریع ۱۲، حرفه‌ای ۱۸ امتیازی یا شهرهای کهربا.",
                recommendedValueFa = "کلاسیک ۱۵ امتیازی",
                constraintsFa = "یکی از ۴ گونه رسمی.",
                controlType = SettingControlType.SingleChoice(
                    options = KahrobaVariant.entries.map {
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
        titleEn = "Kahroba (Splendor)",
        descriptionEn = "Authentic engine-building tabletop gem game with exact 90-card deck, 10 nobles, 6 ancient cities, 3D poker-chip tokens, strict blind-reserve redaction, 4 variants, strategic AI, and JBKH LAN wire codec.",
        commandSchemaVersion = KahrobaWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<KahrobaCommand> = KahrobaWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = KahrobaRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = KahrobaRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «کهربا» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<KahrobaMatchState, KahrobaCommand> {
        val parsed = KahrobaRulesConfig.fromRawConfigMap(rawConfig).getOrElse { KahrobaRulesConfig() }
        return KahrobaStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
