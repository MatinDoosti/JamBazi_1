package com.example.game.haftkhabis

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.security.ConstantTime

sealed interface HaftKhabisCommand {

    data class CommitInitialDeal(
        val roundIndex: Int,
        val dealerPlayerId: PlayerId,
        val seatOrder: List<PlayerId>,
        val slotCommitments: List<ByteArray>,
        val fullDeckCommitmentHash: ByteArray,
        val dealerSealedDeckEnvelope: ByteArray,
        val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray>,
        val initialHandSlotsByPlayer: Map<PlayerId, List<DeckSlotRef>>,
        val openingCardEntry: SecretCardSlotEntry,
        val initialDrawCursor: Int,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitInitialDeal) return false
            if (roundIndex != other.roundIndex ||
                dealerPlayerId != other.dealerPlayerId ||
                seatOrder != other.seatOrder ||
                initialHandSlotsByPlayer != other.initialHandSlotsByPlayer ||
                openingCardEntry != other.openingCardEntry ||
                initialDrawCursor != other.initialDrawCursor ||
                nowLogicalMs != other.nowLogicalMs
            ) return false
            if (slotCommitments.size != other.slotCommitments.size) return false
            for (i in slotCommitments.indices) {
                if (!ConstantTime.equals(slotCommitments[i], other.slotCommitments[i])) return false
            }
            if (!ConstantTime.equals(fullDeckCommitmentHash, other.fullDeckCommitmentHash)) return false
            if (!ConstantTime.equals(dealerSealedDeckEnvelope, other.dealerSealedDeckEnvelope)) return false
            if (sealedInitialHandsByPlayer.size != other.sealedInitialHandsByPlayer.size) return false
            for ((k, v) in sealedInitialHandsByPlayer) {
                val ov = other.sealedInitialHandsByPlayer[k] ?: return false
                if (!ConstantTime.equals(v, ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = roundIndex
            r = 31 * r + dealerPlayerId.hashCode()
            r = 31 * r + seatOrder.hashCode()
            r = 31 * r + slotCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
            r = 31 * r + fullDeckCommitmentHash.contentHashCode()
            r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
            r = 31 * r + sealedInitialHandsByPlayer.entries
                .sortedBy { it.key.value }
                .fold(1) { acc, e -> 31 * (31 * acc + e.key.hashCode()) + e.value.contentHashCode() }
            r = 31 * r + initialHandSlotsByPlayer.hashCode()
            r = 31 * r + openingCardEntry.hashCode()
            r = 31 * r + initialDrawCursor
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class ChooseOpeningSuit(
        val playerId: PlayerId,
        val chosenSuit: PlayingSuit,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class PlayCard(
        val playerId: PlayerId,
        val entry: SecretCardSlotEntry,
        val chosenWildSuit: PlayingSuit? = null,
        val penaltyTargetPlayerId: PlayerId? = null,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class RequestDrawFromPile(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class PassAfterDraw(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class AcceptPendingPenalty(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class CallSingleCard(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class CatchForgotSingleCard(
        val catcherPlayerId: PlayerId,
        val targetPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class FulfillSealedDraw(
        val drawSeq: Int,
        val targetPlayerId: PlayerId,
        val slotRefs: List<DeckSlotRef>,
        val sealedHandCiphertext: ByteArray,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FulfillSealedDraw) return false
            return drawSeq == other.drawSeq &&
                targetPlayerId == other.targetPlayerId &&
                slotRefs == other.slotRefs &&
                ConstantTime.equals(sealedHandCiphertext, other.sealedHandCiphertext) &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = drawSeq
            r = 31 * r + targetPlayerId.hashCode()
            r = 31 * r + slotRefs.hashCode()
            r = 31 * r + sealedHandCiphertext.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class CommitDeckReshuffle(
        val newDeckEpoch: Int,
        val recycledDiscardSlots: List<DeckSlotRef>,
        val slotCommitments: List<ByteArray>,
        val fullDeckCommitmentHash: ByteArray,
        val dealerSealedDeckEnvelope: ByteArray,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitDeckReshuffle) return false
            if (newDeckEpoch != other.newDeckEpoch ||
                recycledDiscardSlots != other.recycledDiscardSlots ||
                nowLogicalMs != other.nowLogicalMs
            ) return false
            if (slotCommitments.size != other.slotCommitments.size) return false
            for (i in slotCommitments.indices) {
                if (!ConstantTime.equals(slotCommitments[i], other.slotCommitments[i])) return false
            }
            return ConstantTime.equals(fullDeckCommitmentHash, other.fullDeckCommitmentHash) &&
                ConstantTime.equals(dealerSealedDeckEnvelope, other.dealerSealedDeckEnvelope)
        }

        override fun hashCode(): Int {
            var r = newDeckEpoch
            r = 31 * r + recycledDiscardSlots.hashCode()
            r = 31 * r + slotCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
            r = 31 * r + fullDeckCommitmentHash.contentHashCode()
            r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class CommitRoundReveal(
        val roundIndex: Int,
        val remainingHandsByPlayer: Map<PlayerId, List<SecretCardSlotEntry>>,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class AdvanceToNextRound(
        val actorPlayerId: PlayerId,
        val completedRoundIndex: Int,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class ExpireTurnTimer(
        val expectedTurnCounter: Int,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand

    data class CancelRoundDealerUnavailable(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : HaftKhabisCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی و ضد دستکاری بازی «هفت خبیث» با جادوی یکتای `JBHK`.
 */
object HaftKhabisBinaryCodec : GameCommandCodec<HaftKhabisCommand> {
    override val gameId: String = HaftKhabisConstants.GAME_ID
    override val schemaVersion: Int = 1

    const val MAGIC: Int = 0x4A42484B // "JBHK"

    private const val TYPE_COMMIT_INITIAL_DEAL: Byte = 1
    private const val TYPE_CHOOSE_OPENING_SUIT: Byte = 2
    private const val TYPE_PLAY_CARD: Byte = 3
    private const val TYPE_REQUEST_DRAW: Byte = 4
    private const val TYPE_PASS_AFTER_DRAW: Byte = 5
    private const val TYPE_ACCEPT_PENALTY: Byte = 6
    private const val TYPE_CALL_SINGLE_CARD: Byte = 7
    private const val TYPE_CATCH_FORGOT_SINGLE_CARD: Byte = 8
    private const val TYPE_FULFILL_SEALED_DRAW: Byte = 9
    private const val TYPE_COMMIT_RESHUFFLE: Byte = 10
    private const val TYPE_COMMIT_ROUND_REVEAL: Byte = 11
    private const val TYPE_ADVANCE_ROUND: Byte = 12
    private const val TYPE_EXPIRE_TIMER: Byte = 13
    private const val TYPE_CANCEL_DEALER_UNAVAILABLE: Byte = 14

    private const val MAX_LIST_SIZE: Int = 512

    override fun encodePayload(command: HaftKhabisCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is HaftKhabisCommand.CommitInitialDeal -> {
                w.writeByte(TYPE_COMMIT_INITIAL_DEAL)
                w.writeInt(command.roundIndex)
                w.writeString(command.dealerPlayerId.value)
                w.writeInt(command.seatOrder.size)
                command.seatOrder.forEach { w.writeString(it.value) }
                writeCommitments(w, command.slotCommitments)
                w.writeBytes(command.fullDeckCommitmentHash)
                w.writeBytes(command.dealerSealedDeckEnvelope)
                w.writeInt(command.sealedInitialHandsByPlayer.size)
                command.sealedInitialHandsByPlayer.entries.sortedBy { it.key.value }.forEach { (pid, ct) ->
                    w.writeString(pid.value)
                    w.writeBytes(ct)
                }
                w.writeInt(command.initialHandSlotsByPlayer.size)
                command.initialHandSlotsByPlayer.entries.sortedBy { it.key.value }.forEach { (pid, refs) ->
                    w.writeString(pid.value)
                    writeSlotRefs(w, refs)
                }
                writeSecretEntry(w, command.openingCardEntry)
                w.writeInt(command.initialDrawCursor)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.ChooseOpeningSuit -> {
                w.writeByte(TYPE_CHOOSE_OPENING_SUIT)
                w.writeString(command.playerId.value)
                w.writeString(command.chosenSuit.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.PlayCard -> {
                w.writeByte(TYPE_PLAY_CARD)
                w.writeString(command.playerId.value)
                writeSecretEntry(w, command.entry)
                writeOptionalString(w, command.chosenWildSuit?.wireCode)
                writeOptionalString(w, command.penaltyTargetPlayerId?.value)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.RequestDrawFromPile -> {
                w.writeByte(TYPE_REQUEST_DRAW)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.PassAfterDraw -> {
                w.writeByte(TYPE_PASS_AFTER_DRAW)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.AcceptPendingPenalty -> {
                w.writeByte(TYPE_ACCEPT_PENALTY)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.CallSingleCard -> {
                w.writeByte(TYPE_CALL_SINGLE_CARD)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.CatchForgotSingleCard -> {
                w.writeByte(TYPE_CATCH_FORGOT_SINGLE_CARD)
                w.writeString(command.catcherPlayerId.value)
                w.writeString(command.targetPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.FulfillSealedDraw -> {
                w.writeByte(TYPE_FULFILL_SEALED_DRAW)
                w.writeInt(command.drawSeq)
                w.writeString(command.targetPlayerId.value)
                writeSlotRefs(w, command.slotRefs)
                w.writeBytes(command.sealedHandCiphertext)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.CommitDeckReshuffle -> {
                w.writeByte(TYPE_COMMIT_RESHUFFLE)
                w.writeInt(command.newDeckEpoch)
                writeSlotRefs(w, command.recycledDiscardSlots)
                writeCommitments(w, command.slotCommitments)
                w.writeBytes(command.fullDeckCommitmentHash)
                w.writeBytes(command.dealerSealedDeckEnvelope)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.CommitRoundReveal -> {
                w.writeByte(TYPE_COMMIT_ROUND_REVEAL)
                w.writeInt(command.roundIndex)
                w.writeInt(command.remainingHandsByPlayer.size)
                command.remainingHandsByPlayer.entries.sortedBy { it.key.value }.forEach { (pid, entries) ->
                    w.writeString(pid.value)
                    w.writeInt(entries.size)
                    entries.forEach { writeSecretEntry(w, it) }
                }
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.AdvanceToNextRound -> {
                w.writeByte(TYPE_ADVANCE_ROUND)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.completedRoundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.ExpireTurnTimer -> {
                w.writeByte(TYPE_EXPIRE_TIMER)
                w.writeInt(command.expectedTurnCounter)
                w.writeLong(command.nowLogicalMs)
            }
            is HaftKhabisCommand.CancelRoundDealerUnavailable -> {
                w.writeByte(TYPE_CANCEL_DEALER_UNAVAILABLE)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): HaftKhabisCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBHK command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBHK magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBHK schemaVersion: $version")
        }
        val type = r.readByte()
        val cmd: HaftKhabisCommand = when (type) {
            TYPE_COMMIT_INITIAL_DEAL -> {
                val roundIndex = r.readInt()
                val dealerId = PlayerId(r.readString())
                val seatCount = r.readInt()
                if (seatCount !in HaftKhabisConstants.MIN_PLAYERS..HaftKhabisConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK seatCount: $seatCount")
                }
                val seats = List(seatCount) { PlayerId(r.readString()) }
                val commitments = readCommitments(r)
                val fullHash = r.readBytes()
                val dealerEnv = r.readBytes()
                val sealedCount = r.readInt()
                if (sealedCount !in 0..HaftKhabisConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK sealedCount: $sealedCount")
                }
                val sealedHands = LinkedHashMap<PlayerId, ByteArray>(sealedCount)
                repeat(sealedCount) {
                    val pid = PlayerId(r.readString())
                    val ct = r.readBytes()
                    sealedHands[pid] = ct
                }
                val slotMapCount = r.readInt()
                if (slotMapCount !in 0..HaftKhabisConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK slotMapCount: $slotMapCount")
                }
                val handSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(slotMapCount)
                repeat(slotMapCount) {
                    val pid = PlayerId(r.readString())
                    val refs = readSlotRefs(r)
                    handSlots[pid] = refs
                }
                val opening = readSecretEntry(r)
                val drawCursor = r.readInt()
                val nowMs = r.readLong()
                HaftKhabisCommand.CommitInitialDeal(
                    roundIndex = roundIndex,
                    dealerPlayerId = dealerId,
                    seatOrder = seats,
                    slotCommitments = commitments,
                    fullDeckCommitmentHash = fullHash,
                    dealerSealedDeckEnvelope = dealerEnv,
                    sealedInitialHandsByPlayer = sealedHands,
                    initialHandSlotsByPlayer = handSlots,
                    openingCardEntry = opening,
                    initialDrawCursor = drawCursor,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_CHOOSE_OPENING_SUIT -> {
                HaftKhabisCommand.ChooseOpeningSuit(
                    playerId = PlayerId(r.readString()),
                    chosenSuit = PlayingSuit.fromWireCode(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_PLAY_CARD -> {
                HaftKhabisCommand.PlayCard(
                    playerId = PlayerId(r.readString()),
                    entry = readSecretEntry(r),
                    chosenWildSuit = readOptionalString(r)?.let { PlayingSuit.fromWireCode(it) },
                    penaltyTargetPlayerId = readOptionalString(r)?.let { PlayerId(it) },
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_REQUEST_DRAW -> {
                HaftKhabisCommand.RequestDrawFromPile(
                    playerId = PlayerId(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_PASS_AFTER_DRAW -> {
                HaftKhabisCommand.PassAfterDraw(
                    playerId = PlayerId(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_ACCEPT_PENALTY -> {
                HaftKhabisCommand.AcceptPendingPenalty(
                    playerId = PlayerId(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_CALL_SINGLE_CARD -> {
                HaftKhabisCommand.CallSingleCard(
                    playerId = PlayerId(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_CATCH_FORGOT_SINGLE_CARD -> {
                HaftKhabisCommand.CatchForgotSingleCard(
                    catcherPlayerId = PlayerId(r.readString()),
                    targetPlayerId = PlayerId(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_FULFILL_SEALED_DRAW -> {
                HaftKhabisCommand.FulfillSealedDraw(
                    drawSeq = r.readInt(),
                    targetPlayerId = PlayerId(r.readString()),
                    slotRefs = readSlotRefs(r),
                    sealedHandCiphertext = r.readBytes(),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_COMMIT_RESHUFFLE -> {
                HaftKhabisCommand.CommitDeckReshuffle(
                    newDeckEpoch = r.readInt(),
                    recycledDiscardSlots = readSlotRefs(r),
                    slotCommitments = readCommitments(r),
                    fullDeckCommitmentHash = r.readBytes(),
                    dealerSealedDeckEnvelope = r.readBytes(),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_COMMIT_ROUND_REVEAL -> {
                val roundIdx = r.readInt()
                val playerCount = r.readInt()
                if (playerCount !in 0..HaftKhabisConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK reveal playerCount: $playerCount")
                }
                val map = LinkedHashMap<PlayerId, List<SecretCardSlotEntry>>(playerCount)
                repeat(playerCount) {
                    val pid = PlayerId(r.readString())
                    val entryCount = r.readInt()
                    if (entryCount !in 0..MAX_LIST_SIZE) {
                        throw PayloadEnvelopeCodecException("Invalid JBHK reveal entryCount: $entryCount")
                    }
                    val entries = List(entryCount) { readSecretEntry(r) }
                    map[pid] = entries
                }
                HaftKhabisCommand.CommitRoundReveal(
                    roundIndex = roundIdx,
                    remainingHandsByPlayer = map,
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_ADVANCE_ROUND -> {
                HaftKhabisCommand.AdvanceToNextRound(
                    actorPlayerId = PlayerId(r.readString()),
                    completedRoundIndex = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_EXPIRE_TIMER -> {
                HaftKhabisCommand.ExpireTurnTimer(
                    expectedTurnCounter = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_CANCEL_DEALER_UNAVAILABLE -> {
                HaftKhabisCommand.CancelRoundDealerUnavailable(
                    roundIndex = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown JBHK command type: $type")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBHK command (${r.remaining()})")
        }
        return cmd
    }

    private fun writeCommitments(w: GameBinaryWriter, list: List<ByteArray>) {
        require(list.size <= MAX_LIST_SIZE) { "Too many slot commitments: ${list.size}" }
        w.writeInt(list.size)
        list.forEach { w.writeBytes(it) }
    }

    private fun readCommitments(r: GameBinaryReader): List<ByteArray> {
        val count = r.readInt()
        if (count !in 0..MAX_LIST_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid JBHK commitment count: $count")
        }
        return List(count) { r.readBytes() }
    }

    private fun writeSlotRefs(w: GameBinaryWriter, refs: List<DeckSlotRef>) {
        require(refs.size <= MAX_LIST_SIZE) { "Too many slot refs: ${refs.size}" }
        w.writeInt(refs.size)
        refs.forEach { ref ->
            w.writeInt(ref.deckEpoch)
            w.writeInt(ref.slotIndex)
        }
    }

    private fun readSlotRefs(r: GameBinaryReader): List<DeckSlotRef> {
        val count = r.readInt()
        if (count !in 0..MAX_LIST_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid JBHK slotRef count: $count")
        }
        return List(count) {
            DeckSlotRef(deckEpoch = r.readInt(), slotIndex = r.readInt())
        }
    }

    private fun writeSecretEntry(w: GameBinaryWriter, entry: SecretCardSlotEntry) {
        w.writeInt(entry.deckEpoch)
        w.writeInt(entry.slotIndex)
        w.writeString(entry.cardCode)
        w.writeBytes(entry.salt)
    }

    private fun readSecretEntry(r: GameBinaryReader): SecretCardSlotEntry {
        return SecretCardSlotEntry(
            deckEpoch = r.readInt(),
            slotIndex = r.readInt(),
            cardCode = r.readString(),
            salt = r.readBytes()
        )
    }

    private fun writeOptionalString(w: GameBinaryWriter, value: String?) {
        if (value == null) {
            w.writeBoolean(false)
        } else {
            w.writeBoolean(true)
            w.writeString(value)
        }
    }

    private fun readOptionalString(r: GameBinaryReader): String? {
        return if (r.readBoolean()) r.readString() else null
    }
}
