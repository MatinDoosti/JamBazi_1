package com.example.game.daberna

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DabernaCardGeneratorTest {

    @Test
    fun generates100ValidClassic90Cards() {
        val rng = Random(2026090L)
        repeat(100) { idx ->
            val card = DabernaCardGenerator.generateCard(
                variant = DabernaVariant.CLASSIC_90,
                cardIndex = idx,
                rng = rng
            )
            assertEquals(3, card.rows)
            assertEquals(9, card.cols)
            assertEquals(15, card.allNumbers.size)
            assertTrue(
                "Card #$idx failed strict Iranian 3x9 validation: $card",
                DabernaCardGenerator.isValidCard(card, DabernaVariant.CLASSIC_90)
            )
            // Verify exact 5 numbers & 4 blanks per row
            for (r in 0 until 3) {
                assertEquals(5, card.cells[r].count { it != null })
                assertEquals(4, card.cells[r].count { it == null })
            }
            // Verify column decade ranges & strictly ascending order
            val expectedRanges = listOf(
                1..9, 10..19, 20..29, 30..39, 40..49, 50..59, 60..69, 70..79, 80..90
            )
            for (c in 0 until 9) {
                val colNums = (0 until 3).mapNotNull { r -> card.valueAt(r, c) }
                assertTrue("Column $c must contain 1..3 numbers", colNums.size in 1..3)
                assertTrue("Column $c out of range ${expectedRanges[c]}: $colNums", colNums.all { it in expectedRanges[c] })
                assertEquals("Column $c must be strictly ascending", colNums.sorted(), colNums)
            }
        }
    }

    @Test
    fun generates100ValidFast60Cards() {
        val rng = Random(2026060L)
        repeat(100) { idx ->
            val card = DabernaCardGenerator.generateCard(
                variant = DabernaVariant.FAST_60,
                cardIndex = idx,
                rng = rng
            )
            assertEquals(3, card.rows)
            assertEquals(6, card.cols)
            assertEquals(12, card.allNumbers.size)
            assertTrue(
                "Fast-60 Card #$idx failed validation: $card",
                DabernaCardGenerator.isValidCard(card, DabernaVariant.FAST_60)
            )
            for (r in 0 until 3) {
                assertEquals(4, card.cells[r].count { it != null })
                assertEquals(2, card.cells[r].count { it == null })
            }
        }
    }

    @Test
    fun generateUniqueCardsProducesDistinctSignaturesDeterministically() {
        val cardsA = DabernaCardGenerator.generateUniqueCards(DabernaVariant.MULTI_CARD_90, count = 18, seed = 42L)
        val cardsB = DabernaCardGenerator.generateUniqueCards(DabernaVariant.MULTI_CARD_90, count = 18, seed = 42L)
        assertEquals(18, cardsA.size)
        assertEquals(18, cardsA.map { it.canonicalSignature }.toSet().size)
        assertEquals(cardsA.map { it.canonicalSignature }, cardsB.map { it.canonicalSignature })
    }

    @Test
    fun persianNumberWordsCoverClassicTiles() {
        assertEquals("یک", PersianNumberWords.toWords(1))
        assertEquals("ده", PersianNumberWords.toWords(10))
        assertEquals("نوزده", PersianNumberWords.toWords(19))
        assertEquals("چهل و هفت", PersianNumberWords.toWords(47))
        assertEquals("نود", PersianNumberWords.toWords(90))
    }
}
