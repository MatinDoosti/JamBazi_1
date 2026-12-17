package com.example.game.chaharbarg

import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DealerSecretDeckBundle
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.HiddenStateSealerHook
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom

data class ChaharBargGeneratedHandDeal(
    val command: ChaharBargCommand.CommitHandDeal,
    val dealerBundle: DealerSecretDeckBundle
)

/**
 * لایه تولید، مهروموم و گشودن دسته‌کارت ۵۲ برگی «چهاربرگ / پاسور» روی HPKE (RFC 9180).
 *
 * ویژگی کلیدی امنیتی: در موج اول فقط ۴ کارت نخست هر بازیکن + ۴ کارت زمین بدون سرباز (J) مهروموم و ارسال می‌شود
 * و موج‌های بعدی دست تا زمان تخلیه کامل دست فعلی در مهروموم دیلر باقی می‌مانند.
 */
object ChaharBargDealGenerator {

    fun deckContext(roomId: RoomId, matchId: String, handIndex: Int): CardDeckContext =
        CardDeckContext(
            roomId = roomId,
            gameId = ChaharBargConstants.GAME_ID,
            matchId = matchId,
            roundIndex = handIndex
        )

    fun generateAndSealHandDeal(
        roomId: RoomId,
        matchId: String,
        handIndex: Int,
        seatOrder: List<PlayerId>,
        dealerPlayerId: PlayerId,
        startingPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<ChaharBargGeneratedHandDeal> {
        if (seatOrder.size !in ChaharBargConstants.MIN_PLAYERS..ChaharBargConstants.MAX_PLAYERS) {
            return Result.failure(IllegalArgumentException("Invalid Chahar Barg player count: ${seatOrder.size}"))
        }
        val context = deckContext(roomId, matchId, handIndex)
        val rawDeckCodes = StandardPlayingCard.standardDeck52Codes()
        val handAllocation = seatOrder.associateWith { ChaharBargConstants.CARDS_PER_WAVE }
        val openingStartSlot = seatOrder.size * ChaharBargConstants.CARDS_PER_WAVE
        val openingEndSlot = openingStartSlot + ChaharBargConstants.OPENING_TABLE_CARDS

        repeat(48) {
            val sealedPkg = CardDeckHpkeEngine.shuffleAndSealDeckEpoch(
                context = context,
                deckEpoch = 1,
                rawCardCodes = rawDeckCodes,
                initialHandsAllocation = handAllocation,
                dealerPlayerId = dealerPlayerId,
                verifiedHpkeKeys = verifiedHpkeKeys,
                sealerHook = sealerHook,
                random = random
            ).getOrElse { return Result.failure(it) }

            val openingEntries = sealedPkg.dealerSecretBundle.entries.subList(openingStartSlot, openingEndSlot).toList()
            val hasJackOnOpeningTable = openingEntries.any { entry ->
                StandardPlayingCard.fromCode(entry.cardCode).rank == PlayingRank.JACK
            }
            if (!hasJackOnOpeningTable) {
                val initialHandSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(seatOrder.size)
                var cursor = 0
                for (pid in seatOrder.sortedBy { it.value }) {
                    val refs = (cursor until cursor + ChaharBargConstants.CARDS_PER_WAVE).map { slotIdx ->
                        DeckSlotRef(deckEpoch = 1, slotIndex = slotIdx)
                    }
                    initialHandSlots[pid] = refs
                    cursor += ChaharBargConstants.CARDS_PER_WAVE
                }

                return Result.success(
                    ChaharBargGeneratedHandDeal(
                        command = ChaharBargCommand.CommitHandDeal(
                            handIndex = handIndex,
                            dealerPlayerId = dealerPlayerId,
                            startingPlayerId = startingPlayerId,
                            seatOrder = seatOrder,
                            slotCommitments = sealedPkg.slotCommitments,
                            fullDeckCommitmentHash = sealedPkg.fullDeckCommitmentHash,
                            dealerSealedDeckEnvelope = sealedPkg.dealerSealedDeckEnvelope,
                            sealedInitialHandsByPlayer = sealedPkg.sealedInitialHandsByPlayer,
                            initialHandSlotsByPlayer = initialHandSlots,
                            openingTableEntries = openingEntries,
                            initialDrawCursor = openingEndSlot,
                            nowLogicalMs = nowLogicalMs
                        ),
                        dealerBundle = sealedPkg.dealerSecretBundle
                    )
                )
            }
        }
        return Result.failure(IllegalStateException("Failed to deal Jack-free opening 4 cards for Chahar Barg"))
    }

    fun sealNextWaveDeal(
        roomId: RoomId,
        matchState: ChaharBargMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook
    ): Result<ChaharBargCommand.CommitWaveDeal> {
        val epoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("Missing current Chahar Barg deck epoch"))
        val activeOrdered = matchState.seatOrder.filter { it in matchState.activePlayerIds }
            .sortedBy { it.value }
        val neededSlots = activeOrdered.size * ChaharBargConstants.CARDS_PER_WAVE
        if (epoch.remainingDrawSlots < neededSlots) {
            return Result.failure(
                IllegalStateException("Insufficient slots (${epoch.remainingDrawSlots} < $neededSlots) for wave deal")
            )
        }

        val context = deckContext(roomId, matchState.matchId, matchState.handIndex)
        var cursor = epoch.nextDrawCursor
        var seq = matchState.nextDrawSeq
        val deliveries = ArrayList<ChaharBargSealedWaveDelivery>(activeOrdered.size)

        for (pid in activeOrdered) {
            val recipientKey = verifiedHpkeKeys[pid]
                ?: return Result.failure(IllegalStateException("Missing HPKE key for ${pid.value}"))
            val refs = (cursor until cursor + ChaharBargConstants.CARDS_PER_WAVE).map { slotIdx ->
                DeckSlotRef(epoch.deckEpoch, slotIdx)
            }
            val secretEntries = refs.map { ref ->
                entriesBySlotRef[ref]
                    ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
            }
            val ciphertext = CardDeckHpkeEngine.sealDrawEntriesForPlayer(
                context = context,
                drawSeq = seq,
                targetPlayerId = pid,
                entries = secretEntries,
                recipientHpkeKey = recipientKey,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }

            deliveries += ChaharBargSealedWaveDelivery(
                drawSeq = seq,
                targetPlayerId = pid,
                slotRefs = refs,
                sealedHandCiphertext = ciphertext
            )
            cursor += ChaharBargConstants.CARDS_PER_WAVE
            seq += 1
        }

        return Result.success(
            ChaharBargCommand.CommitWaveDeal(
                handIndex = matchState.handIndex,
                waveIndex = matchState.currentWaveIndex + 1,
                deliveries = deliveries,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun openLocalHand(
        roomId: RoomId,
        matchState: ChaharBargMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<ChaharBargLocalHandView> {
        val context = deckContext(roomId, matchState.matchId, matchState.handIndex)
        val knownEntries = LinkedHashMap<DeckSlotRef, SecretCardSlotEntry>()

        val initialCt = matchState.sealedInitialHandsByPlayer[localPlayerId]
        if (initialCt != null && initialCt.isNotEmpty()) {
            val payload = CardDeckHpkeEngine.openSealedInitialHand(
                context = context,
                deckEpoch = 1,
                localPlayerId = localPlayerId,
                ciphertext = initialCt,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }
            payload.entries.forEach { knownEntries[it.slotRef] = it }
        }

        for (delivery in matchState.waveDeliveries) {
            if (delivery.targetPlayerId == localPlayerId) {
                val payload = CardDeckHpkeEngine.openSealedDrawPayload(
                    context = context,
                    drawSeq = delivery.drawSeq,
                    localPlayerId = localPlayerId,
                    ciphertext = delivery.sealedHandCiphertext,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).getOrElse { return Result.failure(it) }
                payload.entries.forEach { knownEntries[it.slotRef] = it }
            }
        }

        val activeRefs = matchState.handSlotRefsByPlayer[localPlayerId].orEmpty()
        val resolvedCards = activeRefs.mapNotNull { ref ->
            val secret = knownEntries[ref] ?: return@mapNotNull null
            ChaharBargLocalCardEntry(
                slotRef = ref,
                card = StandardPlayingCard.fromCode(secret.cardCode),
                salt = secret.salt
            )
        }
        return Result.success(
            ChaharBargLocalHandView(handIndex = matchState.handIndex, cards = resolvedCards)
        )
    }

    fun openDealerSlotEntries(
        roomId: RoomId,
        matchState: ChaharBargMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<Map<DeckSlotRef, SecretCardSlotEntry>> {
        val epoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("No current Chahar Barg deck epoch"))
        val context = deckContext(roomId, matchState.matchId, matchState.handIndex)
        val bundle = CardDeckHpkeEngine.openDealerDeckBundle(
            context = context,
            deckEpoch = epoch.deckEpoch,
            dealerPlayerId = dealerPlayerId,
            dealerCiphertext = epoch.dealerSealedDeckEnvelope,
            dealerHpkeKeyPair = dealerHpkeKeyPair,
            sealerHook = sealerHook
        ).getOrElse { return Result.failure(it) }
        return Result.success(bundle.entries.associateBy { it.slotRef })
    }

    fun buildAutoTimeoutCommand(
        matchState: ChaharBargMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        nowLogicalMs: Long
    ): Result<ChaharBargCommand.ExpireTurnTimer> {
        return when (matchState.phase) {
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE -> {
                val missing = matchState.activePlayerIds
                    .filter { it !in matchState.roubazExposedCardsByPlayer.keys }
                    .sortedBy { it.value }
                val fallback = LinkedHashMap<PlayerId, SecretCardSlotEntry>(missing.size)
                for (pid in missing) {
                    val firstRef = matchState.handSlotRefsByPlayer[pid]?.firstOrNull()
                        ?: return Result.failure(IllegalStateException("No hand slot for ${pid.value}"))
                    val entry = entriesBySlotRef[firstRef]
                        ?: return Result.failure(IllegalStateException("Missing dealer entry for $firstRef"))
                    fallback[pid] = entry
                }
                Result.success(
                    ChaharBargCommand.ExpireTurnTimer(
                        expectedWaveIndex = matchState.currentWaveIndex,
                        expectedPhase = ChaharBargPhase.WAVE_ROUBAZ_EXPOSE,
                        expectedTurnCounter = matchState.turnCounter,
                        fallbackEntriesByPlayer = fallback,
                        capturedTableSlotRefs = emptyList(),
                        nowLogicalMs = nowLogicalMs
                    )
                )
            }
            ChaharBargPhase.PLAYING -> {
                val turnPlayer = matchState.currentTurnPlayerId
                    ?: return Result.failure(IllegalStateException("Missing currentTurnPlayerId"))
                val handRefs = matchState.handSlotRefsByPlayer[turnPlayer].orEmpty()
                val candidates = handRefs.map { ref ->
                    val entry = entriesBySlotRef[ref]
                        ?: return Result.failure(IllegalStateException("Missing entry for $ref"))
                    entry to StandardPlayingCard.fromCode(entry.cardCode)
                }.sortedWith(
                    compareBy<Pair<SecretCardSlotEntry, StandardPlayingCard>> { it.second.rank.numericOrder }
                        .thenBy { it.first.slotIndex }
                )

                var chosenEntry: SecretCardSlotEntry? = null
                var chosenCapture: List<DeckSlotRef> = emptyList()
                for ((entry, card) in candidates) {
                    val captures = matchState.legalCaptureOptionsFor(card)
                    if (captures.isNotEmpty()) {
                        chosenEntry = entry
                        chosenCapture = captures.first()
                        break
                    }
                }
                if (chosenEntry == null) {
                    val fallbackPair = candidates.firstOrNull { (_, c) ->
                        matchState.canDropCard(c)
                    } ?: candidates.firstOrNull()
                    ?: return Result.failure(IllegalStateException("Turn player has empty hand"))
                    chosenEntry = fallbackPair.first
                    chosenCapture = matchState.legalCaptureOptionsFor(fallbackPair.second).firstOrNull().orEmpty()
                }
                Result.success(
                    ChaharBargCommand.ExpireTurnTimer(
                        expectedWaveIndex = matchState.currentWaveIndex,
                        expectedPhase = ChaharBargPhase.PLAYING,
                        expectedTurnCounter = matchState.turnCounter,
                        fallbackEntriesByPlayer = mapOf(turnPlayer to chosenEntry),
                        capturedTableSlotRefs = chosenCapture,
                        nowLogicalMs = nowLogicalMs
                    )
                )
            }
            else -> Result.failure(IllegalStateException("Timer not applicable in phase ${matchState.phase}"))
        }
    }
}
