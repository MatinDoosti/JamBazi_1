package com.example.data.repository

import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * پیاده‌سازی سبک در حافظه برای پیش‌نمایش‌ها و آزمون‌هایی که بدون دیسک اجرا می‌شوند.
 */
class InMemoryAppPreferencesRepository(
    initial: AppPreferences = AppPreferences()
) : AppPreferencesRepository {

    private val state = MutableStateFlow(initial)
    override val preferences: Flow<AppPreferences> = state.asStateFlow()

    override suspend fun setThemeMode(mode: AppThemeMode) {
        state.update { it.copy(themeMode = mode) }
    }

    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        state.update { it.copy(soundEffectsEnabled = enabled) }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        state.update { it.copy(hapticsEnabled = enabled) }
    }
}
