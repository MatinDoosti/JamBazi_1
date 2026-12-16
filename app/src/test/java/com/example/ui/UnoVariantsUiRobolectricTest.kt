package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.game.carddeck.DeckSlotRef
import com.example.game.core.PlayerMatchStanding
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoDeckEpochState
import com.example.game.uno.UnoFlipSide
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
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
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnoVariantsUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun unoSettingsSheet_supportsAllFiveModes_noMercyLimit_andHidesPartyTogglesForVariants() {
        var saved: UnoConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(UnoConfig()),
                showUnoSettingsSheet = true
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
                    onSaveUnoConfig = { saved = it }
                )
            }
        }

        composeRule.onNodeWithTag("uno_settings_sheet").assertIsDisplayed()
        UnoMode.entries.forEach { mode ->
            composeRule.onNodeWithTag("uno_mode_chip_${mode.wireCode}").assertIsDisplayed()
        }

        // Select ALL_WILD -> hides Mercy limit and party rule toggles
        composeRule.onNodeWithTag("uno_mode_chip_${UnoMode.ALL_WILD.wireCode}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_mercy_limit_card").assertDoesNotExist()
        composeRule.onNodeWithTag("uno_toggle_seven_zero").assertDoesNotExist()

        // Select NO_MERCY -> shows Mercy limit selector -> pick 20 -> save
        composeRule.onNodeWithTag("uno_mode_chip_${UnoMode.NO_MERCY.wireCode}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_settings_list").performScrollToNode(hasTestTag("uno_mercy_limit_card"))
        composeRule.onNodeWithTag("uno_mercy_limit_card").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_mercy_chip_20").performClick()
        composeRule.onNodeWithTag("uno_settings_list").performScrollToNode(hasTestTag("uno_settings_save_button"))
        composeRule.onNodeWithTag("uno_settings_save_button").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(saved)
        assertEquals(UnoMode.NO_MERCY, result.mode)
        assertEquals(20, result.mercyHandLimit)
    }

    @Test
    fun unoFlipDarkSide_showsDarkSideBadge_andDarkColorPickerOnly() {
        var played: Triple<DeckSlotRef, UnoCardColor?, PlayerId?>? = null
        val p1 = PlayerId("p1")
        val slot0 = DeckSlotRef(1, 0)
        val hand = listOf(
            UnoLocalCardEntry(
                slotRef = slot0,
                card = UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_DRAW_COLOR),
                salt = ByteArray(16) { 1 },
                oppositeSideCard = UnoCard(UnoCardColor.RED, UnoCardValue.FIVE),
                rawSlotCode = "FLIP|R_5|W_WDC"
            )
        )
        val snapshot = buildMatchSnapshot(
            localId = p1,
            config = UnoConfig(mode = UnoMode.FLIP),
            localHand = hand,
            activeFlipSide = UnoFlipSide.DARK,
            topCard = UnoCard(UnoCardColor.PINK, UnoCardValue.FOUR),
            activeColor = UnoCardColor.PINK
        )

        composeRule.setContent {
            JamBaziTheme {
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
                    onPlayUnoCard = { s, c, t -> played = Triple(s, c, t) }
                )
            }
        }

        composeRule.onNodeWithTag("uno_flip_side_badge").assertIsDisplayed().assertTextContains("سمت تاریک")
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_wild_color_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_wild_color_R").assertDoesNotExist()
        UnoCardColor.DARK_COLORS.forEach { color ->
            composeRule.onNodeWithTag("uno_wild_color_${color.wireCode}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("uno_wild_color_T").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slot0, UnoCardColor.TEAL, null), played)
    }

    @Test
    fun unoNoMercyUi_showsEliminatedBadge_triggersDiscardAll_andShowsRouletteColorPicker() {
        var discardAllSlot: DeckSlotRef? = null
        var rouletteChosen: UnoCardColor? = null
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val slotDall = DeckSlotRef(1, 0)
        val hand = listOf(
            UnoLocalCardEntry(slotDall, UnoCard(UnoCardColor.GREEN, UnoCardValue.DISCARD_ALL), ByteArray(16) { 2 }),
            UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.GREEN, UnoCardValue.THREE), ByteArray(16) { 3 })
        )

        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildMatchSnapshot(
                    localId = p1,
                    config = UnoConfig(mode = UnoMode.NO_MERCY, mercyHandLimit = 25),
                    localHand = hand,
                    topCard = UnoCard(UnoCardColor.GREEN, UnoCardValue.TWO),
                    activeColor = UnoCardColor.GREEN,
                    eliminatedPlayerIds = setOf(p2)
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
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {},
                    onPlayUnoDiscardAll = { discardAllSlot = it },
                    onChooseUnoColorRouletteColor = { rouletteChosen = it }
                )
            }
        }

        composeRule.onNodeWithTag("uno_mercy_limit_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_eliminated_badge_${p2.value}")
            .assertIsDisplayed()
            .assertTextContains("حذف شد", substring = true)
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        assertEquals(slotDall, discardAllSlot)

        uiState = uiState.copy(
            liveSnapshot = buildMatchSnapshot(
                localId = p1,
                config = UnoConfig(mode = UnoMode.NO_MERCY, mercyHandLimit = 25),
                localHand = hand,
                topCard = UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_COLOR_ROULETTE),
                activeColor = UnoCardColor.GREEN,
                eliminatedPlayerIds = setOf(p2),
                pendingColorRouletteTargetId = p1
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_roulette_color_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_roulette_color_G").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(UnoCardColor.GREEN, rouletteChosen)
    }

    @Test
    fun unoAllWildUi_playsWildDirectlyWithoutColorPicker_andOpensTargetedAndSwapDialogs() {
        var played: Triple<DeckSlotRef, UnoCardColor?, PlayerId?>? = null
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val slotSkip = DeckSlotRef(1, 0)
        val slotTarget2 = DeckSlotRef(1, 1)
        val slotSwap = DeckSlotRef(1, 2)
        val hand = listOf(
            UnoLocalCardEntry(slotSkip, UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_SKIP), ByteArray(16) { 1 }),
            UnoLocalCardEntry(slotTarget2, UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_TARGETED_DRAW_TWO), ByteArray(16) { 2 }),
            UnoLocalCardEntry(slotSwap, UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_FORCED_SWAP), ByteArray(16) { 3 })
        )

        val snapshot = buildMatchSnapshot(
            localId = p1,
            config = UnoConfig(mode = UnoMode.ALL_WILD),
            localHand = hand,
            topCard = UnoCard(UnoCardColor.WILD, UnoCardValue.WILD),
            activeColor = UnoCardColor.WILD
        )

        composeRule.setContent {
            JamBaziTheme {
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
                    onPlayUnoCard = { s, c, t -> played = Triple(s, c, t) }
                )
            }
        }

        composeRule.onNodeWithTag("uno_active_color_badge").assertTextContains("آزاد", substring = true)

        // 1. WILD_SKIP plays directly without opening color picker!
        composeRule.onNodeWithTag("uno_hand_card_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_wild_color_dialog").assertDoesNotExist()
        assertEquals(Triple(slotSkip, null, null), played)

        // 2. WILD_TARGETED_DRAW_TWO opens target dialog -> pick P2
        composeRule.onNodeWithTag("uno_hand_card_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_targeted_draw_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_targeted_draw_target_${p2.value}").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slotTarget2, null, p2), played)

        // 3. WILD_FORCED_SWAP opens forced swap dialog -> pick P3
        composeRule.onNodeWithTag("uno_hand_card_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("uno_forced_swap_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_forced_swap_target_${p3.value}").performClick()
        composeRule.waitForIdle()
        assertEquals(Triple(slotSwap, null, p3), played)
    }

    private fun buildLobbySnapshot(config: UnoConfig): LiveSessionUiSnapshot {
        val participants = (1..3).associate { idx ->
            val pid = PlayerId("p$idx")
            pid to RoomParticipant(pid, RaftNodeId("n$idx"), "بازیکن $idx", idx.toLong(), ParticipantStatus.ACTIVE, true)
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-v-ui"),
            transportKind = com.example.transport.TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-v-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(
                    selectedGameId = UnoConstants.GAME_ID,
                    maxPlayers = 10,
                    minPlayersToStart = 2,
                    customOptions = config.toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            verifiedHpkeKeyCount = 3
        )
    }

    private fun buildMatchSnapshot(
        localId: PlayerId,
        config: UnoConfig,
        localHand: List<UnoLocalCardEntry>,
        activeFlipSide: UnoFlipSide = UnoFlipSide.LIGHT,
        topCard: UnoCard,
        activeColor: UnoCardColor,
        eliminatedPlayerIds: Set<PlayerId> = emptySet(),
        pendingColorRouletteTargetId: PlayerId? = null
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val participants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 3L, ParticipantStatus.ACTIVE, true)
        )
        val epoch = UnoDeckEpochState(
            deckEpoch = 1,
            slotCommitments = List(112) { ByteArray(32) },
            fullDeckCommitmentHash = ByteArray(32),
            dealerSealedDeckEnvelope = byteArrayOf(1),
            totalSlots = 112,
            nextDrawCursor = 22
        )
        val unoState = UnoMatchState(
            matchId = "uno-var-ui",
            config = config,
            roundIndex = 1,
            phase = UnoPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3),
            activePlayerIds = setOf(p1, p2, p3),
            dealerPlayerId = p1,
            currentEpoch = epoch,
            handCountsByPlayer = mapOf(p1 to localHand.size, p2 to if (p2 in eliminatedPlayerIds) 26 else 4, p3 to 5),
            topDiscardCard = topCard,
            activeColor = activeColor,
            activeFlipSide = activeFlipSide,
            eliminatedPlayerIds = eliminatedPlayerIds,
            pendingColorRouletteTargetId = pendingColorRouletteTargetId,
            currentTurnPlayerId = p1,
            standings = listOf(
                PlayerMatchStanding(p1, 0, 1),
                PlayerMatchStanding(p2, 0, 1),
                PlayerMatchStanding(p3, 0, 1)
            )
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = localId,
            localDisplayName = participants.getValue(localId).displayName,
            roomId = RoomId("room-v-ui"),
            transportKind = com.example.transport.TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-v-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(UnoConstants.GAME_ID, 10, 2, customOptions = config.toRawConfigMap()),
                participants = participants,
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
}
