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

    @Test
    fun chessBoard_maintainsStrictLtrCoordinatesInRtlContext() {
        val state = baseState()
        composeRule.setContent {
            JamBaziTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    ChessGameplayScreen(
                        state = state,
                        localPlayerId = PlayerId("p1"),
                        isPassAndPlay = false,
                        isSoloAi = true,
                        onMove = { _, _, _ -> },
                        onResign = {},
                        onOfferDraw = {},
                        onRematch = {},
                        onExit = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val boardBounds = composeRule.onNodeWithTag("chess_board_frame").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val a1 = composeRule.onNodeWithTag("chess_sq_a1").fetchSemanticsNode().boundsInRoot
        val h1 = composeRule.onNodeWithTag("chess_sq_h1").fetchSemanticsNode().boundsInRoot
        val a8 = composeRule.onNodeWithTag("chess_sq_a8").fetchSemanticsNode().boundsInRoot

        org.junit.Assert.assertTrue(
            "Expected square board, got ${boardBounds.width}x${boardBounds.height}",
            kotlin.math.abs(boardBounds.width - boardBounds.height) < 2f
        )
        org.junit.Assert.assertTrue("Expected a1 left of h1 in LTR board inside RTL UI, got a1=${a1.left}, h1=${h1.left}", a1.left < h1.left)
        org.junit.Assert.assertTrue("Expected a1 below a8, got a1=${a1.top}, a8=${a8.top}", a1.top > a8.top)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeZeroScrollTable_rendersBoardPlayerCardsAndControlsInsideViewport() {
        val checkBoard = ChessRulesEngine.fromFen("4k3/8/8/8/8/8/4R3/4K3 b - - 0 1", ChessVariant.BLITZ_3_2)
            .copy(
                capturedByWhite = listOf(ChessPieceType.QUEEN, ChessPieceType.PAWN),
                capturedByBlack = listOf(ChessPieceType.KNIGHT)
            )
        val state = ChessMatchState(
            matchId = "chess-landscape",
            config = ChessRulesConfig(variant = ChessVariant.BLITZ_3_2),
            board = checkBoard,
            participants = mapOf(
                PlayerId("p1") to GameParticipantSnapshot(PlayerId("p1"), "آرش", 1L, ParticipantStatus.ACTIVE),
                PlayerId("p2") to GameParticipantSnapshot(PlayerId("p2"), "سارا", 2L, ParticipantStatus.ACTIVE)
            ),
            whitePlayerId = PlayerId("p1"),
            blackPlayerId = PlayerId("p2"),
            inCheckColor = com.example.game.chess.ChessColor.BLACK,
            whiteTimeRemainingMs = 142_000L,
            blackTimeRemainingMs = 18_000L
        )

        composeRule.setContent {
            JamBaziTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    ChessGameplayScreen(
                        state = state,
                        localPlayerId = PlayerId("p1"),
                        isPassAndPlay = true,
                        isSoloAi = false,
                        canUndo = true,
                        onMove = { _, _, _ -> },
                        onResign = {},
                        onOfferDraw = {},
                        onRematch = {},
                        onExit = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_board_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_top_player_plate").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_bottom_player_plate").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_status_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_undo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_offer_draw_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_resign_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_settings_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitViewport_rendersAllPrimaryControlsWithoutClipping() {
        val board = ChessRulesEngine.createInitialState(ChessVariant.BLITZ_3_2).copy(
            capturedByWhite = listOf(ChessPieceType.PAWN, ChessPieceType.PAWN, ChessPieceType.BISHOP),
            capturedByBlack = listOf(ChessPieceType.PAWN)
        )
        val state = ChessMatchState(
            matchId = "chess-compact",
            config = ChessRulesConfig(variant = ChessVariant.BLITZ_3_2),
            board = board,
            participants = mapOf(
                PlayerId("p1") to GameParticipantSnapshot(PlayerId("p1"), "آرش", 1L, ParticipantStatus.ACTIVE),
                PlayerId("p2") to GameParticipantSnapshot(PlayerId("p2"), "سارا", 2L, ParticipantStatus.ACTIVE)
            ),
            whitePlayerId = PlayerId("p1"),
            blackPlayerId = PlayerId("p2"),
            whiteTimeRemainingMs = 175_000L,
            blackTimeRemainingMs = 160_000L
        )

        composeRule.setContent {
            JamBaziTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    ChessGameplayScreen(
                        state = state,
                        localPlayerId = PlayerId("p1"),
                        isPassAndPlay = false,
                        isSoloAi = true,
                        canUndo = true,
                        onMove = { _, _, _ -> },
                        onResign = {},
                        onOfferDraw = {},
                        onRematch = {},
                        onExit = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_exit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_status_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_top_player_plate").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_board_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_bottom_player_plate").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_undo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_offer_draw_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_resign_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_settings_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeVictoryDialog_displaysCheckmateSummaryAndCallbacks() {
        var rematched = 0
        var exited = 0
        val finishedState = baseState().copy(
            phase = com.example.game.chess.ChessPhase.MATCH_FINISHED,
            winnerPlayerId = PlayerId("p1"),
            winnerColor = com.example.game.chess.ChessColor.WHITE,
            endReason = com.example.game.chess.ChessEndReason.CHECKMATE,
            moveSequenceNumber = 24,
            lastEventSummaryFa = "کیش و مات! پیروزی سفید با وزیر."
        )

        composeRule.setContent {
            JamBaziTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    ChessGameplayScreen(
                        state = finishedState,
                        localPlayerId = PlayerId("p1"),
                        isPassAndPlay = true,
                        isSoloAi = false,
                        onMove = { _, _, _ -> },
                        onResign = {},
                        onOfferDraw = {},
                        onRematch = { rematched += 1 },
                        onExit = { exited += 1 }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_result_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_rematch_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("chess_result_exit_button").assertIsDisplayed().performClick()
        assertEquals(1, rematched)
        assertEquals(1, exited)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun compactPortraitDrawDialog_displaysDrawSummaryAndCallbacks() {
        var rematched = 0
        var exited = 0
        val finishedState = baseState().copy(
            phase = com.example.game.chess.ChessPhase.MATCH_FINISHED,
            winnerPlayerId = null,
            winnerColor = null,
            endReason = com.example.game.chess.ChessEndReason.STALEMATE,
            moveSequenceNumber = 42,
            lastEventSummaryFa = "پات — حرکت قانونی باقی نمانده است."
        )

        composeRule.setContent {
            JamBaziTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    ChessGameplayScreen(
                        state = finishedState,
                        localPlayerId = PlayerId("p1"),
                        isPassAndPlay = false,
                        isSoloAi = true,
                        onMove = { _, _, _ -> },
                        onResign = {},
                        onOfferDraw = {},
                        onRematch = { rematched += 1 },
                        onExit = { exited += 1 }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chess_result_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("chess_rematch_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("chess_result_exit_button").assertIsDisplayed().performClick()
        assertEquals(1, rematched)
        assertEquals(1, exited)
    }

    @Test
    fun phase108_allThirteenRoyalStauntonDrawablesDecodeCleanly() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals(13, CHESS_ROYAL_STAUNTON_DRAWABLES.size)
        CHESS_ROYAL_STAUNTON_DRAWABLES.forEach { resId ->
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeResource(context.resources, resId, opts)
            org.junit.Assert.assertTrue("Drawable $resId width must be > 0", opts.outWidth > 0)
            org.junit.Assert.assertTrue("Drawable $resId height must be > 0", opts.outHeight > 0)
            if (resId == com.example.R.drawable.bg_chess_royal_table) {
                org.junit.Assert.assertTrue("Backdrop width <= 960, got ${opts.outWidth}", opts.outWidth <= 960)
                org.junit.Assert.assertTrue("Backdrop height <= 540, got ${opts.outHeight}", opts.outHeight <= 540)
            } else {
                org.junit.Assert.assertTrue("Sprite width <= 160, got ${opts.outWidth}", opts.outWidth <= 160)
                org.junit.Assert.assertTrue("Sprite height <= 160, got ${opts.outHeight}", opts.outHeight <= 160)
            }
        }
    }

    @Test
    fun phase108_soloChessPresetsApplyBlitzHardAndMeetMinTouchTargets() {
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

        val density = composeRule.density.density
        listOf("solo_chess_preset_blitz", "solo_chess_preset_rapid", "solo_chess_preset_chess960").forEach { tag ->
            val node = composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode()
            val heightDp = node.boundsInRoot.height / density
            org.junit.Assert.assertTrue("Preset $tag height ($heightDp dp) must be >= 47.5dp", heightDp >= 47.5f)
        }

        composeRule.onNodeWithTag("solo_chess_preset_blitz").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_chess_start_button").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(captured)
        assertEquals(ChessVariant.BLITZ_3_2, result.first.variant)
        assertEquals(BotDifficulty.HARD, result.second)
    }

    @Test
    fun phase108_savedTableSummaryChips_emitConciseChessBadges() {
        val blitzChips = com.example.domain.model.SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.chess.ChessConstants.GAME_ID,
            rawEntries = ChessRulesConfig(variant = ChessVariant.BLITZ_3_2, firstPlayerColor = ChessColorPreference.BLACK).toRawConfigMap(),
            botDifficulty = BotDifficulty.HARD,
            botCount = 1
        )
        org.junit.Assert.assertTrue("Expected Blitz title chip in $blitzChips", blitzChips.contains("بلیتس سریع"))
        org.junit.Assert.assertTrue("Expected 3+2 chip in $blitzChips", blitzChips.contains("۳+۲ دقیقه"))
        org.junit.Assert.assertTrue("Expected Black color chip in $blitzChips", blitzChips.contains("رنگ سیاه"))
        org.junit.Assert.assertTrue("Chips must be bounded <= 4, got $blitzChips", blitzChips.size <= 4)

        val rapidChips = com.example.domain.model.SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.chess.ChessConstants.GAME_ID,
            rawEntries = ChessRulesConfig(variant = ChessVariant.RAPID_10_0).toRawConfigMap(),
            botDifficulty = BotDifficulty.MEDIUM,
            botCount = 1
        )
        org.junit.Assert.assertTrue("Expected 10m chip in $rapidChips", rapidChips.contains("۱۰ دقیقه"))

        val fischerChips = com.example.domain.model.SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = com.example.game.chess.ChessConstants.GAME_ID,
            rawEntries = ChessRulesConfig(variant = ChessVariant.CHESS960).toRawConfigMap(),
            botDifficulty = BotDifficulty.MEDIUM,
            botCount = 0
        )
        org.junit.Assert.assertTrue("Expected Chess960 chip in $fischerChips", fischerChips.contains("چیدمان تصادفی"))
    }
}
