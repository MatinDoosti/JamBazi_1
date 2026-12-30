package com.example.ui.tournament

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.domain.model.MatchPlayMode
import com.example.domain.model.PartyTournamentArchive
import com.example.domain.model.PartyTournamentEngine
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.TournamentLegStatus
import com.example.domain.model.TournamentScoringPreset
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.game.uno.UnoConstants
import com.example.ui.home.HomeViewModel
import com.example.ui.passandplay.PassAndPlaySessionController
import com.example.ui.passandplay.PassAndPlayViewModel
import com.example.ui.theme.JamBaziTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class PartyTournamentUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setupScreen_withThreePlayers_excludesChaharBarg_andSavesTwoLegTournament() {
        runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        val roster = SavedPartyRoster(
            id = "r_trio",
            name = "سه‌تایی‌ها",
            playerNames = listOf("سارا", "علی", "مریم"),
            updatedAtEpochMs = 1_700_000_000_000L
        )
        var createdCount = 0

        composeRule.setContent {
            val scope = rememberCoroutineScope()
            JamBaziTheme {
                PartyTournamentSetupScreen(
                    savedRosters = listOf(roster),
                    hasCompletedHistory = false,
                    onCreateTournament = { created ->
                        createdCount += 1
                        scope.launch { repo.saveActiveTournament(created) }
                    },
                    onOpenHistory = {},
                    onNavigateBack = {},
                    initialPlayerNames = listOf("سارا", "علی", "مریم"),
                    initialLineupSeed = 77L
                )
            }
        }
        composeRule.waitForIdle()

        // Switch leg count to 2
        composeRule.onNodeWithTag("tournament_setup_list")
            .performScrollToNode(hasTestTag("tournament_leg_count_2"))
        composeRule.onNodeWithTag("tournament_leg_count_2")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        // Open game picker for leg 0 and verify chahar_barg (2 or 4 only) is excluded for 3 players
        composeRule.onNodeWithTag("tournament_setup_list")
            .performScrollToNode(hasTestTag("tournament_leg_slot_0"))
        composeRule.onNodeWithTag("tournament_leg_slot_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tournament_game_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_pick_game_${ChaharBargConstants.GAME_ID}")
            .assertDoesNotExist()
        composeRule.onNodeWithTag("tournament_pick_game_${UnoConstants.GAME_ID}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        // Create tournament
        composeRule.onNodeWithTag("tournament_start_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(1, createdCount)
        val saved = repo.partyTournamentArchive.first().activeTournament
        assertNotNull(saved)
        assertEquals(3, saved!!.players.size)
        assertEquals(2, saved.legs.size)
        assertEquals(UnoConstants.GAME_ID, saved.legs.first().gameId)
        assertTrue(saved.legs.none { it.gameId == ChaharBargConstants.GAME_ID })
        }
    }

    @Test
    fun hubScreen_recordsTeamMultiWinnerAndSkipsFinalLeg_showsChampionPodium() {
        runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        val initial = PartyTournamentEngine.createTournament(
            titleFa = "جام شب جمعه",
            playerNames = listOf("آرش", "بهار", "کیان", "نگار"),
            gameIds = listOf("codenames", "uno"),
            scoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
            nowEpochMs = 1_700_000_000_000L,
            tournamentId = "tour_ui_1"
        )
        repo.saveActiveTournament(initial)

        composeRule.setContent {
            val archive by repo.partyTournamentArchive.collectAsState(initial = PartyTournamentArchive())
            val scope = rememberCoroutineScope()
            JamBaziTheme {
                PartyTournamentHubScreen(
                    archive = archive,
                    onLaunchLeg = { _, _, _, _ -> },
                    onRecordLegResult = { legIndex, winnerIds, runnerUpIds, noteFa ->
                        scope.launch {
                            repo.recordTournamentLegResult(
                                legIndex = legIndex,
                                winnerPlayerIds = winnerIds,
                                runnerUpPlayerIds = runnerUpIds,
                                summaryNoteFa = noteFa,
                                nowEpochMs = 1_700_000_050_000L
                            )
                        }
                    },
                    onSkipLeg = { legIndex ->
                        scope.launch {
                            repo.skipTournamentLeg(legIndex = legIndex, nowEpochMs = 1_700_000_090_000L)
                        }
                    },
                    onAbandonTournament = {},
                    onStartNewTournament = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Standings visible
        composeRule.onNodeWithTag("tournament_hub_list")
            .performScrollToNode(hasTestTag("tournament_standings_card"))
        composeRule.onNodeWithTag("tournament_standings_card").assertIsDisplayed()

        // Open manual record dialog for team game Codenames and pick 2 winners
        composeRule.onNodeWithTag("tournament_hub_list")
            .performScrollToNode(hasTestTag("tournament_manual_record_button"))
        composeRule.onNodeWithTag("tournament_manual_record_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tournament_record_leg_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_winner_chip_tp_1").performClick()
        composeRule.onNodeWithTag("tournament_winner_chip_tp_2").performClick()
        composeRule.waitForIdle()
        // Team game hides runner-up chips
        composeRule.onNodeWithTag("tournament_runner_up_chip_tp_3").assertDoesNotExist()
        composeRule.onNodeWithTag("tournament_confirm_record_button").performClick()
        composeRule.waitForIdle()

        val afterLeg1 = repo.partyTournamentArchive.first().activeTournament!!
        assertEquals(TournamentLegStatus.COMPLETED, afterLeg1.legs[0].status)
        assertEquals(listOf("tp_1", "tp_2"), afterLeg1.legs[0].winnerPlayerIds)
        assertEquals(3, afterLeg1.legs[0].pointsAwardedByPlayerId["tp_1"])
        assertEquals(3, afterLeg1.legs[0].pointsAwardedByPlayerId["tp_2"])
        assertEquals(1, afterLeg1.legs[0].pointsAwardedByPlayerId["tp_3"])

        // Skip final leg -> transitions to Champion Podium + archives history
        composeRule.onNodeWithTag("tournament_hub_list")
            .performScrollToNode(hasTestTag("tournament_skip_leg_button"))
        composeRule.onNodeWithTag("tournament_skip_leg_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tournament_hub_list")
            .performScrollToNode(hasTestTag("tournament_podium_section"))
        composeRule.onNodeWithTag("tournament_podium_section").assertIsDisplayed()
        composeRule.onNodeWithText("سکوی قهرمانی جام دورهمی").assertIsDisplayed()

        val finishedArchive = repo.partyTournamentArchive.first()
        assertTrue(finishedArchive.activeTournament!!.isFinished)
        assertEquals(1, finishedArchive.completedHistory.size)
        assertEquals(listOf("آرش", "بهار"), finishedArchive.completedHistory.first().championNames)
        }
    }

    @Test
    fun hubScreen_autoOpensPrefilledDialogFromCompletedPassAndPlayMatch() {
        val state = PartyTournamentEngine.createTournament(
            titleFa = "جام تست",
            playerNames = listOf("سارا", "علی"),
            gameIds = listOf(DotsAndBoxesConstants.GAME_ID, UnoConstants.GAME_ID),
            tournamentId = "tour_return_1"
        )
        val matchRecord = PlayerMatchRecord(
            matchId = "pnp:dots_and_boxes:1",
            gameId = DotsAndBoxesConstants.GAME_ID,
            mode = MatchPlayMode.PASS_AND_PLAY,
            didLocalPlayerWin = false,
            winnerDisplayName = "علی",
            playerCount = 2,
            completedAtEpochMs = 1_700_000_000_000L
        )
        val (winnerIds, noteFa) = PartyTournamentEngine.extractWinnersFromPassAndPlayMatch(
            matchRecord = matchRecord,
            tournamentPlayers = state.players
        )
        val pendingReturn = PendingTournamentLegReturn(
            tournamentId = state.tournamentId,
            legIndex = 0,
            gameId = DotsAndBoxesConstants.GAME_ID,
            extractedWinnerIds = winnerIds,
            summaryNoteFa = noteFa
        )

        var recordedWinners: List<String> = emptyList()
        var consumed = false

        composeRule.setContent {
            var activeReturn by remember { mutableStateOf<PendingTournamentLegReturn?>(pendingReturn) }
            JamBaziTheme {
                PartyTournamentHubScreen(
                    archive = PartyTournamentArchive(activeTournament = state),
                    pendingLegReturn = activeReturn,
                    onConsumePendingLegReturn = {
                        consumed = true
                        activeReturn = null
                    },
                    onLaunchLeg = { _, _, _, _ -> },
                    onRecordLegResult = { _, winners, _, _ -> recordedWinners = winners },
                    onSkipLeg = {},
                    onAbandonTournament = {},
                    onStartNewTournament = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tournament_record_leg_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_record_note_banner")
            .assertIsDisplayed()
            .assertTextContains("علی", substring = true)
        // Confirm immediately without tapping any winner chip (pre-filled from bridge!)
        composeRule.onNodeWithTag("tournament_confirm_record_button").performClick()
        composeRule.waitForIdle()

        assertTrue(consumed)
        assertEquals(listOf("tp_2"), recordedWinners)
    }

    @Test
    fun homeScreen_showsTournamentTileAndActiveResumeBadgeWhenUnfinished() {
        runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        val registry = DefaultGameRegistry.create()
        val active = PartyTournamentEngine.createTournament(
            titleFa = "جام پاییز",
            playerNames = listOf("سارا", "علی"),
            gameIds = listOf(DotsAndBoxesConstants.GAME_ID, UnoConstants.GAME_ID),
            tournamentId = "tour_home_1"
        )
        repo.saveActiveTournament(active)
        val homeVm = HomeViewModel(gameRegistry = registry, appPreferencesRepository = repo)

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = repo,
                homeViewModel = homeVm
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("home_tournament_tile"))
        composeRule.onNodeWithTag("home_tournament_tile").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tournament_active_badge")
            .assertIsDisplayed()
            .assertTextContains("فعال")

        // Tapping opens active Tournament Hub directly
        composeRule.onNodeWithTag("home_tournament_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tournament_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_hub_title").assertTextContains("جام پاییز")
        }
    }

    @Test
    fun appRoot_launchTournamentLeg_finishPassAndPlay_returnsWithPrefilledDialog_andUnfinishedExitSkipsDialog() {
        runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        val registry = DefaultGameRegistry.create()
        val active = PartyTournamentEngine.createTournament(
            titleFa = "جام کامل",
            playerNames = listOf("سارا", "علی"),
            gameIds = listOf(DotsAndBoxesConstants.GAME_ID, UnoConstants.GAME_ID),
            tournamentId = "tour_bridge_1"
        )
        repo.saveActiveTournament(active)
        val homeVm = HomeViewModel(gameRegistry = registry, appPreferencesRepository = repo)
        val pnpVm = PassAndPlayViewModel(appPreferencesRepository = repo)

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = repo,
                homeViewModel = homeVm,
                passAndPlayViewModel = pnpVm
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_list")
            .performScrollToNode(hasTestTag("home_tournament_tile"))
        composeRule.onNodeWithTag("home_tournament_tile").performClick()
        composeRule.waitForIdle()

        // Launch leg 0 -> starts Pass-and-Play with exact tournament player names
        composeRule.onNodeWithTag("tournament_launch_leg_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_tournament_leg_badge").assertIsDisplayed()
        assertEquals(
            listOf("سارا", "علی"),
            pnpVm.uiState.value!!.playerNames.values.toList()
        )

        // Exit while UNFINISHED -> returns to Hub WITHOUT record dialog
        composeRule.onNodeWithTag("pnp_exit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("بازگشت به جدول جام").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_exit_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tournament_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_record_leg_dialog").assertDoesNotExist()

        // Launch again, finish match, and exit -> returns to Hub WITH pre-filled record dialog
        composeRule.onNodeWithTag("tournament_launch_leg_button").performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            finishDotsAndBoxesMatch(pnpVm.controller)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_exit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_exit_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tournament_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_record_leg_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("tournament_record_note_banner").assertIsDisplayed()
        }
    }

    private fun finishDotsAndBoxesMatch(controller: PassAndPlaySessionController) {
        val state0 = controller.uiState.value!!.snapshot.activeDotsAndBoxesState!!
        val rows = state0.config.dotsRows
        val cols = state0.config.dotsCols
        for (r in 0 until rows) {
            for (c in 0 until cols - 1) {
                if (controller.uiState.value?.isMatchFinished == true) return
                controller.claimDotsAndBoxesEdge(BoardEdge(EdgeOrientation.HORIZONTAL, r, c))
            }
        }
        for (r in 0 until rows - 1) {
            for (c in 0 until cols) {
                if (controller.uiState.value?.isMatchFinished == true) return
                controller.claimDotsAndBoxesEdge(BoardEdge(EdgeOrientation.VERTICAL, r, c))
            }
        }
    }
}
