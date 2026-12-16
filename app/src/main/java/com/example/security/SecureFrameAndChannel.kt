package com.example.security

import com.example.governance.RoomId
import com.google.crypto.tink.subtle.AesGcmJce
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.security.GeneralSecurityException

/**
 * فیلتر پنجره لغزان ضدبازپخش (Sliding-Window Anti-Replay Filter).
 *
 * قواعد ایمنی:
 * - [checkSequence] کاملاً خواندنی است و **پیش از** رمزگشایی AEAD اجرا می‌شود تا بسته‌های جعلی
 *   نتوانند پنجره بازپخش را جلو ببرند (محافظت ضد DoS پنجره).
 * - [recordAccepted] صرفاً **پس از** تایید کامل تگ احراز هویت AEAD فراخوانی می‌شود.
 * - بسته‌های خارج از ترتیب درون پنجره `[highestSeen - windowSize + 1 .. highestSeen]` یک‌بار
 *   پذیرفته می‌شوند و هر تکرار بعدی یا بسته قدیمی‌تر از پنجره رد می‌شود.
 */
class SlidingWindowReplayFilter(
    val windowSize: Int = SecurityConstants.DEFAULT_REPLAY_WINDOW_SIZE
) {
    init {
        require(windowSize in 16..4096) { "windowSize must be in 16..4096, got $windowSize" }
    }

    var highestSeenSequence: Long = 0L
        private set

    // seen[offset] == true <=> (highestSeenSequence - offset) has been accepted
    private val seenOffsets = BooleanArray(windowSize)

    fun checkSequence(sequenceNumber: Long): SecurityRejectionReason? {
        if (sequenceNumber <= 0L) {
            return SecurityRejectionReason.MALFORMED_FRAME
        }
        if (sequenceNumber > highestSeenSequence) {
            return null
        }
        val diff = highestSeenSequence - sequenceNumber
        if (diff >= windowSize.toLong()) {
            return SecurityRejectionReason.STALE_SEQUENCE_OUTSIDE_WINDOW
        }
        if (seenOffsets[diff.toInt()]) {
            return SecurityRejectionReason.REPLAY_DETECTED
        }
        return null
    }

    fun recordAccepted(sequenceNumber: Long) {
        require(sequenceNumber > 0L) { "sequenceNumber must be > 0" }
        if (sequenceNumber > highestSeenSequence) {
            val shift = sequenceNumber - highestSeenSequence
            if (shift >= windowSize.toLong()) {
                seenOffsets.fill(false)
            } else {
                val shiftInt = shift.toInt()
                for (i in (windowSize - 1) downTo shiftInt) {
                    seenOffsets[i] = seenOffsets[i - shiftInt]
                }
                for (i in 0 until shiftInt) {
                    seenOffsets[i] = false
                }
            }
            highestSeenSequence = sequenceNumber
            seenOffsets[0] = true
        } else {
            val diff = (highestSeenSequence - sequenceNumber).toInt()
            require(diff in 0 until windowSize) { "Sequence $sequenceNumber outside replay window" }
            seenOffsets[diff] = true
        }
    }
}

/**
 * فریم رمزنگاری‌شده تجزیه‌شده از قالب باینری قطعی `JBS1`.
 */
data class ParsedSecureFrame(
    val protocolVersion: Int,
    val direction: SecurityDirection,
    val roomId: RoomId,
    val sessionId: SessionId,
    val senderPeerId: PeerId,
    val receiverPeerId: PeerId,
    val sequenceNumber: Long,
    val aadBytes: ByteArray,
    val ciphertext: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ParsedSecureFrame) return false
        return protocolVersion == other.protocolVersion &&
            direction == other.direction &&
            roomId == other.roomId &&
            sessionId == other.sessionId &&
            senderPeerId == other.senderPeerId &&
            receiverPeerId == other.receiverPeerId &&
            sequenceNumber == other.sequenceNumber &&
            aadBytes.contentEquals(other.aadBytes) &&
            ciphertext.contentEquals(other.ciphertext)
    }

    override fun hashCode(): Int {
        var result = protocolVersion
        result = 31 * result + direction.hashCode()
        result = 31 * result + roomId.hashCode()
        result = 31 * result + sessionId.hashCode()
        result = 31 * result + senderPeerId.hashCode()
        result = 31 * result + receiverPeerId.hashCode()
        result = 31 * result + sequenceNumber.hashCode()
        result = 31 * result + aadBytes.contentHashCode()
        result = 31 * result + ciphertext.contentHashCode()
        return result
    }
}

