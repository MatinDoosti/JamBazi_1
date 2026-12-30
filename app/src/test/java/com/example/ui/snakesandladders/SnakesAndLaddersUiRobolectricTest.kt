package com.example.ui.snakesandladders

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.BotDifficulty
import com.example.domain.model.MatchOutcomeAttribution
import com.example.domain.model.MatchPlayMode
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.snakesandladders.SnakesAndLaddersCommand
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersFinishRule
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersSpecialTile
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.game.snakesandladders.SnakesAndLaddersStateMachine
import com.example.game.snakesandladders.SnakesAndLaddersTurnEvent
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.session.CompletedMatchRecordExtractor
import com.example.ui.gamedetail.GameDetailScreen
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
class SnakesAndLaddersUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val participants = listOf(
        GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
    )

    private fun ctx(seq: Long) = GameSessionContext(
        roomId = RoomId("sl-ui-test"),
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = null,
        participants = participants.associateBy { it.playerId },
        logIndex = seq,
        logTerm = 1L
    )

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
    fun gameplayScreen_rendersClassicAndPartyChallengePillsBoardAndPlayerChips() {
        val partySm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                finishRule = SnakesAndLaddersFinishRule.EXACT_STAY
            ),
            initialParticipants = participants,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = partySm.state,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = {},
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_mode_pill").assertIsDisplayed()
        composeRule.onNodeWithText("چالشی دورهمی").assertIsDisplayed()
        composeRule.onNodeWithText("توقف برای عدد دقیق").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p2").assertIsDisplayed()
    }

    @Test
    fun rollDiceButton_triggersCallbackAndShowsFloatingEventBanner() {
        var rollCount = 0
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.CLASSIC),
            initialParticipants = participants,
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2),
            fixedDiceSequence = listOf(4)
        )
        sm.applyCommand(ctx(1), ActionId("r1"), SnakesAndLaddersCommand.RollDice(p1))

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = sm.state,
                localPlayerId = p2,
                isSharedDevice = true,
                onRollDice = { rollCount += 1 },
                onChooseSwapTarget = {},
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_event_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_dice_face").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_roll_dice_button").performClick()
        assertEquals(1, rollCount)
    }

    @Test
    fun swapChoiceOverlay_invokesOpponentTargetAndSkipCallbacks() {
        val chosenTargets = mutableListOf<String?>()
        val swapState = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 26),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 62)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE,
            lastDiceValue = 3,
            lastEvent = SnakesAndLaddersTurnEvent(
                actorId = p1,
                diceValue = 3,
                fromPosition = 23,
                landedPosition = 26,
                finalPosition = 26,
                triggeredSpecial = SnakesAndLaddersSpecialTile.SWAP_CHOICE,
                summaryFa = "آرش به خانه جابه‌جایی تاکتیکی (۲۶) رسید."
            ),
            rulesConfig = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = swapState,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = { chosenTargets += it },
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_swap_choice_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_swap_target_p2").performClick()
        composeRule.onNodeWithTag("snakes_swap_skip_button").performClick()
        assertEquals(listOf("p2", null), chosenTargets)
    }

    @Test
    fun matchFinishedCard_rendersStandingsAndTriggersRematchAndExit() {
        var rematched = 0
        var exited = 0
        val finishedState = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 100, laddersClimbed = 3),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 74, snakesBitten = 2)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.MATCH_FINISHED,
            winnerPlayerId = p1,
            standings = SnakesAndLaddersStateMachine.computeStandings(
                listOf(
                    SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 100, laddersClimbed = 3),
                    SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 74, snakesBitten = 2)
                ),
                winnerId = p1
            )
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = finishedState,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = {},
                onRematch = { rematched += 1 },
                onExit = { exited += 1 }
            )
        }

        composeRule.onNodeWithTag("snakes_finished_section").assertIsDisplayed()
        composeRule.onNodeWithText("برنده: آرش!").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_rematch_button").performClick()
        composeRule.onNodeWithTag("snakes_exit_button").performClick()
        assertEquals(1, rematched)
        assertEquals(1, exited)
    }

    @Test
    fun passAndPlayHostScreen_launchesOpenBoardWithoutPrivacyCurtainAndSoloBotStepsCleanly() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = SnakesAndLaddersConstants.GAME_ID,
            playerNames = listOf("آرش", "سارا"),
            seed = 4242L
        )

        renderRtl {
            val state by controller.uiState.collectAsState()
            state?.let {
                PassAndPlayHostScreen(
                    uiState = it,
                    controller = controller,
                    onExitToHome = {}
                )
            }
        }

        assertTrue(composeRule.onAllNodesWithTag("pnp_handoff_overlay").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_roll_dice_button").performClick()

        val afterRoll = requireNotNull(controller.uiState.value)
        assertNull(afterRoll.pendingPrivacyHandoffForPlayerId)
        assertNotNull(afterRoll.snapshot.activeSnakesAndLaddersState?.lastDiceValue)

        // Verify Solo-AI bot turn & stats attribution
        controller.startSoloSnakesAndLaddersMatch(
            botCount = 1,
            rulesConfig = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE),
            botDifficulty = BotDifficulty.HARD,
            humanDisplayName = "آرش",
            seed = 1234L
        )
        val soloInitial = requireNotNull(controller.uiState.value)
        assertTrue(soloInitial.isSoloAiMode)
        assertEquals(1, soloInitial.botPlayerIds.size)
        assertEquals(BotDifficulty.HARD, soloInitial.botDifficulty)
        val humanId = soloInitial.playerIds.first()
        val soloRecord = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
            matchId = "solo:sl:1",
            gameId = SnakesAndLaddersConstants.GAME_ID,
            snapshot = soloInitial.snapshot,
            playerNames = soloInitial.playerNames,
            orderedPlayerIds = soloInitial.playerIds,
            isSoloAi = true,
            botDifficulty = BotDifficulty.HARD,
            humanPlayerId = humanId
        )
        assertNotNull(soloRecord)
        assertEquals(MatchPlayMode.SOLO_AI, soloRecord!!.mode)
        assertEquals(BotDifficulty.HARD, soloRecord.botDifficulty)
        assertEquals(MatchOutcomeAttribution.PERSONAL_LOSS, soloRecord.attribution)
    }

    @Test
    fun gameDetailScreen_showsBothSoloAiAndPassAndPlayButtonsForSnakesAndLadders() {
        val registry = DefaultGameRegistry.create()
        val game = requireNotNull(registry.findById(SnakesAndLaddersConstants.GAME_ID)).metadata

        renderRtl {
            GameDetailScreen(
                game = game,
                onNavigateBack = {},
                onCreateRoomWithGame = {},
                onStartSoloSnakesAndLadders = { _, _, _ -> },
                onStartPassAndPlay = {}
            )
        }

        composeRule.onNodeWithTag("game_detail_pass_and_play_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("بازی روی یک گوشی («مار و پله»)").assertIsDisplayed()
        composeRule.onNodeWithTag("game_detail_solo_bot_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("بازی تک‌نفره با هوش مصنوعی (مار و پله)").assertIsDisplayed()
    }

    @Test
    fun boardGeometry_maintainsStrictLtrBoustrophedonLayoutInRtlContext() {
        val board = com.example.game.snakesandladders.SnakesAndLaddersBoard
        val tile1 = board.tileToGridCoord(1)
        val tile10 = board.tileToGridCoord(10)
        val tile11 = board.tileToGridCoord(11)
        val tile100 = board.tileToGridCoord(100)
        assertEquals(9, tile1.rowFromTop)
        assertEquals(0, tile1.colFromLeft)
        assertEquals(9, tile10.rowFromTop)
        assertEquals(9, tile10.colFromLeft)
        assertEquals(8, tile11.rowFromTop)
        assertEquals(9, tile11.colFromLeft)
        assertEquals(0, tile100.rowFromTop)
        assertEquals(0, tile100.colFromLeft)

        val state = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 24),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 24),
                SnakesAndLaddersPlayerState(PlayerId("p3"), "نیما", seatIndex = 2, colorIndex = 2, position = 67)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.AWAITING_ROLL
        )

        renderRtl {
            SnakesAndLaddersBoardView(state = state)
        }

        val bounds = composeRule.onNodeWithTag("snakes_board_canvas").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Expected square board, got ${bounds.width}x${bounds.height}", kotlin.math.abs(bounds.width - bounds.height) < 2f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersBoardControlColumnAndDiceTrayInsideViewport() {
        var rollCount = 0
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val state = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 42, laddersClimbed = 2),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 28, snakesBitten = 1),
                SnakesAndLaddersPlayerState(p3, "نیما", seatIndex = 2, colorIndex = 2, position = 19, shields = 1),
                SnakesAndLaddersPlayerState(p4, "مینا", seatIndex = 3, colorIndex = 3, position = 42)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.AWAITING_ROLL,
            lastDiceValue = 5,
            consecutiveSixes = 1,
            lastEvent = SnakesAndLaddersTurnEvent(
                actorId = p1,
                diceValue = 5,
                fromPosition = 21,
                landedPosition = 21,
                finalPosition = 42,
                climbedLadder = 21 to 42,
                summaryFa = "آرش از پله ۲۱ به ۴۲ صعود کرد!"
            ),
            rulesConfig = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                finishRule = SnakesAndLaddersFinishRule.BOUNCE_BACK
            )
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = state,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = { rollCount += 1 },
                onChooseSwapTarget = {},
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_mode_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p3").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p4").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_event_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_dice_face").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_roll_dice_button").assertIsDisplayed().performClick()
        assertEquals(1, rollCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersAllPrimaryControlsWithoutClipping() {
        var rollCount = 0
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val state = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 42, laddersClimbed = 1),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 19, snakesBitten = 1),
                SnakesAndLaddersPlayerState(p3, "نیما", seatIndex = 2, colorIndex = 2, position = 11),
                SnakesAndLaddersPlayerState(p4, "مینا", seatIndex = 3, colorIndex = 3, position = 19)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.AWAITING_ROLL,
            lastDiceValue = 3,
            consecutiveSixes = 2,
            lastEvent = SnakesAndLaddersTurnEvent(
                actorId = p2,
                diceValue = 3,
                fromPosition = 59,
                landedPosition = 62,
                finalPosition = 19,
                bittenBySnake = 62 to 19,
                summaryFa = "مار! سارا از ۶۲ به ۱۹ سقوط کرد."
            ),
            rulesConfig = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = state,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = { rollCount += 1 },
                onChooseSwapTarget = {},
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_mode_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p3").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p4").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_dice_face").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_roll_dice_button").assertIsDisplayed().performClick()
        assertEquals(1, rollCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDialog_displaysRankingsAndCallbacks() {
        var rematched = 0
        var exited = 0
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val players = listOf(
            SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 100, laddersClimbed = 3),
            SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 82, laddersClimbed = 2, snakesBitten = 1),
            SnakesAndLaddersPlayerState(p3, "نیما", seatIndex = 2, colorIndex = 2, position = 61, snakesBitten = 2),
            SnakesAndLaddersPlayerState(p4, "مینا", seatIndex = 3, colorIndex = 3, position = 44, snakesBitten = 3)
        )
        val finishedState = SnakesAndLaddersState(
            players = players,
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.MATCH_FINISHED,
            winnerPlayerId = p1,
            standings = SnakesAndLaddersStateMachine.computeStandings(players, winnerId = p1)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = finishedState,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = {},
                onRematch = { rematched += 1 },
                onExit = { exited += 1 }
            )
        }

        composeRule.onNodeWithTag("snakes_finished_section").assertIsDisplayed()
        composeRule.onNodeWithText("برنده: آرش!").assertIsDisplayed()
        composeRule.onNodeWithText("دست دوباره").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_rematch_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("snakes_exit_button").assertIsDisplayed().performClick()
        assertEquals(1, rematched)
        assertEquals(1, exited)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitVictoryDialog_displaysRankingsAndCallbacks() {
        var rematched = 0
        var exited = 0
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val players = listOf(
            SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 100, laddersClimbed = 3),
            SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 82, laddersClimbed = 1),
            SnakesAndLaddersPlayerState(p3, "نیما", seatIndex = 2, colorIndex = 2, position = 61, snakesBitten = 1),
            SnakesAndLaddersPlayerState(p4, "مینا", seatIndex = 3, colorIndex = 3, position = 35, snakesBitten = 2)
        )
        val finishedState = SnakesAndLaddersState(
            players = players,
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.MATCH_FINISHED,
            winnerPlayerId = p1,
            standings = SnakesAndLaddersStateMachine.computeStandings(players, winnerId = p1)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = finishedState,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = {},
                onRematch = { rematched += 1 },
                onExit = { exited += 1 }
            )
        }

        composeRule.onNodeWithTag("snakes_finished_section").assertIsDisplayed()
        composeRule.onNodeWithText("برنده: آرش!").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_rematch_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("snakes_exit_button").assertIsDisplayed().performClick()
        assertEquals(1, rematched)
        assertEquals(1, exited)
    }

    @Test
    fun phase112_snakesWebpAssetsDecodeWithinSizeBudgets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.bg_snakes_garden_table, opts)
        assertTrue("bg_snakes_garden_table must decode", opts.outWidth > 0 && opts.outHeight > 0)
        val (bgW, bgH) = readWebpDimensions(context, R.drawable.bg_snakes_garden_table)
        assertEquals("bg_snakes_garden_table width", 960, bgW)
        assertEquals("bg_snakes_garden_table height", 540, bgH)

        listOf(
            R.drawable.ic_sal_ladder_emblem,
            R.drawable.ic_sal_snake_emblem,
            R.drawable.ic_sal_shield_charm,
            R.drawable.ic_sal_crown_finish
        ).forEach { resId ->
            val spriteOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, spriteOpts)
            assertTrue("Sprite $resId must decode", spriteOpts.outWidth > 0 && spriteOpts.outHeight > 0)
            val (w, h) = readWebpDimensions(context, resId)
            assertEquals("Expected sprite width 144", 144, w)
            assertEquals("Expected sprite height 144", 144, h)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun phase112_soloSnakesQuickPresetAppliesConfigAndMeetsTouchTarget() {
        var capturedBots = -1
        var capturedConfig: SnakesAndLaddersRulesConfig? = null
        var capturedDiff: BotDifficulty? = null

        renderRtl {
            SoloSnakesAndLaddersSetupDialog(
                onStartSoloMatch = { bots, cfg, diff ->
                    capturedBots = bots
                    capturedConfig = cfg
                    capturedDiff = diff
                },
                onDismiss = {}
            )
        }

        val presetNode = composeRule.onNodeWithTag("solo_snakes_preset_party").performScrollTo()
        presetNode.assertIsDisplayed()
        val bounds = presetNode.getUnclippedBoundsInRoot()
        assertTrue("Expected preset height >= 48dp, got ${bounds.bottom - bounds.top}", (bounds.bottom - bounds.top).value >= 47.5f)

        presetNode.performClick()
        composeRule.onNodeWithTag("solo_snakes_start_button").performClick()

        assertEquals(2, capturedBots)
        assertEquals(SnakesAndLaddersMode.PARTY_CHALLENGE, capturedConfig?.mode)
        assertEquals(SnakesAndLaddersFinishRule.BOUNCE_BACK, capturedConfig?.finishRule)
        assertEquals(BotDifficulty.MEDIUM, capturedDiff)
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
            else -> error("Unsupported WebP chunk $fourcc")
        }
    }
}
