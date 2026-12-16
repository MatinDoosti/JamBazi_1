package com.example.transport

import com.example.governance.RoomId
import com.example.security.HandshakeMessage
import com.example.security.IdentityKeyAlgorithm
import com.example.security.PeerId
import com.example.security.PeerPublicIdentity
import com.example.security.SecurityConstants
import com.example.security.SessionId
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * خطای صریح فریم‌بندی باینری روی جریان‌های TCP / Bluetooth RFCOMM (ضد OOM و ضد DoS).
 */
class FrameStreamException(
    val kind: Kind,
    message: String
) : IOException(message) {
    enum class Kind {
        INVALID_MAGIC,
        NON_POSITIVE_LENGTH,
        OVERSIZED_FRAME,
        TRUNCATED_STREAM
    }
}

/**
 * فریم‌بندی طول‌پیشوندی صریح و Big-Endian برای تمام سوکت‌های جریانی (TCP LAN / Hotspot / Bluetooth RFCOMM).
 *
 * قالب روی سیم:
 * `[4B MAGIC='JBFW'][4B payloadLen][payloadBytes]`
 *
 * بررسی سقف طول (`MAX_WIRE_FRAME_BYTES`) **پیش از** تخصیص حافظه انجام می‌شود تا مهاجم
 * نتواند با ارسال طول جعلی (مثلاً ۵۰۰ مگابایت) باعث `OutOfMemoryError` شود.
 */
object LengthPrefixedFrameStream {
    private const val WIRE_MAGIC: Int = 0x4A424657 // "JBFW"

    /**
     * سقف مجاز فریم روی سیم: کمی بیشتر از `SecurityConstants.MAX_FRAME_SIZE_BYTES` (1 MiB)
     * برای جای‌گیری سرایند `TransportWirePacket` به همراه فریم کامل `JBS1`.
     */
    const val MAX_WIRE_FRAME_BYTES: Int = SecurityConstants.MAX_FRAME_SIZE_BYTES + 1_024

    fun writeFrame(output: OutputStream, payload: ByteArray) {
        if (payload.isEmpty()) {
            throw FrameStreamException(
                FrameStreamException.Kind.NON_POSITIVE_LENGTH,
                "Cannot write empty wire frame"
            )
        }
        if (payload.size > MAX_WIRE_FRAME_BYTES) {
            throw FrameStreamException(
                FrameStreamException.Kind.OVERSIZED_FRAME,
                "Outbound wire frame size ${payload.size} exceeds max $MAX_WIRE_FRAME_BYTES"
            )
        }
        val out = DataOutputStream(output)
        out.writeInt(WIRE_MAGIC)
        out.writeInt(payload.size)
        out.write(payload)
        out.flush()
    }

    /**
     * خواندن یک فریم کامل از جریان.
     * در صورت بسته شدن تمیز جریان دقیقاً در مرز فریم، مقدار `null` برمی‌گرداند.
     * در صورت جادوی نامعتبر، طول خارج از سقف یا قطع ناگهانی وسط فریم، [FrameStreamException] پرتاب می‌کند.
     */
    fun readFrameOrNull(input: InputStream, maxFrameBytes: Int = MAX_WIRE_FRAME_BYTES): ByteArray? {
        require(maxFrameBytes in 1..MAX_WIRE_FRAME_BYTES) { "Invalid maxFrameBytes: $maxFrameBytes" }
        val firstByte = input.read()
        if (firstByte == -1) {
            return null // Clean EOF at frame boundary
        }
        val headerRest = ByteArray(7)
        readFullyOrThrow(input, headerRest)

        val magic = ((firstByte and 0xFF) shl 24) or
            ((headerRest[0].toInt() and 0xFF) shl 16) or
            ((headerRest[1].toInt() and 0xFF) shl 8) or
            (headerRest[2].toInt() and 0xFF)
        if (magic != WIRE_MAGIC) {
            throw FrameStreamException(
                FrameStreamException.Kind.INVALID_MAGIC,
                "Invalid wire frame magic: 0x${magic.toString(16)}"
            )
        }

        val length = ((headerRest[3].toInt() and 0xFF) shl 24) or
            ((headerRest[4].toInt() and 0xFF) shl 16) or
            ((headerRest[5].toInt() and 0xFF) shl 8) or
            (headerRest[6].toInt() and 0xFF)
        if (length <= 0) {
            throw FrameStreamException(
                FrameStreamException.Kind.NON_POSITIVE_LENGTH,
                "Non-positive wire frame length: $length"
            )
        }
        if (length > maxFrameBytes) {
            throw FrameStreamException(
                FrameStreamException.Kind.OVERSIZED_FRAME,
                "Inbound wire frame length $length exceeds max $maxFrameBytes"
            )
        }

        val payload = ByteArray(length)
        readFullyOrThrow(input, payload)
        return payload
    }

