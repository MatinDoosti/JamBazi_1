package com.example.game.codenames

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import com.example.security.ConstantTime
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import java.security.MessageDigest

object CodenamesConstants {
    const val GAME_ID: String = "codenames"
    const val BOARD_SIZE: Int = 25
    const val GRID_DIMENSION: Int = 5

    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 12
    const val CLASSIC_MIN_PLAYERS: Int = 4
    const val CLASSIC_MAX_PLAYERS: Int = 12
    const val DUET_MIN_PLAYERS: Int = 2
    const val DUET_MAX_PLAYERS: Int = 4

    const val KEY_MODE: String = "cn_mode"
    const val KEY_TURN_TIMER_SEC: String = "cn_turn_timer_sec"
    const val KEY_ENFORCE_CLUE_CHECK: String = "cn_enforce_clue_check"
    const val KEY_DUET_TIMER_TOKENS: String = "cn_duet_timer_tokens"
    const val KEY_CUSTOM_WORDS: String = "cn_custom_words"

    const val MODE_AUTO: String = "AUTO"
    val ALLOWED_TURN_TIMERS_SEC: Set<Int> = setOf(0, 60, 90, 120)
    val ALLOWED_DUET_TOKENS: Set<Int> = setOf(7, 9, 11)
    const val DEFAULT_TURN_TIMER_SEC: Int = 0
    const val DEFAULT_DUET_TOKENS: Int = 9

    const val CLUE_COUNT_UNLIMITED: Int = -1
    const val GUESSES_UNLIMITED: Int = Int.MAX_VALUE
    const val MAX_CLUE_COUNT: Int = 9

    const val DUET_TOTAL_GREEN_AGENTS: Int = 15
    const val SIDE_TAG_CLASSIC: Byte = 0
    const val SIDE_TAG_DUET_A: Byte = 1
    const val SIDE_TAG_DUET_B: Byte = 2
}

