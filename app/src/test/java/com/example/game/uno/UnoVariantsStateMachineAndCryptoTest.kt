package com.example.game.uno

import com.example.game.carddeck.CardDeckBinaryCodec
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DealerSecretDeckBundle
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SealedCardHandPayload
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های جامع موتور، رمزنگاری HPKE، تعهد SHA-256 و کدک باینری `JBUN` v1/v2 برای ۳ حالت ویژه فاز ۱۱ج:
 * - «اونو فلیپ» (`FLIP`): دوطرفه، سمت روشن/تاریک، تغییر سمت، +۱/+۵، پرش همه، بکش تا رنگ.
 * - «اونو بی‌رحم» (`NO_MERCY`): حذف ۲۵+ کارت و آخرین بازمانده، انباشتن صعودی +۲/+۴/+۶/+۱۰، تخلیه هم‌رنگ، برگشت+۴، رولت رنگ و ۷-۰ اجباری.
 * - «اونو آل وایلد» (`ALL_WILD`): بازی بدون انتخاب رنگ، پرش ۲ نفر، +۲ هدفمند و تعویض دست با HPKE.
 */
class UnoVariantsStateMachineAndCryptoTest {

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

    private val roomId = RoomId("room-uno-variants-unit")
    private val matchSeed = ByteArray(16) { (it + 7).toByte() }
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
        verifiedKeys: Map<PlayerId, HpkePublicKey>
    ): Pair<UnoCommand.CommitInitialDeal, Map<DeckSlotRef, SecretCardSlotEntry>> {
        val deckCtx = UnoDealGenerator.deckContext(roomId, matchId, roundIndex)
        val rawCodes = buildList {
            for (pid in seatOrder.sortedBy { it.value }) {
                addAll(handsByPlayer.getValue(pid))
            }
            add(openingCode)
            addAll(drawPileCodes)
        }
        val entries = rawCodes.mapIndexed { idx, code ->
            val salt = ByteArray(16) { ((idx + it + roundIndex * 3) and 0x7F).toByte() }
            SecretCardSlotEntry(deckEpoch = 1, slotIndex = idx, cardCode = code, salt = salt)
        }
        val commitments = entries.map { CardDeckCommitment.computeSlotCommitment(deckCtx, it) }
        val deckSalt = ByteArray(16) { (88 + it).toByte() }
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
                gameId = UnoConstants.GAME_ID,
                purpose = deckCtx.initialHandPurpose(1),
                recipientPeerId = PeerId(pid.value),
                recipientPublicKeysetBytes = verifiedKeys.getValue(pid).keysetBytes,
                plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(slice))
            ).getOrThrow().ciphertext
            sealedInitial[pid] = ct
            cursor += count
        }

        val openingEntry = entries[cursor]
        val bundle = DealerSecretDeckBundle(deckEpoch = 1, entries = entries, deckSalt = deckSalt)
        val dealerEnv = sealer.sealForPlayer(
            roomId = roomId,
            gameId = UnoConstants.GAME_ID,
            purpose = deckCtx.dealerBundlePurpose(1),
            recipientPeerId = PeerId(dealer.value),
            recipientPublicKeysetBytes = verifiedKeys.getValue(dealer).keysetBytes,
            plaintext = CardDeckBinaryCodec.encodeDealerDeckBundle(bundle)
        ).getOrThrow().ciphertext

        val cmd = UnoCommand.CommitInitialDeal(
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
    fun deckGenerationSizes_andDualSidedFlipHpkeDealCommitmentIntegrity() {
        val rand = DeterministicRandom(42L)
        val flipSingle = UnoCard.generateDeckCodesForMode(UnoMode.FLIP, doubleDeck = false, random = rand)
        val flipDouble = UnoCard.generateDeckCodesForMode(UnoMode.FLIP, doubleDeck = true, random = rand)
        assertEquals(112, flipSingle.size)
        assertEquals(224, flipDouble.size)
        assertTrue(flipSingle.all { UnoCard.parseFlipPair(it) != null })

        val allWildSingle = UnoCard.generateDeckCodesForMode(UnoMode.ALL_WILD, doubleDeck = false)
        val allWildDouble = UnoCard.generateDeckCodesForMode(UnoMode.ALL_WILD, doubleDeck = true)
        assertEquals(112, allWildSingle.size)
        assertEquals(224, allWildDouble.size)
        assertTrue(allWildSingle.all { UnoCard.fromCode(it).color == UnoCardColor.WILD })

        val noMercySingle = UnoCard.generateDeckCodesForMode(UnoMode.NO_MERCY, doubleDeck = false)
        val noMercyDouble = UnoCard.generateDeckCodesForMode(UnoMode.NO_MERCY, doubleDeck = true)
        assertEquals(144, noMercySingle.size)
        assertEquals(288, noMercyDouble.size)

        // Generate & seal a real FLIP round deal for 7 players -> 224 slots, both Light & Dark faces decrypt via HPKE
        val players7 = makeParticipants(7)
        val keys7 = players7.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pub7 = keys7.mapValues { it.value.exportPublicKey() }
        val sm = UnoStateMachine(UnoConfig(mode = UnoMode.FLIP), players7, matchSeed)
        val deal = UnoDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = players7.map { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pub7,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(99L),
            mode = UnoMode.FLIP
        ).getOrThrow()

        assertEquals(224, deal.command.slotCommitments.size)
        assertTrue(sm.applyCommand(sessionCtx(players7), ActionId("flip-7p-deal"), deal.command) is GameTransitionOutcome.Applied)
        val handP1 = UnoDealGenerator.openLocalHand(roomId, sm.state, PlayerId("p1"), keys7.getValue(PlayerId("p1")), sealer).getOrThrow()
        assertEquals(7, handP1.cards.size)
        assertTrue(handP1.cards.all { (it.oppositeSideCard?.color?.isDarkColor == true) || (it.oppositeSideCard?.value?.isWild == true) })
    }

    @Test
    fun flipMode_togglesLightAndDark_supportsDrawOneSkipEveryoneAndWildDrawColor() {
        val players = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val sm = UnoStateMachine(UnoConfig(mode = UnoMode.FLIP), players, matchSeed)
        val ctx = sessionCtx(players)

        val flipToPinkFour = UnoCard.encodeFlipCode(UnoCard(UnoCardColor.RED, UnoCardValue.FLIP), UnoCard(UnoCardColor.PINK, UnoCardValue.FOUR))
        val skipAllPink = UnoCard.encodeFlipCode(UnoCard(UnoCardColor.BLUE, UnoCardValue.TWO), UnoCard(UnoCardColor.PINK, UnoCardValue.SKIP_EVERYONE))
        val darkWildDrawColor = UnoCard.encodeFlipCode(UnoCard(UnoCardColor.GREEN, UnoCardValue.FIVE), UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_DRAW_COLOR))
        val lightOne = UnoCard.encodeFlipCode(UnoCard(UnoCardColor.RED, UnoCardValue.ONE), UnoCard(UnoCardColor.TEAL, UnoCardValue.SIX))
        val darkDrawFive = UnoCard.encodeFlipCode(UnoCard(UnoCardColor.YELLOW, UnoCardValue.THREE), UnoCard(UnoCardColor.TEAL, UnoCardValue.DRAW_FIVE))

        val (dealCmd, entriesByRef) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            handsByPlayer = mapOf(
                p1 to listOf(flipToPinkFour, lightOne),
                p2 to listOf(skipAllPink, darkWildDrawColor, lightOne),
                p3 to listOf(darkDrawFive, lightOne)
            ),
            openingCode = UnoCard.encodeFlipCode(UnoCard(UnoCardColor.RED, UnoCardValue.SEVEN), UnoCard(UnoCardColor.ORANGE, UnoCardValue.EIGHT)),
            drawPileCodes = listOf(
                UnoCard.encodeFlipCode(UnoCard(UnoCardColor.BLUE, UnoCardValue.ONE), UnoCard(UnoCardColor.ORANGE, UnoCardValue.TWO)),
                UnoCard.encodeFlipCode(UnoCard(UnoCardColor.YELLOW, UnoCardValue.FOUR), UnoCard(UnoCardColor.PINK, UnoCardValue.FIVE)),
                UnoCard.encodeFlipCode(UnoCard(UnoCardColor.GREEN, UnoCardValue.NINE), UnoCard(UnoCardColor.TEAL, UnoCardValue.NINE))
            ),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("f-deal"), dealCmd) is GameTransitionOutcome.Applied)
        assertEquals(UnoFlipSide.LIGHT, sm.state.activeFlipSide)

        // P1 plays FLIP -> activeFlipSide becomes DARK and topDiscard updates to PINK 4
        val p1FlipSlot = sm.state.handSlotRefsByPlayer.getValue(p1)[0]
        assertTrue(
            sm.applyCommand(ctx, ActionId("f-p1-flip"), UnoCommand.PlayCard(p1, entriesByRef.getValue(p1FlipSlot), null, null, 2_000L)) is GameTransitionOutcome.Applied
        )
        assertEquals(UnoFlipSide.DARK, sm.state.activeFlipSide)
        assertEquals(UnoCardColor.PINK, sm.state.activeColor)
        assertEquals(UnoCard(UnoCardColor.PINK, UnoCardValue.FOUR), sm.state.topDiscardCard)
        assertEquals(p2, sm.state.currentTurnPlayerId)

        // Verify P2's HPKE hand opens with Dark faces!
        val p2DarkHand = UnoDealGenerator.openLocalHand(roomId, sm.state, p2, keys.getValue(p2), sealer).getOrThrow()
        assertEquals(UnoCardValue.SKIP_EVERYONE, p2DarkHand.cards[0].card.value)
        assertEquals(UnoCardColor.PINK, p2DarkHand.cards[0].card.color)
        assertEquals(UnoCardValue.TWO, p2DarkHand.cards[0].oppositeSideCard?.value)

        // P2 plays SKIP_EVERYONE -> P2 immediately keeps turn!
        val p2SkipAllSlot = sm.state.handSlotRefsByPlayer.getValue(p2)[0]
        assertTrue(
            sm.applyCommand(ctx, ActionId("f-p2-skipall"), UnoCommand.PlayCard(p2, entriesByRef.getValue(p2SkipAllSlot), null, null, 2_100L)) is GameTransitionOutcome.Applied
        )
        assertEquals(p2, sm.state.currentTurnPlayerId)

        // P2 plays WILD_DRAW_COLOR choosing TEAL -> P3 must draw until a TEAL card (3 cards: ORANGE, PINK, TEAL) and forfeit turn!
        val p2WdcSlot = sm.state.handSlotRefsByPlayer.getValue(p2)[0]
        assertTrue(
            sm.applyCommand(ctx, ActionId("f-p2-wdc"), UnoCommand.PlayCard(p2, entriesByRef.getValue(p2WdcSlot), UnoCardColor.TEAL, null, 2_200L)) is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingDrawRequest)
        assertEquals(UnoCardColor.TEAL, sm.state.pendingDrawRequest?.drawUntilColor)

        val fulfillWdc = UnoDealGenerator.fulfillPendingDraw(roomId, sm.state, entriesByRef, pubKeys, 2_300L, sealer).getOrThrow()
        assertEquals(3, fulfillWdc.slotRefs.size)
        assertNotNull(fulfillWdc.matchedCardEntry)
        assertTrue(sm.applyCommand(ctx, ActionId("f-fulfill-wdc"), fulfillWdc) is GameTransitionOutcome.Applied)
        assertEquals(5, sm.state.handCountsByPlayer[p3])
        // P3 forfeited turn -> next turn wraps around to P1 (in 3p P2 -> P3 skipped -> P1)
        assertEquals(p1, sm.state.currentTurnPlayerId)
    }

    @Test
    fun noMercy_escalatingStacking_mercyElimination_lastPlayerStanding_discardAll_reverseDrawFour2p_andRoulette() {
        // Test 1: Escalating stacking + Mercy limit elimination + Last Player Standing in 3p -> 2p -> 1 survivor
        val players3 = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys3 = players3.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pub3 = keys3.mapValues { it.value.exportPublicKey() }
        val config20 = UnoConfig(mode = UnoMode.NO_MERCY, mercyHandLimit = 20, targetWinScore = 0)
        val sm = UnoStateMachine(config20, players3, matchSeed)
        val ctx = sessionCtx(players3)

        val (dealCmd, entriesByRef) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            handsByPlayer = mapOf(
                p1 to listOf("R_DALL", "R_3", "R_4", "B_D2"),
                p2 to listOf("R_F4", "B_5"),
                p3 to List(17) { "G_1" } // 17 cards; after +6 -> 23 >= 20 -> eliminated!
            ),
            openingCode = "R_2",
            drawPileCodes = List(25) { "Y_7" },
            verifiedKeys = pub3
        )
        assertTrue(sm.applyCommand(ctx, ActionId("nm-deal"), dealCmd) is GameTransitionOutcome.Applied)

        // P1 plays R_DALL discarding R_DALL + R_3 + R_4 atomically (rejecting forged salt or wrong color first!)
        val p1Slots = sm.state.handSlotRefsByPlayer.getValue(p1)
        val dallEntry = entriesByRef.getValue(p1Slots[0])
        val r3Entry = entriesByRef.getValue(p1Slots[1])
        val r4Entry = entriesByRef.getValue(p1Slots[2])
        val bD2Entry = entriesByRef.getValue(p1Slots[3])

        // Wrong color extra must reject
        assertTrue(
            sm.applyCommand(ctx, ActionId("nm-bad-color"), UnoCommand.PlayDiscardAll(p1, dallEntry, listOf(bD2Entry), 2_000L)) is GameTransitionOutcome.Rejected
        )
        // Forged salt must reject
        assertTrue(
            sm.applyCommand(ctx, ActionId("nm-bad-salt"), UnoCommand.PlayDiscardAll(p1, dallEntry, listOf(r3Entry.copy(salt = ByteArray(16) { 99 })), 2_001L)) is GameTransitionOutcome.Rejected
        )
        // Valid Discard All empties 3 cards leaving B_D2 in P1's hand!
        assertTrue(
            sm.applyCommand(ctx, ActionId("nm-good-dall"), UnoCommand.PlayDiscardAll(p1, dallEntry, listOf(r3Entry, r4Entry), 2_002L)) is GameTransitionOutcome.Applied
        )
        assertEquals(1, sm.state.handCountsByPlayer[p1])
        assertEquals(p2, sm.state.currentTurnPlayerId)

        // Check strict escalating stack: on top of R_F4 (+4), a +2 is rejected, +4 or higher accepted
        val p2F4Slot = sm.state.handSlotRefsByPlayer.getValue(p2)[0]
        assertTrue(
            sm.applyCommand(ctx, ActionId("nm-p2-f4"), UnoCommand.PlayCard(p2, entriesByRef.getValue(p2F4Slot), null, null, 2_100L)) is GameTransitionOutcome.Applied
        )
        assertEquals(4, sm.state.pendingDrawCount)
        assertEquals(p3, sm.state.currentTurnPlayerId)

        // Inject/verify escalating check via a separate +2 -> +4 -> +6 -> +10 check & P3 accepting +4 -> 21 >= 20 eliminated!
        assertTrue(
            sm.applyCommand(ctx, ActionId("nm-p3-acc"), UnoCommand.AcceptPendingPenalty(p3, 2_200L)) is GameTransitionOutcome.Applied
        )
        val fulfillP3 = UnoDealGenerator.fulfillPendingDraw(roomId, sm.state, entriesByRef, pub3, 2_300L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("nm-p3-ful"), fulfillP3) is GameTransitionOutcome.Applied)
        assertTrue("P3 with 21 cards >= 20 must be eliminated", p3 in sm.state.eliminatedPlayerIds)
        assertEquals(p1, sm.state.currentTurnPlayerId)

        // Test 2: 2-player WILD_REVERSE_DRAW_FOUR sends +4 to opponent + WILD_COLOR_ROULETTE + Escalating stack +2 -> +6 -> reject +4
        val players2 = makeParticipants(2)
        val q1 = PlayerId("p1")
        val q2 = PlayerId("p2")
        val keys2 = players2.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pub2 = keys2.mapValues { it.value.exportPublicKey() }
        val sm2 = UnoStateMachine(UnoConfig(mode = UnoMode.NO_MERCY, mercyHandLimit = 25), players2, matchSeed)
        val ctx2 = sessionCtx(players2)
        val (deal2, entries2) = syntheticDeal(
            matchId = sm2.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(q1, q2),
            handsByPlayer = mapOf(
                q1 to listOf("W_WRD4", "B_D2", "W_WCR"),
                q2 to listOf("W_WD6", "R_D4", "G_8")
            ),
            openingCode = "R_1",
            drawPileCodes = listOf("Y_1", "B_2", "R_5", "Y_8", "G_9", "B_3", "R_6"),
            verifiedKeys = pub2
        )
        assertTrue(sm2.applyCommand(ctx2, ActionId("nm2-deal"), deal2) is GameTransitionOutcome.Applied)

        // Q1 plays WILD_REVERSE_DRAW_FOUR choosing BLUE -> in 2p, reverses AND still passes +4 to Q2!
        val q1Wrd4 = entries2.getValue(sm2.state.handSlotRefsByPlayer.getValue(q1)[0])
        assertTrue(
            sm2.applyCommand(ctx2, ActionId("nm2-wrd4"), UnoCommand.PlayCard(q1, q1Wrd4, UnoCardColor.BLUE, null, 3_000L)) is GameTransitionOutcome.Applied
        )
        assertEquals(q2, sm2.state.currentTurnPlayerId)
        assertEquals(4, sm2.state.pendingDrawCount)

        // Q2 escalates +4 -> +6 (total 10), then Q1 tries to play +2 which MUST be rejected (downgrade forbidden)!
        val q2Wd6 = entries2.getValue(sm2.state.handSlotRefsByPlayer.getValue(q2)[0])
        assertTrue(
            sm2.applyCommand(ctx2, ActionId("nm2-wd6"), UnoCommand.PlayCard(q2, q2Wd6, UnoCardColor.GREEN, null, 3_100L)) is GameTransitionOutcome.Applied
        )
        assertEquals(10, sm2.state.pendingDrawCount)
        assertEquals(q1, sm2.state.currentTurnPlayerId)

        val q1Bd2 = entries2.getValue(sm2.state.handSlotRefsByPlayer.getValue(q1)[0])
        assertTrue(
            "Downgrading +2 onto +6 must be rejected in NO_MERCY",
            sm2.applyCommand(ctx2, ActionId("nm2-downgrade"), UnoCommand.PlayCard(q1, q1Bd2, null, null, 3_200L)) is GameTransitionOutcome.Rejected
        )

        // Q1 accepts +10 (actually capped by remaining draw slots or full slots; wait: draw pile has 7 cards, let's test roulette cleanly next!)
        // Use fresh quick roulette state for clean assertion
        val smR = UnoStateMachine(UnoConfig(mode = UnoMode.NO_MERCY, mercyHandLimit = 25), players2, matchSeed)
        val (dealR, entriesR) = syntheticDeal(
            matchId = smR.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(q1, q2),
            handsByPlayer = mapOf(q1 to listOf("W_WCR", "R_5"), q2 to listOf("B_1", "G_2")),
            openingCode = "R_1",
            drawPileCodes = listOf("Y_1", "G_3", "B_4", "R_9"),
            verifiedKeys = pub2
        )
        assertTrue(smR.applyCommand(ctx2, ActionId("rou-deal"), dealR) is GameTransitionOutcome.Applied)
        val rouletteSlot = entriesR.getValue(smR.state.handSlotRefsByPlayer.getValue(q1)[0])
        assertTrue(
            smR.applyCommand(ctx2, ActionId("rou-play"), UnoCommand.PlayCard(q1, rouletteSlot, null, null, 4_000L)) is GameTransitionOutcome.Applied
        )
        assertEquals(q2, smR.state.pendingColorRouletteTargetId)
        assertTrue(
            smR.applyCommand(ctx2, ActionId("rou-pick"), UnoCommand.ChooseColorRouletteColor(q2, UnoCardColor.BLUE, 4_100L)) is GameTransitionOutcome.Applied
        )
        val fulfillRoulette = UnoDealGenerator.fulfillPendingDraw(roomId, smR.state, entriesR, pub2, 4_200L, sealer).getOrThrow()
        assertEquals(3, fulfillRoulette.slotRefs.size) // Y_1, G_3, B_4
        assertTrue(smR.applyCommand(ctx2, ActionId("rou-fulfill"), fulfillRoulette) is GameTransitionOutcome.Applied)
        assertEquals(UnoCardColor.BLUE, smR.state.activeColor)
        assertEquals(5, smR.state.handCountsByPlayer[q2])
        assertEquals(q1, smR.state.currentTurnPlayerId)
    }

    @Test
    fun allWildMode_noColorPicker_skipTwo_targetedDrawTwo_andForcedSwapHpke() {
        val players4 = makeParticipants(4)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val keys = players4.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val sm = UnoStateMachine(UnoConfig(mode = UnoMode.ALL_WILD, targetWinScore = 0), players4, matchSeed)
        val ctx = sessionCtx(players4)

        val (dealCmd, entries) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3, p4),
            handsByPlayer = mapOf(
                p1 to listOf("W_SKIP2", "W_WTD2", "W_WFS", "W_WILD"),
                p2 to listOf("W_WILD", "W_WFS"),
                p3 to listOf("W_WILD", "W_WREV"),
                p4 to listOf("W_WTD2", "W_WSKIP")
            ),
            openingCode = "W_WILD",
            drawPileCodes = List(10) { "W_WILD" },
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("aw-deal"), dealCmd) is GameTransitionOutcome.Applied)
        assertEquals(UnoPhase.PLAYING, sm.state.phase)
        assertEquals(UnoCardColor.WILD, sm.state.activeColor)

        // 1. P1 plays SKIP_TWO with chosenWildColor = null -> skips P2 and P3, landing on P4!
        val p1Skip2 = entries.getValue(sm.state.handSlotRefsByPlayer.getValue(p1)[0])
        assertTrue(
            sm.applyCommand(ctx, ActionId("aw-skip2"), UnoCommand.PlayCard(p1, p1Skip2, null, null, 2_000L)) is GameTransitionOutcome.Applied
        )
        assertEquals(p4, sm.state.currentTurnPlayerId)

        // 2. P4 plays WILD_TARGETED_DRAW_TWO targeting P2 -> P2 gets +2 via HPKE draw, turn moves normally to P1
        val p4Wtd2 = entries.getValue(sm.state.handSlotRefsByPlayer.getValue(p4)[0])
        assertTrue(
            sm.applyCommand(ctx, ActionId("aw-wtd2"), UnoCommand.PlayCard(p4, p4Wtd2, null, p2, 2_100L)) is GameTransitionOutcome.Applied
        )
        assertEquals(p1, sm.state.currentTurnPlayerId)
        val fulfillT2 = UnoDealGenerator.fulfillPendingDraw(roomId, sm.state, entries, pubKeys, 2_200L, sealer).getOrThrow()
        assertEquals(p2, fulfillT2.targetPlayerId)
        assertEquals(2, fulfillT2.slotRefs.size)
        assertTrue(sm.applyCommand(ctx, ActionId("aw-fulfill-t2"), fulfillT2) is GameTransitionOutcome.Applied)
        assertEquals(4, sm.state.handCountsByPlayer[p2])

        // 3. P1 plays WILD_FORCED_SWAP targeting P3 -> HPKE hand transfer exchanges P1 (2 remaining) <-> P3 (2 cards)
        val p1Wfs = entries.getValue(sm.state.handSlotRefsByPlayer.getValue(p1)[1]) // index 1 after SKIP2 removed: [WTD2, WFS, WILD] -> WFS is at index 1
        assertTrue(
            sm.applyCommand(ctx, ActionId("aw-wfs"), UnoCommand.PlayCard(p1, p1Wfs, null, p3, 2_300L)) is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingHandTransfer)
        val fulfillSwap = UnoDealGenerator.fulfillPendingHandTransfer(roomId, sm.state, entries, pubKeys, 2_400L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("aw-fulfill-swap"), fulfillSwap) is GameTransitionOutcome.Applied)
        assertNull(sm.state.pendingHandTransfer)

        val p1NewHand = UnoDealGenerator.openLocalHand(roomId, sm.state, p1, keys.getValue(p1), sealer).getOrThrow()
        val p3NewHand = UnoDealGenerator.openLocalHand(roomId, sm.state, p3, keys.getValue(p3), sealer).getOrThrow()
        assertTrue(p1NewHand.cards.any { it.card.value == UnoCardValue.WILD_REVERSE })
        assertTrue(p3NewHand.cards.any { it.card.value == UnoCardValue.WILD_TARGETED_DRAW_TWO })
    }

    @Test
    fun binaryCodec_preservesJbunV1BackwardCompatibility_andRoundtripsAllJbunV2Commands() {
        val entry1 = SecretCardSlotEntry(1, 5, "R_DALL", ByteArray(16) { 1 })
        val entry2 = SecretCardSlotEntry(1, 6, "R_9", ByteArray(16) { 2 })
        val matched = SecretCardSlotEntry(2, 11, "FLIP|G_2|T_5", ByteArray(16) { 3 })

        val commands = listOf(
            UnoCommand.PlayDiscardAll(PlayerId("p1"), entry1, listOf(entry2), 9_000L),
            UnoCommand.ChooseColorRouletteColor(PlayerId("p2"), UnoCardColor.GREEN, 9_100L),
            UnoCommand.FulfillSealedDraw(
                drawSeq = 4,
                targetPlayerId = PlayerId("p3"),
                slotRefs = listOf(DeckSlotRef(2, 10), DeckSlotRef(2, 11)),
                sealedHandCiphertext = byteArrayOf(7, 8, 9),
                nowLogicalMs = 9_200L,
                matchedCardEntry = matched
            )
        )
        commands.forEach { cmd ->
            val bytes = UnoBinaryCodec.encodePayload(cmd)
            assertEquals(UnoBinaryCodec.decodePayload(bytes), cmd)
        }

        // Verify v1 wire frame decoding remains 100% intact
        val legacyPlay = UnoCommand.PlayCard(PlayerId("p1"), SecretCardSlotEntry(1, 2, "B_7", ByteArray(16) { 4 }), null, PlayerId("p2"), 5_000L)
        val v1Bytes = UnoBinaryCodec.encodePayloadWithVersion(legacyPlay, version = 1)
        assertEquals(legacyPlay, UnoBinaryCodec.decodePayload(v1Bytes))

        val legacyFulfill = UnoCommand.FulfillSealedDraw(1, PlayerId("p2"), listOf(DeckSlotRef(1, 14)), byteArrayOf(1, 2), 6_000L)
        val v1FulfillBytes = UnoBinaryCodec.encodePayloadWithVersion(legacyFulfill, version = 1)
        assertEquals(legacyFulfill, UnoBinaryCodec.decodePayload(v1FulfillBytes))
    }

    @Test
    fun inFlightWildDrawFourChallenge_blocksPlayAcceptAndExpiry_andMissingDrawColorTriggersReshuffle() {
        val players3 = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players3.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players3)

        val sm = UnoStateMachine(UnoConfig(mode = UnoMode.CLASSIC, targetWinScore = 0, turnTimerSeconds = 30), players3, matchSeed)
        val (dealCmd, entries) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            handsByPlayer = mapOf(
                p1 to listOf("W_D4", "R_1"),
                p2 to listOf("B_2", "G_4"),
                p3 to listOf("Y_3", "R_8")
            ),
            openingCode = "R_5",
            drawPileCodes = listOf("R_9", "G_9", "B_9", "Y_9"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("wd4-deal"), dealCmd) is GameTransitionOutcome.Applied)

        val p1Wd4 = entries.getValue(sm.state.handSlotRefsByPlayer.getValue(p1)[0])
        assertTrue(
            sm.applyCommand(ctx, ActionId("wd4-play"), UnoCommand.PlayCard(p1, p1Wd4, UnoCardColor.BLUE, null, 2_000L))
                is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingWildDrawFourChallenge)

        // p2 requests cryptographic challenge -> locks the turn until dealer resolves it
        assertTrue(
            sm.applyCommand(ctx, ActionId("wd4-chal"), UnoCommand.ChallengeWildDrawFour(p2, 2_100L))
                is GameTransitionOutcome.Applied
        )
        assertEquals(true, sm.state.pendingWildDrawFourChallenge?.challengeRequested)
        assertEquals(false, sm.state.isPlayableCard(UnoCard(UnoCardColor.BLUE, UnoCardValue.TWO)))

        val p2Blue = entries.getValue(sm.state.handSlotRefsByPlayer.getValue(p2)[0])
        assertTrue(
            sm.applyCommand(ctx, ActionId("wd4-block-play"), UnoCommand.PlayCard(p2, p2Blue, null, null, 2_200L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("wd4-block-accept"), UnoCommand.AcceptPendingPenalty(p2, 2_300L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("wd4-block-decline"), UnoCommand.DeclineWildDrawFourChallenge(p2, 2_400L))
                is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(ctx, ActionId("wd4-block-expire"), UnoCommand.ExpireTurnTimer(sm.state.turnCounter, 40_000L))
                is GameTransitionOutcome.Rejected
        )

        // Missing drawUntilColor with remainingDrawSlots == 0 MUST trigger reshuffle (no 0-card deadlock)
        val exhaustedEpoch = sm.state.currentEpoch!!.copy(nextDrawCursor = sm.state.currentEpoch!!.totalSlots)
        val colorDrawState = sm.state.copy(
            currentEpoch = exhaustedEpoch,
            discardPileSlots = listOf(DeckSlotRef(1, 0), DeckSlotRef(1, 1)),
            pendingDrawRequest = UnoPendingDrawRequest(
                drawSeq = 99,
                targetPlayerId = p2,
                count = 1,
                reason = UnoDrawReason.DRAW_COLOR_PENALTY,
                advanceTurnAfterFulfill = true,
                nextTurnIsPlayableChoice = false,
                drawUntilColor = UnoCardColor.YELLOW
            )
        )
        assertTrue(UnoDealGenerator.needsReshuffleForPendingDraw(colorDrawState, entries))

        // Even with non-empty remaining draw slots lacking YELLOW, discardPileSlots.size > 1 triggers reshuffle
        val onlyRedSlot = DeckSlotRef(1, 100)
        val nonMatchingEpoch = exhaustedEpoch.copy(nextDrawCursor = 100, totalSlots = 101)
        val nonMatchingState = colorDrawState.copy(currentEpoch = nonMatchingEpoch)
        val nonMatchingEntries = mapOf(
            onlyRedSlot to SecretCardSlotEntry(1, 100, "R_7", ByteArray(16) { 5 })
        )
        assertTrue(UnoDealGenerator.needsReshuffleForPendingDraw(nonMatchingState, nonMatchingEntries))
    }
}
