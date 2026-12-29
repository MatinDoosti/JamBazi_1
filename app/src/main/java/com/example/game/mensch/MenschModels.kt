package com.example.game.mensch

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object MenschConstants {
    const val GAME_ID: String = "mensch"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 4

    const val TRACK_SIZE: Int = 40
    const val PAWNS_PER_PLAYER: Int = 4
    const val FINISH_LANE_SIZE: Int = 4
    const val MAX_EMPTY_ROLL_ATTEMPTS: Int = 3
    const val MAX_CONSECUTIVE_SIXES: Int = 3

    const val KEY_THREE_ROLLS_WHEN_EMPTY: String = "three_rolls_when_empty"
    const val KEY_TRIPLE_SIX_FORFEITS_TURN: String = "triple_six_forfeits_turn"
    const val KEY_SAFE_START_SQUARES: String = "safe_start_squares"
    const val KEY_FAST_START_ONE_PAWN_OUT: String = "fast_start_one_pawn_out"
    const val KEY_BONUS_ROLL_ON_CAPTURE: String = "bonus_roll_on_capture"
    const val KEY_TURN_TIME_LIMIT_SEC: String = "turn_time_limit_sec"

    val ALLOWED_TURN_TIMERS_SEC: List<Int> = listOf(0, 15, 30, 45, 60)
    const val DEFAULT_TURN_TIMER_SEC: Int = 0
}

/**
 * رنگ‌های چهار گوشه صفحه کلاسیک منچ به ترتیب ساعتگرد.
 */
enum class MenschColor(
    val wireCode: Byte,
    val titleFa: String,
    val entryTrackIndex: Int
) {
    RED(0, "قرمز", 0),
    BLUE(1, "آبی", 10),
    GREEN(2, "سبز", 20),
    YELLOW(3, "زرد", 30);

    companion object {
        fun fromWireCode(code: Byte): MenschColor =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown MenschColor wire code: $code")

        /**
         * نگاشت صندلی‌ها به رنگ‌های صفحه:
         * - ۲ نفره: روبه‌روی هم (قرمز ۰ و سبز ۲۰) برای تقارن ۲۰ خانه‌ای.
         * - ۳ نفره: قرمز، آبی، سبز به ترتیب ساعتگرد.
         * - ۴ نفره: قرمز، آبی، سبز، زرد به ترتیب ساعتگرد.
         */
        fun assignColorsForTurnOrder(turnOrder: List<PlayerId>): Map<PlayerId, MenschColor> {
            val colors = when (turnOrder.size) {
                2 -> listOf(RED, GREEN)
                3 -> listOf(RED, BLUE, GREEN)
                else -> listOf(RED, BLUE, GREEN, YELLOW)
            }
            val map = LinkedHashMap<PlayerId, MenschColor>(turnOrder.size)
            turnOrder.forEachIndexed { index, playerId ->
                if (index < colors.size) {
                    map[playerId] = colors[index]
                }
            }
            return map
        }
    }
}

/**
 * موقعیت قطعی یک مهره روی صفحه منچ.
 */
sealed interface PawnPosition {
    data object HomeBase : PawnPosition
    data class Track(val stepsFromEntry: Int) : PawnPosition
    data class FinishLane(val slot: Int) : PawnPosition
}

/**
 * تنظیمات اعتبارسنجی‌شده مسابقه «منچ» که پیش از شروع در لاگ Raft تعهد می‌شود.
 */
