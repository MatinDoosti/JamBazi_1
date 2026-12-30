package com.example.domain.model

import com.example.core.util.PersianDigits
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffRulesConfig
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessRulesConfig
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.football.FootballConstants
import com.example.game.football.FootballRulesConfig
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeRulesConfig
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoMode
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants

/**
 * حالت اجرای یک «میز آماده» ذخیره‌شده بدون نیاز به تغییر طرح پایگاه‌داده Room.
 */
enum class SavedTablePlayMode(val wireCode: String, val labelFa: String) {
    SOLO_AI("SOLO_AI", "تک‌نفره با ربات"),
    PASS_AND_PLAY("PASS_AND_PLAY", "یک‌گوشی"),
    LAN_HOST("LAN_HOST", "شبکه محلی");

    companion object {
        fun fromWireCode(raw: String?): SavedTablePlayMode {
            return entries.firstOrNull { it.wireCode.equals(raw?.trim(), ignoreCase = true) }
                ?: LAN_HOST
        }
    }
}

/**
 * مدل دامین «میز آماده من» که روی [SavedGameConfigPreset] موجود سوار می‌شود تا هیچ
 * مهاجرتی روی اسکیمای Room لازم نباشد.
 */
data class SavedTablePreset(
    val id: Long = 0L,
    val gameId: String,
    val tableNameFa: String,
    val playMode: SavedTablePlayMode,
    val playerCount: Int,
    val botCount: Int,
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val configSchemaVersion: Int = 1,
    val gameConfigEntries: Map<String, String> = emptyMap(),
    val isDefault: Boolean = false,
    val isStarterTemplate: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    fun toSavedGameConfigPreset(): SavedGameConfigPreset {
        val mergedEntries = buildMap<String, String> {
            gameConfigEntries.forEach { (key, value) ->
                if (key !in RESERVED_KEYS) put(key, value)
            }
            put(KEY_TABLE_MODE, playMode.wireCode)
            put(KEY_TABLE_PLAYERS, playerCount.coerceIn(1, 16).toString())
            put(KEY_TABLE_BOTS, botCount.coerceIn(0, 15).toString())
            put(KEY_TABLE_DIFFICULTY, botDifficulty.name)
        }
        return SavedGameConfigPreset(
            id = id,
            gameId = gameId.trim(),
            presetNameFa = tableNameFa.trim(),
            configSchemaVersion = configSchemaVersion.coerceAtLeast(1),
            isDefault = isDefault,
            entries = mergedEntries,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs
        )
    }

    companion object {
        const val KEY_TABLE_MODE = "__table_mode"
        const val KEY_TABLE_PLAYERS = "__table_players"
        const val KEY_TABLE_BOTS = "__table_bots"
        const val KEY_TABLE_DIFFICULTY = "__table_difficulty"

        val RESERVED_KEYS: Set<String> = setOf(
            KEY_TABLE_MODE,
            KEY_TABLE_PLAYERS,
            KEY_TABLE_BOTS,
            KEY_TABLE_DIFFICULTY,
            LanTournamentState.KEY_LAN_TOURNAMENT
        )

        fun stripTableMetadata(entries: Map<String, String>): Map<String, String> {
            return entries.filterKeys { it !in RESERVED_KEYS }
        }

        fun isTablePreset(preset: SavedGameConfigPreset): Boolean {
            return preset.entries.containsKey(KEY_TABLE_MODE)
        }

        fun fromSavedGameConfigPreset(preset: SavedGameConfigPreset): SavedTablePreset {
            val entries = preset.entries
            val mode = SavedTablePlayMode.fromWireCode(entries[KEY_TABLE_MODE])
            val players = entries[KEY_TABLE_PLAYERS]?.toIntOrNull()?.coerceIn(1, 16) ?: 4
            val bots = entries[KEY_TABLE_BOTS]?.toIntOrNull()?.coerceIn(0, (players - 1).coerceAtLeast(0))
                ?: if (mode == SavedTablePlayMode.SOLO_AI) (players - 1).coerceAtLeast(1) else 0
            val diff = entries[KEY_TABLE_DIFFICULTY]?.let { raw ->
                BotDifficulty.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            } ?: BotDifficulty.MEDIUM
            return SavedTablePreset(
                id = preset.id,
                gameId = preset.gameId,
                tableNameFa = preset.presetNameFa,
                playMode = mode,
                playerCount = players,
                botCount = bots,
                botDifficulty = diff,
                configSchemaVersion = preset.configSchemaVersion,
                gameConfigEntries = stripTableMetadata(entries),
                isDefault = preset.isDefault,
                isStarterTemplate = false,
                createdAtEpochMs = preset.createdAtEpochMs,
                updatedAtEpochMs = preset.updatedAtEpochMs
            )
        }
    }
}

