package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNareBot
import com.example.game.sheryadetnare.SherYadetNareCommand
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.sheryadetnare.SherYadetNareState
import com.example.game.sheryadetnare.SherYadetNareStateMachine
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * اجرای آفلاین تک‌گوشی و تک‌نفره با هوش مصنوعی برای بازی «شعر یادت نره».
 * تمام قواعد شعر، راهنما، امتیازدهی، زمان‌بندی و تصمیمات ربات را مستقیماً به
 * [SherYadetNareStateMachine] و [SherYadetNareBot] می‌سپارد.
 */
internal class PassAndPlaySherYadetNareRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: SherYadetNareRulesConfig = SherYadetNareRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = SherYadetNareStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed
    )

    val state: SherYadetNareState
        get() = sm.state

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        val fallbackPid = orderedPlayerIds.firstOrNull() ?: PlayerId("pnp_0")
        val actorId = st.activePlayerId ?: fallbackPid
        return PassAndPlayRunnerRouting(
            activePlayerId = actorId,
            pendingPrivacyPlayerId = null,
            secretContextKey = null,
            modeLabelFa = when (st.phase) {
                SherYadetNarePhase.AWAITING_ANSWER -> if (actorId in botPlayerIds) "نوبت ربات" else st.config.mode.labelFa
                SherYadetNarePhase.TURN_REVEAL -> "نمایش بیت کامل"
                SherYadetNarePhase.MATCH_FINISHED -> "پایان مسابقه"
            },
            isMatchFinished = st.phase == SherYadetNarePhase.MATCH_FINISHED
        )
    }

    fun useHint(nowLogicalMs: Long) {
        val st = sm.state
        if (st.phase != SherYadetNarePhase.AWAITING_ANSWER) return
        val actor = st.activePlayerId ?: return
        apply(SherYadetNareCommand.UseHint(actorPlayerId = actor, nowLogicalMs = nowLogicalMs))
    }

    fun submitChoice(optionIndex: Int, nowLogicalMs: Long) {
        val st = sm.state
        if (st.phase != SherYadetNarePhase.AWAITING_ANSWER) return
        val actor = st.activePlayerId ?: return
        apply(
            SherYadetNareCommand.SubmitChoice(
                actorPlayerId = actor,
                optionIndex = optionIndex,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun judgeRecite(outcome: ReciteJudgeOutcome, nowLogicalMs: Long) {
        val st = sm.state
        if (st.phase != SherYadetNarePhase.AWAITING_ANSWER) return
        val judge = orderedPlayerIds.firstOrNull {
            it != st.activePlayerId && st.players[it]?.isActive == true
        } ?: return
        apply(
            SherYadetNareCommand.JudgeReciteOutcome(
                judgePlayerId = judge,
                outcome = outcome,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun expireTimerIfDue(nowLogicalMs: Long): Boolean {
        val st = sm.state
        if (st.phase != SherYadetNarePhase.AWAITING_ANSWER) return false
        val deadline = st.turnDeadlineLogicalMs ?: return false
        if (nowLogicalMs < deadline) return false
        val outcome = sm.applyCommand(
            nextContext(),
            nextActionId("syn-exp"),
            SherYadetNareCommand.ExpireTurnTimer(
                expectedTurnNumber = st.turnNumber,
                logicalNowMs = nowLogicalMs
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun advanceNextTurn(nowLogicalMs: Long) {
        val st = sm.state
        if (st.phase != SherYadetNarePhase.TURN_REVEAL) return
        val actor = st.activePlayerId?.takeIf { st.players[it]?.isActive == true }
            ?: orderedPlayerIds.firstOrNull { st.players[it]?.isActive == true }
            ?: return
        apply(
            SherYadetNareCommand.AdvanceNextTurn(
                actorPlayerId = actor,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun stepBotTurn(nowLogicalMs: Long): Boolean {
        val st = sm.state
        if (st.phase == SherYadetNarePhase.MATCH_FINISHED) return false
        val actor = when (st.phase) {
            SherYadetNarePhase.AWAITING_ANSWER -> st.activePlayerId
            SherYadetNarePhase.TURN_REVEAL -> st.lastTurnRecord?.actorPlayerId
            SherYadetNarePhase.MATCH_FINISHED -> null
        } ?: return false
        if (actor !in botPlayerIds) return false
        val command = SherYadetNareBot.chooseNextCommand(
            state = st,
            botPlayerId = actor,
            difficulty = botDifficulty,
            nowLogicalMs = nowLogicalMs
        ) ?: return false
        val outcome = sm.applyCommand(nextContext(), nextActionId("syn-bot"), command)
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    private fun apply(command: SherYadetNareCommand) {
        onOutcome(sm.applyCommand(nextContext(), nextActionId("syn"), command))
    }
}
