package com.example.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyLocationCatalog
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundResolutionReason
import com.example.game.spy.SpyRoundRevealPayload
import com.example.game.spy.SpyRoundRevealedOutcome
import com.example.game.spy.SpyRoundState
import com.example.game.spy.SpyRoundWinnerSide
import com.example.game.spy.SpyVoteState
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
import com.example.ui.spy.SpyDiscussionScreen
import com.example.ui.spy.SpyRoundRevealAndResultsScreen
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
class SpyUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysAllThreeGames_andNavigatesToSpyDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = SpyFakePreferencesRepository(),
                sessionGateway = SpyFakeSessionGateway()
            )
        }

        // All 3 production games appear on HomeScreen
        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_${EsmFamilConstants.GAME_ID}"))
        composeRule.onNodeWithTag("game_card_${EsmFamilConstants.GAME_ID}").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_${DotsAndBoxesConstants.GAME_ID}"))
        composeRule.onNodeWithTag("game_card_${DotsAndBoxesConstants.GAME_ID}").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("game_card_${SpyConstants.GAME_ID}"))
        composeRule.onNodeWithTag("game_card_${SpyConstants.GAME_ID}").assertIsDisplayed()

        // Open Spy Detail -> Create Room preselected to Spy
        composeRule.onNodeWithTag("game_card_${SpyConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("جاسوس")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: جاسوس").assertIsDisplayed()
    }

    @Test
    fun roomLobby_showsMinPlayersGuidanceForSpyWith2Players_andSpySettingsSheetSavesCustomLocation() {
        var savedConfig: SpyConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = SpyConstants.GAME_ID,
                    playerCount = 2
                ),
                showSpySettingsSheet = false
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
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showSpySettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showSpySettingsSheet = false) },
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
                    onSaveSpyConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(showSpySettingsSheet = false)
                    }
                )
            }
        }

        // With 2 players, Spy shows min-players guidance and disables start button
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_spy_summary"))
        composeRule.onNodeWithTag("lobby_spy_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_min_players_guidance").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("start_match_button"))
        composeRule.onNodeWithTag("start_match_button").assertIsNotEnabled()

        // Open SpySettingsSheet, add a custom location, toggle classic roles, and save
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("open_spy_settings_button"))
        composeRule.onNodeWithTag("open_spy_settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("spy_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_toggle_show_roles"))
        composeRule.onNodeWithTag("spy_toggle_show_roles").performClick()

        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_custom_location_input"))
        composeRule.onNodeWithTag("spy_custom_location_input").performTextInput("کافه کتاب")
        composeRule.onNodeWithTag("spy_add_custom_location_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_settings_save_button"))
        composeRule.onNodeWithTag("spy_settings_save_button").performClick()
        composeRule.waitForIdle()

        val updatedConfig = requireNotNull(savedConfig)
        assertTrue(updatedConfig.showLocationRoles)
        assertTrue("کافه کتاب" in updatedConfig.customLocations)
    }

    @Test
    fun spyGameplayUi_coversPrivacyRoleReveal_discussionStrikethrough_spyOnlyGuess_votingAndReveal() {
        var acked = false
        var votedTarget: PlayerId? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildSpyMatchSnapshot(
                    phase = SpyRoundPhase.ROLE_REVEAL,
                    localCard = SpyPrivateRoleCard(
                        roundIndex = 1,
                        isSpy = false,
                        locationId = "hospital",
                        locationNameFa = "بیمارستان",
                        locationCategoryFa = "درمانی",
                        roleNameFa = "جراح"
                    )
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
                    onAcknowledgeSpyRoleSeen = { acked = true },
                    onCastSpyVote = { votedTarget = it }
                )
            }
        }

        // 1. ROLE_REVEAL: Hidden by default (anti-shoulder-surfing)
        composeRule.onNodeWithTag("spy_role_reveal_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_card_hidden_label").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("spy_card_citizen_location").fetchSemanticsNodes().isEmpty())

        // Tap to reveal Citizen card
        composeRule.onNodeWithTag("spy_toggle_role_reveal_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_card_citizen_location").assertIsDisplayed().assertTextContains("بیمارستان", substring = true)
        composeRule.onNodeWithTag("spy_card_citizen_role").assertIsDisplayed().assertTextContains("جراح", substring = true)

        // Acknowledge role
        composeRule.onNodeWithTag("spy_role_reveal_list")
            .performScrollToNode(hasTestTag("spy_ack_role_button"))
        composeRule.onNodeWithTag("spy_ack_role_button").performClick()
        composeRule.waitForIdle()
        assertTrue(acked)

        // 2. DISCUSSION (Citizen): voluntary spy guess button must NOT appear; location strikethrough chip works
        uiState = uiState.copy(
            liveSnapshot = buildSpyMatchSnapshot(
                phase = SpyRoundPhase.DISCUSSION,
                localCard = uiState.liveSnapshot!!.localSpyRoleCard!!
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_discussion_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("spy_voluntary_guess_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("spy_discussion_list")
            .performScrollToNode(hasTestTag("spy_location_chip_hospital"))
        composeRule.onNodeWithTag("spy_location_chip_hospital").performClick()

        // 3. DISCUSSION (Spy): voluntary spy guess button MUST appear
        uiState = uiState.copy(
            liveSnapshot = buildSpyMatchSnapshot(
                phase = SpyRoundPhase.DISCUSSION,
                localCard = SpyPrivateRoleCard(
                    roundIndex = 1,
                    isSpy = true,
                    locationId = null,
                    locationNameFa = null,
                    locationCategoryFa = null,
                    roleNameFa = null,
                    fellowSpyNamesFa = listOf("رضا")
                )
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_discussion_list")
            .performScrollToNode(hasTestTag("spy_voluntary_guess_button"))
        composeRule.onNodeWithTag("spy_voluntary_guess_button").assertIsDisplayed()

        // 4. VOTING screen: cast confirm accusation vote
        uiState = uiState.copy(
            liveSnapshot = buildSpyMatchSnapshot(
                phase = SpyRoundPhase.VOTING,
                localCard = uiState.liveSnapshot!!.localSpyRoleCard!!
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_voting_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_vote_confirm_accused").performClick()
        composeRule.waitForIdle()
        assertEquals(PlayerId("p2"), votedTarget)

        // 5. ROUND_REVEAL screen: displays true location & scoreboard without crypto jargon badges
        uiState = uiState.copy(
            liveSnapshot = buildSpyMatchSnapshot(
                phase = SpyRoundPhase.ROUND_REVEAL,
                localCard = uiState.liveSnapshot!!.localSpyRoleCard!!
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_round_reveal_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_reveal_true_location").assertIsDisplayed().assertTextContains("بیمارستان", substring = true)
        assertTrue(composeRule.onAllNodesWithTag("spy_commitment_verified_badge").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("security_badge").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("HPKE", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("SHA-256", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("spy_scoreboard_card").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollDesk_rendersZonesAndRolePeekConfidentiality() {
        var snapshot by mutableStateOf(
            buildSpyMatchSnapshot(
                phase = SpyRoundPhase.DISCUSSION,
                localCard = SpyPrivateRoleCard(
                    roundIndex = 1,
                    isSpy = true,
                    locationId = null,
                    locationNameFa = null,
                    locationCategoryFa = null,
                    roleNameFa = null,
                    hintCategoryFa = "درمانی",
                    fellowSpyNamesFa = listOf("رضا")
                )
            )
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    SpyDiscussionScreen(
                        snapshot = snapshot,
                        spyState = snapshot.activeSpyState!!,
                        onStartAccusationVote = {},
                        onSubmitVoluntarySpyGuess = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {}
                    )
                }
            }
        }

        // Spy two-zone desk visible without scrolling
        composeRule.onNodeWithTag("spy_discussion_timer").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_starting_asker_label").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_start_accusation_button").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_voluntary_guess_button").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_location_chip_hospital").assertIsDisplayed()

        // Peek as Spy: MUST never reveal secret location
        composeRule.onNodeWithTag("spy_discussion_peek_role_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_card_spy_title").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("spy_card_citizen_location").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("spy_discussion_hide_peek_button").performClick()
        composeRule.waitForIdle()

        // Switch to Citizen: sees location on peek and NO voluntary guess button
        snapshot = buildSpyMatchSnapshot(
            phase = SpyRoundPhase.DISCUSSION,
            localCard = SpyPrivateRoleCard(
                roundIndex = 1,
                isSpy = false,
                locationId = "hospital",
                locationNameFa = "بیمارستان",
                locationCategoryFa = "درمانی",
                roleNameFa = "جراح"
            )
        )
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("spy_voluntary_guess_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("spy_discussion_peek_role_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_card_citizen_location").assertIsDisplayed().assertTextContains("بیمارستان", substring = true)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersPrimaryInvestigationControlsWithoutClipping() {
        val snapshot = buildSpyMatchSnapshot(
            phase = SpyRoundPhase.DISCUSSION,
            localCard = SpyPrivateRoleCard(
                roundIndex = 1,
                isSpy = false,
                locationId = "hospital",
                locationNameFa = "بیمارستان",
                locationCategoryFa = "درمانی",
                roleNameFa = "پزشک"
            )
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    SpyDiscussionScreen(
                        snapshot = snapshot,
                        spyState = snapshot.activeSpyState!!,
                        onStartAccusationVote = {},
                        onSubmitVoluntarySpyGuess = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("spy_discussion_timer").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_discussion_peek_role_button").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_start_accusation_button").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_location_chip_hospital").assertIsDisplayed().performClick()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDebrief_displaysLocationAndSideBySideActions() {
        var playAgainClicks = 0
        var leaveClicks = 0
        val snapshot = buildSpyMatchSnapshot(
            phase = SpyRoundPhase.MATCH_FINISHED,
            localCard = SpyPrivateRoleCard(
                roundIndex = 1,
                isSpy = false,
                locationId = "hospital",
                locationNameFa = "بیمارستان",
                locationCategoryFa = "درمانی",
                roleNameFa = "جراح"
            )
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    SpyRoundRevealAndResultsScreen(
                        snapshot = snapshot,
                        spyState = snapshot.activeSpyState!!,
                        onNextRound = {},
                        onReturnToLobby = { playAgainClicks++ },
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = { leaveClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("spy_match_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_reveal_true_location").assertIsDisplayed().assertTextContains("بیمارستان", substring = true)
        composeRule.onNodeWithTag("spy_return_to_lobby_button").assertIsDisplayed().assertTextContains("دست دوباره", substring = true)
        composeRule.onNodeWithTag("spy_results_exit_button").assertIsDisplayed().assertTextContains("خروج", substring = true)

        composeRule.onNodeWithTag("spy_return_to_lobby_button").performClick()
        assertEquals(1, playAgainClicks)

        composeRule.onNodeWithTag("spy_results_exit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خروج امن", useUnmergedTree = false).performClick()
        assertEquals(1, leaveClicks)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryDebrief_displaysLocationAndCallbacks() {
        var playAgainClicks = 0
        var leaveClicks = 0
        val snapshot = buildSpyMatchSnapshot(
            phase = SpyRoundPhase.MATCH_FINISHED,
            localCard = SpyPrivateRoleCard(
                roundIndex = 1,
                isSpy = false,
                locationId = "hospital",
                locationNameFa = "بیمارستان",
                locationCategoryFa = "درمانی",
                roleNameFa = "جراح"
            )
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    SpyRoundRevealAndResultsScreen(
                        snapshot = snapshot,
                        spyState = snapshot.activeSpyState!!,
                        onNextRound = {},
                        onReturnToLobby = { playAgainClicks++ },
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = { leaveClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("spy_match_results_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_reveal_true_location").assertIsDisplayed().assertTextContains("بیمارستان", substring = true)
        composeRule.onNodeWithTag("spy_return_to_lobby_button").assertIsDisplayed().performClick()
        assertEquals(1, playAgainClicks)

        composeRule.onNodeWithTag("spy_results_exit_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خروج امن", useUnmergedTree = false).performClick()
        assertEquals(1, leaveClicks)
    }

    @Test
    fun phase107_spySettingsSheetIranianPresetsApplyBlackSpyConfig() {
        var saved: SpyConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                com.example.ui.spy.SpySettingsSheet(
                    initialConfig = SpyConfig(),
                    playerCountForValidation = 6,
                    onSave = { saved = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_preset_black"))
        composeRule.onNodeWithTag("spy_preset_black").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_settings_save_button"))
        composeRule.onNodeWithTag("spy_settings_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(com.example.game.spy.SpyVariantMode.BLACK_SPY, saved?.resolvedVariantMode)
        assertEquals(true, saved?.enableSheriff)
        assertEquals(true, saved?.enableJoker)
        assertEquals(true, saved?.enableSpyHint)
    }

    private fun buildLobbySnapshot(
        selectedGameId: String,
        playerCount: Int
    ): LiveSessionUiSnapshot {
        val participants = (1..playerCount).associate { idx ->
            val pid = PlayerId("p$idx")
            pid to RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId("n$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE,
                isReady = true
            )
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = PlayerId("p1"),
            localDisplayName = "بازیکن 1",
            roomId = RoomId("room-spy-ui"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-spy-ui@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-spy-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 12,
                    minPlayersToStart = 3,
                    customOptions = SpyConfig().toRawConfigMap()
                ),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            verifiedHpkeKeyCount = playerCount
        )
    }

    private fun buildSpyMatchSnapshot(
        phase: SpyRoundPhase,
        localCard: SpyPrivateRoleCard
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val roomParticipants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 3L, ParticipantStatus.ACTIVE, true)
        )
        val gameParticipants = mapOf(
            p1 to GameParticipantSnapshot(p1, "علی", 1L, ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE),
            p3 to GameParticipantSnapshot(p3, "رضا", 3L, ParticipantStatus.ACTIVE)
        )
        val outcome = if (phase == SpyRoundPhase.ROUND_REVEAL || phase == SpyRoundPhase.MATCH_FINISHED) {
            SpyRoundRevealedOutcome(
                roundIndex = 1,
                revealPayload = SpyRoundRevealPayload(
                    roundIndex = 1,
                    locationId = "hospital",
                    locationNameFa = "بیمارستان",
                    locationCategoryFa = "درمانی",
                    spyPlayerIds = listOf(p2)
                ),
                winnerSide = SpyRoundWinnerSide.CITIZENS,
                reason = SpyRoundResolutionReason.CITIZENS_WIN_SPY_WRONG_GUESS,
                indictedPlayerId = p2,
                winningAccuserPlayerId = p1,
                spyGuess = null,
                roundScoreDeltas = mapOf(p1 to 3, p3 to 2, p2 to 0),
                commitmentVerified = true
            )
        } else null

        val roundState = SpyRoundState(
            roundIndex = 1,
            dealerPlayerId = p1,
            startingAskerPlayerId = p3,
            sealedRoleCardsByPlayer = mapOf(
                p1 to byteArrayOf(1),
                p2 to byteArrayOf(2),
                p3 to byteArrayOf(3)
            ),
            dealerSealedRevealEnvelope = byteArrayOf(9),
            revealCommitmentHash = ByteArray(32) { 7 },
            roleRevealStartedAtLogicalMs = 1_000L,
            roleRevealGraceDeadlineLogicalMs = 46_000L,
            discussionRemainingMs = 240_000L,
            discussionResumedAtLogicalMs = if (phase == SpyRoundPhase.DISCUSSION) 2_000L else null,
            activeVote = if (phase == SpyRoundPhase.VOTING) {
                SpyVoteState(
                    voteSeq = 1,
                    isFinalVote = false,
                    accuserPlayerId = p3,
                    accusedPlayerId = p2,
                    votesByVoter = emptyMap(),
                    startedAtLogicalMs = 5_000L,
                    expiresAtLogicalMs = 35_000L
                )
            } else null,
            revealedOutcome = outcome,
            lastEventLogicalMs = 5_000L
        )
        val spyState = SpyMatchState(
            matchId = "match-spy-ui-1",
            config = SpyConfig(spyCount = 1, totalRounds = 3, roundDurationSeconds = 300),
            phase = phase,
            currentRoundIndex = 1,
            participants = gameParticipants,
            enabledLocations = SpyLocationCatalog.BUILT_IN_LOCATIONS.take(8),
            currentRound = roundState,
            completedRounds = listOfNotNull(outcome),
            cumulativeScores = mapOf(p1 to 3, p3 to 2, p2 to 0),
            standings = listOf(
                PlayerMatchStanding(p1, 3, 1),
                PlayerMatchStanding(p3, 2, 2),
                PlayerMatchStanding(p2, 0, 3)
            ),
            lastEventLogicalMs = 5_000L
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = p1,
            localDisplayName = "علی",
            roomId = RoomId("room-spy-ui"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-spy-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(
                    selectedGameId = SpyConstants.GAME_ID,
                    maxPlayers = 12,
                    minPlayersToStart = 3
                ),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = SpyConstants.GAME_ID,
            activeSpyState = spyState,
            localSpyRoleCard = localCard,
            verifiedHpkeKeyCount = 3,
            currentMonotonicMs = 10_000L
        )
    }

    private class SpyFakePreferencesRepository : AppPreferencesRepository {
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

    private class SpyFakeSessionGateway : SessionGateway {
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