/**
 * تولیدکننده نام‌های پیش‌فرض فارسی، برچسب‌های خلاصه قوانین برای تمام ۲۴ بازی،
 * و ۳ قالب آماده برای شروع سریع در حالتی که کاربر هنوز میزی ذخیره نکرده است.
 */
object SavedTableSummaryBuilder {

    fun defaultTableNameFa(
        gameId: String,
        gameTitleFa: String,
        playMode: SavedTablePlayMode,
        playerCount: Int
    ): String {
        val countFa = PersianDigits.format(playerCount.coerceAtLeast(1))
        val modeSuffix = when (playMode) {
            SavedTablePlayMode.SOLO_AI -> "تک‌نفره"
            SavedTablePlayMode.PASS_AND_PLAY -> "یک‌گوشی"
            SavedTablePlayMode.LAN_HOST -> "شبکه محلی"
        }
        val cleanTitle = gameTitleFa.ifBlank { gameId }
        return "$cleanTitle $countFa نفره • $modeSuffix"
    }

    fun botDifficultyLabelFa(difficulty: BotDifficulty): String = when (difficulty) {
        BotDifficulty.EASY -> "آسان"
        BotDifficulty.MEDIUM -> "متوسط"
        BotDifficulty.HARD -> "حرفه‌ای"
    }

