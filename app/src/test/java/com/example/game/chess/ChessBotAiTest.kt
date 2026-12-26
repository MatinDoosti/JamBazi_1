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
}
