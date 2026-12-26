package com.example.ui.football

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
}
