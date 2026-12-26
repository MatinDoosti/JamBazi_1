package com.example.game.battleship

import com.example.domain.model.BotDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class BattleshipBotAiTest {

    @Test
    fun placeFleetSmart_producesValidNonOverlappingFleetsForAllVariants() {
        BattleshipVariant.entries.forEach { variant ->
            val cfg = BattleshipRulesConfig(variant = variant, noAdjacentShips = true)
            val fleet = BattleshipBotAi.placeFleetSmart(cfg, Random(100 + variant.ordinal))
            assertNull("Smart placement must be valid for $variant", BattleshipRulesEngine.validateFleetPlacement(cfg, fleet))
            assertEquals(variant.fleetTypes.size, fleet.size)
        }
    }

    @Test
    fun mediumAndHardAi_lockOntoAdjacentCellAfterAHit() {
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.CLASSIC_10X10, noAdjacentShips = true)
        val hitCell = GridCell(5, 5)
        val boardWithSingleHit = BattleshipBoardState(
            incomingShots = mapOf(hitCell.toIndex(10) to CellShotState.HIT)
        )

        listOf(BotDifficulty.MEDIUM, BotDifficulty.HARD).forEach { difficulty ->
            val shot = BattleshipBotAi.chooseShot(cfg, boardWithSingleHit, difficulty, Random(77))
            assertNotNull(shot)
            val dist = abs(shot!!.row - hitCell.row) + abs(shot.col - hitCell.col)
            assertEquals("$difficulty AI must target orthogonal neighbor of unsunk hit", 1, dist)
        }
    }

    @Test
    fun hardAi_locksAlongAxisWhenTwoAdjacentHitsExist() {
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.CLASSIC_10X10, noAdjacentShips = true)
        val board = BattleshipBoardState(
            incomingShots = mapOf(
                GridCell(4, 3).toIndex(10) to CellShotState.HIT,
                GridCell(4, 4).toIndex(10) to CellShotState.HIT
            )
        )
        val shot = BattleshipBotAi.chooseShot(cfg, board, BotDifficulty.HARD, Random(11))
        assertNotNull(shot)
        assertTrue(
            "HARD AI must extend horizontal hit line (4,2) or (4,5), got $shot",
            shot == GridCell(4, 2) || shot == GridCell(4, 5)
        )
    }

    @Test
    fun hardAi_selectsDistinctSalvoTargetsAndSmartSonarCenter() {
        val salvoCfg = BattleshipRulesConfig(variant = BattleshipVariant.SALVO_VOLLEY, noAdjacentShips = true)
        val targets = BattleshipBotAi.chooseSalvoTargets(
            config = salvoCfg,
            enemyView = BattleshipBoardState(),
            shotCount = 5,
            difficulty = BotDifficulty.HARD,
            rng = Random(9)
        )
        assertEquals(5, targets.size)
        assertEquals(5, targets.distinct().size)

        val sonarCfg = BattleshipRulesConfig(variant = BattleshipVariant.RADAR_SONAR, noAdjacentShips = true)
        val sonarTarget = BattleshipBotAi.chooseSonarTarget(
            config = sonarCfg,
            enemyView = BattleshipBoardState(),
            ownSonarCharges = 2,
            difficulty = BotDifficulty.HARD,
            rng = Random(13)
        )
        assertNotNull("HARD AI should deploy Sonar when no active hit cluster exists", sonarTarget)
    }
}
