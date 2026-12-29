package com.example.game.trivia

import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * موتور قوانین خالص بازی «اطلاعات عمومی»: امتیازدهی سرعت و زنجیره پاسخ،
 * قوانین ۵۰/۵۰، جان‌های بقا و رده‌بندی نهایی.
 */
object TriviaRulesEngine {

    /**
     * آیا این سوال در گونه سرعتی مشمول امتیاز دوبرابر است؟ (۵ سوال آخر: اندیس ۱۰ تا ۱۴)
     */
    fun isDoublePointsQuestion(
        variant: TriviaVariant,
        questionIndex: Int,
        totalPlannedQuestions: Int = variant.totalQuestions
    ): Boolean =
        variant == TriviaVariant.SPEED_BLITZ &&
            totalPlannedQuestions > 0 &&
            questionIndex >= (totalPlannedQuestions * 2) / 3

    /**
     * پاداش زنجیره پاسخ‌های درست متوالی (Streak Bonus).
     * پس از محاسبه این پاسخ درست (`newStreak`).
     */
    fun streakBonusFor(newStreak: Int): Int = when {
        newStreak < 2 -> 0
        newStreak == 2 -> 20
        newStreak == 3 -> 40
        newStreak == 4 -> 60
        else -> 80
    }

    /**
     * محاسبه کامل امتیاز پاسخ یک بازیکن:
     * پایه ۱۰۰ + پاداش سرعت تا +۵۰ + پاداش زنجیره، با اعمال ضریب ۲× در ۵ سوال آخر سرعتی.
     */
    fun scoreAnswer(
        isCorrect: Boolean,
        elapsedMs: Long,
        timerDurationSeconds: Int,
        previousStreak: Int,
        isDoublePoints: Boolean
    ): TriviaSubmittedScoreBreakdown {
        if (!isCorrect) {
            return TriviaSubmittedScoreBreakdown(
                pointsAwarded = 0,
                speedBonus = 0,
                streakBonus = 0,
                newStreak = 0
            )
        }
        val totalMs = (timerDurationSeconds.coerceAtLeast(1) * 1000L)
        val clampedElapsed = elapsedMs.coerceIn(0L, totalMs)
        val remainingFraction = (1.0 - clampedElapsed.toDouble() / totalMs.toDouble()).coerceIn(0.0, 1.0)
        val speedBonus = (remainingFraction * TriviaConstants.MAX_SPEED_BONUS_POINTS).roundToInt()
        val newStreak = previousStreak + 1
        val streakBonus = streakBonusFor(newStreak)
        val rawTotal = TriviaConstants.BASE_CORRECT_POINTS + speedBonus + streakBonus
        val finalPoints = if (isDoublePoints) rawTotal * 2 else rawTotal
        return TriviaSubmittedScoreBreakdown(
            pointsAwarded = finalPoints,
            speedBonus = if (isDoublePoints) speedBonus * 2 else speedBonus,
            streakBonus = if (isDoublePoints) streakBonus * 2 else streakBonus,
            newStreak = newStreak
        )
    }

    /**
     * اجرای قطعی راهنمای ۵۰/۵۰: دقیقاً ۲ گزینه غلط را برمی‌گرداند و گزینه درست همیشه دست‌نخورده می‌ماند.
     */
    fun computeFiftyFiftyEliminations(
        correctIndex: Int,
        seed: Long
    ): Set<Int> {
        val wrongIndices = (0..3).filter { it != correctIndex }
        return wrongIndices.shuffled(Random(seed)).take(2).toSet()
    }

    /**
     * رتبه‌بندی بازیکنان:
     * - در حالت بقا: ابتدا بازیکنان زنده و بیشتر بودن جان، سپس امتیاز بالاتر، تعداد پاسخ درست، و میانگین زمان سریع‌تر.
     * - در سایر حالت‌ها: امتیاز بالاتر، تعداد پاسخ درست، بهترین زنجیره، و میانگین زمان سریع‌تر.
     */
    fun computeStandings(
        players: Collection<TriviaPlayerState>,
        variant: TriviaVariant
    ): List<TriviaStanding> {
        val comparator = if (variant == TriviaVariant.SURVIVAL_3_LIVES) {
            compareByDescending<TriviaPlayerState> { !it.isEliminated }
                .thenByDescending { it.livesRemaining }
                .thenByDescending { it.score }
                .thenByDescending { it.correctCount }
                .thenBy { avgTimeMs(it) }
                .thenBy { it.seatIndex }
        } else {
            compareByDescending<TriviaPlayerState> { it.score }
                .thenByDescending { it.correctCount }
                .thenByDescending { it.bestStreak }
                .thenBy { avgTimeMs(it) }
                .thenBy { it.seatIndex }
        }
        val sorted = players.sortedWith(comparator)
        val result = ArrayList<TriviaStanding>(sorted.size)
        var currentRank = 1
        var prevKey: List<Long>? = null
        sorted.forEachIndexed { index, p ->
            val avg = avgTimeMs(p)
            val key = if (variant == TriviaVariant.SURVIVAL_3_LIVES) {
                listOf(
                    if (p.isEliminated) 1L else 0L,
                    p.livesRemaining.toLong(),
                    p.score.toLong(),
                    p.correctCount.toLong(),
                    avg
                )
            } else {
                listOf(
                    p.score.toLong(),
                    p.correctCount.toLong(),
                    p.bestStreak.toLong(),
                    avg
                )
            }
            if (prevKey != null && key != prevKey) {
                currentRank = index + 1
            }
            result += TriviaStanding(
                rank = currentRank,
                playerId = p.playerId,
                displayName = p.displayName,
                score = p.score,
                correctCount = p.correctCount,
                answeredCount = p.answeredCount,
                bestStreak = p.bestStreak,
                livesRemaining = p.livesRemaining,
                isEliminated = p.isEliminated,
                avgAnswerTimeMs = avg
            )
            prevKey = key
        }
        return result
    }

    fun toPlayerMatchStandings(standings: List<TriviaStanding>): List<PlayerMatchStanding> =
        standings.map { s ->
            PlayerMatchStanding(
                playerId = s.playerId,
                totalScore = s.score,
                rank = s.rank
            )
        }

    private fun avgTimeMs(p: TriviaPlayerState): Long =
        if (p.answeredCount <= 0) Long.MAX_VALUE else p.totalAnswerTimeMs / p.answeredCount

    fun determineWinner(standings: List<TriviaStanding>): PlayerId? =
        standings.firstOrNull()?.playerId
}

data class TriviaSubmittedScoreBreakdown(
    val pointsAwarded: Int,
    val speedBonus: Int,
    val streakBonus: Int,
    val newStreak: Int
)
