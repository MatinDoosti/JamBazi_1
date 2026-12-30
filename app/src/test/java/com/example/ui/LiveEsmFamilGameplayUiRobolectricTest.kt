package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.LocalPrivateDraftSnapshot
import com.example.game.core.LocalPrivateDraftStage
import com.example.game.core.PlayerMatchStanding
import com.example.game.esmfamil.EsmFamilCompletedRound
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.esmfamil.EsmFamilRoundState
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.TransportKind
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveEsmFamilGameplayUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val testConfig = EsmFamilConfig(
        categories = listOf("اسم", "شهر"),
        totalRounds = 2,
        stopThreshold = 2,
        roundTimeLimitMs = 90_000L
    )

    @Test
    fun writingToLockedCollectingTransition_acceptsDraftInputPressStopAndDisablesInputsOnLock() {
        val typedEntries = mutableListOf<Pair<String, String>>()
        var stopPressed = false

        val writingSnap = buildMatchSnapshot(
            roundPhase = EsmFamilRoundPhase.WRITING,
            stopVotes = setOf(p2)
        )
        val uiState = androidx.compose.runtime.mutableStateOf(
            SessionScreenUiState(liveSnapshot = writingSnap)
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState.value,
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
                    onDraftChanged = { cat, value -> typedEntries += cat to value },
                    onPressStop = { stopPressed = true },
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
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("esm_famil_writing_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("target_letter_badge").assertTextContains("ب", substring = true)
        composeRule.onNodeWithTag("stop_progress_chip").assertTextContains("۱", substring = true)
        composeRule.onNodeWithTag("draft_input_0").assertIsEnabled().performTextInput("بهرام")
        composeRule.onNodeWithTag("press_stop_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertTrue(typedEntries.any { it.first == "اسم" && it.second.contains("بهرام") })
        assertTrue(stopPressed)

        // Transition to LOCKED_COLLECTING -> inputs strictly disabled & lock banner displayed
        val lockedSnap = buildMatchSnapshot(
            roundPhase = EsmFamilRoundPhase.LOCKED_COLLECTING,
            stopVotes = setOf(p1, p2),
            flushedPlayers = setOf(p1)
        )
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(liveSnapshot = lockedSnap)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("locked_collecting_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("draft_input_0").assertIsNotEnabled()
        composeRule.onNodeWithTag("press_stop_button").assertIsNotEnabled()
    }

    @Test
    fun reviewAndScoringToScoreboard_tapsScoreChipsConfirmsAndAdvancesAndReturnsToLobby() {
        var lastScoreCall: Triple<PlayerId, String, Int>? = null
        var approved = false
        var nextRoundClicked = false
        var returnToLobbyClicked = false

        val reviewSnap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.REVIEW_AND_SCORING)
        val uiState = androidx.compose.runtime.mutableStateOf(
            SessionScreenUiState(liveSnapshot = reviewSnap)
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState.value,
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
                    onSetWordScore = { pid, cat, score -> lastScoreCall = Triple(pid, cat, score) },
                    onApproveScores = { approved = true },
                    onNextRound = { nextRoundClicked = true },
                    onReturnToLobby = { returnToLobbyClicked = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("esm_famil_review_screen").assertIsDisplayed()
        // Verify all 4 score chips {0, 5, 10, 20} are rendered and tapping 20 invokes callback
        composeRule.onNodeWithTag("score_chip_p1_0_0").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_5").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_10").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_20").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("approve_scores_button").performClick()
        composeRule.waitForIdle()

        assertEquals(Triple(p1, "اسم", 20), lastScoreCall)
        assertTrue(approved)

        // Transition to ROUND_RESULTS
        val roundResultsSnap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.ROUND_RESULTS)
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(liveSnapshot = roundResultsSnap)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("esm_famil_scoreboard_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("standing_total_p1").assertTextContains("۳۰", substring = true)
        composeRule.onNodeWithTag("next_round_button").performClick()
        composeRule.waitForIdle()
        assertTrue(nextRoundClicked)

        // Transition to MATCH_FINISHED
        val finishedSnap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.MATCH_FINISHED)
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(liveSnapshot = finishedSnap)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("match_winner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(returnToLobbyClicked)
    }

    @Test
    fun earlyTerminationVoteBannerAndGracefulLeaveConfirmation_workCorrectly() {
        var votedApprove: Boolean? = null
        var leaveConfirmed = false
        val activeVote = EarlyTerminationVoteState(
            voteId = "vote-1",
            proposedBy = p2,
            startedAtLogicalMs = 10_000L,
            expiresAtLogicalMs = 30_000L,
            eligibleVoters = setOf(p1, p2),
            votes = mapOf(p2 to true),
            resolution = VoteResolution.OPEN
        )
        val snapWithVote = buildMatchSnapshot(
            roundPhase = EsmFamilRoundPhase.WRITING,
            activeVote = activeVote,
            nowMonotonicMs = 18_000L
        )
        val uiState = androidx.compose.runtime.mutableStateOf(
            SessionScreenUiState(liveSnapshot = snapWithVote)
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState.value,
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
                    onCastEarlyTerminationVote = { votedApprove = it },
                    onLeaveRoomGracefully = { leaveConfirmed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("early_termination_vote_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("early_term_countdown").assertIsDisplayed()
        val countdownLabel = composeRule.onNodeWithTag("early_term_countdown")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString("")
        assertTrue(
            "Expected countdown near ۱۲ ثانیه but was: $countdownLabel",
            countdownLabel.contains("۱۲") || countdownLabel.contains("۱۱")
        )
        composeRule.onNodeWithTag("early_term_yes_button").performClick()
        composeRule.waitForIdle()
        assertEquals(true, votedApprove)

        // Verify Graceful Leave confirmation dialog in Lobby
        val lobbySnap = sampleLobbySnapshot(mode = RoomGovernanceMode.HOSTLESS_READY_LOCK)
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(liveSnapshot = lobbySnap)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("leave_room_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("leave_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_leave_room_button").performClick()
        composeRule.waitForIdle()
        assertTrue(leaveConfirmed)
    }

    @Test
    fun persianTextInput_typingCharByCharWithDraftEcho_preservesExactOrderInWritingAndReview() {
        val currentEntries = mutableMapOf("اسم" to "", "شهر" to "")
        val writingSnap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.WRITING)
        val uiState = androidx.compose.runtime.mutableStateOf(
            SessionScreenUiState(liveSnapshot = writingSnap)
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LiveSessionScreen(
                        uiState = uiState.value,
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
                        onDraftChanged = { cat, value ->
                            currentEntries[cat] = value
                            // Simulate async StateFlow / persistence draft snapshot echoing back on every keystroke
                            uiState.value = uiState.value.copy(
                                liveSnapshot = uiState.value.liveSnapshot?.copy(
                                    localDraftSnapshot = LocalPrivateDraftSnapshot(
                                        playerId = p1,
                                        roundIndex = 1,
                                        stage = LocalPrivateDraftStage.LOCAL_TYPING,
                                        entries = currentEntries.toMap()
                                    )
                                )
                            )
                        },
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

        // Type "جواد" character-by-character and verify order isn't scrambled to "وادج"
        listOf("ج", "و", "ا", "د").forEach { ch ->
            composeRule.onNodeWithTag("draft_input_0").performTextInput(ch)
            composeRule.waitForIdle()
        }
        assertEquals("جواد", currentEntries["اسم"])
        composeRule.onNodeWithTag("draft_input_0").assertTextContains("جواد")

        // Type multi-word "جوجه کباب" in second field
        "جوجه کباب".forEach { ch ->
            composeRule.onNodeWithTag("draft_input_1").performTextInput(ch.toString())
            composeRule.waitForIdle()
        }
        assertEquals("جوجه کباب", currentEntries["شهر"])

        // Transition to REVIEW_AND_SCORING with those exact Persian strings
        val reviewBase = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.REVIEW_AND_SCORING)
        val reviewEsmState = reviewBase.activeEsmFamilState!!
        val reviewRound = reviewEsmState.currentRound!!.copy(
            answersByPlayer = mapOf(
                p1 to mapOf("اسم" to "جواد", "شهر" to "جوجه کباب"),
                p2 to mapOf("اسم" to "جاوید", "شهر" to "جیرفت")
            )
        )
        composeRule.runOnIdle {
            uiState.value = SessionScreenUiState(
                liveSnapshot = reviewBase.copy(
                    activeEsmFamilState = reviewEsmState.copy(currentRound = reviewRound)
                )
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("esm_famil_review_screen").assertIsDisplayed()
        composeRule.onNodeWithText("جواد", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("review_category_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("جوجه کباب", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeWritingDesk_rendersTwoZoneMedallionInputsStopButtonAndValidTouchTargets() {
        val snap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.WRITING, stopVotes = setOf(p2))
        var stopPressed = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snap),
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
                        onPressStop = { stopPressed = true },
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

        composeRule.onNodeWithTag("esm_famil_writing_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("writing_tactical_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("target_letter_badge").assertIsDisplayed().assertTextContains("ب", substring = true)
        composeRule.onNodeWithTag("writing_filled_count_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("draft_input_0").assertIsDisplayed()
        composeRule.onNodeWithTag("press_stop_button").assertIsDisplayed()

        // Verify key controls fit inside 844×390dp landscape viewport
        val stopBounds = composeRule.onNodeWithTag("press_stop_button").getUnclippedBoundsInRoot()
        assertTrue("press_stop_button clipped vertically: $stopBounds", stopBounds.bottom <= 391.dp)
        assertTrue("press_stop_button touch height < 48dp: $stopBounds", (stopBounds.bottom - stopBounds.top) >= 47.5.dp)

        // Verify M3 IconButton touch targets >= 48.dp
        assertMinTouchTarget48dp("esmfamil_rules_button")
        assertMinTouchTarget48dp("in_game_menu_button")

        // Verify sibling rules modal opens & closes cleanly
        composeRule.onNodeWithTag("esmfamil_rules_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("esmfamil_rules_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("esmfamil_rules_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("press_stop_button").performClick()
        composeRule.waitForIdle()
        assertTrue(stopPressed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitWriting_rendersSealTimerFieldsAndStopButtonWithoutClipping() {
        val snap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.WRITING, stopVotes = emptySet())

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snap),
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

        composeRule.onNodeWithTag("target_letter_badge").assertIsDisplayed().assertTextContains("ب", substring = true)
        composeRule.onNodeWithTag("round_timer_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("draft_input_0").assertIsDisplayed()
        composeRule.onNodeWithTag("press_stop_button").assertIsDisplayed()

        val stopBounds = composeRule.onNodeWithTag("press_stop_button").getUnclippedBoundsInRoot()
        assertTrue("press_stop_button clipped in 320x470dp: $stopBounds", stopBounds.bottom <= 471.dp)
        assertTrue("press_stop_button touch height < 48dp: $stopBounds", (stopBounds.bottom - stopBounds.top) >= 47.5.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun reviewScoring_landscape_rendersColorBlindSafeScoreChipsAndApproveButton() {
        var lastScoreCall: Triple<PlayerId, String, Int>? = null
        var approved = false
        val snap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.REVIEW_AND_SCORING)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = snap),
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
                        onSetWordScore = { pid, cat, score -> lastScoreCall = Triple(pid, cat, score) },
                        onApproveScores = { approved = true },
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

        composeRule.onNodeWithTag("esm_famil_review_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("review_category_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_0").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_5").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_10").assertIsDisplayed()
        composeRule.onNodeWithTag("score_chip_p1_0_20").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("approve_scores_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val approveBounds = composeRule.onNodeWithTag("approve_scores_button").getUnclippedBoundsInRoot()
        assertTrue("approve_scores_button clipped vertically: $approveBounds", approveBounds.bottom <= 391.dp)
        assertEquals(Triple(p1, "اسم", 20), lastScoreCall)
        assertTrue(approved)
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
        var leaveClicked = false
        val finishedSnap = buildMatchSnapshot(roundPhase = EsmFamilRoundPhase.MATCH_FINISHED)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalTabletopAnimationsEnabled provides false
                ) {
                    LiveSessionScreen(
                        uiState = SessionScreenUiState(liveSnapshot = finishedSnap),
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
                        onLeaveRoomGracefully = { leaveClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("match_winner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("standing_total_p1").assertIsDisplayed().assertTextContains("۳۰", substring = true)
        composeRule.onNodeWithTag("return_to_lobby_button").assertIsDisplayed()
        composeRule.onNodeWithTag("scoreboard_leave_button").assertIsDisplayed()

        val rematchBounds = composeRule.onNodeWithTag("return_to_lobby_button").getUnclippedBoundsInRoot()
        val leaveBounds = composeRule.onNodeWithTag("scoreboard_leave_button").getUnclippedBoundsInRoot()
        assertTrue("return_to_lobby_button clipped: $rematchBounds", rematchBounds.bottom <= maxHeightDp.dp)
        assertTrue("scoreboard_leave_button clipped: $leaveBounds", leaveBounds.bottom <= maxHeightDp.dp)
        assertTrue("buttons not side-by-side: rematch=$rematchBounds leave=$leaveBounds", kotlin.math.abs(rematchBounds.top.value - leaveBounds.top.value) <= 2f)

        composeRule.onNodeWithTag("return_to_lobby_button").performClick()
        composeRule.waitForIdle()
        assertTrue(rematchClicked)

        composeRule.onNodeWithTag("scoreboard_leave_button").performClick()
        composeRule.waitForIdle()
        assertTrue(leaveClicked)
    }

    @Test
    fun esmFamilWebpAssets_decodeCleanlyWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }

        val backdrop = android.graphics.BitmapFactory.decodeResource(
            context.resources,
            com.example.R.drawable.bg_esmfamil_study_desk,
            opts
        )
        assertTrue("bg_esmfamil_study_desk failed to decode", backdrop != null)
        assertTrue("bg_esmfamil_study_desk width=${backdrop.width}", backdrop.width in 1..960)
        assertTrue("bg_esmfamil_study_desk height=${backdrop.height}", backdrop.height in 1..540)

        val sprites = listOf(
            "ic_ef_stop_bell" to com.example.R.drawable.ic_ef_stop_bell,
            "ic_ef_letter_seal" to com.example.R.drawable.ic_ef_letter_seal,
            "ic_ef_fountain_pen" to com.example.R.drawable.ic_ef_fountain_pen,
            "ic_ef_score_stamp" to com.example.R.drawable.ic_ef_score_stamp
        )
        sprites.forEach { (name, resId) ->
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId, opts)
            assertTrue("$name failed to decode", bmp != null)
            assertTrue("$name width=${bmp.width}", bmp.width in 1..160)
            assertTrue("$name height=${bmp.height}", bmp.height in 1..160)
        }
    }

    @Test
    fun esmFamilPopularPresets_applyQuickAndProConfigsWithValidCategories() {
        var savedConfig: EsmFamilConfig? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                JamBaziTheme {
                    com.example.ui.esmfamil.EsmFamilSettingsSheet(
                        initialConfig = EsmFamilConfig(),
                        playerCountForValidation = 4,
                        onSave = { savedConfig = it },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("esm_famil_settings_list")
            .performScrollToNode(hasTestTag("ef_preset_quick"))
        composeRule.onNodeWithTag("ef_preset_quick").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("esm_famil_settings_list")
            .performScrollToNode(hasTestTag("ef_preset_pro"))
        composeRule.onNodeWithTag("ef_preset_pro").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("esm_famil_settings_list")
            .performScrollToNode(hasTestTag("save_esm_famil_settings_button"))
        composeRule.onNodeWithTag("save_esm_famil_settings_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        val cfg = requireNotNull(savedConfig)
        assertEquals(13, cfg.categories.size)
        assertEquals(cfg.categories.size, cfg.categories.toSet().size)
        assertEquals(7, cfg.totalRounds)
        assertEquals(90_000L, cfg.roundTimeLimitMs)
        assertEquals(2, cfg.stopThreshold)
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

    private fun buildMatchSnapshot(
        roundPhase: EsmFamilRoundPhase,
        stopVotes: Set<PlayerId> = emptySet(),
        flushedPlayers: Set<PlayerId> = emptySet(),
        activeVote: EarlyTerminationVoteState? = null,
        nowMonotonicMs: Long = 15_000L
    ): LiveSessionUiSnapshot {
        val participants = linkedMapOf(
            p1 to RoomParticipant(p1, RaftNodeId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("p2"), "علی", 2L, ParticipantStatus.ACTIVE, true)
        )
        val gameParticipants = linkedMapOf(
            p1 to GameParticipantSnapshot(p1, "سارا", 1L, status = ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "علی", 2L, status = ParticipantStatus.ACTIVE)
        )
        val roundState = EsmFamilRoundState(
            roundIndex = 1,
            letter = "ب",
            startedAtLogicalMs = 10_000L,
            lastEventLogicalMs = 12_000L,
            effectiveStopThreshold = 2,
            stopVotes = stopVotes,
            flushedPlayers = flushedPlayers,
            answersByPlayer = mapOf(
                p1 to mapOf("اسم" to "بهرام", "شهر" to "بابل"),
                p2 to mapOf("اسم" to "بابک", "شهر" to "بابل")
            ),
            suggestedScores = mapOf(
                p1 to mapOf("اسم" to 10, "شهر" to 5),
                p2 to mapOf("اسم" to 10, "شهر" to 5)
            ),
            assignedScores = mapOf(
                p1 to mapOf("اسم" to 10, "شهر" to 5),
                p2 to mapOf("اسم" to 10, "شهر" to 5)
            ),
            roundTotals = mapOf(p1 to 30, p2 to 15)
        )
        val esmState = EsmFamilMatchState(
            config = testConfig,
            phase = roundPhase,
            participants = gameParticipants,
            usedLetters = listOf("ب"),
            currentRound = if (roundPhase == EsmFamilRoundPhase.MATCH_FINISHED) null else roundState,
            completedRounds = if (roundPhase == EsmFamilRoundPhase.MATCH_FINISHED) {
                listOf(
                    EsmFamilCompletedRound(
                        roundIndex = 1,
                        letter = "ب",
                        answersByPlayer = roundState.answersByPlayer,
                        finalScores = roundState.assignedScores,
                        roundTotals = mapOf(p1 to 30, p2 to 15)
                    )
                )
            } else {
                emptyList()
            },
            cumulativeScores = mapOf(p1 to 30, p2 to 15),
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 30, rank = 1),
                PlayerMatchStanding(p2, totalScore = 15, rank = 2)
            )
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            transportKind = TransportKind.TCP_LAN,
            roomId = RoomId("JB-MATCH1"),
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "سارا",
            roomState = RoomState(
                roomId = RoomId("JB-MATCH1"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = 2,
                    customOptions = testConfig.toRawConfigMap()
                ),
                participants = participants,
                activeVote = activeVote
            ),
            activeEsmFamilState = esmState,
            localDraftSnapshot = LocalPrivateDraftSnapshot(
                playerId = p1,
                roundIndex = 1,
                stage = LocalPrivateDraftStage.LOCAL_TYPING,
                entries = mapOf("اسم" to "", "شهر" to "")
            ),
            technicalRaftLeaderId = RaftNodeId("p1"),
            localRaftRoleName = "LEADER",
            currentMonotonicMs = nowMonotonicMs
        )
    }
}
