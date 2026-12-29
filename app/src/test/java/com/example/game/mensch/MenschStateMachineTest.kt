package com.example.game.mensch

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.gameapi.PluginVerificationResult
import com.example.core.gameapi.PluginVerifier
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MenschStateMachineTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun ctx(mode: RoomGovernanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK): GameSessionContext =
        GameSessionContext(
            roomId = RoomId("room-test-mensch"),
            governanceMode = mode,
            humanHostPlayerId = if (mode == RoomGovernanceMode.PLAYER_HOST) PlayerId("p1") else null,
            participants = emptyMap(),
            logIndex = 1L,
            logTerm = 1L
        )

    private fun seed(tag: Int = 7): ByteArray = ByteArray(32) { ((it * 37 + tag) and 0xFF).toByte() }

    private fun findSeedForRollSequence(
        expectedRolls: List<Int>,
        startRollCounter: Long = 0L
    ): ByteArray {
        for (candidate in 0..200_000) {
            val s = ByteArray(32)
            s[0] = (candidate and 0xFF).toByte()
            s[1] = ((candidate ushr 8) and 0xFF).toByte()
            s[2] = ((candidate ushr 16) and 0xFF).toByte()
            var matches = true
            for (i in expectedRolls.indices) {
                if (MenschStateMachine.deterministicDiceRoll(s, startRollCounter + i) != expectedRolls[i]) {
                    matches = false
                    break
                }
            }
            if (matches) return s
        }
        error("Could not find seed for $expectedRolls")
    }

    private fun findSeedWhere(
        startRollCounter: Long = 0L,
        predicate: (Int) -> Boolean
    ): ByteArray {
        for (candidate in 0..10_000) {
            val s = ByteArray(32)
            s[0] = (candidate and 0xFF).toByte()
            s[1] = ((candidate ushr 8) and 0xFF).toByte()
            if (predicate(MenschStateMachine.deterministicDiceRoll(s, startRollCounter))) {
                return s
            }
        }
        error("Could not find matching seed")
    }

    @Test
    fun pluginVerification_andConfigValidation_enforces2To4PlayersAndValidTimers() {
        val plugin = MenschGamePlugin()
        assertEquals(PluginVerificationResult.Valid, PluginVerifier().verify(plugin))

        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 2) is ConfigValidationResult.Valid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 3) is ConfigValidationResult.Valid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 4) is ConfigValidationResult.Valid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 1) is ConfigValidationResult.Invalid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 5) is ConfigValidationResult.Invalid)

        val invalidTimer = mapOf(MenschConstants.KEY_TURN_TIME_LIMIT_SEC to "99")
        assertTrue(plugin.validateConfig(invalidTimer, 4) is ConfigValidationResult.Invalid)
    }

    @Test
    fun boardTopology_2POppositeCorners_and3P4PClockwiseMapping() {
        val sm2 = MenschStateMachine(MenschConfig(), participants(2), seed(1))
        val colors2 = sm2.state.turnOrder.map { sm2.state.colorByPlayer.getValue(it) }
        assertEquals(listOf(MenschColor.RED, MenschColor.GREEN), colors2)
        assertEquals(0, colors2[0].entryTrackIndex)
        assertEquals(20, colors2[1].entryTrackIndex)
        assertEquals(20, (colors2[1].entryTrackIndex - colors2[0].entryTrackIndex))

        val sm3 = MenschStateMachine(MenschConfig(), participants(3), seed(2))
        assertEquals(
            listOf(MenschColor.RED, MenschColor.BLUE, MenschColor.GREEN),
            sm3.state.turnOrder.map { sm3.state.colorByPlayer.getValue(it) }
        )

        val sm4 = MenschStateMachine(MenschConfig(), participants(4), seed(3))
        assertEquals(
            listOf(MenschColor.RED, MenschColor.BLUE, MenschColor.GREEN, MenschColor.YELLOW),
            sm4.state.turnOrder.map { sm4.state.colorByPlayer.getValue(it) }
        )

        // Check global track wrapping 0..39
        assertEquals(39, MenschRules.globalTrackIndex(0, 39))
        assertEquals(9, MenschRules.globalTrackIndex(10, 39))
        assertEquals(19, MenschRules.globalTrackIndex(20, 39))
        assertEquals(29, MenschRules.globalTrackIndex(30, 39))
    }

    @Test
    fun threeRollsWhenEmpty_allowsThreeAttemptsThenPassesTurn() {
        // Need 3 consecutive non-6 rolls from rollCounter=0
        val noSixSeed = findSeedForRollSequence(listOf(2, 4, 5))
        val sm = MenschStateMachine(
            MenschConfig(threeRollsWhenEmpty = true),
            participants(2),
            noSixSeed
        )
        val c = ctx()
        val firstPlayer = sm.state.currentTurnPlayerId!!
        val secondPlayer = sm.state.turnOrder.first { it != firstPlayer }

        // Roll 1 -> non-6, stays on firstPlayer with emptyRollAttemptsUsed = 1
        assertTrue(
            sm.applyCommand(c, ActionId("r1"), MenschCommand.RollDice(firstPlayer, 100L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MenschPhase.AWAITING_ROLL, sm.state.phase)
        assertEquals(firstPlayer, sm.state.currentTurnPlayerId)
        assertEquals(1, sm.state.emptyRollAttemptsUsed)

        // Roll 2 -> non-6, stays on firstPlayer with emptyRollAttemptsUsed = 2
        assertTrue(
            sm.applyCommand(c, ActionId("r2"), MenschCommand.RollDice(firstPlayer, 200L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MenschPhase.AWAITING_ROLL, sm.state.phase)
        assertEquals(firstPlayer, sm.state.currentTurnPlayerId)
        assertEquals(2, sm.state.emptyRollAttemptsUsed)

        // Roll 3 -> non-6, 3rd attempt failed -> passes to secondPlayer!
        assertTrue(
            sm.applyCommand(c, ActionId("r3"), MenschCommand.RollDice(firstPlayer, 300L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(MenschPhase.AWAITING_ROLL, sm.state.phase)
        assertEquals(secondPlayer, sm.state.currentTurnPlayerId)
        assertEquals(0, sm.state.emptyRollAttemptsUsed)

        // With threeRollsWhenEmpty = false, passes immediately after 1st non-6 roll
        val smSingle = MenschStateMachine(
            MenschConfig(threeRollsWhenEmpty = false),
            participants(2),
            noSixSeed
        )
        val firstSingle = smSingle.state.currentTurnPlayerId!!
        val secondSingle = smSingle.state.turnOrder.first { it != firstSingle }
        smSingle.applyCommand(c, ActionId("sr1"), MenschCommand.RollDice(firstSingle, 100L))
        assertEquals(secondSingle, smSingle.state.currentTurnPlayerId)
    }

    @Test
    fun rollingSix_deploysPawnAndGrantsBonusRoll_andTripleSixForfeitsOnThirdSix() {
        // Sequence: 6 (deploy pawn 0), 6 (move pawn 0 -> 6, or deploy pawn 1 -> Wait: pawn 0 on Track(0) blocks deploy, so move pawn 0 to Track(6)!), 6 (deploy pawn 1), then 3rd 6 forfeits!
        val tripleSixSeed = findSeedForRollSequence(listOf(6, 6, 6, 3))
        val sm = MenschStateMachine(
            MenschConfig(tripleSixForfeitsTurn = true),
            participants(2),
            tripleSixSeed
        )
        val c = ctx()
        val p1 = sm.state.currentTurnPlayerId!!
        val p2 = sm.state.turnOrder.first { it != p1 }

        // 1st 6
        assertTrue(sm.applyCommand(c, ActionId("r1"), MenschCommand.RollDice(p1, 100L)) is GameTransitionOutcome.Applied)
        assertEquals(MenschPhase.AWAITING_MOVE, sm.state.phase)
        assertEquals(6, sm.state.currentRoll)
        assertEquals(listOf(0, 1, 2, 3), sm.state.legalPawnIndices)
        assertTrue(sm.applyCommand(c, ActionId("m1"), MenschCommand.MovePawn(p1, 0, 150L)) is GameTransitionOutcome.Applied)
        assertEquals(PawnPosition.Track(0), sm.state.pawnsByPlayer.getValue(p1)[0])
        assertEquals(p1, sm.state.currentTurnPlayerId) // bonus roll!
        assertTrue(sm.state.lastMoveEvent!!.bonusRollGranted)

        // 2nd 6: own pawn 0 is on Track(0), so pawns 1..3 CANNOT deploy onto Track(0); only pawn 0 is legal!
        assertTrue(sm.applyCommand(c, ActionId("r2"), MenschCommand.RollDice(p1, 200L)) is GameTransitionOutcome.Applied)
        assertEquals(listOf(0), sm.state.legalPawnIndices)
        assertTrue(sm.applyCommand(c, ActionId("m2"), MenschCommand.MovePawn(p1, 0, 250L)) is GameTransitionOutcome.Applied)
        assertEquals(PawnPosition.Track(6), sm.state.pawnsByPlayer.getValue(p1)[0])
        assertEquals(p1, sm.state.currentTurnPlayerId)

        // 3rd 6: Track(0) is now free, so pawns 0..3 are legal; moving forfeits bonus streak!
        assertTrue(sm.applyCommand(c, ActionId("r3"), MenschCommand.RollDice(p1, 300L)) is GameTransitionOutcome.Applied)
        assertEquals(3, sm.state.consecutiveSixes)
        assertTrue(sm.applyCommand(c, ActionId("m3"), MenschCommand.MovePawn(p1, 1, 350L)) is GameTransitionOutcome.Applied)
        assertEquals(p2, sm.state.currentTurnPlayerId)
        assertEquals(0, sm.state.consecutiveSixes)
        assertTrue(sm.state.lastMoveEvent!!.forfeitedTripleSix)
        assertFalse(sm.state.lastMoveEvent!!.bonusRollGranted)

        // Verify tripleSixForfeitsTurn = false allows keeping turn after 3rd 6
        val smNoCap = MenschStateMachine(
            MenschConfig(tripleSixForfeitsTurn = false),
            participants(2),
            tripleSixSeed
        )
        val q1 = smNoCap.state.currentTurnPlayerId!!
        smNoCap.applyCommand(c, ActionId("nr1"), MenschCommand.RollDice(q1, 100L))
        smNoCap.applyCommand(c, ActionId("nm1"), MenschCommand.MovePawn(q1, 0, 150L))
        smNoCap.applyCommand(c, ActionId("nr2"), MenschCommand.RollDice(q1, 200L))
        smNoCap.applyCommand(c, ActionId("nm2"), MenschCommand.MovePawn(q1, 0, 250L))
        smNoCap.applyCommand(c, ActionId("nr3"), MenschCommand.RollDice(q1, 300L))
        smNoCap.applyCommand(c, ActionId("nm3"), MenschCommand.MovePawn(q1, 1, 350L))
        assertEquals(q1, smNoCap.state.currentTurnPlayerId)
        assertTrue(smNoCap.state.lastMoveEvent!!.bonusRollGranted)
    }

    @Test
    fun captureAndSafeStartSquares_behavesCorrectly() {
        // Test rules directly + state machine capture simulation:
        // 2P: RED (entry 0) vs GREEN (entry 20).
        // Let's find a seed starting with 6, 4, 6, 4 -> RED deploys (0), moves 4 -> Track(4); GREEN deploys (0) -> global 20.
        // Better yet: test capture when landing on opponent entry square (global 20):
        // If RED is at Track(17) and rolls 3 -> global 20 where GREEN has a pawn at GREEN.Track(0)!
        // Let's verify via MenschRules + a real simulated match until a capture occurs, AND direct state-level check via seeded sequence:
        // Seed: [6 (P1 out->0), 6 (P1 0->6), 6 (P1 6->12), 5 (P1 12->17), 6 (P2 out->global20), 2 (P2 -> global22), ...]
        // Wait: if P1 is at 17 and P2 is at 20, P1 rolls 3 -> 20 captures P2!
        val captureSeed = findSeedForRollSequence(listOf(6, 6, 6, 3))
        // Even simpler: in 2P, P1 rolls 6 (deploy to 0), 6 (0->6), 6 (6->12) -> triple-6 passes to P2!
        // Then P2 rolls 6 (deploy to global 20), 1 (Wait: if P2 rolls 1 -> moves to 21, or if P2 rolls 2 -> 22).
        // Instead let's test safeStartSquares=false vs true with a seed [6, 6, 6, 6, 2, 3]? Let's just find [6, 6, 6, 2, 6, 2]:
        // No: roll 4 on P1's 1st turn? With tripleSixForfeitsTurn=false: [6, 6, 6, 2, 6, 3]? Wait: 0->6->12->14!
        // Let's find [6, 6, 6, 5, 6, 2, 3]: P1 rolls 6(out 0), 6(0->6), 6(6->12), 5(12->17, turn->P2).
        // P2 rolls 6(out at global 20), wait P2 gets bonus roll! If P2 rolls 1..5 -> moves off 20!
        // What if P2 rolls 6 (deploy? No, blocked -> moves 20->26), still leaves 20 empty.
        // Wait: how can P2 STAY on global 20 (entry)?
        // P2 rolls 6 -> deploys pawn 0 onto global 20; then P2's bonus roll is a 5, AND P2 has pawn 1? No, P2 only has pawn 0 out.
        // What if P2 had 3rd consecutive 6? No, 1st roll of P2 is consecutiveSixes=1.
        // How does an opponent get captured ON global 20? When P2 enters with 6, and then P2 has pawn 0 on global 25 and pawn 1 on global 20 (after rolling 6, moving pawn 0 to 5, rolling 6 deploying pawn 1 to 0, then rolling 1 and moving pawn 0 from 5->6)!
        // Let's test regular main-track capture (e.g. P2 on global 22, P1 lands on global 22) AND safe-start capture via a 5-roll sequence:
        // Wait: [6, 6, 5] -> P1 at Track(11) = global 11 (Wait: P1 rolls 6 -> out 0, 6 -> 6, 5 -> 11, turn->P2).
        // P2 rolls [6, 4] -> P2 out 0 (global 20), moves 4 -> global 24, turn->P1.
        // Actually P1 from 11 needs 13 steps.
        // Even easier: use a 3P/2P deterministic loop or find a seed for a quick capture in <10 moves!
        // Let's check: in 2P, P1=RED(0), P2=GREEN(20).
        // Wait: in 2P, P1 at Track(17), P2 deploys pawn 0 (0), rolls 5 (0->5), rolls 6 (pawn 1 -> 0), rolls 1 (pawn 0 -> 6). Now P2 pawn 1 is on entry (global 20)!
        // Or let's test `isTrackCellSafeForDefender` and full capture in a real 2P/4P match!
        assertFalse(MenschRules.isTrackCellSafeForDefender(PawnPosition.Track(0), MenschConfig(safeStartSquares = false)))
        assertTrue(MenschRules.isTrackCellSafeForDefender(PawnPosition.Track(0), MenschConfig(safeStartSquares = true)))
        assertFalse(MenschRules.isTrackCellSafeForDefender(PawnPosition.Track(1), MenschConfig(safeStartSquares = true)))

        // Let's also execute a deterministic capture in MenschStateMachine:
        // Roll sequence from rollCounter=0:
        // P1: 6 (out 0), 6 (0->6), 6 (6->12) [triple 6 -> turn P2!]
        // P2: 6 (out 0 -> global 20), 2 (0->2 -> global 22) [turn P1!]
        // P1: 6 (12->18), 4 (18->22 = CAPTURE P2!)
        // Length = 7 rolls! Wait: 6^7 = 279,936, let's do 6 moves with tripleSixForfeitsTurn=false or search 300k? Wait: 6 moves:
        // P1: 6(out 0), 6(0->6), 6(6->12) [triple-6 -> P2]
        // P2: 6(out global 20), 1(global 21) [turn P1]
        // P1: 6(12->18), 3(18->21) -> CAPTURE!
        // Wait: let's just run a 4P match with MenschBotAi where captures happen naturally (usually 5+ captures per game) AND verify the captured pawn returns to HomeBase and capturesByPlayer increments!
        val sm = MenschStateMachine(MenschConfig(safeStartSquares = false), participants(4), seed(99))
        val c = ctx()
        var captureObserved = false
        var steps = 0
        while (!sm.isMatchFinished && steps < 2500) {
            val actor = sm.state.currentTurnPlayerId!!
            if (sm.state.phase == MenschPhase.AWAITING_ROLL) {
                sm.applyCommand(c, ActionId("cr-$steps"), MenschCommand.RollDice(actor, 100L + steps))
            } else {
                val chosen = MenschBotAi.chooseBestMove(sm.state)!!
                val evtBeforeCaptures = sm.state.capturesByPlayer[actor] ?: 0
                sm.applyCommand(c, ActionId("cm-$steps"), MenschCommand.MovePawn(actor, chosen, 100L + steps))
                val evt = sm.state.lastMoveEvent!!
                if (evt.capturedPlayerId != null) {
                    captureObserved = true
                    val victimId = evt.capturedPlayerId
                    val victimIdx = evt.capturedPawnIndex!!
                    assertEquals(PawnPosition.HomeBase, sm.state.pawnsByPlayer.getValue(victimId)[victimIdx])
                    assertEquals(evtBeforeCaptures + 1, sm.state.capturesByPlayer[actor])
                }
            }
            steps++
        }
        assertTrue("Expected at least one opponent capture in 4P match", captureObserved)
    }

    @Test
    fun finishLaneRules_exactEntry_noSelfCollision_andOvershootRejected() {
        // Test MenschRules directly for all finish-lane boundary conditions
        val pawns = listOf(
            PawnPosition.Track(38),
            PawnPosition.FinishLane(1),
            PawnPosition.HomeBase,
            PawnPosition.HomeBase
        )
        // Roll 2 from Track(38) -> 40 -> FinishLane(0) -> LEGAL
        assertTrue(MenschRules.isLegalMove(pawns, 0, 2))
        assertEquals(PawnPosition.FinishLane(0), MenschRules.targetPositionForMove(PawnPosition.Track(38), 2))

        // Roll 3 from Track(38) -> 41 -> FinishLane(1) -> OCCUPIED by own pawn 1 -> ILLEGAL
        assertFalse(MenschRules.isLegalMove(pawns, 0, 3))

        // Roll 4 from Track(38) -> 42 -> FinishLane(2) -> LEGAL
        assertTrue(MenschRules.isLegalMove(pawns, 0, 4))
        assertEquals(PawnPosition.FinishLane(2), MenschRules.targetPositionForMove(PawnPosition.Track(38), 4))

        // Roll 6 from Track(38) -> 44 -> OVERSHOOT -> ILLEGAL
        assertFalse(MenschRules.isLegalMove(pawns, 0, 6))
        assertNull(MenschRules.targetPositionForMove(PawnPosition.Track(38), 6))

        // Advancing inside FinishLane: FinishLane(1) + 2 -> FinishLane(3) -> LEGAL; + 3 -> OVERSHOOT
        assertTrue(MenschRules.isLegalMove(pawns, 1, 2))
        assertFalse(MenschRules.isLegalMove(pawns, 1, 3))
    }

    @Test
    fun binaryCodec_roundTripsAllCommands_andRejectsCorruptPayloads() {
        val p1 = PlayerId("player-1")
        val commands = listOf(
            MenschCommand.StartTurnClock(nowLogicalMs = 1_234L),
            MenschCommand.RollDice(playerId = p1, nowLogicalMs = 5_678L),
            MenschCommand.MovePawn(playerId = p1, pawnIndex = 2, nowLogicalMs = 9_101L),
            MenschCommand.ExpireTurnTimer(expectedTurnSeq = 42L, nowLogicalMs = 60_000L)
        )
        for (cmd in commands) {
            val env = MenschBinaryCodec.encodeToEnvelope(cmd)
            val decoded = MenschBinaryCodec.decodeFromEnvelope(env)
            assertEquals(cmd, decoded)
        }

        // Corrupt / out-of-bounds payloads
        val validMove = MenschBinaryCodec.encodePayload(MenschCommand.MovePawn(p1, 1, 100L))
        val truncated = validMove.copyOf(validMove.size - 1)
        assertTrue(runCatching { MenschBinaryCodec.decodePayload(truncated) }.isFailure)
        val wrongMagic = validMove.copyOf().apply { this[0] = 0x00 }
        assertTrue(runCatching { MenschBinaryCodec.decodePayload(wrongMagic) }.isFailure)
    }

    @Test
    fun deterministicReplay_twoMachinesWithSameSeedConvergeIdentically() {
        val s = seed(2026)
        val p = participants(3)
        val cfg = MenschConfig(threeRollsWhenEmpty = true, tripleSixForfeitsTurn = true, safeStartSquares = true)
        val smA = MenschStateMachine(cfg, p, s)
        val smB = MenschStateMachine(cfg, p, s)
        val c = ctx()

        repeat(40) { step ->
            val actor = smA.state.currentTurnPlayerId ?: return@repeat
            val cmd = if (smA.state.phase == MenschPhase.AWAITING_ROLL) {
                MenschCommand.RollDice(actor, 1_000L + step * 50L)
            } else {
                val pawnIdx = smA.state.legalPawnIndices.first()
                MenschCommand.MovePawn(actor, pawnIdx, 1_000L + step * 50L)
            }
            val aid = ActionId("rep-$step")
            val outA = smA.applyCommand(c, aid, cmd)
            val outB = smB.applyCommand(c, aid, cmd)
            assertEquals(outA, outB)
            assertEquals(smA.state, smB.state)
        }
    }

    @Test
    fun turnTimerExpiry_andParticipantLeave_transitionCleanly() {
        val s = findSeedWhere { it == 6 }
        val sm = MenschStateMachine(
            MenschConfig(turnTimerSeconds = 15),
            participants(3),
            s
        )
        val c = ctx()
        val p1 = sm.state.currentTurnPlayerId!!
        val p2 = sm.state.turnOrder[1]

        assertTrue(sm.applyCommand(c, ActionId("clk"), MenschCommand.StartTurnClock(1_000L)) is GameTransitionOutcome.Applied)
        assertTrue(
            sm.applyCommand(c, ActionId("early"), MenschCommand.ExpireTurnTimer(0L, 10_000L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(c, ActionId("exp"), MenschCommand.ExpireTurnTimer(0L, 16_000L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(p2, sm.state.currentTurnPlayerId)
        assertTrue(sm.state.lastMoveEvent!!.timedOutAutoPass)

        // When p2 leaves, turn passes to p3
        val p3 = sm.state.turnOrder[2]
        assertNotEquals(p2, p3)
        sm.onParticipantStatusChanged(c, p2, ParticipantStatus.LEFT)
        assertEquals(p3, sm.state.currentTurnPlayerId)

        // When p3 also leaves (< 2 active), match ends
        sm.onParticipantStatusChanged(c, p3, ParticipantStatus.LEFT)
        assertEquals(MenschPhase.MATCH_OVER, sm.state.phase)
        assertEquals(MenschFinishReason.INSUFFICIENT_ACTIVE_PLAYERS, sm.state.finishReason)
        assertEquals(p1, sm.state.winnerPlayerId)
    }

    @Test
    fun transientDisconnectDoesNotEndMatch_actionIdDedup_andCapturesTieBreak() {
        val s = findSeedForRollSequence(listOf(6, 3, 2))
        val players = participants(2)
        val sm = MenschStateMachine(MenschConfig(), players, s)
        val c = ctx()
        val p1 = sm.state.currentTurnPlayerId!!
        val p2 = sm.state.turnOrder.first { it != p1 }

        // Transient DISCONNECTED must NOT end 2-player match or forfeit turn
        val dcOutcome = sm.onParticipantStatusChanged(c, p2, ParticipantStatus.DISCONNECTED)
        assertTrue(dcOutcome is GameTransitionOutcome.Applied)
        assertEquals("MENSCH_PARTICIPANT_UPDATED", (dcOutcome as GameTransitionOutcome.Applied).summary)
        assertEquals(MenschPhase.AWAITING_ROLL, sm.state.phase)
        assertEquals(p1, sm.state.currentTurnPlayerId)
        val backOutcome = sm.onParticipantStatusChanged(c, p2, ParticipantStatus.ACTIVE)
        assertTrue(backOutcome is GameTransitionOutcome.Applied)
        assertEquals("MENSCH_PARTICIPANT_UPDATED", (backOutcome as GameTransitionOutcome.Applied).summary)

        // Rejected command must NOT poison actionId -> retry with same actionId succeeds
        val retryId = ActionId("retry-after-reject")
        assertTrue(sm.applyCommand(c, retryId, MenschCommand.MovePawn(p1, 0, 100L)) is GameTransitionOutcome.Rejected)
        val appliedRetry = sm.applyCommand(c, retryId, MenschCommand.RollDice(p1, 200L))
        assertTrue(appliedRetry is GameTransitionOutcome.Applied)
        assertEquals(1L, sm.state.rollCounter)

        // Replaying an already-applied actionId is idempotent and does NOT re-execute
        val dupOutcome = sm.applyCommand(c, retryId, MenschCommand.RollDice(p1, 300L))
        assertTrue(dupOutcome is GameTransitionOutcome.Applied)
        assertEquals("DUPLICATE_ACTION_IDEMPOTENT", (dupOutcome as GameTransitionOutcome.Applied).summary)
        assertEquals(1L, sm.state.rollCounter)

        // Verify captures tie-break via computeStandings: when finished and totalProgress are equal,
        // higher captures earns strictly better rank (1 vs 2)
        val base = sm.state
        val sameProgress = mapOf(
            p1 to listOf(PawnPosition.Track(5), PawnPosition.HomeBase, PawnPosition.HomeBase, PawnPosition.HomeBase),
            p2 to listOf(PawnPosition.Track(5), PawnPosition.HomeBase, PawnPosition.HomeBase, PawnPosition.HomeBase)
        )
        val standings = MenschStateMachine.computeStandings(
            pawnsByPlayer = sameProgress,
            capturesByPlayer = mapOf(p1 to 1, p2 to 0),
            participants = base.participants
        )
        assertEquals(p1, standings[0].playerId)
        assertEquals(1, standings[0].rank)
        assertEquals(p2, standings[1].playerId)
        assertEquals(2, standings[1].rank)
    }

    @Test
    fun fastStartOnePawnOut_placesFirstPawnOnEntryAndOthersInHomeBase() {
        val players = participants(4)
        val sm = MenschStateMachine(
            MenschConfig(fastStartOnePawnOut = true),
            players,
            seed(11)
        )
        players.forEach { p ->
            assertEquals(
                listOf(
                    PawnPosition.Track(0),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                ),
                sm.state.pawnsByPlayer.getValue(p.playerId)
            )
        }
    }

    @Test
    fun bonusRollOnCapture_grantsBonusWithoutCountingTowardTripleSix_andSkipsForfeit() {
        val c = ctx()
        val players = participants(2)

        // 1) Non-6 roll capture (fastStartOnePawnOut = true puts both pawn 0s on their entries: 0 and global 20):
        // P1: 6 (0->6), 6 (6->12), 5 (12->17, turn->P2)
        // P2: 1 (20->21, turn->P1)
        // P1: 4 (17->21 = CAPTURE on non-6 roll 4!)
        val nonSixCapSeed = findSeedForRollSequence(listOf(6, 6, 5, 1, 4))
        val smNonSix = MenschStateMachine(
            MenschConfig(
                fastStartOnePawnOut = true,
                bonusRollOnCapture = true,
                safeStartSquares = false,
                tripleSixForfeitsTurn = true
            ),
            players,
            nonSixCapSeed
        )
        val p1 = smNonSix.state.currentTurnPlayerId!!
        val p2 = smNonSix.state.turnOrder.first { it != p1 }
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-r1"), MenschCommand.RollDice(p1, 10L)) is GameTransitionOutcome.Applied)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-m1"), MenschCommand.MovePawn(p1, 0, 20L)) is GameTransitionOutcome.Applied)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-r2"), MenschCommand.RollDice(p1, 30L)) is GameTransitionOutcome.Applied)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-m2"), MenschCommand.MovePawn(p1, 0, 40L)) is GameTransitionOutcome.Applied)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-r3"), MenschCommand.RollDice(p1, 50L)) is GameTransitionOutcome.Applied)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-m3"), MenschCommand.MovePawn(p1, 0, 60L)) is GameTransitionOutcome.Applied)
        assertEquals(p2, smNonSix.state.currentTurnPlayerId)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-r4"), MenschCommand.RollDice(p2, 70L)) is GameTransitionOutcome.Applied)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-m4"), MenschCommand.MovePawn(p2, 0, 80L)) is GameTransitionOutcome.Applied)
        assertEquals(p1, smNonSix.state.currentTurnPlayerId)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-r5"), MenschCommand.RollDice(p1, 90L)) is GameTransitionOutcome.Applied)
        assertEquals(4, smNonSix.state.currentRoll)
        assertTrue(smNonSix.applyCommand(c, ActionId("ns-m5"), MenschCommand.MovePawn(p1, 0, 100L)) is GameTransitionOutcome.Applied)
        val capEvt = smNonSix.state.lastMoveEvent!!
        assertEquals(p2, capEvt.capturedPlayerId)
        assertTrue(capEvt.bonusRollGranted)
        assertTrue(capEvt.bonusRollFromCapture)
        assertFalse(capEvt.forfeitedTripleSix)
        assertEquals(p1, smNonSix.state.currentTurnPlayerId)
        assertEquals(0, smNonSix.state.consecutiveSixes)

        // 2) Capturing on the 3rd consecutive 6 skips triple-6 forfeit and resets consecutiveSixes to 0:
        // P1: 3 (0->3, turn->P2)
        // P2: 1 (20->21, turn->P1)
        // P1: 6 (3->9), 6 (9->15), 6 (15->21 = CAPTURE on 3rd consecutive 6!)
        val thirdSixCapSeed = findSeedForRollSequence(listOf(3, 1, 6, 6, 6))
        val smThirdSix = MenschStateMachine(
            MenschConfig(
                fastStartOnePawnOut = true,
                bonusRollOnCapture = true,
                tripleSixForfeitsTurn = true,
                safeStartSquares = false
            ),
            players,
            thirdSixCapSeed
        )
        val t1 = smThirdSix.state.currentTurnPlayerId!!
        val t2 = smThirdSix.state.turnOrder.first { it != t1 }
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-r1"), MenschCommand.RollDice(t1, 10L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-m1"), MenschCommand.MovePawn(t1, 0, 20L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-r2"), MenschCommand.RollDice(t2, 30L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-m2"), MenschCommand.MovePawn(t2, 0, 40L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-r3"), MenschCommand.RollDice(t1, 50L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-m3"), MenschCommand.MovePawn(t1, 0, 60L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-r4"), MenschCommand.RollDice(t1, 70L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-m4"), MenschCommand.MovePawn(t1, 0, 80L)) is GameTransitionOutcome.Applied)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-r5"), MenschCommand.RollDice(t1, 90L)) is GameTransitionOutcome.Applied)
        assertEquals(3, smThirdSix.state.consecutiveSixes)
        assertTrue(smThirdSix.applyCommand(c, ActionId("t-m5"), MenschCommand.MovePawn(t1, 0, 100L)) is GameTransitionOutcome.Applied)
        val cap6Evt = smThirdSix.state.lastMoveEvent!!
        assertEquals(t2, cap6Evt.capturedPlayerId)
        assertTrue(cap6Evt.bonusRollGranted)
        assertTrue(cap6Evt.bonusRollFromCapture)
        assertFalse(cap6Evt.forfeitedTripleSix)
        assertEquals(t1, smThirdSix.state.currentTurnPlayerId)
        assertEquals(0, smThirdSix.state.consecutiveSixes)

        // 3) Disabled bonusRollOnCapture does NOT grant bonus on non-6 capture
        val smOff = MenschStateMachine(
            MenschConfig(
                fastStartOnePawnOut = true,
                bonusRollOnCapture = false,
                safeStartSquares = false,
                tripleSixForfeitsTurn = true
            ),
            players,
            nonSixCapSeed
        )
        val o1 = smOff.state.currentTurnPlayerId!!
        val o2 = smOff.state.turnOrder.first { it != o1 }
        smOff.applyCommand(c, ActionId("off-r1"), MenschCommand.RollDice(o1, 10L))
        smOff.applyCommand(c, ActionId("off-m1"), MenschCommand.MovePawn(o1, 0, 20L))
        smOff.applyCommand(c, ActionId("off-r2"), MenschCommand.RollDice(o1, 30L))
        smOff.applyCommand(c, ActionId("off-m2"), MenschCommand.MovePawn(o1, 0, 40L))
        smOff.applyCommand(c, ActionId("off-r3"), MenschCommand.RollDice(o1, 50L))
        smOff.applyCommand(c, ActionId("off-m3"), MenschCommand.MovePawn(o1, 0, 60L))
        smOff.applyCommand(c, ActionId("off-r4"), MenschCommand.RollDice(o2, 70L))
        smOff.applyCommand(c, ActionId("off-m4"), MenschCommand.MovePawn(o2, 0, 80L))
        smOff.applyCommand(c, ActionId("off-r5"), MenschCommand.RollDice(o1, 90L))
        smOff.applyCommand(c, ActionId("off-m5"), MenschCommand.MovePawn(o1, 0, 100L))
        assertEquals(o2, smOff.state.lastMoveEvent!!.capturedPlayerId)
        assertFalse(smOff.state.lastMoveEvent!!.bonusRollGranted)
        assertFalse(smOff.state.lastMoveEvent!!.bonusRollFromCapture)
        assertEquals(o2, smOff.state.currentTurnPlayerId)
    }

    @Test
    fun configFromRawMap_defaultsNewIranianFlagsAndParsesStrictly() {
        val legacyMap = mapOf(
            MenschConstants.KEY_THREE_ROLLS_WHEN_EMPTY to "true",
            MenschConstants.KEY_TRIPLE_SIX_FORFEITS_TURN to "true",
            MenschConstants.KEY_SAFE_START_SQUARES to "false",
            MenschConstants.KEY_TURN_TIME_LIMIT_SEC to "30"
        )
        val legacy = MenschConfig.fromRawConfigMap(legacyMap).getOrThrow()
        assertFalse(legacy.fastStartOnePawnOut)
        assertFalse(legacy.bonusRollOnCapture)

        val fastRoundTrip = MenschConfig.fromRawConfigMap(MenschConfig.FAST_PARTY.toRawConfigMap()).getOrThrow()
        assertEquals(MenschConfig.FAST_PARTY, fastRoundTrip)

        val badFast = legacyMap + (MenschConstants.KEY_FAST_START_ONE_PAWN_OUT to "maybe")
        assertTrue(MenschConfig.fromRawConfigMap(badFast).isFailure)
        val badBonus = legacyMap + (MenschConstants.KEY_BONUS_ROLL_ON_CAPTURE to "1")
        assertTrue(MenschConfig.fromRawConfigMap(badBonus).isFailure)
    }
}

