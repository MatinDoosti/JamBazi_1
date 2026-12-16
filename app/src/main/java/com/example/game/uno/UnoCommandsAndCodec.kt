package com.example.game.uno

import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException

sealed interface UnoCommand {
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
    ) : UnoCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitInitialDeal) return false
            if (roundIndex != other.roundIndex ||
                dealerPlayerId != other.dealerPlayerId ||
                seatOrder != other.seatOrder ||
                !fullDeckCommitmentHash.contentEquals(other.fullDeckCommitmentHash) ||
                !dealerSealedDeckEnvelope.contentEquals(other.dealerSealedDeckEnvelope) ||
                initialHandSlotsByPlayer != other.initialHandSlotsByPlayer ||
                openingCardEntry != other.openingCardEntry ||
                initialDrawCursor != other.initialDrawCursor ||
                nowLogicalMs != other.nowLogicalMs
            ) return false
            if (slotCommitments.size != other.slotCommitments.size) return false
            for (i in slotCommitments.indices) {
                if (!slotCommitments[i].contentEquals(other.slotCommitments[i])) return false
            }
            if (sealedInitialHandsByPlayer.size != other.sealedInitialHandsByPlayer.size) return false
            for ((k, v) in sealedInitialHandsByPlayer) {
                val ov = other.sealedInitialHandsByPlayer[k] ?: return false
                if (!v.contentEquals(ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = roundIndex
            r = 31 * r + dealerPlayerId.hashCode()
            r = 31 * r + seatOrder.hashCode()
            r = 31 * r + slotCommitments.size
            r = 31 * r + fullDeckCommitmentHash.contentHashCode()
            r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
            r = 31 * r + initialHandSlotsByPlayer.hashCode()
            r = 31 * r + openingCardEntry.hashCode()
            r = 31 * r + initialDrawCursor
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class ChooseOpeningWildColor(
        val playerId: PlayerId,
        val chosenColor: UnoCardColor,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class PlayCard(
        val playerId: PlayerId,
        val entry: SecretCardSlotEntry,
        val chosenWildColor: UnoCardColor?,
        val swapTargetPlayerId: PlayerId?,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class PlayDiscardAll(
        val playerId: PlayerId,
        val discardAllEntry: SecretCardSlotEntry,
        val extraMatchingEntries: List<SecretCardSlotEntry>,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class ChooseColorRouletteColor(
        val playerId: PlayerId,
        val chosenColor: UnoCardColor,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class RequestDrawFromPile(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class PassAfterDraw(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class AcceptPendingPenalty(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class ChallengeWildDrawFour(
        val challengerPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class DeclineWildDrawFourChallenge(
        val challengerPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class ResolveWildDrawFourChallenge(
        val challengeSeq: Int,
        val offenderHandEntries: List<SecretCardSlotEntry>,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class CallUno(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class CatchForgotUno(
        val catcherPlayerId: PlayerId,
        val targetPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class FulfillSealedDraw(
        val drawSeq: Int,
        val targetPlayerId: PlayerId,
        val slotRefs: List<DeckSlotRef>,
        val sealedHandCiphertext: ByteArray,
        val nowLogicalMs: Long,
        val matchedCardEntry: SecretCardSlotEntry? = null
    ) : UnoCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FulfillSealedDraw) return false
            return drawSeq == other.drawSeq &&
                targetPlayerId == other.targetPlayerId &&
                slotRefs == other.slotRefs &&
                sealedHandCiphertext.contentEquals(other.sealedHandCiphertext) &&
                nowLogicalMs == other.nowLogicalMs &&
                matchedCardEntry == other.matchedCardEntry
        }

        override fun hashCode(): Int {
            var r = drawSeq
            r = 31 * r + targetPlayerId.hashCode()
            r = 31 * r + slotRefs.hashCode()
            r = 31 * r + sealedHandCiphertext.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            r = 31 * r + (matchedCardEntry?.hashCode() ?: 0)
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
    ) : UnoCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitDeckReshuffle) return false
            if (newDeckEpoch != other.newDeckEpoch ||
                recycledDiscardSlots != other.recycledDiscardSlots ||
                !fullDeckCommitmentHash.contentEquals(other.fullDeckCommitmentHash) ||
                !dealerSealedDeckEnvelope.contentEquals(other.dealerSealedDeckEnvelope) ||
                nowLogicalMs != other.nowLogicalMs
            ) return false
            if (slotCommitments.size != other.slotCommitments.size) return false
            for (i in slotCommitments.indices) {
                if (!slotCommitments[i].contentEquals(other.slotCommitments[i])) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = newDeckEpoch
            r = 31 * r + recycledDiscardSlots.hashCode()
            r = 31 * r + slotCommitments.size
            r = 31 * r + fullDeckCommitmentHash.contentHashCode()
            r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class FulfillHandTransfer(
        val transferSeq: Int,
        val sealedHandsByPlayer: Map<PlayerId, ByteArray>,
        val nowLogicalMs: Long
    ) : UnoCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FulfillHandTransfer) return false
            if (transferSeq != other.transferSeq || nowLogicalMs != other.nowLogicalMs) return false
            if (sealedHandsByPlayer.size != other.sealedHandsByPlayer.size) return false
            for ((k, v) in sealedHandsByPlayer) {
                val ov = other.sealedHandsByPlayer[k] ?: return false
                if (!v.contentEquals(ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = transferSeq
            for ((k, v) in sealedHandsByPlayer.entries.sortedBy { it.key.value }) {
                r = 31 * r + k.hashCode()
                r = 31 * r + v.contentHashCode()
            }
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class CommitRoundReveal(
        val roundIndex: Int,
        val remainingHandsByPlayer: Map<PlayerId, List<SecretCardSlotEntry>>,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class AdvanceToNextRound(
        val actorPlayerId: PlayerId,
        val completedRoundIndex: Int,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class ExpireTurnTimer(
        val expectedTurnCounter: Int,
        val nowLogicalMs: Long
    ) : UnoCommand

    data class CancelRoundDealerUnavailable(
        val roundIndex: Int,
        val nowLogicalMs: Long
    ) : UnoCommand
}

/**
 * کدگذار باینری قطعی (Big-Endian) برای فرمان‌های بازی «اونو» با جادوی `JBUN` (نسخه ۲ با سازگاری کامل با نسخه ۱).
 */
object UnoBinaryCodec : GameCommandCodec<UnoCommand> {
    override val gameId: String = UnoConstants.GAME_ID
    const val MIN_SUPPORTED_VERSION: Int = 1
    override val schemaVersion: Int = 2

    const val MAGIC: Int = 0x4A42554E // "JBUN"

    private const val TYPE_COMMIT_INITIAL_DEAL: Byte = 1
    private const val TYPE_CHOOSE_OPENING_COLOR: Byte = 2
    private const val TYPE_PLAY_CARD: Byte = 3
    private const val TYPE_REQUEST_DRAW: Byte = 4
    private const val TYPE_PASS_AFTER_DRAW: Byte = 5
    private const val TYPE_ACCEPT_PENDING_PENALTY: Byte = 6
    private const val TYPE_CHALLENGE_WD4: Byte = 7
    private const val TYPE_DECLINE_WD4_CHALLENGE: Byte = 8
    private const val TYPE_RESOLVE_WD4_CHALLENGE: Byte = 9
    private const val TYPE_CALL_UNO: Byte = 10
    private const val TYPE_CATCH_FORGOT_UNO: Byte = 11
    private const val TYPE_FULFILL_SEALED_DRAW: Byte = 12
    private const val TYPE_COMMIT_RESHUFFLE: Byte = 13
    private const val TYPE_FULFILL_HAND_TRANSFER: Byte = 14
    private const val TYPE_COMMIT_ROUND_REVEAL: Byte = 15
    private const val TYPE_ADVANCE_NEXT_ROUND: Byte = 16
    private const val TYPE_EXPIRE_TURN_TIMER: Byte = 17
    private const val TYPE_CANCEL_DEALER_UNAVAILABLE: Byte = 18
    private const val TYPE_PLAY_DISCARD_ALL: Byte = 19
    private const val TYPE_CHOOSE_ROULETTE_COLOR: Byte = 20

    private const val MAX_LIST: Int = 512

    override fun encodePayload(command: UnoCommand): ByteArray =
        encodePayloadWithVersion(command, schemaVersion)

    fun encodePayloadWithVersion(command: UnoCommand, version: Int): ByteArray {
        if (version !in MIN_SUPPORTED_VERSION..schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBUN encoding version: $version")
        }
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(version)
        when (command) {
            is UnoCommand.CommitInitialDeal -> {
                w.writeByte(TYPE_COMMIT_INITIAL_DEAL)
                w.writeInt(command.roundIndex)
                w.writeString(command.dealerPlayerId.value)
                w.writeInt(command.seatOrder.size)
                command.seatOrder.forEach { w.writeString(it.value) }
                writeCommitments(w, command.slotCommitments)
                w.writeBytes(command.fullDeckCommitmentHash)
                w.writeBytes(command.dealerSealedDeckEnvelope)
                writeByteArrayMap(w, command.sealedInitialHandsByPlayer)
                w.writeInt(command.initialHandSlotsByPlayer.size)
                for ((pid, slots) in command.initialHandSlotsByPlayer.entries.sortedBy { it.key.value }) {
                    w.writeString(pid.value)
                    writeSlotRefList(w, slots)
                }
                writeSlotEntry(w, command.openingCardEntry)
                w.writeInt(command.initialDrawCursor)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.ChooseOpeningWildColor -> {
                w.writeByte(TYPE_CHOOSE_OPENING_COLOR)
                w.writeString(command.playerId.value)
                w.writeString(command.chosenColor.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.PlayCard -> {
                w.writeByte(TYPE_PLAY_CARD)
                w.writeString(command.playerId.value)
                writeSlotEntry(w, command.entry)
                w.writeBoolean(command.chosenWildColor != null)
                if (command.chosenWildColor != null) w.writeString(command.chosenWildColor.wireCode)
                w.writeBoolean(command.swapTargetPlayerId != null)
                if (command.swapTargetPlayerId != null) w.writeString(command.swapTargetPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.PlayDiscardAll -> {
                if (version < 2) {
                    throw PayloadEnvelopeCodecException("PlayDiscardAll requires JBUN v2")
                }
                w.writeByte(TYPE_PLAY_DISCARD_ALL)
                w.writeString(command.playerId.value)
                writeSlotEntry(w, command.discardAllEntry)
                w.writeInt(command.extraMatchingEntries.size)
                command.extraMatchingEntries.forEach { writeSlotEntry(w, it) }
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.ChooseColorRouletteColor -> {
                if (version < 2) {
                    throw PayloadEnvelopeCodecException("ChooseColorRouletteColor requires JBUN v2")
                }
                w.writeByte(TYPE_CHOOSE_ROULETTE_COLOR)
                w.writeString(command.playerId.value)
                w.writeString(command.chosenColor.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.RequestDrawFromPile -> {
                w.writeByte(TYPE_REQUEST_DRAW)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.PassAfterDraw -> {
                w.writeByte(TYPE_PASS_AFTER_DRAW)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.AcceptPendingPenalty -> {
                w.writeByte(TYPE_ACCEPT_PENDING_PENALTY)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.ChallengeWildDrawFour -> {
                w.writeByte(TYPE_CHALLENGE_WD4)
                w.writeString(command.challengerPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.DeclineWildDrawFourChallenge -> {
                w.writeByte(TYPE_DECLINE_WD4_CHALLENGE)
                w.writeString(command.challengerPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.ResolveWildDrawFourChallenge -> {
                w.writeByte(TYPE_RESOLVE_WD4_CHALLENGE)
                w.writeInt(command.challengeSeq)
                w.writeInt(command.offenderHandEntries.size)
                command.offenderHandEntries.forEach { writeSlotEntry(w, it) }
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.CallUno -> {
                w.writeByte(TYPE_CALL_UNO)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.CatchForgotUno -> {
                w.writeByte(TYPE_CATCH_FORGOT_UNO)
                w.writeString(command.catcherPlayerId.value)
                w.writeString(command.targetPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.FulfillSealedDraw -> {
                if (version < 2 && command.matchedCardEntry != null) {
                    throw PayloadEnvelopeCodecException("matchedCardEntry requires JBUN v2")
                }
                w.writeByte(TYPE_FULFILL_SEALED_DRAW)
                w.writeInt(command.drawSeq)
                w.writeString(command.targetPlayerId.value)
                writeSlotRefList(w, command.slotRefs)
                w.writeBytes(command.sealedHandCiphertext)
                w.writeLong(command.nowLogicalMs)
                if (version >= 2) {
                    w.writeBoolean(command.matchedCardEntry != null)
                    if (command.matchedCardEntry != null) {
                        writeSlotEntry(w, command.matchedCardEntry)
                    }
                }
            }
            is UnoCommand.CommitDeckReshuffle -> {
                w.writeByte(TYPE_COMMIT_RESHUFFLE)
                w.writeInt(command.newDeckEpoch)
                writeSlotRefList(w, command.recycledDiscardSlots)
                writeCommitments(w, command.slotCommitments)
                w.writeBytes(command.fullDeckCommitmentHash)
                w.writeBytes(command.dealerSealedDeckEnvelope)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.FulfillHandTransfer -> {
                w.writeByte(TYPE_FULFILL_HAND_TRANSFER)
                w.writeInt(command.transferSeq)
                writeByteArrayMap(w, command.sealedHandsByPlayer)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.CommitRoundReveal -> {
                w.writeByte(TYPE_COMMIT_ROUND_REVEAL)
                w.writeInt(command.roundIndex)
                w.writeInt(command.remainingHandsByPlayer.size)
                for ((pid, entries) in command.remainingHandsByPlayer.entries.sortedBy { it.key.value }) {
                    w.writeString(pid.value)
                    w.writeInt(entries.size)
                    entries.forEach { writeSlotEntry(w, it) }
                }
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.AdvanceToNextRound -> {
                w.writeByte(TYPE_ADVANCE_NEXT_ROUND)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.completedRoundIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.ExpireTurnTimer -> {
                w.writeByte(TYPE_EXPIRE_TURN_TIMER)
                w.writeInt(command.expectedTurnCounter)
                w.writeLong(command.nowLogicalMs)
            }
            is UnoCommand.CancelRoundDealerUnavailable -> {
                w.writeByte(TYPE_CANCEL_DEALER_UNAVAILABLE)
                w.writeInt(command.roundIndex)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): UnoCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBUN command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBUN magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version !in MIN_SUPPORTED_VERSION..schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBUN version: $version")
        }
        val type = r.readByte()
        if ((type == TYPE_PLAY_DISCARD_ALL || type == TYPE_CHOOSE_ROULETTE_COLOR) && version < 2) {
            throw PayloadEnvelopeCodecException("JBUN v2 opcode $type received with schemaVersion=$version")
        }
        val cmd: UnoCommand = when (type) {
            TYPE_COMMIT_INITIAL_DEAL -> {
                val roundIndex = r.readInt()
                val dealer = PlayerId(r.readString())
                val seatCount = r.readInt().also { checkCount(it, 1, 16) }
                val seats = List(seatCount) { PlayerId(r.readString()) }
                val commitments = readCommitments(r)
                val fullHash = r.readBytes().also { checkHash(it) }
                val dealerEnv = r.readBytes()
                val sealedHands = readByteArrayMap(r)
                val slotMapCount = r.readInt().also { checkCount(it, 1, 16) }
                val slotMap = LinkedHashMap<PlayerId, List<DeckSlotRef>>(slotMapCount)
                repeat(slotMapCount) {
                    val pid = PlayerId(r.readString())
                    slotMap[pid] = readSlotRefList(r)
                }
                val openingEntry = readSlotEntry(r)
                val drawCursor = r.readInt()
                val now = r.readLong()
                UnoCommand.CommitInitialDeal(
                    roundIndex = roundIndex,
                    dealerPlayerId = dealer,
                    seatOrder = seats,
                    slotCommitments = commitments,
                    fullDeckCommitmentHash = fullHash,
                    dealerSealedDeckEnvelope = dealerEnv,
                    sealedInitialHandsByPlayer = sealedHands,
                    initialHandSlotsByPlayer = slotMap,
                    openingCardEntry = openingEntry,
                    initialDrawCursor = drawCursor,
                    nowLogicalMs = now
                )
            }
            TYPE_CHOOSE_OPENING_COLOR -> UnoCommand.ChooseOpeningWildColor(
                playerId = PlayerId(r.readString()),
                chosenColor = parseColorSafe(r.readString()),
                nowLogicalMs = r.readLong()
            )
            TYPE_PLAY_CARD -> {
                val pid = PlayerId(r.readString())
                val entry = readSlotEntry(r)
                val color = if (r.readBoolean()) parseColorSafe(r.readString()) else null
                val target = if (r.readBoolean()) PlayerId(r.readString()) else null
                val now = r.readLong()
                UnoCommand.PlayCard(pid, entry, color, target, now)
            }
            TYPE_PLAY_DISCARD_ALL -> {
                val pid = PlayerId(r.readString())
                val discardAllEntry = readSlotEntry(r)
                val extraCount = r.readInt().also { checkCount(it, 0, MAX_LIST) }
                val extras = List(extraCount) { readSlotEntry(r) }
                val now = r.readLong()
                UnoCommand.PlayDiscardAll(pid, discardAllEntry, extras, now)
            }
            TYPE_CHOOSE_ROULETTE_COLOR -> UnoCommand.ChooseColorRouletteColor(
                playerId = PlayerId(r.readString()),
                chosenColor = parseColorSafe(r.readString()),
                nowLogicalMs = r.readLong()
            )
            TYPE_REQUEST_DRAW -> UnoCommand.RequestDrawFromPile(PlayerId(r.readString()), r.readLong())
            TYPE_PASS_AFTER_DRAW -> UnoCommand.PassAfterDraw(PlayerId(r.readString()), r.readLong())
            TYPE_ACCEPT_PENDING_PENALTY -> UnoCommand.AcceptPendingPenalty(PlayerId(r.readString()), r.readLong())
            TYPE_CHALLENGE_WD4 -> UnoCommand.ChallengeWildDrawFour(PlayerId(r.readString()), r.readLong())
            TYPE_DECLINE_WD4_CHALLENGE -> UnoCommand.DeclineWildDrawFourChallenge(PlayerId(r.readString()), r.readLong())
            TYPE_RESOLVE_WD4_CHALLENGE -> {
                val seq = r.readInt()
                val count = r.readInt().also { checkCount(it, 0, MAX_LIST) }
                val entries = List(count) { readSlotEntry(r) }
                val now = r.readLong()
                UnoCommand.ResolveWildDrawFourChallenge(seq, entries, now)
            }
            TYPE_CALL_UNO -> UnoCommand.CallUno(PlayerId(r.readString()), r.readLong())
            TYPE_CATCH_FORGOT_UNO -> UnoCommand.CatchForgotUno(
                catcherPlayerId = PlayerId(r.readString()),
                targetPlayerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            TYPE_FULFILL_SEALED_DRAW -> {
                val drawSeq = r.readInt()
                val targetPlayerId = PlayerId(r.readString())
                val slotRefs = readSlotRefList(r)
                val sealedCiphertext = r.readBytes()
                val now = r.readLong()
                val matchedEntry = if (version >= 2 && r.readBoolean()) readSlotEntry(r) else null
                UnoCommand.FulfillSealedDraw(
                    drawSeq = drawSeq,
                    targetPlayerId = targetPlayerId,
                    slotRefs = slotRefs,
                    sealedHandCiphertext = sealedCiphertext,
                    nowLogicalMs = now,
                    matchedCardEntry = matchedEntry
                )
            }
            TYPE_COMMIT_RESHUFFLE -> UnoCommand.CommitDeckReshuffle(
                newDeckEpoch = r.readInt(),
                recycledDiscardSlots = readSlotRefList(r),
                slotCommitments = readCommitments(r),
                fullDeckCommitmentHash = r.readBytes().also { checkHash(it) },
                dealerSealedDeckEnvelope = r.readBytes(),
                nowLogicalMs = r.readLong()
            )
            TYPE_FULFILL_HAND_TRANSFER -> UnoCommand.FulfillHandTransfer(
                transferSeq = r.readInt(),
                sealedHandsByPlayer = readByteArrayMap(r),
                nowLogicalMs = r.readLong()
            )
            TYPE_COMMIT_ROUND_REVEAL -> {
                val roundIdx = r.readInt()
                val playerCount = r.readInt().also { checkCount(it, 0, 16) }
                val map = LinkedHashMap<PlayerId, List<SecretCardSlotEntry>>(playerCount)
                repeat(playerCount) {
                    val pid = PlayerId(r.readString())
                    val count = r.readInt().also { checkCount(it, 0, MAX_LIST) }
                    val entries = List(count) { readSlotEntry(r) }
                    map[pid] = entries
                }
                val now = r.readLong()
                UnoCommand.CommitRoundReveal(roundIdx, map, now)
            }
            TYPE_ADVANCE_NEXT_ROUND -> UnoCommand.AdvanceToNextRound(
                actorPlayerId = PlayerId(r.readString()),
                completedRoundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            TYPE_EXPIRE_TURN_TIMER -> UnoCommand.ExpireTurnTimer(
                expectedTurnCounter = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            TYPE_CANCEL_DEALER_UNAVAILABLE -> UnoCommand.CancelRoundDealerUnavailable(
                roundIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown JBUN command type: $type")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBUN (${r.remaining()})")
        }
        return cmd
    }

    private fun parseColorSafe(code: String): UnoCardColor =
        try {
            UnoCardColor.fromWireCode(code)
        } catch (e: IllegalArgumentException) {
            throw PayloadEnvelopeCodecException("Invalid UnoCardColor in JBUN: $code", e)
        }

    private fun checkCount(count: Int, min: Int, max: Int) {
        if (count !in min..max) {
            throw PayloadEnvelopeCodecException("Invalid count in JBUN: $count")
        }
    }

    private fun checkHash(bytes: ByteArray) {
        if (bytes.size != CardDeckCommitment.HASH_SIZE_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid commitment hash size in JBUN: ${bytes.size}")
        }
    }

    private fun writeCommitments(w: GameBinaryWriter, list: List<ByteArray>) {
        require(list.size in 1..MAX_LIST) { "Invalid commitment list size: ${list.size}" }
        w.writeInt(list.size)
        list.forEach { w.writeBytes(it) }
    }

    private fun readCommitments(r: GameBinaryReader): List<ByteArray> {
        val count = r.readInt().also { checkCount(it, 1, MAX_LIST) }
        return List(count) { r.readBytes().also { checkHash(it) } }
    }

    private fun writeByteArrayMap(w: GameBinaryWriter, map: Map<PlayerId, ByteArray>) {
        w.writeInt(map.size)
        for ((pid, bytes) in map.entries.sortedBy { it.key.value }) {
            w.writeString(pid.value)
            w.writeBytes(bytes)
        }
    }

    private fun readByteArrayMap(r: GameBinaryReader): Map<PlayerId, ByteArray> {
        val count = r.readInt().also { checkCount(it, 0, 16) }
        val map = LinkedHashMap<PlayerId, ByteArray>(count)
        repeat(count) {
            val pid = PlayerId(r.readString())
            map[pid] = r.readBytes()
        }
        return map
    }

    private fun writeSlotRefList(w: GameBinaryWriter, list: List<DeckSlotRef>) {
        w.writeInt(list.size)
        for (ref in list) {
            w.writeInt(ref.deckEpoch)
            w.writeInt(ref.slotIndex)
        }
    }

    private fun readSlotRefList(r: GameBinaryReader): List<DeckSlotRef> {
        val count = r.readInt().also { checkCount(it, 0, MAX_LIST) }
        return List(count) {
            val epoch = r.readInt()
            val slot = r.readInt()
            if (epoch < 1 || slot < 0) {
                throw PayloadEnvelopeCodecException("Invalid DeckSlotRef ($epoch, $slot) in JBUN")
            }
            DeckSlotRef(epoch, slot)
        }
    }

    private fun writeSlotEntry(w: GameBinaryWriter, entry: SecretCardSlotEntry) {
        w.writeInt(entry.deckEpoch)
        w.writeInt(entry.slotIndex)
        w.writeString(entry.cardCode)
        w.writeBytes(entry.salt)
    }

    private fun readSlotEntry(r: GameBinaryReader): SecretCardSlotEntry {
        val epoch = r.readInt()
        val slot = r.readInt()
        val code = r.readString()
        val salt = r.readBytes()
        return try {
            SecretCardSlotEntry(epoch, slot, code, salt)
        } catch (e: IllegalArgumentException) {
            throw PayloadEnvelopeCodecException("Invalid SecretCardSlotEntry in JBUN", e)
        }
    }
}
