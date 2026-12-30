package com.example.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargEpochState
import com.example.game.chaharbarg.ChaharBargHandScoreBreakdown
import com.example.game.chaharbarg.ChaharBargLastSurEvent
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargMode
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargScorerHandBreakdown
import com.example.game.chaharbarg.ChaharBargSlotCard
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.game.codenames.CodenamesConstants
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConstants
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
import com.example.ui.chaharbarg.ChaharBargGameplayScreen
import com.example.ui.chaharbarg.ChaharBargResultsScreen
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
class ChaharBargUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysAllSevenGames_andNavigatesToChaharBargDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = CbFakePreferencesRepository(),
                sessionGateway = CbFakeSessionGateway()
            )
        }

        listOf(
            EsmFamilConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            SpyConstants.GAME_ID,
            CodenamesConstants.GAME_ID,
            UnoConstants.GAME_ID,
            HaftKhabisConstants.GAME_ID,
            ChaharBargConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("home_list")
                .performScrollToNode(hasTestTag("game_card_$gameId"))
            composeRule.onNodeWithTag("game_card_$gameId").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("game_card_${ChaharBargConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("چهاربرگ / پاسور")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: چهاربرگ / پاسور").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToChaharBarg_andSettingsSheetConfiguresModeTargetTimerAndToggles() {
        var savedConfig: ChaharBargConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    cbConfig = ChaharBargConfig()
                ),
                showChaharBargSettingsSheet = false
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
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showChaharBargSettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showChaharBargSettingsSheet = false) },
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
                                cbConfig = ChaharBargConfig()
                            )
                        )
                    },
                    onSaveChaharBargConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(
                            showChaharBargSettingsSheet = false,
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = ChaharBargConstants.GAME_ID,
                                cbConfig = cfg
                            )
                        )
                    }
                )
            }
        }

        // Switch to Chahar Barg in Lobby
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_select_game_${ChaharBargConstants.GAME_ID}"))
        composeRule.onNodeWithTag("lobby_select_game_${ChaharBargConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_chahar_barg_summary"))
        composeRule.onNodeWithTag("lobby_chahar_barg_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("open_chahar_barg_settings_button"))
        composeRule.onNodeWithTag("open_chahar_barg_settings_button").performClick()
        composeRule.waitForIdle()

        // Configure OPEN_FACE, 104 target, 30s timer, toggle Jack Sur +10 and limitMaxThree
        composeRule.onNodeWithTag("chahar_barg_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("chahar_barg_settings_list")
            .performScrollToNode(hasTestTag("cb_mode_chip_${ChaharBargMode.OPEN_FACE.wireCode}"))
        composeRule.onNodeWithTag("cb_mode_chip_${ChaharBargMode.OPEN_FACE.wireCode}").performClick()

        composeRule.onNodeWithTag("chahar_barg_settings_list")
            .performScrollToNode(hasTestTag("cb_target_score_chip_104"))
        composeRule.onNodeWithTag("cb_target_score_chip_104").performClick()

        composeRule.onNodeWithTag("chahar_barg_settings_list")
            .performScrollToNode(hasTestTag("cb_timer_chip_30"))
        composeRule.onNodeWithTag("cb_timer_chip_30").performClick()

        composeRule.onNodeWithTag("chahar_barg_settings_list")
            .performScrollToNode(hasTestTag("cb_toggle_jack_sur_ten"))
        composeRule.onNodeWithTag("cb_toggle_jack_sur_ten").performClick()

        composeRule.onNodeWithTag("chahar_barg_settings_list")
            .performScrollToNode(hasTestTag("cb_toggle_limit_max_three"))
        composeRule.onNodeWithTag("cb_toggle_limit_max_three").performClick()

        composeRule.onNodeWithTag("chahar_barg_settings_list")
            .performScrollToNode(hasTestTag("chahar_barg_settings_save_button"))
        composeRule.onNodeWithTag("chahar_barg_settings_save_button").performClick()
        composeRule.waitForIdle()

        val cfg = requireNotNull(savedConfig)
        assertEquals(ChaharBargMode.OPEN_FACE, cfg.mode)
        assertEquals(104, cfg.targetWinScore)
        assertEquals(30, cfg.turnTimerSeconds)
        assertTrue(cfg.allowJackSurTenPoints)
        assertTrue(cfg.limitMaxThreeCardsPerCapture)
    }

    @Test
    fun gameplayAndResultsUi_coversRoubazExpose_teamBadges_captureAndDrop_surBadge_andResultsFlow() {
        var exposedRoubazSlot: DeckSlotRef? = null
        var playedPair: Pair<DeckSlotRef, List<DeckSlotRef>>? = null
        var advancedNextHand = false
        var returnedToLobby = false

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val slotHand7 = DeckSlotRef(1, 0)
        val slotHand3 = DeckSlotRef(1, 1)
        val slotTable4A = DeckSlotRef(1, 16)
        val slotTable4B = DeckSlotRef(1, 17)

        val handEntries = listOf(
            ChaharBargLocalCardEntry(slotHand7, StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), ByteArray(16) { 1 }),
            ChaharBargLocalCardEntry(slotHand3, StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.THREE), ByteArray(16) { 2 })
        )
        val tableSlots = listOf(
            ChaharBargSlotCard(slotTable4A, StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.FOUR)),
            ChaharBargSlotCard(slotTable4B, StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.FOUR))
        )

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildChaharBargSnapshot(
                    localPlayerId = p1,
                    phase = ChaharBargPhase.WAVE_ROUBAZ_EXPOSE,
                    localHand = handEntries,
                    tableCards = tableSlots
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
                    onExposeChaharBargRoubazCard = { exposedRoubazSlot = it },
                    onPlayChaharBargCard = { cardSlot, captureSlots -> playedPair = cardSlot to captureSlots },
                    onAdvanceChaharBargAfterHandResults = { advancedNextHand = true }
                )
            }
        }

        // 1. Roubaz Expose phase -> select hand card -> tap cb_confirm_roubaz_button
        composeRule.onNodeWithTag("chahar_barg_gameplay_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("cb_wave_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_${ChaharBargTeamId.TEAM_A.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_${ChaharBargTeamId.TEAM_B.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_roubaz_prompt_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_confirm_roubaz_button").performClick()
        composeRule.waitForIdle()
        assertEquals(slotHand7, exposedRoubazSlot)

        // 2. PLAYING phase -> verify opponent Roubaz badge, Sur celebration badge, capture + drop
        uiState = uiState.copy(
            liveSnapshot = buildChaharBargSnapshot(
                localPlayerId = p1,
                phase = ChaharBargPhase.PLAYING,
                localHand = handEntries,
                tableCards = tableSlots,
                roubazByPlayer = mapOf(
                    p2 to ChaharBargSlotCard(DeckSlotRef(1, 5), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.ACE))
                ),
                lastSurEvent = ChaharBargLastSurEvent(
                    playerId = p1,
                    scorerKey = ChaharBargTeamId.TEAM_A.wireCode,
                    pointsAwarded = 5,
                    isJackSur = false,
                    waveIndex = 1,
                    turnCounter = 3
                )
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cb_wave_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_${p2.value}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_roubaz_badge_${p2.value}", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("cb_sur_celebration_badge").assertIsDisplayed()

        // Tap 7♥ -> multiple valid 4s exist so combo chips appear and drop is disabled!
        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_combo_chips_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_drop_card_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("cb_combo_chip_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_capture_sum_pill").assertTextContains("۱۱ ✓", substring = true)
        composeRule.onNodeWithTag("cb_capture_confirm_button").performClick()
        composeRule.waitForIdle()
        assertEquals(slotHand7 to listOf(slotTable4A), playedPair)

        // Tap 3♣ -> 3 + 4 + 4 = 11 is unique auto-selected capture -> drop MUST stay disabled!
        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_capture_sum_pill").assertTextContains("۱۱ ✓", substring = true)
        composeRule.onNodeWithTag("cb_drop_card_button").assertIsNotEnabled()

        // Non-capturable 2♣ on [4♠, 4♦] -> drop button is enabled and works cleanly
        val slotHand2 = DeckSlotRef(1, 2)
        val nonCaptureHand = listOf(
            ChaharBargLocalCardEntry(slotHand2, StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO), ByteArray(16) { 9 })
        )
        uiState = uiState.copy(
            liveSnapshot = buildChaharBargSnapshot(
                localPlayerId = p1,
                phase = ChaharBargPhase.PLAYING,
                localHand = nonCaptureHand,
                tableCards = tableSlots
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_drop_card_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(slotHand2 to emptyList<DeckSlotRef>(), playedPair)

        // 3. HAND_RESULTS -> tap cb_next_hand_button
        uiState = uiState.copy(
            liveSnapshot = buildChaharBargSnapshot(
                localPlayerId = p1,
                phase = ChaharBargPhase.HAND_RESULTS,
                localHand = emptyList(),
                tableCards = emptyList()
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("post_match_skip_hold_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chahar_barg_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("chahar_barg_winner_banner").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("chahar_barg_verified_badge").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("SHA-256", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("chahar_barg_results_list")
            .performScrollToNode(hasTestTag("cb_breakdown_card_${ChaharBargTeamId.TEAM_A.wireCode}"))
        composeRule.onNodeWithTag("cb_breakdown_card_${ChaharBargTeamId.TEAM_A.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("chahar_barg_results_list")
            .performScrollToNode(hasTestTag("cb_next_hand_button"))
        composeRule.onNodeWithTag("cb_next_hand_button").performClick()
        composeRule.waitForIdle()
        assertTrue(advancedNextHand)

        // 4. MATCH_FINISHED -> tap cb_return_to_lobby_button
        uiState = uiState.copy(
            liveSnapshot = buildChaharBargSnapshot(
                localPlayerId = p1,
                phase = ChaharBargPhase.MATCH_FINISHED,
                localHand = emptyList(),
                tableCards = emptyList()
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chahar_barg_results_list")
            .performScrollToNode(hasTestTag("cb_return_to_lobby_button"))
        composeRule.onNodeWithTag("cb_return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(returnedToLobby)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp")
    fun compactViewport_displaysCarpetTable_comboChips_andFannedHandWithoutClipping() {
        val p1 = PlayerId("p1")
        val slotHand7 = DeckSlotRef(1, 0)
        val slotTable4A = DeckSlotRef(1, 16)
        val slotTable4B = DeckSlotRef(1, 17)
        val handEntries = listOf(
            ChaharBargLocalCardEntry(slotHand7, StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), ByteArray(16) { 1 })
        )
        val tableSlots = listOf(
            ChaharBargSlotCard(slotTable4A, StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.FOUR)),
            ChaharBargSlotCard(slotTable4B, StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.FOUR))
        )
        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildChaharBargSnapshot(
                            localPlayerId = p1,
                            phase = ChaharBargPhase.PLAYING,
                            localHand = handEntries,
                            tableCards = tableSlots
                        )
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
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.onNodeWithTag("cb_table_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_combo_chips_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_capture_confirm_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersAllZonesAndHandInsideViewport() {
        val localId = PlayerId("p1")
        val hand = listOf(
            ChaharBargLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), ByteArray(16) { 1 }),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.FOUR), ByteArray(16) { 2 }),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.ACE), ByteArray(16) { 3 }),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.KING), ByteArray(16) { 4 })
        )
        val table = listOf(
            ChaharBargSlotCard(DeckSlotRef(1, 10), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR)),
            ChaharBargSlotCard(DeckSlotRef(1, 11), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.TWO)),
            ChaharBargSlotCard(DeckSlotRef(1, 12), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.TWO)),
            ChaharBargSlotCard(DeckSlotRef(1, 13), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.EIGHT))
        )
        val snapshot = buildChaharBargSnapshot(
            localPlayerId = localId,
            phase = ChaharBargPhase.PLAYING,
            localHand = hand,
            tableCards = table
        )
        composeRule.setContent {
            JamBaziTheme {
                ChaharBargGameplayScreen(
                    snapshot = snapshot,
                    cbState = snapshot.activeChaharBargState!!,
                    errorFa = null,
                    onExposeRoubazCard = {},
                    onPlayCard = { _, _ -> },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chahar_barg_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_${ChaharBargTeamId.TEAM_A.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_${ChaharBargTeamId.TEAM_B.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_wave_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p3").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p4").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_table_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_table_cards_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_capture_confirm_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersPrimaryTabletopControlsWithoutClipping() {
        val localId = PlayerId("p1")
        val hand = listOf(
            ChaharBargLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), ByteArray(16) { 5 }),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR), ByteArray(16) { 6 }),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.TEN), ByteArray(16) { 7 })
        )
        val table = listOf(
            ChaharBargSlotCard(DeckSlotRef(1, 10), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR)),
            ChaharBargSlotCard(DeckSlotRef(1, 11), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.SEVEN)),
            ChaharBargSlotCard(DeckSlotRef(1, 12), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.ACE))
        )
        val snapshot = buildChaharBargSnapshot(
            localPlayerId = localId,
            phase = ChaharBargPhase.PLAYING,
            localHand = hand,
            tableCards = table
        )
        composeRule.setContent {
            JamBaziTheme {
                ChaharBargGameplayScreen(
                    snapshot = snapshot,
                    cbState = snapshot.activeChaharBargState!!,
                    errorFa = null,
                    onExposeRoubazCard = {},
                    onPlayCard = { _, _ -> },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chahar_barg_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_${ChaharBargTeamId.TEAM_A.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_${ChaharBargTeamId.TEAM_B.wireCode}").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_wave_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p3").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_table_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_table_cards_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_local_hand_row").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_capture_confirm_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryResults_displaysScoresAndSideBySideActions() {
        var replayClicked = 0
        var exitClicked = 0
        val snapshot = buildSoloFinishedChaharBargSnapshot()
        composeRule.setContent {
            JamBaziTheme {
                ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = snapshot.activeChaharBargState!!,
                    onAdvanceNextHand = {},
                    onReturnToLobby = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { exitClicked += 1 },
                    onReplaySoloMatch = { replayClicked += 1 }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chahar_barg_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("chahar_barg_winner_banner").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("cb_return_to_lobby_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("cb_replay_solo_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cb_return_home_button").assertIsDisplayed().performClick()
        assertEquals(1, replayClicked)
        assertEquals(1, exitClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryResults_displaysScoresAndCallbacks() {
        var replayClicked = 0
        var exitClicked = 0
        val snapshot = buildSoloFinishedChaharBargSnapshot()
        composeRule.setContent {
            JamBaziTheme {
                ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = snapshot.activeChaharBargState!!,
                    onAdvanceNextHand = {},
                    onReturnToLobby = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { exitClicked += 1 },
                    onReplaySoloMatch = { replayClicked += 1 }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chahar_barg_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("chahar_barg_winner_banner").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("cb_return_to_lobby_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("cb_replay_solo_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("cb_return_home_button").assertIsDisplayed().performClick()
        assertEquals(1, replayClicked)
        assertEquals(1, exitClicked)
    }

    @Test
    fun phase105_soloPresetsSelectAuthenticModesAndScores() {
        var startedBots: Int? = null
        var startedConfig: ChaharBargConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                com.example.ui.chaharbarg.SoloChaharBargSetupDialog(
                    onStartSoloMatch = { bots, cfg ->
                        startedBots = bots
                        startedConfig = cfg
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("solo_cb_preset_open_face").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("solo_cb_start_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, startedBots)
        assertEquals(ChaharBargMode.OPEN_FACE, startedConfig?.mode)
        assertEquals(64, startedConfig?.targetWinScore)
    }

    private fun buildSoloFinishedChaharBargSnapshot(): LiveSessionUiSnapshot {
        val local = PlayerId("p1")
        val bot = PlayerId("bot-ai-majid")
        val participants = mapOf(
            local to RoomParticipant(local, RaftNodeId("n1"), "علی", 1L, ParticipantStatus.ACTIVE, true),
            bot to RoomParticipant(bot, RaftNodeId("bot-ai-majid"), "مجید (ربات)", 2L, ParticipantStatus.ACTIVE, true)
        )
        val finishedHand = ChaharBargHandScoreBreakdown(
            handIndex = 3,
            isTeamMode = false,
            lastCapturerScorerKey = local.value,
            leftoverTableCardsSwept = listOf(StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.SEVEN)),
            scorerBreakdowns = listOf(
                ChaharBargScorerHandBreakdown(
                    scorerKey = local.value,
                    titleFa = "علی",
                    memberPlayerIds = listOf(local),
                    capturedCount = 31,
                    clubCount = 9,
                    mostClubsPoints = 7,
                    hasTenDiamonds = true,
                    hasTwoClubs = true,
                    aceCount = 3,
                    jackCount = 2,
                    normalSurCount = 1,
                    jackSurCount = 0,
                    handTotalPoints = 21,
                    cumulativeAfterHand = 68
                ),
                ChaharBargScorerHandBreakdown(
                    scorerKey = bot.value,
                    titleFa = "ربات",
                    memberPlayerIds = listOf(bot),
                    capturedCount = 21,
                    clubCount = 4,
                    mostClubsPoints = 0,
                    hasTenDiamonds = false,
                    hasTwoClubs = false,
                    aceCount = 1,
                    jackCount = 2,
                    normalSurCount = 0,
                    jackSurCount = 0,
                    handTotalPoints = 3,
                    cumulativeAfterHand = 44
                )
            ),
            finishReasonFa = "علی با ۶۸ امتیاز برنده شد"
        )
        val cbState = ChaharBargMatchState(
            matchId = "cb-solo-fin",
            config = ChaharBargConfig(
                mode = ChaharBargMode.OPEN_FACE,
                targetWinScore = 62,
                turnTimerSeconds = 30
            ),
            handIndex = 3,
            phase = ChaharBargPhase.MATCH_FINISHED,
            seatOrder = listOf(local, bot),
            activePlayerIds = setOf(local, bot),
            teamAssignmentsByPlayer = emptyMap(),
            dealerPlayerId = local,
            startingPlayerId = local,
            currentEpoch = ChaharBargEpochState(
                deckEpoch = 1,
                slotCommitments = List(52) { ByteArray(32) },
                fullDeckCommitmentHash = ByteArray(32),
                dealerSealedDeckEnvelope = byteArrayOf(1),
                totalSlots = 52,
                nextDrawCursor = 52
            ),
            currentWaveIndex = 3,
            totalWavesInHand = 3,
            handCountsByPlayer = mapOf(local to 0, bot to 0),
            tableCards = emptyList(),
            capturedCardsByScorer = mapOf(
                local.value to listOf(
                    StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.TEN),
                    StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO)
                ),
                bot.value to emptyList()
            ),
            cumulativeScoresByScorer = mapOf(local.value to 68, bot.value to 44),
            completedHands = listOf(finishedHand),
            standings = listOf(
                PlayerMatchStanding(local, 68, 1),
                PlayerMatchStanding(bot, 44, 2)
            ),
            lastActionBannerFa = "پایان مسابقه"
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-local"),
            localPlayerId = local,
            localDisplayName = "علی",
            roomId = RoomId("room-cb-solo"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-cb-solo"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = ChaharBargConstants.GAME_ID, maxPlayers = 2, minPlayersToStart = 2),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = ChaharBargConstants.GAME_ID,
            activeChaharBargState = cbState,
            localChaharBargHand = emptyList(),
            verifiedHpkeKeyCount = 2,
            currentMonotonicMs = 10_000L
        )
    }

    private fun buildLobbySnapshot(selectedGameId: String, cbConfig: ChaharBargConfig): LiveSessionUiSnapshot {
        val participants = (1..4).associate { idx ->
            val pid = PlayerId("p$idx")
            pid to RoomParticipant(pid, RaftNodeId("n$idx"), "بازیکن $idx", idx.toLong(), ParticipantStatus.ACTIVE, true)
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-cb-ui"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-cb-ui@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-cb-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 4,
                    minPlayersToStart = 2,
                    customOptions = cbConfig.toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            verifiedHpkeKeyCount = 4
        )
    }

    private fun buildChaharBargSnapshot(
        localPlayerId: PlayerId,
        phase: ChaharBargPhase,
        localHand: List<ChaharBargLocalCardEntry>,
        tableCards: List<ChaharBargSlotCard>,
        roubazByPlayer: Map<PlayerId, ChaharBargSlotCard> = emptyMap(),
        lastSurEvent: ChaharBargLastSurEvent? = null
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
        val teamMap = mapOf(
            p1 to ChaharBargTeamId.TEAM_A,
            p2 to ChaharBargTeamId.TEAM_B,
            p3 to ChaharBargTeamId.TEAM_A,
            p4 to ChaharBargTeamId.TEAM_B
        )
        val epoch = ChaharBargEpochState(
            deckEpoch = 1,
            slotCommitments = List(52) { ByteArray(32) },
            fullDeckCommitmentHash = ByteArray(32),
            dealerSealedDeckEnvelope = byteArrayOf(1, 2),
            totalSlots = 52,
            nextDrawCursor = 20
        )
        val completed = if (phase == ChaharBargPhase.HAND_RESULTS || phase == ChaharBargPhase.MATCH_FINISHED) {
            listOf(
                ChaharBargHandScoreBreakdown(
                    handIndex = 1,
                    isTeamMode = true,
                    lastCapturerScorerKey = ChaharBargTeamId.TEAM_A.wireCode,
                    leftoverTableCardsSwept = listOf(StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FIVE)),
                    scorerBreakdowns = listOf(
                        ChaharBargScorerHandBreakdown(
                            scorerKey = ChaharBargTeamId.TEAM_A.wireCode,
                            titleFa = ChaharBargTeamId.TEAM_A.titleFa,
                            memberPlayerIds = listOf(p1, p3),
                            capturedCount = 30,
                            clubCount = 8,
                            mostClubsPoints = 7,
                            hasTenDiamonds = true,
                            hasTwoClubs = false,
                            aceCount = 3,
                            jackCount = 2,
                            normalSurCount = 1,
                            jackSurCount = 0,
                            handTotalPoints = 20,
                            cumulativeAfterHand = if (phase == ChaharBargPhase.MATCH_FINISHED) 65 else 20
                        ),
                        ChaharBargScorerHandBreakdown(
                            scorerKey = ChaharBargTeamId.TEAM_B.wireCode,
                            titleFa = ChaharBargTeamId.TEAM_B.titleFa,
                            memberPlayerIds = listOf(p2, p4),
                            capturedCount = 22,
                            clubCount = 5,
                            mostClubsPoints = 0,
                            hasTenDiamonds = false,
                            hasTwoClubs = true,
                            aceCount = 1,
                            jackCount = 2,
                            normalSurCount = 0,
                            jackSurCount = 0,
                            handTotalPoints = 5,
                            cumulativeAfterHand = if (phase == ChaharBargPhase.MATCH_FINISHED) 41 else 5
                        )
                    ),
                    finishReasonFa = "تکمیل دست ۱ — تیم الف با ۶۵ امتیاز پیشتاز است"
                )
            )
        } else emptyList()

        val cbState = ChaharBargMatchState(
            matchId = "cb-ui-1",
            config = ChaharBargConfig(
                mode = ChaharBargMode.OPEN_FACE,
                targetWinScore = 62,
                turnTimerSeconds = 30
            ),
            handIndex = 1,
            phase = phase,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = teamMap,
            dealerPlayerId = p1,
            startingPlayerId = p1,
            currentEpoch = epoch,
            currentWaveIndex = 1,
            totalWavesInHand = 3,
            handCountsByPlayer = mapOf(p1 to localHand.size, p2 to 4, p3 to 4, p4 to 4),
            roubazExposedCardsByPlayer = roubazByPlayer,
            tableCards = tableCards,
            capturedCardsByScorer = mapOf(
                ChaharBargTeamId.TEAM_A.wireCode to emptyList(),
                ChaharBargTeamId.TEAM_B.wireCode to emptyList()
            ),
            normalSurCountsByScorer = mapOf(
                ChaharBargTeamId.TEAM_A.wireCode to if (lastSurEvent != null) 1 else 0,
                ChaharBargTeamId.TEAM_B.wireCode to 0
            ),
            lastSurEvent = lastSurEvent,
            currentTurnPlayerId = p1,
            turnCounter = 3,
            phaseStartedAtLogicalMs = 5_000L,
            turnStartedAtLogicalMs = 5_000L,
            cumulativeScoresByScorer = mapOf(
                ChaharBargTeamId.TEAM_A.wireCode to if (phase == ChaharBargPhase.MATCH_FINISHED) 65 else 20,
                ChaharBargTeamId.TEAM_B.wireCode to if (phase == ChaharBargPhase.MATCH_FINISHED) 41 else 5
            ),
            completedHands = completed,
            standings = listOf(
                PlayerMatchStanding(p1, 65, 1),
                PlayerMatchStanding(p3, 65, 1),
                PlayerMatchStanding(p2, 41, 3),
                PlayerMatchStanding(p4, 41, 3)
            ),
            lastActionBannerFa = "نوبت علی است."
        )

        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-${localPlayerId.value}"),
            localPlayerId = localPlayerId,
            localDisplayName = roomParticipants.getValue(localPlayerId).displayName,
            roomId = RoomId("room-cb-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-cb-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = ChaharBargConstants.GAME_ID, maxPlayers = 4, minPlayersToStart = 2),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = ChaharBargConstants.GAME_ID,
            activeChaharBargState = cbState,
            localChaharBargHand = localHand,
            verifiedHpkeKeyCount = 4,
            currentMonotonicMs = 10_000L
        )
    }

    private class CbFakePreferencesRepository : AppPreferencesRepository {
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

    private class CbFakeSessionGateway : SessionGateway {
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