    fun ruleSummaryChips(
        gameId: String,
        rawEntries: Map<String, String>,
        botDifficulty: BotDifficulty? = null,
        botCount: Int = 0,
        activePlayerCount: Int? = null
    ): List<String> {
        val clean = SavedTablePreset.stripTableMetadata(rawEntries)
        val chips = mutableListOf<String>()

        when (gameId) {
            TajerShahrConstants.GAME_ID -> {
                val cfg = TajerRulesConfig.fromRawConfigMap(clean).getOrElse { TajerRulesConfig() }
                chips += "سرمایه ${PersianDigits.format(cfg.startingCash)}"
                chips += if (cfg.maxRounds > 0) "${PersianDigits.format(cfg.maxRounds)} دور" else "نامحدود"
            }
            UnoConstants.GAME_ID -> {
                val cfg = UnoConfig.fromRawConfigMap(clean).getOrElse { UnoConfig() }
                chips += cfg.mode.titleFa
                chips += if (cfg.targetWinScore == 0) "تک‌دستی" else "هدف ${PersianDigits.format(cfg.targetWinScore)}"
                if (cfg.effectiveStackPlus2 || cfg.effectiveStackPlus4OnPlus4) chips += "انباشت"
                if (cfg.effectiveSevenZeroRule) {
                    chips += "۷-۰"
                } else if (cfg.effectiveAllowWildDrawFourChallenge) {
                    chips += "چالش +۴"
                }
                if (cfg.turnTimerSeconds > 0) chips += "${PersianDigits.format(cfg.turnTimerSeconds)}ث"
            }
            HokmConstants.GAME_ID -> {
                val cfg = HokmConfig.fromRawConfigMap(clean).getOrElse { HokmConfig() }
                chips += "هدف ${PersianDigits.format(cfg.targetMatchPoints)} دست"
                if (activePlayerCount == 4) chips += "شراکتی ۲×۲"
                if (cfg.turnTimerSeconds > 0) chips += "${PersianDigits.format(cfg.turnTimerSeconds)}ث"
            }
            HaftKhabisConstants.GAME_ID -> {
                val cfg = HaftKhabisConfig.fromRawConfigMap(clean).getOrElse { HaftKhabisConfig() }
                chips += cfg.mode.titleFa
                chips += if (cfg.penaltyLimit == 0) "تک‌دستی" else "سقف ${PersianDigits.format(cfg.penaltyLimit)}"
                if (cfg.enableStackingSevens) chips += "انباشت ۷"
                if (cfg.enableEightExtraTurn) chips += "نوبت اضافه ۸"
                if (cfg.turnTimerSeconds > 0) chips += "${PersianDigits.format(cfg.turnTimerSeconds)}ث"
            }
            ChaharBargConstants.GAME_ID -> {
                val cfg = ChaharBargConfig.fromRawConfigMap(clean).getOrElse { ChaharBargConfig() }
                chips += cfg.mode.titleFa
                chips += if (cfg.targetWinScore == 0) "تک‌دستی" else "هدف ${PersianDigits.format(cfg.targetWinScore)}"
            }
            MenschConstants.GAME_ID -> {
                val cfg = MenschConfig.fromRawConfigMap(clean).getOrElse { MenschConfig() }
                if (cfg.fastStartOnePawnOut) chips += "شروع سریع"
                if (cfg.bonusRollOnCapture) chips += "جایزه زدن"
                chips += if (cfg.threeRollsWhenEmpty) "۳ تاس در زمین خالی" else "تک‌تاس"
                chips += if (cfg.safeStartSquares) "شروع امن" else "زدن آزاد"
                if (cfg.tripleSixForfeitsTurn && chips.size < 4) chips += "سوختن با سه ۶"
            }
            DotsAndBoxesConstants.GAME_ID -> {
                val cfg = DotsAndBoxesConfig.fromRawConfigMap(clean).getOrElse { DotsAndBoxesConfig() }
                chips += "${PersianDigits.format(cfg.dotsRows)}×${PersianDigits.format(cfg.dotsCols)}"
                chips += "${PersianDigits.format(cfg.totalBoxes)} خانه"
                chips += cfg.turnTimeLimitMs?.let {
                    "${PersianDigits.format((it / 1000L).toInt())}ث"
                } ?: "بدون تایمر"
            }
            ChessConstants.GAME_ID -> {
                val cfg = ChessRulesConfig.fromRawConfigMap(clean).getOrElse { ChessRulesConfig() }
                chips += cfg.variant.titleFa
                chips += when (cfg.variant) {
                    com.example.game.chess.ChessVariant.CLASSIC -> "بدون زمان"
                    com.example.game.chess.ChessVariant.BLITZ_3_2 -> "۳+۲ دقیقه"
                    com.example.game.chess.ChessVariant.RAPID_10_0 -> "۱۰ دقیقه"
                    com.example.game.chess.ChessVariant.CHESS960 -> "چیدمان تصادفی"
                }
                if (cfg.firstPlayerColor != com.example.game.chess.ChessColorPreference.WHITE) {
                    chips += "رنگ ${cfg.firstPlayerColor.labelFa}"
                }
            }
            BattleshipConstants.GAME_ID -> {
                val cfg = BattleshipRulesConfig.fromRawConfigMap(clean).getOrElse { BattleshipRulesConfig() }
                chips += cfg.variant.titleFa
                if (cfg.variant.sonarCharges > 0) {
                    chips += "سونار ×${PersianDigits.format(cfg.variant.sonarCharges)}"
                } else if (cfg.variant.isSalvo) {
                    chips += "رگباری"
                } else {
                    chips += "${PersianDigits.format(cfg.variant.fleetTypes.size)} کشتی"
                }
                chips += if (cfg.noAdjacentShips) "بدون چسبیدن" else "چیدمان آزاد"
            }
            FootballConstants.GAME_ID -> {
                val cfg = FootballRulesConfig.fromRawConfigMap(clean).getOrElse { FootballRulesConfig() }
                chips += cfg.variant.titleFa
                chips += cfg.playerOneFormation.titleFa
                chips += when {
                    cfg.variant.isIcePitch -> "پیست یخی"
                    cfg.variant.matchDurationMs != null -> "گل طلایی"
                    else -> "تا ${PersianDigits.format(cfg.variant.targetGoals)} گل"
                }
            }
            BluffConstants.GAME_ID -> {
                val cfg = BluffRulesConfig.fromRawConfigMap(clean).getOrElse { BluffRulesConfig() }
                chips += cfg.variant.titleFa
                chips += if (cfg.variant.usesFast32Deck) "۳۲ کارتی" else "۵۲ کارتی"
                chips += when {
                    cfg.variant.isAscending -> "ترتیب صعودی"
                    cfg.variant.allowsPass -> "پاس آزاد"
                    else -> "بدون پاس"
                }
            }
            GolYaPoochConstants.GAME_ID -> {
                val cfg = GolYaPoochRulesConfig.fromRawConfigMap(clean).getOrElse { GolYaPoochRulesConfig() }
                chips += cfg.variant.titleFa
                chips += "تا ${PersianDigits.format(cfg.variant.targetScore)} امتیاز"
                chips += when {
                    cfg.variant.isTeamMode -> "${PersianDigits.format(cfg.sanitizedTeamSize)}×${PersianDigits.format(cfg.sanitizedTeamSize)}"
                    cfg.variant.hasTakZarb -> "تک‌ضرب ×۲"
                    else -> "دوئل ۲ نفره"
                }
            }
            DabernaConstants.GAME_ID -> {
                val cfg = DabernaRulesConfig.fromRawConfigMap(clean).getOrElse { DabernaRulesConfig() }
                chips += cfg.variant.titleFa
                chips += cfg.daubMode.titleFa
                when {
                    cfg.variant == com.example.game.daberna.DabernaVariant.MULTI_CARD_90 ->
                        chips += "${PersianDigits.format(cfg.cardsPerPlayer)} کارت"
                    cfg.partyCallerMode ->
                        chips += "مجری"
                    cfg.autoDrawEnabled ->
                        chips += "کشش خودکار"
                }
            }
            KahrobaConstants.GAME_ID -> {
                val cfg = KahrobaRulesConfig.fromRawConfigMap(clean).getOrElse { KahrobaRulesConfig() }
                chips += cfg.variant.titleFa
                chips += "۹۰ کارتی"
                chips += when {
                    cfg.variant.usesCities -> "فتح شهرها"
                    cfg.variant.isMarketExhaustion -> "تخلیه میز"
                    else -> "تا ${PersianDigits.format(cfg.variant.targetPoints)} امتیاز"
                }
            }
            TriviaConstants.GAME_ID -> {
                val cfg = TriviaRulesConfig.fromRawConfigMap(clean).getOrElse { TriviaRulesConfig() }
                chips += cfg.variant.titleFa
                chips += "${PersianDigits.format(cfg.variant.totalQuestions)} سؤال"
                chips += "${PersianDigits.format(cfg.variant.baseTimerSeconds)}ث"
                if (cfg.focusCategories.isNotEmpty()) {
                    chips += "${PersianDigits.format(cfg.focusCategories.size)} موضوع"
                }
            }
            EsmFamilConstants.GAME_ID -> {
                val cfg = EsmFamilConfig.fromRawConfigMap(clean).getOrElse { EsmFamilConfig() }
                chips += "${PersianDigits.format(cfg.categories.size)} ستون"
                chips += "${PersianDigits.format(cfg.totalRounds)} راند"
                chips += cfg.roundTimeLimitMs?.let {
                    "${PersianDigits.format((it / 1000L).toInt())}ث"
                } ?: "استاپ آزاد"
                if (cfg.stopThreshold > 1) {
                    chips += "استپ ${PersianDigits.format(cfg.stopThreshold)}"
                }
            }
            SpyConstants.GAME_ID -> {
                val cfg = SpyConfig.fromRawConfigMap(clean).getOrElse { SpyConfig() }
                chips += cfg.resolvedVariantMode.titleFa
                chips += "${PersianDigits.format(cfg.spyCount)} جاسوس"
                chips += "${PersianDigits.format(cfg.totalRounds)} راند"
                val mins = (cfg.roundDurationSeconds / 60).coerceAtLeast(1)
                chips += "${PersianDigits.format(mins)} دقیقه"
            }
            MafiaConstants.GAME_ID -> {
                val cfg = MafiaConfig.fromRawConfigMap(clean).getOrElse { MafiaConfig() }
                chips += "گفتگو ${PersianDigits.format(cfg.dayDiscussionSeconds)}ث"
                chips += if (cfg.enableSniper) "با اسنایپر" else "کلاسیک"
                if (!cfg.revealEliminatedRole) {
                    chips += "نقش مخفی"
                } else if (cfg.enableDefensePhase) {
                    chips += "دفاعیه فعال"
                }
            }
            CodenamesConstants.GAME_ID -> {
                val cfg = CodenamesConfig.fromRawConfigMap(clean).getOrElse { CodenamesConfig() }
                val mode = activePlayerCount?.let { cfg.resolveModeForPlayerCount(it) } ?: cfg.mode
                chips += mode.titleFa
                chips += "شبکه ۵×۵"
                chips += if (cfg.turnTimerSeconds > 0) {
                    "${PersianDigits.format(cfg.turnTimerSeconds)}ث"
                } else {
                    "بدون تایمر"
                }
                if (mode == com.example.game.codenames.CodenamesMode.DUET_COOP) {
                    chips += "${PersianDigits.format(cfg.duetTimerTokens)} ژتون"
                }
            }
            KhafashiConstants.GAME_ID -> {
                val cfg = KhafashiConfig.fromRawConfigMap(clean).getOrElse { KhafashiConfig() }
                chips += cfg.difficulty.titleFa
                chips += "${PersianDigits.format(cfg.mistakeLimit)} خطا"
                chips += if (cfg.turnTimerSeconds > 0) {
                    "${PersianDigits.format(cfg.turnTimerSeconds)}ث"
                } else {
                    "بدون تایمر"
                }
                chips += cfg.scoringMode.titleFa
            }
            YogiConstants.GAME_ID -> {
                val cfg = YogiConfig.fromRawConfigMap(clean).getOrElse { YogiConfig() }
                chips += cfg.mode.titleFa
                chips += "${PersianDigits.format(cfg.livesPerPlayer)} جان"
                chips += if (cfg.poseAdoptTimerSeconds > 0) {
                    "${PersianDigits.format(cfg.poseAdoptTimerSeconds)}ث"
                } else {
                    "آزاد"
                }
                chips += if (cfg.includePhysicalCardChallenges) "کارت واقعی" else "فقط گوشی"
            }
            SnakesAndLaddersConstants.GAME_ID -> {
                val cfg = SnakesAndLaddersRulesConfig.fromRawConfigMap(clean).getOrElse { SnakesAndLaddersRulesConfig() }
                chips += cfg.mode.titleFa
                chips += cfg.finishRule.titleFa
                chips += "۱۰۰ خانه"
            }
            SherYadetNareConstants.GAME_ID -> {
                val cfg = SherYadetNareRulesConfig.fromRawConfigMap(clean).getOrElse { SherYadetNareRulesConfig() }
                chips += cfg.mode.labelFa
                chips += "${PersianDigits.format(cfg.roundsPerPlayer)} دور"
                chips += "${PersianDigits.format(cfg.turnDurationSec)}ث"
                chips += "${PersianDigits.format(cfg.hintsPerPlayer)} راهنما"
            }
            PantomimeConstants.GAME_ID -> {
                val cfg = PantomimeRulesConfig.fromRawConfigMap(clean).getOrElse { PantomimeRulesConfig() }
                chips += "${PersianDigits.format(cfg.teamCount)} تیم"
                chips += "${PersianDigits.format(cfg.roundsPerTeam)} دور"
                chips += "${PersianDigits.format(cfg.turnDurationSec)}ث"
                chips += "${PersianDigits.format(cfg.maxFoulsPerTurn)} خطا"
            }
        }

        if (botCount > 0) {
            val diffSuffix = botDifficulty?.let { " • ${botDifficultyLabelFa(it)}" }.orEmpty()
            chips += "${PersianDigits.format(botCount)} ربات$diffSuffix"
        }

        return chips.take(4)
    }

