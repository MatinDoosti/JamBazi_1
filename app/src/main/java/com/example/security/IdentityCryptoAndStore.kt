package com.example.security

import com.google.crypto.tink.subtle.Ed25519Sign
import com.google.crypto.tink.subtle.Ed25519Verify
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec

/**
 * دستگیره هویت رمزنگاری دستگاه (بدون افشای مستقیم کلید خصوصی در قرارداد عمومی).
 */
interface DeviceIdentityHandle {
    val publicIdentity: PeerPublicIdentity
    fun sign(data: ByteArray): ByteArray
}

/**
 * راستی‌آزمای امضای دیجیتال با کتابخانه‌های معتبر:
 * - Ed25519: `com.google.crypto.tink.subtle.Ed25519Verify` (Google Tink 1.16.0)
 * - ECDSA P-256: JCA `SHA256withECDSA` روی `secp256r1` (سازگار با `AndroidKeyStore`)
 */
object IdentitySignatureVerifier {

    fun verify(
        identity: PeerPublicIdentity,
        data: ByteArray,
        signature: ByteArray
    ): Boolean {
        if (signature.isEmpty()) return false
        return try {
            when (identity.algorithm) {
                IdentityKeyAlgorithm.ED25519 -> {
                    val verifier = Ed25519Verify(identity.publicKeyBytes)
                    verifier.verify(signature, data)
                    true
                }
                IdentityKeyAlgorithm.ECDSA_P256 -> {
                    val keyFactory = KeyFactory.getInstance("EC")
                    val pubKey: PublicKey = keyFactory.generatePublic(X509EncodedKeySpec(identity.publicKeyBytes))
                    val sig = Signature.getInstance("SHA256withECDSA")
                    sig.initVerify(pubKey)
                    sig.update(data)
                    sig.verify(signature)
                }
            }
        } catch (_: GeneralSecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}

/**
 * قرارداد ذخیره‌سازی پایدار کلید هویت دستگاه:
 * - پیاده‌سازی تولیدی اندروید: `AndroidKeyStoreIdentityStore` در `com.example.data.security`
 * - پیاده‌سازی قطعی آزمون JVM: [InMemoryIdentityStore]
 */
interface KeyStoreBackend {
    fun getOrCreateIdentity(
        alias: String,
        algorithm: IdentityKeyAlgorithm = IdentityKeyAlgorithm.ED25519
    ): DeviceIdentityHandle

    fun loadIdentity(alias: String): DeviceIdentityHandle?

    fun hasIdentity(alias: String): Boolean

    fun deleteIdentity(alias: String)
}

/**
 * قرارداد ذخیره‌سازی پایدار جفت‌کلید X25519 HPKE دستگاه برای گشودن وضعیت مخفی بازی‌ها (جاسوس، اسم رمز، اونو، ۱۱ برگ).
 */
interface HpkeKeyStoreBackend {
    fun getOrCreateHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair
    fun loadHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair?
    fun deleteHpkeKeyPair(alias: String)
}

/**
 * پیاده‌سازی درون‌حافظه‌ای [KeyStoreBackend] و [HpkeKeyStoreBackend] برای آزمون‌های قطعی JVM و شبیه‌ساز خطا.
 * از هر دو الگوریتم [IdentityKeyAlgorithm.ED25519] (Tink) و [IdentityKeyAlgorithm.ECDSA_P256] (JCA secp256r1) پشتیبانی می‌کند.
 */
class InMemoryIdentityStore(
    private val random: SecurityRandom = CryptoSecureRandom()
) : KeyStoreBackend, HpkeKeyStoreBackend {

    private val identities = linkedMapOf<String, DeviceIdentityHandle>()
    private val hpkeKeyPairs = linkedMapOf<String, PrivatePayloadSealer.HpkeRecipientKeyPair>()

    override fun getOrCreateIdentity(
        alias: String,
        algorithm: IdentityKeyAlgorithm
    ): DeviceIdentityHandle {
        require(alias.isNotBlank()) { "Key alias must not be blank" }
        identities[alias]?.let { existing ->
            require(existing.publicIdentity.algorithm == algorithm) {
                "Alias '$alias' already stores ${existing.publicIdentity.algorithm}, requested $algorithm"
            }
            return existing
        }
        val created = when (algorithm) {
            IdentityKeyAlgorithm.ED25519 -> createEd25519Handle(random)
            IdentityKeyAlgorithm.ECDSA_P256 -> createEcdsaP256Handle(random)
        }
        identities[alias] = created
        return created
    }

    override fun loadIdentity(alias: String): DeviceIdentityHandle? = identities[alias]

    override fun hasIdentity(alias: String): Boolean = alias in identities

    override fun deleteIdentity(alias: String) {
        identities.remove(alias)
    }

    override fun getOrCreateHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        return hpkeKeyPairs.getOrPut(alias) { PrivatePayloadSealer.generateRecipientKeyPair() }
    }

    override fun loadHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair? {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        return hpkeKeyPairs[alias]
    }

    override fun deleteHpkeKeyPair(alias: String) {
        hpkeKeyPairs.remove(alias)
    }

    companion object {
        internal fun createEd25519Handle(random: SecurityRandom): DeviceIdentityHandle {
            val seed = random.nextBytes(SecurityConstants.ED25519_SEED_SIZE_BYTES)
            val keyPair = Ed25519Sign.KeyPair.newKeyPairFromSeed(seed)
            val signer = Ed25519Sign(keyPair.privateKey)
            val publicIdentity = PeerPublicIdentity.fromPublicKey(
                algorithm = IdentityKeyAlgorithm.ED25519,
                publicKeyBytes = keyPair.publicKey
            )
            // Zeroize temporary seed copy; Tink Ed25519Sign keeps its internal state encapsulated.
            seed.fill(0)
            return object : DeviceIdentityHandle {
                override val publicIdentity: PeerPublicIdentity = publicIdentity
                override fun sign(data: ByteArray): ByteArray = signer.sign(data)
            }
        }

        internal fun createEcdsaP256Handle(random: SecurityRandom): DeviceIdentityHandle {
            val kpg = KeyPairGenerator.getInstance("EC")
            val jcaRandom = BridgeSecureRandom(random)
            kpg.initialize(ECGenParameterSpec("secp256r1"), jcaRandom)
            val kp = kpg.generateKeyPair()
            val privateKey: PrivateKey = kp.private
            val publicIdentity = PeerPublicIdentity.fromPublicKey(
                algorithm = IdentityKeyAlgorithm.ECDSA_P256,
                publicKeyBytes = kp.public.encoded
            )
            return object : DeviceIdentityHandle {
                override val publicIdentity: PeerPublicIdentity = publicIdentity
                override fun sign(data: ByteArray): ByteArray {
                    val sig = Signature.getInstance("SHA256withECDSA")
                    sig.initSign(privateKey, BridgeSecureRandom(random))
                    sig.update(data)
                    return sig.sign()
                }
            }
        }
    }
}

/**
 * پل [SecurityRandom] به [SecureRandom] صرفاً برای الگوریتم‌های JCA که نیازمند پارامتر `SecureRandom` هستند.
 */
internal class BridgeSecureRandom(
    private val delegate: SecurityRandom
) : SecureRandom() {
    override fun nextBytes(bytes: ByteArray) {
        val generated = delegate.nextBytes(bytes.size)
        System.arraycopy(generated, 0, bytes, 0, bytes.size)
    }
}

/**
 * مخزن اعتماد همتایان (TOFU + SAS Pinning) با رفتار ایمن fail-closed در برابر جایگزینی کلید (`KEY_MISMATCH`).
 */
interface PeerTrustStore {
    fun getRecord(peerId: PeerId): PeerTrustRecord?
    fun getRecordByParticipantKey(participantKey: String): PeerTrustRecord?
    fun allRecords(): List<PeerTrustRecord>

