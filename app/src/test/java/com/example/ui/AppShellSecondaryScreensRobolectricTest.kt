package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.domain.model.BotDifficulty
import com.example.domain.model.MatchPlayMode
import com.example.domain.model.PartyMatchPlayerRecord
import com.example.domain.model.PartyMatchRecord
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.PlayerStatsArchive
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.uno.UnoConstants
import com.example.ui.gamedetail.SoloCardGameSetupDialog
import com.example.ui.profile.PlayerProfileAndStatsScreen
import com.example.ui.session.CreateRoomScreen
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.JoinRoomScreen
import com.example.ui.session.LocalSessionErrorDismissAction
import com.example.ui.session.SessionScreenUiState
import com.example.ui.settings.SettingsScreen
import com.example.ui.stats.PartyStatsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppShellSecondaryScreensRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun SemanticsNodeInteraction.assertMinTouchTargetDp(
        tag: String,
        minWidthDp: Float = 48f,
        minHeightDp: Float = 48f
    ): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        val density = node.layoutInfo.density.density
        val widthDp = node.boundsInRoot.width / density
        val heightDp = node.boundsInRoot.height / density
        assertTrue(
            "Expected $tag width >= ${minWidthDp}dp but was ${widthDp}dp",
            widthDp + 0.5f >= minWidthDp
        )
        assertTrue(
            "Expected $tag height >= ${minHeightDp}dp but was ${heightDp}dp",
            heightDp + 0.5f >= minHeightDp
        )
        return this
    }

    private fun sampleProfileArchive(): PlayerStatsArchive {
        var archive = PlayerStatsArchive()
        val matches = listOf(
            PlayerMatchRecord(
                matchId = "sec_solo_1",
                gameId = "hokm",
                mode = MatchPlayMode.SOLO_AI,
                didLocalPlayerWin = true,
                winnerDisplayName = "متین",
                playerCount = 4,
                botDifficulty = BotDifficulty.HARD,
                completedAtEpochMs = 1_700_000_001_000L
            ),
            PlayerMatchRecord(
                matchId = "sec_lan_1",
                gameId = "mafia",
                mode = MatchPlayMode.LOCAL_NETWORK,
                didLocalPlayerWin = true,
                winnerDisplayName = "متین",
                playerCount = 6,
                botDifficulty = null,
                completedAtEpochMs = 1_700_000_002_000L
            )
        )
        matches.forEach { archive = archive.record(it).first }
        return archive
    }

    private fun samplePartyMatches(): List<PartyMatchRecord> {
        val now = 1_700_000_010_000L
        return listOf(
            PartyMatchRecord(
                id = 1L,
                matchKey = "m1",
                roomId = "room_1",
                gameId = "hokm",
                gameTitleFa = "حکم",
                finishedAtEpochMs = now,
                players = listOf(
                    PartyMatchPlayerRecord("p1", "سارا", "crown|gold", 120, 1, true),
                    PartyMatchPlayerRecord("p2", "امیر", "fox|emerald", 95, 2, false)
                )
            )
        )
    }

    // --- SettingsScreen dual-viewport ---

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun settingsScreen_landscape_rendersAndEnforces48dpTargets() {
        verifySettingsScreen()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun settingsScreen_compactPortrait_rendersAndEnforces48dpTargets() {
        verifySettingsScreen()
    }

    private fun verifySettingsScreen() {
        composeRule.setContent {
            JamBaziTheme {
                SettingsScreen(
                    themeMode = AppThemeMode.DARK,
                    onThemeModeSelected = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen_title").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("settings_back_button")
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_speed_percent_15"))
        composeRule.onNodeWithTag("settings_speed_percent_15")
            .performScrollTo()
            .assertIsDisplayed()
            .assertMinTouchTargetDp("settings_speed_percent_15", minWidthDp = 48f, minHeightDp = 48f)
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_speed_FAST"))
        composeRule.onNodeWithTag("settings_speed_FAST")
            .performScrollTo()
            .assertIsDisplayed()
            .assertMinTouchTargetDp("settings_speed_FAST", minWidthDp = 48f, minHeightDp = 48f)
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_card_back_section"))
        composeRule.onNodeWithTag("settings_card_back_section").assertIsDisplayed()
    }

    // --- CreateRoomScreen + ErrorMessageCard dual-viewport ---

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun createRoomScreen_landscape_rendersAndEnforces48dpTargets() {
        verifyCreateRoomScreen()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun createRoomScreen_compactPortrait_rendersAndEnforces48dpTargets() {
        verifyCreateRoomScreen()
    }

    private fun verifyCreateRoomScreen() {
        composeRule.setContent {
            JamBaziTheme {
                CreateRoomScreen(
                    uiState = SessionScreenUiState(displayNameInput = "میزبان"),
                    onDisplayNameChange = {},
                    onGovernanceModeSelected = {},
                    onMaxPlayersChange = {},
                    onTransportModeSelected = {},
                    onPermissionsResult = {},
                    onRefreshNetwork = {},
                    onCreateRoomClick = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("create_room_back_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("create_room_back_button")
        composeRule.onNodeWithTag("create_room_list")
            .performScrollToNode(hasTestTag("max_players_minus"))
        composeRule.onNodeWithTag("max_players_minus")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("max_players_minus")
        composeRule.onNodeWithTag("max_players_plus")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("max_players_plus")
        composeRule.onNodeWithTag("create_room_list")
            .performScrollToNode(hasTestTag("confirm_create_room_button"))
        composeRule.onNodeWithTag("confirm_create_room_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("confirm_create_room_button")
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun errorMessageCard_dismissButton_meets48dpTouchTarget() {
        var dismissed = false
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalSessionErrorDismissAction provides { dismissed = true }) {
                    ErrorMessageCard(
                        message = "اتصال به شبکه محلی برقرار نشد.",
                        testTag = "test_error_card"
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_error_card_dismiss")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("test_error_card_dismiss")
            .performClick()
        assertTrue("Expected dismiss callback to fire", dismissed)
    }

    // --- JoinRoomScreen dual-viewport ---

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun joinRoomScreen_landscape_rendersAndEnforces48dpTargets() {
        verifyJoinRoomScreen()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun joinRoomScreen_compactPortrait_rendersAndEnforces48dpTargets() {
        verifyJoinRoomScreen()
    }

    private fun verifyJoinRoomScreen() {
        composeRule.setContent {
            JamBaziTheme {
                JoinRoomScreen(
                    uiState = SessionScreenUiState(displayNameInput = "مهمان"),
                    onDisplayNameChange = {},
                    onTransportModeSelected = {},
                    onPermissionsResult = {},
                    onRefreshNetwork = {},
                    onStartDiscovery = {},
                    onStopDiscovery = {},
                    onJoinDiscoveredRoom = {},
                    onManualInputChange = {},
                    onJoinManualClick = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("join_room_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("join_room_back_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("join_room_back_button")
        composeRule.onNodeWithTag("join_room_list")
            .performScrollToNode(hasTestTag("toggle_discovery_button"))
        composeRule.onNodeWithTag("toggle_discovery_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("toggle_discovery_button")
        composeRule.onNodeWithTag("join_room_list")
            .performScrollToNode(hasTestTag("manual_join_button"))
        composeRule.onNodeWithTag("manual_join_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("manual_join_button")
    }

    // --- PlayerProfileAndStatsScreen dual-viewport ---

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun playerProfileScreen_landscape_rendersWithClearModalAnd48dpTargets() {
        verifyPlayerProfileScreen()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun playerProfileScreen_compactPortrait_rendersWithClearModalAnd48dpTargets() {
        verifyPlayerProfileScreen()
    }

    private fun verifyPlayerProfileScreen() {
        val archive = sampleProfileArchive()
        composeRule.setContent {
            JamBaziTheme {
                PlayerProfileAndStatsScreen(
                    displayName = "متین",
                    avatarToken = "crown|gold",
                    archive = archive,
                    onUpdateProfile = { _, _ -> },
                    onClearStats = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_stats_back_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("profile_stats_back_button")
        composeRule.onNodeWithTag("profile_clear_stats_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("profile_clear_stats_button")
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_clear_stats_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_clear_profile_stats_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("confirm_clear_profile_stats_button")
    }

    // --- PartyStatsScreen dual-viewport ---

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun partyStatsScreen_landscape_rendersWithClearModalAnd48dpTargets() {
        verifyPartyStatsScreen()
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun partyStatsScreen_compactPortrait_rendersWithClearModalAnd48dpTargets() {
        verifyPartyStatsScreen()
    }

    private fun verifyPartyStatsScreen() {
        composeRule.setContent {
            JamBaziTheme {
                PartyStatsScreen(
                    matches = samplePartyMatches(),
                    onClearStats = {},
                    onNavigateBack = {},
                    nowEpochMs = 1_700_000_010_000L
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("party_stats_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("party_stats_back_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("party_stats_back_button")
        composeRule.onNodeWithTag("party_stats_clear_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("party_stats_clear_button")
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("party_stats_clear_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_clear_party_stats_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("confirm_clear_party_stats_button")
    }

    // --- SoloCardGameSetupDialog dual-viewport ---

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun soloCardGameSetupDialog_landscape_dotsAndBoxes_enforces48dpTargets() {
        verifySoloDialog(DotsAndBoxesConstants.GAME_ID, "solo_dots_and_boxes_dialog")
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun soloCardGameSetupDialog_compactPortrait_uno_enforces48dpTargets() {
        verifySoloDialog(UnoConstants.GAME_ID, "solo_uno_dialog")
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun soloCardGameSetupDialog_compactPortrait_haftKhabis_enforces48dpTargets() {
        verifySoloDialog(HaftKhabisConstants.GAME_ID, "solo_haft_khabis_dialog")
    }

    private fun verifySoloDialog(gameId: String, dialogTag: String) {
        composeRule.setContent {
            JamBaziTheme {
                SoloCardGameSetupDialog(
                    gameId = gameId,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(dialogTag).assertIsDisplayed()
        composeRule.onNodeWithTag("solo_card_2p_chip")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("solo_card_2p_chip")
        composeRule.onNodeWithTag("solo_card_start_button")
            .assertIsDisplayed()
            .assertMinTouchTargetDp("solo_card_start_button")
    }
}
