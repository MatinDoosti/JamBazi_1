package com.example.game.golyapooch

import com.example.domain.model.BotDifficulty
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * تصمیم ربات در فاز حدس زدن.
 */
sealed interface GolYaPoochBotGuessAction {
    data class GuessGol(val handIndex: Int, val useTakZarb: Boolean = false) : GolYaPoochBotGuessAction
    data class EliminatePooch(val handIndex: Int) : GolYaPoochBotGuessAction
}

/**
 * هوش مصنوعی روان‌شناختی و الگویاب بازی «گل یا پوچ».
 *
 * - **`EASY`:** انتخاب تصادفی متعادل برای شروع دلپذیر.
 * - **`MEDIUM`:** ردیابی فراوانی چپ/راست و روند «تکرار در برابر تغییر» حریف.
 * - **`HARD`:** مدل مارکوف مرتبه اول (`P(next | last)`) + تنظیم هوشمند پنهان‌سازی ضدالگو +
 *   زمان‌بندی دقیق **«تک‌ضرب طلایی ×۲»** در دوئل حرفه‌ای و **پوچ‌کنی** هوشمندانه در حالت تیمی!
 */
object GolYaPoochBotAi {

    /**
     * انتخاب مخفیانه دست برای پنهان کردن «گُل» توسط ربات.
     */
    fun chooseHideHand(
        redactedState: GolYaPoochMatchState,
        botPlayerId: PlayerId,
        difficulty: BotDifficulty,
        rng: Random = Random.Default
    ): Int {
        val hands = redactedState.hidingHands
        if (hands.isEmpty()) return 0
        if (hands.size == 1) return hands.first().handIndex

        if (difficulty == BotDifficulty.EASY) {
            return hands[rng.nextInt(hands.size)].handIndex
        }

        val numHands = hands.size
        val history = redactedState.history.filter { it.totalHands == numHands }

        // بررسی گرایش حدس‌های قبلی حریف برای قرار دادن گُل جایی که کمتر حدس زده می‌شود.
        val guessProbs = estimateOpponentGuessProbabilities(
            history = history,
            opponentTeam = redactedState.guessingTeam,
            teamByPlayer = redactedState.teamByPlayerId,
            numHands = numHands,
            useMarkov = difficulty == BotDifficulty.HARD
        )

        // همچنین از تکرار بیش از حد همان دست قبلی خودمان پرهیز می‌کنیم.
        val lastBotHide = history.lastOrNull { it.hidingTeam == redactedState.hidingTeam }?.actualGolHandIndex
        val antiPredictWeights = DoubleArray(numHands) { idx ->
            var w = (1.0 - guessProbs[idx]).coerceAtLeast(0.12)
            if (lastBotHide != null && idx == lastBotHide) {
                w *= if (difficulty == BotDifficulty.HARD) 0.78 else 0.72
            }
            // اگر دوئل ۲ دستی است، در حالت سخت به وزن‌دهی مارکوف ضد-تقلید شدت می‌دهیم.
            if (numHands == 2 && difficulty == BotDifficulty.HARD) {
                w = w * w + 0.08
            }
            w
        }

        return weightedSample(hands.map { it.handIndex }, antiPredictWeights, rng)
    }

