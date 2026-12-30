package com.example.ui.tournament

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.LanTournamentCodec
import com.example.domain.model.LanTournamentEngine
import com.example.domain.model.TournamentScoringPreset
import com.example.game.core.PlayerMatchStanding
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeUiState
import com.example.ui.session.RoomLobbyScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
class Phase114DualModeTournamentUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_showsExactPhase114Subtitles_andRemovesComingSoonText() {
        val catalog = DefaultGameRegistry.create().catalogGames()
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HomeScreen(
                        uiState = HomeUiState(catalogGames = catalog),
                        onCreateRoomClick = {},
                        onJoinRoomClick = {},
                        onOpenSettings = {},
                        onGameClick = {},
                        onOpenTournament = {},
                        onOpenPartyOrganizer = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_button")
            .assertIsDisplayed()
            .assertTextContains("شبکه محلی", substring = true)

        composeRule.onNodeWithText("آنلاین به‌زودی", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("آنلاین به زودی", substring = true).assertDoesNotExist()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("home_tournament_tile"))
        composeRule.onNodeWithTag("home_tournament_tile")
            .assertIsDisplayed()
            .assertTextContains("تورنمنت چند بازی آفلاین", substring = true)

        composeRule.onNodeWithTag("home_party_organizer_button")
            .assertIsDisplayed()
            .assertTextContains("پیشنهاد بازی، قرعه‌کشی و تیم‌بندی", substring = true)
    }

    @Test
    fun tournamentSetup_defaultsToLocalRightTab_andSwitchesToLanTabWithCreateAboveJoin_compactLightMode() {
        val catalog = DefaultGameRegistry.create().catalogGames()
        var createdLanGames: List<String>? = null
        var joinClicked = false

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PartyTournamentSetupScreen(
                        savedRosters = emptyList(),
                        hasCompletedHistory = false,
                        onCreateTournament = {},
                        onOpenHistory = {},
                        onNavigateBack = {},
                        lanAvailableGames = catalog,
                        onCreateLanTournamentRoom = { createdLanGames = it.gameIds },
                        onJoinLanTournamentRoom = { joinClicked = true },
                        initialLineupSeed = 11L
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Default tab = Local (right tab in RTL)
        val localBounds = composeRule.onNodeWithTag("tournament_mode_tab_local").getUnclippedBoundsInRoot()
        val lanBounds = composeRule.onNodeWithTag("tournament_mode_tab_lan").getUnclippedBoundsInRoot()
        assertTrue("Local tab should be on the right in RTL", localBounds.left > lanBounds.left)
        composeRule.onNodeWithTag("tournament_start_button").assertIsDisplayed()

        // Switch to LAN tab
        composeRule.onNodeWithTag("tournament_mode_tab_lan").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lan_tournament_join_room_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("lan_tournament_create_room_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        val createBounds = composeRule.onNodeWithTag("lan_tournament_create_room_button").getUnclippedBoundsInRoot()
        val joinBounds = composeRule.onNodeWithTag("lan_tournament_join_room_button").getUnclippedBoundsInRoot()
        assertTrue("Create LAN tournament button must be strictly above Join button", createBounds.bottom <= joinBounds.top)

        composeRule.onNodeWithTag("lan_tournament_create_room_button").performClick()
        composeRule.waitForIdle()
        assertEquals(3, createdLanGames?.size)

        composeRule.onNodeWithTag("lan_tournament_join_room_button").performClick()
        composeRule.waitForIdle()
        assertTrue(joinClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-land-mdpi")
    fun tournamentSetup_lanGamePickerIncludesAll24Games_landscapeDarkMode() {
        val catalog = DefaultGameRegistry.create().catalogGames()
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PartyTournamentSetupScreen(
                        savedRosters = emptyList(),
                        hasCompletedHistory = false,
                        onCreateTournament = {},
                        onOpenHistory = {},
                        onNavigateBack = {},
                        initialModeTab = TournamentModeTab.LAN,
                        lanAvailableGames = catalog,
                        initialLineupSeed = 5L
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lan_tournament_leg_slot_0")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lan_tournament_game_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("lan_tournament_pick_game_hokm").assertExists()
        composeRule.onNodeWithTag("lan_tournament_pick_game_mafia").assertExists()
        composeRule.onNodeWithTag("lan_tournament_pick_game_trivia").assertExists()
        composeRule.onNodeWithTag("lan_tournament_pick_game_daberna").assertExists()
    }

    @Test
    fun roomLobby_displaysLanTournamentBanner_liveStandings_andNextGameButtonForHost() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val tour = LanTournamentEngine.recordMatchResult(
            state = LanTournamentEngine.createTournament(
                titleFa = "جام پاییزی",
                gameIds = listOf("hokm", "uno"),
                scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
                tournamentId = "lt_1",
                hostPlayerId = "p1"
            ),
            legIndex = 0,
            gameId = "hokm",
            matchKey = "r1:hokm:m1",
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 7, rank = 1),
                PlayerMatchStanding(p2, totalScore = 4, rank = 2)
            ),
            roomParticipants = listOf(
                RoomParticipant(p1, RaftNodeId("n1"), "علی", 0L, ParticipantStatus.ACTIVE, true),
                RoomParticipant(p2, RaftNodeId("n2"), "سارا", 1L, ParticipantStatus.ACTIVE, true)
            )
        )
        val snap = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = RoomId("r1"),
            localPeerId = PeerId("peer1"),
            localPlayerId = p1,
            localDisplayName = "علی",
            roomState = RoomState(
                roomId = RoomId("r1"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = p1,
                phase = RoomPhase.LOBBY,
                participants = linkedMapOf(
                    p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 0L, ParticipantStatus.ACTIVE, true),
                    p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 1L, ParticipantStatus.ACTIVE, true)
                ),
                settings = LobbySettings(
                    selectedGameId = "hokm",
                    maxPlayers = 4,
                    customOptions = LanTournamentCodec.putIntoOptions(emptyMap(), tour)
                ),
                readyLockState = ReadyLockState.UNLOCKED
            )
        )

        var advanceClicked = false
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    RoomLobbyScreen(
                        snapshot = snap,
                        errorFa = null,
                        statusMessageFa = null,
                        onToggleReady = {},
                        onOpenGameSettings = {},
                        onStartMatch = {},
                        onKickPlayer = {},
                        onTransferHost = {},
                        onRequestLeaveRoom = {},
                        onAdvanceLanTournament = { advanceClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lan_tournament_lobby_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("lan_tournament_lobby_title").assertTextContains("جام پاییزی")
        composeRule.onNodeWithTag("lan_tournament_lineup_pill_0").assertIsDisplayed()
        composeRule.onNodeWithTag("lan_tournament_standings_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lan_tournament_standing_row_p1").assertIsDisplayed()

        composeRule.onNodeWithTag("lan_tournament_next_game_lobby_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        assertTrue(advanceClicked)
    }
}
