package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschFinishReason
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschMoveEvent
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.PawnPosition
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
import com.example.transport.TransportKind
import com.example.ui.mensch.SoloMenschSetupDialog
import com.example.ui.motion.GamePacingConfig
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.JamBaziTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MenschUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        GamePacingConfig.instantForTests = true
    }

    @After
    fun tearDown() {
        GamePacingConfig.instantForTests = false
    }

    private fun make4PParticipants(): Pair<List<PlayerId>, Map<PlayerId, RoomParticipant>> {
        val p1 = PlayerId("p1")
        val p2 = BotPlayerCatalog.catalog[0].playerId
        val p3 = BotPlayerCatalog.catalog[1].playerId
        val p4 = BotPlayerCatalog.catalog[2].playerId
        val seats = listOf(p1, p2, p3, p4)
        val map = linkedMapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n-b1"), "مجید", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n-b2"), "مینا", 3L, ParticipantStatus.ACTIVE, true),
            p4 to RoomParticipant(p4, RaftNodeId("n-b3"), "امیرعلی", 4L, ParticipantStatus.ACTIVE, true)
        )
        return seats to map
    }

    private fun baseRoomState(
        phase: RoomPhase,
        seats: List<PlayerId>,
        participants: Map<PlayerId, RoomParticipant>,
        config: MenschConfig = MenschConfig()
    ): RoomState = RoomState(
        roomId = RoomId("room-mensch-ui"),
        mode = RoomGovernanceMode.PLAYER_HOST,
        humanHostPlayerId = seats.first(),
        phase = phase,
        settings = LobbySettings(
            selectedGameId = MenschConstants.GAME_ID,
            maxPlayers = 4,
            minPlayersToStart = 2,
            customOptions = config.toRawConfigMap()
        ),
        participants = participants,
        readyLockState = if (phase == RoomPhase.LOBBY) ReadyLockState.UNLOCKED else ReadyLockState.LOCKED
    )

    private fun sampleMenschState(
        seats: List<PlayerId>,
        participants: Map<PlayerId, RoomParticipant>,
        phase: MenschPhase = MenschPhase.AWAITING_ROLL,
        currentRoll: Int? = null,
        legalPawnIndices: List<Int> = emptyList(),
        winnerId: PlayerId? = null
    ): MenschMatchState {
        val snaps = participants.mapValues { (pid, rp) ->
            GameParticipantSnapshot(pid, rp.displayName, rp.joinOrder, rp.status)
        }
        val colors = MenschColor.assignColorsForTurnOrder(seats)
        val pawns = seats.associateWith { pid ->
            if (pid == winnerId) {
                listOf(
                    PawnPosition.FinishLane(0),
                    PawnPosition.FinishLane(1),
                    PawnPosition.FinishLane(2),
                    PawnPosition.FinishLane(3)
                )
            } else {
                listOf(
                    PawnPosition.Track(4),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                )
            }
        }
        return MenschMatchState(
            config = MenschConfig(),
            phase = phase,
            participants = snaps,
            turnOrder = seats,
            colorByPlayer = colors,
            pawnsByPlayer = pawns,
            currentTurnPlayerId = if (phase == MenschPhase.MATCH_OVER) null else seats.first(),
            currentRoll = currentRoll,
            legalPawnIndices = legalPawnIndices,
            winnerPlayerId = winnerId,
            standings = seats.mapIndexed { idx, pid ->
                PlayerMatchStanding(pid, totalScore = 100 - idx * 10, rank = idx + 1)
            },
            finishReason = if (phase == MenschPhase.MATCH_OVER) MenschFinishReason.ALL_PAWNS_FINISHED else null
        )
    }

    @Test
    fun soloSetupDialog_selectsPlayersAndRulesAndStartsMatch() {
        var startedBots: Int? = null
        var startedConfig: MenschConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SoloMenschSetupDialog(
                        onStartSoloMatch = { bots, cfg ->
                            startedBots = bots
                            startedConfig = cfg
                        },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("solo_mensch_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_mensch_3p_chip").performClick()
        composeRule.onNodeWithTag("solo_mensch_safe_start_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_mensch_start_button").performClick()
        composeRule.waitForIdle()

        assertEquals(2, startedBots)
        assertTrue(startedConfig?.safeStartSquares == true)
    }

    @Test
    fun lobbyScreen_rendersMenschSummaryAndBotAdder() {
        val p1 = PlayerId("p1")
        val p2 = BotPlayerCatalog.catalog[0].playerId
        val participants = linkedMapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n-b1"), "مجید", 2L, ParticipantStatus.ACTIVE, true)
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-lobby"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.LOBBY, listOf(p1, p2), participants)
        )

        var addBotCalled = false
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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
                        onAddBotPlayer = { addBotCalled = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_mensch_summary"))
        composeRule.onNodeWithTag("lobby_mensch_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_add_bot_button"))
        composeRule.onNodeWithTag("lobby_add_bot_button").assertIsDisplayed().performClick()
        assertTrue(addBotCalled)
    }

    @Test
    fun gameplayScreen_rendersLockedBoardControls_rollsDice_movesPawn_andOpensRulesGuide() {
        val (seats, participants) = make4PParticipants()
        var currentState by mutableStateOf(
            sampleMenschState(seats, participants, phase = MenschPhase.AWAITING_ROLL)
        )
        var rolledCount = 0
        var movedPawnIndex: Int? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val snapshot = LiveSessionUiSnapshot(
                        phase = LiveSessionPhase.ACTIVE,
                        localPeerId = PeerId("p1"),
                        localPlayerId = seats.first(),
                        localDisplayName = "متین",
                        roomId = RoomId("room-mensch-play"),
                        transportKind = TransportKind.TCP_LAN,
                        roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
                        activeGameId = MenschConstants.GAME_ID,
                        activeMenschState = currentState
                    )
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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
                        onRollMenschDice = {
                            rolledCount++
                            currentState = currentState.copy(
                                phase = MenschPhase.AWAITING_MOVE,
                                currentRoll = 6,
                                legalPawnIndices = listOf(0, 1, 2, 3),
                                rollCounter = 1L,
                                turnSequenceNumber = 1L,
                                lastMoveEvent = MenschMoveEvent(
                                    eventSeq = 1L,
                                    actorPlayerId = seats.first(),
                                    rolledValue = 6
                                )
                            )
                        },
                        onMoveMenschPawn = { idx -> movedPawnIndex = idx }
                    )
                }
            }
        }

        // All locked tabletop controls must be simultaneously visible without scrolling
        composeRule.onNodeWithTag("mensch_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_roll_dice_button").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("mensch_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("in_game_rules_button").assertIsDisplayed()
        composeRule.onNodeWithTag("in_game_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tabletop_emote_button").assertIsDisplayed()

        // Tapping Roll Dice updates state to AWAITING_MOVE
        composeRule.onNodeWithTag("mensch_roll_dice_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, rolledCount)

        // Tapping a legal pawn moves it
        composeRule.onNodeWithTag("mensch_pawn_red_0").performClick()
        composeRule.waitForIdle()
        assertEquals(0, movedPawnIndex)

        // Opening rules guide shows Persian Mensch rules
        composeRule.onNodeWithTag("in_game_rules_button").performClick()
        composeRule.onNodeWithTag("in_game_rules_guide_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("rules_guide_list")
            .performScrollToNode(hasText("قوانین کلاسیک منچ ایرانی"))
        composeRule.onNodeWithText("قوانین کلاسیک منچ ایرانی").assertIsDisplayed()
        composeRule.onNodeWithTag("rules_guide_close_button").performClick()
    }

    @Test
    fun resultsScreen_soloMatchOver_displaysReplayAndReturnHomeButtons() {
        val (seats, participants) = make4PParticipants()
        val winnerState = sampleMenschState(
            seats = seats,
            participants = participants,
            phase = MenschPhase.MATCH_OVER,
            winnerId = seats.first()
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats.first(),
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-over"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = winnerState
        )

        var replayClicked = false
        var homeClicked = false
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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
                        onLeaveRoomGracefully = { homeClicked = true },
                        onReplaySoloMatch = { replayClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("mensch_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_winner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_replay_solo_button").assertIsDisplayed().performClick()
        assertTrue(replayClicked)
        composeRule.onNodeWithTag("mensch_return_home_button").assertIsDisplayed().performClick()
        assertTrue(homeClicked)
    }

    @Test
    fun rtlBoard_redYardPawnRemainsOnVisualLeftAndTapMatchesExactPawn() {
        val (seats, participants) = make4PParticipants()
        // Place red pawn 0 in top-left yard and red pawn 1 on visual right side (track index 10 -> near blue yard)
        val state = sampleMenschState(
            seats = seats,
            participants = participants,
            phase = MenschPhase.AWAITING_MOVE,
            currentRoll = 6,
            legalPawnIndices = listOf(0, 1)
        ).let { base ->
            val updatedRedPawns = listOf(
                PawnPosition.HomeBase,
                PawnPosition.Track(10),
                PawnPosition.HomeBase,
                PawnPosition.HomeBase
            )
            base.copy(
                pawnsByPlayer = base.pawnsByPlayer + (seats[0] to updatedRedPawns)
            )
        }
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats[0],
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-rtl-coords"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = state
        )

        var movedPawnIndex: Int? = null
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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
                        onMoveMenschPawn = { idx -> movedPawnIndex = idx }
                    )
                }
            }
        }

        val boardBounds = composeRule.onNodeWithTag("mensch_board_canvas").getUnclippedBoundsInRoot()
        val boardCenterX = (boardBounds.left + boardBounds.right) / 2f

        val redLeftBounds = composeRule.onNodeWithTag("mensch_pawn_red_0").getUnclippedBoundsInRoot()
        val redLeftCenterX = (redLeftBounds.left + redLeftBounds.right) / 2f

        val blueRightBounds = composeRule.onNodeWithTag("mensch_pawn_blue_0").getUnclippedBoundsInRoot()
        val blueRightCenterX = (blueRightBounds.left + blueRightBounds.right) / 2f

        val redTrackRightBounds = composeRule.onNodeWithTag("mensch_pawn_red_1").getUnclippedBoundsInRoot()
        val redTrackRightCenterX = (redTrackRightBounds.left + redTrackRightBounds.right) / 2f

        assertTrue(
            "Red yard pawn ($redLeftCenterX) must stay on visual LEFT of board center ($boardCenterX)",
            redLeftCenterX < boardCenterX
        )
        assertTrue(
            "Blue yard pawn ($blueRightCenterX) must stay on visual RIGHT of board center ($boardCenterX)",
            blueRightCenterX > boardCenterX
        )
        assertTrue(
            "Red pawn on track[10] ($redTrackRightCenterX) must be RIGHT of board center ($boardCenterX)",
            redTrackRightCenterX > boardCenterX
        )

        // Tap visual left pawn directly via coordinates -> must fire pawn 0, NOT pawn 1
        composeRule.onNodeWithTag("mensch_pawn_red_0").performTouchInput {
            click(Offset(center.x, center.y))
        }
        composeRule.waitForIdle()
        assertEquals(0, movedPawnIndex)

        // Tap visual right pawn directly -> must fire pawn 1, NOT pawn 0
        movedPawnIndex = null
        composeRule.onNodeWithTag("mensch_pawn_red_1").performTouchInput {
            click(Offset(center.x, center.y))
        }
        composeRule.waitForIdle()
        assertEquals(1, movedPawnIndex)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersBoardSeatsAndDicePanelInsideViewport() {
        val (seats, participants) = make4PParticipants()
        val state = sampleMenschState(
            seats = seats,
            participants = participants,
            phase = MenschPhase.AWAITING_ROLL,
            currentRoll = 6
        )
        var rollClicked = false
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats.first(),
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-landscape"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = state
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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
                        onRollMenschDice = { rollClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mensch_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_red").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_blue").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_yellow").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_green").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_roll_dice_button").assertIsDisplayed().assertIsEnabled().performClick()
        assertTrue(rollClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersAllPrimaryControlsWithoutClipping() {
        val (seats, participants) = make4PParticipants()
        val state = sampleMenschState(
            seats = seats,
            participants = participants,
            phase = MenschPhase.AWAITING_ROLL,
            currentRoll = 1
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats.first(),
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-compact"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = state
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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

        composeRule.onNodeWithTag("mensch_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_red").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_blue").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_yellow").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_seat_badge_green").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_roll_dice_button").assertIsDisplayed().assertIsEnabled()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDialog_displaysRankingsAndInvokesRematchAndExit() {
        val (seats, participants) = make4PParticipants()
        val winnerState = sampleMenschState(
            seats = seats,
            participants = participants,
            phase = MenschPhase.MATCH_OVER,
            winnerId = seats.first()
        ).copy(
            capturesByPlayer = mapOf(seats[0] to 3, seats[1] to 1)
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats.first(),
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-landscape-win"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = winnerState
        )

        var rematchCalled = false
        var exitCalled = false
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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
                        onLeaveRoomGracefully = { exitCalled = true },
                        onReplaySoloMatch = { rematchCalled = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mensch_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_winner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_standing_${seats[0].value}").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_standing_${seats[3].value}").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_replay_solo_button").assertIsDisplayed().performClick()
        assertTrue(rematchCalled)
        composeRule.onNodeWithTag("mensch_return_home_button").assertIsDisplayed().performClick()
        assertTrue(exitCalled)
    }

    @Test
    fun multiPawnStack_displaysBidiCountBadgeOnSharedSafeTile() {
        val (seats, participants) = make4PParticipants()
        val state = sampleMenschState(
            seats = seats,
            participants = participants,
            phase = MenschPhase.AWAITING_ROLL
        ).let { base ->
            // Place red pawn 0 on global track 0 (stepsFromEntry = 0) and blue pawn 0 on global track 0 (stepsFromEntry = 30)
            base.copy(
                config = MenschConfig(safeStartSquares = true),
                pawnsByPlayer = base.pawnsByPlayer + mapOf(
                    seats[0] to listOf(PawnPosition.Track(0), PawnPosition.HomeBase, PawnPosition.HomeBase, PawnPosition.HomeBase),
                    seats[1] to listOf(PawnPosition.Track(30), PawnPosition.HomeBase, PawnPosition.HomeBase, PawnPosition.HomeBase)
                )
            )
        }
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats[0],
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-stack"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = state
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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

        composeRule.onNodeWithText("\u2066×۲\u2069").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_pawn_red_0").assertIsDisplayed()
        composeRule.onNodeWithTag("mensch_pawn_blue_0").assertIsDisplayed()
    }

    @Test
    fun soloSetupDialog_iranianPresetsToggleFastPartyAndClassicRules() {
        var startedConfig: MenschConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SoloMenschSetupDialog(
                        onStartSoloMatch = { _, cfg -> startedConfig = cfg },
                        onDismiss = {}
                    )
                }
            }
        }

        // Apply Fast Party preset -> enables safeStart, fastStart, bonusRollOnCapture
        composeRule.onNodeWithTag("solo_mensch_preset_fast").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_mensch_start_button").performClick()
        composeRule.waitForIdle()
        assertEquals(true, startedConfig?.safeStartSquares)
        assertEquals(true, startedConfig?.fastStartOnePawnOut)
        assertEquals(true, startedConfig?.bonusRollOnCapture)

        // Apply Classic Iranian preset -> disables those three
        composeRule.onNodeWithTag("solo_mensch_preset_classic").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_mensch_start_button").performClick()
        composeRule.waitForIdle()
        assertEquals(false, startedConfig?.safeStartSquares)
        assertEquals(false, startedConfig?.fastStartOnePawnOut)
        assertEquals(false, startedConfig?.bonusRollOnCapture)
    }

    @Test
    fun settingsSheet_presetsAndCustomRuleSwitchesSaveExpectedConfig() {
        var saved: MenschConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    com.example.ui.mensch.MenschSettingsSheet(
                        initialConfig = MenschConfig.CLASSIC_IRANIAN,
                        playerCountForValidation = 4,
                        onSave = { saved = it },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("mensch_settings_list")
            .performScrollToNode(hasTestTag("mensch_preset_fast"))
        composeRule.onNodeWithTag("mensch_preset_fast").assertIsDisplayed().performClick()

        // Toggle off fastStart manually to verify individual switch works too
        composeRule.onNodeWithTag("mensch_settings_list")
            .performScrollToNode(hasTestTag("mensch_fast_start_switch"))
        composeRule.onNodeWithTag("mensch_fast_start_switch").performClick()

        composeRule.onNodeWithTag("mensch_settings_list")
            .performScrollToNode(hasTestTag("mensch_settings_save_button"))
        composeRule.onNodeWithTag("mensch_settings_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(true, saved?.safeStartSquares)
        assertEquals(false, saved?.fastStartOnePawnOut)
        assertEquals(true, saved?.bonusRollOnCapture)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortrait_menuButtonMeetsMin48dpTouchTarget() {
        val (seats, participants) = make4PParticipants()
        val state = sampleMenschState(seats, participants, phase = MenschPhase.AWAITING_ROLL, currentRoll = 1)
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = seats.first(),
            localDisplayName = "متین",
            roomId = RoomId("room-mensch-touch"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = MenschConstants.GAME_ID,
            activeMenschState = state
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snapshot),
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

        val bounds = composeRule.onNodeWithTag("mensch_menu_button").getUnclippedBoundsInRoot()
        assertTrue("Menu width ${bounds.right - bounds.left} must be >= 48.dp", (bounds.right - bounds.left).value >= 48f)
        assertTrue("Menu height ${bounds.bottom - bounds.top} must be >= 48.dp", (bounds.bottom - bounds.top).value >= 48f)
    }
}

