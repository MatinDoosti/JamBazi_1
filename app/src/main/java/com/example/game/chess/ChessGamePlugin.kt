package com.example.game.chess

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
 * پلاگین رسمی بازی #۱۷: «شطرنج» با قوانین کامل فیده، ۴ گونه بازی، هوش مصنوعی آلفا-بتا
 * و کدک باینری `JBCH` برای رقابت دو نفره روی شبکه محلی.
 */
class ChessGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_chess
) : EngineBackedGamePlugin<ChessMatchState, ChessCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = ChessConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "شطرنج",
        shortDescriptionFa = "شطرنج کلاسیک، بلیتس ۳+۲، رپید ۱۰ دقیقه و شطرنج ۹۶۰ (فیشر) با مهره‌های سه‌بعدی استانتون، هوش مصنوعی سه‌سطحی و حالت تک‌نفره، دو نفره و شبکه محلی.",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = ChessConstants.MIN_PLAYERS,
            maxPlayers = ChessConstants.MAX_PLAYERS,
            modeRestrictionsFa = "دقیقاً ۲ بازیکن (روبه‌روی ربات یا دوست)."
        ),
        guide = GameGuideFa(
            summaryFa = "نبرد فکری کلاسیک دو بازیکن روی صفحه ۸×۸ با تمام قوانین رسمی فیده شامل قلعه‌رفتن، آن‌پاسان، ترفیع سرباز، مات و پات.",
            objectiveFa = "شاه حریف را کیش و مات کنید یا با مدیریت زمان و مهره‌ها پیروز شوید.",
            basicRulesFa = listOf(
                "سفید همیشه بازی را شروع می‌کند؛ با انتخاب یک مهره تمام خانه‌های مجاز با نقطه طلایی نمایش داده می‌شوند.",
                "قلعه‌رفتن کوتاه و بلند (همچنین قلعه‌رفتن استاندارد شطرنج ۹۶۰) با حرکت دوخانه شاه به سمت رخ انجام می‌شود.",
                "آن‌پاسان (گرفتن در عبور) و ترفیع سرباز به وزیر، رخ، فیل یا اسب کاملاً پشتیبانی می‌شوند.",
                "قوانین تساوی شامل پات، کمبود مهره، تکرار سه‌باره وضعیت، قانون ۵۰ حرکت و توافق دو طرف فعال است."
            ),
            howPlayersParticipateFa = "در هر نوبت یک مهره خود را انتخاب کرده و به یکی از خانه‌های مشخص‌شده حرکت دهید. همچنین می‌توانید پیشنهاد تساوی بدهید یا تسلیم شوید.",
            winConditionFa = "کیش و مات کردن شاه حریف، تمام شدن زمان حریف در بازی ساعت‌دار یا تسلیم شدن حریف.",
            playerCountExplanationFa = "طراحی‌شده برای دقیقاً ۲ بازیکن در سه حالت: تک‌نفره با هوش مصنوعی، دو نفره روی یک گوشی و شبکه محلی."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = ChessConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "کنترل زمان یا چیدمان اولیه مهره‌های ردیف اول را مشخص می‌کند.",
                gameplayEffectFa = "بلیتس و رپید ساعت زنده اضافه می‌کنند و شطرنج ۹۶۰ هر مسابقه را با یک چیدمان تصادفی قانونی شروع می‌کند.",
                recommendedValueFa = "کلاسیک",
                constraintsFa = "یکی از ۴ گونه استاندارد.",
                controlType = SettingControlType.SingleChoice(
                    options = ChessVariant.entries.map { SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}") }
                )
            ),
            GameSettingSpec(
                key = ChessConstants.KEY_WHITE_SEAT,
                titleFa = "رنگ بازیکن میزبان",
                whatItDoesFa = "تعیین می‌کند کدام بازیکن با مهره‌های سفید شروع کند.",
                gameplayEffectFa = "سفید حرکت اول بازی را در اختیار دارد.",
                recommendedValueFa = "سفید",
                constraintsFa = "سفید، سیاه یا تصادفی.",
                controlType = SettingControlType.SingleChoice(
                    options = ChessColorPreference.entries.map { SettingOptionFa(it.wireCode, it.labelFa) }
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
        titleEn = "Chess",
        descriptionEn = "Full FIDE 2-player Chess with Classic, Blitz 3+2, Rapid 10+0, and Chess960 variants, Alpha-Beta AI with quiescence search, 3D vector Staunton pieces, and JBCH LAN wire codec.",
        commandSchemaVersion = ChessWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<ChessCommand> = ChessWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = ChessRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = ChessRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «شطرنج» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<ChessMatchState, ChessCommand> {
        val parsed = ChessRulesConfig.fromRawConfigMap(rawConfig).getOrElse { ChessRulesConfig() }
        return ChessStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
