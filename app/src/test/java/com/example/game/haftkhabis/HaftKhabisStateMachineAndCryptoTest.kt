package com.example.game.haftkhabis

import com.example.game.carddeck.CardDeckBinaryCodec
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DealerSecretDeckBundle
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SealedCardHandPayload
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
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های جامع موتور ۵۲ برگی، تعهد SHA-256، محرمانگی HPKE، ۶ کارت ویژه و امتیازدهی «هفت خبیث».
 */
class HaftKhabisStateMachineAndCryptoTest {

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

    private val roomId = RoomId("room-hk-crypto-unit")
    private val matchSeed = ByteArray(16) { (it + 3).toByte() }
    private val sealer = HpkeHiddenStateSealerHook()

    private fun makeParticipants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun sessionCtx(participants: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = participants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

    private fun syntheticDeal(
        matchId: String,
        roundIndex: Int,
        seatOrder: List<PlayerId>,
        handsByPlayer: Map<PlayerId, List<String>>,
        openingCode: String,
        drawPileCodes: List<String>,
        verifiedKeys: Map<PlayerId, com.example.security.HpkePublicKey>
    ): Pair<HaftKhabisCommand.CommitInitialDeal, Map<DeckSlotRef, SecretCardSlotEntry>> {
        val deckCtx = HaftKhabisDealGenerator.deckContext(roomId, matchId, roundIndex)
        val rawCodes = buildList {
            for (pid in seatOrder.sortedBy { it.value }) {
                addAll(handsByPlayer.getValue(pid))
            }
            add(openingCode)
            addAll(drawPileCodes)
        }
        val entries = rawCodes.mapIndexed { idx, code ->
            val salt = ByteArray(16) { ((idx + it + roundIndex) and 0x7F).toByte() }
            SecretCardSlotEntry(deckEpoch = 1, slotIndex = idx, cardCode = code, salt = salt)
        }
        val commitments = entries.map { CardDeckCommitment.computeSlotCommitment(deckCtx, it) }
        val deckSalt = ByteArray(16) { (77 + it).toByte() }
        val fullHash = CardDeckCommitment.computeFullDeckCommitment(deckCtx, 1, commitments, deckSalt)

        val dealer = seatOrder.first()
        val sealedInitial = LinkedHashMap<PlayerId, ByteArray>()
        val handSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>()
        var cursor = 0
        for (pid in seatOrder.sortedBy { it.value }) {
            val count = handsByPlayer.getValue(pid).size
            val slice = entries.subList(cursor, cursor + count)
            handSlots[pid] = slice.map { it.slotRef }
            val ct = sealer.sealForPlayer(
                roomId = roomId,
                gameId = HaftKhabisConstants.GAME_ID,
                purpose = deckCtx.initialHandPurpose(1),
                recipientPeerId = PeerId(pid.value),
                recipientPublicKeysetBytes = verifiedKeys.getValue(pid).keysetBytes,
                plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(slice))
            ).getOrThrow().ciphertext
            sealedInitial[pid] = ct
            cursor += count
        }

        val openingEntry = entries[cursor]
        val bundle = DealerSecretDeckBundle(
            deckEpoch = 1,
            entries = entries,
            deckSalt = deckSalt
        )
        val dealerEnv = sealer.sealForPlayer(
            roomId = roomId,
            gameId = HaftKhabisConstants.GAME_ID,
            purpose = deckCtx.dealerBundlePurpose(1),
            recipientPeerId = PeerId(dealer.value),
            recipientPublicKeysetBytes = verifiedKeys.getValue(dealer).keysetBytes,
            plaintext = CardDeckBinaryCodec.encodeDealerDeckBundle(bundle)
        ).getOrThrow().ciphertext

        val cmd = HaftKhabisCommand.CommitInitialDeal(
            roundIndex = roundIndex,
            dealerPlayerId = dealer,
            seatOrder = seatOrder,
            slotCommitments = commitments,
            fullDeckCommitmentHash = fullHash,
            dealerSealedDeckEnvelope = dealerEnv,
            sealedInitialHandsByPlayer = sealedInitial,
            initialHandSlotsByPlayer = handSlots,
            openingCardEntry = openingEntry,
            initialDrawCursor = cursor + 1,
            nowLogicalMs = 1_500L
        )
        return cmd to entries.associateBy { it.slotRef }
    }

