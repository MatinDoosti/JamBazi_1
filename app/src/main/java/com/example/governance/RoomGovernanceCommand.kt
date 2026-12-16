package com.example.governance

import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.RaftNodeId
import com.example.raft.model.VersionedPayloadEnvelope
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * فرمان‌های قطعی و تکرارشونده حاکمیت اتاق که صرفاً از طریق لاگ Raft تعهد و اجرا می‌شوند.
 */
sealed interface RoomGovernanceCommand {

    data class CreateRoom(
        val roomId: RoomId,
        val mode: RoomGovernanceMode,
        val creatorPlayerId: PlayerId,
        val creatorNodeId: RaftNodeId,
        val creatorDisplayName: String,
        val settings: LobbySettings
    ) : RoomGovernanceCommand

    data class JoinRoom(
        val playerId: PlayerId,
        val nodeId: RaftNodeId,
        val displayName: String
    ) : RoomGovernanceCommand

    data class ReconnectPlayer(
        val playerId: PlayerId,
        val nodeId: RaftNodeId,
        val displayName: String
    ) : RoomGovernanceCommand

    data class LeaveRoom(
        val playerId: PlayerId
    ) : RoomGovernanceCommand

    data class MarkPlayerDisconnected(
        val playerId: PlayerId,
        val permanentDeparture: Boolean
    ) : RoomGovernanceCommand

    data class KickPlayer(
        val actorPlayerId: PlayerId,
        val targetPlayerId: PlayerId
    ) : RoomGovernanceCommand

    data class UpdateLobbySettings(
        val actorPlayerId: PlayerId,
        val newSettings: LobbySettings
    ) : RoomGovernanceCommand

    data class SetPlayerReady(
        val playerId: PlayerId,
        val ready: Boolean
    ) : RoomGovernanceCommand

    data class StartMatch(
        val actorPlayerId: PlayerId
    ) : RoomGovernanceCommand

    data class TransferHumanHost(
        val actorPlayerId: PlayerId,
        val targetPlayerId: PlayerId
    ) : RoomGovernanceCommand

    data class ProposeEarlyTermination(
        val proposerPlayerId: PlayerId,
        val voteId: String,
        val nowLogicalMs: Long
    ) : RoomGovernanceCommand

    data class CastEarlyTerminationVote(
        val voterPlayerId: PlayerId,
        val voteId: String,
        val approve: Boolean,
        val nowLogicalMs: Long
    ) : RoomGovernanceCommand

    data class ResolveEarlyTerminationTimeout(
        val voteId: String,
        val nowLogicalMs: Long
    ) : RoomGovernanceCommand

    data class CompleteMatch(
        val gameId: String
    ) : RoomGovernanceCommand
}

/**
 * کدگذار/رمزگشای باینری صریح و قطعی برای فرمان‌های حاکمیت اتاق داخل [VersionedPayloadEnvelope].
 *
 * قالب باینری (Big-Endian):
 * `[4B MAGIC='JBG1'][4B version=1][1B opcode][command fields...]`
 * بدون هرگونه سریال‌سازی دلخواه Java/Kotlin.
 */
object RoomGovernanceCodec {
    private const val MAGIC: Int = 0x4A424731 // "JBG1"
    const val SCHEMA_VERSION: Int = 1

    private const val OP_CREATE_ROOM: Byte = 1
    private const val OP_JOIN_ROOM: Byte = 2
    private const val OP_RECONNECT_PLAYER: Byte = 3
    private const val OP_LEAVE_ROOM: Byte = 4
    private const val OP_MARK_DISCONNECTED: Byte = 5
    private const val OP_KICK_PLAYER: Byte = 6
    private const val OP_UPDATE_LOBBY_SETTINGS: Byte = 7
    private const val OP_SET_PLAYER_READY: Byte = 8
    private const val OP_START_MATCH: Byte = 9
    private const val OP_TRANSFER_HUMAN_HOST: Byte = 10
    private const val OP_PROPOSE_EARLY_TERMINATION: Byte = 11
    private const val OP_CAST_EARLY_TERMINATION_VOTE: Byte = 12
    private const val OP_RESOLVE_EARLY_TERMINATION_TIMEOUT: Byte = 13
    private const val OP_COMPLETE_MATCH: Byte = 14

