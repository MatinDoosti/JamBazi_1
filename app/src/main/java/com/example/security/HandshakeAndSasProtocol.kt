package com.example.security

import com.example.governance.RoomId
import com.example.raft.core.RaftClock
import com.google.crypto.tink.subtle.Hkdf
import com.google.crypto.tink.subtle.X25519
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest

enum class HandshakeRole {
    INITIATOR,
    RESPONDER
}

enum class HandshakePhase {
    INITIAL,
    CLIENT_HELLO_SENT,
    SERVER_HELLO_SENT,
    AWAITING_SAS_CONFIRMATION,
    VERIFIED,
    REJECTED,
    TIMED_OUT,
    FAILED
}

/**
 * پیام‌های دست‌دادن احراز هویت متقابل (X25519 موقت + امضای هویت ایستا روی رونوشت کامل).
 */
sealed interface HandshakeMessage {
    val protocolVersion: Int
    val roomId: RoomId
    val sessionId: SessionId

    class ClientHello(
        override val protocolVersion: Int = SecurityConstants.PROTOCOL_VERSION,
        override val roomId: RoomId,
        override val sessionId: SessionId,
        val initiatorIdentity: PeerPublicIdentity,
        initiatorEphemeralPublicKey: ByteArray,
        initiatorNonce: ByteArray
    ) : HandshakeMessage {
        private val ephPub = initiatorEphemeralPublicKey.copyOf()
        private val nonce = initiatorNonce.copyOf()

        val initiatorEphemeralPublicKey: ByteArray
            get() = ephPub.copyOf()

        val initiatorNonce: ByteArray
            get() = nonce.copyOf()
    }

    class ServerHello(
        override val protocolVersion: Int = SecurityConstants.PROTOCOL_VERSION,
        override val roomId: RoomId,
        override val sessionId: SessionId,
        val responderIdentity: PeerPublicIdentity,
        responderEphemeralPublicKey: ByteArray,
        responderNonce: ByteArray,
        responderSignature: ByteArray
    ) : HandshakeMessage {
        private val ephPub = responderEphemeralPublicKey.copyOf()
        private val nonce = responderNonce.copyOf()
        private val sig = responderSignature.copyOf()

        val responderEphemeralPublicKey: ByteArray
            get() = ephPub.copyOf()

        val responderNonce: ByteArray
            get() = nonce.copyOf()

        val responderSignature: ByteArray
            get() = sig.copyOf()
    }

    class ClientFinish(
        override val protocolVersion: Int = SecurityConstants.PROTOCOL_VERSION,
        override val roomId: RoomId,
        override val sessionId: SessionId,
        initiatorSignature: ByteArray
    ) : HandshakeMessage {
        private val sig = initiatorSignature.copyOf()

        val initiatorSignature: ByteArray
            get() = sig.copyOf()
    }
}

sealed interface HandshakeStepResult<out T> {
    data class Success<T>(val value: T) : HandshakeStepResult<T>
    data class Rejected(
        val reason: SecurityRejectionReason,
        val detail: String
    ) : HandshakeStepResult<Nothing>
}

/**
 * نتیجه کامل دست‌دادن پس از احراز هویت متقابل، آماده برای تأیید SAS و ساخت کانال AEAD.
 */
