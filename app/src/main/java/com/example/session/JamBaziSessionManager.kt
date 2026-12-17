package com.example.session

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.core.gameapi.GameRegistry
import com.example.data.local.raft.RaftLogDatabase
import com.example.data.local.raft.RoomRaftStorage
import com.example.data.security.AndroidKeyStoreIdentityStore
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.uno.UnoCardColor
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.storage.RaftStorage
import com.example.security.DeviceIdentityHandle
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.InMemoryPeerTrustStore
import com.example.security.PeerId
import com.example.security.PeerTrustStore
import com.example.security.PrivatePayloadSealer
import com.example.transport.AndroidNsdDiscoveryAdapter
import com.example.transport.BluetoothRfcommTransport
import com.example.transport.CompositeLanDiscoveryBackend
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalNetworkAddressProvider
import com.example.transport.LocalNetworkStatus
import com.example.transport.OptionalNearbyAvailabilityProbe
import com.example.transport.PermissionRequirementScope
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import com.example.transport.TransportCapabilitiesSnapshot
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.transport.TransportMode
import com.example.transport.TransportOrchestrator
import com.example.transport.TransportPermissionChecker
import com.example.transport.TransportSelectionResult
import com.example.transport.TransportSelector
import com.example.transport.UdpLanDiscoveryBeacon
import com.example.transport.WifiDirectCapabilityAdapter
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * درگاه یکپارچه نشست زنده برای تزریق در [com.example.ui.session.SessionViewModel]
 * (در تولید به [JamBaziSessionManager] و در آزمون‌های UI به Fake قطعی متصل می‌شود).
 */
interface SessionGateway {
    val snapshot: StateFlow<LiveSessionUiSnapshot?>
    val selectedTransportMode: StateFlow<TransportMode>
    val transportSelection: StateFlow<TransportSelectionResult>
    val localNetworkStatus: StateFlow<LocalNetworkStatus>
    val missingPermissionsForSelectedMode: StateFlow<List<String>>
    val foregroundServiceActive: StateFlow<Boolean>

    fun setTransportMode(mode: TransportMode)
    fun refreshCapabilitiesAndNetwork()

    suspend fun createRoom(
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings
    ): Result<ListeningEndpoint>

    suspend fun startDiscovery(): Result<Unit>
    suspend fun stopDiscovery()

    suspend fun joinDiscoveredRoom(
        room: DiscoveredRoom,
        displayName: String
    ): Result<TransportConnectionId>

    suspend fun joinByAddressOrCode(
        rawInput: String,
        displayName: String
    ): Result<TransportConnectionId>

    suspend fun confirmPeerSas(peerId: PeerId): Result<Unit>
    suspend fun rejectPeerSas(peerId: PeerId)
    suspend fun dismissSecurityAlert()
    suspend fun clearError()

    suspend fun setReady(ready: Boolean): Result<Unit>
    suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit>
    suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit>
    suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit>
    suspend fun startGame(): Result<Unit>

