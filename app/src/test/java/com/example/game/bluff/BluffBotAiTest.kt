package com.example.game.bluff

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BluffBotAiTest {

    private fun participants(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("human"), "انسان", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("bot"), "ربات", 2L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun bot_immediatelyCallsBluff_whenMathematicallyImpossibleClaimExceedsFour() {
        val botId = PlayerId("bot")
        val humanId = PlayerId("human")
        val botHand = listOf(
            StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.ACE),
            StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.ACE),
            StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.ACE)
        )
        // Human claims 2 Aces while bot holds 3 Aces -> 3 + 2 = 5 > 4 (impossible!)
        val state = BluffMatchState(
            participants = participants(),
            seatOrder = listOf(humanId, botId),
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            phase = BluffPhase.PLAYING,
            activePlayerId = botId,
            hands = mapOf(botId to botHand, humanId to emptyList()),
            handCounts = mapOf(botId to 3, humanId to 5),
            centerPile = emptyList(),
            centerPileCount = 2,
            currentClaimedRank = PlayingRank.ACE,
            requiredSequenceRank = null,
            lastBatchPlayerId = humanId,
            lastBatchCards = emptyList(),
            lastBatchCount = 2,
            lastBatchClaimedRank = PlayingRank.ACE,
            passedPlayerIds = emptySet(),
            pendingFinisherPlayerId = null,
            revealOutcome = null,
            lastSpeechBubbles = emptyMap(),
            claimedRankTallyInPile = mapOf(PlayingRank.ACE to 2),
            isRedacted = true
        )

        val medDecision = BluffBotAi.chooseMove(state, botId, BotDifficulty.MEDIUM, Random(42))
        val hardDecision = BluffBotAi.chooseMove(state, botId, BotDifficulty.HARD, Random(99))
        assertEquals(BluffBotDecision.CallBluff, medDecision)
        assertEquals(BluffBotDecision.CallBluff, hardDecision)
    }

    @Test
    fun bot_operatesCleanlyOnRedactedState_andAlwaysProducesLegalMove() {
        val sm = BluffStateMachine(
            config = BluffRulesConfig(BluffVariant.CLASSIC_IRANIAN),
            initialParticipants = participants(),
            matchSeed = byteArrayOf(3, 14, 15, 9)
        )
        val active = sm.state.activePlayerId
        val redacted = sm.state.redactedForViewer(active)
        assertTrue(redacted.centerPile.isEmpty())
        val other = sm.state.seatOrder.first { it != active }
        assertTrue(redacted.handOf(other).isEmpty())

        val decision = BluffBotAi.chooseMove(redacted, active, BotDifficulty.HARD, Random(7))
        assertTrue(decision is BluffBotDecision.PlayClaim)
        val play = decision as BluffBotDecision.PlayClaim
        assertTrue(play.cardIds.size in 1..4)
        val ownCodes = redacted.handOf(active).map { it.toCode() }.toSet()
        assertTrue(play.cardIds.all { it in ownCodes })
    }
}