class HandshakeCompletedMaterial internal constructor(
    val roomId: RoomId,
    val sessionId: SessionId,
    val localRole: HandshakeRole,
    val localIdentity: PeerPublicIdentity,
    val remoteIdentity: PeerPublicIdentity,
    val sasCode: SasCode,
    transcriptHash: ByteArray,
    initiatorToResponderKey: ByteArray,
    responderToInitiatorKey: ByteArray
) {
    private val transcriptHashBytes = transcriptHash.copyOf()
    private val i2rKey = initiatorToResponderKey.copyOf()
    private val r2iKey = responderToInitiatorKey.copyOf()
    private var zeroized: Boolean = false

    val transcriptHash: ByteArray
        get() = transcriptHashBytes.copyOf()

    internal fun copyInitiatorToResponderKey(): ByteArray {
        check(!zeroized) { "Handshake key material has already been zeroized" }
        return i2rKey.copyOf()
    }

    internal fun copyResponderToInitiatorKey(): ByteArray {
        check(!zeroized) { "Handshake key material has already been zeroized" }
        return r2iKey.copyOf()
    }

    fun isZeroized(): Boolean = zeroized

    fun zeroize() {
        i2rKey.fill(0)
        r2iKey.fill(0)
        zeroized = true
    }
}

/**
 * سازنده رونوشت کانونیکال باینری دست‌دادن و برنامه اشتقاق کلید HKDF-SHA256 (Google Tink 1.16.0).
 */
internal object HandshakeTranscriptAndKdf {

