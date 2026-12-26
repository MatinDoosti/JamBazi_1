package com.example.game.chess

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object ChessConstants {
    const val GAME_ID: String = "chess"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 2
    const val BOARD_SQUARES: Int = 64
    const val FILES: Int = 8
    const val RANKS: Int = 8

    const val KEY_VARIANT: String = "ch_variant"
    const val KEY_WHITE_SEAT: String = "ch_white_seat"
    const val KEY_AUTO_ROTATE: String = "ch_auto_rotate"
    const val KEY_BOARD_PALETTE: String = "ch_board_palette"

    const val MAX_UNDO_STACK: Int = 200
}

/**
 * چهار گونه قابل انتخاب بازی شطرنج.
 */
enum class ChessVariant(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val initialTimeMs: Long,
    val incrementMs: Long,
    val isChess960: Boolean
) {
    CLASSIC(
        wireCode = "CLASSIC",
        titleFa = "کلاسیک",
        titleEn = "Classic",
        subtitleFa = "بدون محدودیت زمان",
        initialTimeMs = 0L,
        incrementMs = 0L,
        isChess960 = false
    ),
    BLITZ_3_2(
        wireCode = "BLITZ_3_2",
        titleFa = "بلیتس سریع",
        titleEn = "Blitz 3+2",
        subtitleFa = "۳ دقیقه + ۲ ثانیه پاداش",
        initialTimeMs = 180_000L,
        incrementMs = 2_000L,
        isChess960 = false
    ),
    RAPID_10_0(
        wireCode = "RAPID_10_0",
        titleFa = "رپید",
        titleEn = "Rapid 10+0",
        subtitleFa = "۱۰ دقیقه",
        initialTimeMs = 600_000L,
        incrementMs = 0L,
        isChess960 = false
    ),
    CHESS960(
        wireCode = "CHESS960",
        titleFa = "شطرنج ۹۶۰ / فیشر",
        titleEn = "Chess960",
        subtitleFa = "چیدمان تصادفی قانونی ردیف اول",
        initialTimeMs = 0L,
        incrementMs = 0L,
        isChess960 = true
    );

    val hasClock: Boolean get() = initialTimeMs > 0L

    companion object {
        fun fromWireCode(raw: String?): ChessVariant =
            entries.firstOrNull { it.wireCode.equals(raw?.trim(), ignoreCase = true) } ?: CLASSIC
    }
}

/**
 * انتخاب رنگ بازیکن اول / انسان در حالت تک‌نفره.
 */
enum class ChessColorPreference(
    val wireCode: String,
    val labelFa: String,
    val labelEn: String
) {
    WHITE("WHITE", "سفید", "White"),
    BLACK("BLACK", "سیاه", "Black"),
    RANDOM("RANDOM", "تصادفی", "Random");

    companion object {
        fun fromWireCode(raw: String?): ChessColorPreference =
            entries.firstOrNull { it.wireCode.equals(raw?.trim(), ignoreCase = true) } ?: WHITE
    }
}

/**
 * سه پالت رنگی تخته شطرنج در تنظیمات سریع داخل بازی.
 */
