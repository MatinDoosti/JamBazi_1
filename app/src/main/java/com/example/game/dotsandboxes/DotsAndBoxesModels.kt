package com.example.game.dotsandboxes

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object DotsAndBoxesConstants {
    const val GAME_ID: String = "dots_and_boxes"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 6

    const val KEY_GRID_SIZE: String = "grid_size"
    const val KEY_TURN_TIME_LIMIT_SEC: String = "turn_time_limit_sec"

    val ALLOWED_GRID_SIZES: List<Int> = listOf(4, 5, 6, 7, 8)
    val ALLOWED_TURN_TIMERS_SEC: List<Int> = listOf(0, 15, 30, 45, 60)

    const val DEFAULT_GRID_SIZE: Int = 5
    const val DEFAULT_TURN_TIME_LIMIT_SEC: Int = 0
}

/**
 * پیش‌تنظیم‌های اندازه صفحه بازی «نقطه و خط» (تعداد نقاط در هر بُعد).
 */
enum class DotsAndBoxesGridPreset(
    val dotsPerSide: Int,
    val titleFa: String
) {
    SMALL_4X4(4, "کوچک"),
    STANDARD_5X5(5, "استاندارد"),
    MEDIUM_6X6(6, "متوسط"),
    LARGE_7X7(7, "بزرگ"),
    XLARGE_8X8(8, "خیلی بزرگ");

    val boxCount: Int
        get() = (dotsPerSide - 1) * (dotsPerSide - 1)

    val summaryFa: String
        get() = "${PersianDigits.format(dotsPerSide)}×${PersianDigits.format(dotsPerSide)} نقطه (${PersianDigits.format(boxCount)} خانه)"

    companion object {
        fun fromDotsPerSide(dots: Int): DotsAndBoxesGridPreset? =
            entries.firstOrNull { it.dotsPerSide == dots }
    }
}

/**
 * تنظیمات اعتبارسنجی‌شده مسابقه «نقطه و خط» که پیش از شروع در لاگ Raft تعهد می‌شود.
 */
data class DotsAndBoxesConfig(
    val dotsRows: Int = DotsAndBoxesConstants.DEFAULT_GRID_SIZE,
    val dotsCols: Int = DotsAndBoxesConstants.DEFAULT_GRID_SIZE,
    val turnTimeLimitMs: Long? = null
) {
    val boxRows: Int get() = dotsRows - 1
    val boxCols: Int get() = dotsCols - 1
    val totalBoxes: Int get() = boxRows * boxCols
    val totalHorizontalEdges: Int get() = dotsRows * (dotsCols - 1)
    val totalVerticalEdges: Int get() = (dotsRows - 1) * dotsCols
    val totalEdges: Int get() = totalHorizontalEdges + totalVerticalEdges

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in DotsAndBoxesConstants.MIN_PLAYERS..DotsAndBoxesConstants.MAX_PLAYERS) {
            errors += "بازی «نقطه و خط» برای ${PersianDigits.format(DotsAndBoxesConstants.MIN_PLAYERS)} تا ${PersianDigits.format(DotsAndBoxesConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (dotsRows != dotsCols || dotsRows !in DotsAndBoxesConstants.ALLOWED_GRID_SIZES) {
            errors += "اندازه صفحه باید یکی از حالت‌های ۴×۴ تا ۸×۸ نقطه باشد."
        }
        if (turnTimeLimitMs != null) {
            val sec = turnTimeLimitMs / 1_000L
            if (turnTimeLimitMs % 1_000L != 0L || sec.toInt() !in listOf(15, 30, 45, 60)) {
                errors += "زمان هر نوبت باید غیرفعال یا یکی از گزینه‌های ۱۵، ۳۰، ۴۵ یا ۶۰ ثانیه باشد."
            }
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        DotsAndBoxesConstants.KEY_GRID_SIZE to dotsRows.toString(),
        DotsAndBoxesConstants.KEY_TURN_TIME_LIMIT_SEC to ((turnTimeLimitMs ?: 0L) / 1_000L).toString()
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<DotsAndBoxesConfig> = runCatching {
            val gridSize = raw[DotsAndBoxesConstants.KEY_GRID_SIZE]?.trim()?.toInt()
                ?: DotsAndBoxesConstants.DEFAULT_GRID_SIZE
            val turnSec = raw[DotsAndBoxesConstants.KEY_TURN_TIME_LIMIT_SEC]?.trim()?.toInt()
                ?: DotsAndBoxesConstants.DEFAULT_TURN_TIME_LIMIT_SEC
            DotsAndBoxesConfig(
                dotsRows = gridSize,
                dotsCols = gridSize,
                turnTimeLimitMs = if (turnSec == 0) null else turnSec * 1_000L
            )
        }
    }
}

