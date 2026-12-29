package com.example.game.kahroba

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.ui.passandplay.PassAndPlayKahrobaRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KahrobaRulesEngineTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    @Test
    fun initialTokenSupplyMatches2And3And4PlayerOfficialCounts() {
        val s2 = KahrobaRulesEngine.createInitialState(participants = participants(2), matchSeed = byteArrayOf(1, 2, 3, 4))
        assertEquals(4, s2.bankCount(KahrobaGem.DIAMOND))
        assertEquals(4, s2.bankCount(KahrobaGem.ONYX))
        assertEquals(5, s2.bankCount(KahrobaGem.GOLD))
        assertEquals(3, s2.availableNobles.size)

        val s3 = KahrobaRulesEngine.createInitialState(participants = participants(3), matchSeed = byteArrayOf(1, 2, 3, 4))
        assertEquals(5, s3.bankCount(KahrobaGem.SAPPHIRE))
        assertEquals(5, s3.bankCount(KahrobaGem.GOLD))
        assertEquals(4, s3.availableNobles.size)

        val s4 = KahrobaRulesEngine.createInitialState(participants = participants(4), matchSeed = byteArrayOf(1, 2, 3, 4))
        assertEquals(7, s4.bankCount(KahrobaGem.RUBY))
        assertEquals(5, s4.bankCount(KahrobaGem.GOLD))
        assertEquals(5, s4.availableNobles.size)

        // Cities variant deals 3 cities and 0 nobles
        val sc = KahrobaRulesEngine.createInitialState(
            config = KahrobaRulesConfig(variant = KahrobaVariant.CITIES_OF_KAHROBA),
            participants = participants(3),
            matchSeed = byteArrayOf(5, 6, 7, 8)
        )
        assertEquals(3, sc.availableCities.size)
        assertTrue(sc.availableNobles.isEmpty())
    }

    @Test
    fun takeThreeDifferentAndTakeTwoSameEnforceBankRules() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val p2 = ps[1].playerId
        val sm = KahrobaStateMachine(initialParticipants = ps, matchSeed = byteArrayOf(10, 20, 30, 40))

        // Reject taking only 2 when 5 colors available
        val badDiff = sm.applyCommandForActor(
            p1,
            KahrobaCommand.TakeDifferentGems(setOf(KahrobaGem.DIAMOND, KahrobaGem.RUBY))
        )
        assertTrue(badDiff is GameTransitionOutcome.Rejected)

        // Reject taking GOLD
        val badGold = sm.applyCommandForActor(
            p1,
            KahrobaCommand.TakeDifferentGems(setOf(KahrobaGem.DIAMOND, KahrobaGem.RUBY, KahrobaGem.GOLD))
        )
        assertTrue(badGold is GameTransitionOutcome.Rejected)

        // Legal Take 2 Same at bank == 4
        assertEquals(4, sm.state.bankCount(KahrobaGem.EMERALD))
        val okTwo = sm.applyCommandForActor(p1, KahrobaCommand.TakeTwoSameGem(KahrobaGem.EMERALD))
        assertTrue(okTwo is GameTransitionOutcome.Applied)
        assertEquals(2, sm.state.bankCount(KahrobaGem.EMERALD))
        assertEquals(2, sm.state.playerState(p1)?.tokenCount(KahrobaGem.EMERALD))

        // Reject Take 2 Same when bank < 4 (now EMERALD == 2)
        val badTwo = sm.applyCommandForActor(p2, KahrobaCommand.TakeTwoSameGem(KahrobaGem.EMERALD))
        assertTrue(badTwo is GameTransitionOutcome.Rejected)

        // Legal Take 3 Different
        val okDiff = sm.applyCommandForActor(
            p2,
            KahrobaCommand.TakeDifferentGems(setOf(KahrobaGem.DIAMOND, KahrobaGem.EMERALD, KahrobaGem.RUBY))
        )
        assertTrue(okDiff is GameTransitionOutcome.Applied)
        assertEquals(1, sm.state.bankCount(KahrobaGem.EMERALD))
    }

    @Test
    fun reserveEnforces3CardLimitAndRejectsBlindDeckReserveAcrossAllVariants() {
        for (variant in listOf(
            KahrobaVariant.MARKET_EXHAUSTION,
            KahrobaVariant.CLASSIC_15,
            KahrobaVariant.CITIES_OF_KAHROBA
        )) {
            val ps = participants(2)
            val p1 = ps[0].playerId
            val p2 = ps[1].playerId
            val sm = KahrobaStateMachine(
                config = KahrobaRulesConfig(variant = variant),
                initialParticipants = ps,
                matchSeed = byteArrayOf(7, 7, 7, 7)
            )
            val blindRejected = sm.applyCommandForActor(p1, KahrobaCommand.ReserveDeckTop(tier = 1))
            assertTrue("Blind deck reserve must be rejected in $variant", blindRejected is GameTransitionOutcome.Rejected)
            assertEquals(p1, sm.state.activePlayerId)
            assertEquals(KahrobaConstants.GOLD_TOKEN_SUPPLY, sm.state.bankCount(KahrobaGem.GOLD))

            repeat(3) { idx ->
                val r1 = sm.applyCommandForActor(p1, KahrobaCommand.ReserveBoardCard(tier = 1, slot = idx))
                assertTrue(r1 is GameTransitionOutcome.Applied)
                val r2 = sm.applyCommandForActor(p2, KahrobaCommand.ReserveBoardCard(tier = 2, slot = idx))
                assertTrue(r2 is GameTransitionOutcome.Applied)
            }
            assertEquals(3, sm.state.playerState(p1)?.reservedCards?.size)
            assertEquals(3, sm.state.playerState(p1)?.tokenCount(KahrobaGem.GOLD))
            assertEquals(2, sm.state.playerState(p2)?.tokenCount(KahrobaGem.GOLD))
            assertEquals(0, sm.state.bankCount(KahrobaGem.GOLD))

            // 4th reserve rejected!
            val overflow = sm.applyCommandForActor(p1, KahrobaCommand.ReserveBoardCard(tier = 3, slot = 0))
            assertTrue(overflow is GameTransitionOutcome.Rejected)
        }
    }

    @Test
    fun reservedCardRequiresFullTokenPaymentWithZeroBonusDiscount() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val targetCard = KahrobaCard(
            id = 88,
            tier = 2,
            bonusGem = KahrobaGem.SAPPHIRE,
            prestigePoints = 3,
            cost = mapOf(KahrobaGem.EMERALD to 5),
            artMotif = KahrobaArtMotif.MERCHANT_SHIP
        )
        // Player has 5 permanent EMERALD bonuses (so market card would cost 0!),
        // but only 3 EMERALD tokens and 1 GOLD token -> total 4 < 5 printed cost!
        val emeraldBonuses = List(5) { idx ->
            KahrobaCard(500 + idx, 1, KahrobaGem.EMERALD, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)
        }
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(4, 3, 2, 1))
        val notEnoughTokens = base.players[0].copy(
            purchasedCards = emeraldBonuses,
            reservedCards = listOf(KahrobaReservedCard(targetCard, isBlindReserved = false)),
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(
                KahrobaGem.EMERALD to 3,
                KahrobaGem.GOLD to 1
            )
        )
        val stateFail = base.copy(players = listOf(notEnoughTokens, base.players[1]))
        assertTrue("Market payment with bonuses would be affordable", notEnoughTokens.canAfford(targetCard))
        assertFalse("Reserved payment must ignore permanent bonuses", notEnoughTokens.canAffordReserved(targetCard))
        val rejected = KahrobaRulesEngine.purchaseReservedCard(stateFail, p1, targetCard.id, logicalMs = 1L)
        assertTrue(rejected is KahrobaRulesEngine.TransitionResult.Rejected)

        // Now give 2 GOLD tokens (3 EMERALD + 2 GOLD = 5 full printed cost) -> SUCCEEDS and deducts exact tokens!
        val enoughTokens = notEnoughTokens.copy(
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(
                KahrobaGem.EMERALD to 3,
                KahrobaGem.GOLD to 2
            )
        )
        val stateOk = base.copy(players = listOf(enoughTokens, base.players[1]))
        val ok = KahrobaRulesEngine.purchaseReservedCard(stateOk, p1, targetCard.id, logicalMs = 2L)
            as KahrobaRulesEngine.TransitionResult.Ok
        val afterP1 = ok.newState.playerState(p1)!!
        assertEquals(0, afterP1.reservedCards.size)
        assertEquals(0, afterP1.tokenCount(KahrobaGem.EMERALD))
        assertEquals(0, afterP1.tokenCount(KahrobaGem.GOLD))
        assertEquals(base.bankCount(KahrobaGem.EMERALD) + 3, ok.newState.bankCount(KahrobaGem.EMERALD))
        assertEquals(base.bankCount(KahrobaGem.GOLD) + 2, ok.newState.bankCount(KahrobaGem.GOLD))
        assertEquals(3, afterP1.prestigePoints)
    }

    @Test
    fun unboughtReservedCardDeductsPrestigePenaltyAcrossAllVariants() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val p2 = ps[1].playerId
        val unboughtHigh = KahrobaCard(77, 3, KahrobaGem.ONYX, 5, mapOf(KahrobaGem.DIAMOND to 7), KahrobaArtMotif.ROYAL_PALACE)

        for (variant in listOf(
            KahrobaVariant.MARKET_EXHAUSTION,
            KahrobaVariant.CLASSIC_15,
            KahrobaVariant.CITIES_OF_KAHROBA
        )) {
            val base = KahrobaRulesEngine.createInitialState(
                config = KahrobaRulesConfig(variant = variant),
                participants = ps,
                matchSeed = byteArrayOf(1, 1, 2, 3)
            )
            // p1 has 15 pts on board + 5-pt unbought reserved card -> net score = 10!
            val p1State = base.players[0].copy(
                purchasedCards = List(3) { KahrobaCard(600 + it, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE) },
                reservedCards = listOf(KahrobaReservedCard(unboughtHigh, isBlindReserved = false))
            )
            // p2 has 12 pts cleanly -> net score = 12 -> beats p1 (10)!
            val p2State = base.players[1].copy(
                purchasedCards = List(3) { KahrobaCard(700 + it, 3, KahrobaGem.SAPPHIRE, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE) }
            )
            val standings = KahrobaRulesEngine.buildStandings(listOf(p1State, p2State), usesCities = variant.usesCities)
            assertEquals("In $variant, p2 (12) must beat p1 (15 - 5 = 10)", p2, standings[0].playerId)
            assertEquals(12, standings[0].totalScore)
            assertEquals(p1, standings[1].playerId)
            assertEquals(10, standings[1].totalScore)
        }
    }

    @Test
    fun purchaseUsesPermanentBonusesAndGoldSubstitution() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val targetCard = KahrobaCard(
            id = 99,
            tier = 2,
            bonusGem = KahrobaGem.RUBY,
            prestigePoints = 2,
            cost = mapOf(KahrobaGem.EMERALD to 4, KahrobaGem.DIAMOND to 2),
            artMotif = KahrobaArtMotif.MERCHANT_SHIP
        )
        val bonusCard1 = KahrobaCard(91, 1, KahrobaGem.EMERALD, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)
        val bonusCard2 = KahrobaCard(92, 1, KahrobaGem.EMERALD, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(1, 3, 5, 7))
        val stagedPlayer = base.players[0].copy(
            purchasedCards = listOf(bonusCard1, bonusCard2),
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(
                KahrobaGem.EMERALD to 1, // 2 bonus + 1 token = 3, shortfall 1 -> gold
                KahrobaGem.DIAMOND to 1, // shortfall 1 -> gold
                KahrobaGem.GOLD to 2
            )
        )
        val customBoard = base.boardByTier.toMutableMap().apply {
            put(2, listOf(targetCard, null, null, null))
        }
        val customState = base.copy(
            players = listOf(stagedPlayer, base.players[1]),
            boardByTier = customBoard
        )
        val res = KahrobaRulesEngine.purchaseBoardCard(customState, p1, tier = 2, slot = 0, logicalMs = 1L)
        assertTrue(res is KahrobaRulesEngine.TransitionResult.Ok)
        val after = (res as KahrobaRulesEngine.TransitionResult.Ok).newState
        val afterP1 = after.playerState(p1)!!
        assertEquals(2, afterP1.prestigePoints)
        assertEquals(0, afterP1.tokenCount(KahrobaGem.GOLD))
        assertEquals(0, afterP1.tokenCount(KahrobaGem.EMERALD))
        assertEquals(0, afterP1.tokenCount(KahrobaGem.DIAMOND))
        assertEquals(base.bankCount(KahrobaGem.GOLD) + 2, after.bankCount(KahrobaGem.GOLD))
    }

    @Test
    fun discardEnforces10TokenLimit() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(2, 4, 6, 8))
        val playerWith9 = base.players[0].copy(
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(
                KahrobaGem.DIAMOND to 3,
                KahrobaGem.SAPPHIRE to 3,
                KahrobaGem.EMERALD to 3
            )
        )
        val st = base.copy(players = listOf(playerWith9, base.players[1]))
        val taken = KahrobaRulesEngine.takeDifferentGems(
            st,
            p1,
            setOf(KahrobaGem.DIAMOND, KahrobaGem.SAPPHIRE, KahrobaGem.RUBY),
            logicalMs = 1L
        ) as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(KahrobaSubPhase.DISCARD_TOKENS, taken.newState.subPhase)
        assertEquals(p1, taken.newState.activePlayerId)
        assertEquals(12, taken.newState.playerState(p1)?.totalTokens)

        // Returning only 1 must fail
        val badDiscard = KahrobaRulesEngine.discardTokens(
            taken.newState,
            p1,
            mapOf(KahrobaGem.RUBY to 1),
            logicalMs = 2L
        )
        assertTrue(badDiscard is KahrobaRulesEngine.TransitionResult.Rejected)

        // Returning 2 passes turn cleanly
        val okDiscard = KahrobaRulesEngine.discardTokens(
            taken.newState,
            p1,
            mapOf(KahrobaGem.DIAMOND to 1, KahrobaGem.SAPPHIRE to 1),
            logicalMs = 2L
        ) as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(10, okDiscard.newState.playerState(p1)?.totalTokens)
        assertEquals(KahrobaSubPhase.NORMAL_TURN, okDiscard.newState.subPhase)
        assertEquals(ps[1].playerId, okDiscard.newState.activePlayerId)
    }

    @Test
    fun nobleIsNeverAutoAwardedWorksOutOfTurnAndCapsAtOnePerPlayer() {
        val ps = participants(2)
        val p1 = ps[0].playerId
        val p2 = ps[1].playerId
        val nobleA = KahrobaDeckCatalog.allNobles[0] // 4W + 4B
        val nobleB = KahrobaDeckCatalog.allNobles[1] // 4B + 4G

        val p1Cards = buildList {
            repeat(4) { add(KahrobaCard(200 + it, 1, KahrobaGem.DIAMOND, 3, emptyMap(), KahrobaArtMotif.MINE_LANTERN)) } // 12 pts
            repeat(4) { add(KahrobaCard(210 + it, 1, KahrobaGem.SAPPHIRE, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)) }
            repeat(3) { add(KahrobaCard(220 + it, 1, KahrobaGem.EMERALD, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)) }
        }
        val winningCard = KahrobaCard(299, 1, KahrobaGem.EMERALD, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN) // Unlocks both nobleA & nobleB!
        // Player 2 has 15 pts with ONLY 3 cards (wins tie-breaker against Player 1 with 15 pts & 12 cards!)
        val p2Cards = listOf(
            KahrobaCard(301, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE),
            KahrobaCard(302, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE),
            KahrobaCard(303, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE)
        )

        val base = KahrobaRulesEngine.createInitialState(
            config = KahrobaRulesConfig(variant = KahrobaVariant.CLASSIC_15),
            participants = ps,
            matchSeed = byteArrayOf(9, 8, 7, 6)
        )
        val staged = base.copy(
            players = listOf(
                base.players[0].copy(purchasedCards = p1Cards),
                base.players[1].copy(purchasedCards = p2Cards)
            ),
            availableNobles = listOf(nobleA, nobleB),
            boardByTier = base.boardByTier.toMutableMap().apply {
                put(1, listOf(winningCard, null, null, null))
            }
        )

        // Buying card does NOT auto-award a noble and does NOT block turn on CHOOSE_NOBLE
        val buyRes = KahrobaRulesEngine.purchaseBoardCard(staged, p1, tier = 1, slot = 0, logicalMs = 1L)
            as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(KahrobaSubPhase.NORMAL_TURN, buyRes.newState.subPhase)
        assertEquals(0, buyRes.newState.playerState(p1)?.visitedNobles?.size)
        assertEquals(p2, buyRes.newState.activePlayerId) // Turn passed cleanly to p2!

        // Player 1 can claim nobleA OUT-OF-TURN during p2's turn without advancing turn!
        val pickRes = KahrobaRulesEngine.selectNoble(buyRes.newState, p1, nobleA.id, logicalMs = 2L)
            as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(1, pickRes.newState.playerState(p1)?.visitedNobles?.size)
        assertEquals(15, pickRes.newState.playerState(p1)?.prestigePoints)
        assertEquals(1, pickRes.newState.availableNobles.size)
        assertEquals(p2, pickRes.newState.activePlayerId) // Active turn NOT interrupted!

        // Attempting to claim a 2nd noble MUST be rejected (strict 1-Noble cap!)
        val secondRejected = KahrobaRulesEngine.selectNoble(pickRes.newState, p1, nobleB.id, logicalMs = 3L)
        assertTrue(secondRejected is KahrobaRulesEngine.TransitionResult.Rejected)

        // Standings tie-break: both 15 pts, p2 has 3 cards vs p1's 12 cards -> p2 ranks #1!
        val standings = KahrobaRulesEngine.buildStandings(pickRes.newState.players, usesCities = false)
        assertEquals(p2, standings[0].playerId)
        assertEquals(p1, standings[1].playerId)
        assertEquals(1, standings[0].rank)
        assertEquals(2, standings[1].rank)
        assertNull(pickRes.newState.eligibleNobleIds.firstOrNull())
    }

    @Test
    fun marketExhaustionIsDefaultDoesNotEndAt15AndEndsWhenCenterMarketEmpty() {
        assertEquals(KahrobaVariant.MARKET_EXHAUSTION, KahrobaRulesConfig().variant)
        val ps = participants(2)
        val p1 = ps[0].playerId
        val p2 = ps[1].playerId

        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(3, 5, 7, 9))
        assertEquals(KahrobaVariant.MARKET_EXHAUSTION, base.variant)
        assertEquals(90, base.remainingCenterCardsCount)

        // Give p1 14 pts, and leave only 1 card in the entire center market (worth 3 pts -> 17 pts!)
        val highCardsP1 = listOf(
            KahrobaCard(301, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE),
            KahrobaCard(302, 3, KahrobaGem.RUBY, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE),
            KahrobaCard(303, 3, KahrobaGem.RUBY, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE)
        )
        val penultimateCard = KahrobaCard(401, 2, KahrobaGem.DIAMOND, 2, emptyMap(), KahrobaArtMotif.MERCHANT_SHIP)
        val lastCard = KahrobaCard(402, 1, KahrobaGem.EMERALD, 1, emptyMap(), KahrobaArtMotif.MINE_LANTERN)

        val staged = base.copy(
            players = listOf(
                base.players[0].copy(purchasedCards = highCardsP1),
                base.players[1].copy(purchasedCards = listOf(KahrobaCard(304, 3, KahrobaGem.DIAMOND, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE)))
            ),
            boardByTier = mapOf(
                1 to listOf(lastCard, null, null, null),
                2 to listOf(penultimateCard, null, null, null),
                3 to listOf(null, null, null, null)
            ),
            decksByTier = mapOf(1 to emptyList(), 2 to emptyList(), 3 to emptyList()),
            deckCountsByTier = mapOf(1 to 0, 2 to 0, 3 to 0)
        )
        assertEquals(2, staged.remainingCenterCardsCount)

        // p1 buys penultimateCard -> reaches 16 pts, BUT 1 center card remains so finalRound MUST stay false!
        val afterFirst = KahrobaRulesEngine.purchaseBoardCard(staged, p1, tier = 2, slot = 0, logicalMs = 1L)
            as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(16, afterFirst.newState.playerState(p1)?.prestigePoints)
        assertFalse("MARKET_EXHAUSTION must NOT trigger final round at 15+ pts", afterFirst.newState.isFinalRound)
        assertEquals(KahrobaPhase.PLAYING, afterFirst.newState.phase)

        // p2 buys the very last center card -> 0 center cards left, p2 is last seat -> match ends!
        val afterLast = KahrobaRulesEngine.purchaseBoardCard(afterFirst.newState, p2, tier = 1, slot = 0, logicalMs = 2L)
            as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(0, afterLast.newState.remainingCenterCardsCount)
        assertTrue(afterLast.newState.isCenterMarketExhausted)
        assertEquals(KahrobaPhase.MATCH_FINISHED, afterLast.newState.phase)
        assertEquals(p1, afterLast.newState.winnerPlayerId)
    }

    @Test
    fun standingsTieBreakerFollowsScoreThenCardsThenNoblesThenTokens() {
        val ps = participants(3)
        val n1 = KahrobaDeckCatalog.allNobles[0]
        val base = KahrobaRulesEngine.createInitialState(participants = ps, matchSeed = byteArrayOf(1, 2, 3, 4))
        // All 3 players: 12 pts, 3 cards.
        // p2 has 1 noble & 2 tokens -> rank 1
        // p3 has 0 nobles & 1 token -> rank 2
        // p1 has 0 nobles & 4 tokens -> rank 3
        val p1 = base.players[0].copy(
            purchasedCards = List(3) { KahrobaCard(10 + it, 3, KahrobaGem.DIAMOND, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE) },
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(KahrobaGem.RUBY to 4)
        )
        val p2 = base.players[1].copy(
            purchasedCards = listOf(
                KahrobaCard(20, 3, KahrobaGem.SAPPHIRE, 5, emptyMap(), KahrobaArtMotif.ROYAL_PALACE),
                KahrobaCard(21, 3, KahrobaGem.SAPPHIRE, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE),
                KahrobaCard(22, 1, KahrobaGem.SAPPHIRE, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)
            ),
            visitedNobles = listOf(n1), // +3 = 12 pts
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(KahrobaGem.EMERALD to 2)
        )
        val p3 = base.players[2].copy(
            purchasedCards = List(3) { KahrobaCard(30 + it, 3, KahrobaGem.RUBY, 4, emptyMap(), KahrobaArtMotif.ROYAL_PALACE) },
            tokens = KahrobaRulesEngine.emptyTokenMap() + mapOf(KahrobaGem.ONYX to 1)
        )
        val standings = KahrobaRulesEngine.buildStandings(listOf(p1, p2, p3), usesCities = false)
        assertEquals(ps[1].playerId, standings[0].playerId)
        assertEquals(ps[2].playerId, standings[1].playerId)
        assertEquals(ps[0].playerId, standings[2].playerId)
    }

    @Test
    fun phase102B_selectNobleTriggersFinalRound_leaveHandling_strictActor_andBotClaimsNoble() {
        val ps = participants(3)
        val p1 = ps[0].playerId
        val p2 = ps[1].playerId
        val p3 = ps[2].playerId
        val hostCtx = GameSessionContext(
            roomId = RoomId("room-kahroba-102b"),
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = p1,
            participants = ps.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

        // 1. selectNoble crossing targetPoints triggers final round
        val nobleA = KahrobaDeckCatalog.allNobles[0]
        val base = KahrobaRulesEngine.createInitialState(
            config = KahrobaRulesConfig(variant = KahrobaVariant.CLASSIC_15),
            participants = ps,
            matchSeed = byteArrayOf(11, 22, 33, 44)
        )
        val p1Twelve = base.players[0].copy(
            purchasedCards = buildList {
                repeat(4) { add(KahrobaCard(900 + it, 1, KahrobaGem.DIAMOND, 3, emptyMap(), KahrobaArtMotif.MINE_LANTERN)) }
                repeat(4) { add(KahrobaCard(910 + it, 1, KahrobaGem.SAPPHIRE, 0, emptyMap(), KahrobaArtMotif.MINE_LANTERN)) }
            }
        )
        val stagedNoble = base.copy(
            players = listOf(p1Twelve, base.players[1], base.players[2]),
            availableNobles = listOf(nobleA)
        )
        val nobleRes = KahrobaRulesEngine.selectNoble(stagedNoble, p1, nobleA.id, logicalMs = 5L)
            as KahrobaRulesEngine.TransitionResult.Ok
        assertEquals(15, nobleRes.newState.playerState(p1)?.prestigePoints)
        assertTrue(nobleRes.newState.isFinalRound)
        assertEquals(p1, nobleRes.newState.finalRoundTriggeredByPlayerId)

        // 2. Host check on SelectVariant & strict actor resolution
        val sm = KahrobaStateMachine(
            config = KahrobaRulesConfig(variant = KahrobaVariant.CLASSIC_15),
            initialParticipants = ps,
            matchSeed = byteArrayOf(21, 22, 23, 24)
        )
        assertTrue(
            sm.applyCommand(
                hostCtx,
                ActionId("cmd-1"), // missing -actor:
                KahrobaCommand.SelectVariant(KahrobaVariant.MARKET_EXHAUSTION, 10L)
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                hostCtx,
                ActionId("cmd-actor:outsider|1"), // non-member actor
                KahrobaCommand.SelectVariant(KahrobaVariant.MARKET_EXHAUSTION, 10L)
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                hostCtx,
                ActionId("cmd-actor:${p2.value}|2"), // non-host actor
                KahrobaCommand.SelectVariant(KahrobaVariant.MARKET_EXHAUSTION, 10L)
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                hostCtx,
                ActionId("cmd-actor:${p1.value}|3"),
                KahrobaCommand.SelectVariant(KahrobaVariant.MARKET_EXHAUSTION, 10L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(KahrobaVariant.MARKET_EXHAUSTION, sm.state.variant)

        // 3. onParticipantStatusChanged ignores transient DISCONNECTED and advances/ends on LEFT/KICKED
        assertNull(sm.onParticipantStatusChanged(hostCtx, p1, ParticipantStatus.DISCONNECTED))
        assertEquals(KahrobaPhase.PLAYING, sm.state.phase)
        assertEquals(p1, sm.state.activePlayerId)

        assertTrue(sm.onParticipantStatusChanged(hostCtx, p1, ParticipantStatus.LEFT) is GameTransitionOutcome.Applied)
        assertEquals(KahrobaPhase.PLAYING, sm.state.phase)
        assertEquals(p2, sm.state.activePlayerId)

        assertTrue(sm.onParticipantStatusChanged(hostCtx, p2, ParticipantStatus.KICKED) is GameTransitionOutcome.Applied)
        assertEquals(KahrobaPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(p3, sm.state.winnerPlayerId)

        // 4. Bot claims an earned noble out-of-turn via PassAndPlayKahrobaRunner.stepBotTurnIfReady()
        var botClaimedNoble = false
        for (seedIdx in 1..20) {
            val botPs = participants(2)
            val runner = PassAndPlayKahrobaRunner(
                participantsList = botPs,
                matchSeed = byteArrayOf(seedIdx.toByte(), 5, 9, 13),
                orderedPlayerIds = botPs.map { it.playerId },
                rulesConfig = KahrobaRulesConfig(variant = KahrobaVariant.CLASSIC_15),
                botPlayerIds = botPs.map { it.playerId }.toSet(),
                botDifficulty = BotDifficulty.HARD,
                onOutcome = {}
            )
            var guard = 0
            while (runner.state.phase == KahrobaPhase.PLAYING && guard < 200) {
                if (!runner.stepBotTurnIfReady()) break
                if (runner.state.players.any { it.visitedNobles.isNotEmpty() }) {
                    botClaimedNoble = true
                    break
                }
                guard++
            }
            if (botClaimedNoble) break
        }
        assertTrue("Expected qualifying bot to claim an earned noble via stepBotTurnIfReady()", botClaimedNoble)
    }
}