enum class ChessBoardPalette(
    val wireCode: String,
    val titleFa: String,
    val titleEn: String,
    val lightSquareHex: Long,
    val darkSquareHex: Long,
    val frameOuterHex: Long,
    val frameInnerHex: Long,
    val coordTintHex: Long
) {
    WALNUT_CLASSIC(
        wireCode = "WALNUT",
        titleFa = "چوب گردویی کلاسیک",
        titleEn = "Classic Walnut",
        lightSquareHex = 0xFFEEDAB7L,
        darkSquareHex = 0xFF9C6640L,
        frameOuterHex = 0xFF3E1F11L,
        frameInnerHex = 0xFF5A2E1AL,
        coordTintHex = 0xFFF3D5A5L
    ),
    ROYAL_MARBLE(
        wireCode = "MARBLE",
        titleFa = "مرمر سلطنتی",
        titleEn = "Royal Marble",
        lightSquareHex = 0xFFF2F0ECL,
        darkSquareHex = 0xFF5E7185L,
        frameOuterHex = 0xFF232B36L,
        frameInnerHex = 0xFF394452L,
        coordTintHex = 0xFFDDE5EEL
    ),
    TOURNAMENT_EMERALD(
        wireCode = "EMERALD",
        titleFa = "زمرد تورنمنت",
        titleEn = "Tournament Emerald",
        lightSquareHex = 0xFFEEEED4L,
        darkSquareHex = 0xFF4F8254L,
        frameOuterHex = 0xFF1A3122L,
        frameInnerHex = 0xFF294A35L,
        coordTintHex = 0xFFDCEFD8L
    );

    companion object {
        fun fromWireCode(raw: String?): ChessBoardPalette =
            entries.firstOrNull { it.wireCode.equals(raw?.trim(), ignoreCase = true) } ?: WALNUT_CLASSIC
    }
}

enum class ChessColor(
    val labelFa: String,
    val labelEn: String
) {
    WHITE("سفید", "White"),
    BLACK("سیاه", "Black");

    fun opposite(): ChessColor = if (this == WHITE) BLACK else WHITE
}

enum class ChessPieceType(
    val materialValue: Int,
    val fenCharUpper: Char,
    val sanLetter: String,
    val titleFa: String,
    val titleEn: String,
    val shortFa: String
) {
    PAWN(1, 'P', "", "سرباز", "Pawn", "س"),
    KNIGHT(3, 'N', "N", "اسب", "Knight", "ا"),
    BISHOP(3, 'B', "B", "فیل", "Bishop", "ف"),
    ROOK(5, 'R', "R", "رخ", "Rook", "ر"),
    QUEEN(9, 'Q', "Q", "وزیر", "Queen", "و"),
    KING(0, 'K', "K", "شاه", "King", "ش");

    companion object {
        val PROMOTION_CHOICES: List<ChessPieceType> = listOf(QUEEN, ROOK, BISHOP, KNIGHT)
    }
}

data class ChessPiece(
    val color: ChessColor,
    val type: ChessPieceType
) {
    val fenChar: Char
        get() = if (color == ChessColor.WHITE) type.fenCharUpper else type.fenCharUpper.lowercaseChar()
}

object ChessSquare {
    const val NONE: Int = -1

    fun of(file: Int, rank: Int): Int = rank * 8 + file
    fun file(square: Int): Int = square and 7
    fun rank(square: Int): Int = square ushr 3
    fun isValid(square: Int): Boolean = square in 0..63
    fun isLightSquare(square: Int): Boolean = ((file(square) + rank(square)) and 1) == 1

    fun fileChar(file: Int): Char = ('a'.code + file).toChar()
    fun rankChar(rank: Int): Char = ('1'.code + rank).toChar()
    fun rankFa(rank: Int): String = PersianDigits.format(rank + 1)

    fun toAlgebraic(square: Int): String =
        if (!isValid(square)) "-" else "${fileChar(file(square))}${rankChar(rank(square))}"

    fun fromAlgebraic(coord: String): Int {
        if (coord.length != 2) return NONE
        val file = coord[0].lowercaseChar() - 'a'
        val rank = coord[1] - '1'
        return if (file in 0..7 && rank in 0..7) of(file, rank) else NONE
    }
}

/**
 * حقوق قلعه‌رفتن سازگار با شطرنج کلاسیک و شطرنج ۹۶۰ (ذخیره ستون دقیق هر رخ).
 */
