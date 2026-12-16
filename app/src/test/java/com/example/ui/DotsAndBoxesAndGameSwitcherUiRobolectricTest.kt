package com.example.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.AppRoot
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
            p1 to GameParticipantSnapshot(p1, "علی", 1L, ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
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

        // Gameplay board is rendered and interactive
        composeRule.onNodeWithTag("dots_and_boxes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("db_turn_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("db_score_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("db_board_canvas").assertIsDisplayed()

        // Tap closing 4th edge V(0,1) -> completes box (0,0) and displays bonus turn badge!
        composeRule.onNodeWithTag("db_edge_v_0_1").performClick()
        assertEquals(BoardEdge(EdgeOrientation.VERTICAL, 0, 1), claimedEdge)
        composeRule.onNodeWithTag("db_bonus_turn_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("db_box_0_0").assertIsDisplayed()

        // Transition to MATCH_FINISHED -> ranked results screen -> click return to lobby
        uiState = uiState.copy(liveSnapshot = buildDotsMatchSnapshot(finishedState))
        composeRule.onNodeWithTag("db_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("db_winner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("db_standing_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("db_standing_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("db_return_to_lobby_button").performClick()
        assertTrue(returnedToLobby)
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
    override suspend fun createRoom(displayName: String, mode: RoomGovernanceMode, settings: LobbySettings): Result<ListeningEndpoint> =
        Result.success(ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.43.1"))
    override suspend fun startDiscovery(): Result<Unit> = Result.success(Unit)
    override suspend fun stopDiscovery() = Unit
    override suspend fun joinDiscoveredRoom(room: DiscoveredRoom, displayName: String): Result<TransportConnectionId> =
        Result.success(TransportConnectionId("fake-1"))
    override suspend fun joinByAddressOrCode(rawInput: String, displayName: String): Result<TransportConnectionId> =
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
