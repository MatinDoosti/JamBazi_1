package com.example.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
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
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.codenames.CodenamesConstants
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisDrawnCardChoice
import com.example.game.haftkhabis.HaftKhabisEpochState
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisRoundScoreBreakdown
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HaftKhabisUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysAllSixGames_andNavigatesToHaftKhabisDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = HkFakePreferencesRepository(),
                sessionGateway = HkFakeSessionGateway()
            )
        }

        listOf(
            EsmFamilConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            SpyConstants.GAME_ID,
            CodenamesConstants.GAME_ID,
            UnoConstants.GAME_ID,
            HaftKhabisConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("home_list")
                .performScrollToNode(hasTestTag("game_card_$gameId"))
            composeRule.onNodeWithTag("game_card_$gameId").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("game_card_${HaftKhabisConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("هفت خبیث")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: هفت خبیث").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToHaftKhabis_andSettingsSheetConfiguresModeLimitTimerAndSpecialCards() {
        var savedConfig: HaftKhabisConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    hkConfig = HaftKhabisConfig()
                ),
                showHaftKhabisSettingsSheet = false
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
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showHaftKhabisSettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showHaftKhabisSettingsSheet = false) },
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
                                hkConfig = HaftKhabisConfig()
                            )
                        )
                    },
                    onSaveHaftKhabisConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(
                            showHaftKhabisSettingsSheet = false,
                            liveSnapshot = buildLobbySnapshot(
                                selectedGameId = HaftKhabisConstants.GAME_ID,
                                hkConfig = cfg
                            )
                        )
                    }
                )
            }
        }

        // Switch to Haft Khabis in Lobby
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_select_game_${HaftKhabisConstants.GAME_ID}"))
        composeRule.onNodeWithTag("lobby_select_game_${HaftKhabisConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_haft_khabis_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("open_haft_khabis_settings_button").performClick()
        composeRule.waitForIdle()

        // Configure NEGATIVE_POINTS, 150 limit, 20s timer, toggle Eight extra off, and save
        composeRule.onNodeWithTag("haft_khabis_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("haft_khabis_settings_list")
            .performScrollToNode(hasTestTag("hk_mode_chip_${HaftKhabisMode.NEGATIVE_POINTS.wireCode}"))
        composeRule.onNodeWithTag("hk_mode_chip_${HaftKhabisMode.NEGATIVE_POINTS.wireCode}").performClick()

        composeRule.onNodeWithTag("haft_khabis_settings_list")
            .performScrollToNode(hasTestTag("hk_penalty_limit_chip_150"))
        composeRule.onNodeWithTag("hk_penalty_limit_chip_150").performClick()

        composeRule.onNodeWithTag("haft_khabis_settings_list")
            .performScrollToNode(hasTestTag("hk_timer_chip_20"))
        composeRule.onNodeWithTag("hk_timer_chip_20").performClick()

        composeRule.onNodeWithTag("haft_khabis_settings_list")
            .performScrollToNode(hasTestTag("hk_toggle_eight_extra"))
        composeRule.onNodeWithTag("hk_toggle_eight_extra").performClick()

        composeRule.onNodeWithTag("haft_khabis_settings_list")
            .performScrollToNode(hasTestTag("haft_khabis_settings_save_button"))
        composeRule.onNodeWithTag("haft_khabis_settings_save_button").performClick()
        composeRule.waitForIdle()

        val cfg = requireNotNull(savedConfig)
        assertEquals(HaftKhabisMode.NEGATIVE_POINTS, cfg.mode)
        assertEquals(150, cfg.penaltyLimit)
        assertEquals(20, cfg.turnTimerSeconds)
        assertFalse(cfg.enableEightExtraTurn)
    }

    @Test
    fun gameplayAndResultsUi_coversJackSuitPicker_twoTargetPicker_drawnChoice_singleCardCallAndCatch_andJackMultiplierResults() {
        var playedArgs: Triple<DeckSlotRef, PlayingSuit?, PlayerId?>? = null
        var calledSingle = false
        var caughtPlayer: PlayerId? = null
        var passedAfterDraw = false
        var returnedToLobby = false

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")

        val slotJack = DeckSlotRef(1, 0)
        val slotTwo = DeckSlotRef(1, 1)
        val slotDrawn = DeckSlotRef(1, 18)
        val handEntries = listOf(
            HaftKhabisLocalCardEntry(slotJack, StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.JACK), ByteArray(16) { 1 }),
            HaftKhabisLocalCardEntry(slotTwo, StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.TWO), ByteArray(16) { 2 })
        )

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildHaftKhabisSnapshot(
                    localPlayerId = p1,
                    phase = HaftKhabisPhase.PLAYING,
                    localHand = handEntries,
                    singleCardVulnerableId = p2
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
                    onPlayHaftKhabisCard = { slot, suit, target -> playedArgs = Triple(slot, suit, target) },
                    onPassAfterHaftKhabisDraw = { passedAfterDraw = true },
                    onCallHaftKhabisSingleCard = { calledSingle = true },
                    onCatchForgotHaftKhabisSingleCard = { caughtPlayer = it }
                )
            }
        }

        // 1. Gameplay screen + catch forgot single card + call single card
        composeRule.onNodeWithTag("haft_khabis_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_opponents_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_catch_single_${p2.value}").performClick()
        composeRule.waitForIdle()
        assertEquals(p2, caughtPlayer)

        composeRule.onNodeWithTag("hk_call_single_card_button").performClick()
        composeRule.waitForIdle()
        assertTrue(calledSingle)

        // Tap Jack -> opens suit picker dialog -> choose SPADES
        composeRule.onNodeWithTag("hk_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hk_suit_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_pick_suit_S").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slotJack, PlayingSuit.SPADES, null), playedArgs)

        // Tap 2 -> opens target picker dialog -> choose P3
        composeRule.onNodeWithTag("hk_hand_card_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hk_two_target_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_pick_two_target_${p3.value}").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slotTwo, null, p3), playedArgs)

        // 2. Drawn-card quick-choice bar
        uiState = uiState.copy(
            liveSnapshot = buildHaftKhabisSnapshot(
                localPlayerId = p1,
                phase = HaftKhabisPhase.PLAYING,
                localHand = handEntries + HaftKhabisLocalCardEntry(
                    slotDrawn,
                    StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR),
                    ByteArray(16) { 3 }
                ),
                drawnChoice = HaftKhabisDrawnCardChoice(p1, slotDrawn)
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hk_drawn_choice_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_pass_after_draw_button").performClick()
        composeRule.waitForIdle()
        assertTrue(passedAfterDraw)

        // 3. MATCH_FINISHED results screen with Jack 2x multiplier banner + verified SHA-256 badge
        uiState = uiState.copy(
            liveSnapshot = buildHaftKhabisSnapshot(
                localPlayerId = p1,
                phase = HaftKhabisPhase.MATCH_FINISHED,
                localHand = emptyList()
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("haft_khabis_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("haft_khabis_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_jack_multiplier_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("haft_khabis_reveal_verified_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("haft_khabis_results_list")
            .performScrollToNode(hasTestTag("hk_return_to_lobby_button"))
        composeRule.onNodeWithTag("hk_return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(returnedToLobby)
    }

    private fun buildLobbySnapshot(selectedGameId: String, hkConfig: HaftKhabisConfig): LiveSessionUiSnapshot {
        val participants = (1..3).associate { idx ->
            val pid = PlayerId("p$idx")
            pid to RoomParticipant(pid, RaftNodeId("n$idx"), "بازیکن $idx", idx.toLong(), ParticipantStatus.ACTIVE, true)
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-hk-ui"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-hk-ui@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-hk-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 10,
                    minPlayersToStart = 2,
                    customOptions = hkConfig.toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            verifiedHpkeKeyCount = 3
        )
    }

    private fun buildHaftKhabisSnapshot(
        localPlayerId: PlayerId,
        phase: HaftKhabisPhase,
        localHand: List<HaftKhabisLocalCardEntry>,
        singleCardVulnerableId: PlayerId? = null,
        drawnChoice: HaftKhabisDrawnCardChoice? = null
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val roomParticipants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 3L, ParticipantStatus.ACTIVE, true)
        )
        val epoch = HaftKhabisEpochState(
            deckEpoch = 1,
            slotCommitments = List(52) { ByteArray(32) },
            fullDeckCommitmentHash = ByteArray(32),
            dealerSealedDeckEnvelope = byteArrayOf(1, 2),
            totalSlots = 52,
            nextDrawCursor = 22
        )
        val roundBreakdown = if (phase == HaftKhabisPhase.MATCH_FINISHED) {
            listOf(
                HaftKhabisRoundScoreBreakdown(
                    roundIndex = 1,
                    winnerPlayerId = p1,
                    winningCard = StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.JACK),
                    jackFinishMultiplierApplied = true,
                    opponentPenaltyPoints = mapOf(p2 to 28, p3 to 58),
                    revealedRemainingHands = mapOf(
                        p2 to listOf(
                            StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.ACE),
                            StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.QUEEN)
                        ),
                        p3 to listOf(
                            StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.KING),
                            StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.JACK)
                        )
                    ),
                    finishReasonFa = "تکمیل راند ۱ — پایان با سرباز (امتیاز منفی ۲×)"
                )
            )
        } else emptyList()

        val hkState = HaftKhabisMatchState(
            matchId = "hk-ui-1",
            config = HaftKhabisConfig(
                mode = HaftKhabisMode.NEGATIVE_POINTS,
                penaltyLimit = 50,
                enableStackingSevens = true,
                enableEightExtraTurn = true,
                enableTwoTargetPenalty = true,
                enforceSingleCardCallout = true
            ),
            roundIndex = 1,
            phase = phase,
            seatOrder = listOf(p1, p2, p3),
            activePlayerIds = setOf(p1, p2, p3),
            dealerPlayerId = p1,
            currentEpoch = epoch,
            handCountsByPlayer = mapOf(p1 to localHand.size, p2 to 1, p3 to 4),
            topDiscardCard = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FIVE),
            activeSuit = PlayingSuit.HEARTS,
            currentTurnPlayerId = p1,
            drawnPlayableChoice = drawnChoice,
            singleCardVulnerablePlayerId = singleCardVulnerableId,
            cumulativePenaltyScores = mapOf(
                p1 to 0,
                p2 to if (phase == HaftKhabisPhase.MATCH_FINISHED) 28 else 0,
                p3 to if (phase == HaftKhabisPhase.MATCH_FINISHED) 58 else 0
            ),
            completedRounds = roundBreakdown,
            standings = listOf(
                PlayerMatchStanding(p1, 0, 1),
                PlayerMatchStanding(p2, if (phase == HaftKhabisPhase.MATCH_FINISHED) 28 else 0, if (phase == HaftKhabisPhase.MATCH_FINISHED) 2 else 1),
                PlayerMatchStanding(p3, if (phase == HaftKhabisPhase.MATCH_FINISHED) 58 else 0, if (phase == HaftKhabisPhase.MATCH_FINISHED) 3 else 1)
            )
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-${localPlayerId.value}"),
            localPlayerId = localPlayerId,
            localDisplayName = roomParticipants.getValue(localPlayerId).displayName,
            roomId = RoomId("room-hk-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-hk-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = HaftKhabisConstants.GAME_ID, maxPlayers = 10, minPlayersToStart = 2),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = HaftKhabisConstants.GAME_ID,
            activeHaftKhabisState = hkState,
            localHaftKhabisHand = localHand,
            verifiedHpkeKeyCount = 3,
            currentMonotonicMs = 10_000L
        )
    }

    private class HkFakePreferencesRepository : AppPreferencesRepository {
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

    private class HkFakeSessionGateway : SessionGateway {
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
        override suspend fun createRoom(displayName: String, mode: RoomGovernanceMode, settings: LobbySettings): Result<ListeningEndpoint> =
            Result.success(ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"))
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
}