    @Test
    fun deck52And104Scaling_hpkeIsolation_andCommitmentTamperRejection() {
        assertEquals(52, StandardPlayingCard.standardDeck52Codes().distinct().size)
        assertEquals(104, StandardPlayingCard.doubleDeck104Codes().size)

        // 5 players -> 52-card deck
        val players5 = makeParticipants(5)
        val keys5 = players5.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pub5 = keys5.mapValues { it.value.exportPublicKey() }
        val sm5 = HaftKhabisStateMachine(HaftKhabisConfig(), players5, matchSeed)
        val deal5 = HaftKhabisDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm5.state.matchId,
            roundIndex = 1,
            seatOrder = players5.map { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pub5,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(111L)
        ).getOrThrow()
        assertEquals(52, deal5.command.slotCommitments.size)

        // 6 players -> 104-card double deck, 7 cards each, opening card != TWO/EIGHT
        val players6 = makeParticipants(6)
        val keys6 = players6.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pub6 = keys6.mapValues { it.value.exportPublicKey() }
        val sm6 = HaftKhabisStateMachine(HaftKhabisConfig(), players6, matchSeed)
        val deal6 = HaftKhabisDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm6.state.matchId,
            roundIndex = 1,
            seatOrder = players6.map { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pub6,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(222L)
        ).getOrThrow()
        assertEquals(104, deal6.command.slotCommitments.size)
        val openRank = StandardPlayingCard.fromCode(deal6.command.openingCardEntry.cardCode).rank
        assertFalse(openRank == PlayingRank.TWO || openRank == PlayingRank.EIGHT)
        assertTrue(sm6.applyCommand(sessionCtx(players6), ActionId("d6"), deal6.command) is GameTransitionOutcome.Applied)

        val p1Hand = HaftKhabisDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = sm6.state,
            localPlayerId = PlayerId("p1"),
            localHpkeKeyPair = keys6.getValue(PlayerId("p1")),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(7, p1Hand.cards.size)

        // Another player cannot open P1's HPKE ciphertext
        val wrongKey = CardDeckHpkeEngine.openSealedInitialHand(
            context = HaftKhabisDealGenerator.deckContext(roomId, sm6.state.matchId, 1),
            deckEpoch = 1,
            localPlayerId = PlayerId("p1"),
            ciphertext = sm6.state.sealedInitialHandsByPlayer.getValue(PlayerId("p1")),
            localHpkeKeyPair = keys6.getValue(PlayerId("p2")),
            sealerHook = sealer
        )
        assertTrue(wrongKey.isFailure)

        // Playing a card with forged cardCode or salt must be rejected by SHA-256 commitment
        val firstCard = p1Hand.cards.first()
        val forgedEntry = firstCard.toSecretEntry().copy(cardCode = "S_A", salt = ByteArray(16) { 99 })
        val rej = sm6.applyCommand(
            sessionCtx(players6),
            ActionId("forge-1"),
            HaftKhabisCommand.PlayCard(
                playerId = sm6.state.currentTurnPlayerId!!,
                entry = forgedEntry,
                chosenWildSuit = PlayingSuit.SPADES,
                nowLogicalMs = 2_000L
            )
        )
        assertTrue(rej is GameTransitionOutcome.Rejected)
    }

