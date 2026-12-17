package com.example.session

import android.os.SystemClock
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesPrivateKeycard
import com.example.game.core.LocalPrivateDraftSnapshot
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomState
import com.example.raft.core.RaftClock
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.RaftRpcBinaryCodec
import com.example.security.SasCode
import com.example.security.SecurityConstants
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException

/**
 * ساعت یکنواخت (Monotonic Clock) برای تمام زمان‌سنج‌های Raft، دست‌دادن و نشست زنده.
 * در اندروید از `SystemClock.elapsedRealtime()` و در آزمون‌های خالص JVM (بدون اندروید) از `System.nanoTime()` استفاده می‌کند
 * و هرگز به ساعت دیواری (Wall Clock) وابسته نیست.
 */
class MonotonicSessionClock : RaftClock {
    private val jvmStartNanos: Long = System.nanoTime()

    override fun nowMs(): Long {
        return try {
            SystemClock.elapsedRealtime()
        } catch (_: Throwable) {
            (System.nanoTime() - jvmStartNanos) / 1_000_000L
        }
    }
}

enum class LiveSessionPhase {
    IDLE,
    DISCOVERING,
    STARTING_ROOM,
    CONNECTING,
    ACTIVE,
    LEAVING,
    SHUTDOWN
}

/**
 * درخواست در انتظار تأیید SAS ۶ رقمی فارسی برای یک همتای تازه‌متصل‌شده.
 */
data class PendingSasVerification(
    val connectionId: TransportConnectionId,
    val peerId: PeerId,
    val sasCode: SasCode,
    val displaySasFa: String = sasCode.toPersianDisplay(),
    val remoteAddress: PeerEndpointAddress,
    val peerDisplayName: String? = null,
    val shortFingerprint: String = peerId.value.take(12).uppercase()
)

/**
 * هشدار امنیتی قابل نمایش برای کاربر (از جمله خطای بحرانی تغییر کلید `KEY_MISMATCH` همتای پین‌شده).
 */
data class SecurityAlertInfo(
    val peerId: PeerId?,
    val reason: com.example.security.SecurityRejectionReason,
    val isKeyMismatch: Boolean,
    val titleFa: String,
    val messageFa: String,
    val occurredAtMs: Long
)

data class ConnectedPeerSummary(
    val peerId: PeerId,
    val connectionId: TransportConnectionId,
    val remoteAddress: PeerEndpointAddress,
    val listeningHost: String?,
    val listeningPort: Int?
)

/**
 * تصویر واکنش‌گرا و ایمن‌نخ (Immutable Snapshot) از وضعیت کامل نشست زنده برای فاز ۷B (Compose UI) و آزمون‌ها.
 */
data class LiveSessionUiSnapshot(
    val phase: LiveSessionPhase = LiveSessionPhase.IDLE,
    val transportKind: TransportKind = TransportKind.TCP_LAN,
    val roomId: RoomId? = null,
    val localPeerId: PeerId,
    val localPlayerId: PlayerId,
    val localDisplayName: String = "",
    val listeningEndpoint: ListeningEndpoint? = null,
    val compactJoinCode: String? = null,
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val pendingSasVerifications: List<PendingSasVerification> = emptyList(),
    val verifiedPeers: List<ConnectedPeerSummary> = emptyList(),
    val roomState: RoomState = RoomState(),
    val activeGameId: String? = null,
    val activeEsmFamilState: EsmFamilMatchState? = null,
    val activeDotsAndBoxesState: DotsAndBoxesMatchState? = null,
    val activeSpyState: SpyMatchState? = null,
    val localSpyRoleCard: SpyPrivateRoleCard? = null,
    val activeCodenamesState: CodenamesMatchState? = null,
    val localCodenamesKeycard: CodenamesPrivateKeycard? = null,
    val activeUnoState: UnoMatchState? = null,
    val localUnoHand: List<UnoLocalCardEntry> = emptyList(),
    val activeHaftKhabisState: HaftKhabisMatchState? = null,
    val localHaftKhabisHand: List<HaftKhabisLocalCardEntry> = emptyList(),
    val activeChaharBargState: ChaharBargMatchState? = null,
    val localChaharBargHand: List<ChaharBargLocalCardEntry> = emptyList(),
    val activeKhafashiState: KhafashiMatchState? = null,
    val verifiedHpkeKeyCount: Int = 0,
    val localDraftSnapshot: LocalPrivateDraftSnapshot? = null,
    val technicalRaftLeaderId: RaftNodeId? = null,
    val localRaftRoleName: String = "NONE",
    val lastErrorFa: String? = null,
    val lastSecurityAlert: SecurityAlertInfo? = null,
    val currentMonotonicMs: Long = 0L,
    val securityRejectionsCount: Long = 0L,
    val successfulReconnectionsCount: Long = 0L
)

