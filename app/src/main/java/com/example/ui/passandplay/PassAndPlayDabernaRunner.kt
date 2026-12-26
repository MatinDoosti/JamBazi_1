package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.game.daberna.DabernaBotAi
import com.example.game.daberna.DabernaCommand
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.daberna.DabernaStateMachine
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * اجرای آفلاین بازی «دبرنا» برای ۳ حالت:
 * ۱) تک‌نفره با ربات‌ها (Solo-AI)
 * ۲) چندنفره روی یک گوشی (۲ تا ۴ بازیکن با تب بازیکن و بدون پرده حریم خصوصی)
 * ۳) «حالت کیسه مهره‌کشی دورهمی» (مهره‌کشی ۱ تا ۹۰ + جدول مرجع برای کارت‌های کاغذی خانواده)
 */
internal class PassAndPlayDabernaRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: DabernaRulesConfig = DabernaRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = DabernaStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = when {
            rulesConfig.partyCallerMode -> "party-caller-daberna"
            botPlayerIds.isNotEmpty() -> "solo-daberna"
            else -> "pnp-daberna"
        }
    )

    val state: DabernaMatchState
        get() = sm.state

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val isPartyCallerMode: Boolean
        get() = rulesConfig.partyCallerMode

    val humanPlayerId: PlayerId?
        get() = if (isSoloMode) orderedPlayerIds.firstOrNull { it !in botPlayerIds } else orderedPlayerIds.firstOrNull()

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        val active = humanPlayerId ?: st.players.firstOrNull()?.playerId ?: orderedPlayerIds.first()
        return PassAndPlayRunnerRouting(
            activePlayerId = active,
            pendingPrivacyPlayerId = null, // No privacy curtains needed for Daberna!
            secretContextKey = null,
            modeLabelFa = when {
                st.phase == DabernaPhase.MATCH_FINISHED -> "پایان بازی"
                isPartyCallerMode -> "کیسه مهره‌کشی دورهمی"
                else -> "دبرنا"
            },
            isMatchFinished = st.phase == DabernaPhase.MATCH_FINISHED
        )
    }

    fun drawNextTile(): Boolean {
        val actor = orderedPlayerIds.firstOrNull() ?: return false
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = DabernaCommand.DrawNextTile(nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun toggleAutoDraw(enabled: Boolean): Boolean {
        val actor = orderedPlayerIds.firstOrNull() ?: return false
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = DabernaCommand.ToggleAutoDraw(enabled = enabled, nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun markCell(actorPlayerId: PlayerId, cardIndex: Int, row: Int, col: Int): Boolean {
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actorPlayerId,
            command = DabernaCommand.MarkCell(
                cardIndex = cardIndex,
                row = row,
                col = col,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun claimPrize(actorPlayerId: PlayerId, prizeType: DabernaPrizeType): Boolean {
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actorPlayerId,
            command = DabernaCommand.ClaimPrize(
                prizeType = prizeType,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun stepBotActions(): Boolean {
        val st = sm.state
        if (st.phase != DabernaPhase.PLAYING || botPlayerIds.isEmpty()) return false
        var progressed = false
        for (botId in botPlayerIds) {
            val rng = Random(st.sequenceNumber * 131L xor botId.value.hashCode().toLong())
            val cmd = DabernaBotAi.chooseNextAction(
                state = sm.state,
                botPlayerId = botId,
                difficulty = botDifficulty,
                isPaused = !sm.state.autoDrawEnabled,
                rng = rng
            ) ?: continue
            val outcome = sm.applyCommandForActor(botId, cmd)
            if (outcome is GameTransitionOutcome.Applied) {
                onOutcome(outcome)
                progressed = true
                if (sm.state.phase == DabernaPhase.MATCH_FINISHED) break
            }
        }
        return progressed
    }
}
