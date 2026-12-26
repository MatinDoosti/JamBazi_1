package com.example.game.daberna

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
 * پلاگین رسمی بازی #۲۳: «دبرنا» (Daberna — Authentic Iranian 90-Ball Lotto).
 */
class DabernaGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_daberna
) : EngineBackedGamePlugin<DabernaMatchState, DabernaCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = DabernaConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "دبرنا",
        shortDescriptionFa = "دبرنای اصیل ایرانی با ۹۰ مهره چوبی، کارت‌های واقعی ۳×۹، ۳ گونه (کلاسیک، چندکارته و سریع ۶۰)، حالت کیسه مهره‌کشی دورهمی، مهره‌گذاری دستی یا خودکار و پشتیبانی از تک‌نفره، یک‌گوشی و شبکه محلی.",
        category = GameCategory.PARTY_ACTION,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = 2,
            maxPlayers = DabernaConstants.MAX_PLAYERS,
            allowedCounts = setOf(2, 3, 4, 5, 6),
            modeRestrictionsFa = "۲ تا ۶ بازیکن در حالت دیجیتال (تک‌نفره با ربات، یک‌گوشی و شبکه محلی)، و نامحدود با کارت‌های کاغذی در حالت کیسه مهره‌کشی دورهمی."
        ),
        guide = GameGuideFa(
            summaryFa = "مهره‌های چوبی ۱ تا ۹۰ یکی‌یکی از کیسه خارج می‌شوند؛ اعداد روی کارت اصیل ۳×۹ خود را مهره بگذارید و برای گرفتن تک‌خط، دوخط و دبرنا رقابت کنید!",
            objectiveFa = "زودتر از همه یک ردیف (تک‌خط +۱)، دو ردیف (دوخط +۲) یا کل ۱۵ عدد کارت (دبرنا +۵ و برد بازی!) را کامل کنید.",
            basicRulesFa = listOf(
                "هر کارت اصیل ایرانی ۳ ردیف و ۹ ستون دارد: ستون اول ۱ تا ۹، ستون‌های بعدی ده‌دهی و ستون آخر ۸۰ تا ۹۰.",
                "هر ردیف دقیقاً ۵ عدد و ۴ خانه خالی تزیینی دارد (جمعاً ۱۵ عدد یکتا در هر کارت).",
                "با خارج شدن هر مهره از کیسه، در حالت دستی خودتان روی عدد بزنید تا مهره یاقوتی روی آن بنشیند؛ در حالت خودکار اعداد خودشان علامت می‌خورند.",
                "به محض کامل شدن یک ردیف دکمه «تک‌خط!»، دو ردیف روی یک کارت «دوخط!» و تمام اعداد کارت «دبرنا!» روشن می‌شود.",
                "در حالت «کیسه مهره‌کشی دورهمی»، گوشی تبدیل به میزبان هوشمند مهره‌های ۱ تا ۹۰ برای بازی با کارت‌های کاغذی در جمع خانواده می‌شود!"
            ),
            howPlayersParticipateFa = "روی اعداد اعلام‌شده روی کارت ضربه بزنید و به‌موقع دکمه‌های جایزه را بزنید تا زودتر از رقبا امتیاز بگیرید.",
            winConditionFa = "اولین بازیکنی که کل کارت خود را پر کند و «دبرنا!» را ثبت کند برنده مسابقه (+۵ امتیاز) است.",
            playerCountExplanationFa = "۱ نفره (حالت کیسه یا ربات)، ۲ تا ۶ نفره با ربات، روی یک گوشی یا در شبکه محلی (LAN)."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = DabernaConstants.KEY_VARIANT,
                titleFa = "گونه بازی",
                whatItDoesFa = "نوع کارت و تعداد مهره‌ها را تعیین می‌کند.",
                gameplayEffectFa = "کلاسیک ۹۰ (۱ کارت ۳×۹)، چندکارته حرفه‌ای (۲ یا ۳ کارت هم‌زمان)، سریع ۶۰ (کارت ۳×۶).",
                recommendedValueFa = "کلاسیک ۹۰ مهره‌ای",
                constraintsFa = "یکی از ۳ گونه رسمی.",
                controlType = SettingControlType.SingleChoice(
                    options = DabernaVariant.entries.map {
                        SettingOptionFa(it.wireCode, "${it.titleFa} — ${it.subtitleFa}")
                    }
                )
            ),
            GameSettingSpec(
                key = DabernaConstants.KEY_DAUB_MODE,
                titleFa = "مهره‌گذاری",
                whatItDoesFa = "نحوه قرار دادن مهره روی اعداد خارج‌شده را مشخص می‌کند.",
                gameplayEffectFa = "دستی (هیجان و تمرکز کلاسیک) یا خودکار (راحت برای بازی چندکارته).",
                recommendedValueFa = "مهره‌گذاری دستی",
                constraintsFa = "دستی یا خودکار.",
                controlType = SettingControlType.SingleChoice(
                    options = DabernaDaubMode.entries.map {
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
        titleEn = "Daberna",
        descriptionEn = "Authentic Iranian 90-ball Daberna lotto with strict 3×9 cards, wooden barrel tiles, Classic 90 / Multi-Card Pro / Fast 60 variants, manual & auto daubing, standalone family Party Caller mode, calibrated AI rivals, and JBDB LAN wire codec.",
        commandSchemaVersion = DabernaWireCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<DabernaCommand> = DabernaWireCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = DabernaRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = DabernaRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «دبرنا» نامعتبر است."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<DabernaMatchState, DabernaCommand> {
        val parsed = DabernaRulesConfig.fromRawConfigMap(rawConfig).getOrElse { DabernaRulesConfig() }
        return DabernaStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
