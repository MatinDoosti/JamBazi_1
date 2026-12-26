package com.example.game.battleship

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های رسمی بازی #۱۸: «نبرد دریایی» (Battleship / Naval Battle).
 */
object BattleshipConstants {
    const val GAME_ID: String = "battleship"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 2

    const val KEY_VARIANT: String = "variant"
    const val KEY_NO_ADJACENT: String = "no_adjacent"

    val COLUMN_LABELS: List<String> = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")
}

/**
 * ۴ گونه استاندارد بازی «نبرد دریایی».
 */
enum class BattleshipVariant(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String,
    val gridSize: Int,
    val fleetTypes: List<BattleshipShipType>,
    val sonarCharges: Int,
    val isSalvo: Boolean
) {
    CLASSIC_10X10(
        wireCode = "CLASSIC_10X10",
        titleFa = "کلاسیک ۱۰×۱۰",
        subtitleFa = "۵ کشتی استاندارد",
        gridSize = 10,
        fleetTypes = listOf(
            BattleshipShipType.CARRIER,
            BattleshipShipType.BATTLESHIP,
            BattleshipShipType.CRUISER,
            BattleshipShipType.SUBMARINE,
            BattleshipShipType.DESTROYER
        ),
        sonarCharges = 0,
        isSalvo = false
    ),
    QUICK_8X8(
        wireCode = "QUICK_8X8",
        titleFa = "سریع ۸×۸",
        subtitleFa = "۴ کشتی • بازی کوتاه",
        gridSize = 8,
        fleetTypes = listOf(
            BattleshipShipType.BATTLESHIP,
            BattleshipShipType.CRUISER,
            BattleshipShipType.SUBMARINE,
            BattleshipShipType.DESTROYER
        ),
        sonarCharges = 0,
        isSalvo = false
    ),
    SALVO_VOLLEY(
        wireCode = "SALVO_VOLLEY",
        titleFa = "رگباری (Salvo)",
        subtitleFa = "شلیک به تعداد کشتی‌ها",
        gridSize = 10,
        fleetTypes = listOf(
            BattleshipShipType.CARRIER,
            BattleshipShipType.BATTLESHIP,
            BattleshipShipType.CRUISER,
            BattleshipShipType.SUBMARINE,
            BattleshipShipType.DESTROYER
        ),
        sonarCharges = 0,
        isSalvo = true
    ),
    RADAR_SONAR(
        wireCode = "RADAR_SONAR",
        titleFa = "رادار سونار",
        subtitleFa = "۲ اسکن رادار ۳×۳",
        gridSize = 10,
        fleetTypes = listOf(
            BattleshipShipType.CARRIER,
            BattleshipShipType.BATTLESHIP,
            BattleshipShipType.CRUISER,
            BattleshipShipType.SUBMARINE,
            BattleshipShipType.DESTROYER
        ),
        sonarCharges = 2,
        isSalvo = false
    );

    val totalFleetCells: Int
        get() = fleetTypes.sumOf { it.length }

    companion object {
        fun fromWireCode(code: String?): BattleshipVariant =
            entries.firstOrNull { it.wireCode.equals(code?.trim(), ignoreCase = true) }
                ?: CLASSIC_10X10
    }
}

/**
 * انواع کشتی‌های جنگی ناوگان دریایی.
 */
enum class BattleshipShipType(
    val length: Int,
    val titleFa: String,
    val shortTitleFa: String
) {
    CARRIER(length = 5, titleFa = "ناو هواپیمابر", shortTitleFa = "هواپیمابر"),
    BATTLESHIP(length = 4, titleFa = "نبردناو", shortTitleFa = "نبردناو"),
    CRUISER(length = 3, titleFa = "رزم‌ناو", shortTitleFa = "رزم‌ناو"),
    SUBMARINE(length = 3, titleFa = "زیردریایی", shortTitleFa = "زیردریایی"),
    DESTROYER(length = 2, titleFa = "ناوشکن", shortTitleFa = "ناوشکن")
}

/**
 * مشخصه یک کشتی ثابت در ناوگان گونه انتخاب‌شده.
 */
data class BattleshipShipSpec(
    val id: Int,
    val type: BattleshipShipType
)

fun BattleshipVariant.fleetSpecs(): List<BattleshipShipSpec> =
    fleetTypes.mapIndexed { index, type -> BattleshipShipSpec(id = index, type = type) }

/**
 * جهت قرارگیری کشتی روی صفحه.
 */
enum class ShipOrientation {
    HORIZONTAL,
    VERTICAL;

    fun toggled(): ShipOrientation = if (this == HORIZONTAL) VERTICAL else HORIZONTAL
}

/**
 * مختصات یک خانه روی صفحه دریا.
 */
