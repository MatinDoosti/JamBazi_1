package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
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
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpySimilarWordCatalog
import com.example.game.spy.SpyVariantMode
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
import com.example.ui.spy.SpySettingsSheet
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
class SpyVariantsUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun spySettingsSheet_allowsAllFiveModesAndCustomSimilarWordPairs() {
        var saved: SpyConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                SpySettingsSheet(
                    initialConfig = SpyConfig(),
                    playerCountForValidation = 5,
                    onSave = { saved = it },
                    onDismiss = {}
                )
            }
        }

        for (mode in SpyVariantMode.entries) {
            composeRule.onNodeWithTag("spy_mode_chip_${mode.wireCode}").assertIsDisplayed()
        }

        // Switch to BLIND_SPY -> Informant toggle appears
        composeRule.onNodeWithTag("spy_mode_chip_${SpyVariantMode.BLIND_SPY.wireCode}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_toggle_enable_informant"))
        composeRule.onNodeWithTag("spy_toggle_enable_informant").assertIsDisplayed()

        // Switch to MR_WHITE -> add custom similar word pair and save
        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_mode_chip_${SpyVariantMode.MR_WHITE.wireCode}"))
        composeRule.onNodeWithTag("spy_mode_chip_${SpyVariantMode.MR_WHITE.wireCode}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_custom_citizen_word_input"))
        composeRule.onNodeWithTag("spy_custom_citizen_word_input").performTextInput("زعفران")
        composeRule.onNodeWithTag("spy_custom_spy_word_input").performTextInput("هل")
        composeRule.onNodeWithTag("spy_add_custom_word_pair_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("spy_settings_list")
            .performScrollToNode(hasTestTag("spy_settings_save_button"))
        composeRule.onNodeWithTag("spy_settings_save_button").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(saved)
        assertEquals(SpyVariantMode.MR_WHITE, result.variantMode)
        assertTrue(("زعفران" to "هل") in result.customWordPairs)
    }

    @Test
    fun blindSpyCardUi_isIdenticalAndNeutralBetweenCitizenAndBlindSpy() {
        val citizenCard = SpyPrivateRoleCard(
            roundIndex = 1,
            isSpy = false,
            locationId = "pair_01",
            locationNameFa = "مترو",
            locationCategoryFa = "حمل‌ونقل",
            roleNameFa = null,
            variantMode = SpyVariantMode.BLIND_SPY,
            secretRole = SpySecretRole.CITIZEN
        )
        // As produced by SpyRoundDealGenerator: Blind Spy receives secretRole=CITIZEN and spyWordFa
        val blindSpySealedAsCitizen = SpyPrivateRoleCard(
            roundIndex = 1,
            isSpy = false,
            locationId = "pair_01",
            locationNameFa = "قطار",
            locationCategoryFa = "حمل‌ونقل",
            roleNameFa = null,
            variantMode = SpyVariantMode.BLIND_SPY,
            secretRole = SpySecretRole.CITIZEN
        )
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildVariantSnapshot(
                    mode = SpyVariantMode.BLIND_SPY,
                    phase = SpyRoundPhase.ROLE_REVEAL,
                    localCard = citizenCard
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
                    onLeaveRoomGracefully = {}
                )
            }
        }

        // Citizen card
        composeRule.onNodeWithTag("spy_toggle_role_reveal_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_card_neutral_word_title").assertIsDisplayed().assertTextContains("کلمه مخفی شما:", substring = true)
        composeRule.onNodeWithTag("spy_card_citizen_location").assertIsDisplayed().assertTextContains("مترو", substring = true)
        assertTrue(composeRule.onAllNodesWithTag("spy_card_spy_title").fetchSemanticsNodes().isEmpty())

        // Swap to Blind Spy card -> IDENTICAL neutral header & zero spy labels
        uiState = uiState.copy(
            liveSnapshot = buildVariantSnapshot(
                mode = SpyVariantMode.BLIND_SPY,
                phase = SpyRoundPhase.ROLE_REVEAL,
                localCard = blindSpySealedAsCitizen
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_card_neutral_word_title").assertIsDisplayed().assertTextContains("کلمه مخفی شما:", substring = true)
        composeRule.onNodeWithTag("spy_card_citizen_location").assertIsDisplayed().assertTextContains("قطار", substring = true)
        assertTrue(composeRule.onAllNodesWithTag("spy_card_spy_title").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("spy_card_spy_hint").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun blackSpyDiscussion_sheriffShootDialogTriggersCallback_andCitizenHidesButton() {
        var shotTarget: PlayerId? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildVariantSnapshot(
                    mode = SpyVariantMode.BLACK_SPY,
                    phase = SpyRoundPhase.DISCUSSION,
                    localCard = SpyPrivateRoleCard(
                        roundIndex = 1,
                        isSpy = false,
                        locationId = "hospital",
                        locationNameFa = "بیمارستان",
                        locationCategoryFa = "درمانی",
                        roleNameFa = "کلانتر",
                        variantMode = SpyVariantMode.BLACK_SPY,
                        secretRole = SpySecretRole.SHERIFF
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
                    onSheriffShoot = { shotTarget = it }
                )
            }
        }

        composeRule.onNodeWithTag("spy_discussion_list")
            .performScrollToNode(hasTestTag("spy_sheriff_shoot_button"))
        composeRule.onNodeWithTag("spy_sheriff_shoot_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("spy_sheriff_shoot_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_sheriff_target_p2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_sheriff_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_sheriff_confirm_shoot_button").performClick()
        composeRule.waitForIdle()
        assertEquals(PlayerId("p2"), shotTarget)

        // Regular Citizen does NOT see Sheriff shoot button
        uiState = uiState.copy(
            liveSnapshot = buildVariantSnapshot(
                mode = SpyVariantMode.BLACK_SPY,
                phase = SpyRoundPhase.DISCUSSION,
                localCard = SpyPrivateRoleCard(
                    roundIndex = 1,
                    isSpy = false,
                    locationId = "hospital",
                    locationNameFa = "بیمارستان",
                    locationCategoryFa = "درمانی",
                    roleNameFa = null,
                    variantMode = SpyVariantMode.BLACK_SPY,
                    secretRole = SpySecretRole.CITIZEN
                )
            )
        )
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("spy_sheriff_shoot_button").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun mrWhiteGuessScreen_submitsWordGuess_andRevealDisplaysRolesBreakdown() {
        var submittedWord: String? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildVariantSnapshot(
                    mode = SpyVariantMode.MR_WHITE,
                    phase = SpyRoundPhase.SPY_GUESS,
                    localCard = SpyPrivateRoleCard(
                        roundIndex = 1,
                        isSpy = true,
                        locationId = null,
                        locationNameFa = null,
                        locationCategoryFa = "نوشیدنی",
                        roleNameFa = null,
                        variantMode = SpyVariantMode.MR_WHITE,
                        secretRole = SpySecretRole.MR_WHITE
                    ),
                    pendingMrWhiteGuessMode = true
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
                    onSubmitMrWhiteWordGuess = { submittedWord = it }
                )
            }
        }

        composeRule.onNodeWithTag("spy_mr_white_guess_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_mr_white_guess_input").performTextInput("چای")
        composeRule.onNodeWithTag("spy_mr_white_guess_submit_button").performClick()
        composeRule.waitForIdle()
        assertEquals("چای", submittedWord)

        // Transition to ROUND_REVEAL -> full role breakdown rendered
        uiState = uiState.copy(
            liveSnapshot = buildVariantSnapshot(
                mode = SpyVariantMode.MR_WHITE,
                phase = SpyRoundPhase.ROUND_REVEAL,
                localCard = uiState.liveSnapshot!!.localSpyRoleCard!!
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spy_reveal_roles_breakdown").assertIsDisplayed()
        composeRule.onNodeWithTag("spy_reveal_role_row_p1").assertIsDisplayed()
    }

    private fun buildVariantSnapshot(
        mode: SpyVariantMode,
        phase: SpyRoundPhase,
        localCard: SpyPrivateRoleCard,
        pendingMrWhiteGuessMode: Boolean = false
    ): LiveSessionUiSnapshot {
        val players = (1..4).map { PlayerId("p$it") }
        val roomParticipants = players.associateWith { pid ->
            val idx = pid.value.removePrefix("p").toLong()
            RoomParticipant(pid, RaftNodeId("n$idx"), "بازیکن $idx", idx, ParticipantStatus.ACTIVE, true)
        }
        val gameParticipants = players.associateWith { pid ->
            val idx = pid.value.removePrefix("p").toLong()
            GameParticipantSnapshot(pid, "بازیکن $idx", idx, ParticipantStatus.ACTIVE)
        }
        val outcome = if (phase == SpyRoundPhase.ROUND_REVEAL) {
            SpyRoundRevealedOutcome(
                roundIndex = 1,
                revealPayload = SpyRoundRevealPayload(
                    roundIndex = 1,
                    locationId = "pair_02",
                    locationNameFa = "چای",
                    locationCategoryFa = "نوشیدنی",
                    spyPlayerIds = listOf(players[0]),
                    variantMode = mode,
                    mrWhitePlayerId = players[0],
                    citizenWordFa = "چای",
                    trueRoleByPlayerId = mapOf(
                        players[0] to SpySecretRole.MR_WHITE,
                        players[1] to SpySecretRole.CITIZEN,
                        players[2] to SpySecretRole.CITIZEN,
                        players[3] to SpySecretRole.CITIZEN
                    )
                ),
                winnerSide = SpyRoundWinnerSide.SPIES,
                reason = SpyRoundResolutionReason.SPIES_WIN_MR_WHITE_GUESSED_WORD,
                indictedPlayerId = players[0],
                winningAccuserPlayerId = null,
                spyGuess = null,
                roundScoreDeltas = mapOf(players[0] to 4, players[1] to 0, players[2] to 0, players[3] to 0),
                commitmentVerified = true
            )
        } else null

        val roundState = SpyRoundState(
            roundIndex = 1,
            dealerPlayerId = players[0],
            startingAskerPlayerId = players[1],
            sealedRoleCardsByPlayer = players.associateWith { byteArrayOf(1) },
            dealerSealedRevealEnvelope = byteArrayOf(2),
            revealCommitmentHash = ByteArray(32) { 3 },
            roleRevealStartedAtLogicalMs = 1_000L,
            roleRevealGraceDeadlineLogicalMs = 46_000L,
            discussionRemainingMs = 240_000L,
            discussionResumedAtLogicalMs = if (phase == SpyRoundPhase.DISCUSSION) 2_000L else null,
            caughtSpyPlayerId = if (pendingMrWhiteGuessMode) players[0] else null,
            pendingMrWhiteGuessMode = pendingMrWhiteGuessMode,
            revealedOutcome = outcome,
            lastEventLogicalMs = 5_000L
        )
        val spyState = SpyMatchState(
            matchId = "match-var-ui",
            config = SpyConfig(variantMode = mode, spyCount = 1, totalRounds = 1),
            phase = phase,
            currentRoundIndex = 1,
            participants = gameParticipants,
            enabledLocations = SpyLocationCatalog.BUILT_IN_LOCATIONS.take(8),
            enabledWordPairs = SpySimilarWordCatalog.BUILT_IN_PAIRS.take(8),
            currentRound = roundState,
            completedRounds = listOfNotNull(outcome),
            cumulativeScores = players.associateWith { if (it == players[0] && outcome != null) 4 else 0 },
            standings = players.mapIndexed { idx, pid -> PlayerMatchStanding(pid, 0, idx + 1) },
            lastEventLogicalMs = 5_000L
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = players[0],
            localDisplayName = "بازیکن ۱",
            roomId = RoomId("room-var-ui"),
            roomState = RoomState(
                roomId = RoomId("room-var-ui"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(
                    selectedGameId = SpyConstants.GAME_ID,
                    maxPlayers = 8,
                    minPlayersToStart = mode.minPlayers,
                    customOptions = SpyConfig(variantMode = mode).toRawConfigMap()
                ),
                participants = roomParticipants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = SpyConstants.GAME_ID,
            activeSpyState = spyState,
            localSpyRoleCard = localCard,
            verifiedHpkeKeyCount = 4,
            currentMonotonicMs = 10_000L
        )
    }
}
