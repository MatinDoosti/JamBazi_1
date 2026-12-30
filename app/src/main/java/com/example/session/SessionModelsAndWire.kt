package com.example.session

import android.os.SystemClock
import com.example.game.battleship.BattleshipMatchState
import com.example.game.bluff.BluffMatchState
import com.example.game.trivia.TriviaMatchState
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.daberna.DabernaMatchState
import com.example.game.kahroba.KahrobaMatchState
import com.example.game.football.FootballMatchState
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chess.ChessMatchState
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesPrivateKeycard
import com.example.game.core.LocalPrivateDraftSnapshot
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmMatchState
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mensch.MenschMatchState
import com.example.game.pantomime.PantomimeState
import com.example.game.sheryadetnare.SherYadetNareState
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.tajershahr.TajerShahrState
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.yogi.YogiMatchState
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
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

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
 * کلیدهای یکتای تایمرهای فعال نشست برای همگام‌سازی بدون انحراف ساعت (Clock-Skew-Free) بین دستگاه‌های فیزیکی.
 */
object SyncedTimerKeys {
    const val EARLY_TERMINATION_VOTE = "early_term_vote"
    const val EARLY_TERMINATION_COOLDOWN = "early_term_cooldown"
    const val YOGI_POSE = "yogi_pose"
    const val ESMFAMIL_ROUND = "esmfamil_round"
    const val ESMFAMIL_LOCK_GRACE = "esmfamil_lock_grace"
    const val KHAFASHI_TURN = "khafashi_turn"
    const val DOTS_AND_BOXES_TURN = "dots_and_boxes_turn"
    const val CODENAMES_TURN = "codenames_turn"
    const val UNO_TURN = "uno_turn"
    const val HAFT_KHABIS_TURN = "haft_khabis_turn"
    const val CHAHAR_BARG_TURN = "chahar_barg_turn"
    const val HOKM_TURN = "hokm_turn"
    const val MENSCH_TURN = "mensch_turn"
    const val SPY_DISCUSSION = "spy_discussion"
    const val SPY_VOTE = "spy_vote"
    const val MAFIA_PHASE = "mafia_phase"
    const val PANTOMIME_TURN = "pantomime_turn"
    const val SHER_YADET_NARE_TURN = "sher_yadet_nare_turn"
}

/**
 * نوع پیام اجتماعی لحظه‌ای و موقت درون کانال امن `JBS1` (بدون ثبت در لاگ Raft).
 */
enum class RoomSocialKind(val wireCode: Byte) {
    REACTION(1),
    CHAT(2);

    companion object {
        fun fromWireCode(code: Byte): RoomSocialKind =
            entries.firstOrNull { it.wireCode == code }
                ?: throw IllegalArgumentException("Unknown RoomSocialKind code: $code")
    }
}

/**
 * پیام چت کوتاه و موقت درون اتاق/بازی (صرفاً در RAM و محدود به سقف ایمن).
 */
data class RoomChatMessage(
    val id: String,
    val senderPlayerId: PlayerId,
    val senderDisplayName: String,
    val senderAvatarToken: String,
    val text: String,
    val sentAtMonotonicMs: Long,
    val isLocal: Boolean = false
)

/**
 * واکنش ایموجی شناور روی صفحه اتاق/بازی که به‌طور خودکار منقضی می‌شود.
 */
data class FloatingRoomReaction(
    val id: String,
    val senderPlayerId: PlayerId,
    val senderDisplayName: String,
    val emoji: String,
    val receivedAtMonotonicMs: Long
)

