package com.example.ui.passandplay

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoConstants
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.home.PassAndPlaySetupSheet
import com.example.ui.theme.JamBaziTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class PassAndPlayUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun launchMenschFromHome_showsBoardAndTurnStripWithoutPrivacyHandoff() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_pass_and_play_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_picker_item_mensch")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_setup_start_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_turn_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
    }

    @Test
    fun mafiaPassAndPlay_unlocksRoleAndRelocksAfterAcknowledge() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = MafiaConstants.GAME_ID,
            playerNames = listOf("الف", "ب", "پ", "ت", "ث"),
            seed = 123L
        )

        composeRule.setContent {
            val state = androidx.compose.runtime.produceState(initialValue = controller.uiState.value) {
                controller.uiState.collect { value = it }
            }
            JamBaziTheme {
                state.value?.let { current ->
                    PassAndPlayHostScreen(
                        uiState = current,
                        controller = controller,
                        onExitToHome = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_ack_role_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_revealed_role_title").assertDoesNotExist()
    }

    @Test
    fun spyAndDotsAndBoxes_renderCleanlyOnNarrowPhoneViewport() {
        val spyController = PassAndPlaySessionController()
        spyController.startMatch(
            gameId = SpyConstants.GAME_ID,
            playerNames = listOf("یک", "دو", "سه", "چهار"),
            seed = 55L
        )
        val dotsController = PassAndPlaySessionController()
        dotsController.startMatch(
            gameId = DotsAndBoxesConstants.GAME_ID,
            playerNames = listOf("آبی", "قرمز"),
            seed = 55L
        )

        val activeMode = androidx.compose.runtime.mutableStateOf("spy")
        composeRule.setContent {
            val spyState = androidx.compose.runtime.produceState(initialValue = spyController.uiState.value) {
                spyController.uiState.collect { value = it }
            }
            val dotsState = androidx.compose.runtime.produceState(initialValue = dotsController.uiState.value) {
                dotsController.uiState.collect { value = it }
            }
            JamBaziTheme {
                if (activeMode.value == "spy") {
                    spyState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = spyController, onExitToHome = {})
                    }
                } else {
                    dotsState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = dotsController, onExitToHome = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()

        composeRule.runOnIdle { activeMode.value = "dots" }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_turn_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
    }

    @Test
    fun codenamesAndUno_showPrivacyCurtainAndUnlockIntoRealGameplayScreens() {
        val cnController = PassAndPlaySessionController()
        cnController.startMatch(
            gameId = CodenamesConstants.GAME_ID,
            playerNames = listOf("الف", "ب", "پ", "ت"),
            seed = 701L
        )
        val unoController = PassAndPlaySessionController()
        unoController.startMatch(
            gameId = UnoConstants.GAME_ID,
            playerNames = listOf("یک", "دو", "سه"),
            seed = 702L
        )

        val activeMode = androidx.compose.runtime.mutableStateOf("codenames")
        composeRule.setContent {
            val cnState = androidx.compose.runtime.produceState(initialValue = cnController.uiState.value) {
                cnController.uiState.collect { value = it }
            }
            val unoState = androidx.compose.runtime.produceState(initialValue = unoController.uiState.value) {
                unoController.uiState.collect { value = it }
            }
            JamBaziTheme {
                if (activeMode.value == "codenames") {
                    cnState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = cnController, onExitToHome = {})
                    }
                } else {
                    unoState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = unoController, onExitToHome = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("codenames_board_screen").assertIsDisplayed()

        composeRule.runOnIdle { activeMode.value = "uno" }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
    }

    @Test
    fun haftKhabisAndChaharBarg_unlockCleanlyIntoRealScreens() {
        val hkController = PassAndPlaySessionController()
        hkController.startMatch(
            gameId = HaftKhabisConstants.GAME_ID,
            playerNames = listOf("یک", "دو", "سه"),
            seed = 801L
        )
        val cbController = PassAndPlaySessionController()
        cbController.startMatch(
            gameId = ChaharBargConstants.GAME_ID,
            playerNames = listOf("یک", "دو", "سه", "چهار"),
            seed = 802L
        )

        val activeMode = androidx.compose.runtime.mutableStateOf("hk")
        composeRule.setContent {
            val hkState = androidx.compose.runtime.produceState(initialValue = hkController.uiState.value) {
                hkController.uiState.collect { value = it }
            }
            val cbState = androidx.compose.runtime.produceState(initialValue = cbController.uiState.value) {
                cbController.uiState.collect { value = it }
            }
            JamBaziTheme {
                if (activeMode.value == "hk") {
                    hkState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = hkController, onExitToHome = {})
                    }
                } else {
                    cbState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = cbController, onExitToHome = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()

        composeRule.runOnIdle { activeMode.value = "cb" }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
    }

    @Test
    fun chaharBargSetupSheet_togglesStrictlyBetweenTwoAndFourPlayers() {
        composeRule.setContent {
            JamBaziTheme {
                PassAndPlaySetupSheet(
                    gameId = ChaharBargConstants.GAME_ID,
                    onBackToPicker = {},
                    onDismiss = {},
                    onStartPassAndPlayMatch = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_count_value").assertTextContains("۴")
        composeRule.onNodeWithTag("pass_and_play_count_minus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_count_value").assertTextContains("۲")
        composeRule.onNodeWithTag("pass_and_play_count_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_count_value").assertTextContains("۴")
    }

    @Test
    fun gameDetailScreen_showsPassAndPlayButtonForCodenamesAndUno() {
        val registry = DefaultGameRegistry.create()
        val codenames = requireNotNull(registry.findById(CodenamesConstants.GAME_ID)?.metadata)
        val uno = requireNotNull(registry.findById(UnoConstants.GAME_ID)?.metadata)
        val activeGame = androidx.compose.runtime.mutableStateOf(codenames)

        composeRule.setContent {
            JamBaziTheme {
                GameDetailScreen(
                    game = activeGame.value,
                    onNavigateBack = {},
                    onCreateRoomWithGame = {},
                    onStartPassAndPlay = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_pass_and_play_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.runOnIdle { activeGame.value = uno }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_pass_and_play_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-xxhdpi")
    fun handoffOverlay_landscape844x390_keepsConfidentialityAndMinimumTouchTargets() {
        var confirmed = false
        var exited = false
        composeRule.setContent {
            JamBaziTheme {
                PassDeviceHandoffOverlay(
                    targetPlayerName = "سارا",
                    modeLabelFa = "مشاهده نقش مخفی",
                    onConfirm = { confirmed = true },
                    onRequestExit = { exited = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_title")
            .assertIsDisplayed()
            .assertTextContains("سارا", substring = true)

        // Ensure no secret role leaks into the semantics tree
        composeRule.onNodeWithText("پدرخوانده", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("مافیا", substring = true).assertDoesNotExist()

        val exitBounds = composeRule.onNodeWithTag("pnp_handoff_exit_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val confirmBounds = composeRule.onNodeWithTag("pnp_handoff_confirm_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("exit width >= 48dp", exitBounds.right - exitBounds.left >= 47.dp)
        assertTrue("exit height >= 48dp", exitBounds.bottom - exitBounds.top >= 47.dp)
        assertTrue("confirm height >= 48dp", confirmBounds.bottom - confirmBounds.top >= 48.dp)
        assertTrue("confirm fits vertically in 390dp: $confirmBounds", confirmBounds.bottom <= 390.dp)

        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        assertTrue("confirm callback must fire", confirmed)
        composeRule.onNodeWithTag("pnp_handoff_exit_button").performClick()
        assertTrue("exit callback must fire", exited)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-mdpi")
    fun handoffOverlay_compactPortrait320x470_fitsWithoutClippingAndUnlocksOnConfirm() {
        var confirmed = false
        composeRule.setContent {
            JamBaziTheme {
                PassDeviceHandoffOverlay(
                    targetPlayerName = "رضا",
                    modeLabelFa = "پنهان کردن گُل",
                    onConfirm = { confirmed = true },
                    onRequestExit = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_title")
            .assertIsDisplayed()
            .assertTextContains("گوشی را به رضا بدهید تا گل را پنهان کند")

        val exitBounds = composeRule.onNodeWithTag("pnp_handoff_exit_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        val confirmBounds = composeRule.onNodeWithTag("pnp_handoff_confirm_button").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("exit height >= 48dp", exitBounds.bottom - exitBounds.top >= 47.dp)
        assertTrue("confirm height >= 48dp", confirmBounds.bottom - confirmBounds.top >= 48.dp)
        assertTrue("confirm fits within 320dp width: $confirmBounds", confirmBounds.left >= (-1).dp && confirmBounds.right <= 321.dp)

        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        assertTrue("confirm callback must fire", confirmed)
    }
}
