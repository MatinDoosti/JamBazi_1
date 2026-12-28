package com.example.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.khafashi.KhafashiActiveRule
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiDifficulty
import com.example.game.khafashi.KhafashiFinishReason
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiMissionCatalog
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiPendingMistake
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiScoringMode
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoConstants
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
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KhafashiUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysAllEightGames_andNavigatesToKhafashiDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = KhFakePreferencesRepository(),
                sessionGateway = KhFakeSessionGateway()
            )
        }

        listOf(
            EsmFamilConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            SpyConstants.GAME_ID,
            CodenamesConstants.GAME_ID,
            UnoConstants.GAME_ID,
            HaftKhabisConstants.GAME_ID,
            ChaharBargConstants.GAME_ID,
            KhafashiConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("home_list")
                .performScrollToNode(hasTestTag("game_card_$gameId"))
            composeRule.onNodeWithTag("game_card_$gameId").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("game_card_${KhafashiConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("خفاشی")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: خفاشی").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToKhafashi_andSettingsSheetConfiguresDifficultyModeTimerAndCustomMissions() {
        var savedConfig: KhafashiConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    khConfig = KhafashiConfig()
                ),
                showKhafashiSettingsSheet = false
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
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showKhafashiSettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showKhafashiSettingsSheet = false) },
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
                        val prev = uiState.liveSnapshot!!
                        uiState = uiState.copy(
                            liveSnapshot = prev.copy(
                                roomState = prev.roomState.copy(
                                    settings = prev.roomState.settings?.copy(selectedGameId = gameId)
                                )
                            )
                        )
                    },
                    onSaveKhafashiConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(showKhafashiSettingsSheet = false)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_select_game_${KhafashiConstants.GAME_ID}"))
        composeRule.onNodeWithTag("lobby_select_game_${KhafashiConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_khafashi_summary"))
        composeRule.onNodeWithTag("lobby_khafashi_summary").assertIsDisplayed()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("open_khafashi_settings_button"))
        composeRule.onNodeWithTag("open_khafashi_settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khafashi_settings_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_difficulty_chip_${KhafashiDifficulty.MARD_AFKAN.wireCode}"))
        composeRule.onNodeWithTag("kh_difficulty_chip_${KhafashiDifficulty.MARD_AFKAN.wireCode}").performClick()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_scoring_chip_${KhafashiScoringMode.FRIENDLY.wireCode}"))
        composeRule.onNodeWithTag("kh_scoring_chip_${KhafashiScoringMode.FRIENDLY.wireCode}").performClick()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_mistake_limit_chip_5"))
        composeRule.onNodeWithTag("kh_mistake_limit_chip_5").performClick()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_timer_chip_5"))
        composeRule.onNodeWithTag("kh_timer_chip_5").performClick()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_custom_mission_input"))
        composeRule.onNodeWithTag("kh_custom_mission_input").performTextInput("با دستت علامت قلب نشان بده")
        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_add_custom_mission_button"))
        composeRule.onNodeWithTag("kh_add_custom_mission_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("kh_custom_mission_item_0"))
        composeRule.onNodeWithTag("kh_custom_mission_item_0").assertIsDisplayed()

        composeRule.onNodeWithTag("khafashi_settings_list")
            .performScrollToNode(hasTestTag("khafashi_settings_save_button"))
        composeRule.onNodeWithTag("khafashi_settings_save_button").performClick()
        composeRule.waitForIdle()

        val saved = requireNotNull(savedConfig)
        assertEquals(KhafashiDifficulty.MARD_AFKAN, saved.difficulty)
        assertEquals(KhafashiScoringMode.FRIENDLY, saved.scoringMode)
        assertEquals(5, saved.mistakeLimit)
        assertEquals(5, saved.turnTimerSeconds)
        assertEquals(listOf("با دستت علامت قلب نشان بده"), saved.customMissions)
    }

    @Test
    fun gameplayScreen_rendersInitialSwapCountingMemoryFlipNewRuleAndMistakeReview() {
        var startedCount = false
        var completedStep: Int? = null
        var mistakeConfirmed = false

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val mission1 = KhafashiMissionCatalog.CATALOG_MISSIONS[0]
        val mission2 = KhafashiMissionCatalog.CATALOG_MISSIONS[1]

        val baseState = buildKhafashiMatchState(
            phase = KhafashiPhase.INITIAL_SWAP_PREVIEW,
            turnPlayer = p1,
            step = 1,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = true),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = true)
            )
        )

        var khState by mutableStateOf(baseState)
        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildInMatchSnapshot(p1, khState)
                    ),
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
                    onLeaveRoomGracefully = {},
                    onStartKhafashiCountingRound = { startedCount = true },
                    onCompleteKhafashiCountStep = { completedStep = it },
                    onConfirmKhafashiMistake = { mistakeConfirmed = true }
                )
            }
        }

        // 1. INITIAL_SWAP_PREVIEW
        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_initial_swap_card"))
        composeRule.onNodeWithTag("kh_initial_swap_card").assertIsDisplayed()
        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_start_counting_button"))
        composeRule.onNodeWithTag("kh_start_counting_button").performClick()
        assertTrue(startedCount)

        // 2. COUNTING with 1 unlocked face-down rule & 1 latest visible mission
        khState = baseState.copy(
            phase = KhafashiPhase.COUNTING,
            currentStep = 7,
            currentTurnPlayerId = p1,
            completedRunsCount = 2,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(7, null, mission1, 1, isInitialSwap = false, isLatestVisibleRule = false),
                KhafashiActiveRule(15, null, mission2, 2, isInitialSwap = false, isLatestVisibleRule = true)
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_step_done_button"))
        composeRule.onNodeWithTag("kh_step_done_button").performClick()
        assertEquals(7, completedStep)

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_latest_rule_card"))
        composeRule.onNodeWithTag("kh_latest_rule_card").assertIsDisplayed()
        composeRule.onNodeWithText("عدد ۱۵ → ${mission2.titleFa}", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_face_down_badge"))
        composeRule.onNodeWithTag("kh_face_down_badge").assertIsDisplayed()
        composeRule.onNodeWithText("۲ قانون قبلی پنهان", substring = true).assertIsDisplayed()

        // 3. MISTAKE_REVIEW reveals exact step rule + expandable referee list
        khState = khState.copy(
            phase = KhafashiPhase.MISTAKE_REVIEW,
            pendingMistake = KhafashiPendingMistake(
                accusedPlayerId = p2,
                reporterPlayerId = p3,
                stepAtMistake = 7,
                reason = KhafashiMistakeReason.PLAYER_ERROR,
                reportedAtLogicalMs = 5_000L
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_expected_rule_box"))
        composeRule.onNodeWithTag("kh_expected_rule_box").assertIsDisplayed()
        composeRule.onNodeWithText(mission1.titleFa, substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_referee_rules_toggle"))
        composeRule.onNodeWithTag("kh_referee_rules_toggle").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_referee_rules_list"))
        composeRule.onNodeWithTag("kh_referee_rules_list").assertIsDisplayed()

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_confirm_mistake_button"))
        composeRule.onNodeWithTag("kh_confirm_mistake_button").performClick()
        assertTrue(mistakeConfirmed)
    }

    @Test
    fun resultsScreen_rendersFriendlySoleLoserAndCompetitiveReturnToLobby() {
        var returnedLobby = false
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val mission1 = KhafashiMissionCatalog.CATALOG_MISSIONS[2]
        val finishedState = buildKhafashiMatchState(
            phase = KhafashiPhase.MATCH_FINISHED,
            turnPlayer = null,
            step = 1,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(9, null, mission1, 1, isInitialSwap = false, isLatestVisibleRule = true)
            )
        ).copy(
            config = KhafashiConfig(scoringMode = KhafashiScoringMode.FRIENDLY, mistakeLimit = 3),
            mistakesByPlayer = mapOf(p1 to 1, p2 to 3),
            soleLoserPlayerId = p2,
            finishReason = KhafashiFinishReason.MISTAKE_LIMIT_REACHED,
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 1, rank = 1),
                PlayerMatchStanding(p2, totalScore = 3, rank = 2)
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildInMatchSnapshot(p1, finishedState)
                    ),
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
                    onReturnToLobby = { returnedLobby = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }

        composeRule.onNodeWithTag("kh_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithText("بازنده این دست: سارا", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("khafashi_results_list")
            .performScrollToNode(hasTestTag("kh_full_rules_archive"))
        composeRule.onNodeWithTag("kh_full_rules_archive").assertIsDisplayed()
        composeRule.onNodeWithText(mission1.titleFa, substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("khafashi_results_list")
            .performScrollToNode(hasTestTag("kh_return_to_lobby_button"))
        composeRule.onNodeWithTag("kh_return_to_lobby_button").performClick()
        assertTrue(returnedLobby)
    }

    @Test
    fun countingConfidentiality_neverLeaksPreviousFaceDownMissionTitles() {
        val p1 = PlayerId("p1")
        val secretEarlierMission = KhafashiMissionCatalog.CATALOG_MISSIONS[0]
        val latestVisibleMission = KhafashiMissionCatalog.CATALOG_MISSIONS[1]
        val state = buildKhafashiMatchState(
            phase = KhafashiPhase.COUNTING,
            turnPlayer = p1,
            step = 11,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(7, null, secretEarlierMission, 1, isInitialSwap = false, isLatestVisibleRule = false),
                KhafashiActiveRule(15, null, latestVisibleMission, 2, isInitialSwap = false, isLatestVisibleRule = true)
            )
        ).copy(completedRunsCount = 2)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = buildInMatchSnapshot(p1, state)),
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
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_latest_rule_card"))
        composeRule.onNodeWithText("عدد ۱۵ → ${latestVisibleMission.titleFa}", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("khafashi_gameplay_list")
            .performScrollToNode(hasTestTag("kh_face_down_badge"))
        composeRule.onNodeWithText("۲ قانون قبلی پنهان", substring = true).assertIsDisplayed()

        // CRITICAL CONFIDENTIALITY: face-down earlier mission title must NOT exist anywhere in UI/semantics
        val leakedNodes = composeRule.onAllNodesWithText(secretEarlierMission.titleFa, substring = true)
            .fetchSemanticsNodes()
        assertTrue("Face-down mission leaked during COUNTING: ${secretEarlierMission.titleFa}", leakedNodes.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeCountingDesk_rendersTwoZoneArenaRulesAndActionsWithValidTouchTargets() {
        val p1 = PlayerId("p1")
        val latestMission = KhafashiMissionCatalog.CATALOG_MISSIONS[1]
        val state = buildKhafashiMatchState(
            phase = KhafashiPhase.COUNTING,
            turnPlayer = p1,
            step = 5,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(15, null, latestMission, 1, isInitialSwap = false, isLatestVisibleRule = true)
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = buildInMatchSnapshot(p1, state)),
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
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kh_step_arena_card").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_latest_rule_card").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_step_done_button").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_report_mistake_button").assertIsDisplayed()

        val doneBounds = composeRule.onNodeWithTag("kh_step_done_button").getUnclippedBoundsInRoot()
        assertTrue("kh_step_done_button clipped in landscape: $doneBounds", doneBounds.bottom <= 391.dp)
        assertTrue("kh_step_done_button height < 48dp: $doneBounds", (doneBounds.bottom - doneBounds.top) >= 47.5.dp)

        assertMinTouchTarget48dp("khafashi_rules_button")
        assertMinTouchTarget48dp("kh_menu_button")

        composeRule.onNodeWithTag("khafashi_rules_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khafashi_rules_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("khafashi_rules_close_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitCounting_rendersMedallionAndPrimaryButtonsWithoutClipping() {
        val p1 = PlayerId("p1")
        val state = buildKhafashiMatchState(
            phase = KhafashiPhase.COUNTING,
            turnPlayer = p1,
            step = 8,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = true),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = true)
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = buildInMatchSnapshot(p1, state)),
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
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kh_current_step_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_step_done_button").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_report_mistake_button").assertIsDisplayed()

        val doneBounds = composeRule.onNodeWithTag("kh_step_done_button").getUnclippedBoundsInRoot()
        assertTrue("kh_step_done_button clipped in 320x470dp: $doneBounds", doneBounds.bottom <= 471.dp)
        assertTrue("kh_step_done_button height < 48dp: $doneBounds", (doneBounds.bottom - doneBounds.top) >= 47.5.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun victoryScreen_landscape_rendersSideBySideRematchAndExitWithoutClipping() {
        verifyVictoryActionsInViewport(maxHeightDp = 391f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun victoryScreen_compactPortrait_rendersSideBySideRematchAndExitWithoutClipping() {
        verifyVictoryActionsInViewport(maxHeightDp = 471f)
    }

    private fun verifyVictoryActionsInViewport(maxHeightDp: Float) {
        var rematchClicked = false
        var leaveConfirmed = false
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val mission1 = KhafashiMissionCatalog.CATALOG_MISSIONS[2]
        val finishedState = buildKhafashiMatchState(
            phase = KhafashiPhase.MATCH_FINISHED,
            turnPlayer = null,
            step = 1,
            activeRules = listOf(
                KhafashiActiveRule(4, 13, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(13, 4, null, 0, isInitialSwap = true, isLatestVisibleRule = false),
                KhafashiActiveRule(9, null, mission1, 1, isInitialSwap = false, isLatestVisibleRule = true)
            )
        ).copy(
            config = KhafashiConfig(scoringMode = KhafashiScoringMode.FRIENDLY, mistakeLimit = 3),
            mistakesByPlayer = mapOf(p1 to 1, p2 to 3),
            soleLoserPlayerId = p2,
            finishReason = KhafashiFinishReason.MISTAKE_LIMIT_REACHED,
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 1, rank = 1),
                PlayerMatchStanding(p2, totalScore = 3, rank = 2)
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = buildInMatchSnapshot(p1, finishedState)),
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
                        onReturnToLobby = { rematchClicked = true },
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onLeaveRoomGracefully = { leaveConfirmed = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kh_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_return_to_lobby_button").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_leave_button").assertIsDisplayed()

        val rematchBounds = composeRule.onNodeWithTag("kh_return_to_lobby_button").getUnclippedBoundsInRoot()
        val leaveBounds = composeRule.onNodeWithTag("kh_leave_button").getUnclippedBoundsInRoot()
        assertTrue("kh_return_to_lobby_button clipped: $rematchBounds", rematchBounds.bottom <= maxHeightDp.dp)
        assertTrue("kh_leave_button clipped: $leaveBounds", leaveBounds.bottom <= maxHeightDp.dp)
        assertTrue("buttons not side-by-side: rematch=$rematchBounds leave=$leaveBounds", kotlin.math.abs(rematchBounds.top.value - leaveBounds.top.value) <= 2f)

        composeRule.onNodeWithTag("kh_return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(rematchClicked)

        composeRule.onNodeWithTag("kh_leave_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khafashi_leave_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("kh_confirm_leave_button").performClick()
        composeRule.waitForIdle()
        assertTrue(leaveConfirmed)
    }

    private fun assertMinTouchTarget48dp(tag: String) {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        val touchBounds = node.touchBoundsInRoot
        val density = composeRule.density.density
        val widthDp = touchBounds.width / density
        val heightDp = touchBounds.height / density
        assertTrue("$tag touch width < 48dp: ${widthDp}dp", widthDp >= 47.5f)
        assertTrue("$tag touch height < 48dp: ${heightDp}dp", heightDp >= 47.5f)
    }

    private fun buildLobbySnapshot(
        selectedGameId: String,
        khConfig: KhafashiConfig
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val participants = linkedMapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 0L, ParticipantStatus.ACTIVE, isReady = false),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 1L, ParticipantStatus.ACTIVE, isReady = false),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 2L, ParticipantStatus.ACTIVE, isReady = false)
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "علی",
            roomId = RoomId("room-ui-kh"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-ui-kh@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-ui-kh"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                humanHostPlayerId = null,
                phase = RoomPhase.LOBBY,
                participants = participants,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = khConfig.toRawConfigMap()
                ),
                readyLockState = ReadyLockState.UNLOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeKhafashiState = null
        )
    }

    private fun buildInMatchSnapshot(
        localPlayerId: PlayerId,
        khState: KhafashiMatchState
    ): LiveSessionUiSnapshot {
        val participants = khState.participants.mapValues { (pid, snap) ->
            RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId("n-${pid.value}"),
                displayName = snap.displayName,
                joinOrder = snap.joinOrder,
                status = snap.status,
                isReady = true
            )
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId(localPlayerId.value),
            localPlayerId = localPlayerId,
            localDisplayName = participants[localPlayerId]?.displayName ?: "علی",
            roomId = RoomId("room-ui-kh"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-ui-kh"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                humanHostPlayerId = null,
                phase = RoomPhase.IN_MATCH,
                participants = participants,
                settings = LobbySettings(
                    selectedGameId = KhafashiConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = khState.config.toRawConfigMap()
                ),
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = KhafashiConstants.GAME_ID,
            activeKhafashiState = khState,
            currentMonotonicMs = 10_000L
        )
    }

    private fun buildKhafashiMatchState(
        phase: KhafashiPhase,
        turnPlayer: PlayerId?,
        step: Int,
        activeRules: List<KhafashiActiveRule>
    ): KhafashiMatchState {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        return KhafashiMatchState(
            matchId = "kh-ui-match-1",
            config = KhafashiConfig(),
            phase = phase,
            participants = linkedMapOf(
                p1 to GameParticipantSnapshot(p1, "علی", 0L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "سارا", 1L, ParticipantStatus.ACTIVE),
                p3 to GameParticipantSnapshot(p3, "رضا", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2, p3),
            currentTurnPlayerId = turnPlayer,
            currentStep = step,
            swapNumberA = 4,
            swapNumberB = 13,
            activeRules = activeRules,
            remainingNumberPool = (1..20).filter { n -> activeRules.none { it.targetNumber == n } },
            remainingMissionPool = KhafashiMissionCatalog.CATALOG_MISSIONS.drop(2),
            mistakesByPlayer = mapOf(p1 to 0, p2 to 1, p3 to 0)
        )
    }
}

private class KhFakePreferencesRepository : AppPreferencesRepository {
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

private class KhFakeSessionGateway : SessionGateway {
    override val snapshot: StateFlow<LiveSessionUiSnapshot?> = MutableStateFlow(null)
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
