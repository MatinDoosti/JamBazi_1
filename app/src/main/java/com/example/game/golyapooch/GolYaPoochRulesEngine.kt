package com.example.game.golyapooch

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * نتیجه محاسبات خالص و قطعی موتور قوانین «گل یا پوچ».
 */
data class GolYaPoochDirectGuessResolution(
    val outcomeKind: GolYaPoochRoundOutcomeKind,
    val scoringTeam: GolYaPoochTeam,
    val pointsAwarded: Int,
    val updatedScoreByTeam: Map<GolYaPoochTeam, Int>,
    val updatedTakZarbByTeam: Map<GolYaPoochTeam, Boolean>,
    val winnerTeam: GolYaPoochTeam?,
    val isShahGolBlocked: Boolean,
    val swappedRolesNextRound: Boolean,
    val messageFa: String,
    val messageEn: String
)

data class GolYaPoochPoochResolution(
    val hitGolByMistake: Boolean,
    val outcomeKind: GolYaPoochRoundOutcomeKind,
    val scoringTeam: GolYaPoochTeam?,
    val pointsAwarded: Int,
    val updatedScoreByTeam: Map<GolYaPoochTeam, Int>,
    val updatedEliminatedHands: Set<Int>,
    val winnerTeam: GolYaPoochTeam?,
    val isShahGolBlocked: Boolean,
    val messageFa: String,
    val messageEn: String
)

/**
 * موتور قوانین خالص بازی «گل یا پوچ» برای هر ۳ گونه:
 * - دوئل کلاسیک ۴ امتیازی (`CLASSIC_DUEL_4`)
 * - دوئل حرفه‌ای ۷ امتیازی با تک‌ضرب ×۲ (`PRO_DUEL_7`)
 * - تیمی اصیل ایرانی ۲×۲ یا ۳×۳ با پوچ‌کنی، اعلام گُل و شاه‌گُل (`IRANIAN_TEAM_PARTY`)
 */
object GolYaPoochRulesEngine {

    fun buildHidingHands(
        participants: List<GameParticipantSnapshot>,
        teamByPlayerId: Map<PlayerId, GolYaPoochTeam>,
        hidingTeam: GolYaPoochTeam
    ): List<GolYaPoochHandInfo> {
        val hiders = participants.filter { teamByPlayerId[it.playerId] == hidingTeam }
        val result = mutableListOf<GolYaPoochHandInfo>()
        var idx = 0
        for (player in hiders) {
            result += GolYaPoochHandInfo(
                handIndex = idx++,
                ownerPlayerId = player.playerId,
                ownerDisplayName = player.displayName,
                isLeftHand = true
            )
            result += GolYaPoochHandInfo(
                handIndex = idx++,
                ownerPlayerId = player.playerId,
                ownerDisplayName = player.displayName,
                isLeftHand = false
            )
        }
        return result
    }

    fun validateHide(
        state: GolYaPoochMatchState,
        actorPlayerId: PlayerId,
        handIndex: Int
    ): String? {
        if (state.phase != GolYaPoochPhase.HIDING) {
            return "الان زمان پنهان کردن گُل نیست."
        }
        if (!state.isOnHidingSide(actorPlayerId)) {
            return "فقط تیم یا بازیکن پنهان‌کننده مجاز به انتخاب دست است."
        }
        if (handIndex !in state.hidingHands.indices) {
            return "شماره دست انتخاب‌شده معتبر نیست."
        }
        return null
    }

    fun validateDirectGuess(
        state: GolYaPoochMatchState,
        actorPlayerId: PlayerId,
        handIndex: Int,
        useTakZarb: Boolean
    ): String? {
        if (state.phase != GolYaPoochPhase.GUESSING) {
            return "الان نوبت حدس زدن نیست."
        }
        if (!state.isOnGuessingSide(actorPlayerId)) {
            return "فقط تیم یا بازیکن حدس‌زننده می‌تواند اعلام گُل کند."
        }
        if (handIndex !in state.hidingHands.indices) {
            return "شماره دست انتخاب‌شده معتبر نیست."
        }
        if (handIndex in state.eliminatedHandIndices) {
            return "این دست قبلاً پوچ شده است."
        }
        if (useTakZarb && !state.canUseTakZarb(state.guessingTeam)) {
            return "تک‌ضرب طلایی ×۲ در این حالت یا نوبت در دسترس نیست."
        }
        return null
    }

