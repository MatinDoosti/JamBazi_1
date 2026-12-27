package com.example.ui.battleship

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipRulesEngine
import com.example.game.battleship.BattleshipStateMachine
import com.example.game.battleship.BattleshipVariant
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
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

    private fun newMatch(
        variant: BattleshipVariant = BattleshipVariant.QUICK_8X8,
        seed: ByteArray = byteArrayOf(1, 2, 3, 4),
        readyBoth: Boolean = false
    ): Triple<BattleshipStateMachine, PlayerId, PlayerId> {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val cfg = BattleshipRulesConfig(variant = variant, noAdjacentShips = true)
        val sm = BattleshipStateMachine(
            config = cfg,
            initialParticipants = listOf(
                GameParticipantSnapshot(p1, "شما", 1L, ParticipantStatus.ACTIVE),
                GameParticipantSnapshot(p2, "ربات دریا", 2L, ParticipantStatus.ACTIVE)
            ),
            matchSeed = seed
        )
        val p2Fleet = BattleshipRulesEngine.generateRandomFleet(cfg, Random(99))
        sm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(p2Fleet))
        if (readyBoth) {
            val p1Fleet = BattleshipRulesEngine.generateRandomFleet(cfg, Random(42))
            sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(p1Fleet))
        }
        return Triple(sm, p1, p2)
    }

    @Test
    fun placementFlow_randomizeReady_andTransitionToEnemyBattleGrid() {
        val (sm, p1, p2) = newMatch(BattleshipVariant.QUICK_8X8, byteArrayOf(1, 2, 3, 4), readyBoth = false)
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
                            GameTransitionOutcome.Applied
                        uiState = sm.state.redactedForViewer(p1)
                    },
                    onFireShot = { r, c ->
                        sm.applyCommandForActor(p1, BattleshipCommand.FireShot(r, c))
                        uiState = sm.state.redactedForViewer(p1)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("battleship_placement_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_rotate_button").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_clear_button").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_randomize_button").performClick()
        composeRule.onNodeWithTag("battleship_ready_button").performClick()

        composeRule.waitForIdle()
        assertTrue("Fleet placement must be accepted", placedSubmitted)
        assertEquals(BattleshipPhase.BATTLE, uiState.phase)

        composeRule.onNodeWithTag("battleship_enemy_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_mini_own_radar").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_fleet_tracker_enemy").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_fleet_tracker_own").assertIsDisplayed()
        assertTrue("Enemy unsunk ships must be redacted in UI state", uiState.boardOf(p2).ships.isEmpty())
    }

    @Test
    fun placementControls_clearDisablesReady_rotateAndRandomizeRestore() {
        val (sm, p1, _) = newMatch(BattleshipVariant.CLASSIC_10X10, byteArrayOf(5, 6, 7, 8), readyBoth = false)
        var submitted = false

        composeRule.setContent {
            JamBaziTheme {
                BattleshipGameplayScreen(
                    state = sm.state.redactedForViewer(p1),
                    localPlayerId = p1,
                    isSoloAi = true,
                    onSubmitPlacement = { fleet ->
                        submitted = sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(fleet)) is
                            GameTransitionOutcome.Applied
                    }
                )
            }
        }

        composeRule.onNodeWithTag("battleship_rotate_button").performClick()
        composeRule.onNodeWithTag("battleship_clear_button").performClick()
        composeRule.onNodeWithTag("battleship_ready_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("battleship_randomize_button").performClick()
        composeRule.onNodeWithTag("battleship_ready_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Randomize should restore a valid fleet ready for battle", submitted)
    }

    @Test
    fun coordinateHeaders_preserveStrictLtrOrder() {
        val (sm, p1, _) = newMatch(BattleshipVariant.CLASSIC_10X10, byteArrayOf(9, 10, 11, 12), readyBoth = true)

        composeRule.setContent {
            JamBaziTheme {
                BattleshipGameplayScreen(
                    state = sm.state.redactedForViewer(p1),
                    localPlayerId = p1,
                    isSoloAi = true
                )
            }
        }

        val col0 = composeRule.onNodeWithTag("battleship_col_label_0").getUnclippedBoundsInRoot()
        val col9 = composeRule.onNodeWithTag("battleship_col_label_9").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected col 0 left=${col0.left} < col 9 left=${col9.left} (strict LTR)",
            col0.left < col9.left
        )
        val row0 = composeRule.onNodeWithTag("battleship_row_label_0").getUnclippedBoundsInRoot()
        val row9 = composeRule.onNodeWithTag("battleship_row_label_9").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected row 0 top=${row0.top} < row 9 top=${row9.top}",
            row0.top < row9.top
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeDualBoard_rendersZeroScrollConsoleWithoutClipping() {
        val (sm, p1, p2) = newMatch(BattleshipVariant.CLASSIC_10X10, byteArrayOf(13, 14, 15, 16), readyBoth = true)
        sm.applyCommandForActor(p1, BattleshipCommand.FireShot(0, 0))

        composeRule.setContent {
            JamBaziTheme {
                BattleshipGameplayScreen(
                    state = sm.state.redactedForViewer(p1),
                    localPlayerId = p1,
                    isSoloAi = true
                )
            }
        }

        composeRule.onNodeWithTag("battleship_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_landscape_console").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_enemy_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_own_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_fleet_tracker_enemy").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_fleet_tracker_own").assertIsDisplayed()
        assertTrue(
            "Enemy unsunk ships must remain redacted in dual-board console",
            sm.state.redactedForViewer(p1).boardOf(p2).ships.isEmpty()
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactViewport_rendersPlacementAndBattleCleanly() {
        val (sm, p1, _) = newMatch(BattleshipVariant.QUICK_8X8, byteArrayOf(17, 18, 19, 20), readyBoth = false)
        var uiState by mutableStateOf(sm.state.redactedForViewer(p1))

        composeRule.setContent {
            JamBaziTheme {
                BattleshipGameplayScreen(
                    state = uiState,
                    localPlayerId = p1,
                    isSoloAi = true,
                    onSubmitPlacement = { fleet ->
                        sm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(fleet))
                        uiState = sm.state.redactedForViewer(p1)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("battleship_placement_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_rotate_button").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_clear_button").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_randomize_button").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_ready_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("battleship_enemy_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_mini_own_radar").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_fleet_tracker_enemy").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_fleet_tracker_own").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryModal_showsNavalStatsAndTriggersActions() {
        val (sm, p1, _) = newMatch(BattleshipVariant.QUICK_8X8, byteArrayOf(21, 22, 23, 24), readyBoth = true)
        val attacker = sm.state.activePlayerId
        val defender = sm.state.opponentOf(attacker)!!
        // Sink all of defender's ships (hits grant bonus turn) to reach MATCH_FINISHED deterministically
        val targetCells = sm.state.boardOf(defender).ships.flatMap { it.cells() }
        for (cell in targetCells) {
            if (sm.state.phase == BattleshipPhase.MATCH_FINISHED) break
            sm.applyCommandForActor(attacker, BattleshipCommand.FireShot(cell.row, cell.col))
        }
        assertEquals(BattleshipPhase.MATCH_FINISHED, sm.state.phase)

        var rematchClicked = false
        var exitClicked = false

        composeRule.setContent {
            JamBaziTheme {
                BattleshipGameplayScreen(
                    state = sm.state.redactedForViewer(p1),
                    localPlayerId = p1,
                    isSoloAi = true,
                    onRematch = { rematchClicked = true },
                    onExit = { exitClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("battleship_finished_dialog").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("شلیک").fetchSemanticsNodes().size >= 2)
        assertTrue(composeRule.onAllNodesWithText("اصابت").fetchSemanticsNodes().size >= 2)
        assertTrue(composeRule.onAllNodesWithText("دقت").fetchSemanticsNodes().size >= 2)
        assertTrue(composeRule.onAllNodesWithText("غرق‌شده").fetchSemanticsNodes().size >= 2)
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()
        composeRule.onNodeWithTag("battleship_victory_rematch_btn").performClick()
        composeRule.onNodeWithTag("battleship_victory_exit_btn").performClick()
        assertTrue(rematchClicked)
        assertTrue(exitClicked)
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
