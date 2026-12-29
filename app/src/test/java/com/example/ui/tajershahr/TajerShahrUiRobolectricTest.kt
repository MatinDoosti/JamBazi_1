package com.example.ui.tajershahr

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.game.core.GameParticipantSnapshot
import com.example.game.tajershahr.TajerAuctionState
import com.example.game.tajershahr.TajerCardDeckType
import com.example.game.tajershahr.TajerDrawnCardEvent
import com.example.game.tajershahr.TajerEndReason
import com.example.game.tajershahr.TajerPendingDebt
import com.example.game.tajershahr.TajerPropertyOwnership
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrStateMachine
import com.example.game.tajershahr.TajerTurnPhase
import com.example.domain.model.AppPreferences
import com.example.domain.model.GameAnimationSpeed
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h390dp-land-mdpi")
class TajerShahrUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun twoParticipants(): List<GameParticipantSnapshot> = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "علی", 2L, ParticipantStatus.ACTIVE)
    )

    @Test
    fun awaitingRoll_landscapeRendersBoardSidebarDockAndTriggersRollDice() {
        val state = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-roll"),
            initialParticipants = twoParticipants()
        ).state
        var rolled = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = state,
                        onRollDice = { rolled = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_board_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_player_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_round_label").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_dock_trade_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_dock_build_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_dock_sell_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_dock_mortgage_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_dock_unmortgage_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_roll_dice_button").assertIsDisplayed().performClick()
        assertTrue(rolled)
    }

    @Test
    fun awaitingBuyDecision_showsTitleDeedAndTriggersBuyAuctionOrSkip() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-buy"),
            initialParticipants = twoParticipants()
        ).state
        val buyState = base.copy(
            phase = TajerTurnPhase.AWAITING_BUY_DECISION,
            pendingBuyTileIndex = 38 // تهران (400)
        )
        var bought = false
        var auctioned = false
        var skipped = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = buyState,
                        onBuyProperty = { bought = true },
                        onStartAuction = { auctioned = true },
                        onSkipBuyProperty = { skipped = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_buy_offer_card").assertIsDisplayed()
        composeRule.onNodeWithText("پیشنهاد خرید: تهران").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_buy_property_button").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("tajer_start_auction_button").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("tajer_skip_buy_button").performClick()
        assertTrue(bought)
        assertTrue(auctioned)
        assertTrue(skipped)
    }

    @Test
    fun awaitingAuction_showsLiveBidsAndTriggersBidOrPass() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-auction"),
            initialParticipants = twoParticipants()
        ).state
        val auctionState = base.copy(
            phase = TajerTurnPhase.AWAITING_AUCTION,
            pendingAuction = TajerAuctionState(
                tileIndex = 33, // اصفهان
                currentBid = 100,
                highestBidderId = "p2",
                activeBidderIds = listOf("p1", "p2"),
                currentBidderIndex = 0
            )
        )
        var bidAmount = -1
        var passed = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = auctionState,
                        onPlaceAuctionBid = { bidAmount = it },
                        onPassAuction = { passed = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_auction_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_auction_bid_50_button").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("tajer_auction_pass_button").performClick()
        assertEquals(150, bidAmount)
        assertTrue(passed)
    }

    @Test
    fun tradeComposer_opensFromDockWithLegibleFullCityNames() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-trade"),
            initialParticipants = twoParticipants()
        ).state
        val tradeState = base.copy(
            phase = TajerTurnPhase.AWAITING_END_TURN,
            properties = mapOf(
                11 to TajerPropertyOwnership("p1", level = 0, isMortgaged = false), // نیشابور
                22 to TajerPropertyOwnership("p2", level = 0, isMortgaged = false)  // بندرعباس
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(state = tradeState)
                }
            }
        }

        composeRule.onNodeWithTag("tajer_dock_trade_button").performClick()
        composeRule.onNodeWithTag("tajer_trade_composer_dialog").assertIsDisplayed()
        composeRule.onAllNodesWithText("نیشابور").assertCountEquals(2)
        composeRule.onAllNodesWithText("بندرعباس").assertCountEquals(2)
        composeRule.onNodeWithTag("tajer_trade_cancel_button").assertIsDisplayed()
    }

    @Test
    fun awaitingDebtResolution_showsDebtBannerAndEnablesBankruptOrManage() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 100, maxRounds = 15, matchSeed = "ui-debt"),
            initialParticipants = twoParticipants()
        ).state
        val debtState = base.copy(
            phase = TajerTurnPhase.AWAITING_DEBT_RESOLUTION,
            pendingDebt = TajerPendingDebt(
                debtorId = "p1",
                creditorId = "p2",
                amount = 250,
                reasonFa = "اجاره شیراز"
            ),
            players = base.players.map { if (it.playerId == "p1") it.copy(cash = 100) else it }
        )
        var bankrupted = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = debtState,
                        onDeclareBankruptcy = { bankrupted = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_debt_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_pay_debt_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("tajer_debt_manage_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_declare_bankruptcy_button").performClick()
        assertTrue(bankrupted)
    }

    @Test
    fun awaitingEndTurn_opensBuildAndMortgageSheetsFromDock() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-end"),
            initialParticipants = twoParticipants()
        ).state
        val endState = base.copy(
            phase = TajerTurnPhase.AWAITING_END_TURN,
            properties = mapOf(
                2 to TajerPropertyOwnership("p1", level = 0, isMortgaged = false),
                3 to TajerPropertyOwnership("p1", level = 0, isMortgaged = false)
            )
        )
        var builtTile = -1
        var mortgagedTile = -1

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = endState,
                        onBuildHouse = { builtTile = it },
                        onMortgageProperty = { mortgagedTile = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_dock_build_button").performClick()
        composeRule.onNodeWithTag("tajer_selection_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_portfolio_sheet").assertDoesNotExist()
        composeRule.onNodeWithTag("tajer_tile_2").performClick()
        assertEquals(2, builtTile)
        composeRule.onNodeWithTag("tajer_dock_mortgage_button").performClick()
        composeRule.onNodeWithTag("tajer_selection_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_tile_3").performClick()
        assertEquals(3, mortgagedTile)
        composeRule.onNodeWithTag("tajer_selection_close_button").performClick()
        composeRule.onNodeWithTag("tajer_selection_banner").assertDoesNotExist()
    }

    @Test
    fun awaitingAuction_showsCustomBidSliderAndSubmitButton() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-auction-slider"),
            initialParticipants = twoParticipants()
        ).state
        val auctionState = base.copy(
            phase = TajerTurnPhase.AWAITING_AUCTION,
            pendingAuction = TajerAuctionState(
                tileIndex = 33,
                currentBid = 100,
                highestBidderId = "p2",
                activeBidderIds = listOf("p1", "p2"),
                currentBidderIndex = 0
            )
        )
        var submittedBid = -1

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = auctionState,
                        onPlaceAuctionBid = { submittedBid = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_auction_bid_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_auction_slider_submit_button").assertIsDisplayed().performClick()
        assertEquals(110, submittedBid)
    }

    @Test
    fun defaultAnimationSpeed_isSlowAndInstantForTestsIsZero() {
        assertEquals(GameAnimationSpeed.SLOW, AppPreferences().animationSpeed)
        assertEquals(GameAnimationSpeed.SLOW, GameAnimationSpeed.fromWireCode("unknown"))

        val prev = GamePacingConfig.instantForTests
        try {
            GamePacingConfig.instantForTests = true
            assertEquals(0, GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.SLOW))
            assertEquals(0, GamePacingConfig.pawnHopPerTileMs(GameAnimationSpeed.SLOW))
            assertEquals(0L, GamePacingConfig.chanceCardDisplayMs(GameAnimationSpeed.SLOW))
            assertEquals(0L, GamePacingConfig.botBaseThinkDelayMs(GameAnimationSpeed.SLOW))

            GamePacingConfig.instantForTests = false
            assertTrue(GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.SLOW) > GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.NORMAL))
            assertTrue(GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.NORMAL) > GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.FAST))
            assertTrue(GamePacingConfig.pawnHopPerTileMs(GameAnimationSpeed.SLOW) > GamePacingConfig.pawnHopPerTileMs(GameAnimationSpeed.NORMAL))
            assertTrue(GamePacingConfig.chanceCardDisplayMs(GameAnimationSpeed.SLOW) > GamePacingConfig.chanceCardDisplayMs(GameAnimationSpeed.NORMAL))
        } finally {
            GamePacingConfig.instantForTests = prev
        }
    }

    @Test
    fun matchFinished_rendersCompetitionStandingsAndRematchCallback() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 10, matchSeed = "ui-end-match"),
            initialParticipants = twoParticipants()
        ).state
        val finished = base.copy(
            phase = TajerTurnPhase.MATCH_FINISHED,
            endReason = TajerEndReason.ROUND_LIMIT_REACHED,
            winnerIds = listOf("p1"),
            standings = TajerShahrStateMachine.computeStandings(base)
        )
        var rematched = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = finished,
                        onRematch = { rematched = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_finished_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_standing_p1").assertIsDisplayed()
        composeRule.onNodeWithText("پایان مسابقه مونوپولی").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_rematch_button").performClick()
        assertTrue(rematched)
    }

    @Test
    fun botDisplayName_doesNotDuplicateBotSuffix() {
        val parts = listOf(
            GameParticipantSnapshot(PlayerId("p1"), "سارا", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(PlayerId("bot-ai-majid"), "مجید (ربات)", 2L, ParticipantStatus.ACTIVE)
        )
        val state = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-bot"),
            initialParticipants = parts
        ).state

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = state,
                        botPlayerIds = setOf("bot-ai-majid")
                    )
                }
            }
        }

        assertEquals("مجید", cleanPlayerDisplayName("مجید (ربات) (ربات)"))
        composeRule.onNodeWithTag("tajer_player_chip_bot-ai-majid").assertIsDisplayed()
        composeRule.onNodeWithText("مجید").assertIsDisplayed()
        composeRule.onNodeWithText("مجید (ربات) (ربات)").assertDoesNotExist()
    }

    @Test
    fun drawnCardSequenceId_doesNotRetriggerOnSubsequentTurns() {
        val card1 = TajerDrawnCardEvent(
            sequenceId = 1,
            deckType = TajerCardDeckType.CHANCE,
            titleFa = "پاداش بانکی",
            bodyFa = "دریافت ۵۰ دلار",
            deltaCash = 50,
            cardId = "chance_07"
        )
        // First draw triggers card popup once
        val (seq1, id1) = resolveNextDrawnCardEvent(card1, lastSeenSequenceId = 0)
        assertEquals(1, seq1)
        assertEquals("chance_07", id1)

        // Subsequent turns keep the same lastDrawnCard with sequenceId = 1 -> MUST NOT re-trigger
        val (seqRepeat, idRepeat) = resolveNextDrawnCardEvent(card1, lastSeenSequenceId = seq1, fallbackCardId = "chance_07")
        assertEquals(1, seqRepeat)
        assertNull(idRepeat)

        // A genuinely new draw with higher sequenceId (even with the same cardId) triggers once
        val card2SameId = card1.copy(sequenceId = 2)
        val (seq2, id2) = resolveNextDrawnCardEvent(card2SameId, lastSeenSequenceId = seqRepeat)
        assertEquals(2, seq2)
        assertEquals("chance_07", id2)

        // Fallback cardId is used only when event.cardId is blank and sequenceId advances
        val cardBlank = card1.copy(sequenceId = 3, cardId = "")
        val (seq3, id3) = resolveNextDrawnCardEvent(cardBlank, lastSeenSequenceId = seq2, fallbackCardId = "treasury_02")
        assertEquals(3, seq3)
        assertEquals("treasury_02", id3)

        // Rematch / state reset (null or lower sequenceId) resets watermark without firing stale card
        val (seqNull, idNull) = resolveNextDrawnCardEvent(null, lastSeenSequenceId = seq3)
        assertEquals(0, seqNull)
        assertNull(idNull)

        val (seqLower, idLower) = resolveNextDrawnCardEvent(card1, lastSeenSequenceId = seq3)
        assertEquals(1, seqLower)
        assertNull(idLower)
    }

    @Test
    fun awaitingEndTurn_showsCenterStageEndTurnButtonAndTriggersCallback() {
        val base = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-end-btn"),
            initialParticipants = twoParticipants()
        ).state
        val endState = base.copy(phase = TajerTurnPhase.AWAITING_END_TURN)
        var ended = false

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TajerShahrGameplayScreen(
                        state = endState,
                        onEndTurn = { ended = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tajer_end_turn_button").assertIsDisplayed().performClick()
        assertTrue(ended)
    }

    @Test
    fun zeroFrameDestinationGating_hidesBuyCardBeforeAnimationCompletesAndRevealsAfter() {
        val initial = TajerShahrStateMachine(
            config = TajerRulesConfig(startingCash = 1500, maxRounds = 15, matchSeed = "ui-frame0"),
            initialParticipants = twoParticipants()
        ).state
        val rolledAndMoved = initial.copy(
            lastDice = 3 to 4,
            phase = TajerTurnPhase.AWAITING_BUY_DECISION,
            pendingBuyTileIndex = 7,
            players = initial.players.map { if (it.playerId == "p1") it.copy(position = 7) else it }
        )

        val keyBefore = computeTajerVisualMoveKey(initial)
        val keyAfter = computeTajerVisualMoveKey(rolledAndMoved)

        // Frame 0 BEFORE LaunchedEffect runs (pendingAnimationCount == 0, optimisticRollPending == false)
        assertTrue(
            shouldGateTajerDestinationOverlays(
                pendingAnimationCount = 0,
                latestMoveKey = keyAfter,
                completedVisualMoveKey = keyBefore,
                optimisticRollPending = false,
                animationsEnabled = true,
                instantForTests = false
            )
        )
        // Optimistic tap on dice also gates synchronously before state emits
        assertTrue(
            shouldGateTajerDestinationOverlays(
                pendingAnimationCount = 0,
                latestMoveKey = keyBefore,
                completedVisualMoveKey = keyBefore,
                optimisticRollPending = true,
                animationsEnabled = true,
                instantForTests = false
            )
        )
        // Once animation finishes and completedVisualMoveKey catches up, destination card is allowed
        assertEquals(
            false,
            shouldGateTajerDestinationOverlays(
                pendingAnimationCount = 0,
                latestMoveKey = keyAfter,
                completedVisualMoveKey = keyAfter,
                optimisticRollPending = false,
                animationsEnabled = true,
                instantForTests = false
            )
        )
        // When instantForTests == true or animations disabled, gating stays off so tests are instant
        assertEquals(
            false,
            shouldGateTajerDestinationOverlays(
                pendingAnimationCount = 1,
                latestMoveKey = keyAfter,
                completedVisualMoveKey = keyBefore,
                optimisticRollPending = true,
                animationsEnabled = true,
                instantForTests = true
            )
        )
    }

    @Test
    fun ultraSlowGlobalSpeed_scalesWithoutHiddenUpperClampsAndInstantForTestsIsZero() {
        val prevInstant = GamePacingConfig.instantForTests
        val prevPct = GamePacingConfig.globalSpeedPercent
        try {
            GamePacingConfig.instantForTests = false
            GamePacingConfig.globalSpeedPercent = 100
            val dice100 = GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.NORMAL)
            val hop100 = GamePacingConfig.pawnHopPerTileMs(GameAnimationSpeed.NORMAL)
            val card100 = GamePacingConfig.chanceCardDisplayMs(GameAnimationSpeed.NORMAL)
            val chess100 = GameAnimationSpeed.NORMAL.scaleDurationMs(300)

            GamePacingConfig.globalSpeedPercent = 15
            val dice15 = GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.NORMAL)
            val hop15 = GamePacingConfig.pawnHopPerTileMs(GameAnimationSpeed.NORMAL)
            val card15 = GamePacingConfig.chanceCardDisplayMs(GameAnimationSpeed.NORMAL)
            val chess15 = GameAnimationSpeed.NORMAL.scaleDurationMs(300)

            // 15% speed is ~6.67x slower than 100% with NO hidden upper clamp
            assertTrue("Expected dice15 ($dice15) > dice100 * 6 (${dice100 * 6})", dice15 > dice100 * 6)
            assertTrue("Expected hop15 ($hop15) > hop100 * 6 (${hop100 * 6})", hop15 > hop100 * 6)
            assertTrue("Expected card15 ($card15) > card100 * 6 (${card100 * 6})", card15 > card100 * 6)
            assertTrue("Expected chess15 ($chess15) > chess100 * 6 (${chess100 * 6})", chess15 > chess100 * 6)

            // instantForTests = true strictly returns 0 / 0L even at 15%
            GamePacingConfig.instantForTests = true
            assertEquals(0, GamePacingConfig.diceRollDurationMs(GameAnimationSpeed.SLOW))
            assertEquals(0, GamePacingConfig.pawnHopPerTileMs(GameAnimationSpeed.SLOW))
            assertEquals(0L, GamePacingConfig.chanceCardDisplayMs(GameAnimationSpeed.SLOW))
            assertEquals(0L, GamePacingConfig.scaleDelayMs(2_600L, 15))
            assertEquals(0, GamePacingConfig.scaleDurationMs(300, 15))
            assertEquals(0, GameAnimationSpeed.SLOW.scaleDurationMs(300))
        } finally {
            GamePacingConfig.instantForTests = prevInstant
            GamePacingConfig.globalSpeedPercent = prevPct
        }
    }
}