sealed interface FrameParseResult {
    data class Valid(val frame: ParsedSecureFrame) : FrameParseResult
    data class Invalid(val reason: SecurityRejectionReason, val detail: String) : FrameParseResult
}

/**
 * کدگذار باینری قطعی `JBS1` (Big-Endian) برای فریم‌های AEAD بدون سریال‌سازی Java/Kotlin.
 *
 * ساختار سیم (`JBS1`):
 * - `AAD Header`:
 *   - `[0..3]`: magic `"JBS1"`
 *   - `[4..5]`: protocolVersion (`UShort`)
 *   - `[6]`: directionFlag (`1 = I2R`, `2 = R2I`)
 *   - `roomId`: len(Int) + UTF-8
 *   - `sessionId`: len(Int) + UTF-8
 *   - `senderPeerId`: len(Int) + UTF-8
 *   - `receiverPeerId`: len(Int) + UTF-8
 *   - `sequenceNumber`: `Long` (64-bit monotonic)
 * - `Body`:
 *   - `ciphertextLen`: `Int`
 *   - `ciphertext`: Tink `AES-256-GCM` (`12B IV + ciphertext + 16B tag`)
 */
object SecureFrameCodec {

    fun encodeHeaderAad(
        protocolVersion: Int,
        direction: SecurityDirection,
        roomId: RoomId,
        sessionId: SessionId,
        senderPeerId: PeerId,
        receiverPeerId: PeerId,
        sequenceNumber: Long
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.write(SecurityConstants.FRAME_MAGIC)
            out.writeShort(protocolVersion)
            out.writeByte(direction.wireCode.toInt())
            writeUtf8(out, roomId.value)
            writeUtf8(out, sessionId.value)
            writeUtf8(out, senderPeerId.value)
            writeUtf8(out, receiverPeerId.value)
            out.writeLong(sequenceNumber)
        }
        return baos.toByteArray()
    }

    fun encodeFrame(aadBytes: ByteArray, ciphertext: ByteArray): ByteArray {
        val totalLen = aadBytes.size + 4 + ciphertext.size
        require(totalLen <= SecurityConstants.MAX_FRAME_SIZE_BYTES) {
            "Encoded frame exceeds MAX_FRAME_SIZE_BYTES ($totalLen)"
        }
        val baos = ByteArrayOutputStream(totalLen)
        DataOutputStream(baos).use { out ->
            out.write(aadBytes)
            out.writeInt(ciphertext.size)
            out.write(ciphertext)
        }
        return baos.toByteArray()
    }

    fun parseFrame(rawBytes: ByteArray): FrameParseResult {
        if (rawBytes.size > SecurityConstants.MAX_FRAME_SIZE_BYTES) {
            return FrameParseResult.Invalid(
                SecurityRejectionReason.FRAME_TOO_LARGE,
                "Frame size ${rawBytes.size} exceeds max ${SecurityConstants.MAX_FRAME_SIZE_BYTES}"
            )
        }
        if (rawBytes.size < 16) {
            return FrameParseResult.Invalid(
                SecurityRejectionReason.MALFORMED_FRAME,
                "Frame too short (${rawBytes.size} bytes)"
            )
        }
        return try {
            val bais = ByteArrayInputStream(rawBytes)
            val input = DataInputStream(bais)

            val magic = ByteArray(4)
            input.readFully(magic)
            if (!ConstantTime.equals(magic, SecurityConstants.FRAME_MAGIC)) {
                return FrameParseResult.Invalid(
                    SecurityRejectionReason.MALFORMED_FRAME,
                    "Invalid JBS1 magic header"
                )
            }

            val protocolVersion = input.readUnsignedShort()
            if (protocolVersion != SecurityConstants.PROTOCOL_VERSION) {
                return FrameParseResult.Invalid(
                    SecurityRejectionReason.UNSUPPORTED_PROTOCOL_VERSION,
                    "Unsupported JBS1 protocol version $protocolVersion"
                )
            }

            val directionByte = input.readByte()
            val direction = SecurityDirection.fromWireCode(directionByte)
                ?: return FrameParseResult.Invalid(
                    SecurityRejectionReason.INVALID_DIRECTION,
                    "Unknown direction flag $directionByte"
                )

            val roomIdStr = readBoundedUtf8(input) ?: return FrameParseResult.Invalid(
                SecurityRejectionReason.MALFORMED_FRAME,
                "Invalid roomId length"
            )
            val sessionIdStr = readBoundedUtf8(input) ?: return FrameParseResult.Invalid(
                SecurityRejectionReason.MALFORMED_FRAME,
                "Invalid sessionId length"
            )
            val senderStr = readBoundedUtf8(input) ?: return FrameParseResult.Invalid(
                SecurityRejectionReason.MALFORMED_FRAME,
                "Invalid senderPeerId length"
            )
            val receiverStr = readBoundedUtf8(input) ?: return FrameParseResult.Invalid(
                SecurityRejectionReason.MALFORMED_FRAME,
                "Invalid receiverPeerId length"
            )
            val seq = input.readLong()
            if (seq <= 0L) {
                return FrameParseResult.Invalid(
                    SecurityRejectionReason.MALFORMED_FRAME,
                    "Non-positive sequence number $seq"
                )
            }

            val headerEndOffset = rawBytes.size - bais.available()
            val aadBytes = rawBytes.copyOfRange(0, headerEndOffset)

            val ctLen = input.readInt()
            if (ctLen <= 0 || ctLen > bais.available()) {
                return FrameParseResult.Invalid(
                    SecurityRejectionReason.MALFORMED_FRAME,
                    "Invalid ciphertext length $ctLen (remaining=${bais.available()})"
                )
            }
            val ciphertext = ByteArray(ctLen)
            input.readFully(ciphertext)
            if (bais.available() != 0) {
                return FrameParseResult.Invalid(
                    SecurityRejectionReason.MALFORMED_FRAME,
                    "Trailing unconsumed bytes (${bais.available()})"
                )
            }

            FrameParseResult.Valid(
                ParsedSecureFrame(
                    protocolVersion = protocolVersion,
                    direction = direction,
                    roomId = RoomId(roomIdStr),
                    sessionId = SessionId(sessionIdStr),
                    senderPeerId = PeerId(senderStr),
                    receiverPeerId = PeerId(receiverStr),
                    sequenceNumber = seq,
                    aadBytes = aadBytes,
                    ciphertext = ciphertext
                )
            )
        } catch (_: EOFException) {
            FrameParseResult.Invalid(SecurityRejectionReason.MALFORMED_FRAME, "Truncated JBS1 frame")
        } catch (e: IllegalArgumentException) {
            FrameParseResult.Invalid(SecurityRejectionReason.MALFORMED_FRAME, e.message ?: "Malformed JBS1 field")
        }
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readBoundedUtf8(input: DataInputStream): String? {
        val len = input.readInt()
        if (len <= 0 || len > SecurityConstants.MAX_ID_LENGTH_BYTES) return null
        val buf = ByteArray(len)
        input.readFully(buf)
        return String(buf, Charsets.UTF_8)
    }
}

