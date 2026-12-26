package com.example.game.golyapooch

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۲۲: «گل یا پوچ» (Gol ya Pooch).
 */
object GolYaPoochConstants {
    const val GAME_ID: String = "gol_ya_pooch"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 6
    const val DEFAULT_TOTAL_PLAYERS: Int = 2

    const val CLASSIC_DUEL_TARGET_SCORE: Int = 4
    const val PRO_DUEL_TARGET_SCORE: Int = 7
    const val TEAM_TARGET_SCORE: Int = 7

    const val KEY_VARIANT: String = "variant"
    const val KEY_TEAM_SIZE: String = "team_size"

    const val DEFAULT_TEAM_SIZE: Int = 2
    const val MAX_HISTORY_ENTRIES: Int = 40
}

/**
 * گونه‌های ۳گانه بازی «گل یا پوچ».
 */
enum class GolYaPoochVariant(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val targetScore: Int,
    val isTeamMode: Boolean,
    val hasTakZarb: Boolean,
    val requiresShahGol: Boolean
) {
    CLASSIC_DUEL_4(
        wireCode = "classic_4",
        titleFa = "دوئل کلاسیک ۴",
        titleEn = "Classic Duel (4 pts)",
        subtitleFa = "۲ نفره • جابه‌جایی نقش بعد از هر حدس • اولین ۴ امتیاز برنده است",
        targetScore = GolYaPoochConstants.CLASSIC_DUEL_TARGET_SCORE,
        isTeamMode = false,
        hasTakZarb = false,
        requiresShahGol = false
    ),
    PRO_DUEL_7(
        wireCode = "pro_7",
        titleFa = "دوئل حرفه‌ای ۷",
        titleEn = "Pro Duel (7 pts)",
        subtitleFa = "۲ نفره • تا ۷ امتیاز با ۱ «تک‌ضرب طلایی ×۲» برای هر بازیکن",
        targetScore = GolYaPoochConstants.PRO_DUEL_TARGET_SCORE,
        isTeamMode = false,
        hasTakZarb = true,
        requiresShahGol = false
    ),
    IRANIAN_TEAM_PARTY(
        wireCode = "iranian_team",
        titleFa = "تیمی اصیل ایرانی",
        titleEn = "Iranian Team Party",
        subtitleFa = "۲×۲ یا ۳×۳ • پوچ‌کنی، اعلام گُل و قانون شاه‌گُل تا ۷ امتیاز",
        targetScore = GolYaPoochConstants.TEAM_TARGET_SCORE,
        isTeamMode = true,
        hasTakZarb = false,
        requiresShahGol = true
    );

    companion object {
        fun fromWireCode(code: String?): GolYaPoochVariant =
            entries.firstOrNull { it.wireCode == code } ?: CLASSIC_DUEL_4

        fun fromOrdinalSafe(ordinal: Int): GolYaPoochVariant =
            entries.getOrNull(ordinal) ?: CLASSIC_DUEL_4
    }
}

/**
 * تیم‌ها یا دو طرف دوئل در «گل یا پوچ».
 */
enum class GolYaPoochTeam(
    val titleFa: String,
    val titleEn: String,
    val shortBadgeFa: String
) {
    TEAM_A(
        titleFa = "تیم یاقوت",
        titleEn = "Ruby Team",
        shortBadgeFa = "یاقوت"
    ),
    TEAM_B(
        titleFa = "تیم فیروزه",
        titleEn = "Turquoise Team",
        shortBadgeFa = "فیروزه"
    );

    fun opposite(): GolYaPoochTeam = if (this == TEAM_A) TEAM_B else TEAM_A
}

/**
 * تنظیمات قابل انتخاب برای بازی «گل یا پوچ».
 */
data class GolYaPoochRulesConfig(
    val variant: GolYaPoochVariant = GolYaPoochVariant.CLASSIC_DUEL_4,
    val teamSize: Int = GolYaPoochConstants.DEFAULT_TEAM_SIZE
) {
    val sanitizedTeamSize: Int
        get() = if (teamSize >= 3) 3 else 2

    val requiredPlayerCount: Int
        get() = if (variant.isTeamMode) sanitizedTeamSize * 2 else 2

    fun toRawConfigMap(): Map<String, String> = mapOf(
        GolYaPoochConstants.KEY_VARIANT to variant.wireCode,
        GolYaPoochConstants.KEY_TEAM_SIZE to sanitizedTeamSize.toString()
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in listOf(2, 4, 6)) {
            errors += "بازی گل یا پوچ برای ۲ بازیکن (دوئل) یا ۴/۶ بازیکن (تیمی اصیل ایرانی) طراحی شده است."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<GolYaPoochRulesConfig> = runCatching {
            val variant = GolYaPoochVariant.fromWireCode(raw[GolYaPoochConstants.KEY_VARIANT])
            val parsedSize = raw[GolYaPoochConstants.KEY_TEAM_SIZE]?.toIntOrNull()
                ?: GolYaPoochConstants.DEFAULT_TEAM_SIZE
            GolYaPoochRulesConfig(
                variant = variant,
                teamSize = if (parsedSize >= 3) 3 else 2
            )
        }
    }
}

