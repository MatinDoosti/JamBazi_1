package com.example.game.hokm

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HokmBotAiTest {

    private class DeterministicRandom(private var seed: Long) : SecurityRandom {
        override fun nextBytes(size: Int): ByteArray {
            val out = ByteArray(size)
            for (i in 0 until size) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                out[i] = ((seed ushr 24) and 0xFFL).toByte()
            }
            return out
        }
    }

    private fun entry(slot: Int, code: String): HokmLocalCardEntry = HokmLocalCardEntry(
        slotRef = DeckSlotRef(1, slot),
        card = StandardPlayingCard.fromCode(code),
        salt = ByteArray(16) { slot.toByte() }
    )

    private fun simulateFullBotMatch(playerCount: Int, targetMatchPoints: Int, seedOffset: Long) {
        val roomId = RoomId("room-hokm-bot-$playerCount")
        val sealer = HpkeHiddenStateSealerHook()
        val players = (1..playerCount).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("bot-$idx"),
                displayName = "ربات $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = players.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )
        val sm = HokmStateMachine(
            HokmConfig(targetMatchPoints = targetMatchPoints),
            players,
            ByteArray(16) { (it + seedOffset).toByte() }
        )

        var dealerCache: Map<DeckSlotRef, SecretCardSlotEntry>? = null
        var seq = 0
        var guard = 0
        while (sm.state.phase != HokmPhase.MATCH_FINISHED) {
            check(guard++ < 3_000) { "Bot match loop exceeded guard for $playerCount players" }
            val state = sm.state
            when (state.phase) {
                HokmPhase.HAND_DEAL_PENDING -> {
                    val dealer = state.seatOrder.first()
                    val deal = HokmDealGenerator.generateAndSealHandDeal(
                        roomId = roomId,
                        matchId = state.matchId,
                        handIndex = state.handIndex,
                        seatOrder = state.seatOrder,
                        dealerPlayerId = dealer,
                        hakemPlayerId = state.hakemPlayerId!!,
                        verifiedHpkeKeys = pubKeys,
                        nowLogicalMs = 1_000L + seq,
                        sealerHook = sealer,
                        random = DeterministicRandom(1000L + seedOffset + state.handIndex)
                    ).getOrThrow()
                    dealerCache = deal.dealerBundle.entries.associateBy { it.slotRef }
                    assertTrue(sm.applyCommand(ctx, ActionId("a-${seq++}"), deal.command) is GameTransitionOutcome.Applied)
                }
                HokmPhase.TRUMP_SELECTION -> {
                    val hakem = state.hakemPlayerId!!
                    val hand5 = HokmDealGenerator.openLocalHand(roomId, state, hakem, keys.getValue(hakem), sealer).getOrThrow().cards
                    assertEquals(5, hand5.size)
                    val trump = HokmBotAi.chooseTrumpSuit(hand5.map { it.card })
                    assertTrue(
                        sm.applyCommand(ctx, ActionId("a-${seq++}"), HokmCommand.SelectTrumpSuit(hakem, trump, 1_500L + seq))
                            is GameTransitionOutcome.Applied
                    )
                }
                HokmPhase.REMAINING_DEAL_PENDING -> {
                    val rem = HokmDealGenerator.sealRemainingDeal(
                        roomId = roomId,
                        matchState = state,
                        entriesBySlotRef = dealerCache!!,
                        verifiedHpkeKeys = pubKeys,
                        nowLogicalMs = 2_000L + seq,
                        sealerHook = sealer
                    ).getOrThrow()
                    assertTrue(sm.applyCommand(ctx, ActionId("a-${seq++}"), rem) is GameTransitionOutcome.Applied)
                }
                HokmPhase.PLAYING -> {
                    val turn = state.currentTurnPlayerId!!
                    val hand = HokmDealGenerator.openLocalHand(roomId, state, turn, keys.getValue(turn), sealer).getOrThrow().cards
                    val chosen = HokmBotAi.chooseCard(state, turn, hand)
                    assertNotNull("Bot $turn failed to pick a card with ${hand.size} cards", chosen)
                    assertTrue(
                        HokmRules.isCardLegalToPlay(chosen!!.card, hand.map { it.card }, state.currentTrick)
                    )
                    assertTrue(
                        sm.applyCommand(ctx, ActionId("a-${seq++}"), HokmCommand.PlayCard(turn, chosen.toSecretEntry(), 3_000L + seq))
                            is GameTransitionOutcome.Applied
                    )
                }
                HokmPhase.HAND_RESULTS -> {
                    assertTrue(
                        sm.applyCommand(ctx, ActionId("a-${seq++}"), HokmCommand.AdvanceToNextHand(state.seatOrder.first(), state.handIndex, 4_000L + seq))
                            is GameTransitionOutcome.Applied
                    )
                }
                HokmPhase.MATCH_FINISHED -> break
            }
        }

        assertEquals(HokmPhase.MATCH_FINISHED, sm.state.phase)
        assertTrue(sm.finalStandings.first().totalScore >= targetMatchPoints)
    }

    @Test
    fun chooseTrumpSuit_prefersStrongLongestSuit() {
        val hand5 = listOf("S_A", "S_K", "S_7", "H_A", "D_2").map { StandardPlayingCard.fromCode(it) }
        assertEquals(PlayingSuit.SPADES, HokmBotAi.chooseTrumpSuit(hand5))

        val heartsHand = listOf("H_K", "H_Q", "H_10", "C_A", "S_4").map { StandardPlayingCard.fromCode(it) }
        assertEquals(PlayingSuit.HEARTS, HokmBotAi.chooseTrumpSuit(heartsHand))
    }

    @Test
    fun chooseCard_partnerAwareness_ducksWhenPartnerIsSafelyWinning() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val state = HokmMatchState(
            matchId = "m-bot-partner",
            config = HokmConfig(),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = mapOf(
                p1 to HokmTeamId.TEAM_A,
                p2 to HokmTeamId.TEAM_B,
                p3 to HokmTeamId.TEAM_A,
                p4 to HokmTeamId.TEAM_B
            ),
            trumpSuit = PlayingSuit.SPADES,
            currentTrick = listOf(
                HokmPlayedCard(p1, DeckSlotRef(1, 0), StandardPlayingCard.fromCode("H_A")), // partner p1 wins with H_A
                HokmPlayedCard(p2, DeckSlotRef(1, 1), StandardPlayingCard.fromCode("H_4"))
            ),
            currentTurnPlayerId = p3
        )
        // p3 has no Hearts, holds S_K (trump), D_K, and D_3 -> must duck with D_3 instead of trumping partner's Ace!
        val hand = listOf(
            entry(10, "S_K"),
            entry(11, "D_K"),
            entry(12, "D_3")
        )
        val picked = HokmBotAi.chooseCard(state, p3, hand)!!
        assertEquals(StandardPlayingCard.fromCode("D_3"), picked.card)
    }

    @Test
    fun chooseCard_playsCheapestWinningCard_andCheapestTrumpWhenVoid() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val state = HokmMatchState(
            matchId = "m-bot-contest",
            config = HokmConfig(),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = mapOf(
                p1 to HokmTeamId.TEAM_A,
                p2 to HokmTeamId.TEAM_B,
                p3 to HokmTeamId.TEAM_A,
                p4 to HokmTeamId.TEAM_B
            ),
            trumpSuit = PlayingSuit.SPADES,
            currentTrick = listOf(
                HokmPlayedCard(p1, DeckSlotRef(1, 0), StandardPlayingCard.fromCode("D_J"))
            ),
            currentTurnPlayerId = p2
        )

        // Following suit: holds D_2, D_Q, D_A -> picks cheapest beater D_Q (saving D_A)
        val followHand = listOf(entry(5, "D_2"), entry(6, "D_Q"), entry(7, "D_A"))
        assertEquals(StandardPlayingCard.fromCode("D_Q"), HokmBotAi.chooseCard(state, p2, followHand)!!.card)

        // Void in Diamonds: holds S_3, S_A, C_2 -> cuts with cheapest winning trump S_3 (saving S_A)
        val trumpHand = listOf(entry(5, "S_3"), entry(6, "S_A"), entry(7, "C_2"))
        assertEquals(StandardPlayingCard.fromCode("S_3"), HokmBotAi.chooseCard(state, p2, trumpHand)!!.card)
    }

    @Test
    fun fullBotMatches_2P_3P_and_4P_alwaysCompleteWithOnlyLegalMoves() {
        simulateFullBotMatch(playerCount = 2, targetMatchPoints = 3, seedOffset = 10L)
        simulateFullBotMatch(playerCount = 3, targetMatchPoints = 3, seedOffset = 20L)
        simulateFullBotMatch(playerCount = 4, targetMatchPoints = 3, seedOffset = 30L)
    }

    @Test
    fun chooseCard_mediumDifficulty_neverSabotagesPartnerWinningTrick() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val teams = mapOf(
            p1 to HokmTeamId.TEAM_A,
            p2 to HokmTeamId.TEAM_B,
            p3 to HokmTeamId.TEAM_A,
            p4 to HokmTeamId.TEAM_B
        )
        // Partner p1 leads Ace of Hearts, p2 plays low Heart; bot p3 is void in Hearts with S_A (trump) and D_K, D_3.
        val hand = listOf(entry(10, "S_A"), entry(11, "D_K"), entry(12, "D_3"))
        for (turn in 0..40) {
            val state = HokmMatchState(
                matchId = "m-med-partner-$turn",
                config = HokmConfig(),
                handIndex = 1 + (turn % 5),
                phase = HokmPhase.PLAYING,
                seatOrder = listOf(p1, p2, p3, p4),
                activePlayerIds = setOf(p1, p2, p3, p4),
                teamAssignmentsByPlayer = teams,
                trumpSuit = PlayingSuit.SPADES,
                currentTrick = listOf(
                    HokmPlayedCard(p1, DeckSlotRef(1, 0), StandardPlayingCard.fromCode("H_A")),
                    HokmPlayedCard(p2, DeckSlotRef(1, 1), StandardPlayingCard.fromCode("H_4"))
                ),
                currentTurnPlayerId = p3
            )
            val picked = HokmBotAi.chooseCard(state, p3, hand, difficulty = BotDifficulty.MEDIUM)!!
            assertEquals(
                "MEDIUM bot must never trump or waste high card on partner's winning Ace (turn=$turn)",
                StandardPlayingCard.fromCode("D_3"),
                picked.card
            )
        }

        // Last seat to act where partner p1 is winning with a modest H_7: MEDIUM must still duck with D_3.
        val lastSeatHand = listOf(entry(20, "S_2"), entry(21, "C_K"), entry(22, "D_3"))
        for (turn in 0..40) {
            val state = HokmMatchState(
                matchId = "m-med-lastseat-$turn",
                config = HokmConfig(),
                handIndex = 1 + (turn % 7),
                phase = HokmPhase.PLAYING,
                seatOrder = listOf(p1, p2, p4, p3),
                activePlayerIds = setOf(p1, p2, p3, p4),
                teamAssignmentsByPlayer = teams,
                trumpSuit = PlayingSuit.SPADES,
                currentTrick = listOf(
                    HokmPlayedCard(p1, DeckSlotRef(1, 0), StandardPlayingCard.fromCode("H_7")),
                    HokmPlayedCard(p2, DeckSlotRef(1, 1), StandardPlayingCard.fromCode("H_3")),
                    HokmPlayedCard(p4, DeckSlotRef(1, 2), StandardPlayingCard.fromCode("H_5"))
                ),
                currentTurnPlayerId = p3
            )
            val picked = HokmBotAi.chooseCard(state, p3, lastSeatHand, difficulty = BotDifficulty.MEDIUM)!!
            assertEquals(
                "MEDIUM bot must never sabotage partner's winning last-seat trick (turn=$turn)",
                StandardPlayingCard.fromCode("D_3"),
                picked.card
            )
        }
    }

    @Test
    fun chooseCard_hardRecognizesPromotedBossFromCompletedTricks() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val teams = mapOf(
            p1 to HokmTeamId.TEAM_A,
            p2 to HokmTeamId.TEAM_B,
            p3 to HokmTeamId.TEAM_A,
            p4 to HokmTeamId.TEAM_B
        )
        // Ace and King of Hearts already fell in completed tricks -> H_Q is now a guaranteed boss!
        val priorTrick = HokmCompletedTrick(
            trickNumber = 1,
            cards = listOf(
                HokmPlayedCard(p2, DeckSlotRef(1, 0), StandardPlayingCard.fromCode("H_A")),
                HokmPlayedCard(p3, DeckSlotRef(1, 1), StandardPlayingCard.fromCode("H_K")),
                HokmPlayedCard(p4, DeckSlotRef(1, 2), StandardPlayingCard.fromCode("H_4")),
                HokmPlayedCard(p1, DeckSlotRef(1, 3), StandardPlayingCard.fromCode("H_2"))
            ),
            leadSuit = PlayingSuit.HEARTS,
            winnerPlayerId = p2,
            winningCard = StandardPlayingCard.fromCode("H_A"),
            turnCounterAtCompletion = 4
        )
        val state = HokmMatchState(
            matchId = "m-hard-boss",
            config = HokmConfig(),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = teams,
            trumpSuit = PlayingSuit.SPADES,
            completedTricksCount = 1,
            completedTricks = listOf(priorTrick),
            currentTrick = emptyList(),
            currentTurnPlayerId = p1
        )
        // Holds promoted boss H_Q (no opponent void in Hearts) plus weak C_3 and D_4
        val hand = listOf(entry(10, "H_Q"), entry(11, "C_3"), entry(12, "D_4"))
        val picked = HokmBotAi.chooseCard(state, p1, hand, difficulty = BotDifficulty.HARD)!!
        assertEquals(StandardPlayingCard.fromCode("H_Q"), picked.card)
    }

    @Test
    fun chooseCard_hardAvoidsLeadingOpponentInferredVoidSuitFromCompletedTricks() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val teams = mapOf(
            p1 to HokmTeamId.TEAM_A,
            p2 to HokmTeamId.TEAM_B,
            p3 to HokmTeamId.TEAM_A,
            p4 to HokmTeamId.TEAM_B
        )
        // Opponent p2 discarded a Diamond when Hearts were led -> p2 is inferred void in Hearts
        val priorTrick = HokmCompletedTrick(
            trickNumber = 1,
            cards = listOf(
                HokmPlayedCard(p1, DeckSlotRef(1, 0), StandardPlayingCard.fromCode("H_5")),
                HokmPlayedCard(p2, DeckSlotRef(1, 1), StandardPlayingCard.fromCode("D_3")),
                HokmPlayedCard(p3, DeckSlotRef(1, 2), StandardPlayingCard.fromCode("H_8")),
                HokmPlayedCard(p4, DeckSlotRef(1, 3), StandardPlayingCard.fromCode("H_6"))
            ),
            leadSuit = PlayingSuit.HEARTS,
            winnerPlayerId = p3,
            winningCard = StandardPlayingCard.fromCode("H_8"),
            turnCounterAtCompletion = 4
        )
        val state = HokmMatchState(
            matchId = "m-hard-void",
            config = HokmConfig(),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = teams,
            trumpSuit = PlayingSuit.SPADES,
            completedTricksCount = 1,
            completedTricks = listOf(priorTrick),
            voidSuitsByPlayer = emptyMap(), // Deliberately empty to verify inference from completedTricks
            currentTrick = emptyList(),
            currentTurnPlayerId = p1
        )
        // Even with H_A (shortest suit), p2 is inferred void in Hearts so HARD must avoid leading Hearts and play C_5
        val hand = listOf(entry(10, "H_A"), entry(11, "C_5"), entry(12, "C_8"))
        val picked = HokmBotAi.chooseCard(state, p1, hand, difficulty = BotDifficulty.HARD)!!
        assertEquals(StandardPlayingCard.fromCode("C_5"), picked.card)
    }

    @Test
    fun stateMachine_recordsCompletedTricksPerHandAndClearsOnAdvance() {
        val roomId = RoomId("room-hokm-history")
        val sealer = HpkeHiddenStateSealerHook()
        val players = (1..4).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = players.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )
        val sm = HokmStateMachine(HokmConfig(targetMatchPoints = 3), players, ByteArray(16) { 9 })
        val deal = HokmDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = sm.state.seatOrder,
            dealerPlayerId = sm.state.seatOrder.first(),
            hakemPlayerId = sm.state.hakemPlayerId!!,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(42L)
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("h1-deal"), deal.command) is GameTransitionOutcome.Applied)
        val hakem = sm.state.hakemPlayerId!!
        val hand5 = HokmDealGenerator.openLocalHand(roomId, sm.state, hakem, keys.getValue(hakem), sealer).getOrThrow().cards
        val trump = HokmBotAi.chooseTrumpSuit(hand5.map { it.card })
        assertTrue(sm.applyCommand(ctx, ActionId("h1-trump"), HokmCommand.SelectTrumpSuit(hakem, trump, 1_100L)) is GameTransitionOutcome.Applied)
        val rem = HokmDealGenerator.sealRemainingDeal(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = deal.dealerBundle.entries.associateBy { it.slotRef },
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_200L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("h1-rem"), rem) is GameTransitionOutcome.Applied)
        assertTrue(sm.state.completedTricks.isEmpty())

        repeat(4) { step ->
            val turn = sm.state.currentTurnPlayerId!!
            val hand = HokmDealGenerator.openLocalHand(roomId, sm.state, turn, keys.getValue(turn), sealer).getOrThrow().cards
            val chosen = HokmBotAi.chooseCard(sm.state, turn, hand, BotDifficulty.HARD)!!
            assertTrue(
                sm.applyCommand(ctx, ActionId("h1-play-$step"), HokmCommand.PlayCard(turn, chosen.toSecretEntry(), 2_000L + step))
                    is GameTransitionOutcome.Applied
            )
        }
        assertEquals(1, sm.state.completedTricksCount)
        assertEquals(1, sm.state.completedTricks.size)
        assertEquals(4, sm.state.completedTricks.first().cards.size)
    }
}
