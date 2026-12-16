package com.example.session

import com.example.governance.RoomId
import com.example.raft.core.RaftClock
import com.example.security.AdmissionSecurityGateResult
import com.example.security.CryptoSecureRandom
import com.example.security.DeviceIdentityHandle
import com.example.security.FrameOpenResult
import com.example.security.FrameSealResult
import com.example.security.HandshakePhase
import com.example.security.HandshakeRole
import com.example.security.HandshakeSession
import com.example.security.HandshakeStepResult
import com.example.security.InMemoryPeerTrustStore
import com.example.security.PeerAdmissionSecurityGate
import com.example.security.PeerId
import com.example.security.PeerTrustStore
import com.example.security.SasCode
import com.example.security.SecureSessionChannel
import com.example.security.SecurityConstants
import com.example.security.SecurityRandom
import com.example.security.SecurityRejectionReason
import com.example.security.SessionId
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportConnectionId
import com.example.transport.TransportWirePacket
import com.example.transport.TransportWirePacketCodec
import java.util.concurrent.atomic.AtomicLong

/**
 * خروجی پردازش امنیتی هر بسته ورودی یا تغییر وضعیت دست‌دادن روی نخ تک‌رشته‌ای نشست.
 */
sealed interface SecurityInboundOutcome {
    data class SendWirePacket(
        val connectionId: TransportConnectionId,
        val wireBytes: ByteArray
    ) : SecurityInboundOutcome

    data class AwaitingSasConfirmation(
        val pending: PendingSasVerification
    ) : SecurityInboundOutcome

    data class PeerChannelVerified(
        val connectionId: TransportConnectionId,
        val peerId: PeerId,
        val wasAutoReconnectForPinnedKey: Boolean
    ) : SecurityInboundOutcome

    data class DecryptedSessionMessage(
        val connectionId: TransportConnectionId,
        val senderPeerId: PeerId,
        val message: EncryptedSessionMessage
    ) : SecurityInboundOutcome

    data class SecurityRejected(
        val connectionId: TransportConnectionId,
        val reason: SecurityRejectionReason,
        val detail: String,
        val shouldCloseConnection: Boolean
    ) : SecurityInboundOutcome

    data class CloseSupersededConnection(
        val connectionId: TransportConnectionId,
        val reason: String
    ) : SecurityInboundOutcome
}

/**
 * مدیر متمرکز امنیت فاز ۵ برای نشست زنده (صرفاً از نخ تک‌رشته‌ای کنترلر نشست فراخوانی می‌شود — بدون رقابت داده).
 *
 * ضمانت‌های Fail-Closed:
 * - هیچ پیام `EncryptedJbs1Frame` پیش از عبور همتا از [PeerAdmissionSecurityGate] و فعال‌سازی
 *   [SecureSessionChannel] هرگز رمزگشایی یا تحویل `RaftNode` / ماشین وضعیت نمی‌شود.
 * - برای هر همتای جدید (پین‌نشده)، فرآیند الزاماً در `AWAITING_SAS_CONFIRMATION` متوقف می‌شود تا کاربر
 *   کد ۶ رقمی SAS را تأیید کند.
 * - برای اتصال مجدد همتای **قبلاً پین‌شده و تأییدشده**، دست‌دادن تازه با کلید موقت X25519 جدید (محرمانگی پیش‌رو)
 *   و امضای کلید ایستا اجرا می‌شود و فقط در صورت تطابق دقیق بایت‌به‌بایت کلید پین‌شده به‌طور خودکار تأیید می‌گردد؛
 *   کوچک‌ترین تغییر کلید فوراً با `PEER_KEY_MISMATCH` مسدود می‌شود.
 */
