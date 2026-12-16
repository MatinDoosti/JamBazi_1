package com.example.game.esmfamil

import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianWordNormalizerAndScoringTest {

    @Test
    fun normalize_unifiesArabicPersianVariantsDiacriticsTatweelZwnjAndWhitespace() {
        // Arabic ي/ك vs Persian ی/ک
        assertEquals(
            PersianWordNormalizer.normalize("کریم"),
            PersianWordNormalizer.normalize("كريم")
        )
        // Alef with madda / hamza unification
        assertEquals("ابادان", PersianWordNormalizer.normalize("  آبادان  "))
        assertEquals("احمد", PersianWordNormalizer.normalize("أحمد"))
        assertEquals("ابراهیم", PersianWordNormalizer.normalize("إبراهيم"))

        // ZWNJ vs space, diacritics (harakat/tashdid), tatweel, multiple spaces
        assertEquals(
            PersianWordNormalizer.normalize("سیب زمینی"),
            PersianWordNormalizer.normalize("  سِیب‌زميني  ")
        )
        assertEquals(
            PersianWordNormalizer.normalize("پرتقال"),
            PersianWordNormalizer.normalize("پُرتِقـــال")
        )
        assertEquals(
            PersianWordNormalizer.normalize("مدرسه"),
            PersianWordNormalizer.normalize("مدرسة")
        )
        // English case-folding & trimming
        assertEquals("tehran city", PersianWordNormalizer.normalize("  Tehran   City "))
    }

    @Test
    fun matchesStartingLetter_handlesAlefMaddaEquivalenceAndRejectsBlankOrWrongLetter() {
        assertTrue(PersianWordNormalizer.matchesStartingLetter("آبادان", "ا"))
        assertTrue(PersianWordNormalizer.matchesStartingLetter("  ایران ", "ا"))
        assertTrue(PersianWordNormalizer.matchesStartingLetter("كاشان", "ک"))
        assertTrue(PersianWordNormalizer.matchesStartingLetter("ياسوج", "ی"))

        assertFalse(PersianWordNormalizer.matchesStartingLetter("", "ا"))
        assertFalse(PersianWordNormalizer.matchesStartingLetter("   \u200C ", "ا"))
        assertFalse(PersianWordNormalizer.matchesStartingLetter("تهران", "ا"))
        assertFalse(PersianWordNormalizer.matchesStartingLetter("شیراز", "س"))
    }

    @Test
    fun suggestCategoryScores_computesExact0_5_10_20RulesDeterministically() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")

        // Mixed duplicates (Arabic vs Persian spelling + ZWNJ), unique answer, and invalid/blank
        val mixedScores = PersianWordNormalizer.suggestCategoryScores(
            roundLetter = "ا",
            answersByPlayer = linkedMapOf(
                p1 to "آبادان",          // duplicate with p2 -> 5
                p2 to "  ابادان  ",      // duplicate with p1 -> 5
                p3 to "اصفهان",          // unique while others also valid -> 10
                p4 to "شیراز"            // wrong starting letter -> 0
            )
        )
        assertEquals(5, mixedScores[p1])
        assertEquals(5, mixedScores[p2])
        assertEquals(10, mixedScores[p3])
        assertEquals(0, mixedScores[p4])
        assertTrue(mixedScores.values.all { it in EsmFamilConstants.ALLOWED_SCORES })

        // Solo valid answer -> 20 points; everyone else -> 0
        val soloScores = PersianWordNormalizer.suggestCategoryScores(
            roundLetter = "س",
            answersByPlayer = linkedMapOf(
                p1 to "سیب‌زمینی",
                p2 to "",
                p3 to "   ",
                p4 to "توت"
            )
        )
        assertEquals(20, soloScores[p1])
        assertEquals(0, soloScores[p2])
        assertEquals(0, soloScores[p3])
        assertEquals(0, soloScores[p4])

        // Two players write ZWNJ vs space variants -> both get 5
        val zwnjDupScores = PersianWordNormalizer.suggestCategoryScores(
            roundLetter = "س",
            answersByPlayer = linkedMapOf(
                p1 to "سیب‌زمینی",
                p2 to "سِیب   زميني"
            )
        )
        assertEquals(5, zwnjDupScores[p1])
        assertEquals(5, zwnjDupScores[p2])
    }

    @Test
    fun computeCompetitionStandings_assignsDeterministic1_1_3TiedRanks() {
        val standings = computeCompetitionStandings(
            mapOf(
                PlayerId("p3") to 45,
                PlayerId("p1") to 70,
                PlayerId("p2") to 70,
                PlayerId("p4") to 30
            )
        )
        assertEquals(4, standings.size)
        assertEquals(PlayerId("p1"), standings[0].playerId)
        assertEquals(1, standings[0].rank)
        assertEquals(70, standings[0].totalScore)

        assertEquals(PlayerId("p2"), standings[1].playerId)
        assertEquals(1, standings[1].rank)
        assertEquals(70, standings[1].totalScore)

        assertEquals(PlayerId("p3"), standings[2].playerId)
        assertEquals(3, standings[2].rank)
        assertEquals(45, standings[2].totalScore)

        assertEquals(PlayerId("p4"), standings[3].playerId)
        assertEquals(4, standings[3].rank)
        assertEquals(30, standings[3].totalScore)
    }

    @Test
    fun curatedAlphabet_hasAtLeast20UniqueLettersAndExcludesDocumentedRareLetters() {
        val alphabet = PersianWordNormalizer.STANDARD_PERSIAN_ALPHABET
        assertTrue(alphabet.size >= EsmFamilConstants.MAX_ROUNDS)
        assertEquals(alphabet.size, alphabet.toSet().size)
        for (excluded in PersianWordNormalizer.EXCLUDED_RARE_LETTERS) {
            assertFalse("Rare letter $excluded must not be in curated standard alphabet", excluded in alphabet)
        }
    }
}