enum class CodenamesMode(
    val wireCode: String,
    val titleFa: String,
    val shortSummaryFa: String,
    val minPlayers: Int,
    val maxPlayers: Int
) {
    CLASSIC_TEAMS(
        wireCode = "CLASSIC_TEAMS",
        titleFa = "کلاسیک تیمی (۵×۵)",
        shortSummaryFa = "دو تیم قرمز و آبی (سرگروه + هم‌تیمی‌ها)، ۲۵ کارت شامل ۹/۸ کارت تیم‌ها، ۷ شهروند و ۱ قاتل مرگبار.",
        minPlayers = CodenamesConstants.CLASSIC_MIN_PLAYERS,
        maxPlayers = CodenamesConstants.CLASSIC_MAX_PLAYERS
    ),
    DUET_COOP(
        wireCode = "DUET_COOP",
        titleFa = "دوتایی همکاری (Duet)",
        shortSummaryFa = "۲ تا ۴ بازیکن در یک همکاری مشترک برای یافتن ۱۵ مأمور سبز با دو نقشه کلید نامتقارن و ژتون‌های محدود زمان.",
        minPlayers = CodenamesConstants.DUET_MIN_PLAYERS,
        maxPlayers = CodenamesConstants.DUET_MAX_PLAYERS
    );

    companion object {
        fun fromWireCode(code: String?): CodenamesMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

enum class CodenamesTeam(
    val wireCode: String,
    val titleFa: String
) {
    RED("RED", "تیم قرمز"),
    BLUE("BLUE", "تیم آبی");

    fun opponent(): CodenamesTeam = if (this == RED) BLUE else RED

    fun cardColor(): CodenamesCardColor =
        if (this == RED) CodenamesCardColor.RED else CodenamesCardColor.BLUE

    companion object {
        fun fromWireCode(code: String): CodenamesTeam =
            entries.firstOrNull { it.wireCode == code }
                ?: error("Unknown CodenamesTeam wireCode: $code")
    }
}

enum class CodenamesDuetSide(
    val wireCode: String,
    val titleFa: String
) {
    SIDE_A("SIDE_A", "تیم الف"),
    SIDE_B("SIDE_B", "تیم ب");

    fun opposite(): CodenamesDuetSide = if (this == SIDE_A) SIDE_B else SIDE_A

    companion object {
        fun fromWireCode(code: String): CodenamesDuetSide =
            entries.firstOrNull { it.wireCode == code }
                ?: error("Unknown CodenamesDuetSide wireCode: $code")
    }
}

enum class CodenamesTeamRole(
    val wireCode: String,
    val titleFa: String,
    val isClassicSpymaster: Boolean = false,
    val isClassicOperative: Boolean = false,
    val classicTeam: CodenamesTeam? = null,
    val duetSide: CodenamesDuetSide? = null
) {
    RED_SPYMASTER(
        wireCode = "RED_SPYMASTER",
        titleFa = "سرگروه قرمز",
        isClassicSpymaster = true,
        classicTeam = CodenamesTeam.RED
    ),
    RED_OPERATIVE(
        wireCode = "RED_OPERATIVE",
        titleFa = "بازیکن قرمز",
        isClassicOperative = true,
        classicTeam = CodenamesTeam.RED
    ),
    BLUE_SPYMASTER(
        wireCode = "BLUE_SPYMASTER",
        titleFa = "سرگروه آبی",
        isClassicSpymaster = true,
        classicTeam = CodenamesTeam.BLUE
    ),
    BLUE_OPERATIVE(
        wireCode = "BLUE_OPERATIVE",
        titleFa = "بازیکن آبی",
        isClassicOperative = true,
        classicTeam = CodenamesTeam.BLUE
    ),
    SIDE_A(
        wireCode = "SIDE_A",
        titleFa = "طرف الف (گروه ۱)",
        duetSide = CodenamesDuetSide.SIDE_A
    ),
    SIDE_B(
        wireCode = "SIDE_B",
        titleFa = "طرف ب (گروه ۲)",
        duetSide = CodenamesDuetSide.SIDE_B
    );

    companion object {
        fun fromWireCode(code: String): CodenamesTeamRole =
            entries.firstOrNull { it.wireCode == code }
                ?: error("Unknown CodenamesTeamRole wireCode: $code")
    }
}

enum class CodenamesCardColor(
    val wireCode: String,
    val titleFa: String
) {
    RED("RED", "کارت قرمز"),
    BLUE("BLUE", "کارت آبی"),
    NEUTRAL("NEUTRAL", "شهروند بی‌طرف"),
    ASSASSIN("ASSASSIN", "قاتل"),
    GREEN_AGENT("GREEN_AGENT", "مأمور سبز");

    companion object {
        fun fromWireCode(code: String): CodenamesCardColor =
            entries.firstOrNull { it.wireCode == code }
                ?: error("Unknown CodenamesCardColor wireCode: $code")
    }
}

enum class CodenamesPhase {
    TEAM_SETUP,
    DEALING_PENDING,
    SPYMASTER_CLUE,
    OPERATIVE_GUESS,
    MATCH_FINISHED
}

enum class CodenamesMatchFinishReason(
    val titleFa: String
) {
    CLASSIC_ALL_CARDS_FOUND("کشف تمام کارت‌های تیم برنده"),
    CLASSIC_ASSASSIN_HIT("انتخاب کارت قاتل!"),
    DUET_ALL_AGENTS_FOUND("یافتن هر ۱۵ مأمور سبز با همکاری تیمی!"),
    DUET_ASSASSIN_HIT("برخورد با کارت قاتل در نقشه کلید!"),
    DUET_OUT_OF_TOKENS("اتمام ژتون‌های نوبت پیش از یافتن ۱۵ مأمور"),
    INSUFFICIENT_TEAM_PLAYERS("خروج یا نبود بازیکن کافی در یکی از تیم‌ها"),
    DEALER_UNAVAILABLE("خروج پخش‌کننده کلید پیش از افشای کامل"),
    EARLY_TERMINATION("پایان زودهنگام با رأی اعضای اتاق")
}

data class CodenamesConfig(
    val mode: CodenamesMode = CodenamesMode.CLASSIC_TEAMS,
    val turnTimerSeconds: Int = CodenamesConstants.DEFAULT_TURN_TIMER_SEC,
    val enforceBoardWordClueCheck: Boolean = true,
    val duetTimerTokens: Int = CodenamesConstants.DEFAULT_DUET_TOKENS,
    val customWords: List<String> = emptyList(),
    val isAutoMode: Boolean = false
) {
    val turnTimerMs: Long?
        get() = if (turnTimerSeconds > 0) turnTimerSeconds * 1_000L else null

    fun resolveModeForPlayerCount(playerCount: Int): CodenamesMode {
        if (!isAutoMode) return mode
        return if (playerCount <= CodenamesConstants.DUET_MIN_PLAYERS + 1) {
            CodenamesMode.DUET_COOP
        } else {
            CodenamesMode.CLASSIC_TEAMS
        }
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        CodenamesConstants.KEY_MODE to if (isAutoMode) CodenamesConstants.MODE_AUTO else mode.wireCode,
        CodenamesConstants.KEY_TURN_TIMER_SEC to turnTimerSeconds.toString(),
        CodenamesConstants.KEY_ENFORCE_CLUE_CHECK to enforceBoardWordClueCheck.toString(),
        CodenamesConstants.KEY_DUET_TIMER_TOKENS to duetTimerTokens.toString(),
        CodenamesConstants.KEY_CUSTOM_WORDS to CodenamesWordCatalog.encodeCustomWords(customWords)
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        val effectiveMode = resolveModeForPlayerCount(playerCount)

        if (playerCount < effectiveMode.minPlayers) {
            errors += "حالت «${effectiveMode.titleFa}» نیازمند حداقل ${effectiveMode.minPlayers} بازیکن است."
        }
        if (playerCount > effectiveMode.maxPlayers) {
            errors += "حالت «${effectiveMode.titleFa}» حداکثر برای ${effectiveMode.maxPlayers} بازیکن طراحی شده است."
        }
        if (turnTimerSeconds !in CodenamesConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "زمان نوبت باید یکی از مقادیر بدون تایمر، ۶۰، ۹۰ یا ۱۲۰ ثانیه باشد."
        }
        if (duetTimerTokens !in CodenamesConstants.ALLOWED_DUET_TOKENS) {
            errors += "تعداد ژتون نوبت در حالت دوتایی باید ۷، ۹ یا ۱۱ باشد."
        }
        val invalidCustom = customWords.firstOrNull { CodenamesWordCatalog.validateSingleWord(it) != null }
        if (invalidCustom != null) {
            errors += "واژه سفارشی «$invalidCustom» معتبر نیست: ${CodenamesWordCatalog.validateSingleWord(invalidCustom)}"
        }
        if (CodenamesWordCatalog.buildWordPool(customWords).size < CodenamesConstants.BOARD_SIZE) {
            errors += "مجموع واژگان موجود برای چینش صفحه ۵×۵ کافی نیست."
        }

        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<CodenamesConfig> = runCatching {
            val rawMode = raw[CodenamesConstants.KEY_MODE]
            val isAuto = rawMode == CodenamesConstants.MODE_AUTO
            val mode = when {
                rawMode == null || isAuto -> CodenamesMode.CLASSIC_TEAMS
                else -> CodenamesMode.fromWireCode(rawMode)
                    ?: error("Invalid Codenames mode: $rawMode")
            }
            val timerSec = raw[CodenamesConstants.KEY_TURN_TIMER_SEC]?.toInt()
                ?: CodenamesConstants.DEFAULT_TURN_TIMER_SEC
            val enforceClue = raw[CodenamesConstants.KEY_ENFORCE_CLUE_CHECK]?.toBooleanStrictOrNull() ?: true
            val duetTokens = raw[CodenamesConstants.KEY_DUET_TIMER_TOKENS]?.toInt()
                ?: CodenamesConstants.DEFAULT_DUET_TOKENS
            val customWords = CodenamesWordCatalog.decodeCustomWords(raw[CodenamesConstants.KEY_CUSTOM_WORDS])
            CodenamesConfig(
                mode = mode,
                turnTimerSeconds = timerSec,
                enforceBoardWordClueCheck = enforceClue,
                duetTimerTokens = duetTokens,
                customWords = customWords,
                isAutoMode = isAuto
            )
        }
    }
}

data class CodenamesCardState(
    val index: Int,
    val wordFa: String,
    val suggestedByPlayerIds: Set<PlayerId> = emptySet(),
    val revealedColor: CodenamesCardColor? = null,
    val revealedSideAColor: CodenamesCardColor? = null,
    val revealedSideBColor: CodenamesCardColor? = null,
    val revealedByPlayerId: PlayerId? = null
) {
    val isRevealedClassic: Boolean
        get() = revealedColor != null

    val isDuetGreenSolved: Boolean
        get() = revealedSideAColor == CodenamesCardColor.GREEN_AGENT ||
            revealedSideBColor == CodenamesCardColor.GREEN_AGENT ||
            revealedColor == CodenamesCardColor.GREEN_AGENT

    val isDuetAssassinRevealed: Boolean
        get() = revealedSideAColor == CodenamesCardColor.ASSASSIN ||
            revealedSideBColor == CodenamesCardColor.ASSASSIN ||
            revealedColor == CodenamesCardColor.ASSASSIN

    fun isGuessableFor(mode: CodenamesMode, clueGiverSide: CodenamesDuetSide?): Boolean {
        return when (mode) {
            CodenamesMode.CLASSIC_TEAMS -> revealedColor == null
            CodenamesMode.DUET_COOP -> {
                if (isDuetGreenSolved || isDuetAssassinRevealed) return false
                when (clueGiverSide) {
                    CodenamesDuetSide.SIDE_A -> revealedSideAColor == null
                    CodenamesDuetSide.SIDE_B -> revealedSideBColor == null
                    null -> false
                }
            }
        }
    }
}

data class CodenamesClueEntry(
    val turnNumber: Int,
    val spymasterPlayerId: PlayerId,
    val team: CodenamesTeam? = null,
    val duetSide: CodenamesDuetSide? = null,
    val wordFa: String,
    val count: Int,
    val givenAtLogicalMs: Long
) {
    val displayCountFa: String
        get() = when {
            count < 0 -> "∞"
            else -> com.example.core.util.PersianDigits.format(count)
        }
}

/**
 * نقشه کلید محرمانه یک سرگروه (در حالت کلاسیک) یا یک طرف (در حالت دوتایی).
 * هرگز در وضعیت عمومی [CodenamesMatchState]، لاگ Raft یا پایگاه‌داده SQLite ذخیره نمی‌شود
 * و صرفاً پس از رمزگشایی HPKE روی دستگاه مجاز در حافظه RAM نگهداری می‌شود.
 */
data class CodenamesPrivateKeycard(
    val mode: CodenamesMode,
    val viewerRole: CodenamesTeamRole,
    val startingTeam: CodenamesTeam? = null,
    val colors: List<CodenamesCardColor>
) {
    init {
        require(colors.size == CodenamesConstants.BOARD_SIZE) {
            "Keycard must have ${CodenamesConstants.BOARD_SIZE} colors"
        }
    }
}

data class CodenamesFullRevealPayload(
    val classicOrSideAColors: List<CodenamesCardColor>,
    val sideBColors: List<CodenamesCardColor> = emptyList(),
    val cardSalts: List<ByteArray>,
    val sideBCardSalts: List<ByteArray> = emptyList()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CodenamesFullRevealPayload) return false
        if (classicOrSideAColors != other.classicOrSideAColors) return false
        if (sideBColors != other.sideBColors) return false
        if (cardSalts.size != other.cardSalts.size || sideBCardSalts.size != other.sideBCardSalts.size) return false
        for (i in cardSalts.indices) if (!cardSalts[i].contentEquals(other.cardSalts[i])) return false
        for (i in sideBCardSalts.indices) if (!sideBCardSalts[i].contentEquals(other.sideBCardSalts[i])) return false
        return true
    }

    override fun hashCode(): Int {
        var r = classicOrSideAColors.hashCode()
        r = 31 * r + sideBColors.hashCode()
        return r
    }
}

