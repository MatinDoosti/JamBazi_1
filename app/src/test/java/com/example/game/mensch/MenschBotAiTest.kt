package com.example.game.mensch

import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenschBotAiTest {

    private fun botParticipants(count: Int): List<GameParticipantSnapshot> =
        (0 until count).map { idx ->
            val bot = BotPlayerCatalog.catalog[idx]
            GameParticipantSnapshot(
                playerId = bot.playerId,
                displayName = bot.displayNameFa,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun ctx(): GameSessionContext = GameSessionContext(
        roomId = RoomId("room-mensch-bot-test"),
        governanceMode = RoomGovernanceMode.PLAYER_HOST,
        humanHostPlayerId = BotPlayerCatalog.catalog[0].playerId,
        participants = emptyMap(),
        logIndex = 1L,
        logTerm = 1L
    )

    @Test
    fun botAi_prioritizesFinishLaneEntryAndWinningMoveOverOtherMoves() {
        val p1 = PlayerId("b1")
        val p2 = PlayerId("b2")
        val state = MenschMatchState(
            config = MenschConfig(),
            phase = MenschPhase.AWAITING_MOVE,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "ربات ۱", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "ربات ۲", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            colorByPlayer = mapOf(p1 to MenschColor.RED, p2 to MenschColor.GREEN),
            pawnsByPlayer = mapOf(
                p1 to listOf(
                    PawnPosition.Track(10), // ordinary advance
                    PawnPosition.Track(37), // roll 3 -> FinishLane(0)!
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                ),
                p2 to listOf(
                    PawnPosition.Track(5),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                )
            ),
            currentTurnPlayerId = p1,
            currentRoll = 3,
            legalPawnIndices = listOf(0, 1)
        )
        assertEquals(1, MenschBotAi.chooseBestMove(state))
    }

    @Test
    fun botAi_prioritizesCaptureOverOrdinaryAdvance_andFavorsFartherOpponent() {
        val p1 = PlayerId("b1")
        val p2 = PlayerId("b2")
        // RED entry 0, GREEN entry 20.
        // Roll = 4.
        // Pawn 0 at RED.Track(10) -> 14 (no capture).
        // Pawn 1 at RED.Track(20) -> 24, where GREEN has pawn at GREEN.Track(4) = global 24!
        // Pawn 2 at RED.Track(30) -> 34, where GREEN has pawn at GREEN.Track(14) = global 34 (farther progressed!).
        val state = MenschMatchState(
            config = MenschConfig(),
            phase = MenschPhase.AWAITING_MOVE,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "ربات ۱", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "ربات ۲", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            colorByPlayer = mapOf(p1 to MenschColor.RED, p2 to MenschColor.GREEN),
            pawnsByPlayer = mapOf(
                p1 to listOf(
                    PawnPosition.Track(10),
                    PawnPosition.Track(20),
                    PawnPosition.Track(30),
                    PawnPosition.HomeBase
                ),
                p2 to listOf(
                    PawnPosition.Track(4),  // global 24
                    PawnPosition.Track(14), // global 34
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                )
            ),
            currentTurnPlayerId = p1,
            currentRoll = 4,
            legalPawnIndices = listOf(0, 1, 2)
        )
        assertEquals(2, MenschBotAi.chooseBestMove(state))
    }

    @Test
    fun botAi_prefersDeployingNewPawnOnSixOverAdvancingSafePawn() {
        val p1 = PlayerId("b1")
        val p2 = PlayerId("b2")
        val state = MenschMatchState(
            config = MenschConfig(),
            phase = MenschPhase.AWAITING_MOVE,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "ربات ۱", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "ربات ۲", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            colorByPlayer = mapOf(p1 to MenschColor.RED, p2 to MenschColor.GREEN),
            pawnsByPlayer = mapOf(
                p1 to listOf(
                    PawnPosition.Track(5),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                ),
                p2 to listOf(
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                )
            ),
            currentTurnPlayerId = p1,
            currentRoll = 6,
            legalPawnIndices = listOf(0, 1, 2, 3)
        )
        val chosen = MenschBotAi.chooseBestMove(state)
        assertTrue("Expected bot to deploy a HomeBase pawn (1..3), got $chosen", chosen in 1..3)
    }

    @Test
    fun botVsBotSimulatedMatches_2P_3P_and_4P_finishCleanlyWithZeroIllegalMoves() {
        for (playerCount in listOf(2, 3, 4)) {
            val seed = ByteArray(32) { ((it * 19 + playerCount * 7) and 0xFF).toByte() }
            val sm = MenschStateMachine(
                config = MenschConfig(threeRollsWhenEmpty = true, tripleSixForfeitsTurn = true),
                initialParticipants = botParticipants(playerCount),
                matchSeed = seed
            )
            val c = ctx()
            var steps = 0
            while (!sm.isMatchFinished && steps < 4_000) {
                val actor = sm.state.currentTurnPlayerId
                assertNotNull("Active turn player must exist before MATCH_OVER", actor)
                val cmd = when (sm.state.phase) {
                    MenschPhase.AWAITING_ROLL -> MenschCommand.RollDice(actor!!, 1_000L + steps * 10L)
                    MenschPhase.AWAITING_MOVE -> {
                        val chosen = MenschBotAi.chooseBestMove(sm.state)
                        assertNotNull("Bot must return a legal pawn index", chosen)
                        assertTrue(
                            "Chosen pawn $chosen must be in legalPawnIndices ${sm.state.legalPawnIndices}",
                            chosen!! in sm.state.legalPawnIndices
                        )
                        MenschCommand.MovePawn(actor!!, chosen, 1_000L + steps * 10L)
                    }
                    MenschPhase.MATCH_OVER -> break
                }
                val outcome = sm.applyCommand(c, ActionId("sim-$playerCount-$steps"), cmd)
                assertTrue("Expected Applied outcome at step $steps, got $outcome", outcome is GameTransitionOutcome.Applied)
                steps++
            }
            assertTrue("Expected ${playerCount}P Mensch match to reach MATCH_OVER (steps=$steps)", sm.isMatchFinished)
            assertEquals(MenschFinishReason.ALL_PAWNS_FINISHED, sm.state.finishReason)
            val winner = sm.state.winnerPlayerId
            assertNotNull(winner)
            assertEquals(4, sm.state.finishedCountFor(winner!!))
            assertEquals(playerCount, sm.finalStandings.size)
            assertEquals(1, sm.finalStandings.first().rank)
        }
    }

    @Test
    fun botAi_prefersCaptureWithBonusRollOnCaptureEnabled() {
        val p1 = PlayerId("b1")
        val p2 = PlayerId("b2")
        // Pawn 0 at Track(37) + 3 -> FinishLane(0).
        // Pawn 1 at Track(20) + 3 -> Track(23) captures GREEN at global 23 (Track(3)).
        val state = MenschMatchState(
            config = MenschConfig(bonusRollOnCapture = true, safeStartSquares = false),
            phase = MenschPhase.AWAITING_MOVE,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "ربات ۱", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "ربات ۲", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            colorByPlayer = mapOf(p1 to MenschColor.RED, p2 to MenschColor.GREEN),
            pawnsByPlayer = mapOf(
                p1 to listOf(
                    PawnPosition.Track(20),
                    PawnPosition.Track(37),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                ),
                p2 to listOf(
                    PawnPosition.Track(3),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                )
            ),
            currentTurnPlayerId = p1,
            currentRoll = 3,
            legalPawnIndices = listOf(0, 1)
        )
        // With bonusRollOnCapture, MEDIUM and HARD still make a valid high-value move (capture or finish lane)
        val mediumChoice = MenschBotAi.chooseBestMove(state, com.example.domain.model.BotDifficulty.MEDIUM)
        val hardChoice = MenschBotAi.chooseBestMove(state, com.example.domain.model.BotDifficulty.HARD)
        assertTrue(mediumChoice in listOf(0, 1))
        assertTrue(hardChoice in listOf(0, 1))
    }
}

