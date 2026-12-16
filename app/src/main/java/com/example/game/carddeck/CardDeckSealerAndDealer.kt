package com.example.game.carddeck

import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.SealedPrivateGamePayload
import com.example.governance.PlayerId
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom

/**
 * نتیجه مهروموم‌کردن یک دسته‌کارت کامل (یا بازچینی جدید) آماده ثبت در لاگ Raft:
 * هیچ متن ساده‌ای از کارت‌های بازیکنان یا دسته روی خط ارسال نمی‌شود.
 */
data class SealedDeckEpochPackage(
    val deckEpoch: Int,
    val slotCommitments: List<ByteArray>,
    val fullDeckCommitmentHash: ByteArray,
    val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray>,
    val dealerSealedDeckEnvelope: ByteArray,
    val dealerSecretBundle: DealerSecretDeckBundle
)

/**
 * موتور مشترک مهروموم‌کردن و گشودن دسته‌کارت مخفی روی HPKE (RFC 9180)
 * قابل استفاده مجدد در «اونو»، «هفت خبیث» و «چهاربرگ».
 */
object CardDeckHpkeEngine {

    fun shuffleAndSealDeckEpoch(
        context: CardDeckContext,
        deckEpoch: Int,
        rawCardCodes: List<String>,
        initialHandsAllocation: Map<PlayerId, Int>,
        dealerPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<SealedDeckEpochPackage> {
        if (!sealerHook.isSealingEnabled) {
            return Result.failure(IllegalStateException("HiddenStateSealerHook is disabled for ${context.gameId}"))
        }
        val totalAllocated = initialHandsAllocation.values.sum()
        if (rawCardCodes.size <= totalAllocated) {
            return Result.failure(
                IllegalArgumentException("Deck size (${rawCardCodes.size}) must exceed initial hands ($totalAllocated)")
            )
        }
        val dealerKey = verifiedHpkeKeys[dealerPlayerId]
            ?: return Result.failure(
                IllegalStateException("Missing verified HPKE key for dealer ${dealerPlayerId.value}")
            )

        val shuffled = DeckShuffleUtil.shuffle(rawCardCodes, random)
        val entries = ArrayList<SecretCardSlotEntry>(shuffled.size)
        val commitments = ArrayList<ByteArray>(shuffled.size)

        shuffled.forEachIndexed { slotIdx, cardCode ->
            val salt = random.nextBytes(CardDeckCommitment.MIN_SALT_BYTES)
            val entry = SecretCardSlotEntry(
                deckEpoch = deckEpoch,
                slotIndex = slotIdx,
                cardCode = cardCode,
                salt = salt
            )
            entries += entry
            commitments += CardDeckCommitment.computeSlotCommitment(context, entry)
        }

        val deckSalt = random.nextBytes(CardDeckCommitment.MIN_SALT_BYTES)
        val fullDeckHash = CardDeckCommitment.computeFullDeckCommitment(
            context = context,
            deckEpoch = deckEpoch,
            slotCommitments = commitments,
            deckSalt = deckSalt
        )

        var cursor = 0
        val sealedHands = LinkedHashMap<PlayerId, ByteArray>(initialHandsAllocation.size)
        val handPurpose = context.initialHandPurpose(deckEpoch)
        for ((playerId, count) in initialHandsAllocation.entries.sortedBy { it.key.value }) {
            val recipientKey = verifiedHpkeKeys[playerId]
                ?: return Result.failure(
                    IllegalStateException("Missing verified HPKE key for player ${playerId.value}")
                )
            val slice = if (count > 0) entries.subList(cursor, cursor + count).toList() else emptyList()
            cursor += count
            val payloadBytes = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(slice))
            val sealed = sealerHook.sealForPlayer(
                roomId = context.roomId,
                gameId = context.gameId,
                purpose = handPurpose,
                recipientPeerId = PeerId(playerId.value),
                recipientPublicKeysetBytes = recipientKey.keysetBytes,
                plaintext = payloadBytes
            ).getOrElse { return Result.failure(it) }
            sealedHands[playerId] = sealed.ciphertext
        }

        val bundle = DealerSecretDeckBundle(
            deckEpoch = deckEpoch,
            entries = entries,
            deckSalt = deckSalt
        )
        val dealerCiphertext = sealerHook.sealForPlayer(
            roomId = context.roomId,
            gameId = context.gameId,
            purpose = context.dealerBundlePurpose(deckEpoch),
            recipientPeerId = PeerId(dealerPlayerId.value),
            recipientPublicKeysetBytes = dealerKey.keysetBytes,
            plaintext = CardDeckBinaryCodec.encodeDealerDeckBundle(bundle)
        ).getOrElse { return Result.failure(it) }.ciphertext

        return Result.success(
            SealedDeckEpochPackage(
                deckEpoch = deckEpoch,
                slotCommitments = commitments,
                fullDeckCommitmentHash = fullDeckHash,
                sealedInitialHandsByPlayer = sealedHands,
                dealerSealedDeckEnvelope = dealerCiphertext,
                dealerSecretBundle = bundle
            )
        )
    }