data class CodenamesDealerSecretBundle(
    val mode: CodenamesMode,
    val revealPayload: CodenamesFullRevealPayload,
    val fullRevealSalt: ByteArray
) {
    fun cardSecretForReveal(
        index: Int,
        clueGiverSide: CodenamesDuetSide?
    ): Pair<CodenamesCardColor, ByteArray> {
        return when (mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                revealPayload.classicOrSideAColors[index] to revealPayload.cardSalts[index]
            }
            CodenamesMode.DUET_COOP -> {
                if (clueGiverSide == CodenamesDuetSide.SIDE_B) {
                    revealPayload.sideBColors[index] to revealPayload.sideBCardSalts[index]
                } else {
                    revealPayload.classicOrSideAColors[index] to revealPayload.cardSalts[index]
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CodenamesDealerSecretBundle) return false
        return mode == other.mode &&
            revealPayload == other.revealPayload &&
            fullRevealSalt.contentEquals(other.fullRevealSalt)
    }

    override fun hashCode(): Int = 31 * revealPayload.hashCode() + fullRevealSalt.contentHashCode()
}

data class CodenamesMatchState(
    val matchId: String,
    val config: CodenamesConfig,
    val phase: CodenamesPhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val roleAssignments: Map<PlayerId, CodenamesTeamRole> = emptyMap(),
    val dealerPlayerId: PlayerId? = null,
    val startingTeam: CodenamesTeam? = null,
    val currentTeam: CodenamesTeam? = null,
    val duetClueGiverSide: CodenamesDuetSide? = null,
    val cards: List<CodenamesCardState> = emptyList(),
    val cardCommitments: List<ByteArray> = emptyList(),
    val duetSideBCardCommitments: List<ByteArray> = emptyList(),
    val fullRevealCommitmentHash: ByteArray? = null,
    val sealedKeycardsByPlayer: Map<PlayerId, ByteArray> = emptyMap(),
    val dealerSealedRevealEnvelope: ByteArray = ByteArray(0),
    val clueHistory: List<CodenamesClueEntry> = emptyList(),
    val currentClue: CodenamesClueEntry? = null,
    val guessesRemaining: Int = 0,
    val guessesMadeThisTurn: Int = 0,
    val pendingRevealCardIndex: Int? = null,
    val pendingRevealGuessPlayerId: PlayerId? = null,
    val turnCounter: Int = 1,
    val turnPhaseStartedAtLogicalMs: Long? = null,
    val redRemaining: Int = 0,
    val blueRemaining: Int = 0,
    val duetAgentsFound: Int = 0,
    val duetTokensRemaining: Int = 0,
    val winningTeam: CodenamesTeam? = null,
    val duetVictory: Boolean? = null,
    val finishReason: CodenamesMatchFinishReason? = null,
    val fullBoardRevealed: Boolean = false,
    val fullRevealCommitmentVerified: Boolean = false,
    val dealerUnavailable: Boolean = false,
    val scores: Map<PlayerId, Int> = emptyMap(),
    val standings: List<PlayerMatchStanding> = emptyList(),
    val lastEventLogicalMs: Long = 0L
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.map { it.playerId }.toSet()

    fun turnTimeRemainingMs(nowLogicalMs: Long): Long? {
        val limitMs = config.turnTimerMs ?: return null
        val started = turnPhaseStartedAtLogicalMs ?: return limitMs
        val elapsed = (nowLogicalMs - started).coerceAtLeast(0L)
        return (limitMs - elapsed).coerceAtLeast(0L)
    }

    fun playersWithRole(role: CodenamesTeamRole): List<PlayerId> =
        roleAssignments.entries
            .filter { (pid, r) -> r == role && pid in activePlayerIds }
            .sortedBy { participants[it.key]?.joinOrder ?: Long.MAX_VALUE }
            .map { it.key }

    fun canLockTeamsToStart(): Boolean {
        val activeIds = activePlayerIds
        if (activeIds.any { it !in roleAssignments }) return false
        return when (config.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                activeIds.size >= CodenamesConstants.CLASSIC_MIN_PLAYERS &&
                    playersWithRole(CodenamesTeamRole.RED_SPYMASTER).isNotEmpty() &&
                    playersWithRole(CodenamesTeamRole.RED_OPERATIVE).isNotEmpty() &&
                    playersWithRole(CodenamesTeamRole.BLUE_SPYMASTER).isNotEmpty() &&
                    playersWithRole(CodenamesTeamRole.BLUE_OPERATIVE).isNotEmpty()
            }
            CodenamesMode.DUET_COOP -> {
                activeIds.size in CodenamesConstants.DUET_MIN_PLAYERS..CodenamesConstants.DUET_MAX_PLAYERS &&
                    playersWithRole(CodenamesTeamRole.SIDE_A).isNotEmpty() &&
                    playersWithRole(CodenamesTeamRole.SIDE_B).isNotEmpty()
            }
        }
    }

    fun isActiveSpymasterForCurrentTurn(playerId: PlayerId): Boolean {
        if (playerId !in activePlayerIds || phase != CodenamesPhase.SPYMASTER_CLUE) return false
        val role = roleAssignments[playerId] ?: return false
        return when (config.mode) {
            CodenamesMode.CLASSIC_TEAMS ->
                role.isClassicSpymaster && role.classicTeam == currentTeam
            CodenamesMode.DUET_COOP ->
                role.duetSide != null && role.duetSide == duetClueGiverSide
        }
    }

    fun isActiveGuesserForCurrentTurn(playerId: PlayerId): Boolean {
        if (playerId !in activePlayerIds || phase != CodenamesPhase.OPERATIVE_GUESS) return false
        val role = roleAssignments[playerId] ?: return false
        return when (config.mode) {
            CodenamesMode.CLASSIC_TEAMS ->
                role.isClassicOperative && role.classicTeam == currentTeam
            CodenamesMode.DUET_COOP ->
                role.duetSide != null && role.duetSide == duetClueGiverSide?.opposite()
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CodenamesMatchState) return false
        if (matchId != other.matchId ||
            config != other.config ||
            phase != other.phase ||
            participants != other.participants ||
            roleAssignments != other.roleAssignments ||
            dealerPlayerId != other.dealerPlayerId ||
            startingTeam != other.startingTeam ||
            currentTeam != other.currentTeam ||
            duetClueGiverSide != other.duetClueGiverSide ||
            cards != other.cards ||
            clueHistory != other.clueHistory ||
            currentClue != other.currentClue ||
            guessesRemaining != other.guessesRemaining ||
            guessesMadeThisTurn != other.guessesMadeThisTurn ||
            pendingRevealCardIndex != other.pendingRevealCardIndex ||
            pendingRevealGuessPlayerId != other.pendingRevealGuessPlayerId ||
            turnCounter != other.turnCounter ||
            turnPhaseStartedAtLogicalMs != other.turnPhaseStartedAtLogicalMs ||
            redRemaining != other.redRemaining ||
            blueRemaining != other.blueRemaining ||
            duetAgentsFound != other.duetAgentsFound ||
            duetTokensRemaining != other.duetTokensRemaining ||
            winningTeam != other.winningTeam ||
            duetVictory != other.duetVictory ||
            finishReason != other.finishReason ||
            fullBoardRevealed != other.fullBoardRevealed ||
            fullRevealCommitmentVerified != other.fullRevealCommitmentVerified ||
            dealerUnavailable != other.dealerUnavailable ||
            scores != other.scores ||
            standings != other.standings ||
            lastEventLogicalMs != other.lastEventLogicalMs
        ) {
            return false
        }
        if (cardCommitments.size != other.cardCommitments.size) return false
        for (i in cardCommitments.indices) {
            if (!cardCommitments[i].contentEquals(other.cardCommitments[i])) return false
        }
        if (duetSideBCardCommitments.size != other.duetSideBCardCommitments.size) return false
        for (i in duetSideBCardCommitments.indices) {
            if (!duetSideBCardCommitments[i].contentEquals(other.duetSideBCardCommitments[i])) return false
        }
        val hashA = fullRevealCommitmentHash
        val hashB = other.fullRevealCommitmentHash
        if (hashA == null != (hashB == null)) return false
        if (hashA != null && hashB != null && !hashA.contentEquals(hashB)) return false
        if (sealedKeycardsByPlayer.keys != other.sealedKeycardsByPlayer.keys) return false
        for ((pid, bytes) in sealedKeycardsByPlayer) {
            val otherBytes = other.sealedKeycardsByPlayer[pid] ?: return false
            if (!bytes.contentEquals(otherBytes)) return false
        }
        if (!dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope)) return false
        return true
    }

    override fun hashCode(): Int {
        var r = matchId.hashCode()
        r = 31 * r + config.hashCode()
        r = 31 * r + phase.hashCode()
        r = 31 * r + roleAssignments.hashCode()
        r = 31 * r + (currentClue?.hashCode() ?: 0)
        r = 31 * r + clueHistory.hashCode()
        r = 31 * r + guessesRemaining
        r = 31 * r + guessesMadeThisTurn
        r = 31 * r + (pendingRevealCardIndex ?: -1)
        r = 31 * r + (pendingRevealGuessPlayerId?.hashCode() ?: 0)
        r = 31 * r + turnCounter
        r = 31 * r + (turnPhaseStartedAtLogicalMs?.hashCode() ?: 0)
        r = 31 * r + redRemaining
        r = 31 * r + blueRemaining
        r = 31 * r + duetAgentsFound
        r = 31 * r + duetTokensRemaining
        r = 31 * r + (winningTeam?.hashCode() ?: 0)
        r = 31 * r + (duetVictory?.hashCode() ?: 0)
        r = 31 * r + (finishReason?.hashCode() ?: 0)
        r = 31 * r + fullBoardRevealed.hashCode()
        r = 31 * r + fullRevealCommitmentVerified.hashCode()
        r = 31 * r + dealerUnavailable.hashCode()
        r = 31 * r + scores.hashCode()
        r = 31 * r + standings.hashCode()
        r = 31 * r + lastEventLogicalMs.hashCode()
        r = 31 * r + cardCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
        r = 31 * r + duetSideBCardCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
        r = 31 * r + (fullRevealCommitmentHash?.contentHashCode() ?: 0)
        r = 31 * r + sealedKeycardsByPlayer.entries.fold(0) { acc, (k, v) ->
            acc + (k.hashCode() xor v.contentHashCode())
        }
        r = 31 * r + dealerSealedRevealEnvelope.contentHashCode()
        return r
    }
}

