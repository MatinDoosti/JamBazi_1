package com.example.game.battleship

import com.example.domain.model.BotDifficulty
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/**
 * هوش مصنوعی سه‌سطحی «نبرد دریایی» (Hunt-and-Target & Probability Density Heatmap).
 *
 * قانون امنیتی قطعی: این هوش مصنوعی منحصراً از نمای سانسورشده صفحه حریف
 * (`enemyView = board.redactedForOpponent(false)`) استفاده می‌کند و هیچ‌گاه مکان
 * کشتی‌های غرق‌نشده بازیکن را نمی‌خواند.
 */
object BattleshipBotAi {

    /**
     * چیدمان هوشمند ناوگان با فاصله‌گذاری استراتژیک از یکدیگر (جلوگیری از خوشه‌بندی کشتی‌ها).
     */
    fun placeFleetSmart(
        config: BattleshipRulesConfig,
        rng: Random
    ): List<PlacedShip> {
        val specs = config.variant.fleetSpecs().sortedByDescending { it.type.length }
        val gridSize = config.variant.gridSize

        repeat(160) {
            val placed = mutableListOf<PlacedShip>()
            var failed = false
            for (spec in specs) {
                val scored = mutableListOf<Pair<PlacedShip, Double>>()
                for (orientation in ShipOrientation.entries) {
                    val maxRow = if (orientation == ShipOrientation.VERTICAL) gridSize - spec.type.length else gridSize - 1
                    val maxCol = if (orientation == ShipOrientation.HORIZONTAL) gridSize - spec.type.length else gridSize - 1
                    for (r in 0..maxRow) {
                        for (c in 0..maxCol) {
                            val ship = PlacedShip(spec.id, spec.type, r, c, orientation)
                            if (!BattleshipRulesEngine.canPlaceShip(gridSize, placed, ship, config.noAdjacentShips)) {
                                continue
                            }
                            val score = scorePlacementSpread(gridSize, placed, ship, rng)
                            scored += ship to score
                        }
                    }
                }
                if (scored.isEmpty()) {
                    failed = true
                    break
                }
                scored.sortByDescending { it.second }
                val pickPool = scored.take(min(8, scored.size))
                placed += pickPool[rng.nextInt(pickPool.size)].first
            }
            if (!failed) {
                return placed.sortedBy { it.id }
            }
        }
        return BattleshipRulesEngine.generateRandomFleet(config, rng)
    }

    private fun scorePlacementSpread(
        gridSize: Int,
        placed: List<PlacedShip>,
        candidate: PlacedShip,
        rng: Random
    ): Double {
        val cells = candidate.cells()
        var score = rng.nextDouble(0.0, 1.5)
        if (placed.isNotEmpty()) {
            var minDist = Int.MAX_VALUE
            for (c in cells) {
                for (other in placed) {
                    for (o in other.cells()) {
                        val d = abs(c.row - o.row) + abs(c.col - o.col)
                        if (d < minDist) minDist = d
                    }
                }
            }
            score += minDist * 1.4
        }
        // Slight preference away from predictable top-left corner while keeping edge options alive
        val touchesEdge = cells.any { it.row == 0 || it.col == 0 || it.row == gridSize - 1 || it.col == gridSize - 1 }
        if (touchesEdge && rng.nextBoolean()) score += 0.9
        return score
    }

    /**
     * انتخاب بهترین شلیک بعدی با استفاده انحصاری از اطلاعات عمومی [enemyView].
     */
    fun chooseShot(
        config: BattleshipRulesConfig,
        enemyView: BattleshipBoardState,
        difficulty: BotDifficulty,
        rng: Random
    ): GridCell? {
        val gridSize = config.variant.gridSize
        val safeView = enemyView.redactedForOpponent(revealAll = false)
        val unknownCells = unknownCells(gridSize, safeView)
        if (unknownCells.isEmpty()) return null

        return when (difficulty) {
            BotDifficulty.EASY -> chooseEasyShot(gridSize, safeView, unknownCells, rng)
            BotDifficulty.MEDIUM -> chooseMediumHuntAndTargetShot(config, safeView, unknownCells, rng)
            BotDifficulty.HARD -> chooseHardHeatmapShot(config, safeView, unknownCells, rng)
        }
    }

