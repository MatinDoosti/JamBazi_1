package com.example.domain.repository

import com.example.domain.model.AppPreferences
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow

interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
}
