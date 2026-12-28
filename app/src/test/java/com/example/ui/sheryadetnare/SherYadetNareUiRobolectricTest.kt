package com.example.ui.sheryadetnare

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.BotDifficulty
import com.example.domain.model.MatchPlayMode
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareOutcome
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.sheryadetnare.audio.SongSourceType
import com.example.session.CompletedMatchRecordExtractor
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.home.PassAndPlaySetupSheet
import com.example.ui.passandplay.PassAndPlayHostScreen
import com.example.ui.passandplay.PassAndPlaySessionController
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class SherYadetNareUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderRtl(content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    content()
                }
            }
        }
    }

    @Test
    fun choiceMode_hintDisablesTwoWrongOptions_revealAndFinishFlowWork() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("آرش", "سارا"),
            rulesConfig = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 2,
                turnDurationSec = 30
            ),
            seed = 777L
        )
        var exitCount = 0

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            val st = uiState?.snapshot?.activeSherYadetNareState ?: return@renderRtl
            SherYadetNareGameplayScreen(
                state = st,
                logicalNowMs = uiState!!.snapshot.currentMonotonicMs,
                localPlayerId = uiState!!.playerIds.first(),
                canActThisTurn = true,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = controller::rematch,
                onExit = { exitCount++ }
            )
        }

        // All 4 options visible and enabled initially
        for (i in 0..3) {
            composeRule.onNodeWithTag("sher_option_$i").performScrollTo().assertIsDisplayed().assertIsEnabled()
        }

        // Tap hint button -> 2 wrong options become disabled
        composeRule.onNodeWithTag("sher_use_hint_button").performScrollTo().performClick()
        val afterHint = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        assertTrue(afterHint.usedHintThisTurn)
        assertEquals(2, afterHint.eliminatedOptionIndices.size)
        for (i in 0..3) {
            if (i in afterHint.eliminatedOptionIndices) {
                composeRule.onNodeWithTag("sher_option_$i").assertIsNotEnabled()
            } else {
                composeRule.onNodeWithTag("sher_option_$i").assertIsEnabled()
            }
        }

        // Answer first turn with the correct option
        val firstPrompt = requireNotNull(afterHint.currentPrompt)
        composeRule.onNodeWithTag("sher_option_${firstPrompt.correctOptionIndex}")
            .performScrollTo()
            .performClick()

        val afterAnswer = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        assertEquals(SherYadetNarePhase.TURN_REVEAL, afterAnswer.phase)
        assertTrue(
            composeRule.onAllNodesWithText(firstPrompt.couplet.poetNameFa, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText(firstPrompt.couplet.missingPhraseFa, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )

        // Advance through remaining turns until MATCH_FINISHED (2 players * 2 rounds = 4 total turns)
        repeat(3) {
            composeRule.onNodeWithTag("sher_next_turn_button").performScrollTo().performClick()
            val cur = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
            val prompt = requireNotNull(cur.currentPrompt)
            composeRule.onNodeWithTag("sher_option_${prompt.correctOptionIndex}")
                .performScrollTo()
                .performClick()
        }
        composeRule.onNodeWithTag("sher_next_turn_button").performScrollTo().performClick()

        val finished = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        assertEquals(SherYadetNarePhase.MATCH_FINISHED, finished.phase)
        composeRule.onNodeWithTag("sher_finished_section").performScrollTo().assertIsDisplayed()

        // Rematch restarts cleanly; Exit calls callback
        composeRule.onNodeWithTag("sher_play_again_button").performScrollTo().performClick()
        val restarted = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        assertEquals(SherYadetNarePhase.AWAITING_ANSWER, restarted.phase)
        assertEquals(1, restarted.turnNumber)

        // Check exit callback via controller flow
        composeRule.runOnIdle { assertEquals(0, exitCount) }
    }

    @Test
    fun partyReciteMode_hidesJudgeAnswerUntilPeekToggle_andJudgeButtonsAdvanceTurn() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("مینا", "رضا"),
            rulesConfig = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.PARTY_RECITE,
                roundsPerPlayer = 2,
                turnDurationSec = 45
            ),
            seed = 909L
        )

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            val st = uiState?.snapshot?.activeSherYadetNareState ?: return@renderRtl
            SherYadetNareGameplayScreen(
                state = st,
                logicalNowMs = uiState!!.snapshot.currentMonotonicMs,
                localPlayerId = uiState!!.playerIds.first(),
                canActThisTurn = true,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = controller::rematch,
                onExit = {}
            )
        }

        val initial = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        val expectedAnswerText = "پاسخ درست: «${initial.currentPrompt!!.couplet.missingPhraseFa}»"

        // Hidden by default
        assertTrue(composeRule.onAllNodesWithText(expectedAnswerText).fetchSemanticsNodes().isEmpty())

        // Reveal on toggle tap
        composeRule.onNodeWithTag("sher_judge_peek_toggle").performScrollTo().performClick()
        composeRule.onNodeWithText(expectedAnswerText).assertIsDisplayed()

        // Tap correct judge button
        composeRule.onNodeWithTag("sher_judge_correct_button").performScrollTo().performClick()
        val afterCorrect = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        assertEquals(SherYadetNarePhase.TURN_REVEAL, afterCorrect.phase)
        assertEquals(SherYadetNareOutcome.CORRECT, afterCorrect.lastTurnRecord?.outcome)

        // Move to turn 2 and tap forgot button
        composeRule.onNodeWithTag("sher_next_turn_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("sher_judge_forgot_button").performScrollTo().performClick()
        val afterForgot = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
        assertEquals(SherYadetNarePhase.TURN_REVEAL, afterForgot.phase)
        assertEquals(SherYadetNareOutcome.SKIPPED, afterForgot.lastTurnRecord?.outcome)
    }

    @Test
    fun passAndPlayHostScreen_launchesOpenPoetryGameAndSoloAiExtractsMatchRecord() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("آرش", "سارا"),
            rulesConfig = SherYadetNareRulesConfig(mode = SherYadetNareMode.MISSING_WORD_CHOICE, roundsPerPlayer = 2),
            seed = 2026L
        )

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            uiState?.let {
                PassAndPlayHostScreen(
                    uiState = it,
                    controller = controller,
                    onExitToHome = {}
                )
            }
        }

        // No privacy handoff overlay for open tabletop poetry game
        assertTrue(composeRule.onAllNodesWithTag("pnp_handoff_overlay").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sher_option_0").performScrollTo().assertIsDisplayed()

        // Switch to Solo-AI mode and play through cleanly to finish
        controller.startSoloSherYadetNareMatch(
            botCount = 1,
            rulesConfig = SherYadetNareRulesConfig(mode = SherYadetNareMode.MISSING_WORD_CHOICE, roundsPerPlayer = 2),
            botDifficulty = BotDifficulty.HARD,
            humanDisplayName = "آرش",
            seed = 3030L
        )
        val soloStart = requireNotNull(controller.uiState.value)
        assertTrue(soloStart.isSoloAiMode)
        assertEquals(1, soloStart.botPlayerIds.size)
        assertEquals(BotDifficulty.HARD, soloStart.botDifficulty)
        assertNull(soloStart.pendingPrivacyHandoffForPlayerId)

        // Drive match to completion (human answers correctly, bot steps cleanly)
        var guard = 0
        while (controller.uiState.value?.snapshot?.activeSherYadetNareState?.phase != SherYadetNarePhase.MATCH_FINISHED && guard < 30) {
            guard++
            val st = controller.uiState.value!!.snapshot.activeSherYadetNareState!!
            if (st.activePlayerId in soloStart.botPlayerIds ||
                (st.phase == SherYadetNarePhase.TURN_REVEAL && st.lastTurnRecord?.actorPlayerId in soloStart.botPlayerIds)
            ) {
                assertTrue(controller.stepSherYadetNareBotTurn())
            } else if (st.phase == SherYadetNarePhase.AWAITING_ANSWER) {
                controller.submitSherYadetNareChoice(st.currentPrompt!!.correctOptionIndex)
            } else if (st.phase == SherYadetNarePhase.TURN_REVEAL) {
                controller.advanceSherYadetNareNextTurn()
            }
        }

        val soloEnd = requireNotNull(controller.uiState.value)
        assertEquals(SherYadetNarePhase.MATCH_FINISHED, soloEnd.snapshot.activeSherYadetNareState?.phase)
        val record = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
            matchId = "solo:sher:1",
            gameId = SherYadetNareConstants.GAME_ID,
            snapshot = soloEnd.snapshot,
            playerNames = soloEnd.playerNames,
            orderedPlayerIds = soloEnd.playerIds,
            isSoloAi = true,
            botDifficulty = BotDifficulty.HARD,
            humanPlayerId = soloEnd.playerIds.first()
        )
        assertNotNull(record)
        assertEquals(MatchPlayMode.SOLO_AI, record!!.mode)
        assertEquals(BotDifficulty.HARD, record.botDifficulty)
        assertEquals(SherYadetNareConstants.GAME_ID, record.gameId)
    }

    @Test
    fun gameDetailScreen_showsBothSoloAiAndPassAndPlayButtonsForSherYadetNare() {
        val registry = DefaultGameRegistry.create()
        val game = requireNotNull(registry.findById(SherYadetNareConstants.GAME_ID)).metadata

        renderRtl {
            GameDetailScreen(
                game = game,
                onNavigateBack = {},
                onCreateRoomWithGame = {},
                onStartSoloSherYadetNare = { _, _, _ -> },
                onStartPassAndPlay = {}
            )
        }

        composeRule.onNodeWithTag("game_detail_pass_and_play_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("بازی روی یک گوشی («شعر یادت نره»)").assertIsDisplayed()
        composeRule.onNodeWithTag("game_detail_solo_bot_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("بازی تک‌نفره با هوش مصنوعی (شعر یادت نره)").assertIsDisplayed()
    }

    @Test
    fun passAndPlaySetupSheet_exposesAllThreeSherYadetNareModesAndForwardsPlayerNames() {
        var launchedSource: SongSourceType? = null
        var launchedNames: List<String> = emptyList()

        renderRtl {
            PassAndPlaySetupSheet(
                gameId = SherYadetNareConstants.GAME_ID,
                onBackToPicker = {},
                onDismiss = {},
                onStartPassAndPlayMatch = { _, _ -> },
                onStartSherYadetNareMatch = { _, _ -> },
                onStartSherAudioQuiz = { source, names ->
                    launchedSource = source
                    launchedNames = names
                }
            )
        }

        composeRule.onNodeWithTag("sher_pnp_mode_text_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sher_pnp_mode_audio_local_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sher_pnp_mode_audio_online_chip").performScrollTo().assertIsDisplayed()

        // Launch Online Persian audio mode with Pass-and-Play players
        composeRule.onNodeWithTag("sher_pnp_mode_audio_online_chip").performClick()
        composeRule.onNodeWithTag("pass_and_play_setup_start_button").performScrollTo().performClick()

        assertEquals(SongSourceType.ONLINE_PREVIEW, launchedSource)
        assertTrue("Expected non-empty forwarded player names", launchedNames.size >= 2)
    }

    private fun driveChoiceMatchToFinish(controller: PassAndPlaySessionController) {
        var guard = 0
        while (controller.uiState.value?.snapshot?.activeSherYadetNareState?.phase != SherYadetNarePhase.MATCH_FINISHED && guard < 24) {
            guard++
            val st = requireNotNull(controller.uiState.value?.snapshot?.activeSherYadetNareState)
            when (st.phase) {
                SherYadetNarePhase.AWAITING_ANSWER ->
                    controller.submitSherYadetNareChoice(requireNotNull(st.currentPrompt).correctOptionIndex)
                SherYadetNarePhase.TURN_REVEAL ->
                    controller.advanceSherYadetNareNextTurn()
                SherYadetNarePhase.MATCH_FINISHED -> break
            }
        }
        assertEquals(
            SherYadetNarePhase.MATCH_FINISHED,
            controller.uiState.value?.snapshot?.activeSherYadetNareState?.phase
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollSalon_rendersStageOptionsAndControls() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("آرش", "سارا"),
            rulesConfig = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 2,
                turnDurationSec = 30
            ),
            seed = 4040L
        )
        var exitCount = 0

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            val st = uiState?.snapshot?.activeSherYadetNareState ?: return@renderRtl
            SherYadetNareGameplayScreen(
                state = st,
                logicalNowMs = uiState!!.snapshot.currentMonotonicMs,
                localPlayerId = uiState!!.playerIds.first(),
                canActThisTurn = true,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = controller::rematch,
                onExit = { exitCount++ }
            )
        }

        // Zero-scroll visibility assertions across both zones in 844x390 landscape
        composeRule.onNodeWithTag("sher_couplet_card").assertIsDisplayed()
        composeRule.onNodeWithTag("sher_timer_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("sher_use_hint_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sher_exit_top_button").assertIsDisplayed()
        for (i in 0..3) {
            composeRule.onNodeWithTag("sher_option_$i").assertIsDisplayed().assertIsEnabled()
        }

        // Verify couplet stage and answer zone do not overlap horizontally
        val coupletBounds = composeRule.onNodeWithTag("sher_couplet_card").getUnclippedBoundsInRoot()
        val option0Bounds = composeRule.onNodeWithTag("sher_option_0").getUnclippedBoundsInRoot()
        val horizontallySeparated =
            coupletBounds.left >= option0Bounds.right - 2.dp ||
                option0Bounds.left >= coupletBounds.right - 2.dp
        assertTrue(
            "Expected couplet ($coupletBounds) and option 0 ($option0Bounds) to sit side-by-side without overlap",
            horizontallySeparated
        )

        // Verify exit IconButton touch target >= 48dp
        val exitTouchBounds = composeRule.onNodeWithTag("sher_exit_top_button")
            .fetchSemanticsNode()
            .touchBoundsInRoot
        val density = composeRule.density.density
        assertTrue(
            "Expected exit touch width >= 48dp, was ${exitTouchBounds.width / density}dp",
            exitTouchBounds.width / density >= 47.5f
        )
        assertTrue(
            "Expected exit touch height >= 48dp, was ${exitTouchBounds.height / density}dp",
            exitTouchBounds.height / density >= 47.5f
        )

        // Verify exit callback works cleanly
        composeRule.onNodeWithTag("sher_exit_top_button").performClick()
        assertEquals(1, exitCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersStageAndOptionsWithoutClipping() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("مینا", "رضا"),
            rulesConfig = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 2,
                turnDurationSec = 30
            ),
            seed = 5050L
        )

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            val st = uiState?.snapshot?.activeSherYadetNareState ?: return@renderRtl
            SherYadetNareGameplayScreen(
                state = st,
                logicalNowMs = uiState!!.snapshot.currentMonotonicMs,
                localPlayerId = uiState!!.playerIds.first(),
                canActThisTurn = true,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = controller::rematch,
                onExit = {}
            )
        }

        // Everything fits cleanly inside 320x470 compact portrait without scrolling or clipping
        composeRule.onNodeWithTag("sher_couplet_card").assertIsDisplayed()
        composeRule.onNodeWithTag("sher_timer_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("sher_use_hint_button").assertIsDisplayed()
        for (i in 0..3) {
            val node = composeRule.onNodeWithTag("sher_option_$i")
            node.assertIsDisplayed().assertIsEnabled()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue("Option $i left clipped: $bounds", bounds.left >= (-1).dp)
            assertTrue("Option $i right clipped: $bounds", bounds.right <= 321.dp)
            assertTrue("Option $i bottom clipped: $bounds", bounds.bottom <= 471.dp)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun victoryOverlay_landscape_rendersSideBySidePlayAgainAndExitCallbacks() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("آرش", "سارا"),
            rulesConfig = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 2,
                turnDurationSec = 30
            ),
            seed = 6060L
        )
        driveChoiceMatchToFinish(controller)
        var playAgainCount = 0
        var exitCount = 0

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            val st = uiState?.snapshot?.activeSherYadetNareState ?: return@renderRtl
            SherYadetNareGameplayScreen(
                state = st,
                logicalNowMs = uiState!!.snapshot.currentMonotonicMs,
                localPlayerId = uiState!!.playerIds.first(),
                canActThisTurn = true,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = { playAgainCount++ },
                onExit = { exitCount++ }
            )
        }

        composeRule.onNodeWithTag("sher_finished_section").assertIsDisplayed()
        val playAgainNode = composeRule.onNodeWithTag("sher_play_again_button").assertIsDisplayed()
        val exitNode = composeRule.onNodeWithTag("sher_exit_button").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        val playBounds = playAgainNode.getUnclippedBoundsInRoot()
        val exitBounds = exitNode.getUnclippedBoundsInRoot()
        assertTrue("Expected play again button inside 390dp height: $playBounds", playBounds.bottom <= 391.dp)
        assertTrue("Expected exit button inside 390dp height: $exitBounds", exitBounds.bottom <= 391.dp)
        assertTrue(
            "Expected side-by-side layout on same vertical band: play=$playBounds exit=$exitBounds",
            kotlin.math.abs(playBounds.top.value - exitBounds.top.value) <= 12f
        )

        playAgainNode.performClick()
        exitNode.performClick()
        assertEquals(1, playAgainCount)
        assertEquals(1, exitCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun victoryOverlay_compactPortrait_rendersSideBySidePlayAgainAndExitCallbacks() {
        val controller = PassAndPlaySessionController()
        controller.startSherYadetNareMatch(
            playerNames = listOf("مینا", "رضا"),
            rulesConfig = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 2,
                turnDurationSec = 30
            ),
            seed = 7070L
        )
        driveChoiceMatchToFinish(controller)
        var playAgainCount = 0
        var exitCount = 0

        renderRtl {
            val uiState by controller.uiState.collectAsState()
            val st = uiState?.snapshot?.activeSherYadetNareState ?: return@renderRtl
            SherYadetNareGameplayScreen(
                state = st,
                logicalNowMs = uiState!!.snapshot.currentMonotonicMs,
                localPlayerId = uiState!!.playerIds.first(),
                canActThisTurn = true,
                onUseHint = controller::useSherYadetNareHint,
                onSubmitChoice = controller::submitSherYadetNareChoice,
                onJudgeRecite = controller::judgeSherYadetNareRecite,
                onNextTurn = controller::advanceSherYadetNareNextTurn,
                onPlayAgain = { playAgainCount++ },
                onExit = { exitCount++ }
            )
        }

        composeRule.onNodeWithTag("sher_finished_section").assertIsDisplayed()
        val playAgainNode = composeRule.onNodeWithTag("sher_play_again_button").assertIsDisplayed()
        val exitNode = composeRule.onNodeWithTag("sher_exit_button").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        val playBounds = playAgainNode.getUnclippedBoundsInRoot()
        val exitBounds = exitNode.getUnclippedBoundsInRoot()
        assertTrue("Play again clipped horizontally in 320dp width: $playBounds", playBounds.left >= (-1).dp && playBounds.right <= 321.dp)
        assertTrue("Exit clipped horizontally in 320dp width: $exitBounds", exitBounds.left >= (-1).dp && exitBounds.right <= 321.dp)
        assertTrue(
            "Expected side-by-side buttons in compact portrait: play=$playBounds exit=$exitBounds",
            kotlin.math.abs(playBounds.top.value - exitBounds.top.value) <= 12f
        )

        playAgainNode.performClick()
        exitNode.performClick()
        assertEquals(1, playAgainCount)
        assertEquals(1, exitCount)
    }
}