    fun buildCanonicalTranscript(
        protocolVersion: Int,
        roomId: RoomId,
        sessionId: SessionId,
        initiatorIdentity: PeerPublicIdentity,
        initiatorEphemeralPub: ByteArray,
        initiatorNonce: ByteArray,
        responderIdentity: PeerPublicIdentity,
        responderEphemeralPub: ByteArray,
        responderNonce: ByteArray
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.write(SecurityConstants.TRANSCRIPT_DOMAIN)
            out.writeInt(protocolVersion)
            writeUtf8(out, roomId.value)
            writeUtf8(out, sessionId.value)
            writeIdentity(out, initiatorIdentity)
            writeBytes(out, initiatorEphemeralPub)
            writeBytes(out, initiatorNonce)
            writeIdentity(out, responderIdentity)
            writeBytes(out, responderEphemeralPub)
            writeBytes(out, responderNonce)
        }
        return baos.toByteArray()
    }

    fun buildServerSignatureInput(canonicalTranscript: ByteArray): ByteArray {
        val sha = MessageDigest.getInstance("SHA-256")
        sha.update(SecurityConstants.SERVER_SIG_DOMAIN)
        sha.update(canonicalTranscript)
        return sha.digest()
    }

    fun buildClientSignatureInput(
        canonicalTranscript: ByteArray,
        responderSignature: ByteArray
    ): ByteArray {
        val sha = MessageDigest.getInstance("SHA-256")
        sha.update(SecurityConstants.CLIENT_SIG_DOMAIN)
        sha.update(canonicalTranscript)
        sha.update(responderSignature)
        return sha.digest()
    }

    fun hashTranscript(canonicalTranscript: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(canonicalTranscript)

    fun deriveKeysAndSas(
        sharedSecret: ByteArray,
        transcriptHash: ByteArray
    ): Triple<ByteArray, ByteArray, SasCode> {
        val i2rKey = Hkdf.computeHkdf(
            "HMACSHA256",
            sharedSecret,
            transcriptHash,
            SecurityConstants.HKDF_INFO_I2R,
            SecurityConstants.AEAD_KEY_SIZE_BYTES
        )
        val r2iKey = Hkdf.computeHkdf(
            "HMACSHA256",
            sharedSecret,
            transcriptHash,
            SecurityConstants.HKDF_INFO_R2I,
            SecurityConstants.AEAD_KEY_SIZE_BYTES
        )
        val sasMaterial = Hkdf.computeHkdf(
            "HMACSHA256",
            sharedSecret,
            transcriptHash,
            SecurityConstants.HKDF_INFO_SAS,
            SecurityConstants.AEAD_KEY_SIZE_BYTES
        )
        val sasCode = deriveSasCode(sasMaterial)
        sasMaterial.fill(0)
        return Triple(i2rKey, r2iKey, sasCode)
    }

    private fun deriveSasCode(sasMaterial: ByteArray): SasCode {
        val unsigned32 = ((sasMaterial[0].toLong() and 0xFFL) shl 24) or
            ((sasMaterial[1].toLong() and 0xFFL) shl 16) or
            ((sasMaterial[2].toLong() and 0xFFL) shl 8) or
            (sasMaterial[3].toLong() and 0xFFL)
        val sixDigits = (unsigned32 % SecurityConstants.SAS_MODULUS).toString().padStart(6, '0')
        val tokenHex = sasMaterial.copyOfRange(4, 8).joinToString("") { "%02x".format(it) }
        return SasCode(numericSixDigits = sixDigits, fingerprintTokenHex = tokenHex)
    }

    private fun writeIdentity(out: DataOutputStream, identity: PeerPublicIdentity) {
        writeUtf8(out, identity.peerId.value)
        out.writeByte(identity.algorithm.wireCode.toInt())
        writeBytes(out, identity.publicKeyBytes)
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun writeBytes(out: DataOutputStream, bytes: ByteArray) {
        out.writeInt(bytes.size)
        out.write(bytes)
    }
}

/**
 * ماشین وضعیت دست‌دادن احراز هویت متقابل + تأیید SAS برای یک جفت همتا در یک اتاق.
 *
 * ویژگی‌های امنیتی:
 * - محرمانگی پیش‌رو (Forward Secrecy): جفت‌کلید X25519 موقت تازه در هر نشست؛ صفرسازی کلید خصوصی موقت
 *   و راز اشتراکی بلافاصله پس از اشتقاق کلیدهای ترافیک.
 * - جداسازی کلیدهای جهتی (`i2r` / `r2i`) با HKDF-SHA256.
 * - پیوند نسخه پروتکل، `roomId` و `sessionId` در رونوشت امضاشده (دفع حملات downgrade و بین‌اتاقی).
 * - محافظت fail-closed در برابر جایگزینی کلید (`KEY_MISMATCH`) از طریق [PeerTrustStore].
 * - مسدود نگه داشتن ترافیک محافظت‌شده تا تأیید صریح [confirmSasMatch] (یا همتای قبلاً پین‌شده در صورت اجازه صریح).
 */
class HandshakeSession(
    val role: HandshakeRole,
    val roomId: RoomId,
    val sessionId: SessionId,
    private val localIdentityHandle: DeviceIdentityHandle,
    private val trustStore: PeerTrustStore,
    private val clock: RaftClock,
    private val random: SecurityRandom = CryptoSecureRandom(),
    private val timeoutMs: Long = SecurityConstants.DEFAULT_HANDSHAKE_TIMEOUT_MS,
    private val expectedRemoteParticipantKey: String? = null
) {
    val startedAtLogicalMs: Long = clock.nowMs()
    val deadlineLogicalMs: Long = startedAtLogicalMs + timeoutMs

    var phase: HandshakePhase = HandshakePhase.INITIAL
        private set

    var remoteIdentity: PeerPublicIdentity? = null
        private set

    var sasCode: SasCode? = null
        private set

    private var ephemeralPrivateKey: ByteArray? = null
    private var localEphemeralPublicKey: ByteArray? = null
    private var localNonce: ByteArray? = null

    private var pendingClientHello: HandshakeMessage.ClientHello? = null
    private var pendingCanonicalTranscript: ByteArray? = null
    private var pendingResponderSignature: ByteArray? = null
    private var pendingMaterial: HandshakeCompletedMaterial? = null

    /**
     * صرفاً برای آزمون‌های محرمانگی پیش‌رو: تأیید اینکه کلید خصوصی موقت پس از اشتقاق کلیدها صفرسازی شده است.
     */
    fun isEphemeralPrivateKeyZeroized(): Boolean = ephemeralPrivateKey == null

    /**
     * گام ۱ (آغازگر): تولید کلید X25519 موقت و نانس تازه و ساخت `ClientHello`.
     */
    fun createClientHello(): HandshakeStepResult<HandshakeMessage.ClientHello> {
        if (role != HandshakeRole.INITIATOR || phase != HandshakePhase.INITIAL) {
            return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "createClientHello requires INITIATOR in INITIAL")
        }
        if (isExpired()) {
            return timeout()
        }
        val ephPriv = generateX25519PrivateKey()
        val ephPub = X25519.publicFromPrivate(ephPriv)
        val nonce = random.nextBytes(SecurityConstants.HANDSHAKE_NONCE_SIZE_BYTES)

        ephemeralPrivateKey = ephPriv
        localEphemeralPublicKey = ephPub
        localNonce = nonce

        val hello = HandshakeMessage.ClientHello(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            roomId = roomId,
            sessionId = sessionId,
            initiatorIdentity = localIdentityHandle.publicIdentity,
            initiatorEphemeralPublicKey = ephPub,
            initiatorNonce = nonce
        )
        pendingClientHello = hello
        phase = HandshakePhase.CLIENT_HELLO_SENT
        return HandshakeStepResult.Success(hello)
    }

    /**
     * گام ۲ (پاسخ‌دهنده): بررسی `ClientHello`، بررسی مخزن اعتماد (`KEY_MISMATCH`),
     * تولید کلید X25519 موقت، اشتقاق کلیدها و امضای رونوشت.
     */
    fun handleClientHello(
        clientHello: HandshakeMessage.ClientHello
    ): HandshakeStepResult<HandshakeMessage.ServerHello> {
        if (role != HandshakeRole.RESPONDER || phase != HandshakePhase.INITIAL) {
            return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "handleClientHello requires RESPONDER in INITIAL")
        }
        if (isExpired()) {
            return timeout()
        }
        validateContextAndEphemeral(
            version = clientHello.protocolVersion,
            msgRoomId = clientHello.roomId,
            msgSessionId = clientHello.sessionId,
            ephemeralPub = clientHello.initiatorEphemeralPublicKey,
            nonce = clientHello.initiatorNonce
        )?.let { return it }

        if (clientHello.initiatorIdentity.peerId == localIdentityHandle.publicIdentity.peerId) {
            return fail(SecurityRejectionReason.PEER_IDENTITY_MISMATCH, "Cannot establish handshake with self")
        }

        evaluateTrustOrFail(clientHello.initiatorIdentity)?.let { return it }

        val ephPriv = generateX25519PrivateKey()
        val ephPub = X25519.publicFromPrivate(ephPriv)
        val responderNonce = random.nextBytes(SecurityConstants.HANDSHAKE_NONCE_SIZE_BYTES)

        val sharedSecret = computeValidatedSharedSecret(ephPriv, clientHello.initiatorEphemeralPublicKey)
            ?: run {
                ephPriv.fill(0)
                return fail(SecurityRejectionReason.INVALID_EPHEMERAL_KEY, "Invalid initiator X25519 public key")
            }
        // محرمانگی پیش‌رو: صفرسازی فوری کلید خصوصی موقت بلافاصله پس از محاسبه راز اشتراکی
        ephPriv.fill(0)
        ephemeralPrivateKey = null

        val canonicalTranscript = HandshakeTranscriptAndKdf.buildCanonicalTranscript(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            roomId = roomId,
            sessionId = sessionId,
            initiatorIdentity = clientHello.initiatorIdentity,
            initiatorEphemeralPub = clientHello.initiatorEphemeralPublicKey,
            initiatorNonce = clientHello.initiatorNonce,
            responderIdentity = localIdentityHandle.publicIdentity,
            responderEphemeralPub = ephPub,
            responderNonce = responderNonce
        )
        val serverSigInput = HandshakeTranscriptAndKdf.buildServerSignatureInput(canonicalTranscript)
        val serverSig = localIdentityHandle.sign(serverSigInput)

        val transcriptHash = HandshakeTranscriptAndKdf.hashTranscript(canonicalTranscript)
        val (i2rKey, r2iKey, derivedSas) = HandshakeTranscriptAndKdf.deriveKeysAndSas(sharedSecret, transcriptHash)
        sharedSecret.fill(0)

        remoteIdentity = clientHello.initiatorIdentity
        sasCode = derivedSas
        pendingCanonicalTranscript = canonicalTranscript
        pendingResponderSignature = serverSig
        pendingMaterial = HandshakeCompletedMaterial(
            roomId = roomId,
            sessionId = sessionId,
            localRole = HandshakeRole.RESPONDER,
            localIdentity = localIdentityHandle.publicIdentity,
            remoteIdentity = clientHello.initiatorIdentity,
            sasCode = derivedSas,
            transcriptHash = transcriptHash,
            initiatorToResponderKey = i2rKey,
            responderToInitiatorKey = r2iKey
        )
        i2rKey.fill(0)
        r2iKey.fill(0)

        phase = HandshakePhase.SERVER_HELLO_SENT
        return HandshakeStepResult.Success(
            HandshakeMessage.ServerHello(
                protocolVersion = SecurityConstants.PROTOCOL_VERSION,
                roomId = roomId,
                sessionId = sessionId,
                responderIdentity = localIdentityHandle.publicIdentity,
                responderEphemeralPublicKey = ephPub,
                responderNonce = responderNonce,
                responderSignature = serverSig
            )
        )
    }

    /**
     * گام ۳ (آغازگر): راستی‌آزمایی امضای پاسخ‌دهنده، اشتقاق کلیدها و SAS،
     * صفرسازی کلید خصوصی موقت و ارسال `ClientFinish`.
     */
    fun handleServerHello(
        serverHello: HandshakeMessage.ServerHello
    ): HandshakeStepResult<HandshakeMessage.ClientFinish> {
        if (role != HandshakeRole.INITIATOR || phase != HandshakePhase.CLIENT_HELLO_SENT) {
            return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "handleServerHello requires INITIATOR in CLIENT_HELLO_SENT")
        }
        if (isExpired()) {
            return timeout()
        }
        validateContextAndEphemeral(
            version = serverHello.protocolVersion,
            msgRoomId = serverHello.roomId,
            msgSessionId = serverHello.sessionId,
            ephemeralPub = serverHello.responderEphemeralPublicKey,
            nonce = serverHello.responderNonce
        )?.let { return it }

        if (serverHello.responderIdentity.peerId == localIdentityHandle.publicIdentity.peerId) {
            return fail(SecurityRejectionReason.PEER_IDENTITY_MISMATCH, "Cannot establish handshake with self")
        }

        evaluateTrustOrFail(serverHello.responderIdentity)?.let { return it }

        val clientHello = pendingClientHello
            ?: return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "Missing ClientHello state")

        val canonicalTranscript = HandshakeTranscriptAndKdf.buildCanonicalTranscript(
            protocolVersion = SecurityConstants.PROTOCOL_VERSION,
            roomId = roomId,
            sessionId = sessionId,
            initiatorIdentity = clientHello.initiatorIdentity,
            initiatorEphemeralPub = clientHello.initiatorEphemeralPublicKey,
            initiatorNonce = clientHello.initiatorNonce,
            responderIdentity = serverHello.responderIdentity,
            responderEphemeralPub = serverHello.responderEphemeralPublicKey,
            responderNonce = serverHello.responderNonce
        )
        val serverSigInput = HandshakeTranscriptAndKdf.buildServerSignatureInput(canonicalTranscript)
        val serverSigValid = IdentitySignatureVerifier.verify(
            identity = serverHello.responderIdentity,
            data = serverSigInput,
            signature = serverHello.responderSignature
        )
        if (!serverSigValid) {
            return fail(SecurityRejectionReason.INVALID_SIGNATURE, "Responder signature verification failed")
        }

        val myEphPriv = ephemeralPrivateKey
            ?: return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "Missing ephemeral private key")
        val sharedSecret = computeValidatedSharedSecret(myEphPriv, serverHello.responderEphemeralPublicKey)
            ?: run {
                zeroizeSecrets()
                return fail(SecurityRejectionReason.INVALID_EPHEMERAL_KEY, "Invalid responder X25519 public key")
            }
        // محرمانگی پیش‌رو: صفرسازی فوری کلید خصوصی موقت
        myEphPriv.fill(0)
        ephemeralPrivateKey = null

        val transcriptHash = HandshakeTranscriptAndKdf.hashTranscript(canonicalTranscript)
        val (i2rKey, r2iKey, derivedSas) = HandshakeTranscriptAndKdf.deriveKeysAndSas(sharedSecret, transcriptHash)
        sharedSecret.fill(0)

        val clientSigInput = HandshakeTranscriptAndKdf.buildClientSignatureInput(
            canonicalTranscript = canonicalTranscript,
            responderSignature = serverHello.responderSignature
        )
        val clientSig = localIdentityHandle.sign(clientSigInput)

        remoteIdentity = serverHello.responderIdentity
        sasCode = derivedSas
        pendingMaterial = HandshakeCompletedMaterial(
            roomId = roomId,
            sessionId = sessionId,
            localRole = HandshakeRole.INITIATOR,
            localIdentity = localIdentityHandle.publicIdentity,
            remoteIdentity = serverHello.responderIdentity,
            sasCode = derivedSas,
            transcriptHash = transcriptHash,
            initiatorToResponderKey = i2rKey,
            responderToInitiatorKey = r2iKey
        )
        i2rKey.fill(0)
        r2iKey.fill(0)

        phase = HandshakePhase.AWAITING_SAS_CONFIRMATION
        return HandshakeStepResult.Success(
            HandshakeMessage.ClientFinish(
                protocolVersion = SecurityConstants.PROTOCOL_VERSION,
                roomId = roomId,
                sessionId = sessionId,
                initiatorSignature = clientSig
            )
        )
    }

    /**
     * گام ۴ (پاسخ‌دهنده): راستی‌آزمایی امضای آغازگر در `ClientFinish` و ورود به وضعیت `AWAITING_SAS_CONFIRMATION`.
     */
    fun handleClientFinish(
        clientFinish: HandshakeMessage.ClientFinish
    ): HandshakeStepResult<SasCode> {
        if (role != HandshakeRole.RESPONDER || phase != HandshakePhase.SERVER_HELLO_SENT) {
            return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "handleClientFinish requires RESPONDER in SERVER_HELLO_SENT")
        }
        if (isExpired()) {
            return timeout()
        }
        if (clientFinish.protocolVersion != SecurityConstants.PROTOCOL_VERSION) {
            return fail(SecurityRejectionReason.UNSUPPORTED_PROTOCOL_VERSION, "Unsupported protocol version ${clientFinish.protocolVersion}")
        }
        if (clientFinish.roomId != roomId || clientFinish.sessionId != sessionId) {
            return fail(SecurityRejectionReason.ROOM_OR_SESSION_MISMATCH, "ClientFinish room/session mismatch")
        }
        val remote = remoteIdentity
            ?: return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "Missing remote identity")
        val transcript = pendingCanonicalTranscript
            ?: return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "Missing transcript")
        val serverSig = pendingResponderSignature
            ?: return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "Missing server signature")

        val clientSigInput = HandshakeTranscriptAndKdf.buildClientSignatureInput(transcript, serverSig)
        val valid = IdentitySignatureVerifier.verify(
            identity = remote,
            data = clientSigInput,
            signature = clientFinish.initiatorSignature
        )
        if (!valid) {
            return fail(SecurityRejectionReason.INVALID_SIGNATURE, "Initiator ClientFinish signature verification failed")
        }

        phase = HandshakePhase.AWAITING_SAS_CONFIRMATION
        val derivedSas = requireNotNull(sasCode)
        return HandshakeStepResult.Success(derivedSas)
    }

    /**
     * بررسی صریح انقضای مهلت دست‌دادن بر اساس ساعت منطقی قطعی.
     */
    fun checkTimeout(): Boolean {
        if (phase == HandshakePhase.VERIFIED || phase == HandshakePhase.REJECTED || phase == HandshakePhase.FAILED || phase == HandshakePhase.TIMED_OUT) {
            return phase == HandshakePhase.TIMED_OUT
        }
        if (isExpired()) {
            timeout()
            return true
        }
        return false
    }

    /**
     * تأیید صریح تطابق SAS توسط کاربر -> پین کردن همتا در [PeerTrustStore] و آزادسازی [SecureSessionChannel].
     */
    fun confirmSasMatch(
        maxMessagesPerSession: Long = SecurityConstants.DEFAULT_MAX_MESSAGES_PER_SESSION,
        replayWindowSize: Int = SecurityConstants.DEFAULT_REPLAY_WINDOW_SIZE
    ): HandshakeStepResult<SecureSessionChannel> {
        if (phase != HandshakePhase.AWAITING_SAS_CONFIRMATION) {
            return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "SAS confirmation requires AWAITING_SAS_CONFIRMATION, was $phase")
        }
        if (isExpired()) {
            return timeout()
        }
        val material = pendingMaterial
            ?: return fail(SecurityRejectionReason.HANDSHAKE_INVALID_STATE, "Missing derived key material")
        val remote = material.remoteIdentity
        val code = material.sasCode

        // کنترل دوباره trustStore برای تضمین اینکه حین انتظار وضعیت KEY_MISMATCH رخ نداده است
        val existingRecord = trustStore.getRecord(remote.peerId)
        if (existingRecord?.status == PeerVerificationStatus.KEY_MISMATCH) {
            return fail(SecurityRejectionReason.PEER_KEY_MISMATCH, "Peer ${remote.peerId.value} is in KEY_MISMATCH state")
        }

        trustStore.markSasVerified(
            peerId = remote.peerId,
            sasCode = code,
            nowLogicalMs = clock.nowMs(),
            participantKey = expectedRemoteParticipantKey
        )
        val channel = SecureSessionChannel.fromHandshakeMaterial(
            material = material,
            trustStore = trustStore,
            maxMessagesPerSession = maxMessagesPerSession,
            replayWindowSize = replayWindowSize
        )
        material.zeroize()
        pendingMaterial = null
        phase = HandshakePhase.VERIFIED
        return HandshakeStepResult.Success(channel)
    }

    /**
     * رد صریح عدم تطابق SAS (احتمال حمله MITM) -> صفرسازی کلیدها و علامت‌گذاری `REJECTED`.
     */
    fun rejectSasMismatch() {
        remoteIdentity?.let { trustStore.markSasRejected(it.peerId) }
        zeroizeSecrets()
        phase = HandshakePhase.REJECTED
    }

    /**
     * ساخت کانال قفل‌شده در وضعیت `SAS_PENDING` برای آزمون اینکه کانال پیش از تأیید SAS
     * هرگز اجازه ارسال یا دریافت پیام محافظت‌شده نمی‌دهد.
     */
    fun openUnverifiedChannelForGateCheck(
        maxMessagesPerSession: Long = SecurityConstants.DEFAULT_MAX_MESSAGES_PER_SESSION,
        replayWindowSize: Int = SecurityConstants.DEFAULT_REPLAY_WINDOW_SIZE
    ): SecureSessionChannel? {
        val material = pendingMaterial ?: return null
        return SecureSessionChannel.fromHandshakeMaterial(
            material = material,
            trustStore = trustStore,
            maxMessagesPerSession = maxMessagesPerSession,
            replayWindowSize = replayWindowSize
        )
    }

    private fun evaluateTrustOrFail(identity: PeerPublicIdentity): HandshakeStepResult.Rejected? {
        return when (trustStore.evaluateAndObservePeer(identity, expectedRemoteParticipantKey)) {
            is TrustEvaluationResult.Allowed -> null
            is TrustEvaluationResult.KeyMismatch ->
                fail(SecurityRejectionReason.PEER_KEY_MISMATCH, "Static public key substitution detected for ${identity.peerId.value}")
            is TrustEvaluationResult.RejectedPeer ->
                fail(SecurityRejectionReason.PEER_REJECTED, "Peer ${identity.peerId.value} was previously rejected")
        }
    }

    private fun validateContextAndEphemeral(
        version: Int,
        msgRoomId: RoomId,
        msgSessionId: SessionId,
        ephemeralPub: ByteArray,
        nonce: ByteArray
    ): HandshakeStepResult.Rejected? {
        if (version != SecurityConstants.PROTOCOL_VERSION) {
            return fail(SecurityRejectionReason.UNSUPPORTED_PROTOCOL_VERSION, "Unsupported protocol version $version")
        }
        if (msgRoomId != roomId || msgSessionId != sessionId) {
            return fail(SecurityRejectionReason.ROOM_OR_SESSION_MISMATCH, "Room or session ID mismatch")
        }
        if (ephemeralPub.size != SecurityConstants.X25519_KEY_SIZE_BYTES || isAllZero(ephemeralPub)) {
            return fail(SecurityRejectionReason.INVALID_EPHEMERAL_KEY, "Malformed X25519 ephemeral public key")
        }
        if (nonce.size != SecurityConstants.HANDSHAKE_NONCE_SIZE_BYTES) {
            return fail(SecurityRejectionReason.MALFORMED_FRAME, "Malformed handshake nonce length ${nonce.size}")
        }
        return null
    }

    private fun generateX25519PrivateKey(): ByteArray {
        val raw = random.nextBytes(SecurityConstants.X25519_KEY_SIZE_BYTES)
        // RFC 7748 clamping matching Tink X25519.generatePrivateKey()
        raw[0] = (raw[0].toInt() and 248).toByte()
        raw[31] = (raw[31].toInt() and 127).toByte()
        raw[31] = (raw[31].toInt() or 64).toByte()
        return raw
    }

    private fun computeValidatedSharedSecret(privateKey: ByteArray, peerPublicKey: ByteArray): ByteArray? {
        return try {
            val secret = X25519.computeSharedSecret(privateKey, peerPublicKey)
            if (isAllZero(secret)) {
                secret.fill(0)
                null
            } else {
                secret
            }
        } catch (_: GeneralSecurityException) {
            null
        }
    }

    private fun isAllZero(bytes: ByteArray): Boolean {
        var acc = 0
        for (b in bytes) {
            acc = acc or (b.toInt() and 0xFF)
        }
        return acc == 0
    }

    private fun isExpired(): Boolean = clock.nowMs() >= deadlineLogicalMs

    private fun timeout(): HandshakeStepResult.Rejected {
        zeroizeSecrets()
        phase = HandshakePhase.TIMED_OUT
        return HandshakeStepResult.Rejected(
            reason = SecurityRejectionReason.HANDSHAKE_TIMED_OUT,
            detail = "Handshake exceeded timeout of ${timeoutMs}ms"
        )
    }

    private fun fail(reason: SecurityRejectionReason, detail: String): HandshakeStepResult.Rejected {
        zeroizeSecrets()
        phase = HandshakePhase.FAILED
        return HandshakeStepResult.Rejected(reason = reason, detail = detail)
    }

    private fun zeroizeSecrets() {
        ephemeralPrivateKey?.fill(0)
        ephemeralPrivateKey = null
        pendingMaterial?.zeroize()
        pendingMaterial = null
    }
}
