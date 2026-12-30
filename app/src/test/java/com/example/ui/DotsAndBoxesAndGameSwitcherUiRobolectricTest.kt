package com.example.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.AppRoot
import com.example.R
import com.example.ui.dotsandboxes.DotsAndBoxesGameplayScreen
import com.example.ui.dotsandboxes.DotsAndBoxesResultsScreen
import com.example.ui.dotsandboxes.DotsAndBoxesSettingsSheet
import com.example.ui.motion.GamePacingConfig
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.ui.theme.AppThemeMode
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.BoardBox
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesFinishReason
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.session.RoomLobbyScreen
import com.example.game.esmfamil.EsmFamilConstants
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
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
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
class DotsAndBoxesAndGameSwitcherUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysBothGames_andGameDetailNavigatesToPreselectedCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))
        val fakePrefs = Phase8FakePreferencesRepository()
        val fakeGateway = Phase8FakeSessionGateway()

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = fakePrefs,
                sessionGateway = fakeGateway
            )
        }

        // Both production games appear on HomeScreen
        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_${EsmFamilConstants.GAME_ID}"))
        composeRule.onNodeWithTag("game_card_${EsmFamilConstants.GAME_ID}").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_${DotsAndBoxesConstants.GAME_ID}"))
        composeRule.onNodeWithTag("game_card_${DotsAndBoxesConstants.GAME_ID}").assertIsDisplayed()

        // Tap Dots & Boxes -> GameDetail -> Create Room preselected to Dots & Boxes
        composeRule.onNodeWithTag("game_card_${DotsAndBoxesConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("نقطه و خط")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("create_room_selected_game_banner").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: نقطه و خط").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToDotsAndBoxes_opensAndSavesSettings_andBlocksStartAbove6Players() {
        var switchedToGameId: String? = null
        var savedDotsConfig: DotsAndBoxesConfig? = null

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    playerCount = 3
                )
            )
        )

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                LiveSessionScreen(
                    uiState = uiState,
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {
                        uiState = uiState.copy(showDotsAndBoxesSettingsSheet = true)
                    },
                    onCloseEsmFamilSettings = {
                        uiState = uiState.copy(showDotsAndBoxesSettingsSheet = false)
                    },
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
                    onSelectLobbyGame = { gameId ->
                        switchedToGameId = gameId
                        uiState = uiState.copy(
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = gameId,
                                playerCount = 3
                            )
                        )
                    },
                    onSaveDotsAndBoxesConfig = { cfg ->
                        savedDotsConfig = cfg
                        uiState = uiState.copy(
                            showDotsAndBoxesSettingsSheet = false,
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = DotsAndBoxesConstants.GAME_ID,
                                playerCount = 3,
                                customOptions = cfg.toRawConfigMap()
                            )
                        )
                    }
                )
            }
        }

        // Switch from EsmFamil to Dots & Boxes in lobby
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_selected_game_card"))
        composeRule.onNodeWithTag("lobby_game_switcher").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_select_game_${DotsAndBoxesConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        assertEquals(DotsAndBoxesConstants.GAME_ID, switchedToGameId)
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_dots_and_boxes_summary"))
        composeRule.onNodeWithTag("lobby_dots_and_boxes_summary").assertIsDisplayed()

        // Open Dots & Boxes settings sheet, pick 4x4 + 30s timer, and save
        composeRule.onNodeWithTag("open_dots_and_boxes_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dots_and_boxes_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("db_grid_preset_4").performClick()
        composeRule.onNodeWithTag("dots_and_boxes_settings_list")
            .performScrollToNode(hasTestTag("db_timer_30"))
        composeRule.onNodeWithTag("db_timer_30").performClick()
        composeRule.onNodeWithTag("dots_and_boxes_settings_list")
            .performScrollToNode(hasTestTag("save_dots_and_boxes_settings_button"))
        composeRule.onNodeWithTag("save_dots_and_boxes_settings_button").performClick()
        composeRule.waitForIdle()

        assertEquals(4, savedDotsConfig?.dotsRows)
        assertEquals(30_000L, savedDotsConfig?.turnTimeLimitMs)

        // Update snapshot to 7 active players -> warning banner visible & Start button disabled
        uiState = uiState.copy(
            liveSnapshot = buildLobbySnapshot(
                selectedGameId = DotsAndBoxesConstants.GAME_ID,
                playerCount = 7
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_player_limit_warning"))
        composeRule.onNodeWithTag("lobby_player_limit_warning").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("start_match_button"))
        composeRule.onNodeWithTag("start_match_button").assertIsNotEnabled()
    }

    @Test
    fun dotsAndBoxesGameplay_tapsEdgeShowsCompletedBoxAndBonusTurn_thenShowsResultsAndReturnsToLobby() {
        var claimedEdge: BoardEdge? = null
        var returnedToLobby = false

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val participants = mapOf(
            p1 to GameParticipantSnapshot(p1, "سارا محمدی", 1L, ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "علی", 2L, ParticipantStatus.ACTIVE)
        )

        // Pre-claim 3 edges of box (0,0): H(0,0), H(1,0), V(0,0)
        val hEdges = List(4) { r ->
            List(3) { c -> if ((r == 0 || r == 1) && c == 0) p1 else null }
        }
        val vEdgesBefore = List(3) { r ->
            List(4) { c -> if (r == 0 && c == 0) p2 else null }
        }
        val vEdgesAfter = List(3) { r ->
            List(4) { c ->
                when {
                    r == 0 && c == 0 -> p2
                    r == 0 && c == 1 -> p1
                    else -> null
                }
            }
        }
        val boxesEmpty = List(3) { List<PlayerId?>(3) { null } }
        val boxesAfter = List(3) { r ->
            List<PlayerId?>(3) { c -> if (r == 0 && c == 0) p1 else null }
        }

        val playingBefore = DotsAndBoxesMatchState(
            config = config,
            phase = DotsAndBoxesPhase.PLAYING,
            participants = participants,
            turnOrder = listOf(p1, p2),
            currentTurnPlayerId = p1,
            horizontalEdges = hEdges,
            verticalEdges = vEdgesBefore,
            boxOwners = boxesEmpty,
            scores = mapOf(p1 to 0, p2 to 0)
        )

        val playingAfterBonus = playingBefore.copy(
            verticalEdges = vEdgesAfter,
            boxOwners = boxesAfter,
            lastClaimedEdge = BoardEdge(EdgeOrientation.VERTICAL, 0, 1),
            lastClaimedBy = p1,
            lastCompletedBoxes = listOf(BoardBox(0, 0)),
            lastMoveGrantedBonusTurn = true,
            moveCount = 4,
            scores = mapOf(p1 to 1, p2 to 0)
        )

        val finishedState = playingAfterBonus.copy(
            phase = DotsAndBoxesPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            scores = mapOf(p1 to 6, p2 to 3),
            standings = listOf(
                PlayerMatchStanding(playerId = p1, totalScore = 6, rank = 1),
                PlayerMatchStanding(playerId = p2, totalScore = 3, rank = 2)
            ),
            finishReason = DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED
        )

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildDotsMatchSnapshot(playingBefore)
            )
        )

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                        onClaimDotsAndBoxesEdge = { edge ->
                            claimedEdge = edge
                            uiState = uiState.copy(liveSnapshot = buildDotsMatchSnapshot(playingAfterBonus))
                        }
                    )
                }
            }
        }

        // Gameplay board is rendered and interactive
        composeRule.onNodeWithTag("dots_and_boxes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("db_turn_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("db_boxes_progress_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("db_score_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("db_board_canvas").assertIsDisplayed()

        // Even under RTL root layout, edge coordinates remain strictly LTR so Canvas and hitboxes match
        val h00Bounds = composeRule.onNodeWithTag("db_edge_h_0_0").getBoundsInRoot()
        val h02Bounds = composeRule.onNodeWithTag("db_edge_h_0_2").getBoundsInRoot()
        assertTrue(h00Bounds.left < h02Bounds.left)
        val v00Bounds = composeRule.onNodeWithTag("db_edge_v_0_0").getBoundsInRoot()
        val v03Bounds = composeRule.onNodeWithTag("db_edge_v_0_3").getBoundsInRoot()
        assertTrue(v00Bounds.left < v03Bounds.left)

        // Tap closing 4th edge V(0,1) -> completes box (0,0), renders full owner name, and displays bonus turn badge!
        composeRule.onNodeWithTag("db_edge_v_0_1").performClick()
        assertEquals(BoardEdge(EdgeOrientation.VERTICAL, 0, 1), claimedEdge)
        composeRule.onNodeWithTag("db_bonus_turn_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("db_box_0_0").assertIsDisplayed()
        composeRule.onNode(
            hasText("سارا محمدی") and hasParent(hasTestTag("db_box_0_0")),
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Transition to MATCH_FINISHED -> ranked results screen -> click return to lobby
        uiState = uiState.copy(liveSnapshot = buildDotsMatchSnapshot(finishedState))
        composeRule.onNodeWithTag("db_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("db_winner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("db_standing_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("db_standing_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("db_return_to_lobby_button").performClick()
        assertTrue(returnedToLobby)
    }

    @Test
    fun dotsAndBoxesGameplay_showsLiveStatusPillWithoutScroll_andSoloResultsShowReplayAndHome() {
        var replayed = false
        var returnedHome = false
        val p1 = PlayerId("p1")
        val pBot = PlayerId("bot-ai-majid")
        val config = DotsAndBoxesConfig(dotsRows = 5, dotsCols = 5)
        val participants = mapOf(
            p1 to GameParticipantSnapshot(p1, "شما", 1L, ParticipantStatus.ACTIVE),
            pBot to GameParticipantSnapshot(pBot, "مجید (ربات)", 2L, ParticipantStatus.ACTIVE)
        )
        val hEmpty = List(5) { List<PlayerId?>(4) { null } }
        val vEmpty = List(4) { List<PlayerId?>(5) { null } }
        val boxesEmpty = List(4) { List<PlayerId?>(4) { null } }

        val activeSolo = DotsAndBoxesMatchState(
            config = config,
            phase = DotsAndBoxesPhase.PLAYING,
            participants = participants,
            turnOrder = listOf(p1, pBot),
            currentTurnPlayerId = p1,
            horizontalEdges = hEmpty,
            verticalEdges = vEmpty,
            boxOwners = boxesEmpty,
            lastClaimedEdge = BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0),
            lastClaimedBy = pBot,
            moveCount = 1,
            scores = mapOf(p1 to 0, pBot to 0)
        )
        val finishedSolo = activeSolo.copy(
            phase = DotsAndBoxesPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            scores = mapOf(p1 to 10, pBot to 6),
            standings = listOf(
                PlayerMatchStanding(p1, 10, 1),
                PlayerMatchStanding(pBot, 6, 2)
            ),
            finishReason = DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED
        )

        var uiState by mutableStateOf(
            SessionScreenUiState(liveSnapshot = buildDotsMatchSnapshot(activeSolo))
        )

        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                        onReturnToLobby = {},
                        onReplaySoloMatch = { replayed = true },
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onLeaveRoomGracefully = { returnedHome = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("dots_and_boxes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("db_score_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("db_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("dab_live_status_pill")
            .assertIsDisplayed()
            .assertTextContains("مجید یک خط کشید", substring = true)

        uiState = uiState.copy(liveSnapshot = buildDotsMatchSnapshot(finishedSolo))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("db_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("db_return_to_lobby_button").assertDoesNotExist()
        composeRule.onNodeWithTag("db_replay_solo_button").assertIsDisplayed().performClick()
        assertTrue(replayed)
        composeRule.onNodeWithTag("db_return_home_button").assertIsDisplayed().performClick()
        assertTrue(returnedHome)
    }

    @Test
    fun dotsAndBoxes_gameDetailSoloDialog_startsMatchWithSelectedGridAndBots() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))
        val dabMeta = registry.catalogGames().first { it.id == DotsAndBoxesConstants.GAME_ID }
        var startedSolo: Pair<Int, DotsAndBoxesConfig>? = null

        composeRule.setContent {
            JamBaziTheme {
                GameDetailScreen(
                    game = dabMeta,
                    onNavigateBack = {},
                    onCreateRoomWithGame = {},
                    onStartSoloDotsAndBoxes = { bots, cfg -> startedSolo = bots to cfg }
                )
            }
        }

        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_solo_bot_button"))
        composeRule.onNodeWithTag("game_detail_solo_bot_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_dots_and_boxes_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_card_3p_chip").performClick()
        composeRule.onNodeWithTag("solo_db_grid_6").performClick()
        composeRule.onNodeWithTag("solo_card_start_button").performClick()
        composeRule.waitForIdle()
        assertEquals(2, startedSolo?.first)
        assertEquals(6, startedSolo?.second?.dotsRows)
    }

    @Test
    fun dotsAndBoxes_lobbyAddBotButton_addsBotToRoom() {
        var addedLobbyBot = false
        val lobbySnapshot = buildLobbySnapshot(
            selectedGameId = DotsAndBoxesConstants.GAME_ID,
            playerCount = 2
        )
        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = lobbySnapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {},
                    onAddBotPlayer = { addedLobbyBot = true }
                )
            }
        }
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_add_bot_button"))
        composeRule.onNodeWithTag("lobby_add_bot_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(addedLobbyBot)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTwoZoneTabletop_rendersBoardHudScoresAndBonusChain() {
        val state = buildSamplePlayingState(playerCount = 4, bonusTurn = true)
        val snapshot = buildDotsMatchSnapshot(state)
        GamePacingConfig.instantForTests = true
        try {
            composeRule.setContent {
                JamBaziTheme(themeMode = AppThemeMode.DARK) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        DotsAndBoxesGameplayScreen(
                            snapshot = snapshot,
                            dbState = state,
                            onClaimEdge = {},
                            onProposeEarlyTermination = {},
                            onCastEarlyTerminationVote = {},
                            onRequestLeaveRoom = {}
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("dots_and_boxes_gameplay_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("db_board_canvas").assertIsDisplayed()
            composeRule.onNodeWithTag("db_boxes_progress_pill").assertIsDisplayed()
            composeRule.onNodeWithTag("db_menu_button").assertIsDisplayed()
            composeRule.onNodeWithTag("db_turn_banner").assertIsDisplayed()
            composeRule.onNodeWithTag("db_bonus_turn_badge").assertIsDisplayed()
            state.turnOrder.forEach { pid ->
                composeRule.onNodeWithTag("db_player_score_${pid.value}").assertIsDisplayed()
            }

            // Two-zone check: board and score strip sit side-by-side horizontally
            val boardBounds = composeRule.onNodeWithTag("db_board_canvas").getUnclippedBoundsInRoot()
            val scoreBounds = composeRule.onNodeWithTag("db_score_strip").getUnclippedBoundsInRoot()
            assertTrue(boardBounds.left.value >= scoreBounds.right.value - 24f || scoreBounds.left.value >= boardBounds.right.value - 24f)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersBoardScoresHudAndStrictLtrCoordinatesWithoutClipping() {
        val state = buildSamplePlayingState(playerCount = 3, bonusTurn = false)
        val snapshot = buildDotsMatchSnapshot(state)
        GamePacingConfig.instantForTests = true
        try {
            composeRule.setContent {
                JamBaziTheme(themeMode = AppThemeMode.LIGHT) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        DotsAndBoxesGameplayScreen(
                            snapshot = snapshot,
                            dbState = state,
                            onClaimEdge = {},
                            onProposeEarlyTermination = {},
                            onCastEarlyTerminationVote = {},
                            onRequestLeaveRoom = {}
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("dots_and_boxes_gameplay_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("db_board_canvas").assertIsDisplayed()
            composeRule.onNodeWithTag("db_boxes_progress_pill").assertIsDisplayed()
            composeRule.onNodeWithTag("db_menu_button").assertIsDisplayed()
            composeRule.onNodeWithTag("db_score_strip").assertIsDisplayed()
            composeRule.onNodeWithTag("db_turn_banner").assertIsDisplayed()

            // Strict LTR geometry preserved on compact portrait under RTL root
            val h00 = composeRule.onNodeWithTag("db_edge_h_0_0").getBoundsInRoot()
            val h02 = composeRule.onNodeWithTag("db_edge_h_0_2").getBoundsInRoot()
            assertTrue(h00.left < h02.left)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryScreen_displaysStandingsAndSideBySideRematchAndExit() {
        val finished = buildSampleFinishedState(playerCount = 4)
        val snapshot = buildDotsMatchSnapshot(finished)
        var rematchTapped = false
        var exitTapped = false
        GamePacingConfig.instantForTests = true
        try {
            composeRule.setContent {
                JamBaziTheme(themeMode = AppThemeMode.DARK) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        DotsAndBoxesResultsScreen(
                            snapshot = snapshot,
                            dbState = finished,
                            onReturnToLobby = { rematchTapped = true },
                            onRequestLeaveRoom = { exitTapped = true }
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("db_results_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("db_winner_card").assertIsDisplayed()
            finished.standings.forEach { s ->
                composeRule.onNodeWithTag("db_standing_${s.playerId.value}").assertIsDisplayed()
            }
            val rematchBounds = composeRule.onNodeWithTag("db_return_to_lobby_button").assertIsDisplayed().getUnclippedBoundsInRoot()
            val exitBounds = composeRule.onNodeWithTag("db_results_exit_button").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertEquals(rematchBounds.top.value, exitBounds.top.value, 6f)

            composeRule.onNodeWithTag("db_return_to_lobby_button").performClick()
            composeRule.onNodeWithTag("db_results_exit_button").performClick()
            assertTrue(rematchTapped)
            assertTrue(exitTapped)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryScreen_displaysStandingsAndSideBySideActions() {
        val finished = buildSampleFinishedState(playerCount = 4)
        val snapshot = buildDotsMatchSnapshot(finished)
        var rematchTapped = false
        var exitTapped = false
        GamePacingConfig.instantForTests = true
        try {
            composeRule.setContent {
                JamBaziTheme(themeMode = AppThemeMode.DARK) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        DotsAndBoxesResultsScreen(
                            snapshot = snapshot,
                            dbState = finished,
                            onReturnToLobby = { rematchTapped = true },
                            onRequestLeaveRoom = { exitTapped = true }
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("db_results_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("db_winner_card").assertIsDisplayed()
            val rematchBounds = composeRule.onNodeWithTag("db_return_to_lobby_button").assertIsDisplayed().getUnclippedBoundsInRoot()
            val exitBounds = composeRule.onNodeWithTag("db_results_exit_button").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertEquals(rematchBounds.top.value, exitBounds.top.value, 6f)

            composeRule.onNodeWithTag("db_return_to_lobby_button").performClick()
            composeRule.onNodeWithTag("db_results_exit_button").performClick()
            assertTrue(rematchTapped)
            assertTrue(exitTapped)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    fun leaveRoomMenu_opensSiblingModalAndConfirmsExit() {
        val state = buildSamplePlayingState(playerCount = 2, bonusTurn = false)
        val snapshot = buildDotsMatchSnapshot(state)
        var leaveConfirmed = false
        GamePacingConfig.instantForTests = true
        try {
            composeRule.setContent {
                JamBaziTheme {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        DotsAndBoxesGameplayScreen(
                            snapshot = snapshot,
                            dbState = state,
                            onClaimEdge = {},
                            onProposeEarlyTermination = {},
                            onCastEarlyTerminationVote = {},
                            onRequestLeaveRoom = { leaveConfirmed = true }
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("db_menu_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("db_leave_room_item").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("db_leave_confirm_button").assertIsDisplayed().performClick()
            assertTrue(leaveConfirmed)
        } finally {
            GamePacingConfig.instantForTests = false
        }
    }

    @Test
    fun phase112_dotsAndBoxesWebpAssetsDecodeWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.bg_dots_architect_desk, opts)
        assertTrue("bg_dots_architect_desk must decode", opts.outWidth > 0 && opts.outHeight > 0)
        val (bgW, bgH) = readWebpDimensions(context, R.drawable.bg_dots_architect_desk)
        assertEquals("bg_dots_architect_desk width", 960, bgW)
        assertEquals("bg_dots_architect_desk height", 540, bgH)

        listOf(
            R.drawable.ic_dab_box_seal,
            R.drawable.ic_dab_combo_spark
        ).forEach { resId ->
            val spriteOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, spriteOpts)
            assertTrue("Sprite $resId must decode", spriteOpts.outWidth > 0 && spriteOpts.outHeight > 0)
            val (w, h) = readWebpDimensions(context, resId)
            assertEquals("Expected sprite width 144", 144, w)
            assertEquals("Expected sprite height 144", 144, h)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun phase112_dotsAndBoxesSettingsQuickPresetAppliesGridAndTimer() {
        var saved: DotsAndBoxesConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DotsAndBoxesSettingsSheet(
                        initialConfig = DotsAndBoxesConfig(dotsRows = 5, dotsCols = 5, turnTimeLimitMs = null),
                        playerCountForValidation = 4,
                        onSave = { saved = it },
                        onDismiss = {}
                    )
                }
            }
        }

        val presetNode = composeRule.onNodeWithTag("db_quick_preset_tourney7")
        presetNode.assertIsDisplayed()
        val bounds = presetNode.getUnclippedBoundsInRoot()
        assertTrue("Expected preset height >= 48dp, got ${bounds.bottom - bounds.top}", (bounds.bottom - bounds.top).value >= 47.5f)
        presetNode.performClick()

        composeRule.onNodeWithTag("dots_and_boxes_settings_list")
            .performScrollToNode(hasTestTag("save_dots_and_boxes_settings_button"))
        composeRule.onNodeWithTag("save_dots_and_boxes_settings_button").performClick()

        assertEquals(7, saved?.dotsRows)
        assertEquals(7, saved?.dotsCols)
        assertEquals(30_000L, saved?.turnTimeLimitMs)
    }

    private fun readWebpDimensions(context: Context, resId: Int): Pair<Int, Int> {
        val header = context.resources.openRawResource(resId).use { it.readNBytes(30) }
        val fourcc = String(header, 12, 4, Charsets.US_ASCII)
        return when (fourcc) {
            "VP8X" -> {
                val w = 1 + ((header[24].toInt() and 0xFF) or ((header[25].toInt() and 0xFF) shl 8) or ((header[26].toInt() and 0xFF) shl 16))
                val h = 1 + ((header[27].toInt() and 0xFF) or ((header[28].toInt() and 0xFF) shl 8) or ((header[29].toInt() and 0xFF) shl 16))
                w to h
            }
            "VP8 " -> {
                val w = ((header[26].toInt() and 0xFF) or ((header[27].toInt() and 0xFF) shl 8)) and 0x3FFF
                val h = ((header[28].toInt() and 0xFF) or ((header[29].toInt() and 0xFF) shl 8)) and 0x3FFF
                w to h
            }
            else -> error("Unsupported WebP chunk $fourcc")
        }
    }

    private fun buildSamplePlayingState(playerCount: Int, bonusTurn: Boolean): DotsAndBoxesMatchState {
        val names = listOf("شما", "سارا", "علی", "نگار", "رضا", "مریم")
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val participants = (0 until playerCount).associate { idx ->
            val pid = PlayerId("p${idx + 1}")
            pid to GameParticipantSnapshot(pid, names[idx], (idx + 1).toLong(), ParticipantStatus.ACTIVE)
        }
        val order = participants.keys.toList()
        val p1 = order.first()
        val hEdges = List(4) { r -> List(3) { c -> if (bonusTurn && (r == 0 || r == 1) && c == 0) p1 else null } }
        val vEdges = List(3) { r -> List(4) { c -> if (bonusTurn && r == 0 && (c == 0 || c == 1)) p1 else null } }
        val boxes = List(3) { r -> List<PlayerId?>(3) { c -> if (bonusTurn && r == 0 && c == 0) p1 else null } }
        return DotsAndBoxesMatchState(
            config = config,
            phase = DotsAndBoxesPhase.PLAYING,
            participants = participants,
            turnOrder = order,
            currentTurnPlayerId = p1,
            horizontalEdges = hEdges,
            verticalEdges = vEdges,
            boxOwners = boxes,
            lastClaimedEdge = if (bonusTurn) BoardEdge(EdgeOrientation.VERTICAL, 0, 1) else null,
            lastClaimedBy = if (bonusTurn) p1 else null,
            lastCompletedBoxes = if (bonusTurn) listOf(BoardBox(0, 0)) else emptyList(),
            lastMoveGrantedBonusTurn = bonusTurn,
            moveCount = if (bonusTurn) 4 else 0,
            scores = order.associateWith { if (bonusTurn && it == p1) 1 else 0 }
        )
    }

    private fun buildSampleFinishedState(playerCount: Int): DotsAndBoxesMatchState {
        val base = buildSamplePlayingState(playerCount = playerCount, bonusTurn = false)
        val scores = base.turnOrder.mapIndexed { idx, pid -> pid to (playerCount - idx) * 2 }.toMap()
        val standings = base.turnOrder.mapIndexed { idx, pid ->
            PlayerMatchStanding(playerId = pid, totalScore = scores[pid] ?: 0, rank = idx + 1)
        }
        return base.copy(
            phase = DotsAndBoxesPhase.MATCH_FINISHED,
            currentTurnPlayerId = null,
            scores = scores,
            standings = standings,
            finishReason = DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED
        )
    }

    private fun buildLobbySnapshot(
        selectedGameId: String,
        playerCount: Int,
        customOptions: Map<String, String> = emptyMap()
    ): LiveSessionUiSnapshot {
        val participants = (1..playerCount).associate { i ->
            val pid = PlayerId("p$i")
            pid to RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId("node-$i"),
                displayName = "بازیکن $i",
                joinOrder = i.toLong(),
                status = ParticipantStatus.ACTIVE,
                isReady = true
            )
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-ui-p8"),
            transportKind = TransportKind.TCP_LAN,
            compactJoinCode = "JB1-test",
            technicalRaftLeaderId = RaftNodeId("node-1"),
            roomState = RoomState(
                roomId = RoomId("room-ui-p8"),
                phase = RoomPhase.LOBBY,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                participants = participants,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 12,
                    minPlayersToStart = 2,
                    customOptions = customOptions
                ),
                readyLockState = ReadyLockState.LOCKED
            )
        )
    }

    private fun buildDotsMatchSnapshot(state: DotsAndBoxesMatchState): LiveSessionUiSnapshot {
        val participants = state.participants.values.associate { p ->
            p.playerId to RoomParticipant(
                playerId = p.playerId,
                nodeId = RaftNodeId("node-${p.playerId.value}"),
                displayName = p.displayName,
                joinOrder = p.joinOrder,
                status = p.status,
                isReady = true
            )
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-p1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "علی",
            roomId = RoomId("room-dots-ui"),
            transportKind = TransportKind.TCP_LAN,
            technicalRaftLeaderId = RaftNodeId("node-p1"),
            roomState = RoomState(
                roomId = RoomId("room-dots-ui"),
                phase = RoomPhase.IN_MATCH,
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                participants = participants,
                settings = LobbySettings(
                    selectedGameId = DotsAndBoxesConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = state.config.toRawConfigMap()
                )
            ),
            activeGameId = DotsAndBoxesConstants.GAME_ID,
            activeDotsAndBoxesState = state
        )
    }
}

private class Phase8FakePreferencesRepository : AppPreferencesRepository {
    private val prefs = MutableStateFlow(AppPreferences(themeMode = AppThemeMode.LIGHT))
    override val preferences: Flow<AppPreferences> = prefs
    override suspend fun setThemeMode(mode: AppThemeMode) {
        prefs.value = prefs.value.copy(themeMode = mode)
    }
    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        prefs.value = prefs.value.copy(soundEffectsEnabled = enabled)
    }
    override suspend fun setHapticsEnabled(enabled: Boolean) {
        prefs.value = prefs.value.copy(hapticsEnabled = enabled)
    }
}

private class Phase8FakeSessionGateway : SessionGateway {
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
        LocalNetworkStatus("192.168.43.1", "ap0", isHotspotLikely = true)
    )
    override val missingPermissionsForSelectedMode = MutableStateFlow<List<String>>(emptyList())
    override val foregroundServiceActive = MutableStateFlow(false)

    override fun setTransportMode(mode: TransportMode) { selectedTransportMode.value = mode }
    override fun refreshCapabilitiesAndNetwork() = Unit
    override suspend fun createRoom(displayName: String, mode: RoomGovernanceMode, settings: LobbySettings, avatarToken: String): Result<ListeningEndpoint> =
        Result.success(ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.43.1"))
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