/**
 * ورودی فهرست همتایان تأییدشده برای ساخت مش کامل رمزنگاری‌شده (Full Mesh) میان اعضای رأی‌دهنده کلاستر.
 */
data class PeerDirectoryEntry(
    val peerId: PeerId,
    val host: String,
    val port: Int
)

/**
 * پیام‌های مالتی‌پلکس‌شده **صرفاً درون کانال AEAD تأییدشده `JBS1`** (هرگز به‌صورت متن‌ساده روی سیم ارسال نمی‌شوند).
 */
sealed interface EncryptedSessionMessage {
    data class RaftRpc(val message: RaftMessage) : EncryptedSessionMessage

    data class PeerHelloMetadata(
        val peerId: PeerId,
        val displayName: String,
        val listeningHost: String,
        val listeningPort: Int,
        val hpkePublicKeysetBytes: ByteArray = ByteArray(0),
        val hpkeKeyBindingSignature: ByteArray = ByteArray(0)
    ) : EncryptedSessionMessage {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is PeerHelloMetadata) return false
            return peerId == other.peerId &&
                displayName == other.displayName &&
                listeningHost == other.listeningHost &&
                listeningPort == other.listeningPort &&
                hpkePublicKeysetBytes.contentEquals(other.hpkePublicKeysetBytes) &&
                hpkeKeyBindingSignature.contentEquals(other.hpkeKeyBindingSignature)
        }

        override fun hashCode(): Int {
            var r = peerId.hashCode()
            r = 31 * r + displayName.hashCode()
            r = 31 * r + listeningHost.hashCode()
            r = 31 * r + listeningPort
            r = 31 * r + hpkePublicKeysetBytes.contentHashCode()
            r = 31 * r + hpkeKeyBindingSignature.contentHashCode()
            return r
        }
    }

    data class JoinClusterRequest(
        val actionId: ActionId,
        val playerId: PlayerId,
        val peerId: PeerId,
        val displayName: String,
        val listeningHost: String,
        val listeningPort: Int,
        val hpkePublicKeysetBytes: ByteArray = ByteArray(0),
        val hpkeKeyBindingSignature: ByteArray = ByteArray(0)
    ) : EncryptedSessionMessage {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is JoinClusterRequest) return false
            return actionId == other.actionId &&
                playerId == other.playerId &&
                peerId == other.peerId &&
                displayName == other.displayName &&
                listeningHost == other.listeningHost &&
                listeningPort == other.listeningPort &&
                hpkePublicKeysetBytes.contentEquals(other.hpkePublicKeysetBytes) &&
                hpkeKeyBindingSignature.contentEquals(other.hpkeKeyBindingSignature)
        }

        override fun hashCode(): Int {
            var r = actionId.hashCode()
            r = 31 * r + playerId.hashCode()
            r = 31 * r + peerId.hashCode()
            r = 31 * r + displayName.hashCode()
            r = 31 * r + listeningHost.hashCode()
            r = 31 * r + listeningPort
            r = 31 * r + hpkePublicKeysetBytes.contentHashCode()
            r = 31 * r + hpkeKeyBindingSignature.contentHashCode()
            return r
        }
    }

    data class ClientActionForward(
        val actionId: ActionId,
        val envelope: VersionedPayloadEnvelope
    ) : EncryptedSessionMessage

    data class PeerDirectoryGossip(
        val peers: List<PeerDirectoryEntry>
    ) : EncryptedSessionMessage
}

/**
 * کدگذار/رمزگشای باینری قطعی و Big-Endian برای پیام‌های درون `JBS1` (`JBSM`, نسخه ۱).
 */
object EncryptedSessionMessageCodec {
    private const val MAGIC: Int = 0x4A42534D // "JBSM"
    private const val VERSION: Int = 1