/**
 * کانال نشست رمزنگاری‌شده E2E (Google Tink `AesGcmJce` — AES-256-GCM) میان دو همتای احراز هویت‌شده.
 *
 * ضمانت‌ها:
 * - مسدود بودن ارسال و دریافت تا زمان تأیید `VERIFIED` همتا در [PeerTrustStore] (بدون `KEY_MISMATCH`).
 * - کلیدهای جهتی مجزا + بررسی صریح `direction` برای دفع کامل حملات بازتاب (Reflection).
 * - فیلتر پنجره لغزان ضدبازپخش که تنها پس از تایید تگ AEAD پیش می‌رود.
 * - گارد سقف پیام/Nonce ([maxMessagesPerSession]) با برگرداندن [FrameSealResult.RekeyRequired] پیش از هرگونه تکرار Nonce.
 */
class SecureSessionChannel private constructor(
    val roomId: RoomId,
    val sessionId: SessionId,
    val localRole: HandshakeRole,
    val localIdentity: PeerPublicIdentity,
    val remoteIdentity: PeerPublicIdentity,
    val sasCode: SasCode,
    private val trustStore: PeerTrustStore,
    outboundKeyBytes: ByteArray,
    inboundKeyBytes: ByteArray,
    val maxMessagesPerSession: Long,
    replayWindowSize: Int
) {
    private val outboundKeyCopy = outboundKeyBytes.copyOf()
    private val inboundKeyCopy = inboundKeyBytes.copyOf()
    private val outboundAead = AesGcmJce(outboundKeyCopy)
    private val inboundAead = AesGcmJce(inboundKeyCopy)
    private val replayFilter = SlidingWindowReplayFilter(replayWindowSize)

    val outboundDirection: SecurityDirection = when (localRole) {
        HandshakeRole.INITIATOR -> SecurityDirection.INITIATOR_TO_RESPONDER
        HandshakeRole.RESPONDER -> SecurityDirection.RESPONDER_TO_INITIATOR
    }

    val expectedInboundDirection: SecurityDirection = outboundDirection.opposite()

    var outboundSequenceNumber: Long = 0L
        private set

    var isClosed: Boolean = false
        private set

    val highestAcceptedInboundSequence: Long
        get() = replayFilter.highestSeenSequence

    fun isPeerVerified(): Boolean = trustStore.isVerifiedForIdentity(remoteIdentity)

    fun isRekeyRequired(): Boolean = outboundSequenceNumber >= maxMessagesPerSession

    fun seal(plaintext: ByteArray): FrameSealResult {
        if (isClosed) {
            return FrameSealResult.Rejected(SecurityRejectionReason.SESSION_CLOSED, "Session is closed")
        }
        val gateError = checkPeerTrustGate()
        if (gateError != null) {
            return FrameSealResult.Rejected(gateError, "Peer ${remoteIdentity.peerId.value} failed trust gate ($gateError)")
        }
        if (outboundSequenceNumber >= maxMessagesPerSession) {
            return FrameSealResult.RekeyRequired(
                messagesSent = outboundSequenceNumber,
                maxMessagesPerSession = maxMessagesPerSession
            )
        }
        val nextSeq = outboundSequenceNumber + 1L
        val aadBytes = SecureFrameCodec.encodeHeaderAad(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            direction = outboundDirection,
            roomId = roomId,
            sessionId = sessionId,
            senderPeerId = localIdentity.peerId,
            receiverPeerId = remoteIdentity.peerId,
            sequenceNumber = nextSeq
        )
        val ciphertext = outboundAead.encrypt(plaintext, aadBytes)
        val encodedFrame = try {
            SecureFrameCodec.encodeFrame(aadBytes, ciphertext)
        } catch (e: IllegalArgumentException) {
            return FrameSealResult.Rejected(
                SecurityRejectionReason.FRAME_TOO_LARGE,
                e.message ?: "Frame too large"
            )
        }
        outboundSequenceNumber = nextSeq
        return FrameSealResult.Sealed(
            sequenceNumber = nextSeq,
            frameBytes = encodedFrame
        )
    }

    fun open(frameBytes: ByteArray): FrameOpenResult {
        if (isClosed) {
            return FrameOpenResult.Rejected(SecurityRejectionReason.SESSION_CLOSED, "Session is closed")
        }
        val gateError = checkPeerTrustGate()
        if (gateError != null) {
            return FrameOpenResult.Rejected(gateError, "Peer ${remoteIdentity.peerId.value} failed trust gate ($gateError)")
        }

        val parsed = when (val parseResult = SecureFrameCodec.parseFrame(frameBytes)) {
            is FrameParseResult.Valid -> parseResult.frame
            is FrameParseResult.Invalid -> return FrameOpenResult.Rejected(parseResult.reason, parseResult.detail)
        }

        if (parsed.roomId != roomId || parsed.sessionId != sessionId) {
            return FrameOpenResult.Rejected(
                SecurityRejectionReason.ROOM_OR_SESSION_MISMATCH,
                "Frame room/session mismatch"
            )
        }
        if (parsed.direction != expectedInboundDirection) {
            return FrameOpenResult.Rejected(
                SecurityRejectionReason.INVALID_DIRECTION,
                "Reflected or wrong-direction frame (${parsed.direction}, expected $expectedInboundDirection)"
            )
        }
        if (!ConstantTime.equalsUtf8(parsed.senderPeerId.value, remoteIdentity.peerId.value) ||
            !ConstantTime.equalsUtf8(parsed.receiverPeerId.value, localIdentity.peerId.value)
        ) {
            return FrameOpenResult.Rejected(
                SecurityRejectionReason.PEER_IDENTITY_MISMATCH,
                "Frame sender/receiver mismatch"
            )
        }

        // پیش‌بررسی خواندنی پنجره بازپخش پیش از رمزگشایی (بدون تغییر وضعیت پنجره)
        val preReplayFailure = replayFilter.checkSequence(parsed.sequenceNumber)
        if (preReplayFailure != null) {
            return FrameOpenResult.Rejected(
                preReplayFailure,
                "Sequence ${parsed.sequenceNumber} rejected by replay filter ($preReplayFailure)"
            )
        }

        val plaintext = try {
            inboundAead.decrypt(parsed.ciphertext, parsed.aadBytes)
        } catch (_: GeneralSecurityException) {
            return FrameOpenResult.Rejected(
                SecurityRejectionReason.AUTHENTICATION_TAG_FAILED,
                "AEAD authentication tag verification failed"
            )
        }

        // ثبت شماره ترتیب در پنجره بازپخش صرفاً پس از تایید کامل تگ احراز هویت AEAD
        replayFilter.recordAccepted(parsed.sequenceNumber)
        return FrameOpenResult.Opened(
            sequenceNumber = parsed.sequenceNumber,
            senderPeerId = parsed.senderPeerId,
            receiverPeerId = parsed.receiverPeerId,
            plaintext = plaintext
        )
    }

    fun closeAndZeroize() {
        isClosed = true
        outboundKeyCopy.fill(0)
        inboundKeyCopy.fill(0)
    }

    private fun checkPeerTrustGate(): SecurityRejectionReason? {
        val record = trustStore.getRecord(remoteIdentity.peerId)
            ?: return SecurityRejectionReason.PEER_UNVERIFIED
        if (!record.pinnedIdentity.hasSameKeyAs(remoteIdentity)) {
            return SecurityRejectionReason.PEER_KEY_MISMATCH
        }
        return when (record.status) {
            PeerVerificationStatus.VERIFIED -> null
            PeerVerificationStatus.KEY_MISMATCH -> SecurityRejectionReason.PEER_KEY_MISMATCH
            PeerVerificationStatus.REJECTED -> SecurityRejectionReason.PEER_REJECTED
            PeerVerificationStatus.UNVERIFIED,
            PeerVerificationStatus.SAS_PENDING -> SecurityRejectionReason.PEER_UNVERIFIED
        }
    }

    companion object {
        internal fun fromHandshakeMaterial(
            material: HandshakeCompletedMaterial,
            trustStore: PeerTrustStore,
            maxMessagesPerSession: Long = SecurityConstants.DEFAULT_MAX_MESSAGES_PER_SESSION,
            replayWindowSize: Int = SecurityConstants.DEFAULT_REPLAY_WINDOW_SIZE
        ): SecureSessionChannel {
            val i2r = material.copyInitiatorToResponderKey()
            val r2i = material.copyResponderToInitiatorKey()
            val (outbound, inbound) = when (material.localRole) {
                HandshakeRole.INITIATOR -> i2r to r2i
                HandshakeRole.RESPONDER -> r2i to i2r
            }
            val channel = SecureSessionChannel(
                roomId = material.roomId,
                sessionId = material.sessionId,
                localRole = material.localRole,
                localIdentity = material.localIdentity,
                remoteIdentity = material.remoteIdentity,
                sasCode = material.sasCode,
                trustStore = trustStore,
                outboundKeyBytes = outbound,
                inboundKeyBytes = inbound,
                maxMessagesPerSession = maxMessagesPerSession,
                replayWindowSize = replayWindowSize
            )
            i2r.fill(0)
            r2i.fill(0)
            return channel
        }
    }
}
