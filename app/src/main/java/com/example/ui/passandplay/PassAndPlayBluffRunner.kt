package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.bluff.BluffBotAi
import com.example.game.bluff.BluffBotDecision
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffMatchState
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffRulesConfig
import com.example.game.bluff.BluffStateMachine
import com.example.game.carddeck.PlayingRank
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * اجرای آفلاین تک‌نفره با هوش مصنوعی (Solo-AI) و چندنفره روی یک گوشی (Pass-and-Play با پرده حریم خصوصی)
 * برای بازی #۲۰: «بلوف».
 */
internal class PassAndPlayBluffRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: BluffRulesConfig = BluffRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = BluffStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = if (botPlayerIds.isNotEmpty()) "solo-bluff" else "pnp-bluff"
    )

    val state: BluffMatchState
        get() = sm.state

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val humanPlayerId: PlayerId?
        get() = if (isSoloMode) orderedPlayerIds.firstOrNull { it !in botPlayerIds } else null

    /**
     * در حالت Pass-and-Play، از الگوی `PASS_WITH_ROLE_SHIELD` استفاده می‌شود تا
     * هیچ بازیکنی دست بازیکن دیگر را نبیند؛ اما در فاز نمایش «بلوف!» پرده نمایش داده نمی‌شود
     * تا همه نتیجه دراماتیک رو شدن کارت‌ها را هم‌زمان ببینند!
     */
    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        if (st.phase == BluffPhase.MATCH_FINISHED) {
            return PassAndPlayRunnerRouting(
                activePlayerId = st.winnerPlayerId ?: st.activePlayerId,
                pendingPrivacyPlayerId = null,
                secretContextKey = null,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
        }
        if (st.phase == BluffPhase.CHALLENGE_REVEAL) {
            return PassAndPlayRunnerRouting(
                activePlayerId = humanPlayerId ?: st.activePlayerId,
                pendingPrivacyPlayerId = null,
                secretContextKey = null,
                modeLabelFa = "رو شدن کارت‌ها!",
                isMatchFinished = false
            )
        }
        val activeId = st.activePlayerId
        val isBot = activeId in botPlayerIds
        val needsShield = !isSoloMode && !isBot
        return PassAndPlayRunnerRouting(
            activePlayerId = if (isSoloMode) humanPlayerId ?: activeId else activeId,
            pendingPrivacyPlayerId = if (needsShield) activeId else null,
            secretContextKey = if (needsShield) "bluff-turn-${st.sequenceNumber}-${activeId.value}" else null,
            modeLabelFa = when {
                isBot -> "نوبت ربات..."
                st.phase == BluffPhase.FINAL_CHALLENGE -> "فرصت نهایی بلوف!"
                else -> "نوبت شما"
            },
            isMatchFinished = false
        )
    }

    /**
     * نسخه سانسورشده وضعیت برای نمایش امن به بیننده فعلی.
     */
    fun redactedStateFor(viewerPlayerId: PlayerId?): BluffMatchState =
        sm.state.redactedForViewer(viewerPlayerId)

    fun playClaim(cardIds: List<String>, claimedRank: PlayingRank): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BluffCommand.PlayClaim(
                cardIds = cardIds,
                claimedRank = claimedRank,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun callBluff(): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BluffCommand.CallBluff(nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun passTurn(): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BluffCommand.PassTurn(nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun acknowledgeReveal(): Boolean {
        val actor = sm.state.seatOrder.firstOrNull() ?: sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BluffCommand.AcknowledgeReveal(nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun stepBotTurn(): Boolean {
        val st = sm.state
        if (st.phase != BluffPhase.PLAYING && st.phase != BluffPhase.FINAL_CHALLENGE) return false
        val botId = st.activePlayerId.takeIf { it in botPlayerIds } ?: return false
        val safeView = st.redactedForViewer(botId)
        val rng = Random(st.sequenceNumber * 173L xor botId.value.hashCode().toLong())
        return when (val decision = BluffBotAi.chooseMove(safeView, botId, botDifficulty, rng)) {
            is BluffBotDecision.PlayClaim -> playClaim(decision.cardIds, decision.claimedRank)
            BluffBotDecision.CallBluff -> callBluff()
            BluffBotDecision.PassTurn -> passTurn()
        }
    }
}
