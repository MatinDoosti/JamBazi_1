package com.example.game.daberna

import kotlin.random.Random

/**
 * مولد قطعی و اصیل کارت‌های دبرنای ایرانی.
 *
 * قوانین سخت‌گیرانه کارت ۳×۹ (۹۰ مهره‌ای):
 * - ستون ۰: ۱ تا ۹ | ستون ۱: ۱۰ تا ۱۹ | ... | ستون ۷: ۷۰ تا ۷۹ | ستون ۸: ۸۰ تا ۹۰
 * - دقیقاً ۵ عدد در هر ردیف (جمعاً ۱۵ عدد یکتا و ۴ خانه خالی در هر ردیف)
 * - هر ستون بین ۱ تا ۳ عدد دارد (هیچ ستونی کاملاً خالی نیست!)
 * - اعداد هر ستون از بالا به پایین کاملاً صعودی مرتب شده‌اند.
 *
 * قوانین کارت ۳×۶ (دبرنای سریع ۶۰ مهره‌ای):
 * - ستون ۰: ۱ تا ۱۰ | ستون ۱: ۱۱ تا ۲۰ | ... | ستون ۵: ۵۱ تا ۶۰
 * - دقیقاً ۴ عدد در هر ردیف (جمعاً ۱۲ عدد یکتا و ۲ خانه خالی در هر ردیف)
 * - هر ستون بین ۱ تا ۳ عدد دارد و اعداد آن از بالا به پایین صعودی هستند.
 */
object DabernaCardGenerator {

    fun columnRange(variant: DabernaVariant, col: Int): IntRange = when (variant) {
        DabernaVariant.CLASSIC_90, DabernaVariant.MULTI_CARD_90 -> when (col) {
            0 -> 1..9
            8 -> 80..90
            in 1..7 -> (col * 10)..(col * 10 + 9)
            else -> error("Invalid 90-ball column index: $col")
        }
        DabernaVariant.FAST_60 -> {
            require(col in 0..5) { "Invalid 60-ball column index: $col" }
            (col * 10 + 1)..(col * 10 + 10)
        }
    }

    /**
     * تولید یک کارت دبرنا با تضمین ریاضی صحت تمام قواعد.
     */
    fun generateCard(
        variant: DabernaVariant = DabernaVariant.CLASSIC_90,
        cardIndex: Int = 0,
        rng: Random = Random.Default
    ): DabernaCard {
        val rows = variant.rows
        val cols = variant.cols
        val numbersPerRow = variant.numbersPerRow
        val totalNumbers = rows * numbersPerRow

        // با تکرار بسیار محدود، تضمین ۱۰۰٪ ماتریس معتبر
        repeat(200) {
            val colCounts = buildValidColumnCounts(cols, rows, totalNumbers, rng)
            val matrix = assignRowOccupancy(rows, cols, numbersPerRow, colCounts, rng)
            if (matrix != null) {
                val filledCells = Array(rows) { arrayOfNulls<Int>(cols) }
                for (c in 0 until cols) {
                    val range = columnRange(variant, c)
                    val targetRows = (0 until rows).filter { r -> matrix[r][c] }
                    val picked = range.toList().shuffled(rng).take(targetRows.size).sorted()
                    targetRows.forEachIndexed { idx, r ->
                        filledCells[r][c] = picked[idx]
                    }
                }
                val card = DabernaCard(
                    cardIndex = cardIndex,
                    rows = rows,
                    cols = cols,
                    cells = filledCells.map { it.toList() }
                )
                if (isValidCard(card, variant)) {
                    return card
                }
            }
        }
        error("Failed to generate a valid Daberna card for variant=$variant")
    }

    /**
     * تولید لیستی از کارت‌های کاملاً یکتا برای بازیکنان یک مسابقه با بذر قطعی.
     */
    fun generateUniqueCards(
        variant: DabernaVariant,
        count: Int,
        seed: Long
    ): List<DabernaCard> {
        val rng = Random(seed)
        val seenSignatures = HashSet<String>(count * 2)
        val result = ArrayList<DabernaCard>(count)
        var attempts = 0
        while (result.size < count && attempts < count * 50 + 500) {
            attempts++
            val candidate = generateCard(variant = variant, cardIndex = result.size, rng = rng)
            if (seenSignatures.add(candidate.canonicalSignature)) {
                result += candidate
            }
        }
        check(result.size == count) {
            "Could not generate $count unique cards for variant=$variant"
        }
        return result
    }

    /**
     * اعتبارسنجی کامل یک کارت دبرنا بر اساس تمام قوانین رسمی.
     */
    fun isValidCard(card: DabernaCard, variant: DabernaVariant): Boolean {
        if (card.rows != variant.rows || card.cols != variant.cols) return false
        if (card.cells.size != variant.rows) return false
        if (card.cells.any { it.size != variant.cols }) return false

        val seenNumbers = HashSet<Int>()
        for (r in 0 until card.rows) {
            val rowNums = card.cells[r].filterNotNull()
            if (rowNums.size != variant.numbersPerRow) return false
            for (num in rowNums) {
                if (!seenNumbers.add(num)) return false
            }
        }
        if (seenNumbers.size != variant.numbersPerCard) return false

        for (c in 0 until card.cols) {
            val range = columnRange(variant, c)
            val colNums = (0 until card.rows).mapNotNull { r -> card.cells[r][c] }
            if (colNums.isEmpty() || colNums.size > card.rows) return false
            if (colNums.any { it !in range }) return false
            for (i in 1 until colNums.size) {
                if (colNums[i] <= colNums[i - 1]) return false
            }
        }
        return true
    }

    private fun buildValidColumnCounts(
        cols: Int,
        maxPerCol: Int,
        totalNumbers: Int,
        rng: Random
    ): IntArray {
        val counts = IntArray(cols) { 1 }
        var remaining = totalNumbers - cols
        while (remaining > 0) {
            val eligible = (0 until cols).filter { counts[it] < maxPerCol }
            val chosen = eligible[rng.nextInt(eligible.size)]
            counts[chosen]++
            remaining--
        }
        return counts
    }

    private fun assignRowOccupancy(
        rows: Int,
        cols: Int,
        numbersPerRow: Int,
        colCounts: IntArray,
        rng: Random
    ): Array<BooleanArray>? {
        val matrix = Array(rows) { BooleanArray(cols) }
        val rowRemaining = IntArray(rows) { numbersPerRow }

        // مرتب‌سازی نزولی ستون‌ها بر اساس تعداد (اول ستون‌های ۳تایی، سپس ۲تایی، سپس ۱تایی)
        val orderedCols = (0 until cols).shuffled(rng).sortedByDescending { colCounts[it] }
        for (c in orderedCols) {
            val need = colCounts[c]
            val candidateRows = (0 until rows)
                .filter { rowRemaining[it] > 0 }
                .shuffled(rng)
                .sortedByDescending { rowRemaining[it] }
            if (candidateRows.size < need) return null
            for (i in 0 until need) {
                val r = candidateRows[i]
                matrix[r][c] = true
                rowRemaining[r]--
            }
        }

        if (rowRemaining.any { it != 0 }) return null
        return matrix
    }
}
