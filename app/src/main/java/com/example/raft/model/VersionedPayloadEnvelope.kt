package com.example.raft.model

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * پاکت نسخه‌بندی‌شده و صریح برای محموله مدخل‌های لاگ Raft.
 * از سریال‌سازی دلخواه اشیای Kotlin/Java به‌عنوان قالب سیمی/ذخیره‌سازی استفاده نمی‌شود.
 */
data class VersionedPayloadEnvelope(
    val schemaVersion: Int,
    val contentType: String,
    val payload: ByteArray
) {
    init {
        require(schemaVersion >= 1) { "Envelope schemaVersion must be >= 1" }
        require(contentType.isNotBlank()) { "Envelope contentType must not be blank" }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VersionedPayloadEnvelope) return false
        return schemaVersion == other.schemaVersion &&
            contentType == other.contentType &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = schemaVersion
        result = 31 * result + contentType.hashCode()
        result = 31 * result + payload.contentHashCode()
        return result
    }

    companion object {
        const val CONTENT_TYPE_NO_OP: String = "raft/no-op"
        const val CONTENT_TYPE_TEXT_COMMAND: String = "raft/command-utf8"
        const val CONTENT_TYPE_CONFIGURATION: String = "raft/cluster-config"
        const val CONTENT_TYPE_GOVERNANCE_COMMAND: String = "jambazi/governance-cmd"
        const val CONTENT_TYPE_GAME_COMMAND: String = "jambazi/game-cmd"

        fun noOp(): VersionedPayloadEnvelope = VersionedPayloadEnvelope(
            schemaVersion = 1,
            contentType = CONTENT_TYPE_NO_OP,
            payload = ByteArray(0)
        )

        fun utf8Command(
            commandText: String,
            schemaVersion: Int = 1,
            contentType: String = CONTENT_TYPE_TEXT_COMMAND
        ): VersionedPayloadEnvelope = VersionedPayloadEnvelope(
            schemaVersion = schemaVersion,
            contentType = contentType,
            payload = commandText.toByteArray(Charsets.UTF_8)
        )
    }
}

/**
 * خطای صریح رمزگشایی پاکت باینری (جادوی نامعتبر، نسخه ناشناخته یا بایت ناقص/مخدوش).
 */
class PayloadEnvelopeCodecException(
    message: String,
    cause: Throwable? = null
) : IllegalArgumentException(message, cause)

/**
 * کدگذار/رمزگشای باینری صریح و قطعی برای [VersionedPayloadEnvelope].
 * قالب باینری (Big-Endian):
 * `[4B MAGIC='JBE1'][4B schemaVersion][4B contentTypeLen][contentType UTF-8][4B payloadLen][payload]`
 */
object PayloadEnvelopeCodec {
    private const val MAGIC: Int = 0x4A424531 // "JBE1"
    const val MIN_SUPPORTED_SCHEMA_VERSION: Int = 1
    const val MAX_SUPPORTED_SCHEMA_VERSION: Int = 2

    fun encode(envelope: VersionedPayloadEnvelope): ByteArray {
        if (envelope.schemaVersion !in MIN_SUPPORTED_SCHEMA_VERSION..MAX_SUPPORTED_SCHEMA_VERSION) {
            throw PayloadEnvelopeCodecException(
                "Unsupported envelope schemaVersion for encoding: ${envelope.schemaVersion}"
            )
        }
        val contentTypeBytes = envelope.contentType.toByteArray(Charsets.UTF_8)
        val totalSize = 4 + 4 + 4 + contentTypeBytes.size + 4 + envelope.payload.size
        val buffer = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)
        buffer.putInt(MAGIC)
        buffer.putInt(envelope.schemaVersion)
        buffer.putInt(contentTypeBytes.size)
        buffer.put(contentTypeBytes)
        buffer.putInt(envelope.payload.size)
        buffer.put(envelope.payload)
        return buffer.array()
    }

    fun decodeResult(bytes: ByteArray): Result<VersionedPayloadEnvelope> = runCatching {
        decode(bytes)
    }

    fun decode(bytes: ByteArray): VersionedPayloadEnvelope {
        if (bytes.size < 16) {
            throw PayloadEnvelopeCodecException("Encoded envelope is truncated (${bytes.size} bytes)")
        }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val magic = buffer.int
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid payload envelope magic header: 0x${magic.toString(16)}")
        }
        val schemaVersion = buffer.int
        if (schemaVersion !in MIN_SUPPORTED_SCHEMA_VERSION..MAX_SUPPORTED_SCHEMA_VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported payload envelope schemaVersion: $schemaVersion")
        }
        val contentTypeLen = buffer.int
        if (contentTypeLen < 1 || contentTypeLen > buffer.remaining()) {
            throw PayloadEnvelopeCodecException("Invalid contentType length: $contentTypeLen")
        }
        val contentTypeBytes = ByteArray(contentTypeLen)
        buffer.get(contentTypeBytes)
        if (buffer.remaining() < 4) {
            throw PayloadEnvelopeCodecException("Missing payload length")
        }
        val payloadLen = buffer.int
        if (payloadLen < 0 || payloadLen != buffer.remaining()) {
            throw PayloadEnvelopeCodecException(
                "Invalid payload length: $payloadLen (remaining=${buffer.remaining()})"
            )
        }
        val payload = ByteArray(payloadLen)
        buffer.get(payload)
        val contentType = String(contentTypeBytes, Charsets.UTF_8)
        if (contentType.isBlank()) {
            throw PayloadEnvelopeCodecException("Envelope contentType must not be blank")
        }
        return VersionedPayloadEnvelope(
            schemaVersion = schemaVersion,
            contentType = contentType,
            payload = payload
        )
    }
}
