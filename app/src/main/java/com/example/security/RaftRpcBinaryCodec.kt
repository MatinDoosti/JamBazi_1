package com.example.security

import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftSnapshotMetadata
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException

/**
 * کدگذار باینری قطعی (`JBR1`, Big-Endian، نسخه ۱) برای تمام پیام‌های [RaftMessage]
 * جهت قرار گرفتن به‌عنوان متن ساده درون فریم رمزنگاری‌شده `JBS1` (بدون سریال‌سازی Java/Kotlin).
 */
object RaftRpcBinaryCodec {

    private val MAGIC = byteArrayOf('J'.code.toByte(), 'B'.code.toByte(), 'R'.code.toByte(), '1'.code.toByte())
    private const val FORMAT_VERSION: Int = 1

    private const val OP_PRE_VOTE_REQ: Byte = 1
    private const val OP_PRE_VOTE_RESP: Byte = 2
    private const val OP_REQ_VOTE_REQ: Byte = 3
    private const val OP_REQ_VOTE_RESP: Byte = 4
    private const val OP_APPEND_REQ: Byte = 5
    private const val OP_APPEND_RESP: Byte = 6
    private const val OP_TIMEOUT_NOW_REQ: Byte = 7
    private const val OP_TIMEOUT_NOW_RESP: Byte = 8
    private const val OP_INSTALL_SNAP_REQ: Byte = 9
    private const val OP_INSTALL_SNAP_RESP: Byte = 10