    /**
     * ارزیابی هویت ارائه‌شده توسط یک همتا هنگام دست‌دادن.
     * - اگر همتا جدید باشد با وضعیت `SAS_PENDING` ثبت می‌شود.
     * - اگر قبلاً برای همان `peerId` یا همان `participantKey` (مثلاً `PlayerId`/`RaftNodeId`)
     *   کلید عمومی متفاوتی پین شده باشد، بلافاصله به `KEY_MISMATCH` رفته و نشست را مسدود می‌کند.
     */
    fun evaluateAndObservePeer(
        presentedIdentity: PeerPublicIdentity,
        participantKey: String? = null
    ): TrustEvaluationResult

    fun markSasVerified(
        peerId: PeerId,
        sasCode: SasCode,
        nowLogicalMs: Long,
        participantKey: String? = null
    ): PeerTrustRecord

    fun markSasRejected(peerId: PeerId): PeerTrustRecord?

    fun isVerified(peerId: PeerId): Boolean

    fun isVerifiedForIdentity(identity: PeerPublicIdentity): Boolean
}

/**
 * پیاده‌سازی خالص و قطعی [PeerTrustStore] برای استفاده در موتور پروتکل و آزمون‌های JVM.
 */
class InMemoryPeerTrustStore : PeerTrustStore {

    private val recordsByPeerId = linkedMapOf<PeerId, PeerTrustRecord>()
    private val peerIdByParticipantKey = linkedMapOf<String, PeerId>()

    override fun getRecord(peerId: PeerId): PeerTrustRecord? = recordsByPeerId[peerId]

    override fun getRecordByParticipantKey(participantKey: String): PeerTrustRecord? {
        val peerId = peerIdByParticipantKey[participantKey] ?: return null
        return recordsByPeerId[peerId]
    }

    override fun allRecords(): List<PeerTrustRecord> = recordsByPeerId.values.toList()

