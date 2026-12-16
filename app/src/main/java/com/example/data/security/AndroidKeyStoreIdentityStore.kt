package com.example.data.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.security.DeviceIdentityHandle
import com.example.security.HpkeKeyStoreBackend
import com.example.security.IdentityKeyAlgorithm
import com.example.security.KeyStoreBackend
import com.example.security.PeerPublicIdentity
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityConstants
import com.google.crypto.tink.Aead
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeystoreKmsClient
import com.google.crypto.tink.subtle.Ed25519Sign
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * فراهم‌کننده کلید اصلی AEAD برای پیچیدن (wrapping) کلیدهای Ed25519 در حال سکون.
 * - در دستگاه واقعی اندروید: [AndroidKeyStoreMasterAeadProvider] از کلید سخت‌افزاری AES-256-GCM
 *   درون `AndroidKeyStore` (از طریق Tink `AndroidKeystoreKmsClient`) استفاده می‌کند.
 * - در آزمون‌های Robolectric/JVM (که TEE/StrongBox واقعی ندارند): می‌توان AEAD محلی تزریق کرد
 *   تا رمزنگاری در حال سکون، قید AAD، عدم ذخیره متن ساده و بازیابی کامل پس از بازگشایی آزموده شود.
 */
fun interface MasterKeyAeadProvider {
    fun getOrCreateMasterAead(masterKeyAlias: String): Aead
}

/**
 * پیاده‌سازی تولیدی [MasterKeyAeadProvider] با استفاده از `AndroidKeyStore` و Google Tink 1.16.0.
 */
class AndroidKeyStoreMasterAeadProvider : MasterKeyAeadProvider {
    override fun getOrCreateMasterAead(masterKeyAlias: String): Aead {
        AeadConfig.register()
        val keyUri = "android-keystore://$masterKeyAlias"
        return AndroidKeystoreKmsClient.getOrGenerateNewAeadKey(keyUri)
    }
}

/**
 * آداپتور تولیدی اندروید برای [KeyStoreBackend] با ایزوله‌سازی کامل از موتور خالص `com.example.security`:
 *
 * 1. **حالت `ECDSA_P256` (هم‌راستا با `docs/PHASES.md` و `docs/ARCHITECTURE.md`):**
 *    کلید خصوصی `secp256r1` مستقیماً درون سخت‌افزار `AndroidKeyStore` (`PURPOSE_SIGN | PURPOSE_VERIFY`,
 *    `DIGEST_SHA256`) تولید و نگهداری می‌شود و **هرگز** به حافظه برنامه یا دیسک استخراج نمی‌شود.
 * 2. **حالت `ED25519` (کلید Tink Ed25519 پیچیده‌شده با کلید اصلی AndroidKeyStore):**
 *    بذر ۳۲ بایتی Ed25519 با `SecureRandom` تولید و بلافاصله با کلید اصلی AES-256-GCM درون
 *    `AndroidKeyStore` (و AAD مقید به نام alias و نسخه قالب) رمزنگاری و در `SharedPreferences`
 *    خصوصی (`MODE_PRIVATE` و مستثنا از پشتیبان‌گیری ابری و انتقال دستگاه مطابق سیاست `STRICT_PRIVACY`)
 *    ذخیره می‌شود. هیچ کلید خصوصی به صورت متن ساده روی دیسک ذخیره نمی‌گردد.
 */
