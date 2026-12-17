package com.example.game.chaharbarg

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.security.ConstantTime

sealed interface ChaharBargCommand {

    data class CommitHandDeal(
        val handIndex: Int,
        val dealerPlayerId: PlayerId,
        val startingPlayerId: PlayerId,
        val seatOrder: List<PlayerId>,
        val slotCommitments: List<ByteArray>,
        val fullDeckCommitmentHash: ByteArray,
        val dealerSealedDeckEnvelope: ByteArray,
        val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray>,
        val initialHandSlotsByPlayer: Map<PlayerId, List<DeckSlotRef>>,
        val openingTableEntries: List<SecretCardSlotEntry>,
        val initialDrawCursor: Int,
        val nowLogicalMs: Long
    ) : ChaharBargCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitHandDeal) return false
            if (handIndex != other.handIndex ||
                dealerPlayerId != other.dealerPlayerId ||
                startingPlayerId != other.startingPlayerId ||
                seatOrder != other.seatOrder ||
                initialHandSlotsByPlayer != other.initialHandSlotsByPlayer ||
                openingTableEntries != other.openingTableEntries ||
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
            var r = handIndex
            r = 31 * r + dealerPlayerId.hashCode()
            r = 31 * r + startingPlayerId.hashCode()
            r = 31 * r + seatOrder.hashCode()
            r = 31 * r + slotCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
            r = 31 * r + fullDeckCommitmentHash.contentHashCode()
            r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
            r = 31 * r + sealedInitialHandsByPlayer.entries
                .sortedBy { it.key.value }
                .fold(1) { acc, e -> 31 * (31 * acc + e.key.hashCode()) + e.value.contentHashCode() }
            r = 31 * r + initialHandSlotsByPlayer.hashCode()
            r = 31 * r + openingTableEntries.hashCode()
            r = 31 * r + initialDrawCursor
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class CommitWaveDeal(
        val handIndex: Int,
        val waveIndex: Int,
        val deliveries: List<ChaharBargSealedWaveDelivery>,
        val nowLogicalMs: Long
    ) : ChaharBargCommand

    data class ExposeRoubazCard(
        val playerId: PlayerId,
        val waveIndex: Int,
        val entry: SecretCardSlotEntry,
        val nowLogicalMs: Long
    ) : ChaharBargCommand

    data class PlayCard(
        val playerId: PlayerId,
        val entry: SecretCardSlotEntry,
        val capturedTableSlotRefs: List<DeckSlotRef>,
        val nowLogicalMs: Long
    ) : ChaharBargCommand

    data class ExpireTurnTimer(
        val expectedWaveIndex: Int,
        val expectedPhase: ChaharBargPhase,
        val expectedTurnCounter: Int,
        val fallbackEntriesByPlayer: Map<PlayerId, SecretCardSlotEntry>,
        val capturedTableSlotRefs: List<DeckSlotRef>,
        val nowLogicalMs: Long
    ) : ChaharBargCommand

    data class AdvanceToNextHand(
        val actorPlayerId: PlayerId,
        val completedHandIndex: Int,
        val nowLogicalMs: Long
    ) : ChaharBargCommand

    data class CancelHandDealerUnavailable(
        val handIndex: Int,
        val nowLogicalMs: Long
    ) : ChaharBargCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی بازی «چهاربرگ / پاسور» با جادوی یکتای `JBCB`.
 */
object ChaharBargBinaryCodec : GameCommandCodec<ChaharBargCommand> {
    override val gameId: String = ChaharBargConstants.GAME_ID
    override val schemaVersion: Int = 1

    const val MAGIC: Int = 0x4A424342 // "JBCB"

    private const val TYPE_COMMIT_HAND_DEAL: Byte = 1
    private const val TYPE_COMMIT_WAVE_DEAL: Byte = 2
    private const val TYPE_EXPOSE_ROUBAZ_CARD: Byte = 3
    private const val TYPE_PLAY_CARD: Byte = 4
    private const val TYPE_EXPIRE_TURN_TIMER: Byte = 5
    private const val TYPE_ADVANCE_NEXT_HAND: Byte = 6
    private const val TYPE_CANCEL_DEALER_UNAVAILABLE: Byte = 7

    private const val MAX_LIST_SIZE: Int = 128

    override fun encodePayload(command: ChaharBargCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is ChaharBargCommand.CommitHandDeal -> {
                w.writeByte(TYPE_COMMIT_HAND_DEAL)
                w.writeInt(command.handIndex)
                w.writeString(command.dealerPlayerId.value)
                w.writeString(command.startingPlayerId.value)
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
                w.writeInt(command.openingTableEntries.size)
                command.openingTableEntries.forEach { writeSecretEntry(w, it) }
                w.writeInt(command.initialDrawCursor)
                w.writeLong(command.nowLogicalMs)
            }
            is ChaharBargCommand.CommitWaveDeal -> {
                w.writeByte(TYPE_COMMIT_WAVE_DEAL)
                w.writeInt(command.handIndex)
                w.writeInt(command.waveIndex)
                w.writeInt(command.deliveries.size)
                command.deliveries.forEach { delivery ->
                    w.writeInt(delivery.drawSeq)
                    w.writeString(delivery.targetPlayerId.value)
                    writeSlotRefs(w, delivery.slotRefs)
                    w.writeBytes(delivery.sealedHandCiphertext)
                }
                w.writeLong(command.nowLogicalMs)
            }
            is ChaharBargCommand.ExposeRoubazCard -> {
                w.writeByte(TYPE_EXPOSE_ROUBAZ_CARD)
                w.writeString(command.playerId.value)
                w.writeInt(command.waveIndex)
                writeSecretEntry(w, command.entry)
                w.writeLong(command.nowLogicalMs)
            }
            is ChaharBargCommand.PlayCard -> {
                w.writeByte(TYPE_PLAY_CARD)
                w.writeString(command.playerId.value)
                writeSecretEntry(w, command.entry)
                writeSlotRefs(w, command.capturedTableSlotRefs)
                w.writeLong(command.nowLogicalMs)
            }
            is ChaharBargCommand.ExpireTurnTimer -> {
                w.writeByte(TYPE_EXPIRE_TURN_TIMER)
                w.writeInt(command.expectedWaveIndex)
                w.writeString(command.expectedPhase.name)
                w.writeInt(command.expectedTurnCounter)
                w.writeInt(command.fallbackEntriesByPlayer.size)
                command.fallbackEntriesByPlayer.entries.sortedBy { it.key.value }.forEach { (pid, entry) ->
                    w.writeString(pid.value)
                    writeSecretEntry(w, entry)
                }
                writeSlotRefs(w, command.capturedTableSlotRefs)
                w.writeLong(command.nowLogicalMs)
            }
            is ChaharBargCommand.AdvanceToNextHand -> {
                w.writeByte(TYPE_ADVANCE_NEXT_HAND)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.completedHandIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is ChaharBargCommand.CancelHandDealerUnavailable -> {
                w.writeByte(TYPE_CANCEL_DEALER_UNAVAILABLE)
                w.writeInt(command.handIndex)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): ChaharBargCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBCB command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBCB magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBCB schemaVersion: $version")
        }
        val type = r.readByte()
        val cmd: ChaharBargCommand = when (type) {
            TYPE_COMMIT_HAND_DEAL -> {
                val handIndex = r.readInt()
                val dealerId = PlayerId(r.readString())
                val startingId = PlayerId(r.readString())
                val seatCount = r.readInt()
                if (seatCount !in ChaharBargConstants.MIN_PLAYERS..ChaharBargConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCB seatCount: $seatCount")
                }
                val seats = List(seatCount) { PlayerId(r.readString()) }
                val commitments = readCommitments(r)
                val fullHash = r.readBytes()
                val dealerEnv = r.readBytes()
                val sealedCount = r.readInt()
                if (sealedCount !in 0..ChaharBargConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCB sealedCount: $sealedCount")
                }
                val sealedHands = LinkedHashMap<PlayerId, ByteArray>(sealedCount)
                repeat(sealedCount) {
                    val pid = PlayerId(r.readString())
                    val ct = r.readBytes()
                    sealedHands[pid] = ct
                }
                val slotMapCount = r.readInt()
                if (slotMapCount !in 0..ChaharBargConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCB slotMapCount: $slotMapCount")
                }
                val handSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(slotMapCount)
                repeat(slotMapCount) {
                    val pid = PlayerId(r.readString())
                    val refs = readSlotRefs(r)
                    handSlots[pid] = refs
                }
                val openingCount = r.readInt()
                if (openingCount != ChaharBargConstants.OPENING_TABLE_CARDS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCB openingCount: $openingCount")
                }
                val openingEntries = List(openingCount) { readSecretEntry(r) }
                val initialDrawCursor = r.readInt()
                val nowMs = r.readLong()
                ChaharBargCommand.CommitHandDeal(
                    handIndex = handIndex,
                    dealerPlayerId = dealerId,
                    startingPlayerId = startingId,
                    seatOrder = seats,
                    slotCommitments = commitments,
                    fullDeckCommitmentHash = fullHash,
                    dealerSealedDeckEnvelope = dealerEnv,
                    sealedInitialHandsByPlayer = sealedHands,
                    initialHandSlotsByPlayer = handSlots,
                    openingTableEntries = openingEntries,
                    initialDrawCursor = initialDrawCursor,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_COMMIT_WAVE_DEAL -> {
                val handIndex = r.readInt()
                val waveIndex = r.readInt()
                val count = r.readInt()
                if (count !in 1..ChaharBargConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCB wave delivery count: $count")
                }
                val deliveries = List(count) {
                    ChaharBargSealedWaveDelivery(
                        drawSeq = r.readInt(),
                        targetPlayerId = PlayerId(r.readString()),
                        slotRefs = readSlotRefs(r),
                        sealedHandCiphertext = r.readBytes()
                    )
                }
                val nowMs = r.readLong()
                ChaharBargCommand.CommitWaveDeal(
                    handIndex = handIndex,
                    waveIndex = waveIndex,
                    deliveries = deliveries,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_EXPOSE_ROUBAZ_CARD -> {
                ChaharBargCommand.ExposeRoubazCard(
                    playerId = PlayerId(r.readString()),
                    waveIndex = r.readInt(),
                    entry = readSecretEntry(r),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_PLAY_CARD -> {
                ChaharBargCommand.PlayCard(
                    playerId = PlayerId(r.readString()),
                    entry = readSecretEntry(r),
                    capturedTableSlotRefs = readSlotRefs(r),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_EXPIRE_TURN_TIMER -> {
                val expectedWave = r.readInt()
                val phaseName = r.readString()
                val expectedPhase = ChaharBargPhase.entries.firstOrNull { it.name == phaseName }
                    ?: throw PayloadEnvelopeCodecException("Invalid JBCB phase: $phaseName")
                val expectedCounter = r.readInt()
                val fallbackCount = r.readInt()
                if (fallbackCount !in 0..ChaharBargConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCB fallbackCount: $fallbackCount")
                }
                val map = LinkedHashMap<PlayerId, SecretCardSlotEntry>(fallbackCount)
                repeat(fallbackCount) {
                    val pid = PlayerId(r.readString())
                    val entry = readSecretEntry(r)
                    map[pid] = entry
                }
                val capturedRefs = readSlotRefs(r)
                val nowMs = r.readLong()
                ChaharBargCommand.ExpireTurnTimer(
                    expectedWaveIndex = expectedWave,
                    expectedPhase = expectedPhase,
                    expectedTurnCounter = expectedCounter,
                    fallbackEntriesByPlayer = map,
                    capturedTableSlotRefs = capturedRefs,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_ADVANCE_NEXT_HAND -> {
                ChaharBargCommand.AdvanceToNextHand(
                    actorPlayerId = PlayerId(r.readString()),
                    completedHandIndex = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_CANCEL_DEALER_UNAVAILABLE -> {
                ChaharBargCommand.CancelHandDealerUnavailable(
                    handIndex = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown JBCB command type: $type")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBCB command (${r.remaining()})")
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
            throw PayloadEnvelopeCodecException("Invalid JBCB commitment count: $count")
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
            throw PayloadEnvelopeCodecException("Invalid JBCB slotRef count: $count")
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
}
