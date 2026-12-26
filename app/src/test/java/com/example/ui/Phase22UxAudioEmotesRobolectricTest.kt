package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargEpochState
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargSlotCard
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.core.GameParticipantSnapshot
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
import com.example.session.FloatingTabletopEmote
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.RoomChatMessage
import com.example.session.SessionGateway
import com.example.session.TabletopEmotes
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalNetworkStatus
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionChatAndReactionsSheet
import com.example.ui.session.SessionScreenUiState
import com.example.ui.session.SessionViewModel
import com.example.ui.theme.JamBaziTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase22UxAudioEmotesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sessionViewModel_ignoresEmotePayloadsInUnreadChatCount_andForwardsSendTabletopEmote() {
        val gateway = Phase22FakeSessionGateway()
        val vm = SessionViewModel(gateway)
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")

        val baseSnapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-p22-vm"),
            transportKind = TransportKind.TCP_LAN,
            chatMessages = listOf(
                RoomChatMessage(
                    id = "em-remote-1",
                    senderPlayerId = p2,
                    senderDisplayName = "امیر",
                    senderAvatarToken = "",
                    text = "[EMOTE]:fire",
                    sentAtMonotonicMs = 1_000L,
                    isLocal = false
                )
            )
        )
        gateway.snapshot.value = baseSnapshot
        composeRule.waitForIdle()
        assertEquals(0, vm.uiState.value.unreadChatCount)

        gateway.snapshot.value = baseSnapshot.copy(
            chatMessages = baseSnapshot.chatMessages + RoomChatMessage(
                id = "chat-remote-2",
                senderPlayerId = p2,
                senderDisplayName = "امیر",
                senderAvatarToken = "",
                text = "سلام رفیق!",
                sentAtMonotonicMs = 2_000L,
                isLocal = false
            )
        )
        composeRule.waitForIdle()
        assertEquals(1, vm.uiState.value.unreadChatCount)

        vm.sendTabletopEmote("cool")
        composeRule.waitForIdle()
        assertEquals(listOf("cool"), gateway.sentEmotes)
    }

    @Test
    fun chaharBargLiveSession_quickSettingsAndRulesGuideSheets_openFromHudAndEmitPreferences() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val localHand = listOf(
            ChaharBargLocalCardEntry(
                DeckSlotRef(1, 0),
                StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FIVE),
                ByteArray(16) { 1 }
            ),
            ChaharBargLocalCardEntry(
                DeckSlotRef(1, 1),
                StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.JACK),
                ByteArray(16) { 2 }
            )
        )
        val tableSlots = listOf(
            ChaharBargSlotCard(
                DeckSlotRef(1, 16),
                StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.SIX)
            )
        )
        val participants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "مجید", 2L, ParticipantStatus.ACTIVE, true)
        )
        val cbState = ChaharBargMatchState(
            matchId = "cb-p22",
            config = ChaharBargConfig(allowJackSurTenPoints = true, targetWinScore = 64),
            handIndex = 1,
            phase = ChaharBargPhase.PLAYING,
            seatOrder = listOf(p1, p2),
            activePlayerIds = setOf(p1, p2),
            dealerPlayerId = p1,
            startingPlayerId = p1,
            currentEpoch = ChaharBargEpochState(
                deckEpoch = 1,
                slotCommitments = List(52) { ByteArray(32) },
                fullDeckCommitmentHash = ByteArray(32),
                dealerSealedDeckEnvelope = byteArrayOf(1),
                totalSlots = 52,
                nextDrawCursor = 12
            ),
            currentWaveIndex = 1,
            totalWavesInHand = 6,
            handCountsByPlayer = mapOf(p1 to 2, p2 to 4),
            tableCards = tableSlots,
            currentTurnPlayerId = p1,
            turnCounter = 2,
            lastActionBannerFa = "نوبت شماست"
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-cb-p22"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-cb-p22"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(
                    selectedGameId = "chahar_barg",
                    maxPlayers = 2,
                    minPlayersToStart = 2,
                    customOptions = cbState.config.toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            activeGameId = "chahar_barg",
            activeChaharBargState = cbState,
            localChaharBargHand = localHand,
            currentMonotonicMs = 15_000L
        )

        var selectedSpeed: GameAnimationSpeed? = null
        var soundState: Boolean? = null
        var hapticsState: Boolean? = null
        var animsState: Boolean? = null
        var selectedBack: CardBackStyle? = null
        var selectedTable: ChaharBargTableStyle? = null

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
                        inGamePreferences = InGamePreferencesUiState(),
                        onAnimationSpeedSelected = { selectedSpeed = it },
                        onSoundEffectsToggled = { soundState = it },
                        onHapticsToggled = { hapticsState = it },
                        onTabletopAnimationsToggled = { animsState = it },
                        onCardBackStyleSelected = { selectedBack = it },
                        onChaharBargTableStyleSelected = { selectedTable = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("in_game_settings_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_quick_settings_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("quick_settings_speed_FAST").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_settings_sound_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_settings_haptics_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_settings_animations_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_settings_global_card_back_ROYAL_GOLD").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_settings_table_theme_AUTO").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(GameAnimationSpeed.FAST, selectedSpeed)
        assertEquals(false, soundState)
        assertEquals(false, hapticsState)
        assertEquals(false, animsState)
        assertEquals(CardBackStyle.ROYAL_GOLD, selectedBack)
        assertEquals(ChaharBargTableStyle.EMERALD_CLASSIC, selectedTable)

        composeRule.onNodeWithTag("quick_settings_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_quick_settings_sheet").assertDoesNotExist()

        composeRule.onNodeWithTag("in_game_rules_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_rules_guide_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("راهنمای قوانین و امتیازات چهاربرگ").assertIsDisplayed()
        composeRule.onNodeWithTag("rules_guide_list")
            .performScrollToNode(hasTestTag("guide_card_scoring"))
        composeRule.onNodeWithTag("guide_card_scoring").assertIsDisplayed()
        composeRule.onNodeWithTag("rules_guide_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_rules_guide_sheet").assertDoesNotExist()
    }

    @Test
    fun dotsAndBoxesLiveSession_hidesCardPickersInQuickSettings_andHandlesEmoteStripAndBubble() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val cfg = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val dbParticipants = mapOf(
            p1 to GameParticipantSnapshot(p1, "متین", 1L, ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "مجید", 2L, ParticipantStatus.ACTIVE)
        )
        val dbState = DotsAndBoxesMatchState(
            config = cfg,
            phase = DotsAndBoxesPhase.PLAYING,
            participants = dbParticipants,
            turnOrder = listOf(p1, p2),
            currentTurnPlayerId = p1,
            horizontalEdges = List(cfg.dotsRows) { List<PlayerId?>(cfg.dotsCols - 1) { null } },
            verticalEdges = List(cfg.dotsRows - 1) { List<PlayerId?>(cfg.dotsCols) { null } },
            boxOwners = List(cfg.boxRows) { List<PlayerId?>(cfg.boxCols) { null } },
            moveCount = 0,
            scores = mapOf(p1 to 0, p2 to 0)
        )
        val roomParticipants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "مجید", 2L, ParticipantStatus.ACTIVE, true)
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-db-p22"),
            transportKind = TransportKind.TCP_LAN,
            activeEmotes = listOf(
                FloatingTabletopEmote(
                    id = "em-bot-1",
                    senderPlayerId = p2,
                    senderDisplayName = "مجید",
                    emoteId = "fire",
                    emoji = "🔥",
                    phraseFa = "عجب حرکتی!",
                    receivedAtMonotonicMs = 10_000L
                )
            ),
            roomState = RoomState(
                roomId = RoomId("room-db-p22"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(
                    selectedGameId = DotsAndBoxesConstants.GAME_ID,
                    maxPlayers = 2,
                    minPlayersToStart = 2,
                    customOptions = cfg.toRawConfigMap()
                ),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            activeGameId = DotsAndBoxesConstants.GAME_ID,
            activeDotsAndBoxesState = dbState,
            currentMonotonicMs = 10_500L
        )

        val sentEmotes = mutableListOf<String>()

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
                        onSendEmote = { sentEmotes += it }
                    )
                }
            }
        }

        // Seat-anchored bubble is visible for active remote emote
        composeRule.onNodeWithTag("tabletop_emote_bubble_p2").assertIsDisplayed()

        // Clicking trigger opens floating strip and emits selected emote
        composeRule.onNodeWithTag("tabletop_emote_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tabletop_emote_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("emote_option_fire").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("fire"), sentEmotes)
        composeRule.onNodeWithTag("tabletop_emote_strip").assertDoesNotExist()

        // Dots & Boxes rules sheet works cleanly
        composeRule.onNodeWithTag("in_game_rules_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("راهنمای قوانین نقطه و خط").assertIsDisplayed()
        composeRule.onNodeWithTag("rules_guide_close_button").performClick()
        composeRule.waitForIdle()

        // Quick settings hides card-game pickers for Dots & Boxes
        composeRule.onNodeWithTag("in_game_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_quick_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_settings_card_back_ROYAL_GOLD").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_settings_table_style_EMERALD_CLASSIC").assertDoesNotExist()
    }

    @Test
    fun sessionChatSheet_filtersEmotePrefixedMessagesFromRenderedTranscript() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val emotePayload = requireNotNull(TabletopEmotes.encodeWirePayload("clap"))

        composeRule.setContent {
            JamBaziTheme {
                SessionChatAndReactionsSheet(
                    chatMessages = listOf(
                        RoomChatMessage(
                            id = "m-emote",
                            senderPlayerId = p2,
                            senderDisplayName = "مجید",
                            senderAvatarToken = "",
                            text = emotePayload,
                            sentAtMonotonicMs = 1_000L,
                            isLocal = false
                        ),
                        RoomChatMessage(
                            id = "m-real",
                            senderPlayerId = p2,
                            senderDisplayName = "مجید",
                            senderAvatarToken = "",
                            text = "بریم دست بعدی!",
                            sentAtMonotonicMs = 2_000L,
                            isLocal = false
                        )
                    ),
                    localPlayerId = p1,
                    onSendReaction = {},
                    onSendChatMessage = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("بریم دست بعدی!").assertIsDisplayed()
        composeRule.onNodeWithText(emotePayload).assertDoesNotExist()
    }

    private class Phase22FakeSessionGateway : SessionGateway {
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

        val sentEmotes = mutableListOf<String>()

        override suspend fun sendTabletopEmote(emoteId: String): Result<Unit> {
            sentEmotes += emoteId
            return Result.success(Unit)
        }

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
