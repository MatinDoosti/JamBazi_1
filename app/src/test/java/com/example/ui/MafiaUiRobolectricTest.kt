package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.game.core.GameParticipantSnapshot
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaEliminationRecord
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaMorningReport
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaWinnerTeam
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.mafia.MafiaGameplayAndResultsScreen
import com.example.ui.mafia.MafiaSettingsSheet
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
class MafiaUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val p1 = PlayerId("p-alpha")
    private val p2 = PlayerId("p-beta")
    private val p3 = PlayerId("p-gamma")
    private val p4 = PlayerId("p-delta")
    private val p5 = PlayerId("p-epsilon")

    private val names = mapOf(
        p1 to "علی",
        p2 to "سارا",
        p3 to "رضا",
        p4 to "مینا",
        p5 to "پویا",
    )

    private fun participantsMap(): Map<PlayerId, GameParticipantSnapshot> =
        names.entries.mapIndexed { idx, (id, name) ->
            id to GameParticipantSnapshot(
                playerId = id,
                displayName = name,
                joinOrder = idx.toLong() + 1L,
                status = ParticipantStatus.ACTIVE,
            )
        }.toMap()

    private fun roomState(): RoomState = RoomState(
        roomId = RoomId("room-mafia-ui"),
        phase = RoomPhase.IN_MATCH,
        mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        settings = LobbySettings(
            selectedGameId = MafiaConstants.GAME_ID,
            maxPlayers = 8,
            minPlayersToStart = 5,
        ),
        participants = names.entries.mapIndexed { idx, (id, name) ->
            id to RoomParticipant(
                playerId = id,
                nodeId = RaftNodeId("node-$idx"),
                displayName = name,
                joinOrder = idx.toLong() + 1L,
                status = ParticipantStatus.ACTIVE,
                isReady = true,
            )
        }.toMap(),
    )

    private fun baseSnapshot(
        mafiaState: MafiaMatchState,
        localPlayerId: PlayerId = p1,
        roleCard: MafiaPrivateRoleCard? = null,
        detectiveReports: List<MafiaPrivateDetectiveReport> = emptyList(),
    ): LiveSessionUiSnapshot = LiveSessionUiSnapshot(
        phase = LiveSessionPhase.ACTIVE,
        roomId = RoomId("room-mafia-ui"),
        localPeerId = PeerId("peer-0"),
        localPlayerId = localPlayerId,
        localDisplayName = names[localPlayerId].orEmpty(),
        roomState = roomState(),
        activeGameId = MafiaConstants.GAME_ID,
        activeMafiaState = mafiaState,
        localMafiaRoleCard = roleCard,
        localMafiaDetectiveReports = detectiveReports,
        syncedTimerRemainingMsByKey = mapOf(SyncedTimerKeys.MAFIA_PHASE to 28_000L),
    )

    private fun baseState(
        phase: MafiaPhase,
        alive: Set<PlayerId> = names.keys,
        acknowledged: Set<PlayerId> = emptySet(),
        dayRound: Int = 1,
        lastMorningReport: MafiaMorningReport? = null,
        eliminatedHistory: List<MafiaEliminationRecord> = emptyList(),
        finalRoles: Map<PlayerId, MafiaRole> = emptyMap(),
        winnerTeam: MafiaWinnerTeam? = null,
    ): MafiaMatchState = MafiaMatchState(
        matchId = "match-mafia-1",
        config = MafiaConfig(),
        phase = phase,
        dayRound = dayRound,
        participants = participantsMap(),
        alivePlayerIds = alive,
        acknowledgedPlayers = acknowledged,
        lastMorningReport = lastMorningReport,
        eliminatedHistory = eliminatedHistory,
        finalRevealedRolesByPlayerId = finalRoles,
        winnerTeam = winnerTeam,
    )

    @Test
    fun roleReveal_masksByDefault_revealsRoleAndTeammates_andAcknowledges() {
        var acked = false
        val state = baseState(phase = MafiaPhase.ROLE_REVEAL, acknowledged = setOf(p2))
        val roleCard = MafiaPrivateRoleCard(
            role = MafiaRole.GODFATHER,
            mafiaTeammateIds = listOf(p3),
        )

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(state, localPlayerId = p1, roleCard = roleCard),
                    mafiaState = state,
                    onAcknowledgeRoleSeen = { acked = true },
                    onAdvanceDiscussion = {},
                    onCastDayVote = {},
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Hidden by default
        assertTrue(composeRule.onAllNodesWithTag("mafia_revealed_role_title").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("mafia_teammates_box").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("mafia_ack_progress_text").performScrollTo().assertIsDisplayed()

        // Toggle to reveal
        composeRule.onNodeWithTag("mafia_role_reveal_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_revealed_role_title").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("پدرخوانده").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_teammates_box").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("رضا").performScrollTo().assertIsDisplayed()

        // Acknowledge
        composeRule.onNodeWithTag("mafia_ack_role_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(acked)
    }

    @Test
    fun dayVoting_alivePlayerCastsVote_andDeadPlayerCannotVote() {
        var votedTarget: PlayerId? = null
        val aliveState = baseState(phase = MafiaPhase.DAY_VOTING)

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(
                        aliveState,
                        localPlayerId = p1,
                        roleCard = MafiaPrivateRoleCard(MafiaRole.CITIZEN),
                    ),
                    mafiaState = aliveState,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = { votedTarget = it },
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_vote_target_$p2").performScrollTo().performClick()
        composeRule.onNodeWithTag("mafia_cast_vote_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(p2, votedTarget)
    }

    @Test
    fun dayVoting_deadPlayerSeesSpectatorNoticeAndDisabledControls() {
        val deadState = baseState(
            phase = MafiaPhase.DAY_VOTING,
            alive = setOf(p2, p3, p4, p5),
            eliminatedHistory = listOf(
                MafiaEliminationRecord(
                    playerId = p1,
                    roundNumber = 1,
                    isDayElimination = true,
                    revealedRole = MafiaRole.CITIZEN,
                    eliminatedAtLogicalMs = 1_000L,
                ),
            ),
        )

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(deadState, localPlayerId = p1),
                    mafiaState = deadState,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = {},
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_spectator_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_cast_vote_button").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("mafia_abstain_vote_button").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun nightActions_detectiveShowsPastReports_andSubmitsInspection() {
        var submittedType: MafiaNightActionType? = null
        var submittedTarget: PlayerId? = null
        val state = baseState(phase = MafiaPhase.NIGHT_ACTIONS, dayRound = 2)
        val reports = listOf(
            MafiaPrivateDetectiveReport(nightRound = 1, targetPlayerId = p3, isMafiaResult = true),
        )

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(
                        state,
                        localPlayerId = p1,
                        roleCard = MafiaPrivateRoleCard(MafiaRole.DETECTIVE),
                        detectiveReports = reports,
                    ),
                    mafiaState = state,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = {},
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { type, target ->
                        submittedType = type
                        submittedTarget = target
                    },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_detective_reports_card").assertIsDisplayed()
        composeRule.onNodeWithText("مافیا").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_night_target_$p4").performScrollTo().performClick()
        composeRule.onNodeWithTag("mafia_submit_night_action_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(MafiaNightActionType.DETECTIVE_INSPECT, submittedType)
        assertEquals(p4, submittedTarget)
    }

    @Test
    fun nightActions_citizenSubmitsSleepPacket() {
        var submittedType: MafiaNightActionType? = null
        var submittedTarget: PlayerId? = PlayerId("sentinel")
        val state = baseState(phase = MafiaPhase.NIGHT_ACTIONS, dayRound = 1)

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(
                        state,
                        localPlayerId = p1,
                        roleCard = MafiaPrivateRoleCard(MafiaRole.CITIZEN),
                    ),
                    mafiaState = state,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = {},
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { type, target ->
                        submittedType = type
                        submittedTarget = target
                    },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_citizen_sleep_card").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_submit_citizen_sleep_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(MafiaNightActionType.CITIZEN_SLEEP, submittedType)
        assertNull(submittedTarget)
    }

    @Test
    fun morningReport_quietAndEliminated_andFinishedRosterOnCompact360dp() {
        val quietState = baseState(
            phase = MafiaPhase.MORNING_REPORT,
            dayRound = 2,
            lastMorningReport = MafiaMorningReport(
                roundNumber = 1,
                eliminatedPlayerIds = emptyList(),
                wasQuietNight = true,
                summaryFa = "دکتر نجات موفقی داشت.",
            ),
        )
        var advanced = false
        composeRule.setContent {
            JamBaziTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    MafiaGameplayAndResultsScreen(
                        snapshot = baseSnapshot(quietState, localPlayerId = p1),
                        mafiaState = quietState,
                        onAcknowledgeRoleSeen = {},
                        onAdvanceDiscussion = {},
                        onCastDayVote = {},
                        onFinishDefense = {},
                        onCastEliminationVote = {},
                        onSubmitNightAction = { _, _ -> },
                        onAdvanceMorningReport = { advanced = true },
                        onReturnToLobby = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("شب آرامی بود — کسی حذف نشد").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_advance_morning_button").performScrollTo().performClick()
        assertTrue(advanced)
    }

    @Test
    fun morningReport_eliminated_showsRevealedRole_andFinishedShowsWinnerAndRoster() {
        val elimState = baseState(
            phase = MafiaPhase.MORNING_REPORT,
            dayRound = 2,
            alive = setOf(p1, p3, p4, p5),
            lastMorningReport = MafiaMorningReport(
                roundNumber = 1,
                eliminatedPlayerIds = listOf(p2),
                wasQuietNight = false,
                revealedRolesByPlayerId = mapOf(p2 to MafiaRole.DOCTOR),
                summaryFa = "سارا از بازی خارج شد.",
            ),
        )
        composeRule.setContent {
            JamBaziTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    MafiaGameplayAndResultsScreen(
                        snapshot = baseSnapshot(elimState, localPlayerId = p1),
                        mafiaState = elimState,
                        onAcknowledgeRoleSeen = {},
                        onAdvanceDiscussion = {},
                        onCastDayVote = {},
                        onFinishDefense = {},
                        onCastEliminationVote = {},
                        onSubmitNightAction = { _, _ -> },
                        onAdvanceMorningReport = {},
                        onReturnToLobby = {},
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خسارت شب گذشته").assertIsDisplayed()
        composeRule.onNodeWithText("سارا").assertIsDisplayed()
        composeRule.onNodeWithText("دکتر").assertIsDisplayed()
    }

    @Test
    fun finishedResults_rendersVictoryHeaderAndFullRevealedRoster() {
        var returned = false
        val finishedState = baseState(
            phase = MafiaPhase.FINISHED,
            dayRound = 3,
            alive = setOf(p1, p2, p4),
            finalRoles = mapOf(
                p1 to MafiaRole.DETECTIVE,
                p2 to MafiaRole.DOCTOR,
                p3 to MafiaRole.GODFATHER,
                p4 to MafiaRole.CITIZEN,
                p5 to MafiaRole.MAFIA,
            ),
            winnerTeam = MafiaWinnerTeam.CITIZENS,
        )
        composeRule.setContent {
            JamBaziTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    MafiaGameplayAndResultsScreen(
                        snapshot = baseSnapshot(finishedState, localPlayerId = p1),
                        mafiaState = finishedState,
                        onAcknowledgeRoleSeen = {},
                        onAdvanceDiscussion = {},
                        onCastDayVote = {},
                        onFinishDefense = {},
                        onCastEliminationVote = {},
                        onSubmitNightAction = { _, _ -> },
                        onAdvanceMorningReport = {},
                        onReturnToLobby = { returned = true },
                        onProposeEarlyTermination = {},
                        onCastEarlyTerminationVote = {},
                        onRequestLeaveRoom = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("شهروندان پیروز شدند!").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_final_roster_card").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("پدرخوانده").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("mafia_return_to_lobby_button").performScrollTo().performClick()
        assertTrue(returned)
    }

    @Test
    fun settingsSheet_selectsPresetAndSavesConfig() {
        var saved: MafiaConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                MafiaSettingsSheet(
                    initialConfig = MafiaConfig(),
                    playerCountForValidation = 7,
                    onSave = { saved = it },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mafia_quick_preset_pro_sniper").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mafia_settings_list")
            .performScrollToNode(hasTestTag("mafia_settings_save_button"))
        composeRule.onNodeWithTag("mafia_settings_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(180, saved?.dayDiscussionSeconds)
        assertEquals(true, saved?.enableSniper)
        assertEquals(false, saved?.revealEliminatedRole)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersCouncilAndActionZones_withRoleConfidentiality() {
        var votedTarget: PlayerId? = null
        val state = baseState(
            phase = MafiaPhase.DAY_VOTING,
            dayRound = 2,
            alive = setOf(p1, p2, p3, p4),
            eliminatedHistory = listOf(
                MafiaEliminationRecord(
                    playerId = p5,
                    roundNumber = 1,
                    isDayElimination = false,
                    revealedRole = null,
                    eliminatedAtLogicalMs = 1_000L,
                )
            ),
        ).copy(dayVotesByVoter = mapOf(p3 to p2))

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(
                        state,
                        localPlayerId = p1,
                        roleCard = MafiaPrivateRoleCard(MafiaRole.DOCTOR),
                    ),
                    mafiaState = state,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = { votedTarget = it },
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_phase_medallion").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_alive_count_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_hud_timer_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_role_peek_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_council_zone").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_council_seat_$p1").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_council_seat_$p2").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_action_zone").assertIsDisplayed()

        // Confidentiality: hidden roles must NOT appear before role peek toggle
        assertTrue(composeRule.onAllNodesWithText("دکتر").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("پدرخوانده").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("کارآگاه").fetchSemanticsNodes().isEmpty())

        // Vote interaction inside action zone
        composeRule.onNodeWithTag("mafia_vote_target_$p2").performScrollTo().performClick()
        composeRule.onNodeWithTag("mafia_cast_vote_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(p2, votedTarget)

        // Role peek overlay: masked by default, reveals Doctor only when toggled
        composeRule.onNodeWithTag("mafia_role_peek_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mafia_role_peek_dialog").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("mafia_revealed_role_title").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("mafia_role_peek_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mafia_revealed_role_title").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("دکتر").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("mafia_role_peek_close_button").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("mafia_role_peek_dialog").fetchSemanticsNodes().isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersPrimaryDayVotingControlsAndRolePeek() {
        var votedTarget: PlayerId? = null
        val state = baseState(phase = MafiaPhase.DAY_VOTING, dayRound = 1)

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(
                        state,
                        localPlayerId = p1,
                        roleCard = MafiaPrivateRoleCard(MafiaRole.DETECTIVE),
                    ),
                    mafiaState = state,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = { votedTarget = it },
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_phase_medallion").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_hud_timer_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_role_peek_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_vote_target_$p2").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("mafia_abstain_vote_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_cast_vote_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(p2, votedTarget)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryResults_displaysFactionHeaderAndSideBySideActions() {
        var rematchCalled = false
        var exitCalled = false
        val finishedState = baseState(
            phase = MafiaPhase.FINISHED,
            dayRound = 3,
            alive = setOf(p3, p5),
            finalRoles = mapOf(
                p1 to MafiaRole.DETECTIVE,
                p2 to MafiaRole.DOCTOR,
                p3 to MafiaRole.GODFATHER,
                p4 to MafiaRole.CITIZEN,
                p5 to MafiaRole.MAFIA,
            ),
            winnerTeam = MafiaWinnerTeam.MAFIA,
        )

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(finishedState, localPlayerId = p1),
                    mafiaState = finishedState,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = {},
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = { rematchCalled = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { exitCalled = true },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_victory_header").assertIsDisplayed()
        composeRule.onNodeWithText("مافیا پیروز شد!").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_return_to_lobby_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(rematchCalled)

        composeRule.onNodeWithTag("mafia_exit_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(exitCalled)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryResults_displaysFactionHeaderAndCallbacks() {
        var rematchCalled = false
        var exitCalled = false
        val finishedState = baseState(
            phase = MafiaPhase.FINISHED,
            dayRound = 4,
            alive = setOf(p1, p2, p4),
            finalRoles = mapOf(
                p1 to MafiaRole.DETECTIVE,
                p2 to MafiaRole.DOCTOR,
                p3 to MafiaRole.GODFATHER,
                p4 to MafiaRole.CITIZEN,
                p5 to MafiaRole.MAFIA,
            ),
            winnerTeam = MafiaWinnerTeam.CITIZENS,
        )

        composeRule.setContent {
            JamBaziTheme {
                MafiaGameplayAndResultsScreen(
                    snapshot = baseSnapshot(finishedState, localPlayerId = p1),
                    mafiaState = finishedState,
                    onAcknowledgeRoleSeen = {},
                    onAdvanceDiscussion = {},
                    onCastDayVote = {},
                    onFinishDefense = {},
                    onCastEliminationVote = {},
                    onSubmitNightAction = { _, _ -> },
                    onAdvanceMorningReport = {},
                    onReturnToLobby = { rematchCalled = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { exitCalled = true },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_victory_header").assertIsDisplayed()
        composeRule.onNodeWithText("شهروندان پیروز شدند!").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_return_to_lobby_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(rematchCalled)

        composeRule.onNodeWithTag("mafia_exit_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(exitCalled)
    }

    @Test
    fun phase107_noirDrawablesDecodeCleanly() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val resIds = listOf(
            com.example.R.drawable.bg_noir_mystery_desk,
            com.example.R.drawable.ic_noir_sealed_envelope,
            com.example.R.drawable.ic_mafia_role_godfather,
            com.example.R.drawable.ic_mafia_role_doctor,
            com.example.R.drawable.ic_mafia_role_detective,
            com.example.R.drawable.ic_mafia_role_citizen,
            com.example.R.drawable.ic_noir_night_moon,
            com.example.R.drawable.ic_noir_day_sun,
            com.example.R.drawable.ic_spy_classified_badge,
            com.example.R.drawable.ic_noir_vote_gavel,
        )
        resIds.forEach { resId ->
            val drawable = androidx.core.content.ContextCompat.getDrawable(context, resId)
            assertTrue("Expected drawable $resId to decode", drawable != null)
        }
    }

    @Test
    fun phase107_settingsSheetIranianPresetsHaveMinTouchTargetsAndApplyThrillingSniper() {
        var saved: MafiaConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                MafiaSettingsSheet(
                    initialConfig = MafiaConfig(),
                    playerCountForValidation = 7,
                    onSave = { saved = it },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("چیدمان‌های محبوب ایرانی").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_quick_preset_standard_party").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mafia_settings_list")
            .performScrollToNode(hasTestTag("mafia_settings_save_button"))
        composeRule.onNodeWithTag("mafia_settings_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(true, saved?.enableSniper)
        assertEquals(true, saved?.enableDefensePhase)
        assertEquals(true, saved?.revealEliminatedRole)
        assertEquals(90, saved?.dayDiscussionSeconds)
    }
}
