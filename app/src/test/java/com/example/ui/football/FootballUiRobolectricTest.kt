package com.example.ui.football

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.game.core.GameParticipantSnapshot
import com.example.game.football.FootballCommand
import com.example.game.football.FootballFormation
import com.example.game.football.FootballMatchState
import com.example.game.football.FootballPhase
import com.example.game.football.FootballPhysicsEngine
import com.example.game.football.FootballRulesConfig
import com.example.game.football.FootballShotEvent
import com.example.game.football.FootballShotOutcome
import com.example.game.football.FootballStateMachine
import com.example.game.football.FootballTeam
import com.example.game.football.FootballTeamColor
import com.example.game.football.FootballVariant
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
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class FootballUiRobolectricTest {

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

    private fun createMatch(
        variant: FootballVariant = FootballVariant.CLASSIC_2_GOALS
    ): Pair<FootballStateMachine, Pair<PlayerId, PlayerId>> {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val cfg = FootballRulesConfig(variant = variant)
        val sm = FootballStateMachine(
            config = cfg,
            initialParticipants = listOf(
                GameParticipantSnapshot(p1, "شما", 1L, ParticipantStatus.ACTIVE),
                GameParticipantSnapshot(p2, "حریف", 2L, ParticipantStatus.ACTIVE)
            ),
            matchSeed = byteArrayOf(1, 2, 3, 4)
        )
        return sm to (p1 to p2)
    }

    @Test
    fun scoreboardPitchKickoffPill_andGoalFoulTransitionsRenderCleanly() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val cfg = FootballRulesConfig(variant = FootballVariant.CLASSIC_2_GOALS)
        val sm = FootballStateMachine(
            config = cfg,
            initialParticipants = listOf(
                GameParticipantSnapshot(p1, "شما", 1L, ParticipantStatus.ACTIVE),
                GameParticipantSnapshot(p2, "حریف", 2L, ParticipantStatus.ACTIVE)
            ),
            matchSeed = byteArrayOf(1, 2, 3, 4)
        )

        var uiState by mutableStateOf<FootballMatchState>(sm.state)

        composeRule.setContent {
            JamBaziTheme {
                FootballGameplayScreen(
                    state = uiState,
                    localPlayerId = p1,
                    isSoloAi = true
                )
            }
        }

        // Initial kickoff layout
        composeRule.onNodeWithTag("football_scoreboard").assertIsDisplayed()
        composeRule.onNodeWithTag("football_pitch_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("football_score_text").assertTextContains("۰ - ۰")
        composeRule.onNodeWithTag("football_kickoff_pill").assertIsDisplayed()

        // Simulate a Kickoff Foul event -> amber whistle banner shown
        uiState = uiState.copy(
            lastShotEvent = FootballShotEvent(
                shotSequence = 1L,
                shooterPlayerId = p1,
                shooterTeam = FootballTeam.BOTTOM_ONE,
                capIndex = 3,
                quantizedVx = 0,
                quantizedVy = -9000,
                preShotWorld = uiState.world,
                outcome = FootballShotOutcome.KICKOFF_FOUL,
                goalScoredBy = null,
                isKickoffFoul = true,
                messageFa = "خطا! گل مستقیم از ضربه شروع حساب نمی‌شود",
                logicalMs = 10L
            ),
            activeTeam = FootballTeam.TOP_TWO,
            isKickoffTurn = true
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("football_foul_banner").assertIsDisplayed()

        // Simulate valid goal -> score updates to ۱ - ۰ & goal banner displays
        uiState = uiState.copy(
            scoreP1 = 1,
            lastShotEvent = FootballShotEvent(
                shotSequence = 2L,
                shooterPlayerId = p1,
                shooterTeam = FootballTeam.BOTTOM_ONE,
                capIndex = 3,
                quantizedVx = 0,
                quantizedVy = -9000,
                preShotWorld = FootballPhysicsEngine.createKickoffWorld(cfg),
                outcome = FootballShotOutcome.GOAL_P1,
                goalScoredBy = FootballTeam.BOTTOM_ONE,
                isKickoffFoul = false,
                messageFa = "گُـــل برای شما!",
                logicalMs = 20L
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("football_score_text").assertTextContains("۱ - ۰")
        composeRule.onNodeWithTag("football_goal_banner").assertIsDisplayed()

        // Simulate resign/finish -> victory podium renders
        sm.applyCommandForActor(p2, FootballCommand.Resign(30L))
        uiState = sm.state
        composeRule.waitForIdle()
        assertEquals(FootballPhase.MATCH_FINISHED, uiState.phase)
        composeRule.onNodeWithTag("football_victory_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("football_rematch_button").assertIsDisplayed()
    }

    @Test
    fun soloFootballSetupDialog_selectsVariantFormationColorAndLaunches() {
        var captured: FootballRulesConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                SoloFootballSetupDialog(
                    onStartSoloMatch = { cfg, _ -> captured = cfg },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("solo_football_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_football_variant_ice_pitch").performClick()
        composeRule.onNodeWithTag("solo_football_formation_attack").performClick()
        composeRule.onNodeWithTag("solo_football_color_gold").performClick()
        composeRule.onNodeWithTag("solo_football_start_button").performClick()

        assertEquals(FootballVariant.ICE_PITCH, captured?.variant)
        assertEquals(FootballFormation.ATTACK, captured?.playerOneFormation)
        assertEquals(FootballTeamColor.GOLD, captured?.playerOneColor)
    }

    @Test
    fun strictLtrPitchInsideRtlUi_keepsScoreboardAndPitchDisplayed() {
        val (sm, players) = createMatch(FootballVariant.ICE_PITCH)
        val (p1, _) = players

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FootballGameplayScreen(
                        state = sm.state,
                        localPlayerId = p1,
                        isSoloAi = true
                    )
                }
            }
        }

        composeRule.onNodeWithTag("football_scoreboard").assertIsDisplayed()
        composeRule.onNodeWithTag("football_score_text").assertTextContains("۰ - ۰")
        val pitchBounds = composeRule.onNodeWithTag("football_pitch_canvas").getUnclippedBoundsInRoot()
        assertTrue("Pitch width should be substantial in RTL layout", (pitchBounds.right - pitchBounds.left).value > 220f)
        assertTrue("Pitch height should be substantial in RTL layout", (pitchBounds.bottom - pitchBounds.top).value > 400f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollStadium_rendersScoreboardPitchAndControls() {
        val (sm, players) = createMatch(FootballVariant.TIMED_2_MIN)
        val (p1, _) = players

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FootballGameplayScreen(
                        state = sm.state,
                        localPlayerId = p1,
                        isSoloAi = true
                    )
                }
            }
        }

        composeRule.onNodeWithTag("football_scoreboard").assertIsDisplayed()
        composeRule.onNodeWithTag("football_pitch_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("football_shot_power_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("football_score_text").assertTextContains("۰ - ۰")

        val density = composeRule.density.density
        val exitTouch = composeRule.onNodeWithTag("football_exit_button").fetchSemanticsNode().touchBoundsInRoot
        val muteTouch = composeRule.onNodeWithTag("football_mute_button").fetchSemanticsNode().touchBoundsInRoot
        val resignTouch = composeRule.onNodeWithTag("football_resign_button").fetchSemanticsNode().touchBoundsInRoot
        val exitW = exitTouch.width / density
        val exitH = exitTouch.height / density
        val muteW = muteTouch.width / density
        val muteH = muteTouch.height / density
        val resignW = resignTouch.width / density
        val resignH = resignTouch.height / density
        assertTrue("Exit button >= 48dp (was ${exitW}x${exitH}dp)", exitW >= 47.5f && exitH >= 47.5f)
        assertTrue("Mute button >= 48dp (was ${muteW}x${muteH}dp)", muteW >= 47.5f && muteH >= 47.5f)
        assertTrue("Resign button >= 48dp (was ${resignW}x${resignH}dp)", resignW >= 47.5f && resignH >= 47.5f)

        val hudBounds = composeRule.onNodeWithTag("football_scoreboard").getUnclippedBoundsInRoot()
        val pitchBounds = composeRule.onNodeWithTag("football_pitch_canvas").getUnclippedBoundsInRoot()
        assertTrue("Two-zone landscape: pitch and HUD should not overlap", pitchBounds.right.value <= hudBounds.left.value + 4f || hudBounds.right.value <= pitchBounds.left.value + 4f)
        assertTrue("Landscape pitch stays fully within 390dp height", pitchBounds.bottom.value <= 392f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersPitchScoreboardAndHudWithoutClipping() {
        val (sm, players) = createMatch(FootballVariant.CLASSIC_2_GOALS)
        val (p1, _) = players

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FootballGameplayScreen(
                        state = sm.state,
                        localPlayerId = p1,
                        isSoloAi = true
                    )
                }
            }
        }

        composeRule.onNodeWithTag("football_scoreboard").assertIsDisplayed()
        composeRule.onNodeWithTag("football_score_text").assertTextContains("۰ - ۰")
        composeRule.onNodeWithTag("football_kickoff_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("football_pitch_canvas").assertIsDisplayed()

        val pitchBounds = composeRule.onNodeWithTag("football_pitch_canvas").getUnclippedBoundsInRoot()
        assertTrue("Compact pitch stays within 320dp width", pitchBounds.right.value <= 322f)
        assertTrue("Compact pitch stays within 470dp height", pitchBounds.bottom.value <= 472f)
        assertTrue("Compact pitch remains comfortably tall", (pitchBounds.bottom - pitchBounds.top).value > 240f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun victoryOverlay_landscape_displaysSideBySideActionsAndFiresCallbacks() {
        val (sm, players) = createMatch(FootballVariant.CLASSIC_2_GOALS)
        val (p1, p2) = players
        sm.applyCommandForActor(p2, FootballCommand.Resign(30L))

        var rematchClicks = 0
        var exitClicks = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FootballGameplayScreen(
                        state = sm.state,
                        localPlayerId = p1,
                        isSoloAi = true,
                        onRematch = { rematchClicks++ },
                        onExit = { exitClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("football_victory_overlay").assertIsDisplayed()
        val rematchBounds = composeRule.onNodeWithTag("football_rematch_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val exitBounds = composeRule.onNodeWithTag("football_victory_exit_button").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue("Buttons sit side-by-side horizontally", kotlin.math.abs(rematchBounds.top.value - exitBounds.top.value) < 6f)
        assertTrue("Victory overlay actions fit inside 390dp height", rematchBounds.bottom.value <= 390f && exitBounds.bottom.value <= 390f)

        composeRule.onNodeWithTag("football_rematch_button").performClick()
        composeRule.onNodeWithTag("football_victory_exit_button").performClick()
        assertEquals(1, rematchClicks)
        assertEquals(1, exitClicks)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun victoryOverlay_compactPortrait_displaysSideBySideActionsAndFiresCallbacks() {
        val (sm, players) = createMatch(FootballVariant.CLASSIC_2_GOALS)
        val (p1, p2) = players
        sm.applyCommandForActor(p2, FootballCommand.Resign(30L))

        var rematchClicks = 0
        var exitClicks = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FootballGameplayScreen(
                        state = sm.state,
                        localPlayerId = p1,
                        isSoloAi = true,
                        onRematch = { rematchClicks++ },
                        onExit = { exitClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("football_victory_overlay").assertIsDisplayed()
        val rematchBounds = composeRule.onNodeWithTag("football_rematch_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val exitBounds = composeRule.onNodeWithTag("football_victory_exit_button").assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue("Compact victory buttons sit side-by-side", kotlin.math.abs(rematchBounds.top.value - exitBounds.top.value) < 6f)
        assertTrue("Compact victory actions fit inside 320dp width", rematchBounds.left.value >= 0f && exitBounds.right.value <= 322f)

        composeRule.onNodeWithTag("football_rematch_button").performClick()
        composeRule.onNodeWithTag("football_victory_exit_button").performClick()
        assertEquals(1, rematchClicks)
        assertEquals(1, exitClicks)
    }

    @Test
    fun phase109FootballWebpAssets_decodeCleanlyWithinSizeBudgets() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val res = context.resources

        val bg = android.graphics.BitmapFactory.decodeResource(res, com.example.R.drawable.bg_football_stadium_pitch)
        assertTrue("bg_football_stadium_pitch should decode non-null", bg != null)
        assertTrue("bg_football_stadium_pitch <= 960x540 (was ${bg.width}x${bg.height})", bg.width <= 960 && bg.height <= 540)

        val spriteIds = listOf(
            "ic_football_ball" to com.example.R.drawable.ic_football_ball,
            "ic_football_disc_blue" to com.example.R.drawable.ic_football_disc_blue,
            "ic_football_disc_red" to com.example.R.drawable.ic_football_disc_red,
            "ic_football_goal_burst" to com.example.R.drawable.ic_football_goal_burst,
        )
        spriteIds.forEach { (name, id) ->
            val bmp = android.graphics.BitmapFactory.decodeResource(res, id)
            assertTrue("$name should decode non-null", bmp != null)
            assertTrue("$name <= 160x160 (was ${bmp.width}x${bmp.height})", bmp.width <= 160 && bmp.height <= 160)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun soloFootballSetupDialog_presetsMeetTouchTargetAndApplyDerbyConfig() {
        var capturedCfg: FootballRulesConfig? = null
        var capturedDiff: com.example.domain.model.BotDifficulty? = null
        composeRule.setContent {
            JamBaziTheme {
                SoloFootballSetupDialog(
                    onStartSoloMatch = { cfg, diff ->
                        capturedCfg = cfg
                        capturedDiff = diff
                    },
                    onDismiss = {}
                )
            }
        }

        val density = composeRule.density.density
        listOf(
            "solo_football_preset_classic",
            "solo_football_preset_derby",
            "solo_football_preset_ice",
        ).forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().touchBoundsInRoot
            val wDp = bounds.width / density
            val hDp = bounds.height / density
            assertTrue("$tag touch target >= 48dp (was ${wDp}x${hDp}dp)", wDp >= 47.5f && hDp >= 47.5f)
        }

        composeRule.onNodeWithTag("solo_football_preset_derby").performClick()
        composeRule.onNodeWithTag("solo_football_start_button").performClick()
        assertEquals(FootballVariant.TIMED_2_MIN, capturedCfg?.variant)
        assertEquals(FootballFormation.ATTACK, capturedCfg?.playerOneFormation)
        assertEquals(FootballTeamColor.RED, capturedCfg?.playerOneColor)
        assertEquals(com.example.domain.model.BotDifficulty.HARD, capturedDiff)
    }
}
