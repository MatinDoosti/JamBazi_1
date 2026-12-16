package com.example.security

import com.example.core.util.PersianDigits
import com.example.raft.model.RaftNodeId
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * ثابت‌ها و دامنه‌های تفکیک‌شده پروتکل امنیتی فاز ۵ «جمع‌بازی».
 *
 * تمام پیام‌ها و کلیدها دارای نسخه صریح و دامنه‌های تفکیک رمزنگاری هستند تا
 * از حملات بازپخش بین‌اتاقی، بین‌نشستی و تنزل نسخه (downgrade) جلوگیری شود.
 */
object SecurityConstants {
    const val PROTOCOL_VERSION: Int = 1
    val FRAME_MAGIC: ByteArray = byteArrayOf('J'.code.toByte(), 'B'.code.toByte(), 'S'.code.toByte(), '1'.code.toByte())
    val PEER_ID_DOMAIN: ByteArray = "JAMBAZI-PEER-ID-V1".toByteArray(Charsets.UTF_8)
    val TRANSCRIPT_DOMAIN: ByteArray = "JAMBAZI-TRANSCRIPT-V1".toByteArray(Charsets.UTF_8)
    val SERVER_SIG_DOMAIN: ByteArray = "JAMBAZI-HANDSHAKE-V1-SERVER".toByteArray(Charsets.UTF_8)
    val CLIENT_SIG_DOMAIN: ByteArray = "JAMBAZI-HANDSHAKE-V1-CLIENT".toByteArray(Charsets.UTF_8)
    val HKDF_INFO_I2R: ByteArray = "JAMBAZI-V1-I2R-AEAD".toByteArray(Charsets.UTF_8)
    val HKDF_INFO_R2I: ByteArray = "JAMBAZI-V1-R2I-AEAD".toByteArray(Charsets.UTF_8)
    val HKDF_INFO_SAS: ByteArray = "JAMBAZI-V1-SAS-TOKEN".toByteArray(Charsets.UTF_8)

    const val AEAD_KEY_SIZE_BYTES: Int = 32
    const val X25519_KEY_SIZE_BYTES: Int = 32
    const val ED25519_PUBLIC_KEY_SIZE_BYTES: Int = 32
    const val ED25519_SEED_SIZE_BYTES: Int = 32
    const val HANDSHAKE_NONCE_SIZE_BYTES: Int = 32

    const val MAX_FRAME_SIZE_BYTES: Int = 1_048_576
    const val MAX_ID_LENGTH_BYTES: Int = 256
    const val DEFAULT_REPLAY_WINDOW_SIZE: Int = 128
    const val DEFAULT_MAX_MESSAGES_PER_SESSION: Long = 1_000_000L
    const val DEFAULT_HANDSHAKE_TIMEOUT_MS: Long = 30_000L
    const val SAS_MODULUS: Long = 1_000_000L
}

/**
 * مقایسه زمان‌ثابت (Constant-Time) برای کلیدهای عمومی، تگ‌ها، اثرانگشت‌ها و کد SAS.
 */
object ConstantTime {
    fun equals(a: ByteArray, b: ByteArray): Boolean = MessageDigest.isEqual(a, b)

    fun equalsUtf8(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}

/**
 * الگوریتم کلید هویت بلندمدت دستگاه.
 *
 * - [ED25519]: پیاده‌سازی‌شده با Google Tink (`Ed25519Sign`/`Ed25519Verify`) و رمزنگاری در حال سکون با کلید اصلی AndroidKeyStore.
 * - [ECDSA_P256]: پیاده‌سازی‌شده با `secp256r1` (`SHA256withECDSA`) مطابق `docs/PHASES.md` و `docs/ARCHITECTURE.md` برای نگهداری مستقیم و غیرقابل استخراج کلید خصوصی درون سخت‌افزار AndroidKeyStore (API 24+).
 */
enum class IdentityKeyAlgorithm(val wireCode: Byte) {
    ED25519(1),
    ECDSA_P256(2);