    @Test
    fun allSixSpecialCards_singleCardCalloutAndCatch_reshuffle_andJackFinish2xMultiplier() {
        val players = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val config = HaftKhabisConfig(
            mode = HaftKhabisMode.NEGATIVE_POINTS,
            penaltyLimit = 100,
            turnTimerSeconds = 15,
            enableStackingSevens = true,
            enableEightExtraTurn = true,
            enableTwoTargetPenalty = true,
            enforceSingleCardCallout = true
        )
        val sm = HaftKhabisStateMachine(config, players, matchSeed)

        val (dealCmd, slots) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            handsByPlayer = mapOf(
                p1 to listOf("H_7", "H_8", "S_J", "D_J"),
                p2 to listOf("D_7", "S_2", "S_A", "C_4"),
                p3 to listOf("S_10", "H_5", "D_Q", "S_K")
            ),
            openingCode = "H_3",
            drawPileCodes = listOf("H_9", "D_4", "C_6", "S_4", "H_4"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("s-deal"), dealCmd) is GameTransitionOutcome.Applied)

        val p1Slots = sm.state.handSlotRefsByPlayer.getValue(p1)
        val p2Slots = sm.state.handSlotRefsByPlayer.getValue(p2)
        val p3Slots = sm.state.handSlotRefsByPlayer.getValue(p3)

        // 1. P1 plays H_8 -> gets extra bonus turn!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-1"),
                HaftKhabisCommand.PlayCard(p1, slots.getValue(p1Slots[1]), nowLogicalMs = 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(p1, sm.state.currentTurnPlayerId)
        assertEquals(p1, sm.state.eightBonusActiveForPlayerId)

        // 2. P1 plays H_7 -> pendingDrawCount becomes +2, turn moves to P2
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-2"),
                HaftKhabisCommand.PlayCard(p1, slots.getValue(p1Slots[0]), nowLogicalMs = 2_100L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(2, sm.state.pendingDrawCount)
        assertEquals(p2, sm.state.currentTurnPlayerId)

        // 3. P2 stacks D_7 -> pendingDrawCount becomes +4, turn moves to P3
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-3"),
                HaftKhabisCommand.PlayCard(p2, slots.getValue(p2Slots[0]), nowLogicalMs = 2_200L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(4, sm.state.pendingDrawCount)
        assertEquals(p3, sm.state.currentTurnPlayerId)

        // 4. P3 accepts +4 penalty -> pendingDrawRequest created -> dealer fulfills -> turn moves back to P1
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-4"),
                HaftKhabisCommand.AcceptPendingPenalty(p3, 2_300L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(4, sm.state.pendingDrawRequest?.count)
        val dealerEntries = HaftKhabisDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = sm.state,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = keys.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        val fulfillPenalty = HaftKhabisDealGenerator.fulfillPendingDraw(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = dealerEntries,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_400L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("m-4f"), fulfillPenalty) is GameTransitionOutcome.Applied)
        assertEquals(8, sm.state.handCountsByPlayer[p3])
        assertEquals(p1, sm.state.currentTurnPlayerId)

        // Verify P1 cannot decrypt P3's sealed penalty draw
        val wrongDrawDecrypt = CardDeckHpkeEngine.openSealedDrawPayload(
            context = HaftKhabisDealGenerator.deckContext(roomId, sm.state.matchId, 1),
            drawSeq = fulfillPenalty.drawSeq,
            localPlayerId = p3,
            ciphertext = fulfillPenalty.sealedHandCiphertext,
            localHpkeKeyPair = keys.getValue(p1),
            sealerHook = sealer
        )
        assertTrue(wrongDrawDecrypt.isFailure)

        // 5. P1 plays S_J (Wild suit change -> SPADES), drops to 1 card (D_J) WITHOUT calling SingleCard -> vulnerable!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-5"),
                HaftKhabisCommand.PlayCard(
                    playerId = p1,
                    entry = slots.getValue(p1Slots[2]),
                    chosenWildSuit = PlayingSuit.SPADES,
                    nowLogicalMs = 2_500L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(PlayingSuit.SPADES, sm.state.activeSuit)
        assertEquals(p1, sm.state.singleCardVulnerablePlayerId)
        assertEquals(p2, sm.state.currentTurnPlayerId)

        // 6. P3 catches P1 before P2 plays! Only 1 slot remains in epoch 1 (H_4) -> fulfills directly!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-6"),
                HaftKhabisCommand.CatchForgotSingleCard(catcherPlayerId = p3, targetPlayerId = p1, nowLogicalMs = 2_550L)
            ) is GameTransitionOutcome.Applied
        )
        val catchFulfill = HaftKhabisDealGenerator.fulfillPendingDraw(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = dealerEntries,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_600L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("m-6f"), catchFulfill) is GameTransitionOutcome.Applied)
        assertEquals(2, sm.state.handCountsByPlayer[p1])

        // 7. P2 plays S_2 (matches SPADES) targeting P3 with +1 HPKE penalty.
        // Epoch 1 now has 0 remaining slots, so dealer MUST reshuffle discards into epoch 2 first!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-7"),
                HaftKhabisCommand.PlayCard(
                    playerId = p2,
                    entry = slots.getValue(p2Slots[1]),
                    penaltyTargetPlayerId = p3,
                    nowLogicalMs = 2_700L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(HaftKhabisDealGenerator.needsReshuffleForPendingDraw(sm.state))
        val reshuffle = HaftKhabisDealGenerator.prepareDeckReshuffle(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = dealerEntries,
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_750L,
            sealerHook = sealer,
            random = DeterministicRandom(333L)
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("m-7r"), reshuffle.command) is GameTransitionOutcome.Applied)
        val epoch2Map = HaftKhabisDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = sm.state,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = keys.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        val twoFulfill = HaftKhabisDealGenerator.fulfillPendingDraw(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = epoch2Map,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_800L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("m-7f"), twoFulfill) is GameTransitionOutcome.Applied)
        assertEquals(9, sm.state.handCountsByPlayer[p3])
        assertEquals(p3, sm.state.currentTurnPlayerId)

