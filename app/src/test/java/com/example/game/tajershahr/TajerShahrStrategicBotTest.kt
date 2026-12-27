package com.example.game.tajershahr

import com.example.domain.model.BotDifficulty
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

class TajerShahrStrategicBotTest {

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun baseState(
        playerCount: Int = 2,
        seed: String = "strategic-seed",
        maxRounds: Int = 20,
        startingCash: Int = 1500
    ): TajerShahrState = TajerShahrStateMachine(
        config = TajerRulesConfig(
            startingCash = startingCash,
            maxRounds = maxRounds,
            goSalary = 200,
            matchSeed = seed
        ),
        initialParticipants = participants(playerCount)
    ).state

    private fun updatePlayer(
        state: TajerShahrState,
        playerId: String,
        transform: (TajerPlayerState) -> TajerPlayerState
    ): TajerShahrState = state.copy(
        players = state.players.map { if (it.playerId == playerId) transform(it) else it }
    )

    private fun fillBoardExcept(
        excludedIndices: Set<Int>,
        ownerId: String = "p2",
        level: Int = 0
    ): Map<Int, TajerPropertyOwnership> = TajerShahrBoardAndDecks.boardTiles
        .filter { it.isOwnable && it.index !in excludedIndices }
        .associate { it.index to TajerPropertyOwnership(ownerId = ownerId, level = level) }

    // -------------------------------------------------------------------------
    // 1. Dynamic Safety Cash Reserve & Risk Awareness
    // -------------------------------------------------------------------------

    @Test
    fun dynamicSafetyReserve_scalesWithEnemyRentAheadPhaseAndDifficulty() {
        val cleanEarly = baseState(playerCount = 2)
        val p1Early = cleanEarly.playerById("p1")!!

        val earlyEasy = TajerShahrBotValuation.computeSafetyReserve(
            cleanEarly, p1Early, BotDifficulty.EASY, TajerShahrBotValuation.ReservePurpose.PURCHASE
        )
        val earlyMedium = TajerShahrBotValuation.computeSafetyReserve(
            cleanEarly, p1Early, BotDifficulty.MEDIUM, TajerShahrBotValuation.ReservePurpose.PURCHASE
        )
        val earlyHard = TajerShahrBotValuation.computeSafetyReserve(
            cleanEarly, p1Early, BotDifficulty.HARD, TajerShahrBotValuation.ReservePurpose.PURCHASE
        )

        // Early clean board: Hard spends more aggressively than Easy (smaller reserve)
        assertTrue("Expected Hard early reserve < Easy early reserve ($earlyHard vs $earlyEasy)", earlyHard < earlyEasy)
        assertTrue("Expected Medium early reserve < Easy early reserve ($earlyMedium vs $earlyEasy)", earlyMedium < earlyEasy)

        // Place developed Orange monopoly right ahead of p1 (position 10 -> 16, 18, 19 at level 3)
        val dangerProps = fillBoardExcept(setOf(1, 3)) + mapOf(
            16 to TajerPropertyOwnership("p2", level = 3),
            18 to TajerPropertyOwnership("p2", level = 3),
            19 to TajerPropertyOwnership("p2", level = 3)
        )
        val lateDanger = updatePlayer(cleanEarly.copy(properties = dangerProps), "p1") {
            it.copy(position = 10)
        }
        val p1Danger = lateDanger.playerById("p1")!!

        val dangerHard = TajerShahrBotValuation.computeSafetyReserve(
            lateDanger, p1Danger, BotDifficulty.HARD, TajerShahrBotValuation.ReservePurpose.PURCHASE
        )
        val dangerMedium = TajerShahrBotValuation.computeSafetyReserve(
            lateDanger, p1Danger, BotDifficulty.MEDIUM, TajerShahrBotValuation.ReservePurpose.PURCHASE
        )
        val dangerEasy = TajerShahrBotValuation.computeSafetyReserve(
            lateDanger, p1Danger, BotDifficulty.EASY, TajerShahrBotValuation.ReservePurpose.PURCHASE
        )

        assertTrue("Expected Hard reserve to spike against Orange hotels ($dangerHard vs $earlyHard)", dangerHard > earlyHard + 150)
        assertTrue("Expected Medium reserve to rise in late danger ($dangerMedium vs $earlyMedium)", dangerMedium > earlyMedium + 100)
        assertTrue("Expected Hard reserve > Easy fixed reserve in extreme danger ($dangerHard vs $dangerEasy)", dangerHard > dangerEasy)
        assertEquals("EASY reserve remains flat", earlyEasy, dangerEasy)
    }

