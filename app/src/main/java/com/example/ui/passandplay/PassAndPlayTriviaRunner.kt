package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.game.trivia.TriviaBotAi
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaMatchState
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaStateMachine
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * اجرای آفلاین تک‌نفره با ربات (رقابت هم‌زمان) و چندنفره روی یک گوشی (نوبتی بدون پرده حریم خصوصی)
 * برای بازی #۲۱: «اطلاعات عمومی».
 */
internal class PassAndPlayTriviaRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: TriviaRulesConfig = TriviaRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = TriviaStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = if (botPlayerIds.isNotEmpty()) "solo-trivia" else "pnp-trivia"
    )

    val state: TriviaMatchState
        get() = sm.state

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val humanPlayerId: PlayerId?
        get() = if (isSoloMode) orderedPlayerIds.firstOrNull { it !in botPlayerIds } else null

    /**
     * در حالت Pass-and-Play نوبتی، هیچ پرده حریم خصوصی نمایش داده نمی‌شود تا همه
     * دور اتاق سوال را ببینند و تشویق کنند!
     */
    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        if (st.phase == TriviaPhase.MATCH_FINISHED) {
            return PassAndPlayRunnerRouting(
                activePlayerId = st.winnerPlayerId ?: st.activePlayerId,
                pendingPrivacyPlayerId = null,
                secretContextKey = null,
                modeLabelFa = "پایان مسابقه",
                isMatchFinished = true
            )
        }
        val actingId = if (isSoloMode) {
            humanPlayerId ?: st.activePlayerId
        } else {
            st.activePlayerId
        }
        val modeLabel = when (st.phase) {
            TriviaPhase.CATEGORY_SELECTION -> "انتخاب موضوع"
            TriviaPhase.ANSWER_REVEAL -> "اعلام پاسخ"
            else -> if (st.config.playMode == TriviaPlayMode.HOTSEAT_TURN_BASED) "نوبتی" else "رقابت هم‌زمان"
        }
        return PassAndPlayRunnerRouting(
            activePlayerId = actingId,
            pendingPrivacyPlayerId = null,
            secretContextKey = null,
            modeLabelFa = modeLabel,
            isMatchFinished = false
        )
    }

    fun submitAnswer(questionIndex: Int, optionIndex: Int, elapsedMs: Long): Boolean {
        val actor = if (isSoloMode) humanPlayerId ?: sm.state.activePlayerId else sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = TriviaCommand.SubmitAnswer(
                questionIndex = questionIndex,
                optionIndex = optionIndex,
                elapsedMs = elapsedMs,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        // در تک‌نفره هم‌زمان: اگر انسان پاسخ داد و ربات‌ها هنوز پاسخ نداده‌اند، بلافاصله پاسخ ربات‌ها ثبت شود
        if (outcome is GameTransitionOutcome.Applied && isSoloMode) {
            flushPendingBotsForCurrentQuestion()
        }
        return outcome is GameTransitionOutcome.Applied
    }

    fun useLifeline(lifeline: TriviaLifeline): Boolean {
        val actor = if (isSoloMode) humanPlayerId ?: sm.state.activePlayerId else sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = TriviaCommand.UseLifeline(
                lifeline = lifeline,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun pickCategory(category: TriviaCategory): Boolean {
        val actor = if (sm.state.categoryPickerPlayerId in botPlayerIds) {
            sm.state.categoryPickerPlayerId
        } else {
            humanPlayerId ?: sm.state.categoryPickerPlayerId
        }
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = TriviaCommand.PickCategory(
                category = category,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun advanceRound(): Boolean {
        val actor = sm.state.alivePlayerIds.firstOrNull()
            ?: sm.state.seatOrder.firstOrNull()
            ?: sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = TriviaCommand.AdvanceRound(
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        if (outcome is GameTransitionOutcome.Applied && isSoloMode) {
            val humanEliminated = humanPlayerId?.let { sm.state.playersById[it]?.isEliminated == true } == true
            if (humanEliminated && sm.state.phase == TriviaPhase.QUESTION_ACTIVE) {
                flushPendingBotsForCurrentQuestion()
            }
        }
        return outcome is GameTransitionOutcome.Applied
    }

    fun timeoutCurrentQuestion(questionIndex: Int): Boolean {
        val actor = sm.state.alivePlayerIds.firstOrNull()
            ?: sm.state.seatOrder.firstOrNull()
            ?: sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = TriviaCommand.TimeoutRound(
                questionIndex = questionIndex,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun stepBotCategoryIfNeeded(): Boolean {
        val st = sm.state
        if (st.phase != TriviaPhase.CATEGORY_SELECTION) return false
        val botId = st.categoryPickerPlayerId.takeIf { it in botPlayerIds } ?: return false
        if (st.offeredCategories.isEmpty()) return false
        val chosen = TriviaBotAi.chooseCategory(
            botPlayerId = botId,
            offered = st.offeredCategories,
            rng = Random(st.currentQuestionIndex * 131L xor botId.value.hashCode().toLong())
        )
        val ok = pickCategory(chosen)
        if (ok && isSoloMode) {
            val humanEliminated = humanPlayerId?.let { sm.state.playersById[it]?.isEliminated == true } == true
            if (humanEliminated && sm.state.phase == TriviaPhase.QUESTION_ACTIVE) {
                flushPendingBotsForCurrentQuestion()
            }
        }
        return ok
    }

    fun flushPendingBotsForCurrentQuestion() {
        val st = sm.state
        if (st.phase != TriviaPhase.QUESTION_ACTIVE) return
        val question = st.currentQuestion ?: return
        val pendingBots = st.alivePlayerIds.filter { it in botPlayerIds && it !in st.currentAnswers }
        for (botId in pendingBots) {
            val decision = TriviaBotAi.decideAnswer(
                botPlayerId = botId,
                question = question,
                timerDurationSeconds = sm.state.effectiveTimerSecondsFor(botId),
                difficulty = botDifficulty,
                eliminatedOptions = sm.state.eliminatedOptionIndicesByPlayer[botId].orEmpty(),
                rng = Random(sm.state.currentQuestionIndex * 997L xor botId.value.hashCode().toLong())
            )
            val outcome = sm.applyCommandForActor(
                actorPlayerId = botId,
                command = TriviaCommand.SubmitAnswer(
                    questionIndex = sm.state.currentQuestionIndex,
                    optionIndex = decision.optionIndex,
                    elapsedMs = decision.elapsedMs,
                    nowLogicalMs = sm.state.lastEventLogicalMs + 1L
                )
            )
            onOutcome(outcome)
        }
    }
}
