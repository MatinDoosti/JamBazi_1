package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameRegistry
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.data.repository.InMemoryPartyStatsRepository
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.PartyTournamentArchiveJsonCodec
import com.example.domain.model.PlayerStatsArchiveJsonCodec
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.SavedPartyRostersJsonCodec
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.TableThemeOverride
import com.example.domain.repository.AppPreferencesRepository
import com.example.domain.repository.GameConfigPresetRepository
import com.example.domain.repository.LocalPlayerProfileRepository
import com.example.domain.repository.PartyStatsRepository
import com.example.ui.motion.GamePacingConfig
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel صفحه اصلی و ناوبری پوسته پایه.
 * فهرست بازی‌ها را به‌صورت پویا از [GameRegistry] می‌خواند و حالت پوسته را
 * از طریق [AppPreferencesRepository] (مبتنی بر DataStore در اجرا) به‌صورت پایدار نگهداری می‌کند.
 */
class HomeViewModel(
    private val gameRegistry: GameRegistry = DefaultGameRegistry.create(),
    private val appPreferencesRepository: AppPreferencesRepository = InMemoryAppPreferencesRepository(),
    private val partyStatsRepository: PartyStatsRepository = InMemoryPartyStatsRepository(),
    private val localPlayerProfileRepository: LocalPlayerProfileRepository? = null,
    private val gameConfigPresetRepository: GameConfigPresetRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(catalogGames = gameRegistry.catalogGames())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appPreferencesRepository.preferences.collectLatest { prefs ->
                _uiState.update {
                    it.copy(
                        themeMode = prefs.themeMode,
                        soundEffectsEnabled = prefs.soundEffectsEnabled,
                        hapticsEnabled = prefs.hapticsEnabled,
                        tabletopAnimationsEnabled = prefs.tabletopAnimationsEnabled,
                        animationSpeed = prefs.animationSpeed,
                        gameSpeedPercent = prefs.gameSpeedPercent,
                        cardBackStyle = prefs.cardBackStyle,
                        chaharBargTableStyle = prefs.chaharBargTableStyle,
                        botDifficulty = prefs.botDifficulty,
                        tableThemeOverride = prefs.tableThemeOverride,
                        cardBackTheme = prefs.cardBackTheme,
                        largeCardMode = prefs.largeCardMode,
                        playerStatsArchive = PlayerStatsArchiveJsonCodec.decode(prefs.playerStatsArchiveJson),
                        savedPartyRosters = SavedPartyRostersJsonCodec.decode(prefs.savedPartyRostersJson),
                        partyTournamentArchive = PartyTournamentArchiveJsonCodec.decode(prefs.partyTournamentArchiveJson),
                        playerDisplayName = it.playerDisplayName.ifBlank { prefs.playerDisplayName },
                        playerAvatarToken = it.playerAvatarToken.ifBlank { prefs.playerAvatarToken }
                    )
                }
            }
        }
        viewModelScope.launch {
            partyStatsRepository.observeMatchHistory().collectLatest { matches ->
                _uiState.update { it.copy(partyMatches = matches) }
            }
        }
        if (localPlayerProfileRepository != null) {
            viewModelScope.launch {
                localPlayerProfileRepository.observeProfile().collectLatest { profile ->
                    if (profile != null) {
                        _uiState.update {
                            it.copy(
                                playerDisplayName = profile.displayNameFa,
                                playerAvatarToken = profile.avatarToken
                            )
                        }
                    }
                }
            }
        }
        if (gameConfigPresetRepository != null) {
            viewModelScope.launch {
                gameConfigPresetRepository.observeAllPresets().collectLatest { presets ->
                    val tables = presets
                        .filter { SavedTablePreset.isTablePreset(it) }
                        .map { SavedTablePreset.fromSavedGameConfigPreset(it) }
                        .sortedByDescending { it.updatedAtEpochMs }
                    _uiState.update { it.copy(savedTables = tables) }
                }
            }
        }
    }

    fun onCreateRoomClicked() {
        _uiState.update {
            it.copy(destination = AppDestination.CreateRoom())
        }
    }

    fun onCreateRoomForGame(gameId: String) {
        _uiState.update {
            it.copy(destination = AppDestination.CreateRoom(preselectedGameId = gameId))
        }
    }

    fun onJoinRoomClicked() {
        _uiState.update {
            it.copy(destination = AppDestination.JoinRoom)
        }
    }

    fun onOpenLiveSession() {
        _uiState.update {
            it.copy(destination = AppDestination.LiveSession)
        }
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(destination = AppDestination.Settings) }
    }

    fun onOpenPartyStats() {
        _uiState.update { it.copy(destination = AppDestination.PartyStats) }
    }

    fun onOpenPlayerProfile() {
        _uiState.update { it.copy(destination = AppDestination.PlayerProfile) }
    }

    fun onOpenTournament() {
        _uiState.update { current ->
            val target = if (
                current.partyTournamentArchive.activeTournament != null ||
                current.partyTournamentArchive.completedHistory.isNotEmpty()
            ) {
                AppDestination.TournamentHub
            } else {
                AppDestination.TournamentSetup
            }
            current.copy(destination = target)
        }
    }

    fun onOpenTournamentSetup() {
        _uiState.update { it.copy(destination = AppDestination.TournamentSetup) }
    }

    fun onOpenTournamentHub() {
        _uiState.update { it.copy(destination = AppDestination.TournamentHub) }
    }

    fun onClearPartyStats() {
        viewModelScope.launch {
            partyStatsRepository.clearAllStats()
        }
    }

    fun onClearPlayerStats() {
        viewModelScope.launch {
            appPreferencesRepository.clearPlayerStatsArchive()
        }
    }

    fun onSavePartyRoster(name: String, playerNames: List<String>) {
        val now = System.currentTimeMillis()
        val id = "roster_${now}_${playerNames.size}_${name.hashCode().toUInt()}"
        val candidate = SavedPartyRoster(
            id = id,
            name = name,
            playerNames = playerNames,
            updatedAtEpochMs = now
        )
        val normalized = SavedPartyRostersJsonCodec.normalize(candidate) ?: return
        _uiState.update { current ->
            current.copy(
                savedPartyRosters = SavedPartyRostersJsonCodec.upsert(current.savedPartyRosters, normalized)
            )
        }
        viewModelScope.launch {
            appPreferencesRepository.savePartyRoster(normalized)
        }
    }

    fun onDeletePartyRoster(rosterId: String) {
        _uiState.update { current ->
            current.copy(
                savedPartyRosters = SavedPartyRostersJsonCodec.delete(current.savedPartyRosters, rosterId)
            )
        }
        viewModelScope.launch {
            appPreferencesRepository.deletePartyRoster(rosterId)
        }
    }

    fun onUpdateLocalPlayerProfile(displayNameFa: String, avatarToken: String) {
        val cleanName = displayNameFa.trim().take(28)
        if (cleanName.isEmpty()) return
        val cleanToken = avatarToken.trim()
        _uiState.update {
            it.copy(
                playerDisplayName = cleanName,
                playerAvatarToken = cleanToken
            )
        }
        viewModelScope.launch {
            appPreferencesRepository.setLocalPlayerIdentity(cleanName, cleanToken)
            if (localPlayerProfileRepository != null && cleanToken.isNotEmpty()) {
                runCatching {
                    localPlayerProfileRepository.saveProfile(
                        displayNameFa = cleanName,
                        avatarToken = cleanToken
                    )
                }
            }
        }
    }

    fun onOpenGameDetail(gameId: String) {
        if (gameRegistry.findById(gameId) != null) {
            _uiState.update { it.copy(destination = AppDestination.GameDetail(gameId)) }
        }
    }

    fun onNavigateHome() {
        _uiState.update { it.copy(destination = AppDestination.Home) }
    }

    fun onThemeModeSelected(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            appPreferencesRepository.setThemeMode(mode)
        }
    }

    fun onSoundEffectsToggled(enabled: Boolean) {
        _uiState.update { it.copy(soundEffectsEnabled = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setSoundEffectsEnabled(enabled)
        }
    }

    fun onHapticsToggled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setHapticsEnabled(enabled)
        }
    }

    fun onTabletopAnimationsToggled(enabled: Boolean) {
        _uiState.update { it.copy(tabletopAnimationsEnabled = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setTabletopAnimationsEnabled(enabled)
        }
    }

    fun onAnimationSpeedSelected(speed: GameAnimationSpeed) {
        _uiState.update {
            it.copy(
                animationSpeed = speed,
                gameSpeedPercent = speed.toDefaultPercent()
            )
        }
        viewModelScope.launch {
            appPreferencesRepository.setAnimationSpeed(speed)
        }
    }

    fun onGameSpeedPercentSelected(percent: Int) {
        val clamped = GamePacingConfig.clampSpeedPercent(percent)
        val syncedSpeed = GameAnimationSpeed.fromSpeedPercent(clamped)
        _uiState.update {
            it.copy(
                gameSpeedPercent = clamped,
                animationSpeed = syncedSpeed
            )
        }
        viewModelScope.launch {
            appPreferencesRepository.setGameSpeedPercent(clamped)
        }
    }

    fun onCardBackStyleSelected(style: CardBackStyle) {
        val syncedTheme = when (style) {
            CardBackStyle.CLASSIC_RED -> GlobalCardBackTheme.CLASSIC_PERSIAN
            CardBackStyle.PERSIAN_ROYAL_EMERALD -> GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD
            CardBackStyle.ROYAL_GOLD -> GlobalCardBackTheme.ROYAL_GOLD
            CardBackStyle.NAVY_SHAMSEH -> GlobalCardBackTheme.MIDNIGHT_GEOMETRIC
            CardBackStyle.PERSIAN_TURQUOISE -> GlobalCardBackTheme.CRIMSON_VELVET
        }
        _uiState.update { it.copy(cardBackStyle = style, cardBackTheme = syncedTheme) }
        viewModelScope.launch {
            appPreferencesRepository.setCardBackStyle(style)
            appPreferencesRepository.setCardBackTheme(syncedTheme)
        }
    }

    fun onChaharBargTableStyleSelected(style: ChaharBargTableStyle) {
        _uiState.update { it.copy(chaharBargTableStyle = style) }
        viewModelScope.launch {
            appPreferencesRepository.setChaharBargTableStyle(style)
        }
    }

    fun onBotDifficultySelected(difficulty: BotDifficulty) {
        _uiState.update { it.copy(botDifficulty = difficulty) }
        viewModelScope.launch {
            appPreferencesRepository.setBotDifficulty(difficulty)
        }
    }

    fun onTableThemeOverrideSelected(override: TableThemeOverride) {
        _uiState.update { it.copy(tableThemeOverride = override) }
        viewModelScope.launch {
            appPreferencesRepository.setTableThemeOverride(override)
        }
    }

    fun onCardBackThemeSelected(theme: GlobalCardBackTheme) {
        val syncedStyle = when (theme) {
            GlobalCardBackTheme.CLASSIC_PERSIAN -> CardBackStyle.CLASSIC_RED
            GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD -> CardBackStyle.PERSIAN_ROYAL_EMERALD
            GlobalCardBackTheme.ROYAL_GOLD -> CardBackStyle.ROYAL_GOLD
            GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> CardBackStyle.NAVY_SHAMSEH
            GlobalCardBackTheme.CRIMSON_VELVET -> CardBackStyle.PERSIAN_TURQUOISE
        }
        _uiState.update { it.copy(cardBackTheme = theme, cardBackStyle = syncedStyle) }
        viewModelScope.launch {
            appPreferencesRepository.setCardBackTheme(theme)
            appPreferencesRepository.setCardBackStyle(syncedStyle)
        }
    }

    fun onLargeCardModeToggled(enabled: Boolean) {
        _uiState.update { it.copy(largeCardMode = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setLargeCardMode(enabled)
        }
    }

    fun saveTablePreset(table: SavedTablePreset, onSaved: ((Long) -> Unit)? = null) {
        val repo = gameConfigPresetRepository ?: return
        val now = System.currentTimeMillis()
        val normalized = table.copy(
            id = 0L,
            isStarterTemplate = false,
            tableNameFa = table.tableNameFa.trim().ifBlank { "میز آماده" }.take(40),
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            runCatching {
                repo.savePreset(normalized.toSavedGameConfigPreset(), nowEpochMs = now)
            }.onSuccess { id ->
                onSaved?.invoke(id)
            }
        }
    }

    fun deleteSavedTable(presetId: Long) {
        val repo = gameConfigPresetRepository ?: return
        if (presetId <= 0L) return
        viewModelScope.launch {
            runCatching { repo.deletePreset(presetId) }
        }
    }

    fun findGameMetadata(gameId: String): GameMetadata? {
        return gameRegistry.findById(gameId)?.metadata
    }

    companion object {
        fun factory(
            gameRegistry: GameRegistry,
            appPreferencesRepository: AppPreferencesRepository = InMemoryAppPreferencesRepository(),
            partyStatsRepository: PartyStatsRepository = InMemoryPartyStatsRepository(),
            localPlayerProfileRepository: LocalPlayerProfileRepository? = null,
            gameConfigPresetRepository: GameConfigPresetRepository? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        gameRegistry = gameRegistry,
                        appPreferencesRepository = appPreferencesRepository,
                        partyStatsRepository = partyStatsRepository,
                        localPlayerProfileRepository = localPlayerProfileRepository,
                        gameConfigPresetRepository = gameConfigPresetRepository
                    ) as T
                }
            }
        }
    }
}
