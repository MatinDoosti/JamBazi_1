package com.example.raft.model

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * کدگذار/رمزگشای باینری قطعی برای پیکربندی خوشه [RaftClusterConfig] داخل [VersionedPayloadEnvelope].
 *
 * قالب باینری (Big-Endian):
 * `[4B MAGIC='JBC1'][4B version=1][4B memberCount]`
 * سپس برای هر عضو مرتب‌شده بر اساس `nodeId.value`:
 * `[4B nodeIdUtf8Len][nodeIdUtf8Bytes][1B votingEligible (0|1)]`
 *
 * هیچ‌گونه سریال‌سازی دلخواه Java/Kotlin استفاده نمی‌شود.
 */
object ClusterConfigCodec {
    private const val MAGIC: Int = 0x4A424331 // "JBC1"
    const val SCHEMA_VERSION: Int = 1
    private const val CANONICAL_PREFIX: String = "JBC1:"

    fun encodeToEnvelope(config: RaftClusterConfig): VersionedPayloadEnvelope {
        return VersionedPayloadEnvelope(
            schemaVersion = SCHEMA_VERSION,
            contentType = VersionedPayloadEnvelope.CONTENT_TYPE_CONFIGURATION,
            payload = encodePayload(config)
        )
    }

    fun decodeFromEnvelope(envelope: VersionedPayloadEnvelope): RaftClusterConfig {
        if (envelope.contentType != VersionedPayloadEnvelope.CONTENT_TYPE_CONFIGURATION) {
            throw PayloadEnvelopeCodecException(
                "Unexpected configuration envelope contentType: ${envelope.contentType}"
            )
        }
        if (envelope.schemaVersion != SCHEMA_VERSION) {
            throw PayloadEnvelopeCodecException(
                "Unsupported configuration envelope schemaVersion: ${envelope.schemaVersion}"
            )
        }
        return decodePayload(envelope.payload)
    }

    fun encodePayload(config: RaftClusterConfig): ByteArray {
        val sortedMembers = config.members.values.sortedBy { it.nodeId.value }
        val encodedIds = sortedMembers.map { it.nodeId.value.toByteArray(Charsets.UTF_8) }
        val totalSize = 12 + encodedIds.sumOf { 4 + it.size + 1 }
        val buffer = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)
        buffer.putInt(MAGIC)
        buffer.putInt(SCHEMA_VERSION)
        buffer.putInt(sortedMembers.size)
        for (i in sortedMembers.indices) {
            val idBytes = encodedIds[i]
            buffer.putInt(idBytes.size)
            buffer.put(idBytes)
            buffer.put(if (sortedMembers[i].votingEligible) 1.toByte() else 0.toByte())
        }
        return buffer.array()
    }

    fun decodePayload(bytes: ByteArray): RaftClusterConfig {
        if (bytes.size < 12) {
            throw PayloadEnvelopeCodecException("Truncated cluster configuration payload (${bytes.size} bytes)")
        }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val magic = buffer.int
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid cluster configuration magic: 0x${magic.toString(16)}")
        }
        val version = buffer.int
        if (version != SCHEMA_VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported cluster configuration version: $version")
        }
        val memberCount = buffer.int
        if (memberCount < 1) {
            throw PayloadEnvelopeCodecException("Invalid cluster configuration memberCount: $memberCount")
        }
        val members = LinkedHashMap<RaftNodeId, ClusterMember>(memberCount)
        repeat(memberCount) {
            if (buffer.remaining() < 5) {
                throw PayloadEnvelopeCodecException("Truncated member entry in cluster configuration")
            }
            val idLen = buffer.int
            if (idLen < 1 || idLen + 1 > buffer.remaining()) {
                throw PayloadEnvelopeCodecException("Invalid member nodeId length: $idLen")
            }
            val idBytes = ByteArray(idLen)
            buffer.get(idBytes)
            val votingByte = buffer.get()
            if (votingByte != 0.toByte() && votingByte != 1.toByte()) {
                throw PayloadEnvelopeCodecException("Invalid votingEligible byte: $votingByte")
            }
            val nodeId = RaftNodeId(String(idBytes, Charsets.UTF_8))
            if (nodeId in members) {
                throw PayloadEnvelopeCodecException("Duplicate member nodeId in configuration: ${nodeId.value}")
            }
            members[nodeId] = ClusterMember(
                nodeId = nodeId,
                votingEligible = votingByte == 1.toByte()
            )
        }
        if (buffer.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Unexpected trailing bytes in cluster configuration payload (${buffer.remaining()} bytes)"
            )
        }
        return RaftClusterConfig(members)
    }

    /**
     * کدگذاری متنی قطعی برای ذخیره پیکربندی متعهدشده در `RaftSnapshotMetadata.configurationPlaceholder`
     * بدون نیاز به مهاجرت غیرضروری جدول اسنپ‌شات.
     */
    fun encodeCanonicalString(config: RaftClusterConfig): String {
        val hex = encodePayload(config).joinToString(separator = "") { byte ->
            "%02x".format(byte.toInt() and 0xFF)
        }
        return "$CANONICAL_PREFIX$hex"
    }

    fun decodeCanonicalStringOrNull(encoded: String): RaftClusterConfig? {
        if (!encoded.startsWith(CANONICAL_PREFIX)) return null
        val hex = encoded.removePrefix(CANONICAL_PREFIX)
        if (hex.isEmpty() || hex.length % 2 != 0) {
            throw PayloadEnvelopeCodecException("Corrupted canonical cluster configuration hex length")
        }
        val bytes = ByteArray(hex.length / 2) { idx ->
            val hi = Character.digit(hex[idx * 2], 16)
            val lo = Character.digit(hex[idx * 2 + 1], 16)
            if (hi < 0 || lo < 0) {
                throw PayloadEnvelopeCodecException("Invalid hex digit in canonical cluster configuration")
            }
            ((hi shl 4) or lo).toByte()
        }
        return decodePayload(bytes)
    }
}
