package com.example.security

import com.example.governance.RoomId
import com.google.crypto.tink.Aead
import com.google.crypto.tink.HybridDecrypt
import com.google.crypto.tink.HybridEncrypt
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.TinkProtoKeysetFormat
import com.google.crypto.tink.hybrid.HybridConfig
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.GeneralSecurityException

/**
 * کلید عمومی معتبر HPKE (سریال‌سازی بدون راز Tink Proto Keyset برای `DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM`).
 */
data class HpkePublicKey(
    val keysetBytes: ByteArray
) {
    init {
        require(keysetBytes.size in 1..MAX_PUBLIC_KEYSET_BYTES) {
            "Invalid HPKE public keyset size: ${keysetBytes.size}"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HpkePublicKey) return false
        return ConstantTime.equals(keysetBytes, other.keysetBytes)
    }

    override fun hashCode(): Int = keysetBytes.contentHashCode()

    companion object {
        const val MAX_PUBLIC_KEYSET_BYTES: Int = 4_096
    }
}

/**
 * پیوند امضاشده کلید عمومی HPKE یک همتا به هویت بلندمدت (Ed25519 / ECDSA P-256) و اتاق فعال.
 * مانع تزریق یا جایگزینی کلید HPKE تأییدنشده در توزیع وضعیت مخفی می‌شود.
 */
object HpkeKeyBindingAuth {
    private val BINDING_DOMAIN = "JAMBAZI-HPKE-KEY-BINDING-V1".toByteArray(Charsets.UTF_8)

    fun buildCanonicalPayload(
        roomId: RoomId,
        peerId: PeerId,
        hpkePublicKey: HpkePublicKey
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.write(BINDING_DOMAIN)
            writeLengthPrefixed(out, roomId.value.toByteArray(Charsets.UTF_8))
            writeLengthPrefixed(out, peerId.value.toByteArray(Charsets.UTF_8))
            writeLengthPrefixed(out, hpkePublicKey.keysetBytes)
        }
        return baos.toByteArray()
    }

    fun signBinding(
        identityHandle: DeviceIdentityHandle,
        roomId: RoomId,
        hpkePublicKey: HpkePublicKey
    ): ByteArray {
        val payload = buildCanonicalPayload(roomId, identityHandle.publicIdentity.peerId, hpkePublicKey)
        return identityHandle.sign(payload)
    }

    fun verifyBinding(
        pinnedIdentity: PeerPublicIdentity,
        roomId: RoomId,
        hpkePublicKey: HpkePublicKey,
        signature: ByteArray
    ): Boolean {
        if (signature.isEmpty()) return false
        val payload = buildCanonicalPayload(roomId, pinnedIdentity.peerId, hpkePublicKey)
        return IdentitySignatureVerifier.verify(pinnedIdentity, payload, signature)
    }

    private fun writeLengthPrefixed(out: DataOutputStream, bytes: ByteArray) {
        out.writeInt(bytes.size)
        out.write(bytes)
    }
}

/**
 * بسته‌بندی و رمزگشایی محموله‌های خصوصی بازیکن / وضعیت مخفی بازی (لایه‌های ۲ و ۴ `STRICT_PRIVACY`)
 * با استفاده از **HPKE (RFC 9180)** در Google Tink 1.16.0 (`DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM`)
 * مطابق `docs/PHASES.md` و `docs/ARCHITECTURE.md`.
 *
 * هر محموله خصوصی به کانتکست کانونیکال (`roomId`, `purpose`, `recipientPeerId`) مقید می‌شود تا
 * قابل بازپخش یا انتقال به اتاق، نقش یا گیرنده دیگر نباشد.
 */
object PrivatePayloadSealer {

    private const val HPKE_KEY_TEMPLATE_NAME = "DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM"
    private val CONTEXT_DOMAIN = "JAMBAZI-HPKE-V1".toByteArray(Charsets.UTF_8)

    @Volatile
    private var registered: Boolean = false

    private fun ensureRegistered() {
        if (!registered) {
            synchronized(this) {
                if (!registered) {
                    HybridConfig.register()
                    registered = true
                }
            }
        }
    }

    /**
     * جفت‌کلید HPKE موقت یا پایدار دستگاه برای دریافت محموله‌های خصوصی یک گیرنده.
     */
    class HpkeRecipientKeyPair internal constructor(
        private val privateHandle: KeysetHandle
    ) {
        fun exportPublicKeysetBytes(): ByteArray {
            val publicHandle = privateHandle.publicKeysetHandle
            return TinkProtoKeysetFormat.serializeKeysetWithoutSecret(publicHandle)
        }

        fun exportPublicKey(): HpkePublicKey = HpkePublicKey(exportPublicKeysetBytes())

        /**
         * سریال‌سازی رمزنگاری‌شده جفت‌کلید خصوصی HPKE با کلید اصلی AEAD (مانند `AndroidKeyStore`)
         * جهت ذخیره‌سازی امن در حال سکون بدون نوشتن هیچ کلید خصوصی متن‌ساده روی دیسک.
         */
        fun serializeEncrypted(masterAead: Aead, associatedData: ByteArray): ByteArray {
            ensureRegistered()
            return TinkProtoKeysetFormat.serializeEncryptedKeyset(privateHandle, masterAead, associatedData)
        }

        fun open(
            ciphertext: ByteArray,
            roomId: RoomId,
            purpose: String,
            recipientPeerId: PeerId
        ): Result<ByteArray> {
            ensureRegistered()
            return try {
                val decryptor = privateHandle.getPrimitive(RegistryConfiguration.get(), HybridDecrypt::class.java)
                val contextInfo = buildContextInfo(roomId, purpose, recipientPeerId)
                Result.success(decryptor.decrypt(ciphertext, contextInfo))
            } catch (e: GeneralSecurityException) {
                Result.failure(e)
            }
        }
    }

