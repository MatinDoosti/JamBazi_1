package com.example.ui.trivia

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.game.core.GameParticipantSnapshot
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaStateMachine
import com.example.game.trivia.TriviaVariant
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.JamBaziTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class TriviaUiRobolectricTest {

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

    @Test
    fun rendersQuestionCardUsesFiftyFiftyAndRevealsFunFact() {
        val p1 = PlayerId("p1")
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(
                variant = TriviaVariant.CLASSIC_10,
                playMode = TriviaPlayMode.SIMULTANEOUS
            ),
            initialParticipants = listOf(
                GameParticipantSnapshot(p1, "شما", 1L, ParticipantStatus.ACTIVE)
            ),
            matchSeed = byteArrayOf(10, 20, 30, 40, 50, 60, 70, 80)
        )
        val uiState = mutableStateOf(sm.state)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TriviaGameplayScreen(
                        state = uiState.value,
                        viewerPlayerId = p1,
                        onSubmitAnswer = { qIdx, optIdx, elapsed ->
                            sm.applyCommandForActor(p1, TriviaCommand.SubmitAnswer(qIdx, optIdx, elapsed))
                            uiState.value = sm.state
                        },
                        onUseLifeline = { lifeline ->
                            sm.applyCommandForActor(p1, TriviaCommand.UseLifeline(lifeline))
                            uiState.value = sm.state
                        },
                        onPickCategory = { cat ->
                            sm.applyCommandForActor(p1, TriviaCommand.PickCategory(cat))
                            uiState.value = sm.state
                        },
                        onAdvanceRound = {
                            sm.applyCommandForActor(p1, TriviaCommand.AdvanceRound())
                            uiState.value = sm.state
                        },
                        onTimeout = { qIdx ->
                            sm.applyCommandForActor(p1, TriviaCommand.TimeoutRound(qIdx))
                            uiState.value = sm.state
                        },
                        onExit = {}
                    )
                }
            }
        }

        // Question card & 4 options are displayed
        composeRule.onNodeWithTag("trivia_question_prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_option_0").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_option_3").assertIsDisplayed()

        // Tap 50/50 lifeline -> eliminates 2 wrong options
        composeRule.onNodeWithTag("trivia_lifeline_${TriviaLifeline.FIFTY_FIFTY.wireCode}").performClick()
        composeRule.waitForIdle()
        assertEquals(2, sm.state.eliminatedOptionIndicesByPlayer[p1].orEmpty().size)

        // Tap the correct option -> reveals fun fact banner
        val correctIdx = requireNotNull(sm.state.currentQuestion).correctIndex
        composeRule.onNodeWithTag("trivia_option_$correctIdx").performClick()
        composeRule.waitForIdle()

        assertEquals(TriviaPhase.ANSWER_REVEAL, sm.state.phase)
        assertTrue((sm.state.playersById[p1]?.score ?: 0) >= 100)
        composeRule.onNodeWithTag("trivia_fun_fact_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_next_round_btn").assertIsDisplayed()
    }
}
