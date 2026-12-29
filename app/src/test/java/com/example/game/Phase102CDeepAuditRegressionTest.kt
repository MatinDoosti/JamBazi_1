package com.example.game

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.daberna.DabernaCommand
import com.example.game.daberna.DabernaRulesEngine
import com.example.game.daberna.DabernaStateMachine
import com.example.game.daberna.DabernaVariant
import com.example.game.daberna.DabernaWireCodec
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiScoringMode
import com.example.game.khafashi.KhafashiStateMachine
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNareCommand
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.sheryadetnare.SherYadetNareStateMachine
import com.example.game.snakesandladders.SnakesAndLaddersCommand
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersSpecialTile
import com.example.game.snakesandladders.SnakesAndLaddersStateMachine
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaRulesEngine
import com.example.game.trivia.TriviaStateMachine
import com.example.game.trivia.TriviaVariant
import com.example.game.trivia.TriviaWireCodec
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiPhase
import com.example.game.yogi.YogiStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase102CDeepAuditRegressionTest {

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val p3 = PlayerId("p3")
    private val seed = ByteArray(32) { (it + 7).toByte() }

    private fun participants(ids: List<PlayerId>): List<GameParticipantSnapshot> =
        ids.mapIndexed { idx, id ->
            GameParticipantSnapshot(id, "بازیکن ${idx + 1}", idx.toLong(), ParticipantStatus.ACTIVE)
        }

    private fun hostContext(
        list: List<GameParticipantSnapshot>,
        host: PlayerId = list.first().playerId
    ) = GameSessionContext(
        roomId = RoomId("room-102c"),
        governanceMode = RoomGovernanceMode.PLAYER_HOST,
        humanHostPlayerId = host,
        participants = list.associateBy { it.playerId },
        logIndex = 1L,
        logTerm = 1L
    )

    @Test
    fun daberna_hostAuthLeaveHandlingCodecStrictnessAndTieRanks() {
        val list = participants(listOf(p1, p2, p3))
        val ctx = hostContext(list, p1)
        val sm = DabernaStateMachine(initialParticipants = list, matchSeed = seed)

        // Missing -actor: rejected
        assertTrue(
            sm.applyCommand(ctx, ActionId("no-actor"), DabernaCommand.DrawNextTile()) is GameTransitionOutcome.Rejected
        )
        // Non-host cannot draw or select variant
        assertTrue(
            sm.applyCommand(ctx, ActionId("d-nh-actor:${p2.value}"), DabernaCommand.DrawNextTile()) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("s-nh-actor:${p2.value}"), DabernaCommand.SelectVariant(DabernaVariant.MULTI_CARD_90, 2)) is GameTransitionOutcome.Rejected
        )
        // Host draw succeeds and duplicate actionId is ignored idempotently
        val firstDraw = ActionId("draw-1-actor:${p1.value}")
        assertTrue(sm.applyCommand(ctx, firstDraw, DabernaCommand.DrawNextTile()) is GameTransitionOutcome.Applied)
        val seqAfterFirst = sm.state.sequenceNumber
        assertTrue(sm.applyCommand(ctx, firstDraw, DabernaCommand.DrawNextTile()) is GameTransitionOutcome.Rejected)
        assertEquals(seqAfterFirst, sm.state.sequenceNumber)

        // Transient DISCONNECTED keeps 2-player match alive; LEFT finishes it
        val two = participants(listOf(p1, p2))
        val sm2 = DabernaStateMachine(initialParticipants = two, matchSeed = seed)
        sm2.onParticipantStatusChanged(hostContext(two, p1), p2, ParticipantStatus.DISCONNECTED)
        assertFalse(sm2.isMatchFinished)
        sm2.onParticipantStatusChanged(hostContext(two, p1), p2, ParticipantStatus.LEFT)
        assertTrue(sm2.isMatchFinished)
        assertEquals(p1, sm2.state.winnerPlayerId)

        // Wire codec rejects trailing bytes
        val encoded = DabernaWireCodec.encodePayload(DabernaCommand.DrawNextTile())
        try {
            DabernaWireCodec.decodePayload(encoded + byteArrayOf(0x01))
            throw AssertionError("Expected trailing byte rejection")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }

        // Competition tie ranks (1, 1, 3) when two players tie on score & remaining numbers
        val equalStandings = DabernaRulesEngine.buildStandings(
            players = listOf(
                sm.state.players[0].copy(score = 10),
                sm.state.players[1].copy(score = 10),
                sm.state.players[2].copy(score = 5)
            ),
            winnerPlayerId = null
        )
        assertEquals(listOf(1, 1, 3), equalStandings.map { it.rank })
    }

    @Test
    fun trivia_guardsSkipSwapRedactsAndHandlesDisconnectsAndTrailingBytes() {
        val list = participants(listOf(p1, p2))
        val ctx = hostContext(list, p1)
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(variant = TriviaVariant.SPEED_BLITZ, playMode = TriviaPlayMode.SIMULTANEOUS),
            initialParticipants = list,
            matchSeed = seed
        )
        if (sm.state.phase == TriviaPhase.CATEGORY_SELECTION) {
            sm.applyCommand(
                ctx,
                ActionId("t-pick-actor:${sm.state.categoryPickerPlayerId.value}"),
                TriviaCommand.PickCategory(TriviaCategory.entries.first(), 1_000L)
            )
        }
        val qIdx = sm.state.currentQuestionIndex
        // Non-host cannot timeout mid-match
        assertTrue(
            sm.applyCommand(ctx, ActionId("t-to-nh-actor:${p2.value}"), TriviaCommand.TimeoutRound(qIdx, 60_000L)) is GameTransitionOutcome.Rejected
        )
        // p1 answers; SKIP_SWAP must be rejected in SIMULTANEOUS mode once someone answered
        assertTrue(
            sm.applyCommand(ctx, ActionId("t-ans1-actor:${p1.value}"), TriviaCommand.SubmitAnswer(qIdx, 0, 500L, 1_500L)) is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("t-skip-actor:${p2.value}"), TriviaCommand.UseLifeline(TriviaLifeline.SKIP_SWAP)) is GameTransitionOutcome.Rejected
        )
        // Transient DISCONNECTED keeps match alive
        sm.onParticipantStatusChanged(ctx, p2, ParticipantStatus.DISCONNECTED)
        assertFalse(sm.isMatchFinished)
        // Trailing bytes rejected by TriviaWireCodec
        val encoded = TriviaWireCodec.encodePayload(TriviaCommand.AdvanceRound())
        try {
            TriviaWireCodec.decodePayload(encoded + byteArrayOf(0x00))
            throw AssertionError("Expected trailing byte rejection")
        } catch (_: PayloadEnvelopeCodecException) {
            // expected
        }
        // Double points question threshold matches 15-question SPEED_BLITZ
        assertFalse(TriviaRulesEngine.isDoublePointsQuestion(TriviaVariant.SPEED_BLITZ, 9))
        assertTrue(TriviaRulesEngine.isDoublePointsQuestion(TriviaVariant.SPEED_BLITZ, 10))
    }

    @Test
    fun snakesAndLadders_freezeOnSixSinglePenaltyDisconnectSafeAndTieRanks() {
        val list = participants(listOf(p1, p2))
        val ctx = hostContext(list, p1)
        // p1 path to 45 on a 6: 0+4=4->14, +5=19, +5=24, +5=29, +5=34, +5=39, +6=45 (FREEZE_TURN)
        // p2 rolls: 1, 1, 1, 2, 1, 1 (positions 1,2,3,5,6,7)
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE, extraTurnOnSix = true),
            initialParticipants = list,
            matchSeed = seed,
            fixedDiceSequence = listOf(4, 1, 5, 1, 5, 1, 5, 2, 5, 1, 5, 1, 6, 1)
        )
        val aid = ActionId("sl-dup-1")
        assertTrue(sm.applyCommand(ctx, aid, SnakesAndLaddersCommand.RollDice(p1)) is GameTransitionOutcome.Applied)
        val rngAfter = sm.state.rngStep
        assertTrue(sm.applyCommand(ctx, aid, SnakesAndLaddersCommand.RollDice(p1)) is GameTransitionOutcome.Applied)
        assertEquals(rngAfter, sm.state.rngStep)

        var seq = 2L
        while (seq <= 13L) {
            val actor = sm.state.activePlayer!!.playerId
            assertTrue(sm.applyCommand(ctx, ActionId("sl-$seq"), SnakesAndLaddersCommand.RollDice(actor)) is GameTransitionOutcome.Applied)
            seq++
        }
        assertEquals(45, sm.state.playerById(p1)!!.position)
        assertEquals(SnakesAndLaddersSpecialTile.FREEZE_TURN, sm.state.lastEvent!!.triggeredSpecial)
        assertFalse(sm.state.lastEvent!!.extraTurnGranted)
        assertEquals(0, sm.state.playerById(p1)!!.frozenTurns)
        assertEquals(p2, sm.state.activePlayer!!.playerId)
        // p2 rolls once -> turn returns cleanly to p1 (not double-penalized!)
        assertTrue(sm.applyCommand(ctx, ActionId("sl-14"), SnakesAndLaddersCommand.RollDice(p2)) is GameTransitionOutcome.Applied)
        assertEquals(p1, sm.state.activePlayer!!.playerId)

        // Transient DISCONNECTED keeps 2-player match alive
        sm.onParticipantStatusChanged(ctx, p2, ParticipantStatus.DISCONNECTED)
        assertFalse(sm.isMatchFinished)
        sm.onParticipantStatusChanged(ctx, p2, ParticipantStatus.LEFT)
        assertTrue(sm.isMatchFinished)

        // Competition tie ranks in SnakesAndLadders
        val tiedStandings = SnakesAndLaddersStateMachine.computeStandings(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "A", 0, 0, position = 50, laddersClimbed = 1),
                SnakesAndLaddersPlayerState(p2, "B", 1, 1, position = 50, laddersClimbed = 1),
                SnakesAndLaddersPlayerState(p3, "C", 2, 2, position = 20, laddersClimbed = 0)
            ),
            winnerId = null
        )
        assertEquals(listOf(1, 1, 3), tiedStandings.map { it.rank })
    }

    @Test
    fun khafashi_blocksAccusedSelfJudgeAndExcludesDepartedFromRankOne() {
        val list = participants(listOf(p1, p2, p3))
        val ctx = hostContext(list, p1)
        val sm = KhafashiStateMachine(
            config = KhafashiConfig(scoringMode = KhafashiScoringMode.FRIENDLY, mistakeLimit = 3),
            initialParticipants = list,
            matchSeed = seed
        )
        // Non-host, non-first-turn player cannot start counting round
        val nonAllowed = list.map { it.playerId }.first { it != p1 && it != sm.state.currentTurnPlayerId }
        assertTrue(
            sm.applyCommand(ctx, ActionId("kh-bad-start"), KhafashiCommand.StartCountingRound(nonAllowed, 1_000L)) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("kh-start"), KhafashiCommand.StartCountingRound(p1, 1_000L)) is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("kh-rep"), KhafashiCommand.ReportMistake(p1, p2, 1, KhafashiMistakeReason.PLAYER_ERROR, 1_200L)) is GameTransitionOutcome.Applied
        )
        // Accused player p2 cannot confirm or dismiss own mistake
        assertTrue(
            sm.applyCommand(ctx, ActionId("kh-self-c"), KhafashiCommand.ConfirmMistake(p2, sm.state.turnSequenceNumber, 1_300L)) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("kh-self-d"), KhafashiCommand.DismissMistake(p2, sm.state.turnSequenceNumber, 1_300L)) is GameTransitionOutcome.Rejected
        )

        val standings = KhafashiStateMachine.computeStandings(
            scoringMode = KhafashiScoringMode.FRIENDLY,
            mistakesByPlayer = mapOf(p1 to 0, p2 to 0, p3 to 3),
            participants = list.associateBy { it.playerId },
            soleLoserPlayerId = p3,
            completedRunsCount = 1,
            mistakeLimit = 3,
            departedPlayerIds = setOf(p2)
        ).associateBy { it.playerId }
        assertEquals(1, standings[p1]?.rank)
        assertTrue((standings[p2]?.rank ?: 0) > 1)
        assertEquals(3, standings[p3]?.rank)
    }

    @Test
    fun yogi_blocksSelfReportSelfDismissAndPreservesRemainingPoseTimer() {
        val list = participants(listOf(p1, p2, p3))
        val ctx = hostContext(list, p1)
        val sm = YogiStateMachine(
            config = YogiConfig(poseAdoptTimerSeconds = 10, livesPerPlayer = 2),
            initialParticipants = list,
            matchSeed = seed
        )
        val turn0 = sm.state.currentTurnPlayerId!!
        val other = list.map { it.playerId }.first { it != turn0 }
        // Advance one full turn so turn0 has a reportable constraint
        sm.applyCommand(ctx, ActionId("y-d0"), YogiCommand.DrawConstraintCard(turn0, sm.state.turnSequenceNumber, 1_000L))
        sm.applyCommand(ctx, ActionId("y-a0"), YogiCommand.ConfirmPoseAdopted(turn0, sm.state.turnSequenceNumber, 2_000L))
        val turn1 = sm.state.currentTurnPlayerId!!
        // Draw at 3_000ms (10s pose timer -> deadline 13_000ms)
        sm.applyCommand(ctx, ActionId("y-d1"), YogiCommand.DrawConstraintCard(turn1, sm.state.turnSequenceNumber, 3_000L))
        // Self-report rejected
        assertTrue(
            sm.applyCommand(ctx, ActionId("y-self-r"), YogiCommand.ReportViolation(turn0, turn0, 4_000L)) is GameTransitionOutcome.Rejected
        )
        // Report at 7_000ms (4s elapsed, 6s remaining)
        assertTrue(
            sm.applyCommand(ctx, ActionId("y-r1"), YogiCommand.ReportViolation(turn1, turn0, 7_000L)) is GameTransitionOutcome.Applied
        )
        // Target cannot dismiss self
        assertTrue(
            sm.applyCommand(ctx, ActionId("y-self-d"), YogiCommand.DismissViolation(turn0, sm.state.turnSequenceNumber, 8_000L)) is GameTransitionOutcome.Rejected
        )
        // Dismiss at 12_000ms -> resumed start should be 8_000ms so remaining time stays 6_000ms!
        assertTrue(
            sm.applyCommand(ctx, ActionId("y-d-ok"), YogiCommand.DismissViolation(other, sm.state.turnSequenceNumber, 12_000L)) is GameTransitionOutcome.Applied
        )
        assertEquals(YogiPhase.POSE_ADOPT, sm.state.phase)
        assertEquals(8_000L, sm.state.phaseStartedAtLogicalMs)
    }

    @Test
    fun sherYadetNare_blocksSelfJudgeResetsHintOnHandoffAndRanksDepartedLast() {
        val list = participants(listOf(p1, p2, p3))
        val ctx = hostContext(list, p1)
        val sm = SherYadetNareStateMachine(
            config = SherYadetNareRulesConfig(mode = SherYadetNareMode.PARTY_RECITE, hintsPerPlayer = 1),
            initialParticipants = list,
            matchSeed = seed
        )
        val active = sm.state.activePlayerId!!
        // Self-judge forbidden in PARTY_RECITE
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("syn-self"),
                SherYadetNareCommand.JudgeReciteOutcome(active, ReciteJudgeOutcome.CORRECT, 1_000L)
            ) is GameTransitionOutcome.Rejected
        )
        // Use hint, then active player leaves -> next player must NOT inherit usedHintThisTurn
        assertTrue(sm.applyCommand(ctx, ActionId("syn-hint"), SherYadetNareCommand.UseHint(active, 1_500L)) is GameTransitionOutcome.Applied)
        assertTrue(sm.state.usedHintThisTurn)
        sm.onParticipantStatusChanged(ctx, active, ParticipantStatus.LEFT)
        assertFalse(sm.state.usedHintThisTurn)
        assertFalse(sm.isMatchFinished)
        // Departed player ranked behind remaining players on finish
        sm.onEarlyTermination(ctx)
        val activeStanding = sm.state.standings.associateBy { it.playerId }
        assertTrue((activeStanding[active]?.rank ?: 0) > 1)
    }
}