    companion object {
        fun fromWireCode(code: Byte): IdentityKeyAlgorithm? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * شناسه همتای مقید به رمزنگاری: مشتق‌شده قطعی از `SHA-256(domain || alg || len || publicKey)`.
 * هیچ گره‌ای نمی‌تواند شناسه دلخواه بدون داشتن کلید خصوصی متناظر جعل کند.
 */
@JvmInline
value class PeerId(val value: String) {
    init {
        require(value.isNotBlank()) { "PeerId must not be blank" }
        require(value.length <= SecurityConstants.MAX_ID_LENGTH_BYTES) {
            "PeerId exceeds maximum length"
        }
    }

    fun toRaftNodeId(): RaftNodeId = RaftNodeId(value)

    companion object {
        fun deriveFromPublicKey(
            algorithm: IdentityKeyAlgorithm,
            canonicalPublicKeyBytes: ByteArray
        ): PeerId {
            require(canonicalPublicKeyBytes.isNotEmpty()) { "Public key must not be empty" }
            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(SecurityConstants.PEER_ID_DOMAIN)
                out.writeByte(algorithm.wireCode.toInt())
                out.writeInt(canonicalPublicKeyBytes.size)
                out.write(canonicalPublicKeyBytes)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
            val hex = digest.take(16).joinToString("") { "%02x".format(it) }
            return PeerId("peer-$hex")
        }
    }
}

@JvmInline
value class SessionId(val value: String) {
    init {
        require(value.isNotBlank()) { "SessionId must not be blank" }
        require(value.length <= SecurityConstants.MAX_ID_LENGTH_BYTES) {
            "SessionId exceeds maximum length"
        }
    }
}

/**
 * هویت عمومی قابل‌انتقال یک دستگاه که پیوند رمزنگاری [peerId] با [publicKeyBytes] را تضمین می‌کند.
 */
class PeerPublicIdentity(
    val peerId: PeerId,
    val algorithm: IdentityKeyAlgorithm,
    publicKeyBytes: ByteArray
) {
    private val keyCopy: ByteArray = publicKeyBytes.copyOf()

    init {
        require(keyCopy.isNotEmpty()) { "Public key bytes must not be empty" }
        if (algorithm == IdentityKeyAlgorithm.ED25519) {
            require(keyCopy.size == SecurityConstants.ED25519_PUBLIC_KEY_SIZE_BYTES) {
                "Ed25519 public key must be 32 bytes, got ${keyCopy.size}"
            }
        }
        val expectedPeerId = PeerId.deriveFromPublicKey(algorithm, keyCopy)
        require(ConstantTime.equalsUtf8(expectedPeerId.value, peerId.value)) {
            "PeerId ${peerId.value} is not cryptographically bound to supplied public key"
        }
    }

    val publicKeyBytes: ByteArray
        get() = keyCopy.copyOf()

    fun hasSameKeyAs(other: PeerPublicIdentity): Boolean =
        algorithm == other.algorithm && ConstantTime.equals(keyCopy, other.keyCopy)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PeerPublicIdentity) return false
        return algorithm == other.algorithm &&
            ConstantTime.equalsUtf8(peerId.value, other.peerId.value) &&
            ConstantTime.equals(keyCopy, other.keyCopy)
    }

    override fun hashCode(): Int {
        var result = peerId.hashCode()
        result = 31 * result + algorithm.hashCode()
        result = 31 * result + keyCopy.contentHashCode()
        return result
    }

    override fun toString(): String =
        "PeerPublicIdentity(peerId=${peerId.value}, algorithm=$algorithm, keyLen=${keyCopy.size})"

    companion object {
        fun fromPublicKey(
            algorithm: IdentityKeyAlgorithm,
            publicKeyBytes: ByteArray
        ): PeerPublicIdentity {
            val copy = publicKeyBytes.copyOf()
            val derivedId = PeerId.deriveFromPublicKey(algorithm, copy)
            return PeerPublicIdentity(
                peerId = derivedId,
                algorithm = algorithm,
                publicKeyBytes = copy
            )
        }
    }
}

/**
 * وضعیت اعتماد یک همتا در مخزن TOFU + SAS Pinning.
 */
enum class PeerVerificationStatus {
    UNVERIFIED,
    SAS_PENDING,
    VERIFIED,
    REJECTED,
    KEY_MISMATCH
}

/**
 * رکورد ثبت‌شده برای یک همتا در [PeerTrustStore].
 */
data class PeerTrustRecord(
    val peerId: PeerId,
    val pinnedIdentity: PeerPublicIdentity,
    val status: PeerVerificationStatus,
    val boundParticipantKey: String? = null,
    val verifiedAtLogicalMs: Long? = null,
    val lastSasNumericCode: String? = null
)

/**
 * جهت ترافیک کانال رمزنگاری‌شده برای جلوگیری قطعی از بازتاب (Reflection) و برخورد Nonce.
 */
enum class SecurityDirection(val wireCode: Byte) {
    INITIATOR_TO_RESPONDER(1),
    RESPONDER_TO_INITIATOR(2);

    fun opposite(): SecurityDirection = when (this) {
        INITIATOR_TO_RESPONDER -> RESPONDER_TO_INITIATOR
        RESPONDER_TO_INITIATOR -> INITIATOR_TO_RESPONDER
    }

