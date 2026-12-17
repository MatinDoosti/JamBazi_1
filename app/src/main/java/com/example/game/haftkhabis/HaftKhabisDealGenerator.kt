package com.example.game.haftkhabis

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

data class HaftKhabisGeneratedInitialDeal(
    val command: HaftKhabisCommand.CommitInitialDeal,
    val dealerBundle: DealerSecretDeckBundle
)

data class HaftKhabisGeneratedReshuffle(
    val command: HaftKhabisCommand.CommitDeckReshuffle,
    val dealerBundle: DealerSecretDeckBundle
)

/**
 * لایه تولید و گشودن دسته‌کارت مهروموم‌شده «هفت خبیث» با HPKE (RFC 9180) روی موتور مشترک `com.example.game.carddeck`.
 */
object HaftKhabisDealGenerator {

    fun deckContext(roomId: RoomId, matchId: String, roundIndex: Int): CardDeckContext =
        CardDeckContext(
            roomId = roomId,
            gameId = HaftKhabisConstants.GAME_ID,
            matchId = matchId,
            roundIndex = roundIndex
        )

    fun generateAndSealRoundDeal(
        roomId: RoomId,
        matchId: String,
        roundIndex: Int,
        seatOrder: List<PlayerId>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<HaftKhabisGeneratedInitialDeal> {
        if (seatOrder.size !in HaftKhabisConstants.MIN_PLAYERS..HaftKhabisConstants.MAX_PLAYERS) {
            return Result.failure(IllegalArgumentException("Invalid HaftKhabis player count: ${seatOrder.size}"))
        }
        val context = deckContext(roomId, matchId, roundIndex)
        val doubleDeck = seatOrder.size >= HaftKhabisConstants.DOUBLE_DECK_THRESHOLD_PLAYERS
        val rawDeckCodes = if (doubleDeck) {
            StandardPlayingCard.doubleDeck104Codes()
        } else {
            StandardPlayingCard.standardDeck52Codes()
        }
        val handAllocation = seatOrder.associateWith { HaftKhabisConstants.INITIAL_HAND_SIZE }
        val openingSlotIdx = seatOrder.size * HaftKhabisConstants.INITIAL_HAND_SIZE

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

            val openingEntry = sealedPkg.dealerSecretBundle.entries[openingSlotIdx]
            val openingCard = StandardPlayingCard.fromCode(openingEntry.cardCode)
            // کارت ۲ و ۸ در اولین کارت روشده مجاز نیستند تا ابهام انتخاب هدف/نوبت پیش از شروع نباشد؛ سرباز/۷/آس/۱۰ مجازند.
            val disallowedOpening = openingCard.rank in setOf(PlayingRank.TWO, PlayingRank.EIGHT)
            if (!disallowedOpening) {
                val initialHandSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(seatOrder.size)
                var cursor = 0
                for (pid in seatOrder.sortedBy { it.value }) {
                    val refs = (cursor until cursor + HaftKhabisConstants.INITIAL_HAND_SIZE).map { slotIdx ->
                        DeckSlotRef(deckEpoch = 1, slotIndex = slotIdx)
                    }
                    initialHandSlots[pid] = refs
                    cursor += HaftKhabisConstants.INITIAL_HAND_SIZE
                }

                return Result.success(
                    HaftKhabisGeneratedInitialDeal(
                        command = HaftKhabisCommand.CommitInitialDeal(
                            roundIndex = roundIndex,
                            dealerPlayerId = dealerPlayerId,
                            seatOrder = seatOrder,
                            slotCommitments = sealedPkg.slotCommitments,
                            fullDeckCommitmentHash = sealedPkg.fullDeckCommitmentHash,
                            dealerSealedDeckEnvelope = sealedPkg.dealerSealedDeckEnvelope,
                            sealedInitialHandsByPlayer = sealedPkg.sealedInitialHandsByPlayer,
                            initialHandSlotsByPlayer = initialHandSlots,
                            openingCardEntry = openingEntry,
                            initialDrawCursor = openingSlotIdx + 1,
                            nowLogicalMs = nowLogicalMs
                        ),
                        dealerBundle = sealedPkg.dealerSecretBundle
                    )
                )
            }
        }
        return Result.failure(IllegalStateException("Failed to draw valid opening card for HaftKhabis"))
    }

    fun openLocalHand(
        roomId: RoomId,
        matchState: HaftKhabisMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<HaftKhabisLocalHandView> {
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)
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

        for (delivery in matchState.drawDeliveries) {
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
            HaftKhabisLocalCardEntry(
                slotRef = ref,
                card = StandardPlayingCard.fromCode(secret.cardCode),
                salt = secret.salt
            )
        }
        return Result.success(
            HaftKhabisLocalHandView(roundIndex = matchState.roundIndex, cards = resolvedCards)
        )
    }

    fun openAllDealerSlotEntries(
        roomId: RoomId,
        matchState: HaftKhabisMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<Map<DeckSlotRef, SecretCardSlotEntry>> {
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)
        val map = LinkedHashMap<DeckSlotRef, SecretCardSlotEntry>()
        val allEpochs = buildList {
            addAll(matchState.historicalEpochs.values.sortedBy { it.deckEpoch })
            matchState.currentEpoch?.let { add(it) }
        }
        if (allEpochs.isEmpty()) {
            return Result.failure(IllegalStateException("No Haft Khabis deck epochs available"))
        }
        for (epoch in allEpochs) {
            val bundle = CardDeckHpkeEngine.openDealerDeckBundle(
                context = context,
                deckEpoch = epoch.deckEpoch,
                dealerPlayerId = dealerPlayerId,
                dealerCiphertext = epoch.dealerSealedDeckEnvelope,
                dealerHpkeKeyPair = dealerHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }
            bundle.entries.forEach { map[it.slotRef] = it }
        }
        return Result.success(map)
    }

