package com.example.game.codenames

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.game.core.HiddenStateCommitment
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException

sealed interface CodenamesCommand {
    data class AssignTeamRole(
        val actorPlayerId: PlayerId,
        val targetPlayerId: PlayerId,
        val role: CodenamesTeamRole,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class AutoAssignTeams(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class LockTeamsToStartDeal(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class CommitCodenamesDeal(
        val dealerPlayerId: PlayerId,
        val startingTeam: CodenamesTeam?,
        val words: List<String>,
        val cardCommitments: List<ByteArray>,
        val duetSideBCardCommitments: List<ByteArray>,
        val fullRevealCommitmentHash: ByteArray,
        val sealedKeycardsByPlayer: Map<PlayerId, ByteArray>,
        val dealerSealedRevealEnvelope: ByteArray,
        val nowLogicalMs: Long
    ) : CodenamesCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitCodenamesDeal) return false
            if (dealerPlayerId != other.dealerPlayerId ||
                startingTeam != other.startingTeam ||
                words != other.words ||
                cardCommitments.size != other.cardCommitments.size ||
                duetSideBCardCommitments.size != other.duetSideBCardCommitments.size ||
                !fullRevealCommitmentHash.contentEquals(other.fullRevealCommitmentHash) ||
                !dealerSealedRevealEnvelope.contentEquals(other.dealerSealedRevealEnvelope) ||
                sealedKeycardsByPlayer.size != other.sealedKeycardsByPlayer.size ||
                nowLogicalMs != other.nowLogicalMs
            ) return false
            for (i in cardCommitments.indices) {
                if (!cardCommitments[i].contentEquals(other.cardCommitments[i])) return false
            }
            for (i in duetSideBCardCommitments.indices) {
                if (!duetSideBCardCommitments[i].contentEquals(other.duetSideBCardCommitments[i])) return false
            }
            for ((k, v) in sealedKeycardsByPlayer) {
                val ov = other.sealedKeycardsByPlayer[k] ?: return false
                if (!v.contentEquals(ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = dealerPlayerId.hashCode()
            r = 31 * r + words.hashCode()
            r = 31 * r + fullRevealCommitmentHash.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class SubmitClue(
        val spymasterPlayerId: PlayerId,
        val clueWordFa: String,
        val count: Int,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class ExpireClueTimer(
        val expectedTurnCounter: Int,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class ToggleCardSuggestion(
        val playerId: PlayerId,
        val cardIndex: Int,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class ConfirmCardGuess(
        val playerId: PlayerId,
        val cardIndex: Int,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class RevealGuessedCard(
        val cardIndex: Int,
        val revealedColor: CodenamesCardColor,
        val salt: ByteArray,
        val nowLogicalMs: Long
    ) : CodenamesCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is RevealGuessedCard) return false
            return cardIndex == other.cardIndex &&
                revealedColor == other.revealedColor &&
                salt.contentEquals(other.salt) &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = cardIndex
            r = 31 * r + revealedColor.hashCode()
            r = 31 * r + salt.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class EndGuessTurn(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class ExpireGuessTimer(
        val expectedTurnCounter: Int,
        val nowLogicalMs: Long
    ) : CodenamesCommand

    data class CommitFullBoardReveal(
        val revealPayload: CodenamesFullRevealPayload,
        val fullRevealSalt: ByteArray,
        val nowLogicalMs: Long
    ) : CodenamesCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitFullBoardReveal) return false
            return revealPayload == other.revealPayload &&
                fullRevealSalt.contentEquals(other.fullRevealSalt) &&
                nowLogicalMs == other.nowLogicalMs
        }

        override fun hashCode(): Int {
            var r = revealPayload.hashCode()
            r = 31 * r + fullRevealSalt.contentHashCode()
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class CancelRoundDealerUnavailable(
        val nowLogicalMs: Long
    ) : CodenamesCommand
}

object CodenamesPrivateKeycardCodec {
    private const val VERSION: Int = 1

    fun encode(keycard: CodenamesPrivateKeycard): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeString(keycard.mode.wireCode)
        w.writeString(keycard.viewerRole.wireCode)
        w.writeBoolean(keycard.startingTeam != null)
        if (keycard.startingTeam != null) {
            w.writeString(keycard.startingTeam.wireCode)
        }
        w.writeInt(keycard.colors.size)
        for (color in keycard.colors) {
            w.writeString(color.wireCode)
        }
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): CodenamesPrivateKeycard {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported CodenamesPrivateKeycard version: $version")
        }
        val modeCode = r.readString()
        val mode = CodenamesMode.fromWireCode(modeCode)
            ?: throw PayloadEnvelopeCodecException("Unknown CodenamesMode: $modeCode")
        val viewerRole = CodenamesTeamRole.fromWireCode(r.readString())
        val hasStartTeam = r.readBoolean()
        val startTeam = if (hasStartTeam) CodenamesTeam.fromWireCode(r.readString()) else null
        val colorCount = r.readInt()
        if (colorCount != CodenamesConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid keycard color count: $colorCount")
        }
        val colors = ArrayList<CodenamesCardColor>(colorCount)
        repeat(colorCount) {
            colors += CodenamesCardColor.fromWireCode(r.readString())
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in CodenamesPrivateKeycard")
        }
        return CodenamesPrivateKeycard(
            mode = mode,
            viewerRole = viewerRole,
            startingTeam = startTeam,
            colors = colors
        )
    }
}

object CodenamesFullRevealPayloadCodec {
    private const val VERSION: Int = 1

    fun encode(payload: CodenamesFullRevealPayload): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeInt(payload.classicOrSideAColors.size)
        for (c in payload.classicOrSideAColors) {
            w.writeString(c.wireCode)
        }
        w.writeInt(payload.sideBColors.size)
        for (c in payload.sideBColors) {
            w.writeString(c.wireCode)
        }
        w.writeInt(payload.cardSalts.size)
        for (salt in payload.cardSalts) {
            w.writeBytes(salt)
        }
        w.writeInt(payload.sideBCardSalts.size)
        for (salt in payload.sideBCardSalts) {
            w.writeBytes(salt)
        }
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): CodenamesFullRevealPayload {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported CodenamesFullRevealPayload version: $version")
        }
        val countA = r.readInt()
        if (countA != CodenamesConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid classicOrSideAColors count: $countA")
        }
        val colorsA = List(countA) { CodenamesCardColor.fromWireCode(r.readString()) }
        val countB = r.readInt()
        if (countB != 0 && countB != CodenamesConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid sideBColors count: $countB")
        }
        val colorsB = List(countB) { CodenamesCardColor.fromWireCode(r.readString()) }
        val saltsACount = r.readInt()
        if (saltsACount != CodenamesConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid cardSalts count: $saltsACount")
        }
        val saltsA = List(saltsACount) { r.readBytes() }
        val saltsBCount = r.readInt()
        if (saltsBCount != 0 && saltsBCount != CodenamesConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid sideBCardSalts count: $saltsBCount")
        }
        val saltsB = List(saltsBCount) { r.readBytes() }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in CodenamesFullRevealPayload")
        }
        return CodenamesFullRevealPayload(
            classicOrSideAColors = colorsA,
            sideBColors = colorsB,
            cardSalts = saltsA,
            sideBCardSalts = saltsB
        )
    }
}

object CodenamesDealerSecretBundleCodec {
    private const val VERSION: Int = 1

    fun encode(bundle: CodenamesDealerSecretBundle): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeString(bundle.mode.wireCode)
        w.writeBytes(CodenamesFullRevealPayloadCodec.encode(bundle.revealPayload))
        w.writeBytes(bundle.fullRevealSalt)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): CodenamesDealerSecretBundle {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported CodenamesDealerSecretBundle version: $version")
        }
        val modeCode = r.readString()
        val mode = CodenamesMode.fromWireCode(modeCode)
            ?: throw PayloadEnvelopeCodecException("Unknown CodenamesMode in bundle: $modeCode")
        val payload = CodenamesFullRevealPayloadCodec.decode(r.readBytes())
        val salt = r.readBytes()
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in CodenamesDealerSecretBundle")
        }
        return CodenamesDealerSecretBundle(
            mode = mode,
            revealPayload = payload,
            fullRevealSalt = salt
        )
    }
}

