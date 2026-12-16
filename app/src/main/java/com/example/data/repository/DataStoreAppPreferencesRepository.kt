package com.example.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.data.local.preferences.AppPreferencesKeys
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.ui.theme.AppThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * پیاده‌سازی DataStore Preferences برای تنظیمات سطح برنامه.
 * مقادیر مفقود، خراب یا نامعتبر را بدون کرش به مقادیر پیش‌فرض ایمن برمی‌گرداند.
 */
class DataStoreAppPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : AppPreferencesRepository {

    override val preferences: Flow<AppPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppPreferences(
                themeMode = parseThemeMode(prefs[AppPreferencesKeys.THEME_MODE]),
                soundEffectsEnabled = prefs[AppPreferencesKeys.SOUND_EFFECTS_ENABLED] ?: true,
                hapticsEnabled = prefs[AppPreferencesKeys.HAPTICS_ENABLED] ?: true
            )
        }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.SOUND_EFFECTS_ENABLED] = enabled
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[AppPreferencesKeys.HAPTICS_ENABLED] = enabled
        }
    }

    companion object {
        internal fun parseThemeMode(rawValue: String?): AppThemeMode {
            if (rawValue.isNullOrBlank()) return AppThemeMode.SYSTEM
            return AppThemeMode.entries.firstOrNull { it.name == rawValue } ?: AppThemeMode.SYSTEM
        }
    }
}
