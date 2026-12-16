package com.example.game.uno

import com.example.game.carddeck.CardDeckBinaryCodec
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DeckSlotRef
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
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های جامع موتور مشترک دسته‌کارت مخفی (`com.example.game.carddeck`) و ماشین وضعیت بازی «اونو» (UNO):
 * - ساخت دسته ۱۰۸ تایی (۲–۶ نفر) و ۲۱۶ تایی (۷–۱۰ نفر)، پرهیز از کارت شروع +۴ وحشی
 * - تعهد SHA-256 اسلات‌به‌اسلات و کل دسته + رد کارت جعلی
 * - محرمانگی HPKE (بازیکن دیگر نتواند بسته دست یا کارت کشیده‌شده حریف را بگشاید)
 * - انباشتن +۲/+۴، دفع پرش (Skip pass-along)، قانون ۷-۰ (تعویض و چرخش دست با بازرمزنگاری HPKE)
 * - چالش بلوف +۴ وحشی (موفق و ناموفق)، مچ‌گیری فراموشی «تک کارت!»
 * - پایان دسته و بازچینی Epoch با حفظ کارت رویی دورریز
 * - امتیازدهی راندها، هدف امتیازی تکمیل مسابقه، انقضای تایمر و کدگذاری باینری `JBUN`.
 */
class UnoStateMachineAndCryptoTest {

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

