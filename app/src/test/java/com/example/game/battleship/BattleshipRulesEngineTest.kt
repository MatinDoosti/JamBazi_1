package com.example.game.battleship

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BattleshipRulesEngineTest {

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")

    private fun participants() = listOf(
        GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(p2, "نگار", 2L, ParticipantStatus.ACTIVE)
    )

    private fun packedFleet(variant: BattleshipVariant, rowStep: Int = 2): List<PlacedShip> =
        variant.fleetSpecs().mapIndexed { idx, spec ->
            PlacedShip(spec.id, spec.type, idx * rowStep, 0, ShipOrientation.HORIZONTAL)
        }

    @Test
    fun placementValidation_boundsOverlapAndNoAdjacentRule() {
        val gridSize = 10
        val carrier = PlacedShip(0, BattleshipShipType.CARRIER, row = 2, col = 2, orientation = ShipOrientation.HORIZONTAL)

        // Out of bounds
        val oob = PlacedShip(1, BattleshipShipType.BATTLESHIP, row = 0, col = 8, orientation = ShipOrientation.HORIZONTAL)
        assertFalse(BattleshipRulesEngine.canPlaceShip(gridSize, listOf(carrier), oob, noAdjacentShips = true))

        // Direct overlap
        val overlap = PlacedShip(1, BattleshipShipType.DESTROYER, row = 2, col = 4, orientation = ShipOrientation.VERTICAL)
        assertFalse(BattleshipRulesEngine.canPlaceShip(gridSize, listOf(carrier), overlap, noAdjacentShips = false))

        // Diagonal adjacency rejected when noAdjacentShips=true, allowed when false
        val diagAdjacent = PlacedShip(1, BattleshipShipType.DESTROYER, row = 3, col = 7, orientation = ShipOrientation.HORIZONTAL)
        assertFalse(BattleshipRulesEngine.canPlaceShip(gridSize, listOf(carrier), diagAdjacent, noAdjacentShips = true))
        assertTrue(BattleshipRulesEngine.canPlaceShip(gridSize, listOf(carrier), diagAdjacent, noAdjacentShips = false))

        // Spaced apart allowed in both modes
        val spaced = PlacedShip(1, BattleshipShipType.DESTROYER, row = 4, col = 2, orientation = ShipOrientation.HORIZONTAL)
        assertTrue(BattleshipRulesEngine.canPlaceShip(gridSize, listOf(carrier), spaced, noAdjacentShips = true))

        // Full random fleet validity across all 4 variants
        BattleshipVariant.entries.forEach { variant ->
            val cfg = BattleshipRulesConfig(variant = variant, noAdjacentShips = true)
            val fleet = BattleshipRulesEngine.generateRandomFleet(cfg, Random(42 + variant.ordinal))
            assertNull("Variant $variant should yield valid fleet", BattleshipRulesEngine.validateFleetPlacement(cfg, fleet))
        }
    }

    @Test
    fun battleRules_bonusTurnOnHit_switchOnMiss_sinkingClearsNeighborsAndDetectsWin() {
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.QUICK_8X8, noAdjacentShips = true)
        val sm = BattleshipStateMachine(cfg, participants(), matchSeed = byteArrayOf(1, 2, 3, 4))
        val p1Fleet = packedFleet(BattleshipVariant.QUICK_8X8, rowStep = 2)
        val p2Fleet = packedFleet(BattleshipVariant.QUICK_8X8, rowStep = 2)

        assertTrue(sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(p1Fleet)) is GameTransitionOutcome.Applied)
        assertEquals(BattleshipPhase.PLACEMENT, sm.state.phase)
        assertTrue(sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(p2Fleet)) is GameTransitionOutcome.Applied)
        assertEquals(BattleshipPhase.BATTLE, sm.state.phase)

        val attacker = sm.state.activePlayerId
        val defender = sm.state.opponentOf(attacker)!!

        // Hit destroyer at (row=6, col=0) -> bonus turn keeps attacker active!
        val hitOutcome = sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(6, 0))
        assertTrue(hitOutcome is GameTransitionOutcome.Applied)
        assertEquals(attacker, sm.state.activePlayerId)
        assertEquals(CellShotState.HIT, sm.state.boardOf(defender).shotStateAt(GridCell(6, 0), 8))

        // Second hit at (6, 1) sinks Destroyer and auto-clears adjacent water cell (5, 0) & (7, 1)
        val sinkOutcome = sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(6, 1))
        assertTrue(sinkOutcome is GameTransitionOutcome.Applied)
        assertEquals(1, sm.state.boardOf(defender).sunkShips.size)
        assertEquals(CellShotState.SUNK, sm.state.boardOf(defender).shotStateAt(GridCell(6, 0), 8))
        assertEquals(CellShotState.CLEARED, sm.state.boardOf(defender).shotStateAt(GridCell(5, 0), 8))
        assertEquals(CellShotState.CLEARED, sm.state.boardOf(defender).shotStateAt(GridCell(7, 1), 8))

        // Miss switches turn to defender
        val missOutcome = sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(7, 7))
        assertTrue(missOutcome is GameTransitionOutcome.Applied)
        assertEquals(defender, sm.state.activePlayerId)

        // Switch back by making defender miss, then sink all remaining attacker targets -> win!
        sm.applyCommandForActor(defender, BattleshipCommand.FireShot(7, 7))
        assertEquals(attacker, sm.state.activePlayerId)

        p2Fleet.forEach { ship ->
            if (ship.type == BattleshipShipType.DESTROYER) return@forEach
            ship.cells().forEach { cell ->
                if (sm.state.phase != BattleshipPhase.MATCH_FINISHED) {
                    sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(cell.row, cell.col))
                }
            }
        }
        assertEquals(BattleshipPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(attacker, sm.state.winnerPlayerId)
        assertEquals(1, sm.finalStandings.first { it.playerId == attacker }.rank)
        assertEquals(2, sm.finalStandings.first { it.playerId == defender }.rank)
    }

    @Test
    fun salvoVariant_firesMultipleShotsAndSwitchesTurn() {
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.SALVO_VOLLEY, noAdjacentShips = true)
        val sm = BattleshipStateMachine(cfg, participants(), matchSeed = byteArrayOf(7, 8, 9))
        val fleet = packedFleet(BattleshipVariant.SALVO_VOLLEY, rowStep = 2)
        sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(fleet))
        sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(fleet))

        val attacker = sm.state.activePlayerId
        val defender = sm.state.opponentOf(attacker)!!
        assertEquals(5, sm.state.currentSalvoCount(attacker))

        // Wrong salvo count rejected
        val bad = sm.applyCommandForActor(
            attacker,
            BattleshipCommand.FireSalvo(listOf(GridCell(0, 0), GridCell(0, 1)))
        )
        assertTrue(bad is GameTransitionOutcome.Rejected)

        // Single-shot command rejected in Salvo mode
        assertTrue(sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(0, 0)) is GameTransitionOutcome.Rejected)

        // Valid 5-shot volley resolves all 5 and switches turn even with hits
        val volley = listOf(GridCell(0, 0), GridCell(0, 1), GridCell(9, 9), GridCell(9, 8), GridCell(9, 7))
        val ok = sm.applyCommandForActor(attacker, BattleshipCommand.FireSalvo(volley))
        assertTrue(ok is GameTransitionOutcome.Applied)
        assertEquals(defender, sm.state.activePlayerId)
        assertEquals(2, sm.state.boardOf(defender).hitCount())
        assertEquals(3, sm.state.boardOf(defender).missCount())
    }

    @Test
    fun radarSonarVariant_countsShipCellsIn3x3WithoutRevealingCoordinates() {
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.RADAR_SONAR, noAdjacentShips = true)
        val sm = BattleshipStateMachine(cfg, participants(), matchSeed = byteArrayOf(5, 4, 3, 2))
        val fleet = packedFleet(BattleshipVariant.RADAR_SONAR, rowStep = 2)
        sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(fleet))
        sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(fleet))

        val attacker = sm.state.activePlayerId
        val defender = sm.state.opponentOf(attacker)!!
        assertEquals(2, sm.state.boardOf(attacker).sonarChargesRemaining)

        // Around (1, 1): covers row 0 cols 0..2 (3 cells of carrier) AND row 2 cols 0..2 (3 cells of battleship) = 6 ship cells!
        val res = sm.applyCommandForActor(attacker, BattleshipCommand.UseSonar(centerRow = 1, centerCol = 1))
        assertTrue(res is GameTransitionOutcome.Applied)
        assertEquals(attacker, sm.state.activePlayerId) // sonar does not consume shot turn
        assertEquals(1, sm.state.boardOf(attacker).sonarChargesRemaining)
        val ping = sm.state.boardOf(defender).sonarPings.singleOrNull()
        assertNotNull(ping)
        assertEquals(6, ping!!.detectedShipCells)
    }

    @Test
    fun phase102B_loserScorePrecedence_kickedLeave_hostAuth_andStrictActor() {
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.QUICK_8X8, noAdjacentShips = true)
        val parts = participants()
        val ctx = com.example.game.core.GameSessionContext(
            roomId = com.example.governance.RoomId("r-bs"),
            governanceMode = com.example.governance.RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = p1,
            participants = parts.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )
        val sm = BattleshipStateMachine(cfg, parts, matchSeed = byteArrayOf(3, 2, 1))

        // Missing -actor: rejected
        assertTrue(
            sm.applyCommand(ctx, com.example.raft.model.ActionId("no-actor-1"), BattleshipCommand.SelectVariant(BattleshipVariant.CLASSIC_10X10, true))
                is GameTransitionOutcome.Rejected
        )
        // Non-host SelectVariant rejected; host allowed
        assertTrue(
            sm.applyCommand(ctx, com.example.raft.model.ActionId("bs-actor:p2|1"), BattleshipCommand.SelectVariant(BattleshipVariant.CLASSIC_10X10, true))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, com.example.raft.model.ActionId("bs-actor:p1|1"), BattleshipCommand.SelectVariant(BattleshipVariant.QUICK_8X8, true))
                is GameTransitionOutcome.Applied
        )

        val fleet = packedFleet(BattleshipVariant.QUICK_8X8, rowStep = 2)
        sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(fleet))
        sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(fleet))

        val attacker = sm.state.activePlayerId
        val defender = sm.state.opponentOf(attacker)!!
        // Sink attacker's destroyer via defender's shot after attacker misses -> defender gets +50 enemy ship bonus even when kicked!
        sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(7, 7))
        sm.applyCommandForActor(defender, BattleshipCommand.FireShot(6, 0))
        sm.applyCommandForActor(defender, BattleshipCommand.FireShot(6, 1))
        assertEquals(1, sm.state.boardOf(attacker).sunkShips.size)

        // KICKED finishes match cleanly and loser keeps BOTH remaining-ship points and +50 sunk-ship points
        val kickOut = sm.onParticipantStatusChanged(ctx, defender, ParticipantStatus.KICKED)
        assertTrue(kickOut is GameTransitionOutcome.Applied)
        assertEquals(BattleshipPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(attacker, sm.state.winnerPlayerId)
        val expectedLoserScore = sm.state.remainingAliveShips(defender) * 100 + sm.state.boardOf(attacker).sunkShips.size * 50
        assertEquals(expectedLoserScore, sm.finalStandings.first { it.playerId == defender }.totalScore)
    }
}