    fun encodeToEnvelope(command: RoomGovernanceCommand): VersionedPayloadEnvelope {
        return VersionedPayloadEnvelope(
            schemaVersion = SCHEMA_VERSION,
            contentType = VersionedPayloadEnvelope.CONTENT_TYPE_GOVERNANCE_COMMAND,
            payload = encodePayload(command)
        )
    }

    fun decodeFromEnvelope(envelope: VersionedPayloadEnvelope): RoomGovernanceCommand {
        if (envelope.contentType != VersionedPayloadEnvelope.CONTENT_TYPE_GOVERNANCE_COMMAND) {
            throw PayloadEnvelopeCodecException(
                "Unexpected governance envelope contentType: ${envelope.contentType}"
            )
        }
        if (envelope.schemaVersion != SCHEMA_VERSION) {
            throw PayloadEnvelopeCodecException(
                "Unsupported governance envelope schemaVersion: ${envelope.schemaVersion}"
            )
        }
        return decodePayload(envelope.payload)
    }

    fun encodePayload(command: RoomGovernanceCommand): ByteArray {
        val out = BinaryWriter()
        out.writeInt(MAGIC)
        out.writeInt(SCHEMA_VERSION)
        when (command) {
            is RoomGovernanceCommand.CreateRoom -> {
                out.writeByte(OP_CREATE_ROOM)
                out.writeString(command.roomId.value)
                out.writeByte(if (command.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) 0 else 1)
                out.writeString(command.creatorPlayerId.value)
                out.writeString(command.creatorNodeId.value)
                out.writeString(command.creatorDisplayName)
                writeLobbySettings(out, command.settings)
            }
            is RoomGovernanceCommand.JoinRoom -> {
                out.writeByte(OP_JOIN_ROOM)
                out.writeString(command.playerId.value)
                out.writeString(command.nodeId.value)
                out.writeString(command.displayName)
            }
            is RoomGovernanceCommand.ReconnectPlayer -> {
                out.writeByte(OP_RECONNECT_PLAYER)
                out.writeString(command.playerId.value)
                out.writeString(command.nodeId.value)
                out.writeString(command.displayName)
            }
            is RoomGovernanceCommand.LeaveRoom -> {
                out.writeByte(OP_LEAVE_ROOM)
                out.writeString(command.playerId.value)
            }
            is RoomGovernanceCommand.MarkPlayerDisconnected -> {
                out.writeByte(OP_MARK_DISCONNECTED)
                out.writeString(command.playerId.value)
                out.writeBoolean(command.permanentDeparture)
            }
            is RoomGovernanceCommand.KickPlayer -> {
                out.writeByte(OP_KICK_PLAYER)
                out.writeString(command.actorPlayerId.value)
                out.writeString(command.targetPlayerId.value)
            }
            is RoomGovernanceCommand.UpdateLobbySettings -> {
                out.writeByte(OP_UPDATE_LOBBY_SETTINGS)
                out.writeString(command.actorPlayerId.value)
                writeLobbySettings(out, command.newSettings)
            }
            is RoomGovernanceCommand.SetPlayerReady -> {
                out.writeByte(OP_SET_PLAYER_READY)
                out.writeString(command.playerId.value)
                out.writeBoolean(command.ready)
            }
            is RoomGovernanceCommand.StartMatch -> {
                out.writeByte(OP_START_MATCH)
                out.writeString(command.actorPlayerId.value)
            }
            is RoomGovernanceCommand.TransferHumanHost -> {
                out.writeByte(OP_TRANSFER_HUMAN_HOST)
                out.writeString(command.actorPlayerId.value)
                out.writeString(command.targetPlayerId.value)
            }
            is RoomGovernanceCommand.ProposeEarlyTermination -> {
                out.writeByte(OP_PROPOSE_EARLY_TERMINATION)
                out.writeString(command.proposerPlayerId.value)
                out.writeString(command.voteId)
                out.writeLong(command.nowLogicalMs)
            }
            is RoomGovernanceCommand.CastEarlyTerminationVote -> {
                out.writeByte(OP_CAST_EARLY_TERMINATION_VOTE)
                out.writeString(command.voterPlayerId.value)
                out.writeString(command.voteId)
                out.writeBoolean(command.approve)
                out.writeLong(command.nowLogicalMs)
            }
            is RoomGovernanceCommand.ResolveEarlyTerminationTimeout -> {
                out.writeByte(OP_RESOLVE_EARLY_TERMINATION_TIMEOUT)
                out.writeString(command.voteId)
                out.writeLong(command.nowLogicalMs)
            }
            is RoomGovernanceCommand.CompleteMatch -> {
                out.writeByte(OP_COMPLETE_MATCH)
                out.writeString(command.gameId)
            }
        }
        return out.toByteArray()
    }