object RoomSocialLimits {
    val QUICK_REACTIONS: List<String> = listOf("😂", "👏", "🔥", "👀", "😡", "❤️", "🎉")
    const val MAX_CHAT_TEXT_CHARS: Int = 160
    const val MAX_CHAT_HISTORY: Int = 50
    const val MAX_FLOATING_REACTIONS: Int = 8
    const val REACTION_TTL_MS: Long = 2_800L
    const val MIN_OUTBOUND_REACTION_INTERVAL_MS: Long = 450L
    const val MIN_OUTBOUND_CHAT_INTERVAL_MS: Long = 700L
    const val MIN_INBOUND_REACTION_INTERVAL_MS: Long = 300L
    const val MIN_INBOUND_CHAT_INTERVAL_MS: Long = 500L
}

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
    val localAvatarToken: String = "",
    val participantAvatars: Map<PlayerId, String> = emptyMap(),
    val chatMessages: List<RoomChatMessage> = emptyList(),
    val activeReactions: List<FloatingRoomReaction> = emptyList(),
    val activeEmotes: List<FloatingTabletopEmote> = emptyList(),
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
    val activeHokmState: HokmMatchState? = null,
    val localHokmHand: List<HokmLocalCardEntry> = emptyList(),
    val activeKhafashiState: KhafashiMatchState? = null,
    val activeYogiState: YogiMatchState? = null,
    val activeMenschState: MenschMatchState? = null,
    val activeMafiaState: MafiaMatchState? = null,
    val localMafiaRoleCard: MafiaPrivateRoleCard? = null,
    val localMafiaDetectiveReports: List<MafiaPrivateDetectiveReport> = emptyList(),
    val activePantomimeState: PantomimeState? = null,
    val activeSnakesAndLaddersState: SnakesAndLaddersState? = null,
    val activeSherYadetNareState: SherYadetNareState? = null,
    val activeTajerShahrState: TajerShahrState? = null,
    val activeChessState: ChessMatchState? = null,
    val activeBattleshipState: BattleshipMatchState? = null,
    val activeFootballState: FootballMatchState? = null,
    val activeBluffState: BluffMatchState? = null,
    val activeTriviaState: TriviaMatchState? = null,
    val activeGolYaPoochState: GolYaPoochMatchState? = null,
    val activeDabernaState: DabernaMatchState? = null,
    val activeKahrobaState: KahrobaMatchState? = null,
    val verifiedHpkeKeyCount: Int = 0,
    val localDraftSnapshot: LocalPrivateDraftSnapshot? = null,
    val technicalRaftLeaderId: RaftNodeId? = null,
    val localRaftRoleName: String = "NONE",
    val lastErrorFa: String? = null,
    val lastSecurityAlert: SecurityAlertInfo? = null,
    val currentMonotonicMs: Long = 0L,
    val syncedTimerRemainingMsByKey: Map<String, Long> = emptyMap(),
    val securityRejectionsCount: Long = 0L,
    val successfulReconnectionsCount: Long = 0L,
    val isSoloAiSession: Boolean = false
) {
    val activeLanTournament: com.example.domain.model.LanTournamentState?
        get() = com.example.domain.model.LanTournamentCodec.extractFromOptions(roomState.settings?.customOptions)
}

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
        val hpkeKeyBindingSignature: ByteArray = ByteArray(0),
        val avatarToken: String = ""
    ) : EncryptedSessionMessage {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is PeerHelloMetadata) return false
            return peerId == other.peerId &&
                displayName == other.displayName &&
                listeningHost == other.listeningHost &&
                listeningPort == other.listeningPort &&
                hpkePublicKeysetBytes.contentEquals(other.hpkePublicKeysetBytes) &&
                hpkeKeyBindingSignature.contentEquals(other.hpkeKeyBindingSignature) &&
                avatarToken == other.avatarToken
        }

        override fun hashCode(): Int {
            var r = peerId.hashCode()
            r = 31 * r + displayName.hashCode()
            r = 31 * r + listeningHost.hashCode()
            r = 31 * r + listeningPort
            r = 31 * r + hpkePublicKeysetBytes.contentHashCode()
            r = 31 * r + hpkeKeyBindingSignature.contentHashCode()
            r = 31 * r + avatarToken.hashCode()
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
        val hpkeKeyBindingSignature: ByteArray = ByteArray(0),
        val avatarToken: String = ""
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
                hpkeKeyBindingSignature.contentEquals(other.hpkeKeyBindingSignature) &&
                avatarToken == other.avatarToken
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
            r = 31 * r + avatarToken.hashCode()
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

    data class RoomSocialEvent(
        val messageId: String,
        val senderPlayerId: PlayerId,
        val kind: RoomSocialKind,
        val payloadText: String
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
    private const val TYPE_ROOM_SOCIAL: Byte = 6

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
                    if (msg.avatarToken.isNotEmpty()) {
                        writeUtf8(out, msg.avatarToken)
                    }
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
                    if (msg.avatarToken.isNotEmpty()) {
                        writeUtf8(out, msg.avatarToken)
                    }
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
                is EncryptedSessionMessage.RoomSocialEvent -> {
                    val trimmed = msg.payloadText.trim()
                    require(trimmed.isNotEmpty()) { "Social payload must not be empty" }
                    val maxBytes = if (msg.kind == RoomSocialKind.REACTION) 16 else 512
                    val payloadBytes = trimmed.toByteArray(Charsets.UTF_8)
                    require(payloadBytes.size <= maxBytes) { "Social payload exceeds bound ($maxBytes bytes)" }
                    out.writeByte(TYPE_ROOM_SOCIAL.toInt())
                    writeUtf8(out, msg.messageId)
                    writeUtf8(out, msg.senderPlayerId.value)
                    out.writeByte(msg.kind.wireCode.toInt())
                    writeOptionalBytes(out, payloadBytes, maxBytes)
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
                val peerId = PeerId(readUtf8(input, bais))
                val name = readUtf8(input, bais, allowEmpty = true)
                val host = readUtf8(input, bais)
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
                val avatarToken = if (bais.available() > 0) {
                    readUtf8(input, bais, allowEmpty = true)
                } else {
                    ""
                }
                EncryptedSessionMessage.PeerHelloMetadata(peerId, name, host, port, hpkePub, hpkeSig, avatarToken)
            }
            TYPE_JOIN_CLUSTER -> {
                val actionId = ActionId(readUtf8(input, bais))
                val playerId = PlayerId(readUtf8(input, bais))
                val peerId = PeerId(readUtf8(input, bais))
                val name = readUtf8(input, bais)
                val host = readUtf8(input, bais)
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
                val avatarToken = if (bais.available() > 0) {
                    readUtf8(input, bais, allowEmpty = true)
                } else {
                    ""
                }
                EncryptedSessionMessage.JoinClusterRequest(actionId, playerId, peerId, name, host, port, hpkePub, hpkeSig, avatarToken)
            }
            TYPE_CLIENT_ACTION -> {
                val actionId = ActionId(readUtf8(input, bais))
                val envBytes = readBoundedBytes(input, bais.available())
                val env = PayloadEnvelopeCodec.decode(envBytes)
                EncryptedSessionMessage.ClientActionForward(actionId, env)
            }
            TYPE_PEER_DIRECTORY -> {
                val count = input.readInt()
                require(count in 0..MAX_DIRECTORY_ENTRIES && count <= bais.available() / 12) {
                    "Invalid peer directory count: $count"
                }
                val peers = ArrayList<PeerDirectoryEntry>(count)
                repeat(count) {
                    val peerId = PeerId(readUtf8(input, bais))
                    val host = readUtf8(input, bais)
                    val port = input.readInt()
                    require(port in 1..65_535) { "Invalid peer directory port: $port" }
                    peers += PeerDirectoryEntry(peerId, host, port)
                }
                EncryptedSessionMessage.PeerDirectoryGossip(peers)
            }
            TYPE_ROOM_SOCIAL -> {
                val messageId = readUtf8(input, bais)
                require(messageId.length <= 64) { "Invalid social messageId length" }
                val senderPlayerId = PlayerId(readUtf8(input, bais))
                val kind = RoomSocialKind.fromWireCode(input.readByte())
                val maxBytes = if (kind == RoomSocialKind.REACTION) 16 else 512
                val payloadBytes = readOptionalBoundedBytes(input, bais.available(), maxBytes)
                require(payloadBytes.isNotEmpty()) { "Empty social payload" }
                val text = String(payloadBytes, Charsets.UTF_8).trim()
                require(text.isNotEmpty()) { "Blank social payload" }
                EncryptedSessionMessage.RoomSocialEvent(
                    messageId = messageId,
                    senderPlayerId = senderPlayerId,
                    kind = kind,
                    payloadText = text
                )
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

    private fun readUtf8(input: DataInputStream, bais: ByteArrayInputStream, allowEmpty: Boolean = false): String {
        val len = input.readInt()
        val minLen = if (allowEmpty) 0 else 1
        require(len in minLen..256 && len <= bais.available()) { "Invalid JBSM string length: $len" }
        val buf = ByteArray(len)
        try {
            input.readFully(buf)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated JBSM string", e)
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(buf))
                .toString()
        } catch (e: CharacterCodingException) {
            throw IllegalArgumentException("Invalid UTF-8 in JBSM string", e)
        }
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
