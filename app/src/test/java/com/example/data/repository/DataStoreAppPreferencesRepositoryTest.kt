package com.example.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.data.local.preferences.AppPreferencesKeys
import com.example.domain.model.AppPreferences
import com.example.ui.theme.AppThemeMode
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreAppPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createDataStore(file: File, scope: CoroutineScope): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )
    }

    @Test
    fun defaultValues_matchSafeDefaultsWhenFileIsEmpty() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val file = File(tempFolder.root, "defaults.preferences_pb")
            val repo = DataStoreAppPreferencesRepository(createDataStore(file, scope))

            val initial = withTimeout(5_000L) { repo.preferences.first() }
            assertEquals(
                AppPreferences(
                    themeMode = AppThemeMode.SYSTEM,
                    soundEffectsEnabled = true,
                    hapticsEnabled = true
                ),
                initial
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun writeUpdateAndFlowEmissions_persistPreferencesCorrectly() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val file = File(tempFolder.root, "updates.preferences_pb")
            val repo = DataStoreAppPreferencesRepository(createDataStore(file, scope))

            val initial = withTimeout(5_000L) { repo.preferences.first() }
            assertEquals(AppThemeMode.SYSTEM, initial.themeMode)

            repo.setThemeMode(AppThemeMode.DARK)
            val afterTheme = withTimeout(5_000L) {
                repo.preferences.first { it.themeMode == AppThemeMode.DARK }
            }
            assertEquals(AppThemeMode.DARK, afterTheme.themeMode)

            repo.setSoundEffectsEnabled(false)
            val afterSound = withTimeout(5_000L) {
                repo.preferences.first { !it.soundEffectsEnabled }
            }
            assertEquals(false, afterSound.soundEffectsEnabled)

            repo.setHapticsEnabled(false)
            val afterHaptics = withTimeout(5_000L) {
                repo.preferences.first { !it.hapticsEnabled }
            }
            assertEquals(false, afterHaptics.hapticsEnabled)

            repo.setThemeMode(AppThemeMode.LIGHT)
            val latest = withTimeout(5_000L) {
                repo.preferences.first { it.themeMode == AppThemeMode.LIGHT }
            }
            assertEquals(AppThemeMode.LIGHT, latest.themeMode)
            assertEquals(false, latest.soundEffectsEnabled)
            assertEquals(false, latest.hapticsEnabled)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun invalidStoredThemeValue_fallsBackGracefullyToSystemWithoutThrowing() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val file = File(tempFolder.root, "invalid_theme.preferences_pb")
            val dataStore = createDataStore(file, scope)
            dataStore.edit { prefs ->
                prefs[AppPreferencesKeys.THEME_MODE] = "CORRUPTED_OR_FUTURE_MODE"
            }

            val repo = DataStoreAppPreferencesRepository(dataStore)
            val resolved = withTimeout(5_000L) { repo.preferences.first() }
            assertEquals(AppThemeMode.SYSTEM, resolved.themeMode)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun ioExceptionWhileReadingDataStore_emitsSafeDefaultPreferences() = runBlocking {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow {
                throw IOException("Simulated disk read error")
            }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                throw IOException("Simulated disk write error")
            }
        }

        val repo = DataStoreAppPreferencesRepository(failingDataStore)
        assertEquals(AppPreferences(), withTimeout(5_000L) { repo.preferences.first() })
    }
}