internal class SessionSecurityManager(
    val localIdentityHandle: DeviceIdentityHandle,
    val trustStore: PeerTrustStore = InMemoryPeerTrustStore(),
    private val clock: RaftClock,
    private val securityRandom: SecurityRandom = CryptoSecureRandom(),
    private val handshakeTimeoutMs: Long = SecurityConstants.DEFAULT_HANDSHAKE_TIMEOUT_MS
) {
    private val admissionGate = PeerAdmissionSecurityGate(trustStore)
    private val sessionSeq = AtomicLong(0L)

    private var activeRoomId: RoomId? = null

    private data class HandshakeContext(
        val connectionId: TransportConnectionId,
        val remoteAddress: PeerEndpointAddress,
        val session: HandshakeSession,
        val remoteWasAlreadyVerifiedBeforeHandshake: Boolean
    )

    private val handshakesByConn = LinkedHashMap<TransportConnectionId, HandshakeContext>()
    private val channelsByConn = LinkedHashMap<TransportConnectionId, SecureSessionChannel>()
    private val connByPeerId = LinkedHashMap<PeerId, TransportConnectionId>()
    private val peerIdByConn = LinkedHashMap<TransportConnectionId, PeerId>()
    private val addressByConn = LinkedHashMap<TransportConnectionId, PeerEndpointAddress>()

    var securityRejectionsCount: Long = 0L
        private set

    fun setActiveRoom(roomId: RoomId) {
        activeRoomId = roomId
    }

    fun registerConnectionAddress(connectionId: TransportConnectionId, address: PeerEndpointAddress) {
        addressByConn[connectionId] = address
    }

    fun peerIdForConnection(connectionId: TransportConnectionId): PeerId? = peerIdByConn[connectionId]

    fun connectionForPeer(peerId: PeerId): TransportConnectionId? = connByPeerId[peerId]

    fun isPeerVerifiedAndConnected(peerId: PeerId): Boolean {
        val connId = connByPeerId[peerId] ?: return false
        val ch = channelsByConn[connId] ?: return false
        return ch.isPeerVerified() && isPeerAdmittedByGate(peerId)
    }

    private fun isPeerAdmittedByGate(peerId: PeerId): Boolean {
        val record = trustStore.getRecord(peerId) ?: return false
        return admissionGate.checkPeerEligibleForClusterAndGovernance(record.pinnedIdentity) is
            AdmissionSecurityGateResult.Admitted
    }

    fun verifiedPeerConnections(): Map<PeerId, Pair<TransportConnectionId, PeerEndpointAddress>> {
        val out = LinkedHashMap<PeerId, Pair<TransportConnectionId, PeerEndpointAddress>>()
        for ((peerId, connId) in connByPeerId) {
            val ch = channelsByConn[connId] ?: continue
            if (ch.isPeerVerified()) {
                val addr = addressByConn[connId] ?: continue
                out[peerId] = connId to addr
            }
        }
        return out
    }

    fun pendingSasVerifications(): List<PendingSasVerification> {
        val list = mutableListOf<PendingSasVerification>()
        for (ctx in handshakesByConn.values) {
            val remote = ctx.session.remoteIdentity ?: continue
            val sas = ctx.session.sasCode ?: continue
            if (ctx.session.phase == HandshakePhase.AWAITING_SAS_CONFIRMATION) {
                list += PendingSasVerification(
                    connectionId = ctx.connectionId,
                    peerId = remote.peerId,
                    sasCode = sas,
                    remoteAddress = ctx.remoteAddress
                )
            }
        }
        return list
    }

    fun initiateOutboundHandshake(
        connectionId: TransportConnectionId,
        remoteAddress: PeerEndpointAddress
    ): List<SecurityInboundOutcome> {
        val roomId = activeRoomId ?: return listOf(
            recordRejection(
                connectionId = connectionId,
                reason = SecurityRejectionReason.HANDSHAKE_INVALID_STATE,
                detail = "No active roomId configured for outbound handshake",
                shouldCloseConnection = true
            )
        )
        addressByConn[connectionId] = remoteAddress
        val sessionId = SessionId("sid-${localIdentityHandle.publicIdentity.peerId.value.take(8)}-${sessionSeq.incrementAndGet()}-${clock.nowMs()}")
        val session = HandshakeSession(
            role = HandshakeRole.INITIATOR,
            roomId = roomId,
            sessionId = sessionId,
            localIdentityHandle = localIdentityHandle,
            trustStore = trustStore,
            clock = clock,
            random = securityRandom,
            timeoutMs = handshakeTimeoutMs
        )
        return when (val step = session.createClientHello()) {
            is HandshakeStepResult.Success -> {
                handshakesByConn[connectionId] = HandshakeContext(
                    connectionId = connectionId,
                    remoteAddress = remoteAddress,
                    session = session,
                    remoteWasAlreadyVerifiedBeforeHandshake = false
                )
                val wire = TransportWirePacketCodec.encode(TransportWirePacket.HandshakeClientHello(step.value))
                listOf(SecurityInboundOutcome.SendWirePacket(connectionId, wire))
            }
            is HandshakeStepResult.Rejected -> {
                listOf(recordRejection(connectionId, step.reason, step.detail, shouldCloseConnection = true))
            }
        }
    }

    fun onInboundWireFrame(
        connectionId: TransportConnectionId,
        rawWireBytes: ByteArray
    ): List<SecurityInboundOutcome> {
        val packet = TransportWirePacketCodec.decode(rawWireBytes).getOrElse { err ->
            return listOf(
                recordRejection(
                    connectionId = connectionId,
                    reason = SecurityRejectionReason.MALFORMED_FRAME,
                    detail = err.message ?: "Malformed JBTW wire packet",
                    shouldCloseConnection = true
                )
            )
        }

        return when (packet) {
            TransportWirePacket.KeepAlive -> emptyList()
            is TransportWirePacket.HandshakeClientHello -> handleInboundClientHello(connectionId, packet.message)
            is TransportWirePacket.HandshakeServerHello -> handleInboundServerHello(connectionId, packet.message)
            is TransportWirePacket.HandshakeClientFinish -> handleInboundClientFinish(connectionId, packet.message)
            is TransportWirePacket.EncryptedJbs1Frame -> handleInboundEncryptedFrame(connectionId, packet.jbs1Bytes)
        }
    }

    fun confirmPeerSas(peerId: PeerId): List<SecurityInboundOutcome> {
        val ctx = handshakesByConn.values.firstOrNull {
            it.session.phase == HandshakePhase.AWAITING_SAS_CONFIRMATION &&
                it.session.remoteIdentity?.peerId == peerId
        } ?: return emptyList()
        return finalizeHandshakeVerification(ctx, wasAutoReconnect = false)
    }

    fun rejectPeerSas(peerId: PeerId): TransportConnectionId? {
        val ctx = handshakesByConn.values.firstOrNull {
            it.session.remoteIdentity?.peerId == peerId
        } ?: return null
        ctx.session.rejectSasMismatch()
        handshakesByConn.remove(ctx.connectionId)
        securityRejectionsCount += 1L
        return ctx.connectionId
    }

    fun sealForPeer(
        peerId: PeerId,
        message: EncryptedSessionMessage
    ): Pair<TransportConnectionId, ByteArray>? {
        val connId = connByPeerId[peerId] ?: return null
        val channel = channelsByConn[connId] ?: return null
        if (!isPeerAdmittedByGate(peerId)) {
            securityRejectionsCount += 1L
            return null
        }
        val plaintext = EncryptedSessionMessageCodec.encode(message)
        return when (val sealed = channel.seal(plaintext)) {
            is FrameSealResult.Sealed -> {
                val wire = TransportWirePacketCodec.encode(TransportWirePacket.EncryptedJbs1Frame(sealed.frameBytes))
                connId to wire
            }
            is FrameSealResult.RekeyRequired -> {
                securityRejectionsCount += 1L
                null
            }
            is FrameSealResult.Rejected -> {
                securityRejectionsCount += 1L
                null
            }
        }
    }

    fun onConnectionClosed(connectionId: TransportConnectionId): PeerId? {
        handshakesByConn.remove(connectionId)
        channelsByConn.remove(connectionId)?.closeAndZeroize()
        addressByConn.remove(connectionId)
        val peerId = peerIdByConn.remove(connectionId)
        if (peerId != null && connByPeerId[peerId] == connectionId) {
            connByPeerId.remove(peerId)
        }
        return peerId
    }

    fun closeAllAndZeroize() {
        handshakesByConn.clear()
        channelsByConn.values.forEach { it.closeAndZeroize() }
        channelsByConn.clear()
        connByPeerId.clear()
        peerIdByConn.clear()
        addressByConn.clear()
    }

    private fun handleInboundClientHello(
        connectionId: TransportConnectionId,
        hello: com.example.security.HandshakeMessage.ClientHello
    ): List<SecurityInboundOutcome> {
        val roomId = activeRoomId ?: return listOf(
            recordRejection(
                connectionId,
                SecurityRejectionReason.ROOM_OR_SESSION_MISMATCH,
                "Received ClientHello while no room is active",
                shouldCloseConnection = true
            )
        )
        val alreadyVerifiedPinned = trustStore.isVerifiedForIdentity(hello.initiatorIdentity)
        val session = HandshakeSession(
            role = HandshakeRole.RESPONDER,
            roomId = roomId,
            sessionId = hello.sessionId,
            localIdentityHandle = localIdentityHandle,
            trustStore = trustStore,
            clock = clock,
            random = securityRandom,
            timeoutMs = handshakeTimeoutMs
        )
        return when (val step = session.handleClientHello(hello)) {
            is HandshakeStepResult.Success -> {
                val addr = addressByConn[connectionId] ?: PeerEndpointAddress.TcpAddress("0.0.0.0", 1)
                handshakesByConn[connectionId] = HandshakeContext(
                    connectionId = connectionId,
                    remoteAddress = addr,
                    session = session,
                    remoteWasAlreadyVerifiedBeforeHandshake = alreadyVerifiedPinned
                )
                val wire = TransportWirePacketCodec.encode(TransportWirePacket.HandshakeServerHello(step.value))
                listOf(SecurityInboundOutcome.SendWirePacket(connectionId, wire))
            }
            is HandshakeStepResult.Rejected -> {
                listOf(recordRejection(connectionId, step.reason, step.detail, shouldCloseConnection = true))
            }
        }
    }

    private fun handleInboundServerHello(
        connectionId: TransportConnectionId,
        serverHello: com.example.security.HandshakeMessage.ServerHello
    ): List<SecurityInboundOutcome> {
        val ctx = handshakesByConn[connectionId] ?: return listOf(
            recordRejection(
                connectionId,
                SecurityRejectionReason.HANDSHAKE_INVALID_STATE,
                "Unexpected ServerHello on connection ${connectionId.value}",
                shouldCloseConnection = true
            )
        )
        val alreadyVerifiedPinned = trustStore.isVerifiedForIdentity(serverHello.responderIdentity)
        return when (val step = ctx.session.handleServerHello(serverHello)) {
            is HandshakeStepResult.Success -> {
                val updatedCtx = ctx.copy(remoteWasAlreadyVerifiedBeforeHandshake = alreadyVerifiedPinned)
                handshakesByConn[connectionId] = updatedCtx
                val finishWire = TransportWirePacketCodec.encode(TransportWirePacket.HandshakeClientFinish(step.value))
                val outcomes = mutableListOf<SecurityInboundOutcome>(
                    SecurityInboundOutcome.SendWirePacket(connectionId, finishWire)
                )
                if (alreadyVerifiedPinned) {
                    outcomes += finalizeHandshakeVerification(updatedCtx, wasAutoReconnect = true)
                } else {
                    val remote = requireNotNull(updatedCtx.session.remoteIdentity)
                    val sas: SasCode = requireNotNull(updatedCtx.session.sasCode)
                    outcomes += SecurityInboundOutcome.AwaitingSasConfirmation(
                        PendingSasVerification(
                            connectionId = connectionId,
                            peerId = remote.peerId,
                            sasCode = sas,
                            remoteAddress = updatedCtx.remoteAddress
                        )
                    )
                }
                outcomes
            }
            is HandshakeStepResult.Rejected -> {
                handshakesByConn.remove(connectionId)
                listOf(recordRejection(connectionId, step.reason, step.detail, shouldCloseConnection = true))
            }
        }
    }

    private fun handleInboundClientFinish(
        connectionId: TransportConnectionId,
        clientFinish: com.example.security.HandshakeMessage.ClientFinish
    ): List<SecurityInboundOutcome> {
        val ctx = handshakesByConn[connectionId] ?: return listOf(
            recordRejection(
                connectionId,
                SecurityRejectionReason.HANDSHAKE_INVALID_STATE,
                "Unexpected ClientFinish on connection ${connectionId.value}",
                shouldCloseConnection = true
            )
        )
        return when (val step = ctx.session.handleClientFinish(clientFinish)) {
            is HandshakeStepResult.Success -> {
                if (ctx.remoteWasAlreadyVerifiedBeforeHandshake) {
                    finalizeHandshakeVerification(ctx, wasAutoReconnect = true)
                } else {
                    val remote = requireNotNull(ctx.session.remoteIdentity)
                    listOf(
                        SecurityInboundOutcome.AwaitingSasConfirmation(
                            PendingSasVerification(
                                connectionId = connectionId,
                                peerId = remote.peerId,
                                sasCode = step.value,
                                remoteAddress = ctx.remoteAddress
                            )
                        )
                    )
                }
            }
            is HandshakeStepResult.Rejected -> {
                handshakesByConn.remove(connectionId)
                listOf(recordRejection(connectionId, step.reason, step.detail, shouldCloseConnection = true))
            }
        }
    }

    private fun finalizeHandshakeVerification(
        ctx: HandshakeContext,
        wasAutoReconnect: Boolean
    ): List<SecurityInboundOutcome> {
        return when (val confirm = ctx.session.confirmSasMatch()) {
            is HandshakeStepResult.Success -> {
                val channel = confirm.value
                val peerId = channel.remoteIdentity.peerId
                handshakesByConn.remove(ctx.connectionId)

                val existingConn = connByPeerId[peerId]
                val existingChannel = existingConn?.let { channelsByConn[it] }
                val localIdVal = localIdentityHandle.publicIdentity.peerId.value
                val isNewPreferredDirection =
                    (localIdVal < peerId.value && ctx.session.role == HandshakeRole.INITIATOR) ||
                        (localIdVal > peerId.value && ctx.session.role == HandshakeRole.RESPONDER)

                // اگر کانال تأییدشده‌ای از قبل برای این همتا برقرار است و اتصال جدید جهت ثانویه در باز شدن هم‌زمان است،
                // کانال جدید را می‌بندیم تا هر دو طرف به‌طور قطعی روی یک اتصال واحد همگرا شوند (بدون cross-wiring).
                if (existingConn != null &&
                    existingConn != ctx.connectionId &&
                    existingChannel != null &&
                    existingChannel.isPeerVerified() &&
                    !isNewPreferredDirection
                ) {
                    channel.closeAndZeroize()
                    return listOf(
                        SecurityInboundOutcome.CloseSupersededConnection(
                            connectionId = ctx.connectionId,
                            reason = "SIMULTANEOUS_OPEN_TIEBREAKER"
                        )
                    )
                }

                val outcomes = mutableListOf<SecurityInboundOutcome>()
                if (existingConn != null && existingConn != ctx.connectionId) {
                    channelsByConn.remove(existingConn)?.closeAndZeroize()
                    peerIdByConn.remove(existingConn)
                    outcomes += SecurityInboundOutcome.CloseSupersededConnection(
                        connectionId = existingConn,
                        reason = "REPLACED_BY_NEW_VERIFIED_SESSION"
                    )
                }
                connByPeerId[peerId] = ctx.connectionId
                channelsByConn[ctx.connectionId] = channel
                peerIdByConn[ctx.connectionId] = peerId

                outcomes += SecurityInboundOutcome.PeerChannelVerified(
                    connectionId = ctx.connectionId,
                    peerId = peerId,
                    wasAutoReconnectForPinnedKey = wasAutoReconnect
                )
                outcomes
            }
            is HandshakeStepResult.Rejected -> {
                handshakesByConn.remove(ctx.connectionId)
                listOf(recordRejection(ctx.connectionId, confirm.reason, confirm.detail, shouldCloseConnection = true))
            }
        }
    }

    private fun handleInboundEncryptedFrame(
        connectionId: TransportConnectionId,
        jbs1Bytes: ByteArray
    ): List<SecurityInboundOutcome> {
        // Fail-Closed: اگر این اتصال کانال AEAD تأییدشده ندارد، فریم فوراً در مرز امنیتی رد می‌شود.
        val channel = channelsByConn[connectionId] ?: return listOf(
            recordRejection(
                connectionId = connectionId,
                reason = SecurityRejectionReason.PEER_UNVERIFIED,
                detail = "Blocked encrypted frame on unverified connection ${connectionId.value}",
                shouldCloseConnection = false
            )
        )
        val senderPeerId = channel.remoteIdentity.peerId
        if (!isPeerAdmittedByGate(senderPeerId)) {
            return listOf(
                recordRejection(
                    connectionId = connectionId,
                    reason = SecurityRejectionReason.PEER_UNVERIFIED,
                    detail = "Peer ${senderPeerId.value} blocked by PeerAdmissionSecurityGate",
                    shouldCloseConnection = true
                )
            )
        }

        return when (val opened = channel.open(jbs1Bytes)) {
            is FrameOpenResult.Opened -> {
                val decoded = EncryptedSessionMessageCodec.decode(opened.plaintext).getOrElse { err ->
                    return listOf(
                        recordRejection(
                            connectionId = connectionId,
                            reason = SecurityRejectionReason.MALFORMED_FRAME,
                            detail = err.message ?: "Malformed decrypted JBSM payload",
                            shouldCloseConnection = false
                        )
                    )
                }
                listOf(
                    SecurityInboundOutcome.DecryptedSessionMessage(
                        connectionId = connectionId,
                        senderPeerId = opened.senderPeerId,
                        message = decoded
                    )
                )
            }
            is FrameOpenResult.Rejected -> {
                listOf(
                    recordRejection(
                        connectionId = connectionId,
                        reason = opened.reason,
                        detail = opened.detail,
                        shouldCloseConnection = false
                    )
                )
            }
        }
    }

    private fun recordRejection(
        connectionId: TransportConnectionId,
        reason: SecurityRejectionReason,
        detail: String,
        shouldCloseConnection: Boolean
    ): SecurityInboundOutcome.SecurityRejected {
        securityRejectionsCount += 1L
        return SecurityInboundOutcome.SecurityRejected(
            connectionId = connectionId,
            reason = reason,
            detail = detail,
            shouldCloseConnection = shouldCloseConnection
        )
    }
}