/**
 * تعهد رمزنگاری SHA-256 برای تک‌تک کارت‌های نقشه کلید جهت افشای تأییدشده کارت به کارت:
 * `SHA-256("JAMBAZI-CN-CARD-COMMIT-V1" || roomId || gameId || matchId || roundIndex || sideTag || cardIndex || colorCode || salt_i)`
 */
object CodenamesCommitment {
    private val CARD_DOMAIN = "JAMBAZI-CN-CARD-COMMIT-V1".toByteArray(Charsets.UTF_8)

    fun computeCardCommitmentHash(
        context: HiddenDealContext,
        sideTag: Byte,
        cardIndex: Int,
        color: CodenamesCardColor,
        salt: ByteArray
    ): ByteArray {
        require(cardIndex in 0 until CodenamesConstants.BOARD_SIZE) { "Invalid cardIndex: $cardIndex" }
        require(salt.size in HiddenStateCommitment.MIN_SALT_BYTES..HiddenStateCommitment.MAX_SALT_BYTES) {
            "Invalid card salt length: ${salt.size}"
        }
        val w = GameBinaryWriter()
        w.writeBytes(CARD_DOMAIN)
        w.writeString(context.roomId.value)
        w.writeString(context.gameId)
        w.writeString(context.matchId)
        w.writeInt(context.roundIndex)
        w.writeByte(sideTag)
        w.writeInt(cardIndex)
        w.writeString(color.wireCode)
        w.writeBytes(salt)
        return MessageDigest.getInstance("SHA-256").digest(w.toByteArray())
    }