    fun encode(message: RaftMessage): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.write(MAGIC)
            out.writeShort(FORMAT_VERSION)
            when (message) {
                is RaftMessage.PreVoteRequest -> {
                    out.writeByte(OP_PRE_VOTE_REQ.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.candidateId.value)
                    out.writeLong(message.lastLogIndex)
                    out.writeLong(message.lastLogTerm)
                }
                is RaftMessage.PreVoteResponse -> {
                    out.writeByte(OP_PRE_VOTE_RESP.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.voterId.value)
                    out.writeBoolean(message.voteGranted)
                }
                is RaftMessage.RequestVoteRequest -> {
                    out.writeByte(OP_REQ_VOTE_REQ.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.candidateId.value)
                    out.writeLong(message.lastLogIndex)
                    out.writeLong(message.lastLogTerm)
                    out.writeBoolean(message.isLeadershipTransfer)
                }
                is RaftMessage.RequestVoteResponse -> {
                    out.writeByte(OP_REQ_VOTE_RESP.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.voterId.value)
                    out.writeBoolean(message.voteGranted)
                }
                is RaftMessage.AppendEntriesRequest -> {
                    out.writeByte(OP_APPEND_REQ.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.leaderId.value)
                    out.writeLong(message.prevLogIndex)
                    out.writeLong(message.prevLogTerm)
                    out.writeLong(message.leaderCommit)
                    out.writeInt(message.entries.size)
                    for (entry in message.entries) {
                        out.writeLong(entry.index)
                        out.writeLong(entry.term)
                        writeUtf8(out, entry.type.name)
                        writeNullableUtf8(out, entry.actionId?.value)
                        val envBytes = PayloadEnvelopeCodec.encode(entry.envelope)
                        out.writeInt(envBytes.size)
                        out.write(envBytes)
                    }
                }
                is RaftMessage.AppendEntriesResponse -> {
                    out.writeByte(OP_APPEND_RESP.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.followerId.value)
                    out.writeBoolean(message.success)
                    out.writeLong(message.matchIndex)
                    writeNullableLong(out, message.conflictTerm)
                    writeNullableLong(out, message.conflictIndex)
                }
                is RaftMessage.TimeoutNowRequest -> {
                    out.writeByte(OP_TIMEOUT_NOW_REQ.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.leaderId.value)
                }
                is RaftMessage.TimeoutNowResponse -> {
                    out.writeByte(OP_TIMEOUT_NOW_RESP.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.targetId.value)
                    out.writeBoolean(message.accepted)
                    writeNullableUtf8(out, message.reason)
                }
                is RaftMessage.InstallSnapshotRequest -> {
                    out.writeByte(OP_INSTALL_SNAP_REQ.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.leaderId.value)
                    out.writeLong(message.metadata.lastIncludedIndex)
                    out.writeLong(message.metadata.lastIncludedTerm)
                    writeUtf8(out, message.metadata.configurationPlaceholder)
                    out.writeLong(message.offset)
                    out.writeInt(message.data.size)
                    out.write(message.data)
                    out.writeBoolean(message.done)
                }
                is RaftMessage.InstallSnapshotResponse -> {
                    out.writeByte(OP_INSTALL_SNAP_RESP.toInt())
                    out.writeLong(message.term)
                    writeUtf8(out, message.followerId.value)
                    out.writeBoolean(message.accepted)
                    writeNullableUtf8(out, message.unsupportedReason)
                }
            }
        }
        return baos.toByteArray()
    }

    fun decode(bytes: ByteArray): RaftMessage {
        val bais = ByteArrayInputStream(bytes)
        val input = DataInputStream(bais)
        return try {
            val magic = ByteArray(4)
            input.readFully(magic)
            if (!ConstantTime.equals(magic, MAGIC)) {
                throw PayloadEnvelopeCodecException("Invalid JBR1 magic header")
            }
            val version = input.readUnsignedShort()
            if (version != FORMAT_VERSION) {
                throw PayloadEnvelopeCodecException("Unsupported JBR1 version $version")
            }
            val op = input.readByte()
            val msg: RaftMessage = when (op) {
                OP_PRE_VOTE_REQ -> RaftMessage.PreVoteRequest(
                    term = input.readLong(),
                    candidateId = RaftNodeId(readUtf8(input)),
                    lastLogIndex = input.readLong(),
                    lastLogTerm = input.readLong()
                )
                OP_PRE_VOTE_RESP -> RaftMessage.PreVoteResponse(
                    term = input.readLong(),
                    voterId = RaftNodeId(readUtf8(input)),
                    voteGranted = input.readBoolean()
                )
                OP_REQ_VOTE_REQ -> RaftMessage.RequestVoteRequest(
                    term = input.readLong(),
                    candidateId = RaftNodeId(readUtf8(input)),
                    lastLogIndex = input.readLong(),
                    lastLogTerm = input.readLong(),
                    isLeadershipTransfer = input.readBoolean()
                )
                OP_REQ_VOTE_RESP -> RaftMessage.RequestVoteResponse(
                    term = input.readLong(),
                    voterId = RaftNodeId(readUtf8(input)),
                    voteGranted = input.readBoolean()
                )
                OP_APPEND_REQ -> {
                    val term = input.readLong()
                    val leaderId = RaftNodeId(readUtf8(input))
                    val prevIdx = input.readLong()
                    val prevTerm = input.readLong()
                    val leaderCommit = input.readLong()
                    val count = input.readInt()
                    if (count < 0 || count > 10_000) {
                        throw PayloadEnvelopeCodecException("Invalid AppendEntries entry count $count")
                    }
                    val entries = ArrayList<RaftLogEntry>(count)
                    repeat(count) {
                        val idx = input.readLong()
                        val eTerm = input.readLong()
                        val type = RaftLogEntryType.valueOf(readUtf8(input))
                        val actionId = readNullableUtf8(input)?.let(::ActionId)
                        val envLen = input.readInt()
                        if (envLen < 0 || envLen > bais.available()) {
                            throw PayloadEnvelopeCodecException("Invalid entry envelope length $envLen")
                        }
                        val envBytes = ByteArray(envLen)
                        input.readFully(envBytes)
                        entries += RaftLogEntry(
                            index = idx,
                            term = eTerm,
                            type = type,
                            actionId = actionId,
                            envelope = PayloadEnvelopeCodec.decode(envBytes)
                        )
                    }
                    RaftMessage.AppendEntriesRequest(
                        term = term,
                        leaderId = leaderId,
                        prevLogIndex = prevIdx,
                        prevLogTerm = prevTerm,
                        entries = entries,
                        leaderCommit = leaderCommit
                    )
                }
                OP_APPEND_RESP -> RaftMessage.AppendEntriesResponse(
                    term = input.readLong(),
                    followerId = RaftNodeId(readUtf8(input)),
                    success = input.readBoolean(),
                    matchIndex = input.readLong(),
                    conflictTerm = readNullableLong(input),
                    conflictIndex = readNullableLong(input)
                )
                OP_TIMEOUT_NOW_REQ -> RaftMessage.TimeoutNowRequest(
                    term = input.readLong(),
                    leaderId = RaftNodeId(readUtf8(input))
                )
                OP_TIMEOUT_NOW_RESP -> RaftMessage.TimeoutNowResponse(
                    term = input.readLong(),
                    targetId = RaftNodeId(readUtf8(input)),
                    accepted = input.readBoolean(),
                    reason = readNullableUtf8(input)
                )
                OP_INSTALL_SNAP_REQ -> {
                    val term = input.readLong()
                    val leaderId = RaftNodeId(readUtf8(input))
                    val meta = RaftSnapshotMetadata(
                        lastIncludedIndex = input.readLong(),
                        lastIncludedTerm = input.readLong(),
                        configurationPlaceholder = readUtf8(input)
                    )
                    val offset = input.readLong()
                    val dataLen = input.readInt()
                    if (dataLen < 0 || dataLen > bais.available()) {
                        throw PayloadEnvelopeCodecException("Invalid snapshot data length $dataLen")
                    }
                    val data = ByteArray(dataLen)
                    input.readFully(data)
                    val done = input.readBoolean()
                    RaftMessage.InstallSnapshotRequest(
                        term = term,
                        leaderId = leaderId,
                        metadata = meta,
                        offset = offset,
                        data = data,
                        done = done
                    )
                }
                OP_INSTALL_SNAP_RESP -> RaftMessage.InstallSnapshotResponse(
                    term = input.readLong(),
                    followerId = RaftNodeId(readUtf8(input)),
                    accepted = input.readBoolean(),
                    unsupportedReason = readNullableUtf8(input)
                )
                else -> throw PayloadEnvelopeCodecException("Unknown JBR1 opcode $op")
            }
            if (bais.available() != 0) {
                throw PayloadEnvelopeCodecException("Trailing bytes (${bais.available()}) in JBR1 payload")
            }
            msg
        } catch (e: PayloadEnvelopeCodecException) {
            throw e
        } catch (_: EOFException) {
            throw PayloadEnvelopeCodecException("Truncated JBR1 payload")
        } catch (e: IllegalArgumentException) {
            throw PayloadEnvelopeCodecException("Malformed JBR1 field: ${e.message}")
        }
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun writeNullableUtf8(out: DataOutputStream, value: String?) {
        if (value == null) {
            out.writeBoolean(false)
        } else {
            out.writeBoolean(true)
            writeUtf8(out, value)
        }
    }

    private fun writeNullableLong(out: DataOutputStream, value: Long?) {
        if (value == null) {
            out.writeBoolean(false)
        } else {
            out.writeBoolean(true)
            out.writeLong(value)
        }
    }

    private fun readUtf8(input: DataInputStream): String {
        val len = input.readInt()
        if (len < 0 || len > SecurityConstants.MAX_FRAME_SIZE_BYTES) {
            throw PayloadEnvelopeCodecException("Invalid UTF-8 length $len")
        }
        val buf = ByteArray(len)
        input.readFully(buf)
        return String(buf, Charsets.UTF_8)
    }

    private fun readNullableUtf8(input: DataInputStream): String? =
        if (input.readBoolean()) readUtf8(input) else null

    private fun readNullableLong(input: DataInputStream): Long? =
        if (input.readBoolean()) input.readLong() else null
}