    val STARTER_TEMPLATES: List<SavedTablePreset> = listOf(
        SavedTablePreset(
            id = -1L,
            gameId = TajerShahrConstants.GAME_ID,
            tableNameFa = "جمع خانوادگی • مونوپولی",
            playMode = SavedTablePlayMode.SOLO_AI,
            playerCount = 4,
            botCount = 3,
            botDifficulty = BotDifficulty.MEDIUM,
            gameConfigEntries = TajerRulesConfig(
                startingCash = TajerShahrConstants.DEFAULT_STARTING_CASH,
                maxRounds = 15,
                goSalary = TajerShahrConstants.GO_SALARY
            ).toRawConfigMap(),
            isStarterTemplate = true
        ),
        SavedTablePreset(
            id = -2L,
            gameId = UnoConstants.GAME_ID,
            tableNameFa = "دورهمی سریع • اونو",
            playMode = SavedTablePlayMode.SOLO_AI,
            playerCount = 4,
            botCount = 3,
            botDifficulty = BotDifficulty.MEDIUM,
            gameConfigEntries = UnoConfig(
                mode = UnoMode.PARTY_STACKING,
                targetWinScore = 100
            ).toRawConfigMap(),
            isStarterTemplate = true
        ),
        SavedTablePreset(
            id = -3L,
            gameId = HokmConstants.GAME_ID,
            tableNameFa = "کل‌کل ایرانی • حکم ۴ نفره",
            playMode = SavedTablePlayMode.SOLO_AI,
            playerCount = 4,
            botCount = 3,
            botDifficulty = BotDifficulty.HARD,
            gameConfigEntries = HokmConfig(
                targetMatchPoints = 7
            ).toRawConfigMap(),
            isStarterTemplate = true
        )
    )
}
