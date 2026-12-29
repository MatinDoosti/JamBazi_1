package com.example.game.pantomime

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * ماشین وضعیت ۱۰۰٪ قطعی و خالص Kotlin برای بازی دورهمی «پانتومیم».
 *
 * ضمانت‌ها:
 * - بدون وابستگی به `System.currentTimeMillis()` — تمام زمان‌بندی‌ها صرفاً با ساعت منطقی ورودی.
 * - تقسیم متوازن ۲ تا ۴ تیم، چرخش عادلانه اجراکننده درون هر تیم پیش از تکرار نوبت.
 * - عدم تکرار واژه در طول مسابقه تا اتمام کامل استخر هر دسته/سطح، همراه با تعویض یک‌باره اختیاری در فاز پیش‌نمایش.
 * - کنترل سخت‌گیرانه خطاها، انقضای زودهنگام تایمر و محاسبه دقیق برنده، تساوی و بازیکن برتر (MVP).
 */
class PantomimeStateMachine(
    config: PantomimeRulesConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    private val matchSeed: ByteArray
) : GameSessionStateMachine<PantomimeState, PantomimeCommand> {

    override val gameId: String = PantomimeConstants.GAME_ID

    private var _state: PantomimeState
    private val appliedActionIds = LinkedHashSet<ActionId>()

    init {
        val sortedParticipants = initialParticipants
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
        val participantMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(sortedParticipants.size)
        for (p in sortedParticipants) {
            participantMap[p.playerId] = p
        }

        val matchId = deriveMatchId(matchSeed)
        val rngSeed = deriveLongSeed(matchSeed, "JAMBAZI-PANTOMIME-RNG-V1")
        val activeParticipants = sortedParticipants.filter { it.isActive }

        if (activeParticipants.size < PantomimeConstants.MIN_PLAYERS) {
            _state = PantomimeState(
                matchId = matchId,
                config = config,
                phase = PantomimePhase.MATCH_FINISHED,
                participants = participantMap,
                teams = emptyList(),
                seats = emptyMap(),
                rngSeed = rngSeed,
                finishReason = PantomimeFinishReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
        } else {
            val safeTeamCount = config.teamCount
                .coerceIn(PantomimeConstants.MIN_TEAMS, PantomimeConstants.MAX_TEAMS)
                .coerceAtMost(activeParticipants.size / 2)
                .coerceAtLeast(PantomimeConstants.MIN_TEAMS)

            val shuffledPlayers = deterministicShuffle(
                items = activeParticipants.map { it.playerId },
                matchSeed = matchSeed,
                domain = "JAMBAZI-PANTOMIME-TEAMS-V1"
            )
            val teams = buildAutoBalancedTeams(shuffledPlayers, safeTeamCount)
            val seats = buildSeats(participantMap, teams)
            val safeConfig = config.copy(teamCount = safeTeamCount)

            _state = PantomimeState(
                matchId = matchId,
                config = safeConfig,
                phase = PantomimePhase.TEAM_SETUP,
                participants = participantMap,
                teams = teams,
                seats = seats,
                roundNumber = 1,
                turnNumber = 1,
                activeTeamIndex = 0,
                activeActorPlayerId = teams.firstOrNull()?.memberPlayerIds?.firstOrNull(),
                turnDurationSec = safeConfig.turnDurationSec,
                rngSeed = rngSeed,
                rngStep = 0
            )
        }
    }

    override val state: PantomimeState
        get() = _state

    override val isMatchFinished: Boolean
        get() = _state.phase == PantomimePhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = _state.playerStandings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: PantomimeCommand
    ): GameTransitionOutcome {
        if (!appliedActionIds.add(actionId)) {
            return GameTransitionOutcome.Rejected("DUPLICATE_ACTION_ID")
        }
        val outcome = when (command) {
            is PantomimeCommand.AssignTeams -> handleAssignTeams(context, command)
            is PantomimeCommand.StartMatch -> handleStartMatch(context, command)
            is PantomimeCommand.SelectCategoryAndDifficulty -> handleSelectCategoryAndDifficulty(command)
            is PantomimeCommand.SwapWord -> handleSwapWord(command)
            is PantomimeCommand.StartActingTimer -> handleStartActingTimer(command)
            is PantomimeCommand.RecordFoul -> handleRecordFoul(command)
            is PantomimeCommand.MarkWordGuessed -> handleMarkWordGuessed(command)
            is PantomimeCommand.SkipTurn -> handleSkipTurn(context, command)
            is PantomimeCommand.ExpireTurnTimer -> handleExpireTurnTimer(command)
            is PantomimeCommand.AdvanceNextTurn -> handleAdvanceNextTurn(context, command)
        }
        if (outcome is GameTransitionOutcome.Rejected) {
            appliedActionIds.remove(actionId)
        }
        return outcome
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        val current = _state
        val existing = current.participants[playerId] ?: return null
        if (existing.status == newStatus) return null

        val updatedParticipants = LinkedHashMap(current.participants)
        updatedParticipants[playerId] = existing.copy(status = newStatus)

        val updatedSeats = LinkedHashMap(current.seats)
        updatedSeats[playerId]?.let { seat ->
            updatedSeats[playerId] = seat.copy(isActive = newStatus == ParticipantStatus.ACTIVE)
        }

        if (current.phase == PantomimePhase.MATCH_FINISHED) {
            _state = current.copy(participants = updatedParticipants, seats = updatedSeats)
            return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED_POST_MATCH")
        }

        val isPermanentLeave = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        if (isPermanentLeave) {
            val nonDepartedCount = updatedParticipants.values.count {
                it.status != ParticipantStatus.LEFT && it.status != ParticipantStatus.KICKED
            }
            val anyEmptyTeam = current.teams.any { team ->
                team.memberPlayerIds.none { memberId ->
                    val st = updatedParticipants[memberId]?.status
                    st != null && st != ParticipantStatus.LEFT && st != ParticipantStatus.KICKED
                }
            }
            if (nonDepartedCount < PantomimeConstants.MIN_PLAYERS || (current.teams.isNotEmpty() && anyEmptyTeam)) {
                _state = finalizeMatch(
                    base = current.copy(participants = updatedParticipants, seats = updatedSeats),
                    reason = PantomimeFinishReason.INSUFFICIENT_ACTIVE_PLAYERS,
                    endedEarly = false
                )
                return GameTransitionOutcome.Applied("MATCH_FINISHED_INSUFFICIENT_PLAYERS")
            }
        }

        if (current.activeActorPlayerId == playerId && newStatus != ParticipantStatus.ACTIVE) {
            val activeTeam = current.activeTeam
            val replacementActor = activeTeam?.let {
                nextActiveMember(it.memberPlayerIds, updatedParticipants, startIndex = it.nextActorCursor)
                    ?: nextNonDepartedMember(it.memberPlayerIds, updatedParticipants, startIndex = it.nextActorCursor)
            }
            _state = current.copy(
                participants = updatedParticipants,
                seats = updatedSeats,
                activeActorPlayerId = replacementActor ?: current.activeActorPlayerId
            )
            return GameTransitionOutcome.Applied("ACTOR_HANDOFF_ON_LEAVE")
        }

        _state = current.copy(participants = updatedParticipants, seats = updatedSeats)
        return GameTransitionOutcome.Applied("PARTICIPANT_STATUS_UPDATED")
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        val current = _state
        if (current.phase == PantomimePhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("ALREADY_FINISHED")
        }
        _state = finalizeMatch(
            base = current,
            reason = PantomimeFinishReason.EARLY_TERMINATION,
            endedEarly = true
        )
        return GameTransitionOutcome.Applied("MATCH_EARLY_TERMINATED")
    }

    private fun handleAssignTeams(
        context: GameSessionContext,
        cmd: PantomimeCommand.AssignTeams
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.TEAM_SETUP) {
            return GameTransitionOutcome.Rejected("NOT_IN_TEAM_SETUP")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (context.humanHostPlayerId != null && cmd.actorPlayerId != context.humanHostPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_HOST_CAN_ASSIGN_TEAMS")
        }

        val sortedEntries = cmd.teamAssignments.entries.sortedBy { it.key }
        if (sortedEntries.size !in PantomimeConstants.MIN_TEAMS..PantomimeConstants.MAX_TEAMS) {
            return GameTransitionOutcome.Rejected("INVALID_TEAM_COUNT")
        }

        val activeIds = current.participants.values.filter { it.isActive }.map { it.playerId }.toSet()
        val seen = LinkedHashSet<PlayerId>()
        val teams = ArrayList<PantomimeTeam>(sortedEntries.size)

        sortedEntries.forEachIndexed { index, (teamId, members) ->
            if (teamId.isBlank()) return GameTransitionOutcome.Rejected("BLANK_TEAM_ID")
            if (members.isEmpty()) return GameTransitionOutcome.Rejected("EMPTY_TEAM")
            for (memberId in members) {
                if (memberId !in activeIds) {
                    return GameTransitionOutcome.Rejected("UNKNOWN_OR_INACTIVE_MEMBER")
                }
                if (!seen.add(memberId)) {
                    return GameTransitionOutcome.Rejected("DUPLICATE_TEAM_MEMBER")
                }
            }
            val customName = cmd.teamNamesFa[teamId]?.trim()?.takeIf { it.isNotEmpty() }
            teams += PantomimeTeam(
                teamId = teamId,
                nameFa = customName ?: defaultTeamName(index),
                colorToken = defaultTeamColor(index),
                memberPlayerIds = members.toList()
            )
        }

        if (seen.size != activeIds.size) {
            return GameTransitionOutcome.Rejected("UNASSIGNED_ACTIVE_PLAYERS")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        _state = current.copy(
            config = current.config.copy(teamCount = teams.size),
            teams = teams,
            seats = buildSeats(current.participants, teams),
            activeTeamIndex = 0,
            activeActorPlayerId = teams.first().memberPlayerIds.first(),
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("TEAMS_ASSIGNED_${teams.size}")
    }

    private fun handleStartMatch(
        context: GameSessionContext,
        cmd: PantomimeCommand.StartMatch
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.TEAM_SETUP) {
            return GameTransitionOutcome.Rejected("NOT_IN_TEAM_SETUP")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (context.humanHostPlayerId != null && cmd.actorPlayerId != context.humanHostPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_HOST_CAN_START_MATCH")
        }
        if (current.teams.size !in PantomimeConstants.MIN_TEAMS..PantomimeConstants.MAX_TEAMS) {
            return GameTransitionOutcome.Rejected("INVALID_TEAM_COUNT")
        }
        val firstTeam = current.teams.first()
        val firstActor = nextActiveMember(firstTeam.memberPlayerIds, current.participants, 0)
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ACTOR")

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        _state = current.copy(
            phase = PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY,
            roundNumber = 1,
            turnNumber = 1,
            activeTeamIndex = 0,
            activeActorPlayerId = firstActor,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("MATCH_STARTED")
    }

    private fun handleSelectCategoryAndDifficulty(
        cmd: PantomimeCommand.SelectCategoryAndDifficulty
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY) {
            return GameTransitionOutcome.Rejected("NOT_IN_PICK_PHASE")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.category !in current.config.enabledCategories) {
            return GameTransitionOutcome.Rejected("CATEGORY_DISABLED")
        }

        val drawSeed = mixSeed(current.rngSeed, current.rngStep)
        val word = PantomimeWordBank.drawWord(
            category = cmd.category,
            difficulty = cmd.difficulty,
            usedWordIds = current.usedWordIds,
            seed = drawSeed
        )
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val durationSec = current.config.durationSecFor(cmd.difficulty)

        _state = current.copy(
            phase = PantomimePhase.ACTOR_PREVIEW,
            selectedCategory = cmd.category,
            selectedDifficulty = cmd.difficulty,
            currentWord = word,
            usedSwapThisTurn = false,
            turnDurationSec = durationSec,
            turnStartedAtLogicalMs = null,
            turnDeadlineLogicalMs = null,
            foulsThisTurn = 0,
            foulReasonsThisTurn = emptyList(),
            usedWordIds = current.usedWordIds + word.id,
            rngStep = current.rngStep + 1,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("WORD_DRAWN_${cmd.difficulty.wireCode.uppercase()}")
    }

    private fun handleSwapWord(cmd: PantomimeCommand.SwapWord): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.ACTOR_PREVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_ACTOR_PREVIEW")
        }
        if (cmd.actorPlayerId != current.activeActorPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_ACTIVE_ACTOR_CAN_SWAP")
        }
        if (!current.config.allowOneWordSwap) {
            return GameTransitionOutcome.Rejected("WORD_SWAP_DISABLED")
        }
        if (current.usedSwapThisTurn) {
            return GameTransitionOutcome.Rejected("WORD_SWAP_ALREADY_USED")
        }
        val category = current.selectedCategory
            ?: return GameTransitionOutcome.Rejected("NO_SELECTED_CATEGORY")
        val difficulty = current.selectedDifficulty
            ?: return GameTransitionOutcome.Rejected("NO_SELECTED_DIFFICULTY")
        val previousWord = current.currentWord
            ?: return GameTransitionOutcome.Rejected("NO_CURRENT_WORD")

        val swapSeed = mixSeed(current.rngSeed, current.rngStep)
        val newWord = PantomimeWordBank.drawWord(
            category = category,
            difficulty = difficulty,
            usedWordIds = current.usedWordIds,
            seed = swapSeed,
            excludeWordId = previousWord.id
        )
        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)

        _state = current.copy(
            currentWord = newWord,
            usedSwapThisTurn = true,
            usedWordIds = current.usedWordIds + newWord.id,
            rngStep = current.rngStep + 1,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("WORD_SWAPPED")
    }

    private fun handleStartActingTimer(cmd: PantomimeCommand.StartActingTimer): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.ACTOR_PREVIEW) {
            return GameTransitionOutcome.Rejected("NOT_IN_ACTOR_PREVIEW")
        }
        if (cmd.actorPlayerId != current.activeActorPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_ACTIVE_ACTOR_CAN_START_TIMER")
        }
        if (current.currentWord == null) {
            return GameTransitionOutcome.Rejected("NO_CURRENT_WORD")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.logicalNowMs)
        val deadline = effectiveNow + current.turnDurationSec * 1_000L

        _state = current.copy(
            phase = PantomimePhase.ACTING_LIVE,
            turnStartedAtLogicalMs = effectiveNow,
            turnDeadlineLogicalMs = deadline,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("ACTING_TIMER_STARTED")
    }

    private fun handleRecordFoul(cmd: PantomimeCommand.RecordFoul): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.ACTING_LIVE) {
            return GameTransitionOutcome.Rejected("NOT_IN_ACTING_LIVE")
        }
        val judge = current.participants[cmd.judgePlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!judge.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.judgePlayerId == current.activeActorPlayerId) {
            return GameTransitionOutcome.Rejected("ACTOR_CANNOT_SELF_FOUL")
        }
        val activeTeamId = current.activeTeam?.teamId
        val judgeTeamId = current.seats[cmd.judgePlayerId]?.teamId
        if (current.teams.size > 1 && activeTeamId != null && judgeTeamId == activeTeamId) {
            return GameTransitionOutcome.Rejected("TEAMMATE_CANNOT_JUDGE_FOUL")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val newFouls = current.foulsThisTurn + 1
        val cleanedReason = cmd.reasonFa.replace('\r', ' ').replace('\n', ' ').trim().take(80)
        val updatedReasons = if (cleanedReason.isNotEmpty()) {
            current.foulReasonsThisTurn + cleanedReason
        } else {
            current.foulReasonsThisTurn
        }

        if (newFouls >= current.config.maxFoulsPerTurn) {
            val penalty = if (current.config.applyFoulPenaltyPoint) {
                -PantomimeConstants.FOUL_PENALTY_POINTS
            } else {
                0
            }
            return completeTurn(
                current = current.copy(
                    foulsThisTurn = newFouls,
                    foulReasonsThisTurn = updatedReasons
                ),
                outcome = PantomimeTurnOutcome.FAILED_FOULS,
                pointsAwarded = penalty,
                effectiveNow = effectiveNow,
                appliedSummary = "TURN_FAILED_FOULS"
            )
        }

        _state = current.copy(
            foulsThisTurn = newFouls,
            foulReasonsThisTurn = updatedReasons,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("FOUL_RECORDED_$newFouls")
    }

    private fun handleMarkWordGuessed(cmd: PantomimeCommand.MarkWordGuessed): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.ACTING_LIVE) {
            return GameTransitionOutcome.Rejected("NOT_IN_ACTING_LIVE")
        }
        val judge = current.participants[cmd.judgePlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!judge.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.judgePlayerId == current.activeActorPlayerId) {
            return GameTransitionOutcome.Rejected("ACTOR_CANNOT_SELF_JUDGE")
        }
        val activeTeamId = current.activeTeam?.teamId
        val judgeTeamId = current.seats[cmd.judgePlayerId]?.teamId
        if (current.teams.size > 1 && activeTeamId != null && judgeTeamId == activeTeamId) {
            return GameTransitionOutcome.Rejected("TEAMMATE_CANNOT_JUDGE_GUESS")
        }
        val difficulty = current.selectedDifficulty
            ?: return GameTransitionOutcome.Rejected("NO_SELECTED_DIFFICULTY")

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.logicalNowMs)
        return completeTurn(
            current = current,
            outcome = PantomimeTurnOutcome.GUESSED_CORRECT,
            pointsAwarded = difficulty.points,
            effectiveNow = effectiveNow,
            appliedSummary = "WORD_GUESSED_${difficulty.points}PTS"
        )
    }

    private fun handleSkipTurn(
        context: GameSessionContext,
        cmd: PantomimeCommand.SkipTurn
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.ACTOR_PREVIEW && current.phase != PantomimePhase.ACTING_LIVE) {
            return GameTransitionOutcome.Rejected("CANNOT_SKIP_IN_CURRENT_PHASE")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        val isAuthorized = cmd.actorPlayerId == current.activeActorPlayerId ||
            (context.humanHostPlayerId != null && cmd.actorPlayerId == context.humanHostPlayerId)
        if (!isAuthorized) {
            return GameTransitionOutcome.Rejected("ONLY_ACTIVE_ACTOR_CAN_SKIP")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        return completeTurn(
            current = current,
            outcome = PantomimeTurnOutcome.SKIPPED,
            pointsAwarded = 0,
            effectiveNow = effectiveNow,
            appliedSummary = "TURN_SKIPPED"
        )
    }

    private fun handleExpireTurnTimer(cmd: PantomimeCommand.ExpireTurnTimer): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.ACTING_LIVE) {
            return GameTransitionOutcome.Rejected("NOT_IN_ACTING_LIVE")
        }
        if (cmd.expectedTurnNumber != current.turnNumber) {
            return GameTransitionOutcome.Rejected("STALE_TURN_NUMBER")
        }
        val deadline = current.turnDeadlineLogicalMs
            ?: return GameTransitionOutcome.Rejected("TURN_TIMER_NOT_STARTED")
        if (cmd.logicalNowMs < deadline) {
            return GameTransitionOutcome.Rejected("TURN_TIMER_NOT_EXPIRED")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.logicalNowMs)
        return completeTurn(
            current = current,
            outcome = PantomimeTurnOutcome.TIME_EXPIRED,
            pointsAwarded = 0,
            effectiveNow = effectiveNow,
            appliedSummary = "TURN_TIMER_EXPIRED"
        )
    }

    private fun handleAdvanceNextTurn(
        context: GameSessionContext,
        cmd: PantomimeCommand.AdvanceNextTurn
    ): GameTransitionOutcome {
        val current = _state
        if (current.phase != PantomimePhase.TURN_SUMMARY) {
            return GameTransitionOutcome.Rejected("NOT_IN_TURN_SUMMARY")
        }
        val actor = current.participants[cmd.actorPlayerId]
            ?: return GameTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!actor.isActive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        val activeTeamId = current.activeTeam?.teamId
        val actorTeamId = current.seats[cmd.actorPlayerId]?.teamId
        val isAuthorized = cmd.actorPlayerId == current.activeActorPlayerId ||
            (activeTeamId != null && actorTeamId == activeTeamId) ||
            (context.humanHostPlayerId != null && cmd.actorPlayerId == context.humanHostPlayerId)
        if (!isAuthorized) {
            return GameTransitionOutcome.Rejected("NOT_AUTHORIZED_TO_ADVANCE_TURN")
        }

        val effectiveNow = maxOf(current.lastEventLogicalMs, cmd.nowLogicalMs)
        val activeTeam = current.activeTeam
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_TEAM")

        val updatedTeams = current.teams.toMutableList()
        val updatedActiveTeam = activeTeam.copy(
            turnsCompleted = activeTeam.turnsCompleted + 1,
            nextActorCursor = (activeTeam.nextActorCursor + 1) % activeTeam.memberPlayerIds.size
        )
        updatedTeams[current.activeTeamIndex] = updatedActiveTeam

        val allTeamsFinished = updatedTeams.all { it.turnsCompleted >= current.config.roundsPerTeam }
        if (allTeamsFinished) {
            _state = finalizeMatch(
                base = current.copy(
                    teams = updatedTeams,
                    lastEventLogicalMs = effectiveNow
                ),
                reason = PantomimeFinishReason.ROUNDS_COMPLETED,
                endedEarly = false
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED")
        }

        val nextTeamIndex = (current.activeTeamIndex + 1) % updatedTeams.size
        val nextTeam = updatedTeams[nextTeamIndex]
        val nextActor = nextActiveMember(
            members = nextTeam.memberPlayerIds,
            participants = current.participants,
            startIndex = nextTeam.nextActorCursor
        ) ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_NEXT_ACTOR")

        val nextRound = updatedTeams.minOf { it.turnsCompleted } + 1

        _state = current.copy(
            phase = PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY,
            teams = updatedTeams,
            roundNumber = nextRound,
            turnNumber = current.turnNumber + 1,
            activeTeamIndex = nextTeamIndex,
            activeActorPlayerId = nextActor,
            selectedCategory = null,
            selectedDifficulty = null,
            currentWord = null,
            usedSwapThisTurn = false,
            turnDurationSec = current.config.turnDurationSec,
            turnStartedAtLogicalMs = null,
            turnDeadlineLogicalMs = null,
            foulsThisTurn = 0,
            foulReasonsThisTurn = emptyList(),
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied("ADVANCED_TO_TURN_${current.turnNumber + 1}")
    }

    private fun completeTurn(
        current: PantomimeState,
        outcome: PantomimeTurnOutcome,
        pointsAwarded: Int,
        effectiveNow: Long,
        appliedSummary: String
    ): GameTransitionOutcome {
        val activeTeam = current.activeTeam
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_TEAM")
        val actorId = current.activeActorPlayerId
            ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ACTOR")
        val word = current.currentWord
            ?: return GameTransitionOutcome.Rejected("NO_CURRENT_WORD")

        val remainingSec = if (outcome == PantomimeTurnOutcome.TIME_EXPIRED) {
            0
        } else {
            current.remainingTurnSeconds(effectiveNow) ?: current.turnDurationSec
        }

        val record = PantomimeTurnRecord(
            turnNumber = current.turnNumber,
            roundNumber = current.roundNumber,
            teamId = activeTeam.teamId,
            actorPlayerId = actorId,
            word = word,
            outcome = outcome,
            pointsAwarded = pointsAwarded,
            foulsCount = current.foulsThisTurn,
            remainingSeconds = remainingSec,
            durationSeconds = current.turnDurationSec,
            swappedWord = current.usedSwapThisTurn,
            foulReasonsFa = current.foulReasonsThisTurn,
            finishedAtLogicalMs = effectiveNow
        )

        val updatedTeams = current.teams.toMutableList()
        updatedTeams[current.activeTeamIndex] = activeTeam.copy(
            score = activeTeam.score + pointsAwarded
        )

        val updatedSeats = LinkedHashMap(current.seats)
        val existingSeat = updatedSeats[actorId]
        if (existingSeat != null) {
            updatedSeats[actorId] = existingSeat.copy(
                actedTurns = existingSeat.actedTurns + 1,
                guessedTurns = existingSeat.guessedTurns + if (outcome == PantomimeTurnOutcome.GUESSED_CORRECT) 1 else 0,
                pointsEarned = existingSeat.pointsEarned + pointsAwarded,
                foulsCommitted = existingSeat.foulsCommitted + current.foulsThisTurn
            )
        }

        _state = current.copy(
            phase = PantomimePhase.TURN_SUMMARY,
            teams = updatedTeams,
            seats = updatedSeats,
            turnStartedAtLogicalMs = null,
            turnDeadlineLogicalMs = null,
            lastTurnRecord = record,
            turnHistory = current.turnHistory + record,
            lastEventLogicalMs = effectiveNow
        )
        return GameTransitionOutcome.Applied(appliedSummary)
    }

    private fun finalizeMatch(
        base: PantomimeState,
        reason: PantomimeFinishReason,
        endedEarly: Boolean
    ): PantomimeState {
        val correctByTeam = base.turnHistory
            .filter { it.outcome == PantomimeTurnOutcome.GUESSED_CORRECT }
            .groupingBy { it.teamId }
            .eachCount()

        val sortedTeams = base.teams.sortedWith(
            compareByDescending<PantomimeTeam> { it.score }
                .thenByDescending { correctByTeam[it.teamId] ?: 0 }
                .thenBy { it.teamId }
        )
        val teamStandings = ArrayList<PantomimeTeamStanding>(sortedTeams.size)
        var currentRank = 1
        var prevScore: Int? = null
        var prevCorrect: Int? = null
        sortedTeams.forEachIndexed { index, team ->
            val teamCorrect = correctByTeam[team.teamId] ?: 0
            val pScore = prevScore
            val pCorrect = prevCorrect
            if (pScore != null && pCorrect != null && (team.score < pScore || teamCorrect < pCorrect)) {
                currentRank = index + 1
            }
            teamStandings += PantomimeTeamStanding(
                teamId = team.teamId,
                nameFa = team.nameFa,
                score = team.score,
                rank = currentRank,
                correctGuesses = teamCorrect
            )
            prevScore = team.score
            prevCorrect = teamCorrect
        }

        val winningTeamIds = teamStandings
            .filter { it.rank == 1 }
            .mapTo(LinkedHashSet()) { it.teamId }
        val isTie = winningTeamIds.size > 1

        val activeSeats = base.seats.values.toList()
        val maxPointsEarned = activeSeats.maxOfOrNull { it.pointsEarned } ?: 0
        val mvpPlayerIds = if (maxPointsEarned > 0) {
            val topScorers = activeSeats.filter { it.pointsEarned == maxPointsEarned }
            val maxGuesses = topScorers.maxOf { it.guessedTurns }
            val bestGuessers = topScorers.filter { it.guessedTurns == maxGuesses }
            val minFouls = bestGuessers.minOf { it.foulsCommitted }
            bestGuessers.filter { it.foulsCommitted == minFouls }
                .mapTo(LinkedHashSet()) { it.playerId }
        } else {
            emptySet()
        }

        val teamRankById = teamStandings.associate { it.teamId to it.rank }
        val teamScoreById = base.teams.associate { it.teamId to it.score }
        val sortedParticipants = base.participants.values.sortedWith(
            compareBy<GameParticipantSnapshot> {
                val tid = base.seats[it.playerId]?.teamId
                teamRankById[tid] ?: (base.teams.size + 1)
            }
                .thenByDescending { base.seats[it.playerId]?.pointsEarned ?: 0 }
                .thenBy { it.joinOrder }
                .thenBy { it.playerId.value }
        )
        val playerStandings = sortedParticipants.map { p ->
            val tid = base.seats[p.playerId]?.teamId
            PlayerMatchStanding(
                playerId = p.playerId,
                totalScore = teamScoreById[tid] ?: 0,
                rank = teamRankById[tid] ?: (base.teams.size + 1)
            )
        }

        return base.copy(
            phase = PantomimePhase.MATCH_FINISHED,
            activeActorPlayerId = null,
            turnStartedAtLogicalMs = null,
            turnDeadlineLogicalMs = null,
            teamStandings = teamStandings,
            winningTeamIds = winningTeamIds,
            isTie = isTie,
            mvpPlayerIds = mvpPlayerIds,
            playerStandings = playerStandings,
            endedEarly = endedEarly,
            finishReason = reason
        )
    }

    companion object {
        private val DEFAULT_TEAM_NAMES_FA = listOf("تیم الف", "تیم ب", "تیم ج", "تیم د")
        private val DEFAULT_TEAM_COLORS = listOf("crimson", "cobalt", "emerald", "amber")

        private fun defaultTeamName(index: Int): String =
            DEFAULT_TEAM_NAMES_FA.getOrElse(index) { "تیم ${index + 1}" }

        private fun defaultTeamColor(index: Int): String =
            DEFAULT_TEAM_COLORS.getOrElse(index) { "crimson" }

        private fun buildAutoBalancedTeams(
            orderedPlayerIds: List<PlayerId>,
            teamCount: Int
        ): List<PantomimeTeam> {
            val buckets = List(teamCount) { ArrayList<PlayerId>() }
            orderedPlayerIds.forEachIndexed { idx, pid ->
                buckets[idx % teamCount].add(pid)
            }
            return buckets.mapIndexed { idx, members ->
                PantomimeTeam(
                    teamId = "team_${idx + 1}",
                    nameFa = defaultTeamName(idx),
                    colorToken = defaultTeamColor(idx),
                    memberPlayerIds = members.toList()
                )
            }
        }

        private fun buildSeats(
            participants: Map<PlayerId, GameParticipantSnapshot>,
            teams: List<PantomimeTeam>
        ): Map<PlayerId, PantomimePlayerSeat> {
            val map = LinkedHashMap<PlayerId, PantomimePlayerSeat>(participants.size)
            for (team in teams) {
                for (pid in team.memberPlayerIds) {
                    val snap = participants[pid] ?: continue
                    map[pid] = PantomimePlayerSeat(
                        playerId = pid,
                        displayName = snap.displayName,
                        teamId = team.teamId,
                        isActive = snap.isActive
                    )
                }
            }
            return map
        }

        private fun nextActiveMember(
            members: List<PlayerId>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            startIndex: Int
        ): PlayerId? {
            if (members.isEmpty()) return null
            val safeStart = ((startIndex % members.size) + members.size) % members.size
            for (offset in members.indices) {
                val candidate = members[(safeStart + offset) % members.size]
                if (participants[candidate]?.isActive == true) {
                    return candidate
                }
            }
            return null
        }

        private fun nextNonDepartedMember(
            members: List<PlayerId>,
            participants: Map<PlayerId, GameParticipantSnapshot>,
            startIndex: Int
        ): PlayerId? {
            if (members.isEmpty()) return null
            val safeStart = ((startIndex % members.size) + members.size) % members.size
            for (offset in members.indices) {
                val candidate = members[(safeStart + offset) % members.size]
                val status = participants[candidate]?.status
                if (status != null && status != ParticipantStatus.LEFT && status != ParticipantStatus.KICKED) {
                    return candidate
                }
            }
            return null
        }

        private fun deriveMatchId(matchSeed: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(matchSeed)
            val hex = digest.take(6).joinToString("") { b -> "%02x".format(b.toInt() and 0xFF) }
            return "pm-$hex"
        }

        private fun deriveLongSeed(matchSeed: ByteArray, domain: String): Long {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(domain.toByteArray(Charsets.UTF_8))
            digest.update(matchSeed)
            return ByteBuffer.wrap(digest.digest()).order(ByteOrder.BIG_ENDIAN).long
        }

        private fun mixSeed(baseSeed: Long, step: Int): Long {
            var z = baseSeed xor (step.toLong() * -7046029254386353131L)
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            return z xor (z ushr 31)
        }

        fun <T> deterministicShuffle(
            items: List<T>,
            matchSeed: ByteArray,
            domain: String
        ): List<T> {
            val list = items.toMutableList()
            if (list.size <= 1) return list
            val domainBytes = domain.toByteArray(Charsets.UTF_8)
            for (i in list.size - 1 downTo 1) {
                val j = deterministicIndex(matchSeed, domainBytes, i, i + 1)
                if (i != j) {
                    val tmp = list[i]
                    list[i] = list[j]
                    list[j] = tmp
                }
            }
            return list.toList()
        }

        private fun deterministicIndex(
            seed: ByteArray,
            domainBytes: ByteArray,
            step: Int,
            boundExclusive: Int
        ): Int {
            val baos = ByteArrayOutputStream()
            DataOutputStream(baos).use { out ->
                out.write(domainBytes)
                out.writeInt(seed.size)
                out.write(seed)
                out.writeInt(step)
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(baos.toByteArray())
            val unsigned = ((digest[0].toInt() and 0xFF).toLong() shl 24) or
                ((digest[1].toInt() and 0xFF).toLong() shl 16) or
                ((digest[2].toInt() and 0xFF).toLong() shl 8) or
                (digest[3].toInt() and 0xFF).toLong()
            return (unsigned % boundExclusive.toLong()).toInt()
        }
    }
}
