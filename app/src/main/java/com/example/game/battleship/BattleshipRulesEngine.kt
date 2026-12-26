package com.example.game.battleship

import kotlin.math.abs
import kotlin.random.Random

/**
 * موتور قطعی قوانین بازی «نبرد دریایی» (Battleship Rules Engine).
 * کاملاً خالص، بدون وابستگی به اندروید یا رشته‌های پس‌زمینه.
 */
object BattleshipRulesEngine {

    /**
     * بررسی می‌کند آیا کشتی [candidate] در صفحه با اندازه [gridSize] با توجه به کشتی‌های
     * موجود و قانون [noAdjacentShips] (فاصله حداقلی یک خانه در ۸ جهت) مجاز است یا خیر.
     */
    fun canPlaceShip(
        gridSize: Int,
        existingShips: List<PlacedShip>,
        candidate: PlacedShip,
        noAdjacentShips: Boolean
    ): Boolean {
        val candidateCells = candidate.cells()
        if (candidateCells.any { !it.isInBounds(gridSize) }) return false

        for (other in existingShips) {
            if (other.id == candidate.id) continue
            val otherCells = other.cells()
            for (c in candidateCells) {
                for (o in otherCells) {
                    if (c.row == o.row && c.col == o.col) return false
                    if (noAdjacentShips && abs(c.row - o.row) <= 1 && abs(c.col - o.col) <= 1) {
                        return false
                    }
                }
            }
        }
        return true
    }

    /**
     * اعتبارسنجی کامل چیدمان یک ناوگان پیش از ثبت نهایی.
     */
    fun validateFleetPlacement(
        config: BattleshipRulesConfig,
        ships: List<PlacedShip>
    ): String? {
        val specs = config.variant.fleetSpecs()
        if (ships.size != specs.size) {
            return "تعداد کشتی‌های ناوگان باید دقیقاً ${specs.size} باشد."
        }
        val byId = ships.associateBy { it.id }
        if (byId.size != specs.size) {
            return "شناسه کشتی‌ها تکراری است."
        }
        for (spec in specs) {
            val ship = byId[spec.id]
                ?: return "کشتی «${spec.type.titleFa}» هنوز در صفحه قرار نگرفته است."
            if (ship.type != spec.type) {
                return "نوع کشتی با مشخصات گونه انتخاب‌شده مطابقت ندارد."
            }
        }
        val accepted = mutableListOf<PlacedShip>()
        for (ship in ships) {
            if (!ship.isInBounds(config.variant.gridSize)) {
                return "کشتی «${ship.type.titleFa}» از محدوده صفحه خارج است."
            }
            if (!canPlaceShip(config.variant.gridSize, accepted, ship, config.noAdjacentShips)) {
                return if (config.noAdjacentShips) {
                    "کشتی «${ship.type.titleFa}» با کشتی دیگر هم‌پوشانی دارد یا چسبیده است."
                } else {
                    "کشتی «${ship.type.titleFa}» با کشتی دیگر هم‌پوشانی دارد."
                }
            }
            accepted += ship
        }
        return null
    }

    /**
     * تولید چیدمان تصادفی قانونی برای ناوگان گونه [config].
     */
    fun generateRandomFleet(
        config: BattleshipRulesConfig,
        rng: Random
    ): List<PlacedShip> {
        val specs = config.variant.fleetSpecs().sortedByDescending { it.type.length }
        val gridSize = config.variant.gridSize

        // Retry with full randomized ordering up to 250 attempts
        repeat(250) {
            val placed = mutableListOf<PlacedShip>()
            var failed = false
            for (spec in specs) {
                val candidates = mutableListOf<PlacedShip>()
                for (orientation in ShipOrientation.entries) {
                    val maxRow = if (orientation == ShipOrientation.VERTICAL) gridSize - spec.type.length else gridSize - 1
                    val maxCol = if (orientation == ShipOrientation.HORIZONTAL) gridSize - spec.type.length else gridSize - 1
                    for (r in 0..maxRow) {
                        for (c in 0..maxCol) {
                            val ship = PlacedShip(spec.id, spec.type, r, c, orientation)
                            if (canPlaceShip(gridSize, placed, ship, config.noAdjacentShips)) {
                                candidates += ship
                            }
                        }
                    }
                }
                if (candidates.isEmpty()) {
                    failed = true
                    break
                }
                placed += candidates[rng.nextInt(candidates.size)]
            }
            if (!failed) {
                return placed.sortedBy { it.id }
            }
        }

        // Deterministic fallback: pack cleanly row-by-row with spacing guaranteed to fit 8x8 and 10x10
        return buildDeterministicFallbackFleet(config)
    }

    private fun buildDeterministicFallbackFleet(config: BattleshipRulesConfig): List<PlacedShip> {
        val specs = config.variant.fleetSpecs()
        val rowStep = if (config.noAdjacentShips) 2 else 1
        return specs.mapIndexed { idx, spec ->
            PlacedShip(
                id = spec.id,
                type = spec.type,
                row = (idx * rowStep).coerceAtMost(config.variant.gridSize - 1),
                col = 0,
                orientation = ShipOrientation.HORIZONTAL
            )
        }
    }

    data class SingleShotResolution(
        val updatedBoard: BattleshipBoardState,
        val outcome: BattleshipShotOutcome,
        val sunkShip: PlacedShip? = null,
        val newlyClearedCells: List<GridCell> = emptyList()
    )