    suspend fun updateLocalDraft(category: String, value: String): Boolean
    suspend fun pressStop(): Result<Unit>
    suspend fun submitWordScore(targetPlayerId: PlayerId, category: String, score: Int): Result<Unit>
    suspend fun approveScores(): Result<Unit>
    suspend fun advanceAfterRoundResults(): Result<Unit>
    suspend fun claimDotsAndBoxesEdge(edge: BoardEdge): Result<Unit> =
        Result.failure(UnsupportedOperationException("claimDotsAndBoxesEdge not implemented"))
    suspend fun acknowledgeSpyRoleSeen(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acknowledgeSpyRoleSeen not implemented"))
    suspend fun startSpyAccusationVote(accusedPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("startSpyAccusationVote not implemented"))
    suspend fun castSpyVote(suspectPlayerId: PlayerId?): Result<Unit> =
        Result.failure(UnsupportedOperationException("castSpyVote not implemented"))
    suspend fun submitSpyLocationGuess(locationId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitSpyLocationGuess not implemented"))
    suspend fun sheriffShootSpy(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("sheriffShootSpy not implemented"))
    suspend fun submitMrWhiteWordGuess(guessedWordFa: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitMrWhiteWordGuess not implemented"))
    suspend fun advanceSpyAfterRoundReveal(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceSpyAfterRoundReveal not implemented"))
    suspend fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole): Result<Unit> =
        Result.failure(UnsupportedOperationException("assignCodenamesRole not implemented"))
    suspend fun autoAssignCodenamesTeams(): Result<Unit> =
        Result.failure(UnsupportedOperationException("autoAssignCodenamesTeams not implemented"))
    suspend fun lockCodenamesTeamsAndDeal(): Result<Unit> =
        Result.failure(UnsupportedOperationException("lockCodenamesTeamsAndDeal not implemented"))
    suspend fun submitCodenamesClue(clueWordFa: String, count: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("submitCodenamesClue not implemented"))
    suspend fun toggleCodenamesCardSuggestion(cardIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("toggleCodenamesCardSuggestion not implemented"))
    suspend fun confirmCodenamesCardGuess(cardIndex: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("confirmCodenamesCardGuess not implemented"))
    suspend fun endCodenamesGuessTurn(): Result<Unit> =
        Result.failure(UnsupportedOperationException("endCodenamesGuessTurn not implemented"))
    suspend fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseOpeningUnoWildColor not implemented"))
    suspend fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playUnoCard not implemented"))
    suspend fun drawUnoCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("drawUnoCard not implemented"))
    suspend fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playDrawnUnoCard not implemented"))
    suspend fun passAfterUnoDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("passAfterUnoDraw not implemented"))
    suspend fun acceptUnoPenalty(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acceptUnoPenalty not implemented"))
    suspend fun callUno(): Result<Unit> =
        Result.failure(UnsupportedOperationException("callUno not implemented"))
    suspend fun catchForgotUno(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("catchForgotUno not implemented"))
    suspend fun challengeWildDrawFour(): Result<Unit> =
        Result.failure(UnsupportedOperationException("challengeWildDrawFour not implemented"))
    suspend fun declineWildDrawFourChallenge(): Result<Unit> =
        Result.failure(UnsupportedOperationException("declineWildDrawFourChallenge not implemented"))
    suspend fun advanceUnoAfterRoundResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceUnoAfterRoundResults not implemented"))
    suspend fun playUnoDiscardAll(slotRef: DeckSlotRef): Result<Unit> =
        Result.failure(UnsupportedOperationException("playUnoDiscardAll not implemented"))
    suspend fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseUnoColorRouletteColor not implemented"))
    suspend fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit): Result<Unit> =
        Result.failure(UnsupportedOperationException("chooseOpeningHaftKhabisSuit not implemented"))
    suspend fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playHaftKhabisCard not implemented"))
    suspend fun drawHaftKhabisCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("drawHaftKhabisCard not implemented"))
    suspend fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playDrawnHaftKhabisCard not implemented"))
    suspend fun passAfterHaftKhabisDraw(): Result<Unit> =
        Result.failure(UnsupportedOperationException("passAfterHaftKhabisDraw not implemented"))
    suspend fun acceptHaftKhabisPenalty(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acceptHaftKhabisPenalty not implemented"))
    suspend fun callHaftKhabisSingleCard(): Result<Unit> =
        Result.failure(UnsupportedOperationException("callHaftKhabisSingleCard not implemented"))
    suspend fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId): Result<Unit> =
        Result.failure(UnsupportedOperationException("catchForgotHaftKhabisSingleCard not implemented"))
    suspend fun advanceHaftKhabisAfterRoundResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceHaftKhabisAfterRoundResults not implemented"))
    suspend fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef): Result<Unit> =
        Result.failure(UnsupportedOperationException("exposeChaharBargRoubazCard not implemented"))
    suspend fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef> = emptyList()
    ): Result<Unit> = Result.failure(UnsupportedOperationException("playChaharBargCard not implemented"))
    suspend fun advanceChaharBargAfterHandResults(): Result<Unit> =
        Result.failure(UnsupportedOperationException("advanceChaharBargAfterHandResults not implemented"))
    suspend fun startKhafashiCountingRound(): Result<Unit> =
        Result.failure(UnsupportedOperationException("startKhafashiCountingRound not implemented"))
    suspend fun completeKhafashiCountStep(expectedStep: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException("completeKhafashiCountStep not implemented"))
    suspend fun reportKhafashiMistake(accusedPlayerId: PlayerId? = null): Result<Unit> =
        Result.failure(UnsupportedOperationException("reportKhafashiMistake not implemented"))
    suspend fun confirmKhafashiMistake(): Result<Unit> =
        Result.failure(UnsupportedOperationException("confirmKhafashiMistake not implemented"))
    suspend fun dismissKhafashiMistake(): Result<Unit> =
        Result.failure(UnsupportedOperationException("dismissKhafashiMistake not implemented"))
    suspend fun acknowledgeKhafashiNewRule(): Result<Unit> =
        Result.failure(UnsupportedOperationException("acknowledgeKhafashiNewRule not implemented"))
    suspend fun completeMatchReturnToLobby(gameId: String? = null): Result<Unit>

    suspend fun proposeOrCastEarlyTermination(
        voteId: String,
        approve: Boolean,
        proposeIfNone: Boolean
    ): Result<Unit>

    suspend fun leaveRoomGracefully(): Result<Unit>
}

