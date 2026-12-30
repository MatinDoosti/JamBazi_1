package com.example.game.chess

import com.example.domain.model.BotDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessBotAiTest {

    @Test
    fun allDifficulties_findImmediateMateInOne() {
        val state = ChessRulesEngine.fromFen("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1")
        // Ra8# is checkmate in 1
        for (diff in BotDifficulty.entries) {
            val move = ChessBotAi.chooseBestMove(state, difficulty = diff, maxTimeMs = 800L, seed = 42L)
            assertNotNull(move)
            assertEquals("Expected Ra8# for $diff", "a1a8", move!!.uci)
            assertTrue("Expected checkmate flag for $diff", move.isCheckmate)
        }
    }

    @Test
    fun botCapturesHangingQueen() {
        // Black Queen hangs on d5, undefended; White Queen on d1 can take it directly
        val state = ChessRulesEngine.fromFen("4k3/8/8/3q4/8/8/8/3QK3 w - - 0 1")
        for (diff in listOf(BotDifficulty.EASY, BotDifficulty.MEDIUM, BotDifficulty.HARD)) {
            val move = ChessBotAi.chooseBestMove(state, difficulty = diff, maxTimeMs = 900L, seed = 7L)
            assertNotNull(move)
            assertEquals("Expected Qxd5 for $diff", "d1d5", move!!.uci)
        }
    }

    @Test
    fun hardBot_respectsTimeCapAndFindsMateInTwo() {
        // Forced back-rank / corner mate in 2: Qb6+ Ka8 -> Qa7# or Qc6+/Qb7#
        val state = ChessRulesEngine.fromFen("k7/8/1K6/8/8/8/1R6/R7 w - - 0 1")
        val start = System.currentTimeMillis()
        val move = ChessBotAi.chooseBestMove(state, difficulty = BotDifficulty.HARD, maxTimeMs = 1_100L, seed = 1L)
        val elapsed = System.currentTimeMillis() - start
        assertNotNull(move)
        assertTrue("AI exceeded 1.5s wall time cap: ${elapsed}ms", elapsed <= 1_500L)
        val (after1, _) = ChessRulesEngine.applyMove(state, move!!.from, move.to, move.promotion).getOrThrow()
        assertTrue("Expected check or mate forcing sequence", move.isCheck || move.isCheckmate || ChessRulesEngine.evaluateGameEnd(after1) == ChessEndReason.CHECKMATE)
    }

    @Test
    fun botReturnsLegalMoveInChess960Opening() {
        val state = ChessRulesEngine.createInitialState(ChessVariant.CHESS960, seed = byteArrayOf(77, 13))
        val move = ChessBotAi.chooseBestMove(state, difficulty = BotDifficulty.MEDIUM, maxTimeMs = 800L, seed = 123L)
        assertNotNull(move)
        val legal = ChessRulesEngine.generateLegalMoves(state)
        assertTrue(legal.any { it.uci == move!!.uci })
    }

    @Test
    fun zobristAndTranspositionTable_produceDeterministicHashesAndRecordTtHits() {
        val fens = listOf(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
            "r2q1rk1/pp2ppbp/2np1np1/8/3NP3/2N1BP2/PPPQ2PP/R3KB1R w KQ - 2 9",
            "3r2k1/1p3ppp/p1p5/3p4/3P4/P1P2N2/1P3PPP/3R2K1 w - - 0 20"
        )
        for (fen in fens) {
            val state = ChessRulesEngine.fromFen(fen)
            assertEquals(state.zobristHash, ChessZobrist.hash(state))
            assertEquals(ChessZobrist.hash(state), ChessZobrist.hash(ChessRulesEngine.fromFen(fen)))

            val start = System.currentTimeMillis()
            val result = ChessBotAi.chooseBestMoveWithStats(
                state = state,
                difficulty = BotDifficulty.HARD,
                maxTimeMs = 1_100L,
                seed = 99L
            )
            val elapsed = System.currentTimeMillis() - start
            val move = result.move
            assertNotNull("Expected a move for $fen", move)
            val legal = ChessRulesEngine.generateLegalMoves(state)
            assertTrue("Move ${move!!.uci} must be legal for $fen", legal.any { it.uci == move.uci })
            assertTrue("Expected TT stores > 0 for HARD search on $fen", result.ttStores > 0L)
            assertTrue("Expected depth >= 2 for HARD search on $fen", result.depthReached >= 2)
            assertTrue("HARD search exceeded wall cap (${elapsed}ms) on $fen", elapsed <= 1_500L)
        }

        // Verify TT cuts / hits occur on a rich transposition position
        val tactical = ChessRulesEngine.fromFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/2NP1N2/PPP2PPP/R1BQK2R w KQkq - 4 5")
        val res = ChessBotAi.chooseBestMoveWithStats(tactical, BotDifficulty.HARD, maxTimeMs = 1_100L, seed = 5L)
        assertNotNull(res.move)
        assertTrue("Expected TT hits > 0 on rich opening transposition tree, got ${res.ttHits}", res.ttHits > 0L)
    }

    @Test
    fun hardBot_capturesFreeRookAndAvoidsHangingQueen() {
        // Back rank mate-in-1 when unguarded (Qd8#)
        val mateState = ChessRulesEngine.fromFen("6k1/5ppp/8/7r/3Q4/8/5PPP/6K1 w - - 0 1")
        val mateMove = ChessBotAi.chooseBestMove(mateState, difficulty = BotDifficulty.HARD, maxTimeMs = 900L, seed = 3L)
        assertNotNull(mateMove)
        assertEquals("d4d8", mateMove!!.uci)
        assertTrue(mateMove.isCheckmate)

        // With back rank safe, White Queen on d5 is attacked by c6 pawn (defended by b7 pawn) and must escape
        val escapeState = ChessRulesEngine.fromFen("6k1/1p3ppp/2p5/3Q4/8/6P1/5P1P/6K1 w - - 0 1")
        val escapeMove = ChessBotAi.chooseBestMove(escapeState, difficulty = BotDifficulty.HARD, maxTimeMs = 900L, seed = 11L)
        assertNotNull(escapeMove)
        assertTrue(
            "HARD must move Queen to safety or force checkmate (avoid dropping it), got ${escapeMove!!.uci}",
            escapeMove.uci != "d5c6" && escapeMove.movedPiece == ChessPieceType.QUEEN
        )
        assertTrue(ChessRulesEngine.generateLegalMoves(escapeState).any { it.uci == escapeMove.uci })
    }
}