/**
 * فازهای رسمی ماشین وضعیت بازی «گل یا پوچ».
 */
enum class GolYaPoochPhase {
    /** پنهان‌کننده مخفیانه یکی از مشت‌ها را برای پنهان کردن «گُل» انتخاب می‌کند. */
    HIDING,

    /** حدس‌زننده دست موردنظر را لمس می‌کند (یا در حالت تیمی، پوچ‌کنی یا اعلام گُل انجام می‌دهد). */
    GUESSING,

    /** باز شدن دراماتیک مشت‌ها و نمایش نتیجه راند پیش از رفتن به راند بعدی. */
    REVEAL,

    /** پایان مسابقه و اعلام برنده. */
    MATCH_FINISHED
}

/**
 * نوع نتیجه هر حرکت در «گل یا پوچ».
 */
enum class GolYaPoochRoundOutcomeKind {
    /** حدس مستقیم درست → +۱ (یا +۲ با تک‌ضرب) برای حدس‌زننده و تصاحب گُل در حالت تیمی. */
    GUESSER_FOUND_GOL,

    /** حدس مستقیم اشتباه → +۱ (یا +۲ با تک‌ضرب) برای پنهان‌کننده و حفظ گُل. */
    HIDER_DEFENDED_GOL,

    /** پوچ‌کنی موفق در حالت تیمی → دست خالی باز و حذف می‌شود. */
    POOCH_ELIMINATED,

    /** اشتباه در پوچ‌کنی (زدن روی دست دارای گُل!) → +۱ برای تیم پنهان‌کننده و حفظ گُل. */
    POOCH_HIT_GOL_BLUNDER,

    /** دفاع در برابر پوچ‌کنی در امتیاز شاه‌گُل → امتیاز آخر ثبت نمی‌شود و تیم پنهان‌کننده گُل را حفظ می‌کند. */
    SHAH_GOL_BLOCKED
}

/**
 * مشخصات یک دست (مشت چپ یا راست) روی میز.
 */
data class GolYaPoochHandInfo(
    val handIndex: Int,
    val ownerPlayerId: PlayerId,
    val ownerDisplayName: String,
    val isLeftHand: Boolean,
    val isEliminated: Boolean = false,
    val revealedContainsGol: Boolean = false
) {
    val sideLabelFa: String
        get() = if (isLeftHand) "دست چپ" else "دست راست"

    val sideLabelEn: String
        get() = if (isLeftHand) "Left Hand" else "Right Hand"
}

/**
 * خلاصه نمایش نتیجه آخرین اکشن یا باز شدن دست.
 */
data class GolYaPoochRevealSummary(
    val selectedHandIndex: Int,
    val actualGolHandIndex: Int?,
    val outcomeKind: GolYaPoochRoundOutcomeKind,
    val scoringTeam: GolYaPoochTeam?,
    val pointsAwarded: Int,
    val wasTakZarb: Boolean,
    val swappedRolesAfterReveal: Boolean,
    val messageFa: String,
    val messageEn: String,
    val isShahGolBlocked: Boolean = false
)

/**
 * سابقه حرکات برای تحلیل روان‌شناختی هوش مصنوعی (بدون نشت اطلاعات پنهان راند جاری).
 */
data class GolYaPoochGuessHistoryEntry(
    val roundNumber: Int,
    val hiderPlayerId: PlayerId,
    val guesserPlayerId: PlayerId,
    val hidingTeam: GolYaPoochTeam,
    val actualGolHandIndex: Int,
    val guessedHandIndex: Int,
    val totalHands: Int,
    val wasCorrect: Boolean,
    val wasTakZarb: Boolean,
    val wasPoochKoni: Boolean
)

/**
 * وضعیت کامل و تغییرناپذیر مسابقه «گل یا پوچ».
 *
 * **امنیت و محرمانگی اکید:**
 * فیلد [hiddenGolHandIndex] قبل از فاز [GolYaPoochPhase.REVEAL] در خروجی
 * [redactedForViewer] هرگز برای طرف حدس‌زننده (یا بیننده ناشناس) افشا نمی‌شود!
 */
