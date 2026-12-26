package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.game.golyapooch.GolYaPoochBotAi
import com.example.game.golyapooch.GolYaPoochBotGuessAction
import com.example.game.golyapooch.GolYaPoochCommand
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.golyapooch.GolYaPoochStateMachine
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * اجرای آفلاین تک‌نفره با هوش مصنوعی (Solo-AI) و چندنفره روی یک گوشی (Pass-and-Play با پرده حریم خصوصی)
 * برای بازی #۲۲: «گل یا پوچ».
 *
 * در حالت Pass-and-Play از الگوی `PASS_WITH_ROLE_SHIELD` صرفاً قبل از انتخاب مخفیانه **پنهان‌کننده**
 * استفاده می‌شود («گوشی را به [نام پنهان‌کننده] بدهید تا گل را پنهان کند»)؛ سپس صفحه حدس‌زدن
 * بدون پرده نمایش داده می‌شود تا هر دو طرف باز شدن دراماتیک مشت‌ها را کنار هم تماشا کنند!
 */
internal class PassAndPlayGolYaPoochRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: GolYaPoochRulesConfig = GolYaPoochRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = GolYaPoochStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = if (botPlayerIds.isNotEmpty()) "solo-gol-ya-pooch" else "pnp-gol-ya-pooch"
    )

    val state: GolYaPoochMatchState
        get() = sm.state

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val humanPlayerId: PlayerId?
        get() = if (isSoloMode) orderedPlayerIds.firstOrNull { it !in botPlayerIds } else null

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        if (st.phase == GolYaPoochPhase.MATCH_FINISHED) {
            return PassAndPlayRunnerRouting(
                activePlayerId = st.winnerPlayerId ?: st.hiderPlayerId,
                pendingPrivacyPlayerId = null,
                secretContextKey = null,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
        }
        if (st.phase == GolYaPoochPhase.HIDING) {
            val hiderId = st.hiderPlayerId
            val isHiderBot = hiderId in botPlayerIds
            val needsShield = !isSoloMode && !isHiderBot
            return PassAndPlayRunnerRouting(
                activePlayerId = if (isSoloMode) humanPlayerId ?: hiderId else hiderId,
                pendingPrivacyPlayerId = if (needsShield) hiderId else null,
                secretContextKey = if (needsShield) "golyapooch-hide-r${st.roundNumber}-s${st.sequenceNumber}" else null,
                modeLabelFa = if (isHiderBot) "ربات در حال پنهان کردن گُل..." else "پنهان کردن گُل",
                isMatchFinished = false
            )
        }
        if (st.phase == GolYaPoochPhase.GUESSING) {
            val guesserId = st.guesserPlayerId
            val isGuesserBot = guesserId in botPlayerIds
            return PassAndPlayRunnerRouting(
                activePlayerId = if (isSoloMode) humanPlayerId ?: guesserId else guesserId,
                pendingPrivacyPlayerId = null,
                secretContextKey = null,
                modeLabelFa = if (isGuesserBot) "ربات در حال حدس زدن..." else "حدس گُل یا پوچ",
                isMatchFinished = false
            )
        }
        return PassAndPlayRunnerRouting(
            activePlayerId = humanPlayerId ?: st.guesserPlayerId,
            pendingPrivacyPlayerId = null,
            secretContextKey = null,
            modeLabelFa = "نمایش نتیجه",
            isMatchFinished = false
        )
    }

    /**
     * نسخه سانسورشده وضعیت برای بیننده فعلی: در فاز GUESSING حتی روی گوشی مشترک،
     * `hiddenGolHandIndex` به صفحه UI حدس‌زننده پاس داده نمی‌شود!
     */
    fun redactedStateFor(viewerPlayerId: PlayerId?): GolYaPoochMatchState =
        sm.state.redactedForViewer(viewerPlayerId)

    fun hideGol(handIndex: Int): Boolean {
        val actor = sm.state.hiderPlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = GolYaPoochCommand.HideGol(handIndex = handIndex, nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun guessGol(handIndex: Int, useTakZarb: Boolean = false): Boolean {
        val actor = sm.state.guesserPlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = GolYaPoochCommand.GuessGol(
                handIndex = handIndex,
                useTakZarb = useTakZarb,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun eliminatePooch(handIndex: Int): Boolean {
        val actor = sm.state.guesserPlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = GolYaPoochCommand.EliminatePooch(handIndex = handIndex, nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun nextRound(): Boolean {
        val actor = sm.state.seatOrder.firstOrNull() ?: sm.state.hiderPlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = GolYaPoochCommand.NextRound(nowLogicalMs = sm.state.lastEventLogicalMs + 1L)
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun stepBotTurn(): Boolean {
        val st = sm.state
        return when (st.phase) {
            GolYaPoochPhase.HIDING -> {
                val botId = st.hiderPlayerId.takeIf { it in botPlayerIds } ?: return false
                val safe = st.redactedForViewer(botId)
                val rng = Random(st.roundNumber * 271L xor st.sequenceNumber * 17L)
                val hand = GolYaPoochBotAi.chooseHideHand(safe, botId, botDifficulty, rng)
                hideGol(hand)
            }
            GolYaPoochPhase.GUESSING -> {
                val botId = st.guesserPlayerId.takeIf { it in botPlayerIds } ?: return false
                val safe = st.redactedForViewer(botId)
                val rng = Random(st.roundNumber * 389L xor st.sequenceNumber * 29L)
                when (val action = GolYaPoochBotAi.chooseGuessAction(safe, botId, botDifficulty, rng)) {
                    is GolYaPoochBotGuessAction.GuessGol -> guessGol(action.handIndex, action.useTakZarb)
                    is GolYaPoochBotGuessAction.EliminatePooch -> eliminatePooch(action.handIndex)
                }
            }
            else -> false
        }
    }
}
