package com.example.game.trivia

import com.example.domain.model.BotDifficulty
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * هوش مصنوعی کالیبره‌شده و تخصصی‌شده بر اساس دسته‌بندی برای بازی «اطلاعات عمومی».
 * هر ربات در ۱ تا ۲ دسته تخصص بیشتری دارد و سرعت پاسخگویی‌اش واقعی و متناسب با سطح سختی است.
 */
object TriviaBotAi {

    /**
     * ۱ تا ۲ دسته تخصصی قطعی برای هر ربات بر اساس شناسه او.
     */
    fun specializedCategoriesFor(botPlayerId: PlayerId): Set<TriviaCategory> {
        val cats = TriviaCategory.entries
        val hash = botPlayerId.value.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }
        val first = cats[hash % cats.size]
        val second = cats[(hash / 7 + 3) % cats.size]
        return if (first == second) setOf(first) else setOf(first, second)
    }

    /**
     * نرخ دقت پایه بر اساس سطح سختی ربات، سختی سوال و تخصص ربات در دسته سوال.
     */
    fun accuracyProbability(
        botPlayerId: PlayerId,
        question: TriviaQuestion,
        difficulty: BotDifficulty
    ): Double {
        val base = when (difficulty) {
            BotDifficulty.EASY -> 0.50
            BotDifficulty.MEDIUM -> 0.70
            BotDifficulty.HARD -> 0.86
        }
        val diffAdjust = when (question.difficulty) {
            TriviaDifficulty.EASY -> 0.08
            TriviaDifficulty.MEDIUM -> 0.0
            TriviaDifficulty.HARD -> -0.07
        }
        val specialtyBoost = if (question.category in specializedCategoriesFor(botPlayerId)) 0.09 else 0.0
        return (base + diffAdjust + specialtyBoost).coerceIn(0.25, 0.96)
    }

    /**
     * انتخاب گزینه پاسخ و زمان پاسخ منطقی ربات برای سوال فعلی.
     */
    fun decideAnswer(
        botPlayerId: PlayerId,
        question: TriviaQuestion,
        timerDurationSeconds: Int,
        difficulty: BotDifficulty,
        eliminatedOptions: Set<Int> = emptySet(),
        rng: Random = Random.Default
    ): TriviaBotDecision {
        val prob = accuracyProbability(botPlayerId, question, difficulty)
        val isRight = rng.nextDouble() < prob
        val optionIndex = if (isRight) {
            question.correctIndex
        } else {
            val wrongChoices = (0..3).filter { it != question.correctIndex && it !in eliminatedOptions }
            if (wrongChoices.isNotEmpty()) wrongChoices[rng.nextInt(wrongChoices.size)] else question.correctIndex
        }

        // زمان پاسخ واقعی در بازه مناسب تایمر (سختی بیشتر -> سریع‌تر)
        val totalMs = timerDurationSeconds.coerceAtLeast(4) * 1000L
        val minFraction = when (difficulty) {
            BotDifficulty.EASY -> 0.35
            BotDifficulty.MEDIUM -> 0.25
            BotDifficulty.HARD -> 0.16
        }
        val maxFraction = when (difficulty) {
            BotDifficulty.EASY -> 0.85
            BotDifficulty.MEDIUM -> 0.68
            BotDifficulty.HARD -> 0.50
        }
        val fraction = minFraction + rng.nextDouble() * (maxFraction - minFraction)
        val simulatedElapsedMs = (totalMs * fraction).toLong().coerceIn(700L, totalMs - 300L)

        // در حالت تست/فوری تأخیر واقعی UI صفر است
        val uiDelayMs = if (GamePacingConfig.instantForTests) {
            0L
        } else {
            simulatedElapsedMs.coerceIn(1_100L, 6_500L)
        }
        return TriviaBotDecision(
            optionIndex = optionIndex,
            elapsedMs = simulatedElapsedMs,
            uiDelayMs = uiDelayMs
        )
    }

    /**
     * انتخاب دسته موضوعی توسط ربات در حالت `CATEGORY_PICK` (اولویت با تخصص ربات).
     */
    fun chooseCategory(
        botPlayerId: PlayerId,
        offered: List<TriviaCategory>,
        rng: Random = Random.Default
    ): TriviaCategory {
        val specialties = specializedCategoriesFor(botPlayerId)
        val preferred = offered.filter { it in specialties }
        return if (preferred.isNotEmpty()) {
            preferred[rng.nextInt(preferred.size)]
        } else {
            offered[rng.nextInt(offered.size)]
        }
    }
}

data class TriviaBotDecision(
    val optionIndex: Int,
    val elapsedMs: Long,
    val uiDelayMs: Long
)
