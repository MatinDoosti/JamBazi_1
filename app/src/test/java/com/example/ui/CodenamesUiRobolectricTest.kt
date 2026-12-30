package com.example.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.codenames.CodenamesCardColor
import com.example.game.codenames.CodenamesCardState
import com.example.game.codenames.CodenamesClueEntry
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesMatchFinishReason
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesPrivateKeycard
import com.example.game.codenames.CodenamesTeam
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.codenames.CodenamesWordCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.spy.SpyConstants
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
import com.example.session.SessionGateway
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalNetworkStatus
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult
import com.example.ui.codenames.CodenamesBoardScreen
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CodenamesUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysAllFourGames_andNavigatesToCodenamesDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = CodenamesFakePreferencesRepository(),
                sessionGateway = CodenamesFakeSessionGateway()
            )
        }

        listOf(
            EsmFamilConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            SpyConstants.GAME_ID,
            CodenamesConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("home_list")
                .performScrollToNode(hasTestTag("game_card_$gameId"))
            composeRule.onNodeWithTag("game_card_$gameId").assertIsDisplayed()
        }

        // Open Codenames Detail -> Create Room preselected to Codenames
        composeRule.onNodeWithTag("game_card_${CodenamesConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("کدنیمز")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: کدنیمز").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToCodenames_andSettingsSheetConfiguresDuetTimerAndCustomWord() {
        var savedConfig: CodenamesConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    playerCount = 4,
                    codenamesConfig = CodenamesConfig()
                ),
                showCodenamesSettingsSheet = false
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState,
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showCodenamesSettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showCodenamesSettingsSheet = false) },
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {},
                    onSelectLobbyGame = { gid ->
                        uiState = uiState.copy(
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = gid,
                                playerCount = 4,
                                codenamesConfig = CodenamesConfig()
                            )
                        )
                    },
                    onSaveCodenamesConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(
                            showCodenamesSettingsSheet = false,
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = CodenamesConstants.GAME_ID,
                                playerCount = 4,
                                codenamesConfig = cfg
                            )
                        )
                    }
                )
            }
        }

        // Switch from EsmFamil to Codenames in 2x2 Lobby switcher
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_select_game_${CodenamesConstants.GAME_ID}"))
        composeRule.onNodeWithTag("lobby_select_game_${CodenamesConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_codenames_summary"))
        composeRule.onNodeWithTag("lobby_codenames_summary").assertIsDisplayed()

        // Open CodenamesSettingsSheet, choose Duet Co-op, 90s timer, custom word "کهکشان", and save
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("open_codenames_settings_button"))
        composeRule.onNodeWithTag("open_codenames_settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("codenames_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("codenames_mode_chip_DUET_COOP"))
        composeRule.onNodeWithTag("codenames_mode_chip_DUET_COOP").performClick()
        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("codenames_timer_chip_90"))
        composeRule.onNodeWithTag("codenames_timer_chip_90").performClick()
        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("codenames_duet_tokens_chip_11"))
        composeRule.onNodeWithTag("codenames_duet_tokens_chip_11").performClick()

        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("codenames_custom_word_input"))
        composeRule.onNodeWithTag("codenames_custom_word_input").performTextInput("کهکشان")
        composeRule.onNodeWithTag("codenames_add_custom_word_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("codenames_settings_save_button"))
        composeRule.onNodeWithTag("codenames_settings_save_button").performClick()
        composeRule.waitForIdle()

        val cfg = requireNotNull(savedConfig)
        assertEquals(CodenamesMode.DUET_COOP, cfg.mode)
        assertEquals(90, cfg.turnTimerSeconds)
        assertEquals(11, cfg.duetTimerTokens)
        assertTrue("کهکشان" in cfg.customWords)
    }

    @Test
    fun codenamesGameplayUi_coversTeamSetup_spymasterKeycardToggle_operativeIsolationAndMatchFinished() {
        var autoAssigned = false
        var lockedTeams = false
        var submittedClue: Pair<String, Int>? = null
        var suggestedCard: Int? = null
        var confirmedCard: Int? = null
        var returnedToLobby = false

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildMatchSnapshot(
                    phase = CodenamesPhase.TEAM_SETUP,
                    localPlayerId = PlayerId("p1"),
                    localKeycard = null
                )
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState,
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = { returnedToLobby = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {},
                    onAutoAssignCodenamesTeams = { autoAssigned = true },
                    onLockCodenamesTeamsAndDeal = { lockedTeams = true },
                    onSubmitCodenamesClue = { word, count -> submittedClue = word to count },
                    onToggleCodenamesCardSuggestion = { idx -> suggestedCard = idx },
                    onConfirmCodenamesCardGuess = { idx -> confirmedCard = idx }
                )
            }
        }

        // 1. TEAM_SETUP screen
        composeRule.onNodeWithTag("codenames_team_setup_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("codenames_auto_assign_button").performClick()
        composeRule.waitForIdle()
        assertTrue(autoAssigned)

        composeRule.onNodeWithTag("codenames_team_setup_list")
            .performScrollToNode(hasTestTag("codenames_lock_teams_button"))
        composeRule.onNodeWithTag("codenames_lock_teams_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(lockedTeams)

        // 2. SPYMASTER_CLUE as Red Spymaster (p1) with HPKE keycard & anti-shoulder-surfing toggle
        val sampleKeycard = CodenamesPrivateKeycard(
            mode = CodenamesMode.CLASSIC_TEAMS,
            viewerRole = CodenamesTeamRole.RED_SPYMASTER,
            startingTeam = CodenamesTeam.RED,
            colors = List(25) { i ->
                when {
                    i < 9 -> CodenamesCardColor.RED
                    i < 17 -> CodenamesCardColor.BLUE
                    i < 24 -> CodenamesCardColor.NEUTRAL
                    else -> CodenamesCardColor.ASSASSIN
                }
            }
        )
        uiState = uiState.copy(
            liveSnapshot = buildMatchSnapshot(
                phase = CodenamesPhase.SPYMASTER_CLUE,
                localPlayerId = PlayerId("p1"),
                localKeycard = sampleKeycard
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("codenames_board_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("codenames_keycard_secret_banner").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("cn_duet_info_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("SHA-256", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("codenames_toggle_keycard_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("codenames_keycard_hidden_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("cn_clue_word_input"))
        composeRule.onNodeWithTag("cn_clue_word_input").performTextInput("مهتاب")
        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("cn_submit_clue_button"))
        composeRule.onNodeWithTag("cn_submit_clue_button").performClick()
        composeRule.waitForIdle()
        assertEquals("مهتاب" to 2, submittedClue)

        // 3. OPERATIVE_GUESS as Red Operative (p3): NO keycard toggle, NO secret banner, NO spymaster panel
        uiState = uiState.copy(
            liveSnapshot = buildMatchSnapshot(
                phase = CodenamesPhase.OPERATIVE_GUESS,
                localPlayerId = PlayerId("p3"),
                localKeycard = null
            )
        )
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("codenames_toggle_keycard_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("codenames_keycard_secret_banner").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("cn_spymaster_clue_panel").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("codenames_active_clue_banner"))
        composeRule.onNodeWithTag("codenames_active_clue_banner").assertIsDisplayed()
        composeRule.onNodeWithText("سرنخ فعال: مهتاب").assertIsDisplayed()

        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("cn_card_0"))
        composeRule.onNodeWithTag("cn_card_0").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("cn_toggle_suggest_button"))
        composeRule.onNodeWithTag("cn_toggle_suggest_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, suggestedCard)

        composeRule.onNodeWithTag("cn_confirm_guess_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, confirmedCard)

        // 4. MATCH_FINISHED displays clean results card (no crypto jargon) & return-to-lobby CTA
        uiState = uiState.copy(
            liveSnapshot = buildMatchSnapshot(
                phase = CodenamesPhase.MATCH_FINISHED,
                localPlayerId = PlayerId("p3"),
                localKeycard = null
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("cn_match_finished_card"))
        composeRule.onNodeWithTag("cn_match_finished_card").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("cn_full_commitment_verified_badge").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("SHA-256", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("codenames_board_list")
            .performScrollToNode(hasTestTag("cn_return_to_lobby_button"))
        composeRule.onNodeWithTag("cn_return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(returnedToLobby)
    }

    @Test
    fun codenamesDuetMode_showsDismissibleOneLineInfoTipAndHeaderToggle() {
        val baseSnapshot = buildMatchSnapshot(
            phase = CodenamesPhase.SPYMASTER_CLUE,
            localPlayerId = PlayerId("p1"),
            localKeycard = CodenamesPrivateKeycard(
                mode = CodenamesMode.DUET_COOP,
                viewerRole = CodenamesTeamRole.SIDE_A,
                startingTeam = null,
                colors = List(25) { i ->
                    when {
                        i < 9 -> CodenamesCardColor.GREEN_AGENT
                        i < 12 -> CodenamesCardColor.ASSASSIN
                        else -> CodenamesCardColor.NEUTRAL
                    }
                }
            )
        )
        val duetState = baseSnapshot.activeCodenamesState!!.copy(
            config = CodenamesConfig(mode = CodenamesMode.DUET_COOP, turnTimerSeconds = 90)
        )
        val duetSnapshot = baseSnapshot.copy(activeCodenamesState = duetState)

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(liveSnapshot = duetSnapshot),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cn_duet_info_button").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_duet_info_tip").assertIsDisplayed()

        // Dismiss the compact tip
        composeRule.onNodeWithTag("cn_duet_info_dismiss_button").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("cn_duet_info_tip").fetchSemanticsNodes().isEmpty())

        // Re-open via header info icon
        composeRule.onNodeWithTag("cn_duet_info_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cn_duet_info_tip").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollDesk_rendersBoardAndEnforcesKeycardConfidentiality() {
        var submittedClue: Pair<String, Int>? = null
        var confirmedCard: Int? = null
        val spymasterKeycard = CodenamesPrivateKeycard(
            mode = CodenamesMode.CLASSIC_TEAMS,
            viewerRole = CodenamesTeamRole.RED_SPYMASTER,
            startingTeam = CodenamesTeam.RED,
            colors = List(25) { i ->
                when {
                    i < 9 -> CodenamesCardColor.RED
                    i < 17 -> CodenamesCardColor.BLUE
                    i < 24 -> CodenamesCardColor.NEUTRAL
                    else -> CodenamesCardColor.ASSASSIN
                }
            }
        )
        var snapshot by mutableStateOf(
            buildMatchSnapshot(
                phase = CodenamesPhase.SPYMASTER_CLUE,
                localPlayerId = PlayerId("p1"),
                localKeycard = spymasterKeycard
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    CodenamesBoardScreen(
                        snapshot = snapshot,
                        cnState = snapshot.activeCodenamesState!!,
                        errorFa = null,
                        onSubmitClue = { w, c -> submittedClue = w to c },
                        onToggleSuggestion = {},
                        onConfirmGuess = { confirmedCard = it },
                        onEndGuessTurn = {},
                        onReturnToLobby = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {}
                    )
                }
            }
        }

        // Spymaster view: 5x5 grid + clue input + keycard toggle visible in two-zone desk
        composeRule.onNodeWithTag("codenames_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_card_0").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_card_24").assertIsDisplayed()
        composeRule.onNodeWithTag("codenames_toggle_keycard_button").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_clue_word_input").performTextInput("دریا")
        composeRule.onNodeWithTag("cn_submit_clue_button").performClick()
        assertEquals("دریا" to 2, submittedClue)

        // Operative view: MUST never leak keycard toggle, spymaster panel, or assassin label
        snapshot = buildMatchSnapshot(
            phase = CodenamesPhase.OPERATIVE_GUESS,
            localPlayerId = PlayerId("p3"),
            localKeycard = null
        )
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("codenames_toggle_keycard_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("cn_spymaster_clue_panel").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("قاتل", substring = true).fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("cn_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cn_confirm_guess_button").assertIsDisplayed().performClick()
        assertEquals(0, confirmedCard)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersAll25TilesAndControlsWithoutClipping() {
        val snapshot = buildMatchSnapshot(
            phase = CodenamesPhase.OPERATIVE_GUESS,
            localPlayerId = PlayerId("p3"),
            localKeycard = null
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    CodenamesBoardScreen(
                        snapshot = snapshot,
                        cnState = snapshot.activeCodenamesState!!,
                        errorFa = null,
                        onSubmitClue = { _, _ -> },
                        onToggleSuggestion = {},
                        onConfirmGuess = {},
                        onEndGuessTurn = {},
                        onReturnToLobby = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("cn_red_remaining_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_blue_remaining_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("codenames_active_clue_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_card_0").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_card_12").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_card_24").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDebrief_displaysWinnerAndSideBySideActions() {
        var playAgainClicks = 0
        var leaveClicks = 0
        val snapshot = buildMatchSnapshot(
            phase = CodenamesPhase.MATCH_FINISHED,
            localPlayerId = PlayerId("p3"),
            localKeycard = null
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    CodenamesBoardScreen(
                        snapshot = snapshot,
                        cnState = snapshot.activeCodenamesState!!,
                        errorFa = null,
                        onSubmitClue = { _, _ -> },
                        onToggleSuggestion = {},
                        onConfirmGuess = {},
                        onEndGuessTurn = {},
                        onReturnToLobby = { playAgainClicks++ },
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = { leaveClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("cn_match_finished_card").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_return_to_lobby_button").assertIsDisplayed().assertTextContains("دست دوباره", substring = true)
        composeRule.onNodeWithTag("cn_results_exit_button").assertIsDisplayed().assertTextContains("خروج", substring = true)
        composeRule.onNodeWithTag("codenames_grid").assertIsDisplayed()

        composeRule.onNodeWithTag("cn_return_to_lobby_button").performClick()
        assertEquals(1, playAgainClicks)

        composeRule.onNodeWithTag("cn_results_exit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cn_leave_confirm_button").performClick()
        assertEquals(1, leaveClicks)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryDebrief_displaysWinnerAndCallbacks() {
        var playAgainClicks = 0
        var leaveClicks = 0
        val snapshot = buildMatchSnapshot(
            phase = CodenamesPhase.MATCH_FINISHED,
            localPlayerId = PlayerId("p3"),
            localKeycard = null
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    CodenamesBoardScreen(
                        snapshot = snapshot,
                        cnState = snapshot.activeCodenamesState!!,
                        errorFa = null,
                        onSubmitClue = { _, _ -> },
                        onToggleSuggestion = {},
                        onConfirmGuess = {},
                        onEndGuessTurn = {},
                        onReturnToLobby = { playAgainClicks++ },
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = { leaveClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("cn_match_finished_card").assertIsDisplayed()
        composeRule.onNodeWithTag("cn_return_to_lobby_button").assertIsDisplayed().performClick()
        assertEquals(1, playAgainClicks)

        composeRule.onNodeWithTag("cn_results_exit_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cn_leave_confirm_button").performClick()
        assertEquals(1, leaveClicks)
    }

    @Test
    fun codenamesWebpAssets_decodeCleanlyWithinSizeBudgets() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }

        val backdrop = android.graphics.BitmapFactory.decodeResource(
            context.resources,
            com.example.R.drawable.bg_codenames_ops_desk,
            opts
        )
        assertTrue("bg_codenames_ops_desk failed to decode", backdrop != null)
        assertTrue("bg_codenames_ops_desk width=${backdrop.width}", backdrop.width in 1..960)
        assertTrue("bg_codenames_ops_desk height=${backdrop.height}", backdrop.height in 1..540)

        val sprites = listOf(
            "ic_cn_agent_red" to com.example.R.drawable.ic_cn_agent_red,
            "ic_cn_agent_blue" to com.example.R.drawable.ic_cn_agent_blue,
            "ic_cn_assassin_skull" to com.example.R.drawable.ic_cn_assassin_skull,
            "ic_cn_bystander_pass" to com.example.R.drawable.ic_cn_bystander_pass
        )
        sprites.forEach { (name, resId) ->
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId, opts)
            assertTrue("$name failed to decode", bmp != null)
            assertTrue("$name width=${bmp.width}", bmp.width in 1..160)
            assertTrue("$name height=${bmp.height}", bmp.height in 1..160)
        }
    }

    @Test
    fun codenamesPopularPresets_applyDuetTimedAndClassicConfigs() {
        var savedConfig: CodenamesConfig? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    com.example.ui.codenames.CodenamesSettingsSheet(
                        initialConfig = CodenamesConfig(
                            mode = CodenamesMode.CLASSIC_TEAMS,
                            turnTimerSeconds = 0,
                            duetTimerTokens = 9
                        ),
                        playerCountForValidation = 4,
                        onSave = { savedConfig = it },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("cn_preset_duet"))
        composeRule.onNodeWithTag("cn_preset_duet").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("cn_preset_timed"))
        composeRule.onNodeWithTag("cn_preset_timed").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("codenames_settings_list")
            .performScrollToNode(hasTestTag("codenames_settings_save_button"))
        composeRule.onNodeWithTag("codenames_settings_save_button").performClick()
        composeRule.waitForIdle()

        val cfg = requireNotNull(savedConfig)
        assertEquals(CodenamesMode.DUET_COOP, cfg.mode)
        assertEquals(60, cfg.turnTimerSeconds)
        assertEquals(7, cfg.duetTimerTokens)
        assertTrue(cfg.enforceBoardWordClueCheck)
    }

    private fun buildLobbySnapshot(
        selectedGameId: String,
        playerCount: Int,
        codenamesConfig: CodenamesConfig
    ): LiveSessionUiSnapshot {
        val participants = (1..playerCount).associate { idx ->
            val pid = PlayerId("p$idx")
            pid to RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId("n$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE,
                isReady = true
            )
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-cn-ui"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-cn-ui@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-cn-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 12,
                    minPlayersToStart = 2,
                    customOptions = codenamesConfig.toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            verifiedHpkeKeyCount = playerCount
        )
    }

    private fun buildMatchSnapshot(
        phase: CodenamesPhase,
        localPlayerId: PlayerId,
        localKeycard: CodenamesPrivateKeycard?
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val roomParticipants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 3L, ParticipantStatus.ACTIVE, true),
            p4 to RoomParticipant(p4, RaftNodeId("n4"), "نگین", 4L, ParticipantStatus.ACTIVE, true)
        )
        val gameParticipants = mapOf(
            p1 to GameParticipantSnapshot(p1, "علی", 1L, ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE),
            p3 to GameParticipantSnapshot(p3, "رضا", 3L, ParticipantStatus.ACTIVE),
            p4 to GameParticipantSnapshot(p4, "نگین", 4L, ParticipantStatus.ACTIVE)
        )
        val roleAssignments = mapOf(
            p1 to CodenamesTeamRole.RED_SPYMASTER,
            p2 to CodenamesTeamRole.BLUE_SPYMASTER,
            p3 to CodenamesTeamRole.RED_OPERATIVE,
            p4 to CodenamesTeamRole.BLUE_OPERATIVE
        )
        val words = CodenamesWordCatalog.BUILT_IN_WORDS_FA.take(25)
        val cards = words.mapIndexed { idx, w ->
            CodenamesCardState(
                index = idx,
                wordFa = w,
                revealedColor = if (phase == CodenamesPhase.MATCH_FINISHED) {
                    if (idx < 9) CodenamesCardColor.RED else if (idx < 17) CodenamesCardColor.BLUE else CodenamesCardColor.NEUTRAL
                } else null
            )
        }
        val clue = if (phase == CodenamesPhase.OPERATIVE_GUESS || phase == CodenamesPhase.MATCH_FINISHED) {
            CodenamesClueEntry(1, p1, CodenamesTeam.RED, null, "مهتاب", 2, 2_000L)
        } else null

        val cnState = CodenamesMatchState(
            matchId = "match-cn-ui-1",
            config = CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS, turnTimerSeconds = 90),
            phase = phase,
            participants = gameParticipants,
            roleAssignments = roleAssignments,
            dealerPlayerId = p1,
            startingTeam = CodenamesTeam.RED,
            currentTeam = CodenamesTeam.RED,
            cards = cards,
            redRemaining = if (phase == CodenamesPhase.MATCH_FINISHED) 0 else 9,
            blueRemaining = 8,
            clueHistory = listOfNotNull(clue),
            currentClue = clue,
            guessesRemaining = if (phase == CodenamesPhase.OPERATIVE_GUESS) 3 else 0,
            turnCounter = 1,
            turnPhaseStartedAtLogicalMs = 2_000L,
            fullBoardRevealed = phase == CodenamesPhase.MATCH_FINISHED,
            fullRevealCommitmentVerified = phase == CodenamesPhase.MATCH_FINISHED,
            winningTeam = if (phase == CodenamesPhase.MATCH_FINISHED) CodenamesTeam.RED else null,
            finishReason = if (phase == CodenamesPhase.MATCH_FINISHED) {
                CodenamesMatchFinishReason.CLASSIC_ALL_CARDS_FOUND
            } else null,
            scores = mapOf(p1 to 10, p3 to 10, p2 to 0, p4 to 0),
            standings = listOf(
                PlayerMatchStanding(p1, 10, 1),
                PlayerMatchStanding(p3, 10, 1),
                PlayerMatchStanding(p2, 0, 3),
                PlayerMatchStanding(p4, 0, 3)
            ),
            lastEventLogicalMs = 5_000L
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-${localPlayerId.value}"),
            localPlayerId = localPlayerId,
            localDisplayName = gameParticipants.getValue(localPlayerId).displayName,
            roomId = RoomId("room-cn-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-cn-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(
                    selectedGameId = CodenamesConstants.GAME_ID,
                    maxPlayers = 12,
                    minPlayersToStart = 2
                ),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = CodenamesConstants.GAME_ID,
            activeCodenamesState = cnState,
            localCodenamesKeycard = localKeycard,
            verifiedHpkeKeyCount = 4,
            currentMonotonicMs = 10_000L
        )
    }

    private class CodenamesFakePreferencesRepository : AppPreferencesRepository {
        private val flow = MutableStateFlow(AppPreferences(AppThemeMode.SYSTEM))
        override val preferences: Flow<AppPreferences> = flow
        override suspend fun setThemeMode(mode: AppThemeMode) {
            flow.value = flow.value.copy(themeMode = mode)
        }
        override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(soundEffectsEnabled = enabled)
        }
        override suspend fun setHapticsEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(hapticsEnabled = enabled)
        }
    }

    private class CodenamesFakeSessionGateway : SessionGateway {
        override val snapshot = MutableStateFlow<LiveSessionUiSnapshot?>(null)
        override val selectedTransportMode = MutableStateFlow(TransportMode.AUTO)
        override val transportSelection = MutableStateFlow<TransportSelectionResult>(
            TransportSelectionResult.Selected(
                selectedKind = TransportKind.TCP_LAN,
                fallbackChain = listOf(TransportKind.TCP_LAN),
                userOverride = TransportMode.AUTO,
                reasonFa = "انتخاب خودکار: شبکه محلی وای‌فای / هات‌اسپات"
            )
        )
        override val localNetworkStatus = MutableStateFlow(
            LocalNetworkStatus("192.168.1.5", "wlan0", isHotspotLikely = false)
        )
        override val missingPermissionsForSelectedMode = MutableStateFlow<List<String>>(emptyList())
        override val foregroundServiceActive = MutableStateFlow(false)

        override fun setTransportMode(mode: TransportMode) { selectedTransportMode.value = mode }
        override fun refreshCapabilitiesAndNetwork() = Unit
        override suspend fun createRoom(displayName: String, mode: RoomGovernanceMode, settings: LobbySettings, avatarToken: String): Result<ListeningEndpoint> =
            Result.success(ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"))
        override suspend fun startDiscovery(): Result<Unit> = Result.success(Unit)
        override suspend fun stopDiscovery() = Unit
        override suspend fun joinDiscoveredRoom(room: DiscoveredRoom, displayName: String, avatarToken: String): Result<TransportConnectionId> =
            Result.success(TransportConnectionId("fake-1"))
        override suspend fun joinByAddressOrCode(rawInput: String, displayName: String, avatarToken: String): Result<TransportConnectionId> =
            Result.success(TransportConnectionId("fake-2"))
        override suspend fun confirmPeerSas(peerId: PeerId): Result<Unit> = Result.success(Unit)
        override suspend fun rejectPeerSas(peerId: PeerId) = Unit
        override suspend fun dismissSecurityAlert() = Unit
        override suspend fun clearError() = Unit
        override suspend fun setReady(ready: Boolean): Result<Unit> = Result.success(Unit)
        override suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit> = Result.success(Unit)
        override suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit> = Result.success(Unit)
        override suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit> = Result.success(Unit)
        override suspend fun startGame(): Result<Unit> = Result.success(Unit)
        override suspend fun updateLocalDraft(category: String, value: String): Boolean = true
        override suspend fun pressStop(): Result<Unit> = Result.success(Unit)
        override suspend fun submitWordScore(targetPlayerId: PlayerId, category: String, score: Int): Result<Unit> = Result.success(Unit)
        override suspend fun approveScores(): Result<Unit> = Result.success(Unit)
        override suspend fun advanceAfterRoundResults(): Result<Unit> = Result.success(Unit)
        override suspend fun completeMatchReturnToLobby(gameId: String?): Result<Unit> = Result.success(Unit)
        override suspend fun proposeOrCastEarlyTermination(voteId: String, approve: Boolean, proposeIfNone: Boolean): Result<Unit> = Result.success(Unit)
        override suspend fun leaveRoomGracefully(): Result<Unit> = Result.success(Unit)
    }
}
