package com.example.ui.passandplay

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeCommand
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeRulesConfig
import com.example.game.pantomime.PantomimeState
import com.example.game.pantomime.PantomimeStateMachine
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * اجرای آفلاین تک‌گوشی (Pass-and-Play) برای بازی «پانتومیم» با حفظ حریم خصوصی در مرحله
 * پیش‌نمایش اجراکننده ([PantomimePhase.ACTOR_PREVIEW]) و تایمر منطقی قطعی.
 */
internal class PassAndPlayPantomimeRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    rulesConfig: PantomimeRulesConfig = PantomimeRulesConfig(),
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val nextLogicalMs: () -> Long,
    private val onOutcome: (GameTransitionOutcome) -> Unit,
    private val onErrorFa: (String) -> Unit
) {
    private val sm = PantomimeStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed
    )
    private val firedTimerTurnNumbers = HashSet<Int>()

    val state: PantomimeState
        get() = sm.state

    fun computeRouting(unlockedSecretContextKey: String?): PassAndPlayRunnerRouting {
        val st = sm.state
        val fallbackPid = orderedPlayerIds.firstOrNull() ?: PlayerId("pnp_0")
        val actorId = st.activeActorPlayerId ?: fallbackPid
        return when (st.phase) {
            PantomimePhase.TEAM_SETUP -> PassAndPlayRunnerRouting(
                activePlayerId = actorId,
                modeLabelFa = "چیدمان تیم‌ها"
            )
            PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY -> PassAndPlayRunnerRouting(
                activePlayerId = actorId,
                modeLabelFa = "انتخاب دسته و سختی"
            )
            PantomimePhase.ACTOR_PREVIEW -> {
                val ctxKey = "pantomime:preview:${st.matchId}:t${st.turnNumber}"
                val locked = unlockedSecretContextKey != ctxKey
                PassAndPlayRunnerRouting(
                    activePlayerId = actorId,
                    pendingPrivacyPlayerId = if (locked) actorId else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = "نمایش محرمانه واژه"
                )
            }
            PantomimePhase.ACTING_LIVE -> PassAndPlayRunnerRouting(
                activePlayerId = actorId,
                modeLabelFa = "در حال اجرا"
            )
            PantomimePhase.TURN_SUMMARY -> PassAndPlayRunnerRouting(
                activePlayerId = actorId,
                modeLabelFa = "نتیجه نوبت"
            )
            PantomimePhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = actorId,
                modeLabelFa = "پایان مسابقه",
                isMatchFinished = true
            )
        }
    }

    fun assignPlayerToTeam(playerId: PlayerId, targetTeamId: String) {
        val st = sm.state
        if (st.phase != PantomimePhase.TEAM_SETUP) return
        val currentMap = LinkedHashMap<String, MutableList<PlayerId>>()
        st.teams.forEach { team ->
            currentMap[team.teamId] = team.memberPlayerIds.toMutableList()
        }
        val targetList = currentMap[targetTeamId] ?: return
        if (playerId in targetList) return
        currentMap.values.forEach { it.remove(playerId) }
        targetList.add(playerId)

        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.AssignTeams(
                actorPlayerId = actor,
                teamAssignments = currentMap.mapValues { it.value.toList() },
                teamNamesFa = st.teams.associate { it.teamId to it.nameFa },
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun changeTeamCount(teamCount: Int) {
        val st = sm.state
        if (st.phase != PantomimePhase.TEAM_SETUP) return
        val activePlayers = orderedPlayerIds.filter { st.seats[it]?.isActive == true }
        val maxSupported = (activePlayers.size / 2).coerceIn(PantomimeConstants.MIN_TEAMS, PantomimeConstants.MAX_TEAMS)
        val safeCount = teamCount.coerceIn(PantomimeConstants.MIN_TEAMS, maxSupported)
        if (safeCount == st.teams.size) return

        val teamIds = (1..safeCount).map { "team_$it" }
        val assignments = LinkedHashMap<String, MutableList<PlayerId>>()
        teamIds.forEach { assignments[it] = mutableListOf() }
        activePlayers.forEachIndexed { idx, pid ->
            assignments[teamIds[idx % safeCount]]?.add(pid)
        }
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.AssignTeams(
                actorPlayerId = actor,
                teamAssignments = assignments.mapValues { it.value.toList() },
                teamNamesFa = emptyMap(),
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun startMatch() {
        val st = sm.state
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.StartMatch(
                actorPlayerId = actor,
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun selectCategoryAndDifficulty(category: PantomimeCategory, difficulty: PantomimeDifficulty) {
        val st = sm.state
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.SelectCategoryAndDifficulty(
                actorPlayerId = actor,
                category = category,
                difficulty = difficulty,
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun swapWord() {
        val st = sm.state
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.SwapWord(
                actorPlayerId = actor,
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun startActingTimer(logicalNowMs: Long) {
        val st = sm.state
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.StartActingTimer(
                actorPlayerId = actor,
                logicalNowMs = maxOf(logicalNowMs, st.lastEventLogicalMs + 1L)
            )
        )
    }

    fun markWordGuessed(logicalNowMs: Long) {
        val st = sm.state
        val actorId = st.activeActorPlayerId
        val activeTeamId = st.activeTeam?.teamId
        val judge = st.seats.values.firstOrNull {
            it.isActive && it.playerId != actorId && it.teamId != activeTeamId
        }?.playerId
            ?: orderedPlayerIds.firstOrNull { it != actorId && st.seats[it]?.isActive == true }
            ?: return
        apply(
            PantomimeCommand.MarkWordGuessed(
                judgePlayerId = judge,
                logicalNowMs = maxOf(logicalNowMs, st.lastEventLogicalMs + 1L)
            )
        )
    }

    fun recordFoul(reasonFa: String = "خطای اجرا") {
        val st = sm.state
        val actorId = st.activeActorPlayerId
        val activeTeamId = st.activeTeam?.teamId
        val judge = st.seats.values.firstOrNull {
            it.isActive && it.playerId != actorId && it.teamId != activeTeamId
        }?.playerId
            ?: orderedPlayerIds.firstOrNull { it != actorId && st.seats[it]?.isActive == true }
            ?: return
        apply(
            PantomimeCommand.RecordFoul(
                judgePlayerId = judge,
                reasonFa = reasonFa,
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun skipTurn() {
        val st = sm.state
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.SkipTurn(
                actorPlayerId = actor,
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun advanceNextTurn() {
        val st = sm.state
        val actor = st.activeActorPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        apply(
            PantomimeCommand.AdvanceNextTurn(
                actorPlayerId = actor,
                nowLogicalMs = nextLogicalMs()
            )
        )
    }

    fun expireTimerIfDue(logicalClockMs: Long): Boolean {
        val st = sm.state
        if (st.phase != PantomimePhase.ACTING_LIVE) return false
        val deadline = st.turnDeadlineLogicalMs ?: return false
        if (logicalClockMs < deadline) return false
        if (st.turnNumber in firedTimerTurnNumbers) return false

        val outcome = sm.applyCommand(
            nextContext(),
            nextActionId("pantomime-expire"),
            PantomimeCommand.ExpireTurnTimer(
                expectedTurnNumber = st.turnNumber,
                logicalNowMs = maxOf(logicalClockMs, deadline)
            )
        )
        onOutcome(outcome)
        if (outcome is GameTransitionOutcome.Rejected) {
            onErrorFa(outcome.reason)
            return false
        }
        firedTimerTurnNumbers.add(st.turnNumber)
        return true
    }

    private fun apply(cmd: PantomimeCommand) {
        onOutcome(sm.applyCommand(nextContext(), nextActionId("pantomime"), cmd))
    }
}