    /**
     * انتخاب چندین هدف متمایز برای شلیک رگباری در گونه Salvo.
     */
    fun chooseSalvoTargets(
        config: BattleshipRulesConfig,
        enemyView: BattleshipBoardState,
        shotCount: Int,
        difficulty: BotDifficulty,
        rng: Random
    ): List<GridCell> {
        val gridSize = config.variant.gridSize
        var simulatedView = enemyView.redactedForOpponent(revealAll = false)
        val chosen = mutableListOf<GridCell>()
        val targetCount = shotCount.coerceAtLeast(0)

        repeat(targetCount) {
            val pick = chooseShot(config, simulatedView, difficulty, rng) ?: return chosen
            chosen += pick
            val nextShots = simulatedView.incomingShots.toMutableMap()
            // Mark as MISS temporarily inside the simulation so the salvo spreads naturally across cells
            nextShots[pick.toIndex(gridSize)] = CellShotState.MISS
            simulatedView = simulatedView.copy(incomingShots = nextShots)
        }
        return chosen
    }

    /**
     * تصمیم هوشمند برای استفاده از رادار سونار ۳×۳ در گونه `RADAR_SONAR`.
     */
    fun chooseSonarTarget(
        config: BattleshipRulesConfig,
        enemyView: BattleshipBoardState,
        ownSonarCharges: Int,
        difficulty: BotDifficulty,
        rng: Random
    ): GridCell? {
        if (!config.variant.isSonarEnabled || ownSonarCharges <= 0) return null
        if (difficulty == BotDifficulty.EASY) return null
        val safeView = enemyView.redactedForOpponent(revealAll = false)
        val gridSize = config.variant.gridSize
        val activeHits = activeUnsunkHits(gridSize, safeView)
        // Finish known target clusters before spending radar charge
        if (activeHits.isNotEmpty()) return null
        if (difficulty == BotDifficulty.MEDIUM && rng.nextFloat() > 0.35f) return null

        val heatmap = computeProbabilityHeatmap(config, safeView)
        var bestCell: GridCell? = null
        var bestScore = -1.0
        for (r in 1 until gridSize - 1) {
            for (c in 1 until gridSize - 1) {
                if (safeView.sonarPings.any { it.centerRow == r && it.centerCol == c }) continue
                var sum = 0.0
                var unknownInBox = 0
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        val nr = r + dr
                        val nc = c + dc
                        val idx = nr * gridSize + nc
                        if ((safeView.incomingShots[idx] ?: CellShotState.UNKNOWN) == CellShotState.UNKNOWN) {
                            unknownInBox++
                            sum += heatmap[idx]
                        }
                    }
                }
                if (unknownInBox < 5) continue
                val score = sum + rng.nextDouble(0.0, 0.25)
                if (score > bestScore) {
                    bestScore = score
                    bestCell = GridCell(r, c)
                }
            }
        }
        return bestCell
    }

    private fun chooseEasyShot(
        gridSize: Int,
        view: BattleshipBoardState,
        unknowns: List<GridCell>,
        rng: Random
    ): GridCell {
        val activeHits = activeUnsunkHits(gridSize, view)
        if (activeHits.isNotEmpty() && rng.nextFloat() < 0.35f) {
            val neighbors = orthogonalUnknownNeighbors(gridSize, view, activeHits)
            if (neighbors.isNotEmpty()) return neighbors[rng.nextInt(neighbors.size)]
        }
        return unknowns[rng.nextInt(unknowns.size)]
    }

    private fun chooseMediumHuntAndTargetShot(
        config: BattleshipRulesConfig,
        view: BattleshipBoardState,
        unknowns: List<GridCell>,
        rng: Random
    ): GridCell {
        val gridSize = config.variant.gridSize
        val activeHits = activeUnsunkHits(gridSize, view)

        if (activeHits.isNotEmpty()) {
            // Directional axis lock when 2+ adjacent unsunk hits line up horizontally or vertically
            val alignedTargets = findAxisLockedTargets(gridSize, view, activeHits)
            if (alignedTargets.isNotEmpty()) {
                return alignedTargets[rng.nextInt(alignedTargets.size)]
            }
            val neighbors = orthogonalUnknownNeighbors(gridSize, view, activeHits)
            if (neighbors.isNotEmpty()) {
                return neighbors[rng.nextInt(neighbors.size)]
            }
        }

        // Checkerboard parity hunt based on smallest remaining unsunk ship
        val smallestShip = remainingShipLengths(config, view).minOrNull() ?: 2
        val step = smallestShip.coerceAtMost(2)
        val parityCells = unknowns.filter { (it.row + it.col) % step == 0 }
        val pool = if (parityCells.isNotEmpty()) parityCells else unknowns
        return pool[rng.nextInt(pool.size)]
    }

    private fun chooseHardHeatmapShot(
        config: BattleshipRulesConfig,
        view: BattleshipBoardState,
        unknowns: List<GridCell>,
        rng: Random
    ): GridCell {
        val gridSize = config.variant.gridSize
        val heatmap = computeProbabilityHeatmap(config, view)

        var maxScore = -1.0
        val topCells = mutableListOf<GridCell>()
        for (cell in unknowns) {
            val score = heatmap[cell.toIndex(gridSize)]
            when {
                score > maxScore + 1e-6 -> {
                    maxScore = score
                    topCells.clear()
                    topCells += cell
                }
                abs(score - maxScore) <= 1e-6 -> topCells += cell
            }
        }
        return if (topCells.isNotEmpty()) {
            topCells[rng.nextInt(topCells.size)]
        } else {
            unknowns[rng.nextInt(unknowns.size)]
        }
    }

    /**
     * محاسبه ماتریس چگالی احتمال (Probability Density Heatmap) بر اساس طول کشتی‌های باقی‌مانده،
     * شلیک‌های ناموفق، نواحی پاک‌شده و هم‌خطی ضربات غرق‌نشده.
     */
    internal fun computeProbabilityHeatmap(
        config: BattleshipRulesConfig,
        view: BattleshipBoardState
    ): DoubleArray {
        val gridSize = config.variant.gridSize
        val heatmap = DoubleArray(gridSize * gridSize)
        val remainingLengths = remainingShipLengths(config, view)
        val activeHits = activeUnsunkHits(gridSize, view).map { it.toIndex(gridSize) }.toSet()

        // Track sonar boosts for cells inside positive sonar zones
        val sonarBonus = DoubleArray(gridSize * gridSize)
        for (ping in view.sonarPings) {
            if (ping.detectedShipCells > 0) {
                var unknownInZone = 0
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        val nr = ping.centerRow + dr
                        val nc = ping.centerCol + dc
                        if (nr !in 0 until gridSize || nc !in 0 until gridSize) continue
                        val idx = nr * gridSize + nc
                        if ((view.incomingShots[idx] ?: CellShotState.UNKNOWN) == CellShotState.UNKNOWN) {
                            unknownInZone++
                        }
                    }
                }
                if (unknownInZone > 0) {
                    val density = (ping.detectedShipCells.toDouble() / unknownInZone).coerceIn(0.1, 1.0)
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val nr = ping.centerRow + dr
                            val nc = ping.centerCol + dc
                            if (nr !in 0 until gridSize || nc !in 0 until gridSize) continue
                            val idx = nr * gridSize + nc
                            if ((view.incomingShots[idx] ?: CellShotState.UNKNOWN) == CellShotState.UNKNOWN) {
                                sonarBonus[idx] += density * 2.5
                            }
                        }
                    }
                }
            }
        }

        val hasActiveHits = activeHits.isNotEmpty()
        for (length in remainingLengths) {
            for (orientation in ShipOrientation.entries) {
                val maxRow = if (orientation == ShipOrientation.VERTICAL) gridSize - length else gridSize - 1
                val maxCol = if (orientation == ShipOrientation.HORIZONTAL) gridSize - length else gridSize - 1
                for (r in 0..maxRow) {
                    for (c in 0..maxCol) {
                        var blocked = false
                        var hitOverlap = 0
                        for (offset in 0 until length) {
                            val cr = if (orientation == ShipOrientation.VERTICAL) r + offset else r
                            val cc = if (orientation == ShipOrientation.HORIZONTAL) c + offset else c
                            val idx = cr * gridSize + cc
                            val st = view.incomingShots[idx] ?: CellShotState.UNKNOWN
                            if (st == CellShotState.MISS || st == CellShotState.CLEARED || st == CellShotState.SUNK) {
                                blocked = true
                                break
                            }
                            if (st == CellShotState.HIT) hitOverlap++
                        }
                        if (blocked) continue
                        // In target mode, prioritize placements crossing active unsunk hits heavily
                        val weight = when {
                            hitOverlap > 0 -> (25.0 * hitOverlap * hitOverlap)
                            hasActiveHits -> 0.05
                            else -> 1.0
                        }
                        for (offset in 0 until length) {
                            val cr = if (orientation == ShipOrientation.VERTICAL) r + offset else r
                            val cc = if (orientation == ShipOrientation.HORIZONTAL) c + offset else c
                            val idx = cr * gridSize + cc
                            if ((view.incomingShots[idx] ?: CellShotState.UNKNOWN) == CellShotState.UNKNOWN) {
                                heatmap[idx] += weight
                            }
                        }
                    }
                }
            }
        }

        for (i in heatmap.indices) {
            if ((view.incomingShots[i] ?: CellShotState.UNKNOWN) == CellShotState.UNKNOWN && sonarBonus[i] > 0.0) {
                heatmap[i] *= (1.0 + sonarBonus[i])
            }
        }
        return heatmap
    }

    private fun remainingShipLengths(config: BattleshipRulesConfig, view: BattleshipBoardState): List<Int> {
        val remaining = config.variant.fleetTypes.toMutableList()
        for (sunk in view.sunkShips) {
            remaining.remove(sunk.type)
        }
        return remaining.map { it.length }
    }

    private fun unknownCells(gridSize: Int, view: BattleshipBoardState): List<GridCell> {
        val out = mutableListOf<GridCell>()
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val cell = GridCell(r, c)
                if (view.shotStateAt(cell, gridSize) == CellShotState.UNKNOWN) {
                    out += cell
                }
            }
        }
        return out
    }

    private fun activeUnsunkHits(gridSize: Int, view: BattleshipBoardState): List<GridCell> =
        view.incomingShots.entries
            .filter { it.value == CellShotState.HIT }
            .map { GridCell.fromIndex(it.key, gridSize) }

    private fun orthogonalUnknownNeighbors(
        gridSize: Int,
        view: BattleshipBoardState,
        hits: List<GridCell>
    ): List<GridCell> {
        val set = linkedSetOf<GridCell>()
        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for (h in hits) {
            for ((dr, dc) in dirs) {
                val next = GridCell(h.row + dr, h.col + dc)
                if (next.isInBounds(gridSize) && view.shotStateAt(next, gridSize) == CellShotState.UNKNOWN) {
                    set += next
                }
            }
        }
        return set.toList()
    }

    private fun findAxisLockedTargets(
        gridSize: Int,
        view: BattleshipBoardState,
        hits: List<GridCell>
    ): List<GridCell> {
        if (hits.size < 2) return emptyList()
        val targets = linkedSetOf<GridCell>()
        val hitSet = hits.toSet()

        for (h in hits) {
            val hasHorizNeighbor =
                GridCell(h.row, h.col - 1) in hitSet || GridCell(h.row, h.col + 1) in hitSet
            val hasVertNeighbor =
                GridCell(h.row - 1, h.col) in hitSet || GridCell(h.row + 1, h.col) in hitSet

            if (hasHorizNeighbor) {
                listOf(GridCell(h.row, h.col - 1), GridCell(h.row, h.col + 1)).forEach { n ->
                    if (n.isInBounds(gridSize) && view.shotStateAt(n, gridSize) == CellShotState.UNKNOWN) {
                        targets += n
                    }
                }
            }
            if (hasVertNeighbor) {
                listOf(GridCell(h.row - 1, h.col), GridCell(h.row + 1, h.col)).forEach { n ->
                    if (n.isInBounds(gridSize) && view.shotStateAt(n, gridSize) == CellShotState.UNKNOWN) {
                        targets += n
                    }
                }
            }
        }
        return targets.toList()
    }
}

private val BattleshipVariant.isSonarEnabled: Boolean
    get() = sonarCharges > 0
