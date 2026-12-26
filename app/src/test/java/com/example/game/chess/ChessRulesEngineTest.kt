package com.example.game.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesEngineTest {

    @Test
    fun initialPosition_hasTwentyLegalMovesAndStandardFen() {
        val state = ChessRulesEngine.createInitialState(ChessVariant.CLASSIC)
        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", state.toFen())
        val moves = ChessRulesEngine.generateLegalMoves(state)
        assertEquals(20, moves.size)
        assertFalse(state.isInCheck(ChessColor.WHITE))
        assertFalse(state.isInCheck(ChessColor.BLACK))
    }

    @Test
    fun scholarsMate_detectsCheckmateAndSanHash() {
        var state = ChessRulesEngine.createInitialState()
        val line = listOf(
            "e2" to "e4",
            "e7" to "e5",
            "f1" to "c4",
            "b8" to "c6",
            "d1" to "h5",
            "g8" to "f6",
            "h5" to "f7"
        )
        var lastMove: ChessMove? = null
        for ((f, t) in line) {
            val res = ChessRulesEngine.applyMove(
                state,
                ChessSquare.fromAlgebraic(f),
                ChessSquare.fromAlgebraic(t)
            ).getOrThrow()
            state = res.first
            lastMove = res.second
        }
        assertNotNull(lastMove)
        assertTrue(lastMove!!.isCheckmate)
        assertTrue(lastMove.san.endsWith("#"))
        assertEquals(ChessEndReason.CHECKMATE, ChessRulesEngine.evaluateGameEnd(state))
        assertEquals(0, ChessRulesEngine.generateLegalMoves(state).size)
    }

    @Test
    fun castling_allowsLegalKingsideAndQueenside_blocksWhenThroughCheckOrMoved() {
        val state = ChessRulesEngine.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val kingMoves = ChessRulesEngine.generateLegalMovesFrom(state, ChessSquare.fromAlgebraic("e1"))
        assertTrue(kingMoves.any { it.isCastleKingside && it.to == ChessSquare.fromAlgebraic("g1") && it.san == "O-O" })
        assertTrue(kingMoves.any { it.isCastleQueenside && it.to == ChessSquare.fromAlgebraic("c1") && it.san == "O-O-O" })

        val (afterCastle, _) = ChessRulesEngine.applyMove(
            state,
            ChessSquare.fromAlgebraic("e1"),
            ChessSquare.fromAlgebraic("g1")
        ).getOrThrow()
        assertEquals(ChessPiece(ChessColor.WHITE, ChessPieceType.KING), afterCastle.pieceAt(ChessSquare.fromAlgebraic("g1")))
        assertEquals(ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK), afterCastle.pieceAt(ChessSquare.fromAlgebraic("f1")))
        assertNull(afterCastle.castlingRights.whiteKingRookFile)
        assertNull(afterCastle.castlingRights.whiteQueenRookFile)

        // Enemy rook attacking f1 blocks kingside castling
        val attackedPath = ChessRulesEngine.fromFen("5r2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val pathMoves = ChessRulesEngine.generateLegalMovesFrom(attackedPath, ChessSquare.fromAlgebraic("e1"))
        assertFalse(pathMoves.any { it.isCastleKingside })
        assertTrue(pathMoves.any { it.isCastleQueenside })

        // King in check cannot castle either side
        val inCheck = ChessRulesEngine.fromFen("4r3/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val checkMoves = ChessRulesEngine.generateLegalMovesFrom(inCheck, ChessSquare.fromAlgebraic("e1"))
        assertFalse(checkMoves.any { it.isCastle })
    }

    @Test
    fun enPassant_executesNormally_andIsForbiddenWhenHorizontallyPinned() {
        val state = ChessRulesEngine.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1")
        val epMoves = ChessRulesEngine.generateLegalMovesFrom(state, ChessSquare.fromAlgebraic("e5"))
        val ep = epMoves.firstOrNull { it.isEnPassant && it.to == ChessSquare.fromAlgebraic("d6") }
        assertNotNull(ep)

        val afterEp = ChessRulesEngine.applyLegalMove(state, ep!!)
        assertEquals(ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN), afterEp.pieceAt(ChessSquare.fromAlgebraic("d6")))
        assertNull(afterEp.pieceAt(ChessSquare.fromAlgebraic("d5")))

        // Horizontal pin edge case: white king on h5, enemy rook on a5 -> capturing en passant exposes king!
        val pinnedEp = ChessRulesEngine.fromFen("4k3/8/8/r2pP2K/8/8/8/8 w - d6 0 1")
        val pinnedMoves = ChessRulesEngine.generateLegalMovesFrom(pinnedEp, ChessSquare.fromAlgebraic("e5"))
        assertFalse("Horizontal en passant pin must filter out d6 capture", pinnedMoves.any { it.isEnPassant })
    }

    @Test
    fun pawnPromotion_supportsAllFourPieces() {
        val state = ChessRulesEngine.fromFen("k7/4P3/8/8/8/8/8/4K3 w - - 0 1")
        val promoMoves = ChessRulesEngine.generateLegalMovesFrom(state, ChessSquare.fromAlgebraic("e7"))
        val promoTypes = promoMoves.mapNotNull { it.promotion }.toSet()
        assertEquals(
            setOf(ChessPieceType.QUEEN, ChessPieceType.ROOK, ChessPieceType.BISHOP, ChessPieceType.KNIGHT),
            promoTypes
        )
        val (afterPromo, move) = ChessRulesEngine.applyMove(
            state,
            ChessSquare.fromAlgebraic("e7"),
            ChessSquare.fromAlgebraic("e8"),
            promotion = ChessPieceType.KNIGHT
        ).getOrThrow()
        assertEquals(ChessPiece(ChessColor.WHITE, ChessPieceType.KNIGHT), afterPromo.pieceAt(ChessSquare.fromAlgebraic("e8")))
        assertTrue(move.san.contains("=N"))
    }

    @Test
    fun stalemate_andInsufficientMaterial_andFiftyMoveRule_detectedCorrectly() {
        val stalemate = ChessRulesEngine.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(ChessEndReason.STALEMATE, ChessRulesEngine.evaluateGameEnd(stalemate))

        assertEquals(
            ChessEndReason.INSUFFICIENT_MATERIAL,
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1"))
        )
        assertEquals(
            ChessEndReason.INSUFFICIENT_MATERIAL,
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k3/8/8/8/8/8/4B3/4K3 w - - 0 1"))
        )
        assertEquals(
            ChessEndReason.INSUFFICIENT_MATERIAL,
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k3/8/8/8/8/8/4N3/4K3 w - - 0 1"))
        )
        // Same-color bishops -> draw (c1 dark, f4 dark)
        assertEquals(
            ChessEndReason.INSUFFICIENT_MATERIAL,
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k3/8/8/8/5b2/8/8/2B1K3 w - - 0 1"))
        )
        // Opposite-color bishops -> NOT insufficient material (c1 dark, e4 light)
        assertNull(
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k3/8/8/8/4b3/8/8/2B1K3 w - - 0 1"))
        )

        // 50-move rule
        assertEquals(
            ChessEndReason.FIFTY_MOVE_RULE,
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k3/8/8/8/8/8/R7/4K3 w - - 100 60"))
        )

        // Checkmate overrides 50-move rule
        assertEquals(
            ChessEndReason.CHECKMATE,
            ChessRulesEngine.evaluateGameEnd(ChessRulesEngine.fromFen("4k2R/8/4K3/8/8/8/8/8 b - - 100 60"))
        )
    }

    @Test
    fun threefoldRepetition_isDetected() {
        var state = ChessRulesEngine.createInitialState()
        val dance = listOf(
            "g1" to "f3", "g8" to "f6",
            "f3" to "g1", "f6" to "g8",
            "g1" to "f3", "g8" to "f6",
            "f3" to "g1", "f6" to "g8"
        )
        for ((f, t) in dance) {
            state = ChessRulesEngine.applyMove(state, ChessSquare.fromAlgebraic(f), ChessSquare.fromAlgebraic(t))
                .getOrThrow().first
        }
        assertEquals(ChessEndReason.THREEFOLD_REPETITION, ChessRulesEngine.evaluateGameEnd(state))
    }

    @Test
    fun chess960_all960BackRanksAreLegal_andCastlingWorks() {
        val uniqueLayouts = HashSet<List<ChessPieceType>>()
        for (idx in 0 until 960) {
            val rank = ChessRulesEngine.generateChess960BackRank(idx)
            assertEquals(8, rank.size)
            assertEquals(1, rank.count { it == ChessPieceType.KING })
            assertEquals(1, rank.count { it == ChessPieceType.QUEEN })
            assertEquals(2, rank.count { it == ChessPieceType.ROOK })
            assertEquals(2, rank.count { it == ChessPieceType.BISHOP })
            assertEquals(2, rank.count { it == ChessPieceType.KNIGHT })

            val bishopIndices = rank.indices.filter { rank[it] == ChessPieceType.BISHOP }
            assertTrue("Bishops must sit on opposite colors for idx=$idx", (bishopIndices[0] % 2) != (bishopIndices[1] % 2))

            val rookIndices = rank.indices.filter { rank[it] == ChessPieceType.ROOK }
            val kingIndex = rank.indexOf(ChessPieceType.KING)
            assertTrue("King must sit between rooks for idx=$idx", kingIndex in (rookIndices[0] + 1) until rookIndices[1])
            uniqueLayouts += rank
        }
        assertEquals(960, uniqueLayouts.size)

        // Chess960 castling test: king on c1, rooks on a1 and d1 -> white can castle kingside to g1/f1!
        val fischer = ChessRulesEngine.fromFen("rk5r/8/8/8/8/8/8/R1KR4 w ADah - 0 1", ChessVariant.CHESS960)
        val moves = ChessRulesEngine.generateLegalMovesFrom(fischer, ChessSquare.fromAlgebraic("c1"))
        val ck = moves.firstOrNull { it.isCastleKingside }
        assertNotNull("Expected Chess960 kingside castle", ck)
        val after = ChessRulesEngine.applyLegalMove(fischer, ck!!)
        assertEquals(ChessPiece(ChessColor.WHITE, ChessPieceType.KING), after.pieceAt(ChessSquare.fromAlgebraic("g1")))
        assertEquals(ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK), after.pieceAt(ChessSquare.fromAlgebraic("f1")))
    }

    @Test
    fun pinFiltering_preventsIllegalMoveOfPinnedPiece() {
        // White knight on e2 is pinned to e1 king by black rook on e8
        val state = ChessRulesEngine.fromFen("4r2k/8/8/8/8/8/4N3/4K3 w - - 0 1")
        val knightMoves = ChessRulesEngine.generateLegalMovesFrom(state, ChessSquare.fromAlgebraic("e2"))
        assertTrue("Pinned knight must have 0 legal moves", knightMoves.isEmpty())
    }
}