data class MenschConfig(
    val threeRollsWhenEmpty: Boolean = true,
    val tripleSixForfeitsTurn: Boolean = true,
    val safeStartSquares: Boolean = false,
    val fastStartOnePawnOut: Boolean = false,
    val bonusRollOnCapture: Boolean = false,
    val turnTimerSeconds: Int = MenschConstants.DEFAULT_TURN_TIMER_SEC
) {
    val turnTimeLimitMs: Long?
        get() = if (turnTimerSeconds <= 0) null else turnTimerSeconds * 1_000L

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in MenschConstants.MIN_PLAYERS..MenschConstants.MAX_PLAYERS) {
            errors += "بازی «منچ» برای ${PersianDigits.format(MenschConstants.MIN_PLAYERS)} تا ${PersianDigits.format(MenschConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (turnTimerSeconds !in MenschConstants.ALLOWED_TURN_TIMERS_SEC) {
            errors += "تایمر هر نوبت باید غیرفعال یا یکی از گزینه‌های ۱۵، ۳۰، ۴۵ یا ۶۰ ثانیه باشد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        MenschConstants.KEY_THREE_ROLLS_WHEN_EMPTY to threeRollsWhenEmpty.toString(),
        MenschConstants.KEY_TRIPLE_SIX_FORFEITS_TURN to tripleSixForfeitsTurn.toString(),
        MenschConstants.KEY_SAFE_START_SQUARES to safeStartSquares.toString(),
        MenschConstants.KEY_FAST_START_ONE_PAWN_OUT to fastStartOnePawnOut.toString(),
        MenschConstants.KEY_BONUS_ROLL_ON_CAPTURE to bonusRollOnCapture.toString(),
        MenschConstants.KEY_TURN_TIME_LIMIT_SEC to turnTimerSeconds.toString()
    )

    companion object {
        val CLASSIC_IRANIAN = MenschConfig(
            threeRollsWhenEmpty = true,
            tripleSixForfeitsTurn = true,
            safeStartSquares = false,
            fastStartOnePawnOut = false,
            bonusRollOnCapture = false
        )

        val FAST_PARTY = MenschConfig(
            threeRollsWhenEmpty = true,
            tripleSixForfeitsTurn = true,
            safeStartSquares = true,
            fastStartOnePawnOut = true,
            bonusRollOnCapture = true
        )

        fun fromRawConfigMap(raw: Map<String, String>): Result<MenschConfig> = runCatching {
            val threeRolls = parseStrictBoolean(raw[MenschConstants.KEY_THREE_ROLLS_WHEN_EMPTY], default = true)
            val tripleSix = parseStrictBoolean(raw[MenschConstants.KEY_TRIPLE_SIX_FORFEITS_TURN], default = true)
            val safeStart = parseStrictBoolean(raw[MenschConstants.KEY_SAFE_START_SQUARES], default = false)
            val fastStart = parseStrictBoolean(raw[MenschConstants.KEY_FAST_START_ONE_PAWN_OUT], default = false)
            val bonusOnCapture = parseStrictBoolean(raw[MenschConstants.KEY_BONUS_ROLL_ON_CAPTURE], default = false)
            val timerSec = raw[MenschConstants.KEY_TURN_TIME_LIMIT_SEC]?.trim()?.toInt()
                ?: MenschConstants.DEFAULT_TURN_TIMER_SEC
            MenschConfig(
                threeRollsWhenEmpty = threeRolls,
                tripleSixForfeitsTurn = tripleSix,
                safeStartSquares = safeStart,
                fastStartOnePawnOut = fastStart,
                bonusRollOnCapture = bonusOnCapture,
                turnTimerSeconds = timerSec
            )
        }

        private fun parseStrictBoolean(rawValue: String?, default: Boolean): Boolean {
            val normalized = rawValue?.trim()?.lowercase() ?: return default
            return when (normalized) {
                "true" -> true
                "false" -> false
                else -> throw IllegalArgumentException("Invalid boolean value: $rawValue")
            }
        }
    }
}

enum class MenschPhase {
    AWAITING_ROLL,
    AWAITING_MOVE,
    MATCH_OVER
}

enum class MenschFinishReason {
    ALL_PAWNS_FINISHED,
    INSUFFICIENT_ACTIVE_PLAYERS,
    EARLY_TERMINATION
}

/**
 * گزارش آخرین رویداد قطعی منچ برای انیمیشن حرکت مهره، افکت صوتی و نوار وضعیت زنده.
 */
data class MenschMoveEvent(
    val eventSeq: Long,
    val actorPlayerId: PlayerId,
    val pawnIndex: Int? = null,
    val fromPos: PawnPosition? = null,
    val toPos: PawnPosition? = null,
    val rolledValue: Int,
    val capturedPlayerId: PlayerId? = null,
    val capturedPawnIndex: Int? = null,
    val bonusRollGranted: Boolean = false,
    val bonusRollFromCapture: Boolean = false,
    val forfeitedTripleSix: Boolean = false,
    val noLegalMoves: Boolean = false,
    val emptyAttemptNumber: Int = 0,
    val emptyMaxAttempts: Int = 0,
    val enteredFinishLane: Boolean = false,
    val timedOutAutoPass: Boolean = false
)

/**
 * قوانین خالص و مشترک حرکت، ورود به خط پایان و محاسبه مهره‌های مجاز در منچ.
 */
