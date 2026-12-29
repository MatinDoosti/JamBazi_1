package com.example.game.chaharbarg

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.CardDeckBinaryCodec
import com.example.game.carddeck.CardDeckCommitment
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های قوانین تکمیلی چهاربرگ (سور سرباز سخت‌گیرانه، حذف سور حریف، سور برگ/موج آخر، سقف ۶۴)
 * و هوش مصنوعی [ChaharBargBotAi] به همراه کاتالوگ ربات‌ها [BotPlayerCatalog].
 */
class ChaharBargBotAndRulesTest {

    private val roomId = RoomId("room-cb-bot-rules")
    private val matchSeed = ByteArray(16) { (it + 11).toByte() }
    private val sealer = HpkeHiddenStateSealerHook()

    private fun makeTwoPlayers(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "بازیکن ۱", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "مجید (ربات)", 2L, ParticipantStatus.ACTIVE)
    )

    private fun sessionCtx(players: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = players.first().playerId,
            participants = players.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

    private fun remainingDeckComplement(usedCodes: List<String>): List<String> {
        val full = StandardPlayingCard.standardDeck52Codes().toMutableList()
        for (code in usedCodes) {
            check(full.remove(code)) { "Missing or duplicate code: $code" }
        }
        return full
    }

    private fun syntheticDeal(
        matchId: String,
        wave1Hands: Map<PlayerId, List<String>>,
        openingTableCodes: List<String>,
        verifiedKeys: Map<PlayerId, HpkePublicKey>
    ): Pair<ChaharBargCommand.CommitHandDeal, Map<DeckSlotRef, SecretCardSlotEntry>> {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val seatOrder = listOf(p1, p2)
        val deckCtx = ChaharBargDealGenerator.deckContext(roomId, matchId, 1)
        val used = wave1Hands.getValue(p1) + wave1Hands.getValue(p2) + openingTableCodes
        val rest = remainingDeckComplement(used)
        val allCodes = wave1Hands.getValue(p1) + wave1Hands.getValue(p2) + openingTableCodes + rest
        val entries = allCodes.mapIndexed { idx, code ->
            SecretCardSlotEntry(1, idx, code, ByteArray(16) { ((idx * 5 + it) and 0x7F).toByte() })
        }
        val commitments = entries.map { CardDeckCommitment.computeSlotCommitment(deckCtx, it) }
        val deckSalt = ByteArray(16) { 21 }
        val fullHash = CardDeckCommitment.computeFullDeckCommitment(deckCtx, 1, commitments, deckSalt)

        val sealed = LinkedHashMap<PlayerId, ByteArray>()
        val handSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>()
        var cursor = 0
        for (pid in listOf(p1, p2)) {
            val slice = entries.subList(cursor, cursor + 4)
            handSlots[pid] = slice.map { it.slotRef }
            sealed[pid] = sealer.sealForPlayer(
                roomId = roomId,
                gameId = ChaharBargConstants.GAME_ID,
                purpose = deckCtx.initialHandPurpose(1),
                recipientPeerId = PeerId(pid.value),
                recipientPublicKeysetBytes = verifiedKeys.getValue(pid).keysetBytes,
                plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(slice))
            ).getOrThrow().ciphertext
            cursor += 4
        }
        val openingEntries = entries.subList(cursor, cursor + openingTableCodes.size).toList()
        cursor += openingTableCodes.size

        val bundle = DealerSecretDeckBundle(1, entries, deckSalt)
        val dealerEnv = sealer.sealForPlayer(
            roomId = roomId,
            gameId = ChaharBargConstants.GAME_ID,
            purpose = deckCtx.dealerBundlePurpose(1),
            recipientPeerId = PeerId(p1.value),
            recipientPublicKeysetBytes = verifiedKeys.getValue(p1).keysetBytes,
            plaintext = CardDeckBinaryCodec.encodeDealerDeckBundle(bundle)
        ).getOrThrow().ciphertext

        return ChaharBargCommand.CommitHandDeal(
            handIndex = 1,
            dealerPlayerId = p1,
            startingPlayerId = p2,
            seatOrder = seatOrder,
            slotCommitments = commitments,
            fullDeckCommitmentHash = fullHash,
            dealerSealedDeckEnvelope = dealerEnv,
            sealedInitialHandsByPlayer = sealed,
            initialHandSlotsByPlayer = handSlots,
            openingTableEntries = openingEntries,
            initialDrawCursor = cursor,
            nowLogicalMs = 1_000L
        ) to entries.associateBy { it.slotRef }
    }

    @Test
    fun configDefaultsAndTarget64RoundTrip_areValidAndExact() {
        val def = ChaharBargConfig()
        assertEquals(64, def.targetWinScore)
        assertTrue(def.validate(2) is ConfigValidationResult.Valid)
        assertTrue(def.validate(4) is ConfigValidationResult.Valid)

        val rich = ChaharBargConfig(
            mode = ChaharBargMode.CLASSIC_62,
            targetWinScore = 64,
            allowJackSurTenPoints = true,
            requireSingleJackForJackSur = true,
            cancelOpponentSurOnSur = true,
            allowSurOnLastCardOfWave = false,
            allowSurOnFinalWave = true
        )
        val decoded = ChaharBargConfig.fromRawConfigMap(rich.toRawConfigMap()).getOrThrow()
        assertEquals(rich, decoded)
    }

    @Test
    fun strictSingleJackSur_awardsTenOnlyWhenSingleJackOnTable_notMultiCardSweep() {
        val players = makeTwoPlayers()
        val p1 = players[0].playerId
        val p2 = players[1].playerId
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = ChaharBargStateMachine(
            ChaharBargConfig(
                targetWinScore = 64,
                allowJackSurTenPoints = true,
                requireSingleJackForJackSur = true
            ),
            players,
            matchSeed
        )
        val (deal, slots) = syntheticDeal(
            matchId = sm.state.matchId,
            wave1Hands = mapOf(
                p1 to listOf("D_J", "H_Q", "S_Q", "H_6"),
                p2 to listOf("H_J", "S_2", "D_3", "C_4")
            ),
            openingTableCodes = listOf("C_A", "D_A", "S_5", "H_5"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("d1"), deal) is GameTransitionOutcome.Applied)

        val p2Slots = sm.state.handSlotRefsByPlayer.getValue(p2)
        val p1Slots = sm.state.handSlotRefsByPlayer.getValue(p1)
        val tableSlots = sm.state.tableCards.map { it.slotRef }

        // P2 با سرباز کل ۴ کارت غیرسرباز زمین را جارو می‌کند -> با قوانین سخت‌گیرانه سور سرباز نمی‌گیرد!
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("m1"),
                ChaharBargCommand.PlayCard(p2, slots.getValue(p2Slots[0]), tableSlots, 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(0, sm.state.jackSurCountsByScorer[p2.value] ?: 0)

        // زمین خالی است: P1 با یکی از غیرسربازها کارت ندارد؛ صبر کنیم تا نوبت بعد زمین تک‌سرباز شود:
        // P1 بی‌بی می‌اندازد -> P2؟ خیر، فرض کنیم با کارت غیرسرباز دیگر، بیایید آزمون خالص تک‌سرباز بسازیم:
        val smSingle = ChaharBargStateMachine(
            ChaharBargConfig(
                targetWinScore = 64,
                allowJackSurTenPoints = true,
                requireSingleJackForJackSur = true
            ),
            players,
            matchSeed
        )
        val (deal2, slots2) = syntheticDeal(
            matchId = smSingle.state.matchId,
            wave1Hands = mapOf(
                p1 to listOf("D_J", "H_Q", "S_Q", "H_6"),
                p2 to listOf("H_J", "S_J", "C_K", "D_K")
            ),
            openingTableCodes = listOf("H_5", "S_6", "D_7", "C_8"),
            verifiedKeys = pubKeys
        )
        assertTrue(smSingle.applyCommand(ctx, ActionId("d2"), deal2) is GameTransitionOutcome.Applied)
        val s2P2 = smSingle.state.handSlotRefsByPlayer.getValue(p2)
        val s2P1 = smSingle.state.handSlotRefsByPlayer.getValue(p1)
        // P2 ابتدا تمام ۴ کارت غیرسرباز را با H_J جمع می‌کند (سور = ۰)
        assertTrue(
            smSingle.applyCommand(
                ctx,
                ActionId("s2-1"),
                ChaharBargCommand.PlayCard(p2, slots2.getValue(s2P2[0]), smSingle.state.tableCards.map { it.slotRef }, 3_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(0, smSingle.state.jackSurCountsByScorer[p2.value] ?: 0)
        // P1 سرباز D_J را روی زمین خالی می‌اندازد (زمین دقیقاً ۱ سرباز دارد)
        assertTrue(
            smSingle.applyCommand(
                ctx,
                ActionId("s2-2"),
                ChaharBargCommand.PlayCard(p1, slots2.getValue(s2P1[0]), emptyList(), 3_100L)
            ) is GameTransitionOutcome.Applied
        )
        // P2 با S_J تک‌سرباز روی زمین را می‌زند -> سور سرباز +۱۰ ثبت می‌شود!
        assertTrue(
            smSingle.applyCommand(
                ctx,
                ActionId("s2-3"),
                ChaharBargCommand.PlayCard(p2, slots2.getValue(s2P2[1]), smSingle.state.tableCards.map { it.slotRef }, 3_200L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(1, smSingle.state.jackSurCountsByScorer[p2.value])
        assertEquals(10, smSingle.state.lastSurEvent?.pointsAwarded)
        assertTrue(smSingle.state.lastSurEvent?.isJackSur == true)
    }

    @Test
    fun cancelOpponentSurOnSur_decrementsOpponentSurWhenSecondSideScoresSur() {
        val players = makeTwoPlayers()
        val p1 = players[0].playerId
        val p2 = players[1].playerId
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = ChaharBargStateMachine(
            ChaharBargConfig(targetWinScore = 64, cancelOpponentSurOnSur = true),
            players,
            matchSeed
        )
        // P2 starts: S_A captures H_A+S_2+C_3+D_4 -> P2 gets 1 Sur!
        // Next P1 drops H_2 -> table [H_2].
        // Wait: P2 plays S_9 (2+9=11) -> captures H_2 -> P2 gets another Sur (2 Surs total for P2) OR P2 drops D_K (if no capture) so table has [H_2, D_K], still not 1 card!
        // Wait: when P2 drops onto empty table: if P1 sweeps something -> P1 drops -> Wait: to give P1 a single card to Sur, let P1 sweep 2 cards [H_2, D_K] NOT with 1 card -> P1 has [C_A, S_8] (can capture H_2+S_8? No 2+8=10 != 11!).
        // Even simpler: P2 starts with D_2+D_8 -> no, wave 1 opening table has 4 cards summing to 10 (A,2,3,4).
        // P2 captures ALL 4 with S_A -> P2 has 1 Sur, table EMPTY!
        // Next P1 drops C_7 [table=7]. P2 plays C_4 -> 4+7=11 -> P2 captures C_7 -> P2 has 2 Surs, table EMPTY!
        //Wait if table is empty again and it's P1's turn, P1 has to drop onto empty!
        // WAIT! How DOES the second player ever get a Sur?! By playing AFTER the first player cleared?
        // Player P2 clears -> table empty -> P1 drops X -> P2 doesn't match X (P2 drops Y) -> table=[X,Y] -> P1 takes BOTH X+Y? YES! If X+Y+cardInHand=11!! e.g. P1 drops 2 [table=2], P2 doesn't have 9 so P2 drops 3 [table=2,3], P1 plays 6 -> 6+2+3=11 -> P1 CLEARS [2,3] -> P1 SCORES SUR AND CANCELS P2'S SUR!!
        val (deal, slots) = syntheticDeal(
            matchId = sm.state.matchId,
            wave1Hands = mapOf(
                p1 to listOf("C_2", "H_6", "H_Q", "S_Q"),
                p2 to listOf("S_A", "D_3", "C_K", "S_K")
            ),
            openingTableCodes = listOf("H_A", "S_2", "C_3", "D_4"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("d-can"), deal) is GameTransitionOutcome.Applied)
        val p1S = sm.state.handSlotRefsByPlayer.getValue(p1)
        val p2S = sm.state.handSlotRefsByPlayer.getValue(p2)

        // 1. P2 plays S_A -> clears A+2+3+4 -> P2 has 1 Sur!
        assertTrue(sm.applyCommand(ctx, ActionId("m1"), ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[0]), sm.state.tableCards.map { it.slotRef }, 1_000L)) is GameTransitionOutcome.Applied)
        assertEquals(1, sm.state.normalSurCountsByScorer[p2.value])
        // 2. P1 drops C_2 onto empty table
        assertTrue(sm.applyCommand(ctx, ActionId("m2"), ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[0]), emptyList(), 1_100L)) is GameTransitionOutcome.Applied)
        // 3. P2 drops D_3 (3 + 2 = 5 != 11) -> table now [C_2, D_3]
        assertTrue(sm.applyCommand(ctx, ActionId("m3"), ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[1]), emptyList(), 1_200L)) is GameTransitionOutcome.Applied)
        // 4. P1 plays H_6 capturing C_2 + D_3 (6 + 2 + 3 = 11) -> P1 scores Sur -> CANCELS P2's Sur!
        assertTrue(sm.applyCommand(ctx, ActionId("m4"), ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[1]), sm.state.tableCards.map { it.slotRef }, 1_300L)) is GameTransitionOutcome.Applied)
        assertEquals(0, sm.state.normalSurCountsByScorer[p2.value] ?: 0)
        assertEquals(0, sm.state.normalSurCountsByScorer[p1.value] ?: 0)
        assertTrue(sm.state.lastSurEvent?.cancelledOpponentSur == true)
    }

    @Test
    fun allowSurOnLastCardOfWaveFalse_suppressesSurOnWaveFinalPlay() {
        val players = makeTwoPlayers()
        val p1 = players[0].playerId
        val p2 = players[1].playerId
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = ChaharBargStateMachine(
            ChaharBargConfig(targetWinScore = 64, allowSurOnLastCardOfWave = false),
            players,
            matchSeed
        )
        // 8 turns in Wave 1: on Turn 8 (P1's 4th card), P1 captures the only card on table -> allActiveHandsEmpty == true!
        val (deal, slots) = syntheticDeal(
            matchId = sm.state.matchId,
            wave1Hands = mapOf(
                p1 to listOf("H_7", "H_8", "H_Q", "S_6"),
                p2 to listOf("D_J", "D_9", "S_9", "C_5")
            ),
            openingTableCodes = listOf("C_2", "D_2", "S_3", "H_3"),
            verifiedKeys = pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("dlw"), deal) is GameTransitionOutcome.Applied)
        val p1S = sm.state.handSlotRefsByPlayer.getValue(p1)
        val p2S = sm.state.handSlotRefsByPlayer.getValue(p2)

        // T1: P2 captures opening 4 with D_J (Jack sweep, no Sur)
        assertTrue(sm.applyCommand(ctx, ActionId("lw1"), ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[0]), sm.state.tableCards.map { it.slotRef }, 100L)) is GameTransitionOutcome.Applied)
        // T2..T7: non-capturing drops/trades leaving only C_5 on table before T8
        assertTrue(sm.applyCommand(ctx, ActionId("lw2"), ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[0]), emptyList(), 200L)) is GameTransitionOutcome.Applied) // table H_7
        assertTrue(sm.applyCommand(ctx, ActionId("lw3"), ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[1]), emptyList(), 300L)) is GameTransitionOutcome.Applied) // table H_7, D_9
        assertTrue(sm.applyCommand(ctx, ActionId("lw4"), ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[1]), emptyList(), 400L)) is GameTransitionOutcome.Applied) // table H_7, D_9, H_8
        assertTrue(sm.applyCommand(ctx, ActionId("lw5"), ChaharBargCommand.PlayCard(p2, slots.getValue(p2S[2]), emptyList(), 500L)) is GameTransitionOutcome.Applied) // table H_7, D_9, H_8, S_9
        assertTrue(sm.applyCommand(ctx, ActionId("lw6"), ChaharBargCommand.PlayCard(p1, slots.getValue(p1S[2]), emptyList(), 600L)) is GameTransitionOutcome.Applied) // drops H_Q
        // P2 has C_5: can capture nothing? 5+7=12, 5+8=13, 5+9=14 -> drops C_5! Wait then table has H_7, D_9, H_8, S_9, H_Q, C_5 so S_6 cannot clear all!
        // Let's clear [H_7..S_9] with D_J later OR make P2 clear everything on T7, then P1? No if P2 clears on T7, P1 can only drop on T8!
        // So make P1 take EVERYTHING on T6 -> wait then T7 P2 drops C_5, T8 P1 captures C_5 with S_6!!
        // Re-arrange p1/p2 above: if P1 has D_J at p1S[2] and P2 drops 3 cards while P1 clears table on T6, P2 drops C_5 on T7, P1 plays S_6 capturing C_5 on T8!
        val smLastCard = ChaharBargStateMachine(
            ChaharBargConfig(targetWinScore = 64, allowSurOnLastCardOfWave = false),
            players,
            matchSeed
        )
        val (dLC, sLC) = syntheticDeal(
            matchId = smLastCard.state.matchId,
            wave1Hands = mapOf(
                p1 to listOf("H_7", "H_8", "D_J", "S_6"),
                p2 to listOf("H_J", "D_9", "S_9", "C_5")
            ),
            openingTableCodes = listOf("C_2", "D_2", "S_3", "H_3"),
            verifiedKeys = pubKeys
        )
        assertTrue(smLastCard.applyCommand(ctx, ActionId("dl2"), dLC) is GameTransitionOutcome.Applied)
        val l1 = smLastCard.state.handSlotRefsByPlayer.getValue(p1)
        val l2 = smLastCard.state.handSlotRefsByPlayer.getValue(p2)
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t1"), ChaharBargCommand.PlayCard(p2, sLC.getValue(l2[0]), smLastCard.state.tableCards.map { it.slotRef }, 100L)) is GameTransitionOutcome.Applied)
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t2"), ChaharBargCommand.PlayCard(p1, sLC.getValue(l1[0]), emptyList(), 200L)) is GameTransitionOutcome.Applied) // H_7
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t3"), ChaharBargCommand.PlayCard(p2, sLC.getValue(l2[1]), emptyList(), 300L)) is GameTransitionOutcome.Applied) // H_7, D_9
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t4"), ChaharBargCommand.PlayCard(p1, sLC.getValue(l1[1]), emptyList(), 400L)) is GameTransitionOutcome.Applied) // H_7, D_9, H_8
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t5"), ChaharBargCommand.PlayCard(p2, sLC.getValue(l2[2]), emptyList(), 500L)) is GameTransitionOutcome.Applied) // H_7, D_9, H_8, S_9
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t6"), ChaharBargCommand.PlayCard(p1, sLC.getValue(l1[2]), smLastCard.state.tableCards.map { it.slotRef }, 600L)) is GameTransitionOutcome.Applied) // D_J sweeps all non-Jacks! Table EMPTY.
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t7"), ChaharBargCommand.PlayCard(p2, sLC.getValue(l2[3]), emptyList(), 700L)) is GameTransitionOutcome.Applied) // C_5 dropped on empty table
        assertTrue(smLastCard.applyCommand(ctx, ActionId("t8"), ChaharBargCommand.PlayCard(p1, sLC.getValue(l1[3]), smLastCard.state.tableCards.map { it.slotRef }, 800L)) is GameTransitionOutcome.Applied) // S_6 captures C_5 on final card of Wave 1!
        assertEquals(0, smLastCard.state.normalSurCountsByScorer[p1.value] ?: 0)
        assertTrue(smLastCard.state.lastSurEvent == null)
    }

    @Test
    fun botAi_prefersJackSur_normalSur_highScoringCards_andSafeDrops() {
        val p1 = PlayerId("p1")
        val bot = PlayerId("bot-ai-majid")
        val stateBase = ChaharBargMatchState(
            matchId = "cb-ai-1",
            config = ChaharBargConfig(
                targetWinScore = 64,
                allowJackSurTenPoints = true,
                requireSingleJackForJackSur = true
            ),
            handIndex = 1,
            phase = ChaharBargPhase.PLAYING,
            seatOrder = listOf(p1, bot),
            activePlayerIds = setOf(p1, bot),
            currentWaveIndex = 1,
            totalWavesInHand = 6,
            handCountsByPlayer = mapOf(p1 to 4, bot to 4),
            currentTurnPlayerId = bot
        )

        // ۱. انتخاب بین سور سرباز (+۱۰) و جمع معمولی ۱۰ خشت -> باید سور سرباز انتخاب شود
        val jackEntry = ChaharBargLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.JACK), ByteArray(16))
        val otherEntry = ChaharBargLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.THREE), ByteArray(16))
        val singleJackTable = listOf(
            ChaharBargSlotCard(DeckSlotRef(1, 10), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.JACK))
        )
        val jackSurDecision = ChaharBargBotAi.choosePlayMove(
            matchState = stateBase.copy(tableCards = singleJackTable),
            handEntries = listOf(otherEntry, jackEntry)
        )
        assertNotNull(jackSurDecision)
        assertEquals(jackEntry.slotRef, jackSurDecision!!.cardEntry.slotRef)
        assertEquals(listOf(DeckSlotRef(1, 10)), jackSurDecision.captureTableSlotRefs)

        // ۲. انتخاب بین صید ۱۰ خشت (+۳ و خال) و صید بی‌ارزش با دو ترکیب روی زمین
        val eightClubs = ChaharBargLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.EIGHT), ByteArray(16))
        val lowDrop = ChaharBargLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FOUR), ByteArray(16))
        val tableWithTenDiamondsAndThree = listOf(
            ChaharBargSlotCard(DeckSlotRef(1, 11), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.TEN)),
            ChaharBargSlotCard(DeckSlotRef(1, 12), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.THREE)),
            ChaharBargSlotCard(DeckSlotRef(1, 13), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.THREE)),
            ChaharBargSlotCard(DeckSlotRef(1, 14), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.NINE))
        )
        val comboState = stateBase.copy(tableCards = tableWithTenDiamondsAndThree)
        val valueDecision = ChaharBargBotAi.choosePlayMove(
            matchState = comboState,
            handEntries = listOf(lowDrop, eightClubs)
        )
        assertNotNull(valueDecision)
        assertEquals(eightClubs.slotRef, valueDecision!!.cardEntry.slotRef)
        // 8 + 3♣ = 11 یا 8 + 3♥ = 11 -> باید 3♣ گشنیز را ترجیح دهد!
        assertEquals(listOf(DeckSlotRef(1, 12)), valueDecision.captureTableSlotRefs)
        assertTrue(comboState.isCaptureSubsetValid(valueDecision.cardEntry.card, valueDecision.captureTableSlotRefs))

        // ۳. در انداختن روی زمین خالی: باید از ۱۰ خشت و کارت عددی پائین پرهیز کرده و بی‌بی غیرگشنیز را بیندازد
        val tenDiamonds = ChaharBargLocalCardEntry(DeckSlotRef(1, 4), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.TEN), ByteArray(16))
        val lowHeartSix = ChaharBargLocalCardEntry(DeckSlotRef(1, 5), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SIX), ByteArray(16))
        val queenHearts = ChaharBargLocalCardEntry(DeckSlotRef(1, 6), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.QUEEN), ByteArray(16))
        val emptyTableState = stateBase.copy(tableCards = emptyList())
        val dropDecision = ChaharBargBotAi.choosePlayMove(
            matchState = emptyTableState,
            handEntries = listOf(tenDiamonds, lowHeartSix, queenHearts)
        )
        assertNotNull(dropDecision)
        assertEquals(queenHearts.slotRef, dropDecision!!.cardEntry.slotRef)
        assertTrue(dropDecision.captureTableSlotRefs.isEmpty())

        // ۴. در روباز: از افشای ۱۰ خشت و ۲ خاج پرهیز کند
        val twoClubs = ChaharBargLocalCardEntry(DeckSlotRef(1, 7), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO), ByteArray(16))
        val sevenSpades = ChaharBargLocalCardEntry(DeckSlotRef(1, 8), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.SEVEN), ByteArray(16))
        assertEquals(sevenSpades.slotRef, ChaharBargBotAi.chooseRoubazSlot(listOf(tenDiamonds, twoClubs, sevenSpades))?.slotRef)
    }

    @Test
    fun botPlayerCatalog_providesUniqueDeterministicProfiles_andDetection() {
        val ids = BotPlayerCatalog.catalog.map { it.playerId }.toSet()
        assertEquals(7, ids.size)
        assertTrue(BotPlayerCatalog.catalog.all { BotPlayerCatalog.isBotPlayerId(it.playerId) })
        assertFalse(BotPlayerCatalog.isBotPlayerId(PlayerId("human-peer-1")))

        val first = BotPlayerCatalog.nextAvailableBot(emptyList())
        assertEquals(BotPlayerCatalog.catalog.first().playerId, first?.playerId)
        val second = BotPlayerCatalog.nextAvailableBot(listOf(first!!.playerId))
        assertEquals(BotPlayerCatalog.catalog[1].playerId, second?.playerId)
    }

    @Test
    fun classic62_defaultTarget64_blocksSoorAtOrAboveFifty_andCompetitive104StillAwards() {
        val players = makeTwoPlayers()
        val p1 = players[0].playerId
        val p2 = players[1].playerId
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        fun playClearTableForP2(
            config: ChaharBargConfig,
            initialCumulativeScoreP2: Int
        ): ChaharBargMatchState {
            val sm = ChaharBargStateMachine(config, players, matchSeed)
            val (deal, slots) = syntheticDeal(
                matchId = sm.state.matchId,
                wave1Hands = mapOf(
                    p1 to listOf("H_Q", "S_Q", "D_Q", "C_Q"),
                    p2 to listOf("S_A", "D_3", "C_K", "S_K")
                ),
                openingTableCodes = listOf("H_A", "S_2", "C_3", "D_4"),
                verifiedKeys = pubKeys
            )
            assertTrue(sm.applyCommand(ctx, ActionId("d-lock"), deal) is GameTransitionOutcome.Applied)
            if (initialCumulativeScoreP2 > 0) {
                val seededState = sm.state.copy(
                    cumulativeScoresByScorer = mapOf(p2.value to initialCumulativeScoreP2)
                )
                sm.overrideStateForTesting(seededState)
            }
            val p2S = sm.state.handSlotRefsByPlayer.getValue(p2)
            assertTrue(
                sm.applyCommand(
                    ctx,
                    ActionId("m-clear"),
                    ChaharBargCommand.PlayCard(
                        p2,
                        slots.getValue(p2S[0]),
                        sm.state.tableCards.map { it.slotRef },
                        2_000L
                    )
                ) is GameTransitionOutcome.Applied
            )
            return sm.state
        }

        // CLASSIC_62 default targetWinScore = 64: below 50 awards Soor.
        val below50 = playClearTableForP2(
            config = ChaharBargConfig(mode = ChaharBargMode.CLASSIC_62, targetWinScore = 64),
            initialCumulativeScoreP2 = 49
        )
        assertEquals(1, below50.normalSurCountsByScorer[p2.value] ?: 0)

        // CLASSIC_62 default targetWinScore = 64: at 50 blocks Soor.
        val at50Classic = playClearTableForP2(
            config = ChaharBargConfig(mode = ChaharBargMode.CLASSIC_62, targetWinScore = 64),
            initialCumulativeScoreP2 = 50
        )
        assertEquals(0, at50Classic.normalSurCountsByScorer[p2.value] ?: 0)

        // COMPETITIVE_104: at 50 still awards Soor.
        val at50Competitive = playClearTableForP2(
            config = ChaharBargConfig(mode = ChaharBargMode.COMPETITIVE_104, targetWinScore = 104),
            initialCumulativeScoreP2 = 50
        )
        assertEquals(1, at50Competitive.normalSurCountsByScorer[p2.value] ?: 0)
    }
}
