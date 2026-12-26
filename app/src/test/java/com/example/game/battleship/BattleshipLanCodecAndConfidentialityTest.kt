package com.example.game.battleship

import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.passandplay.PassAndPlaySessionController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleshipLanCodecAndConfidentialityTest {

    @Test
    fun wireCodec_roundTripsEveryCommandWithJbbsMagic() {
        val sampleFleet = listOf(
            PlacedShip(0, BattleshipShipType.CARRIER, 0, 0, ShipOrientation.HORIZONTAL),
            PlacedShip(1, BattleshipShipType.BATTLESHIP, 2, 1, ShipOrientation.VERTICAL),
            PlacedShip(2, BattleshipShipType.DESTROYER, 8, 5, ShipOrientation.HORIZONTAL)
        )
        val commands = listOf<BattleshipCommand>(
            BattleshipCommand.SubmitPlacement(sampleFleet, nowLogicalMs = 1234L),
            BattleshipCommand.FireShot(row = 4, col = 7, nowLogicalMs = 5678L),
            BattleshipCommand.FireSalvo(listOf(GridCell(0, 0), GridCell(3, 6), GridCell(9, 9)), nowLogicalMs = 9000L),
            BattleshipCommand.UseSonar(centerRow = 5, centerCol = 5, nowLogicalMs = 1111L),
            BattleshipCommand.Resign(nowLogicalMs = 2222L),
            BattleshipCommand.SelectVariant(BattleshipVariant.RADAR_SONAR, noAdjacentShips = false)
        )

        commands.forEach { original ->
            val envelope = BattleshipWireCodec.encodeToEnvelope(original)
            val decoded = BattleshipWireCodec.decodeFromEnvelope(envelope)
            assertEquals("Round-trip mismatch for $original", original, decoded)
        }
    }

    @Test
    fun stateRedaction_neverLeaksUnsunkOpponentShips() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val participants = listOf(
            GameParticipantSnapshot(p1, "سهراب", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "مینا", 2L, ParticipantStatus.ACTIVE)
        )
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.QUICK_8X8, noAdjacentShips = true)
        val sm = BattleshipStateMachine(cfg, participants, matchSeed = byteArrayOf(9, 8, 7, 6))
        val p1Fleet = cfg.variant.fleetSpecs().mapIndexed { i, s -> PlacedShip(s.id, s.type, i * 2, 0, ShipOrientation.HORIZONTAL) }
        val p2Fleet = cfg.variant.fleetSpecs().mapIndexed { i, s -> PlacedShip(s.id, s.type, i * 2, 2, ShipOrientation.HORIZONTAL) }

        sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(p1Fleet))
        sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(p2Fleet))

        val p1View = sm.state.redactedForViewer(p1)
        assertEquals("Player 1 must see all own ships", 4, p1View.boardOf(p1).ships.size)
        assertTrue("Player 1 MUST NOT see opponent's unsunk ships!", p1View.boardOf(p2).ships.isEmpty())

        val spectatorView = sm.state.redactedForViewer(null)
        assertTrue(spectatorView.boardOf(p1).ships.isEmpty())
        assertTrue(spectatorView.boardOf(p2).ships.isEmpty())

        // Once attacker sinks p2's destroyer, ONLY that sunk ship becomes visible in p1View
        val attacker = sm.state.activePlayerId
        val defender = sm.state.opponentOf(attacker)!!
        val defenderDestroyer = sm.state.boardOf(defender).ships.first { it.type == BattleshipShipType.DESTROYER }
        defenderDestroyer.cells().forEach { cell ->
            sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(cell.row, cell.col))
        }
        val afterSinkView = sm.state.redactedForViewer(attacker)
        assertEquals(1, afterSinkView.boardOf(defender).ships.size)
        assertEquals(BattleshipShipType.DESTROYER, afterSinkView.boardOf(defender).ships.single().type)
    }

    @Test
    fun passAndPlayController_enforcesPrivacyCurtainsBetweenPlayers() {
        val controller = PassAndPlaySessionController()
        controller.startBattleshipMatch(
            playerNames = listOf("امیر", "سارا"),
            rulesConfig = BattleshipRulesConfig(variant = BattleshipVariant.QUICK_8X8),
            seed = 12345L
        )
        val initial = controller.uiState.value
        assertNotNull(initial)
        assertNotNull("P1 placement must start behind privacy curtain", initial!!.pendingPrivacyHandoffForPlayerId)
        assertFalse(initial.snapshot.activeBattleshipState == null)
        // Even in initial state, P2's board ships are hidden
        val p2Id = initial.playerIds[1]
        assertTrue(initial.snapshot.activeBattleshipState!!.boardOf(p2Id).ships.isEmpty())

        // Reveal P1, submit fleet -> privacy curtain must reappear for P2!
        controller.confirmPrivacyHandoff()
        val p1Fleet = BattleshipVariant.QUICK_8X8.fleetSpecs()
            .mapIndexed { i, s -> PlacedShip(s.id, s.type, i * 2, 0, ShipOrientation.HORIZONTAL) }
        assertTrue(controller.submitBattleshipPlacement(p1Fleet))
        val afterP1 = controller.uiState.value!!
        assertNotNull("P2 placement must be guarded by privacy curtain", afterP1.pendingPrivacyHandoffForPlayerId)
        assertEquals(p2Id, afterP1.pendingPrivacyHandoffForPlayerId)
        // P2 must NOT see P1's placed fleet
        val p1Id = afterP1.playerIds[0]
        assertTrue(afterP1.snapshot.activeBattleshipState!!.boardOf(p1Id).ships.isEmpty())
    }
}