/**
 * کدگذار باینری Big-Endian برای فرمان‌های «کدنیمز» با جادوی یکتای `JBCN` (`0x4A42434E`).
 */
object CodenamesBinaryCodec : GameCommandCodec<CodenamesCommand> {
    const val MAGIC: Int = 0x4A42434E // "JBCN"
    override val gameId: String = CodenamesConstants.GAME_ID
    override val schemaVersion: Int = 1

    private const val OP_ASSIGN_ROLE: Byte = 1
    private const val OP_AUTO_ASSIGN: Byte = 2
    private const val OP_LOCK_TEAMS: Byte = 3
    private const val OP_COMMIT_DEAL: Byte = 4
    private const val OP_SUBMIT_CLUE: Byte = 5
    private const val OP_EXPIRE_CLUE_TIMER: Byte = 6
    private const val OP_TOGGLE_SUGGESTION: Byte = 7
    private const val OP_CONFIRM_GUESS: Byte = 8
    private const val OP_REVEAL_CARD: Byte = 9
    private const val OP_END_GUESS_TURN: Byte = 10
    private const val OP_EXPIRE_GUESS_TIMER: Byte = 11
    private const val OP_COMMIT_FULL_REVEAL: Byte = 12
    private const val OP_CANCEL_DEALER_UNAVAILABLE: Byte = 13

