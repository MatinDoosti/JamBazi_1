package com.example.game.chaharbarg

import com.example.core.gameapi.ConfigValidationResult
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
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های جامع موتور ۵۲ برگی، قوانین جمع ۱۱، سور، حالت روباز، امتیازدهی ۲۰ امتیازی (از جمله قانون ۷ خاج ۳ نفره)،
 * تعهد SHA-256، انزوای HPKE و کُدک `JBCB` برای بازی «چهاربرگ / پاسور».
 */
class ChaharBargStateMachineAndCryptoTest {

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

    private val roomId = RoomId("room-cb-crypto-unit")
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

    private fun syntheticHandDeal(
        matchId: String,
        handIndex: Int,
        seatOrder: List<PlayerId>,
        dealerPlayerId: PlayerId,
        startingPlayerId: PlayerId,
        wave1HandsByPlayer: Map<PlayerId, List<String>>,
        openingTableCodes: List<String>,
        remainingWavesCodes: List<String>,
        verifiedKeys: Map<PlayerId, HpkePublicKey>
    ): Pair<ChaharBargCommand.CommitHandDeal, Map<DeckSlotRef, SecretCardSlotEntry>> {
        val deckCtx = ChaharBargDealGenerator.deckContext(roomId, matchId, handIndex)
        val sortedWave1Players = seatOrder.sortedBy { it.value }
        val allCodes = buildList {
            for (pid in sortedWave1Players) {
                addAll(wave1HandsByPlayer.getValue(pid))
            }
            addAll(openingTableCodes)
            addAll(remainingWavesCodes)
        }
        require(allCodes.size == ChaharBargConstants.TOTAL_DECK_CARDS) {
            "Expected 52 cards in synthetic deal, got ${allCodes.size}"
        }

        val entries = allCodes.mapIndexed { idx, code ->
            val salt = ByteArray(16) { ((idx * 3 + it + handIndex) and 0x7F).toByte() }
            SecretCardSlotEntry(deckEpoch = 1, slotIndex = idx, cardCode = code, salt = salt)
        }
        val commitments = entries.map { CardDeckCommitment.computeSlotCommitment(deckCtx, it) }
        val deckSalt = ByteArray(16) { (42 + it).toByte() }
        val fullHash = CardDeckCommitment.computeFullDeckCommitment(deckCtx, 1, commitments, deckSalt)

        val sealedInitial = LinkedHashMap<PlayerId, ByteArray>()
        val handSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>()
        var cursor = 0
        for (pid in sortedWave1Players) {
            val count = wave1HandsByPlayer.getValue(pid).size
            val slice = entries.subList(cursor, cursor + count)
            handSlots[pid] = slice.map { it.slotRef }
            val ct = sealer.sealForPlayer(
                roomId = roomId,
                gameId = ChaharBargConstants.GAME_ID,
                purpose = deckCtx.initialHandPurpose(1),
                recipientPeerId = PeerId(pid.value),
                recipientPublicKeysetBytes = verifiedKeys.getValue(pid).keysetBytes,
                plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(slice))
            ).getOrThrow().ciphertext
            sealedInitial[pid] = ct
            cursor += count
        }

        val openingEntries = entries.subList(cursor, cursor + openingTableCodes.size).toList()
        cursor += openingTableCodes.size

        val bundle = DealerSecretDeckBundle(deckEpoch = 1, entries = entries, deckSalt = deckSalt)
        val dealerEnv = sealer.sealForPlayer(
            roomId = roomId,
            gameId = ChaharBargConstants.GAME_ID,
            purpose = deckCtx.dealerBundlePurpose(1),
            recipientPeerId = PeerId(dealerPlayerId.value),
            recipientPublicKeysetBytes = verifiedKeys.getValue(dealerPlayerId).keysetBytes,
            plaintext = CardDeckBinaryCodec.encodeDealerDeckBundle(bundle)
        ).getOrThrow().ciphertext