    private fun readFullyOrThrow(input: InputStream, dest: ByteArray) {
        var offset = 0
        while (offset < dest.size) {
            val read = input.read(dest, offset, dest.size - offset)
            if (read == -1) {
                throw FrameStreamException(
                    FrameStreamException.Kind.TRUNCATED_STREAM,
                    "Unexpected EOF while reading frame ($offset/${dest.size} bytes)"
                )
            }
            offset += read
        }
    }
}

/**
 * بسته مالتی‌پلکس‌شده روی لایه انتقال (`JBTW`, نسخه ۱).
 *
 * **ناوردای امنیتی ساختاری:** هیچ نوع بسته‌ای برای پیام متن‌ساده Raft، حاکمیت یا بازی وجود ندارد!
 * صرفاً پیام‌های دست‌دادن احراز هویت متقابل (فاز ۵)، فریم‌های رمزنگاری‌شده `JBS1` و keepalive خالی مجازند.
 */
sealed interface TransportWirePacket {
    data class HandshakeClientHello(val message: HandshakeMessage.ClientHello) : TransportWirePacket
    data class HandshakeServerHello(val message: HandshakeMessage.ServerHello) : TransportWirePacket
    data class HandshakeClientFinish(val message: HandshakeMessage.ClientFinish) : TransportWirePacket
    data class EncryptedJbs1Frame(val jbs1Bytes: ByteArray) : TransportWirePacket {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is EncryptedJbs1Frame) return false
            return jbs1Bytes.contentEquals(other.jbs1Bytes)
        }

        override fun hashCode(): Int = jbs1Bytes.contentHashCode()
    }
    data object KeepAlive : TransportWirePacket
}

object TransportWirePacketCodec {
    private const val MAGIC: Int = 0x4A425457 // "JBTW"
    private const val VERSION: Int = 1

    private const val TYPE_CLIENT_HELLO: Byte = 1
    private const val TYPE_SERVER_HELLO: Byte = 2
    private const val TYPE_CLIENT_FINISH: Byte = 3
    private const val TYPE_ENCRYPTED_JBS1: Byte = 4
    private const val TYPE_KEEPALIVE: Byte = 5

    private const val MAX_BLOB_BYTES = 4_096