data class GolYaPoochMatchState(
    val matchId: String,
    val config: GolYaPoochRulesConfig,
    val participants: List<GameParticipantSnapshot>,
    val seatOrder: List<PlayerId>,
    val teamByPlayerId: Map<PlayerId, GolYaPoochTeam>,
    val phase: GolYaPoochPhase,
    val roundNumber: Int,
    val sequenceNumber: Long,
    val hidingTeam: GolYaPoochTeam,
    val guessingTeam: GolYaPoochTeam,
    val hiderPlayerId: PlayerId,
    val guesserPlayerId: PlayerId,
    val scoreByTeam: Map<GolYaPoochTeam, Int>,
    val takZarbAvailableByTeam: Map<GolYaPoochTeam, Boolean>,
    val hidingHands: List<GolYaPoochHandInfo>,
    val eliminatedHandIndices: Set<Int>,
    val hiddenGolHandIndex: Int?,
    val lastReveal: GolYaPoochRevealSummary?,
    val history: List<GolYaPoochGuessHistoryEntry>,
    val winnerTeam: GolYaPoochTeam?,
    val winnerPlayerIds: Set<PlayerId>,
    val standings: List<PlayerMatchStanding>,
    val lastEventLogicalMs: Long
) {
    val targetScore: Int
        get() = config.variant.targetScore

    val winnerPlayerId: PlayerId?
        get() = winnerPlayerIds.firstOrNull()

    val isShahGolSituation: Boolean
        get() = config.variant.requiresShahGol &&
            scoreByTeam.values.any { it >= targetScore - 1 }

    fun teamOf(playerId: PlayerId): GolYaPoochTeam? = teamByPlayerId[playerId]

    fun isParticipant(playerId: PlayerId): Boolean = playerId in teamByPlayerId

    fun isOnHidingSide(playerId: PlayerId): Boolean =
        teamByPlayerId[playerId] == hidingTeam

    fun isOnGuessingSide(playerId: PlayerId): Boolean =
        teamByPlayerId[playerId] == guessingTeam

    fun scoreForTeam(team: GolYaPoochTeam): Int = scoreByTeam[team] ?: 0

    fun scoreForPlayer(playerId: PlayerId): Int =
        teamByPlayerId[playerId]?.let { scoreForTeam(it) } ?: 0

    fun canUseTakZarb(team: GolYaPoochTeam): Boolean =
        config.variant.hasTakZarb && (takZarbAvailableByTeam[team] == true)

    fun canPlayerUseTakZarb(playerId: PlayerId): Boolean =
        teamByPlayerId[playerId]?.let { canUseTakZarb(it) } == true &&
            phase == GolYaPoochPhase.GUESSING &&
            isOnGuessingSide(playerId)

    fun remainingActiveHandIndices(): List<Int> =
        hidingHands.filter { it.handIndex !in eliminatedHandIndices }.map { it.handIndex }

    fun displayNameOf(playerId: PlayerId): String =
        participants.firstOrNull { it.playerId == playerId }?.displayName ?: playerId.value

    fun teamLabelFa(team: GolYaPoochTeam): String {
        if (!config.variant.isTeamMode) {
            val pid = seatOrder.firstOrNull { teamByPlayerId[it] == team }
            if (pid != null) return displayNameOf(pid)
        }
        return team.titleFa
    }

    fun teamMembers(team: GolYaPoochTeam): List<GameParticipantSnapshot> =
        participants.filter { teamByPlayerId[it.playerId] == team }

    /**
     * نسخه کاملاً امن و ضد-نشت وضعیت برای [viewerPlayerId].
     *
     * تضمین قطعی:
     * - در فازهای [GolYaPoochPhase.HIDING] و [GolYaPoochPhase.GUESSING]، اگر بیننده عضو تیم
     *   پنهان‌کننده نباشد (شامل `null` یا بازیکن حدس‌زننده)، `hiddenGolHandIndex` برابر `null`
     *   و تمام `revealedContainsGol`ها برابر `false` برگردانده می‌شوند.
     * - اگر در فاز [GolYaPoochPhase.GUESSING] یک پوچ‌کنی موفق رخ داده باشد، `actualGolHandIndex`
     *   در `lastReveal` نیز سانسور و `null` باقی می‌ماند.
     * - در فازهای [GolYaPoochPhase.REVEAL] و [GolYaPoochPhase.MATCH_FINISHED]، جای واقعی گل
     *   برای همه آشکار می‌شود.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): GolYaPoochMatchState {
        val canSeeSecret = when (phase) {
            GolYaPoochPhase.REVEAL, GolYaPoochPhase.MATCH_FINISHED -> true
            GolYaPoochPhase.HIDING, GolYaPoochPhase.GUESSING ->
                viewerPlayerId != null && isOnHidingSide(viewerPlayerId)
        }
        if (canSeeSecret) {
            return if (phase == GolYaPoochPhase.REVEAL || phase == GolYaPoochPhase.MATCH_FINISHED) {
                copy(
                    hidingHands = hidingHands.map { h ->
                        h.copy(revealedContainsGol = hiddenGolHandIndex != null && h.handIndex == hiddenGolHandIndex)
                    }
                )
            } else {
                this
            }
        }
        return copy(
            hiddenGolHandIndex = null,
            hidingHands = hidingHands.map { it.copy(revealedContainsGol = false) },
            lastReveal = lastReveal?.copy(actualGolHandIndex = null)
        )
    }
}