    companion object {
        fun fromWireCode(code: Byte): SecurityDirection? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * رشته احراز هویت کوتاه (SAS) مشتق‌شده قطعی از رونوشت دست‌دادن + کلید اشتراکی.
 */
data class SasCode(
    val numericSixDigits: String,
    val fingerprintTokenHex: String
) {
    init {
        require(numericSixDigits.length == 6 && numericSixDigits.all { it in '0'..'9' }) {
            "SAS numeric code must be exactly 6 ASCII digits"
        }
        require(fingerprintTokenHex.length == 8) {
            "SAS fingerprint token must be 8 hex characters"
        }
    }

    fun toPersianDisplay(): String =
        PersianDigits.toPersianDigits("${numericSixDigits.substring(0, 3)}-${numericSixDigits.substring(3, 6)}")

    fun matchesConstantTime(other: SasCode): Boolean =
        ConstantTime.equalsUtf8(numericSixDigits, other.numericSixDigits) &&
            ConstantTime.equalsUtf8(fingerprintTokenHex, other.fingerprintTokenHex)
}

/**
 * منبع تصادفی رمزنگاری با قابلیت تزریق منبع قطعی در آزمون‌های JVM.
 */
interface SecurityRandom {
    fun nextBytes(size: Int): ByteArray
}

/**
 * منبع تصادفی تولیدی مبتنی بر `java.security.SecureRandom`.
 */
class CryptoSecureRandom(
    private val secureRandom: SecureRandom = SecureRandom()
) : SecurityRandom {
    override fun nextBytes(size: Int): ByteArray {
        require(size >= 0) { "size must be >= 0" }
        return ByteArray(size).also(secureRandom::nextBytes)
    }
}

/**
 * منبع شبه‌تصادفی قطعی (SHA-256 CTR) صرفاً برای تکرارپذیری آزمون‌های واحد JVM.
 * در کد تولیدی اندروید هرگز استفاده نمی‌شود.
 */
class DeterministicSecurityRandom(seed: Long) : SecurityRandom {
    private val seedBytes: ByteArray = ByteArrayOutputStream().apply {
        DataOutputStream(this).use { out ->
            out.write("JAMBAZI-TEST-DRBG-V1".toByteArray(Charsets.UTF_8))
            out.writeLong(seed)
        }
    }.toByteArray()
    private var counter: Long = 0L

    override fun nextBytes(size: Int): ByteArray {
        require(size >= 0) { "size must be >= 0" }
        val result = ByteArray(size)
        var offset = 0
        val sha = MessageDigest.getInstance("SHA-256")
        while (offset < size) {
            sha.reset()
            sha.update(seedBytes)
            val ctr = counter++
            val ctrBytes = ByteArray(8)
            for (i in 0 until 8) {
                ctrBytes[7 - i] = ((ctr ushr (i * 8)) and 0xFFL).toByte()
            }
            sha.update(ctrBytes)
            val block = sha.digest()
            val copyLen = minOf(block.size, size - offset)
            System.arraycopy(block, 0, result, offset, copyLen)
            offset += copyLen
        }
        return result
    }
}

/**
 * دلایل ساختاریافته رد پیام یا دست‌دادن امنیتی بدون کرش کردن گره.
 */
enum class SecurityRejectionReason {
    MALFORMED_FRAME,
    UNSUPPORTED_PROTOCOL_VERSION,
    FRAME_TOO_LARGE,
    INVALID_DIRECTION,
    ROOM_OR_SESSION_MISMATCH,
    PEER_IDENTITY_MISMATCH,
    PEER_KEY_MISMATCH,
    PEER_UNVERIFIED,
    PEER_REJECTED,
    INVALID_SIGNATURE,
    INVALID_EPHEMERAL_KEY,
    HANDSHAKE_TIMED_OUT,
    HANDSHAKE_INVALID_STATE,
    REPLAY_DETECTED,
    STALE_SEQUENCE_OUTSIDE_WINDOW,
    AUTHENTICATION_TAG_FAILED,
    NONCE_LIMIT_EXCEEDED,
    SESSION_CLOSED,
    NO_ACTIVE_SESSION
}

sealed interface FrameSealResult {
    data class Sealed(
        val sequenceNumber: Long,
        val frameBytes: ByteArray
    ) : FrameSealResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Sealed) return false
            return sequenceNumber == other.sequenceNumber && frameBytes.contentEquals(other.frameBytes)
        }

        override fun hashCode(): Int = 31 * sequenceNumber.hashCode() + frameBytes.contentHashCode()
    }

    data class RekeyRequired(
        val messagesSent: Long,
        val maxMessagesPerSession: Long
    ) : FrameSealResult

    data class Rejected(
        val reason: SecurityRejectionReason,
        val detail: String
    ) : FrameSealResult
}

sealed interface FrameOpenResult {
    data class Opened(
        val sequenceNumber: Long,
        val senderPeerId: PeerId,
        val receiverPeerId: PeerId,
        val plaintext: ByteArray
    ) : FrameOpenResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Opened) return false
            return sequenceNumber == other.sequenceNumber &&
                senderPeerId == other.senderPeerId &&
                receiverPeerId == other.receiverPeerId &&
                plaintext.contentEquals(other.plaintext)
        }

        override fun hashCode(): Int {
            var result = sequenceNumber.hashCode()
            result = 31 * result + senderPeerId.hashCode()
            result = 31 * result + receiverPeerId.hashCode()
            result = 31 * result + plaintext.contentHashCode()
            return result
        }
    }

    data class Rejected(
        val reason: SecurityRejectionReason,
        val detail: String
    ) : FrameOpenResult
}

sealed interface TrustEvaluationResult {
    data class Allowed(val record: PeerTrustRecord) : TrustEvaluationResult
    data class KeyMismatch(
        val peerId: PeerId,
        val expectedIdentity: PeerPublicIdentity,
        val presentedIdentity: PeerPublicIdentity
    ) : TrustEvaluationResult
    data class RejectedPeer(val peerId: PeerId) : TrustEvaluationResult
}
