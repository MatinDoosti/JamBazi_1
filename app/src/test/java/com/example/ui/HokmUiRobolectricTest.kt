package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.PlayerMatchStanding
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.hokm.HokmEpochState
import com.example.game.hokm.HokmHandBreakdown
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmPlayedCard
import com.example.game.hokm.HokmTeamId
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
import com.example.ui.hokm.SoloHokmSetupDialog
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HokmUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun entry(slot: Int, code: String): HokmLocalCardEntry = HokmLocalCardEntry(
        slotRef = DeckSlotRef(1, slot),
        card = StandardPlayingCard.fromCode(code),
        salt = ByteArray(16) { slot.toByte() }
    )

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
        config: HokmConfig = HokmConfig()
    ): RoomState = RoomState(
        roomId = RoomId("room-hokm-ui"),
        mode = RoomGovernanceMode.PLAYER_HOST,
        humanHostPlayerId = seats.first(),
        phase = phase,
        settings = LobbySettings(
            selectedGameId = HokmConstants.GAME_ID,
            maxPlayers = 4,
            minPlayersToStart = 2,
            customOptions = config.toRawConfigMap()
        ),
        participants = participants,
        readyLockState = if (phase == RoomPhase.LOBBY) ReadyLockState.UNLOCKED else ReadyLockState.LOCKED
    )

    @Test
    fun soloSetupDialog_allowsSelectingModeAndTargetPoints() {
        var startedBots: Int? = null
        var startedConfig: HokmConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SoloHokmSetupDialog(
                        onStartSoloMatch = { bots, cfg ->
                            startedBots = bots
                            startedConfig = cfg
                        },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("solo_hokm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_hokm_3p_chip").performClick()
        composeRule.onNodeWithTag("solo_hokm_target_5").performClick()
        composeRule.onNodeWithTag("solo_hokm_start_button").performClick()
        composeRule.waitForIdle()

        assertEquals(2, startedBots)
        assertEquals(5, startedConfig?.targetMatchPoints)
    }

    @Test
    fun lobbyScreen_rendersHokmSummaryAndBotAdder() {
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
            roomId = RoomId("room-hokm-lobby"),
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
            .performScrollToNode(hasTestTag("lobby_hokm_summary"))
        composeRule.onNodeWithTag("lobby_hokm_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("open_hokm_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_add_bot_button"))
        composeRule.onNodeWithTag("lobby_add_bot_button").assertIsDisplayed().performClick()
        assertTrue(addBotCalled)
    }

    @Test
    fun trumpSelection_rendersPickerForLocalHakem_andDispatchesSelectedSuit() {
        val (seats, participants) = make4PParticipants()
        val p1 = seats[0]
        val local5 = listOf(
            entry(0, "S_A"),
            entry(1, "H_K"),
            entry(2, "H_Q"),
            entry(3, "H_J"),
            entry(4, "C_9")
        )
        val state = HokmMatchState(
            matchId = "hokm-ui-trump",
            config = HokmConfig(),
            handIndex = 1,
            phase = HokmPhase.TRUMP_SELECTION,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            teamAssignmentsByPlayer = mapOf(
                seats[0] to HokmTeamId.TEAM_A,
                seats[1] to HokmTeamId.TEAM_B,
                seats[2] to HokmTeamId.TEAM_A,
                seats[3] to HokmTeamId.TEAM_B
            ),
            hakemPlayerId = p1,
            handCountsByPlayer = seats.associateWith { if (it == p1) 5 else 0 },
            currentTurnPlayerId = p1,
            turnCounter = 1,
            lastActionBannerFa = "۵ کارت اولیه به حاکم داده شد — در حال انتخاب خال حکم..."
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-hokm-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = HokmConstants.GAME_ID,
            activeHokmState = state,
            localHokmHand = local5
        )

        var chosenTrump: PlayingSuit? = null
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
                        onSelectHokmTrump = { chosenTrump = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("hokm_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_trump_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_suit_SPADES").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_suit_HEARTS").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("hokm_suit_DIAMONDS").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_suit_CLUBS").assertIsDisplayed()
        assertEquals(PlayingSuit.HEARTS, chosenTrump)
    }

    @Test
    fun gameplayScreen_keepsLockedHudTrumpArenaStatusEmoteHandVisible_enforcesFollowSuit_andOpensRulesGuide() {
        val (seats, participants) = make4PParticipants()
        val p1 = seats[0]
        val local13 = listOf(
            entry(0, "S_A"),
            entry(1, "S_10"),
            entry(2, "S_4"),
            entry(3, "H_K"), // Legal when Hearts led
            entry(4, "H_7"), // Legal when Hearts led
            entry(5, "C_Q"),
            entry(6, "C_9"),
            entry(7, "C_5"),
            entry(8, "D_A"),
            entry(9, "D_J"),
            entry(10, "D_8"),
            entry(11, "D_4"),
            entry(12, "D_2")
        )
        val state = HokmMatchState(
            matchId = "hokm-ui-play",
            config = HokmConfig(targetMatchPoints = 7),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            teamAssignmentsByPlayer = mapOf(
                seats[0] to HokmTeamId.TEAM_A,
                seats[1] to HokmTeamId.TEAM_B,
                seats[2] to HokmTeamId.TEAM_A,
                seats[3] to HokmTeamId.TEAM_B
            ),
            hakemPlayerId = seats[1],
            trumpSuit = PlayingSuit.SPADES,
            currentEpoch = HokmEpochState(1, emptyList(), byteArrayOf(1), byteArrayOf(2), 52, 52),
            handCountsByPlayer = seats.associateWith { if (it == p1) 13 else 12 },
            currentTrick = listOf(
                HokmPlayedCard(seats[3], DeckSlotRef(1, 20), StandardPlayingCard.fromCode("H_Q"))
            ),
            tricksWonByScorer = mapOf(HokmTeamId.TEAM_A.wireCode to 3, HokmTeamId.TEAM_B.wireCode to 2),
            cumulativeScoresByScorer = mapOf(HokmTeamId.TEAM_A.wireCode to 2, HokmTeamId.TEAM_B.wireCode to 1),
            currentTurnPlayerId = p1,
            turnCounter = 9,
            lastActionBannerFa = "نوبت شماست — خال دل بازی کنید"
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-hokm-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = HokmConstants.GAME_ID,
            activeHokmState = state,
            localHokmHand = local13
        )

        var playedSlot: DeckSlotRef? = null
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
                        inGamePreferences = InGamePreferencesUiState(soundEffectsEnabled = false, hapticsEnabled = false),
                        onPlayHokmCard = { playedSlot = it }
                    )
                }
            }
        }

        // Core locked tabletop elements must all be displayed simultaneously
        composeRule.onNodeWithTag("hokm_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_my_score_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_opp_score_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_trump_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_trick_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("in_game_rules_button").assertIsDisplayed()
        composeRule.onNodeWithTag("in_game_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tabletop_emote_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_local_hand_row").assertIsDisplayed()

        // Non-Heart card S_A (slot 0) is illegal because player holds Hearts -> disabled & click does nothing
        composeRule.onNodeWithTag("hokm_hand_card_1_0").performClick()
        assertNull(playedSlot)

        // Heart card H_K (slot 3) is legal -> click dispatches PlayCard
        composeRule.onNodeWithTag("hokm_hand_card_1_3").performClick()
        assertEquals(DeckSlotRef(1, 3), playedSlot)

        // Opening Rules Guide displays Hokm rules & Kot scoring
        composeRule.onNodeWithTag("in_game_rules_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_rules_guide_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("راهنمای قوانین و امتیازات حکم").assertIsDisplayed()
        composeRule.onNodeWithTag("rules_guide_list")
            .performScrollToNode(hasTestTag("guide_card_scoring"))
        composeRule.onNodeWithTag("guide_card_scoring").assertIsDisplayed()
    }

    @Test
    fun soloMatchOverScreen_showsKotAndReplayAndReturnHomeButtons() {
        val (seats, participants) = make4PParticipants()
        val p1 = seats[0]
        val breakdown = HokmHandBreakdown(
            handIndex = 3,
            isTeamMode = true,
            hakemPlayerId = seats[1],
            trumpSuit = PlayingSuit.HEARTS,
            winningScorerKey = HokmTeamId.TEAM_A.wireCode,
            winningPlayerIds = listOf(seats[0], seats[2]),
            pointsAwarded = 3,
            isKot = false,
            isHakemKot = true,
            isDraw = false,
            tricksByScorer = mapOf(HokmTeamId.TEAM_A.wireCode to 7, HokmTeamId.TEAM_B.wireCode to 0),
            cumulativeAfterHand = mapOf(HokmTeamId.TEAM_A.wireCode to 7, HokmTeamId.TEAM_B.wireCode to 2),
            finishReasonFa = "حاکم‌کُت! (+۳ امتیاز با برد ۷–۰ برابر تیم حاکم)"
        )
        val finishedState = HokmMatchState(
            matchId = "hokm-ui-finished",
            config = HokmConfig(targetMatchPoints = 7),
            handIndex = 3,
            phase = HokmPhase.MATCH_FINISHED,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            teamAssignmentsByPlayer = mapOf(
                seats[0] to HokmTeamId.TEAM_A,
                seats[1] to HokmTeamId.TEAM_B,
                seats[2] to HokmTeamId.TEAM_A,
                seats[3] to HokmTeamId.TEAM_B
            ),
            hakemPlayerId = seats[0],
            trumpSuit = PlayingSuit.HEARTS,
            completedHands = listOf(breakdown),
            standings = listOf(
                PlayerMatchStanding(seats[0], 7, 1),
                PlayerMatchStanding(seats[2], 7, 1),
                PlayerMatchStanding(seats[1], 2, 3),
                PlayerMatchStanding(seats[3], 2, 3)
            )
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-hokm-solo-done"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = HokmConstants.GAME_ID,
            activeHokmState = finishedState
        )

        var replayClicked = false
        var leaveClicked = false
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
                        onLeaveRoomGracefully = { leaveClicked = true },
                        onReplaySoloMatch = { replayClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("hokm_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_kot_badge").assertIsDisplayed()
        composeRule.onNodeWithText("حاکم‌کُت! +۳ امتیاز").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_results_list")
            .performScrollToNode(hasTestTag("hokm_replay_solo_button"))
        composeRule.onNodeWithTag("hokm_replay_solo_button").assertIsDisplayed().performClick()
        assertTrue(replayClicked)

        composeRule.onNodeWithTag("hokm_results_list")
            .performScrollToNode(hasTestTag("hokm_return_home_button"))
        composeRule.onNodeWithTag("hokm_return_home_button").assertIsDisplayed().performClick()
        assertTrue(leaveClicked)
    }

    @Test
    fun rtlTrickCenterArena_keepsPlayedCardsCenteredAroundArenaCenter() {
        val (seats, participants) = make4PParticipants()
        val p0 = seats[0] // BOTTOM (local)
        val p1 = seats[1] // RIGHT
        val p2 = seats[2] // TOP
        val p3 = seats[3] // LEFT

        val state = HokmMatchState(
            matchId = "hokm-rtl-center-test",
            config = HokmConfig(targetMatchPoints = 7),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            teamAssignmentsByPlayer = mapOf(
                p0 to HokmTeamId.TEAM_A,
                p1 to HokmTeamId.TEAM_B,
                p2 to HokmTeamId.TEAM_A,
                p3 to HokmTeamId.TEAM_B
            ),
            hakemPlayerId = p0,
            trumpSuit = PlayingSuit.SPADES,
            currentEpoch = HokmEpochState(1, emptyList(), byteArrayOf(1), byteArrayOf(2), 52, 52),
            handCountsByPlayer = seats.associateWith { 12 },
            currentTrick = listOf(
                HokmPlayedCard(p0, DeckSlotRef(1, 1), StandardPlayingCard.fromCode("H_2")),
                HokmPlayedCard(p1, DeckSlotRef(1, 2), StandardPlayingCard.fromCode("H_5")),
                HokmPlayedCard(p2, DeckSlotRef(1, 3), StandardPlayingCard.fromCode("H_9")),
                HokmPlayedCard(p3, DeckSlotRef(1, 4), StandardPlayingCard.fromCode("H_K"))
            ),
            currentTurnPlayerId = p0,
            turnCounter = 4
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p0,
            localDisplayName = "متین",
            roomId = RoomId("room-hokm-rtl-center"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = HokmConstants.GAME_ID,
            activeHokmState = state,
            localHokmHand = emptyList()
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
                        inGamePreferences = InGamePreferencesUiState(
                            soundEffectsEnabled = false,
                            hapticsEnabled = false,
                            tabletopAnimationsEnabled = false
                        )
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val boxBounds = composeRule.onNodeWithTag("hokm_trick_cards_box").getUnclippedBoundsInRoot()
        val boxCenterX = ((boxBounds.left + boxBounds.right) / 2f).value
        val boxCenterY = ((boxBounds.top + boxBounds.bottom) / 2f).value

        val southBounds = composeRule.onNodeWithTag("hokm_trick_card_${p0.value}").getUnclippedBoundsInRoot()
        val eastBounds = composeRule.onNodeWithTag("hokm_trick_card_${p1.value}").getUnclippedBoundsInRoot()
        val northBounds = composeRule.onNodeWithTag("hokm_trick_card_${p2.value}").getUnclippedBoundsInRoot()
        val westBounds = composeRule.onNodeWithTag("hokm_trick_card_${p3.value}").getUnclippedBoundsInRoot()

        val westCenterX = ((westBounds.left + westBounds.right) / 2f).value
        val eastCenterX = ((eastBounds.left + eastBounds.right) / 2f).value
        val northCenterY = ((northBounds.top + northBounds.bottom) / 2f).value
        val southCenterY = ((southBounds.top + southBounds.bottom) / 2f).value
        val meanCenterX = (southBounds.left.value + southBounds.right.value +
            eastBounds.left.value + eastBounds.right.value +
            northBounds.left.value + northBounds.right.value +
            westBounds.left.value + westBounds.right.value) / 8f
        val meanCenterY = (southBounds.top.value + southBounds.bottom.value +
            eastBounds.top.value + eastBounds.bottom.value +
            northBounds.top.value + northBounds.bottom.value +
            westBounds.top.value + westBounds.bottom.value) / 8f

        assertTrue(
            "West card ($westCenterX) must be left of East card ($eastCenterX)",
            westCenterX < eastCenterX
        )
        assertTrue(
            "North card ($northCenterY) must be above South card ($southCenterY)",
            northCenterY < southCenterY
        )
        assertTrue(
            "Trick cluster mean X ($meanCenterX) must align with box center X ($boxCenterX)",
            abs(meanCenterX - boxCenterX) < 6f
        )
        assertTrue(
            "Trick cluster mean Y ($meanCenterY) must align with box center Y ($boxCenterY)",
            abs(meanCenterY - boxCenterY) < 6f
        )
    }

    private fun buildActivePlayingSnapshot(): Pair<List<PlayerId>, LiveSessionUiSnapshot> {
        val (seats, participants) = make4PParticipants()
        val p1 = seats[0]
        val local13 = listOf(
            entry(0, "S_A"),
            entry(1, "S_10"),
            entry(2, "S_4"),
            entry(3, "H_K"),
            entry(4, "H_7"),
            entry(5, "C_Q"),
            entry(6, "C_9"),
            entry(7, "C_5"),
            entry(8, "D_A"),
            entry(9, "D_J"),
            entry(10, "D_8"),
            entry(11, "D_4"),
            entry(12, "D_2")
        )
        val state = HokmMatchState(
            matchId = "hokm-ui-viewport",
            config = HokmConfig(targetMatchPoints = 7),
            handIndex = 2,
            phase = HokmPhase.PLAYING,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            teamAssignmentsByPlayer = mapOf(
                seats[0] to HokmTeamId.TEAM_A,
                seats[1] to HokmTeamId.TEAM_B,
                seats[2] to HokmTeamId.TEAM_A,
                seats[3] to HokmTeamId.TEAM_B
            ),
            hakemPlayerId = seats[1],
            trumpSuit = PlayingSuit.SPADES,
            currentEpoch = HokmEpochState(1, emptyList(), byteArrayOf(1), byteArrayOf(2), 52, 52),
            handCountsByPlayer = seats.associateWith { if (it == p1) 13 else 12 },
            currentTrick = listOf(
                HokmPlayedCard(seats[3], DeckSlotRef(1, 20), StandardPlayingCard.fromCode("H_Q")),
                HokmPlayedCard(seats[2], DeckSlotRef(1, 21), StandardPlayingCard.fromCode("H_9"))
            ),
            tricksWonByScorer = mapOf(HokmTeamId.TEAM_A.wireCode to 3, HokmTeamId.TEAM_B.wireCode to 2),
            cumulativeScoresByScorer = mapOf(HokmTeamId.TEAM_A.wireCode to 2, HokmTeamId.TEAM_B.wireCode to 1),
            currentTurnPlayerId = p1,
            turnCounter = 9,
            lastActionBannerFa = "نوبت شماست — خال دل بازی کنید"
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-hokm-viewport"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = HokmConstants.GAME_ID,
            activeHokmState = state,
            localHokmHand = local13
        )
        return seats to snapshot
    }

    private fun buildSoloFinishedSnapshot(): LiveSessionUiSnapshot {
        val (seats, participants) = make4PParticipants()
        val p1 = seats[0]
        val breakdown = HokmHandBreakdown(
            handIndex = 3,
            isTeamMode = true,
            hakemPlayerId = seats[1],
            trumpSuit = PlayingSuit.HEARTS,
            winningScorerKey = HokmTeamId.TEAM_A.wireCode,
            winningPlayerIds = listOf(seats[0], seats[2]),
            pointsAwarded = 3,
            isKot = false,
            isHakemKot = true,
            isDraw = false,
            tricksByScorer = mapOf(HokmTeamId.TEAM_A.wireCode to 7, HokmTeamId.TEAM_B.wireCode to 0),
            cumulativeAfterHand = mapOf(HokmTeamId.TEAM_A.wireCode to 7, HokmTeamId.TEAM_B.wireCode to 2),
            finishReasonFa = "حاکم‌کُت! (+۳ امتیاز با برد ۷–۰ برابر تیم حریف)"
        )
        val finishedState = HokmMatchState(
            matchId = "hokm-ui-finished-vp",
            config = HokmConfig(targetMatchPoints = 7),
            handIndex = 3,
            phase = HokmPhase.MATCH_FINISHED,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            teamAssignmentsByPlayer = mapOf(
                seats[0] to HokmTeamId.TEAM_A,
                seats[1] to HokmTeamId.TEAM_B,
                seats[2] to HokmTeamId.TEAM_A,
                seats[3] to HokmTeamId.TEAM_B
            ),
            hakemPlayerId = seats[0],
            trumpSuit = PlayingSuit.HEARTS,
            completedHands = listOf(breakdown),
            standings = listOf(
                PlayerMatchStanding(seats[0], 7, 1),
                PlayerMatchStanding(seats[2], 7, 1),
                PlayerMatchStanding(seats[1], 2, 3),
                PlayerMatchStanding(seats[3], 2, 3)
            )
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-hokm-solo-vp"),
            transportKind = TransportKind.TCP_LAN,
            roomState = baseRoomState(RoomPhase.IN_MATCH, seats, participants),
            activeGameId = HokmConstants.GAME_ID,
            activeHokmState = finishedState
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersAllZonesAndHandInsideViewport() {
        val (_, snapshot) = buildActivePlayingSnapshot()
        var playedSlot: DeckSlotRef? = null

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
                        inGamePreferences = InGamePreferencesUiState(
                            soundEffectsEnabled = false,
                            hapticsEnabled = false,
                            tabletopAnimationsEnabled = false
                        ),
                        onPlayHokmCard = { playedSlot = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onNodeWithTag("hokm_gameplay_screen").getUnclippedBoundsInRoot()
        listOf(
            "hokm_my_score_pill",
            "hokm_opp_score_pill",
            "hokm_trump_badge",
            "hokm_trick_arena",
            "hokm_trick_cards_box",
            "hokm_live_status_pill",
            "in_game_rules_button",
            "in_game_settings_button",
            "tabletop_emote_button",
            "hokm_local_hand_row"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        val handBounds = composeRule.onNodeWithTag("hokm_local_hand_row").getUnclippedBoundsInRoot()
        assertTrue(
            "Bottom hand (${handBounds.bottom}) must stay inside landscape viewport (${rootBounds.bottom})",
            handBounds.bottom.value <= rootBounds.bottom.value + 2f
        )
        composeRule.onNodeWithTag("hokm_hand_card_1_3").performClick()
        assertEquals(DeckSlotRef(1, 3), playedSlot)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersPrimaryTabletopControlsWithoutClipping() {
        val (_, snapshot) = buildActivePlayingSnapshot()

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
                        inGamePreferences = InGamePreferencesUiState(
                            soundEffectsEnabled = false,
                            hapticsEnabled = false,
                            tabletopAnimationsEnabled = false
                        )
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onNodeWithTag("hokm_gameplay_screen").getUnclippedBoundsInRoot()
        listOf(
            "hokm_my_score_pill",
            "hokm_opp_score_pill",
            "hokm_trump_badge",
            "hokm_trick_arena",
            "hokm_trick_cards_box",
            "hokm_live_status_pill",
            "in_game_rules_button",
            "tabletop_emote_button",
            "hokm_local_hand_row"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        val handBounds = composeRule.onNodeWithTag("hokm_local_hand_row").getUnclippedBoundsInRoot()
        assertTrue(
            "Bottom hand (${handBounds.bottom}) must fit inside compact portrait (${rootBounds.bottom})",
            handBounds.bottom.value <= rootBounds.bottom.value + 2f
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryResults_displaysKotScoreAndSideBySideActions() {
        val snapshot = buildSoloFinishedSnapshot()
        var replayClicked = false
        var leaveClicked = false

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
                        onLeaveRoomGracefully = { leaveClicked = true },
                        onReplaySoloMatch = { replayClicked = true },
                        inGamePreferences = InGamePreferencesUiState(
                            soundEffectsEnabled = false,
                            hapticsEnabled = false,
                            tabletopAnimationsEnabled = false
                        )
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hokm_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_kot_badge").assertIsDisplayed()
        composeRule.onNodeWithText("حاکم‌کُت! +۳ امتیاز").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_hand_breakdown_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_replay_solo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_return_home_button").assertIsDisplayed()

        val replayBounds = composeRule.onNodeWithTag("hokm_replay_solo_button").getUnclippedBoundsInRoot()
        val exitBounds = composeRule.onNodeWithTag("hokm_return_home_button").getUnclippedBoundsInRoot()
        val replayMidY = (replayBounds.top.value + replayBounds.bottom.value) / 2f
        val exitMidY = (exitBounds.top.value + exitBounds.bottom.value) / 2f
        assertTrue(
            "Replay and Exit buttons must be side-by-side in landscape (replayMidY=$replayMidY, exitMidY=$exitMidY)",
            abs(replayMidY - exitMidY) < 4f
        )

        composeRule.onNodeWithTag("hokm_replay_solo_button").performClick()
        assertTrue(replayClicked)
        composeRule.onNodeWithTag("hokm_return_home_button").performClick()
        assertTrue(leaveClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryResults_displaysKotScoreAndCallbacks() {
        val snapshot = buildSoloFinishedSnapshot()
        var replayClicked = false
        var leaveClicked = false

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
                        onLeaveRoomGracefully = { leaveClicked = true },
                        onReplaySoloMatch = { replayClicked = true },
                        inGamePreferences = InGamePreferencesUiState(
                            soundEffectsEnabled = false,
                            hapticsEnabled = false,
                            tabletopAnimationsEnabled = false
                        )
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hokm_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_kot_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_hand_breakdown_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hokm_replay_solo_button").assertIsDisplayed().performClick()
        assertTrue(replayClicked)
        composeRule.onNodeWithTag("hokm_return_home_button").assertIsDisplayed().performClick()
        assertTrue(leaveClicked)
    }

    @Test
    fun phase105_soloPresetsAndCardRoomAssetsWorkCleanly() {
        assertTrue(com.example.ui.carddeck.PlayingCardAssetCatalog.emeraldFeltBgDrawableRes != 0)
        assertTrue(com.example.ui.carddeck.PlayingCardAssetCatalog.persianRoyalBackDrawableRes != 0)
        assertTrue(com.example.ui.carddeck.PlayingCardAssetCatalog.hakemCrownDrawableRes != 0)
        assertTrue(com.example.ui.carddeck.PlayingCardAssetCatalog.soorBurstDrawableRes != 0)
        PlayingSuit.entries.forEach { suit ->
            assertTrue(com.example.ui.carddeck.PlayingCardAssetCatalog.suitEmblemDrawableRes(suit) != 0)
        }

        var startedBots: Int? = null
        var startedConfig: HokmConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SoloHokmSetupDialog(
                        onStartSoloMatch = { bots, cfg ->
                            startedBots = bots
                            startedConfig = cfg
                        },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("solo_hokm_preset_quick_3").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("solo_hokm_start_button").performClick()
        composeRule.waitForIdle()
        assertEquals(3, startedBots)
        assertEquals(3, startedConfig?.targetMatchPoints)
    }
}
