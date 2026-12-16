package com.example.security

import com.example.governance.RoomId
import com.example.raft.core.LogicalClock
import com.google.crypto.tink.subtle.X25519
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class HandshakeSasAndIdentityTest {

    @Test
    fun deterministicPeerIdDerivation_andSpoofedPeerIdRejected() {
        val store = InMemoryIdentityStore(DeterministicSecurityRandom(101L))
        val edHandle = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val ecHandle = store.getOrCreateIdentity("bob", IdentityKeyAlgorithm.ECDSA_P256)

        val derivedEd1 = PeerId.deriveFromPublicKey(IdentityKeyAlgorithm.ED25519, edHandle.publicIdentity.publicKeyBytes)
        val derivedEd2 = PeerId.deriveFromPublicKey(IdentityKeyAlgorithm.ED25519, edHandle.publicIdentity.publicKeyBytes)
        assertEquals(derivedEd1, derivedEd2)
        assertEquals(edHandle.publicIdentity.peerId, derivedEd1)
        assertNotEquals(edHandle.publicIdentity.peerId, ecHandle.publicIdentity.peerId)

        // Attempting to claim Alice's PeerId using Bob's public key MUST fail closed
        val attackerHandle = store.getOrCreateIdentity("mallory", IdentityKeyAlgorithm.ED25519)
        try {
            PeerPublicIdentity(
                peerId = edHandle.publicIdentity.peerId,
                algorithm = IdentityKeyAlgorithm.ED25519,
                publicKeyBytes = attackerHandle.publicIdentity.publicKeyBytes
            )
            fail("Expected IllegalArgumentException for spoofed PeerId binding")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }

    @Test
    fun mutualAuthAndSasConfirmation_succeedsForBothEd25519AndEcdsaP256() {
        for (algorithm in listOf(IdentityKeyAlgorithm.ED25519, IdentityKeyAlgorithm.ECDSA_P256)) {
            val clock = LogicalClock(1_000L)
            val random = DeterministicSecurityRandom(200L + algorithm.wireCode)
            val aliceStore = InMemoryIdentityStore(random)
            val bobStore = InMemoryIdentityStore(random)
            val alice = aliceStore.getOrCreateIdentity("alice", algorithm)
            val bob = bobStore.getOrCreateIdentity("bob", algorithm)

            val aliceTrust = InMemoryPeerTrustStore()
            val bobTrust = InMemoryPeerTrustStore()
            val roomId = RoomId("room-persian-امن")
            val sessionId = SessionId("session-${algorithm.name}")

            val initHs = HandshakeSession(
                role = HandshakeRole.INITIATOR,
                roomId = roomId,
                sessionId = sessionId,
                localIdentityHandle = alice,
                trustStore = aliceTrust,
                clock = clock,
                random = random,
                expectedRemoteParticipantKey = "player-bob"
            )
            val respHs = HandshakeSession(
                role = HandshakeRole.RESPONDER,
                roomId = roomId,
                sessionId = sessionId,
                localIdentityHandle = bob,
                trustStore = bobTrust,
                clock = clock,
                random = random,
                expectedRemoteParticipantKey = "player-alice"
            )

            val clientHello = (initHs.createClientHello() as HandshakeStepResult.Success).value
            assertEquals(HandshakePhase.CLIENT_HELLO_SENT, initHs.phase)
            assertFalse(initHs.isEphemeralPrivateKeyZeroized())

            val serverHello = (respHs.handleClientHello(clientHello) as HandshakeStepResult.Success).value
            assertEquals(HandshakePhase.SERVER_HELLO_SENT, respHs.phase)
            // Responder ephemeral private key MUST be zeroized immediately after shared secret derivation
            assertTrue(respHs.isEphemeralPrivateKeyZeroized())

            val clientFinish = (initHs.handleServerHello(serverHello) as HandshakeStepResult.Success).value
            assertEquals(HandshakePhase.AWAITING_SAS_CONFIRMATION, initHs.phase)
            // Initiator ephemeral private key MUST be zeroized immediately after shared secret derivation
            assertTrue(initHs.isEphemeralPrivateKeyZeroized())

            val respSas = (respHs.handleClientFinish(clientFinish) as HandshakeStepResult.Success).value
            val initSas = requireNotNull(initHs.sasCode)
            assertEquals(HandshakePhase.AWAITING_SAS_CONFIRMATION, respHs.phase)
            assertTrue(initSas.matchesConstantTime(respSas))
            assertTrue(initSas.toPersianDisplay().contains("-"))

            // Before SAS confirmation, trust status is SAS_PENDING and channels MUST NOT allow traffic
            assertEquals(PeerVerificationStatus.SAS_PENDING, aliceTrust.getRecord(bob.publicIdentity.peerId)?.status)
            assertEquals(PeerVerificationStatus.SAS_PENDING, bobTrust.getRecord(alice.publicIdentity.peerId)?.status)
            val lockedChannel = requireNotNull(initHs.openUnverifiedChannelForGateCheck())
            val blockedSeal = lockedChannel.seal("سلام محرمانه".toByteArray())
            assertTrue(blockedSeal is FrameSealResult.Rejected)
            assertEquals(SecurityRejectionReason.PEER_UNVERIFIED, (blockedSeal as FrameSealResult.Rejected).reason)
            lockedChannel.closeAndZeroize()

            // Explicit SAS confirmation unlocks verified channels and pins identities
            val aliceChannel = (initHs.confirmSasMatch() as HandshakeStepResult.Success).value
            val bobChannel = (respHs.confirmSasMatch() as HandshakeStepResult.Success).value
            assertEquals(HandshakePhase.VERIFIED, initHs.phase)
            assertEquals(HandshakePhase.VERIFIED, respHs.phase)
            assertTrue(aliceTrust.isVerifiedForIdentity(bob.publicIdentity))
            assertTrue(bobTrust.isVerifiedForIdentity(alice.publicIdentity))

            val payload = "پیام رمزنگاری‌شده با ${algorithm.name}".toByteArray(Charsets.UTF_8)
            val sealed = (aliceChannel.seal(payload) as FrameSealResult.Sealed)
            val opened = (bobChannel.open(sealed.frameBytes) as FrameOpenResult.Opened)
            assertArrayEquals(payload, opened.plaintext)

            val reply = "پاسخ تأییدشده".toByteArray(Charsets.UTF_8)
            val sealedReply = (bobChannel.seal(reply) as FrameSealResult.Sealed)
            val openedReply = (aliceChannel.open(sealedReply.frameBytes) as FrameOpenResult.Opened)
            assertArrayEquals(reply, openedReply.plaintext)

            aliceChannel.closeAndZeroize()
            bobChannel.closeAndZeroize()
        }
    }

    @Test
    fun forwardSecrecy_twoSessionsProduceDistinctEphemeralKeysSasAndCiphertexts() {
        val clock = LogicalClock(5_000L)
        val random = DeterministicSecurityRandom(303L)
        val store = InMemoryIdentityStore(random)
        val alice = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val bob = store.getOrCreateIdentity("bob", IdentityKeyAlgorithm.ED25519)
        val aliceTrust = InMemoryPeerTrustStore()
        val bobTrust = InMemoryPeerTrustStore()
        val roomId = RoomId("room-fs")

        fun runSession(sessionName: String): Triple<ByteArray, SasCode, ByteArray> {
            val sid = SessionId(sessionName)
            val initHs = HandshakeSession(HandshakeRole.INITIATOR, roomId, sid, alice, aliceTrust, clock, random)
            val respHs = HandshakeSession(HandshakeRole.RESPONDER, roomId, sid, bob, bobTrust, clock, random)
            val ch = (initHs.createClientHello() as HandshakeStepResult.Success).value
            val sh = (respHs.handleClientHello(ch) as HandshakeStepResult.Success).value
            val cf = (initHs.handleServerHello(sh) as HandshakeStepResult.Success).value
            val sas = (respHs.handleClientFinish(cf) as HandshakeStepResult.Success).value
            assertTrue(initHs.isEphemeralPrivateKeyZeroized())
            assertTrue(respHs.isEphemeralPrivateKeyZeroized())
            val initChan = (initHs.confirmSasMatch() as HandshakeStepResult.Success).value
            val respChan = (respHs.confirmSasMatch() as HandshakeStepResult.Success).value
            val sealed = (initChan.seal("identical-plaintext".toByteArray()) as FrameSealResult.Sealed)
            val opened = (respChan.open(sealed.frameBytes) as FrameOpenResult.Opened)
            assertEquals("identical-plaintext", String(opened.plaintext))
            initChan.closeAndZeroize()
            respChan.closeAndZeroize()
            return Triple(ch.initiatorEphemeralPublicKey, sas, sealed.frameBytes)
        }

        val (eph1, sas1, ct1) = runSession("sess-1")
        val (eph2, sas2, ct2) = runSession("sess-2")

        assertFalse(eph1.contentEquals(eph2))
        assertNotEquals(sas1, sas2)
        assertFalse(ct1.contentEquals(ct2))

        // Even with identical RoomId and SessionId, two fresh handshakes derive distinct session keys
        val sharedSid = SessionId("sess-same-id")
        val hs1Init = HandshakeSession(HandshakeRole.INITIATOR, roomId, sharedSid, alice, aliceTrust, clock, random)
        val hs1Resp = HandshakeSession(HandshakeRole.RESPONDER, roomId, sharedSid, bob, bobTrust, clock, random)
        val ch1 = (hs1Init.createClientHello() as HandshakeStepResult.Success).value
        val sh1 = (hs1Resp.handleClientHello(ch1) as HandshakeStepResult.Success).value
        val cf1 = (hs1Init.handleServerHello(sh1) as HandshakeStepResult.Success).value
        hs1Resp.handleClientFinish(cf1)
        val initChan1 = (hs1Init.confirmSasMatch() as HandshakeStepResult.Success).value
        val respChan1 = (hs1Resp.confirmSasMatch() as HandshakeStepResult.Success).value

        val hs2Init = HandshakeSession(HandshakeRole.INITIATOR, roomId, sharedSid, alice, aliceTrust, clock, random)
        val hs2Resp = HandshakeSession(HandshakeRole.RESPONDER, roomId, sharedSid, bob, bobTrust, clock, random)
        val ch2 = (hs2Init.createClientHello() as HandshakeStepResult.Success).value
        val sh2 = (hs2Resp.handleClientHello(ch2) as HandshakeStepResult.Success).value
        val cf2 = (hs2Init.handleServerHello(sh2) as HandshakeStepResult.Success).value
        hs2Resp.handleClientFinish(cf2)
        val initChan2 = (hs2Init.confirmSasMatch() as HandshakeStepResult.Success).value
        val respChan2 = (hs2Resp.confirmSasMatch() as HandshakeStepResult.Success).value

        val frameFromSession1 = (initChan1.seal("secret-session-1".toByteArray()) as FrameSealResult.Sealed).frameBytes
        // Session 2 responder has matching RoomId/SessionId/PeerIds, so rejection MUST happen at AEAD tag verification
        val crossOpen = respChan2.open(frameFromSession1) as FrameOpenResult.Rejected
        assertEquals(SecurityRejectionReason.AUTHENTICATION_TAG_FAILED, crossOpen.reason)

        initChan1.closeAndZeroize()
        respChan1.closeAndZeroize()
        initChan2.closeAndZeroize()
        respChan2.closeAndZeroize()
    }

    @Test
    fun mitmSubstitutionAndSignatureTampering_rejectedAndCausesSasDivergence() {
        val clock = LogicalClock(10_000L)
        val random = DeterministicSecurityRandom(404L)
        val store = InMemoryIdentityStore(random)
        val alice = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val bob = store.getOrCreateIdentity("bob", IdentityKeyAlgorithm.ED25519)
        val mallory = store.getOrCreateIdentity("mallory", IdentityKeyAlgorithm.ED25519)
        val roomId = RoomId("room-mitm")
        val sid = SessionId("sess-mitm")

        // Case 1: Active attacker modifies responder ephemeral key in ServerHello -> signature verification MUST fail
        val initHs = HandshakeSession(HandshakeRole.INITIATOR, roomId, sid, alice, InMemoryPeerTrustStore(), clock, random)
        val respHs = HandshakeSession(HandshakeRole.RESPONDER, roomId, sid, bob, InMemoryPeerTrustStore(), clock, random)
        val ch = (initHs.createClientHello() as HandshakeStepResult.Success).value
        val sh = (respHs.handleClientHello(ch) as HandshakeStepResult.Success).value

        val attackerEphPub = X25519.publicFromPrivate(X25519.generatePrivateKey())
        val tamperedSh = HandshakeMessage.ServerHello(
            protocolVersion = sh.protocolVersion,
            roomId = sh.roomId,
            sessionId = sh.sessionId,
            responderIdentity = sh.responderIdentity,
            responderEphemeralPublicKey = attackerEphPub,
            responderNonce = sh.responderNonce,
            responderSignature = sh.responderSignature
        )
        val initResult = initHs.handleServerHello(tamperedSh)
        assertTrue(initResult is HandshakeStepResult.Rejected)
        assertEquals(SecurityRejectionReason.INVALID_SIGNATURE, (initResult as HandshakeStepResult.Rejected).reason)
        assertEquals(HandshakePhase.FAILED, initHs.phase)
        assertTrue(initHs.isEphemeralPrivateKeyZeroized())

        // Case 2: Active attacker runs full split MITM (Alice<->Mallory and Mallory<->Bob)
        // Even before pinning, out-of-band SAS codes MUST diverge so users detect MITM!
        val aliceMitm = HandshakeSession(HandshakeRole.INITIATOR, roomId, sid, alice, InMemoryPeerTrustStore(), clock, random)
        val malloryAsResp = HandshakeSession(HandshakeRole.RESPONDER, roomId, sid, mallory, InMemoryPeerTrustStore(), clock, random)
        val malloryAsInit = HandshakeSession(HandshakeRole.INITIATOR, roomId, sid, mallory, InMemoryPeerTrustStore(), clock, random)
        val bobMitm = HandshakeSession(HandshakeRole.RESPONDER, roomId, sid, bob, InMemoryPeerTrustStore(), clock, random)

        val chA = (aliceMitm.createClientHello() as HandshakeStepResult.Success).value
        val shM = (malloryAsResp.handleClientHello(chA) as HandshakeStepResult.Success).value
        val cfA = (aliceMitm.handleServerHello(shM) as HandshakeStepResult.Success).value
        malloryAsResp.handleClientFinish(cfA)

        val chM = (malloryAsInit.createClientHello() as HandshakeStepResult.Success).value
        val shB = (bobMitm.handleClientHello(chM) as HandshakeStepResult.Success).value
        val cfM = (malloryAsInit.handleServerHello(shB) as HandshakeStepResult.Success).value
        bobMitm.handleClientFinish(cfM)

        val aliceSas = requireNotNull(aliceMitm.sasCode)
        val bobSas = requireNotNull(bobMitm.sasCode)
        assertFalse("Split MITM MUST produce divergent SAS codes", aliceSas.matchesConstantTime(bobSas))

        // Alice rejects SAS mismatch -> peer marked REJECTED and secrets wiped
        aliceMitm.rejectSasMismatch()
        assertEquals(HandshakePhase.REJECTED, aliceMitm.phase)
        assertTrue(aliceMitm.isEphemeralPrivateKeyZeroized())

        // Case 3: Initiator ClientFinish signature tampering / impersonation -> responder rejects with INVALID_SIGNATURE
        val aliceTrust3 = InMemoryPeerTrustStore()
        val bobTrust3 = InMemoryPeerTrustStore()
        val hsInit3 = HandshakeSession(HandshakeRole.INITIATOR, roomId, SessionId("sess-cf-tamper"), alice, aliceTrust3, clock, random)
        val hsResp3 = HandshakeSession(HandshakeRole.RESPONDER, roomId, SessionId("sess-cf-tamper"), bob, bobTrust3, clock, random)
        val ch3 = (hsInit3.createClientHello() as HandshakeStepResult.Success).value
        val sh3 = (hsResp3.handleClientHello(ch3) as HandshakeStepResult.Success).value
        val cf3 = (hsInit3.handleServerHello(sh3) as HandshakeStepResult.Success).value
        val tamperedSig = cf3.initiatorSignature.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() }
        val cfTampered = HandshakeMessage.ClientFinish(
            protocolVersion = cf3.protocolVersion,
            roomId = cf3.roomId,
            sessionId = cf3.sessionId,
            initiatorSignature = tamperedSig
        )
        val cfRejected = hsResp3.handleClientFinish(cfTampered) as HandshakeStepResult.Rejected
        assertEquals(SecurityRejectionReason.INVALID_SIGNATURE, cfRejected.reason)
        assertEquals(HandshakePhase.FAILED, hsResp3.phase)
        assertTrue(hsResp3.isEphemeralPrivateKeyZeroized())

        // Case 4: Mallory impersonates Bob in ServerHello (Bob's PeerPublicIdentity signed by Mallory's private key)
        val hsInit4 = HandshakeSession(HandshakeRole.INITIATOR, roomId, SessionId("sess-impersonate"), alice, InMemoryPeerTrustStore(), clock, random)
        assertTrue(hsInit4.createClientHello() is HandshakeStepResult.Success)
        val fakeEphPub = X25519.publicFromPrivate(X25519.generatePrivateKey())
        val fakeNonce = random.nextBytes(SecurityConstants.HANDSHAKE_NONCE_SIZE_BYTES)
        val impersonatedSh = HandshakeMessage.ServerHello(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            roomId = roomId,
            sessionId = SessionId("sess-impersonate"),
            responderIdentity = bob.publicIdentity,
            responderEphemeralPublicKey = fakeEphPub,
            responderNonce = fakeNonce,
            responderSignature = mallory.sign("forged-transcript".toByteArray())
        )
        val impRejected = hsInit4.handleServerHello(impersonatedSh) as HandshakeStepResult.Rejected
        assertEquals(SecurityRejectionReason.INVALID_SIGNATURE, impRejected.reason)
        assertEquals(HandshakePhase.FAILED, hsInit4.phase)

        // Case 5: Reconnecting with a peer previously marked REJECTED fails closed with PEER_REJECTED
        val aliceRejectTrust = InMemoryPeerTrustStore()
        val hsRejInit = HandshakeSession(HandshakeRole.INITIATOR, roomId, SessionId("sess-rej-1"), alice, aliceRejectTrust, clock, random)
        val hsRejResp = HandshakeSession(HandshakeRole.RESPONDER, roomId, SessionId("sess-rej-1"), mallory, InMemoryPeerTrustStore(), clock, random)
        val chRej = (hsRejInit.createClientHello() as HandshakeStepResult.Success).value
        val shRej = (hsRejResp.handleClientHello(chRej) as HandshakeStepResult.Success).value
        assertTrue(hsRejInit.handleServerHello(shRej) is HandshakeStepResult.Success)
        hsRejInit.rejectSasMismatch()
        assertEquals(PeerVerificationStatus.REJECTED, aliceRejectTrust.getRecord(mallory.publicIdentity.peerId)?.status)

        val hsRetryInit = HandshakeSession(HandshakeRole.INITIATOR, roomId, SessionId("sess-rej-2"), alice, aliceRejectTrust, clock, random)
        val hsRetryResp = HandshakeSession(HandshakeRole.RESPONDER, roomId, SessionId("sess-rej-2"), mallory, InMemoryPeerTrustStore(), clock, random)
        val chRetry = (hsRetryInit.createClientHello() as HandshakeStepResult.Success).value
        val shRetry = (hsRetryResp.handleClientHello(chRetry) as HandshakeStepResult.Success).value
        val retryRejected = hsRetryInit.handleServerHello(shRetry) as HandshakeStepResult.Rejected
        assertEquals(SecurityRejectionReason.PEER_REJECTED, retryRejected.reason)
    }

    @Test
    fun tofuPinningKeyMismatch_failsClosedWhenPinnedParticipantSubstitutesStaticKey() {
        val clock = LogicalClock(20_000L)
        val random = DeterministicSecurityRandom(505L)
        val store = InMemoryIdentityStore(random)
        val alice = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val bobOriginal = store.getOrCreateIdentity("bob-original", IdentityKeyAlgorithm.ED25519)
        val bobImpostor = store.getOrCreateIdentity("bob-impostor", IdentityKeyAlgorithm.ED25519)
        val aliceTrust = InMemoryPeerTrustStore()
        val bobTrust = InMemoryPeerTrustStore()
        val roomId = RoomId("room-tofu")

        // First verified pairing binds participantKey "node-bob" -> bobOriginal static key
        val hs1Init = HandshakeSession(
            HandshakeRole.INITIATOR, roomId, SessionId("s1"), alice, aliceTrust, clock, random,
            expectedRemoteParticipantKey = "node-bob"
        )
        val hs1Resp = HandshakeSession(
            HandshakeRole.RESPONDER, roomId, SessionId("s1"), bobOriginal, bobTrust, clock, random,
            expectedRemoteParticipantKey = "node-alice"
        )
        val ch1 = (hs1Init.createClientHello() as HandshakeStepResult.Success).value
        val sh1 = (hs1Resp.handleClientHello(ch1) as HandshakeStepResult.Success).value
        val cf1 = (hs1Init.handleServerHello(sh1) as HandshakeStepResult.Success).value
        hs1Resp.handleClientFinish(cf1)
        val chAlice = (hs1Init.confirmSasMatch() as HandshakeStepResult.Success).value
        val chBob = (hs1Resp.confirmSasMatch() as HandshakeStepResult.Success).value

        assertTrue(aliceTrust.isVerifiedForIdentity(bobOriginal.publicIdentity))

        // Now an impostor claiming participantKey "node-bob" presents a different static key!
        val hs2Init = HandshakeSession(
            HandshakeRole.INITIATOR, roomId, SessionId("s2"), alice, aliceTrust, clock, random,
            expectedRemoteParticipantKey = "node-bob"
        )
        val hs2Resp = HandshakeSession(
            HandshakeRole.RESPONDER, roomId, SessionId("s2"), bobImpostor, InMemoryPeerTrustStore(), clock, random,
            expectedRemoteParticipantKey = "node-alice"
        )
        val ch2 = (hs2Init.createClientHello() as HandshakeStepResult.Success).value
        val sh2 = (hs2Resp.handleClientHello(ch2) as HandshakeStepResult.Success).value
        val rejected = hs2Init.handleServerHello(sh2)

        assertTrue(rejected is HandshakeStepResult.Rejected)
        assertEquals(SecurityRejectionReason.PEER_KEY_MISMATCH, (rejected as HandshakeStepResult.Rejected).reason)
        assertEquals(PeerVerificationStatus.KEY_MISMATCH, aliceTrust.getRecord(bobOriginal.publicIdentity.peerId)?.status)
        assertEquals(PeerVerificationStatus.KEY_MISMATCH, aliceTrust.getRecord(bobImpostor.publicIdentity.peerId)?.status)

        // Existing open channel for bobOriginal MUST immediately fail closed on seal & open after KEY_MISMATCH
        val bobFrame = (chBob.seal("late-packet".toByteArray()) as FrameSealResult.Sealed).frameBytes
        assertEquals(
            SecurityRejectionReason.PEER_KEY_MISMATCH,
            (chAlice.seal("blocked".toByteArray()) as FrameSealResult.Rejected).reason
        )
        assertEquals(
            SecurityRejectionReason.PEER_KEY_MISMATCH,
            (chAlice.open(bobFrame) as FrameOpenResult.Rejected).reason
        )
        chAlice.closeAndZeroize()
        chBob.closeAndZeroize()

        // Admission gate MUST deny both the compromised original and the impostor
        val gate = PeerAdmissionSecurityGate(aliceTrust)
        val deniedOrig = gate.checkPeerEligibleForClusterAndGovernance(bobOriginal.publicIdentity)
        val deniedImp = gate.checkPeerEligibleForClusterAndGovernance(bobImpostor.publicIdentity)
        assertTrue(deniedOrig is AdmissionSecurityGateResult.Denied)
        assertEquals(SecurityRejectionReason.PEER_KEY_MISMATCH, (deniedOrig as AdmissionSecurityGateResult.Denied).reason)
        assertTrue(deniedImp is AdmissionSecurityGateResult.Denied)
        assertEquals(SecurityRejectionReason.PEER_KEY_MISMATCH, (deniedImp as AdmissionSecurityGateResult.Denied).reason)
    }

    @Test
    fun handshakeTimeoutAndDowngradeAndCrossRoomRejection_enforcedDeterministically() {
        val clock = LogicalClock(100_000L)
        val random = DeterministicSecurityRandom(606L)
        val store = InMemoryIdentityStore(random)
        val alice = store.getOrCreateIdentity("alice", IdentityKeyAlgorithm.ED25519)
        val bob = store.getOrCreateIdentity("bob", IdentityKeyAlgorithm.ED25519)
        val roomA = RoomId("room-A")
        val roomB = RoomId("room-B")

        // 1. Timeout expiration
        val timedOutHs = HandshakeSession(
            role = HandshakeRole.INITIATOR,
            roomId = roomA,
            sessionId = SessionId("s-timeout"),
            localIdentityHandle = alice,
            trustStore = InMemoryPeerTrustStore(),
            clock = clock,
            random = random,
            timeoutMs = 5_000L
        )
        assertTrue(timedOutHs.createClientHello() is HandshakeStepResult.Success)
        clock.advanceBy(5_000L)
        assertTrue(timedOutHs.checkTimeout())
        assertEquals(HandshakePhase.TIMED_OUT, timedOutHs.phase)
        assertTrue(timedOutHs.isEphemeralPrivateKeyZeroized())

        // 2. Protocol version downgrade rejected
        val respDowngrade = HandshakeSession(
            HandshakeRole.RESPONDER, roomA, SessionId("s-ver"), bob, InMemoryPeerTrustStore(), clock, random
        )
        val badVerHello = HandshakeMessage.ClientHello(
            protocolVersion = 99,
            roomId = roomA,
            sessionId = SessionId("s-ver"),
            initiatorIdentity = alice.publicIdentity,
            initiatorEphemeralPublicKey = X25519.publicFromPrivate(X25519.generatePrivateKey()),
            initiatorNonce = random.nextBytes(32)
        )
        val verRes = respDowngrade.handleClientHello(badVerHello)
        assertEquals(SecurityRejectionReason.UNSUPPORTED_PROTOCOL_VERSION, (verRes as HandshakeStepResult.Rejected).reason)

        // 3. Cross-room ClientHello rejected
        val respCrossRoom = HandshakeSession(
            HandshakeRole.RESPONDER, roomB, SessionId("s-room"), bob, InMemoryPeerTrustStore(), clock, random
        )
        val roomAHello = HandshakeMessage.ClientHello(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            roomId = roomA,
            sessionId = SessionId("s-room"),
            initiatorIdentity = alice.publicIdentity,
            initiatorEphemeralPublicKey = X25519.publicFromPrivate(X25519.generatePrivateKey()),
            initiatorNonce = random.nextBytes(32)
        )
        val roomRes = respCrossRoom.handleClientHello(roomAHello)
        assertEquals(SecurityRejectionReason.ROOM_OR_SESSION_MISMATCH, (roomRes as HandshakeStepResult.Rejected).reason)

        // 4. All-zero low-order X25519 key rejected
        val respLowOrder = HandshakeSession(
            HandshakeRole.RESPONDER, roomA, SessionId("s-zero"), bob, InMemoryPeerTrustStore(), clock, random
        )
        val zeroKeyHello = HandshakeMessage.ClientHello(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            roomId = roomA,
            sessionId = SessionId("s-zero"),
            initiatorIdentity = alice.publicIdentity,
            initiatorEphemeralPublicKey = ByteArray(32),
            initiatorNonce = random.nextBytes(32)
        )
        val zeroRes = respLowOrder.handleClientHello(zeroKeyHello)
        assertEquals(SecurityRejectionReason.INVALID_EPHEMERAL_KEY, (zeroRes as HandshakeStepResult.Rejected).reason)
    }

    @Test
    fun tinkHpkePrivatePayloadSealer_bindsRoomPurposeAndRecipientAndRejectsTampering() {
        val store = InMemoryIdentityStore(DeterministicSecurityRandom(707L))
        val recipientPeer = store.getOrCreateIdentity("player-1", IdentityKeyAlgorithm.ED25519).publicIdentity.peerId
        val otherPeer = store.getOrCreateIdentity("player-2", IdentityKeyAlgorithm.ED25519).publicIdentity.peerId

        val recipientKp = PrivatePayloadSealer.generateRecipientKeyPair()
        val otherKp = PrivatePayloadSealer.generateRecipientKeyPair()
        val publicBytes = recipientKp.exportPublicKeysetBytes()
        val roomA = RoomId("room-mafia-1")
        val roomB = RoomId("room-mafia-2")
        val secretRole = "نقش مخفی: کارآگاه".toByteArray(Charsets.UTF_8)

        val sealed = PrivatePayloadSealer.sealForRecipient(
            recipientPublicKeysetBytes = publicBytes,
            plaintext = secretRole,
            roomId = roomA,
            purpose = "PRIVATE_ROLE_CARD",
            recipientPeerId = recipientPeer
        ).getOrThrow()

        // Valid open with exact context succeeds
        val opened = recipientKp.open(sealed, roomA, "PRIVATE_ROLE_CARD", recipientPeer).getOrThrow()
        assertArrayEquals(secretRole, opened)

        // Wrong room fails
        assertTrue(recipientKp.open(sealed, roomB, "PRIVATE_ROLE_CARD", recipientPeer).isFailure)
        // Wrong purpose fails
        assertTrue(recipientKp.open(sealed, roomA, "OTHER_PURPOSE", recipientPeer).isFailure)
        // Wrong recipient PeerId in context fails
        assertTrue(recipientKp.open(sealed, roomA, "PRIVATE_ROLE_CARD", otherPeer).isFailure)
        // Wrong private key fails
        assertTrue(otherKp.open(sealed, roomA, "PRIVATE_ROLE_CARD", recipientPeer).isFailure)
        // Tampered ciphertext fails
        val tampered = sealed.copyOf().also { it[it.lastIndex] = (it[it.lastIndex].toInt() xor 0x5A).toByte() }
        assertTrue(recipientKp.open(tampered, roomA, "PRIVATE_ROLE_CARD", recipientPeer).isFailure)

        // Distinct ephemeral encapsulation per seal call (identical plaintext -> distinct HPKE ciphertexts)
        val sealedAgain = PrivatePayloadSealer.sealForRecipient(
            recipientPublicKeysetBytes = publicBytes,
            plaintext = secretRole,
            roomId = roomA,
            purpose = "PRIVATE_ROLE_CARD",
            recipientPeerId = recipientPeer
        ).getOrThrow()
        assertFalse(sealed.contentEquals(sealedAgain))
        assertArrayEquals(secretRole, recipientKp.open(sealedAgain, roomA, "PRIVATE_ROLE_CARD", recipientPeer).getOrThrow())

        // Malformed public keyset bytes fail cleanly via Result.failure
        assertTrue(
            PrivatePayloadSealer.sealForRecipient(
                recipientPublicKeysetBytes = byteArrayOf(1, 2, 3, 4),
                plaintext = secretRole,
                roomId = roomA,
                purpose = "PRIVATE_ROLE_CARD",
                recipientPeerId = recipientPeer
            ).isFailure
        )
    }

    @Test
    fun peerAdmissionSecurityGate_enforcesFailClosedForEveryNonVerifiedStatus() {
        val store = InMemoryIdentityStore(DeterministicSecurityRandom(808L))
        val trust = InMemoryPeerTrustStore()
        val gate = PeerAdmissionSecurityGate(trust)

        val unknown = store.getOrCreateIdentity("unknown", IdentityKeyAlgorithm.ED25519).publicIdentity
        val pending = store.getOrCreateIdentity("pending", IdentityKeyAlgorithm.ED25519).publicIdentity
        val rejected = store.getOrCreateIdentity("rejected", IdentityKeyAlgorithm.ED25519).publicIdentity
        val verified = store.getOrCreateIdentity("verified", IdentityKeyAlgorithm.ED25519).publicIdentity

        // Unknown -> denied (UNVERIFIED)
        val rUnknown = gate.checkPeerEligibleForClusterAndGovernance(unknown) as AdmissionSecurityGateResult.Denied
        assertEquals(SecurityRejectionReason.PEER_UNVERIFIED, rUnknown.reason)
        assertEquals(PeerVerificationStatus.UNVERIFIED, rUnknown.status)

        // Observed -> SAS_PENDING -> denied
        trust.evaluateAndObservePeer(pending)
        val rPending = gate.checkPeerEligibleForClusterAndGovernance(pending) as AdmissionSecurityGateResult.Denied
        assertEquals(SecurityRejectionReason.PEER_UNVERIFIED, rPending.reason)
        assertEquals(PeerVerificationStatus.SAS_PENDING, rPending.status)

        // Rejected -> denied (PEER_REJECTED)
        trust.evaluateAndObservePeer(rejected)
        trust.markSasRejected(rejected.peerId)
        val rRejected = gate.checkPeerEligibleForClusterAndGovernance(rejected) as AdmissionSecurityGateResult.Denied
        assertEquals(SecurityRejectionReason.PEER_REJECTED, rRejected.reason)

        // Verified -> admitted
        trust.evaluateAndObservePeer(verified)
        trust.markSasVerified(verified.peerId, SasCode("123456", "a1b2c3d4"), 100L)
        val rVerified = gate.checkPeerEligibleForClusterAndGovernance(verified)
        assertTrue(rVerified is AdmissionSecurityGateResult.Admitted)
        assertNotNull((rVerified as AdmissionSecurityGateResult.Admitted).record.verifiedAtLogicalMs)
    }
}
