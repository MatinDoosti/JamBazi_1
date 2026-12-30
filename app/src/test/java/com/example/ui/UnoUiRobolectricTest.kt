package com.example.ui

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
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
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.codenames.CodenamesConstants
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoDeckEpochState
import com.example.game.uno.UnoDrawnPlayableChoice
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.game.uno.UnoRoundScoreBreakdown
import com.example.game.uno.UnoWildDrawFourChallengeState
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
import com.example.ui.uno.UnoGameplayScreen
import com.example.ui.uno.UnoResultsScreen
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
class UnoUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase106_allArenaDrawableAssetsResolveAndDecode() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val drawables = listOf(
            com.example.R.drawable.bg_uno_arena_table,
            com.example.R.drawable.card_back_uno_arena,
            com.example.R.drawable.ic_uno_reverse_ring,
            com.example.R.drawable.ic_uno_skip_shield,
            com.example.R.drawable.ic_uno_wild_prism,
            com.example.R.drawable.ic_uno_penalty_burst,
            com.example.R.drawable.ic_uno_callout_megaphone
        )
        drawables.forEach { resId ->
            assertTrue("Expected valid drawable id", resId != 0)
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
            assertTrue("Expected decoded bitmap for $resId", bmp != null && bmp.width > 0 && bmp.height > 0)
        }
    }

    @Test
    fun phase106_unoIranianPresetsApplyExpectedConfigAndSummaryChips() {
        var saved: UnoConfig? = null
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.uno.UnoSettingsSheet(
                    initialConfig = UnoConfig(mode = UnoMode.CLASSIC, targetWinScore = 250),
                    playerCountForValidation = 4,
                    onSave = { saved = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("uno_settings_list")
            .performScrollToNode(hasTestTag("uno_iranian_presets_card"))
        composeRule.onNodeWithTag("uno_preset_party_hot").performClick()
        composeRule.onNodeWithTag("uno_settings_list")
            .performScrollToNode(hasTestTag("uno_settings_save_button"))
        composeRule.onNodeWithTag("uno_settings_save_button").performClick()
        composeRule.waitForIdle()

        val result = saved!!
        assertEquals(UnoMode.PARTY_STACKING, result.mode)
        assertTrue(result.allowStackPlus2)
        assertTrue(result.allowStackPlus4OnPlus2)
        assertTrue(result.allowStackSkip)
        assertTrue(result.enableSevenZeroRule)

        val chips = com.example.domain.model.SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = UnoConstants.GAME_ID,
            rawEntries = result.toRawConfigMap()
        )
        assertTrue("Expected stacking chip in $chips", chips.contains("انباشت"))
        assertTrue("Expected 7-0 chip in $chips", chips.contains("۷-۰"))
    }

    @Test
    fun phase106_unoGameplayRendersCleanlyOnCompactPortraitAndLandscape() {
        val snap = buildUnoMatchSnapshot(
            localPlayerId = PlayerId("p1"),
            phase = UnoPhase.PLAYING,
            localHand = listOf(
                UnoLocalCardEntry(DeckSlotRef(1, 0), UnoCard(UnoCardColor.RED, UnoCardValue.FIVE), ByteArray(16) { 1 }),
                UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.BLUE, UnoCardValue.REVERSE), ByteArray(16) { 2 })
            )
        )
        val portraitMode = mutableStateOf(true)
        composeRule.setContent {
            JamBaziTheme(themeMode = AppThemeMode.DARK) {
                val mod = if (portraitMode.value) {
                    androidx.compose.ui.Modifier.size(320.dp, 470.dp)
                } else {
                    androidx.compose.ui.Modifier.size(844.dp, 390.dp)
                }
                androidx.compose.foundation.layout.Box(modifier = mod) {
                    UnoGameplayScreen(
                        snapshot = snap,
                        unoState = snap.activeUnoState!!,
                        errorFa = null,
                        onChooseOpeningWildColor = {},
                        onPlayCard = { _, _, _ -> },
                        onDrawCard = {},
                        onPlayDrawnCard = { _, _ -> },
                        onPassAfterDraw = {},
                        onAcceptPenalty = {},
                        onCallUno = {},
                        onCatchForgotUno = {},
                        onChallengeWildDrawFour = {},
                        onDeclineWildDrawFourChallenge = {},
                        onChooseColorRouletteColor = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_discard_pile_card").assertIsDisplayed()

        composeRule.runOnIdle { portraitMode.value = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_discard_pile_card").assertIsDisplayed()
    }

    @Test
    fun homeScreen_displaysAllFiveGames_andNavigatesToUnoDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = UnoFakePreferencesRepository(),
                sessionGateway = UnoFakeSessionGateway()
            )
        }

        listOf(
            EsmFamilConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            SpyConstants.GAME_ID,
            CodenamesConstants.GAME_ID,
            UnoConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("home_list")
                .performScrollToNode(hasTestTag("game_card_$gameId"))
            composeRule.onNodeWithTag("game_card_$gameId").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("game_card_${UnoConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("اونو")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: اونو").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToUno_andSettingsSheetConfiguresPartySevenZeroTimerAndTargetScore() {
        var savedConfig: UnoConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    unoConfig = UnoConfig()
                ),
                showUnoSettingsSheet = false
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
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showUnoSettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showUnoSettingsSheet = false) },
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
                                unoConfig = UnoConfig()
                            )
                        )
                    },
                    onSaveUnoConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(
                            showUnoSettingsSheet = false,
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = UnoConstants.GAME_ID,
                                unoConfig = cfg
                            )
                        )
                    }
                )
            }
        }

        // Switch to UNO in Lobby
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_select_game_${UnoConstants.GAME_ID}"))
        composeRule.onNodeWithTag("lobby_select_game_${UnoConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_uno_summary"))
        composeRule.onNodeWithTag("lobby_uno_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("open_uno_settings_button"))
        composeRule.onNodeWithTag("open_uno_settings_button").performClick()
        composeRule.waitForIdle()

        // Configure target score 500, 20s timer, 7-0 rule and save
        composeRule.onNodeWithTag("uno_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_settings_list")
            .performScrollToNode(hasTestTag("uno_target_score_chip_500"))
        composeRule.onNodeWithTag("uno_target_score_chip_500").performClick()
        composeRule.onNodeWithTag("uno_settings_list")
            .performScrollToNode(hasTestTag("uno_timer_chip_20"))
        composeRule.onNodeWithTag("uno_timer_chip_20").performClick()
        composeRule.onNodeWithTag("uno_settings_list")
            .performScrollToNode(hasTestTag("uno_toggle_seven_zero"))
        composeRule.onNodeWithTag("uno_toggle_seven_zero").performClick()
        composeRule.onNodeWithTag("uno_settings_list")
            .performScrollToNode(hasTestTag("uno_settings_save_button"))
        composeRule.onNodeWithTag("uno_settings_save_button").performClick()
        composeRule.waitForIdle()

        val cfg = requireNotNull(savedConfig)
        assertEquals(UnoMode.PARTY_STACKING, cfg.mode)
        assertEquals(500, cfg.targetWinScore)
        assertEquals(20, cfg.turnTimerSeconds)
        assertTrue(cfg.enableSevenZeroRule)
    }

    @Test
    fun unoGameplayAndResultsUi_coversPlayableHand_wildColorPicker_sevenSwap_wd4Challenge_callAndCatch_andResults() {
        var playedArgs: Triple<DeckSlotRef, UnoCardColor?, PlayerId?>? = null
        var calledUno = false
        var caughtPlayer: PlayerId? = null
        var challengedWd4 = false
        var passedAfterDraw = false
        var returnedToLobby = false

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")

        val slotWild = DeckSlotRef(1, 0)
        val slotSeven = DeckSlotRef(1, 1)
        val slotDrawn = DeckSlotRef(1, 20)
        val handEntries = listOf(
            UnoLocalCardEntry(slotWild, UnoCard(UnoCardColor.WILD, UnoCardValue.WILD), ByteArray(16) { 1 }),
            UnoLocalCardEntry(slotSeven, UnoCard(UnoCardColor.RED, UnoCardValue.SEVEN), ByteArray(16) { 2 })
        )

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildUnoMatchSnapshot(
                    localPlayerId = p1,
                    phase = UnoPhase.PLAYING,
                    localHand = handEntries,
                    unoVulnerableId = p2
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
                    onPlayUnoCard = { slot, color, target -> playedArgs = Triple(slot, color, target) },
                    onPassAfterUnoDraw = { passedAfterDraw = true },
                    onCallUno = { calledUno = true },
                    onCatchForgotUno = { caughtPlayer = it },
                    onChallengeWildDrawFour = { challengedWd4 = true }
                )
            }
        }

        // 1. Gameplay screen: Opponents strip + Catch Forgot UNO + Call UNO FAB + no HPKE jargon
        composeRule.onNodeWithTag("uno_gameplay_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("uno_opponents_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_catch_button_${p2.value}").performClick()
        composeRule.waitForIdle()
        assertEquals(p2, caughtPlayer)

        composeRule.onNodeWithTag("uno_call_uno_button").performClick()
        composeRule.waitForIdle()
        assertTrue(calledUno)

        // Two-step tap on Wild card -> 1st tap selects/lifts -> 2nd tap opens 4-color dialog -> pick BLUE
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_selected_card_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wild_color_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_wild_color_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wild_color_B").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slotWild, UnoCardColor.BLUE, null), playedArgs)

        // Two-step tap on 7 card -> 1st tap selects -> tap uno_play_selected_button -> opens swap target dialog -> pick P3
        composeRule.onNodeWithTag("uno_hand_card_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_seven_swap_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("uno_play_selected_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_seven_swap_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_swap_target_${p3.value}").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slotSeven, null, p3), playedArgs)

        // 1b. Two unplayable cards -> Tek Kart FAB MUST remain hidden!
        uiState = uiState.copy(
            liveSnapshot = buildUnoMatchSnapshot(
                localPlayerId = p1,
                phase = UnoPhase.PLAYING,
                localHand = listOf(
                    UnoLocalCardEntry(DeckSlotRef(1, 20), UnoCard(UnoCardColor.BLUE, UnoCardValue.TWO), ByteArray(16) { 5 }),
                    UnoLocalCardEntry(DeckSlotRef(1, 21), UnoCard(UnoCardColor.GREEN, UnoCardValue.NINE), ByteArray(16) { 6 })
                )
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_call_uno_button").assertDoesNotExist()

        // 2. Drawn-card choice bar (hides Tek Kart FAB)
        uiState = uiState.copy(
            liveSnapshot = buildUnoMatchSnapshot(
                localPlayerId = p1,
                phase = UnoPhase.PLAYING,
                localHand = handEntries + UnoLocalCardEntry(slotDrawn, UnoCard(UnoCardColor.RED, UnoCardValue.NINE), ByteArray(16) { 3 }),
                drawnChoice = UnoDrawnPlayableChoice(p1, slotDrawn)
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_drawn_choice_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_call_uno_button").assertDoesNotExist()
        composeRule.onNodeWithTag("uno_pass_after_draw_button").performClick()
        composeRule.waitForIdle()
        assertTrue(passedAfterDraw)

        // 3. WD4 Challenge Dialog
        uiState = uiState.copy(
            liveSnapshot = buildUnoMatchSnapshot(
                localPlayerId = p1,
                phase = UnoPhase.PLAYING,
                localHand = handEntries,
                pendingDrawCount = 4,
                wd4Challenge = UnoWildDrawFourChallengeState(
                    challengeSeq = 1,
                    offenderPlayerId = p3,
                    challengerPlayerId = p1,
                    priorActiveColor = UnoCardColor.RED,
                    offenderHandSlotsAtPlay = listOf(DeckSlotRef(1, 8))
                )
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_pending_penalty_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wd4_challenge_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wd4_challenge_button").performClick()
        composeRule.waitForIdle()
        assertTrue(challengedWd4)

        // 4. MATCH_FINISHED results screen without SHA-256/HPKE badge clutter
        uiState = uiState.copy(
            liveSnapshot = buildUnoMatchSnapshot(
                localPlayerId = p1,
                phase = UnoPhase.MATCH_FINISHED,
                localHand = emptyList()
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("post_match_skip_hold_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_winner_banner").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("uno_reveal_verified_badge").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("SHA-256", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("uno_results_list")
            .performScrollToNode(hasTestTag("uno_return_to_lobby_button"))
        composeRule.onNodeWithTag("uno_return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(returnedToLobby)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp")
    fun compactViewport_wd4ChallengeDialog_rendersAllThreeStackedButtonsWithoutClipping() {
        var declined = false
        val p1 = PlayerId("p1")
        val p3 = PlayerId("p3")
        val handEntries = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 0), UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_DRAW_FOUR), ByteArray(16) { 1 }),
            UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.RED, UnoCardValue.SEVEN), ByteArray(16) { 2 })
        )
        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildUnoMatchSnapshot(
                            localPlayerId = p1,
                            phase = UnoPhase.PLAYING,
                            localHand = handEntries,
                            pendingDrawCount = 4,
                            wd4Challenge = UnoWildDrawFourChallengeState(
                                challengeSeq = 1,
                                offenderPlayerId = p3,
                                challengerPlayerId = p1,
                                priorActiveColor = UnoCardColor.RED,
                                offenderHandSlotsAtPlay = listOf(DeckSlotRef(1, 8))
                            )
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
                    onLeaveRoomGracefully = {},
                    onDeclineWildDrawFourChallenge = { declined = true }
                )
            }
        }
        composeRule.onNodeWithTag("uno_wd4_challenge_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wd4_challenge_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wd4_dismiss_to_stack_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wd4_decline_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(declined)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersAllZonesPenaltyAndWildWheel() {
        var chosenColor: UnoCardColor? = null
        val p1 = PlayerId("p1")
        val slotWild = DeckSlotRef(1, 0)
        val slotSeven = DeckSlotRef(1, 1)
        val handEntries = listOf(
            UnoLocalCardEntry(slotWild, UnoCard(UnoCardColor.WILD, UnoCardValue.WILD), ByteArray(16) { 1 }),
            UnoLocalCardEntry(slotSeven, UnoCard(UnoCardColor.RED, UnoCardValue.SEVEN), ByteArray(16) { 2 })
        )
        var pendingDraw by mutableStateOf(2)

        composeRule.setContent {
            JamBaziTheme {
                val snapshot = buildUnoMatchSnapshot(
                    localPlayerId = p1,
                    phase = UnoPhase.PLAYING,
                    localHand = handEntries,
                    pendingDrawCount = pendingDraw
                )
                UnoGameplayScreen(
                    snapshot = snapshot,
                    unoState = requireNotNull(snapshot.activeUnoState),
                    errorFa = null,
                    onChooseOpeningWildColor = {},
                    onPlayCard = { _, color, _ -> chosenColor = color },
                    onDrawCard = {},
                    onPlayDrawnCard = { _, _ -> },
                    onPassAfterDraw = {},
                    onAcceptPenalty = {},
                    onCallUno = {},
                    onCatchForgotUno = {},
                    onChallengeWildDrawFour = {},
                    onDeclineWildDrawFourChallenge = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }

        composeRule.onNodeWithTag("uno_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_opponents_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_center_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_active_color_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_pending_penalty_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_pending_penalty_stack_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_direction_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_draw_pile_button").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_discard_pile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_hand_card_0").assertIsDisplayed()

        pendingDraw = 0
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_call_uno_button").assertIsDisplayed()

        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("uno_wild_color_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wild_color_B").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(UnoCardColor.BLUE, chosenColor)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersPrimaryControlsPenaltyAndWildWheel() {
        var chosenColor: UnoCardColor? = null
        val p1 = PlayerId("p1")
        val slotWild = DeckSlotRef(1, 0)
        val slotSeven = DeckSlotRef(1, 1)
        val handEntries = listOf(
            UnoLocalCardEntry(slotWild, UnoCard(UnoCardColor.WILD, UnoCardValue.WILD), ByteArray(16) { 1 }),
            UnoLocalCardEntry(slotSeven, UnoCard(UnoCardColor.RED, UnoCardValue.SEVEN), ByteArray(16) { 2 })
        )
        var pendingDraw by mutableStateOf(2)

        composeRule.setContent {
            JamBaziTheme {
                val snapshot = buildUnoMatchSnapshot(
                    localPlayerId = p1,
                    phase = UnoPhase.PLAYING,
                    localHand = handEntries,
                    pendingDrawCount = pendingDraw
                )
                UnoGameplayScreen(
                    snapshot = snapshot,
                    unoState = requireNotNull(snapshot.activeUnoState),
                    errorFa = null,
                    onChooseOpeningWildColor = {},
                    onPlayCard = { _, color, _ -> chosenColor = color },
                    onDrawCard = {},
                    onPlayDrawnCard = { _, _ -> },
                    onPassAfterDraw = {},
                    onAcceptPenalty = {},
                    onCallUno = {},
                    onCatchForgotUno = {},
                    onChallengeWildDrawFour = {},
                    onDeclineWildDrawFourChallenge = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }

        composeRule.onNodeWithTag("uno_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_opponents_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_center_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_active_color_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_pending_penalty_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_pending_penalty_stack_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_direction_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_draw_pile_button").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_discard_pile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_hand_card_0").assertIsDisplayed()

        pendingDraw = 0
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_call_uno_button").assertIsDisplayed()

        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("uno_wild_color_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wild_color_B").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(UnoCardColor.BLUE, chosenColor)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryResults_displaysStandingsAndSideBySideActions() {
        var replayed = false
        var returnedHome = false
        val p1 = PlayerId("p1")
        val snapshot = buildUnoMatchSnapshot(
            localPlayerId = p1,
            phase = UnoPhase.MATCH_FINISHED,
            localHand = emptyList(),
            soloAiMode = true
        )

        composeRule.setContent {
            JamBaziTheme {
                UnoResultsScreen(
                    snapshot = snapshot,
                    unoState = requireNotNull(snapshot.activeUnoState),
                    onAdvanceNextRound = {},
                    onReturnToLobby = {},
                    onReplaySoloMatch = { replayed = true },
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { returnedHome = true }
                )
            }
        }

        composeRule.onNodeWithTag("uno_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_replay_solo_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(replayed)

        composeRule.onNodeWithTag("uno_return_home_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(returnedHome)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryResults_displaysStandingsAndCallbacks() {
        var replayed = false
        var returnedHome = false
        val p1 = PlayerId("p1")
        val snapshot = buildUnoMatchSnapshot(
            localPlayerId = p1,
            phase = UnoPhase.MATCH_FINISHED,
            localHand = emptyList(),
            soloAiMode = true
        )

        composeRule.setContent {
            JamBaziTheme {
                UnoResultsScreen(
                    snapshot = snapshot,
                    unoState = requireNotNull(snapshot.activeUnoState),
                    onAdvanceNextRound = {},
                    onReturnToLobby = {},
                    onReplaySoloMatch = { replayed = true },
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { returnedHome = true }
                )
            }
        }

        composeRule.onNodeWithTag("uno_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_replay_solo_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(replayed)

        composeRule.onNodeWithTag("uno_return_home_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(returnedHome)
    }

    private fun buildLobbySnapshot(selectedGameId: String, unoConfig: UnoConfig): LiveSessionUiSnapshot {
        val participants = (1..3).associate { idx ->
            val pid = PlayerId("p$idx")
            pid to RoomParticipant(pid, RaftNodeId("n$idx"), "بازیکن $idx", idx.toLong(), ParticipantStatus.ACTIVE, true)
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-uno-ui"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-uno-ui@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-uno-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 10,
                    minPlayersToStart = 2,
                    customOptions = unoConfig.toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            verifiedHpkeKeyCount = 3
        )
    }

    private fun buildUnoMatchSnapshot(
        localPlayerId: PlayerId,
        phase: UnoPhase,
        localHand: List<UnoLocalCardEntry>,
        unoVulnerableId: PlayerId? = null,
        drawnChoice: UnoDrawnPlayableChoice? = null,
        pendingDrawCount: Int = 0,
        wd4Challenge: UnoWildDrawFourChallengeState? = null,
        soloAiMode: Boolean = false
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = if (soloAiMode) PlayerId("${BotPlayerCatalog.BOT_PLAYER_PREFIX}sara") else PlayerId("p2")
        val p3 = if (soloAiMode) PlayerId("${BotPlayerCatalog.BOT_PLAYER_PREFIX}majid") else PlayerId("p3")
        val roomParticipants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 3L, ParticipantStatus.ACTIVE, true)
        )
        val epoch = UnoDeckEpochState(
            deckEpoch = 1,
            slotCommitments = List(108) { ByteArray(32) },
            fullDeckCommitmentHash = ByteArray(32),
            dealerSealedDeckEnvelope = byteArrayOf(1, 2),
            totalSlots = 108,
            nextDrawCursor = 22
        )
        val roundBreakdown = if (phase == UnoPhase.MATCH_FINISHED) {
            listOf(
                UnoRoundScoreBreakdown(
                    roundIndex = 1,
                    winnerPlayerId = p1,
                    pointsAwarded = 85,
                    opponentRemainingPoints = mapOf(p2 to 45, p3 to 40),
                    revealedRemainingHands = mapOf(
                        p2 to listOf(UnoCard(UnoCardColor.RED, UnoCardValue.SKIP), UnoCard(UnoCardColor.BLUE, UnoCardValue.FIVE)),
                        p3 to listOf(UnoCard(UnoCardColor.GREEN, UnoCardValue.DRAW_TWO))
                    ),
                    finishReasonFa = "تکمیل راند ۱ با تخلیه کامل دست برنده"
                )
            )
        } else emptyList()

        val unoState = UnoMatchState(
            matchId = "uno-ui-1",
            config = UnoConfig(
                mode = UnoMode.PARTY_STACKING,
                enableSevenZeroRule = true,
                enforceUnoCallout = true,
                allowWildDrawFourChallenge = true,
                targetWinScore = 100
            ),
            roundIndex = 1,
            phase = phase,
            seatOrder = listOf(p1, p2, p3),
            activePlayerIds = setOf(p1, p2, p3),
            dealerPlayerId = p1,
            currentEpoch = epoch,
            handCountsByPlayer = mapOf(p1 to localHand.size, p2 to 1, p3 to 4),
            topDiscardCard = UnoCard(UnoCardColor.RED, UnoCardValue.FIVE),
            activeColor = UnoCardColor.RED,
            currentTurnPlayerId = p1,
            pendingDrawCount = pendingDrawCount,
            drawnPlayableChoice = drawnChoice,
            pendingWildDrawFourChallenge = wd4Challenge,
            unoVulnerablePlayerId = unoVulnerableId,
            cumulativeScores = mapOf(p1 to if (phase == UnoPhase.MATCH_FINISHED) 85 else 0, p2 to 0, p3 to 0),
            completedRounds = roundBreakdown,
            standings = listOf(
                PlayerMatchStanding(p1, if (phase == UnoPhase.MATCH_FINISHED) 85 else 0, 1),
                PlayerMatchStanding(p2, 0, 2),
                PlayerMatchStanding(p3, 0, 2)
            )
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-${localPlayerId.value}"),
            localPlayerId = localPlayerId,
            localDisplayName = roomParticipants.getValue(localPlayerId).displayName,
            roomId = RoomId("room-uno-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-uno-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = UnoConstants.GAME_ID, maxPlayers = 10, minPlayersToStart = 2),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = UnoConstants.GAME_ID,
            activeUnoState = unoState,
            localUnoHand = localHand,
            verifiedHpkeKeyCount = 3,
            currentMonotonicMs = 10_000L
        )
    }

    private class UnoFakePreferencesRepository : AppPreferencesRepository {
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

    private class UnoFakeSessionGateway : SessionGateway {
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
