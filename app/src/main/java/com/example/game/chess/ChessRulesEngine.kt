package com.example.game.chess

import com.example.core.util.PersianDigits
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * موتور کامل و خالص Kotlin قوانین فیده شطرنج (کلاسیک + شطرنج ۹۶۰ / فیشر).
 *
 * شامل:
 * - تولید ۱۰۰٪ حرکات قانونی با تشخیص پین (افقی، عمودی، قطری و پین خاص آن‌پاسان)
 * - کیش و کیش دوگانه
 * - قلعه‌رفتن کوتاه و بلند کلاسیک و ۹۶۰
 * - آن‌پاسان و ترفیع سرباز (وزیر، رخ، فیل، اسب)
 * - مات، پات، قانون ۵۰ حرکت، تکرار سه‌باره وضعیت (Zobrist) و کمبود مهره
 */
object ChessRulesEngine {

    // Packed piece byte constants for ultra-fast internal search (0 = empty)
    const val EMPTY: Int = 0
    const val W_PAWN: Int = 1
    const val W_KNIGHT: Int = 2
    const val W_BISHOP: Int = 3
    const val W_ROOK: Int = 4
    const val W_QUEEN: Int = 5
    const val W_KING: Int = 6
    const val B_PAWN: Int = 9
    const val B_KNIGHT: Int = 10
    const val B_BISHOP: Int = 11
    const val B_ROOK: Int = 12
    const val B_QUEEN: Int = 13
    const val B_KING: Int = 14

    fun packPiece(color: ChessColor, type: ChessPieceType): Int {
        val base = when (type) {
            ChessPieceType.PAWN -> 1
            ChessPieceType.KNIGHT -> 2
            ChessPieceType.BISHOP -> 3
            ChessPieceType.ROOK -> 4
            ChessPieceType.QUEEN -> 5
            ChessPieceType.KING -> 6
        }
        return if (color == ChessColor.WHITE) base else base or 8
    }

    fun unpackPiece(code: Int): ChessPiece? {
        if (code == EMPTY) return null
        val color = if ((code and 8) == 0) ChessColor.WHITE else ChessColor.BLACK
        val type = unpackType(code) ?: return null
        return ChessPiece(color, type)
    }

    fun unpackType(code: Int): ChessPieceType? = when (code and 7) {
        1 -> ChessPieceType.PAWN
        2 -> ChessPieceType.KNIGHT
        3 -> ChessPieceType.BISHOP
        4 -> ChessPieceType.ROOK
        5 -> ChessPieceType.QUEEN
        6 -> ChessPieceType.KING
        else -> null
    }

    fun isWhiteCode(code: Int): Boolean = code != EMPTY && (code and 8) == 0
    fun isBlackCode(code: Int): Boolean = (code and 8) != 0
    fun isSideCode(code: Int, white: Boolean): Boolean =
        code != EMPTY && ((code and 8) == 0) == white

    // Deterministic Zobrist tables generated with SplitMix64 (zero external deps)
    internal object Zobrist {
        val pieceSquare = LongArray(16 * 64)
        val sideToMove: Long
        val whiteKingRookFile = LongArray(9) // 0..7 + 8=none
        val whiteQueenRookFile = LongArray(9)
        val blackKingRookFile = LongArray(9)
        val blackQueenRookFile = LongArray(9)
        val enPassantFile = LongArray(9) // 0..7 + 8=none

        init {
            var state = 0x9E3779B97F4A7C15UL
            fun nextLong(): Long {
                state += 0x9E3779B97F4A7C15UL
                var z = state
                z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9UL
                z = (z xor (z shr 27)) * 0x94D049BB133111EBUL
                return (z xor (z shr 31)).toLong()
            }
            for (i in pieceSquare.indices) pieceSquare[i] = nextLong()
            sideToMove = nextLong()
            for (i in 0..8) {
                whiteKingRookFile[i] = nextLong()
                whiteQueenRookFile[i] = nextLong()
                blackKingRookFile[i] = nextLong()
                blackQueenRookFile[i] = nextLong()
                enPassantFile[i] = nextLong()
            }
        }
    }