    // -------------------------------------------------------------------------
    // 2. Color-Group Valuation, Completion & Blocking Logic
    // -------------------------------------------------------------------------

    @Test
    fun strategicValuation_ranksOrangeAboveBrown_andCompletionAboveBlockAboveStandalone() {
        val state = baseState(playerCount = 2)
        val orangeTile = TajerShahrBoardAndDecks.tileAt(16) // Kashan (180, ORANGE)
        val brownTile = TajerShahrBoardAndDecks.tileAt(1)   // Rasht (60, BROWN)

        assertTrue(
            TajerShahrBotValuation.colorGroupTrafficMultiplier(TajerColorGroup.ORANGE) >
                TajerShahrBotValuation.colorGroupTrafficMultiplier(TajerColorGroup.BROWN)
        )

        // Normalized value per price should favor Orange over Brown for HARD
        val orangeRatio = TajerShahrBot.evaluateTileStrategicValue(state, orangeTile, "p1", BotDifficulty.HARD).toDouble() / orangeTile.price
        val brownRatio = TajerShahrBot.evaluateTileStrategicValue(state, brownTile, "p1", BotDifficulty.HARD).toDouble() / brownTile.price
        assertTrue("Expected Orange ROI ratio > Brown ROI ratio", orangeRatio > brownRatio)

        // Standalone vs Blocking vs Completing on tile 19 (Yazd, ORANGE)
        val yazd = TajerShahrBoardAndDecks.tileAt(19)
        val standalone = TajerShahrBot.evaluateTileStrategicValue(state, yazd, "p1", BotDifficulty.HARD)

        val blockState = state.copy(
            properties = mapOf(
                16 to TajerPropertyOwnership("p2"),
                18 to TajerPropertyOwnership("p2")
            )
        )
        val blocking = TajerShahrBot.evaluateTileStrategicValue(blockState, yazd, "p1", BotDifficulty.HARD)

        val completeState = state.copy(
            properties = mapOf(
                16 to TajerPropertyOwnership("p1"),
                18 to TajerPropertyOwnership("p1")
            )
        )
        val completing = TajerShahrBot.evaluateTileStrategicValue(completeState, yazd, "p1", BotDifficulty.HARD)

        assertTrue("Blocking ($blocking) must beat standalone ($standalone)", blocking > standalone)
        assertTrue("Completing ($completing) must beat blocking ($blocking)", completing > blocking)

        // Station & Utility synergy
        val st25 = TajerShahrBoardAndDecks.tileAt(25)
        val stAlone = TajerShahrBot.evaluateTileStrategicValue(state, st25, "p1", BotDifficulty.HARD)
        val stPair = TajerShahrBot.evaluateTileStrategicValue(
            state.copy(properties = mapOf(5 to TajerPropertyOwnership("p1"), 15 to TajerPropertyOwnership("p1"))),
            st25, "p1", BotDifficulty.HARD
        )
        assertTrue("Station synergy must raise valuation ($stPair vs $stAlone)", stPair > stAlone)

        val util28 = TajerShahrBoardAndDecks.tileAt(28)
        val utilAlone = TajerShahrBot.evaluateTileStrategicValue(state, util28, "p1", BotDifficulty.HARD)
        val utilPair = TajerShahrBot.evaluateTileStrategicValue(
            state.copy(properties = mapOf(12 to TajerPropertyOwnership("p1"))),
            util28, "p1", BotDifficulty.HARD
        )
        assertTrue("Utility pair synergy must raise valuation ($utilPair vs $utilAlone)", utilPair > utilAlone)
    }

    // -------------------------------------------------------------------------
    // 3. Direct Purchases & Smart Auctions
    // -------------------------------------------------------------------------

