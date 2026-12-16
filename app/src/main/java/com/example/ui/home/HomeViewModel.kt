package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameRegistry
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.domain.repository.AppPreferencesRepository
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
    private val appPreferencesRepository: AppPreferencesRepository = InMemoryAppPreferencesRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(catalogGames = gameRegistry.catalogGames())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appPreferencesRepository.preferences.collectLatest { prefs ->
                _uiState.update { it.copy(themeMode = prefs.themeMode) }
            }
        }
    }

    fun onCreateRoomClicked() {
        _uiState.update {
            it.copy(
                activePlaceholderDialog = null,
                destination = AppDestination.CreateRoom()
            )
        }
    }

    fun onCreateRoomForGame(gameId: String) {
        _uiState.update {
            it.copy(
                activePlaceholderDialog = null,
                destination = AppDestination.CreateRoom(preselectedGameId = gameId)
            )
        }
    }

    fun onJoinRoomClicked() {
        _uiState.update {
            it.copy(
                activePlaceholderDialog = null,
                destination = AppDestination.JoinRoom
            )
        }
    }

    fun onOpenLiveSession() {
        _uiState.update {
            it.copy(
                activePlaceholderDialog = null,
                destination = AppDestination.LiveSession
            )
        }
    }

    fun onDismissPlaceholderDialog() {
        _uiState.update { it.copy(activePlaceholderDialog = null) }
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(destination = AppDestination.Settings) }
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

    fun findGameMetadata(gameId: String): GameMetadata? {
        return gameRegistry.findById(gameId)?.metadata
    }

    companion object {
        fun factory(
            gameRegistry: GameRegistry,
            appPreferencesRepository: AppPreferencesRepository = InMemoryAppPreferencesRepository()
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        gameRegistry = gameRegistry,
                        appPreferencesRepository = appPreferencesRepository
                    ) as T
                }
            }
        }
    }
}