    fun validatePoochElimination(
        state: GolYaPoochMatchState,
        actorPlayerId: PlayerId,
        handIndex: Int
    ): String? {
        if (!state.config.variant.isTeamMode) {
            return "«پوچ‌کنی» مخصوص گونه تیمی اصیل ایرانی است."
        }
        if (state.phase != GolYaPoochPhase.GUESSING) {
            return "الان نوبت پوچ‌کنی نیست."
        }
        if (!state.isOnGuessingSide(actorPlayerId)) {
            return "فقط تیم حدس‌زننده می‌تواند پوچ‌کنی انجام دهد."
        }
        if (handIndex !in state.hidingHands.indices) {
            return "شماره دست انتخاب‌شده معتبر نیست."
        }
        if (handIndex in state.eliminatedHandIndices) {
            return "این دست قبلاً پوچ شده است."
        }
        if (state.remainingActiveHandIndices().size <= 1) {
            return "تنها یک دست باقی مانده؛ باید «اعلام گُل!» بزنید."
        }
        return null
    }

    fun resolveDirectGuess(
        state: GolYaPoochMatchState,
        guessedHandIndex: Int,
        useTakZarb: Boolean
    ): GolYaPoochDirectGuessResolution {
        val actualGol = requireNotNull(state.hiddenGolHandIndex) { "hiddenGolHandIndex must be set before guessing" }
        val isCorrect = guessedHandIndex == actualGol
        val effectiveTakZarb = useTakZarb && state.canUseTakZarb(state.guessingTeam)
        val rawPoints = if (effectiveTakZarb) 2 else 1
        val target = state.targetScore

        val updatedTakZarb = state.takZarbAvailableByTeam.toMutableMap()
        if (effectiveTakZarb) {
            updatedTakZarb[state.guessingTeam] = false
        }

        val scoringTeam = if (isCorrect) state.guessingTeam else state.hidingTeam
        val currentScore = state.scoreForTeam(scoringTeam)
        val newScore = (currentScore + rawPoints).coerceAtMost(target)
        val updatedScores = state.scoreByTeam.toMutableMap().apply {
            this[scoringTeam] = newScore
        }

        val winner = if (newScore >= target) scoringTeam else null
        val swapsNext = if (!state.config.variant.isTeamMode) true else isCorrect
        val scorerLabel = state.teamLabelFa(scoringTeam)
        val scorerEn = if (scoringTeam == GolYaPoochTeam.TEAM_A) "Ruby" else "Turquoise"
        val ptsFa = if (rawPoints == 2) "۲ امتیاز (تک‌ضرب طلایی!)" else "۱ امتیاز"
        val shahGolWon = winner != null && state.config.variant.requiresShahGol

        val messageFa = when {
            shahGolWon && isCorrect -> "شاه‌گُل! گُل پیدا شد! +$ptsFa و قهرمانی برای $scorerLabel!"
            shahGolWon && !isCorrect -> "دفاع شاه‌گُل! حدس اشتباه بود! +$ptsFa و قهرمانی برای $scorerLabel!"
            isCorrect && effectiveTakZarb -> "تک‌ضرب طلایی! گُل را دقیق گرفتی! +$ptsFa برای $scorerLabel!"
            isCorrect -> "گُل!! حدس کاملاً درست بود • +$ptsFa برای $scorerLabel"
            effectiveTakZarb -> "پوچ! تک‌ضرب سوخت! +$ptsFa برای $scorerLabel"
            else -> "پوچ! گُل پیش $scorerLabel ماند • +$ptsFa"
        }
        val messageEn = when {
            shahGolWon && isCorrect -> "Shah-Gol! Found the Gol! +$rawPoints & victory for $scorerEn!"
            shahGolWon && !isCorrect -> "Shah-Gol defended! +$rawPoints & victory for $scorerEn!"
            isCorrect -> "GOL! Correct guess! +$rawPoints for $scorerEn"
            else -> "POOCH! Wrong guess! +$rawPoints for $scorerEn"
        }

        return GolYaPoochDirectGuessResolution(
            outcomeKind = if (isCorrect) GolYaPoochRoundOutcomeKind.GUESSER_FOUND_GOL
            else GolYaPoochRoundOutcomeKind.HIDER_DEFENDED_GOL,
            scoringTeam = scoringTeam,
            pointsAwarded = rawPoints,
            updatedScoreByTeam = updatedScores,
            updatedTakZarbByTeam = updatedTakZarb,
            winnerTeam = winner,
            isShahGolBlocked = false,
            swappedRolesNextRound = swapsNext,
            messageFa = messageFa,
            messageEn = messageEn
        )
    }

