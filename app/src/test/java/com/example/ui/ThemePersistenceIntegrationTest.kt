package com.example.ui

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.data.repository.DataStoreAppPreferencesRepository
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.AppThemeMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemePersistenceIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun selectingThemeInSettingsScreen_persistsToDataStoreAndRestoresInNewViewModel() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val prefsFile = File(tempFolder.root, "settings_theme.preferences_pb")
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { prefsFile }
            )
            val prefsRepo = DataStoreAppPreferencesRepository(dataStore)
            val registry = DefaultGameRegistry.create()
            val viewModel = HomeViewModel(registry, prefsRepo)

            composeRule.setContent {
                AppRoot(
                    gameRegistry = registry,
                    appPreferencesRepository = prefsRepo,
                    homeViewModel = viewModel
                )
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("theme_option_dark").performClick()
            composeRule.waitForIdle()

            var persistedTheme: AppThemeMode? = null
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                persistedTheme = runBlocking(Dispatchers.IO) {
                    withTimeout(2_000L) {
                        prefsRepo.preferences.first().themeMode
                    }
                }
                persistedTheme == AppThemeMode.DARK
            }
            assertEquals(AppThemeMode.DARK, persistedTheme)

            val restoredViewModel = HomeViewModel(registry, prefsRepo)
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                restoredViewModel.uiState.value.themeMode == AppThemeMode.DARK
            }
            assertEquals(AppThemeMode.DARK, restoredViewModel.uiState.value.themeMode)
        } finally {
            scope.cancel()
        }
    }
}