    fun needsReshuffleForPendingDraw(matchState: HaftKhabisMatchState): Boolean {
        val req = matchState.pendingDrawRequest ?: return false
        val epoch = matchState.currentEpoch ?: return false
        return epoch.remainingDrawSlots < req.count
    }

    fun prepareDeckReshuffle(
        roomId: RoomId,
        matchState: HaftKhabisMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<HaftKhabisGeneratedReshuffle> {
        val currentEpoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("Missing current Haft Khabis deck epoch"))
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)
        val newEpoch = currentEpoch.deckEpoch + 1

        val recycledRefs = if (matchState.discardPileSlots.size > 1) {
            matchState.discardPileSlots.dropLast(1)
        } else {
            emptyList()
        }
        val unconsumedRefs = (currentEpoch.nextDrawCursor until currentEpoch.totalSlots).map { slotIdx ->
            DeckSlotRef(currentEpoch.deckEpoch, slotIdx)
        }
        val combinedRefs = unconsumedRefs + recycledRefs
        val cardCodes = if (combinedRefs.isNotEmpty()) {
            combinedRefs.map { ref ->
                entriesBySlotRef[ref]?.cardCode
                    ?: return Result.failure(IllegalStateException("Missing secret card for $ref"))
            }
        } else {
            StandardPlayingCard.standardDeck52Codes()
        }

        val sealedPkg = CardDeckHpkeEngine.shuffleAndSealDeckEpoch(
            context = context,
            deckEpoch = newEpoch,
            rawCardCodes = cardCodes,
            initialHandsAllocation = emptyMap(),
            dealerPlayerId = dealerPlayerId,
            verifiedHpkeKeys = verifiedHpkeKeys,
            sealerHook = sealerHook,
            random = random
        ).getOrElse { return Result.failure(it) }

        return Result.success(
            HaftKhabisGeneratedReshuffle(
                command = HaftKhabisCommand.CommitDeckReshuffle(
                    newDeckEpoch = newEpoch,
                    recycledDiscardSlots = recycledRefs,
                    slotCommitments = sealedPkg.slotCommitments,
                    fullDeckCommitmentHash = sealedPkg.fullDeckCommitmentHash,
                    dealerSealedDeckEnvelope = sealedPkg.dealerSealedDeckEnvelope,
                    nowLogicalMs = nowLogicalMs
                ),
                dealerBundle = sealedPkg.dealerSecretBundle
            )
        )
    }

    fun fulfillPendingDraw(
        roomId: RoomId,
        matchState: HaftKhabisMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook
    ): Result<HaftKhabisCommand.FulfillSealedDraw> {
        val req = matchState.pendingDrawRequest
            ?: return Result.failure(IllegalStateException("No pending Haft Khabis draw request"))
        val epoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("No current Haft Khabis deck epoch"))
        if (epoch.remainingDrawSlots < req.count) {
            return Result.failure(
                IllegalStateException("Insufficient draw slots (${epoch.remainingDrawSlots} < ${req.count}); reshuffle first")
            )
        }
        val recipientKey = verifiedHpkeKeys[req.targetPlayerId]
            ?: return Result.failure(IllegalStateException("Missing HPKE key for ${req.targetPlayerId.value}"))
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)

        val refs = (epoch.nextDrawCursor until epoch.nextDrawCursor + req.count).map { slotIdx ->
            DeckSlotRef(epoch.deckEpoch, slotIdx)
        }
        val secretEntries = refs.map { ref ->
            entriesBySlotRef[ref]
                ?: return Result.failure(IllegalStateException("Missing dealer secret entry for $ref"))
        }
        val ciphertext = CardDeckHpkeEngine.sealDrawEntriesForPlayer(
            context = context,
            drawSeq = req.drawSeq,
            targetPlayerId = req.targetPlayerId,
            entries = secretEntries,
            recipientHpkeKey = recipientKey,
            sealerHook = sealerHook
        ).getOrElse { return Result.failure(it) }

        return Result.success(
            HaftKhabisCommand.FulfillSealedDraw(
                drawSeq = req.drawSeq,
                targetPlayerId = req.targetPlayerId,
                slotRefs = refs,
                sealedHandCiphertext = ciphertext,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun buildRoundRevealCommand(
        matchState: HaftKhabisMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        nowLogicalMs: Long
    ): Result<HaftKhabisCommand.CommitRoundReveal> {
        val map = LinkedHashMap<PlayerId, List<SecretCardSlotEntry>>()
        for ((pid, refs) in matchState.handSlotRefsByPlayer.entries.sortedBy { it.key.value }) {
            if (refs.isEmpty()) continue
            if (pid == matchState.pendingRoundWinnerId) continue
            map[pid] = refs.map { ref ->
                entriesBySlotRef[ref]
                    ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
            }
        }
        return Result.success(
            HaftKhabisCommand.CommitRoundReveal(
                roundIndex = matchState.roundIndex,
                remainingHandsByPlayer = map,
                nowLogicalMs = nowLogicalMs
            )
        )
    }
}
