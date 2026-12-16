package com.example.security

import com.example.governance.RoomId
import com.example.raft.core.RaftClock
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.testing.DeterministicRaftCluster
import com.example.raft.testing.InMemoryFaultyTransport
import com.example.raft.testing.QueuedRaftMessage
import com.example.raft.transport.RaftTransport

/**
 * نقطه پایانی امنیتی یک گره در [SecureFaultyTransportBridge]:
 * شامل کلید هویت پایدار، مخزن اعتماد TOFU+SAS و کانال‌های فعال E2E AEAD به هر همتای تأییدشده.
 */
class SecurePeerEndpoint(
    val nodeId: RaftNodeId,
    val identityStore: KeyStoreBackend,
    val identityAlias: String,
    val identityHandle: DeviceIdentityHandle,
    val trustStore: InMemoryPeerTrustStore = InMemoryPeerTrustStore()
) {
    val publicIdentity: PeerPublicIdentity
        get() = identityHandle.publicIdentity

    val admissionGate: PeerAdmissionSecurityGate = PeerAdmissionSecurityGate(trustStore)

    private val channels = linkedMapOf<RaftNodeId, SecureSessionChannel>()

    fun channelTo(peerNodeId: RaftNodeId): SecureSessionChannel? = channels[peerNodeId]

    fun putChannel(peerNodeId: RaftNodeId, channel: SecureSessionChannel) {
        channels.put(peerNodeId, channel)?.closeAndZeroize()
    }

    fun closeAllChannels() {
        channels.values.forEach { it.closeAndZeroize() }
        channels.clear()
    }

    fun closeChannelTo(peerNodeId: RaftNodeId) {
        channels.remove(peerNodeId)?.closeAndZeroize()
    }
}

/**
 * پل انتقال امن روی [InMemoryFaultyTransport] (فاز ۵ بر بستر شبیه‌ساز خطای فاز ۳/۴):
 *
 * - هر پیام [RaftMessage] پیش از ورود به شبکه خطادار به قالب باینری `JBR1` تبدیل و توسط
 *   کانال AEAD تأییدشده (`JBS1`, Tink `AES-256-GCM`) رمزنگاری می‌شود.
 * - تکرار بسته توسط `InMemoryFaultyTransport` (`duplicateRate`) دقیقاً همان بایت‌های رمزنگاری‌شده `JBS1`
 *   را حمل می‌کند؛ بنابراین نسخه دوم در گیرنده با `REPLAY_DETECTED` رد می‌شود.
 * - جابه‌جایی ترتیب (`reorderRate`) درون پنجره لغزان ۱۲۸ بسته‌ای بدون رد کاذب پذیرفته می‌شود.
 * - پیام‌های گره‌های تأییدنشده (`UNVERIFIED`/`REJECTED`/`KEY_MISMATCH`) یا بسته‌های دستکاری‌شده توسط
 *   مهاجم پیش از رسیدن به `RaftNode.onMessage` در مرز امنیتی حذف و شمارش می‌شوند.
 */