    fun sealDrawEntriesForPlayer(
        context: CardDeckContext,
        drawSeq: Int,
        targetPlayerId: PlayerId,
        entries: List<SecretCardSlotEntry>,
        recipientHpkeKey: HpkePublicKey,
        sealerHook: HiddenStateSealerHook
    ): Result<ByteArray> {
        if (!sealerHook.isSealingEnabled) {
            return Result.failure(IllegalStateException("HiddenStateSealerHook is disabled"))
        }
        if (entries.isEmpty()) {
            return Result.failure(IllegalArgumentException("Cannot seal empty draw entries"))
        }
        val plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(entries))
        return sealerHook.sealForPlayer(
            roomId = context.roomId,
            gameId = context.gameId,
            purpose = context.drawPurpose(drawSeq),
            recipientPeerId = PeerId(targetPlayerId.value),
            recipientPublicKeysetBytes = recipientHpkeKey.keysetBytes,
            plaintext = plaintext
        ).map { it.ciphertext }
    }

    fun sealTransferredHandForPlayer(
        context: CardDeckContext,
        transferSeq: Int,
        targetPlayerId: PlayerId,
        entries: List<SecretCardSlotEntry>,
        recipientHpkeKey: HpkePublicKey,
        sealerHook: HiddenStateSealerHook
    ): Result<ByteArray> {
        if (!sealerHook.isSealingEnabled) {
            return Result.failure(IllegalStateException("HiddenStateSealerHook is disabled"))
        }
        val plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(entries))
        return sealerHook.sealForPlayer(
            roomId = context.roomId,
            gameId = context.gameId,
            purpose = context.transferPurpose(transferSeq),
            recipientPeerId = PeerId(targetPlayerId.value),
            recipientPublicKeysetBytes = recipientHpkeKey.keysetBytes,
            plaintext = plaintext
        ).map { it.ciphertext }
    }

    fun openSealedInitialHand(
        context: CardDeckContext,
        deckEpoch: Int,
        localPlayerId: PlayerId,
        ciphertext: ByteArray,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<SealedCardHandPayload> = openHandWithPurpose(
        context = context,
        purpose = context.initialHandPurpose(deckEpoch),
        localPlayerId = localPlayerId,
        ciphertext = ciphertext,
        localHpkeKeyPair = localHpkeKeyPair,
        sealerHook = sealerHook
    )

    fun openSealedDrawPayload(
        context: CardDeckContext,
        drawSeq: Int,
        localPlayerId: PlayerId,
        ciphertext: ByteArray,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<SealedCardHandPayload> = openHandWithPurpose(
        context = context,
        purpose = context.drawPurpose(drawSeq),
        localPlayerId = localPlayerId,
        ciphertext = ciphertext,
        localHpkeKeyPair = localHpkeKeyPair,
        sealerHook = sealerHook
    )

    fun openSealedTransferPayload(
        context: CardDeckContext,
        transferSeq: Int,
        localPlayerId: PlayerId,
        ciphertext: ByteArray,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<SealedCardHandPayload> = openHandWithPurpose(
        context = context,
        purpose = context.transferPurpose(transferSeq),
        localPlayerId = localPlayerId,
        ciphertext = ciphertext,
        localHpkeKeyPair = localHpkeKeyPair,
        sealerHook = sealerHook
    )

    fun openDealerDeckBundle(
        context: CardDeckContext,
        deckEpoch: Int,
        dealerPlayerId: PlayerId,
        dealerCiphertext: ByteArray,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<DealerSecretDeckBundle> {
        if (dealerCiphertext.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty dealer deck envelope"))
        }
        return sealerHook.openForPlayer(
            roomId = context.roomId,
            sealedPayload = SealedPrivateGamePayload(
                gameId = context.gameId,
                recipientPeerId = PeerId(dealerPlayerId.value),
                purpose = context.dealerBundlePurpose(deckEpoch),
                ciphertext = dealerCiphertext
            ),
            recipientKeyPair = dealerHpkeKeyPair
        ).mapCatching { bytes ->
            CardDeckBinaryCodec.decodeDealerDeckBundle(bytes)
        }
    }

    private fun openHandWithPurpose(
        context: CardDeckContext,
        purpose: String,
        localPlayerId: PlayerId,
        ciphertext: ByteArray,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<SealedCardHandPayload> {
        if (ciphertext.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty hand ciphertext"))
        }
        return sealerHook.openForPlayer(
            roomId = context.roomId,
            sealedPayload = SealedPrivateGamePayload(
                gameId = context.gameId,
                recipientPeerId = PeerId(localPlayerId.value),
                purpose = purpose,
                ciphertext = ciphertext
            ),
            recipientKeyPair = localHpkeKeyPair
        ).mapCatching { bytes ->
            CardDeckBinaryCodec.decodeHandPayload(bytes)
        }
    }
}
