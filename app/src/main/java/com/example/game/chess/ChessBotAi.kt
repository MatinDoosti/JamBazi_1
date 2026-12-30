package com.example.game.chess

import com.example.domain.model.BotDifficulty
import com.example.game.chess.ChessRulesEngine.EMPTY
import com.example.game.chess.ChessRulesEngine.FastBoard
import com.example.game.chess.ChessRulesEngine.moveCapturedType
import com.example.game.chess.ChessRulesEngine.moveFrom
import com.example.game.chess.ChessRulesEngine.moveIsCastleK
import com.example.game.chess.ChessRulesEngine.moveIsCastleQ
import com.example.game.chess.ChessRulesEngine.movePromo
import com.example.game.chess.ChessRulesEngine.moveTo
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/**
 * هوش مصنوعی قدرتمند و آفلاین شطرنج (خالص Kotlin) با:
 * - Negamax + هرس Alpha-Beta + جدول انتقال محدود Zobrist (Transposition Table)
 * - جستجوی Iterative Deepening با سقف زمانی و سقفی گره‌های قطعی (`<= 1200ms`)
 * - مرتب‌سازی حرکات TT-Best-Move + MVV-LVA + Killer Moves + Promotion + Castling
 * - Quiescence Search روی زدن مهره‌ها و ترفیع‌ها برای حذف افق تاکتیکی
 * - جداول Piece-Square Table تفکیک‌شده برای میانه بازی و آخر بازی شاه
 * - پاداش جفت فیل، کنترل مرکز، ایمنی شاه، سپر سربازی و سرباز رونده
 */
object ChessBotAi {

    internal data class ChessSearchResult(
        val move: ChessMove?,
        val nodes: Long,
        val ttHits: Long,
        val ttStores: Long,
        val depthReached: Int
    )

    private const val INF = 1_000_000
    private const val MATE_SCORE = 100_000

    private val PIECE_VALUES = intArrayOf(0, 100, 320, 330, 500, 900, 20_000)

