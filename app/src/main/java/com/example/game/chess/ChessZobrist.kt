package com.example.game.chess

/**
 * ابزار قطعی و خالص Kotlin برای درهم‌سازی **Zobrist** و جدول انتقال محدود (**Transposition Table**)
 * در موتور جستجوی هوش مصنوعی شطرنج.
 *
 * جدول‌های کلید ۶۴ بیتی دقیقاً با [ChessRulesEngine.Zobrist] یکسان‌اند تا هش موقعیت‌ها
 * با تشخیص تکرار سه‌باره و تاریخچه صفحه ۱۰۰٪ سازگار بماند.
 */
object ChessZobrist {

    /** محاسبه قطعی هش ۶۴ بیتی Zobrist برای یک [ChessBoardState]. */
    fun hash(state: ChessBoardState): Long = ChessRulesEngine.computeZobristHash(state)

    /** محاسبه قطعی هش ۶۴ بیتی Zobrist برای [ChessRulesEngine.FastBoard]. */
    internal fun hash(fb: ChessRulesEngine.FastBoard): Long = fb.recomputeHash()
}

/**
 * جدول انتقال محدود و بدون تخصیص شیء (GC-Friendly Flat Arrays) برای Alpha-Beta Negamax.
 * - ظرفیت ثابت توان ۲ (پیش‌فرض `32,768` خانه ≈ ۱ مگابایت حافظه)
 * - جایگزینی بر اساس عمق عمیق‌تر (Depth-Preferred)
 * - نرمال‌سازی امتیاز کیش و مات نسبت به `ply` تا فاصله مات دقیق بماند
 */
internal class ChessTranspositionTable(
    capacityPowerOfTwo: Int = DEFAULT_CAPACITY
) {
    private val size: Int
    private val mask: Int
    private val keys: LongArray
    private val scores: IntArray
    private val depths: IntArray
    private val flags: ByteArray
    private val bestMoves: IntArray

    var hits: Long = 0L
        private set
    var stores: Long = 0L
        private set

    init {
        require(capacityPowerOfTwo > 0 && (capacityPowerOfTwo and (capacityPowerOfTwo - 1)) == 0) {
            "TT capacity must be a positive power of two"
        }
        size = capacityPowerOfTwo
        mask = size - 1
        keys = LongArray(size)
        scores = IntArray(size)
        depths = IntArray(size) { -1 }
        flags = ByteArray(size)
        bestMoves = IntArray(size)
    }

    fun clear() {
        keys.fill(0L)
        scores.fill(0)
        depths.fill(-1)
        flags.fill(FLAG_NONE)
        bestMoves.fill(0)
        hits = 0L
        stores = 0L
    }

    fun probeBestMove(hash: Long): Int {
        val idx = indexOf(hash)
        return if (flags[idx] != FLAG_NONE && keys[idx] == hash) bestMoves[idx] else 0
    }

    /**
     * بررسی وجود ورودی معتبر در جدول انتقال.
     * در صورت وجود برخورد کلید و کافی بودن عمق، امتیاز نرمال‌شده یا برش Alpha-Beta را برمی‌گرداند.
     */
    fun probeScore(hash: Long, depth: Int, alpha: Int, beta: Int, ply: Int, outBestMove: IntArray): Int {
        val idx = indexOf(hash)
        val flag = flags[idx]
        if (flag == FLAG_NONE || keys[idx] != hash) {
            outBestMove[0] = 0
            return NO_HIT
        }
        outBestMove[0] = bestMoves[idx]
        if (depths[idx] < depth) {
            return NO_HIT
        }
        val score = fromTtScore(scores[idx], ply)
        val cut = when (flag) {
            FLAG_EXACT -> true
            FLAG_LOWER -> score >= beta
            FLAG_UPPER -> score <= alpha
            else -> false
        }
        if (cut) {
            hits++
            return score
        }
        return NO_HIT
    }

    fun store(hash: Long, depth: Int, score: Int, flag: Byte, bestMove: Int, ply: Int) {
        val idx = indexOf(hash)
        val existingFlag = flags[idx]
        val shouldReplace = existingFlag == FLAG_NONE ||
            keys[idx] != hash ||
            depth >= depths[idx] ||
            (flag == FLAG_EXACT && existingFlag != FLAG_EXACT)
        if (!shouldReplace) return

        keys[idx] = hash
        depths[idx] = depth
        scores[idx] = toTtScore(score, ply)
        flags[idx] = flag
        if (bestMove != 0) {
            bestMoves[idx] = bestMove
        } else if (existingFlag == FLAG_NONE || keys[idx] != hash) {
            bestMoves[idx] = 0
        }
        stores++
    }

    private fun indexOf(hash: Long): Int = ((hash xor (hash ushr 32)).toInt()) and mask

    private fun toTtScore(score: Int, ply: Int): Int = when {
        score > MATE_THRESHOLD -> score + ply
        score < -MATE_THRESHOLD -> score - ply
        else -> score
    }

    private fun fromTtScore(score: Int, ply: Int): Int = when {
        score > MATE_THRESHOLD -> score - ply
        score < -MATE_THRESHOLD -> score + ply
        else -> score
    }

    companion object {
        const val DEFAULT_CAPACITY: Int = 1 shl 15 // 32,768 entries (~1 MB)
        const val NO_HIT: Int = Int.MIN_VALUE
        const val FLAG_NONE: Byte = 0
        const val FLAG_EXACT: Byte = 1
        const val FLAG_LOWER: Byte = 2
        const val FLAG_UPPER: Byte = 3
        private const val MATE_THRESHOLD: Int = 90_000
    }
}