        // 8. P3 plays S_10 (matches SPADES, Reverse -> COUNTER_CLOCKWISE, next turn = P2!)
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-8"),
                HaftKhabisCommand.PlayCard(p3, slots.getValue(p3Slots[0]), nowLogicalMs = 2_900L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(HaftKhabisPlayDirection.COUNTER_CLOCKWISE, sm.state.playDirection)
        assertEquals(p2, sm.state.currentTurnPlayerId)

        // 9. P2 plays S_A (matches SPADES, Skip -> skips P1 in counter-clockwise, back to P3)
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-9"),
                HaftKhabisCommand.PlayCard(p2, slots.getValue(p2Slots[2]), nowLogicalMs = 3_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(p3, sm.state.currentTurnPlayerId)
        assertEquals(1, sm.state.handCountsByPlayer[p2])

        // 10. Verify timer expiry + draw + pass in counter-clockwise direction
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-timer"),
                HaftKhabisCommand.ExpireTurnTimer(
                    expectedTurnCounter = sm.state.turnCounter,
                    nowLogicalMs = 3_000L + 15_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        val p3DrawFulfill = HaftKhabisDealGenerator.fulfillPendingDraw(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = epoch2Map,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 18_100L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("m-10f"), p3DrawFulfill) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(ctx, ActionId("m-10p"), HaftKhabisCommand.PassAfterDraw(p3, 18_200L)) is GameTransitionOutcome.Applied)
        assertEquals(p2, sm.state.currentTurnPlayerId) // Counter-clockwise from P3 -> P2
        assertEquals(HaftKhabisPhase.PLAYING, sm.state.phase)
    }

    @Test
    fun jackFinishApplies2xOpponentPenaltyMultiplier_andLowestPenaltyWinsMatch() {
        val players = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val config = HaftKhabisConfig(
            mode = HaftKhabisMode.NEGATIVE_POINTS,
            penaltyLimit = 50,
            enforceSingleCardCallout = true
        )
        val sm = HaftKhabisStateMachine(config, players, matchSeed)

        val (dealCmd, slots) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            handsByPlayer = mapOf(
                p1 to listOf("D_J"),
                p2 to listOf("S_A", "H_Q"), // 11 + 3 = 14 -> doubled to 28
                p3 to listOf("C_K", "S_J", "D_5") // 4 + 20 + 5 = 29 -> doubled to 58 (>= 50 -> MATCH_FINISHED)
            ),
            openingCode = "H_3",
            drawPileCodes = listOf("H_9", "D_4"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("j-deal"), dealCmd) is GameTransitionOutcome.Applied)

        val p1Slot = sm.state.handSlotRefsByPlayer.getValue(p1).single()
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("j-win"),
                HaftKhabisCommand.PlayCard(
                    playerId = p1,
                    entry = slots.getValue(p1Slot),
                    chosenWildSuit = PlayingSuit.DIAMONDS,
                    nowLogicalMs = 2_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(HaftKhabisPhase.ROUND_REVEAL_PENDING, sm.state.phase)

        val dealerEntries = HaftKhabisDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = sm.state,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = keys.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        val revealCmd = HaftKhabisDealGenerator.buildRoundRevealCommand(
            matchState = sm.state,
            entriesBySlotRef = dealerEntries,
            nowLogicalMs = 2_100L
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("j-rev"), revealCmd) is GameTransitionOutcome.Applied)

        assertEquals(HaftKhabisPhase.MATCH_FINISHED, sm.state.phase)
        val round = sm.state.completedRounds.single()
        assertTrue(round.jackFinishMultiplierApplied)
        assertEquals(28, round.opponentPenaltyPoints[p2])
        assertEquals(58, round.opponentPenaltyPoints[p3])
        assertEquals(0, sm.state.cumulativePenaltyScores[p1])

        // Standings sorted ascending (lowest penalty = rank 1)
        assertEquals(p1, sm.finalStandings[0].playerId)
        assertEquals(1, sm.finalStandings[0].rank)
        assertEquals(0, sm.finalStandings[0].totalScore)
        assertEquals(p2, sm.finalStandings[1].playerId)
        assertEquals(28, sm.finalStandings[1].totalScore)
        assertEquals(p3, sm.finalStandings[2].playerId)
        assertEquals(58, sm.finalStandings[2].totalScore)
    }

