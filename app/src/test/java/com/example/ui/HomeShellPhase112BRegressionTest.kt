package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import com.example.R
import com.example.core.gameapi.DefaultGameRegistry
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.domain.model.CardBackStyle
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.ui.carddeck.PlayingCardAssetCatalog
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.JamBaziTableVisualPrefs
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.resolve
import com.example.ui.components.shellPanelColor
import com.example.ui.components.shellPrimaryTextColor
import com.example.ui.components.shellSalonColorScheme
import com.example.ui.home.HomeViewModel
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.InGameQuickSettingsSheet
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * تست‌های رگرسیون فاز 112B:
 * - جداسازی کامل پس‌زمینه خانه/لابی از TableThemeOverride
 * - بازگردانی CLASSIC_RED و افزودن PERSIAN_ROYAL_EMERALD در تمام بازی‌های ورقی
 * - پیش‌فرض فرش سنتی لاکی برای بازی‌های ورقی و حفظ کامل تمام تم‌های میز
 * - پشتیبانی واقعی از حالت روشن/تیره (LocalJamBaziIsDarkTheme + shellSalonColorScheme)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeShellPhase112BRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cardBackStyles_restoreClassicRedAndExposePersianRoyalEmeraldInViewModelAndCatalog() {
        val registry = DefaultGameRegistry.create()
        val prefsRepo = InMemoryAppPreferencesRepository()
        val viewModel = HomeViewModel(registry, prefsRepo)

        // Distinct bundled drawable resources for Classic Red vs Persian Royal Emerald
        val classicDrawable = PlayingCardAssetCatalog.classicRedBackDrawableRes
        val royalDrawable = PlayingCardAssetCatalog.persianRoyalBackDrawableRes
        assertNotEquals(classicDrawable, royalDrawable)
        assertEquals(R.drawable.card_back_classic_red, classicDrawable)
        assertEquals(R.drawable.card_back_persian_royal, royalDrawable)

        // All 5 Persian card back options exist in both enums
        assertEquals(5, CardBackStyle.entries.size)
        assertEquals(5, GlobalCardBackTheme.entries.size)
        assertEquals("زمرد سلطنتی", CardBackStyle.PERSIAN_ROYAL_EMERALD.titleFa)
        assertEquals("کلاسیک قرمز", CardBackStyle.CLASSIC_RED.titleFa)

        // Selecting PERSIAN_ROYAL_EMERALD syncs both style and global theme
        viewModel.onCardBackStyleSelected(CardBackStyle.PERSIAN_ROYAL_EMERALD)
        assertEquals(CardBackStyle.PERSIAN_ROYAL_EMERALD, viewModel.uiState.value.cardBackStyle)
        assertEquals(GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD, viewModel.uiState.value.cardBackTheme)

        // Selecting CLASSIC_RED cleanly restores classic red on both style and global theme
        viewModel.onCardBackStyleSelected(CardBackStyle.CLASSIC_RED)
        assertEquals(CardBackStyle.CLASSIC_RED, viewModel.uiState.value.cardBackStyle)
        assertEquals(GlobalCardBackTheme.CLASSIC_PERSIAN, viewModel.uiState.value.cardBackTheme)

        // Reverse sync from In-Game quick settings sheet works identically
        viewModel.onCardBackThemeSelected(GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD)
        assertEquals(CardBackStyle.PERSIAN_ROYAL_EMERALD, viewModel.uiState.value.cardBackStyle)
        viewModel.onCardBackThemeSelected(GlobalCardBackTheme.CLASSIC_PERSIAN)
        assertEquals(CardBackStyle.CLASSIC_RED, viewModel.uiState.value.cardBackStyle)
    }

    @Test
    fun tableThemeOverride_keepsAllFiveThemesIntactAndDefaultAutoIsPersianCarpet() {
        assertEquals(5, TableThemeOverride.entries.size)
        assertTrue(TableThemeOverride.AUTO.titleFa.contains("فرش سنتی"))
        // All override themes remain intact and selectable
        assertEquals(
            GameTableAtmosphere.EMERALD_FELT,
            TableThemeOverride.EMERALD_FELT.resolve(GameTableAtmosphere.ROYAL_BURGUNDY)
        )
        assertEquals(
            GameTableAtmosphere.ROYAL_BURGUNDY,
            TableThemeOverride.ROYAL_BURGUNDY.resolve(GameTableAtmosphere.EMERALD_FELT)
        )
        assertEquals(
            GameTableAtmosphere.MIDNIGHT_TABLE,
            TableThemeOverride.MIDNIGHT_TABLE.resolve(GameTableAtmosphere.EMERALD_FELT)
        )
        assertEquals(
            GameTableAtmosphere.NOCTURNAL_MAFIA,
            TableThemeOverride.NOCTURNAL_DARK.resolve(GameTableAtmosphere.EMERALD_FELT)
        )
        assertEquals(
            GameTableAtmosphere.ROYAL_BURGUNDY,
            TableThemeOverride.AUTO.resolve(GameTableAtmosphere.ROYAL_BURGUNDY)
        )
    }

    @Test
    fun appShellTabletopSurface_ignoresTableThemeOverrideByDefaultForHomeAndLobby() {
        val burgundyPrefs = JamBaziTableVisualPrefs(
            tableThemeOverride = TableThemeOverride.ROYAL_BURGUNDY
        )
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalJamBaziTableVisualPrefs provides burgundyPrefs
                ) {
                    AppShellTabletopSurface(
                        mood = AppShellSalonMood.LAN_LOBBY,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        composeRule.waitForIdle()
        // Decoupled backdrop does not mount GameTableBackground override layer
        composeRule.onNodeWithTag("game_table_background_surface").assertDoesNotExist()
    }

    @Test
    fun lightMode_providesTrueLightSchemeTokensAndRendersQuickSettingsWithRoyalEmeraldBack() {
        var resolvedIsDark = true
        var resolvedBg = Color.Black
        var resolvedPanel = Color.Black
        var resolvedText = Color.White
        var selectedTheme: GlobalCardBackTheme? = null

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                resolvedIsDark = LocalJamBaziIsDarkTheme.current
                val lightScheme = shellSalonColorScheme(isDark = resolvedIsDark)
                MaterialTheme(colorScheme = lightScheme) {
                    resolvedBg = MaterialTheme.colorScheme.background
                    resolvedPanel = shellPanelColor()
                    resolvedText = shellPrimaryTextColor()
                    InGameQuickSettingsSheet(
                        gameId = "bluff",
                        prefs = InGamePreferencesUiState(
                            cardBackStyle = CardBackStyle.CLASSIC_RED,
                            cardBackTheme = GlobalCardBackTheme.CLASSIC_PERSIAN,
                            tableThemeOverride = TableThemeOverride.AUTO
                        ),
                        onAnimationSpeedSelected = {},
                        onSoundEffectsToggled = {},
                        onHapticsToggled = {},
                        onTabletopAnimationsToggled = {},
                        onCardBackStyleSelected = {},
                        onChaharBargTableStyleSelected = {},
                        onCardBackThemeSelected = { selectedTheme = it },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        assertFalse("Expected LocalJamBaziIsDarkTheme == false in LIGHT mode", resolvedIsDark)
        assertTrue("Expected light background luminance > 0.7, got ${resolvedBg.luminance()}", resolvedBg.luminance() > 0.7f)
        assertTrue("Expected light panel luminance > 0.8, got ${resolvedPanel.luminance()}", resolvedPanel.luminance() > 0.8f)
        assertTrue("Expected dark ink text luminance < 0.15, got ${resolvedText.luminance()}", resolvedText.luminance() < 0.15f)

        composeRule.onNodeWithTag("in_game_quick_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_settings_global_card_back_PERSIAN_ROYAL_EMERALD")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(GlobalCardBackTheme.PERSIAN_ROYAL_EMERALD, selectedTheme)
    }
}
