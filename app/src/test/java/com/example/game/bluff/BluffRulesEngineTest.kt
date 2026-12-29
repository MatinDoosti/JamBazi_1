package com.example.game.bluff

import com.example.game.carddeck.PlayingRank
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

class BluffRulesEngineTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { i ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$i"),
                displayName = "بازیکن $i",
                joinOrder = i.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    @Test
    fun deckSizes_standard52_and_fast32() {
        assertEquals(52, BluffRulesEngine.buildDeck(BluffVariant.CLASSIC_IRANIAN).size)
        assertEquals(52, BluffRulesEngine.buildDeck(BluffVariant.ASCENDING_SEQUENCE).size)
        val fastDeck = BluffRulesEngine.buildDeck(BluffVariant.FAST_32_DECK)
        assertEquals(32, fastDeck.size)
        val validRanks = setOf(
            PlayingRank.SEVEN, PlayingRank.EIGHT, PlayingRank.NINE, PlayingRank.TEN,
            PlayingRank.JACK, PlayingRank.QUEEN, PlayingRank.KING, PlayingRank.ACE
        )
        assertTrue(fastDeck.all { it.rank in validRanks })
    }

    @Test
    fun bluffChallenge_catchesLiar_andLiarPicksUpEntirePile() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = participants(3),
            matchSeed = byteArrayOf(1, 2, 3, 4)
        )
        val p1 = sm.state.activePlayerId
        val p1Hand = sm.state.handOf(p1)
        // Force a bluff: pick a card whose rank != claimedRank
        val card = p1Hand.first()
        val fakeRank = PlayingRank.entries.first { it != card.rank }

        val playRes = sm.applyCommandForActor(
            p1,
            BluffCommand.PlayClaim(listOf(card.toCode()), fakeRank, 100L)
        )
        assertTrue(playRes is GameTransitionOutcome.Applied)

        val p2 = sm.state.activePlayerId
        val p2Before = sm.state.handCountOf(p2)
        val p1Before = sm.state.handCountOf(p1)

        val bluffRes = sm.applyCommandForActor(p2, BluffCommand.CallBluff(200L))
        assertTrue(bluffRes is GameTransitionOutcome.Applied)
        assertEquals(BluffPhase.CHALLENGE_REVEAL, sm.state.phase)
        val outcome = requireNotNull(sm.state.revealOutcome)
        assertTrue(outcome.wasBluff)
        assertEquals(p1, outcome.pilePickupPlayerId)
        assertEquals(p2, outcome.nextLeaderPlayerId)

        sm.applyCommandForActor(p2, BluffCommand.AcknowledgeReveal(300L))
        assertEquals(BluffPhase.PLAYING, sm.state.phase)
        assertEquals(p1Before + 1, sm.state.handCountOf(p1))
        assertEquals(p2Before, sm.state.handCountOf(p2))
        assertEquals(0, sm.state.centerPileCount)
        assertEquals(p2, sm.state.activePlayerId)
    }

    @Test
    fun honestChallenge_penalizesChallenger_andAccusedLeadsNext() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = participants(3),
            matchSeed = byteArrayOf(7, 8, 9, 10)
        )
        val p1 = sm.state.activePlayerId
        val card = sm.state.handOf(p1).first()

        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(card.toCode()), card.rank, 100L))
        val p2 = sm.state.activePlayerId
        val p2Before = sm.state.handCountOf(p2)
        val p1Before = sm.state.handCountOf(p1)

        sm.applyCommandForActor(p2, BluffCommand.CallBluff(200L))
        val outcome = requireNotNull(sm.state.revealOutcome)
        assertFalse(outcome.wasBluff)
        assertEquals(p2, outcome.pilePickupPlayerId)
        assertEquals(p1, outcome.nextLeaderPlayerId)

        sm.applyCommandForActor(p2, BluffCommand.AcknowledgeReveal(300L))
        assertEquals(p2Before + 1, sm.state.handCountOf(p2))
        assertEquals(p1Before, sm.state.handCountOf(p1))
        assertEquals(p1, sm.state.activePlayerId)
    }

    @Test
    fun allPass_burnsCenterPile_andLastPlayerLeadsFreshRound() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = participants(3),
            matchSeed = byteArrayOf(11, 22, 33, 44)
        )
        val p1 = sm.state.activePlayerId
        val cards = sm.state.handOf(p1).take(2)
        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(cards.map { it.toCode() }, cards.first().rank, 10L))

        val p2 = sm.state.activePlayerId
        sm.applyCommandForActor(p2, BluffCommand.PassTurn(20L))
        assertEquals(2, sm.state.centerPileCount)

        val p3 = sm.state.activePlayerId
        sm.applyCommandForActor(p3, BluffCommand.PassTurn(30L))
        assertEquals(0, sm.state.centerPileCount)
        assertEquals(2, sm.state.burnedCardCount)
        assertEquals(p1, sm.state.activePlayerId)
        assertNull(sm.state.currentClaimedRank)
        assertTrue(sm.state.canChooseRankFreely())
    }

    @Test
    fun ascendingSequence_advancesRankAutomatically_andForbidsPass() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.ASCENDING_SEQUENCE),
            initialParticipants = participants(2),
            matchSeed = byteArrayOf(5, 6, 7, 8)
        )
        assertEquals(PlayingRank.ACE, sm.state.requiredSequenceRank)
        val p1 = sm.state.activePlayerId
        val c1 = sm.state.handOf(p1).first()

        // Wrong rank rejected
        val bad = sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(c1.toCode()), PlayingRank.KING, 10L))
        assertTrue(bad is GameTransitionOutcome.Rejected)

        // Claim ACE succeeds and advances required rank to TWO
        val ok = sm.applyCommandForActor(p1, BluffCommand.PlayClaim(listOf(c1.toCode()), PlayingRank.ACE, 20L))
        assertTrue(ok is GameTransitionOutcome.Applied)
        assertEquals(PlayingRank.TWO, sm.state.requiredSequenceRank)

        // Pass is forbidden in Ascending Sequence
        val p2 = sm.state.activePlayerId
        val passRes = sm.applyCommandForActor(p2, BluffCommand.PassTurn(30L))
        assertTrue(passRes is GameTransitionOutcome.Rejected)
    }

    @Test
    fun finalHandSafeguard_allowsFinalBluffChallenge_beforeDeclaringWinner() {
        // Drive a 2-player game until someone reaches <= 4 cards and empties hand
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.FAST_32_DECK),
            initialParticipants = participants(2),
            matchSeed = byteArrayOf(9, 1, 2, 3)
        )
        val p1 = sm.state.activePlayerId
        // Play batches of 4 from p1 while p2 passes (Wait: all-pass burns pile and p1 leads again!)
        while (sm.state.handCountOf(p1) > 4) {
            val batch = sm.state.handOf(p1).take(4)
            sm.applyCommandForActor(p1, BluffCommand.PlayClaim(batch.map { it.toCode() }, PlayingRank.ACE))
            val p2 = sm.state.activePlayerId
            sm.applyCommandForActor(p2, BluffCommand.PassTurn())
        }
        val finalBatch = sm.state.handOf(p1)
        assertTrue(finalBatch.size in 1..4)
        val isActuallyBluff = !BluffRulesEngine.isBatchTruthful(finalBatch, PlayingRank.ACE)

        sm.applyCommandForActor(p1, BluffCommand.PlayClaim(finalBatch.map { it.toCode() }, PlayingRank.ACE))
        assertEquals(BluffPhase.FINAL_CHALLENGE, sm.state.phase)
        assertEquals(p1, sm.state.pendingFinisherPlayerId)
        assertNull(sm.state.winnerPlayerId)

        val p2 = sm.state.activePlayerId
        if (isActuallyBluff) {
            sm.applyCommandForActor(p2, BluffCommand.CallBluff())
            assertNotNull(sm.state.revealOutcome)
            assertTrue(sm.state.revealOutcome!!.wasBluff)
            sm.applyCommandForActor(p2, BluffCommand.AcknowledgeReveal())
            // Caught bluffing on last hand -> game continues!
            assertEquals(BluffPhase.PLAYING, sm.state.phase)
            assertTrue(sm.state.handCountOf(p1) > 0)
            assertNull(sm.state.winnerPlayerId)
        } else {
            sm.applyCommandForActor(p2, BluffCommand.PassTurn())
            assertEquals(BluffPhase.MATCH_FINISHED, sm.state.phase)
            assertEquals(p1, sm.state.winnerPlayerId)
        }
    }

    @Test
    fun phase102B_hostAuth_actorStrictness_revealAuth_fast32Scoring_andLeaveHandling() {
        val parts = participants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.FAST_32_DECK),
            initialParticipants = parts,
            matchSeed = byteArrayOf(3, 1, 4, 1)
        )
        val ctx = com.example.game.core.GameSessionContext(
            roomId = com.example.governance.RoomId("r-bluff"),
            governanceMode = com.example.governance.RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = p1,
            participants = parts.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

        // Missing or spoofed -actor: rejected
        assertTrue(
            sm.applyCommand(ctx, com.example.raft.model.ActionId("no-actor-1"), BluffCommand.SelectVariant(BluffVariant.CLASSIC_IRANIAN, 10L))
                is GameTransitionOutcome.Rejected
        )
        // Non-host SelectVariant rejected; host allowed
        assertTrue(
            sm.applyCommand(ctx, com.example.raft.model.ActionId("v-actor:p2|1"), BluffCommand.SelectVariant(BluffVariant.CLASSIC_IRANIAN, 10L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, com.example.raft.model.ActionId("v-actor:p1|1"), BluffCommand.SelectVariant(BluffVariant.FAST_32_DECK, 10L))
                is GameTransitionOutcome.Applied
        )

        // Play & challenge; bystander (not active/host/challenger/accused) cannot dismiss reveal
        val active = sm.state.activePlayerId
        val card = sm.state.handOf(active).first()
        sm.applyCommandForActor(active, BluffCommand.PlayClaim(listOf(card.toCode()), card.rank, 20L))
        val challenger = sm.state.activePlayerId
        sm.applyCommandForActor(challenger, BluffCommand.CallBluff(30L))
        assertEquals(BluffPhase.CHALLENGE_REVEAL, sm.state.phase)
        val bystander = listOf(p1, p2, p3).firstOrNull { it != active && it != challenger && it != p1 }
        if (bystander != null) {
            assertTrue(
                sm.applyCommand(ctx, com.example.raft.model.ActionId("ack-actor:${bystander.value}|"), BluffCommand.AcknowledgeReveal(40L))
                    is GameTransitionOutcome.Rejected
            )
        }
        assertTrue(sm.applyCommandForActor(challenger, BluffCommand.AcknowledgeReveal(45L)) is GameTransitionOutcome.Applied)

        // Transient DISCONNECTED must NOT end match
        val twoParts = participants(2)
        val sm2 = BluffStateMachine(BluffRulesConfig(BluffVariant.FAST_32_DECK), twoParts, byteArrayOf(2, 7, 1, 8))
        val ctx2 = ctx.copy(participants = twoParts.associateBy { it.playerId })
        assertNull(sm2.onParticipantStatusChanged(ctx2, p2, ParticipantStatus.DISCONNECTED))
        assertEquals(BluffPhase.PLAYING, sm2.state.phase)

        // Permanent KICKED ends 2-player match and scores against FAST_32 deck size (32)
        val kickOut = sm2.onParticipantStatusChanged(ctx2, p2, ParticipantStatus.KICKED)
        assertTrue(kickOut is GameTransitionOutcome.Applied)
        assertEquals(BluffPhase.MATCH_FINISHED, sm2.state.phase)
        val winnerStanding = sm2.finalStandings.first { it.playerId == p1 }
        assertEquals((32 - sm2.state.handCountOf(p1)).coerceAtLeast(0), winnerStanding.totalScore)

        // 3-player permanent LEFT skips departed seat in rotation & all-pass check
        val sm3 = BluffStateMachine(BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN), parts, byteArrayOf(5, 5, 5))
        val leader = sm3.state.activePlayerId
        val leaderCard = sm3.state.handOf(leader).first()
        sm3.applyCommandForActor(leader, BluffCommand.PlayClaim(listOf(leaderCard.toCode()), leaderCard.rank, 50L))
        val nextSeat = sm3.state.activePlayerId
        val thirdSeat = listOf(p1, p2, p3).first { it != leader && it != nextSeat }
        sm3.onParticipantStatusChanged(ctx, thirdSeat, ParticipantStatus.LEFT)
        // Now only nextSeat needs to pass to burn the center pile!
        assertTrue(sm3.applyCommandForActor(nextSeat, BluffCommand.PassTurn(60L)) is GameTransitionOutcome.Applied)
        assertEquals(0, sm3.state.centerPileCount)
        assertEquals(leader, sm3.state.activePlayerId)
    }
}
