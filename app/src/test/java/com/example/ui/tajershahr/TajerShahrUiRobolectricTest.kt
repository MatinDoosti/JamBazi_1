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
import com.example.game.tajershahr.TajerEndReason
import com.example.game.tajershahr.TajerPendingDebt
import com.example.game.tajershahr.TajerPropertyOwnership
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrStateMachine
import com.example.game.tajershahr.TajerTurnPhase
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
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
            pendingBuyTileIndex = 39 // تهران (400)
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
                tileIndex = 34, // اصفهان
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
                24 to TajerPropertyOwnership("p2", level = 0, isMortgaged = false)  // بندرعباس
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
                1 to TajerPropertyOwnership("p1", level = 0, isMortgaged = false),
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
        composeRule.onNodeWithTag("tajer_portfolio_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("tajer_build_btn_1").assertIsEnabled().performClick()
        assertEquals(1, builtTile)
        composeRule.onNodeWithTag("tajer_dock_mortgage_button").performClick()
        composeRule.onNodeWithTag("tajer_mortgage_btn_3").assertIsEnabled().performClick()
        assertEquals(3, mortgagedTile)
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
}