/**
 * میزبان تولیدی چرخه حیات نشست آفلاین «جمع‌بازی» در سطح فرایند برنامه.
 *
 * اتصال کامل پشته واقعی اندروید:
 * - ذخیره‌سازی دوام‌پذیر Raft: [RoomRaftStorage] روی [RaftLogDatabase] نسخه ۲ (`WAL` + `synchronous=FULL`)
 * - کلید هویت دستگاه: [AndroidKeyStoreIdentityStore] (Google Tink 1.16.0 + `AndroidKeyStore`)
 * - لایه انتقال آفلاین: [TransportOrchestrator] (لایه ۱: TCP LAN/Hotspot + NSD/UDP Beacon، لایه ۲: Bluetooth RFCOMM)
 * - شناسایی IPv4 واقعی هات‌اسپات/وای‌فای: [LocalNetworkAddressProvider]
 * - پلاگین‌های بازی: [GameRegistry] (`DefaultGameRegistry.create()` با `EsmFamilGamePlugin`)
 * - سرویس پیش‌زمینه: شروع و توقف خودکار [JamBaziSessionForegroundService] (`connectedDevice`)
 */
class JamBaziSessionManager(
    context: Context,
    private val gameRegistry: GameRegistry,
    private val networkAddressProvider: LocalNetworkAddressProvider = LocalNetworkAddressProvider(),
    private val permissionCheckerProvider: () -> TransportPermissionChecker = {
        TransportPermissionChecker.fromContext(context.applicationContext)
    },
    private val identityHandleFactory: (Context) -> DeviceIdentityHandle = ::loadOrCreateProductionIdentity,
    private val hpkeKeyPairFactory: (Context) -> PrivatePayloadSealer.HpkeRecipientKeyPair = ::loadOrCreateProductionHpkeKeyPair,
    private val raftStorageFactory: (Context, RoomId) -> Pair<RaftStorage, () -> Unit> = ::createRoomRaftStorage,
    private val foregroundServiceStarter: (Context, Intent) -> Unit = { ctx, intent ->
        runCatching { ContextCompat.startForegroundService(ctx, intent) }
    },
    private val foregroundServiceStopper: (Context, Intent) -> Unit = { ctx, intent ->
        runCatching { ctx.startService(intent) }
        runCatching { ctx.stopService(Intent(ctx, JamBaziSessionForegroundService::class.java)) }
    }
) : SessionGateway {

    private val appContext: Context = context.applicationContext
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lifecycleMutex = Mutex()
    private val trustStore: PeerTrustStore = InMemoryPeerTrustStore()
    private val secureRandom = SecureRandom()

    private val wifiDirectAdapter = WifiDirectCapabilityAdapter(appContext)
    private val optionalNearbyProbe = OptionalNearbyAvailabilityProbe(appContext)

    private var activeOrchestrator: TransportOrchestrator? = null
    private var activeController: LiveSessionRuntimeController? = null
    private var activeSnapshotCollector: Job? = null
    private var activeStorageCloser: (() -> Unit)? = null
    private var cachedIdentityHandle: DeviceIdentityHandle? = null
    private var cachedHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair? = null

    private val _selectedTransportMode = MutableStateFlow(TransportMode.AUTO)
    override val selectedTransportMode: StateFlow<TransportMode> = _selectedTransportMode.asStateFlow()

    private val _localNetworkStatus = MutableStateFlow(networkAddressProvider.inspect())
    override val localNetworkStatus: StateFlow<LocalNetworkStatus> = _localNetworkStatus.asStateFlow()

    private val _transportSelection = MutableStateFlow<TransportSelectionResult>(
        evaluateTransportSelection(TransportMode.AUTO, _localNetworkStatus.value)
    )
    override val transportSelection: StateFlow<TransportSelectionResult> = _transportSelection.asStateFlow()

    private val _missingPermissionsForSelectedMode = MutableStateFlow(
        computeMissingPermissionsForMode(TransportMode.AUTO)
    )
    override val missingPermissionsForSelectedMode: StateFlow<List<String>> =
        _missingPermissionsForSelectedMode.asStateFlow()

    private val _snapshot = MutableStateFlow<LiveSessionUiSnapshot?>(null)
    override val snapshot: StateFlow<LiveSessionUiSnapshot?> = _snapshot.asStateFlow()

    private val _foregroundServiceActive = MutableStateFlow(false)
    override val foregroundServiceActive: StateFlow<Boolean> = _foregroundServiceActive.asStateFlow()

    init {
        JamBaziSessionForegroundService.onStopRequestedCallback = {
            managerScope.launch {
                leaveRoomGracefully()
            }
        }
    }

    override fun setTransportMode(mode: TransportMode) {
        _selectedTransportMode.value = mode
        refreshCapabilitiesAndNetwork()
    }

    override fun refreshCapabilitiesAndNetwork() {
        val netStatus = networkAddressProvider.inspect()
        _localNetworkStatus.value = netStatus
        val mode = _selectedTransportMode.value
        _missingPermissionsForSelectedMode.value = computeMissingPermissionsForMode(mode)
        _transportSelection.value = evaluateTransportSelection(mode, netStatus)
    }

    override suspend fun createRoom(
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings
    ): Result<ListeningEndpoint> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val selectedKind = resolveKindOrFailure(_transportSelection.value).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val controller = resetAndCreateControllerLocked(selectedKind).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val roomId = generateRoomId()
        val result = controller.createRoom(
            roomId = roomId,
            displayName = displayName,
            mode = mode,
            settings = settings
        )
        if (result.isSuccess) {
            startSessionForegroundService("اتاق ${displayName.trim().ifEmpty { "جمع‌بازی" }}", peerCount = 1)
        } else {
            teardownActiveSessionLocked()
        }
        result
    }

    override suspend fun startDiscovery(): Result<Unit> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val selectedKind = resolveKindOrFailure(_transportSelection.value).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val existing = activeController
        val controller = if (existing != null &&
            (existing.uiState.value.phase == LiveSessionPhase.IDLE ||
                existing.uiState.value.phase == LiveSessionPhase.DISCOVERING) &&
            existing.uiState.value.transportKind == selectedKind
        ) {
            existing
        } else {
            resetAndCreateControllerLocked(selectedKind).getOrElse { err ->
                return@withLock Result.failure(err)
            }
        }
        controller.startDiscovery()
    }

    override suspend fun stopDiscovery() = lifecycleMutex.withLock {
        activeController?.stopDiscovery()
        Unit
    }

    override suspend fun joinDiscoveredRoom(
        room: DiscoveredRoom,
        displayName: String
    ): Result<TransportConnectionId> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val targetKind = room.endpointAddress.kind
        val controller = ensureJoinControllerLocked(targetKind).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val result = controller.joinDiscoveredRoom(room, displayName)
        if (result.isSuccess) {
            startSessionForegroundService(room.roomDisplayName, peerCount = 2)
        }
        result
    }

    override suspend fun joinByAddressOrCode(
        rawInput: String,
        displayName: String
    ): Result<TransportConnectionId> = lifecycleMutex.withLock {
        refreshCapabilitiesAndNetwork()
        val controller = ensureJoinControllerLocked(TransportKind.TCP_LAN).getOrElse { err ->
            return@withLock Result.failure(err)
        }
        val result = controller.joinByAddressOrCode(
            rawInput = rawInput,
            displayName = displayName,
            fallbackRoomId = null
        )
        if (result.isSuccess) {
            startSessionForegroundService("نشست جمع‌بازی", peerCount = 2)
        }
        result
    }

    override suspend fun confirmPeerSas(peerId: PeerId): Result<Unit> =
        activeController?.confirmPeerSas(peerId)
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun rejectPeerSas(peerId: PeerId) {
        activeController?.rejectPeerSas(peerId)
    }

    override suspend fun dismissSecurityAlert() {
        activeController?.dismissSecurityAlert()
    }

    override suspend fun clearError() {
        activeController?.clearError()
    }

    override suspend fun setReady(ready: Boolean): Result<Unit> =
        activeController?.setReady(ready)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit> =
        activeController?.updateLobbySettings(newSettings)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.kickPlayer(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.transferHumanHost(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startGame(): Result<Unit> =
        activeController?.startGame()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun updateLocalDraft(category: String, value: String): Boolean =
        activeController?.updateLocalDraft(category, value) ?: false

    override suspend fun pressStop(): Result<Unit> =
        activeController?.pressStop()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitWordScore(
        targetPlayerId: PlayerId,
        category: String,
        score: Int
    ): Result<Unit> =
        activeController?.submitWordScore(targetPlayerId, category, score)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun approveScores(): Result<Unit> =
        activeController?.approveScores()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceAfterRoundResults(): Result<Unit> =
        activeController?.advanceAfterRoundResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun claimDotsAndBoxesEdge(edge: BoardEdge): Result<Unit> =
        activeController?.claimDotsAndBoxesEdge(edge)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acknowledgeSpyRoleSeen(): Result<Unit> =
        activeController?.acknowledgeSpyRoleSeen()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startSpyAccusationVote(accusedPlayerId: PlayerId): Result<Unit> =
        activeController?.startSpyAccusationVote(accusedPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun castSpyVote(suspectPlayerId: PlayerId?): Result<Unit> =
        activeController?.castSpyVote(suspectPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitSpyLocationGuess(locationId: String): Result<Unit> =
        activeController?.submitSpyLocationGuess(locationId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun sheriffShootSpy(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.sheriffShootSpy(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitMrWhiteWordGuess(guessedWordFa: String): Result<Unit> =
        activeController?.submitMrWhiteWordGuess(guessedWordFa)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceSpyAfterRoundReveal(): Result<Unit> =
        activeController?.advanceSpyAfterRoundReveal()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole): Result<Unit> =
        activeController?.assignCodenamesRole(targetPlayerId, role)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun autoAssignCodenamesTeams(): Result<Unit> =
        activeController?.autoAssignCodenamesTeams()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun lockCodenamesTeamsAndDeal(): Result<Unit> =
        activeController?.lockCodenamesTeamsAndDeal()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun submitCodenamesClue(clueWordFa: String, count: Int): Result<Unit> =
        activeController?.submitCodenamesClue(clueWordFa, count)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun toggleCodenamesCardSuggestion(cardIndex: Int): Result<Unit> =
        activeController?.toggleCodenamesCardSuggestion(cardIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun confirmCodenamesCardGuess(cardIndex: Int): Result<Unit> =
        activeController?.confirmCodenamesCardGuess(cardIndex)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun endCodenamesGuessTurn(): Result<Unit> =
        activeController?.endCodenamesGuessTurn()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor): Result<Unit> =
        activeController?.chooseOpeningUnoWildColor(chosenColor)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor?,
        swapTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playUnoCard(slotRef, chosenWildColor, swapTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun drawUnoCard(): Result<Unit> =
        activeController?.drawUnoCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor?,
        swapTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playDrawnUnoCard(chosenWildColor, swapTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun passAfterUnoDraw(): Result<Unit> =
        activeController?.passAfterUnoDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acceptUnoPenalty(): Result<Unit> =
        activeController?.acceptUnoPenalty()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun callUno(): Result<Unit> =
        activeController?.callUno()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun catchForgotUno(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.catchForgotUno(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun challengeWildDrawFour(): Result<Unit> =
        activeController?.challengeWildDrawFour()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun declineWildDrawFourChallenge(): Result<Unit> =
        activeController?.declineWildDrawFourChallenge()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceUnoAfterRoundResults(): Result<Unit> =
        activeController?.advanceUnoAfterRoundResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playUnoDiscardAll(slotRef: DeckSlotRef): Result<Unit> =
        activeController?.playUnoDiscardAll(slotRef)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor): Result<Unit> =
        activeController?.chooseUnoColorRouletteColor(chosenColor)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit): Result<Unit> =
        activeController?.chooseOpeningHaftKhabisSuit(chosenSuit)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit?,
        penaltyTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playHaftKhabisCard(slotRef, chosenWildSuit, penaltyTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun drawHaftKhabisCard(): Result<Unit> =
        activeController?.drawHaftKhabisCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit?,
        penaltyTargetPlayerId: PlayerId?
    ): Result<Unit> =
        activeController?.playDrawnHaftKhabisCard(chosenWildSuit, penaltyTargetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun passAfterHaftKhabisDraw(): Result<Unit> =
        activeController?.passAfterHaftKhabisDraw()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acceptHaftKhabisPenalty(): Result<Unit> =
        activeController?.acceptHaftKhabisPenalty()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun callHaftKhabisSingleCard(): Result<Unit> =
        activeController?.callHaftKhabisSingleCard()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId): Result<Unit> =
        activeController?.catchForgotHaftKhabisSingleCard(targetPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceHaftKhabisAfterRoundResults(): Result<Unit> =
        activeController?.advanceHaftKhabisAfterRoundResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef): Result<Unit> =
        activeController?.exposeChaharBargRoubazCard(slotRef)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef>
    ): Result<Unit> =
        activeController?.playChaharBargCard(slotRef, capturedTableSlotRefs)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun advanceChaharBargAfterHandResults(): Result<Unit> =
        activeController?.advanceChaharBargAfterHandResults()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun startKhafashiCountingRound(): Result<Unit> =
        activeController?.startKhafashiCountingRound()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun completeKhafashiCountStep(expectedStep: Int): Result<Unit> =
        activeController?.completeKhafashiCountStep(expectedStep)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun reportKhafashiMistake(accusedPlayerId: PlayerId?): Result<Unit> =
        activeController?.reportKhafashiMistake(accusedPlayerId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun confirmKhafashiMistake(): Result<Unit> =
        activeController?.confirmKhafashiMistake()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun dismissKhafashiMistake(): Result<Unit> =
        activeController?.dismissKhafashiMistake()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun acknowledgeKhafashiNewRule(): Result<Unit> =
        activeController?.acknowledgeKhafashiNewRule()?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun completeMatchReturnToLobby(gameId: String?): Result<Unit> =
        activeController?.completeMatchReturnToLobby(gameId)?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun proposeOrCastEarlyTermination(
        voteId: String,
        approve: Boolean,
        proposeIfNone: Boolean
    ): Result<Unit> =
        activeController?.castEarlyTerminationVote(
            voteId = voteId,
            approve = approve,
            proposeIfNone = proposeIfNone
        )?.map {}
            ?: Result.failure(IllegalStateException("نشست فعالی وجود ندارد."))

    override suspend fun leaveRoomGracefully(): Result<Unit> = lifecycleMutex.withLock {
        val controller = activeController
        if (controller != null) {
            runCatching { controller.leaveRoomGracefully() }
        }
        teardownActiveSessionLocked()
        Result.success(Unit)
    }

    private suspend fun ensureJoinControllerLocked(
        preferredKind: TransportKind
    ): Result<LiveSessionRuntimeController> {
        val existing = activeController
        if (existing != null &&
            existing.uiState.value.phase in setOf(LiveSessionPhase.IDLE, LiveSessionPhase.DISCOVERING) &&
            existing.uiState.value.transportKind == preferredKind
        ) {
            return Result.success(existing)
        }
        return resetAndCreateControllerLocked(preferredKind)
    }

    private suspend fun resetAndCreateControllerLocked(
        kind: TransportKind
    ): Result<LiveSessionRuntimeController> {
        teardownActiveSessionLocked()
        val effectiveKind = when (kind) {
            TransportKind.BLUETOOTH_RFCOMM -> TransportKind.BLUETOOTH_RFCOMM
            else -> TransportKind.TCP_LAN
        }
        return runCatching {
            val netStatus = networkAddressProvider.inspect()
            _localNetworkStatus.value = netStatus

            val lanDiscovery = CompositeLanDiscoveryBackend(
                listOf(
                    AndroidNsdDiscoveryAdapter(appContext),
                    UdpLanDiscoveryBeacon()
                )
            )
            val tcpTransport = TcpLocalPeerTransport(
                config = TcpTransportConfig(
                    bindHost = "0.0.0.0",
                    preferredPort = 0,
                    advertisedHostOverride = netStatus.primaryIpv4
                ),
                discoveryBackend = lanDiscovery
            )
            val btTransport = BluetoothRfcommTransport(
                context = appContext,
                permissionChecker = permissionCheckerProvider()
            )
            val orchestrator = TransportOrchestrator(
                transportsByKind = mapOf(
                    TransportKind.TCP_LAN to tcpTransport,
                    TransportKind.BLUETOOTH_RFCOMM to btTransport
                ),
                initialKind = effectiveKind
            )
            val identityHandle = cachedIdentityHandle ?: identityHandleFactory(appContext).also {
                cachedIdentityHandle = it
            }
            val hpkeKeyPair = cachedHpkeKeyPair ?: hpkeKeyPairFactory(appContext).also {
                cachedHpkeKeyPair = it
            }
            val controller = LiveSessionRuntimeController(
                transport = orchestrator.activeTransport(),
                gameRegistry = gameRegistry,
                localIdentityHandle = identityHandle,
                storageFactory = { roomId ->
                    activeStorageCloser?.invoke()
                    val (storage, closer) = raftStorageFactory(appContext, roomId)
                    activeStorageCloser = closer
                    storage
                },
                trustStore = trustStore,
                localHpkeKeyPair = hpkeKeyPair
            )
            activeOrchestrator = orchestrator
            activeController = controller
            activeSnapshotCollector = managerScope.launch {
                controller.uiState.collect { snap ->
                    _snapshot.value = snap
                }
            }
            controller
        }
    }

    private suspend fun teardownActiveSessionLocked() {
        activeSnapshotCollector?.cancel()
        activeSnapshotCollector = null
        val controller = activeController
        activeController = null
        if (controller != null) {
            runCatching { controller.shutdown() }
        }
        val orchestrator = activeOrchestrator
        activeOrchestrator = null
        if (orchestrator != null) {
            runCatching { orchestrator.shutdownAll() }
        }
        activeStorageCloser?.invoke()
        activeStorageCloser = null
        stopSessionForegroundService()
        _snapshot.value = null
    }

    private fun startSessionForegroundService(roomLabel: String, peerCount: Int) {
        val intent = JamBaziSessionForegroundService.buildStartIntent(
            context = appContext,
            roomLabel = roomLabel,
            peerCount = peerCount
        )
        foregroundServiceStarter(appContext, intent)
        _foregroundServiceActive.value = true
    }

    private fun stopSessionForegroundService() {
        if (!_foregroundServiceActive.value) return
        val stopIntent = JamBaziSessionForegroundService.buildStopIntent(appContext)
        foregroundServiceStopper(appContext, stopIntent)
        _foregroundServiceActive.value = false
    }

    private fun evaluateTransportSelection(
        mode: TransportMode,
        netStatus: LocalNetworkStatus
    ): TransportSelectionResult {
        val checker = permissionCheckerProvider()
        val btProbe = BluetoothRfcommTransport(appContext, permissionChecker = checker)
        val capabilities = TransportCapabilitiesSnapshot(
            wifiOrHotspotLanAvailable = netStatus.hasActiveLocalNetwork || mode == TransportMode.WIFI_HOTSPOT_LAN,
            wifiDirectSupported = wifiDirectAdapter.isHardwareSupported(),
            wifiDirectPermitted = checker.hasAllPermissionsFor(PermissionRequirementScope.WIFI_DIRECT),
            bluetoothSupported = btProbe.isHardwareSupported(),
            bluetoothEnabled = btProbe.isBluetoothEnabled(),
            bluetoothPermitted = checker.hasAllPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM),
            optionalNearbyAvailable = optionalNearbyProbe.isOptionalNearbyAvailable()
        )
        return TransportSelector(checker).select(mode, capabilities)
    }

    private fun computeMissingPermissionsForMode(mode: TransportMode): List<String> {
        val checker = permissionCheckerProvider()
        val list = LinkedHashSet<String>()
        when (mode) {
            TransportMode.AUTO -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
                if (!_localNetworkStatus.value.hasActiveLocalNetwork) {
                    list += checker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
                }
            }
            TransportMode.WIFI_HOTSPOT_LAN -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
            }
            TransportMode.BLUETOOTH_RFCOMM -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
            }
            TransportMode.WIFI_DIRECT -> {
                list += checker.missingPermissionsFor(PermissionRequirementScope.WIFI_DIRECT)
                list += checker.missingPermissionsFor(PermissionRequirementScope.FOREGROUND_NOTIFICATION)
            }
        }
        return list.toList()
    }

    private fun resolveKindOrFailure(selection: TransportSelectionResult): Result<TransportKind> {
        return when (selection) {
            is TransportSelectionResult.Selected -> Result.success(selection.selectedKind)
            is TransportSelectionResult.Unavailable -> Result.failure(
                IllegalStateException(selection.reasonFa)
            )
        }
    }

    private fun generateRoomId(): RoomId {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString(6) {
            repeat(6) {
                append(chars[secureRandom.nextInt(chars.length)])
            }
        }
        return RoomId("JB-$suffix")
    }

    companion object {
        private const val DEVICE_IDENTITY_ALIAS: String = "jambazi_device_primary_v1"
        private const val DEVICE_HPKE_ALIAS: String = "jambazi_device_hpke_v1"

        fun loadOrCreateProductionIdentity(context: Context): DeviceIdentityHandle {
            return runCatching {
                AndroidKeyStoreIdentityStore(context.applicationContext)
                    .getOrCreateIdentity(DEVICE_IDENTITY_ALIAS, IdentityKeyAlgorithm.ED25519)
            }.getOrElse {
                // fallback ایمن صرفاً در محیط‌های بدون AndroidKeyStore سخت‌افزاری (مانند برخی شبیه‌سازها یا JVM)
                InMemoryIdentityStore()
                    .getOrCreateIdentity(DEVICE_IDENTITY_ALIAS, IdentityKeyAlgorithm.ED25519)
            }
        }

        fun loadOrCreateProductionHpkeKeyPair(context: Context): PrivatePayloadSealer.HpkeRecipientKeyPair {
            return runCatching {
                AndroidKeyStoreIdentityStore(context.applicationContext)
                    .getOrCreateHpkeKeyPair(DEVICE_HPKE_ALIAS)
            }.getOrElse {
                PrivatePayloadSealer.generateRecipientKeyPair()
            }
        }

        fun createRoomRaftStorage(context: Context, roomId: RoomId): Pair<RaftStorage, () -> Unit> {
            val safeName = roomId.value.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
            val db = RaftLogDatabase.create(
                context = context.applicationContext,
                databaseName = "jambazi_raft_$safeName.db"
            )
            val storage = RoomRaftStorage(db)
            return storage to { runCatching { db.close() } }
        }
    }
}
