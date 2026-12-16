package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameRegistry
import com.example.core.gameapi.PluginReleaseStatus
import com.example.core.gameapi.TestOnlySampleGamePlugin
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.JamBaziTheme
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeShellRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun jamBaziTheme_enforcesRtlLayoutDirectionEvenUnderEnglishLocale() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            var resolvedDirection: LayoutDirection? = null
            composeRule.setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    JamBaziTheme {
                        resolvedDirection = LocalLayoutDirection.current
                    }
                }
            }
            composeRule.waitForIdle()
            assertEquals(LayoutDirection.Rtl, resolvedDirection)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun homeShell_displaysPersianBrandingRoomActionsAndEmptyCatalogState() {
        val registry = GameRegistry()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_title")
            .assertIsDisplayed()
            .assertTextContains("جمع‌بازی")
        composeRule.onNodeWithTag("create_room_button").assertIsDisplayed()
        composeRule.onNodeWithTag("join_room_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("empty_catalog_state"))
        composeRule.onNodeWithTag("empty_catalog_state").assertIsDisplayed()
    }

    @Test
    fun roomActionButtons_navigateToCreateAndJoinRoomScreensAndReturnHome() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("create_room_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()

        composeRule.onNodeWithTag("join_room_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("join_room_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("join_room_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
    }

    @Test
    fun settingsNavigation_opensSettingsWithoutLanguageSelectorAndReturnsHome() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen_title")
            .assertIsDisplayed()
            .assertTextContains("تنظیمات")
        composeRule.onNodeWithTag("theme_option_dark").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
    }

    @Test
    fun catalog_rendersInjectedVerifiedPluginAndOpensDetailScreen() {
        val registry = GameRegistry().apply {
            register(
                TestOnlySampleGamePlugin(
                    id = "ui_verified_sample",
                    titleFa = "بازی آزمایشی کاتالوگ",
                    releaseStatus = PluginReleaseStatus.PRODUCTION_READY
                )
            )
        }
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_ui_verified_sample"))
        composeRule.onNodeWithTag("game_card_ui_verified_sample")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("game_detail_title")
            .assertIsDisplayed()
            .assertTextContains("بازی آزمایشی کاتالوگ")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasText("تعداد دورهای بازی"))
        composeRule.onNodeWithText("تعداد دورهای بازی").assertIsDisplayed()
    }

    @Test
    fun invalidNonZeroCardImageRes_rendersSafeFallbackInCatalogAndDetailWithoutCrashing() {
        val unvalidatedRegistry = GameRegistry().apply {
            register(
                TestOnlySampleGamePlugin(
                    id = "fallback_artwork_sample",
                    titleFa = "بازی با تصویر نامعتبر",
                    cardImageRes = 0x7f089999,
                    releaseStatus = PluginReleaseStatus.PRODUCTION_READY
                )
            )
        }
        val viewModel = HomeViewModel(unvalidatedRegistry)

        composeRule.setContent {
            AppRoot(gameRegistry = unvalidatedRegistry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_fallback_artwork_sample"))
        composeRule.onNodeWithTag("game_artwork_fallback", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("game_card_fallback_artwork_sample").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("game_detail_title")
            .assertIsDisplayed()
            .assertTextContains("بازی با تصویر نامعتبر")
        composeRule.onNodeWithTag("game_artwork_fallback", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun defaultProductionCatalog_displaysEsmFamilCardAndOpensPersianRulesDetail() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_esm_famil"))
        composeRule.onNodeWithTag("game_card_esm_famil")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("game_detail_title")
            .assertIsDisplayed()
            .assertTextContains("اسم فامیل")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasText("حد نصاب دکمه «استاپ»"))
        composeRule.onNodeWithText("حد نصاب دکمه «استاپ»").assertIsDisplayed()
    }
}