object MenschRules {
    fun globalTrackIndex(entryIndex: Int, stepsFromEntry: Int): Int {
        return (entryIndex + stepsFromEntry) % MenschConstants.TRACK_SIZE
    }

    fun targetPositionForMove(current: PawnPosition, roll: Int): PawnPosition? {
        if (roll !in 1..6) return null
        return when (current) {
            PawnPosition.HomeBase -> {
                if (roll == 6) PawnPosition.Track(0) else null
            }
            is PawnPosition.Track -> {
                val targetSteps = current.stepsFromEntry + roll
                when {
                    targetSteps < MenschConstants.TRACK_SIZE -> PawnPosition.Track(targetSteps)
                    targetSteps < MenschConstants.TRACK_SIZE + MenschConstants.FINISH_LANE_SIZE ->
                        PawnPosition.FinishLane(targetSteps - MenschConstants.TRACK_SIZE)
                    else -> null
                }
            }
            is PawnPosition.FinishLane -> {
                val nextSlot = current.slot + roll
                if (nextSlot in 0 until MenschConstants.FINISH_LANE_SIZE) {
                    PawnPosition.FinishLane(nextSlot)
                } else {
                    null
                }
            }
        }
    }

    fun isLegalMove(
        playerPawns: List<PawnPosition>,
        pawnIndex: Int,
        roll: Int
    ): Boolean {
        if (pawnIndex !in playerPawns.indices) return false
        val current = playerPawns[pawnIndex]
        val target = targetPositionForMove(current, roll) ?: return false
        // هیچ مهره‌ای از خود بازیکن نمی‌تواند روی خانه مقصد بنشیند
        return playerPawns.withIndex().none { (idx, existing) ->
            idx != pawnIndex && existing == target
        }
    }

    fun legalPawnIndices(playerPawns: List<PawnPosition>, roll: Int): List<Int> {
        if (roll !in 1..6) return emptyList()
        return playerPawns.indices.filter { idx -> isLegalMove(playerPawns, idx, roll) }
    }

    fun hasOnlyHomeBasePawns(playerPawns: List<PawnPosition>): Boolean {
        return playerPawns.all { it is PawnPosition.HomeBase }
    }

    fun isTrackCellSafeForDefender(defenderPos: PawnPosition, config: MenschConfig): Boolean {
        return config.safeStartSquares &&
            defenderPos is PawnPosition.Track &&
            defenderPos.stepsFromEntry == 0
    }

    fun pawnProgressValue(pos: PawnPosition): Int = when (pos) {
        PawnPosition.HomeBase -> 0
        is PawnPosition.Track -> pos.stepsFromEntry + 1
        is PawnPosition.FinishLane -> MenschConstants.TRACK_SIZE + 1 + pos.slot
    }

    fun finishedCount(pawns: List<PawnPosition>): Int =
        pawns.count { it is PawnPosition.FinishLane }

    fun totalProgressScore(pawns: List<PawnPosition>): Int =
        pawns.sumOf { pawnProgressValue(it) }
}

/**
 * وضعیت کامل، قطعی و تغییرناپذیر (Immutable) یک مسابقه «منچ».
 */
data class MenschMatchState(
    val config: MenschConfig,
    val phase: MenschPhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val turnOrder: List<PlayerId>,
    val colorByPlayer: Map<PlayerId, MenschColor>,
    val pawnsByPlayer: Map<PlayerId, List<PawnPosition>>,
    val currentTurnPlayerId: PlayerId?,
    val currentRoll: Int? = null,
    val legalPawnIndices: List<Int> = emptyList(),
    val consecutiveSixes: Int = 0,
    val emptyRollAttemptsUsed: Int = 0,
    val rollCounter: Long = 0L,
    val turnSequenceNumber: Long = 0L,
    val turnStartedAtLogicalMs: Long? = null,
    val lastEventLogicalMs: Long = 0L,
    val capturesByPlayer: Map<PlayerId, Int> = emptyMap(),
    val lastMoveEvent: MenschMoveEvent? = null,
    val winnerPlayerId: PlayerId? = null,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val endedEarly: Boolean = false,
    val finishReason: MenschFinishReason? = null
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.mapTo(LinkedHashSet()) { it.playerId }

    fun finishedCountFor(playerId: PlayerId): Int =
        MenschRules.finishedCount(pawnsByPlayer[playerId].orEmpty())
}