class SecureFaultyTransportBridge(
    val roomId: RoomId,
    val cluster: DeterministicRaftCluster,
    private val securityRandom: SecurityRandom = DeterministicSecurityRandom(cluster.seed xor 0x5EC5EC5EL),
    private val identityAlgorithm: IdentityKeyAlgorithm = IdentityKeyAlgorithm.ED25519,
    private val maxMessagesPerSession: Long = SecurityConstants.DEFAULT_MAX_MESSAGES_PER_SESSION,
    private val replayWindowSize: Int = SecurityConstants.DEFAULT_REPLAY_WINDOW_SIZE
) : RaftTransport {

    private val endpoints = linkedMapOf<RaftNodeId, SecurePeerEndpoint>()
    private val wireFramesBySequenceId = linkedMapOf<Long, ByteArray>()
    private val capturedWireHistory = mutableListOf<CapturedEncryptedFrame>()
    private var nextSessionCounter: Long = 1L

    /**
     * قلاب مهاجم فعال روی سیم: می‌تواند بایت‌های فریم `JBS1` در حال عبور را دستکاری کند.
     */
    var activeWireAttacker: ((from: RaftNodeId, to: RaftNodeId, frameBytes: ByteArray) -> ByteArray)? = null

    var encryptedFramesSentCount: Long = 0L
        private set

    var decryptedFramesDeliveredCount: Long = 0L
        private set

    var outboundBlockedCount: Long = 0L
        private set

    private val inboundRejectionCounts = linkedMapOf<SecurityRejectionReason, Long>()

    data class CapturedEncryptedFrame(
        val from: RaftNodeId,
        val to: RaftNodeId,
        val sequenceNumber: Long,
        val frameBytes: ByteArray
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CapturedEncryptedFrame) return false
            return from == other.from &&
                to == other.to &&
                sequenceNumber == other.sequenceNumber &&
                frameBytes.contentEquals(other.frameBytes)
        }

        override fun hashCode(): Int {
            var result = from.hashCode()
            result = 31 * result + to.hashCode()
            result = 31 * result + sequenceNumber.hashCode()
            result = 31 * result + frameBytes.contentHashCode()
            return result
        }
    }

    init {
        cluster.outboundTransportOverride = this
        cluster.inboundMessageFilter = ::decryptAndAuthenticateInbound
        for (nodeId in cluster.allRegisteredNodeIds()) {
            registerEndpoint(nodeId)
        }
    }

    fun registerEndpoint(
        nodeId: RaftNodeId,
        algorithm: IdentityKeyAlgorithm = identityAlgorithm
    ): SecurePeerEndpoint {
        endpoints[nodeId]?.let { return it }
        val store = InMemoryIdentityStore(securityRandom)
        val alias = "node-identity-${nodeId.value}"
        val handle = store.getOrCreateIdentity(alias, algorithm)
        val ep = SecurePeerEndpoint(
            nodeId = nodeId,
            identityStore = store,
            identityAlias = alias,
            identityHandle = handle
        )
        endpoints[nodeId] = ep
        return ep
    }

    fun endpoint(nodeId: RaftNodeId): SecurePeerEndpoint =
        endpoints[nodeId] ?: error("No SecurePeerEndpoint registered for ${nodeId.value}")

    fun inboundRejections(reason: SecurityRejectionReason): Long =
        inboundRejectionCounts[reason] ?: 0L

    fun totalInboundRejections(): Long = inboundRejectionCounts.values.sum()

    fun capturedFramesSnapshot(): List<CapturedEncryptedFrame> = capturedWireHistory.toList()

    /**
     * اجرای کامل دست‌دادن احراز هویت متقابل X25519+Signature و تأیید SAS میان دو گره.
     * در صورت [confirmSas] = `false`، نشست در وضعیت تأییدنشده باقی می‌ماند و ترافیک Raft مسدود خواهد شد.
     */
    fun establishPairwiseSession(
        initiatorNodeId: RaftNodeId,
        responderNodeId: RaftNodeId,
        confirmSas: Boolean = true,
        clock: RaftClock = cluster.clock
    ): Pair<SasCode, SasCode> {
        val initEp = registerEndpoint(initiatorNodeId)
        val respEp = registerEndpoint(responderNodeId)
        val sessionId = SessionId("sess-${roomId.value}-${nextSessionCounter++}")

        val initHs = HandshakeSession(
            role = HandshakeRole.INITIATOR,
            roomId = roomId,
            sessionId = sessionId,
            localIdentityHandle = initEp.identityHandle,
            trustStore = initEp.trustStore,
            clock = clock,
            random = securityRandom,
            expectedRemoteParticipantKey = responderNodeId.value
        )
        val respHs = HandshakeSession(
            role = HandshakeRole.RESPONDER,
            roomId = roomId,
            sessionId = sessionId,
            localIdentityHandle = respEp.identityHandle,
            trustStore = respEp.trustStore,
            clock = clock,
            random = securityRandom,
            expectedRemoteParticipantKey = initiatorNodeId.value
        )

        val ch = (initHs.createClientHello() as HandshakeStepResult.Success).value
        val sh = (respHs.handleClientHello(ch) as HandshakeStepResult.Success).value
        val cf = (initHs.handleServerHello(sh) as HandshakeStepResult.Success).value
        val respSas = (respHs.handleClientFinish(cf) as HandshakeStepResult.Success).value
        val initSas = requireNotNull(initHs.sasCode)
        check(initSas.matchesConstantTime(respSas)) {
            "SAS mismatch between honest peers ${initiatorNodeId.value} and ${responderNodeId.value}"
        }

        if (confirmSas) {
            val initChannel = (initHs.confirmSasMatch(maxMessagesPerSession, replayWindowSize) as HandshakeStepResult.Success).value
            val respChannel = (respHs.confirmSasMatch(maxMessagesPerSession, replayWindowSize) as HandshakeStepResult.Success).value
            initEp.putChannel(responderNodeId, initChannel)
            respEp.putChannel(initiatorNodeId, respChannel)
        } else {
            initHs.openUnverifiedChannelForGateCheck(maxMessagesPerSession, replayWindowSize)
                ?.let { initEp.putChannel(responderNodeId, it) }
            respHs.openUnverifiedChannelForGateCheck(maxMessagesPerSession, replayWindowSize)
                ?.let { respEp.putChannel(initiatorNodeId, it) }
        }
        return initSas to respSas
    }

    /**
     * برقراری نشست‌های امن تأییدشده میان تمام جفت گره‌های مجموعه [nodeIds].
     */
    fun establishFullMesh(nodeIds: Collection<RaftNodeId> = cluster.allRegisteredNodeIds()) {
        val sorted = nodeIds.sortedBy { it.value }
        for (i in sorted.indices) {
            for (j in (i + 1) until sorted.size) {
                establishPairwiseSession(sorted[i], sorted[j], confirmSas = true)
            }
        }
    }

    /**
     * شبیه‌سازی ری‌استارت کامل گره همراه با بارگذاری مجدد کلید هویت از [KeyStoreBackend]
     * و دست‌دادن مجدد X25519 تازه (Forward Secrecy) با همتایان زنده.
     */
    fun restartNodeWithFreshSessions(
        nodeId: RaftNodeId,
        peerNodeIds: Collection<RaftNodeId> = cluster.liveNodesSnapshot().keys
    ) {
        val ep = endpoint(nodeId)
        val reloadedHandle = requireNotNull(ep.identityStore.loadIdentity(ep.identityAlias)) {
            "Persisted identity missing on restart for ${nodeId.value}"
        }
        check(reloadedHandle.publicIdentity == ep.publicIdentity) {
            "Reloaded identity mismatch for ${nodeId.value}"
        }
        ep.closeAllChannels()
        for (peer in peerNodeIds) {
            if (peer != nodeId) {
                endpoints[peer]?.closeChannelTo(nodeId)
                establishPairwiseSession(nodeId, peer, confirmSas = true)
            }
        }
    }

    override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) {
        val senderEp = endpoints[from]
        val channel = senderEp?.channelTo(to)
        if (channel == null) {
            outboundBlockedCount += 1L
            return
        }
        val plaintext = RaftRpcBinaryCodec.encode(message)
        val sealed = when (val sealRes = channel.seal(plaintext)) {
            is FrameSealResult.Sealed -> sealRes
            is FrameSealResult.RekeyRequired -> {
                // بازکلیدگذاری خودکار ایمن در سقف Nonce در شبیه‌ساز پل
                establishPairwiseSession(from, to, confirmSas = true)
                val freshChannel = senderEp.channelTo(to) ?: run {
                    outboundBlockedCount += 1L
                    return
                }
                when (val retry = freshChannel.seal(plaintext)) {
                    is FrameSealResult.Sealed -> retry
                    else -> {
                        outboundBlockedCount += 1L
                        return
                    }
                }
            }
            is FrameSealResult.Rejected -> {
                outboundBlockedCount += 1L
                return
            }
        }

        encryptedFramesSentCount += 1L
        if (capturedWireHistory.size < 256) {
            capturedWireHistory += CapturedEncryptedFrame(
                from = from,
                to = to,
                sequenceNumber = sealed.sequenceNumber,
                frameBytes = sealed.frameBytes.copyOf()
            )
        }

        val faulty: InMemoryFaultyTransport = cluster.transport
        val beforePendingIds = faulty.pendingMessagesSnapshot().map { it.sequenceId }.toSet()
        faulty.send(from, to, message)
        val afterPending = faulty.pendingMessagesSnapshot()
        for (queued in afterPending) {
            if (queued.sequenceId !in beforePendingIds) {
                // همه کپی‌ها (شامل پیام اصلی و نسخه تکراری duplicateRate) دقیقاً همان فریم رمزنگاری‌شده را حمل می‌کنند
                wireFramesBySequenceId[queued.sequenceId] = sealed.frameBytes.copyOf()
            }
        }
    }

    /**
     * تزریق مستقیم یک فریم خام `JBS1` توسط مهاجم روی گیرنده [to] جهت اثبات دفع در مرز امنیتی
     * پیش از رسیدن به `RaftNode.onMessage`.
     */
    fun injectRawWireFrameAtReceiver(
        claimedFrom: RaftNodeId,
        to: RaftNodeId,
        rawFrameBytes: ByteArray
    ): FrameOpenResult {
        val receiverEp = endpoints[to]
            ?: return FrameOpenResult.Rejected(SecurityRejectionReason.NO_ACTIVE_SESSION, "Unknown receiver")
        val channel = receiverEp.channelTo(claimedFrom)
            ?: return recordInboundRejection(
                SecurityRejectionReason.NO_ACTIVE_SESSION,
                "No verified session from ${claimedFrom.value} to ${to.value}"
            )
        return when (val opened = channel.open(rawFrameBytes)) {
            is FrameOpenResult.Opened -> {
                val decoded = RaftRpcBinaryCodec.decode(opened.plaintext)
                cluster.nodeOrNull(to)?.onMessage(claimedFrom, decoded)
                decryptedFramesDeliveredCount += 1L
                opened
            }
            is FrameOpenResult.Rejected -> recordInboundRejection(opened.reason, opened.detail)
        }
    }

    /**
     * تلاش یک گره تأییدنشده (یا ردشده در SAS) برای ارسال مستقیم یک پیام Raft (`RequestVote`,
     * `AppendEntries`, `TimeoutNow`) به گره هدف [to] — باید در مرز امنیتی مسدود شود و هرگز به `RaftNode` نرسد.
     */
    fun attemptUnverifiedRaftMessageDelivery(
        unverifiedFrom: RaftNodeId,
        to: RaftNodeId,
        message: RaftMessage
    ): FrameOpenResult {
        val receiverEp = endpoints[to]
            ?: return FrameOpenResult.Rejected(SecurityRejectionReason.NO_ACTIVE_SESSION, "Unknown receiver")
        val senderEp = endpoints[unverifiedFrom]
        val senderChannel = senderEp?.channelTo(to)
        val receiverChannel = receiverEp.channelTo(unverifiedFrom)
        if (senderChannel == null || receiverChannel == null) {
            return recordInboundRejection(
                SecurityRejectionReason.PEER_UNVERIFIED,
                "Unverified peer ${unverifiedFrom.value} has no verified channel to ${to.value}"
            )
        }
        val plaintext = RaftRpcBinaryCodec.encode(message)
        return when (val sealRes = senderChannel.seal(plaintext)) {
            is FrameSealResult.Sealed -> injectRawWireFrameAtReceiver(unverifiedFrom, to, sealRes.frameBytes)
            is FrameSealResult.Rejected -> recordInboundRejection(sealRes.reason, sealRes.detail)
            is FrameSealResult.RekeyRequired -> recordInboundRejection(
                SecurityRejectionReason.NONCE_LIMIT_EXCEEDED,
                "Rekey required"
            )
        }
    }

    private fun decryptAndAuthenticateInbound(queued: QueuedRaftMessage): RaftMessage? {
        val rawBytes = wireFramesBySequenceId.remove(queued.sequenceId)
        if (rawBytes == null) {
            recordInboundRejection(SecurityRejectionReason.MALFORMED_FRAME, "Missing encrypted wire frame")
            return null
        }
        val wireBytesAfterAttacker = activeWireAttacker?.invoke(queued.from, queued.to, rawBytes.copyOf()) ?: rawBytes

        val receiverEp = endpoints[queued.to]
        val channel = receiverEp?.channelTo(queued.from)
        if (channel == null) {
            recordInboundRejection(
                SecurityRejectionReason.NO_ACTIVE_SESSION,
                "No verified session from ${queued.from.value} to ${queued.to.value}"
            )
            return null
        }

        return when (val openRes = channel.open(wireBytesAfterAttacker)) {
            is FrameOpenResult.Opened -> {
                try {
                    val decoded = RaftRpcBinaryCodec.decode(openRes.plaintext)
                    decryptedFramesDeliveredCount += 1L
                    decoded
                } catch (_: Exception) {
                    recordInboundRejection(SecurityRejectionReason.MALFORMED_FRAME, "Corrupt JBR1 inner RPC")
                    null
                }
            }
            is FrameOpenResult.Rejected -> {
                recordInboundRejection(openRes.reason, openRes.detail)
                null
            }
        }
    }

    private fun recordInboundRejection(
        reason: SecurityRejectionReason,
        detail: String
    ): FrameOpenResult.Rejected {
        inboundRejectionCounts[reason] = (inboundRejectionCounts[reason] ?: 0L) + 1L
        return FrameOpenResult.Rejected(reason, detail)
    }
}