    // Tables indexed from WHITE's perspective where index 0 = a8, index 63 = h1
    private val PAWN_PST = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5,  5, 10, 27, 27, 10,  5,  5,
        0,  0,  0, 24, 24,  0,  0,  0,
        5, -5,-10,  0,  0,-10, -5,  5,
        5, 10, 10,-22,-22, 10, 10,  5,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val KNIGHT_PST = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 12, 16, 16, 12,  0,-30,
        -30,  5, 16, 22, 22, 16,  5,-30,
        -30,  0, 16, 22, 22, 16,  0,-30,
        -30,  5, 12, 16, 16, 12,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    )

    private val BISHOP_PST = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  6, 12, 12,  6,  0,-10,
        -10,  6,  6, 12, 12,  6,  6,-10,
        -10,  0, 12, 12, 12, 12,  0,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  6,  0,  0,  0,  0,  6,-10,
        -20,-10,-10,-10,-10,-10,-10,-20
    )

    private val ROOK_PST = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        6, 12, 12, 12, 12, 12, 12,  6,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        0,  0,  0,  6,  6,  0,  0,  0
    )

    private val QUEEN_PST = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -5,  0,  5,  5,  5,  5,  0, -5,
        0,  0,  5,  5,  5,  5,  0, -5,
        -10,  5,  5,  5,  5,  5,  0,-10,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20
    )

    private val KING_MG_PST = intArrayOf(
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        20, 20,  0,  0,  0,  0, 20, 20,
        22, 32, 12,  0,  0, 12, 32, 22
    )

    private val KING_EG_PST = intArrayOf(
        -50,-40,-30,-20,-20,-30,-40,-50,
        -30,-20,-10,  0,  0,-10,-20,-30,
        -30,-10, 20, 30, 30, 20,-10,-30,
        -30,-10, 30, 40, 40, 30,-10,-30,
        -30,-10, 30, 40, 40, 30,-10,-30,
        -30,-10, 20, 30, 30, 20,-10,-30,
        -30,-30,  0,  0,  0,  0,-30,-30,
        -50,-30,-30,-30,-30,-30,-30,-50
    )

    private val CENTER_SQUARES = intArrayOf(
        ChessSquare.of(3, 3), // d4
        ChessSquare.of(4, 3), // e4
        ChessSquare.of(3, 4), // d5
        ChessSquare.of(4, 4)  // e5
    )

    private class SearchContext(
        val startMs: Long,
        val deadlineMs: Long,
        val maxNodes: Long,
        val maxQuiescenceDepth: Int,
        val baseHistory: Map<Long, Int>,
        val tt: ChessTranspositionTable?
    ) {
        var nodes: Long = 0L
        var aborted: Boolean = false
        val killers = Array(64) { IntArray(2) }
        val repStack = LongArray(128)
        var repSp: Int = 0
        val ttMoveBuf = Array(64) { IntArray(1) }

        fun checkTime() {
            if (nodes >= maxNodes) {
                aborted = true
                return
            }
            if ((nodes and 1023L) == 0L && System.currentTimeMillis() >= deadlineMs) {
                aborted = true
            }
        }

        fun recordKiller(ply: Int, move: Int) {
            if (ply !in 0..63 || moveCapturedType(move) != 0) return
            if (killers[ply][0] != move) {
                killers[ply][1] = killers[ply][0]
                killers[ply][0] = move
            }
        }

        fun isRepeated(hash: Long): Boolean {
            if ((baseHistory[hash] ?: 0) >= 2) return true
            for (i in 0 until repSp) {
                if (repStack[i] == hash) return true
            }
            return false
        }
    }

    /**
     * انتخاب بهترین حرکت با کالیبراسیون سه‌سطحی (آسان، متوسط، سخت).
     */
    fun chooseBestMove(
        state: ChessBoardState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM,
        maxTimeMs: Long = 1_100L,
        seed: Long = 0L
    ): ChessMove? = chooseBestMoveWithStats(state, difficulty, maxTimeMs, seed).move

    internal fun chooseBestMoveWithStats(
        state: ChessBoardState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM,
        maxTimeMs: Long = 1_100L,
        seed: Long = 0L
    ): ChessSearchResult {
        val legalMoves = ChessRulesEngine.generateLegalMoves(state)
        if (legalMoves.isEmpty()) return ChessSearchResult(null, 0L, 0L, 0L, 0)
        if (legalMoves.size == 1) return ChessSearchResult(legalMoves.first(), 1L, 0L, 0L, 0)

        // Always take an immediate forced checkmate-in-1 if present!
        legalMoves.firstOrNull { it.isCheckmate }?.let {
            return ChessSearchResult(it, legalMoves.size.toLong(), 0L, 0L, 1)
        }

        val fb = FastBoard.from(state)
        val clampedBudget = maxTimeMs.coerceIn(100L, 1_150L)
        val startMs = System.currentTimeMillis()

        val (targetDepth, qDepth, maxNodes) = when (difficulty) {
            BotDifficulty.EASY -> Triple(2, 1, 20_000L)
            BotDifficulty.MEDIUM -> Triple(3, 4, 65_000L)
            BotDifficulty.HARD -> Triple(5, 6, 180_000L)
        }
        val tt = if (difficulty == BotDifficulty.HARD) {
            ChessTranspositionTable(ChessTranspositionTable.DEFAULT_CAPACITY)
        } else if (difficulty == BotDifficulty.MEDIUM) {
            ChessTranspositionTable(1 shl 14)
        } else {
            null
        }

        val ctx = SearchContext(
            startMs = startMs,
            deadlineMs = startMs + clampedBudget,
            maxNodes = maxNodes,
            maxQuiescenceDepth = qDepth,
            baseHistory = state.positionHistory,
            tt = tt
        )

        val rootMoves = IntArray(256)
        val rootCount = fb.generateLegalMoves(rootMoves)
        if (rootCount == 0) return ChessSearchResult(legalMoves.first(), ctx.nodes, tt?.hits ?: 0L, tt?.stores ?: 0L, 0)

        val scoredMoves = ArrayList<Pair<Int, Int>>(rootCount)
        var bestPack = rootMoves[0]
        var bestScoreOverall = -INF
        var depthReached = 0

        for (depth in 1..targetDepth) {
            if (ctx.aborted) break
            // For depth 5 on HARD, only launch if plenty of budget remains
            if (difficulty == BotDifficulty.HARD && depth == 5) {
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed > clampedBudget / 3L || ctx.nodes > maxNodes / 2L) break
            }
            val iterScores = ArrayList<Pair<Int, Int>>(rootCount)
            val ttRootBest = tt?.probeBestMove(fb.zobristHash) ?: 0
            val preferred = if (bestPack != 0) bestPack else ttRootBest
            sortMoves(fb, rootMoves, rootCount, preferred, ctx, ply = 0)

            val poolMargin = when (difficulty) {
                BotDifficulty.EASY -> 160
                BotDifficulty.MEDIUM -> 30
                BotDifficulty.HARD -> 0
            }
            var alpha = -INF
            val beta = INF
            var iterBestMove = rootMoves[0]
            var iterBestScore = -INF

            for (i in 0 until rootCount) {
                val mv = rootMoves[i]
                val searchAlpha = if (difficulty == BotDifficulty.HARD) {
                    alpha
                } else if (iterBestScore > -INF + 10_000) {
                    iterBestScore - poolMargin
                } else {
                    -INF
                }
                val undo = fb.makeMove(mv)
                ctx.repStack[ctx.repSp++] = undo.prevHash
                val score = -negamax(fb, depth - 1, -beta, -searchAlpha, ply = 1, ctx = ctx)
                ctx.repSp--
                fb.unmakeMove(undo)

                if (ctx.aborted) break
                // Record only exact scores (strictly above searchAlpha avoids fail-low bound pollution)
                if (score > searchAlpha) {
                    iterScores += mv to score
                }
                if (score > iterBestScore) {
                    iterBestScore = score
                    iterBestMove = mv
                }
                if (score > alpha) alpha = score
            }

            if (!ctx.aborted && iterScores.isNotEmpty()) {
                bestPack = iterBestMove
                bestScoreOverall = iterBestScore
                depthReached = depth
                scoredMoves.clear()
                scoredMoves.addAll(iterScores)
                tt?.store(
                    hash = fb.zobristHash,
                    depth = depth,
                    score = iterBestScore,
                    flag = ChessTranspositionTable.FLAG_EXACT,
                    bestMove = iterBestMove,
                    ply = 0
                )
                if (bestScoreOverall >= MATE_SCORE - 20) break
            }
        }

        val chosenPack = when (difficulty) {
            BotDifficulty.EASY -> selectEasyMove(scoredMoves, bestPack, seed)
            BotDifficulty.MEDIUM -> selectMediumMove(scoredMoves, bestPack, seed)
            BotDifficulty.HARD -> bestPack
        }

        val from = moveFrom(chosenPack)
        val to = moveTo(chosenPack)
        val promo = when (movePromo(chosenPack)) {
            2 -> ChessPieceType.KNIGHT
            3 -> ChessPieceType.BISHOP
            4 -> ChessPieceType.ROOK
            5 -> ChessPieceType.QUEEN
            else -> null
        }
        val move = legalMoves.firstOrNull {
            it.from == from && it.to == to && it.promotion == promo
        } ?: legalMoves.first()
        return ChessSearchResult(
            move = move,
            nodes = ctx.nodes,
            ttHits = tt?.hits ?: 0L,
            ttStores = tt?.stores ?: 0L,
            depthReached = depthReached
        )
    }

    private fun selectEasyMove(scored: List<Pair<Int, Int>>, fallback: Int, seed: Long): Int {
        if (scored.isEmpty()) return fallback
        val sorted = scored.sortedByDescending { it.second }
        val topScore = sorted[0].second
        // Always grab mate or massive material win (>= hanging bishop/queen)
        if (topScore >= MATE_SCORE - 100 || (sorted.size > 1 && topScore - sorted[1].second >= 280)) {
            return sorted[0].first
        }
        // Otherwise introduce gentle human-like inaccuracy among top 3 reasonable moves
        val pool = sorted.filter { topScore - it.second <= 140 }.take(3)
        if (pool.size <= 1) return sorted[0].first
        val rng = Random(seed xor 0x51A7L)
        val roll = rng.nextInt(100)
        return when {
            roll < 52 -> pool[0].first
            roll < 82 -> pool[1].first
            else -> pool.last().first
        }
    }

    private fun selectMediumMove(scored: List<Pair<Int, Int>>, fallback: Int, seed: Long): Int {
        if (scored.isEmpty()) return fallback
        val sorted = scored.sortedByDescending { it.second }
        val topScore = sorted[0].second
        if (topScore >= MATE_SCORE - 100) return sorted[0].first
        val close = sorted.filter { topScore - it.second <= 25 }.take(2)
        if (close.size <= 1) return sorted[0].first
        val rng = Random(seed xor 0x9913L)
        return if (rng.nextInt(100) < 82) close[0].first else close[1].first
    }

    private fun negamax(
        fb: FastBoard,
        depth: Int,
        alphaIn: Int,
        beta: Int,
        ply: Int,
        ctx: SearchContext
    ): Int {
        ctx.nodes++
        ctx.checkTime()
        if (ctx.aborted) return 0

        val posHash = fb.zobristHash
        if (fb.halfMoveClock >= 100 || ctx.isRepeated(posHash)) {
            return 0
        }

        val inCheck = fb.isKingAttacked(fb.whiteToMove)
        val effectiveDepth = if (inCheck && ply < 10) depth + 1 else depth
        if (effectiveDepth <= 0 || ply >= 24) {
            return quiescence(fb, alphaIn, beta, qPly = 0, ctx = ctx)
        }

        val tt = ctx.tt
        var ttPreferred = 0
        if (tt != null && ply in 0..63) {
            val buf = ctx.ttMoveBuf[ply]
            val ttScore = tt.probeScore(posHash, effectiveDepth, alphaIn, beta, ply, buf)
            if (ttScore != ChessTranspositionTable.NO_HIT) {
                return ttScore
            }
            ttPreferred = buf[0]
        }

        val moves = IntArray(256)
        val count = fb.generateLegalMoves(moves)
        if (count == 0) {
            val terminal = if (inCheck) -MATE_SCORE + ply else 0
            tt?.store(posHash, effectiveDepth, terminal, ChessTranspositionTable.FLAG_EXACT, 0, ply)
            return terminal
        }

        sortMoves(fb, moves, count, preferred = ttPreferred, ctx = ctx, ply = ply)

        var alpha = alphaIn
        var best = -INF
        var bestMove = moves[0]
        for (i in 0 until count) {
            val mv = moves[i]
            val undo = fb.makeMove(mv)
            ctx.repStack[ctx.repSp++] = undo.prevHash
            val score = -negamax(fb, effectiveDepth - 1, -beta, -alpha, ply + 1, ctx)
            ctx.repSp--
            fb.unmakeMove(undo)

            if (ctx.aborted) return 0
            if (score > best) {
                best = score
                bestMove = mv
            }
            if (score > alpha) {
                alpha = score
                if (alpha >= beta) {
                    ctx.recordKiller(ply, mv)
                    break
                }
            }
        }

        if (tt != null) {
            val boundFlag = when {
                best <= alphaIn -> ChessTranspositionTable.FLAG_UPPER
                best >= beta -> ChessTranspositionTable.FLAG_LOWER
                else -> ChessTranspositionTable.FLAG_EXACT
            }
            tt.store(posHash, effectiveDepth, best, boundFlag, bestMove, ply)
        }
        return best
    }

    private fun quiescence(
        fb: FastBoard,
        alphaIn: Int,
        beta: Int,
        qPly: Int,
        ctx: SearchContext
    ): Int {
        ctx.nodes++
        ctx.checkTime()
        if (ctx.aborted) return 0

        val standPat = evaluate(fb)
        if (standPat >= beta) return beta
        var alpha = if (standPat > alphaIn) standPat else alphaIn
        if (qPly >= ctx.maxQuiescenceDepth) return alpha

        val moves = IntArray(128)
        val count = fb.generateLegalMoves(moves, capturesOnly = true)
        if (count == 0) return alpha

        sortMoves(fb, moves, count, preferred = 0, ctx = ctx, ply = 32 + qPly)

        for (i in 0 until count) {
            val mv = moves[i]
            val undo = fb.makeMove(mv)
            val score = -quiescence(fb, -beta, -alpha, qPly + 1, ctx)
            fb.unmakeMove(undo)

            if (ctx.aborted) return 0
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun sortMoves(
        fb: FastBoard,
        moves: IntArray,
        count: Int,
        preferred: Int,
        ctx: SearchContext,
        ply: Int
    ) {
        val scores = IntArray(count)
        val k1 = if (ply in 0..63) ctx.killers[ply][0] else 0
        val k2 = if (ply in 0..63) ctx.killers[ply][1] else 0
        for (i in 0 until count) {
            val m = moves[i]
            var s = 0
            if (m == preferred && preferred != 0) s += 100_000
            val capType = moveCapturedType(m)
            if (capType != 0) {
                val attackerType = fb.board[moveFrom(m)] and 7
                // MVV-LVA: Most Valuable Victim - Least Valuable Attacker
                s += 10_000 + PIECE_VALUES[capType] * 10 - PIECE_VALUES[attackerType]
            }
            val promo = movePromo(m)
            if (promo != 0) s += 9_000 + PIECE_VALUES[promo]
            if (moveIsCastleK(m) || moveIsCastleQ(m)) s += 800
            if (m == k1) s += 600
            else if (m == k2) s += 500
            val to = moveTo(m)
            for (c in CENTER_SQUARES) {
                if (to == c) {
                    s += 60
                    break
                }
            }
            scores[i] = s
        }
        // Simple insertion sort (optimal for ~25-40 chess moves per node)
        for (i in 1 until count) {
            val keyMove = moves[i]
            val keyScore = scores[i]
            var j = i - 1
            while (j >= 0 && scores[j] < keyScore) {
                moves[j + 1] = moves[j]
                scores[j + 1] = scores[j]
                j--
            }
            moves[j + 1] = keyMove
            scores[j + 1] = keyScore
        }
    }

    /**
     * ارزیابی استاتیک پوزیشن از دید طرف دارای نوبت (Centipawns).
     */
    internal fun evaluate(fb: FastBoard): Int {
        var whiteScore = 0
        var blackScore = 0
        var whiteBishops = 0
        var blackBishops = 0
        var nonPawnMaterial = 0
        val whitePawnFiles = IntArray(8)
        val blackPawnFiles = IntArray(8)
        var whiteQueens = 0
        var blackQueens = 0

        for (sq in 0..63) {
            val code = fb.board[sq]
            if (code == EMPTY) continue
            val type = code and 7
            val isWhite = (code and 8) == 0
            val f = sq and 7
            val r = sq ushr 3
            val pstIdx = if (isWhite) ((7 - r) * 8 + f) else (r * 8 + f)

            if (type in 2..5) nonPawnMaterial += PIECE_VALUES[type]

            val pieceBase = PIECE_VALUES[type]
            val pst = when (type) {
                1 -> {
                    if (isWhite) whitePawnFiles[f]++ else blackPawnFiles[f]++
                    PAWN_PST[pstIdx]
                }
                2 -> KNIGHT_PST[pstIdx]
                3 -> {
                    if (isWhite) whiteBishops++ else blackBishops++
                    BISHOP_PST[pstIdx]
                }
                4 -> ROOK_PST[pstIdx]
                5 -> {
                    if (isWhite) whiteQueens++ else blackQueens++
                    QUEEN_PST[pstIdx]
                }
                else -> 0
            }

            if (isWhite) whiteScore += pieceBase + pst
            else blackScore += pieceBase + pst
        }

        val isEndgame = (whiteQueens == 0 && blackQueens == 0) || nonPawnMaterial <= 2600

        // King PST switched smoothly between middlegame and endgame
        val wkSq = fb.whiteKingSq
        if (wkSq in 0..63) {
            val wf = wkSq and 7
            val wr = wkSq ushr 3
            val idx = (7 - wr) * 8 + wf
            whiteScore += if (isEndgame) KING_EG_PST[idx] else KING_MG_PST[idx]
            if (!isEndgame && wr == 0 && (wf == 6 || wf == 2)) {
                whiteScore += pawnShieldBonus(fb, wf, true)
            }
        }
        val bkSq = fb.blackKingSq
        if (bkSq in 0..63) {
            val bf = bkSq and 7
            val br = bkSq ushr 3
            val idx = br * 8 + bf
            blackScore += if (isEndgame) KING_EG_PST[idx] else KING_MG_PST[idx]
            if (!isEndgame && br == 7 && (bf == 6 || bf == 2)) {
                blackScore += pawnShieldBonus(fb, bf, false)
            }
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) whiteScore += 35
        if (blackBishops >= 2) blackScore += 35

        // Center control bonus
        for (c in CENTER_SQUARES) {
            val p = fb.board[c]
            if (p != EMPTY) {
                if ((p and 8) == 0) whiteScore += 18 else blackScore += 18
            }
            if (fb.isSquareAttacked(c, true)) whiteScore += 5
            if (fb.isSquareAttacked(c, false)) blackScore += 5
        }

        // Pawn structure: doubled & isolated mild penalties
        for (f in 0..7) {
            if (whitePawnFiles[f] > 1) whiteScore -= 14 * (whitePawnFiles[f] - 1)
            if (blackPawnFiles[f] > 1) blackScore -= 14 * (blackPawnFiles[f] - 1)
            if (whitePawnFiles[f] > 0) {
                val left = if (f > 0) whitePawnFiles[f - 1] else 0
                val right = if (f < 7) whitePawnFiles[f + 1] else 0
                if (left == 0 && right == 0) whiteScore -= 12
            }
            if (blackPawnFiles[f] > 0) {
                val left = if (f > 0) blackPawnFiles[f - 1] else 0
                val right = if (f < 7) blackPawnFiles[f + 1] else 0
                if (left == 0 && right == 0) blackScore -= 12
            }
        }

        // Passed pawns bonus
        for (sq in 0..63) {
            val p = fb.board[sq]
            if (p == ChessRulesEngine.W_PAWN) {
                val f = sq and 7
                val r = sq ushr 3
                if (isPassedPawn(fb, f, r, true)) {
                    whiteScore += PASSED_BONUS[r]
                }
            } else if (p == ChessRulesEngine.B_PAWN) {
                val f = sq and 7
                val r = sq ushr 3
                if (isPassedPawn(fb, f, r, false)) {
                    blackScore += PASSED_BONUS[7 - r]
                }
            }
        }

        // Subtle tempo bonus
        val scoreWhiteMinusBlack = whiteScore - blackScore + (if (fb.whiteToMove) 10 else -10)
        return if (fb.whiteToMove) scoreWhiteMinusBlack else -scoreWhiteMinusBlack
    }

    private val PASSED_BONUS = intArrayOf(0, 10, 16, 28, 48, 80, 130, 0)

    private fun isPassedPawn(fb: FastBoard, file: Int, rank: Int, isWhite: Boolean): Boolean {
        val enemyPawn = if (isWhite) ChessRulesEngine.B_PAWN else ChessRulesEngine.W_PAWN
        val minF = max(0, file - 1)
        val maxF = min(7, file + 1)
        if (isWhite) {
            for (r in (rank + 1)..7) {
                for (f in minF..maxF) {
                    if (fb.board[r * 8 + f] == enemyPawn) return false
                }
            }
        } else {
            for (r in (rank - 1) downTo 0) {
                for (f in minF..maxF) {
                    if (fb.board[r * 8 + f] == enemyPawn) return false
                }
            }
        }
        return true
    }

    private fun pawnShieldBonus(fb: FastBoard, kingFile: Int, isWhite: Boolean): Int {
        val shieldRank = if (isWhite) 1 else 6
        val pawn = if (isWhite) ChessRulesEngine.W_PAWN else ChessRulesEngine.B_PAWN
        var bonus = 0
        for (f in max(0, kingFile - 1)..min(7, kingFile + 1)) {
            if (fb.board[shieldRank * 8 + f] == pawn) bonus += 12
        }
        return bonus
    }

    private fun min(a: Int, b: Int): Int = if (a < b) a else b
}