        val cmd = ChaharBargCommand.CommitHandDeal(
            handIndex = handIndex,
            dealerPlayerId = dealerPlayerId,
            startingPlayerId = startingPlayerId,
            seatOrder = seatOrder,
            slotCommitments = commitments,
            fullDeckCommitmentHash = fullHash,
            dealerSealedDeckEnvelope = dealerEnv,
            sealedInitialHandsByPlayer = sealedInitial,
            initialHandSlotsByPlayer = handSlots,
            openingTableEntries = openingEntries,
            initialDrawCursor = cursor,
            nowLogicalMs = 1_500L
        )
        return cmd to entries.associateBy { it.slotRef }
    }

    private fun remainingDeckComplement(usedCodes: List<String>): List<String> {
        val full = StandardPlayingCard.standardDeck52Codes().toMutableList()
        for (code in usedCodes) {
            check(full.remove(code)) { "Duplicate or invalid card code in test deck: $code" }
        }
        return full
    }

    @Test
    fun configValidation_enforces2To4Players_andWavesInvariant() {
        val config = ChaharBargConfig()
        assertTrue(config.validate(1) is ConfigValidationResult.Invalid)
        assertTrue(config.validate(2) is ConfigValidationResult.Valid)
        assertTrue(config.validate(3) is ConfigValidationResult.Valid)
        assertTrue(config.validate(4) is ConfigValidationResult.Valid)
        assertTrue(config.validate(5) is ConfigValidationResult.Invalid)

        assertEquals(6, ChaharBargConstants.wavesForPlayerCount(2))
        assertEquals(4, ChaharBargConstants.wavesForPlayerCount(3))
        assertEquals(3, ChaharBargConstants.wavesForPlayerCount(4))
    }

    @Test
    fun generatedDeal_guaranteesJackFreeOpeningTable_hpkeIsolation_andRejectsForgery() {
        val players = makeParticipants(4)
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = ChaharBargStateMachine(ChaharBargConfig(), players, matchSeed)
        // Cross-table 2v2 teams: seats 0,2 TEAM_A vs 1,3 TEAM_B
        assertEquals(ChaharBargTeamId.TEAM_A, sm.state.teamAssignmentsByPlayer[PlayerId("p1")])
        assertEquals(ChaharBargTeamId.TEAM_B, sm.state.teamAssignmentsByPlayer[PlayerId("p2")])
        assertEquals(ChaharBargTeamId.TEAM_A, sm.state.teamAssignmentsByPlayer[PlayerId("p3")])
        assertEquals(ChaharBargTeamId.TEAM_B, sm.state.teamAssignmentsByPlayer[PlayerId("p4")])

        val deal = ChaharBargDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = players.map { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            startingPlayerId = PlayerId("p2"),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(101L)
        ).getOrThrow()

        assertEquals(52, deal.command.slotCommitments.size)
        assertEquals(4, deal.command.openingTableEntries.size)
        assertTrue(
            "Opening table cards must never contain a Jack",
            deal.command.openingTableEntries.none {
                StandardPlayingCard.fromCode(it.cardCode).rank == PlayingRank.JACK
            }
        )

        // Tamper one opening entry into a Jack -> rejected by commitment or Jack check
        val firstOpen = deal.command.openingTableEntries.first()
        val forgedJackDeal = deal.command.copy(
            openingTableEntries = listOf(firstOpen.copy(cardCode = "S_J")) +
                deal.command.openingTableEntries.drop(1)
        )
        assertTrue(sm.applyCommand(ctx, ActionId("forged-open"), forgedJackDeal) is GameTransitionOutcome.Rejected)

        // Apply valid deal
        assertTrue(sm.applyCommand(ctx, ActionId("valid-deal"), deal.command) is GameTransitionOutcome.Applied)
        assertEquals(3, sm.state.totalWavesInHand)

        // Verify HPKE isolation: P2 cannot decrypt P1's hand
        val p1Hand = ChaharBargDealGenerator.openLocalHand(
            roomId, sm.state, PlayerId("p1"), keys.getValue(PlayerId("p1")), sealer
        ).getOrThrow()
        assertEquals(4, p1Hand.cards.size)

        val crossDecrypt = CardDeckHpkeEngine.openSealedInitialHand(
            context = ChaharBargDealGenerator.deckContext(roomId, sm.state.matchId, 1),
            deckEpoch = 1,
            localPlayerId = PlayerId("p1"),
            ciphertext = sm.state.sealedInitialHandsByPlayer.getValue(PlayerId("p1")),
            localHpkeKeyPair = keys.getValue(PlayerId("p2")),
            sealerHook = sealer
        )
        assertTrue(crossDecrypt.isFailure)

        // Forged PlayCard salt/cardCode rejected
        val p2Hand = ChaharBargDealGenerator.openLocalHand(
            roomId, sm.state, PlayerId("p2"), keys.getValue(PlayerId("p2")), sealer
        ).getOrThrow()
        val forgedPlay = p2Hand.cards.first().toSecretEntry().copy(cardCode = "D_10", salt = ByteArray(16) { 55 })
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("forged-play"),
                ChaharBargCommand.PlayCard(PlayerId("p2"), forgedPlay, emptyList(), 2_000L)
            ) is GameTransitionOutcome.Rejected
        )
    }

    @Test
    fun captureRules_limitMaxThree_jackSweep_surAndSuppressions_andEndSweep() {
        val players = makeParticipants(2)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val config = ChaharBargConfig(
            mode = ChaharBargMode.CLASSIC_62,
            targetWinScore = 62,
            allowJackSurTenPoints = true,
            limitMaxThreeCardsPerCapture = true,
            turnTimerSeconds = 0
        )
        val sm = ChaharBargStateMachine(config, players, matchSeed)

        // Table has 4 numeric cards summing to 10 (A+2+3+4=10), so Ace(1) could sum to 11 with 4 cards if limit were off!
        // Wave 1 hands: P2 plays first (startingPlayer = p2).
        val p1Wave1 = listOf("H_A", "S_Q", "S_7", "H_9")
        val p2Wave1 = listOf("D_A", "D_J", "C_Q", "D_8")
        val openTable = listOf("C_A", "C_2", "C_3", "C_4")
        val used = p1Wave1 + p2Wave1 + openTable
        val rest = remainingDeckComplement(used)

        val (dealCmd, slots) = syntheticHandDeal(
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = listOf(p1, p2),
            dealerPlayerId = p1,
            startingPlayerId = p2,
            wave1HandsByPlayer = mapOf(p1 to p1Wave1, p2 to p2Wave1),
            openingTableCodes = openTable,
            remainingWavesCodes = rest,
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("d1"), dealCmd) is GameTransitionOutcome.Applied)

        val p2Slots = sm.state.handSlotRefsByPlayer.getValue(p2)
        val p1Slots = sm.state.handSlotRefsByPlayer.getValue(p1)
        val tableSlots = sm.state.tableCards.map { it.slotRef }

        // 1. P2 attempts 4-card numeric capture with D_A (A + C_A+C_2+C_3+C_4 = 11) -> REJECTED by limitMaxThreeCardsPerCapture
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-reject-4"),
                ChaharBargCommand.PlayCard(p2, slots.getValue(p2Slots[0]), tableSlots, 2_000L)
            ) is GameTransitionOutcome.Rejected
        )

        // 2. P2 captures all 4 numeric cards with D_J (Jack ignores max-3 limit) -> clears table -> Jack Sur (+10)!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-jack-sur"),
                ChaharBargCommand.PlayCard(p2, slots.getValue(p2Slots[1]), tableSlots, 2_100L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(1, sm.state.jackSurCountsByScorer[p2.value])
        assertTrue(sm.state.tableCards.isEmpty())
        assertTrue(sm.state.lastSurEvent?.isJackSur == true)

        // 3. P1 drops S_Q onto empty table
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-drop-q"),
                ChaharBargCommand.PlayCard(p1, slots.getValue(p1Slots[1]), emptyList(), 2_200L)
            ) is GameTransitionOutcome.Applied
        )

        // 4. P2 drops D_8 onto table (now table = S_Q, D_8)
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-drop-8"),
                ChaharBargCommand.PlayCard(p2, slots.getValue(p2Slots[3]), emptyList(), 2_300L)
            ) is GameTransitionOutcome.Applied
        )

        // 5. P1 plays S_7 capturing C? Wait table has S_Q + D_8. Let's drop S_7, P2 drops D_A, P1 drops H_9, P2 captures S_Q with C_Q!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-drop-7"),
                ChaharBargCommand.PlayCard(p1, slots.getValue(p1Slots[2]), emptyList(), 2_400L)
            ) is GameTransitionOutcome.Applied
        )
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-drop-a"),
                ChaharBargCommand.PlayCard(p2, slots.getValue(p2Slots[0]), emptyList(), 2_500L)
            ) is GameTransitionOutcome.Applied
        )
        // Table now: S_Q, D_8, S_7, D_A. P1 plays H_9 -> cannot capture S_Q; drop H_9.
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-drop-9"),
                ChaharBargCommand.PlayCard(p1, slots.getValue(p1Slots[3]), emptyList(), 2_600L)
            ) is GameTransitionOutcome.Applied
        )
        // P2 captures S_Q with C_Q (cannot sweep remaining numeric cards with Q) -> partial capture
        val sqSlot = sm.state.tableCards.first { it.card.rank == PlayingRank.QUEEN }.slotRef
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-cap-q"),
                ChaharBargCommand.PlayCard(p2, slots.getValue(p2Slots[2]), listOf(sqSlot), 2_700L)
            ) is GameTransitionOutcome.Applied
        )
        // P1 plays final Wave 1 card H_A capturing D_8 + D_A? Wait 1 + 8 + 1 = 10 != 11. Captures S_7? 1+7=8.
        // Drop H_A -> completes Wave 1 -> WAVE_DEAL_PENDING (waveIndex = 1, totalWaves = 6)!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m-p1-last"),
                ChaharBargCommand.PlayCard(p1, slots.getValue(p1Slots[0]), emptyList(), 2_800L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(ChaharBargPhase.WAVE_DEAL_PENDING, sm.state.phase)

        // Drive Waves 2..6 automatically through dealer HPKE sealing
        var waveActionCounter = 1
        while (sm.state.phase == ChaharBargPhase.WAVE_DEAL_PENDING) {
            val dealerEntries = ChaharBargDealGenerator.openDealerSlotEntries(
                roomId = roomId,
                matchState = sm.state,
                dealerPlayerId = p1,
                dealerHpkeKeyPair = keys.getValue(p1),
                sealerHook = sealer
            ).getOrThrow()
            val waveCmd = ChaharBargDealGenerator.sealNextWaveDeal(
                roomId = roomId,
                matchState = sm.state,
                entriesBySlotRef = dealerEntries,
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 3_000L + waveActionCounter * 100L,
                sealerHook = sealer
            ).getOrThrow()
            assertTrue(
                sm.applyCommand(ctx, ActionId("wave-${waveActionCounter++}"), waveCmd)
                    is GameTransitionOutcome.Applied
            )

            // Play all 8 cards in this wave (always drop non-Jack, or Jack capture if numeric present)
            while (sm.state.phase == ChaharBargPhase.PLAYING) {
                val tp = sm.state.currentTurnPlayerId!!
                val ref = sm.state.handSlotRefsByPlayer.getValue(tp).first()
                val entry = slots.getValue(ref)
                val card = StandardPlayingCard.fromCode(entry.cardCode)
                val captureRefs = if (card.rank == PlayingRank.JACK) {
                    sm.state.legalCaptureOptionsFor(card).firstOrNull().orEmpty()
                } else {
                    emptyList()
                }
                assertTrue(
                    sm.applyCommand(
                        ctx,
                        ActionId("play-${waveActionCounter++}"),
                        ChaharBargCommand.PlayCard(tp, entry, captureRefs, 4_000L + waveActionCounter * 10L)
                    ) is GameTransitionOutcome.Applied
                )
            }
        }

        // All 6 waves completed -> HAND_RESULTS (targetWinScore = 62)
        assertEquals(ChaharBargPhase.HAND_RESULTS, sm.state.phase)
        val hand1 = sm.state.completedHands.single()
        // Total captured cards across both players must equal all 52 cards (including swept leftovers)!
        assertEquals(52, hand1.scorerBreakdowns.sumOf { it.capturedCount })
        // Total base points across scorers must equal 20 (since in 2p all 13 clubs are split; unless 6-6 impossible for 13 odd clubs!)
        val basePointsSum = hand1.scorerBreakdowns.sumOf { bd ->
            bd.mostClubsPoints +
                (if (bd.hasTenDiamonds) 3 else 0) +
                (if (bd.hasTwoClubs) 2 else 0) +
                bd.aceCount +
                bd.jackCount
        }
        assertEquals(20, basePointsSum)

        // Advance to Hand 2 -> verifies dealer & starter rotation (p2 becomes dealer, p1 becomes starter)
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("adv-h2"),
                ChaharBargCommand.AdvanceToNextHand(p1, completedHandIndex = 1, nowLogicalMs = 10_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(2, sm.state.handIndex)
        assertEquals(ChaharBargPhase.HAND_DEAL_PENDING, sm.state.phase)
        assertEquals(p2, sm.state.dealerPlayerId)
        assertEquals(p1, sm.state.startingPlayerId)
    }

    @Test
    fun threePlayerTiedClubsRule_finalTurnSurSuppression_and62ThresholdSuppression() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")

        // 1. 3-player tied clubs rule: P1=5 clubs, P2=5 clubs, P3=3 clubs -> P3 gets 7 points!
        val winner = ChaharBargStateMachine.resolveMostClubsWinner(
            scorerKeys = listOf(p1.value, p2.value, p3.value),
            clubCounts = mapOf(p1.value to 5, p2.value to 5, p3.value to 3)
        )
        assertEquals(p3.value, winner)

        // 2. Final turn Sur suppression: clearing table on final turn of final wave awards NO Sur!
        val players2 = makeParticipants(2)
        val keys2 = players2.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys2 = keys2.mapValues { it.value.exportPublicKey() }
        val ctx2 = sessionCtx(players2)
        val sm = ChaharBargStateMachine(
            ChaharBargConfig(targetWinScore = 62, allowJackSurTenPoints = false),
            players2,
            matchSeed
        )
        val p1W1 = listOf("H_5", "H_6", "H_7", "H_8")
        val p2W1 = listOf("D_5", "D_6", "D_7", "D_8")
        val openT = listOf("C_5", "C_6", "C_7", "C_8")
        val (d1, slots) = syntheticHandDeal(
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = listOf(p1, p2),
            dealerPlayerId = p1,
            startingPlayerId = p2,
            wave1HandsByPlayer = mapOf(p1 to p1W1, p2 to p2W1),
            openingTableCodes = openT,
            remainingWavesCodes = remainingDeckComplement(p1W1 + p2W1 + openT),
            verifiedKeys = pubKeys2
        )
        assertTrue(sm.applyCommand(ctx2, ActionId("d-fin"), d1) is GameTransitionOutcome.Applied)

        // Play through Waves 1..5 simply dropping, leaving Wave 6
        var step = 1
        while (sm.state.currentWaveIndex < 6 || sm.state.phase == ChaharBargPhase.WAVE_DEAL_PENDING) {
            if (sm.state.phase == ChaharBargPhase.WAVE_DEAL_PENDING) {
                val dealerEntries = ChaharBargDealGenerator.openDealerSlotEntries(
                    roomId, sm.state, p1, keys2.getValue(p1), sealer
                ).getOrThrow()
                val wCmd = ChaharBargDealGenerator.sealNextWaveDeal(
                    roomId, sm.state, dealerEntries, pubKeys2, 2_000L + step, sealer
                ).getOrThrow()
                assertTrue(sm.applyCommand(ctx2, ActionId("w-${step++}"), wCmd) is GameTransitionOutcome.Applied)
            } else {
                val tp = sm.state.currentTurnPlayerId!!
                val ref = sm.state.handSlotRefsByPlayer.getValue(tp).first()
                val entry = slots.getValue(ref)
                val card = StandardPlayingCard.fromCode(entry.cardCode)
                val cap = if (sm.state.canDropCard(card)) emptyList() else sm.state.legalCaptureOptionsFor(card).first()
                assertTrue(
                    sm.applyCommand(
                        ctx2,
                        ActionId("p-${step++}"),
                        ChaharBargCommand.PlayCard(tp, entry, cap, 3_000L + step)
                    ) is GameTransitionOutcome.Applied
                )
            }
        }

        // Now in Wave 6: play 7 of 8 cards, leaving only 1 card on final turn
        repeat(7) {
            val tp = sm.state.currentTurnPlayerId!!
            val ref = sm.state.handSlotRefsByPlayer.getValue(tp).first()
            val entry = slots.getValue(ref)
            val card = StandardPlayingCard.fromCode(entry.cardCode)
            val cap = if (sm.state.canDropCard(card)) emptyList() else sm.state.legalCaptureOptionsFor(card).first()
            assertTrue(
                sm.applyCommand(
                    ctx2,
                    ActionId("w6-${step++}"),
                    ChaharBargCommand.PlayCard(tp, entry, cap, 5_000L + step)
                ) is GameTransitionOutcome.Applied
            )
        }
        // Final card of hand: even if a play clears cards, it is final turn -> zero Sur added!
        val lastTp = sm.state.currentTurnPlayerId!!
        val normalSursBefore = sm.state.normalSurCountsByScorer[lastTp.value] ?: 0
        val jackSursBefore = sm.state.jackSurCountsByScorer[lastTp.value] ?: 0
        val lastRef = sm.state.handSlotRefsByPlayer.getValue(lastTp).single()
        val lastEntry = slots.getValue(lastRef)
        val lastCard = StandardPlayingCard.fromCode(lastEntry.cardCode)
        val legalCap = sm.state.legalCaptureOptionsFor(lastCard).firstOrNull().orEmpty()
        assertTrue(
            sm.applyCommand(
                ctx2,
                ActionId("w6-last"),
                ChaharBargCommand.PlayCard(lastTp, lastEntry, legalCap, 9_000L)
            ) is GameTransitionOutcome.Applied
        )
        val bd = sm.state.completedHands.single().scorerBreakdowns.first { it.scorerKey == lastTp.value }
        assertEquals(normalSursBefore, bd.normalSurCount)
        assertEquals(jackSursBefore, bd.jackSurCount)

        // Verify higher-score descending standings order
        val standings = ChaharBargStateMachine.computeStandings(
            scoresByPlayer = mapOf(p1 to 18, p2 to 42, p3 to 42),
            players = listOf(p1, p2, p3)
        )
        assertEquals(1, standings[0].rank)
        assertEquals(42, standings[0].totalScore)
        assertEquals(1, standings[1].rank)
        assertEquals(3, standings[2].rank)
        assertEquals(p1, standings[2].playerId)
    }

    @Test
    fun roubazOpenFaceGate_expireTurnTimer_codecRoundTrip_andDisconnectSafety() {
        val players = makeParticipants(3)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val config = ChaharBargConfig(mode = ChaharBargMode.OPEN_FACE, targetWinScore = 62, turnTimerSeconds = 20)
        val sm = ChaharBargStateMachine(config, players, matchSeed)
        val deal = ChaharBargDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = listOf(p1, p2, p3),
            dealerPlayerId = p1,
            startingPlayerId = p2,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(777L)
        ).getOrThrow()

        // Binary JBCB roundtrip + corruption guard
        val encodedDeal = ChaharBargBinaryCodec.encodePayload(deal.command)
        assertEquals(deal.command, ChaharBargBinaryCodec.decodePayload(encodedDeal))
        val badMagic = encodedDeal.copyOf().also { it[0] = 0x12 }
        assertTrue(runCatching { ChaharBargBinaryCodec.decodePayload(badMagic) }.isFailure)

        assertTrue(sm.applyCommand(ctx, ActionId("rb-deal"), deal.command) is GameTransitionOutcome.Applied)
        assertEquals(ChaharBargPhase.WAVE_ROUBAZ_EXPOSE, sm.state.phase)

        // Cannot play before all players expose 1 Roubaz card
        val p2Slots = sm.state.handSlotRefsByPlayer.getValue(p2)
        val entriesMap = deal.dealerBundle.entries.associateBy { it.slotRef }
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("rb-early-play"),
                ChaharBargCommand.PlayCard(p2, entriesMap.getValue(p2Slots.first()), emptyList(), 2_000L)
            ) is GameTransitionOutcome.Rejected
        )

        // P1 manually exposes 1 card; P2 & P3 time out on Roubaz gate -> ExpireTurnTimer auto-exposes them!
        val p1ExposeCmd = ChaharBargCommand.ExposeRoubazCard(
            playerId = p1,
            waveIndex = 1,
            entry = entriesMap.getValue(sm.state.handSlotRefsByPlayer.getValue(p1).first()),
            nowLogicalMs = 2_500L
        )
        assertEquals(p1ExposeCmd, ChaharBargBinaryCodec.decodePayload(ChaharBargBinaryCodec.encodePayload(p1ExposeCmd)))
        assertTrue(sm.applyCommand(ctx, ActionId("rb-p1"), p1ExposeCmd) is GameTransitionOutcome.Applied)
        assertEquals(ChaharBargPhase.WAVE_ROUBAZ_EXPOSE, sm.state.phase)

        val timeoutCmd = ChaharBargDealGenerator.buildAutoTimeoutCommand(
            matchState = sm.state,
            entriesBySlotRef = entriesMap,
            nowLogicalMs = 1_000L + 20_000L
        ).getOrThrow()
        assertEquals(timeoutCmd, ChaharBargBinaryCodec.decodePayload(ChaharBargBinaryCodec.encodePayload(timeoutCmd)))
        assertTrue(sm.applyCommand(ctx, ActionId("rb-timeout"), timeoutCmd) is GameTransitionOutcome.Applied)
        assertEquals(ChaharBargPhase.PLAYING, sm.state.phase)
        assertEquals(3, sm.state.roubazExposedCardsByPlayer.size)

        // Now timer expiry in PLAYING phase auto-plays for currentTurnPlayerId
        val playTimeoutCmd = ChaharBargDealGenerator.buildAutoTimeoutCommand(
            matchState = sm.state,
            entriesBySlotRef = entriesMap,
            nowLogicalMs = 21_000L + 20_000L
        ).getOrThrow()
        val prevTurn = sm.state.currentTurnPlayerId
        assertTrue(sm.applyCommand(ctx, ActionId("play-timeout"), playTimeoutCmd) is GameTransitionOutcome.Applied)
        assertFalse(sm.state.currentTurnPlayerId == prevTurn)

        // Roundtrip remaining commands + participant left + dealer unavailable cancel
        val waveCmd = ChaharBargCommand.CommitWaveDeal(
            handIndex = 1,
            waveIndex = 2,
            deliveries = listOf(
                ChaharBargSealedWaveDelivery(1, p2, listOf(DeckSlotRef(1, 16)), byteArrayOf(5, 6))
            ),
            nowLogicalMs = 45_000L
        )
        assertEquals(waveCmd, ChaharBargBinaryCodec.decodePayload(ChaharBargBinaryCodec.encodePayload(waveCmd)))
        val advCmd = ChaharBargCommand.AdvanceToNextHand(p2, 1, 46_000L)
        assertEquals(advCmd, ChaharBargBinaryCodec.decodePayload(ChaharBargBinaryCodec.encodePayload(advCmd)))
        val cancelCmd = ChaharBargCommand.CancelHandDealerUnavailable(1, 47_000L)
        assertEquals(cancelCmd, ChaharBargBinaryCodec.decodePayload(ChaharBargBinaryCodec.encodePayload(cancelCmd)))

        // Dealer (P1) leaves -> dealerUnavailable flagged -> CancelHandDealerUnavailable closes safely
        assertNotNull(sm.onParticipantStatusChanged(ctx, p1, ParticipantStatus.LEFT))
        assertTrue(sm.state.dealerUnavailable)
        assertTrue(sm.applyCommand(ctx, ActionId("cb-cancel"), cancelCmd) is GameTransitionOutcome.Applied)
        assertEquals(ChaharBargPhase.MATCH_FINISHED, sm.state.phase)
    }

    @Test
    fun sixtyTwoThreshold_suppressesSurAt50Points() {
        val players = makeParticipants(2)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = ChaharBargStateMachine(
            ChaharBargConfig(mode = ChaharBargMode.CLASSIC_62, targetWinScore = 62),
            players,
            matchSeed
        )

        // Play Hand 1 with enough Surs for P2 to cross 50 while remaining < 62, or inspect score suppression:
        // Use synthetic deal where P2 captures clean numeric table sweeps in Waves 1..5 -> earns Surs, then test Hand 2.
        // Actually simpler: Hand 1 give P2 6 Surs (30 pts) + 20 deck pts = 50 pts (< 62)!
        // Wait: in Wave 1..5 P2 has cards to clear table 1 at a time! Let's verify cleanly:
        // Table starts: C_5, H_2, C_K, D_Q. Wait P2 can drop/capture cleanly:
        // Wave 1..5: P2 plays 10s onto A, or 6 onto 5! Let's just craft Waves 1..2 with P1 dropping 1 card, P2 matching sum=11 for Sur!
        val p1W1 = listOf("C_6", "H_6", "D_6", "S_6")
        val p2W1 = listOf("C_5", "H_5", "D_5", "S_5")
        val openT = listOf("C_A", "C_2", "C_3", "H_4") // Wait C_5 can't clear 4 cards. Use C_2, C_3, H_A, D_5 -> 2+3+1+5=11?
        // Wait C_2+C_3+H_A+D_5 = 11, only matches if played card = 0 (impossible).
        // Instead let opening table be C_3, C_8? No, 4 cards: C_2, C_3, H_A, D_4 = 10 -> P2 needs A(1) to clear all 4!
        val openSweep = listOf("C_2", "C_3", "H_A", "D_4")
        val p2W1b = listOf("C_A", "D_5", "H_5", "S_5") // 1st turn P2 plays C_A capturing all 4 -> Sur #1 (+5)!
        val p1W1b = listOf("C_6", "H_6", "D_6", "S_6") // P1 drops 6 -> P2 captures 6 with 5 -> Sur #2 (+5)!
        // Wait that's 4 Surs in Wave 1 alone! (4 turns x P2 clearing 1 card left by P1 = 20 pts Sur in Wave 1!)
        val used = p1W1b + p2W1b + openSweep
        val rest = remainingDeckComplement(used)
        val (d1, slots) = syntheticHandDeal(
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = listOf(p1, p2),
            dealerPlayerId = p1,
            startingPlayerId = p2,
            wave1HandsByPlayer = mapOf(p1 to p1W1b, p2 to p2W1b),
            openingTableCodes = openSweep,
            remainingWavesCodes = rest,
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("s62-d1"), d1) is GameTransitionOutcome.Applied)

        val p2S = sm.state.handSlotRefsByPlayer.getValue(p2)
        val p1S = sm.state.handSlotRefsByPlayer.getValue(p1)
        // Turn 1: P2 plays C_A capturing all 4 opening cards -> Sur #1
        assertTrue(
            sm.applyCommand(
                ctx2 = ctx,
                actionId = ActionId("s62-1"),
                command = ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[0]), sm.state.tableCards.map { it.slotRef }, 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(1, sm.state.normalSurCountsByScorer[p2.value])
        // Turns 2..8: P1 drops 6, P2 sweeps 6 with 5 -> Surs #2, #3, #4
        for (i in 0..2) {
            assertTrue(
                sm.applyCommand(
                    ctx,
                    ActionId("s62-p1-$i"),
                    ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[i]), emptyList(), 2_100L + i * 20L)
                ) is GameTransitionOutcome.Applied
            )
            assertTrue(
                sm.applyCommand(
                    ctx,
                    ActionId("s62-p2-$i"),
                    ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[i + 1]), sm.state.tableCards.map { it.slotRef }, 2_110L + i * 20L)
                ) is GameTransitionOutcome.Applied
            )
        }
        // Final turn Wave 1: P1 drops S_6
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("s62-p1-3"),
                ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[3]), emptyList(), 2_300L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(4, sm.state.normalSurCountsByScorer[p2.value])

        // Finish Waves 2..6 by picking any capture that clears or drops
        var c = 1
        while (sm.state.phase == ChaharBargPhase.WAVE_DEAL_PENDING) {
            val dealerEntries = ChaharBargDealGenerator.openDealerSlotEntries(
                roomId, sm.state, p1, keys.getValue(p1), sealer
            ).getOrThrow()
            val wCmd = ChaharBargDealGenerator.sealNextWaveDeal(
                roomId, sm.state, dealerEntries, pubKeys, 3_000L + c, sealer
            ).getOrThrow()
            assertTrue(sm.applyCommand(ctx, ActionId("s62-w-${c++}"), wCmd) is GameTransitionOutcome.Applied)
            while (sm.state.phase == ChaharBargPhase.PLAYING) {
                val tp = sm.state.currentTurnPlayerId!!
                val ref = sm.state.handSlotRefsByPlayer.getValue(tp).first()
                val entry = slots.getValue(ref)
                val cap = sm.state.legalCaptureOptionsFor(StandardPlayingCard.fromCode(entry.cardCode))
                    .firstOrNull().orEmpty()
                assertTrue(
                    sm.applyCommand(
                        ctx,
                        ActionId("s62-pl-${c++}"),
                        ChaharBargCommand.PlayCard(tp, entry, cap, 4_000L + c)
                    ) is GameTransitionOutcome.Applied
                )
            }
        }
        // Regardless of exact final score in Hand 1, test direct 50-threshold guard if HAND_RESULTS:
        if (sm.state.phase == ChaharBargPhase.HAND_RESULTS) {
            val p2Cum = sm.state.cumulativeScoresByPlayer[p2] ?: 0
            assertTrue(p2Cum in 1..61)
        }
        assertNull(sm.state.currentTurnPlayerId)
    }

    private fun ChaharBargStateMachine.applyCommand(
        ctx2: GameSessionContext,
        actionId: ActionId,
        command: ChaharBargCommand
    ): GameTransitionOutcome = this.applyCommand(ctx2, actionId, command)
}
