package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.trivia.TriviaBotAi
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaMatchState
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaWireCodec
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig
import kotlin.random.Random

/**
 * درایور چرخه حیات مسابقه «اطلاعات عمومی» روی شبکه محلی:
 * - پاسخگویی واقع‌گرایانه و هم‌زمان ربات‌ها در `QUESTION_ACTIVE`
 * - انتخاب موضوع توسط ربات در `CATEGORY_SELECTION`
 * - پیشروی خودکار پس از نمایش نتیجه و نکته جالب (`ANSWER_REVEAL`)
 */
internal class TriviaLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null
    private var lastObservedQuestionKey: String? = null
    private var questionDeadlineMs: Long = 0L

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: TriviaMatchState?,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onBotEmoteEvent: (
            eventKey: String,
            botPlayerId: PlayerId,
            candidateEmoteIds: List<String>,
            nowMs: Long
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == TriviaPhase.MATCH_FINISHED) {
            return
        }
        if (!isLeaderWithCommittedNoOp) return

        val matchKey = "${roomId.value}:$completedMatchCount"
        lastObservedMatchKey = matchKey
        val logicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)

        when (state.phase) {
            TriviaPhase.CATEGORY_SELECTION -> {
                val pickerBot = state.categoryPickerPlayerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: return
                val pickKey = "trivia-cat:$matchKey:q${state.currentQuestionIndex}:b${pickerBot.value}"
                if (!botCoordinator.isTurnReady(pickKey, nowMs) {
                        GamePacingConfig.botBaseThinkDelayMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return
                val actionId = ActionId(
                    "trivia-cat-${roomId.value}-m$completedMatchCount-q${state.currentQuestionIndex}-actor:${pickerBot.value}|"
                )
                if (isActionPendingOrApplied(actionId)) return
                if (state.offeredCategories.isEmpty()) return
                val chosen = TriviaBotAi.chooseCategory(
                    botPlayerId = pickerBot,
                    offered = state.offeredCategories,
                    rng = Random(pickKey.hashCode().toLong())
                )
                enqueueCommand(actionId, TriviaWireCodec.encodeToEnvelope(TriviaCommand.PickCategory(chosen, logicalMs)))
            }

            TriviaPhase.QUESTION_ACTIVE -> {
                val question = state.currentQuestion ?: return
                val qKey = "$matchKey:q${state.currentQuestionIndex}:${question.id}"
                val pendingAlive = state.alivePlayerIds.filter { it !in state.currentAnswers }
                val maxTimerMs = if (pendingAlive.isNotEmpty()) {
                    pendingAlive.maxOf { state.effectiveTimerSecondsFor(it) * 1000L }
                } else {
                    state.timerDurationSeconds * 1000L
                }
                if (lastObservedQuestionKey != qKey) {
                    lastObservedQuestionKey = qKey
                    questionDeadlineMs = nowMs + maxTimerMs + 1_000L
                } else if (nowMs >= questionDeadlineMs) {
                    val hostActor = state.alivePlayerIds.firstOrNull() ?: state.seatOrder.firstOrNull() ?: return
                    val timeoutActionId = ActionId(
                        "trivia-to-${roomId.value}-m$completedMatchCount-q${state.currentQuestionIndex}-actor:${hostActor.value}|"
                    )
                    if (!isActionPendingOrApplied(timeoutActionId)) {
                        enqueueCommand(
                            timeoutActionId,
                            TriviaWireCodec.encodeToEnvelope(
                                TriviaCommand.TimeoutRound(
                                    questionIndex = state.currentQuestionIndex,
                                    nowLogicalMs = logicalMs
                                )
                            )
                        )
                        return
                    }
                }
                val pendingBots = state.alivePlayerIds.filter { pid ->
                    BotPlayerCatalog.isBotPlayerId(pid) && pid !in state.currentAnswers
                }
                for (botId in pendingBots) {
                    val botKey = "trivia-ans:$matchKey:q${state.currentQuestionIndex}:b${botId.value}"
                    val decision = TriviaBotAi.decideAnswer(
                        botPlayerId = botId,
                        question = question,
                        timerDurationSeconds = state.effectiveTimerSecondsFor(botId),
                        difficulty = botCoordinator.currentBotDifficulty(),
                        eliminatedOptions = state.eliminatedOptionIndicesByPlayer[botId].orEmpty(),
                        rng = Random(botKey.hashCode().toLong())
                    )
                    if (!botCoordinator.isTurnReady(botKey, nowMs) { decision.uiDelayMs }) continue
                    val actionId = ActionId(
                        "trivia-ans-${roomId.value}-m$completedMatchCount-q${state.currentQuestionIndex}-actor:${botId.value}|"
                    )
                    if (isActionPendingOrApplied(actionId)) continue
                    enqueueCommand(
                        actionId,
                        TriviaWireCodec.encodeToEnvelope(
                            TriviaCommand.SubmitAnswer(
                                questionIndex = state.currentQuestionIndex,
                                optionIndex = decision.optionIndex,
                                elapsedMs = decision.elapsedMs,
                                nowLogicalMs = logicalMs
                            )
                        )
                    )
                    // فقط یک ربات در هر تیک برای ریتم طبیعی
                    return
                }
            }

            TriviaPhase.ANSWER_REVEAL -> {
                val revealKey = "trivia-adv:$matchKey:q${state.currentQuestionIndex}"
                if (!botCoordinator.isTurnReady(revealKey, nowMs) {
                        if (GamePacingConfig.instantForTests) 0L else 3_200L
                    }
                ) return
                val hostActor = state.alivePlayerIds.firstOrNull() ?: state.seatOrder.firstOrNull() ?: return
                val actionId = ActionId(
                    "trivia-adv-${roomId.value}-m$completedMatchCount-q${state.currentQuestionIndex}-actor:${hostActor.value}|"
                )
                if (isActionPendingOrApplied(actionId)) return
                val winnerOfQ = state.lastReveal?.answersByPlayer?.entries
                    ?.firstOrNull { (pid, ans) -> ans.isCorrect && BotPlayerCatalog.isBotPlayerId(pid) }
                    ?.key
                if (winnerOfQ != null) {
                    onBotEmoteEvent("trivia-emote:$matchKey:q${state.currentQuestionIndex}", winnerOfQ, listOf("fire", "party"), nowMs)
                }
                enqueueCommand(actionId, TriviaWireCodec.encodeToEnvelope(TriviaCommand.AdvanceRound(logicalMs)))
            }

            TriviaPhase.MATCH_FINISHED -> Unit
        }
    }

    fun reset() {
        lastObservedMatchKey = null
        lastObservedQuestionKey = null
        questionDeadlineMs = 0L
    }
}