data class CastlingRights(
    val whiteKingRookFile: Int? = 7,
    val whiteQueenRookFile: Int? = 0,
    val blackKingRookFile: Int? = 7,
    val blackQueenRookFile: Int? = 0
) {
    fun toFenPart(isChess960: Boolean): String {
        val sb = StringBuilder()
        if (whiteKingRookFile != null) sb.append(if (isChess960 && whiteKingRookFile != 7) ('A' + whiteKingRookFile) else 'K')
        if (whiteQueenRookFile != null) sb.append(if (isChess960 && whiteQueenRookFile != 0) ('A' + whiteQueenRookFile) else 'Q')
        if (blackKingRookFile != null) sb.append(if (isChess960 && blackKingRookFile != 7) ('a' + blackKingRookFile) else 'k')
        if (blackQueenRookFile != null) sb.append(if (isChess960 && blackQueenRookFile != 0) ('a' + blackQueenRookFile) else 'q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        val NONE = CastlingRights(null, null, null, null)
    }
}

data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: ChessPieceType? = null,
    val movedPiece: ChessPieceType = ChessPieceType.PAWN,
    val movedColor: ChessColor = ChessColor.WHITE,
    val capturedPiece: ChessPieceType? = null,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val isEnPassant: Boolean = false,
    val castleRookFrom: Int = ChessSquare.NONE,
    val castleRookTo: Int = ChessSquare.NONE,
    val isCheck: Boolean = false,
    val isCheckmate: Boolean = false,
    val san: String = "",
    val notationFa: String = ""
) {
    val isCastle: Boolean get() = isCastleKingside || isCastleQueenside
    val isCapture: Boolean get() = capturedPiece != null || isEnPassant
    val uci: String
        get() = buildString {
            append(ChessSquare.toAlgebraic(from))
            append(ChessSquare.toAlgebraic(to))
            if (promotion != null) append(promotion.fenCharUpper.lowercaseChar())
        }
}

enum class ChessPhase {
    PLAYING,
    MATCH_FINISHED
}

enum class ChessEndReason(
    val titleFa: String,
    val titleEn: String
) {
    CHECKMATE("کیش و مات", "Checkmate"),
    STALEMATE("پات (تساوی)", "Stalemate"),
    FIFTY_MOVE_RULE("تساوی با قانون ۵۰ حرکت", "50-move rule"),
    THREEFOLD_REPETITION("تساوی با تکرار سه‌باره وضعیت", "Threefold repetition"),
    INSUFFICIENT_MATERIAL("تساوی به‌دلیل کمبود مهره", "Insufficient material"),
    RESIGNATION("تسلیم", "Resignation"),
    DRAW_AGREEMENT("تساوی با توافق", "Draw by agreement"),
    TIMEOUT("اتمام زمان", "Timeout"),
    EARLY_TERMINATION("پایان زودهنگام", "Early termination")
}

data class ChessBoardState(
    val squares: List<ChessPiece?>,
    val sideToMove: ChessColor,
    val castlingRights: CastlingRights,
    val enPassantSquare: Int = ChessSquare.NONE,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val zobristHash: Long = 0L,
    val positionHistory: Map<Long, Int> = emptyMap(),
    val moveHistory: List<ChessMove> = emptyList(),
    val capturedByWhite: List<ChessPieceType> = emptyList(),
    val capturedByBlack: List<ChessPieceType> = emptyList(),
    val variant: ChessVariant = ChessVariant.CLASSIC,
    val initialWhiteKingFile: Int = 4,
    val initialBlackKingFile: Int = 4
) {
    fun pieceAt(square: Int): ChessPiece? =
        if (square in 0..63) squares[square] else null

    fun kingSquare(color: ChessColor): Int {
        for (sq in 0..63) {
            val p = squares[sq]
            if (p != null && p.color == color && p.type == ChessPieceType.KING) return sq
        }
        return ChessSquare.NONE
    }

    /**
     * تراز مهره‌ها از دید سفید: مقدار مثبت یعنی برتری سفید، منفی یعنی برتری سیاه.
     */
    val materialBalanceWhiteMinusBlack: Int
        get() {
            var total = 0
            for (p in squares) {
                if (p == null) continue
                total += if (p.color == ChessColor.WHITE) p.type.materialValue else -p.type.materialValue
            }
            return total
        }

    fun materialAdvantageFor(color: ChessColor): Int =
        if (color == ChessColor.WHITE) materialBalanceWhiteMinusBlack else -materialBalanceWhiteMinusBlack

    fun isInCheck(color: ChessColor = sideToMove): Boolean =
        ChessRulesEngine.isColorInCheck(this, color)

    fun toFen(): String = ChessRulesEngine.toFen(this)
}