    @Test
    fun buyAndAuction_hardStretchesForMonopolyAndAvoidsOverpayingLowValueLots() {
        val base = baseState(playerCount = 2)

        // Low cash (210) on Yazd (price 200): completing Orange monopoly -> HARD still buys!
        val buyCompleteState = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_BUY_DECISION,
                pendingBuyTileIndex = 19,
                properties = mapOf(
                    16 to TajerPropertyOwnership("p1"),
                    18 to TajerPropertyOwnership("p1")
                )
            ),
            "p1"
        ) { it.copy(cash = 210, position = 19) }
        assertEquals(TajerShahrCommand.BuyProperty, TajerShahrBot.chooseCommand(buyCompleteState, "p1", BotDifficulty.HARD))

        // Low cash (210) on single utility (tile 12, price 150): cashAfter=60 < reserve+80 -> HARD sends to auction
        val buyUtilTight = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_BUY_DECISION,
                pendingBuyTileIndex = 12,
                properties = emptyMap()
            ),
            "p1"
        ) { it.copy(cash = 210, position = 12) }
        assertEquals(TajerShahrCommand.StartAuction, TajerShahrBot.chooseCommand(buyUtilTight, "p1", BotDifficulty.HARD))

        // Auction anti-overpay: Rasht (tile 1, BROWN, price 60) already at bid 80 -> HARD passes!
        val lowValueAuction = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_AUCTION,
                pendingAuction = TajerAuctionState(
                    tileIndex = 1,
                    currentBid = 80,
                    highestBidderId = "p2",
                    activeBidderIds = listOf("p1", "p2"),
                    currentBidderIndex = 0
                )
            ),
            "p1"
        ) { it.copy(cash = 1000) }
        assertEquals(TajerShahrCommand.PassAuction, TajerShahrBot.chooseCommand(lowValueAuction, "p1", BotDifficulty.HARD))

        // Auction stretch: Yazd (tile 19, ORANGE, price 200) completes HARD monopoly -> bids even above face value (260 -> 285)!
        val monopolyAuction = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_AUCTION,
                properties = mapOf(
                    16 to TajerPropertyOwnership("p1"),
                    18 to TajerPropertyOwnership("p1")
                ),
                pendingAuction = TajerAuctionState(
                    tileIndex = 19,
                    currentBid = 260,
                    highestBidderId = "p2",
                    activeBidderIds = listOf("p1", "p2"),
                    currentBidderIndex = 0
                )
            ),
            "p1"
        ) { it.copy(cash = 1000) }
        val hardBid = TajerShahrBot.chooseCommand(monopolyAuction, "p1", BotDifficulty.HARD)
        assertTrue("Expected HARD to place competitive bid for Orange monopoly, got $hardBid", hardBid is TajerShahrCommand.PlaceAuctionBid)
        assertEquals(TajerShahrCommand.PassAuction, TajerShahrBot.chooseCommand(monopolyAuction, "p1", BotDifficulty.EASY))
    }

    // -------------------------------------------------------------------------
    // 4. Strategic Trading: Evaluation, Proposal & Anti-Spam Cooldown
    // -------------------------------------------------------------------------

    @Test
    fun tradeEvaluation_rejectsGiftingRivalMonopolyAndAcceptsMutuallyBeneficialSwap() {
        val base = baseState(playerCount = 2)

        // p2 holds two Orange tiles (16, 18) and offers just 220 cash for Yazd (19, price 200) -> completes p2's Orange monopoly!
        val giftOffer = base.copy(
            phase = TajerTurnPhase.AWAITING_TRADE_RESPONSE,
            properties = mapOf(
                16 to TajerPropertyOwnership("p2"),
                18 to TajerPropertyOwnership("p2"),
                19 to TajerPropertyOwnership("p1")
            ),
            pendingTrade = TajerTradeOffer(
                proposerId = "p2",
                targetPlayerId = "p1",
                offeredTileIds = emptyList(),
                requestedTileIds = listOf(19),
                offeredCash = 220,
                requestedCash = 0
            )
        )
        assertEquals(TajerShahrCommand.RejectTrade, TajerShahrBot.chooseCommand(giftOffer, "p1", BotDifficulty.HARD))
        assertEquals(TajerShahrCommand.RejectTrade, TajerShahrBot.chooseCommand(giftOffer, "p1", BotDifficulty.MEDIUM))

        // Mutually beneficial monopoly swap: p1 completes Orange (19) and p2 completes Brown (3) + p2 pays 40 cash
        val fairSwap = base.copy(
            phase = TajerTurnPhase.AWAITING_TRADE_RESPONSE,
            properties = mapOf(
                16 to TajerPropertyOwnership("p1"),
                18 to TajerPropertyOwnership("p1"),
                19 to TajerPropertyOwnership("p2"),
                1 to TajerPropertyOwnership("p2"),
                3 to TajerPropertyOwnership("p1")
            ),
            pendingTrade = TajerTradeOffer(
                proposerId = "p2",
                targetPlayerId = "p1",
                offeredTileIds = listOf(19),
                requestedTileIds = listOf(3),
                offeredCash = 40,
                requestedCash = 0
            )
        )
        assertEquals(TajerShahrCommand.AcceptTrade, TajerShahrBot.chooseCommand(fairSwap, "p1", BotDifficulty.HARD))

        // Cash-safety guard: reject paying cash that leaves bot below half safety reserve when NOT completing a monopoly
        val drainCashState = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_TRADE_RESPONSE,
                properties = mapOf(1 to TajerPropertyOwnership("p2")),
                pendingTrade = TajerTradeOffer(
                    proposerId = "p2",
                    targetPlayerId = "p1",
                    offeredTileIds = listOf(1),
                    requestedTileIds = emptyList(),
                    offeredCash = 0,
                    requestedCash = 100
                )
            ),
            "p1"
        ) { it.copy(cash = 110) }
        assertEquals(TajerShahrCommand.RejectTrade, TajerShahrBot.chooseCommand(drainCashState, "p1", BotDifficulty.HARD))
    }

    @Test
    fun tradeProposal_proposesPlausibleOfferWhenOneAway_andRespectsCooldown() {
        val m = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, matchSeed = "ts-propose-test"),
            initialParticipants = participants(2)
        )
        // Build a valid AWAITING_END_TURN state where p1 is 1 tile away from Orange monopoly (owns 16, 18) and has spare tiles
        val readyState = m.state.copy(
            phase = TajerTurnPhase.AWAITING_END_TURN,
            activePlayerIndex = 0,
            turnNumber = 10,
            properties = mapOf(
                16 to TajerPropertyOwnership("p1"),
                18 to TajerPropertyOwnership("p1"),
                19 to TajerPropertyOwnership("p2"),
                5 to TajerPropertyOwnership("p1"),
                1 to TajerPropertyOwnership("p1")
            ),
            players = m.state.players.map {
                if (it.playerId == "p1") it.copy(cash = 1400) else it.copy(cash = 1000)
            }
        )

        // EASY never proactively proposes trades
        assertNull(TajerShahrBotValuation.findBestTradeProposal(readyState, readyState.playerById("p1")!!, BotDifficulty.EASY))

        val hardOffer = TajerShahrBotValuation.findBestTradeProposal(readyState, readyState.playerById("p1")!!, BotDifficulty.HARD)
        assertNotNull("Expected HARD bot to propose a monopoly-completing trade", hardOffer)
        assertEquals("p2", hardOffer!!.targetPlayerId)
        assertEquals(listOf(19), hardOffer.requestedTileIds)

        // Cooldown prevents repeat spam within cooldown window (5 turns for HARD, 8 for MEDIUM)
        val withRecentProposal = readyState.copy(
            turnNumber = 12,
            recentEvents = listOf(
                TajerEventRecord(
                    turnNumber = 10,
                    actorId = "p1",
                    summaryFa = "بازیکن ۱ پیشنهاد معامله به بازیکن ۲ ارسال کرد."
                )
            )
        )
        assertNull(
            "HARD bot must obey 5-turn trade cooldown",
            TajerShahrBotValuation.findBestTradeProposal(withRecentProposal, withRecentProposal.playerById("p1")!!, BotDifficulty.HARD)
        )

        val afterHardCooldown = withRecentProposal.copy(turnNumber = 15)
        assertNotNull(
            "HARD bot can propose again after 5 turns",
            TajerShahrBotValuation.findBestTradeProposal(afterHardCooldown, afterHardCooldown.playerById("p1")!!, BotDifficulty.HARD)
        )
        assertNull(
            "MEDIUM bot must still obey 8-turn trade cooldown at delta=5",
            TajerShahrBotValuation.findBestTradeProposal(afterHardCooldown, afterHardCooldown.playerById("p1")!!, BotDifficulty.MEDIUM)
        )
    }

    // -------------------------------------------------------------------------
    // 5. Optimal Building (3-House ROI Sweet Spot)
    // -------------------------------------------------------------------------

    @Test
    fun buildingStrategy_prioritizesThreeHouseSweetSpotOnOrangeBeforeFourthHouseOnBrown() {
        val state = updatePlayer(
            baseState(playerCount = 2).copy(
                phase = TajerTurnPhase.AWAITING_END_TURN,
                properties = mapOf(
                    // Brown monopoly already at 3 houses
                    1 to TajerPropertyOwnership("p1", level = 3),
                    3 to TajerPropertyOwnership("p1", level = 3),
                    // Orange monopoly at 2 houses
                    16 to TajerPropertyOwnership("p1", level = 2),
                    18 to TajerPropertyOwnership("p1", level = 2),
                    19 to TajerPropertyOwnership("p1", level = 2)
                )
            ),
            "p1"
        ) { it.copy(cash = 1200) }

        val cmd = TajerShahrBot.chooseCommand(state, "p1", BotDifficulty.HARD)
        assertTrue("Expected BuildHouse command, got $cmd", cmd is TajerShahrCommand.BuildHouse)
        val builtTile = (cmd as TajerShahrCommand.BuildHouse).tileIndex
        assertTrue("Expected HARD to push Orange (16/18/19) to 3 houses before Brown (1/3) to 4, got tile $builtTile", builtTile in setOf(16, 18, 19))
    }

    // -------------------------------------------------------------------------
    // 6. Phase-Aware Jail Strategy
    // -------------------------------------------------------------------------

    @Test
    fun jailStrategy_exitsEarlyAndStaysLateSavingFreeCardForHard() {
        val base = baseState(playerCount = 2)

        // Early game: lots of unowned properties, zero enemy threat outside Jail
        val earlyJail = updatePlayer(
            base.copy(phase = TajerTurnPhase.AWAITING_ROLL, properties = emptyMap()),
            "p1"
        ) { it.copy(position = TajerShahrConstants.JAIL_TILE_INDEX, inJail = true, jailTurns = 0, cash = 1000, jailFreeCards = 0) }
        assertEquals(TajerShahrCommand.PayJailFine, TajerShahrBot.chooseCommand(earlyJail, "p1", BotDifficulty.HARD))

        // Early game with Jail-Free card -> uses it immediately
        val earlyJailWithCard = updatePlayer(earlyJail, "p1") { it.copy(jailFreeCards = 1) }
        assertEquals(TajerShahrCommand.UseJailFreeCard, TajerShahrBot.chooseCommand(earlyJailWithCard, "p1", BotDifficulty.HARD))

        // Late game: enemy owns developed Orange & Red right outside Jail (tiles 16..24)
        val lateProps = fillBoardExcept(setOf(1, 3)) + mapOf(
            16 to TajerPropertyOwnership("p2", level = 3),
            18 to TajerPropertyOwnership("p2", level = 3),
            19 to TajerPropertyOwnership("p2", level = 3),
            21 to TajerPropertyOwnership("p2", level = 3),
            23 to TajerPropertyOwnership("p2", level = 3),
            24 to TajerPropertyOwnership("p2", level = 3)
        )
        val lateJail = updatePlayer(
            base.copy(phase = TajerTurnPhase.AWAITING_ROLL, properties = lateProps),
            "p1"
        ) { it.copy(position = TajerShahrConstants.JAIL_TILE_INDEX, inJail = true, jailTurns = 0, cash = 1500, jailFreeCards = 1) }
        assertEquals(
            "HARD bot should stay in Jail and save Jail-Free card when facing deadly Orange/Red monopolies",
            TajerShahrCommand.RollDice,
            TajerShahrBot.chooseCommand(lateJail, "p1", BotDifficulty.HARD)
        )
        assertFalse(
            TajerShahrBotValuation.shouldExitJail(lateJail, lateJail.playerById("p1")!!, BotDifficulty.HARD, usingFreeCard = false)
        )
    }

    // -------------------------------------------------------------------------
    // 7. Debt Liquidation, Bankruptcy Survival & Unmortgaging
    // -------------------------------------------------------------------------

    @Test
    fun debtLiquidation_mortgagesNonMonopolyFirst_trimsExcessHouses_thenUnmortgagesMonopoly() {
        val base = baseState(playerCount = 2)

        // Case A: Bot owes 200 with 50 cash; owns single utility (12) + developed Brown monopoly (1, 3 at level 4)
        val debtWithUtility = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION,
                pendingDebt = TajerPendingDebt("p1", "p2", 200, "اجاره"),
                properties = mapOf(
                    12 to TajerPropertyOwnership("p1"),
                    1 to TajerPropertyOwnership("p1", level = 4),
                    3 to TajerPropertyOwnership("p1", level = 4)
                )
            ),
            "p1"
        ) { it.copy(cash = 50) }
        assertEquals(
            "Must mortgage single utility before selling houses",
            TajerShahrCommand.MortgageProperty(12),
            TajerShahrBot.chooseCommand(debtWithUtility, "p1", BotDifficulty.HARD)
        )

        // Case B: No unmortgaged non-monopoly left; owns Brown (1,3 level 4) and Orange (16,18,19 level 3)
        val debtTrimHouses = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION,
                pendingDebt = TajerPendingDebt("p1", "p2", 200, "اجاره"),
                properties = mapOf(
                    1 to TajerPropertyOwnership("p1", level = 4),
                    3 to TajerPropertyOwnership("p1", level = 4),
                    16 to TajerPropertyOwnership("p1", level = 3),
                    18 to TajerPropertyOwnership("p1", level = 3),
                    19 to TajerPropertyOwnership("p1", level = 3)
                )
            ),
            "p1"
        ) { it.copy(cash = 50) }
        val sellCmd = TajerShahrBot.chooseCommand(debtTrimHouses, "p1", BotDifficulty.HARD)
        assertTrue("Expected SellHouse command, got $sellCmd", sellCmd is TajerShahrCommand.SellHouse)
        assertTrue(
            "Should trim 4th house from Brown (1/3) before touching Orange (16/18/19)",
            (sellCmd as TajerShahrCommand.SellHouse).tileIndex in setOf(1, 3)
        )

        // Case C: Only unimproved Brown monopoly left (not yet mortgaged) -> mortgages before declaring bankruptcy!
        val debtLastResort = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION,
                pendingDebt = TajerPendingDebt("p1", "p2", 100, "اجاره"),
                properties = mapOf(
                    1 to TajerPropertyOwnership("p1", level = 0, isMortgaged = false),
                    3 to TajerPropertyOwnership("p1", level = 0, isMortgaged = true)
                )
            ),
            "p1"
        ) { it.copy(cash = 20) }
        assertEquals(
            TajerShahrCommand.MortgageProperty(1),
            TajerShahrBot.chooseCommand(debtLastResort, "p1", BotDifficulty.HARD)
        )

        // Case D: Cash recovers -> unmortgages monopoly property (Orange 16) before non-monopoly utility (12)
        val recoverState = updatePlayer(
            base.copy(
                phase = TajerTurnPhase.AWAITING_END_TURN,
                properties = mapOf(
                    12 to TajerPropertyOwnership("p1", isMortgaged = true),
                    16 to TajerPropertyOwnership("p1", isMortgaged = true),
                    18 to TajerPropertyOwnership("p1", isMortgaged = false),
                    19 to TajerPropertyOwnership("p1", isMortgaged = false)
                )
            ),
            "p1"
        ) { it.copy(cash = 1000) }
        assertEquals(
            "Must unmortgage Orange monopoly lot before single utility",
            TajerShahrCommand.UnmortgageProperty(16),
            TajerShahrBot.chooseCommand(recoverState, "p1", BotDifficulty.HARD)
        )
    }

    // -------------------------------------------------------------------------
    // 8. Multi-Bot Headless Simulation (12 Seeded Matches)
    // -------------------------------------------------------------------------

    @Test
    fun twelveSeededMultiBotSimulations_completeCleanlyAndDeterministically() {
        data class SimSpec(
            val seed: String,
            val playerCount: Int,
            val maxRounds: Int,
            val difficulties: List<BotDifficulty>
        )

        val specs = listOf(
            SimSpec("sim-01", 2, 16, listOf(BotDifficulty.EASY, BotDifficulty.EASY)),
            SimSpec("sim-02", 2, 16, listOf(BotDifficulty.MEDIUM, BotDifficulty.MEDIUM)),
            SimSpec("sim-03", 2, 16, listOf(BotDifficulty.HARD, BotDifficulty.HARD)),
            SimSpec("sim-04", 2, 18, listOf(BotDifficulty.HARD, BotDifficulty.EASY)),
            SimSpec("sim-05", 4, 14, listOf(BotDifficulty.EASY, BotDifficulty.EASY, BotDifficulty.EASY, BotDifficulty.EASY)),
            SimSpec("sim-06", 4, 14, listOf(BotDifficulty.MEDIUM, BotDifficulty.MEDIUM, BotDifficulty.MEDIUM, BotDifficulty.MEDIUM)),
            SimSpec("sim-07", 4, 14, listOf(BotDifficulty.HARD, BotDifficulty.HARD, BotDifficulty.HARD, BotDifficulty.HARD)),
            SimSpec("sim-08", 4, 14, listOf(BotDifficulty.HARD, BotDifficulty.MEDIUM, BotDifficulty.EASY, BotDifficulty.HARD)),
            SimSpec("sim-09", 4, 16, listOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD, BotDifficulty.MEDIUM)),
            SimSpec("sim-10", 6, 12, List(6) { BotDifficulty.MEDIUM }),
            SimSpec("sim-11", 6, 12, List(6) { BotDifficulty.HARD }),
            SimSpec("sim-12", 6, 12, listOf(BotDifficulty.HARD, BotDifficulty.MEDIUM, BotDifficulty.EASY, BotDifficulty.HARD, BotDifficulty.MEDIUM, BotDifficulty.EASY))
        )

        for (spec in specs) {
            val parts = participants(spec.playerCount)
            val diffByPlayer = parts.mapIndexed { idx, p -> p.playerId.value to spec.difficulties[idx] }.toMap()
            val config = TajerRulesConfig(startingCash = 1500, maxRounds = spec.maxRounds, goSalary = 200, matchSeed = spec.seed)

            val run1 = runMixedMatch(parts, config, diffByPlayer)
            val run2 = runMixedMatch(parts, config, diffByPlayer)

            assertTrue("${spec.seed} must finish", run1.isMatchFinished)
            assertEquals("${spec.seed} deterministic winners", run1.state.winnerIds, run2.state.winnerIds)
            assertEquals("${spec.seed} deterministic rngState", run1.state.rngState, run2.state.rngState)
            assertEquals("${spec.seed} deterministic standings", run1.state.standings, run2.state.standings)
            assertTrue("${spec.seed} no negative cash", run1.state.players.all { it.cash >= 0 })
            assertTrue(
                "${spec.seed} valid building levels",
                run1.state.properties.values.all { it.level in 0..TajerShahrConstants.MAX_BUILDING_LEVEL }
            )
            assertNull("${spec.seed} no lingering auction", run1.state.pendingAuction)
            assertNull("${spec.seed} no lingering trade", run1.state.pendingTrade)
            assertNull("${spec.seed} no lingering debt", run1.state.pendingDebt)
        }
    }

    private fun runMixedMatch(
        parts: List<GameParticipantSnapshot>,
        config: TajerRulesConfig,
        diffByPlayer: Map<String, BotDifficulty>,
        maxSteps: Int = 10_000
    ): TajerShahrStateMachine {
        val machine = TajerShahrStateMachine(config = config, initialParticipants = parts)
        var steps = 0
        while (!machine.isMatchFinished && steps < maxSteps) {
            val actingId = machine.state.actingPlayerId
                ?: error("No acting player in ${config.matchSeed} phase ${machine.state.phase}")
            val diff = diffByPlayer[actingId] ?: BotDifficulty.MEDIUM
            val cmd = TajerShahrBot.chooseCommand(machine.state, actingId, diff)
                ?: error("Bot returned null in ${config.matchSeed} for $actingId phase ${machine.state.phase}")
            val outcome = machine.applyCommandForPlayer(actingId, cmd)
            assertTrue(
                "Rejected cmd=$cmd by $actingId ($diff) in ${config.matchSeed} phase=${machine.state.phase}: $outcome",
                outcome is GameTransitionOutcome.Applied
            )
            steps++
        }
        assertTrue("${config.matchSeed} exceeded $maxSteps steps", machine.isMatchFinished)
        return machine
    }
}