    override fun encodePayload(command: CodenamesCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is CodenamesCommand.AssignTeamRole -> {
                w.writeByte(OP_ASSIGN_ROLE)
                w.writeString(command.actorPlayerId.value)
                w.writeString(command.targetPlayerId.value)
                w.writeString(command.role.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.AutoAssignTeams -> {
                w.writeByte(OP_AUTO_ASSIGN)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.LockTeamsToStartDeal -> {
                w.writeByte(OP_LOCK_TEAMS)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.CommitCodenamesDeal -> {
                w.writeByte(OP_COMMIT_DEAL)
                w.writeString(command.dealerPlayerId.value)
                w.writeBoolean(command.startingTeam != null)
                if (command.startingTeam != null) {
                    w.writeString(command.startingTeam.wireCode)
                }
                w.writeInt(command.words.size)
                for (word in command.words) w.writeString(word)
                w.writeInt(command.cardCommitments.size)
                for (hash in command.cardCommitments) w.writeBytes(hash)
                w.writeInt(command.duetSideBCardCommitments.size)
                for (hash in command.duetSideBCardCommitments) w.writeBytes(hash)
                w.writeBytes(command.fullRevealCommitmentHash)
                val sorted = command.sealedKeycardsByPlayer.entries.sortedBy { it.key.value }
                w.writeInt(sorted.size)
                for ((pid, ct) in sorted) {
                    w.writeString(pid.value)
                    w.writeBytes(ct)
                }
                w.writeBytes(command.dealerSealedRevealEnvelope)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.SubmitClue -> {
                w.writeByte(OP_SUBMIT_CLUE)
                w.writeString(command.spymasterPlayerId.value)
                w.writeString(command.clueWordFa)
                w.writeInt(command.count)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.ExpireClueTimer -> {
                w.writeByte(OP_EXPIRE_CLUE_TIMER)
                w.writeInt(command.expectedTurnCounter)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.ToggleCardSuggestion -> {
                w.writeByte(OP_TOGGLE_SUGGESTION)
                w.writeString(command.playerId.value)
                w.writeInt(command.cardIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.ConfirmCardGuess -> {
                w.writeByte(OP_CONFIRM_GUESS)
                w.writeString(command.playerId.value)
                w.writeInt(command.cardIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.RevealGuessedCard -> {
                w.writeByte(OP_REVEAL_CARD)
                w.writeInt(command.cardIndex)
                w.writeString(command.revealedColor.wireCode)
                w.writeBytes(command.salt)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.EndGuessTurn -> {
                w.writeByte(OP_END_GUESS_TURN)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.ExpireGuessTimer -> {
                w.writeByte(OP_EXPIRE_GUESS_TIMER)
                w.writeInt(command.expectedTurnCounter)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.CommitFullBoardReveal -> {
                w.writeByte(OP_COMMIT_FULL_REVEAL)
                w.writeBytes(CodenamesFullRevealPayloadCodec.encode(command.revealPayload))
                w.writeBytes(command.fullRevealSalt)
                w.writeLong(command.nowLogicalMs)
            }
            is CodenamesCommand.CancelRoundDealerUnavailable -> {
                w.writeByte(OP_CANCEL_DEALER_UNAVAILABLE)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): CodenamesCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBCN payload (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBCN magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBCN schema version: $version")
        }
        val op = r.readByte()
        val cmd: CodenamesCommand = when (op) {
            OP_ASSIGN_ROLE -> CodenamesCommand.AssignTeamRole(
                actorPlayerId = PlayerId(r.readString()),
                targetPlayerId = PlayerId(r.readString()),
                role = CodenamesTeamRole.fromWireCode(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_AUTO_ASSIGN -> CodenamesCommand.AutoAssignTeams(
                actorPlayerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_LOCK_TEAMS -> CodenamesCommand.LockTeamsToStartDeal(
                actorPlayerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_COMMIT_DEAL -> {
                val dealer = PlayerId(r.readString())
                val hasStartTeam = r.readBoolean()
                val startTeam = if (hasStartTeam) CodenamesTeam.fromWireCode(r.readString()) else null
                val wordsCount = r.readInt()
                if (wordsCount != CodenamesConstants.BOARD_SIZE) {
                    throw PayloadEnvelopeCodecException("Invalid JBCN board words count: $wordsCount")
                }
                val words = List(wordsCount) { r.readString() }
                val commitACount = r.readInt()
                if (commitACount != CodenamesConstants.BOARD_SIZE) {
                    throw PayloadEnvelopeCodecException("Invalid JBCN cardCommitments count: $commitACount")
                }
                val commitsA = List(commitACount) {
                    val h = r.readBytes()
                    if (h.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
                        throw PayloadEnvelopeCodecException("Invalid JBCN card commitment hash size: ${h.size}")
                    }
                    h
                }
                val commitBCount = r.readInt()
                if (commitBCount != 0 && commitBCount != CodenamesConstants.BOARD_SIZE) {
                    throw PayloadEnvelopeCodecException("Invalid JBCN duetSideBCardCommitments count: $commitBCount")
                }
                val commitsB = List(commitBCount) {
                    val h = r.readBytes()
                    if (h.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
                        throw PayloadEnvelopeCodecException("Invalid JBCN Side B card commitment hash size: ${h.size}")
                    }
                    h
                }
                val fullCommitHash = r.readBytes()
                if (fullCommitHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
                    throw PayloadEnvelopeCodecException("Invalid JBCN fullRevealCommitmentHash size: ${fullCommitHash.size}")
                }
                val sealedCount = r.readInt()
                if (sealedCount !in 1..CodenamesConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBCN sealed keycard count: $sealedCount")
                }
                val sealedMap = LinkedHashMap<PlayerId, ByteArray>(sealedCount)
                repeat(sealedCount) {
                    val pid = PlayerId(r.readString())
                    val ct = r.readBytes()
                    if (ct.isEmpty()) {
                        throw PayloadEnvelopeCodecException("Empty HPKE keycard ciphertext in JBCN for ${pid.value}")
                    }
                    sealedMap[pid] = ct
                }
                val dealerEnvelope = r.readBytes()
                val nowMs = r.readLong()
                CodenamesCommand.CommitCodenamesDeal(
                    dealerPlayerId = dealer,
                    startingTeam = startTeam,
                    words = words,
                    cardCommitments = commitsA,
                    duetSideBCardCommitments = commitsB,
                    fullRevealCommitmentHash = fullCommitHash,
                    sealedKeycardsByPlayer = sealedMap,
                    dealerSealedRevealEnvelope = dealerEnvelope,
                    nowLogicalMs = nowMs
                )
            }
            OP_SUBMIT_CLUE -> CodenamesCommand.SubmitClue(
                spymasterPlayerId = PlayerId(r.readString()),
                clueWordFa = r.readString(),
                count = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_CLUE_TIMER -> CodenamesCommand.ExpireClueTimer(
                expectedTurnCounter = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_TOGGLE_SUGGESTION -> CodenamesCommand.ToggleCardSuggestion(
                playerId = PlayerId(r.readString()),
                cardIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_CONFIRM_GUESS -> CodenamesCommand.ConfirmCardGuess(
                playerId = PlayerId(r.readString()),
                cardIndex = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_REVEAL_CARD -> CodenamesCommand.RevealGuessedCard(
                cardIndex = r.readInt(),
                revealedColor = CodenamesCardColor.fromWireCode(r.readString()),
                salt = r.readBytes(),
                nowLogicalMs = r.readLong()
            )
            OP_END_GUESS_TURN -> CodenamesCommand.EndGuessTurn(
                playerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_GUESS_TIMER -> CodenamesCommand.ExpireGuessTimer(
                expectedTurnCounter = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_COMMIT_FULL_REVEAL -> CodenamesCommand.CommitFullBoardReveal(
                revealPayload = CodenamesFullRevealPayloadCodec.decode(r.readBytes()),
                fullRevealSalt = r.readBytes(),
                nowLogicalMs = r.readLong()
            )
            OP_CANCEL_DEALER_UNAVAILABLE -> CodenamesCommand.CancelRoundDealerUnavailable(
                nowLogicalMs = r.readLong()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown JBCN opCode: $op")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBCN payload (${r.remaining()})")
        }
        return cmd
    }
}