data class GridCell(
    val row: Int,
    val col: Int
) {
    fun toIndex(gridSize: Int): Int = row * gridSize + col

    fun isInBounds(gridSize: Int): Boolean = row in 0 until gridSize && col in 0 until gridSize

    fun coordLabelFa(gridSize: Int): String {
        val colLabel = BattleshipConstants.COLUMN_LABELS.getOrElse(col) { "?" }
        val rowLabel = PersianDigits.format((row + 1).coerceIn(1, gridSize))
        return "$colLabel$rowLabel"
    }

    companion object {
        fun fromIndex(index: Int, gridSize: Int): GridCell =
            GridCell(row = index / gridSize, col = index % gridSize)
    }
}

/**
 * یک کشتی قرارگرفته روی صفحه.
 */
data class PlacedShip(
    val id: Int,
    val type: BattleshipShipType,
    val row: Int,
    val col: Int,
    val orientation: ShipOrientation
) {
    fun cells(): List<GridCell> = List(type.length) { offset ->
        when (orientation) {
            ShipOrientation.HORIZONTAL -> GridCell(row = row, col = col + offset)
            ShipOrientation.VERTICAL -> GridCell(row = row + offset, col = col)
        }
    }

    fun cellIndices(gridSize: Int): List<Int> = cells().map { it.toIndex(gridSize) }

    fun occupies(cell: GridCell): Boolean = when (orientation) {
        ShipOrientation.HORIZONTAL -> cell.row == row && cell.col in col until (col + type.length)
        ShipOrientation.VERTICAL -> cell.col == col && cell.row in row until (row + type.length)
    }

    fun isInBounds(gridSize: Int): Boolean = cells().all { it.isInBounds(gridSize) }
}

/**
 * وضعیت دیده‌شده برای هر خانه پس از شلیک یا غرق شدن کشتی.
 */
enum class CellShotState {
    UNKNOWN,
    MISS,
    HIT,
    SUNK,
    CLEARED
}

/**
 * نتیجه یک اسکن رادار سونار ۳×۳.
 */
data class SonarPingResult(
    val centerRow: Int,
    val centerCol: Int,
    val detectedShipCells: Int,
    val turnNumber: Int
) {
    fun covers(row: Int, col: Int): Boolean =
        kotlin.math.abs(row - centerRow) <= 1 && kotlin.math.abs(col - centerCol) <= 1
}

/**
 * نتیجه شلیک به یک خانه.
 */
enum class BattleshipShotOutcome {
    MISS,
    HIT,
    SUNK,
    ALREADY_SHOT,
    INVALID
}

/**
 * جزئیات یک شلیک در آخرین رویداد نبرد برای انیمیشن، صدا و بنر.
 */
data class ShotOutcomeEntry(
    val cell: GridCell,
    val outcome: BattleshipShotOutcome,
    val sunkShipType: BattleshipShipType? = null
)

/**
 * آخرین رویداد نبرد برای بازخورد بصری و صوتی.
 */
data class BattleshipEventRecord(
    val sequenceNumber: Long,
    val actorPlayerId: PlayerId,
    val targetPlayerId: PlayerId,
    val shots: List<ShotOutcomeEntry> = emptyList(),
    val sonarPing: SonarPingResult? = null,
    val bonusTurnGranted: Boolean = false,
    val summaryFa: String
)

/**
 * فازهای اصلی مسابقه نبرد دریایی.
 */
enum class BattleshipPhase {
    PLACEMENT,
    BATTLE,
    MATCH_FINISHED
}

/**
 * تنظیمات قابل انتخاب پیش از شروع مسابقه.
 */
data class BattleshipRulesConfig(
    val variant: BattleshipVariant = BattleshipVariant.CLASSIC_10X10,
    val noAdjacentShips: Boolean = true
) {
    fun toRawConfigMap(): Map<String, String> = mapOf(
        BattleshipConstants.KEY_VARIANT to variant.wireCode,
        BattleshipConstants.KEY_NO_ADJACENT to noAdjacentShips.toString()
    )

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in BattleshipConstants.MIN_PLAYERS..BattleshipConstants.MAX_PLAYERS) {
            errors += "بازی «نبرد دریایی» دقیقاً به ۲ بازیکن نیاز دارد."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<BattleshipRulesConfig> = runCatching {
            val variant = BattleshipVariant.fromWireCode(raw[BattleshipConstants.KEY_VARIANT])
            val noAdjRaw = raw[BattleshipConstants.KEY_NO_ADJACENT]
            val noAdjacent = when (noAdjRaw?.trim()?.lowercase()) {
                "false", "0", "no" -> false
                else -> true
            }
            BattleshipRulesConfig(variant = variant, noAdjacentShips = noAdjacent)
        }
    }
}