    fun encode(packet: TransportWirePacket): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(MAGIC)
            out.writeShort(VERSION)
            when (packet) {
                is TransportWirePacket.HandshakeClientHello -> {
                    val m = packet.message
                    out.writeByte(TYPE_CLIENT_HELLO.toInt())
                    out.writeShort(m.protocolVersion)
                    writeUtf8(out, m.roomId.value)
                    writeUtf8(out, m.sessionId.value)
                    writeIdentity(out, m.initiatorIdentity)
                    writeBytes(out, m.initiatorEphemeralPublicKey)
                    writeBytes(out, m.initiatorNonce)
                }
                is TransportWirePacket.HandshakeServerHello -> {
                    val m = packet.message
                    out.writeByte(TYPE_SERVER_HELLO.toInt())
                    out.writeShort(m.protocolVersion)
                    writeUtf8(out, m.roomId.value)
                    writeUtf8(out, m.sessionId.value)
                    writeIdentity(out, m.responderIdentity)
                    writeBytes(out, m.responderEphemeralPublicKey)
                    writeBytes(out, m.responderNonce)
                    writeBytes(out, m.responderSignature)
                }
                is TransportWirePacket.HandshakeClientFinish -> {
                    val m = packet.message
                    out.writeByte(TYPE_CLIENT_FINISH.toInt())
                    out.writeShort(m.protocolVersion)
                    writeUtf8(out, m.roomId.value)
                    writeUtf8(out, m.sessionId.value)
                    writeBytes(out, m.initiatorSignature)
                }
                is TransportWirePacket.EncryptedJbs1Frame -> {
                    out.writeByte(TYPE_ENCRYPTED_JBS1.toInt())
                    out.writeInt(packet.jbs1Bytes.size)
                    out.write(packet.jbs1Bytes)
                }
                TransportWirePacket.KeepAlive -> {
                    out.writeByte(TYPE_KEEPALIVE.toInt())
                }
            }
        }
        return baos.toByteArray()
    }

    fun decode(bytes: ByteArray): Result<TransportWirePacket> = runCatching {
        if (bytes.size < 7) {
            throw IllegalArgumentException("Truncated JBTW packet (${bytes.size} bytes)")
        }
        val bais = ByteArrayInputStream(bytes)
        val input = DataInputStream(bais)
        val magic = input.readInt()
        if (magic != MAGIC) {
            throw IllegalArgumentException("Invalid JBTW magic: 0x${magic.toString(16)}")
        }
        val version = input.readUnsignedShort()
        if (version != VERSION) {
            throw IllegalArgumentException("Unsupported JBTW version: $version")
        }
        val packetType = input.readByte()
        val packet: TransportWirePacket = when (packetType) {
            TYPE_CLIENT_HELLO -> {
                val protoVer = input.readUnsignedShort()
                val roomId = RoomId(readBoundedUtf8(input))
                val sessionId = SessionId(readBoundedUtf8(input))
                val identity = readIdentity(input)
                val ephPub = readBoundedBytes(input, MAX_BLOB_BYTES)
                val nonce = readBoundedBytes(input, MAX_BLOB_BYTES)
                TransportWirePacket.HandshakeClientHello(
                    HandshakeMessage.ClientHello(
                        protocolVersion = protoVer,
                        roomId = roomId,
                        sessionId = sessionId,
                        initiatorIdentity = identity,
                        initiatorEphemeralPublicKey = ephPub,
                        initiatorNonce = nonce
                    )
                )
            }
            TYPE_SERVER_HELLO -> {
                val protoVer = input.readUnsignedShort()
                val roomId = RoomId(readBoundedUtf8(input))
                val sessionId = SessionId(readBoundedUtf8(input))
                val identity = readIdentity(input)
                val ephPub = readBoundedBytes(input, MAX_BLOB_BYTES)
                val nonce = readBoundedBytes(input, MAX_BLOB_BYTES)
                val sig = readBoundedBytes(input, MAX_BLOB_BYTES)
                TransportWirePacket.HandshakeServerHello(
                    HandshakeMessage.ServerHello(
                        protocolVersion = protoVer,
                        roomId = roomId,
                        sessionId = sessionId,
                        responderIdentity = identity,
                        responderEphemeralPublicKey = ephPub,
                        responderNonce = nonce,
                        responderSignature = sig
                    )
                )
            }
            TYPE_CLIENT_FINISH -> {
                val protoVer = input.readUnsignedShort()
                val roomId = RoomId(readBoundedUtf8(input))
                val sessionId = SessionId(readBoundedUtf8(input))
                val sig = readBoundedBytes(input, MAX_BLOB_BYTES)
                TransportWirePacket.HandshakeClientFinish(
                    HandshakeMessage.ClientFinish(
                        protocolVersion = protoVer,
                        roomId = roomId,
                        sessionId = sessionId,
                        initiatorSignature = sig
                    )
                )
            }
            TYPE_ENCRYPTED_JBS1 -> {
                val len = input.readInt()
                if (len <= 0 || len > SecurityConstants.MAX_FRAME_SIZE_BYTES || len > bais.available()) {
                    throw IllegalArgumentException("Invalid JBS1 payload length: $len")
                }
                val jbs1 = ByteArray(len)
                input.readFully(jbs1)
                TransportWirePacket.EncryptedJbs1Frame(jbs1)
            }
            TYPE_KEEPALIVE -> TransportWirePacket.KeepAlive
            else -> throw IllegalArgumentException("Unknown JBTW packet type: $packetType")
        }
        if (bais.available() != 0) {
            throw IllegalArgumentException("Unexpected trailing bytes in JBTW packet (${bais.available()})")
        }
        packet
    }

    private fun writeIdentity(out: DataOutputStream, identity: PeerPublicIdentity) {
        writeUtf8(out, identity.peerId.value)
        out.writeByte(identity.algorithm.wireCode.toInt())
        writeBytes(out, identity.publicKeyBytes)
    }

    private fun readIdentity(input: DataInputStream): PeerPublicIdentity {
        val peerId = PeerId(readBoundedUtf8(input))
        val algByte = input.readByte()
        val alg = IdentityKeyAlgorithm.fromWireCode(algByte)
            ?: throw IllegalArgumentException("Unknown IdentityKeyAlgorithm wireCode: $algByte")
        val pubKey = readBoundedBytes(input, MAX_BLOB_BYTES)
        return PeerPublicIdentity(peerId = peerId, algorithm = alg, publicKeyBytes = pubKey)
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readBoundedUtf8(input: DataInputStream): String {
        val len = input.readInt()
        if (len <= 0 || len > SecurityConstants.MAX_ID_LENGTH_BYTES) {
            throw IllegalArgumentException("Invalid UTF-8 field length: $len")
        }
        val buf = ByteArray(len)
        try {
            input.readFully(buf)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated UTF-8 field", e)
        }
        return String(buf, Charsets.UTF_8)
    }

    private fun writeBytes(out: DataOutputStream, bytes: ByteArray) {
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readBoundedBytes(input: DataInputStream, maxBytes: Int): ByteArray {
        val len = input.readInt()
        if (len <= 0 || len > maxBytes) {
            throw IllegalArgumentException("Invalid byte array length: $len")
        }
        val buf = ByteArray(len)
        try {
            input.readFully(buf)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated byte array field", e)
        }
        return buf
    }
}
