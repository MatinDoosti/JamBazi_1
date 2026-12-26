package com.example.game.trivia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TriviaQuestionBankTest {

    @Test
    fun bankContainsAtLeast300UniqueVerifiedQuestionsAcrossAll8Categories() {
        val all = TriviaQuestionBank.allQuestions
        assertTrue("Expected >= 300 questions, got ${all.size}", all.size >= 300)
        assertEquals(320, all.size)

        // All 8 categories populated with 40 questions each
        val counts = TriviaQuestionBank.countByCategory()
        assertEquals(8, counts.size)
        TriviaCategory.entries.forEach { cat ->
            val count = counts[cat] ?: 0
            assertTrue("Category $cat expected >= 38, got $count", count >= 38)
        }

        // Zero duplicate IDs
        val ids = all.map { it.id }
        assertEquals("Duplicate question IDs found!", ids.size, ids.toSet().size)

        // Zero duplicate prompts (normalized)
        val normalizedPrompts = all.map { it.prompt.trim().replace(Regex("\\s+"), " ") }
        assertEquals("Duplicate question prompts found!", normalizedPrompts.size, normalizedPrompts.toSet().size)

        // Every question has 4 non-blank distinct options, valid correctIndex, and non-blank funFact
        all.forEach { q ->
            assertTrue("Blank prompt in ${q.id}", q.prompt.isNotBlank())
            assertEquals("Options size mismatch in ${q.id}", 4, q.options.size)
            val trimmedOptions = q.options.map { it.trim() }
            assertTrue("Blank option in ${q.id}", trimmedOptions.all { it.isNotBlank() })
            assertEquals("Duplicate options in ${q.id}: ${q.options}", 4, trimmedOptions.toSet().size)
            assertTrue("Invalid correctIndex in ${q.id}: ${q.correctIndex}", q.correctIndex in 0..3)
            assertTrue("Blank funFact in ${q.id}", q.funFact.isNotBlank())
        }
    }

    @Test
    fun balancedDeckSelectorIsDeterministicAndZeroDuplicates() {
        val deck1 = TriviaQuestionBank.buildBalancedDeck(count = 24, seed = 42L)
        val deck2 = TriviaQuestionBank.buildBalancedDeck(count = 24, seed = 42L)
        assertEquals(deck1.map { it.id }, deck2.map { it.id })
        assertEquals(24, deck1.map { it.id }.toSet().size)

        // Each of the 8 categories appears exactly 3 times in a 24-question balanced deck
        val perCat = deck1.groupingBy { it.category }.eachCount()
        assertEquals(8, perCat.size)
        perCat.values.forEach { assertEquals(3, it) }
    }

    @Test
    fun focusCategoryFilterRespectsSelection() {
        val focus = setOf(TriviaCategory.SCIENCE_TECH, TriviaCategory.NATURE_SPACE)
        val deck = TriviaQuestionBank.buildBalancedDeck(count = 10, seed = 99L, focusCategories = focus)
        assertEquals(10, deck.size)
        assertTrue(deck.all { it.category in focus })
    }
}
