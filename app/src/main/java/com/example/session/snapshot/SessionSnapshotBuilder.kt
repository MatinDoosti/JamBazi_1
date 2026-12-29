package com.example.session.snapshot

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
import com.example.game.tajershahr.TajerShahrState
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.yogi.YogiMatchState
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.security.PeerId
import com.example.session.ConnectedPeerSummary
import com.example.session.FloatingRoomReaction
import com.example.session.FloatingTabletopEmote
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.PendingSasVerification
import com.example.session.RoomChatMessage
import com.example.session.SecurityAlertInfo
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind

/**
 * ورودی تغییرناپذیر و خالص برای ساخت [LiveSessionUiSnapshot] بدون هیچ‌گونه اثر جانبی،
 * تغییر وضعیت داخلی یا هرس زمان‌دار (Pruning).
 */
data class SessionSnapshotInput(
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
    val rawPendingSasVerifications: List<PendingSasVerification> = emptyList(),
    val peerNames: Map<PeerId, String> = emptyMap(),
    val verifiedPeerConnections: Map<PeerId, Pair<TransportConnectionId, PeerEndpointAddress>> = emptyMap(),
    val knownPeerEndpoints: Map<PeerId, PeerEndpointAddress.TcpAddress> = emptyMap(),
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
    val localRaftRole: RaftRole? = null,
    val lastErrorFa: String? = null,
    val lastSecurityAlert: SecurityAlertInfo? = null,
    val currentMonotonicMs: Long = 0L,
    val syncedTimerRemainingMsByKey: Map<String, Long> = emptyMap(),
    val securityManagerRejectionsCount: Long = 0L,
    val extraSecurityRejectionsCount: Long = 0L,
    val successfulReconnectionsCount: Long = 0L,
    val isSoloAiSession: Boolean = false
)

/**
 * سازنده کاملاً خالص و بدون اثر جانبی برای [LiveSessionUiSnapshot].
 */
object SessionSnapshotBuilder {
    fun build(input: SessionSnapshotInput): LiveSessionUiSnapshot {
        val verifiedSummaries = input.verifiedPeerConnections.map { (pid, pair) ->
            val (connId, addr) = pair
            val knownTcp = input.knownPeerEndpoints[pid]
            ConnectedPeerSummary(
                peerId = pid,
                connectionId = connId,
                remoteAddress = addr,
                listeningHost = knownTcp?.host,
                listeningPort = knownTcp?.port
            )
        }
        val pendingSas = input.rawPendingSasVerifications.map { pending ->
            pending.copy(
                peerDisplayName = input.peerNames[pending.peerId]
                    ?: input.roomState.participants[PlayerId(pending.peerId.value)]?.displayName
            )
        }
        return LiveSessionUiSnapshot(
            phase = input.phase,
            transportKind = input.transportKind,
            roomId = input.roomId,
            localPeerId = input.localPeerId,
            localPlayerId = input.localPlayerId,
            localDisplayName = input.localDisplayName,
            localAvatarToken = input.localAvatarToken,
            participantAvatars = input.participantAvatars.toMap(),
            chatMessages = input.chatMessages.toList(),
            activeReactions = input.activeReactions.toList(),
            activeEmotes = input.activeEmotes.toList(),
            listeningEndpoint = input.listeningEndpoint,
            compactJoinCode = input.compactJoinCode,
            discoveredRooms = input.discoveredRooms.toList(),
            pendingSasVerifications = pendingSas,
            verifiedPeers = verifiedSummaries,
            roomState = input.roomState,
            activeGameId = input.activeGameId,
            activeEsmFamilState = input.activeEsmFamilState?.redactedForViewer(input.localPlayerId),
            activeDotsAndBoxesState = input.activeDotsAndBoxesState,
            activeSpyState = input.activeSpyState,
            localSpyRoleCard = input.localSpyRoleCard,
            activeCodenamesState = input.activeCodenamesState,
            localCodenamesKeycard = input.localCodenamesKeycard,
            activeUnoState = input.activeUnoState,
            localUnoHand = input.localUnoHand.toList(),
            activeHaftKhabisState = input.activeHaftKhabisState,
            localHaftKhabisHand = input.localHaftKhabisHand.toList(),
            activeChaharBargState = input.activeChaharBargState,
            localChaharBargHand = input.localChaharBargHand.toList(),
            activeHokmState = input.activeHokmState,
            localHokmHand = input.localHokmHand.toList(),
            activeKhafashiState = input.activeKhafashiState,
            activeYogiState = input.activeYogiState,
            activeMenschState = input.activeMenschState,
            activeMafiaState = input.activeMafiaState,
            localMafiaRoleCard = input.localMafiaRoleCard,
            localMafiaDetectiveReports = input.localMafiaDetectiveReports.toList(),
            activePantomimeState = input.activePantomimeState?.redactedForViewer(input.localPlayerId),
            activeSnakesAndLaddersState = input.activeSnakesAndLaddersState,
            activeSherYadetNareState = input.activeSherYadetNareState?.redactedForViewer(input.localPlayerId),
            activeTajerShahrState = input.activeTajerShahrState,
            activeChessState = input.activeChessState,
            activeBattleshipState = input.activeBattleshipState?.redactedForViewer(input.localPlayerId),
            activeFootballState = input.activeFootballState,
            activeBluffState = input.activeBluffState?.redactedForViewer(input.localPlayerId),
            activeTriviaState = input.activeTriviaState?.redactedForViewer(input.localPlayerId),
            activeGolYaPoochState = input.activeGolYaPoochState,
            activeDabernaState = input.activeDabernaState,
            activeKahrobaState = input.activeKahrobaState?.redactedForViewer(input.localPlayerId),
            verifiedHpkeKeyCount = input.verifiedHpkeKeyCount,
            localDraftSnapshot = input.localDraftSnapshot,
            technicalRaftLeaderId = input.technicalRaftLeaderId,
            localRaftRoleName = input.localRaftRole?.name ?: "NONE",
            lastErrorFa = input.lastErrorFa,
            lastSecurityAlert = input.lastSecurityAlert,
            currentMonotonicMs = input.currentMonotonicMs,
            syncedTimerRemainingMsByKey = input.syncedTimerRemainingMsByKey.toMap(),
            securityRejectionsCount = input.securityManagerRejectionsCount + input.extraSecurityRejectionsCount,
            successfulReconnectionsCount = input.successfulReconnectionsCount,
            isSoloAiSession = input.isSoloAiSession
        )
    }
}
