package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.battleship.BattleshipBotAi
import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipMatchState
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipStateMachine
import com.example.game.battleship.GridCell
import com.example.game.battleship.PlacedShip
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameTransitionOutcome
import com.example.governance.PlayerId
import kotlin.random.Random

/**
 * اجرای آفلاین تک‌گوشی (Pass-and-Play با پرده حریم خصوصی) و تک‌نفره با هوش مصنوعی (Solo-AI)
 * برای بازی #۱۸: «نبرد دریایی».
 */
internal class PassAndPlayBattleshipRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: BattleshipRulesConfig = BattleshipRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = BattleshipStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed,
        matchId = if (botPlayerIds.isNotEmpty()) "solo-battleship" else "pnp-battleship"
    )

    init {
        // Pre-place any bot fleet smartly right away in Solo-AI mode
        for (botId in botPlayerIds) {
            if (sm.state.isParticipant(botId)) {
                val rng = Random(matchSeed.contentHashCode().toLong() xor botId.value.hashCode().toLong())
                val fleet = BattleshipBotAi.placeFleetSmart(rulesConfig, rng)
                sm.applyCommandForActor(
                    actorPlayerId = botId,
                    command = BattleshipCommand.SubmitPlacement(fleet, nowLogicalMs = 1L)
                )
            }
        }
    }

    val state: BattleshipMatchState
        get() = sm.state

    val isSoloMode: Boolean
        get() = botPlayerIds.isNotEmpty()

    val humanPlayerId: PlayerId?
        get() = if (isSoloMode) orderedPlayerIds.firstOrNull { it !in botPlayerIds } else null

    /**
     * تعیین بازیکن فعلی و کلید پرده حریم خصوصی:
     * در دو نفره یک‌گوشی، هم بین چیدمان دو بازیکن و هم بین نوبت شلیک دو بازیکن
     * کلید محرمانه یکتایی ایجاد می‌شود تا هیچ بازیکنی ناوگان حریف را نبیند.
     */
    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        return when (st.phase) {
            BattleshipPhase.PLACEMENT -> {
                val p1Ready = st.boardOf(st.playerOneId).isReady
                val p2Ready = st.boardOf(st.playerTwoId).isReady
                val placer = when {
                    !p1Ready -> st.playerOneId
                    !p2Ready -> st.playerTwoId
                    else -> st.activePlayerId
                }
                val isHumanPlacer = placer !in botPlayerIds
                val needsPrivacy = !isSoloMode && isHumanPlacer
                PassAndPlayRunnerRouting(
                    activePlayerId = placer,
                    pendingPrivacyPlayerId = if (needsPrivacy) placer else null,
                    secretContextKey = if (needsPrivacy) "bs-place-${placer.value}" else null,
                    modeLabelFa = "چیدمان ناوگان",
                    isMatchFinished = false
                )
            }
            BattleshipPhase.BATTLE -> {
                val activeId = st.activePlayerId
                val isBotTurn = activeId in botPlayerIds
                val needsPrivacy = !isSoloMode && !isBotTurn
                PassAndPlayRunnerRouting(
                    activePlayerId = activeId,
                    pendingPrivacyPlayerId = if (needsPrivacy) activeId else null,
                    secretContextKey = if (needsPrivacy) "bs-turn-${st.turnNumber}-${activeId.value}" else null,
                    modeLabelFa = when {
                        isBotTurn -> "هدف‌گیری ربات..."
                        st.config.variant.isSalvo -> "شلیک رگباری"
                        else -> "نوبت شلیک"
                    },
                    isMatchFinished = false
                )
            }
            BattleshipPhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = st.winnerPlayerId ?: st.activePlayerId,
                pendingPrivacyPlayerId = null,
                secretContextKey = null,
                modeLabelFa = "پایان نبرد",
                isMatchFinished = true
            )
        }
    }

    /**
     * نسخه سانسورشده وضعیت برای نمایش امن به بازیکن فعلی.
     */
    fun redactedStateFor(viewerPlayerId: PlayerId?): BattleshipMatchState =
        sm.state.redactedForViewer(viewerPlayerId)

    fun submitPlacement(actor: PlayerId, ships: List<PlacedShip>): Boolean {
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BattleshipCommand.SubmitPlacement(
                ships = ships,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun fireShot(row: Int, col: Int): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BattleshipCommand.FireShot(
                row = row,
                col = col,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun fireSalvo(targets: List<GridCell>): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BattleshipCommand.FireSalvo(
                targets = targets,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun useSonar(centerRow: Int, centerCol: Int): Boolean {
        val actor = sm.state.activePlayerId
        val outcome = sm.applyCommandForActor(
            actorPlayerId = actor,
            command = BattleshipCommand.UseSonar(
                centerRow = centerRow,
                centerCol = centerCol,
                nowLogicalMs = sm.state.lastEventLogicalMs + 1L
            )
        )
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    fun resign() {
        val st = sm.state
        val actor = if (isSoloMode) humanPlayerId ?: st.activePlayerId else st.activePlayerId
        onOutcome(
            sm.applyCommandForActor(
                actorPlayerId = actor,
                command = BattleshipCommand.Resign(st.lastEventLogicalMs + 1L)
            )
        )
    }

    /**
     * اجرای یک قدم هوشمند ربات در حالت Solo-AI.
     * خروجی true نشان می‌دهد ربات یک حرکت (اسکن سونار یا شلیک) انجام داده است.
     */
    fun stepBotTurn(): Boolean {
        val st = sm.state
        if (st.phase != BattleshipPhase.BATTLE) return false
        val botId = st.activePlayerId.takeIf { it in botPlayerIds } ?: return false
        val opponentId = st.opponentOf(botId) ?: return false
        val safeEnemyView = st.boardOf(opponentId).redactedForOpponent(revealAll = false)
        val rng = Random(st.sequenceNumber * 97L xor botId.value.hashCode().toLong())

        val sonar = BattleshipBotAi.chooseSonarTarget(
            config = st.config,
            enemyView = safeEnemyView,
            ownSonarCharges = st.boardOf(botId).sonarChargesRemaining,
            difficulty = botDifficulty,
            rng = rng
        )
        if (sonar != null) {
            return useSonar(sonar.row, sonar.col)
        }

        if (st.config.variant.isSalvo) {
            val count = st.currentSalvoCount(botId)
            val targets = BattleshipBotAi.chooseSalvoTargets(
                config = st.config,
                enemyView = safeEnemyView,
                shotCount = count,
                difficulty = botDifficulty,
                rng = rng
            )
            return if (targets.isNotEmpty()) fireSalvo(targets) else false
        }

        val target = BattleshipBotAi.chooseShot(
            config = st.config,
            enemyView = safeEnemyView,
            difficulty = botDifficulty,
            rng = rng
        ) ?: return false
        return fireShot(target.row, target.col)
    }
}
