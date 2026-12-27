package com.example.game.kahroba

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class KahrobaBotAiTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("bot$idx"),
                displayName = "ربات $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    @Test
    fun botAiRespectsPauseAndCompletesFullMatchWithoutStalling() {
        GamePacingConfig.instantForTests = true
        try {
            val ps = participants(4)
            val sm = KahrobaStateMachine(
                config = KahrobaRulesConfig(variant = KahrobaVariant.QUICK_12),
                initialParticipants = ps,
                matchSeed = byteArrayOf(42, 17, 99, 13)
            )
            // When paused, returns null
            assertNull(
                KahrobaBotAi.chooseNextAction(
                    state = sm.state,
                    botPlayerId = ps[0].playerId,
                    difficulty = BotDifficulty.HARD,
                    isPaused = true
                )
            )
            assertEquals(0L, KahrobaBotAi.turnThinkDelayMs(BotDifficulty.HARD, com.example.domain.model.GameAnimationSpeed.NORMAL))

            var turns = 0
            val difficulties = listOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD, BotDifficulty.MEDIUM)
            while (sm.state.phase != KahrobaPhase.MATCH_FINISHED && turns < 300) {
                turns++
                val activeId = requireNotNull(sm.state.activePlayerId)
                val seat = sm.state.activeSeatIndex
                val cmd = KahrobaBotAi.chooseNextAction(
                    state = sm.state,
                    botPlayerId = activeId,
                    difficulty = difficulties[seat],
                    rng = Random(turns * 919L)
                )
                assertNotNull("Expected legal bot move at turn $turns subPhase=${sm.state.subPhase}", cmd)
                assertTrue("Bot must NEVER blind-reserve deck", cmd !is KahrobaCommand.ReserveDeckTop)
                val outcome = sm.applyCommandForActor(activeId, cmd!!)
                assertTrue("Bot move must be legal: $cmd -> $outcome", outcome is GameTransitionOutcome.Applied)
            }
            assertEquals("Full 4-bot QUICK_12 game should finish cleanly", KahrobaPhase.MATCH_FINISHED, sm.state.phase)
            assertNotNull(sm.state.winnerPlayerId)
            assertEquals(4, sm.state.standings.size)
            sm.state.players.forEach { p -> assertTrue("Bot noble cap <= 1", p.visitedNobles.size <= 1) }
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    fun botHandlesDiscardAndNobleChoiceSubPhasesLegally() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(5, 3, 1, 9))

        // DISCARD_TOKENS sub-phase
        val overLimit = base.copy(
            subPhase = KahrobaSubPhase.DISCARD_TOKENS,
            players = listOf(
                base.players[0].copy(
                    tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(
                        KahrobaGem.DIAMOND to 3,
                        KahrobaGem.SAPPHIRE to 3,
                        KahrobaGem.EMERALD to 3,
                        KahrobaGem.RUBY to 3
                    )
                ),
                base.players[1]
            )
        )
        val discardCmd = KahrobaBotAi.chooseNextAction(overLimit, p1, BotDifficulty.HARD)
        assertTrue(discardCmd is KahrobaCommand.DiscardTokens)
        assertEquals(2, (discardCmd as KahrobaCommand.DiscardTokens).tokens.values.sum())
        val afterDiscard = KahrobaRulesEngine.discardTokens(overLimit, p1, discardCmd.tokens, logicalMs = 1L)
        assertTrue(afterDiscard is KahrobaRulesEngine.TransitionResult.Ok)

        // Manual noble claim (player meets nobleA requirements)
        val n1 = KahrobaDeckCatalog.allNobles[0]
        val n2 = KahrobaDeckCatalog.allNobles[5]
        val bonusCards = buildList {
            n1.requiredBonuses.forEach { (gem, req) ->
                repeat(req) { i -> add(KahrobaCard(900 + gem.ordinal * 10 + i, 1, gem, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)) }
            }
        }
        val chooseNobleState = base.copy(
            players = listOf(base.players[0].copy(purchasedCards = bonusCards), base.players[1]),
            availableNobles = listOf(n1, n2)
        )
        val nobleCmd = KahrobaBotAi.chooseNextAction(chooseNobleState, p1, BotDifficulty.MEDIUM)
        assertTrue(nobleCmd is KahrobaCommand.SelectNoble)
        val afterNoble = KahrobaRulesEngine.selectNoble(chooseNobleState, p1, (nobleCmd as KahrobaCommand.SelectNoble).nobleId, logicalMs = 2L)
        assertTrue(afterNoble is KahrobaRulesEngine.TransitionResult.Ok)
    }

    @Test
    fun botAiCompletesFull4BotMarketExhaustionMatchWithoutStalling() {
        GamePacingConfig.instantForTests = true
        try {
            val ps = participants(4)
            val sm = KahrobaStateMachine(
                config = KahrobaRulesConfig(variant = KahrobaVariant.MARKET_EXHAUSTION),
                initialParticipants = ps,
                matchSeed = byteArrayOf(77, 55, 33, 11)
            )
            var turns = 0
            val difficulties = listOf(BotDifficulty.HARD, BotDifficulty.MEDIUM, BotDifficulty.HARD, BotDifficulty.EASY)
            while (sm.state.phase != KahrobaPhase.MATCH_FINISHED && turns < 600) {
                turns++
                val activeId = requireNotNull(sm.state.activePlayerId)
                val seat = sm.state.activeSeatIndex
                val cmd = KahrobaBotAi.chooseNextAction(
                    state = sm.state,
                    botPlayerId = activeId,
                    difficulty = difficulties[seat],
                    rng = Random(turns * 1337L)
                )
                assertNotNull("Expected legal bot move at turn $turns rem=${sm.state.remainingCenterCardsCount} subPhase=${sm.state.subPhase}", cmd)
                assertTrue("Bot must NEVER blind-reserve deck", cmd !is KahrobaCommand.ReserveDeckTop)
                val outcome = sm.applyCommandForActor(activeId, cmd!!)
                assertTrue("Bot move must be legal: $cmd -> $outcome", outcome is GameTransitionOutcome.Applied)
            }
            assertEquals("Full 4-bot MARKET_EXHAUSTION match should finish cleanly", KahrobaPhase.MATCH_FINISHED, sm.state.phase)
            assertNotNull(sm.state.winnerPlayerId)
            assertEquals(4, sm.state.standings.size)
            sm.state.players.forEach { p -> assertTrue("Bot noble cap <= 1", p.visitedNobles.size <= 1) }
            assertTrue("Expected most/all market cards exhausted, remaining=${sm.state.remainingCenterCardsCount}", sm.state.remainingCenterCardsCount <= 6)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    fun botAiCompletesFull4BotCitiesMatchWithoutStalling() {
        GamePacingConfig.instantForTests = true
        try {
            val ps = participants(4)
            val sm = KahrobaStateMachine(
                config = KahrobaRulesConfig(variant = KahrobaVariant.CITIES_OF_KAHROBA),
                initialParticipants = ps,
                matchSeed = byteArrayOf(19, 23, 29, 31)
            )
            var turns = 0
            val difficulties = listOf(BotDifficulty.HARD, BotDifficulty.MEDIUM, BotDifficulty.EASY, BotDifficulty.HARD)
            while (sm.state.phase != KahrobaPhase.MATCH_FINISHED && turns < 450) {
                turns++
                val activeId = requireNotNull(sm.state.activePlayerId)
                val seat = sm.state.activeSeatIndex
                val cmd = KahrobaBotAi.chooseNextAction(
                    state = sm.state,
                    botPlayerId = activeId,
                    difficulty = difficulties[seat],
                    rng = Random(turns * 2027L)
                )
                assertNotNull("Expected legal bot move in CITIES at turn $turns", cmd)
                assertTrue("Bot must NEVER blind-reserve deck", cmd !is KahrobaCommand.ReserveDeckTop)
                val outcome = sm.applyCommandForActor(activeId, cmd!!)
                assertTrue("Bot move must be legal: $cmd -> $outcome", outcome is GameTransitionOutcome.Applied)
            }
            assertEquals("Full 4-bot CITIES match should finish cleanly", KahrobaPhase.MATCH_FINISHED, sm.state.phase)
            assertEquals(4, sm.state.standings.size)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }
}