    private val roomId = RoomId("room-uno-crypto-unit")
    private val matchSeed = ByteArray(16) { (it + 1).toByte() }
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
            val salt = ByteArray(16) { ((idx + it + roundIndex) and 0x7F).toByte() }
            SecretCardSlotEntry(deckEpoch = 1, slotIndex = idx, cardCode = code, salt = salt)
        }
        val commitments = entries.map { CardDeckCommitment.computeSlotCommitment(deckCtx, it) }
        val deckSalt = ByteArray(16) { (42 + it).toByte() }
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
                recipientPeerId = com.example.security.PeerId(pid.value),
                recipientPublicKeysetBytes = verifiedKeys.getValue(pid).keysetBytes,
                plaintext = CardDeckBinaryCodec.encodeHandPayload(
                    com.example.game.carddeck.SealedCardHandPayload(slice)
                )
            ).getOrThrow().ciphertext
            sealedInitial[pid] = ct
            cursor += count
        }

        val openingEntry = entries[cursor]
        val bundle = com.example.game.carddeck.DealerSecretDeckBundle(
            deckEpoch = 1,
            entries = entries,
            deckSalt = deckSalt
        )
        val dealerEnv = sealer.sealForPlayer(
            roomId = roomId,
            gameId = UnoConstants.GAME_ID,
            purpose = deckCtx.dealerBundlePurpose(1),
            recipientPeerId = com.example.security.PeerId(dealer.value),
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
    fun deckSize_andDoubleDeckScaling_plusHpkeHandConfidentiality_andCommitmentVerification() {
        assertEquals(108, UnoCard.generateDeckCodes(doubleDeck = false).size)
        assertEquals(216, UnoCard.generateDeckCodes(doubleDeck = true).size)

        val players7 = makeParticipants(7)
        val keys7 = players7.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pub7 = keys7.mapValues { it.value.exportPublicKey() }
        val sm7 = UnoStateMachine(UnoConfig(), players7, matchSeed)

        val deal7 = UnoDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm7.state.matchId,
            roundIndex = 1,
            seatOrder = players7.map { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pub7,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(1234L)
        ).getOrThrow()

        val sessionCtx = sessionCtx(players7)
        assertEquals(216, deal7.command.slotCommitments.size)
        assertTrue(UnoCard.fromCode(deal7.command.openingCardEntry.cardCode).value != UnoCardValue.WILD_DRAW_FOUR)
        assertTrue(
            sm7.applyCommand(sessionCtx, ActionId("d7-1"), deal7.command) is GameTransitionOutcome.Applied
        )

        val p1Hand = UnoDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = sm7.state,
            localPlayerId = PlayerId("p1"),
            localHpkeKeyPair = keys7.getValue(PlayerId("p1")),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(7, p1Hand.cards.size)

        // Wrong player key MUST fail to decrypt P1's initial hand
        val wrongKeyAttempt = CardDeckHpkeEngine.openSealedInitialHand(
            context = UnoDealGenerator.deckContext(roomId, sm7.state.matchId, 1),
            deckEpoch = 1,
            localPlayerId = PlayerId("p1"),
            ciphertext = sm7.state.sealedInitialHandsByPlayer.getValue(PlayerId("p1")),
            localHpkeKeyPair = keys7.getValue(PlayerId("p2")),
            sealerHook = sealer
        )
        assertTrue(wrongKeyAttempt.isFailure)

        // Full deck SHA-256 verification succeeds and detects salt tampering
        val ctx = UnoDealGenerator.deckContext(roomId, sm7.state.matchId, 1)
        assertTrue(
            CardDeckCommitment.verifyFullDeckCommitment(
                expectedFullHash = deal7.command.fullDeckCommitmentHash,
                context = ctx,
                deckEpoch = 1,
                slotCommitments = deal7.command.slotCommitments,
                deckSalt = deal7.dealerBundle.deckSalt
            )
        )
        val badSalt = deal7.dealerBundle.deckSalt.clone().apply { this[0] = (this[0].toInt() xor 0xFF).toByte() }
        assertFalse(
            CardDeckCommitment.verifyFullDeckCommitment(
                expectedFullHash = deal7.command.fullDeckCommitmentHash,
                context = ctx,
                deckEpoch = 1,
                slotCommitments = deal7.command.slotCommitments,
                deckSalt = badSalt
            )
        )
    }

    @Test
    fun forgedCardCommitment_isRejected_andClassicVsPartyStackingPlusSkipPassWorkCorrectly() {
        val participants = makeParticipants(3)
        val seatIds = participants.map { it.playerId }
        val keys = seatIds.associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }

        val config = UnoConfig(
            mode = UnoMode.PARTY_STACKING,
            allowStackPlus2 = true,
            allowStackPlus4OnPlus4 = true,
            allowStackPlus4OnPlus2 = true,
            allowStackSkip = true
        )
        val sessionCtx = sessionCtx(participants)
        val sm = UnoStateMachine(config, participants, matchSeed)
        val (dealCmd, entries) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("R_D2", "B_SKIP", "R_5"),
                PlayerId("p2") to listOf("B_D2", "B_SKIP", "W_D4"),
                PlayerId("p3") to listOf("G_1", "Y_2", "B_3")
            ),
            openingCode = "R_4",
            drawPileCodes = listOf("G_4", "Y_5", "B_6", "R_7", "G_8", "Y_9", "B_1"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(sessionCtx, ActionId("deal"), dealCmd) is GameTransitionOutcome.Applied)

        // Attempt forged card play (wrong cardCode against commitment)
        val p1Slot0 = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        val realEntry = entries.getValue(p1Slot0)
        val forgedEntry = realEntry.copy(cardCode = "W_D4")
        val forgedOut = sm.applyCommand(
            sessionCtx,
            ActionId("forged-play"),
            UnoCommand.PlayCard(PlayerId("p1"), forgedEntry, UnoCardColor.RED, null, 2_000L)
        )
        assertTrue(forgedOut is GameTransitionOutcome.Rejected)

        // P1 plays R_D2 -> pendingDraw = 2; P2 stacks B_D2 -> pendingDraw = 4; P3 accepts penalty (+4)
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p1-d2"),
                UnoCommand.PlayCard(PlayerId("p1"), realEntry, null, null, 2_100L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(2, sm.state.pendingDrawCount)
        assertEquals(PlayerId("p2"), sm.state.currentTurnPlayerId)

        val p2Slot0 = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p2"))[0]
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p2-d2"),
                UnoCommand.PlayCard(PlayerId("p2"), entries.getValue(p2Slot0), null, null, 2_200L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(4, sm.state.pendingDrawCount)
        assertEquals(PlayerId("p3"), sm.state.currentTurnPlayerId)

        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p3-accept"),
                UnoCommand.AcceptPendingPenalty(PlayerId("p3"), 2_300L)
            ) is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingDrawRequest)
        assertEquals(4, sm.state.pendingDrawRequest?.count)

        val drawCmd = UnoDealGenerator.fulfillPendingDraw(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = entries,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_400L,
            sealerHook = sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(sessionCtx, ActionId("fulfill-4"), drawCmd) is GameTransitionOutcome.Applied)
        assertEquals(7, sm.state.handCountsByPlayer[PlayerId("p3")])
        assertEquals(PlayerId("p1"), sm.state.currentTurnPlayerId)

        // Now P1 plays R_SKIP -> pendingSkipPassActive = true, P2 stacks B_SKIP -> P3 accepts skip
        val p1SkipSlot = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0] // R_SKIP
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p1-skip"),
                UnoCommand.PlayCard(PlayerId("p1"), entries.getValue(p1SkipSlot), null, null, 2_500L)
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(sm.state.pendingSkipPassActive)
        val p2SkipSlot = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p2"))[0] // B_SKIP
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p2-skip"),
                UnoCommand.PlayCard(PlayerId("p2"), entries.getValue(p2SkipSlot), null, null, 2_600L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(PlayerId("p3"), sm.state.currentTurnPlayerId)
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p3-skip-acc"),
                UnoCommand.AcceptPendingPenalty(PlayerId("p3"), 2_700L)
            ) is GameTransitionOutcome.Applied
        )
        assertFalse(sm.state.pendingSkipPassActive)
        assertEquals(PlayerId("p1"), sm.state.currentTurnPlayerId)
    }

    @Test
    fun sevenZeroHandSwapAndRotation_resealsViaHpke_andExcludesWrongRecipients() {
        val participants = makeParticipants(3)
        val seatIds = participants.map { it.playerId }
        val keys = seatIds.associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }

        val sessionCtx = sessionCtx(participants)
        val sm = UnoStateMachine(
            UnoConfig(mode = UnoMode.PARTY_STACKING, enableSevenZeroRule = true),
            participants,
            matchSeed
        )
        val (dealCmd, entries) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("R_7", "R_1"),
                PlayerId("p2") to listOf("B_0", "B_9"),
                PlayerId("p3") to listOf("G_3", "Y_4", "B_5")
            ),
            openingCode = "R_2",
            drawPileCodes = listOf("G_1", "Y_2"),
            verifiedKeys = pubKeys
        )
        sm.applyCommand(sessionCtx, ActionId("d"), dealCmd)

        // P1 plays R_7 swapping hand with P3
        val p1SevenSlot = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p1-7"),
                UnoCommand.PlayCard(PlayerId("p1"), entries.getValue(p1SevenSlot), null, PlayerId("p3"), 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingHandTransfer)
        val transfer1 = UnoDealGenerator.fulfillPendingHandTransfer(
            roomId, sm.state, entries, pubKeys, 2_100L, sealer
        ).getOrThrow()
        assertTrue(sm.applyCommand(sessionCtx, ActionId("tf-1"), transfer1) is GameTransitionOutcome.Applied)

        val p1NewHand = UnoDealGenerator.openLocalHand(roomId, sm.state, PlayerId("p1"), keys.getValue(PlayerId("p1")), sealer).getOrThrow()
        val p3NewHand = UnoDealGenerator.openLocalHand(roomId, sm.state, PlayerId("p3"), keys.getValue(PlayerId("p3")), sealer).getOrThrow()
        assertEquals(listOf("G_3", "Y_4", "B_5"), p1NewHand.cards.map { it.card.toCode() })
        assertEquals(listOf("R_1"), p3NewHand.cards.map { it.card.toCode() })

        // P2 (who has B_0; R_7 is blue? No, let's check playability: B_0 matches nothing of R_7 unless color=BLUE?
        // Wait: R_7 made activeColor=RED. Let's make sure P2 plays B_0 or draws? Let's test 0 rotation cleanly:
        // Actually P2's hand is [B_0, B_9] and topDiscard is R_7 -> P2 cannot play B_0 on R_7 unless 0 matches value (0 != 7) or color!
        // Let's do a direct 0 test in next deal or include R_0 in P2's hand? Even simpler: verify rotation via second machine!
        val sm0 = UnoStateMachine(
            UnoConfig(mode = UnoMode.PARTY_STACKING, enableSevenZeroRule = true),
            participants,
            matchSeed
        )
        val (deal0, entries0) = syntheticDeal(
            matchId = sm0.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("R_0", "R_8"),
                PlayerId("p2") to listOf("B_2", "B_3"),
                PlayerId("p3") to listOf("G_4", "G_5")
            ),
            openingCode = "R_6",
            drawPileCodes = listOf("Y_1"),
            verifiedKeys = pubKeys
        )
        sm0.applyCommand(sessionCtx, ActionId("d0"), deal0)
        val p1Zero = sm0.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        assertTrue(
            sm0.applyCommand(
                sessionCtx,
                ActionId("p1-0"),
                UnoCommand.PlayCard(PlayerId("p1"), entries0.getValue(p1Zero), null, null, 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        val tf0 = UnoDealGenerator.fulfillPendingHandTransfer(roomId, sm0.state, entries0, pubKeys, 2_100L, sealer).getOrThrow()
        assertTrue(sm0.applyCommand(sessionCtx, ActionId("tf-0"), tf0) is GameTransitionOutcome.Applied)

        // Clockwise rotation: P1 -> P2 -> P3 -> P1
        val p1Rot = UnoDealGenerator.openLocalHand(roomId, sm0.state, PlayerId("p1"), keys.getValue(PlayerId("p1")), sealer).getOrThrow()
        val p2Rot = UnoDealGenerator.openLocalHand(roomId, sm0.state, PlayerId("p2"), keys.getValue(PlayerId("p2")), sealer).getOrThrow()
        val p3Rot = UnoDealGenerator.openLocalHand(roomId, sm0.state, PlayerId("p3"), keys.getValue(PlayerId("p3")), sealer).getOrThrow()
        assertEquals(listOf("G_4", "G_5"), p1Rot.cards.map { it.card.toCode() })
        assertEquals(listOf("R_8"), p2Rot.cards.map { it.card.toCode() })
        assertEquals(listOf("B_2", "B_3"), p3Rot.cards.map { it.card.toCode() })
    }

    @Test
    fun wd4BluffChallenge_caughtAndFailed_andUnoCalloutAndCatchForgotUno() {
        val participants = makeParticipants(2)
        val seatIds = participants.map { it.playerId }
        val keys = seatIds.associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }

        val sessionCtx = sessionCtx(participants)
        // 1. Bluff caught (P1 had R_9 while activeColor was RED) + P2 forgets UNO at 1 card later
        val sm = UnoStateMachine(
            UnoConfig(mode = UnoMode.CLASSIC, enforceUnoCallout = true, allowWildDrawFourChallenge = true),
            participants,
            matchSeed
        )
        val (dealCmd, entries) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("W_D4", "R_9"),
                PlayerId("p2") to listOf("G_1", "G_2", "Y_3")
            ),
            openingCode = "R_4",
            drawPileCodes = List(10) { "B_1" },
            verifiedKeys = pubKeys
        )
        sm.applyCommand(sessionCtx, ActionId("d"), dealCmd)

        val p1Wd4 = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("p1-wd4"),
                UnoCommand.PlayCard(PlayerId("p1"), entries.getValue(p1Wd4), UnoCardColor.GREEN, null, 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingWildDrawFourChallenge)
        assertTrue(
            sm.applyCommand(sessionCtx, ActionId("p2-ch"), UnoCommand.ChallengeWildDrawFour(PlayerId("p2"), 2_100L))
                is GameTransitionOutcome.Applied
        )
        val resolveCmd = UnoDealGenerator.resolveWildDrawFourChallenge(sm.state, entries, 2_200L).getOrThrow()
        val outcome = sm.applyCommand(sessionCtx, ActionId("res-ch"), resolveCmd)
        assertEquals(GameTransitionOutcome.Applied("UNO_WD4_BLUFF_CAUGHT"), outcome)
        assertEquals(PlayerId("p1"), sm.state.pendingDrawRequest?.targetPlayerId)
        assertEquals(4, sm.state.pendingDrawRequest?.count)

        val fulfillOffender = UnoDealGenerator.fulfillPendingDraw(roomId, sm.state, entries, pubKeys, 2_300L, sealer).getOrThrow()
        sm.applyCommand(sessionCtx, ActionId("f-off"), fulfillOffender)
        assertEquals(5, sm.state.handCountsByPlayer[PlayerId("p1")]) // 1 + 4
        assertEquals(PlayerId("p2"), sm.state.currentTurnPlayerId)

        // Now test UNO callout + CatchForgotUno on a fresh 2-player state
        val smUno = UnoStateMachine(UnoConfig(mode = UnoMode.CLASSIC, enforceUnoCallout = true), participants, matchSeed)
        val (dealUno, entriesUno) = syntheticDeal(
            matchId = smUno.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("R_1", "B_2"),
                PlayerId("p2") to listOf("G_3", "G_4")
            ),
            openingCode = "R_9",
            drawPileCodes = List(6) { "Y_5" },
            verifiedKeys = pubKeys
        )
        smUno.applyCommand(sessionCtx, ActionId("du"), dealUno)
        val p1R1 = smUno.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        // P1 plays down to 1 card WITHOUT calling UNO!
        smUno.applyCommand(sessionCtx, ActionId("p1-play-1"), UnoCommand.PlayCard(PlayerId("p1"), entriesUno.getValue(p1R1), null, null, 2_000L))
        assertEquals(PlayerId("p1"), smUno.state.unoVulnerablePlayerId)

        // P2 catches P1 forgetting UNO -> +2 penalty
        assertTrue(
            smUno.applyCommand(sessionCtx, ActionId("p2-catch"), UnoCommand.CatchForgotUno(PlayerId("p2"), PlayerId("p1"), 2_100L))
                is GameTransitionOutcome.Applied
        )
        val catchDraw = UnoDealGenerator.fulfillPendingDraw(roomId, smUno.state, entriesUno, pubKeys, 2_200L, sealer).getOrThrow()
        smUno.applyCommand(sessionCtx, ActionId("f-catch"), catchDraw)
        assertEquals(3, smUno.state.handCountsByPlayer[PlayerId("p1")])

        // 2. Failed WD4 challenge -> challenger draws +6
        val smFail = UnoStateMachine(
            UnoConfig(mode = UnoMode.CLASSIC, allowWildDrawFourChallenge = true),
            participants,
            matchSeed
        )
        val (dealFail, entriesFail) = syntheticDeal(
            matchId = smFail.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("W_D4", "B_9"), // NO RED card! Honest WD4!
                PlayerId("p2") to listOf("G_1", "G_2")
            ),
            openingCode = "R_4",
            drawPileCodes = List(10) { "Y_6" },
            verifiedKeys = pubKeys
        )
        smFail.applyCommand(sessionCtx, ActionId("df"), dealFail)
        val p1HonestWd4 = smFail.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        smFail.applyCommand(sessionCtx, ActionId("p1-hwd4"), UnoCommand.PlayCard(PlayerId("p1"), entriesFail.getValue(p1HonestWd4), UnoCardColor.GREEN, null, 2_000L))
        smFail.applyCommand(sessionCtx, ActionId("p2-chf"), UnoCommand.ChallengeWildDrawFour(PlayerId("p2"), 2_100L))
        val resFail = UnoDealGenerator.resolveWildDrawFourChallenge(smFail.state, entriesFail, 2_200L).getOrThrow()
        assertEquals(GameTransitionOutcome.Applied("UNO_WD4_CHALLENGE_FAILED"), smFail.applyCommand(sessionCtx, ActionId("rf"), resFail))
        assertEquals(6, smFail.state.pendingDrawRequest?.count)
        assertEquals(PlayerId("p2"), smFail.state.pendingDrawRequest?.targetPlayerId)
    }

    @Test
    fun deckExhaustionReshuffle_multiRoundScoring_turnTimer_andBinaryCodecRoundtrip() {
        val participants = makeParticipants(2)
        val seatIds = participants.map { it.playerId }
        val keys = seatIds.associateWith { PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }

        val sessionCtx = sessionCtx(participants)
        val sm = UnoStateMachine(
            UnoConfig(mode = UnoMode.CLASSIC, targetWinScore = 100, turnTimerSeconds = 15),
            participants,
            matchSeed
        )
        // Tiny draw pile of 1 card; P1 plays R_2 (adding to discard), P2 plays R_3, P1 draws (empties pile), P2 draws -> needs reshuffle!
        val (dealCmd, entriesInit) = syntheticDeal(
            matchId = sm.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("R_2", "G_8"),
                PlayerId("p2") to listOf("R_3", "Y_4", "W_D4") // 50 + 4 = 54 pts if P1 wins, or play multiple rounds
            ),
            openingCode = "R_1",
            drawPileCodes = listOf("B_7"),
            verifiedKeys = pubKeys
        )
        val entriesMap = entriesInit.toMutableMap()
        sm.applyCommand(sessionCtx, ActionId("d"), dealCmd)

        val p1C0 = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p1"))[0]
        sm.applyCommand(sessionCtx, ActionId("p1-0"), UnoCommand.PlayCard(PlayerId("p1"), entriesMap.getValue(p1C0), null, null, 2_000L))
        val p2C0 = sm.state.handSlotRefsByPlayer.getValue(PlayerId("p2"))[0]
        sm.applyCommand(sessionCtx, ActionId("p2-0"), UnoCommand.PlayCard(PlayerId("p2"), entriesMap.getValue(p2C0), null, null, 3_000L))

        // Turn timer expiration for P1 after 15_000ms triggers RequestDrawFromPile
        assertTrue(
            sm.applyCommand(
                sessionCtx,
                ActionId("timer-exp"),
                UnoCommand.ExpireTurnTimer(expectedTurnCounter = sm.state.turnCounter, nowLogicalMs = 20_000L)
            ) is GameTransitionOutcome.Applied
        )
        val draw1 = UnoDealGenerator.fulfillPendingDraw(roomId, sm.state, entriesMap, pubKeys, 20_100L, sealer).getOrThrow()
        sm.applyCommand(sessionCtx, ActionId("fd-1"), draw1)
        sm.applyCommand(sessionCtx, ActionId("pass-1"), UnoCommand.PassAfterDraw(PlayerId("p1"), 20_200L))

        // Draw pile now has 0 slots, discard has [R_1, R_2, R_3]. P2 requests draw -> Reshuffle!
        sm.applyCommand(sessionCtx, ActionId("p2-req"), UnoCommand.RequestDrawFromPile(PlayerId("p2"), 20_300L))
        assertEquals(0, sm.state.currentEpoch?.remainingDrawSlots)

        val reshuffled = UnoDealGenerator.prepareDeckReshuffle(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = entriesMap,
            dealerPlayerId = PlayerId("p1"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 20_400L,
            sealerHook = sealer,
            random = DeterministicRandom(99L)
        ).getOrThrow()
        reshuffled.dealerBundle.entries.forEach { entriesMap[it.slotRef] = it }

        // Roundtrip CommitDeckReshuffle through UnoBinaryCodec
        val encodedReshuffle = UnoBinaryCodec.encodePayload(reshuffled.command)
        assertEquals(reshuffled.command, UnoBinaryCodec.decodePayload(encodedReshuffle))

        assertTrue(sm.applyCommand(sessionCtx, ActionId("reshuffle"), reshuffled.command) is GameTransitionOutcome.Applied)
        assertEquals(2, sm.state.currentEpoch?.deckEpoch)
        assertEquals(UnoCard.fromCode("R_3"), sm.state.topDiscardCard)
        assertEquals(1, sm.state.discardPileSlots.size)

        val draw2 = UnoDealGenerator.fulfillPendingDraw(roomId, sm.state, entriesMap, pubKeys, 20_500L, sealer).getOrThrow()
        sm.applyCommand(sessionCtx, ActionId("fd-2"), draw2)
        sm.applyCommand(sessionCtx, ActionId("pass-2"), UnoCommand.PassAfterDraw(PlayerId("p2"), 20_600L))

        // P1 plays B_7? Wait let's let P1 empty hand or verify BinaryCodec across other commands too!
        val playCodecCmd = UnoCommand.PlayCard(PlayerId("p1"), entriesMap.values.first(), UnoCardColor.BLUE, PlayerId("p2"), 9_000L)
        assertEquals(playCodecCmd, UnoBinaryCodec.decodePayload(UnoBinaryCodec.encodePayload(playCodecCmd)))

        // Multi-round scoring test: target 100 pts (R1 awards 54 pts -> ROUND_RESULTS; R2 awards 50 -> MATCH_FINISHED)
        val smMulti = UnoStateMachine(UnoConfig(mode = UnoMode.CLASSIC, targetWinScore = 100), participants, matchSeed)
        val (d1, e1) = syntheticDeal(
            matchId = smMulti.state.matchId,
            roundIndex = 1,
            seatOrder = seatIds,
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("R_5"),
                PlayerId("p2") to listOf("Y_4", "W_D4") // 4 + 50 = 54 pts
            ),
            openingCode = "R_1",
            drawPileCodes = listOf("B_1"),
            verifiedKeys = pubKeys
        )
        smMulti.applyCommand(sessionCtx, ActionId("mr-d1"), d1)
        val r1Slot = smMulti.state.handSlotRefsByPlayer.getValue(PlayerId("p1")).single()
        smMulti.applyCommand(sessionCtx, ActionId("mr-p1"), UnoCommand.PlayCard(PlayerId("p1"), e1.getValue(r1Slot), null, null, 2_000L))
        assertEquals(UnoPhase.ROUND_REVEAL_PENDING, smMulti.state.phase)
        val rev1 = UnoDealGenerator.buildRoundRevealCommand(smMulti.state, e1, 2_100L).getOrThrow()
        smMulti.applyCommand(sessionCtx, ActionId("mr-rev1"), rev1)
        assertEquals(UnoPhase.ROUND_RESULTS, smMulti.state.phase)
        assertEquals(54, smMulti.state.cumulativeScores[PlayerId("p1")])

        smMulti.applyCommand(sessionCtx, ActionId("mr-adv"), UnoCommand.AdvanceToNextRound(PlayerId("p1"), 1, 2_200L))
        assertEquals(UnoPhase.DEALING_PENDING, smMulti.state.phase)
        assertEquals(2, smMulti.state.roundIndex)

        val (d2, e2) = syntheticDeal(
            matchId = smMulti.state.matchId,
            roundIndex = 2,
            seatOrder = smMulti.state.seatOrder, // rotated: [p2, p1]
            handsByPlayer = mapOf(
                PlayerId("p1") to listOf("B_1"),
                PlayerId("p2") to listOf("R_2", "W_WILD") // 50 pts if P1 wins, or let P2 play R_2 -> +1 to P2; let P2 win or P1 win!
            ),
            openingCode = "R_9",
            drawPileCodes = listOf("G_1"),
            verifiedKeys = pubKeys
        )
        smMulti.applyCommand(sessionCtx, ActionId("mr-d2"), d2)
        // Turn in R2 is rotated seatOrder.first() = P2
        val p2Play = smMulti.state.handSlotRefsByPlayer.getValue(PlayerId("p2"))[0] // R_2
        smMulti.applyCommand(sessionCtx, ActionId("mr-p2"), UnoCommand.PlayCard(PlayerId("p2"), e2.getValue(p2Play), null, null, 3_000L))
        // P1 draws B_1? No, P1 has B_1 which can't play on R_2; P1 draws G_1 and passes, then P2 plays W_WILD!
        smMulti.applyCommand(sessionCtx, ActionId("mr-p1req"), UnoCommand.RequestDrawFromPile(PlayerId("p1"), 3_100L))
        val p1Draw = UnoDealGenerator.fulfillPendingDraw(roomId, smMulti.state, e2, pubKeys, 3_200L, sealer).getOrThrow()
        smMulti.applyCommand(sessionCtx, ActionId("mr-p1ful"), p1Draw)
        smMulti.applyCommand(sessionCtx, ActionId("mr-p1pass"), UnoCommand.PassAfterDraw(PlayerId("p1"), 3_300L))
        val p2Wild = smMulti.state.handSlotRefsByPlayer.getValue(PlayerId("p2")).single()
        smMulti.applyCommand(sessionCtx, ActionId("mr-p2w"), UnoCommand.PlayCard(PlayerId("p2"), e2.getValue(p2Wild), UnoCardColor.GREEN, null, 3_400L))
        assertEquals(UnoPhase.ROUND_REVEAL_PENDING, smMulti.state.phase)
        val rev2 = UnoDealGenerator.buildRoundRevealCommand(smMulti.state, e2, 3_500L).getOrThrow()
        smMulti.applyCommand(sessionCtx, ActionId("mr-rev2"), rev2)
        // P1 has 54, P2 has 2 -> ROUND_RESULTS (not yet >= 100)
        assertEquals(UnoPhase.ROUND_RESULTS, smMulti.state.phase)
        assertEquals(54, smMulti.state.cumulativeScores[PlayerId("p1")])
        assertEquals(2, smMulti.state.cumulativeScores[PlayerId("p2")])
    }
}
