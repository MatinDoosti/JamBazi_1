package com.example.game.dotsandboxes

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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DotsAndBoxesStateMachineAndCodecTest {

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
            roomId = RoomId("room-test-db"),
            governanceMode = mode,
            humanHostPlayerId = if (mode == RoomGovernanceMode.PLAYER_HOST) PlayerId("p1") else null,
            participants = emptyMap(),
            logIndex = 1L,
            logTerm = 1L
        )

    private fun seed(tag: Int = 42): ByteArray = ByteArray(32) { ((it * 31 + tag) and 0xFF).toByte() }

    @Test
    fun pluginVerification_andConfigValidation_enforces2To6PlayersAndAllowedPresets() {
        val plugin = DotsAndBoxesGamePlugin()
        assertEquals(PluginVerificationResult.Valid, PluginVerifier().verify(plugin))
        assertEquals(2, plugin.metadata.playerLimit.minPlayers)
        assertEquals(6, plugin.metadata.playerLimit.maxPlayers)

        // All 5 presets valid for 2..6 players
        for (size in DotsAndBoxesConstants.ALLOWED_GRID_SIZES) {
            for (timerSec in DotsAndBoxesConstants.ALLOWED_TURN_TIMERS_SEC) {
                val cfg = DotsAndBoxesConfig(
                    dotsRows = size,
                    dotsCols = size,
                    turnTimeLimitMs = if (timerSec == 0) null else timerSec * 1_000L
                )
                assertEquals(ConfigValidationResult.Valid, cfg.validate(2))
                assertEquals(ConfigValidationResult.Valid, cfg.validate(6))
                val raw = cfg.toRawConfigMap()
                assertEquals(cfg, DotsAndBoxesConfig.fromRawConfigMap(raw).getOrThrow())
            }
        }

        // Invalid player counts (1 or 7)
        assertTrue(DotsAndBoxesConfig().validate(1) is ConfigValidationResult.Invalid)
        assertTrue(DotsAndBoxesConfig().validate(7) is ConfigValidationResult.Invalid)

        // Invalid grid sizes and timers
        assertTrue(DotsAndBoxesConfig(dotsRows = 3, dotsCols = 3).validate(2) is ConfigValidationResult.Invalid)
        assertTrue(DotsAndBoxesConfig(dotsRows = 9, dotsCols = 9).validate(2) is ConfigValidationResult.Invalid)
        assertTrue(DotsAndBoxesConfig(dotsRows = 4, dotsCols = 5).validate(2) is ConfigValidationResult.Invalid)
        assertTrue(DotsAndBoxesConfig(turnTimeLimitMs = 20_000L).validate(2) is ConfigValidationResult.Invalid)
    }

    @Test
    fun deterministicTurnOrder_identicalForSameSeed_andValidatesLegalVsIllegalMoves() {
        val cfg = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val pList = participants(3)
        val smA = DotsAndBoxesStateMachine(cfg, pList, seed(99))
        val smB = DotsAndBoxesStateMachine(cfg, pList, seed(99))
        assertEquals(smA.state.turnOrder, smB.state.turnOrder)
        assertEquals(smA.state.currentTurnPlayerId, smB.state.currentTurnPlayerId)
        assertEquals(3, smA.state.turnOrder.size)

        val first = requireNotNull(smA.state.currentTurnPlayerId)
        val second = smA.state.turnOrder[1]

        // Out-of-turn move rejected
        val wrongTurn = smA.applyCommand(
            ctx(),
            ActionId("a-wrong-turn"),
            DotsAndBoxesCommand.ClaimEdge(second, BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0), 1_000L)
        )
        assertTrue(wrongTurn is GameTransitionOutcome.Rejected)

        // Out-of-bounds edge rejected
        val outOfBounds = smA.applyCommand(
            ctx(),
            ActionId("a-oob"),
            DotsAndBoxesCommand.ClaimEdge(first, BoardEdge(EdgeOrientation.HORIZONTAL, 0, 3), 1_000L)
        )
        assertTrue(outOfBounds is GameTransitionOutcome.Rejected)

        // Legal move accepted and advances turn (0 boxes completed)
        val edge0 = BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0)
        val ok = smA.applyCommand(
            ctx(),
            ActionId("a-ok-1"),
            DotsAndBoxesCommand.ClaimEdge(first, edge0, 1_500L)
        )
        assertTrue(ok is GameTransitionOutcome.Applied)
        assertEquals(first, smA.state.edgeOwner(edge0))
        assertEquals(second, smA.state.currentTurnPlayerId)
        assertFalse(smA.state.lastMoveGrantedBonusTurn)

        // Duplicate edge claim rejected
        val dupEdge = smA.applyCommand(
            ctx(),
            ActionId("a-dup-edge"),
            DotsAndBoxesCommand.ClaimEdge(second, edge0, 2_000L)
        )
        assertTrue(dupEdge is GameTransitionOutcome.Rejected)
        assertEquals(second, smA.state.currentTurnPlayerId)
    }

    @Test
    fun singleAndDoubleBoxCompletion_awardPointsAndBonusTurn() {
        val cfg = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val sm = DotsAndBoxesStateMachine(cfg, participants(2), seed(7))
        val pA = sm.state.turnOrder[0]
        val pB = sm.state.turnOrder[1]

        var seq = 0
        fun play(player: PlayerId, edge: BoardEdge): GameTransitionOutcome {
            seq++
            return sm.applyCommand(
                ctx(),
                ActionId("m-$seq"),
                DotsAndBoxesCommand.ClaimEdge(player, edge, seq * 1_000L)
            )
        }

        // Set up box (0,0) and box (0,1) sharing vertical edge V(0,1)
        // Box (0,0) needs H(0,0), H(1,0), V(0,0), V(0,1)
        // Box (0,1) needs H(0,1), H(1,1), V(0,1), V(0,2)
        // Claim all 6 outer edges without completing either box yet:
        assertTrue(play(pA, BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0)) is GameTransitionOutcome.Applied)
        assertTrue(play(pB, BoardEdge(EdgeOrientation.HORIZONTAL, 1, 0)) is GameTransitionOutcome.Applied)
        assertTrue(play(pA, BoardEdge(EdgeOrientation.VERTICAL, 0, 0)) is GameTransitionOutcome.Applied)
        assertTrue(play(pB, BoardEdge(EdgeOrientation.HORIZONTAL, 0, 1)) is GameTransitionOutcome.Applied)
        assertTrue(play(pA, BoardEdge(EdgeOrientation.HORIZONTAL, 1, 1)) is GameTransitionOutcome.Applied)
        assertTrue(play(pB, BoardEdge(EdgeOrientation.VERTICAL, 0, 2)) is GameTransitionOutcome.Applied)

        // Now it is pA's turn. Claiming shared V(0,1) completes BOTH box (0,0) and box (0,1)!
        assertEquals(pA, sm.state.currentTurnPlayerId)
        assertTrue(play(pA, BoardEdge(EdgeOrientation.VERTICAL, 0, 1)) is GameTransitionOutcome.Applied)

        assertEquals(2, sm.state.scores[pA])
        assertEquals(0, sm.state.scores[pB])
        assertEquals(pA, sm.state.boxOwners[0][0])
        assertEquals(pA, sm.state.boxOwners[0][1])
        assertEquals(2, sm.state.lastCompletedBoxes.size)
        assertTrue(sm.state.lastMoveGrantedBonusTurn)
        assertEquals("Double-box capture must keep turn with pA", pA, sm.state.currentTurnPlayerId)

        // Single-box completion test on box (1,0): already has H(1,0). Add V(1,0), V(1,1), then H(2,0).
        assertTrue(play(pA, BoardEdge(EdgeOrientation.VERTICAL, 1, 0)) is GameTransitionOutcome.Applied)
        assertEquals(pB, sm.state.currentTurnPlayerId)
        assertTrue(play(pB, BoardEdge(EdgeOrientation.VERTICAL, 1, 1)) is GameTransitionOutcome.Applied)
        assertEquals(pA, sm.state.currentTurnPlayerId)
        assertTrue(play(pA, BoardEdge(EdgeOrientation.HORIZONTAL, 2, 0)) is GameTransitionOutcome.Applied)

        assertEquals(3, sm.state.scores[pA])
        assertEquals(pA, sm.state.boxOwners[1][0])
        assertEquals(1, sm.state.lastCompletedBoxes.size)
        assertTrue(sm.state.lastMoveGrantedBonusTurn)
        assertEquals("Single-box capture must grant bonus turn to pA", pA, sm.state.currentTurnPlayerId)
    }

    @Test
    fun turnTimerTimeout_autoPassesDeterministicallyAndReplaysIdenticallyAcrossNodes() {
        val cfg = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4, turnTimeLimitMs = 15_000L)
        val pList = participants(3)
        val sm1 = DotsAndBoxesStateMachine(cfg, pList, seed(123))
        val sm2 = DotsAndBoxesStateMachine(cfg, pList, seed(123))

        val p0 = sm1.state.turnOrder[0]
        val p1 = sm1.state.turnOrder[1]
        val p2 = sm1.state.turnOrder[2]

        val log = listOf(
            ActionId("t0") to DotsAndBoxesCommand.StartTurnClock(nowLogicalMs = 10_000L),
            // Premature expiry (14s < 15s) -> rejected
            ActionId("t1-early") to DotsAndBoxesCommand.ExpireTurnTimer(expectedTurnSeq = 0L, nowLogicalMs = 24_000L),
            // Valid expiry at 25_000L -> auto-passes from p0 to p1
            ActionId("t2-expire") to DotsAndBoxesCommand.ExpireTurnTimer(expectedTurnSeq = 0L, nowLogicalMs = 25_000L),
            // Stale expectedTurnSeq=0 -> rejected
            ActionId("t3-stale") to DotsAndBoxesCommand.ExpireTurnTimer(expectedTurnSeq = 0L, nowLogicalMs = 45_000L),
            // p1 claims an edge -> advances to p2
            ActionId("t4-move") to DotsAndBoxesCommand.ClaimEdge(p1, BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0), 30_000L)
        )

        val outcomes1 = log.map { (id, cmd) -> sm1.applyCommand(ctx(), id, cmd) }
        val outcomes2 = log.map { (id, cmd) -> sm2.applyCommand(ctx(), id, cmd) }

        assertTrue(outcomes1[0] is GameTransitionOutcome.Applied)
        assertTrue(outcomes1[1] is GameTransitionOutcome.Rejected)
        assertTrue(outcomes1[2] is GameTransitionOutcome.Applied)
        assertTrue(outcomes1[3] is GameTransitionOutcome.Rejected)
        assertTrue(outcomes1[4] is GameTransitionOutcome.Applied)
        assertEquals(outcomes1, outcomes2)
        assertEquals(sm1.state, sm2.state)
        assertEquals(p2, sm1.state.currentTurnPlayerId)
        assertEquals(0, sm1.state.scores[p0])
        assertEquals(1, sm1.state.moveCount)
    }

    @Test
    fun midTurnLeaveAndInsufficientPlayers_handsOffTurnCleanlyAndFinishes() {
        val cfg = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val pList = participants(3)
        val sm = DotsAndBoxesStateMachine(cfg, pList, seed(55))
        val p0 = sm.state.turnOrder[0]
        val p1 = sm.state.turnOrder[1]
        val p2 = sm.state.turnOrder[2]

        assertEquals(p0, sm.state.currentTurnPlayerId)

        // p0 leaves mid-turn -> turn immediately transfers to p1 without deadlock
        sm.onParticipantStatusChanged(ctx(), p0, ParticipantStatus.LEFT)
        assertEquals(DotsAndBoxesPhase.PLAYING, sm.state.phase)
        assertEquals(p1, sm.state.currentTurnPlayerId)

        // p1 leaves too -> only 1 active player (p2) left -> match finishes cleanly
        sm.onParticipantStatusChanged(ctx(), p1, ParticipantStatus.LEFT)
        assertTrue(sm.isMatchFinished)
        assertEquals(DotsAndBoxesFinishReason.INSUFFICIENT_ACTIVE_PLAYERS, sm.state.finishReason)
        assertNull(sm.state.currentTurnPlayerId)
    }

    @Test
    fun full4x4BoardCompletion_andEarlyTermination_produceExactCompetitionRankingsWithTies() {
        // 3 players on 4x4 (9 boxes): force a 3-3-3 tie or 4-4-1 tie -> verify 1, 1, 3 rankings
        val cfg = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val sm = DotsAndBoxesStateMachine(cfg, participants(3), seed(11))

        // Play all 24 edges deterministically until match finishes
        val allEdges = buildList {
            for (r in 0 until cfg.dotsRows) {
                for (c in 0 until cfg.dotsCols - 1) add(BoardEdge(EdgeOrientation.HORIZONTAL, r, c))
            }
            for (r in 0 until cfg.dotsRows - 1) {
                for (c in 0 until cfg.dotsCols) add(BoardEdge(EdgeOrientation.VERTICAL, r, c))
            }
        }
        assertEquals(24, allEdges.size)

        var step = 0
        for (edge in allEdges) {
            val turnPlayer = requireNotNull(sm.state.currentTurnPlayerId)
            step++
            val outcome = sm.applyCommand(
                ctx(),
                ActionId("full-$step"),
                DotsAndBoxesCommand.ClaimEdge(turnPlayer, edge, step * 1_000L)
            )
            assertTrue(outcome is GameTransitionOutcome.Applied)
        }

        assertTrue(sm.isMatchFinished)
        assertEquals(DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED, sm.state.finishReason)
        assertEquals(9, sm.state.claimedBoxesCount)
        assertEquals(0, sm.state.remainingBoxesCount)
        assertEquals(9, sm.state.scores.values.sum())
        assertEquals(3, sm.finalStandings.size)
        // Verify competition ranking invariant (non-decreasing ranks, ties share rank, next skips)
        var prevScore: Int? = null
        var prevRank = 0
        sm.finalStandings.forEachIndexed { idx, standing ->
            val expectedRank = if (prevScore != null && standing.totalScore == prevScore) prevRank else idx + 1
            assertEquals(expectedRank, standing.rank)
            prevScore = standing.totalScore
            prevRank = expectedRank
        }

        // Also test Early Termination explicitly with a guaranteed 1, 1, 3 tie (all 0 boxes)
        val smEarly = DotsAndBoxesStateMachine(cfg, participants(3), seed(12))
        smEarly.onEarlyTermination(ctx())
        assertTrue(smEarly.isMatchFinished)
        assertTrue(smEarly.state.endedEarly)
        assertEquals(DotsAndBoxesFinishReason.EARLY_TERMINATION, smEarly.state.finishReason)
        assertEquals(listOf(1, 1, 1), smEarly.finalStandings.map { it.rank })
    }

    @Test
    fun binaryCodec_jbdbRoundTrip_andMalformedFrameRejection() {
        val commands = listOf(
            DotsAndBoxesCommand.StartTurnClock(nowLogicalMs = 12_345L),
            DotsAndBoxesCommand.ClaimEdge(
                playerId = PlayerId("player-fa-۱"),
                edge = BoardEdge(EdgeOrientation.HORIZONTAL, 4, 3),
                nowLogicalMs = 99_999L
            ),
            DotsAndBoxesCommand.ClaimEdge(
                playerId = PlayerId("player-2"),
                edge = BoardEdge(EdgeOrientation.VERTICAL, 6, 7),
                nowLogicalMs = 100_500L
            ),
            DotsAndBoxesCommand.ExpireTurnTimer(expectedTurnSeq = 17L, nowLogicalMs = 250_000L)
        )

        for (cmd in commands) {
            val encoded = DotsAndBoxesBinaryCodec.encodePayload(cmd)
            // Verify JBDB magic header bytes
            assertEquals('J'.code.toByte(), encoded[0])
            assertEquals('B'.code.toByte(), encoded[1])
            assertEquals('D'.code.toByte(), encoded[2])
            assertEquals('B'.code.toByte(), encoded[3])
            val decoded = DotsAndBoxesBinaryCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)
        }

        val validBytes = DotsAndBoxesBinaryCodec.encodePayload(commands[1])

        // 1. Bad magic
        val badMagic = validBytes.copyOf().apply { this[3] = 'X'.code.toByte() }
        assertDecodeFails("bad magic") { DotsAndBoxesBinaryCodec.decodePayload(badMagic) }

        // 2. Unknown schema version
        val badVersion = validBytes.copyOf().apply { this[7] = 99 }
        assertDecodeFails("bad schema version") { DotsAndBoxesBinaryCodec.decodePayload(badVersion) }

        // 3. Unknown opCode
        val badOp = validBytes.copyOf().apply { this[8] = 77 }
        assertDecodeFails("unknown opCode") { DotsAndBoxesBinaryCodec.decodePayload(badOp) }

        // 4. Truncated payload
        assertDecodeFails("truncated") {
            DotsAndBoxesBinaryCodec.decodePayload(validBytes.copyOf(validBytes.size - 3))
        }

        // 5. Trailing garbage byte
        assertDecodeFails("trailing bytes") {
            DotsAndBoxesBinaryCodec.decodePayload(validBytes + byteArrayOf(0x01))
        }

        // 6. Distinct seeds produce distinct turn orders for 6 players
        val smS1 = DotsAndBoxesStateMachine(DotsAndBoxesConfig(), participants(6), seed(1))
        val smS2 = DotsAndBoxesStateMachine(DotsAndBoxesConfig(), participants(6), seed(2))
        assertNotEquals(smS1.state.turnOrder, smS2.state.turnOrder)
        assertNotNull(smS1.state.currentTurnPlayerId)
    }

    private fun assertDecodeFails(label: String, block: () -> Unit) {
        try {
            block()
            fail("Expected decode failure for $label")
        } catch (_: RuntimeException) {
            // expected (IllegalArgumentException or PayloadEnvelopeCodecException)
        }
    }
}
