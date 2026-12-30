package com.example.ui.golyapooch

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.golyapooch.GolYaPoochCommand
import com.example.game.golyapooch.GolYaPoochMatchState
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
import org.junit.Assert.assertTrue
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

    private fun teamParticipants(teamSize: Int) = (1..(teamSize * 2)).map { idx ->
        GameParticipantSnapshot(
            playerId = PlayerId("p$idx"),
            displayName = "بازیکن $idx",
            joinOrder = idx.toLong(),
            status = ParticipantStatus.ACTIVE
        )
    }

    private fun playToFinishedDuelState(): GolYaPoochMatchState {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.CLASSIC_DUEL_4),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2)
        )
        var guard = 0
        while (sm.state.phase != GolYaPoochPhase.MATCH_FINISHED && guard < 40) {
            when (sm.state.phase) {
                GolYaPoochPhase.HIDING -> sm.applyCommandForActor(
                    sm.state.hiderPlayerId,
                    GolYaPoochCommand.HideGol(0)
                )
                GolYaPoochPhase.GUESSING -> sm.applyCommandForActor(
                    sm.state.guesserPlayerId,
                    GolYaPoochCommand.GuessGol(0, false)
                )
                GolYaPoochPhase.REVEAL -> sm.applyCommandForActor(
                    sm.state.hiderPlayerId,
                    GolYaPoochCommand.NextRound()
                )
                GolYaPoochPhase.MATCH_FINISHED -> break
            }
            guard++
        }
        assertEquals(GolYaPoochPhase.MATCH_FINISHED, sm.state.phase)
        return sm.state
    }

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

    @Test
    fun guesserConfidentiality_neverExposesHiddenGolMarkerOrText() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.CLASSIC_DUEL_4),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(3, 4, 5, 6, 7, 8, 9, 10)
        )
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(1))
        val viewer = mutableStateOf<PlayerId?>(sm.state.hiderPlayerId)

        composeRule.setContent {
            JamBaziTheme {
                // Intentionally pass raw unredacted state to verify UI-layer defense-in-depth
                GolYaPoochGameplayScreen(
                    state = sm.state,
                    viewerPlayerId = viewer.value,
                    onHideGol = {},
                    onGuessGol = { _, _ -> },
                    onEliminatePooch = {},
                    onNextRound = {},
                    onExit = {}
                )
            }
        }

        // Hider sees secret marker
        composeRule.onNodeWithText("گُل اینجاست").assertIsDisplayed()

        // Switch viewer to guesser — secret marker, reveal label & reveal sprites must completely vanish
        viewer.value = sm.state.guesserPlayerId
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("گُل اینجاست").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("گُل!").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("گُل طلایی", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("شاه‌گل", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithContentDescription("پوچ", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("golyapooch_hand_0").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_hand_1").assertIsDisplayed()
    }

    @Test
    fun iranianTeamMode_poochEliminationAndGuessFlow() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.IRANIAN_TEAM_PARTY, teamSize = 2),
            initialParticipants = teamParticipants(teamSize = 2),
            matchSeed = byteArrayOf(11, 12, 13, 14, 15, 16, 17, 18)
        )
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(3))
        val uiState = mutableStateOf(sm.state.redactedForViewer(sm.state.guesserPlayerId))

        composeRule.setContent {
            JamBaziTheme {
                GolYaPoochGameplayScreen(
                    state = uiState.value,
                    viewerPlayerId = sm.state.guesserPlayerId,
                    onHideGol = {},
                    onGuessGol = { idx, useTak ->
                        sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.GuessGol(idx, useTak))
                        uiState.value = sm.state.redactedForViewer(sm.state.guesserPlayerId)
                    },
                    onEliminatePooch = { idx ->
                        sm.applyCommandForActor(sm.state.guesserPlayerId, GolYaPoochCommand.EliminatePooch(idx))
                        uiState.value = sm.state.redactedForViewer(sm.state.guesserPlayerId)
                    },
                    onNextRound = {},
                    onExit = {}
                )
            }
        }

        // Toggle Pooch-Koni mode and eliminate empty hand 0
        composeRule.onNodeWithTag("golyapooch_mode_pooch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("golyapooch_hand_0").performClick()
        composeRule.waitForIdle()
        assertEquals(GolYaPoochPhase.GUESSING, sm.state.phase)
        assertTrue(0 in sm.state.eliminatedHandIndices)
        composeRule.onNodeWithText("پوچ!").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("گُل اینجاست").fetchSemanticsNodes().isEmpty())

        // Switch to Gol mode and guess actual Gol hand 3
        composeRule.onNodeWithTag("golyapooch_mode_gol").performClick()
        composeRule.onNodeWithTag("golyapooch_hand_3").performClick()
        composeRule.waitForIdle()
        assertEquals(GolYaPoochPhase.REVEAL, sm.state.phase)
        composeRule.onNodeWithText("گُل!").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollDesk_rendersHandsAndControlsAndEnforcesConfidentiality() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.PRO_DUEL_7),
            initialParticipants = duelParticipants(),
            matchSeed = byteArrayOf(21, 22, 23, 24, 25, 26, 27, 28)
        )
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(1))

        composeRule.setContent {
            JamBaziTheme {
                GolYaPoochGameplayScreen(
                    state = sm.state, // Unredacted passed intentionally to confirm UI redaction
                    viewerPlayerId = sm.state.guesserPlayerId,
                    onHideGol = {},
                    onGuessGol = { _, _ -> },
                    onEliminatePooch = {},
                    onNextRound = {},
                    onExit = {}
                )
            }
        }

        composeRule.onNodeWithTag("golyapooch_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_score_team_a").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_score_team_b").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_hand_0").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_hand_1").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_takzarb_toggle").assertIsDisplayed()

        // Confidentiality check in landscape
        assertTrue(composeRule.onAllNodesWithText("گُل اینجاست").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("گُل!").fetchSemanticsNodes().isEmpty())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersAllTeamHandsAndControlsWithoutClipping() {
        val sm = GolYaPoochStateMachine(
            config = GolYaPoochRulesConfig(GolYaPoochVariant.IRANIAN_TEAM_PARTY, teamSize = 3),
            initialParticipants = teamParticipants(teamSize = 3),
            matchSeed = byteArrayOf(31, 32, 33, 34, 35, 36, 37, 38)
        )
        sm.applyCommandForActor(sm.state.hiderPlayerId, GolYaPoochCommand.HideGol(2))

        composeRule.setContent {
            JamBaziTheme {
                GolYaPoochGameplayScreen(
                    state = sm.state.redactedForViewer(sm.state.guesserPlayerId),
                    viewerPlayerId = sm.state.guesserPlayerId,
                    onHideGol = {},
                    onGuessGol = { _, _ -> },
                    onEliminatePooch = {},
                    onNextRound = {},
                    onExit = {}
                )
            }
        }

        // Verify all 6 hands + HUD + mode pills fit visibly inside 320x470dp
        composeRule.onNodeWithTag("golyapooch_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_score_team_a").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_score_team_b").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_status_banner").assertIsDisplayed()
        for (idx in 0..5) {
            composeRule.onNodeWithTag("golyapooch_hand_$idx").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("golyapooch_mode_gol").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_mode_pooch").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("گُل اینجاست").fetchSemanticsNodes().isEmpty())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDebrief_displaysWinnerAndSideBySideActions() {
        val finished = playToFinishedDuelState()
        var rematchCount = 0
        var exitCount = 0

        composeRule.setContent {
            JamBaziTheme {
                GolYaPoochGameplayScreen(
                    state = finished,
                    viewerPlayerId = finished.guesserPlayerId,
                    onHideGol = {},
                    onGuessGol = { _, _ -> },
                    onEliminatePooch = {},
                    onNextRound = {},
                    onRematch = { rematchCount++ },
                    onExit = { exitCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("golyapooch_victory_card").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_rematch_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("golyapooch_results_exit_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        assertEquals(1, rematchCount)
        assertEquals(1, exitCount)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryDebrief_displaysWinnerAndCallbacks() {
        val finished = playToFinishedDuelState()
        var rematchCount = 0
        var exitCount = 0

        composeRule.setContent {
            JamBaziTheme {
                GolYaPoochGameplayScreen(
                    state = finished,
                    viewerPlayerId = finished.guesserPlayerId,
                    onHideGol = {},
                    onGuessGol = { _, _ -> },
                    onEliminatePooch = {},
                    onNextRound = {},
                    onRematch = { rematchCount++ },
                    onExit = { exitCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("golyapooch_victory_card").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("golyapooch_rematch_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("golyapooch_results_exit_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        assertEquals(1, rematchCount)
        assertEquals(1, exitCount)
    }

    @Test
    fun phase111_golYaPoochWebpAssetsDecodeWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.bg_golyapooch_persian_salon, opts)
        assertTrue("bg_golyapooch_persian_salon must decode", opts.outWidth > 0 && opts.outHeight > 0)
        val (bgW, bgH) = readWebpDimensions(context, R.drawable.bg_golyapooch_persian_salon)
        assertEquals("bg_golyapooch_persian_salon width", 960, bgW)
        assertEquals("bg_golyapooch_persian_salon height", 540, bgH)

        listOf(
            R.drawable.ic_gyp_golden_gol,
            R.drawable.ic_gyp_empty_pooch,
            R.drawable.ic_gyp_shah_gol,
            R.drawable.ic_gyp_point_burst
        ).forEach { resId ->
            val spriteOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, spriteOpts)
            assertTrue("Sprite $resId must decode", spriteOpts.outWidth > 0 && spriteOpts.outHeight > 0)
            val (w, h) = readWebpDimensions(context, resId)
            assertEquals("Expected sprite width 144", 144, w)
            assertEquals("Expected sprite height 144", 144, h)
        }
    }

    private fun readWebpDimensions(context: Context, resId: Int): Pair<Int, Int> {
        val header = context.resources.openRawResource(resId).use { it.readNBytes(30) }
        val fourcc = String(header, 12, 4, Charsets.US_ASCII)
        return when (fourcc) {
            "VP8X" -> {
                val w = 1 + ((header[24].toInt() and 0xFF) or ((header[25].toInt() and 0xFF) shl 8) or ((header[26].toInt() and 0xFF) shl 16))
                val h = 1 + ((header[27].toInt() and 0xFF) or ((header[28].toInt() and 0xFF) shl 8) or ((header[29].toInt() and 0xFF) shl 16))
                w to h
            }
            "VP8 " -> {
                val w = ((header[26].toInt() and 0xFF) or ((header[27].toInt() and 0xFF) shl 8)) and 0x3FFF
                val h = ((header[28].toInt() and 0xFF) or ((header[29].toInt() and 0xFF) shl 8)) and 0x3FFF
                w to h
            }
            else -> error("Unexpected WebP chunk $fourcc for resId=$resId")
        }
    }

    @Test
    fun soloSetupDialog_oneTapTeamPresetAppliesExpectedConfig() {
        var startedConfig: GolYaPoochRulesConfig? = null
        var startedDiff: BotDifficulty? = null

        composeRule.setContent {
            JamBaziTheme {
                SoloGolYaPoochSetupDialog(
                    onDismiss = {},
                    onStart = { cfg, diff ->
                        startedConfig = cfg
                        startedDiff = diff
                    }
                )
            }
        }
        composeRule.onNodeWithTag("solo_golyapooch_preset_team2x2").performScrollTo().performClick()
        composeRule.onNodeWithTag("solo_golyapooch_start_button").performClick()

        assertEquals(GolYaPoochVariant.IRANIAN_TEAM_PARTY, startedConfig?.variant)
        assertEquals(2, startedConfig?.teamSize)
        assertEquals(BotDifficulty.MEDIUM, startedDiff)
    }
}
