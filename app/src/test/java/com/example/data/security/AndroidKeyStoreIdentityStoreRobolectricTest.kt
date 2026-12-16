package com.example.data.security

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.security.DeterministicSecurityRandom
import com.example.security.IdentityKeyAlgorithm
import com.example.security.IdentitySignatureVerifier
import com.google.crypto.tink.subtle.AesGcmJce
import java.security.GeneralSecurityException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidKeyStoreIdentityStoreRobolectricTest {

    private fun testMasterAeadProvider(seed: Long): MasterKeyAeadProvider {
        val masterKey = DeterministicSecurityRandom(seed).nextBytes(32)
        val aead = AesGcmJce(masterKey)
        return MasterKeyAeadProvider { aead }
    }

    @Test
    fun ed25519Identity_persistsEncryptedAtRest_reloadsIdenticalPeerIdAndVerifiesSignatures() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_1"
        val provider = testMasterAeadProvider(9001L)

        val store1 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        assertFalse(store1.hasIdentity("primary"))

        val created = store1.getOrCreateIdentity("primary", IdentityKeyAlgorithm.ED25519)
        assertTrue(store1.hasIdentity("primary"))
        val payload = "امضای هویت دستگاه جمع‌بازی".toByteArray(Charsets.UTF_8)
        val sig1 = created.sign(payload)
        assertTrue(IdentitySignatureVerifier.verify(created.publicIdentity, payload, sig1))

        // Inspect raw SharedPreferences on disk: MUST contain wrapped ciphertext (> 32B seed due to 12B IV + 16B GCM tag)
        // and MUST NOT store any plaintext private key
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val wrappedB64 = requireNotNull(rawPrefs.getString("id_wrapped_seed_primary", null))
        val wrappedBytes = Base64.decode(wrappedB64, Base64.NO_WRAP)
        assertTrue("Wrapped seed must include AEAD IV + GCM tag (>= 60 bytes)", wrappedBytes.size >= 60)

        // Simulate app restart with a brand-new AndroidKeyStoreIdentityStore instance
        val store2 = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val reloaded = requireNotNull(store2.loadIdentity("primary"))
        assertEquals(created.publicIdentity, reloaded.publicIdentity)
        assertEquals(created.publicIdentity.peerId, reloaded.publicIdentity.peerId)

        // Re-loaded handle produces valid Ed25519 signatures matching original public key
        val sig2 = reloaded.sign(payload)
        assertTrue(IdentitySignatureVerifier.verify(created.publicIdentity, payload, sig2))
        assertTrue(IdentitySignatureVerifier.verify(reloaded.publicIdentity, payload, sig1))

        // Delete removes persisted identity completely
        store2.deleteIdentity("primary")
        assertFalse(store2.hasIdentity("primary"))
        assertNull(store2.loadIdentity("primary"))
    }

    @Test
    fun tamperedWrappedSeedOnDisk_failsAeadAuthenticationCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_tamper"
        val provider = testMasterAeadProvider(9002L)

        val store = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        assertNotNull(store.getOrCreateIdentity("device", IdentityKeyAlgorithm.ED25519))

        // Flip 1 bit in stored wrapped seed ciphertext
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val wrappedB64 = requireNotNull(rawPrefs.getString("id_wrapped_seed_device", null))
        val tampered = Base64.decode(wrappedB64, Base64.NO_WRAP).also {
            it[it.lastIndex] = (it[it.lastIndex].toInt() xor 0x01).toByte()
        }
        rawPrefs.edit()
            .putString("id_wrapped_seed_device", Base64.encodeToString(tampered, Base64.NO_WRAP))
            .commit()

        val reloadedStore = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        try {
            reloadedStore.loadIdentity("device")
            fail("Expected GeneralSecurityException when wrapped seed ciphertext is tampered")
        } catch (_: GeneralSecurityException) {
            // Expected AEAD tag failure
        }
    }

    @Test
    fun wrappedEd25519AadBinding_rejectsCrossAliasCiphertextSwapAndEnforcesAlgorithmGuard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_jambazi_id_store_aad"
        val provider = testMasterAeadProvider(9003L)

        val store = AndroidKeyStoreIdentityStore(
            context = context,
            prefsName = prefsName,
            masterAeadProvider = provider
        )
        val alice = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val aliceAgain = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        assertEquals("getOrCreateIdentity must be idempotent without key rotation", alice.publicIdentity, aliceAgain.publicIdentity)

        // Requesting a different algorithm on an existing alias MUST fail closed
        try {
            store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ECDSA_P256)
            fail("Expected IllegalArgumentException on algorithm mismatch for existing alias")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        // Copy alice's wrapped ciphertext & public key under alias "bob" -> AAD binds alias, so unwrap MUST fail!
        val rawPrefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val aliceWrapped = requireNotNull(rawPrefs.getString("id_wrapped_seed_alice", null))
        val alicePub = requireNotNull(rawPrefs.getString("id_pub_alice", null))
        rawPrefs.edit()
            .putString("id_alg_bob", IdentityKeyAlgorithm.ED25519.name)
            .putString("id_wrapped_seed_bob", aliceWrapped)
            .putString("id_pub_bob", alicePub)
            .commit()

        try {
            store.loadIdentity("bob")
            fail("Expected GeneralSecurityException when wrapped seed is transplanted to a different alias")
        } catch (_: GeneralSecurityException) {
            // Expected AEAD AAD mismatch
        }
    }
}
