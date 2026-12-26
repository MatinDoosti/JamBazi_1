package com.example.ui.battleship

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipRulesEngine
import com.example.game.battleship.BattleshipStateMachine
import com.example.game.battleship.BattleshipVariant
import com.example.game.core.GameParticipantSnapshot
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
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class BattleshipUiRobolectricTest {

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
    fun placementFlow_randomizeReady_andTransitionToEnemyBattleGrid() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val cfg = BattleshipRulesConfig(variant = BattleshipVariant.QUICK_8X8, noAdjacentShips = true)
        val sm = BattleshipStateMachine(
            config = cfg,
            initialParticipants = listOf(
                GameParticipantSnapshot(p1, "شما", 1L, ParticipantStatus.ACTIVE),
                GameParticipantSnapshot(p2, "ربات دریا", 2L, ParticipantStatus.ACTIVE)
            ),
            matchSeed = byteArrayOf(1, 2, 3, 4)
        )
        // Pre-ready opponent fleet
        val botFleet = BattleshipRulesEngine.generateRandomFleet(cfg, Random(99))
        sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(botFleet))

        var uiState by mutableStateOf(sm.state.redactedForViewer(p1))
        var placedSubmitted = false

        composeRule.setContent {
            JamBaziTheme {
                BattleshipGameplayScreen(
                    state = uiState,
                    localPlayerId = p1,
                    isSoloAi = true,
                    onSubmitPlacement = { fleet ->
                        placedSubmitted = sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(fleet)) is
                            com.example.game.core.GameTransitionOutcome.Applied
                        uiState = sm.state.redactedForViewer(p1)
                    },
                    onFireShot = { r, c ->
                        sm.applyCommandForActor(p1, BattleshipCommand.FireShot(r, c))
                        uiState = sm.state.redactedForViewer(p1)
                    }
                )
            }
        }

        // Verify placement screen renders non-scrolling controls
        composeRule.onNodeWithTag("battleship_placement_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_randomize_button").performClick()
        composeRule.onNodeWithTag("battleship_ready_button").performClick()

        composeRule.waitForIdle()
        assertTrue("Fleet placement must be accepted", placedSubmitted)
        assertEquals(BattleshipPhase.BATTLE, uiState.phase)

        // Enemy attack grid & mini own-fleet radar are both rendered cleanly
        composeRule.onNodeWithTag("battleship_enemy_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_mini_own_radar").assertIsDisplayed()
        // Verify confidentiality on rendered UI state
        assertTrue("Enemy unsunk ships must be redacted in UI state", uiState.boardOf(p2).ships.isEmpty())
    }

    @Test
    fun soloBattleshipSetupDialog_selectsVariantAndLaunches() {
        var capturedConfig: BattleshipRulesConfig? = null
        composeRule.setContent {
            JamBaziTheme {
                SoloBattleshipSetupDialog(
                    onStartSoloMatch = { cfg, _ -> capturedConfig = cfg },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("solo_battleship_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_battleship_variant_radar_sonar").performClick()
        composeRule.onNodeWithTag("solo_battleship_start_button").performClick()

        assertEquals(BattleshipVariant.RADAR_SONAR, capturedConfig?.variant)
    }
}
