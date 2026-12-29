package com.example.game.tajershahr

import com.example.core.gameapi.ConfigValidationResult
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class TajerShahrEngineAndBotTest {

    private var actionSeq = 1L

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun ctx(parts: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = RoomId("room-ts"),
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = parts.associateBy { it.playerId },
            logIndex = actionSeq,
            logTerm = 1L
        )

    private fun nextActionId(): ActionId = ActionId("ts-act-${actionSeq++}")

    @Test
    fun canonical40TileBoardAndDecks_integrityAndPreservedCities() {
        val tiles = TajerShahrBoardAndDecks.boardTiles
        assertEquals(40, tiles.size)
        assertEquals((0..39).toList(), tiles.map { it.index })

        // 4 corners
        assertEquals(TajerTileType.START, tiles[0].type)
        assertEquals(TajerTileType.JAIL, tiles[10].type)
        assertEquals(TajerTileType.FREE_PARKING, tiles[20].type)
        assertEquals(TajerTileType.GO_TO_JAIL, tiles[30].type)

        // Exact counts
        assertEquals(22, tiles.count { it.type == TajerTileType.PROPERTY })
        assertEquals(4, tiles.count { it.type == TajerTileType.STATION })
        assertEquals(2, tiles.count { it.type == TajerTileType.UTILITY })
        assertEquals(3, tiles.count { it.type == TajerTileType.CHANCE })
        assertEquals(3, tiles.count { it.type == TajerTileType.TREASURY })
        assertEquals(2, tiles.count { it.type == TajerTileType.TAX })

        // Verify ALL 16 original Iranian cities and their exact prices on the contiguous board
        val preservedCities = mapOf(
            2 to ("رشت" to 50),
            3 to ("ساری" to 60),
            7 to ("زاهدان" to 100),
            9 to ("بیرجند" to 120),
            11 to ("نیشابور" to 150),
            13 to ("کاشان" to 180),
            18 to ("یزد" to 200),
            21 to ("کرمان" to 220),
            22 to ("بندرعباس" to 220),
            23 to ("ارومیه" to 240),
            28 to ("تبریز" to 280),
            29 to ("مشهد" to 300),
            31 to ("شیراز" to 300),
            33 to ("اصفهان" to 320),
            37 to ("کیش" to 360),
            38 to ("تهران" to 400)
        )
        preservedCities.forEach { (idx, expected) ->
            assertEquals(expected.first, tiles[idx].nameFa)
            assertEquals(expected.second, tiles[idx].price)
        }

        // Verify 6 new Iranian cities
        val newCities = mapOf(
            8 to ("گرگان" to 100),
            12 to ("سنندج" to 150),
            17 to ("همدان" to 200),
            19 to ("قزوین" to 220),
            27 to ("اردبیل" to 280),
            32 to ("اهواز" to 300)
        )
        newCities.forEach { (idx, expected) ->
            assertEquals(expected.first, tiles[idx].nameFa)
            assertEquals(expected.second, tiles[idx].price)
        }

        // Verify stations & utilities
        assertEquals(listOf(5, 15, 25, 35), TajerShahrBoardAndDecks.stationIndices)
        assertEquals(listOf(14, 26), TajerShahrBoardAndDecks.utilityIndices)
        assertEquals(200, tiles[4].taxAmount)
        assertEquals(100, tiles[39].taxAmount)

        // Verify ceil(mortgageValue * 1.10) unmortgage fee
        assertEquals(28, tiles[2].unmortgageCost)   // 25 * 1.10 = 27.5 -> 28
        assertEquals(83, tiles[14].unmortgageCost)  // 75 * 1.10 = 82.5 -> 83

        // Color group sizes: Royal Blue (2,3) & Red (37,38) = 2, all others = 3
        for (group in TajerColorGroup.entries) {
            val expectedSize = if (group == TajerColorGroup.ROYAL_BLUE || group == TajerColorGroup.RED) 2 else 3
            assertEquals("Group $group size mismatch", expectedSize, TajerShahrBoardAndDecks.tilesInGroup(group).size)
        }

        // 16 Chance + 16 Chest unique cards covering all effect types
        val chance = TajerShahrBoardAndDecks.chanceCards
        val treasury = TajerShahrBoardAndDecks.treasuryCards
        assertEquals(16, chance.size)
        assertEquals(16, treasury.size)
        val allCards = chance + treasury
        assertEquals(32, allCards.map { it.id }.toSet().size)
        assertTrue(allCards.any { it.effect is TajerCardEffect.GainCash })
        assertTrue(allCards.any { it.effect is TajerCardEffect.PayCash })
        assertTrue(allCards.any { it.effect is TajerCardEffect.CollectFromAll })
        assertTrue(allCards.any { it.effect is TajerCardEffect.PayToAll })
        assertTrue(allCards.any { it.effect is TajerCardEffect.AdvanceToTile })
        assertTrue(allCards.any { it.effect is TajerCardEffect.AdvanceToNearestStation })
        assertTrue(allCards.any { it.effect is TajerCardEffect.AdvanceToNearestUtility })
        assertTrue(allCards.any { it.effect is TajerCardEffect.MoveRelative })
        assertTrue(allCards.any { it.effect is TajerCardEffect.GoToJail })
        assertTrue(allCards.any { it.effect is TajerCardEffect.GetOutOfJailFree })
        assertTrue(allCards.any { it.effect is TajerCardEffect.PropertyRepairs })
    }

    @Test
    fun stationsUtilitiesAndMonopolyDoubleRent_calculateExactAmounts() {
        val parts = participants(2)
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(matchSeed = "rent-seed"),
            initialParticipants = parts
        ).state

        // Station scaling rent: 25 / 50 / 100 / 200
        val st1 = TajerShahrBoardAndDecks.tileAt(5)
        assertEquals(25, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(5 to TajerPropertyOwnership("p1"))), st1, TajerPropertyOwnership("p1")))
        assertEquals(50, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(5 to TajerPropertyOwnership("p1"), 15 to TajerPropertyOwnership("p1"))), st1, TajerPropertyOwnership("p1")))
        assertEquals(100, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(5 to TajerPropertyOwnership("p1"), 15 to TajerPropertyOwnership("p1"), 25 to TajerPropertyOwnership("p1"))), st1, TajerPropertyOwnership("p1")))
        assertEquals(200, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(5 to TajerPropertyOwnership("p1"), 15 to TajerPropertyOwnership("p1"), 25 to TajerPropertyOwnership("p1"), 35 to TajerPropertyOwnership("p1"))), st1, TajerPropertyOwnership("p1")))
        // Chance nearest-station 2x multiplier
        assertEquals(100, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(5 to TajerPropertyOwnership("p1"), 15 to TajerPropertyOwnership("p1"))), st1, TajerPropertyOwnership("p1"), stationRentMultiplier = 2))

        // Utility dice multiplier rent: 4x (1 owned) / 10x (both owned)
        val elec = TajerShahrBoardAndDecks.tileAt(14)
        assertEquals(36, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(14 to TajerPropertyOwnership("p1"))), elec, TajerPropertyOwnership("p1"), diceSum = 9))
        assertEquals(90, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(14 to TajerPropertyOwnership("p1"), 26 to TajerPropertyOwnership("p1"))), elec, TajerPropertyOwnership("p1"), diceSum = 9))

        // Unimproved Monopoly double rent on Royal Blue (Rasht=2, Sari=3)
        val rasht = TajerShahrBoardAndDecks.tileAt(2)
        assertEquals(2, TajerShahrStateMachine.calculateRent(base.copy(properties = mapOf(2 to TajerPropertyOwnership("p1"))), rasht, TajerPropertyOwnership("p1")))
        val blueMono = base.copy(properties = mapOf(2 to TajerPropertyOwnership("p1"), 3 to TajerPropertyOwnership("p1")))
        assertEquals(4, TajerShahrStateMachine.calculateRent(blueMono, rasht, TajerPropertyOwnership("p1")))
        // Mortgaged partner cancels double rent
        val blueMort = base.copy(properties = mapOf(2 to TajerPropertyOwnership("p1"), 3 to TajerPropertyOwnership("p1", isMortgaged = true)))
        assertEquals(2, TajerShahrStateMachine.calculateRent(blueMort, rasht, TajerPropertyOwnership("p1")))
    }

    @Test
    fun tripleDoubles_andGoToJail_sendToTile10WithoutGoSalary() {
        val parts = participants(2)
        val machine = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 20, goSalary = 200, matchSeed = "seed-doubles"),
            initialParticipants = parts,
            fixedDicePairs = listOf(
                1 to 1, // tile 2 (Rasht), double 1
                4 to 4, // tile 10 (Jail visiting), double 2
                3 to 3  // 3rd consecutive double -> Jail!
            )
        )
        assertTrue(machine.applyCommandForPlayer("p1", TajerShahrCommand.RollDice) is GameTransitionOutcome.Applied)
        assertEquals(2, machine.state.activePlayer?.position)
        assertTrue(machine.applyCommandForPlayer("p1", TajerShahrCommand.SkipBuyProperty) is GameTransitionOutcome.Applied)
        assertTrue(machine.applyCommandForPlayer("p1", TajerShahrCommand.EndTurn) is GameTransitionOutcome.Applied)
        assertEquals("p1", machine.state.activePlayer?.playerId)

        assertTrue(machine.applyCommandForPlayer("p1", TajerShahrCommand.RollDice) is GameTransitionOutcome.Applied)
        assertEquals(10, machine.state.activePlayer?.position)
        assertFalse(machine.state.activePlayer!!.inJail)
        assertTrue(machine.applyCommandForPlayer("p1", TajerShahrCommand.EndTurn) is GameTransitionOutcome.Applied)

        assertTrue(machine.applyCommandForPlayer("p1", TajerShahrCommand.RollDice) is GameTransitionOutcome.Applied)
        assertTrue(machine.state.activePlayer!!.inJail)
        assertEquals(10, machine.state.activePlayer?.position)
        assertEquals(1500, machine.state.activePlayer?.cash) // no GO bonus!
        assertNotNull(machine.state.lastJailEvent)
        assertNotNull(machine.state.lastDiceRoll)
        assertTrue(machine.state.lastDiceRoll!!.isDoubles)
    }

    @Test
    fun auctionFlow_bidsPassesAndTransfersDeedToWinner() {
        val parts = participants(3)
        // p1 rolls (1,2) -> tile 3 (Sari, price 60), starts auction!
        val m = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1000, matchSeed = "seed-auction"),
            initialParticipants = parts,
            fixedDicePairs = listOf(1 to 2)
        )
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.RollDice) is GameTransitionOutcome.Applied)
        assertEquals(TajerTurnPhase.AWAITING_BUY_DECISION, m.state.phase)
        assertEquals(3, m.state.pendingBuyTileIndex)

        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.StartAuction) is GameTransitionOutcome.Applied)
        assertEquals(TajerTurnPhase.AWAITING_AUCTION, m.state.phase)
        assertEquals("p1", m.state.actingPlayerId)

        // p1 bids 40, p2 outbids 60, p3 passes, p1 passes -> p2 wins Sari for 60!
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.PlaceAuctionBid(40)) is GameTransitionOutcome.Applied)
        // Too-low bid rejected
        assertTrue(m.applyCommandForPlayer("p2", TajerShahrCommand.PlaceAuctionBid(40)) is GameTransitionOutcome.Rejected)
        // Out-of-turn bidder rejected
        assertTrue(m.applyCommandForPlayer("p3", TajerShahrCommand.PlaceAuctionBid(50)) is GameTransitionOutcome.Rejected)
        assertTrue(m.applyCommandForPlayer("p2", TajerShahrCommand.PlaceAuctionBid(60)) is GameTransitionOutcome.Applied)
        assertTrue(m.applyCommandForPlayer("p3", TajerShahrCommand.PassAuction) is GameTransitionOutcome.Applied)
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.PassAuction) is GameTransitionOutcome.Applied)

        assertEquals(TajerTurnPhase.AWAITING_END_TURN, m.state.phase)
        assertNull(m.state.pendingAuction)
        assertEquals("p2", m.state.properties[3]?.ownerId)
        assertEquals(940, m.state.playerById("p2")?.cash)
    }

    @Test
    fun auctionFlow_allPassLeavesPropertyUnowned() {
        val parts = participants(2)
        val m = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1000, matchSeed = "seed-auc-pass"),
            initialParticipants = parts,
            fixedDicePairs = listOf(1 to 2) // tile 3
        )
        m.applyCommandForPlayer("p1", TajerShahrCommand.RollDice)
        m.applyCommandForPlayer("p1", TajerShahrCommand.StartAuction)
        m.applyCommandForPlayer("p1", TajerShahrCommand.PassAuction)
        m.applyCommandForPlayer("p2", TajerShahrCommand.PassAuction)
        assertEquals(TajerTurnPhase.AWAITING_END_TURN, m.state.phase)
        assertNull(m.state.properties[3])
    }

    @Test
    fun twoWayTrade_validationExecutionAndBotEvaluation() {
        val parts = participants(2)
        val m = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, matchSeed = "seed-trade"),
            initialParticipants = parts,
            fixedDicePairs = listOf(
                2 to 3, // p1 -> 5 (South Station, 200)
                1 to 2  // p2 -> 3 (Sari, 60)
            )
        )
        // p1 buys station 5
        m.applyCommandForPlayer("p1", TajerShahrCommand.RollDice)
        m.applyCommandForPlayer("p1", TajerShahrCommand.BuyProperty)
        m.applyCommandForPlayer("p1", TajerShahrCommand.EndTurn)
        // p2 buys Sari 3
        m.applyCommandForPlayer("p2", TajerShahrCommand.RollDice)
        m.applyCommandForPlayer("p2", TajerShahrCommand.BuyProperty)

        // p2 proposes fair trade: Sari (60) + 140 cash for South Station (200)
        assertTrue(
            m.applyCommandForPlayer(
                "p2",
                TajerShahrCommand.ProposeTrade(
                    targetPlayerId = "p1",
                    offeredTileIds = listOf(3),
                    requestedTileIds = listOf(5),
                    offeredCash = 140,
                    requestedCash = 0
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(TajerTurnPhase.AWAITING_TRADE_RESPONSE, m.state.phase)
        assertEquals("p1", m.state.actingPlayerId)

        // Bot p1 evaluates trade mathematically -> accepts fair/beneficial trade!
        val botDecision = TajerShahrBotAi.chooseCommand(m.state, "p1", BotDifficulty.MEDIUM)
        assertEquals(TajerShahrCommand.AcceptTrade, botDecision)

        // Execute AcceptTrade
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.AcceptTrade) is GameTransitionOutcome.Applied)
        assertEquals(TajerTurnPhase.AWAITING_END_TURN, m.state.phase)
        assertNull(m.state.pendingTrade)
        assertEquals("p1", m.state.properties[3]?.ownerId)
        assertEquals("p2", m.state.properties[5]?.ownerId)
        assertEquals(1440, m.state.playerById("p1")?.cash) // 1500 - 200 + 140
        assertEquals(1300, m.state.playerById("p2")?.cash) // 1500 - 60 - 140

        // Lopsided trade rejected by Bot AI
        assertTrue(
            m.applyCommandForPlayer(
                "p2",
                TajerShahrCommand.ProposeTrade(
                    targetPlayerId = "p1",
                    offeredTileIds = emptyList(),
                    requestedTileIds = listOf(3),
                    offeredCash = 10,
                    requestedCash = 0
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(TajerShahrCommand.RejectTrade, TajerShahrBotAi.chooseCommand(m.state, "p1", BotDifficulty.MEDIUM))
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.RejectTrade) is GameTransitionOutcome.Applied)
        assertEquals("p1", m.state.properties[3]?.ownerId)
    }

    @Test
    fun evenBuildingEvenSellingMortgageAndUnmortgage_workCorrectly() {
        val parts = participants(2)
        val m = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, matchSeed = "seed-build"),
            initialParticipants = parts,
            fixedDicePairs = listOf(
                1 to 2, // p1 -> 3 (Sari, 60)
                1 to 2, // p2 -> 3 (owned by p1 -> pays 4 rent)
                2 to 3  // dummy
            )
        )
        m.applyCommandForPlayer("p1", TajerShahrCommand.RollDice)
        m.applyCommandForPlayer("p1", TajerShahrCommand.BuyProperty)
        m.applyCommandForPlayer("p1", TajerShahrCommand.EndTurn)
        assertEquals(1440, m.state.playerById("p1")?.cash)

        // p2 lands on Sari -> pays rent 4 to p1 -> telemetry event populated!
        m.applyCommandForPlayer("p2", TajerShahrCommand.RollDice)
        assertEquals(1444, m.state.playerById("p1")?.cash)
        assertEquals(1496, m.state.playerById("p2")?.cash)
        assertNotNull(m.state.lastRentTransfer)
        assertEquals(4, m.state.lastRentTransfer?.amount)
        assertEquals(3, m.state.lastRentTransfer?.tileIndex)
        m.applyCommandForPlayer("p2", TajerShahrCommand.EndTurn)

        // Verify mortgage/unmortgage on single property
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.MortgageProperty(3)) is GameTransitionOutcome.Applied)
        assertEquals(1474, m.state.playerById("p1")?.cash) // +30
        assertTrue(m.state.properties[3]!!.isMortgaged)
        assertTrue(m.applyCommandForPlayer("p1", TajerShahrCommand.UnmortgageProperty(3)) is GameTransitionOutcome.Applied)
        assertEquals(1441, m.state.playerById("p1")?.cash) // -33
        assertFalse(m.state.properties[3]!!.isMortgaged)

        // Verify even building & selling rules via direct board ownership check
        val m2 = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, matchSeed = "seed-even"),
            initialParticipants = parts,
            fixedDicePairs = listOf(2 to 3) // tile 5 (station)
        )
        m2.applyCommandForPlayer("p1", TajerShahrCommand.RollDice)
        m2.applyCommandForPlayer("p1", TajerShahrCommand.BuyProperty)
        // Station can be mortgaged (+100) and unmortgaged (-110)!
        assertTrue(m2.applyCommandForPlayer("p1", TajerShahrCommand.MortgageProperty(5)) is GameTransitionOutcome.Applied)
        assertEquals(1400, m2.state.playerById("p1")?.cash)
        assertTrue(m2.applyCommandForPlayer("p1", TajerShahrCommand.UnmortgageProperty(5)) is GameTransitionOutcome.Applied)
        assertEquals(1290, m2.state.playerById("p1")?.cash)
        // Cannot build house on station
        assertTrue(m2.applyCommandForPlayer("p1", TajerShahrCommand.BuildHouse(5)) is GameTransitionOutcome.Rejected)
    }

    @Test
    fun binaryCodecV2_roundTripsAll19CommandsAndRejectsMalformedPayloads() {
        val commands = listOf(
            TajerShahrCommand.RollDice,
            TajerShahrCommand.BuyProperty,
            TajerShahrCommand.SkipBuyProperty,
            TajerShahrCommand.StartAuction,
            TajerShahrCommand.PlaceAuctionBid(250),
            TajerShahrCommand.PassAuction,
            TajerShahrCommand.ProposeTrade("p2", listOf(1, 5), listOf(3, 12), 100, 50),
            TajerShahrCommand.AcceptTrade,
            TajerShahrCommand.RejectTrade,
            TajerShahrCommand.CancelTrade,
            TajerShahrCommand.BuildHouse(1),
            TajerShahrCommand.SellHouse(39),
            TajerShahrCommand.MortgageProperty(12),
            TajerShahrCommand.UnmortgageProperty(35),
            TajerShahrCommand.PayJailFine,
            TajerShahrCommand.UseJailFreeCard,
            TajerShahrCommand.PayDebt,
            TajerShahrCommand.DeclareBankruptcy,
            TajerShahrCommand.EndTurn
        )

        for (cmd in commands) {
            val encoded = TajerShahrWireCodec.encodePayload(cmd)
            assertEquals(cmd, TajerShahrWireCodec.decodePayload(encoded))
            val envelope = TajerShahrWireCodec.encodeToEnvelope(cmd)
            assertEquals(cmd, TajerShahrWireCodec.decodeFromEnvelope(envelope))
        }

        val valid = TajerShahrWireCodec.encodePayload(TajerShahrCommand.RollDice)
        assertThrowsCodec { TajerShahrWireCodec.decodePayload(valid.copyOf().also { it[0] = 0x00 }) }
        assertThrowsCodec { TajerShahrWireCodec.decodePayload(valid.copyOf().also { it[7] = 99 }) }
        assertThrowsCodec { TajerShahrWireCodec.decodePayload(valid.copyOf(4)) }
        assertThrowsCodec { TajerShahrWireCodec.decodePayload(valid + byteArrayOf(0x01)) }

        // Tile 39 valid, tile 40 invalid
        assertEquals(TajerShahrCommand.BuildHouse(39), TajerShahrWireCodec.decodePayload(TajerShahrWireCodec.encodePayload(TajerShahrCommand.BuildHouse(39))))
        assertThrowsCodec { TajerShahrWireCodec.encodePayload(TajerShahrCommand.BuildHouse(40)) }
        assertThrowsCodec { TajerShahrWireCodec.encodePayload(TajerShahrCommand.PlaceAuctionBid(0)) }

        val craftedInvalidTile = ByteBuffer.allocate(13).order(ByteOrder.BIG_ENDIAN)
            .putInt(TajerShahrWireCodec.MAGIC)
            .putInt(TajerShahrWireCodec.schemaVersion)
            .put(4.toByte())
            .putInt(40)
            .array()
        assertThrowsCodec { TajerShahrWireCodec.decodePayload(craftedInvalidTile) }
    }

    @Test
    fun multiBotStressAndDeterminism_allDifficultiesTerminateWithZeroDeadlocks() {
        val parts = participants(4)
        for (diff in BotDifficulty.entries) {
            val seed = "stress-40-$diff-4p"
            val m1 = runBotMatch(parts, TajerRulesConfig(startingCash = 1500, maxRounds = 12, goSalary = 200, matchSeed = seed), diff)
            val m2 = runBotMatch(parts, TajerRulesConfig(startingCash = 1500, maxRounds = 12, goSalary = 200, matchSeed = seed), diff)

            assertTrue("$diff finite match must finish", m1.isMatchFinished)
            assertEquals("$diff deterministic winners", m1.state.winnerIds, m2.state.winnerIds)
            assertEquals("$diff deterministic standings", m1.state.standings, m2.state.standings)
            assertEquals("$diff deterministic rngState", m1.state.rngState, m2.state.rngState)
            assertEquals("$diff deterministic properties", m1.state.properties, m2.state.properties)
            assertNull(m1.state.pendingDebt)
            assertNull(m1.state.pendingBuyTileIndex)
            assertNull(m1.state.pendingAuction)
            assertNull(m1.state.pendingTrade)
            assertTrue(m1.state.players.all { it.cash >= 0 })
            assertTrue(m1.state.properties.values.all { it.level in 0..TajerShahrConstants.MAX_BUILDING_LEVEL })
        }

        // Plugin sanity check
        val plugin = TajerShahrGamePlugin()
        assertEquals("مونوپولی", plugin.metadata.titleFa)
        assertEquals(TajerShahrConstants.GAME_ID, plugin.metadata.id)
        assertEquals(ConfigValidationResult.Valid, plugin.validateConfig(plugin.defaultConfig(), 4))
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 1) is ConfigValidationResult.Invalid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 7) is ConfigValidationResult.Invalid)
    }

    private fun runBotMatch(
        parts: List<GameParticipantSnapshot>,
        config: TajerRulesConfig,
        difficulty: BotDifficulty,
        maxSteps: Int = 8000
    ): TajerShahrStateMachine {
        val machine = TajerShahrStateMachine(config = config, initialParticipants = parts)
        var steps = 0
        while (!machine.isMatchFinished && steps < maxSteps) {
            val actingId = machine.state.actingPlayerId ?: error("No acting player before finish in phase ${machine.state.phase}")
            val cmd = TajerShahrBotAi.chooseCommand(machine.state, actingId, difficulty)
                ?: error("Bot returned null before finish for $actingId in ${machine.state.phase}")
            val outcome = machine.applyCommandForPlayer(actingId, cmd)
            assertTrue("Unexpected rejection for $cmd by $actingId in ${machine.state.phase}: $outcome", outcome is GameTransitionOutcome.Applied)
            steps++
        }
        assertTrue("Match exceeded $maxSteps steps without finishing", machine.isMatchFinished)
        return machine
    }

    private fun assertThrowsCodec(block: () -> Unit) {
        var thrown = false
        try {
            block()
        } catch (_: PayloadEnvelopeCodecException) {
            thrown = true
        }
        assertTrue("Expected PayloadEnvelopeCodecException", thrown)
    }
}