    fun resolvePoochElimination(
        state: GolYaPoochMatchState,
        targetHandIndex: Int
    ): GolYaPoochPoochResolution {
        val actualGol = requireNotNull(state.hiddenGolHandIndex) { "hiddenGolHandIndex must be set before Pooch-koni" }
        val handInfo = state.hidingHands.getOrNull(targetHandIndex)
        val handLabelFa = handInfo?.let { "${it.sideLabelFa} (${it.ownerDisplayName})" } ?: "دست انتخاب‌شده"

        if (targetHandIndex != actualGol) {
            return GolYaPoochPoochResolution(
                hitGolByMistake = false,
                outcomeKind = GolYaPoochRoundOutcomeKind.POOCH_ELIMINATED,
                scoringTeam = null,
                pointsAwarded = 0,
                updatedScoreByTeam = state.scoreByTeam,
                updatedEliminatedHands = state.eliminatedHandIndices + targetHandIndex,
                winnerTeam = null,
                isShahGolBlocked = false,
                messageFa = "پوچ! $handLabelFa خالی بود و حذف شد.",
                messageEn = "Empty! Hand eliminated."
            )
        }

        // اشتباه در پوچ‌کنی: دست دارای گُل به‌عنوان پوچ زده شد!
        val hidingTeam = state.hidingTeam
        val target = state.targetScore
        val currentScore = state.scoreForTeam(hidingTeam)
        val scorerLabel = state.teamLabelFa(hidingTeam)
        val isShahGolBlocked = state.config.variant.requiresShahGol && currentScore >= target - 1

        if (isShahGolBlocked) {
            return GolYaPoochPoochResolution(
                hitGolByMistake = true,
                outcomeKind = GolYaPoochRoundOutcomeKind.SHAH_GOL_BLOCKED,
                scoringTeam = hidingTeam,
                pointsAwarded = 0,
                updatedScoreByTeam = state.scoreByTeam,
                updatedEliminatedHands = state.eliminatedHandIndices,
                winnerTeam = null,
                isShahGolBlocked = true,
                messageFa = "گُل در پوچ‌کنی لو رفت! ولی امتیاز شاه‌گُل فقط با دفاع یا حدس مستقیم ثبت می‌شود.",
                messageEn = "Gol hit during Pooch! Shah-Gol point requires a direct guess or defense."
            )
        }

        val newScore = (currentScore + 1).coerceAtMost(target)
        val updatedScores = state.scoreByTeam.toMutableMap().apply {
            this[hidingTeam] = newScore
        }
        return GolYaPoochPoochResolution(
            hitGolByMistake = true,
            outcomeKind = GolYaPoochRoundOutcomeKind.POOCH_HIT_GOL_BLUNDER,
            scoringTeam = hidingTeam,
            pointsAwarded = 1,
            updatedScoreByTeam = updatedScores,
            updatedEliminatedHands = state.eliminatedHandIndices,
            winnerTeam = null,
            isShahGolBlocked = false,
            messageFa = "ای وای! گُل روی $handLabelFa بود! +۱ امتیاز برای $scorerLabel و گُل دستشان می‌ماند.",
            messageEn = "Oops! That hand held the Gol! +1 for hiding team."
        )
    }

    fun computeStandings(state: GolYaPoochMatchState): List<PlayerMatchStanding> {
        val sorted = state.seatOrder.sortedWith(
            compareByDescending<PlayerId> { state.scoreForPlayer(it) }
                .thenByDescending { if (state.winnerTeam != null && state.teamOf(it) == state.winnerTeam) 1 else 0 }
                .thenBy { state.seatOrder.indexOf(it) }
        )
        return sorted.mapIndexed { index, playerId ->
            val team = state.teamOf(playerId)
            val isWinner = state.winnerTeam != null && team == state.winnerTeam
            PlayerMatchStanding(
                playerId = playerId,
                totalScore = state.scoreForPlayer(playerId),
                rank = if (isWinner) 1 else (index + 1).coerceAtLeast(if (state.winnerTeam != null) 2 else 1)
            )
        }
    }
}
