package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameRegistry
import com.example.core.gameapi.PluginReleaseStatus
import com.example.core.gameapi.TestOnlySampleGamePlugin
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConstants
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.JamBaziTheme
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        composeRule.onNodeWithTag("theme_option_dark").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_card_back_section"))
        composeRule.onNodeWithTag("settings_card_back_CLASSIC_RED").assertExists().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_card_back_PERSIAN_ROYAL_EMERALD").assertExists().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
        composeRule.onNodeWithTag("home_theme_toggle_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.ui.theme.AppThemeMode.LIGHT, viewModel.uiState.value.themeMode)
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

    @Test
    fun homeSoloAiCard_opensSixGamePicker_andOpensHokmAndMenschSetupDialogs() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("solo_chahar_barg_button"))
        composeRule.onNodeWithTag("solo_chahar_barg_button")
            .assertIsDisplayed()
            .assertTextContains("رقابت با هوش مصنوعی", substring = true)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("solo_ai_picker_dialog").assertIsDisplayed()
        listOf(
            HokmConstants.GAME_ID,
            MenschConstants.GAME_ID,
            ChaharBargConstants.GAME_ID,
            HaftKhabisConstants.GAME_ID,
            UnoConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("solo_ai_picker_item_$gameId")
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Select Hokm -> picker closes and SoloHokmSetupDialog opens
        composeRule.onNodeWithTag("solo_ai_picker_item_${HokmConstants.GAME_ID}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_ai_picker_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("solo_hokm_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("انصراف").performClick()
        composeRule.waitForIdle()

        // Reopen picker and select Mensch -> SoloMenschSetupDialog opens
        composeRule.onNodeWithTag("solo_chahar_barg_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_ai_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_ai_picker_item_${MenschConstants.GAME_ID}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_ai_picker_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("solo_mensch_dialog").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun soloSetupDialogs_renderOnCompact360dpScreen_andAcceptPickerSelection() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("solo_chahar_barg_button"))
        composeRule.onNodeWithTag("solo_chahar_barg_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("solo_ai_picker_item_${ChaharBargConstants.GAME_ID}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("solo_chahar_barg_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_cb_4p_chip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("solo_cb_target_64").assertIsDisplayed().performClick()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun homeActionGrid_enforcesExactRtl2x2Placement_andPopularityOrdersCatalogTop4() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        val createBounds = composeRule.onNodeWithTag("create_room_button").getUnclippedBoundsInRoot()
        val joinBounds = composeRule.onNodeWithTag("join_room_button").getUnclippedBoundsInRoot()
        val soloBounds = composeRule.onNodeWithTag("solo_chahar_barg_button").getUnclippedBoundsInRoot()
        val passPlayBounds = composeRule.onNodeWithTag("home_pass_and_play_button").getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_tournament_tile"))
        val tourBounds = composeRule.onNodeWithTag("home_tournament_tile").getUnclippedBoundsInRoot()
        val toolkitBounds = composeRule.onNodeWithTag("home_party_organizer_button").getUnclippedBoundsInRoot()

        // RTL Row 1: Join is to the LEFT of Create; both stay within 360dp width
        assertTrue("Expected join left of create: join=$joinBounds create=$createBounds", joinBounds.right <= createBounds.left)
        assertTrue("Expected right edge within 360dp: create=$createBounds", createBounds.right <= 360.dp)
        assertTrue("Expected left edge >= 0dp: join=$joinBounds", joinBounds.left >= 0.dp)

        // RTL Row 2: Solo is directly below Create; Pass & Play is directly below Join
        assertTrue("Expected solo below create: solo=$soloBounds create=$createBounds", soloBounds.top >= createBounds.bottom)
        assertTrue("Expected pass&play below join: passPlay=$passPlayBounds join=$joinBounds", passPlayBounds.top >= joinBounds.bottom)
        assertTrue("Expected pass&play left of solo: passPlay=$passPlayBounds solo=$soloBounds", passPlayBounds.right <= soloBounds.left)

        // RTL Row 3: Tournament is below Solo; Toolkit is below Pass & Play and left of Tournament
        assertTrue("Expected tournament below solo: tour=$tourBounds solo=$soloBounds", tourBounds.top >= soloBounds.bottom)
        assertTrue("Expected toolkit below pass&play: toolkit=$toolkitBounds passPlay=$passPlayBounds", toolkitBounds.top >= passPlayBounds.bottom)
        assertTrue("Expected toolkit left of tournament: toolkit=$toolkitBounds tour=$tourBounds", toolkitBounds.right <= tourBounds.left)

        // Popularity-ordered 2x2 catalog grid top 4: Hokm, Mafia, ChaharBarg, Mensch
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("game_card_${HokmConstants.GAME_ID}"))
        val hokmBounds = composeRule.onNodeWithTag("game_card_${HokmConstants.GAME_ID}").getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("game_card_${MafiaConstants.GAME_ID}"))
        val mafiaBounds = composeRule.onNodeWithTag("game_card_${MafiaConstants.GAME_ID}").getUnclippedBoundsInRoot()
        assertTrue("Mafia should sit beside Hokm on the left in RTL", mafiaBounds.right <= hokmBounds.left)

        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("game_card_${ChaharBargConstants.GAME_ID}"))
        val cbBounds = composeRule.onNodeWithTag("game_card_${ChaharBargConstants.GAME_ID}").getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("game_card_${MenschConstants.GAME_ID}"))
        val menschBounds = composeRule.onNodeWithTag("game_card_${MenschConstants.GAME_ID}").getUnclippedBoundsInRoot()
        assertTrue("Mensch should sit beside ChaharBarg on the left in RTL", menschBounds.right <= cbBounds.left)
        val hokmBoundsAfterScroll = composeRule.onNodeWithTag("game_card_${HokmConstants.GAME_ID}").getUnclippedBoundsInRoot()
        assertTrue("ChaharBarg row should sit below Hokm row", cbBounds.top >= hokmBoundsAfterScroll.bottom)
    }

    @Test
    fun homePassAndPlayTile_opensSixGamePicker_andOpensSetupSheet() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("home_pass_and_play_button"))
        composeRule.onNodeWithTag("home_pass_and_play_button")
            .assertIsDisplayed()
            .assertTextContains("دورهمی بدون نیاز به اتصال", substring = true)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pass_and_play_picker_dialog").assertIsDisplayed()
        listOf(
            MenschConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            MafiaConstants.GAME_ID,
            SpyConstants.GAME_ID,
            KhafashiConstants.GAME_ID,
            YogiConstants.GAME_ID,
            CodenamesConstants.GAME_ID,
            UnoConstants.GAME_ID,
            HaftKhabisConstants.GAME_ID,
            ChaharBargConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("pass_and_play_picker_item_$gameId")
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Selecting Mafia opens PassAndPlaySetupSheet
        composeRule.onNodeWithTag("pass_and_play_picker_item_${MafiaConstants.GAME_ID}")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pass_and_play_picker_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("pass_and_play_setup_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("pass_and_play_count_value").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun homeScreen_landscape844x390_rendersSingleRowActionGridAndMinimumTouchTargets() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppRoot(gameRegistry = registry, homeViewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        val titleBounds = composeRule.onNodeWithTag("home_title").assertIsDisplayed().getUnclippedBoundsInRoot()
        val profileBounds = composeRule.onNodeWithTag("home_profile_stats_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val themeBounds = composeRule.onNodeWithTag("home_theme_toggle_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val statsBounds = composeRule.onNodeWithTag("home_party_stats_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val settingsBounds = composeRule.onNodeWithTag("settings_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        listOf(
            "profile" to profileBounds,
            "theme" to themeBounds,
            "stats" to statsBounds,
            "settings" to settingsBounds
        ).forEach { (name, b) ->
            assertTrue("$name width >= 47dp: $b", b.right - b.left >= 47.dp)
            assertTrue("$name height >= 47dp: $b", b.bottom - b.top >= 47.dp)
        }
        // Symmetric 5-slot RTL top bar ordering (non-overlapping): settings | stats | title | theme | profile
        assertTrue("settings left of stats", settingsBounds.right <= statsBounds.left)
        assertTrue("stats left of title", statsBounds.right <= titleBounds.left)
        assertTrue("title left of theme", titleBounds.right <= themeBounds.left)
        assertTrue("theme left of profile", themeBounds.right <= profileBounds.left)

        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("create_room_button"))
        val createBounds = composeRule.onNodeWithTag("create_room_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val joinBounds = composeRule.onNodeWithTag("join_room_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val soloBounds = composeRule.onNodeWithTag("solo_chahar_barg_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_pass_and_play_button"))
        val passPlayBounds = composeRule.onNodeWithTag("home_pass_and_play_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val tourBounds = composeRule.onNodeWithTag("home_tournament_tile").assertIsDisplayed().getUnclippedBoundsInRoot()
        val toolkitBounds = composeRule.onNodeWithTag("home_party_organizer_button").assertIsDisplayed().getUnclippedBoundsInRoot()

        // Landscape 2x3 symmetric bento grid: 3 per row, 2 rows
        assertTrue("Row 1: join left of create", joinBounds.right <= createBounds.left)
        assertTrue("Row 1: solo left of join", soloBounds.right <= joinBounds.left)
        assertTrue("Row 2: tournament left of pass&play", tourBounds.right <= passPlayBounds.left)
        assertTrue("Row 2: toolkit left of tournament", toolkitBounds.right <= tourBounds.left)
        assertTrue("Row 2 sits below Row 1", passPlayBounds.top >= createBounds.bottom)
        listOf(createBounds, joinBounds, soloBounds, passPlayBounds, tourBounds, toolkitBounds).forEach { b ->
            assertTrue("Action tile height >= 48dp: $b", b.bottom - b.top >= 48.dp)
            assertTrue("Action tile width >= 48dp: $b", b.right - b.left >= 48.dp)
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun homeScreen_compactPortrait320x470_keepsAllPrimaryControlsReachableAndAccessible() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppRoot(gameRegistry = registry, homeViewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        val titleBounds = composeRule.onNodeWithTag("home_title").assertIsDisplayed().getUnclippedBoundsInRoot()
        val settingsBounds = composeRule.onNodeWithTag("settings_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val statsBounds = composeRule.onNodeWithTag("home_party_stats_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val themeBounds = composeRule.onNodeWithTag("home_theme_toggle_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val profileBounds = composeRule.onNodeWithTag("home_profile_stats_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        listOf(
            "settings" to settingsBounds,
            "stats" to statsBounds,
            "theme" to themeBounds,
            "profile" to profileBounds
        ).forEach { (name, b) ->
            assertTrue("$name touch target >= 47dp: $b", b.bottom - b.top >= 47.dp)
            assertTrue("$name within 320dp width: $b", b.left >= (-1).dp && b.right <= 321.dp)
        }
        assertTrue("320dp top bar no overlap: settings|stats", settingsBounds.right <= statsBounds.left + 1.dp)
        assertTrue("320dp top bar no overlap: stats|title", statsBounds.right <= titleBounds.left + 1.dp)
        assertTrue("320dp top bar no overlap: title|theme", titleBounds.right <= themeBounds.left + 1.dp)
        assertTrue("320dp top bar no overlap: theme|profile", themeBounds.right <= profileBounds.left + 1.dp)

        listOf(
            "create_room_button",
            "join_room_button",
            "solo_chahar_barg_button",
            "home_pass_and_play_button",
            "home_tournament_tile",
            "home_party_organizer_button"
        ).forEach { tag ->
            composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag(tag))
            val b = composeRule.onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("$tag height >= 48dp: $b", b.bottom - b.top >= 48.dp)
            assertTrue("$tag fits within 320dp width: $b", b.left >= (-1).dp && b.right <= 321.dp)
        }
    }
}
