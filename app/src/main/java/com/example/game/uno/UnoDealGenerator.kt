package com.example.game.uno

import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DealerSecretDeckBundle
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.HiddenStateSealerHook
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom

data class UnoGeneratedInitialDeal(
    val command: UnoCommand.CommitInitialDeal,
    val dealerBundle: DealerSecretDeckBundle
)

data class UnoGeneratedReshuffle(
    val command: UnoCommand.CommitDeckReshuffle,
    val dealerBundle: DealerSecretDeckBundle
)

/**
 * لایه تولید و گشودن دسته‌کارت مهروموم‌شده «اونو» با HPKE (RFC 9180) روی موتور مشترک `com.example.game.carddeck`.
 */
object UnoDealGenerator {

    fun deckContext(roomId: RoomId, matchId: String, roundIndex: Int): CardDeckContext =
        CardDeckContext(
            roomId = roomId,
            gameId = UnoConstants.GAME_ID,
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
    ): Result<UnoGeneratedInitialDeal> {
        if (seatOrder.size !in UnoConstants.MIN_PLAYERS..UnoConstants.MAX_PLAYERS) {
            return Result.failure(IllegalArgumentException("Invalid UNO player count: ${seatOrder.size}"))
        }
        val context = deckContext(roomId, matchId, roundIndex)
        val doubleDeck = seatOrder.size >= UnoConstants.DOUBLE_DECK_THRESHOLD_PLAYERS
        val deckCodes = UnoCard.generateDeckCodes(doubleDeck = doubleDeck)
        val handAllocation = seatOrder.associateWith { UnoConstants.INITIAL_HAND_SIZE }
        val openingSlotIdx = seatOrder.size * UnoConstants.INITIAL_HAND_SIZE

        repeat(32) {
            val sealedPkg = CardDeckHpkeEngine.shuffleAndSealDeckEpoch(
                context = context,
                deckEpoch = 1,
                rawCardCodes = deckCodes,
                initialHandsAllocation = handAllocation,
                dealerPlayerId = dealerPlayerId,
                verifiedHpkeKeys = verifiedHpkeKeys,
                sealerHook = sealerHook,
                random = random
            ).getOrElse { return Result.failure(it) }

            val openingEntry = sealedPkg.dealerSecretBundle.entries[openingSlotIdx]
            val openingCard = UnoCard.fromCode(openingEntry.cardCode)
            // قانون رسمی اونو: کارت ابتدایی نباید +۴ وحشی باشد
            if (openingCard.value != UnoCardValue.WILD_DRAW_FOUR) {
                val initialHandSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(seatOrder.size)
                var cursor = 0
                for (pid in seatOrder.sortedBy { it.value }) {
                    val refs = (cursor until cursor + UnoConstants.INITIAL_HAND_SIZE).map { slotIdx ->
                        DeckSlotRef(deckEpoch = 1, slotIndex = slotIdx)
                    }
                    initialHandSlots[pid] = refs
                    cursor += UnoConstants.INITIAL_HAND_SIZE
                }

                return Result.success(
                    UnoGeneratedInitialDeal(
                        command = UnoCommand.CommitInitialDeal(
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
        return Result.failure(IllegalStateException("Failed to draw non-WD4 opening card after 32 shuffles"))
    }

    fun openLocalHand(
        roomId: RoomId,
        matchState: UnoMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<UnoLocalHandView> {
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

        for (transfer in matchState.transferDeliveries) {
            val ct = transfer.sealedHandsByPlayer[localPlayerId] ?: continue
            val payload = CardDeckHpkeEngine.openSealedTransferPayload(
                context = context,
                transferSeq = transfer.transferSeq,
                localPlayerId = localPlayerId,
                ciphertext = ct,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }
            payload.entries.forEach { knownEntries[it.slotRef] = it }
        }

        val activeRefs = matchState.handSlotRefsByPlayer[localPlayerId].orEmpty()
        val resolvedCards = activeRefs.mapNotNull { ref ->
            val secret = knownEntries[ref] ?: return@mapNotNull null
            UnoLocalCardEntry(
                slotRef = ref,
                card = UnoCard.fromCode(secret.cardCode),
                salt = secret.salt
            )
        }
        return Result.success(UnoLocalHandView(roundIndex = matchState.roundIndex, cards = resolvedCards))
    }

    fun openAllDealerSlotEntries(
        roomId: RoomId,
        matchState: UnoMatchState,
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
            return Result.failure(IllegalStateException("No UNO deck epochs available"))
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

    fun prepareDeckReshuffle(
        roomId: RoomId,
        matchState: UnoMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<UnoGeneratedReshuffle> {
        val currentEpoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("Missing current deck epoch"))
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)
        val newEpoch = currentEpoch.deckEpoch + 1

        // تمام کارت‌های دسته دورریز به‌جز کارت رویی برای بازچینی برمی‌گردند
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
            // حالت اضطراری بسیار نادر وقتی همه کارت‌ها در دست بازیکنان است
            UnoCard.generateDeckCodes(doubleDeck = false)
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
            UnoGeneratedReshuffle(
                command = UnoCommand.CommitDeckReshuffle(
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
        matchState: UnoMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook
    ): Result<UnoCommand.FulfillSealedDraw> {
        val req = matchState.pendingDrawRequest
            ?: return Result.failure(IllegalStateException("No pending UNO draw request"))
        val epoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("No current UNO deck epoch"))
        if (epoch.remainingDrawSlots < req.count) {
            return Result.failure(IllegalStateException("Insufficient draw slots (${epoch.remainingDrawSlots} < ${req.count}); reshuffle first"))
        }
        val recipientKey = verifiedHpkeKeys[req.targetPlayerId]
            ?: return Result.failure(IllegalStateException("Missing HPKE key for ${req.targetPlayerId.value}"))

        val refs = (epoch.nextDrawCursor until epoch.nextDrawCursor + req.count).map { slotIdx ->
            DeckSlotRef(epoch.deckEpoch, slotIdx)
        }
        val secretEntries = refs.map { ref ->
            entriesBySlotRef[ref]
                ?: return Result.failure(IllegalStateException("Missing dealer secret entry for $ref"))
        }
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)
        val ciphertext = CardDeckHpkeEngine.sealDrawEntriesForPlayer(
            context = context,
            drawSeq = req.drawSeq,
            targetPlayerId = req.targetPlayerId,
            entries = secretEntries,
            recipientHpkeKey = recipientKey,
            sealerHook = sealerHook
        ).getOrElse { return Result.failure(it) }

        return Result.success(
            UnoCommand.FulfillSealedDraw(
                drawSeq = req.drawSeq,
                targetPlayerId = req.targetPlayerId,
                slotRefs = refs,
                sealedHandCiphertext = ciphertext,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun fulfillPendingHandTransfer(
        roomId: RoomId,
        matchState: UnoMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook
    ): Result<UnoCommand.FulfillHandTransfer> {
        val pending = matchState.pendingHandTransfer
            ?: return Result.failure(IllegalStateException("No pending hand transfer"))
        val context = deckContext(roomId, matchState.matchId, matchState.roundIndex)
        val sealedMap = LinkedHashMap<PlayerId, ByteArray>(pending.recipientSlots.size)

        for ((recipientId, refs) in pending.recipientSlots.entries.sortedBy { it.key.value }) {
            val recipientKey = verifiedHpkeKeys[recipientId]
                ?: return Result.failure(IllegalStateException("Missing HPKE key for ${recipientId.value}"))
            val entries = refs.map { ref ->
                entriesBySlotRef[ref]
                    ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
            }
            val ct = CardDeckHpkeEngine.sealTransferredHandForPlayer(
                context = context,
                transferSeq = pending.transferSeq,
                targetPlayerId = recipientId,
                entries = entries,
                recipientHpkeKey = recipientKey,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }
            sealedMap[recipientId] = ct
        }

        return Result.success(
            UnoCommand.FulfillHandTransfer(
                transferSeq = pending.transferSeq,
                sealedHandsByPlayer = sealedMap,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun resolveWildDrawFourChallenge(
        matchState: UnoMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        nowLogicalMs: Long
    ): Result<UnoCommand.ResolveWildDrawFourChallenge> {
        val challenge = matchState.pendingWildDrawFourChallenge
            ?: return Result.failure(IllegalStateException("No pending WD4 challenge"))
        val entries = challenge.offenderHandSlotsAtPlay.map { ref ->
            entriesBySlotRef[ref]
                ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
        }
        return Result.success(
            UnoCommand.ResolveWildDrawFourChallenge(
                challengeSeq = challenge.challengeSeq,
                offenderHandEntries = entries,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun buildRoundRevealCommand(
        matchState: UnoMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        nowLogicalMs: Long
    ): Result<UnoCommand.CommitRoundReveal> {
        val map = LinkedHashMap<PlayerId, List<SecretCardSlotEntry>>()
        for ((pid, refs) in matchState.handSlotRefsByPlayer.entries.sortedBy { it.key.value }) {
            if (refs.isEmpty()) continue
            map[pid] = refs.map { ref ->
                entriesBySlotRef[ref]
                    ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
            }
        }
        return Result.success(
            UnoCommand.CommitRoundReveal(
                roundIndex = matchState.roundIndex,
                remainingHandsByPlayer = map,
                nowLogicalMs = nowLogicalMs
            )
        )
    }
}