class AndroidKeyStoreIdentityStore(
    context: Context,
    private val prefsName: String = DEFAULT_PREFS_NAME,
    private val masterKeyAlias: String = DEFAULT_MASTER_KEY_ALIAS,
    private val masterAeadProvider: MasterKeyAeadProvider = AndroidKeyStoreMasterAeadProvider(),
    private val secureRandom: SecureRandom = SecureRandom()
) : KeyStoreBackend, HpkeKeyStoreBackend {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun getOrCreateIdentity(
        alias: String,
        algorithm: IdentityKeyAlgorithm
    ): DeviceIdentityHandle {
        require(alias.isNotBlank()) { "Key alias must not be blank" }
        loadIdentity(alias)?.let { existing ->
            require(existing.publicIdentity.algorithm == algorithm) {
                "Alias '$alias' already stores ${existing.publicIdentity.algorithm}, requested $algorithm"
            }
            return existing
        }
        return when (algorithm) {
            IdentityKeyAlgorithm.ED25519 -> createAndWrapEd25519(alias)
            IdentityKeyAlgorithm.ECDSA_P256 -> createHardwareBackedEcdsaP256(alias)
        }
    }

    override fun loadIdentity(alias: String): DeviceIdentityHandle? {
        require(alias.isNotBlank()) { "Key alias must not be blank" }
        val storedAlgorithmName = prefs.getString(algKey(alias), null)
        if (storedAlgorithmName == IdentityKeyAlgorithm.ED25519.name) {
            return loadWrappedEd25519(alias)
        }
        if (storedAlgorithmName == IdentityKeyAlgorithm.ECDSA_P256.name) {
            return loadHardwareBackedEcdsaP256(alias)
        }
        return loadHardwareBackedEcdsaP256(alias)
    }

    override fun hasIdentity(alias: String): Boolean {
        if (prefs.contains(algKey(alias))) return true
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER).apply { load(null) }
            ks.containsAlias(keystoreAliasFor(alias))
        } catch (_: Exception) {
            false
        }
    }

    override fun deleteIdentity(alias: String) {
        prefs.edit()
            .remove(algKey(alias))
            .remove(wrappedSeedKey(alias))
            .remove(pubKey(alias))
            .commit()
        try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER).apply { load(null) }
            val ksAlias = keystoreAliasFor(alias)
            if (ks.containsAlias(ksAlias)) {
                ks.deleteEntry(ksAlias)
            }
        } catch (_: Exception) {
            // Keystore unavailable (e.g. JVM Robolectric without AndroidKeyStore provider)
        }
    }

    override fun getOrCreateHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        loadHpkeKeyPair(alias)?.let { return it }
        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val generated = PrivatePayloadSealer.generateRecipientKeyPair()
        val wrappedKeyset = generated.serializeEncrypted(masterAead, buildHpkeWrapAad(alias))
        val publicKeyset = generated.exportPublicKeysetBytes()
        val committed = prefs.edit()
            .putString(hpkeWrappedKey(alias), Base64.encodeToString(wrappedKeyset, Base64.NO_WRAP))
            .putString(hpkePubKey(alias), Base64.encodeToString(publicKeyset, Base64.NO_WRAP))
            .commit()
        check(committed) { "Failed to persist wrapped HPKE keypair for alias '$alias'" }
        return generated
    }

    override fun loadHpkeKeyPair(alias: String): PrivatePayloadSealer.HpkeRecipientKeyPair? {
        require(alias.isNotBlank()) { "HPKE key alias must not be blank" }
        val wrappedB64 = prefs.getString(hpkeWrappedKey(alias), null) ?: return null
        val storedPubB64 = prefs.getString(hpkePubKey(alias), null) ?: return null
        val wrappedBytes = Base64.decode(wrappedB64, Base64.NO_WRAP)
        val storedPubBytes = Base64.decode(storedPubB64, Base64.NO_WRAP)
        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val parsed = PrivatePayloadSealer.parseEncryptedRecipientKeyPair(
            encryptedKeysetBytes = wrappedBytes,
            masterAead = masterAead,
            associatedData = buildHpkeWrapAad(alias)
        ).getOrThrow()
        check(java.security.MessageDigest.isEqual(parsed.exportPublicKeysetBytes(), storedPubBytes)) {
            "Stored HPKE public key does not match unwrapped private keyset for alias '$alias'"
        }
        return parsed
    }

    override fun deleteHpkeKeyPair(alias: String) {
        prefs.edit()
            .remove(hpkeWrappedKey(alias))
            .remove(hpkePubKey(alias))
            .commit()
    }

    private fun createAndWrapEd25519(alias: String): DeviceIdentityHandle {
        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val seed = ByteArray(SecurityConstants.ED25519_SEED_SIZE_BYTES).also(secureRandom::nextBytes)
        val keyPair = Ed25519Sign.KeyPair.newKeyPairFromSeed(seed)
        val publicKeyBytes = keyPair.publicKey.copyOf()
        val wrappedSeed = masterAead.encrypt(seed, buildWrapAad(alias))
        val signer = Ed25519Sign(keyPair.privateKey)
        // صفرسازی بلافاصله بذر خام در حافظه پس از پیچیدن با کلید اصلی AEAD
        seed.fill(0)

        val committed = prefs.edit()
            .putString(algKey(alias), IdentityKeyAlgorithm.ED25519.name)
            .putString(wrappedSeedKey(alias), Base64.encodeToString(wrappedSeed, Base64.NO_WRAP))
            .putString(pubKey(alias), Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP))
            .commit()
        check(committed) { "Failed to persist wrapped Ed25519 identity for alias '$alias'" }

        val publicIdentity = PeerPublicIdentity.fromPublicKey(
            algorithm = IdentityKeyAlgorithm.ED25519,
            publicKeyBytes = publicKeyBytes
        )
        return object : DeviceIdentityHandle {
            override val publicIdentity: PeerPublicIdentity = publicIdentity
            override fun sign(data: ByteArray): ByteArray = signer.sign(data)
        }
    }

    private fun loadWrappedEd25519(alias: String): DeviceIdentityHandle? {
        val wrappedB64 = prefs.getString(wrappedSeedKey(alias), null) ?: return null
        val storedPubB64 = prefs.getString(pubKey(alias), null) ?: return null
        val wrappedBytes = Base64.decode(wrappedB64, Base64.NO_WRAP)
        val storedPubBytes = Base64.decode(storedPubB64, Base64.NO_WRAP)

        val masterAead = masterAeadProvider.getOrCreateMasterAead(masterKeyAlias)
        val unwrappedSeed = masterAead.decrypt(wrappedBytes, buildWrapAad(alias))
        val keyPair = Ed25519Sign.KeyPair.newKeyPairFromSeed(unwrappedSeed)
        val signer = Ed25519Sign(keyPair.privateKey)
        unwrappedSeed.fill(0)

        check(java.security.MessageDigest.isEqual(keyPair.publicKey, storedPubBytes)) {
            "Stored Ed25519 public key does not match unwrapped seed for alias '$alias'"
        }
        val publicIdentity = PeerPublicIdentity.fromPublicKey(
            algorithm = IdentityKeyAlgorithm.ED25519,
            publicKeyBytes = keyPair.publicKey
        )
        return object : DeviceIdentityHandle {
            override val publicIdentity: PeerPublicIdentity = publicIdentity
            override fun sign(data: ByteArray): ByteArray = signer.sign(data)
        }
    }

    private fun createHardwareBackedEcdsaP256(alias: String): DeviceIdentityHandle {
        val ksAlias = keystoreAliasFor(alias)
        val spec = KeyGenParameterSpec.Builder(
            ksAlias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()

        val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE_PROVIDER)
        kpg.initialize(spec)
        val keyPair = kpg.generateKeyPair()

        prefs.edit()
            .putString(algKey(alias), IdentityKeyAlgorithm.ECDSA_P256.name)
            .putString(pubKey(alias), Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP))
            .commit()

        val publicIdentity = PeerPublicIdentity.fromPublicKey(
            algorithm = IdentityKeyAlgorithm.ECDSA_P256,
            publicKeyBytes = keyPair.public.encoded
        )
        return HardwareEcdsaIdentityHandle(
            keystoreAlias = ksAlias,
            publicIdentity = publicIdentity
        )
    }

    private fun loadHardwareBackedEcdsaP256(alias: String): DeviceIdentityHandle? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER).apply { load(null) }
            val ksAlias = keystoreAliasFor(alias)
            val entry = ks.getEntry(ksAlias, null) as? KeyStore.PrivateKeyEntry ?: return null
            val publicIdentity = PeerPublicIdentity.fromPublicKey(
                algorithm = IdentityKeyAlgorithm.ECDSA_P256,
                publicKeyBytes = entry.certificate.publicKey.encoded
            )
            HardwareEcdsaIdentityHandle(
                keystoreAlias = ksAlias,
                publicIdentity = publicIdentity
            )
        } catch (_: Exception) {
            null
        }
    }

    private class HardwareEcdsaIdentityHandle(
        private val keystoreAlias: String,
        override val publicIdentity: PeerPublicIdentity
    ) : DeviceIdentityHandle {
        override fun sign(data: ByteArray): ByteArray {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER).apply { load(null) }
            val entry = ks.getEntry(keystoreAlias, null) as KeyStore.PrivateKeyEntry
            val signature = Signature.getInstance("SHA256withECDSA")
            signature.initSign(entry.privateKey)
            signature.update(data)
            return signature.sign()
        }
    }

    private fun buildWrapAad(alias: String): ByteArray =
        "JAMBAZI-ANDROID-IDSTORE-V1:$alias:${IdentityKeyAlgorithm.ED25519.name}".toByteArray(Charsets.UTF_8)

    private fun buildHpkeWrapAad(alias: String): ByteArray =
        "JAMBAZI-ANDROID-HPKESTORE-V1:$alias:X25519-HPKE".toByteArray(Charsets.UTF_8)

    private fun keystoreAliasFor(alias: String): String = "jambazi_id_ecdsa_$alias"
    private fun algKey(alias: String): String = "id_alg_$alias"
    private fun wrappedSeedKey(alias: String): String = "id_wrapped_seed_$alias"
    private fun pubKey(alias: String): String = "id_pub_$alias"
    private fun hpkeWrappedKey(alias: String): String = "hpke_wrapped_$alias"
    private fun hpkePubKey(alias: String): String = "hpke_pub_$alias"

    companion object {
        const val DEFAULT_PREFS_NAME: String = "jambazi_encrypted_identity_store"
        const val DEFAULT_MASTER_KEY_ALIAS: String = "jambazi_identity_master_aead_v1"
        private const val ANDROID_KEYSTORE_PROVIDER: String = "AndroidKeyStore"
    }
}