enum class EdgeOrientation(val wireCode: Byte) {
    HORIZONTAL(0),
    VERTICAL(1);

    companion object {
        fun fromWireCode(code: Byte): EdgeOrientation = when (code) {
            HORIZONTAL.wireCode -> HORIZONTAL
            VERTICAL.wireCode -> VERTICAL
            else -> throw IllegalArgumentException("Unknown DotsAndBoxes edge orientation wire code: $code")
        }
    }
}

/**
 * نشانی دقیق یک ضلع روی صفحه نقطه‌وخط.
 * - برای [EdgeOrientation.HORIZONTAL]: `row in 0 until dotsRows` و `col in 0 until (dotsCols - 1)`
 * - برای [EdgeOrientation.VERTICAL]: `row in 0 until (dotsRows - 1)` و `col in 0 until dotsCols`
 */
data class BoardEdge(
    val orientation: EdgeOrientation,
    val row: Int,
    val col: Int
)

/**
 * نشانی یک خانه (مربع `1×1`) روی صفحه نقطه‌وخط.
 */
data class BoardBox(
    val row: Int,
    val col: Int
)

enum class DotsAndBoxesPhase {
    PLAYING,
    MATCH_FINISHED
}

enum class DotsAndBoxesFinishReason {
    ALL_BOXES_CLAIMED,
    INSUFFICIENT_ACTIVE_PLAYERS,
    EARLY_TERMINATION
}

/**
 * وضعیت کامل، قطعی و تغییرناپذیر (Immutable) یک مسابقه «نقطه و خط».
 * تمام گره‌های اتاق با بازپخش مدخل‌های تعهدشده Raft به وضعیت کاملاً یکسان همگرا می‌شوند.
 */
data class DotsAndBoxesMatchState(
    val config: DotsAndBoxesConfig,
    val phase: DotsAndBoxesPhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val turnOrder: List<PlayerId>,
    val currentTurnPlayerId: PlayerId?,
    val turnSequenceNumber: Long = 0L,
    val turnStartedAtLogicalMs: Long? = null,
    val lastEventLogicalMs: Long = 0L,
    val horizontalEdges: List<List<PlayerId?>>,
    val verticalEdges: List<List<PlayerId?>>,
    val boxOwners: List<List<PlayerId?>>,
    val lastClaimedEdge: BoardEdge? = null,
    val lastClaimedBy: PlayerId? = null,
    val lastCompletedBoxes: List<BoardBox> = emptyList(),
    val lastMoveGrantedBonusTurn: Boolean = false,
    val lastTurnTimedOutPlayerId: PlayerId? = null,
    val moveCount: Int = 0,
    val scores: Map<PlayerId, Int>,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val endedEarly: Boolean = false,
    val finishReason: DotsAndBoxesFinishReason? = null
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.mapTo(LinkedHashSet()) { it.playerId }

    val claimedBoxesCount: Int
        get() = boxOwners.sumOf { row -> row.count { it != null } }

    val remainingBoxesCount: Int
        get() = (config.totalBoxes - claimedBoxesCount).coerceAtLeast(0)

    fun isEdgeInBounds(edge: BoardEdge): Boolean = when (edge.orientation) {
        EdgeOrientation.HORIZONTAL ->
            edge.row in 0 until config.dotsRows && edge.col in 0 until (config.dotsCols - 1)
        EdgeOrientation.VERTICAL ->
            edge.row in 0 until (config.dotsRows - 1) && edge.col in 0 until config.dotsCols
    }

    fun edgeOwner(edge: BoardEdge): PlayerId? {
        if (!isEdgeInBounds(edge)) return null
        return when (edge.orientation) {
            EdgeOrientation.HORIZONTAL -> horizontalEdges[edge.row][edge.col]
            EdgeOrientation.VERTICAL -> verticalEdges[edge.row][edge.col]
        }
    }

    fun isEdgeClaimed(edge: BoardEdge): Boolean = edgeOwner(edge) != null
}