    fun decodePayload(bytes: ByteArray): RoomGovernanceCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated governance payload (${bytes.size} bytes)")
        }
        val reader = BinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid governance payload magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != SCHEMA_VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported governance payload version: $version")
        }
        val opcode = reader.readByte()
        val command: RoomGovernanceCommand = when (opcode) {
            OP_CREATE_ROOM -> {
                val roomId = RoomId(reader.readString())
                val modeByte = reader.readByte()
                val mode = when (modeByte) {
                    0.toByte() -> RoomGovernanceMode.HOSTLESS_READY_LOCK
                    1.toByte() -> RoomGovernanceMode.PLAYER_HOST
                    else -> throw PayloadEnvelopeCodecException("Invalid RoomGovernanceMode byte: $modeByte")
                }
                val creatorPlayerId = PlayerId(reader.readString())
                val creatorNodeId = RaftNodeId(reader.readString())
                val creatorDisplayName = reader.readString()
                val settings = readLobbySettings(reader)
                RoomGovernanceCommand.CreateRoom(
                    roomId = roomId,
                    mode = mode,
                    creatorPlayerId = creatorPlayerId,
                    creatorNodeId = creatorNodeId,
                    creatorDisplayName = creatorDisplayName,
                    settings = settings
                )
            }
            OP_JOIN_ROOM -> RoomGovernanceCommand.JoinRoom(
                playerId = PlayerId(reader.readString()),
                nodeId = RaftNodeId(reader.readString()),
                displayName = reader.readString()
            )
            OP_RECONNECT_PLAYER -> RoomGovernanceCommand.ReconnectPlayer(
                playerId = PlayerId(reader.readString()),
                nodeId = RaftNodeId(reader.readString()),
                displayName = reader.readString()
            )
            OP_LEAVE_ROOM -> RoomGovernanceCommand.LeaveRoom(
                playerId = PlayerId(reader.readString())
            )
            OP_MARK_DISCONNECTED -> RoomGovernanceCommand.MarkPlayerDisconnected(
                playerId = PlayerId(reader.readString()),
                permanentDeparture = reader.readBoolean()
            )
            OP_KICK_PLAYER -> RoomGovernanceCommand.KickPlayer(
                actorPlayerId = PlayerId(reader.readString()),
                targetPlayerId = PlayerId(reader.readString())
            )
            OP_UPDATE_LOBBY_SETTINGS -> RoomGovernanceCommand.UpdateLobbySettings(
                actorPlayerId = PlayerId(reader.readString()),
                newSettings = readLobbySettings(reader)
            )
            OP_SET_PLAYER_READY -> RoomGovernanceCommand.SetPlayerReady(
                playerId = PlayerId(reader.readString()),
                ready = reader.readBoolean()
            )
            OP_START_MATCH -> RoomGovernanceCommand.StartMatch(
                actorPlayerId = PlayerId(reader.readString())
            )
            OP_TRANSFER_HUMAN_HOST -> RoomGovernanceCommand.TransferHumanHost(
                actorPlayerId = PlayerId(reader.readString()),
                targetPlayerId = PlayerId(reader.readString())
            )
            OP_PROPOSE_EARLY_TERMINATION -> RoomGovernanceCommand.ProposeEarlyTermination(
                proposerPlayerId = PlayerId(reader.readString()),
                voteId = reader.readString(),
                nowLogicalMs = reader.readLong()
            )
            OP_CAST_EARLY_TERMINATION_VOTE -> RoomGovernanceCommand.CastEarlyTerminationVote(
                voterPlayerId = PlayerId(reader.readString()),
                voteId = reader.readString(),
                approve = reader.readBoolean(),
                nowLogicalMs = reader.readLong()
            )
            OP_RESOLVE_EARLY_TERMINATION_TIMEOUT -> RoomGovernanceCommand.ResolveEarlyTerminationTimeout(
                voteId = reader.readString(),
                nowLogicalMs = reader.readLong()
            )
            OP_COMPLETE_MATCH -> RoomGovernanceCommand.CompleteMatch(
                gameId = reader.readString()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown governance command opcode: $opcode")
        }
        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Unexpected trailing bytes in governance payload (${reader.remaining()} bytes)"
            )
        }
        return command
    }

    private fun writeLobbySettings(out: BinaryWriter, settings: LobbySettings) {
        out.writeString(settings.selectedGameId)
        out.writeInt(settings.maxPlayers)
        out.writeInt(settings.minPlayersToStart)
        val sortedEntries = settings.customOptions.entries.sortedBy { it.key }
        out.writeInt(sortedEntries.size)
        for ((k, v) in sortedEntries) {
            out.writeString(k)
            out.writeString(v)
        }
    }

    private fun readLobbySettings(reader: BinaryReader): LobbySettings {
        val selectedGameId = reader.readString()
        val maxPlayers = reader.readInt()
        val minPlayersToStart = reader.readInt()
        val optionCount = reader.readInt()
        if (optionCount < 0) {
            throw PayloadEnvelopeCodecException("Negative customOptions count: $optionCount")
        }
        val options = LinkedHashMap<String, String>(optionCount)
        repeat(optionCount) {
            val k = reader.readString()
            val v = reader.readString()
            options[k] = v
        }
        return LobbySettings(
            selectedGameId = selectedGameId,
            maxPlayers = maxPlayers,
            minPlayersToStart = minPlayersToStart,
            customOptions = options
        )
    }

    private class BinaryWriter {
        private val stream = ByteArrayOutputStream()
        private val scratch = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN)

        fun writeByte(value: Byte) {
            stream.write(value.toInt() and 0xFF)
        }

        fun writeBoolean(value: Boolean) {
            writeByte(if (value) 1.toByte() else 0.toByte())
        }

        fun writeInt(value: Int) {
            scratch.clear()
            scratch.putInt(value)
            stream.write(scratch.array(), 0, 4)
        }

        fun writeLong(value: Long) {
            scratch.clear()
            scratch.putLong(value)
            stream.write(scratch.array(), 0, 8)
        }

        fun writeString(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            writeInt(bytes.size)
            stream.write(bytes)
        }

        fun toByteArray(): ByteArray = stream.toByteArray()
    }

    private class BinaryReader(bytes: ByteArray) {
        private val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)

        fun hasRemaining(): Boolean = buffer.hasRemaining()
        fun remaining(): Int = buffer.remaining()

        fun readByte(): Byte {
            if (buffer.remaining() < 1) {
                throw PayloadEnvelopeCodecException("Unexpected EOF reading byte")
            }
            return buffer.get()
        }

        fun readBoolean(): Boolean {
            return when (val b = readByte()) {
                0.toByte() -> false
                1.toByte() -> true
                else -> throw PayloadEnvelopeCodecException("Invalid boolean byte: $b")
            }
        }

        fun readInt(): Int {
            if (buffer.remaining() < 4) {
                throw PayloadEnvelopeCodecException("Unexpected EOF reading int")
            }
            return buffer.int
        }

        fun readLong(): Long {
            if (buffer.remaining() < 8) {
                throw PayloadEnvelopeCodecException("Unexpected EOF reading long")
            }
            return buffer.long
        }

        fun readString(): String {
            val len = readInt()
            if (len < 0 || len > buffer.remaining()) {
                throw PayloadEnvelopeCodecException("Invalid UTF-8 string length: $len")
            }
            val bytes = ByteArray(len)
            buffer.get(bytes)
            return String(bytes, Charsets.UTF_8)
        }
    }
}