    fun verifyCardCommitment(
        expectedHash: ByteArray,
        context: HiddenDealContext,
        sideTag: Byte,
        cardIndex: Int,
        color: CodenamesCardColor,
        salt: ByteArray
    ): Boolean {
        if (expectedHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) return false
        if (cardIndex !in 0 until CodenamesConstants.BOARD_SIZE) return false
        if (salt.size !in HiddenStateCommitment.MIN_SALT_BYTES..HiddenStateCommitment.MAX_SALT_BYTES) return false
        val actual = computeCardCommitmentHash(context, sideTag, cardIndex, color, salt)
        return ConstantTime.equals(expectedHash, actual)
    }
}

data class CodenamesGeneratedDeal(
    val command: CodenamesCommand.CommitCodenamesDeal,
    val secretBundle: CodenamesDealerSecretBundle
)

object CodenamesDealGenerator {

    fun generateAndSealDeal(
        roomId: com.example.governance.RoomId,
        matchState: CodenamesMatchState,
        usedNormalizedWords: Set<String> = emptySet(),
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<CodenamesGeneratedDeal> = runCatching {
        require(sealerHook.isSealingEnabled) { "HPKE sealer hook must be enabled for Codenames" }
        val config = matchState.config
        val words = CodenamesWordCatalog.pickBoardWords(
            customWords = config.customWords,
            usedNormalizedWords = usedNormalizedWords,
            random = random
        )
        require(words.size == CodenamesConstants.BOARD_SIZE) { "Expected 25 Codenames words" }

        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = 1,
            gameId = CodenamesConstants.GAME_ID
        )
        val purpose = context.playerDealPurpose()
        val dealerPurpose = context.dealerRevealPurpose()

        val activeIds = matchState.activePlayerIds
        val roleAssignments = matchState.roleAssignments

        val startingTeam: CodenamesTeam?
        val classicOrSideAColors: List<CodenamesCardColor>
        val sideBColors: List<CodenamesCardColor>
        val cardSaltsA = List(CodenamesConstants.BOARD_SIZE) { random.nextBytes(16) }
        val cardSaltsB: List<ByteArray>
        val commitmentsA: List<ByteArray>
        val commitmentsB: List<ByteArray>
        val sealedKeycards = LinkedHashMap<PlayerId, ByteArray>()

        when (config.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                val startTeam = if (CodenamesWordCatalog.nextInt(random, 2) == 0) CodenamesTeam.RED else CodenamesTeam.BLUE
                startingTeam = startTeam
                val rawColors = MutableList(CodenamesConstants.BOARD_SIZE) { CodenamesCardColor.NEUTRAL }
                val startColor = startTeam.cardColor()
                val secondColor = startTeam.opponent().cardColor()
                for (i in 0 until 9) rawColors[i] = startColor
                for (i in 9 until 17) rawColors[i] = secondColor
                for (i in 17 until 24) rawColors[i] = CodenamesCardColor.NEUTRAL
                rawColors[24] = CodenamesCardColor.ASSASSIN
                shuffleColors(rawColors, random)

                classicOrSideAColors = rawColors.toList()
                sideBColors = emptyList()
                cardSaltsB = emptyList()
                commitmentsA = classicOrSideAColors.mapIndexed { idx, color ->
                    CodenamesCommitment.computeCardCommitmentHash(
                        context = context,
                        sideTag = CodenamesConstants.SIDE_TAG_CLASSIC,
                        cardIndex = idx,
                        color = color,
                        salt = cardSaltsA[idx]
                    )
                }
                commitmentsB = emptyList()

                // مهروموم‌کردن نقشه کلید منحصراً برای سرگروه‌ها (بازیکنان عادی هیچ متن رمزنگاری‌شده‌ای هم دریافت نمی‌کنند)
                val spymasters = activeIds.filter { pid ->
                    roleAssignments[pid]?.isClassicSpymaster == true
                }.sortedBy { it.value }
                require(spymasters.size >= 2) { "Classic Codenames requires Red and Blue Spymasters" }
                for (spymasterId in spymasters) {
                    val role = roleAssignments.getValue(spymasterId)
                    val hpkeKey = verifiedHpkeKeys[spymasterId]
                        ?: error("Missing verified HPKE public key for Spymaster ${spymasterId.value}")
                    val keycardBytes = CodenamesPrivateKeycardCodec.encode(
                        CodenamesPrivateKeycard(
                            mode = CodenamesMode.CLASSIC_TEAMS,
                            viewerRole = role,
                            startingTeam = startTeam,
                            colors = classicOrSideAColors
                        )
                    )
                    val sealed = sealerHook.sealForPlayer(
                        roomId = roomId,
                        gameId = CodenamesConstants.GAME_ID,
                        purpose = purpose,
                        recipientPeerId = PeerId(spymasterId.value),
                        recipientPublicKeysetBytes = hpkeKey.keysetBytes,
                        plaintext = keycardBytes
                    ).getOrThrow()
                    sealedKeycards[spymasterId] = sealed.ciphertext
                }
            }

            CodenamesMode.DUET_COOP -> {
                startingTeam = null
                // جدول رسمی دوئت:
                // (G,G)=3, (G,N)=5, (G,A)=1, (N,G)=5, (A,G)=1, (N,N)=7, (N,A)=1, (A,N)=1, (A,A)=1  => مجموع ۲۵
                val pairs = mutableListOf<Pair<CodenamesCardColor, CodenamesCardColor>>()
                repeat(3) { pairs += CodenamesCardColor.GREEN_AGENT to CodenamesCardColor.GREEN_AGENT }
                repeat(5) { pairs += CodenamesCardColor.GREEN_AGENT to CodenamesCardColor.NEUTRAL }
                pairs += CodenamesCardColor.GREEN_AGENT to CodenamesCardColor.ASSASSIN
                repeat(5) { pairs += CodenamesCardColor.NEUTRAL to CodenamesCardColor.GREEN_AGENT }
                pairs += CodenamesCardColor.ASSASSIN to CodenamesCardColor.GREEN_AGENT
                repeat(7) { pairs += CodenamesCardColor.NEUTRAL to CodenamesCardColor.NEUTRAL }
                pairs += CodenamesCardColor.NEUTRAL to CodenamesCardColor.ASSASSIN
                pairs += CodenamesCardColor.ASSASSIN to CodenamesCardColor.NEUTRAL
                pairs += CodenamesCardColor.ASSASSIN to CodenamesCardColor.ASSASSIN
                shufflePairs(pairs, random)

                classicOrSideAColors = pairs.map { it.first }
                sideBColors = pairs.map { it.second }
                cardSaltsB = List(CodenamesConstants.BOARD_SIZE) { random.nextBytes(16) }

                commitmentsA = classicOrSideAColors.mapIndexed { idx, color ->
                    CodenamesCommitment.computeCardCommitmentHash(
                        context = context,
                        sideTag = CodenamesConstants.SIDE_TAG_DUET_A,
                        cardIndex = idx,
                        color = color,
                        salt = cardSaltsA[idx]
                    )
                }
                commitmentsB = sideBColors.mapIndexed { idx, color ->
                    CodenamesCommitment.computeCardCommitmentHash(
                        context = context,
                        sideTag = CodenamesConstants.SIDE_TAG_DUET_B,
                        cardIndex = idx,
                        color = color,
                        salt = cardSaltsB[idx]
                    )
                }

                // هر بازیکن صرفاً نقشه سمت خود را دریافت می‌کند
                val duetPlayers = activeIds.sortedBy { it.value }
                for (pid in duetPlayers) {
                    val role = roleAssignments[pid]
                        ?: error("Missing Duet side for player ${pid.value}")
                    val sideColors = when (role) {
                        CodenamesTeamRole.SIDE_A -> classicOrSideAColors
                        CodenamesTeamRole.SIDE_B -> sideBColors
                        else -> error("Invalid role $role for Duet Codenames")
                    }
                    val hpkeKey = verifiedHpkeKeys[pid]
                        ?: error("Missing verified HPKE public key for player ${pid.value}")
                    val keycardBytes = CodenamesPrivateKeycardCodec.encode(
                        CodenamesPrivateKeycard(
                            mode = CodenamesMode.DUET_COOP,
                            viewerRole = role,
                            startingTeam = null,
                            colors = sideColors
                        )
                    )
                    val sealed = sealerHook.sealForPlayer(
                        roomId = roomId,
                        gameId = CodenamesConstants.GAME_ID,
                        purpose = purpose,
                        recipientPeerId = PeerId(pid.value),
                        recipientPublicKeysetBytes = hpkeKey.keysetBytes,
                        plaintext = keycardBytes
                    ).getOrThrow()
                    sealedKeycards[pid] = sealed.ciphertext
                }
            }
        }

