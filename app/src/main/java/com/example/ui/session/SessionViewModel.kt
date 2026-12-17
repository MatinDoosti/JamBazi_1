package com.example.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameRegistry
import com.example.domain.repository.LocalPlayerProfileRepository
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
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceConstants
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomPhase
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SessionGateway
import com.example.transport.DiscoveredRoom
import com.example.transport.LocalNetworkStatus
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * وضعیت یکپارچه و واکنش‌گرای رابط کاربری نشست آفلاین (ساخت اتاق، پیوستن، لابی، امنیت SAS و گیم‌پلی زنده).
 */
data class SessionScreenUiState(
    val displayNameInput: String = "",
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
    val isDiscovering: Boolean = false,
    val isBusy: Boolean = false,
    val localErrorFa: String? = null,
    val statusMessageFa: String? = null,
    val showEsmFamilSettingsSheet: Boolean = false,
    val showDotsAndBoxesSettingsSheet: Boolean = false,
    val showSpySettingsSheet: Boolean = false,
    val showCodenamesSettingsSheet: Boolean = false,
    val showUnoSettingsSheet: Boolean = false,
    val showHaftKhabisSettingsSheet: Boolean = false,
    val showChaharBargSettingsSheet: Boolean = false,
    val showKhafashiSettingsSheet: Boolean = false,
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
    private val gameRegistry: GameRegistry = DefaultGameRegistry.create()
) : ViewModel() {

    private val voteSeq = AtomicLong(0L)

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

    init {
        if (playerProfileRepository != null) {
            viewModelScope.launch {
                val saved = runCatching { playerProfileRepository.getProfile() }.getOrNull()
                if (saved != null && _uiState.value.displayNameInput.isBlank()) {
                    _uiState.update { it.copy(displayNameInput = saved.displayNameFa) }
                }
            }
        }
        viewModelScope.launch {
            sessionGateway.snapshot.collectLatest { snap ->
                _uiState.update { state ->
                    state.copy(
                        liveSnapshot = snap,
                        isDiscovering = snap?.phase == LiveSessionPhase.DISCOVERING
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

    fun onPreselectGame(gameId: String) {
        _uiState.update { it.copy(selectedGameId = gameId) }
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

    fun createRoom(onEnteredSession: () -> Unit) {
        val current = _uiState.value
        val name = current.displayNameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(localErrorFa = "لطفاً نام نمایشی خود را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            persistDisplayName(name)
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
                settings = settings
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
            persistDisplayName(name)
            val result = sessionGateway.joinDiscoveredRoom(room, name)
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
            _uiState.update { it.copy(localErrorFa = "کد پیوستن (JB1-...) یا نشانی IP:Port را وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, localErrorFa = null) }
            persistDisplayName(name)
            val result = sessionGateway.joinByAddressOrCode(raw, name)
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
            customOptions = plugin?.defaultConfig().orEmpty()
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
                        showCodenamesSettingsSheet = false,
                        showUnoSettingsSheet = false,
                        showHaftKhabisSettingsSheet = false,
                        showChaharBargSettingsSheet = false,
                        showKhafashiSettingsSheet = false,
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
                showCodenamesSettingsSheet = selectedGameId == CodenamesConstants.GAME_ID,
                showUnoSettingsSheet = selectedGameId == UnoConstants.GAME_ID,
                showHaftKhabisSettingsSheet = selectedGameId == HaftKhabisConstants.GAME_ID,
                showChaharBargSettingsSheet = selectedGameId == ChaharBargConstants.GAME_ID,
                showKhafashiSettingsSheet = selectedGameId == KhafashiConstants.GAME_ID
            )
        }
    }

    fun closeActiveGameSettings() {
        _uiState.update {
            it.copy(
                showEsmFamilSettingsSheet = false,
                showDotsAndBoxesSettingsSheet = false,
                showSpySettingsSheet = false,
                showCodenamesSettingsSheet = false,
                showUnoSettingsSheet = false,
                showHaftKhabisSettingsSheet = false,
                showChaharBargSettingsSheet = false,
                showKhafashiSettingsSheet = false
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
            customOptions = config.toRawConfigMap()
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
            customOptions = config.toRawConfigMap()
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
            customOptions = config.toRawConfigMap()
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

    fun saveCodenamesConfig(config: CodenamesConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = CodenamesConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = CodenamesConstants.GAME_ID,
            customOptions = config.toRawConfigMap()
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
            customOptions = config.toRawConfigMap()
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
            customOptions = config.toRawConfigMap()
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
            customOptions = config.toRawConfigMap()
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

    fun saveKhafashiConfig(config: KhafashiConfig) {
        val snap = _uiState.value.liveSnapshot ?: return
        val existingSettings = snap.roomState.settings ?: LobbySettings(
            selectedGameId = KhafashiConstants.GAME_ID,
            maxPlayers = _uiState.value.selectedMaxPlayers
        )
        val updated = existingSettings.copy(
            selectedGameId = KhafashiConstants.GAME_ID,
            customOptions = config.toRawConfigMap()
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
        viewModelScope.launch {
            sessionGateway.updateLocalDraft(category, value)
        }
    }

    fun pressStop() {
        viewModelScope.launch {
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
                    showCodenamesSettingsSheet = false,
                    showUnoSettingsSheet = false,
                    showHaftKhabisSettingsSheet = false,
                    showChaharBargSettingsSheet = false,
                    showKhafashiSettingsSheet = false
                )
            }
            sessionGateway.leaveRoomGracefully()
            _uiState.update { it.copy(isBusy = false, localErrorFa = null, statusMessageFa = null) }
            onLeftRoom()
        }
    }

    private suspend fun persistDisplayName(name: String) {
        val repo = playerProfileRepository ?: return
        runCatching {
            val existing = repo.getProfile()
            repo.saveProfile(
                displayNameFa = name,
                avatarToken = existing?.avatarToken ?: "avatar_default"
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
            gameRegistry: GameRegistry = DefaultGameRegistry.create()
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SessionViewModel(
                        sessionGateway = sessionGateway,
                        playerProfileRepository = playerProfileRepository,
                        gameRegistry = gameRegistry
                    ) as T
                }
            }
        }
    }
}