    /**
     * اعمال یک شلیک روی صفحه مدافع و بازگرداندن وضعیت به‌روزشده، نتیجه، و در صورت غرق شدن
     * کشتی، علامت‌گذاری خودکار آب‌های اطراف (در حالت بدون چسبیدن کشتی‌ها).
     */
    fun resolveSingleShot(
        gridSize: Int,
        board: BattleshipBoardState,
        target: GridCell,
        noAdjacentShips: Boolean
    ): SingleShotResolution {
        if (!target.isInBounds(gridSize)) {
            return SingleShotResolution(board, BattleshipShotOutcome.INVALID)
        }
        val idx = target.toIndex(gridSize)
        val existing = board.incomingShots[idx] ?: CellShotState.UNKNOWN
        if (existing != CellShotState.UNKNOWN) {
            return SingleShotResolution(board, BattleshipShotOutcome.ALREADY_SHOT)
        }

        val hitShip = board.ships.firstOrNull { it.occupies(target) }
        val newShots = board.incomingShots.toMutableMap()

        if (hitShip == null) {
            newShots[idx] = CellShotState.MISS
            return SingleShotResolution(
                updatedBoard = board.copy(incomingShots = newShots),
                outcome = BattleshipShotOutcome.MISS
            )
        }

        newShots[idx] = CellShotState.HIT
        val shipIndices = hitShip.cellIndices(gridSize)
        val allHit = shipIndices.all { sIdx ->
            val st = newShots[sIdx] ?: CellShotState.UNKNOWN
            st == CellShotState.HIT || st == CellShotState.SUNK
        }

        if (!allHit) {
            return SingleShotResolution(
                updatedBoard = board.copy(incomingShots = newShots),
                outcome = BattleshipShotOutcome.HIT
            )
        }

        // Ship sunk! Reveal full silhouette and clear surrounding ocean if noAdjacentShips is active.
        for (sIdx in shipIndices) {
            newShots[sIdx] = CellShotState.SUNK
        }
        val newlyCleared = mutableListOf<GridCell>()
        if (noAdjacentShips) {
            for (cell in hitShip.cells()) {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        val nr = cell.row + dr
                        val nc = cell.col + dc
                        val neighbor = GridCell(nr, nc)
                        if (neighbor.isInBounds(gridSize)) {
                            val nIdx = neighbor.toIndex(gridSize)
                            if ((newShots[nIdx] ?: CellShotState.UNKNOWN) == CellShotState.UNKNOWN) {
                                newShots[nIdx] = CellShotState.CLEARED
                                newlyCleared += neighbor
                            }
                        }
                    }
                }
            }
        }
        val updatedSunk = if (board.sunkShips.any { it.id == hitShip.id }) {
            board.sunkShips
        } else {
            board.sunkShips + hitShip
        }
        return SingleShotResolution(
            updatedBoard = board.copy(
                incomingShots = newShots,
                sunkShips = updatedSunk
            ),
            outcome = BattleshipShotOutcome.SUNK,
            sunkShip = hitShip,
            newlyClearedCells = newlyCleared
        )
    }

    data class SalvoResolution(
        val updatedBoard: BattleshipBoardState,
        val outcomes: List<ShotOutcomeEntry>
    )

    /**
     * اعمال هم‌زمان یک رگبار از شلیک‌ها در گونه Salvo.
     */
    fun resolveSalvo(
        gridSize: Int,
        board: BattleshipBoardState,
        targets: List<GridCell>,
        noAdjacentShips: Boolean
    ): SalvoResolution {
        var currentBoard = board
        val entries = mutableListOf<ShotOutcomeEntry>()
        for (target in targets) {
            val res = resolveSingleShot(gridSize, currentBoard, target, noAdjacentShips)
            currentBoard = res.updatedBoard
            entries += ShotOutcomeEntry(
                cell = target,
                outcome = res.outcome,
                sunkShipType = res.sunkShip?.type
            )
        }
        return SalvoResolution(updatedBoard = currentBoard, outcomes = entries)
    }

    /**
     * شمارش تعداد خانه‌های دارای کشتی در محدوده ۳×۳ اطراف [centerRow], [centerCol]
     * برای قابلیت رادار سونار (بدون افشای موقعیت دقیق هر کشتی).
     */
    fun computeSonarPing(
        gridSize: Int,
        defenderBoard: BattleshipBoardState,
        centerRow: Int,
        centerCol: Int,
        turnNumber: Int
    ): SonarPingResult {
        var shipCellCount = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                val cell = GridCell(centerRow + dr, centerCol + dc)
                if (!cell.isInBounds(gridSize)) continue
                if (defenderBoard.ships.any { it.occupies(cell) }) {
                    shipCellCount++
                }
            }
        }
        return SonarPingResult(
            centerRow = centerRow,
            centerCol = centerCol,
            detectedShipCells = shipCellCount,
            turnNumber = turnNumber
        )
    }

    /**
     * بررسی پایان نبرد (آیا تمام کشتی‌های این صفحه غرق شده‌اند یا خیر).
     */
    fun isFleetDestroyed(config: BattleshipRulesConfig, board: BattleshipBoardState): Boolean =
        board.sunkShips.size >= config.variant.fleetTypes.size
}