        val fullRevealPayload = CodenamesFullRevealPayload(
            classicOrSideAColors = classicOrSideAColors,
            sideBColors = sideBColors,
            cardSalts = cardSaltsA,
            sideBCardSalts = cardSaltsB
        )
        val fullRevealBytes = CodenamesFullRevealPayloadCodec.encode(fullRevealPayload)
        val fullSalt = random.nextBytes(16)
        val fullCommitmentHash = HiddenStateCommitment.computeCommitmentHash(
            context = context,
            revealPayload = fullRevealBytes,
            salt = fullSalt
        )

        val bundle = CodenamesDealerSecretBundle(
            mode = config.mode,
            revealPayload = fullRevealPayload,
            fullRevealSalt = fullSalt
        )
        val dealerKey = verifiedHpkeKeys[dealerPlayerId]
            ?: error("Missing verified HPKE public key for dealer ${dealerPlayerId.value}")
        val dealerEnvelope = sealerHook.sealForPlayer(
            roomId = roomId,
            gameId = CodenamesConstants.GAME_ID,
            purpose = dealerPurpose,
            recipientPeerId = PeerId(dealerPlayerId.value),
            recipientPublicKeysetBytes = dealerKey.keysetBytes,
            plaintext = CodenamesDealerSecretBundleCodec.encode(bundle)
        ).getOrThrow().ciphertext