    @Test
    fun codecRoundTrip_andCorruptionSafety_plusParticipantDeparture() {
        val players = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = HaftKhabisStateMachine(HaftKhabisConfig(), players, matchSeed)
        val deal = HaftKhabisDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            dealerPlayerId = p1,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(444L)
        ).getOrThrow()

        val encoded = HaftKhabisBinaryCodec.encodePayload(deal.command)
        val decoded = HaftKhabisBinaryCodec.decodePayload(encoded)
        assertEquals(deal.command, decoded)

        // Corrupt magic header
        val bad = encoded.copyOf().also { it[0] = 0x00 }
        assertTrue(runCatching { HaftKhabisBinaryCodec.decodePayload(bad) }.isFailure)

        // Roundtrip other command variants
        val chooseCmd = HaftKhabisCommand.ChooseOpeningSuit(p1, PlayingSuit.HEARTS, 1_100L)
        assertEquals(chooseCmd, HaftKhabisBinaryCodec.decodePayload(HaftKhabisBinaryCodec.encodePayload(chooseCmd)))

        val fulfillCmd = HaftKhabisCommand.FulfillSealedDraw(
            drawSeq = 2,
            targetPlayerId = p2,
            slotRefs = listOf(DeckSlotRef(1, 22)),
            sealedHandCiphertext = byteArrayOf(1, 2, 3, 4),
            nowLogicalMs = 1_200L
        )
        assertEquals(fulfillCmd, HaftKhabisBinaryCodec.decodePayload(HaftKhabisBinaryCodec.encodePayload(fulfillCmd)))

