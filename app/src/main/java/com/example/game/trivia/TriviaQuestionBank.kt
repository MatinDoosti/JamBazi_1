package com.example.game.trivia

import kotlin.random.Random

/**
 * بانک آفلاین ۳۲۰ سوال تأییدشده فارسی (۴۰ سوال در هر یک از ۸ دسته موضوعی)
 * با انتخابگر قطعی (seeded) بدون تکرار در یک مسابقه و توزیع متوازن دسته‌ها.
 */
object TriviaQuestionBank {

    val allQuestions: List<TriviaQuestion> by lazy {
        buildList(320) {
            addAll(TRIVIA_HISTORY_AND_GEOGRAPHY_QUESTIONS)
            addAll(TRIVIA_SCIENCE_AND_SPORTS_QUESTIONS)
            addAll(TRIVIA_LITERATURE_AND_ART_QUESTIONS)
            addAll(TRIVIA_NATURE_AND_LOGIC_QUESTIONS)
        }
    }

    private val byId: Map<String, TriviaQuestion> by lazy {
        allQuestions.associateBy { it.id }
    }

    private val byCategory: Map<TriviaCategory, List<TriviaQuestion>> by lazy {
        TriviaCategory.entries.associateWith { cat ->
            allQuestions.filter { it.category == cat }
        }
    }

    fun countByCategory(): Map<TriviaCategory, Int> =
        TriviaCategory.entries.associateWith { byCategory[it].orEmpty().size }

    fun findById(id: String): TriviaQuestion? = byId[id]

    fun questionsForCategory(category: TriviaCategory): List<TriviaQuestion> =
        byCategory[category].orEmpty()

    /**
     * انتخاب قطعی یک دسته سوال کاملاً بدون تکرار با توزیع متوازن بین دسته‌ها.
     */
    fun buildBalancedDeck(
        count: Int,
        seed: Long,
        focusCategories: Set<TriviaCategory> = emptySet()
    ): List<TriviaQuestion> {
        if (count <= 0) return emptyList()
        val rng = Random(seed)
        val allowedCategories = if (focusCategories.isNotEmpty()) {
            focusCategories.toList().sortedBy { it.ordinal }
        } else {
            TriviaCategory.entries.toList()
        }

        // برای هر دسته، سوالات را با یک بذر قطعی بُر می‌زنیم
        val shuffledPools = allowedCategories.associateWith { cat ->
            questionsForCategory(cat).shuffled(Random(rng.nextLong())).toMutableList()
        }

        val orderedCategories = allowedCategories.shuffled(Random(rng.nextLong()))
        val result = ArrayList<TriviaQuestion>(count)
        val usedIds = HashSet<String>(count)

        var catCursor = 0
        while (result.size < count) {
            var pickedInPass = false
            for (offset in orderedCategories.indices) {
                if (result.size >= count) break
                val cat = orderedCategories[(catCursor + offset) % orderedCategories.size]
                val pool = shuffledPools[cat] ?: continue
                while (pool.isNotEmpty()) {
                    val candidate = pool.removeAt(0)
                    if (usedIds.add(candidate.id)) {
                        result.add(candidate)
                        pickedInPass = true
                        catCursor = (catCursor + offset + 1) % orderedCategories.size
                        break
                    }
                }
                if (pickedInPass) break
            }
            if (!pickedInPass) break
        }
        return result
    }

    /**
     * انتخاب یک سوال تازه از یک دسته خاص (برای حالت `CATEGORY_PICK` یا راهنمای `SKIP_SWAP`).
     */
    fun pickFreshQuestion(
        category: TriviaCategory,
        excludeIds: Set<String>,
        seed: Long,
        preferredDifficulty: TriviaDifficulty? = null
    ): TriviaQuestion? {
        val rng = Random(seed)
        val candidates = questionsForCategory(category)
            .filter { it.id !in excludeIds }
            .ifEmpty { allQuestions.filter { it.id !in excludeIds } }
        if (candidates.isEmpty()) return null

        val preferred = if (preferredDifficulty != null) {
            candidates.filter { it.difficulty == preferredDifficulty }
        } else {
            emptyList()
        }
        val pool = preferred.ifEmpty { candidates }
        return pool[rng.nextInt(pool.size)]
    }

    /**
     * پیشنهاد ۳ کارت موضوع تصادفی و متمایز برای دور انتخاب موضوع (`CATEGORY_PICK`).
     */
    fun offerThreeCategories(
        focusCategories: Set<TriviaCategory>,
        excludeIds: Set<String>,
        seed: Long
    ): List<TriviaCategory> {
        val rng = Random(seed)
        val available = TriviaCategory.entries.filter { cat ->
            (focusCategories.isEmpty() || cat in focusCategories) &&
                questionsForCategory(cat).any { it.id !in excludeIds }
        }.ifEmpty {
            TriviaCategory.entries.filter { cat ->
                questionsForCategory(cat).any { it.id !in excludeIds }
            }
        }.ifEmpty {
            TriviaCategory.entries.toList()
        }
        return available.shuffled(rng).take(minOf(3, available.size))
    }
}
