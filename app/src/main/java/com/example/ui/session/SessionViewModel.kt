package com.example.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameRegistry
import com.example.core.profile.PlayerAvatarCatalog
import com.example.core.profile.PlayerAvatarSpec
import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.PartyMatchRecord
import com.example.domain.model.SavedGameConfigPreset
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.domain.repository.AppPreferencesRepository
import com.example.domain.repository.GameConfigPresetRepository
import com.example.domain.repository.LocalPlayerProfileRepository
import com.example.domain.repository.PartyStatsRepository
import com.example.session.CompletedMatchRecordExtractor
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceConstants
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomPhase
import com.example.security.PeerId
import com.example.session.TabletopEmotes
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SessionGateway
import com.example.transport.DiscoveredRoom
import com.example.transport.LocalNetworkStatus
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult
import com.example.ui.components.RoomInviteQrPayload
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * وضعیت یکپارچه و واکنش‌گرای رابط کاربری نشست آفلاین (ساخت اتاق، پیوستن، لابی، امنیت SAS و گیم‌پلی زنده).
 */
data class SessionScreenUiState(
    val displayNameInput: String = "",
    val selectedAvatarId: String = PlayerAvatarCatalog.DEFAULT_AVATAR_ID,
    val selectedFrameId: String = PlayerAvatarCatalog.DEFAULT_FRAME_ID,
    val activeGamePresets: List<SavedGameConfigPreset> = emptyList(),
    val allSavedTables: List<SavedTablePreset> = emptyList(),
    val selectedGameId: String = EsmFamilConstants.GAME_ID,
    val selectedGovernanceMode: RoomGovernanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
    val selectedMaxPlayers: Int = 8,
    val selectedTransportMode: TransportMode = TransportMode.AUTO,
    val transportSelection: TransportSelectionResult? = null,
    val localNetworkStatus: LocalNetworkStatus = LocalNetworkStatus(
        primaryIpv4 = null,
        interfaceName = null,
        isHotspotLikely = false,
        guidanceFa = null
    ),
    val missingPermissions: List<String> = emptyList(),
    val permissionDeniedOnce: Boolean = false,
    val manualJoinInput: String = "",
    val onlineRelayEndpoint: String = "",
    val isDiscovering: Boolean = false,
    val isBusy: Boolean = false,
    val localErrorFa: String? = null,
    val statusMessageFa: String? = null,
    val showEsmFamilSettingsSheet: Boolean = false,
    val showDotsAndBoxesSettingsSheet: Boolean = false,
    val showSpySettingsSheet: Boolean = false,
    val showMafiaSettingsSheet: Boolean = false,
    val showCodenamesSettingsSheet: Boolean = false,
    val showUnoSettingsSheet: Boolean = false,
    val showHaftKhabisSettingsSheet: Boolean = false,
    val showChaharBargSettingsSheet: Boolean = false,
    val showHokmSettingsSheet: Boolean = false,
    val showKhafashiSettingsSheet: Boolean = false,
    val showYogiSettingsSheet: Boolean = false,
    val showMenschSettingsSheet: Boolean = false,
    val isChatSheetOpen: Boolean = false,
    val unreadChatCount: Int = 0,
    val partyMatches: List<PartyMatchRecord> = emptyList(),
    val isPartyStatsSheetOpen: Boolean = false,
    val liveSnapshot: LiveSessionUiSnapshot? = null
) {
    val isInActiveSession: Boolean
        get() {
            val snap = liveSnapshot ?: return false
            return snap.phase == LiveSessionPhase.ACTIVE ||
                snap.phase == LiveSessionPhase.CONNECTING ||
                snap.phase == LiveSessionPhase.STARTING_ROOM
        }

    val effectiveErrorFa: String?
        get() = localErrorFa ?: liveSnapshot?.lastErrorFa
}

/**
 * ViewModel جریان نشست آفلاین و بازی زنده «اسم فامیل».
 * تمام تصمیم‌های مرجع بازی/حاکمیت صرفاً از [SessionGateway.snapshot] (تعهدشده روی Raft) خوانده می‌شوند.
 */
