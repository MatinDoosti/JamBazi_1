package com.example.ui.golyapooch

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.game.core.GameParticipantSnapshot
import com.example.game.golyapooch.GolYaPoochCommand
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.golyapooch.GolYaPoochStateMachine
import com.example.game.golyapooch.GolYaPoochVariant
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.JamBaziTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GolYaPoochUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        GamePacingConfig.instantForTests = true
    }

    @After
    fun tearDown() {
        GamePacingConfig.instantForTests = false
    }

    private fun duelParticipants() = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "علی", 2L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun hidingGuessingAndRevealFlow_updatesScoreboardAndShowsRoleSwapBanner() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.CLASSIC_DUEL_4),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        val uiState = mutableStateOf(sm.state)
        val viewer = mutableStateOf<PlayerId?>(sm.state.hiderPlayerId)

        composeRule.setContent {
            JamBaziTheme {
                GolYaPoochGameplayScreen(
                    state = uiState.value,
                    viewerPlayerId = viewer.value,
                    onHideGol = { idx ->
                        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(idx))
                        viewer.value = sm.state.guesserPlayerId
                        uiState.value = sm.state
                    },
                    onGuessGol = { idx, useTak ->
                        sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.GuessGol(idx, useTak))
                        uiState.value = sm.state
                    },
                    onEliminatePooch = { idx ->
                        sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.EliminatePooch(idx))
                        uiState.value = sm.state
                    },
                    onNextRound = {
                        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.NextRound())
                        viewer.value = sm.state.hiderPlayerId
                        uiState.value = sm.state
                    },
                    onExit = {}
                )
            }
        }

        // Phase 1: Hiding — both hands visible, tap hand 0 to hide Gol
        composeRule.onNodeWithTag("golyapooch_hand_0").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_hand_1").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_hand_0").performClick()
        composeRule.waitForIdle()
        assertEquals(GolYaPoochPhase.GUESSING, sm.state.phase)

        // Phase 2: Guessing — tap hand 0 (correct!)
        composeRule.onNodeWithTag("golyapooch_hand_0").performClick()
        composeRule.waitForIdle()
        assertEquals(GolYaPoochPhase.REVEAL, sm.state.phase)

        // Reveal banner shows role swap & next round button
        composeRule.onNodeWithText("نوبت عوض شد!").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_next_round_button").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_score_team_a").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_score_team_b").assertIsDisplayed()

        // Tap next round -> back to HIDING with round 2
        composeRule.onNodeWithTag("golyapooch_next_round_button").performClick()
        composeRule.waitForIdle()
        assertEquals(GolYaPoochPhase.HIDING, sm.state.phase)
        assertEquals(2, sm.state.roundNumber)
    }
}