    /**
     * انتخاب حرکت حدس‌زننده ربات (اعلام گُل یا پوچ‌کنی در حالت تیمی).
     */
    fun chooseGuessAction(
        redactedState: GolYaPoochMatchState,
        botPlayerId: PlayerId,
        difficulty: BotDifficulty,
        rng: Random = Random.Default
    ): GolYaPoochBotGuessAction {
        val remaining = redactedState.remainingActiveHandIndices()
        if (remaining.isEmpty()) {
            return GolYaPoochBotGuessAction.GuessGol(handIndex = 0, useTakZarb = false)
        }
        if (remaining.size == 1) {
            val useTak = shouldUseTakZarb(redactedState, confidence = 1.0, difficulty = difficulty, rng = rng)
            return GolYaPoochBotGuessAction.GuessGol(handIndex = remaining.first(), useTakZarb = useTak)
        }

        val numHands = redactedState.hidingHands.size
        val history = redactedState.history.filter { it.totalHands == numHands && !it.wasPoochKoni }

        val hideProbs = when (difficulty) {
            BotDifficulty.EASY -> DoubleArray(numHands) { 1.0 / numHands }
            BotDifficulty.MEDIUM -> estimateOpponentHideProbabilities(
                history = history,
                hidingTeam = redactedState.hidingTeam,
                numHands = numHands,
                useMarkov = false
            )
            BotDifficulty.HARD -> estimateOpponentHideProbabilities(
                history = history,
                hidingTeam = redactedState.hidingTeam,
                numHands = numHands,
                useMarkov = true
            )
        }

        // نرمال‌سازی روی دست‌های باقی‌مانده
        val remWeights = remaining.map { idx -> hideProbs.getOrElse(idx) { 1.0 / numHands }.coerceAtLeast(0.05) }
        val totalRemWeight = remWeights.sum().coerceAtLeast(1e-6)
        val normalized = remWeights.map { it / totalRemWeight }

        val bestPos = normalized.indices.maxByOrNull { normalized[it] } ?: 0
        val worstPos = normalized.indices.minByOrNull { normalized[it] } ?: 0
        val bestHand = remaining[bestPos]
        val bestConfidence = normalized[bestPos]

        // در حالت تیمی اصیل ایرانی: پوچ‌کنی هوشمند روی کم‌احتمال‌ترین دست قبل از اعلام گُل!
        if (redactedState.config.variant.isTeamMode && remaining.size >= 3) {
            val shouldPooch = when (difficulty) {
                BotDifficulty.EASY -> rng.nextFloat() < 0.60f
                BotDifficulty.MEDIUM -> rng.nextFloat() < 0.78f
                BotDifficulty.HARD -> bestConfidence < 0.56 || remaining.size >= 4
            }
            if (shouldPooch) {
                val safestPoochHand = if (difficulty == BotDifficulty.EASY) {
                    remaining[rng.nextInt(remaining.size)]
                } else {
                    remaining[worstPos]
                }
                return GolYaPoochBotGuessAction.EliminatePooch(handIndex = safestPoochHand)
            }
        }

        val chosenHand = when (difficulty) {
            BotDifficulty.EASY -> remaining[rng.nextInt(remaining.size)]
            BotDifficulty.MEDIUM -> {
                if (rng.nextFloat() < 0.72f) bestHand
                else weightedSample(remaining, normalized.toDoubleArray(), rng)
            }
            BotDifficulty.HARD -> {
                // با احتمال بالا محتمل‌ترین دست و کمی مخلوط‌سازی تا غیرقابل‌پیش‌بینی بماند.
                if (rng.nextFloat() < 0.85f) bestHand
                else weightedSample(remaining, normalized.toDoubleArray(), rng)
            }
        }

        val useTakZarb = shouldUseTakZarb(
            state = redactedState,
            confidence = bestConfidence,
            difficulty = difficulty,
            rng = rng
        )
        return GolYaPoochBotGuessAction.GuessGol(handIndex = chosenHand, useTakZarb = useTakZarb)
    }

    /**
     * تخمین احتمال پنهان‌سازی حریف در هر دست با کمک فراوانی، روند تکرار/تغییر و مدل مارکوف-۱.
     */
    internal fun estimateOpponentHideProbabilities(
        history: List<GolYaPoochGuessHistoryEntry>,
        hidingTeam: GolYaPoochTeam,
        numHands: Int,
        useMarkov: Boolean
    ): DoubleArray {
        val teamEntries = history.filter { it.hidingTeam == hidingTeam }
        val freq = DoubleArray(numHands) { 1.0 } // Laplace smoothing
        for (e in teamEntries) {
            if (e.actualGolHandIndex in 0 until numHands) {
                freq[e.actualGolHandIndex] += 1.0
            }
        }
        val freqSum = freq.sum()
        val result = DoubleArray(numHands) { freq[it] / freqSum }

        if (teamEntries.size < 2) return result

        // بررسی گرایش تکرار در برابر تغییر
        var repeats = 0
        var switches = 0
        for (i in 1 until teamEntries.size) {
            if (teamEntries[i].actualGolHandIndex == teamEntries[i - 1].actualGolHandIndex) repeats++
            else switches++
        }
        val lastHide = teamEntries.last().actualGolHandIndex
        val repeatRate = (repeats + 1.0) / (repeats + switches + 2.0)

        if (lastHide in 0 until numHands) {
            for (h in 0 until numHands) {
                val habitBoost = if (h == lastHide) repeatRate else (1.0 - repeatRate) / (numHands - 1).coerceAtLeast(1)
                result[h] = result[h] * 0.55 + habitBoost * 0.45
            }
        }

        // مدل انتقال مارکوف-۱ برای سطح HARD
        if (useMarkov && teamEntries.size >= 3 && lastHide in 0 until numHands) {
            val trans = DoubleArray(numHands) { 0.6 }
            var found = false
            for (i in 1 until teamEntries.size) {
                if (teamEntries[i - 1].actualGolHandIndex == lastHide && teamEntries[i].actualGolHandIndex in 0 until numHands) {
                    trans[teamEntries[i].actualGolHandIndex] += 1.4
                    found = true
                }
            }
            if (found) {
                val tSum = trans.sum()
                for (h in 0 until numHands) {
                    result[h] = result[h] * 0.40 + (trans[h] / tSum) * 0.60
                }
            }
        }

        // اگر حریف تازه در راند قبلی باخته باشد، بسیاری از بازیکن‌ها دست را عوض می‌کنند.
        val lastEntry = teamEntries.last()
        if (lastEntry.wasCorrect && lastHide in 0 until numHands && numHands == 2) {
            val other = 1 - lastHide
            result[other] += 0.14
            result[lastHide] = (result[lastHide] - 0.14).coerceAtLeast(0.08)
        }

        val total = result.sum().coerceAtLeast(1e-6)
        return DoubleArray(numHands) { result[it] / total }
    }