    fun generateRecipientKeyPair(): HpkeRecipientKeyPair {
        ensureRegistered()
        val handle = KeysetHandle.generateNew(KeyTemplates.get(HPKE_KEY_TEMPLATE_NAME))
        return HpkeRecipientKeyPair(handle)
    }

    fun parseEncryptedRecipientKeyPair(
        encryptedKeysetBytes: ByteArray,
        masterAead: Aead,
        associatedData: ByteArray
    ): Result<HpkeRecipientKeyPair> {
        ensureRegistered()
        return try {
            val handle = TinkProtoKeysetFormat.parseEncryptedKeyset(
                encryptedKeysetBytes,
                masterAead,
                associatedData
            )
            // Validate both decrypt primitive and public exportability fail-closed
            handle.getPrimitive(RegistryConfiguration.get(), HybridDecrypt::class.java)
            handle.publicKeysetHandle.getPrimitive(RegistryConfiguration.get(), HybridEncrypt::class.java)
            Result.success(HpkeRecipientKeyPair(handle))
        } catch (e: GeneralSecurityException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }
    }

    fun validatePublicKeysetBytes(keysetBytes: ByteArray): Result<HpkePublicKey> {
        ensureRegistered()
        return try {
            val publicKey = HpkePublicKey(keysetBytes.copyOf())
            val publicHandle = TinkProtoKeysetFormat.parseKeysetWithoutSecret(publicKey.keysetBytes)
            publicHandle.getPrimitive(RegistryConfiguration.get(), HybridEncrypt::class.java)
            Result.success(publicKey)
        } catch (e: GeneralSecurityException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }
    }

    fun sealForRecipient(
        recipientPublicKeysetBytes: ByteArray,
        plaintext: ByteArray,
        roomId: RoomId,
        purpose: String,
        recipientPeerId: PeerId
    ): Result<ByteArray> {
        ensureRegistered()
        return try {
            val publicHandle = TinkProtoKeysetFormat.parseKeysetWithoutSecret(recipientPublicKeysetBytes)
            val encryptor = publicHandle.getPrimitive(RegistryConfiguration.get(), HybridEncrypt::class.java)
            val contextInfo = buildContextInfo(roomId, purpose, recipientPeerId)
            Result.success(encryptor.encrypt(plaintext, contextInfo))
        } catch (e: GeneralSecurityException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }
    }

    private fun buildContextInfo(
        roomId: RoomId,
        purpose: String,
        recipientPeerId: PeerId
    ): ByteArray {
        require(purpose.isNotBlank()) { "HPKE purpose must not be blank" }
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.write(CONTEXT_DOMAIN)
            writeUtf8(out, roomId.value)
            writeUtf8(out, purpose)
            writeUtf8(out, recipientPeerId.value)
        }
        return baos.toByteArray()
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }
}

/**
 * دروازه امنیتی پذیرش عضو در لایه حاکمیت اتاق و عضویت پویا Raft (فاز ۴ + فاز ۵):
 * هیچ همتای `UNVERIFIED`، `SAS_PENDING`، `REJECTED` یا `KEY_MISMATCH` اجازه ورود به
 * خوشه Raft (حتی به‌عنوان Learner) یا ارسال فرمان‌های حاکمیتی اتاق را ندارد.
 */
sealed interface AdmissionSecurityGateResult {
    data class Admitted(val record: PeerTrustRecord) : AdmissionSecurityGateResult
    data class Denied(
        val peerId: PeerId,
        val reason: SecurityRejectionReason,
        val status: PeerVerificationStatus
    ) : AdmissionSecurityGateResult
}

class PeerAdmissionSecurityGate(
    private val trustStore: PeerTrustStore
) {
    fun checkPeerEligibleForClusterAndGovernance(
        identity: PeerPublicIdentity
    ): AdmissionSecurityGateResult {
        val record = trustStore.getRecord(identity.peerId)
            ?: return AdmissionSecurityGateResult.Denied(
                peerId = identity.peerId,
                reason = SecurityRejectionReason.PEER_UNVERIFIED,
                status = PeerVerificationStatus.UNVERIFIED
            )
        if (!record.pinnedIdentity.hasSameKeyAs(identity)) {
            return AdmissionSecurityGateResult.Denied(
                peerId = identity.peerId,
                reason = SecurityRejectionReason.PEER_KEY_MISMATCH,
                status = PeerVerificationStatus.KEY_MISMATCH
            )
        }
        return when (record.status) {
            PeerVerificationStatus.VERIFIED -> AdmissionSecurityGateResult.Admitted(record)
            PeerVerificationStatus.KEY_MISMATCH -> AdmissionSecurityGateResult.Denied(
                peerId = identity.peerId,
                reason = SecurityRejectionReason.PEER_KEY_MISMATCH,
                status = PeerVerificationStatus.KEY_MISMATCH
            )
            PeerVerificationStatus.REJECTED -> AdmissionSecurityGateResult.Denied(
                peerId = identity.peerId,
                reason = SecurityRejectionReason.PEER_REJECTED,
                status = PeerVerificationStatus.REJECTED
            )
            PeerVerificationStatus.UNVERIFIED,
            PeerVerificationStatus.SAS_PENDING -> AdmissionSecurityGateResult.Denied(
                peerId = identity.peerId,
                reason = SecurityRejectionReason.PEER_UNVERIFIED,
                status = record.status
            )
        }
    }
}