        val cmd = CodenamesCommand.CommitCodenamesDeal(
            dealerPlayerId = dealerPlayerId,
            startingTeam = startingTeam,
            words = words,
            cardCommitments = commitmentsA,
            duetSideBCardCommitments = commitmentsB,
            fullRevealCommitmentHash = fullCommitmentHash,
            sealedKeycardsByPlayer = sealedKeycards,
            dealerSealedRevealEnvelope = dealerEnvelope,
            nowLogicalMs = nowLogicalMs
        )
        CodenamesGeneratedDeal(command = cmd, secretBundle = bundle)
    }

    fun openLocalKeycard(
        roomId: com.example.governance.RoomId,
        matchState: CodenamesMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<CodenamesPrivateKeycard> = runCatching {
        val ciphertext = matchState.sealedKeycardsByPlayer[localPlayerId]
            ?: throw NoSuchElementException("No sealed keycard for player ${localPlayerId.value}")
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = 1,
            gameId = CodenamesConstants.GAME_ID
        )
        val plain = sealerHook.openForPlayer(
            roomId = roomId,
            sealedPayload = com.example.game.core.SealedPrivateGamePayload(
                gameId = CodenamesConstants.GAME_ID,
                recipientPeerId = PeerId(localPlayerId.value),
                purpose = context.playerDealPurpose(),
                ciphertext = ciphertext
            ),
            recipientKeyPair = localHpkeKeyPair
        ).getOrThrow()
        CodenamesPrivateKeycardCodec.decode(plain)
    }

    fun openDealerSecretBundle(
        roomId: com.example.governance.RoomId,
        matchState: CodenamesMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<CodenamesDealerSecretBundle> = runCatching {
        require(matchState.dealerPlayerId == dealerPlayerId) {
            "Local player is not the Codenames match dealer"
        }
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = matchState.matchId,
            roundIndex = 1,
            gameId = CodenamesConstants.GAME_ID
        )
        val plain = com.example.game.core.HiddenStateDealer.openDealerRevealEnvelope(
            sealerHook = sealerHook,
            context = context,
            dealerPlayerId = dealerPlayerId,
            dealerSealedRevealEnvelope = matchState.dealerSealedRevealEnvelope,
            dealerHpkeKeyPair = dealerHpkeKeyPair
        ).getOrThrow()
        val bundle = CodenamesDealerSecretBundleCodec.decode(plain)
        val expectedHash = matchState.fullRevealCommitmentHash
            ?: error("Missing fullRevealCommitmentHash on matchState")
        val verified = HiddenStateCommitment.verifyCommitment(
            expectedHash = expectedHash,
            context = context,
            revealPayload = CodenamesFullRevealPayloadCodec.encode(bundle.revealPayload),
            salt = bundle.fullRevealSalt
        )
        require(verified) { "Unsealed Codenames dealer bundle failed SHA-256 verification" }
        bundle
    }

    private fun shuffleColors(list: MutableList<CodenamesCardColor>, random: SecurityRandom) {
        for (i in list.lastIndex downTo 1) {
            val j = CodenamesWordCatalog.nextInt(random, i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }

    private fun shufflePairs(
        list: MutableList<Pair<CodenamesCardColor, CodenamesCardColor>>,
        random: SecurityRandom
    ) {
        for (i in list.lastIndex downTo 1) {
            val j = CodenamesWordCatalog.nextInt(random, i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }
}