    internal fun estimateOpponentGuessProbabilities(
        history: List<GolYaPoochGuessHistoryEntry>,
        opponentTeam: GolYaPoochTeam,
        teamByPlayer: Map<PlayerId, GolYaPoochTeam>,
        numHands: Int,
        useMarkov: Boolean
    ): DoubleArray {
        val opponentGuesses = history.filter {
            !it.wasPoochKoni && teamByPlayer[it.guesserPlayerId] == opponentTeam
        }
        val freq = DoubleArray(numHands) { 1.0 }
        for (e in opponentGuesses) {
            if (e.guessedHandIndex in 0 until numHands) {
                freq[e.guessedHandIndex] += 1.0
            }
        }
        val fSum = freq.sum()
        val probs = DoubleArray(numHands) { freq[it] / fSum }

        if (useMarkov && opponentGuesses.size >= 3) {
            val lastGuess = opponentGuesses.last().guessedHandIndex
            if (lastGuess in 0 until numHands) {
                val trans = DoubleArray(numHands) { 0.5 }
                var found = false
                for (i in 1 until opponentGuesses.size) {
                    if (opponentGuesses[i - 1].guessedHandIndex == lastGuess &&
                        opponentGuesses[i].guessedHandIndex in 0 until numHands
                    ) {
                        trans[opponentGuesses[i].guessedHandIndex] += 1.5
                        found = true
                    }
                }
                if (found) {
                    val tSum = trans.sum()
                    for (h in 0 until numHands) {
                        probs[h] = probs[h] * 0.45 + (trans[h] / tSum) * 0.55
                    }
                }
            }
        }
        val total = probs.sum().coerceAtLeast(1e-6)
        return DoubleArray(numHands) { probs[it] / total }
    }

    private fun shouldUseTakZarb(
        state: GolYaPoochMatchState,
        confidence: Double,
        difficulty: BotDifficulty,
        rng: Random
    ): Boolean {
        if (!state.canUseTakZarb(state.guessingTeam)) return false
        val myScore = state.scoreForTeam(state.guessingTeam)
        val oppScore = state.scoreForTeam(state.hidingTeam)
        val target = state.targetScore
        return when (difficulty) {
            BotDifficulty.EASY -> myScore >= 2 && rng.nextFloat() < 0.28f
            BotDifficulty.MEDIUM -> (confidence >= 0.60 && myScore >= 2) || oppScore >= target - 2
            BotDifficulty.HARD -> (confidence >= 0.62 && state.roundNumber >= 3) || (myScore <= oppScore - 2 && oppScore >= target - 2) || (myScore == target - 2 && confidence >= 0.58)
        }
    }

    private fun weightedSample(items: List<Int>, weights: DoubleArray, rng: Random): Int {
        val total = weights.sum()
        if (total <= 0.0) return items[rng.nextInt(items.size)]
        var draw = rng.nextDouble() * total
        for (i in items.indices) {
            draw -= weights[i]
            if (draw <= 0.0) return items[i]
        }
        return items.last()
    }
}