/**
 * وضعیت صفحه و ناوگان یک بازیکن.
 *
 * هشدار امنیتی: در دید حریف (پیش از پایان مسابقه)، فیلد [ships] باید فقط شامل کشتی‌های
 * کاملاً غرق‌شده باشد تا مکان کشتی‌های سالم به هیچ‌وجه لو نرود.
 */
data class BattleshipBoardState(
    val ships: List<PlacedShip> = emptyList(),
    val sunkShips: List<PlacedShip> = emptyList(),
    val incomingShots: Map<Int, CellShotState> = emptyMap(),
    val sonarPings: List<SonarPingResult> = emptyList(),
    val sonarChargesRemaining: Int = 0,
    val isReady: Boolean = false
) {
    fun sunkShipIds(): Set<Int> = sunkShips.mapTo(HashSet()) { it.id }

    fun shotStateAt(cell: GridCell, gridSize: Int): CellShotState =
        incomingShots[cell.toIndex(gridSize)] ?: CellShotState.UNKNOWN

    /**
     * نسخه سانسورشده این صفحه برای نمایش به حریف یا هوش مصنوعی:
     * تنها کشتی‌های غرق‌شده، شلیک‌های ثبت‌شده و نتایج سونار حفظ می‌شوند.
     */
    fun redactedForOpponent(revealAll: Boolean = false): BattleshipBoardState {
        if (revealAll) return this
        val sunkIds = sunkShipIds()
        return copy(
            ships = ships.filter { it.id in sunkIds }
        )
    }

    fun aliveShipCount(totalShipsInFleet: Int): Int =
        (totalShipsInFleet - sunkShips.size).coerceAtLeast(0)

    fun hitCount(): Int = incomingShots.values.count { it == CellShotState.HIT || it == CellShotState.SUNK }

    fun missCount(): Int = incomingShots.values.count { it == CellShotState.MISS }
}

/**
 * تصویر کامل وضعیت قطعی مسابقه «نبرد دریایی».
 */
data class BattleshipMatchState(
    val participants: List<GameParticipantSnapshot>,
    val config: BattleshipRulesConfig,
    val phase: BattleshipPhase,
    val playerOneId: PlayerId,
    val playerTwoId: PlayerId,
    val activePlayerId: PlayerId,
    val boards: Map<PlayerId, BattleshipBoardState>,
    val sequenceNumber: Long = 0L,
    val turnNumber: Int = 1,
    val winnerPlayerId: PlayerId? = null,
    val finishReasonFa: String? = null,
    val lastEvent: BattleshipEventRecord? = null,
    val lastEventLogicalMs: Long = 0L,
    val standings: List<PlayerMatchStanding> = emptyList()
) {
    val gridSize: Int
        get() = config.variant.gridSize

    fun opponentOf(playerId: PlayerId): PlayerId? = when (playerId) {
        playerOneId -> playerTwoId
        playerTwoId -> playerOneId
        else -> null
    }

    fun isParticipant(playerId: PlayerId): Boolean =
        playerId == playerOneId || playerId == playerTwoId

    fun boardOf(playerId: PlayerId): BattleshipBoardState =
        boards[playerId] ?: BattleshipBoardState()

    fun displayNameOf(playerId: PlayerId): String =
        participants.firstOrNull { it.playerId == playerId }?.displayName ?: playerId.value

    fun remainingAliveShips(playerId: PlayerId): Int =
        boardOf(playerId).aliveShipCount(config.variant.fleetTypes.size)

    fun currentSalvoCount(playerId: PlayerId): Int {
        if (!config.variant.isSalvo) return 1
        val opp = opponentOf(playerId) ?: return 0
        val unshotCount = gridSize * gridSize - boardOf(opp).incomingShots.count {
            it.value != CellShotState.UNKNOWN
        }
        return minOf(remainingAliveShips(playerId), unshotCount).coerceAtLeast(0)
    }

    /**
     * نسخه کاملاً ایمن و محرمانه برای ارسال به UI یا لایه نمایش بازیکن [viewerPlayerId]:
     * کشتی‌های غرق‌نشده حریف (و برای تماشاگر، کشتی‌های غرق‌نشده هر دو طرف) هرگز در خروجی قرار نمی‌گیرند.
     */
    fun redactedForViewer(viewerPlayerId: PlayerId?): BattleshipMatchState {
        if (phase == BattleshipPhase.MATCH_FINISHED) return this
        val sanitizedBoards = boards.mapValues { (ownerId, board) ->
            if (viewerPlayerId != null && ownerId == viewerPlayerId) {
                board
            } else {
                board.redactedForOpponent(revealAll = false)
            }
        }
        return copy(boards = sanitizedBoards)
    }
}
