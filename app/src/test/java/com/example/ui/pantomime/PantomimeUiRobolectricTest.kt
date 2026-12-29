package com.example.ui.pantomime

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeCommand
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeRulesConfig
import com.example.game.pantomime.PantomimeStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.ui.passandplay.PassAndPlayHostScreen
import com.example.ui.passandplay.PassAndPlaySessionController
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class PantomimeUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val players = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "علی", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "سارا", 2L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p3"), "رضا", 3L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p4"), "مینا", 4L, ParticipantStatus.ACTIVE)
    )

    private fun ctx(seq: Long) = GameSessionContext(
        roomId = RoomId("pm-ui-test"),
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = null,
        participants = players.associateBy { it.playerId },
        logIndex = seq,
        logTerm = 1L
    )

    @Test
    fun nonActorPreviewAndActing_neverLeaksSecretWord() {
        val sm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = players,
            matchSeed = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
        )
        val actor = requireNotNull(sm.state.activeActorPlayerId)
        val spectator = players.first { it.playerId != actor }.playerId
        sm.applyCommand(ctx(1), ActionId("s1"), PantomimeCommand.StartMatch(actor, 1000L))
        sm.applyCommand(
            ctx(2),
            ActionId("s2"),
            PantomimeCommand.SelectCategoryAndDifficulty(
                actorPlayerId = actor,
                category = PantomimeCategory.GENERAL_OBJECTS,
                difficulty = PantomimeDifficulty.MEDIUM,
                nowLogicalMs = 2000L
            )
        )
        val secretWord = requireNotNull(sm.state.currentWord?.textFa)
        val previewState = sm.state

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = previewState,
                        localPlayerId = spectator,
                        isSharedDevice = false,
                        logicalNowMs = 2000L
                    )
                }
            }
        }
        composeRule.waitForIdle()

        assertTrue(
            "Non-actor preview must NEVER leak secret word '$secretWord'",
            composeRule.onAllNodesWithText(secretWord, substring = true).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun sharedDeviceActing_concealsWordUntilPeekToggle_andFullPhaseFlowWorks() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = PantomimeConstants.GAME_ID,
            playerNames = listOf("علی", "سارا", "رضا", "مینا"),
            seed = 42L
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val uiState by controller.uiState.collectAsState()
                    val current = uiState
                    if (current != null) {
                        PassAndPlayHostScreen(
                            uiState = current,
                            controller = controller,
                            onExitToHome = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Phase 1: TEAM_SETUP
        composeRule.onNodeWithTag("pantomime_start_match_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        // Phase 2: PICK_CATEGORY_AND_DIFFICULTY
        composeRule.onNodeWithTag("pantomime_confirm_pick_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val previewUi = requireNotNull(controller.uiState.value)
        assertEquals(PantomimePhase.ACTOR_PREVIEW, previewUi.snapshot.activePantomimeState?.phase)
        assertNotNull("Privacy handoff curtain must lock on ACTOR_PREVIEW", previewUi.pendingPrivacyHandoffForPlayerId)
        assertNull("Secret word must be redacted while privacy curtain is locked", previewUi.snapshot.activePantomimeState?.currentWord)

        // Unlock privacy curtain
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        val firstWord = requireNotNull(controller.uiState.value?.snapshot?.activePantomimeState?.currentWord?.textFa)

        // Swap word once in ACTOR_PREVIEW
        composeRule.onNodeWithTag("pantomime_swap_word_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val swappedWord = requireNotNull(controller.uiState.value?.snapshot?.activePantomimeState?.currentWord?.textFa)
        assertFalse("Swapped word should differ from initial word", firstWord == swappedWord)

        // Phase 3 -> 4: ACTING_LIVE (shared-device word concealed by default)
        composeRule.onNodeWithTag("pantomime_start_timer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.ACTING_LIVE, controller.uiState.value?.snapshot?.activePantomimeState?.phase)
        assertTrue(
            "Shared-device acting screen must conceal word by default",
            composeRule.onAllNodesWithText(swappedWord, substring = true).fetchSemanticsNodes().isEmpty()
        )

        // Toggle peek reveals word, toggling again hides it
        composeRule.onNodeWithTag("pantomime_peek_word_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(swappedWord, substring = true).assertIsDisplayed()

        // Record a foul, then mark guessed
        composeRule.onNodeWithTag("pantomime_foul_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, controller.uiState.value?.snapshot?.activePantomimeState?.foulsThisTurn)

        composeRule.onNodeWithTag("pantomime_guessed_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.TURN_SUMMARY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        // Advance to next turn
        composeRule.onNodeWithTag("pantomime_next_turn_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        // Test timer expiration via logical clock
        composeRule.onNodeWithTag("pantomime_confirm_pick_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pantomime_start_timer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.ACTING_LIVE, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        composeRule.runOnIdle {
            controller.tickLogicalClock(200_000L)
        }
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.TURN_SUMMARY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)
    }

    @Test
    fun finishedMatch_displaysPodiumSection() {
        val sm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = players,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        var seq = 1L
        var now = 1_000L
        sm.applyCommand(ctx(seq++), ActionId("st"), PantomimeCommand.StartMatch(sm.state.activeActorPlayerId!!, now))
        var guard = 0
        while (sm.state.phase != PantomimePhase.MATCH_FINISHED && guard < 100) {
            guard++
            now += 1_000L
            val actor = sm.state.activeActorPlayerId!!
            val opposing = sm.state.seats.values.first { it.teamId != sm.state.activeTeam?.teamId }.playerId
            when (sm.state.phase) {
                PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.SelectCategoryAndDifficulty(actor, PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, now))
                PantomimePhase.ACTOR_PREVIEW ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.StartActingTimer(actor, now))
                PantomimePhase.ACTING_LIVE ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.MarkWordGuessed(opposing, now))
                PantomimePhase.TURN_SUMMARY ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.AdvanceNextTurn(actor, now))
                else -> break
            }
        }
        val finishedState = sm.state
        assertEquals(PantomimePhase.MATCH_FINISHED, finishedState.phase)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = finishedState,
                        localPlayerId = players.first().playerId,
                        isSharedDevice = true,
                        logicalNowMs = now
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pantomime_finished_section").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_rematch_button").performScrollTo().assertIsDisplayed()
    }

    private fun buildActiveActingState(): Triple<com.example.game.pantomime.PantomimeState, PlayerId, PlayerId> {
        val sm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = players,
            matchSeed = byteArrayOf(7, 14, 21, 28, 35, 42, 49, 56)
        )
        val actor = requireNotNull(sm.state.activeActorPlayerId)
        val spectator = players.first { it.playerId != actor }.playerId
        sm.applyCommand(ctx(1), ActionId("act1"), PantomimeCommand.StartMatch(actor, 1_000L))
        sm.applyCommand(
            ctx(2),
            ActionId("act2"),
            PantomimeCommand.SelectCategoryAndDifficulty(
                actorPlayerId = actor,
                category = PantomimeCategory.JOBS_SPORTS,
                difficulty = PantomimeDifficulty.MEDIUM,
                nowLogicalMs = 2_000L
            )
        )
        sm.applyCommand(ctx(3), ActionId("act3"), PantomimeCommand.StartActingTimer(actor, 3_000L))
        assertEquals(PantomimePhase.ACTING_LIVE, sm.state.phase)
        return Triple(sm.state, actor, spectator)
    }

    private fun buildFinishedState(): Pair<com.example.game.pantomime.PantomimeState, Long> {
        val sm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = players,
            matchSeed = byteArrayOf(3, 6, 9, 12, 15, 18, 21, 24)
        )
        var seq = 1L
        var now = 1_000L
        sm.applyCommand(ctx(seq++), ActionId("f_start"), PantomimeCommand.StartMatch(sm.state.activeActorPlayerId!!, now))
        var guard = 0
        while (sm.state.phase != PantomimePhase.MATCH_FINISHED && guard < 100) {
            guard++
            now += 1_000L
            val actor = sm.state.activeActorPlayerId!!
            val opposing = sm.state.seats.values.first { it.teamId != sm.state.activeTeam?.teamId }.playerId
            when (sm.state.phase) {
                PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY ->
                    sm.applyCommand(
                        ctx(seq++),
                        ActionId("f$seq"),
                        PantomimeCommand.SelectCategoryAndDifficulty(actor, PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, now)
                    )
                PantomimePhase.ACTOR_PREVIEW ->
                    sm.applyCommand(ctx(seq++), ActionId("f$seq"), PantomimeCommand.StartActingTimer(actor, now))
                PantomimePhase.ACTING_LIVE ->
                    sm.applyCommand(ctx(seq++), ActionId("f$seq"), PantomimeCommand.MarkWordGuessed(opposing, now))
                PantomimePhase.TURN_SUMMARY ->
                    sm.applyCommand(ctx(seq++), ActionId("f$seq"), PantomimeCommand.AdvanceNextTurn(actor, now))
                else -> break
            }
        }
        assertEquals(PantomimePhase.MATCH_FINISHED, sm.state.phase)
        return sm.state to now
    }

    @Test
    fun activeActing_confidentiality_hidesWordFromSpectatorAndShowsToActor() {
        val (actingState, actor, spectator) = buildActiveActingState()
        val secretWord = requireNotNull(actingState.currentWord?.textFa)
        val secretHint = actingState.currentWord.hintTagFa
        var currentViewer by androidx.compose.runtime.mutableStateOf(spectator)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = actingState,
                        localPlayerId = currentViewer,
                        isSharedDevice = false,
                        logicalNowMs = 5_000L
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Spectator must NEVER see the secret word or hint
        composeRule.onNodeWithTag("pantomime_masked_word_card").assertIsDisplayed()
        assertTrue(
            "Spectator must NEVER see secret word '$secretWord' during ACTING_LIVE",
            composeRule.onAllNodesWithText(secretWord, substring = true).fetchSemanticsNodes().isEmpty()
        )
        if (secretHint.isNotBlank()) {
            assertTrue(
                "Spectator must NEVER see secret hint '$secretHint' during ACTING_LIVE",
                composeRule.onAllNodesWithText(secretHint, substring = true).fetchSemanticsNodes().isEmpty()
            )
        }

        // Switch to authorized actor -> sees cue card and secret word
        composeRule.runOnIdle { currentViewer = actor }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pantomime_cue_card").assertIsDisplayed()
        composeRule.onNodeWithText(secretWord, substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollStage_rendersCueTimerAndActionsWithValidTouchTargets() {
        val (actingState, actor, _) = buildActiveActingState()
        var exitCount = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = actingState,
                        localPlayerId = actor,
                        isSharedDevice = false,
                        logicalNowMs = 5_000L,
                        onExit = { exitCount++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Zero-scroll visibility across both zones
        composeRule.onNodeWithTag("pantomime_cue_card").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_timer_ring").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_guessed_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_foul_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_skip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_exit_top_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_rules_button").assertIsDisplayed()

        // Verify cue-card stage and action dock do not overlap horizontally
        val cueBounds = composeRule.onNodeWithTag("pantomime_cue_card").getUnclippedBoundsInRoot()
        val guessedBounds = composeRule.onNodeWithTag("pantomime_guessed_button").getUnclippedBoundsInRoot()
        val horizontallySeparated =
            cueBounds.left >= guessedBounds.right - 2.dp ||
                guessedBounds.left >= cueBounds.right - 2.dp
        assertTrue(
            "Expected cue ($cueBounds) and guessed button ($guessedBounds) side-by-side without overlap",
            horizontallySeparated
        )

        // Verify IconButton touch targets >= 48dp
        val density = composeRule.density.density
        listOf("pantomime_exit_top_button", "pantomime_rules_button").forEach { tag ->
            val tb = composeRule.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
            assertTrue("$tag touch width < 48dp: ${tb.width / density}dp", tb.width / density >= 47.5f)
            assertTrue("$tag touch height < 48dp: ${tb.height / density}dp", tb.height / density >= 47.5f)
        }

        // Open and dismiss rules modal (separate sibling scrim)
        composeRule.onNodeWithTag("pantomime_rules_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pantomime_rules_modal").assertIsDisplayed()
        composeRule.onNodeWithText("متوجه شدم").performClick()
        composeRule.waitForIdle()

        // Exit callback works
        composeRule.onNodeWithTag("pantomime_exit_top_button").performClick()
        assertEquals(1, exitCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersStageAndActionsWithoutClipping() {
        val (actingState, actor, _) = buildActiveActingState()

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = actingState,
                        localPlayerId = actor,
                        isSharedDevice = false,
                        logicalNowMs = 5_000L
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pantomime_cue_card").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_timer_ring").assertIsDisplayed()
        listOf("pantomime_guessed_button", "pantomime_foul_button", "pantomime_skip_button").forEach { tag ->
            val node = composeRule.onNodeWithTag(tag).assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue("$tag left clipped: $bounds", bounds.left >= (-1).dp)
            assertTrue("$tag right clipped: $bounds", bounds.right <= 321.dp)
            assertTrue("$tag bottom clipped: $bounds", bounds.bottom <= 471.dp)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun victoryOverlay_landscape_rendersSideBySideRematchAndExitCallbacks() {
        val (finishedState, now) = buildFinishedState()
        var rematchCount = 0
        var exitCount = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = finishedState,
                        localPlayerId = players.first().playerId,
                        isSharedDevice = true,
                        logicalNowMs = now,
                        onRematch = { rematchCount++ },
                        onExit = { exitCount++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pantomime_finished_section").assertIsDisplayed()
        val rematchNode = composeRule.onNodeWithTag("pantomime_rematch_button").assertIsDisplayed()
        val exitNode = composeRule.onNodeWithTag("pantomime_exit_button").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        val rBounds = rematchNode.getUnclippedBoundsInRoot()
        val eBounds = exitNode.getUnclippedBoundsInRoot()
        assertTrue("Rematch outside 390dp height: $rBounds", rBounds.bottom <= 391.dp)
        assertTrue("Exit outside 390dp height: $eBounds", eBounds.bottom <= 391.dp)
        assertTrue(
            "Expected side-by-side layout: rematch=$rBounds exit=$eBounds",
            kotlin.math.abs(rBounds.top.value - eBounds.top.value) <= 12f
        )

        rematchNode.performClick()
        exitNode.performClick()
        assertEquals(1, rematchCount)
        assertEquals(1, exitCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun victoryOverlay_compactPortrait_rendersSideBySideRematchAndExitCallbacks() {
        val (finishedState, now) = buildFinishedState()
        var rematchCount = 0
        var exitCount = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = finishedState,
                        localPlayerId = players.first().playerId,
                        isSharedDevice = true,
                        logicalNowMs = now,
                        onRematch = { rematchCount++ },
                        onExit = { exitCount++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pantomime_finished_section").assertIsDisplayed()
        val rematchNode = composeRule.onNodeWithTag("pantomime_rematch_button").assertIsDisplayed()
        val exitNode = composeRule.onNodeWithTag("pantomime_exit_button").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithText("خروج").assertIsDisplayed()

        val rBounds = rematchNode.getUnclippedBoundsInRoot()
        val eBounds = exitNode.getUnclippedBoundsInRoot()
        assertTrue("Rematch clipped in 320x470: $rBounds", rBounds.left >= (-1).dp && rBounds.right <= 321.dp && rBounds.bottom <= 471.dp)
        assertTrue("Exit clipped in 320x470: $eBounds", eBounds.left >= (-1).dp && eBounds.right <= 321.dp && eBounds.bottom <= 471.dp)
        assertTrue(
            "Expected side-by-side buttons: rematch=$rBounds exit=$eBounds",
            kotlin.math.abs(rBounds.top.value - eBounds.top.value) <= 12f
        )

        rematchNode.performClick()
        exitNode.performClick()
        assertEquals(1, rematchCount)
        assertEquals(1, exitCount)
    }
}