class SessionViewModel(
    private val sessionGateway: SessionGateway,
    private val playerProfileRepository: LocalPlayerProfileRepository? = null,
    private val gameRegistry: GameRegistry = DefaultGameRegistry.create(),
    private val gameConfigPresetRepository: GameConfigPresetRepository? = null,
    private val partyStatsRepository: PartyStatsRepository? = null,
    private val appPreferencesRepository: AppPreferencesRepository? = null
) : ViewModel() {

    private val voteSeq = AtomicLong(0L)
    private var presetsObserverJob: kotlinx.coroutines.Job? = null
    private var observedPresetGameId: String? = null
    private var lastSeenChatMessageId: String? = null
    private val partyStatsMutex = Mutex()
    private val playerStatsMutex = Mutex()
    private val recordedMatchKeys = mutableSetOf<String>()
    private val recordedPlayerMatchIds = mutableSetOf<String>()
    private val lanTournamentMutex = Mutex()
    private val lanTournamentRecordedKeys = mutableSetOf<String>()
    private var currentBotDifficulty: BotDifficulty = BotDifficulty.MEDIUM

    private val _uiState = MutableStateFlow(
        SessionScreenUiState(
            selectedTransportMode = sessionGateway.selectedTransportMode.value,
            transportSelection = sessionGateway.transportSelection.value,
            localNetworkStatus = sessionGateway.localNetworkStatus.value,
            missingPermissions = sessionGateway.missingPermissionsForSelectedMode.value,
            liveSnapshot = sessionGateway.snapshot.value
        )
    )
    val uiState: StateFlow<SessionScreenUiState> = _uiState.asStateFlow()

    val monotonicClockMs: StateFlow<Long> = sessionGateway.monotonicClockMs

    private val _savedRelayEndpoint = MutableStateFlow("")
    val savedRelayEndpoint: StateFlow<String> = _savedRelayEndpoint.asStateFlow()

    init {
        if (appPreferencesRepository != null) {
            viewModelScope.launch {
                appPreferencesRepository.preferences.collectLatest { prefs ->
                    _savedRelayEndpoint.value = prefs.onlineRelayEndpoint
                    _uiState.update { state ->
                        state.copy(onlineRelayEndpoint = prefs.onlineRelayEndpoint)
                    }
                }
            }
        }
        if (playerProfileRepository != null) {
            viewModelScope.launch {
                val saved = runCatching { playerProfileRepository.getProfile() }.getOrNull()
                if (saved != null) {
                    val spec = PlayerAvatarSpec.fromAvatarToken(saved.avatarToken, fallbackSeed = saved.displayNameFa)
                    _uiState.update { state ->
                        state.copy(
                            displayNameInput = if (state.displayNameInput.isBlank()) saved.displayNameFa else state.displayNameInput,
                            selectedAvatarId = spec.avatarId,
                            selectedFrameId = spec.frameId
                        )
                    }
                }
            }
        }
        observePresetsForGame(_uiState.value.selectedGameId)
        if (gameConfigPresetRepository != null) {
            viewModelScope.launch {
                gameConfigPresetRepository.observeAllPresets().collectLatest { list ->
                    val tables = list
                        .filter { SavedTablePreset.isTablePreset(it) }
                        .map { SavedTablePreset.fromSavedGameConfigPreset(it) }
                        .sortedByDescending { it.updatedAtEpochMs }
                    _uiState.update { it.copy(allSavedTables = tables) }
                }
            }
        }
        if (partyStatsRepository != null) {
            viewModelScope.launch {
                partyStatsRepository.observeMatchHistory().collectLatest { matches ->
                    _uiState.update { it.copy(partyMatches = matches) }
                }
            }
        }
        viewModelScope.launch {
            sessionGateway.snapshot.collect { snap ->
                val activeOrLobbyGameId = snap?.roomState?.settings?.selectedGameId ?: _uiState.value.selectedGameId
                observePresetsForGame(activeOrLobbyGameId)
                if (snap != null) {
                    if (partyStatsRepository != null) {
                        val finishedMatch = CompletedMatchRecordExtractor.extractIfFinished(snap, gameRegistry)
                        if (finishedMatch != null) {
                            viewModelScope.launch {
                                partyStatsMutex.withLock {
                                    if (finishedMatch.matchKey in recordedMatchKeys) return@withLock
                                    try {
                                        withContext(NonCancellable) {
                                            partyStatsRepository.recordCompletedMatch(finishedMatch)
                                        }
                                        recordedMatchKeys.add(finishedMatch.matchKey)
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (_: Throwable) {
                                        // Leave matchKey unmarked so a future emission can retry persistence.
                                    }
                                }
                            }
                        }
                    }
                    if (appPreferencesRepository != null) {
                        val playerRecord = CompletedMatchRecordExtractor.extractPlayerMatchRecord(
                            snapshot = snap,
                            activeBotDifficulty = currentBotDifficulty
                        )
                        if (playerRecord != null) {
                            viewModelScope.launch {
                                playerStatsMutex.withLock {
                                    if (playerRecord.matchId in recordedPlayerMatchIds) return@withLock
                                    try {
                                        withContext(NonCancellable) {
                                            appPreferencesRepository.recordPlayerMatch(playerRecord)
                                        }
                                        recordedPlayerMatchIds.add(playerRecord.matchId)
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (_: Throwable) {
                                        // Leave matchId unmarked so a future emission can retry persistence.
                                    }
                                }
                            }
                        }
                    }
                    val lanTour = snap.activeLanTournament
                    if (lanTour != null && !lanTour.isFinished && !snap.isSoloAiSession) {
                        val canCommit = when (snap.roomState.mode) {
                            RoomGovernanceMode.PLAYER_HOST ->
                                snap.roomState.humanHostPlayerId == snap.localPlayerId
                            RoomGovernanceMode.HOSTLESS_READY_LOCK ->
                                snap.technicalRaftLeaderId?.value == snap.localPeerId.value || snap.verifiedPeers.isEmpty()
                        }
                        val finished = if (canCommit) {
                            CompletedMatchRecordExtractor.extractFinishedStandings(snap)
                        } else null
                        if (finished != null &&
                            finished.gameId == lanTour.currentGameId &&
                            !lanTour.isCurrentLegCompleted
                        ) {
                            val dedupKey = "${lanTour.tournamentId}:${lanTour.currentGameIndex}:${finished.matchKey}"
                            viewModelScope.launch {
                                lanTournamentMutex.withLock {
                                    if (dedupKey in lanTournamentRecordedKeys) return@withLock
                                    val updatedTour = com.example.domain.model.LanTournamentEngine.recordMatchResult(
                                        state = lanTour,
                                        legIndex = lanTour.currentGameIndex,
                                        gameId = finished.gameId,
                                        matchKey = finished.matchKey,
                                        standings = finished.standings,
                                        participants = finished.participants,
                                        roomParticipants = snap.roomState.participants.values
                                    )
                                    if (updatedTour != lanTour) {
                                        val existingSettings = snap.roomState.settings ?: return@withLock
                                        val nextOptions = com.example.domain.model.LanTournamentCodec.putIntoOptions(
                                            existingSettings.customOptions,
                                            updatedTour
                                        )
                                        val res = sessionGateway.updateLobbySettings(
                                            existingSettings.copy(customOptions = nextOptions)
                                        )
                                        if (res.isSuccess) {
                                            lanTournamentRecordedKeys.add(dedupKey)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                _uiState.update { state ->
                    val visibleMessages = snap?.chatMessages.orEmpty().filterNot {
                        TabletopEmotes.isEmotePayload(it.text)
                    }
                    val latestChat = visibleMessages.lastOrNull()
                    val newUnread = when {
                        snap == null -> {
                            lastSeenChatMessageId = null
                            0
                        }
                        state.isChatSheetOpen -> {
                            lastSeenChatMessageId = latestChat?.id
                            0
                        }
                        latestChat != null && latestChat.id != lastSeenChatMessageId && !latestChat.isLocal -> {
                            val lastSeenIdx = visibleMessages.indexOfLast { it.id == lastSeenChatMessageId }
                            val delta = if (lastSeenIdx >= 0) {
                                visibleMessages.drop(lastSeenIdx + 1).count { !it.isLocal }
                            } else {
                                visibleMessages.count { !it.isLocal }
                            }
                            maxOf(state.unreadChatCount, delta)
                        }
                        else -> state.unreadChatCount
                    }
                    state.copy(
                        liveSnapshot = snap,
                        isDiscovering = snap?.phase == LiveSessionPhase.DISCOVERING,
                        unreadChatCount = newUnread
                    )
                }
            }
        }
        viewModelScope.launch {
            sessionGateway.selectedTransportMode.collectLatest { mode ->
                _uiState.update { it.copy(selectedTransportMode = mode) }
            }
        }
        viewModelScope.launch {
            sessionGateway.transportSelection.collectLatest { sel ->
                _uiState.update { it.copy(transportSelection = sel) }
            }
        }
        viewModelScope.launch {
            sessionGateway.localNetworkStatus.collectLatest { net ->
                _uiState.update { it.copy(localNetworkStatus = net) }
            }
        }
        viewModelScope.launch {
            sessionGateway.missingPermissionsForSelectedMode.collectLatest { missing ->
                _uiState.update { it.copy(missingPermissions = missing) }
            }
        }
    }

    fun onDisplayNameChanged(value: String) {
        _uiState.update { it.copy(displayNameInput = value.take(28), localErrorFa = null) }
    }

    fun onAvatarSelected(avatarId: String) {
        val valid = PlayerAvatarCatalog.findAvatarOrNull(avatarId)?.id ?: return
        _uiState.update { it.copy(selectedAvatarId = valid) }
        persistAvatarIfProfileExists()
    }

    fun onFrameSelected(frameId: String) {
        val valid = PlayerAvatarCatalog.findFrameOrNull(frameId)?.id ?: return
        _uiState.update { it.copy(selectedFrameId = valid) }
        persistAvatarIfProfileExists()
    }

    private fun currentAvatarToken(): String {
        val state = _uiState.value
        return PlayerAvatarSpec(state.selectedAvatarId, state.selectedFrameId).toAvatarToken()
    }

    fun onPreselectGame(gameId: String) {
        _uiState.update { it.copy(selectedGameId = gameId) }
        observePresetsForGame(gameId)
    }

    fun onGovernanceModeSelected(mode: RoomGovernanceMode) {
        _uiState.update { it.copy(selectedGovernanceMode = mode, localErrorFa = null) }
    }

    fun onMaxPlayersChanged(newMax: Int) {
        val clamped = newMax.coerceIn(
            RoomGovernanceConstants.MIN_ROOM_PLAYERS,
            RoomGovernanceConstants.MAX_ROOM_PLAYERS
        )
        _uiState.update { it.copy(selectedMaxPlayers = clamped) }
    }

    fun onTransportModeSelected(mode: TransportMode) {
        _uiState.update { it.copy(localErrorFa = null, permissionDeniedOnce = false) }
        sessionGateway.setTransportMode(mode)
    }

    fun onPermissionsResult(results: Map<String, Boolean>) {
        val anyDenied = results.values.any { granted -> !granted }
        sessionGateway.refreshCapabilitiesAndNetwork()
        _uiState.update { it.copy(permissionDeniedOnce = anyDenied) }
    }

    fun refreshNetworkAndPermissions() {
        sessionGateway.refreshCapabilitiesAndNetwork()
    }

    fun onManualJoinInputChanged(value: String) {
        _uiState.update { it.copy(manualJoinInput = value, localErrorFa = null) }
    }

    fun clearLocalError() {
        _uiState.update { it.copy(localErrorFa = null, statusMessageFa = null) }
        viewModelScope.launch { sessionGateway.clearError() }
    }

    fun onAnimationSpeedUpdated(speed: GameAnimationSpeed) {
        sessionGateway.setBotThinkSpeed(speed)
    }

    fun onBotDifficultyUpdated(difficulty: BotDifficulty) {
        currentBotDifficulty = difficulty
        sessionGateway.setBotDifficulty(difficulty)
    }

    fun setBotsPaused(paused: Boolean) {
        sessionGateway.setBotsPaused(paused)
    }

    fun createSoloChaharBargRoom(
        botCount: Int,
        config: ChaharBargConfig = ChaharBargConfig(),
        onEnteredSession: () -> Unit
    ) {
        launchSoloRoom(onEnteredSession) { name, avatarToken ->
            sessionGateway.createSoloChaharBargRoom(
                displayName = name,
                avatarToken = avatarToken,
                botCount = botCount,
                config = config
            )
        }
    }

    fun createSoloHaftKhabisRoom(
        botCount: Int,
        config: HaftKhabisConfig = HaftKhabisConfig(),
        onEnteredSession: () -> Unit
    ) {
        launchSoloRoom(onEnteredSession) { name, avatarToken ->
            sessionGateway.createSoloHaftKhabisRoom(
                displayName = name,
                avatarToken = avatarToken,
                botCount = botCount,
                config = config
            )
        }
    }

    fun createSoloUnoRoom(
        botCount: Int,
        config: UnoConfig = UnoConfig(),
        onEnteredSession: () -> Unit
    ) {
        launchSoloRoom(onEnteredSession) { name, avatarToken ->
            sessionGateway.createSoloUnoRoom(
                displayName = name,
                avatarToken = avatarToken,
                botCount = botCount,
                config = config
            )
        }
    }

    fun createSoloDotsAndBoxesRoom(
        botCount: Int,
        config: DotsAndBoxesConfig = DotsAndBoxesConfig(),
        onEnteredSession: () -> Unit
    ) {
        launchSoloRoom(onEnteredSession) { name, avatarToken ->
            sessionGateway.createSoloDotsAndBoxesRoom(
                displayName = name,
                avatarToken = avatarToken,
                botCount = botCount,
                config = config
            )
        }
    }

    fun createSoloHokmRoom(
        botCount: Int,
        config: HokmConfig = HokmConfig(),
        onEnteredSession: () -> Unit
    ) {
        launchSoloRoom(onEnteredSession) { name, avatarToken ->
            sessionGateway.createSoloHokmRoom(
                displayName = name,
                avatarToken = avatarToken,
                botCount = botCount,
                config = config
            )
        }
    }

    fun createSoloMenschRoom(
        botCount: Int,
        config: MenschConfig = MenschConfig(),
        onEnteredSession: () -> Unit
    ) {
        launchSoloRoom(onEnteredSession) { name, avatarToken ->
            sessionGateway.createSoloMenschRoom(
                displayName = name,
                avatarToken = avatarToken,
                botCount = botCount,
                config = config
            )
        }
    }

    private fun launchSoloRoom(
        onEnteredSession: () -> Unit,
        launcher: suspend (displayName: String, avatarToken: String) -> Result<*>
    ) {
        val current = _uiState.value
        val name = current.displayNameInput.trim().ifEmpty { "شما" }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            val avatarToken = currentAvatarToken()
            if (current.displayNameInput.isNotBlank()) {
                persistProfile(name, avatarToken)
            }
            val result = launcher(name, avatarToken)
            if (result.isSuccess) {
                _uiState.update { it.copy(isBusy = false, localErrorFa = null) }
                onEnteredSession()
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        localErrorFa = result.exceptionOrNull()?.message
                            ?: "امکان شروع بازی تک‌نفره وجود ندارد."
                    )
                }
            }
        }
    }

    fun addLobbyBotPlayer() {
        viewModelScope.launch {
            _uiState.update { it.copy(localErrorFa = null) }
            val result = sessionGateway.addLobbyBotPlayer()
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        localErrorFa = result.exceptionOrNull()?.message
                            ?: "امکان افزودن ربات هوشمند وجود ندارد."
                    )
                }
            }
        }
    }

    fun removeLobbyBotPlayer(botPlayerId: PlayerId) {
        viewModelScope.launch {
            _uiState.update { it.copy(localErrorFa = null) }
            val result = sessionGateway.removeLobbyBotPlayer(botPlayerId)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        localErrorFa = result.exceptionOrNull()?.message
                            ?: "امکان حذف ربات وجود ندارد."
                    )
                }
            }
        }
    }

    fun createRoom(onEnteredSession: () -> Unit) {
        val current = _uiState.value
        val name = current.displayNameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(localErrorFa = "لطفاً نام نمایشی خود را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            val avatarToken = currentAvatarToken()
            persistProfile(name, avatarToken)
            val defaultConfig = gameRegistry.findById(current.selectedGameId)?.defaultConfig()
                ?: EsmFamilConfig().toRawConfigMap()
            val settings = LobbySettings(
                selectedGameId = current.selectedGameId,
                maxPlayers = current.selectedMaxPlayers,
                minPlayersToStart = RoomGovernanceConstants.MIN_ROOM_PLAYERS,
                customOptions = defaultConfig
            )
            val result = sessionGateway.createRoom(
                displayName = name,
                mode = current.selectedGovernanceMode,
                settings = settings,
                avatarToken = avatarToken
            )
            if (result.isSuccess) {
                _uiState.update { it.copy(isBusy = false, localErrorFa = null) }
                onEnteredSession()
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        localErrorFa = result.exceptionOrNull()?.message
                            ?: "امکان ساخت اتاق روی این بستر شبکه وجود ندارد."
                    )
                }
            }
        }
    }

    fun startDiscovery() {
        viewModelScope.launch {
            _uiState.update { it.copy(localErrorFa = null) }
            val result = sessionGateway.startDiscovery()
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        localErrorFa = result.exceptionOrNull()?.message
                            ?: "امکان جستجوی خودکار اتاق‌ها وجود ندارد؛ می‌توانید از کد پیوستن یا IP:Port استفاده کنید."
                    )
                }
            }
        }
    }

    fun stopDiscovery() {
        viewModelScope.launch {
            sessionGateway.stopDiscovery()
        }
    }

    fun joinDiscoveredRoom(room: DiscoveredRoom, onEnteredSession: () -> Unit) {
        val name = _uiState.value.displayNameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(localErrorFa = "ابتدا نام نمایشی خود را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            val avatarToken = currentAvatarToken()
            persistProfile(name, avatarToken)
            val result = sessionGateway.joinDiscoveredRoom(room, name, avatarToken = avatarToken)
            if (result.isSuccess) {
                _uiState.update { it.copy(isBusy = false, localErrorFa = null) }
                onEnteredSession()
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        localErrorFa = formatJoinErrorFa(result.exceptionOrNull())
                    )
                }
            }
        }
    }

    fun joinByManualCodeOrAddress(onEnteredSession: () -> Unit) {
        val current = _uiState.value
        val name = current.displayNameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(localErrorFa = "ابتدا نام نمایشی خود را وارد کنید.") }
            return
        }
        val raw = current.manualJoinInput.trim()
        if (raw.isEmpty()) {
            _uiState.update { it.copy(localErrorFa = "کد پیوستن (JB1-...)، نشانی jambazi://join یا IP:Port را وارد کنید.") }
            return
        }
        val parsedPayload = RoomInviteQrPayload.parse(raw)
        if (parsedPayload == null) {
            _uiState.update { it.copy(localErrorFa = "قالب کد پیوستن یا نشانی مستقیم اتاق معتبر نیست.") }
            return
        }
        val normalizedJoinTarget = parsedPayload.toJoinAddressOrCode()
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            val avatarToken = currentAvatarToken()
            persistProfile(name, avatarToken)
            val result = sessionGateway.joinByAddressOrCode(normalizedJoinTarget, name, avatarToken = avatarToken)
            if (result.isSuccess) {
                _uiState.update { it.copy(isBusy = false, localErrorFa = null) }
                onEnteredSession()
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        localErrorFa = formatJoinErrorFa(result.exceptionOrNull())
                    )
                }
            }
        }
    }

    fun confirmPeerSas(peerId: PeerId) {
        viewModelScope.launch {
            sessionGateway.confirmPeerSas(peerId)
        }
    }

    fun rejectPeerSas(peerId: PeerId) {
        viewModelScope.launch {
            sessionGateway.rejectPeerSas(peerId)
        }
    }

    fun dismissSecurityAlert() {
        viewModelScope.launch {
            sessionGateway.dismissSecurityAlert()
        }
    }

    fun toggleReady() {
        val snap = _uiState.value.liveSnapshot ?: return
        val me = snap.roomState.participants[snap.localPlayerId]
        val nextReady = !(me?.isReady ?: false)
        viewModelScope.launch {
            sessionGateway.setReady(nextReady)
        }
    }

    fun selectLobbyGame(gameId: String) {
        val snap = _uiState.value.liveSnapshot ?: return
        val plugin = gameRegistry.findById(gameId)
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = gameId,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        if (existingSettings.selectedGameId == gameId) return
        val updated = existingSettings.copy(
            selectedGameId = gameId,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = plugin?.defaultConfig().orEmpty()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                val gameTitle = plugin?.metadata?.titleFa ?: gameId
                _uiState.update {
                    it.copy(
                        selectedGameId = gameId,
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showMafiaSettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        showHokmSettingsSheet = false,
                        showKhafashiSettingsSheet = false,
                        showYogiSettingsSheet = false,
                        showMenschSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "بازی اتاق به «$gameTitle» تغییر کرد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        localErrorFa = res.exceptionOrNull()?.message ?: "امکان تغییر بازی در اتاق وجود ندارد."
                    )
                }
            }
        }
    }

    fun openActiveGameSettings() {
        val selectedGameId = _uiState.value.liveSnapshot?.roomState?.settings?.selectedGameId
            ?: _uiState.value.selectedGameId
        _uiState.update {
            it.copy(
                showEsmFamilSettingsSheet = selectedGameId == EsmFamilConstants.GAME_ID,
                showDotsAndBoxesSettingsSheet = selectedGameId == DotsAndBoxesConstants.GAME_ID,
                showSpySettingsSheet = selectedGameId == SpyConstants.GAME_ID,
                showMafiaSettingsSheet = selectedGameId == MafiaConstants.GAME_ID,
                showCodenamesSettingsSheet = selectedGameId == CodenamesConstants.GAME_ID,
                showUnoSettingsSheet = selectedGameId == UnoConstants.GAME_ID,
                showHaftKhabisSettingsSheet = selectedGameId == HaftKhabisConstants.GAME_ID,
                showChaharBargSettingsSheet = selectedGameId == ChaharBargConstants.GAME_ID,
                showHokmSettingsSheet = selectedGameId == HokmConstants.GAME_ID,
                showKhafashiSettingsSheet = selectedGameId == KhafashiConstants.GAME_ID,
                showYogiSettingsSheet = selectedGameId == YogiConstants.GAME_ID,
                showMenschSettingsSheet = selectedGameId == MenschConstants.GAME_ID
            )
        }
    }

    fun closeActiveGameSettings() {
        _uiState.update {
            it.copy(
                showEsmFamilSettingsSheet = false,
                showDotsAndBoxesSettingsSheet = false,
                showSpySettingsSheet = false,
                showMafiaSettingsSheet = false,
                showCodenamesSettingsSheet = false,
                showUnoSettingsSheet = false,
                showHaftKhabisSettingsSheet = false,
                showChaharBargSettingsSheet = false,
                showHokmSettingsSheet = false,
                showKhafashiSettingsSheet = false,
                showYogiSettingsSheet = false,
                showMenschSettingsSheet = false
            )
        }
    }

    fun openEsmFamilSettings() {
        openActiveGameSettings()
    }

    fun closeEsmFamilSettings() {
        closeActiveGameSettings()
    }

    fun saveEsmFamilConfig(config: EsmFamilConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = EsmFamilConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = EsmFamilConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «اسم فامیل» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات بازی.")
                }
            }
        }
    }

    fun saveDotsAndBoxesConfig(config: DotsAndBoxesConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = DotsAndBoxesConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = DotsAndBoxesConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «نقطه و خط» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات نقطه و خط.")
                }
            }
        }
    }

    fun claimDotsAndBoxesEdge(edge: BoardEdge) {
        viewModelScope.launch {
            val res = sessionGateway.claimDotsAndBoxesEdge(edge)
            if (res.isFailure) {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun saveSpyConfig(config: SpyConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = SpyConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = SpyConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «جاسوس» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات جاسوس.")
                }
            }
        }
    }

    fun acknowledgeSpyRoleSeen() {
        viewModelScope.launch {
            val res = sessionGateway.acknowledgeSpyRoleSeen()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun startSpyAccusationVote(accusedPlayerId: PlayerId) {
        viewModelScope.launch {
            val res = sessionGateway.startSpyAccusationVote(accusedPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun castSpyVote(suspectPlayerId: PlayerId?) {
        viewModelScope.launch {
            val res = sessionGateway.castSpyVote(suspectPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitSpyLocationGuess(locationId: String) {
        viewModelScope.launch {
            val res = sessionGateway.submitSpyLocationGuess(locationId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun sheriffShootSpy(targetPlayerId: PlayerId) {
        viewModelScope.launch {
            val res = sessionGateway.sheriffShootSpy(targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitMrWhiteWordGuess(guessedWordFa: String) {
        viewModelScope.launch {
            val res = sessionGateway.submitMrWhiteWordGuess(guessedWordFa)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceSpyAfterRoundReveal() {
        viewModelScope.launch {
            val res = sessionGateway.advanceSpyAfterRoundReveal()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveMafiaConfig(config: MafiaConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = MafiaConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = MafiaConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showMafiaSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات مافیا ذخیره شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        localErrorFa = res.exceptionOrNull()?.message ?: "امکان ذخیره تنظیمات مافیا وجود ندارد."
                    )
                }
            }
        }
    }

    fun acknowledgeMafiaRoleSeen() {
        viewModelScope.launch {
            val res = sessionGateway.acknowledgeMafiaRoleSeen()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceMafiaDiscussion() {
        viewModelScope.launch {
            val res = sessionGateway.advanceMafiaDiscussion()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun castMafiaDayVote(targetPlayerId: PlayerId?) {
        viewModelScope.launch {
            val res = sessionGateway.castMafiaDayVote(targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun finishMafiaDefense() {
        viewModelScope.launch {
            val res = sessionGateway.finishMafiaDefense()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun castMafiaEliminationVote(eliminate: Boolean) {
        viewModelScope.launch {
            val res = sessionGateway.castMafiaEliminationVote(eliminate)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitMafiaNightAction(actionType: MafiaNightActionType, targetPlayerId: PlayerId?) {
        viewModelScope.launch {
            val res = sessionGateway.submitMafiaNightAction(actionType, targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceMafiaMorningReport() {
        viewModelScope.launch {
            val res = sessionGateway.advanceMafiaMorningReport()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveCodenamesConfig(config: CodenamesConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = CodenamesConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = CodenamesConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «کدنیمز» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات کدنیمز.")
                }
            }
        }
    }

    fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole) {
        viewModelScope.launch {
            val res = sessionGateway.assignCodenamesRole(targetPlayerId, role)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun autoAssignCodenamesTeams() {
        viewModelScope.launch {
            val res = sessionGateway.autoAssignCodenamesTeams()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun lockCodenamesTeamsAndDeal() {
        viewModelScope.launch {
            val res = sessionGateway.lockCodenamesTeamsAndDeal()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitCodenamesClue(clueWordFa: String, count: Int) {
        viewModelScope.launch {
            val res = sessionGateway.submitCodenamesClue(clueWordFa, count)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            } else {
                _uiState.update { it.copy(localErrorFa = null) }
            }
        }
    }

    fun toggleCodenamesCardSuggestion(cardIndex: Int) {
        viewModelScope.launch {
            val res = sessionGateway.toggleCodenamesCardSuggestion(cardIndex)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun confirmCodenamesCardGuess(cardIndex: Int) {
        viewModelScope.launch {
            val res = sessionGateway.confirmCodenamesCardGuess(cardIndex)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun endCodenamesGuessTurn() {
        viewModelScope.launch {
            val res = sessionGateway.endCodenamesGuessTurn()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveUnoConfig(config: UnoConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = UnoConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = UnoConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «اونو» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات اونو.")
                }
            }
        }
    }

    fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor) {
        viewModelScope.launch {
            val res = sessionGateway.chooseOpeningUnoWildColor(chosenColor)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ) {
        viewModelScope.launch {
            val res = sessionGateway.playUnoCard(slotRef, chosenWildColor, swapTargetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun drawUnoCard() {
        viewModelScope.launch {
            val res = sessionGateway.drawUnoCard()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ) {
        viewModelScope.launch {
            val res = sessionGateway.playDrawnUnoCard(chosenWildColor, swapTargetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun passAfterUnoDraw() {
        viewModelScope.launch {
            val res = sessionGateway.passAfterUnoDraw()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun acceptUnoPenalty() {
        viewModelScope.launch {
            val res = sessionGateway.acceptUnoPenalty()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun callUno() {
        viewModelScope.launch {
            val res = sessionGateway.callUno()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun catchForgotUno(targetPlayerId: PlayerId) {
        viewModelScope.launch {
            val res = sessionGateway.catchForgotUno(targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun challengeWildDrawFour() {
        viewModelScope.launch {
            val res = sessionGateway.challengeWildDrawFour()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun declineWildDrawFourChallenge() {
        viewModelScope.launch {
            val res = sessionGateway.declineWildDrawFourChallenge()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceUnoAfterRoundResults() {
        viewModelScope.launch {
            val res = sessionGateway.advanceUnoAfterRoundResults()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playUnoDiscardAll(slotRef: DeckSlotRef) {
        viewModelScope.launch {
            val res = sessionGateway.playUnoDiscardAll(slotRef)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor) {
        viewModelScope.launch {
            val res = sessionGateway.chooseUnoColorRouletteColor(chosenColor)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveHaftKhabisConfig(config: HaftKhabisConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = HaftKhabisConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = HaftKhabisConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «هفت خبیث» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات هفت خبیث.")
                }
            }
        }
    }

    fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit) {
        viewModelScope.launch {
            val res = sessionGateway.chooseOpeningHaftKhabisSuit(chosenSuit)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ) {
        viewModelScope.launch {
            val res = sessionGateway.playHaftKhabisCard(slotRef, chosenWildSuit, penaltyTargetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun drawHaftKhabisCard() {
        viewModelScope.launch {
            val res = sessionGateway.drawHaftKhabisCard()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ) {
        viewModelScope.launch {
            val res = sessionGateway.playDrawnHaftKhabisCard(chosenWildSuit, penaltyTargetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun passAfterHaftKhabisDraw() {
        viewModelScope.launch {
            val res = sessionGateway.passAfterHaftKhabisDraw()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun acceptHaftKhabisPenalty() {
        viewModelScope.launch {
            val res = sessionGateway.acceptHaftKhabisPenalty()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun callHaftKhabisSingleCard() {
        viewModelScope.launch {
            val res = sessionGateway.callHaftKhabisSingleCard()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId) {
        viewModelScope.launch {
            val res = sessionGateway.catchForgotHaftKhabisSingleCard(targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceHaftKhabisAfterRoundResults() {
        viewModelScope.launch {
            val res = sessionGateway.advanceHaftKhabisAfterRoundResults()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveChaharBargConfig(config: ChaharBargConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = ChaharBargConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = ChaharBargConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «چهاربرگ / پاسور» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات چهاربرگ.")
                }
            }
        }
    }

    fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef) {
        viewModelScope.launch {
            val res = sessionGateway.exposeChaharBargRoubazCard(slotRef)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef> = emptyList()
    ) {
        viewModelScope.launch {
            val res = sessionGateway.playChaharBargCard(slotRef, capturedTableSlotRefs)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceChaharBargAfterHandResults() {
        viewModelScope.launch {
            val res = sessionGateway.advanceChaharBargAfterHandResults()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveHokmConfig(config: HokmConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = HokmConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = HokmConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        showHokmSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «حکم» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات حکم.")
                }
            }
        }
    }

    fun selectHokmTrump(trumpSuit: PlayingSuit) {
        viewModelScope.launch {
            val res = sessionGateway.selectHokmTrump(trumpSuit)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playHokmCard(slotRef: DeckSlotRef) {
        viewModelScope.launch {
            val res = sessionGateway.playHokmCard(slotRef)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceHokmAfterHandResults() {
        viewModelScope.launch {
            val res = sessionGateway.advanceHokmAfterHandResults()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveMenschConfig(config: MenschConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = MenschConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = MenschConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        showHokmSettingsSheet = false,
                        showKhafashiSettingsSheet = false,
                        showYogiSettingsSheet = false,
                        showMenschSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «منچ» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات منچ.")
                }
            }
        }
    }

    fun rollMenschDice() {
        viewModelScope.launch {
            val res = sessionGateway.rollMenschDice()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun moveMenschPawn(pawnIndex: Int) {
        viewModelScope.launch {
            val res = sessionGateway.moveMenschPawn(pawnIndex)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun replaySoloChaharBargMatch() {
        replaySoloMatch()
    }

    fun replaySoloMatch() {
        viewModelScope.launch {
            val res = sessionGateway.replaySoloMatch()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveKhafashiConfig(config: KhafashiConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = KhafashiConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = KhafashiConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        showHokmSettingsSheet = false,
                        showKhafashiSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «خفاشی» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات خفاشی.")
                }
            }
        }
    }

    fun startKhafashiCountingRound() {
        viewModelScope.launch {
            val res = sessionGateway.startKhafashiCountingRound()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun completeKhafashiCountStep(expectedStep: Int) {
        viewModelScope.launch {
            val res = sessionGateway.completeKhafashiCountStep(expectedStep)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun reportKhafashiMistake(accusedPlayerId: PlayerId? = null) {
        viewModelScope.launch {
            val res = sessionGateway.reportKhafashiMistake(accusedPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun confirmKhafashiMistake() {
        viewModelScope.launch {
            val res = sessionGateway.confirmKhafashiMistake()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun dismissKhafashiMistake() {
        viewModelScope.launch {
            val res = sessionGateway.dismissKhafashiMistake()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun acknowledgeKhafashiNewRule() {
        viewModelScope.launch {
            val res = sessionGateway.acknowledgeKhafashiNewRule()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun saveYogiConfig(config: YogiConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = YogiConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = YogiConstants.GAME_ID,
            customOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
                existingOptions = existingSettings.customOptions,
                newGameOptions = config.toRawConfigMap()
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        showEsmFamilSettingsSheet = false,
                        showDotsAndBoxesSettingsSheet = false,
                        showSpySettingsSheet = false,
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        showHokmSettingsSheet = false,
                        showKhafashiSettingsSheet = false,
                        showYogiSettingsSheet = false,
                        showMenschSettingsSheet = false,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات «یوگی» در اتاق ثبت شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "خطا در ذخیره تنظیمات یوگی.")
                }
            }
        }
    }

    fun drawYogiCard() {
        viewModelScope.launch {
            val res = sessionGateway.drawYogiCard()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun confirmYogiPoseAdopted() {
        viewModelScope.launch {
            val res = sessionGateway.confirmYogiPoseAdopted()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun forfeitYogiPose() {
        viewModelScope.launch {
            val res = sessionGateway.forfeitYogiPose()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun reportYogiViolation(targetPlayerId: PlayerId) {
        viewModelScope.launch {
            val res = sessionGateway.reportYogiViolation(targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun confirmYogiViolation() {
        viewModelScope.launch {
            val res = sessionGateway.confirmYogiViolation()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun dismissYogiViolation() {
        viewModelScope.launch {
            val res = sessionGateway.dismissYogiViolation()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun declareYogiSharedVictory() {
        viewModelScope.launch {
            val res = sessionGateway.declareYogiSharedVictory()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun assignPantomimePlayerToTeam(playerId: PlayerId, targetTeamId: String) {
        viewModelScope.launch {
            val res = sessionGateway.assignPantomimePlayerToTeam(playerId, targetTeamId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun changePantomimeTeamCount(teamCount: Int) {
        viewModelScope.launch {
            val res = sessionGateway.changePantomimeTeamCount(teamCount)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun startPantomimeMatch() {
        viewModelScope.launch {
            val res = sessionGateway.startPantomimeMatch()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun selectPantomimeCategoryAndDifficulty(category: PantomimeCategory, difficulty: PantomimeDifficulty) {
        viewModelScope.launch {
            val res = sessionGateway.selectPantomimeCategoryAndDifficulty(category, difficulty)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun swapPantomimeWord() {
        viewModelScope.launch {
            val res = sessionGateway.swapPantomimeWord()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun startPantomimeActingTimer() {
        viewModelScope.launch {
            val res = sessionGateway.startPantomimeActingTimer()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun recordPantomimeFoul() {
        viewModelScope.launch {
            val res = sessionGateway.recordPantomimeFoul()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun markPantomimeWordGuessed() {
        viewModelScope.launch {
            val res = sessionGateway.markPantomimeWordGuessed()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun skipPantomimeTurn() {
        viewModelScope.launch {
            val res = sessionGateway.skipPantomimeTurn()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advancePantomimeNextTurn() {
        viewModelScope.launch {
            val res = sessionGateway.advancePantomimeNextTurn()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun rollSnakesAndLaddersDice() {
        viewModelScope.launch {
            val res = sessionGateway.rollSnakesAndLaddersDice()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun chooseSnakesAndLaddersSwapTarget(targetPlayerId: String?) {
        viewModelScope.launch {
            val res = sessionGateway.chooseSnakesAndLaddersSwapTarget(targetPlayerId)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun useSherYadetNareHint() {
        viewModelScope.launch {
            val res = sessionGateway.useSherYadetNareHint()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitSherYadetNareChoice(optionIndex: Int) {
        viewModelScope.launch {
            val res = sessionGateway.submitSherYadetNareChoice(optionIndex)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun judgeSherYadetNareRecite(outcome: ReciteJudgeOutcome) {
        viewModelScope.launch {
            val res = sessionGateway.judgeSherYadetNareRecite(outcome)
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun advanceSherYadetNareNextTurn() {
        viewModelScope.launch {
            val res = sessionGateway.advanceSherYadetNareNextTurn()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    private fun launchTajerShahrAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun rollTajerShahrDice() = launchTajerShahrAction { sessionGateway.rollTajerShahrDice() }
    fun buyTajerShahrProperty() = launchTajerShahrAction { sessionGateway.buyTajerShahrProperty() }
    fun skipBuyTajerShahrProperty() = launchTajerShahrAction { sessionGateway.skipBuyTajerShahrProperty() }
    fun startTajerShahrAuction() = launchTajerShahrAction { sessionGateway.startTajerShahrAuction() }
    fun placeTajerShahrAuctionBid(amount: Int) = launchTajerShahrAction { sessionGateway.placeTajerShahrAuctionBid(amount) }
    fun passTajerShahrAuction() = launchTajerShahrAction { sessionGateway.passTajerShahrAuction() }
    fun proposeTajerShahrTrade(
        targetPlayerId: String,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>,
        offeredCash: Int,
        requestedCash: Int
    ) = launchTajerShahrAction {
        sessionGateway.proposeTajerShahrTrade(targetPlayerId, offeredTileIds, requestedTileIds, offeredCash, requestedCash)
    }
    fun acceptTajerShahrTrade() = launchTajerShahrAction { sessionGateway.acceptTajerShahrTrade() }
    fun rejectTajerShahrTrade() = launchTajerShahrAction { sessionGateway.rejectTajerShahrTrade() }
    fun cancelTajerShahrTrade() = launchTajerShahrAction { sessionGateway.cancelTajerShahrTrade() }
    fun buildTajerShahrHouse(tileIndex: Int) = launchTajerShahrAction { sessionGateway.buildTajerShahrHouse(tileIndex) }
    fun sellTajerShahrHouse(tileIndex: Int) = launchTajerShahrAction { sessionGateway.sellTajerShahrHouse(tileIndex) }
    fun mortgageTajerShahrProperty(tileIndex: Int) = launchTajerShahrAction { sessionGateway.mortgageTajerShahrProperty(tileIndex) }
    fun unmortgageTajerShahrProperty(tileIndex: Int) = launchTajerShahrAction { sessionGateway.unmortgageTajerShahrProperty(tileIndex) }
    fun payTajerShahrJailFine() = launchTajerShahrAction { sessionGateway.payTajerShahrJailFine() }
    fun useTajerShahrJailFreeCard() = launchTajerShahrAction { sessionGateway.useTajerShahrJailFreeCard() }
    fun payTajerShahrDebt() = launchTajerShahrAction { sessionGateway.payTajerShahrDebt() }
    fun declareTajerShahrBankruptcy() = launchTajerShahrAction { sessionGateway.declareTajerShahrBankruptcy() }
    fun endTajerShahrTurn() = launchTajerShahrAction { sessionGateway.endTajerShahrTurn() }

    private fun launchChessAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun makeChessMove(
        from: Int,
        to: Int,
        promotion: com.example.game.chess.ChessPieceType? = null
    ) = launchChessAction { sessionGateway.makeChessMove(from, to, promotion) }
    fun resignChess() = launchChessAction { sessionGateway.resignChess() }
    fun offerChessDraw() = launchChessAction { sessionGateway.offerChessDraw() }
    fun acceptChessDraw() = launchChessAction { sessionGateway.acceptChessDraw() }
    fun declineChessDraw() = launchChessAction { sessionGateway.declineChessDraw() }

    private fun launchBattleshipAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitBattleshipPlacement(ships: List<com.example.game.battleship.PlacedShip>) =
        launchBattleshipAction { sessionGateway.submitBattleshipPlacement(ships) }
    fun fireBattleshipShot(row: Int, col: Int) =
        launchBattleshipAction { sessionGateway.fireBattleshipShot(row, col) }
    fun fireBattleshipSalvo(targets: List<com.example.game.battleship.GridCell>) =
        launchBattleshipAction { sessionGateway.fireBattleshipSalvo(targets) }
    fun useBattleshipSonar(centerRow: Int, centerCol: Int) =
        launchBattleshipAction { sessionGateway.useBattleshipSonar(centerRow, centerCol) }
    fun resignBattleship() =
        launchBattleshipAction { sessionGateway.resignBattleship() }

    private fun launchFootballAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun flickFootballShot(capIndex: Int, quantizedVx: Int, quantizedVy: Int) =
        launchFootballAction { sessionGateway.flickFootballShot(capIndex, quantizedVx, quantizedVy) }
    fun expireFootballClock() =
        launchFootballAction { sessionGateway.expireFootballClock() }
    fun resignFootball() =
        launchFootballAction { sessionGateway.resignFootball() }

    private fun launchBluffAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun playBluffClaim(cardIds: List<String>, claimedRank: com.example.game.carddeck.PlayingRank) =
        launchBluffAction { sessionGateway.playBluffClaim(cardIds, claimedRank) }
    fun callBluff() =
        launchBluffAction { sessionGateway.callBluff() }
    fun passBluffTurn() =
        launchBluffAction { sessionGateway.passBluffTurn() }
    fun acknowledgeBluffReveal() =
        launchBluffAction { sessionGateway.acknowledgeBluffReveal() }

    private fun launchGolYaPoochAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun hideGolYaPooch(handIndex: Int) =
        launchGolYaPoochAction { sessionGateway.hideGolYaPooch(handIndex) }
    fun guessGolYaPooch(handIndex: Int, useTakZarb: Boolean) =
        launchGolYaPoochAction { sessionGateway.guessGolYaPooch(handIndex, useTakZarb) }
    fun eliminatePoochGolYaPooch(handIndex: Int) =
        launchGolYaPoochAction { sessionGateway.eliminatePoochGolYaPooch(handIndex) }
    fun nextRoundGolYaPooch() =
        launchGolYaPoochAction { sessionGateway.nextRoundGolYaPooch() }

    private fun launchDabernaAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun drawDabernaTile() =
        launchDabernaAction { sessionGateway.drawDabernaTile() }
    fun toggleDabernaAutoDraw(enabled: Boolean) =
        launchDabernaAction { sessionGateway.toggleDabernaAutoDraw(enabled) }
    fun markDabernaCell(cardIndex: Int, row: Int, col: Int) =
        launchDabernaAction { sessionGateway.markDabernaCell(cardIndex, row, col) }
    fun claimDabernaPrize(prizeType: com.example.game.daberna.DabernaPrizeType) =
        launchDabernaAction { sessionGateway.claimDabernaPrize(prizeType) }

    private fun launchKahrobaAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun takeKahrobaDifferentGems(gems: Set<com.example.game.kahroba.KahrobaGem>) =
        launchKahrobaAction { sessionGateway.takeKahrobaDifferentGems(gems) }
    fun takeKahrobaTwoSameGem(gem: com.example.game.kahroba.KahrobaGem) =
        launchKahrobaAction { sessionGateway.takeKahrobaTwoSameGem(gem) }
    fun reserveKahrobaBoardCard(tier: Int, slot: Int) =
        launchKahrobaAction { sessionGateway.reserveKahrobaBoardCard(tier, slot) }
    fun reserveKahrobaDeckTop(tier: Int) =
        launchKahrobaAction { sessionGateway.reserveKahrobaDeckTop(tier) }
    fun purchaseKahrobaBoardCard(tier: Int, slot: Int) =
        launchKahrobaAction { sessionGateway.purchaseKahrobaBoardCard(tier, slot) }
    fun purchaseKahrobaReservedCard(cardId: Int) =
        launchKahrobaAction { sessionGateway.purchaseKahrobaReservedCard(cardId) }
    fun discardKahrobaTokens(tokens: Map<com.example.game.kahroba.KahrobaGem, Int>) =
        launchKahrobaAction { sessionGateway.discardKahrobaTokens(tokens) }
    fun selectKahrobaNoble(nobleId: Int) =
        launchKahrobaAction { sessionGateway.selectKahrobaNoble(nobleId) }

    private fun launchTriviaAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            if (res.isFailure) {
                _uiState.update { it.copy(localErrorFa = res.exceptionOrNull()?.message) }
            }
        }
    }

    fun submitTriviaAnswer(questionIndex: Int, optionIndex: Int, elapsedMs: Long) =
        launchTriviaAction { sessionGateway.submitTriviaAnswer(questionIndex, optionIndex, elapsedMs) }
    fun useTriviaLifeline(lifeline: com.example.game.trivia.TriviaLifeline) =
        launchTriviaAction { sessionGateway.useTriviaLifeline(lifeline) }
    fun pickTriviaCategory(category: com.example.game.trivia.TriviaCategory) =
        launchTriviaAction { sessionGateway.pickTriviaCategory(category) }
    fun advanceTriviaRound() =
        launchTriviaAction { sessionGateway.advanceTriviaRound() }
    fun timeoutTriviaRound(questionIndex: Int) =
        launchTriviaAction { sessionGateway.timeoutTriviaRound(questionIndex) }

    fun saveRelayEndpoint(raw: String) {
        val trimmed = raw.trim().take(256)
        _savedRelayEndpoint.value = trimmed
        _uiState.update { it.copy(onlineRelayEndpoint = trimmed) }
        appPreferencesRepository?.let { repo ->
            viewModelScope.launch { repo.setOnlineRelayEndpoint(trimmed) }
        }
    }

    fun createOnlineRoom(
        relayEndpointRaw: String,
        onRoomCreated: (() -> Unit)? = null
    ) {
        val state = _uiState.value
        val displayName = state.displayNameInput.trim().ifEmpty { "میزبان" }
        val trimmedEndpoint = relayEndpointRaw.trim()
        val parsed = com.example.transport.relay.RelayEndpointConfig.parse(trimmedEndpoint)
        if (parsed.isFailure) {
            _uiState.update {
                it.copy(localErrorFa = parsed.exceptionOrNull()?.message ?: "آدرس سرور رله نامعتبر است.")
            }
            return
        }
        saveRelayEndpoint(trimmedEndpoint)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            val settings = LobbySettings(
                selectedGameId = state.selectedGameId,
                maxPlayers = state.selectedMaxPlayers
            )
            val res = sessionGateway.createOnlineRoom(
                displayName = displayName,
                mode = state.selectedGovernanceMode,
                settings = settings,
                relayEndpointRaw = trimmedEndpoint,
                avatarToken = currentAvatarToken()
            )
            _uiState.update { current ->
                if (res.isSuccess) {
                    current.copy(isBusy = false, localErrorFa = null)
                } else {
                    current.copy(
                        isBusy = false,
                        localErrorFa = res.exceptionOrNull()?.message ?: "ساخت اتاق آنلاین ناموفق بود."
                    )
                }
            }
            if (res.isSuccess) {
                onRoomCreated?.invoke()
            }
        }
    }

    fun joinOnlineRoom(
        roomCodeRaw: String,
        relayEndpointRaw: String,
        onJoined: (() -> Unit)? = null
    ) {
        val state = _uiState.value
        val displayName = state.displayNameInput.trim().ifEmpty { "بازیکن" }
        val trimmedEndpoint = relayEndpointRaw.trim()
        val parsedEndpoint = com.example.transport.relay.RelayEndpointConfig.parse(trimmedEndpoint)
        if (parsedEndpoint.isFailure) {
            _uiState.update {
                it.copy(localErrorFa = parsedEndpoint.exceptionOrNull()?.message ?: "آدرس سرور رله نامعتبر است.")
            }
            return
        }
        val normalizedCode = com.example.transport.relay.RelayProtocolCodec.normalizeRoomCode(roomCodeRaw)
        if (normalizedCode == null) {
            _uiState.update {
                it.copy(localErrorFa = "کد اتاق آنلاین باید دقیقاً ۶ رقم عددی باشد.")
            }
            return
        }
        saveRelayEndpoint(trimmedEndpoint)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            val res = sessionGateway.joinOnlineRoom(
                displayName = displayName,
                roomCodeRaw = normalizedCode,
                relayEndpointRaw = trimmedEndpoint,
                avatarToken = currentAvatarToken()
            )
            _uiState.update { current ->
                if (res.isSuccess) {
                    current.copy(isBusy = false, localErrorFa = null)
                } else {
                    current.copy(
                        isBusy = false,
                        localErrorFa = res.exceptionOrNull()?.message ?: "ورود به اتاق آنلاین ناموفق بود."
                    )
                }
            }
            if (res.isSuccess) {
                onJoined?.invoke()
            }
        }
    }

    fun startMatch() {
        viewModelScope.launch {
            val res = sessionGateway.startGame()
            if (res.isFailure) {
                _uiState.update {
                    it.copy(localErrorFa = res.exceptionOrNull()?.message ?: "شرایط شروع مسابقه هنوز کامل نشده است.")
                }
            }
        }
    }

    fun kickPlayer(targetPlayerId: PlayerId) {
        viewModelScope.launch {
            sessionGateway.kickPlayer(targetPlayerId)
        }
    }

    fun transferHumanHost(targetPlayerId: PlayerId) {
        viewModelScope.launch {
            sessionGateway.transferHumanHost(targetPlayerId)
        }
    }

    fun updateDraftAnswer(category: String, value: String) {
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            sessionGateway.updateLocalDraft(category, value)
        }
    }

    fun pressStop() {
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            sessionGateway.pressStop()
        }
    }

    fun setWordScore(targetPlayerId: PlayerId, category: String, score: Int) {
        viewModelScope.launch {
            sessionGateway.submitWordScore(targetPlayerId, category, score)
        }
    }

    fun approveRoundScores() {
        viewModelScope.launch {
            sessionGateway.approveScores()
        }
    }

    fun advanceAfterRoundResults() {
        viewModelScope.launch {
            sessionGateway.advanceAfterRoundResults()
        }
    }

    fun returnToLobbyAfterMatch() {
        viewModelScope.launch {
            sessionGateway.completeMatchReturnToLobby(null)
        }
    }

    /**
     * ساخت مستقیم یک اتاق واقعی LAN در حالت «جام شبکه محلی» با بازی اول چیدمان.
     */
    fun createLanTournamentRoom(
        tournament: com.example.domain.model.LanTournamentState,
        onEnteredSession: () -> Unit
    ) {
        val firstGameId = tournament.gameIds.firstOrNull() ?: return
        val current = _uiState.value
        val displayName = current.displayNameInput.trim().ifEmpty { "میزبان" }
        val catalog = gameRegistry.catalogGames()
        val recommendedMax = com.example.domain.model.LanTournamentEngine.recommendedRoomMaxPlayers(
            gameIds = tournament.gameIds,
            availableGames = catalog,
            defaultMax = current.selectedMaxPlayers
        )
        val minRequired = catalog.firstOrNull { it.id == firstGameId }?.playerLimit?.minPlayers ?: RoomGovernanceConstants.MIN_ROOM_PLAYERS
        val baseConfig = gameRegistry.findById(firstGameId)?.defaultConfig().orEmpty()
        val mergedOptions = com.example.domain.model.LanTournamentCodec.putIntoOptions(
            options = baseConfig,
            tournament = tournament.copy(currentGameIndex = 0)
        )
        val settings = LobbySettings(
            selectedGameId = firstGameId,
            maxPlayers = recommendedMax,
            minPlayersToStart = minRequired.coerceIn(RoomGovernanceConstants.MIN_ROOM_PLAYERS, recommendedMax),
            customOptions = mergedOptions
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null, selectedGameId = firstGameId) }
            val avatarToken = currentAvatarToken()
            persistProfile(displayName, avatarToken)
            val result = sessionGateway.createRoom(
                displayName = displayName,
                mode = RoomGovernanceMode.PLAYER_HOST,
                settings = settings,
                avatarToken = avatarToken
            )
            if (result.isSuccess) {
                val createdSnap = sessionGateway.snapshot.value
                val hostId = createdSnap?.localPlayerId?.value
                if (hostId != null && createdSnap.activeLanTournament?.hostPlayerId == null) {
                    val stamped = tournament.copy(hostPlayerId = hostId, currentGameIndex = 0)
                    val curSettings = createdSnap.roomState.settings ?: settings
                    sessionGateway.updateLobbySettings(
                        curSettings.copy(
                            customOptions = com.example.domain.model.LanTournamentCodec.putIntoOptions(
                                curSettings.customOptions,
                                stamped
                            )
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        localErrorFa = null,
                        statusMessageFa = "اتاق «${tournament.titleFa}» ساخته شد."
                    )
                }
                onEnteredSession()
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        localErrorFa = result.exceptionOrNull()?.message
                            ?: "امکان ساخت اتاق جام روی این شبکه محلی وجود ندارد."
                    )
                }
            }
        }
    }

    /**
     * حرکت یک‌تپ میزبان به بازی بعدی چیدمان «جام شبکه محلی» با حفظ تمام اعضای اتاق.
     */
    fun advanceLanTournamentToNextGame() {
        val snap = _uiState.value.liveSnapshot ?: return
        val currentTour = snap.activeLanTournament ?: return
        if (currentTour.isFinished || !currentTour.hasNextGame) return
        val advanced = com.example.domain.model.LanTournamentEngine.advanceToNextGame(currentTour)
        val nextGameId = advanced.currentGameId ?: return
        val plugin = gameRegistry.findById(nextGameId)
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = nextGameId,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updatedOptions = com.example.domain.model.LanTournamentCodec.putIntoOptions(
            options = plugin?.defaultConfig().orEmpty(),
            tournament = advanced
        )
        val updatedSettings = existingSettings.copy(
            selectedGameId = nextGameId,
            customOptions = updatedOptions
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updatedSettings)
            if (snap.roomState.phase == RoomPhase.IN_MATCH) {
                sessionGateway.completeMatchReturnToLobby(null)
            }
            if (res.isSuccess) {
                val gameTitle = plugin?.metadata?.titleFa ?: nextGameId
                _uiState.update {
                    it.copy(
                        selectedGameId = nextGameId,
                        localErrorFa = null,
                        statusMessageFa = "مرحله بعدی جام: «$gameTitle»"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        localErrorFa = res.exceptionOrNull()?.message
                            ?: "امکان رفتن به بازی بعدی جام وجود ندارد."
                    )
                }
            }
        }
    }

    /**
     * شروع یک جام شبکه محلی تازه در همان اتاق فعلی با حفظ تمام دوستان متصل.
     */
    fun startNewLanTournamentInSameRoom(customTournament: com.example.domain.model.LanTournamentState? = null) {
        val snap = _uiState.value.liveSnapshot ?: return
        val prev = snap.activeLanTournament
        val catalog = gameRegistry.catalogGames()
        val freshGames = customTournament?.gameIds
            ?: com.example.domain.model.LanTournamentEngine.generateRecommendedLineup(
                availableGames = catalog,
                legCount = prev?.gameIds?.size ?: 3
            )
        val freshTour = customTournament?.copy(hostPlayerId = snap.localPlayerId.value, currentGameIndex = 0)
            ?: com.example.domain.model.LanTournamentEngine.createTournament(
                titleFa = prev?.titleFa ?: com.example.domain.model.LanTournamentState.DEFAULT_TITLE_FA,
                gameIds = freshGames,
                scoringPreset = prev?.scoringPreset ?: com.example.domain.model.TournamentScoringPreset.CLASSIC_PODIUM,
                tournamentId = "lantour_${java.util.UUID.randomUUID().toString().take(8)}",
                hostPlayerId = snap.localPlayerId.value
            )
        val firstGameId = freshTour.gameIds.firstOrNull() ?: return
        val plugin = gameRegistry.findById(firstGameId)
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = firstGameId,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updatedSettings = existingSettings.copy(
            selectedGameId = firstGameId,
            customOptions = com.example.domain.model.LanTournamentCodec.putIntoOptions(
                options = plugin?.defaultConfig().orEmpty(),
                tournament = freshTour
            )
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updatedSettings)
            if (snap.roomState.phase == RoomPhase.IN_MATCH) {
                sessionGateway.completeMatchReturnToLobby(null)
            }
            if (res.isSuccess) {
                lanTournamentRecordedKeys.clear()
                _uiState.update {
                    it.copy(
                        selectedGameId = firstGameId,
                        localErrorFa = null,
                        statusMessageFa = "جام جدید در همین اتاق شروع شد."
                    )
                }
            }
        }
    }

    fun proposeEarlyTermination() {
        val snap = _uiState.value.liveSnapshot ?: return
        if (snap.roomState.phase != RoomPhase.IN_MATCH) return
        val voteId = "vote-${snap.roomState.completedMatchCount}-${voteSeq.incrementAndGet()}"
        viewModelScope.launch {
            sessionGateway.proposeOrCastEarlyTermination(
                voteId = voteId,
                approve = true,
                proposeIfNone = true
            )
        }
    }

    fun castEarlyTerminationVote(approve: Boolean) {
        val activeVote = _uiState.value.liveSnapshot?.roomState?.activeVote ?: return
        viewModelScope.launch {
            sessionGateway.proposeOrCastEarlyTermination(
                voteId = activeVote.voteId,
                approve = approve,
                proposeIfNone = false
            )
        }
    }

    fun leaveRoomGracefully(onLeftRoom: () -> Unit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    showEsmFamilSettingsSheet = false,
                    showDotsAndBoxesSettingsSheet = false,
                    showSpySettingsSheet = false,
                    showMafiaSettingsSheet = false,
                    showCodenamesSettingsSheet = false,
                    showUnoSettingsSheet = false,
                    showHaftKhabisSettingsSheet = false,
                    showChaharBargSettingsSheet = false,
                    showHokmSettingsSheet = false,
                    showKhafashiSettingsSheet = false,
                    showYogiSettingsSheet = false,
                    showMenschSettingsSheet = false,
                    isChatSheetOpen = false,
                    unreadChatCount = 0,
                    isPartyStatsSheetOpen = false
                )
            }
            lastSeenChatMessageId = null
            sessionGateway.leaveRoomGracefully()
            _uiState.update { it.copy(isBusy = false, localErrorFa = null, statusMessageFa = null) }
            onLeftRoom()
        }
    }

    fun openChatSheet() {
        val latestId = _uiState.value.liveSnapshot?.chatMessages
            ?.lastOrNull { !TabletopEmotes.isEmotePayload(it.text) }
            ?.id
        lastSeenChatMessageId = latestId
        _uiState.update { it.copy(isChatSheetOpen = true, unreadChatCount = 0) }
    }

    fun closeChatSheet() {
        val latestId = _uiState.value.liveSnapshot?.chatMessages
            ?.lastOrNull { !TabletopEmotes.isEmotePayload(it.text) }
            ?.id
        lastSeenChatMessageId = latestId
        _uiState.update { it.copy(isChatSheetOpen = false, unreadChatCount = 0) }
    }

    fun sendQuickReaction(emoji: String) {
        viewModelScope.launch {
            sessionGateway.sendReaction(emoji)
        }
    }

    fun sendChatMessage(text: String) {
        viewModelScope.launch {
            sessionGateway.sendChatMessage(text)
        }
    }

    fun sendTabletopEmote(emoteId: String) {
        viewModelScope.launch {
            sessionGateway.sendTabletopEmote(emoteId)
        }
    }

    fun openPartyStatsSheet() {
        _uiState.update { it.copy(isPartyStatsSheetOpen = true) }
    }

    fun closePartyStatsSheet() {
        _uiState.update { it.copy(isPartyStatsSheetOpen = false) }
    }

    fun clearPartyStats() {
        val repo = partyStatsRepository ?: return
        viewModelScope.launch {
            runCatching { repo.clearAllStats() }
        }
    }

    fun saveGameConfigPreset(
        gameId: String,
        presetNameFa: String,
        configSchemaVersion: Int,
        entries: Map<String, String>
    ) {
        val repo = gameConfigPresetRepository ?: return
        val trimmed = presetNameFa.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                repo.savePreset(
                    SavedGameConfigPreset(
                        id = 0L,
                        gameId = gameId,
                        presetNameFa = trimmed,
                        configSchemaVersion = configSchemaVersion.coerceAtLeast(1),
                        isDefault = false,
                        entries = entries,
                        createdAtEpochMs = System.currentTimeMillis(),
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(statusMessageFa = "پیش‌تنظیم «$trimmed» ذخیره شد.") }
            }.onFailure { err ->
                _uiState.update { it.copy(localErrorFa = "خطا در ذخیره پیش‌تنظیم: ${err.message}") }
            }
        }
    }

    fun deleteGameConfigPreset(presetId: Long) {
        val repo = gameConfigPresetRepository ?: return
        viewModelScope.launch {
            runCatching { repo.deletePreset(presetId) }
        }
    }

    fun saveCurrentRoomAsTable(nameFa: String?, botDifficulty: BotDifficulty = BotDifficulty.MEDIUM) {
        val repo = gameConfigPresetRepository ?: return
        val snap = _uiState.value.liveSnapshot ?: return
        val room = snap.roomState
        val settings = room.settings ?: return
        val gameId = settings.selectedGameId
        val gameTitle = gameRegistry.findById(gameId)?.metadata?.titleFa ?: gameId
        val playersCount = room.seatedParticipants.size.coerceAtLeast(1)
        val botsCount = room.seatedParticipants.count {
            com.example.game.bot.BotPlayerCatalog.isBotPlayerId(it.playerId)
        }
        val tableName = nameFa?.trim()?.takeIf { it.isNotEmpty() }
            ?: SavedTableSummaryBuilder.defaultTableNameFa(
                gameId = gameId,
                gameTitleFa = gameTitle,
                playMode = SavedTablePlayMode.LAN_HOST,
                playerCount = playersCount
            )
        val now = System.currentTimeMillis()
        val table = SavedTablePreset(
            id = 0L,
            gameId = gameId,
            tableNameFa = tableName.take(40),
            playMode = SavedTablePlayMode.LAN_HOST,
            playerCount = playersCount,
            botCount = botsCount,
            botDifficulty = botDifficulty,
            configSchemaVersion = 1,
            gameConfigEntries = SavedTablePreset.stripTableMetadata(settings.customOptions),
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            runCatching {
                repo.savePreset(table.toSavedGameConfigPreset(), nowEpochMs = now)
            }.onSuccess {
                _uiState.update { it.copy(statusMessageFa = "میز «${table.tableNameFa}» در میزهای آماده ذخیره شد.") }
            }.onFailure { err ->
                _uiState.update { it.copy(localErrorFa = "خطا در ذخیره میز: ${err.message}") }
            }
        }
    }

    fun applySavedTableToLobby(table: SavedTablePreset) {
        val snap = _uiState.value.liveSnapshot ?: return
        val plugin = gameRegistry.findById(table.gameId)
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = table.gameId,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val cleanEntries = SavedTablePreset.stripTableMetadata(table.gameConfigEntries)
        val mergedOptions = com.example.domain.model.LanTournamentCodec.mergePreservingTournament(
            existingOptions = existingSettings.customOptions,
            newGameOptions = plugin?.defaultConfig().orEmpty() + cleanEntries
        )
        val updated = existingSettings.copy(
            selectedGameId = table.gameId,
            customOptions = mergedOptions
        )
        viewModelScope.launch {
            val res = sessionGateway.updateLobbySettings(updated)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        selectedGameId = table.gameId,
                        localErrorFa = null,
                        statusMessageFa = "تنظیمات میز «${table.tableNameFa}» روی اتاق اعمال شد."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        localErrorFa = res.exceptionOrNull()?.message ?: "امکان اعمال تنظیمات میز وجود ندارد."
                    )
                }
            }
        }
    }

    private fun observePresetsForGame(gameId: String) {
        val repo = gameConfigPresetRepository ?: return
        if (observedPresetGameId == gameId && presetsObserverJob != null) return
        observedPresetGameId = gameId
        presetsObserverJob?.cancel()
        presetsObserverJob = viewModelScope.launch {
            repo.observePresetsForGame(gameId).collectLatest { list ->
                _uiState.update { it.copy(activeGamePresets = list) }
            }
        }
    }

    private fun persistAvatarIfProfileExists() {
        val repo = playerProfileRepository ?: return
        val name = _uiState.value.displayNameInput.trim()
        if (name.isEmpty()) return
        val token = currentAvatarToken()
        viewModelScope.launch {
            runCatching {
                repo.saveProfile(displayNameFa = name, avatarToken = token)
            }
        }
    }

    private suspend fun persistProfile(name: String, avatarToken: String) {
        val repo = playerProfileRepository ?: return
        runCatching {
            repo.saveProfile(
                displayNameFa = name,
                avatarToken = avatarToken
            )
        }
    }

    private fun formatJoinErrorFa(error: Throwable?): String {
        val raw = error?.message.orEmpty()
        return when {
            raw.contains("RoomId is required", ignoreCase = true) ->
                "برای اتصال مستقیم بدون کشف خودکار، لطفاً کد کامل پیوستن (JB1-...) را وارد کنید."
            raw.contains("Invalid", ignoreCase = true) || raw.contains("format", ignoreCase = true) ->
                "قالب کد پیوستن یا نشانی IP:Port معتبر نیست."
            raw.contains("refused", ignoreCase = true) || raw.contains("timeout", ignoreCase = true) ->
                "پاسخی از اتاق دریافت نشد. مطمئن شوید به همان وای‌فای یا هات‌اسپات متصل هستید."
            raw.isNotBlank() -> "اتصال به اتاق ناموفق بود: $raw"
            else -> "اتصال به اتاق ناموفق بود. لطفاً اتصال شبکه محلی خود را بررسی کنید."
        }
    }

    companion object {
        fun factory(
            sessionGateway: SessionGateway,
            playerProfileRepository: LocalPlayerProfileRepository? = null,
            gameRegistry: GameRegistry = DefaultGameRegistry.create(),
            gameConfigPresetRepository: GameConfigPresetRepository? = null,
            partyStatsRepository: PartyStatsRepository? = null,
            appPreferencesRepository: AppPreferencesRepository? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SessionViewModel(
                        sessionGateway = sessionGateway,
                        playerProfileRepository = playerProfileRepository,
                        gameRegistry = gameRegistry,
                        gameConfigPresetRepository = gameConfigPresetRepository,
                        partyStatsRepository = partyStatsRepository,
                        appPreferencesRepository = appPreferencesRepository
                    ) as T
                }
            }
        }
    }
}
