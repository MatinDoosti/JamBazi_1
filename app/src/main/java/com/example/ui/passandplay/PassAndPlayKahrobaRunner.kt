package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.game.kahroba.KahrobaBotAi
import com.example.game.kahroba.KahrobaCommand
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaMatchState
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.kahroba.KahrobaStateMachine
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * اجرای آفلاین بازی «کهربا» (Splendor) برای ۲ حالت:
 * ۱) تک‌نفره با ۱ تا ۳ ربات هوشمند (`Solo-AI`)
 * ۲) چندنفره روی یک گوشی (`Pass-and-Play` برای ۲ تا ۴ بازیکن بدون پرده کند؛
 *    کارت‌های رزروشده کور از بالای دسته فقط برای مالک خود قابل مشاهده‌اند).
 */
internal class PassAndPlayKahrobaRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: KahrobaRulesConfig = KahrobaRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = KahrobaStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = if (botPlayerIds.isNotEmpty()) "solo-kahroba" else "pnp-kahroba"
    )

    val state: KahrobaMatchState
        get() = sm.state

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val humanPlayerId: PlayerId?
        get() = if (isSoloMode) orderedPlayerIds.firstOrNull { it !in botPlayerIds } else null

    val isActivePlayerBot: Boolean
        get() = sm.state.activePlayerId != null && sm.state.activePlayerId in botPlayerIds

    fun redactedStateFor(viewerPlayerId: PlayerId?): KahrobaMatchState =
        sm.state.redactedForViewer(viewerPlayerId)

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        val active = st.activePlayerId ?: orderedPlayerIds.first()
        return PassAndPlayRunnerRouting(
            activePlayerId = active,
            pendingPrivacyPlayerId = null, // Shared tabletop board; blind reserves reveal on tap only to active player!
            secretContextKey = null,
            modeLabelFa = when {
                st.phase == KahrobaPhase.MATCH_FINISHED -> "پایان بازی"
                st.isFinalRound -> "دور آخر کهربا"
                else -> "کهربا"
            },
            isMatchFinished = st.phase == KahrobaPhase.MATCH_FINISHED
        )
    }

    fun takeDifferentGems(gems: Set<KahrobaGem>): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.TakeDifferentGems(gems, nextLogicalMs()))
    }

    fun takeTwoSameGem(gem: KahrobaGem): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.TakeTwoSameGem(gem, nextLogicalMs()))
    }

    fun reserveBoardCard(tier: Int, slot: Int): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.ReserveBoardCard(tier, slot, nextLogicalMs()))
    }

    fun reserveDeckTop(tier: Int): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.ReserveDeckTop(tier, nextLogicalMs()))
    }

    fun purchaseBoardCard(tier: Int, slot: Int): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.PurchaseBoardCard(tier, slot, nextLogicalMs()))
    }

    fun purchaseReservedCard(cardId: Int): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.PurchaseReservedCard(cardId, nextLogicalMs()))
    }

    fun discardTokens(tokens: Map<KahrobaGem, Int>): Boolean {
        val actor = sm.state.activePlayerId ?: return false
        return dispatch(actor, KahrobaCommand.DiscardTokens(tokens, nextLogicalMs()))
    }

    fun selectNoble(nobleId: Int, actorOverride: PlayerId? = null): Boolean {
        val actor = actorOverride
            ?: humanPlayerId
            ?: sm.state.activePlayerId
            ?: return false
        return dispatch(actor, KahrobaCommand.SelectNoble(nobleId, nextLogicalMs()))
    }

    fun stepBotTurnIfReady(): Boolean {
        val st = sm.state
        if (st.phase != KahrobaPhase.PLAYING) return false
        if (!st.variant.usesCities && st.availableNobles.isNotEmpty()) {
            val qualifyingBot = st.players.firstOrNull { p ->
                p.playerId in botPlayerIds &&
                    p.visitedNobles.isEmpty() &&
                    st.availableNobles.any { p.meetsNoble(it) }
            }
            if (qualifyingBot != null) {
                val noble = st.availableNobles
                    .filter { qualifyingBot.meetsNoble(it) }
                    .maxByOrNull { it.requiredBonuses.values.sum() }
                if (noble != null) {
                    return dispatch(
                        qualifyingBot.playerId,
                        KahrobaCommand.SelectNoble(nobleId = noble.id, nowLogicalMs = nextLogicalMs())
                    )
                }
            }
        }
        val activeId = st.activePlayerId ?: return false
        if (activeId !in botPlayerIds) return false
        val cmd = KahrobaBotAi.chooseNextAction(
            state = st,
            botPlayerId = activeId,
            difficulty = botDifficulty,
            isPaused = false,
            rng = Random(st.sequenceNumber * 197L xor activeId.value.hashCode().toLong())
        ) ?: return false
        return dispatch(activeId, cmd)
    }

    private fun dispatch(actor: PlayerId, command: KahrobaCommand): Boolean {
        val outcome = sm.applyCommandForActor(actor, command)
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    private fun nextLogicalMs(): Long = sm.state.lastEventLogicalMs + 1L
}