        // Apply deal and test participant leave + early termination
        assertTrue(sm.applyCommand(ctx, ActionId("c-deal"), deal.command) is GameTransitionOutcome.Applied)
        val leftOutcome = sm.onParticipantStatusChanged(ctx, p2, ParticipantStatus.LEFT)
        assertNotNull(leftOutcome)
        assertFalse(p2 in sm.state.activePlayerIds)
        val earlyOutcome = sm.onEarlyTermination(ctx)
        assertTrue(earlyOutcome is GameTransitionOutcome.Applied)
        assertEquals(HaftKhabisPhase.MATCH_FINISHED, sm.state.phase)
    }

    @Test
    fun leaveExcludesDepartedFromStandings_andCommitDeckReshuffleValidatesIntegrity() {
        val players = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        // 1. Round 1 ends with p1=0, p2=14, p3=10 (< 50 target, so Round 2 starts).
        //    Then p1 and p3 leave -> p2 is sole survivor and MUST rank #1 (not beaten by departed p1).
        val sm = HaftKhabisStateMachine(HaftKhabisConfig(penaltyLimit = 50), players, matchSeed)
        val (dealCmd, slots) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            handsByPlayer = mapOf(
                p1 to listOf("D_9"),
                p2 to listOf("S_A", "H_Q"), // 11 + 3 = 14
                p3 to listOf("D_6", "C_4")  // 6 + 4 = 10
            ),
            openingCode = "D_3",
            drawPileCodes = listOf("H_9", "D_4"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("hk-v-deal"), dealCmd) is GameTransitionOutcome.Applied)

        // Validate CommitDeckReshuffle rejects wrong slotCommitments size and invalid hash length
        val oldEpoch = sm.state.currentEpoch!!
        val unconsumed = (oldEpoch.totalSlots - oldEpoch.nextDrawCursor).coerceAtLeast(0)
        assertTrue(unconsumed == 2)
        val badSizeReshuffle = HaftKhabisCommand.CommitDeckReshuffle(
            newDeckEpoch = oldEpoch.deckEpoch + 1,
            recycledDiscardSlots = emptyList(),
            slotCommitments = List(unconsumed + 1) { ByteArray(32) { 1 } },
            fullDeckCommitmentHash = ByteArray(32) { 2 },
            dealerSealedDeckEnvelope = byteArrayOf(1, 2, 3),
            nowLogicalMs = 1_500L
        )
        assertTrue(sm.applyCommand(ctx, ActionId("hk-bad-size"), badSizeReshuffle) is GameTransitionOutcome.Rejected)

        val badHashReshuffle = HaftKhabisCommand.CommitDeckReshuffle(
            newDeckEpoch = oldEpoch.deckEpoch + 1,
            recycledDiscardSlots = emptyList(),
            slotCommitments = List(unconsumed) { ByteArray(16) { 1 } },
            fullDeckCommitmentHash = ByteArray(32) { 2 },
            dealerSealedDeckEnvelope = byteArrayOf(1, 2, 3),
            nowLogicalMs = 1_510L
        )
        assertTrue(sm.applyCommand(ctx, ActionId("hk-bad-hash"), badHashReshuffle) is GameTransitionOutcome.Rejected)

        // Finish Round 1 normally so p1 has 0 pts and p2 has 14 pts
        val p1Slot = sm.state.handSlotRefsByPlayer.getValue(p1).single()
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("hk-v-play"),
                HaftKhabisCommand.PlayCard(
                    playerId = p1,
                    entry = slots.getValue(p1Slot),
                    chosenWildSuit = null,
                    nowLogicalMs = 2_000L
                )
            ) is GameTransitionOutcome.Applied
        )
        val dealerEntries = HaftKhabisDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = sm.state,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = keys.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        val revealCmd = HaftKhabisDealGenerator.buildRoundRevealCommand(
            matchState = sm.state,
            entriesBySlotRef = dealerEntries,
            nowLogicalMs = 2_100L
        ).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("hk-v-rev"), revealCmd) is GameTransitionOutcome.Applied)
        assertEquals(HaftKhabisPhase.ROUND_RESULTS, sm.state.phase)

        // Dealer p1 leaves -> dealerUnavailable becomes true -> reshuffle rejected
        assertNotNull(sm.onParticipantStatusChanged(ctx, p1, ParticipantStatus.LEFT))
        val unavailDealerReshuffle = HaftKhabisCommand.CommitDeckReshuffle(
            newDeckEpoch = oldEpoch.deckEpoch + 1,
            recycledDiscardSlots = emptyList(),
            slotCommitments = List(unconsumed) { ByteArray(32) { 1 } },
            fullDeckCommitmentHash = ByteArray(32) { 2 },
            dealerSealedDeckEnvelope = byteArrayOf(1, 2, 3),
            nowLogicalMs = 2_200L
        )
        assertTrue(sm.applyCommand(ctx, ActionId("hk-no-dealer"), unavailDealerReshuffle) is GameTransitionOutcome.Rejected)

        // p3 also leaves -> p2 is sole survivor and MUST be rank 1 in finalStandings
        val finishOutcome = sm.onParticipantStatusChanged(ctx, p3, ParticipantStatus.LEFT)
        assertTrue(finishOutcome is GameTransitionOutcome.Applied)
        assertEquals(HaftKhabisPhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(1, sm.finalStandings.size)
        assertEquals(p2, sm.finalStandings.single().playerId)
        assertEquals(1, sm.finalStandings.single().rank)
    }

    @Test
    fun phase106_hardBotWeightsWildSuitByPenaltyAndActions() {
        val hand = listOf(
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.THREE), ByteArray(16) { 1 }),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR), ByteArray(16) { 2 }),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.KING), ByteArray(16) { 3 }),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.SEVEN), ByteArray(16) { 4 })
        )
        val picked = HaftKhabisBotAi.chooseOpeningSuit(hand, com.example.domain.model.BotDifficulty.HARD)
        assertEquals(PlayingSuit.SPADES, picked)
    }

    @Test
    fun phase106_hardBotShedsJackAgainstOneCardOpponentAndSavesSevenEarly() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val jackEntry = HaftKhabisLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.JACK), ByteArray(16) { 1 })
        val lowEntry = HaftKhabisLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.THREE), ByteArray(16) { 2 })
        val sevenEntry = HaftKhabisLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), ByteArray(16) { 3 })
        val extraHeart = HaftKhabisLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FIVE), ByteArray(16) { 4 })
        val extraClub = HaftKhabisLocalCardEntry(DeckSlotRef(1, 4), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.SIX), ByteArray(16) { 5 })

        val urgentState = HaftKhabisMatchState(
            matchId = "hk-ai-urgent",
            config = HaftKhabisConfig(mode = HaftKhabisMode.NEGATIVE_POINTS),
            phase = HaftKhabisPhase.PLAYING,
            seatOrder = listOf(p1, p2),
            activePlayerIds = setOf(p1, p2),
            currentTurnPlayerId = p1,
            topDiscardCard = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FOUR),
            activeSuit = PlayingSuit.HEARTS,
            handCountsByPlayer = mapOf(p1 to 2, p2 to 1)
        )
        val urgentDecision = HaftKhabisBotAi.chooseNextMove(
            state = urgentState,
            botId = p1,
            handEntries = listOf(jackEntry, lowEntry),
            difficulty = com.example.domain.model.BotDifficulty.HARD
        ) as HaftKhabisBotAi.BotDecision.PlayCard
        assertEquals(PlayingRank.JACK, urgentDecision.entry.card.rank)

        val finishComboState = urgentState.copy(
            matchId = "hk-ai-combo",
            handCountsByPlayer = mapOf(p1 to 2, p2 to 4)
        )
        val comboDecision = HaftKhabisBotAi.chooseNextMove(
            state = finishComboState,
            botId = p1,
            handEntries = listOf(
                jackEntry,
                HaftKhabisLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.ACE), ByteArray(16) { 3 })
            ),
            difficulty = com.example.domain.model.BotDifficulty.HARD
        ) as HaftKhabisBotAi.BotDecision.PlayCard
        assertEquals(PlayingRank.ACE, comboDecision.entry.card.rank)
    }
}