    override fun evaluateAndObservePeer(
        presentedIdentity: PeerPublicIdentity,
        participantKey: String?
    ): TrustEvaluationResult {
        // 1. Fail closed if a previously pinned participantKey (e.g. PlayerId / NodeId) presents a different static key!
        if (participantKey != null) {
            val boundPeerId = peerIdByParticipantKey[participantKey]
            if (boundPeerId != null) {
                val existingForParticipant = recordsByPeerId[boundPeerId]
                if (existingForParticipant != null && !existingForParticipant.pinnedIdentity.hasSameKeyAs(presentedIdentity)) {
                    val mismatched = existingForParticipant.copy(status = PeerVerificationStatus.KEY_MISMATCH)
                    recordsByPeerId[boundPeerId] = mismatched
                    recordsByPeerId[presentedIdentity.peerId] = PeerTrustRecord(
                        peerId = presentedIdentity.peerId,
                        pinnedIdentity = presentedIdentity,
                        status = PeerVerificationStatus.KEY_MISMATCH,
                        boundParticipantKey = participantKey
                    )
                    return TrustEvaluationResult.KeyMismatch(
                        peerId = boundPeerId,
                        expectedIdentity = existingForParticipant.pinnedIdentity,
                        presentedIdentity = presentedIdentity
                    )
                }
            }
        }

        // 2. Check existing record by PeerId
        val existing = recordsByPeerId[presentedIdentity.peerId]
        if (existing != null) {
            if (!existing.pinnedIdentity.hasSameKeyAs(presentedIdentity) || existing.status == PeerVerificationStatus.KEY_MISMATCH) {
                val mismatched = existing.copy(status = PeerVerificationStatus.KEY_MISMATCH)
                recordsByPeerId[presentedIdentity.peerId] = mismatched
                return TrustEvaluationResult.KeyMismatch(
                    peerId = presentedIdentity.peerId,
                    expectedIdentity = existing.pinnedIdentity,
                    presentedIdentity = presentedIdentity
                )
            }
            if (existing.status == PeerVerificationStatus.REJECTED) {
                return TrustEvaluationResult.RejectedPeer(presentedIdentity.peerId)
            }
            if (participantKey != null && existing.boundParticipantKey == null) {
                val updated = existing.copy(boundParticipantKey = participantKey)
                recordsByPeerId[presentedIdentity.peerId] = updated
                peerIdByParticipantKey[participantKey] = presentedIdentity.peerId
                return TrustEvaluationResult.Allowed(updated)
            }
            return TrustEvaluationResult.Allowed(existing)
        }

        // 3. First observation (TOFU -> SAS_PENDING until explicit out-of-band SAS confirmation)
        val record = PeerTrustRecord(
            peerId = presentedIdentity.peerId,
            pinnedIdentity = presentedIdentity,
            status = PeerVerificationStatus.SAS_PENDING,
            boundParticipantKey = participantKey
        )
        recordsByPeerId[presentedIdentity.peerId] = record
        if (participantKey != null) {
            peerIdByParticipantKey[participantKey] = presentedIdentity.peerId
        }
        return TrustEvaluationResult.Allowed(record)
    }

    override fun markSasVerified(
        peerId: PeerId,
        sasCode: SasCode,
        nowLogicalMs: Long,
        participantKey: String?
    ): PeerTrustRecord {
        val existing = requireNotNull(recordsByPeerId[peerId]) {
            "Cannot verify unknown peer ${peerId.value}"
        }
        require(existing.status != PeerVerificationStatus.KEY_MISMATCH) {
            "Cannot verify peer ${peerId.value} in KEY_MISMATCH state"
        }
        val effectiveParticipantKey = participantKey ?: existing.boundParticipantKey
        val verified = existing.copy(
            status = PeerVerificationStatus.VERIFIED,
            boundParticipantKey = effectiveParticipantKey,
            verifiedAtLogicalMs = nowLogicalMs,
            lastSasNumericCode = sasCode.numericSixDigits
        )
        recordsByPeerId[peerId] = verified
        if (effectiveParticipantKey != null) {
            peerIdByParticipantKey[effectiveParticipantKey] = peerId
        }
        return verified
    }

    override fun markSasRejected(peerId: PeerId): PeerTrustRecord? {
        val existing = recordsByPeerId[peerId] ?: return null
        if (existing.status == PeerVerificationStatus.KEY_MISMATCH) {
            return existing
        }
        val rejected = existing.copy(status = PeerVerificationStatus.REJECTED)
        recordsByPeerId[peerId] = rejected
        return rejected
    }

    override fun isVerified(peerId: PeerId): Boolean =
        recordsByPeerId[peerId]?.status == PeerVerificationStatus.VERIFIED

    override fun isVerifiedForIdentity(identity: PeerPublicIdentity): Boolean {
        val rec = recordsByPeerId[identity.peerId] ?: return false
        return rec.status == PeerVerificationStatus.VERIFIED && rec.pinnedIdentity.hasSameKeyAs(identity)
    }
}
