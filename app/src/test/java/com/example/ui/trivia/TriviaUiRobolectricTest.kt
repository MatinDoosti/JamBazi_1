package com.example.ui.trivia

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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

    private fun createClassicMachine(playerCount: Int = 1): Pair<TriviaStateMachine, List<PlayerId>> {
        val names = listOf("شما", "سارا", "علی", "نگار")
        val participants = (0 until playerCount).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p${idx + 1}"),
                displayName = names[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        val sm = TriviaStateMachine(
            config = TriviaRulesConfig(
                variant = TriviaVariant.CLASSIC_10,
                playMode = TriviaPlayMode.SIMULTANEOUS
            ),
            initialParticipants = participants,
            matchSeed = byteArrayOf(10, 20, 30, 40, 50, 60, 70, 80)
        )
        return sm to participants.map { it.playerId }
    }

    private fun playToMatchFinished(sm: TriviaStateMachine, players: List<PlayerId>) {
        var safety = 0
        while (sm.state.phase != TriviaPhase.MATCH_FINISHED && safety < 30) {
            safety++
            val q = sm.state.currentQuestion ?: break
            val qIdx = sm.state.currentQuestionIndex
            players.forEachIndexed { idx, pid ->
                val chosen = if (idx == 0) q.correctIndex else (q.correctIndex + 1) % q.options.size
                sm.applyCommandForActor(pid, TriviaCommand.SubmitAnswer(qIdx, chosen, 1200L + idx * 300L))
            }
            if (sm.state.phase == TriviaPhase.ANSWER_REVEAL) {
                sm.applyCommandForActor(players.first(), TriviaCommand.AdvanceRound())
            }
        }
        assertEquals(TriviaPhase.MATCH_FINISHED, sm.state.phase)
    }

    @Test
    fun rendersQuestionCardUsesFiftyFiftyAndRevealsFunFact() {
        val (sm, players) = createClassicMachine(playerCount = 1)
        val p1 = players.first()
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

        composeRule.onNodeWithTag("trivia_question_prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_option_0").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_option_3").assertIsDisplayed()

        composeRule.onNodeWithTag("trivia_lifeline_${TriviaLifeline.FIFTY_FIFTY.wireCode}").performClick()
        composeRule.waitForIdle()
        assertEquals(2, sm.state.eliminatedOptionIndicesByPlayer[p1].orEmpty().size)

        val correctIdx = requireNotNull(sm.state.currentQuestion).correctIndex
        composeRule.onNodeWithTag("trivia_option_$correctIdx").performClick()
        composeRule.waitForIdle()

        assertEquals(TriviaPhase.ANSWER_REVEAL, sm.state.phase)
        assertTrue((sm.state.playersById[p1]?.score ?: 0) >= 100)
        composeRule.onNodeWithTag("trivia_fun_fact_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_next_round_btn").assertIsDisplayed()
    }

    @Test
    fun wrongAnswerReveal_displaysCorrectAndWrongStateAndAdvanceRound() {
        val (sm, players) = createClassicMachine(playerCount = 1)
        val p1 = players.first()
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

        val firstQ = requireNotNull(sm.state.currentQuestion)
        val wrongIdx = (firstQ.correctIndex + 1) % firstQ.options.size
        composeRule.onNodeWithTag("trivia_option_$wrongIdx").performClick()
        composeRule.waitForIdle()

        assertEquals(TriviaPhase.ANSWER_REVEAL, sm.state.phase)
        assertEquals(0, sm.state.playersById[p1]?.score ?: -1)
        composeRule.onNodeWithTag("trivia_fun_fact_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_next_round_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("trivia_next_round_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(TriviaPhase.QUESTION_ACTIVE, sm.state.phase)
        assertEquals(1, sm.state.currentQuestionIndex)
        composeRule.onNodeWithTag("trivia_question_prompt").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollQuizStudio_rendersQuestionTimerLifelinesAndAll4Options() {
        val (sm, players) = createClassicMachine(playerCount = 3)
        val p1 = players.first()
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
                        onPickCategory = {},
                        onAdvanceRound = {},
                        onTimeout = {},
                        onExit = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("trivia_exit_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_timer_seconds").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_question_prompt").assertIsDisplayed()
        TriviaLifeline.entries.forEach { lifeline ->
            composeRule.onNodeWithTag("trivia_lifeline_${lifeline.wireCode}").assertIsDisplayed()
        }
        (0..3).forEach { idx ->
            composeRule.onNodeWithTag("trivia_option_$idx").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersQuestionAll4OptionsTimerAndLifelinesWithoutClipping() {
        val (sm, players) = createClassicMachine(playerCount = 3)
        val p1 = players.first()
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
                        onPickCategory = {},
                        onAdvanceRound = {},
                        onTimeout = {},
                        onExit = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("trivia_exit_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_timer_seconds").assertIsDisplayed()
        composeRule.onNodeWithTag("trivia_question_prompt").assertIsDisplayed()
        TriviaLifeline.entries.forEach { lifeline ->
            composeRule.onNodeWithTag("trivia_lifeline_${lifeline.wireCode}").assertIsDisplayed()
        }
        (0..3).forEach { idx ->
            composeRule.onNodeWithTag("trivia_option_$idx").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryPodium_displaysStandingsAndSideBySideActions() {
        val (sm, players) = createClassicMachine(playerCount = 4)
        playToMatchFinished(sm, players)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TriviaGameplayScreen(
                        state = sm.state,
                        viewerPlayerId = players.first(),
                        onSubmitAnswer = { _, _, _ -> },
                        onUseLifeline = {},
                        onPickCategory = {},
                        onAdvanceRound = {},
                        onTimeout = {},
                        onRematch = {},
                        onExit = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("trivia_podium_title").assertIsDisplayed()
        val rematchBounds = composeRule.onNodeWithTag("trivia_rematch_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val exitBounds = composeRule.onNodeWithTag("trivia_podium_exit_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(rematchBounds.top.value, exitBounds.top.value, 6f)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryPodium_displaysStandingsAndCallbacks() {
        val (sm, players) = createClassicMachine(playerCount = 4)
        playToMatchFinished(sm, players)
        var rematchCount = 0
        var exitCount = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TriviaGameplayScreen(
                        state = sm.state,
                        viewerPlayerId = players.first(),
                        onSubmitAnswer = { _, _, _ -> },
                        onUseLifeline = {},
                        onPickCategory = {},
                        onAdvanceRound = {},
                        onTimeout = {},
                        onRematch = { rematchCount++ },
                        onExit = { exitCount++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("trivia_podium_title").assertIsDisplayed()
        val rematchBounds = composeRule.onNodeWithTag("trivia_rematch_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val exitBounds = composeRule.onNodeWithTag("trivia_podium_exit_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(rematchBounds.top.value, exitBounds.top.value, 6f)

        composeRule.onNodeWithTag("trivia_rematch_btn").performClick()
        composeRule.onNodeWithTag("trivia_podium_exit_btn").performClick()
        assertEquals(1, rematchCount)
        assertEquals(1, exitCount)
    }
}