    private const val TYPE_RAFT_RPC: Byte = 1
    private const val TYPE_PEER_HELLO: Byte = 2
    private const val TYPE_JOIN_CLUSTER: Byte = 3
    private const val TYPE_CLIENT_ACTION: Byte = 4
    private const val TYPE_PEER_DIRECTORY: Byte = 5

    private const val MAX_DIRECTORY_ENTRIES: Int = 32
    private const val MAX_BLOB_BYTES: Int = SecurityConstants.MAX_FRAME_SIZE_BYTES - 1_024

    fun encode(msg: EncryptedSessionMessage): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(MAGIC)
            out.writeShort(VERSION)
            when (msg) {
                is EncryptedSessionMessage.RaftRpc -> {
                    out.writeByte(TYPE_RAFT_RPC.toInt())
                    val rpcBytes = RaftRpcBinaryCodec.encode(msg.message)
                    out.writeInt(rpcBytes.size)
                    out.write(rpcBytes)
                }
                is EncryptedSessionMessage.PeerHelloMetadata -> {
                    out.writeByte(TYPE_PEER_HELLO.toInt())
                    writeUtf8(out, msg.peerId.value)
                    writeUtf8(out, msg.displayName)
                    writeUtf8(out, msg.listeningHost)
                    out.writeInt(msg.listeningPort)
                    writeOptionalBytes(out, msg.hpkePublicKeysetBytes, HpkePublicKey.MAX_PUBLIC_KEYSET_BYTES)
                    writeOptionalBytes(out, msg.hpkeKeyBindingSignature, 512)
                }
                is EncryptedSessionMessage.JoinClusterRequest -> {
                    out.writeByte(TYPE_JOIN_CLUSTER.toInt())
                    writeUtf8(out, msg.actionId.value)
                    writeUtf8(out, msg.playerId.value)
                    writeUtf8(out, msg.peerId.value)
                    writeUtf8(out, msg.displayName)
                    writeUtf8(out, msg.listeningHost)
                    out.writeInt(msg.listeningPort)
                    writeOptionalBytes(out, msg.hpkePublicKeysetBytes, HpkePublicKey.MAX_PUBLIC_KEYSET_BYTES)
                    writeOptionalBytes(out, msg.hpkeKeyBindingSignature, 512)
                }
                is EncryptedSessionMessage.ClientActionForward -> {
                    out.writeByte(TYPE_CLIENT_ACTION.toInt())
                    writeUtf8(out, msg.actionId.value)
                    val envBytes = PayloadEnvelopeCodec.encode(msg.envelope)
                    out.writeInt(envBytes.size)
                    out.write(envBytes)
                }
                is EncryptedSessionMessage.PeerDirectoryGossip -> {
                    require(msg.peers.size <= MAX_DIRECTORY_ENTRIES) { "Too many peer directory entries" }
                    out.writeByte(TYPE_PEER_DIRECTORY.toInt())
                    out.writeInt(msg.peers.size)
                    for (entry in msg.peers) {
                        writeUtf8(out, entry.peerId.value)
                        writeUtf8(out, entry.host)
                        out.writeInt(entry.port)
                    }
                }
            }
        }
        return baos.toByteArray()
    }

    fun decode(bytes: ByteArray): Result<EncryptedSessionMessage> = runCatching {
        require(bytes.size >= 7) { "Truncated JBSM message (${bytes.size} bytes)" }
        val bais = ByteArrayInputStream(bytes)
        val input = DataInputStream(bais)
        val magic = input.readInt()
        require(magic == MAGIC) { "Invalid JBSM magic: 0x${magic.toString(16)}" }
        val version = input.readUnsignedShort()
        require(version == VERSION) { "Unsupported JBSM version: $version" }
        val type = input.readByte()

        val msg: EncryptedSessionMessage = when (type) {
            TYPE_RAFT_RPC -> {
                val rpcBytes = readBoundedBytes(input, bais.available())
                EncryptedSessionMessage.RaftRpc(RaftRpcBinaryCodec.decode(rpcBytes))
            }
            TYPE_PEER_HELLO -> {
                val peerId = PeerId(readUtf8(input))
                val name = readUtf8(input, allowEmpty = true)
                val host = readUtf8(input)
                val port = input.readInt()
                require(port in 0..65_535) { "Invalid listeningPort: $port" }
                val hpkePub = if (bais.available() > 0) {
                    readOptionalBoundedBytes(input, bais.available(), HpkePublicKey.MAX_PUBLIC_KEYSET_BYTES)
                } else {
                    ByteArray(0)
                }
                val hpkeSig = if (bais.available() > 0) {
                    readOptionalBoundedBytes(input, bais.available(), 512)
                } else {
                    ByteArray(0)
                }
                EncryptedSessionMessage.PeerHelloMetadata(peerId, name, host, port, hpkePub, hpkeSig)
            }
            TYPE_JOIN_CLUSTER -> {
                val actionId = ActionId(readUtf8(input))
                val playerId = PlayerId(readUtf8(input))
                val peerId = PeerId(readUtf8(input))
                val name = readUtf8(input)
                val host = readUtf8(input)
                val port = input.readInt()
                require(port in 0..65_535) { "Invalid listeningPort: $port" }
                val hpkePub = if (bais.available() > 0) {
                    readOptionalBoundedBytes(input, bais.available(), HpkePublicKey.MAX_PUBLIC_KEYSET_BYTES)
                } else {
                    ByteArray(0)
                }
                val hpkeSig = if (bais.available() > 0) {
                    readOptionalBoundedBytes(input, bais.available(), 512)
                } else {
                    ByteArray(0)
                }
                EncryptedSessionMessage.JoinClusterRequest(actionId, playerId, peerId, name, host, port, hpkePub, hpkeSig)
            }
            TYPE_CLIENT_ACTION -> {
                val actionId = ActionId(readUtf8(input))
                val envBytes = readBoundedBytes(input, bais.available())
                val env = PayloadEnvelopeCodec.decode(envBytes)
                EncryptedSessionMessage.ClientActionForward(actionId, env)
            }
            TYPE_PEER_DIRECTORY -> {
                val count = input.readInt()
                require(count in 0..MAX_DIRECTORY_ENTRIES) { "Invalid peer directory count: $count" }
                val peers = ArrayList<PeerDirectoryEntry>(count)
                repeat(count) {
                    val peerId = PeerId(readUtf8(input))
                    val host = readUtf8(input)
                    val port = input.readInt()
                    require(port in 1..65_535) { "Invalid peer directory port: $port" }
                    peers += PeerDirectoryEntry(peerId, host, port)
                }
                EncryptedSessionMessage.PeerDirectoryGossip(peers)
            }
            else -> throw IllegalArgumentException("Unknown JBSM type: $type")
        }
        require(bais.available() == 0) { "Unexpected trailing bytes in JBSM message (${bais.available()})" }
        msg
    }

    private fun writeUtf8(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readUtf8(input: DataInputStream, allowEmpty: Boolean = false): String {
        val len = input.readInt()
        val minLen = if (allowEmpty) 0 else 1
        require(len in minLen..256) { "Invalid JBSM string length: $len" }
        val buf = ByteArray(len)
        try {
            input.readFully(buf)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated JBSM string", e)
        }
        return String(buf, Charsets.UTF_8)
    }

    private fun writeOptionalBytes(out: DataOutputStream, bytes: ByteArray, maxLen: Int) {
        require(bytes.size <= maxLen) { "Optional JBSM blob exceeds max length ($maxLen)" }
        out.writeInt(bytes.size)
        if (bytes.isNotEmpty()) {
            out.write(bytes)
        }
    }

    private fun readOptionalBoundedBytes(input: DataInputStream, available: Int, maxLen: Int): ByteArray {
        val len = input.readInt()
        require(len in 0..maxLen && len <= available) {
            "Invalid optional JBSM blob length: $len (available=$available)"
        }
        if (len == 0) return ByteArray(0)
        val buf = ByteArray(len)
        try {
            input.readFully(buf)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated optional JBSM blob", e)
        }
        return buf
    }

    private fun readBoundedBytes(input: DataInputStream, available: Int): ByteArray {
        val len = input.readInt()
        require(len in 1..MAX_BLOB_BYTES && len <= available) {
            "Invalid JBSM blob length: $len (available=$available)"
        }
        val buf = ByteArray(len)
        try {
            input.readFully(buf)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated JBSM blob", e)
        }
        return buf
    }
}