    // Precomputed move offset tables
    internal val KNIGHT_DIRS = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1),
        intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2),
        intArrayOf(2, -1), intArrayOf(2, 1)
    )
    internal val BISHOP_DIRS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 1),
        intArrayOf(1, -1), intArrayOf(1, 1)
    )
    internal val ROOK_DIRS = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(0, -1), intArrayOf(0, 1)
    )
    internal val KING_DIRS = BISHOP_DIRS + ROOK_DIRS

    /**
     * چیدمان اولیه استاندارد یا شطرنج ۹۶۰ (بر پایه شاخص دقیق ۰..۹۵۹ یا بذر قطعی).
     */
    fun createInitialState(
        variant: ChessVariant = ChessVariant.CLASSIC,
        seed: ByteArray = ByteArray(0)
    ): ChessBoardState {
        val backRankTypes = if (variant.isChess960) {
            generateChess960BackRank(chess960IndexFromSeed(seed))
        } else {
            listOf(
                ChessPieceType.ROOK,
                ChessPieceType.KNIGHT,
                ChessPieceType.BISHOP,
                ChessPieceType.QUEEN,
                ChessPieceType.KING,
                ChessPieceType.BISHOP,
                ChessPieceType.KNIGHT,
                ChessPieceType.ROOK
            )
        }

        val squares = MutableList<ChessPiece?>(64) { null }
        var kingFile = 4
        var queenRookFile: Int? = null
        var kingRookFile: Int? = null

        for (file in 0..7) {
            val type = backRankTypes[file]
            squares[ChessSquare.of(file, 0)] = ChessPiece(ChessColor.WHITE, type)
            squares[ChessSquare.of(file, 1)] = ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN)
            squares[ChessSquare.of(file, 6)] = ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN)
            squares[ChessSquare.of(file, 7)] = ChessPiece(ChessColor.BLACK, type)
            if (type == ChessPieceType.KING) kingFile = file
        }
        for (file in 0..7) {
            if (backRankTypes[file] == ChessPieceType.ROOK) {
                if (file < kingFile) queenRookFile = file else kingRookFile = file
            }
        }

        val rights = CastlingRights(
            whiteKingRookFile = kingRookFile,
            whiteQueenRookFile = queenRookFile,
            blackKingRookFile = kingRookFile,
            blackQueenRookFile = queenRookFile
        )
        val base = ChessBoardState(
            squares = squares,
            sideToMove = ChessColor.WHITE,
            castlingRights = rights,
            enPassantSquare = ChessSquare.NONE,
            halfMoveClock = 0,
            fullMoveNumber = 1,
            variant = variant,
            initialWhiteKingFile = kingFile,
            initialBlackKingFile = kingFile
        )
        val hash = computeZobristHash(base)
        return base.copy(
            zobristHash = hash,
            positionHistory = mapOf(hash to 1)
        )
    }

    /**
     * الگوریتم رسمی Scharnagl برای تولید تمام ۹۶۰ چیدمان قانونی شطرنج فیشر (۰..۹۵۹).
     */
    fun generateChess960BackRank(positionIndex: Int): List<ChessPieceType> {
        val n0 = ((positionIndex % 960) + 960) % 960
        val pieces = arrayOfNulls<ChessPieceType>(8)

        val b1 = n0 % 4
        pieces[b1 * 2 + 1] = ChessPieceType.BISHOP // light square (files 1,3,5,7)
        val n1 = n0 / 4

        val b2 = n1 % 4
        pieces[b2 * 2] = ChessPieceType.BISHOP // dark square (files 0,2,4,6)
        val n2 = n1 / 4

        val qIdx = n2 % 6
        val n3 = n2 / 6
        placeAtNthEmpty(pieces, qIdx, ChessPieceType.QUEEN)

        val knightPair = KNIGHT_TABLE[n3]
        // Place knights from empty slots (0..4)
        val emptiesAfterQueen = pieces.indices.filter { pieces[it] == null }
        pieces[emptiesAfterQueen[knightPair.first]] = ChessPieceType.KNIGHT
        pieces[emptiesAfterQueen[knightPair.second]] = ChessPieceType.KNIGHT

        val remaining = pieces.indices.filter { pieces[it] == null }
        pieces[remaining[0]] = ChessPieceType.ROOK
        pieces[remaining[1]] = ChessPieceType.KING
        pieces[remaining[2]] = ChessPieceType.ROOK

        return pieces.map { it!! }
    }

    private val KNIGHT_TABLE = arrayOf(
        0 to 1, 0 to 2, 0 to 3, 0 to 4,
        1 to 2, 1 to 3, 1 to 4,
        2 to 3, 2 to 4,
        3 to 4
    )

    private fun placeAtNthEmpty(pieces: Array<ChessPieceType?>, nth: Int, type: ChessPieceType) {
        var count = 0
        for (i in pieces.indices) {
            if (pieces[i] == null) {
                if (count == nth) {
                    pieces[i] = type
                    return
                }
                count++
            }
        }
    }

    internal fun chess960IndexFromSeed(seed: ByteArray): Int {
        if (seed.isEmpty()) return 518 // Classic starting position index in Scharnagl numbering
        var acc = 0x811C9DC5L
        for (b in seed) {
            acc = (acc xor (b.toLong() and 0xFFL)) * 0x01000193L
        }
        return ((acc and 0x7FFFFFFFL) % 960L).toInt()
    }

    /**
     * تبدیل FEN به وضعیت کامل شطرنج (پشتیبانی از کلاسیک و ۹۶۰ X-FEN).
     */
    fun fromFen(fen: String, variant: ChessVariant = ChessVariant.CLASSIC): ChessBoardState {
        val parts = fen.trim().split(Regex("\\s+"))
        require(parts.size >= 4) { "Invalid FEN: $fen" }
        val squares = MutableList<ChessPiece?>(64) { null }
        val rows = parts[0].split('/')
        require(rows.size == 8) { "Invalid FEN board ranks: ${parts[0]}" }
        for (rIdx in 0..7) {
            val rank = 7 - rIdx
            var file = 0
            for (ch in rows[rIdx]) {
                if (ch.isDigit()) {
                    file += ch - '0'
                } else {
                    val color = if (ch.isUpperCase()) ChessColor.WHITE else ChessColor.BLACK
                    val type = when (ch.uppercaseChar()) {
                        'P' -> ChessPieceType.PAWN
                        'N' -> ChessPieceType.KNIGHT
                        'B' -> ChessPieceType.BISHOP
                        'R' -> ChessPieceType.ROOK
                        'Q' -> ChessPieceType.QUEEN
                        'K' -> ChessPieceType.KING
                        else -> throw IllegalArgumentException("Unknown FEN piece '$ch'")
                    }
                    squares[ChessSquare.of(file, rank)] = ChessPiece(color, type)
                    file++
                }
            }
            require(file == 8) { "Invalid FEN rank length at rank ${rank + 1}" }
        }
        val sideToMove = if (parts[1] == "b") ChessColor.BLACK else ChessColor.WHITE

        var wkFile: Int? = null
        var wqFile: Int? = null
        var bkFile: Int? = null
        var bqFile: Int? = null
        val wKingFile = (0..7).firstOrNull { squares[ChessSquare.of(it, 0)] == ChessPiece(ChessColor.WHITE, ChessPieceType.KING) } ?: 4
        val bKingFile = (0..7).firstOrNull { squares[ChessSquare.of(it, 7)] == ChessPiece(ChessColor.BLACK, ChessPieceType.KING) } ?: 4
        val castleStr = parts[2]
        if (castleStr != "-") {
            for (ch in castleStr) {
                when (ch) {
                    'K' -> wkFile = (7 downTo (wKingFile + 1)).firstOrNull { squares[ChessSquare.of(it, 0)] == ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK) } ?: 7
                    'Q' -> wqFile = (0 until wKingFile).firstOrNull { squares[ChessSquare.of(it, 0)] == ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK) } ?: 0
                    'k' -> bkFile = (7 downTo (bKingFile + 1)).firstOrNull { squares[ChessSquare.of(it, 7)] == ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK) } ?: 7
                    'q' -> bqFile = (0 until bKingFile).firstOrNull { squares[ChessSquare.of(it, 7)] == ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK) } ?: 0
                    in 'A'..'H' -> {
                        val f = ch - 'A'
                        if (f > wKingFile) wkFile = f else wqFile = f
                    }
                    in 'a'..'h' -> {
                        val f = ch - 'a'
                        if (f > bKingFile) bkFile = f else bqFile = f
                    }
                }
            }
        }
        val epSq = if (parts[3] == "-") ChessSquare.NONE else ChessSquare.fromAlgebraic(parts[3])
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1
        val base = ChessBoardState(
            squares = squares,
            sideToMove = sideToMove,
            castlingRights = CastlingRights(wkFile, wqFile, bkFile, bqFile),
            enPassantSquare = epSq,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove,
            variant = variant,
            initialWhiteKingFile = wKingFile,
            initialBlackKingFile = bKingFile
        )
        val hash = computeZobristHash(base)
        return base.copy(zobristHash = hash, positionHistory = mapOf(hash to 1))
    }

    fun toFen(state: ChessBoardState): String = buildString {
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val piece = state.squares[ChessSquare.of(file, rank)]
                if (piece == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        append(empty)
                        empty = 0
                    }
                    append(piece.fenChar)
                }
            }
            if (empty > 0) append(empty)
            if (rank > 0) append('/')
        }
        append(' ')
        append(if (state.sideToMove == ChessColor.WHITE) 'w' else 'b')
        append(' ')
        append(state.castlingRights.toFenPart(state.variant.isChess960))
        append(' ')
        append(if (state.enPassantSquare == ChessSquare.NONE) "-" else ChessSquare.toAlgebraic(state.enPassantSquare))
        append(' ')
        append(state.halfMoveClock)
        append(' ')
        append(state.fullMoveNumber)
    }

    fun computeZobristHash(state: ChessBoardState): Long = FastBoard.from(state).zobristHash

    /**
     * بررسی اینکه آیا مهره‌های رنگ [color] تحت کیش هستند یا خیر.
     */
    fun isColorInCheck(state: ChessBoardState, color: ChessColor): Boolean {
        val fb = FastBoard.from(state)
        return fb.isKingAttacked(color == ChessColor.WHITE)
    }

    /**
     * بررسی اینکه آیا خانه [square] توسط مهره‌های [byColor] تهدید می‌شود.
     */
    fun isSquareAttacked(state: ChessBoardState, square: Int, byColor: ChessColor): Boolean {
        return FastBoard.from(state).isSquareAttacked(square, byColor == ChessColor.WHITE)
    }

    /**
     * تولید ۱۰۰٪ حرکات قانونی از وضعیت فعلی با یادداشت SAN و فارسی.
     */
    fun generateLegalMoves(state: ChessBoardState): List<ChessMove> {
        val fb = FastBoard.from(state)
        val raw = IntArray(256)
        val count = fb.generateLegalMoves(raw)
        if (count == 0) return emptyList()

        val decoded = ArrayList<ChessMove>(count)
        for (i in 0 until count) {
            decoded += fb.unpackMove(raw[i])
        }

        // Enrich SAN & Persian notation with disambiguation and +/# marks
        return decoded.map { move ->
            val undo = fb.makeMove(encodeMoveForFast(move))
            val oppInCheck = fb.isKingAttacked(fb.whiteToMove)
            val oppMoves = if (oppInCheck) IntArray(256) else IntArray(0)
            val isMate = oppInCheck && fb.generateLegalMoves(oppMoves) == 0
            fb.unmakeMove(undo)

            val san = buildSan(move, decoded, oppInCheck, isMate)
            val fa = buildNotationFa(move, oppInCheck, isMate)
            move.copy(
                isCheck = oppInCheck,
                isCheckmate = isMate,
                san = san,
                notationFa = fa
            )
        }
    }

    fun generateLegalMovesFrom(state: ChessBoardState, fromSquare: Int): List<ChessMove> =
        generateLegalMoves(state).filter { it.from == fromSquare }

    fun findLegalMove(
        state: ChessBoardState,
        from: Int,
        to: Int,
        promotion: ChessPieceType? = null
    ): ChessMove? {
        val legal = generateLegalMoves(state)
        return legal.firstOrNull { mv ->
            mv.from == from && mv.to == to && (mv.promotion == promotion || (mv.promotion == null && promotion == null))
        }
    }

    fun requiresPromotion(state: ChessBoardState, from: Int, to: Int): Boolean {
        val p = state.pieceAt(from) ?: return false
        if (p.type != ChessPieceType.PAWN) return false
        val targetRank = ChessSquare.rank(to)
        return (p.color == ChessColor.WHITE && targetRank == 7) ||
            (p.color == ChessColor.BLACK && targetRank == 0)
    }

    /**
     * اعمال یک حرکت قانونی روی وضعیت و بازگرداندن وضعیت جدید غیرقابل تغییر.
     */
    fun applyMove(
        state: ChessBoardState,
        from: Int,
        to: Int,
        promotion: ChessPieceType? = null
    ): Result<Pair<ChessBoardState, ChessMove>> {
        val legalMove = findLegalMove(state, from, to, promotion)
            ?: return Result.failure(
                IllegalArgumentException(
                    "حرکت نامعتبر است: ${ChessSquare.toAlgebraic(from)}→${ChessSquare.toAlgebraic(to)}"
                )
            )
        return Result.success(applyLegalMove(state, legalMove) to legalMove)
    }

    fun applyLegalMove(state: ChessBoardState, move: ChessMove): ChessBoardState {
        val squares = state.squares.toMutableList()
        val mover = ChessPiece(move.movedColor, move.movedPiece)
        var capturedType: ChessPieceType? = move.capturedPiece

        if (move.isCastle) {
            squares[move.from] = null
            if (move.castleRookFrom in 0..63) {
                squares[move.castleRookFrom] = null
            }
            squares[move.to] = mover
            if (move.castleRookTo in 0..63) {
                squares[move.castleRookTo] = ChessPiece(move.movedColor, ChessPieceType.ROOK)
            }
        } else {
            squares[move.from] = null
            if (move.isEnPassant) {
                val capRank = ChessSquare.rank(move.from)
                val capFile = ChessSquare.file(move.to)
                squares[ChessSquare.of(capFile, capRank)] = null
                capturedType = ChessPieceType.PAWN
            }
            squares[move.to] = if (move.promotion != null) {
                ChessPiece(move.movedColor, move.promotion)
            } else {
                mover
            }
        }

        // Update castling rights cleanly for both classic and Chess960
        var wk = state.castlingRights.whiteKingRookFile
        var wq = state.castlingRights.whiteQueenRookFile
        var bk = state.castlingRights.blackKingRookFile
        var bq = state.castlingRights.blackQueenRookFile

        if (move.movedPiece == ChessPieceType.KING) {
            if (move.movedColor == ChessColor.WHITE) {
                wk = null; wq = null
            } else {
                bk = null; bq = null
            }
        }
        if (move.movedPiece == ChessPieceType.ROOK) {
            if (move.movedColor == ChessColor.WHITE && ChessSquare.rank(move.from) == 0) {
                val f = ChessSquare.file(move.from)
                if (f == wk) wk = null
                if (f == wq) wq = null
            } else if (move.movedColor == ChessColor.BLACK && ChessSquare.rank(move.from) == 7) {
                val f = ChessSquare.file(move.from)
                if (f == bk) bk = null
                if (f == bq) bq = null
            }
        }
        // Capturing a rook on its home corner/file revokes castling right
        if (ChessSquare.rank(move.to) == 0) {
            val f = ChessSquare.file(move.to)
            if (f == wk) wk = null
            if (f == wq) wq = null
        } else if (ChessSquare.rank(move.to) == 7) {
            val f = ChessSquare.file(move.to)
            if (f == bk) bk = null
            if (f == bq) bq = null
        }

        val nextEnPassant = if (
            move.movedPiece == ChessPieceType.PAWN &&
            abs(ChessSquare.rank(move.to) - ChessSquare.rank(move.from)) == 2
        ) {
            ChessSquare.of(
                ChessSquare.file(move.from),
                (ChessSquare.rank(move.from) + ChessSquare.rank(move.to)) / 2
            )
        } else {
            ChessSquare.NONE
        }

        val resetClock = move.movedPiece == ChessPieceType.PAWN || move.isCapture
        val nextHalfClock = if (resetClock) 0 else state.halfMoveClock + 1
        val nextFullMove = if (move.movedColor == ChessColor.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber
        val nextCapturedByWhite = if (move.movedColor == ChessColor.WHITE && capturedType != null) {
            state.capturedByWhite + capturedType
        } else {
            state.capturedByWhite
        }
        val nextCapturedByBlack = if (move.movedColor == ChessColor.BLACK && capturedType != null) {
            state.capturedByBlack + capturedType
        } else {
            state.capturedByBlack
        }

        val intermediate = state.copy(
            squares = squares,
            sideToMove = state.sideToMove.opposite(),
            castlingRights = CastlingRights(wk, wq, bk, bq),
            enPassantSquare = nextEnPassant,
            halfMoveClock = nextHalfClock,
            fullMoveNumber = nextFullMove,
            moveHistory = state.moveHistory + move,
            capturedByWhite = nextCapturedByWhite,
            capturedByBlack = nextCapturedByBlack
        )
        val nextHash = computeZobristHash(intermediate)
        val nextHistory = state.positionHistory.toMutableMap().apply {
            put(nextHash, (get(nextHash) ?: 0) + 1)
        }
        return intermediate.copy(
            zobristHash = nextHash,
            positionHistory = nextHistory
        )
    }

    /**
     * ارزیابی پایان بازی: مات، پات، کمبود مهره، قانون ۵۰ حرکت یا تکرار سه‌باره.
     * نکته فیده: مات همیشه بر قانون ۵۰ حرکت/تکرار اولویت دارد.
     */
    fun evaluateGameEnd(state: ChessBoardState): ChessEndReason? {
        val fb = FastBoard.from(state)
        val legal = IntArray(256)
        val count = fb.generateLegalMoves(legal)
        if (count == 0) {
            return if (fb.isKingAttacked(fb.whiteToMove)) {
                ChessEndReason.CHECKMATE
            } else {
                ChessEndReason.STALEMATE
            }
        }
        if (isInsufficientMaterial(state)) return ChessEndReason.INSUFFICIENT_MATERIAL
        if (state.halfMoveClock >= 100) return ChessEndReason.FIFTY_MOVE_RULE
        if ((state.positionHistory[state.zobristHash] ?: 0) >= 3) return ChessEndReason.THREEFOLD_REPETITION
        return null
    }

    /**
     * بررسی کمبود مهره برای مات:
     * K vs K, K+B vs K, K+N vs K, K+B vs K+B (هر دو فیل هم‌رنگ).
     */
    fun isInsufficientMaterial(state: ChessBoardState): Boolean {
        val whiteMinor = mutableListOf<Pair<ChessPieceType, Int>>()
        val blackMinor = mutableListOf<Pair<ChessPieceType, Int>>()
        for (sq in 0..63) {
            val p = state.squares[sq] ?: continue
            when (p.type) {
                ChessPieceType.PAWN, ChessPieceType.ROOK, ChessPieceType.QUEEN -> return false
                ChessPieceType.KING -> Unit
                ChessPieceType.BISHOP, ChessPieceType.KNIGHT -> {
                    if (p.color == ChessColor.WHITE) whiteMinor += p.type to sq
                    else blackMinor += p.type to sq
                }
            }
        }
        val wc = whiteMinor.size
        val bc = blackMinor.size
        if (wc == 0 && bc == 0) return true
        if (wc == 1 && bc == 0) return true
        if (wc == 0 && bc == 1) return true
        if (wc == 1 && bc == 1 &&
            whiteMinor[0].first == ChessPieceType.BISHOP &&
            blackMinor[0].first == ChessPieceType.BISHOP
        ) {
            return ChessSquare.isLightSquare(whiteMinor[0].second) ==
                ChessSquare.isLightSquare(blackMinor[0].second)
        }
        return false
    }

    private fun buildSan(
        move: ChessMove,
        allLegalMoves: List<ChessMove>,
        isCheck: Boolean,
        isMate: Boolean
    ): String = buildString {
        when {
            move.isCastleKingside -> append("O-O")
            move.isCastleQueenside -> append("O-O-O")
            else -> {
                if (move.movedPiece == ChessPieceType.PAWN) {
                    if (move.isCapture) {
                        append(ChessSquare.fileChar(ChessSquare.file(move.from)))
                    }
                } else {
                    append(move.movedPiece.sanLetter)
                    val ambiguous = allLegalMoves.filter {
                        it.from != move.from &&
                            it.to == move.to &&
                            it.movedPiece == move.movedPiece
                    }
                    if (ambiguous.isNotEmpty()) {
                        val sameFile = ambiguous.any { ChessSquare.file(it.from) == ChessSquare.file(move.from) }
                        val sameRank = ambiguous.any { ChessSquare.rank(it.from) == ChessSquare.rank(move.from) }
                        if (!sameFile) {
                            append(ChessSquare.fileChar(ChessSquare.file(move.from)))
                        } else if (!sameRank) {
                            append(ChessSquare.rankChar(ChessSquare.rank(move.from)))
                        } else {
                            append(ChessSquare.toAlgebraic(move.from))
                        }
                    }
                }
                if (move.isCapture) append('x')
                append(ChessSquare.toAlgebraic(move.to))
                if (move.promotion != null) {
                    append('=')
                    append(move.promotion.sanLetter)
                }
            }
        }
        when {
            isMate -> append('#')
            isCheck -> append('+')
        }
    }

    private fun buildNotationFa(move: ChessMove, isCheck: Boolean, isMate: Boolean): String {
        val suffix = when {
            isMate -> " #"
            isCheck -> " +"
            else -> ""
        }
        return when {
            move.isCastleKingside -> "قلعه کوتاه$suffix"
            move.isCastleQueenside -> "قلعه بلند$suffix"
            else -> {
                val dest = "${ChessSquare.fileChar(ChessSquare.file(move.to))}${PersianDigits.format(ChessSquare.rank(move.to) + 1)}"
                val cap = if (move.isCapture) "×" else " "
                val promo = if (move.promotion != null) "=${move.promotion.titleFa}" else ""
                if (move.movedPiece == ChessPieceType.PAWN) {
                    if (move.isCapture) {
                        "${ChessSquare.fileChar(ChessSquare.file(move.from))}×$dest$promo$suffix"
                    } else {
                        "$dest$promo$suffix"
                    }
                } else {
                    "${move.movedPiece.titleFa}$cap$dest$promo$suffix"
                }
            }
        }
    }

    // Move packing inside Int for zero-allocation search:
    // bits 0..5: from (0..63)
    // bits 6..11: to (0..63)
    // bits 12..14: promo (0=none, 2=N, 3=B, 4=R, 5=Q)
    // bit 15: flag en passant
    // bit 16: flag castle kingside
    // bit 17: flag castle queenside
    // bits 18..20: rookFrom file (0..7)
    // bits 21..23: captured piece type (0..6)
    internal const val FLAG_EP = 1 shl 15
    internal const val FLAG_CK = 1 shl 16
    internal const val FLAG_CQ = 1 shl 17

    internal fun packMove(
        from: Int,
        to: Int,
        promoType: Int = 0,
        flags: Int = 0,
        rookFromFile: Int = 0,
        capturedType: Int = 0
    ): Int = (from and 63) or
        ((to and 63) shl 6) or
        ((promoType and 7) shl 12) or
        flags or
        ((rookFromFile and 7) shl 18) or
        ((capturedType and 7) shl 21)

    internal fun moveFrom(m: Int): Int = m and 63
    internal fun moveTo(m: Int): Int = (m ushr 6) and 63
    internal fun movePromo(m: Int): Int = (m ushr 12) and 7
    internal fun moveCapturedType(m: Int): Int = (m ushr 21) and 7
    internal fun moveIsEp(m: Int): Boolean = (m and FLAG_EP) != 0
    internal fun moveIsCastleK(m: Int): Boolean = (m and FLAG_CK) != 0
    internal fun moveIsCastleQ(m: Int): Boolean = (m and FLAG_CQ) != 0
    internal fun moveRookFromFile(m: Int): Int = (m ushr 18) and 7

    private fun encodeMoveForFast(move: ChessMove): Int {
        val promo = when (move.promotion) {
            ChessPieceType.KNIGHT -> 2
            ChessPieceType.BISHOP -> 3
            ChessPieceType.ROOK -> 4
            ChessPieceType.QUEEN -> 5
            else -> 0
        }
        val flags = (if (move.isEnPassant) FLAG_EP else 0) or
            (if (move.isCastleKingside) FLAG_CK else 0) or
            (if (move.isCastleQueenside) FLAG_CQ else 0)
        val rf = if (move.castleRookFrom >= 0) ChessSquare.file(move.castleRookFrom) else 0
        val cap = when (move.capturedPiece) {
            ChessPieceType.PAWN -> 1
            ChessPieceType.KNIGHT -> 2
            ChessPieceType.BISHOP -> 3
            ChessPieceType.ROOK -> 4
            ChessPieceType.QUEEN -> 5
            else -> 0
        }
        return packMove(move.from, move.to, promo, flags, rf, cap)
    }

    /**
     * صفحه سریع قابل تغییر برای موتور جستجوی AI و اعتبارسنجی قانونی حرکات (بدون تولید زباله حافظه).
     */
    internal class FastBoard {
        val board = IntArray(64)
        var whiteToMove: Boolean = true
        var wkFile: Int = -1 // -1 means no right
        var wqFile: Int = -1
        var bkFile: Int = -1
        var bqFile: Int = -1
        var epSquare: Int = -1
        var halfMoveClock: Int = 0
        var whiteKingSq: Int = 4
        var blackKingSq: Int = 60
        var zobristHash: Long = 0L

        class Undo {
            var move: Int = 0
            var capturedCode: Int = 0
            var prevWk: Int = -1
            var prevWq: Int = -1
            var prevBk: Int = -1
            var prevBq: Int = -1
            var prevEp: Int = -1
            var prevHalf: Int = 0
            var prevHash: Long = 0L
            var prevWhiteKingSq: Int = 0
            var prevBlackKingSq: Int = 0
        }

        private val undoPool = Array(128) { Undo() }
        private var undoSp = 0

        fun recomputeHash(): Long {
            var h = 0L
            for (sq in 0..63) {
                val p = board[sq]
                if (p != EMPTY) {
                    h = h xor Zobrist.pieceSquare[p * 64 + sq]
                }
            }
            if (!whiteToMove) h = h xor Zobrist.sideToMove
            h = h xor Zobrist.whiteKingRookFile[if (wkFile in 0..7) wkFile else 8]
            h = h xor Zobrist.whiteQueenRookFile[if (wqFile in 0..7) wqFile else 8]
            h = h xor Zobrist.blackKingRookFile[if (bkFile in 0..7) bkFile else 8]
            h = h xor Zobrist.blackQueenRookFile[if (bqFile in 0..7) bqFile else 8]
            val epFileKey = if (epSquare in 0..63 && hasEnPassantCapturer(epSquare, whiteToMove)) {
                ChessSquare.file(epSquare)
            } else {
                8
            }
            h = h xor Zobrist.enPassantFile[epFileKey]
            zobristHash = h
            return h
        }

        private fun hasEnPassantCapturer(epSq: Int, whiteMover: Boolean): Boolean {
            val epFile = ChessSquare.file(epSq)
            val pawnRank = if (whiteMover) 4 else 3
            val pawnCode = if (whiteMover) W_PAWN else B_PAWN
            if (epFile > 0 && board[ChessSquare.of(epFile - 1, pawnRank)] == pawnCode) return true
            if (epFile < 7 && board[ChessSquare.of(epFile + 1, pawnRank)] == pawnCode) return true
            return false
        }

        fun isKingAttacked(white: Boolean): Boolean {
            val ksq = if (white) whiteKingSq else blackKingSq
            if (ksq !in 0..63) return false
            return isSquareAttacked(ksq, !white)
        }

        fun isSquareAttacked(sq: Int, byWhite: Boolean): Boolean {
            val f = sq and 7
            val r = sq ushr 3

            // Pawns
            val pawnCode = if (byWhite) W_PAWN else B_PAWN
            val pawnRank = if (byWhite) r - 1 else r + 1
            if (pawnRank in 0..7) {
                if (f > 0 && board[pawnRank * 8 + (f - 1)] == pawnCode) return true
                if (f < 7 && board[pawnRank * 8 + (f + 1)] == pawnCode) return true
            }

            // Knights
            val knightCode = if (byWhite) W_KNIGHT else B_KNIGHT
            for (d in KNIGHT_DIRS) {
                val nf = f + d[0]
                val nr = r + d[1]
                if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == knightCode) return true
            }

            // King
            val kingCode = if (byWhite) W_KING else B_KING
            for (d in KING_DIRS) {
                val nf = f + d[0]
                val nr = r + d[1]
                if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == kingCode) return true
            }

            // Bishops / Queens (diagonals)
            val bishopCode = if (byWhite) W_BISHOP else B_BISHOP
            val queenCode = if (byWhite) W_QUEEN else B_QUEEN
            for (d in BISHOP_DIRS) {
                var nf = f + d[0]
                var nr = r + d[1]
                while (nf in 0..7 && nr in 0..7) {
                    val p = board[nr * 8 + nf]
                    if (p != EMPTY) {
                        if (p == bishopCode || p == queenCode) return true
                        break
                    }
                    nf += d[0]
                    nr += d[1]
                }
            }

            // Rooks / Queens (orthogonals)
            val rookCode = if (byWhite) W_ROOK else B_ROOK
            for (d in ROOK_DIRS) {
                var nf = f + d[0]
                var nr = r + d[1]
                while (nf in 0..7 && nr in 0..7) {
                    val p = board[nr * 8 + nf]
                    if (p != EMPTY) {
                        if (p == rookCode || p == queenCode) return true
                        break
                    }
                    nf += d[0]
                    nr += d[1]
                }
            }

            return false
        }

        fun makeMove(move: Int): Undo {
            val undo = undoPool[undoSp++]
            val from = moveFrom(move)
            val to = moveTo(move)
            val promo = movePromo(move)
            val isEp = moveIsEp(move)
            val isCk = moveIsCastleK(move)
            val isCq = moveIsCastleQ(move)
            val rfFile = moveRookFromFile(move)

            undo.move = move
            undo.prevWk = wkFile
            undo.prevWq = wqFile
            undo.prevBk = bkFile
            undo.prevBq = bqFile
            undo.prevEp = epSquare
            undo.prevHalf = halfMoveClock
            undo.prevHash = zobristHash
            undo.prevWhiteKingSq = whiteKingSq
            undo.prevBlackKingSq = blackKingSq

            val mover = board[from]
            val movingWhite = whiteToMove
            val moverType = mover and 7

            if (isCk || isCq) {
                val rank = if (movingWhite) 0 else 7
                val rFrom = rank * 8 + rfFile
                val kTo = rank * 8 + (if (isCk) 6 else 2)
                val rTo = rank * 8 + (if (isCk) 5 else 3)
                undo.capturedCode = EMPTY
                board[from] = EMPTY
                board[rFrom] = EMPTY
                board[kTo] = mover
                board[rTo] = if (movingWhite) W_ROOK else B_ROOK
                if (movingWhite) {
                    whiteKingSq = kTo
                    wkFile = -1; wqFile = -1
                } else {
                    blackKingSq = kTo
                    bkFile = -1; bqFile = -1
                }
                epSquare = -1
                halfMoveClock++
            } else {
                var captured = board[to]
                board[from] = EMPTY
                if (isEp) {
                    val capSq = (from and 0x38) + (to and 7)
                    captured = board[capSq]
                    board[capSq] = EMPTY
                }
                undo.capturedCode = captured

                val placed = if (promo != 0) {
                    if (movingWhite) promo else (promo or 8)
                } else {
                    mover
                }
                board[to] = placed

                if (moverType == 6) {
                    if (movingWhite) {
                        whiteKingSq = to
                        wkFile = -1; wqFile = -1
                    } else {
                        blackKingSq = to
                        bkFile = -1; bqFile = -1
                    }
                } else if (moverType == 4) {
                    val fr = from ushr 3
                    val ff = from and 7
                    if (movingWhite && fr == 0) {
                        if (ff == wkFile) wkFile = -1
                        if (ff == wqFile) wqFile = -1
                    } else if (!movingWhite && fr == 7) {
                        if (ff == bkFile) bkFile = -1
                        if (ff == bqFile) bqFile = -1
                    }
                }

                // Rook captured on starting rank
                val tr = to ushr 3
                val tf = to and 7
                if (tr == 0) {
                    if (tf == wkFile) wkFile = -1
                    if (tf == wqFile) wqFile = -1
                } else if (tr == 7) {
                    if (tf == bkFile) bkFile = -1
                    if (tf == bqFile) bqFile = -1
                }

                epSquare = if (moverType == 1 && abs((to ushr 3) - (from ushr 3)) == 2) {
                    (((from ushr 3) + (to ushr 3)) / 2) * 8 + (from and 7)
                } else {
                    -1
                }

                halfMoveClock = if (moverType == 1 || captured != EMPTY) 0 else halfMoveClock + 1
            }

            whiteToMove = !whiteToMove
            recomputeHash()
            return undo
        }

        fun unmakeMove(undo: Undo) {
            val move = undo.move
            val from = moveFrom(move)
            val to = moveTo(move)
            val isEp = moveIsEp(move)
            val isCk = moveIsCastleK(move)
            val isCq = moveIsCastleQ(move)
            val rfFile = moveRookFromFile(move)

            whiteToMove = !whiteToMove
            val movingWhite = whiteToMove

            if (isCk || isCq) {
                val rank = if (movingWhite) 0 else 7
                val rFrom = rank * 8 + rfFile
                val kTo = rank * 8 + (if (isCk) 6 else 2)
                val rTo = rank * 8 + (if (isCk) 5 else 3)
                board[kTo] = EMPTY
                board[rTo] = EMPTY
                board[from] = if (movingWhite) W_KING else B_KING
                board[rFrom] = if (movingWhite) W_ROOK else B_ROOK
            } else {
                val placed = board[to]
                val restoredMover = if (movePromo(move) != 0) {
                    if (movingWhite) W_PAWN else B_PAWN
                } else {
                    placed
                }
                board[from] = restoredMover
                if (isEp) {
                    board[to] = EMPTY
                    val capSq = (from and 0x38) + (to and 7)
                    board[capSq] = undo.capturedCode
                } else {
                    board[to] = undo.capturedCode
                }
            }

            wkFile = undo.prevWk
            wqFile = undo.prevWq
            bkFile = undo.prevBk
            bqFile = undo.prevBq
            epSquare = undo.prevEp
            halfMoveClock = undo.prevHalf
            zobristHash = undo.prevHash
            whiteKingSq = undo.prevWhiteKingSq
            blackKingSq = undo.prevBlackKingSq
            undoSp--
        }

        fun generatePseudoLegalMoves(out: IntArray, capturesOnly: Boolean = false): Int {
            var count = 0
            val wtm = whiteToMove
            val dir = if (wtm) 1 else -1
            val startRank = if (wtm) 1 else 6
            val promoRank = if (wtm) 7 else 0

            for (sq in 0..63) {
                val p = board[sq]
                if (p == EMPTY || !isSideCode(p, wtm)) continue
                val type = p and 7
                val f = sq and 7
                val r = sq ushr 3

                when (type) {
                    1 -> { // Pawn
                        val nr = r + dir
                        if (nr in 0..7) {
                            val oneSq = nr * 8 + f
                            if (board[oneSq] == EMPTY) {
                                if (nr == promoRank) {
                                    out[count++] = packMove(sq, oneSq, 5)
                                    if (!capturesOnly) {
                                        out[count++] = packMove(sq, oneSq, 4)
                                        out[count++] = packMove(sq, oneSq, 3)
                                        out[count++] = packMove(sq, oneSq, 2)
                                    }
                                } else if (!capturesOnly) {
                                    out[count++] = packMove(sq, oneSq)
                                    if (r == startRank) {
                                        val twoSq = (r + dir * 2) * 8 + f
                                        if (board[twoSq] == EMPTY) {
                                            out[count++] = packMove(sq, twoSq)
                                        }
                                    }
                                }
                            }
                            // Captures
                            for (df in intArrayOf(-1, 1)) {
                                val nf = f + df
                                if (nf !in 0..7) continue
                                val capSq = nr * 8 + nf
                                val target = board[capSq]
                                if (target != EMPTY && !isSideCode(target, wtm)) {
                                    val capType = target and 7
                                    if (nr == promoRank) {
                                        out[count++] = packMove(sq, capSq, 5, 0, 0, capType)
                                        out[count++] = packMove(sq, capSq, 4, 0, 0, capType)
                                        out[count++] = packMove(sq, capSq, 3, 0, 0, capType)
                                        out[count++] = packMove(sq, capSq, 2, 0, 0, capType)
                                    } else {
                                        out[count++] = packMove(sq, capSq, 0, 0, 0, capType)
                                    }
                                } else if (capSq == epSquare) {
                                    out[count++] = packMove(sq, capSq, 0, FLAG_EP, 0, 1)
                                }
                            }
                        }
                    }
                    2 -> { // Knight
                        for (d in KNIGHT_DIRS) {
                            val nf = f + d[0]
                            val nr = r + d[1]
                            if (nf !in 0..7 || nr !in 0..7) continue
                            val to = nr * 8 + nf
                            val target = board[to]
                            if (target == EMPTY) {
                                if (!capturesOnly) out[count++] = packMove(sq, to)
                            } else if (!isSideCode(target, wtm)) {
                                out[count++] = packMove(sq, to, 0, 0, 0, target and 7)
                            }
                        }
                    }
                    3, 4, 5 -> { // Sliding pieces
                        val dirs = when (type) {
                            3 -> BISHOP_DIRS
                            4 -> ROOK_DIRS
                            else -> KING_DIRS
                        }
                        for (d in dirs) {
                            var nf = f + d[0]
                            var nr = r + d[1]
                            while (nf in 0..7 && nr in 0..7) {
                                val to = nr * 8 + nf
                                val target = board[to]
                                if (target == EMPTY) {
                                    if (!capturesOnly) out[count++] = packMove(sq, to)
                                } else {
                                    if (!isSideCode(target, wtm)) {
                                        out[count++] = packMove(sq, to, 0, 0, 0, target and 7)
                                    }
                                    break
                                }
                                nf += d[0]
                                nr += d[1]
                            }
                        }
                    }
                    6 -> { // King + Castling
                        for (d in KING_DIRS) {
                            val nf = f + d[0]
                            val nr = r + d[1]
                            if (nf !in 0..7 || nr !in 0..7) continue
                            val to = nr * 8 + nf
                            val target = board[to]
                            if (target == EMPTY) {
                                if (!capturesOnly) out[count++] = packMove(sq, to)
                            } else if (!isSideCode(target, wtm)) {
                                out[count++] = packMove(sq, to, 0, 0, 0, target and 7)
                            }
                        }
                        if (!capturesOnly) {
                            val rank = if (wtm) 0 else 7
                            if (r == rank) {
                                val krFile = if (wtm) wkFile else bkFile
                                val qrFile = if (wtm) wqFile else bqFile
                                if (krFile in 0..7 && canCastle(wtm, sq, rank * 8 + krFile, true)) {
                                    out[count++] = packMove(sq, rank * 8 + 6, 0, FLAG_CK, krFile, 0)
                                }
                                if (qrFile in 0..7 && canCastle(wtm, sq, rank * 8 + qrFile, false)) {
                                    out[count++] = packMove(sq, rank * 8 + 2, 0, FLAG_CQ, qrFile, 0)
                                }
                            }
                        }
                    }
                }
            }
            return count
        }

        private fun canCastle(wtm: Boolean, kingFrom: Int, rookFrom: Int, kingside: Boolean): Boolean {
            val rank = if (wtm) 0 else 7
            val expectedRook = if (wtm) W_ROOK else B_ROOK
            if (board[rookFrom] != expectedRook) return false
            val kingTo = rank * 8 + if (kingside) 6 else 2
            val rookTo = rank * 8 + if (kingside) 5 else 3

            // King must not be in check, nor pass through / land on attacked square
            val kMin = min(kingFrom, kingTo)
            val kMax = max(kingFrom, kingTo)
            for (sq in kMin..kMax) {
                if (sq != kingFrom && sq != rookFrom && board[sq] != EMPTY) return false
                if (isSquareAttacked(sq, !wtm)) return false
            }

            // All squares along rook's travel path must be empty (except kingFrom / rookFrom)
            val rMin = min(rookFrom, rookTo)
            val rMax = max(rookFrom, rookTo)
            for (sq in rMin..rMax) {
                if (sq != kingFrom && sq != rookFrom && board[sq] != EMPTY) return false
            }
            return true
        }

        fun generateLegalMoves(out: IntArray, capturesOnly: Boolean = false): Int {
            val pseudo = IntArray(256)
            val pCount = generatePseudoLegalMoves(pseudo, capturesOnly)
            val movingWhite = whiteToMove
            var legalCount = 0
            for (i in 0 until pCount) {
                val m = pseudo[i]
                val undo = makeMove(m)
                val illegal = isKingAttacked(movingWhite)
                unmakeMove(undo)
                if (!illegal) {
                    out[legalCount++] = m
                }
            }
            return legalCount
        }

        fun unpackMove(m: Int): ChessMove {
            val from = moveFrom(m)
            val to = moveTo(m)
            val promoCode = movePromo(m)
            val promo = when (promoCode) {
                2 -> ChessPieceType.KNIGHT
                3 -> ChessPieceType.BISHOP
                4 -> ChessPieceType.ROOK
                5 -> ChessPieceType.QUEEN
                else -> null
            }
            val mover = board[from]
            val movedColor = if (isWhiteCode(mover)) ChessColor.WHITE else ChessColor.BLACK
            val movedType = unpackType(mover) ?: ChessPieceType.PAWN
            val isEp = moveIsEp(m)
            val isCk = moveIsCastleK(m)
            val isCq = moveIsCastleQ(m)
            val capCode = if (isEp) 1 else (board[to] and 7)
            val capType = if (isCk || isCq || capCode == 0) null else unpackType(capCode)
            val rank = ChessSquare.rank(from)
            val rf = if (isCk || isCq) ChessSquare.of(moveRookFromFile(m), rank) else ChessSquare.NONE
            val rt = when {
                isCk -> ChessSquare.of(5, rank)
                isCq -> ChessSquare.of(3, rank)
                else -> ChessSquare.NONE
            }
            return ChessMove(
                from = from,
                to = to,
                promotion = promo,
                movedPiece = movedType,
                movedColor = movedColor,
                capturedPiece = capType,
                isCastleKingside = isCk,
                isCastleQueenside = isCq,
                isEnPassant = isEp,
                castleRookFrom = rf,
                castleRookTo = rt
            )
        }

        companion object {
            fun from(state: ChessBoardState): FastBoard {
                val fb = FastBoard()
                for (sq in 0..63) {
                    val p = state.squares[sq]
                    if (p != null) {
                        val code = packPiece(p.color, p.type)
                        fb.board[sq] = code
                        if (code == W_KING) fb.whiteKingSq = sq
                        if (code == B_KING) fb.blackKingSq = sq
                    }
                }
                fb.whiteToMove = state.sideToMove == ChessColor.WHITE
                fb.wkFile = state.castlingRights.whiteKingRookFile ?: -1
                fb.wqFile = state.castlingRights.whiteQueenRookFile ?: -1
                fb.bkFile = state.castlingRights.blackKingRookFile ?: -1
                fb.bqFile = state.castlingRights.blackQueenRookFile ?: -1
                fb.epSquare = state.enPassantSquare
                fb.halfMoveClock = state.halfMoveClock
                fb.recomputeHash()
                return fb
            }
        }
    }
}