data class ChessRulesConfig(
    val variant: ChessVariant = ChessVariant.CLASSIC,
    val firstPlayerColor: ChessColorPreference = ChessColorPreference.WHITE,
    val autoRotatePassAndPlay: Boolean = false
) {
    fun validate(playerCount: Int = ChessConstants.MIN_PLAYERS): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount != ChessConstants.MIN_PLAYERS) {
            errors += "بازی «شطرنج» دقیقاً برای ${PersianDigits.format(ChessConstants.MIN_PLAYERS)} بازیکن طراحی شده است."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        ChessConstants.KEY_VARIANT to variant.wireCode,
        ChessConstants.KEY_WHITE_SEAT to firstPlayerColor.wireCode,
        ChessConstants.KEY_AUTO_ROTATE to autoRotatePassAndPlay.toString()
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<ChessRulesConfig> {
            val variantRaw = raw[ChessConstants.KEY_VARIANT]
            if (variantRaw != null && ChessVariant.entries.none { it.wireCode.equals(variantRaw.trim(), ignoreCase = true) }) {
                return Result.failure(IllegalArgumentException("Unknown chess variant: $variantRaw"))
            }
            val colorRaw = raw[ChessConstants.KEY_WHITE_SEAT]
            if (colorRaw != null && ChessColorPreference.entries.none { it.wireCode.equals(colorRaw.trim(), ignoreCase = true) }) {
                return Result.failure(IllegalArgumentException("Unknown chess color preference: $colorRaw"))
            }
            return Result.success(
                ChessRulesConfig(
                    variant = ChessVariant.fromWireCode(variantRaw),
                    firstPlayerColor = ChessColorPreference.fromWireCode(colorRaw),
                    autoRotatePassAndPlay = raw[ChessConstants.KEY_AUTO_ROTATE]?.toBooleanStrictOrNull() ?: false
                )
            )
        }
    }
}

data class ChessMatchState(
    val matchId: String,
    val config: ChessRulesConfig,
    val board: ChessBoardState,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val whitePlayerId: PlayerId,
    val blackPlayerId: PlayerId,
    val phase: ChessPhase = ChessPhase.PLAYING,
    val winnerPlayerId: PlayerId? = null,
    val winnerColor: ChessColor? = null,
    val endReason: ChessEndReason? = null,
    val pendingDrawOfferBy: PlayerId? = null,
    val whiteTimeRemainingMs: Long = config.variant.initialTimeMs,
    val blackTimeRemainingMs: Long = config.variant.initialTimeMs,
    val lastClockUpdateMs: Long = 0L,
    val moveSequenceNumber: Int = 0,
    val lastMove: ChessMove? = null,
    val inCheckColor: ChessColor? = null,
    val lastEventSummaryFa: String = "",
    val lastEventLogicalMs: Long = 0L,
    val standings: List<PlayerMatchStanding> = emptyList()
) {
    val activeColor: ChessColor get() = board.sideToMove
    val activePlayerId: PlayerId
        get() = if (board.sideToMove == ChessColor.WHITE) whitePlayerId else blackPlayerId

    fun colorOf(playerId: PlayerId): ChessColor? = when (playerId) {
        whitePlayerId -> ChessColor.WHITE
        blackPlayerId -> ChessColor.BLACK
        else -> null
    }

    fun playerIdFor(color: ChessColor): PlayerId =
        if (color == ChessColor.WHITE) whitePlayerId else blackPlayerId

    fun timeRemainingFor(color: ChessColor): Long =
        if (color == ChessColor.WHITE) whiteTimeRemainingMs else blackTimeRemainingMs
}
