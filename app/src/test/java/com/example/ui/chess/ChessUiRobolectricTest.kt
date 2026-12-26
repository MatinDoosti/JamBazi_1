package com.example.ui.chess

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.model.BotDifficulty
import com.example.game.chess.ChessColorPreference
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessPieceType
import com.example.game.chess.ChessRulesConfig
import com.example.game.chess.ChessRulesEngine
import com.example.game.chess.ChessSquare
import com.example.game.chess.ChessVariant
import com.example.game.core.GameParticipantSnapshot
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
class ChessUiRobolectricTest {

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

    private fun baseState(boardFen: String? = null, variant: ChessVariant = ChessVariant.CLASSIC): ChessMatchState {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val board = if (boardFen != null) {
            ChessRulesEngine.fromFen(boardFen, variant)
        } else {
            ChessRulesEngine.createInitialState(variant)
        }
        return ChessMatchState(
            matchId = "ui-test-chess",
            config = ChessRulesConfig(variant = variant),
            board = board,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "بازیکن سفید", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "بازیکن سیاه", 2L, ParticipantStatus.ACTIVE)
            ),
            whitePlayerId = p1,
            blackPlayerId = p2
        )
    }

    @Test
    fun chessBoard_tapPieceShowsLegalDots_andTapTargetExecutesMove() {
        var movedArgs: Triple<Int, Int, ChessPieceType?>? = null
        val state by mutableStateOf(baseState())

        composeRule.setContent {
            JamBaziTheme {
                ChessGameplayScreen(
                    state = state,
                    localPlayerId = PlayerId("p1"),
                    isPassAndPlay = false,
                    isSoloAi = true,
                    onMove = { f, t, p -> movedArgs = Triple(f, t, p) },
                    onResign = {},
                    onOfferDraw = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_board_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_top_player_plate").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_bottom_player_plate").assertIsDisplayed()

        // Tap e2 white pawn -> legal move markers appear on e3 and e4
        composeRule.onNodeWithTag("chess_sq_e2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chess_sq_e3").assertContentDescriptionContains("حرکت مجاز", substring = true)
        composeRule.onNodeWithTag("chess_sq_e4").assertContentDescriptionContains("حرکت مجاز", substring = true)

        // Tap e4 -> invokes move callback
        composeRule.onNodeWithTag("chess_sq_e4").performClick()
        composeRule.waitForIdle()
        assertEquals(
            Triple(ChessSquare.fromAlgebraic("e2"), ChessSquare.fromAlgebraic("e4"), null),
            movedArgs
        )
    }

    @Test
    fun promotionPickerOverlay_displaysFourPiecesAndDispatchesChosenPromotion() {
        var movedArgs: Triple<Int, Int, ChessPieceType?>? = null
        val promoState = baseState(boardFen = "k7/4P3/8/8/8/8/8/4K3 w - - 0 1")

        composeRule.setContent {
            JamBaziTheme {
                ChessGameplayScreen(
                    state = promoState,
                    localPlayerId = PlayerId("p1"),
                    isPassAndPlay = true,
                    isSoloAi = false,
                    onMove = { f, t, p -> movedArgs = Triple(f, t, p) },
                    onResign = {},
                    onOfferDraw = {},
                    onRematch = {},
                    onExit = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_sq_e7").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chess_sq_e8").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_promotion_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_promo_queen").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_promo_rook").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_promo_bishop").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_promo_knight").assertIsDisplayed()

        composeRule.onNodeWithTag("chess_promo_queen").performClick()
        composeRule.waitForIdle()
        assertEquals(
            Triple(ChessSquare.fromAlgebraic("e7"), ChessSquare.fromAlgebraic("e8"), ChessPieceType.QUEEN),
            movedArgs
        )
    }

    @Test
    fun soloChessSetupDialog_selectsVariantColorAndStarts() {
        var captured: Pair<ChessRulesConfig, BotDifficulty>? = null
        composeRule.setContent {
            JamBaziTheme {
                SoloChessSetupDialog(
                    onStartSoloMatch = { cfg, diff -> captured = cfg to diff },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("solo_chess_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_chess_variant_chess960").performClick()
        composeRule.onNodeWithTag("solo_chess_color_black").performClick()
        composeRule.onNodeWithTag("solo_chess_start_button").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(captured)
        assertEquals(ChessVariant.CHESS960, result.first.variant)
        assertEquals(ChessColorPreference.BLACK, result.first.firstPlayerColor)
    }
}
