package com.example.game.mafia

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.PlayerMatchStanding
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت خالص و ۱۰۰٪ قطعی برای بازی «مافیا بدون راوی».
 *
 * ناوردای امنیتی:
 * - هیچ نقش مخفی بازیکن زنده یا هدف شب در وضعیت عمومی [MafiaMatchState] ذخیره نمی‌شود.
 * - پایان بازی (برد شهروندان با `aliveMafia == 0` یا برد مافیا با `aliveMafia >= aliveCitizens`)
 *   با راستی‌آزمایی قطعی SHA-256 روی `revealCommitmentHash` انجام می‌شود.
 * - بازیکنان حذف‌شده، آرای تکراری و فرمان‌های خارج از فاز به‌طور اکید رد می‌شوند.
 */
class MafiaStateMachine(
    private val config: MafiaConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<MafiaMatchState, MafiaCommand> {

    override val gameId: String = MafiaConstants.GAME_ID

    private val appliedActions = LinkedHashSet<ActionId>()

    override var state: MafiaMatchState = createInitialState(config, initialParticipants, matchSeed)
        private set

    override val isMatchFinished: Boolean
        get() = state.isMatchFinished

    override val finalStandings: List<PlayerMatchStanding>
        get() = state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: MafiaCommand
    ): GameTransitionOutcome {
        if (!appliedActions.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_ID_IGNORED")
        }
        syncParticipants(context)
        if (state.isMatchFinished) {
            return GameTransitionOutcome.Rejected("MATCH_ALREADY_FINISHED")
        }

        return when (command) {
            is MafiaCommand.CommitSealedRoleDeal -> handleCommitSealedRoleDeal(command)
            is MafiaCommand.AcknowledgeRoleSeen -> handleAcknowledgeRoleSeen(command)
            is MafiaCommand.ExpireRoleRevealGrace -> handleExpireRoleRevealGrace(command)
            is MafiaCommand.AdvanceDiscussion -> handleAdvanceDiscussion(command)
            is MafiaCommand.ExpireDiscussionTimer -> handleExpireDiscussionTimer(command)
            is MafiaCommand.CastDayVote -> handleCastDayVote(command)
            is MafiaCommand.FinalizeDayVoting -> handleFinalizeDayVoting(command)
            is MafiaCommand.FinishDefense -> handleFinishDefense(command)
            is MafiaCommand.CastEliminationVote -> handleCastEliminationVote(command)
            is MafiaCommand.FinalizeEliminationVote -> handleFinalizeEliminationVote(command)
            is MafiaCommand.CommitDayEliminationResult -> handleCommitDayEliminationResult(context, command)
            is MafiaCommand.SubmitSealedNightAction -> handleSubmitSealedNightAction(command)
            is MafiaCommand.ExpireNightActionsTimer -> handleExpireNightActionsTimer(command)
            is MafiaCommand.CommitNightResolution -> handleCommitNightResolution(context, command)
            is MafiaCommand.AdvanceAfterMorningReport -> handleAdvanceAfterMorningReport(command)
            is MafiaCommand.ExpireMorningReportTimer -> handleExpireMorningReportTimer(command)
            is MafiaCommand.CancelDealerUnavailable -> handleCancelDealerUnavailable(command)
        }
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        syncParticipants(context)
        if (state.isMatchFinished) return null

        val isLeaving = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED
        if (isLeaving && playerId == state.dealerPlayerId && state.phase != MafiaPhase.DEALING_PENDING) {
            state = state.copy(dealerUnavailable = true)
        }

        val activeAlive = state.eligibleAliveActivePlayerIds()
        if (activeAlive.size < 3 && state.phase != MafiaPhase.DEALING_PENDING) {
            state = state.copy(
                phase = MafiaPhase.FINISHED,
                terminationReason = MafiaTerminationReason.INSUFFICIENT_ACTIVE_PLAYERS,
                standings = computeStandings(emptySet(), emptySet())
            )
            return GameTransitionOutcome.Applied("MAFIA_FINISHED_INSUFFICIENT_PLAYERS")
        }

        return when (state.phase) {
            MafiaPhase.ROLE_REVEAL -> {
                if (activeAlive.isNotEmpty() && activeAlive.all { it in state.acknowledgedPlayers }) {
                    enterDayDiscussion(state.dayRound, state.lastEventLogicalMs, "ROLE_REVEAL_ADVANCED_ON_LEAVE")
                } else {
                    null
                }
            }
            MafiaPhase.DAY_DISCUSSION -> {
                val majority = (activeAlive.size / 2) + 1
                if (activeAlive.isNotEmpty() && activeAlive.count { it in state.discussionSkipVotes } >= majority) {
                    enterDayVoting(state.lastEventLogicalMs, "DISCUSSION_SKIPPED_ON_LEAVE")
                } else {
                    null
                }
            }
            MafiaPhase.DAY_VOTING -> {
                if (state.pendingDayEliminationPlayerId == null &&
                    activeAlive.isNotEmpty() &&
                    activeAlive.all { it in state.dayVotesByVoter }
                ) {
                    resolveDayVoting(state.lastEventLogicalMs)
                } else {
                    null
                }
            }
            MafiaPhase.DEFENSE -> {
                val nominee = state.nominatedPlayerId
                val speaker = state.defenseSpeakerPlayerId
                if (nominee == null || nominee !in activeAlive || (speaker != null && speaker !in activeAlive)) {
                    state = state.copy(
                        lastDayOutcomeSummaryFa = "نامزد حذف از بازی خارج شد؛ شب آغاز می‌شود."
                    )
                    enterNightActions(state.lastEventLogicalMs, "DEFENSE_NOMINEE_LEFT_NIGHT_STARTED")
                } else {
                    null
                }
            }
            MafiaPhase.ELIMINATION_VOTE -> {
                if (state.pendingDayEliminationPlayerId != null) {
                    null
                } else {
                    val nominee = state.nominatedPlayerId
                    if (nominee == null || nominee !in activeAlive) {
                        state = state.copy(
                            lastDayOutcomeSummaryFa = "نامزد حذف از بازی خارج شد؛ شب آغاز می‌شود."
                        )
                        enterNightActions(state.lastEventLogicalMs, "ELIMINATION_NOMINEE_LEFT_NIGHT_STARTED")
                    } else {
                        val voters = activeAlive - nominee
                        if (voters.isNotEmpty() && voters.all { it in state.eliminationVotesByVoter }) {
                            resolveEliminationVote(nominee, state.lastEventLogicalMs)
                        } else {
                            null
                        }
                    }
                }
            }
            MafiaPhase.NIGHT_ACTIONS -> {
                if (activeAlive.isNotEmpty() && activeAlive.all { it in state.sealedNightActionsByPlayer }) {
                    state = state.copy(
                        phase = MafiaPhase.NIGHT_RESOLVE_PENDING,
                        phaseDeadlineLogicalMs = 0L
                    )
                    GameTransitionOutcome.Applied("NIGHT_RESOLVE_READY_ON_LEAVE")
                } else {
                    null
                }
            }
            MafiaPhase.MORNING_REPORT -> {
                val requiredAcks = if (activeAlive.size <= 2) 1 else (activeAlive.size / 2) + 1
                if (activeAlive.isNotEmpty() && activeAlive.count { it in state.morningReportAckPlayers } >= requiredAcks) {
                    enterDayDiscussion(
                        round = state.dayRound + 1,
                        nowMs = state.lastEventLogicalMs,
                        summary = "MORNING_REPORT_ADVANCED_ON_LEAVE_DAY_${state.dayRound + 1}_STARTED"
                    )
                } else {
                    null
                }
            }
            else -> null
        }
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        syncParticipants(context)
        state = state.copy(
            phase = MafiaPhase.FINISHED,
            terminationReason = MafiaTerminationReason.EARLY_TERMINATION,
            standings = computeStandings(emptySet(), emptySet())
        )
        return GameTransitionOutcome.Applied("MAFIA_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Command Handlers
    // -------------------------------------------------------------------------

    private fun handleCommitSealedRoleDeal(cmd: MafiaCommand.CommitSealedRoleDeal): GameTransitionOutcome {
        if (state.phase != MafiaPhase.DEALING_PENDING) {
            return GameTransitionOutcome.Rejected("NOT_IN_DEALING_PENDING")
        }
        val activeIds = state.activePlayerIds
        if (activeIds.size !in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
            return GameTransitionOutcome.Rejected("INVALID_ACTIVE_PLAYER_COUNT")
        }
        if (cmd.dealerPlayerId !in activeIds) {
            return GameTransitionOutcome.Rejected("DEALER_NOT_ACTIVE")
        }
        if (cmd.revealCommitmentHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
            return GameTransitionOutcome.Rejected("INVALID_COMMITMENT_HASH_LENGTH")
        }
        if (cmd.dealerSealedRevealEnvelope.isEmpty()) {
            return GameTransitionOutcome.Rejected("EMPTY_DEALER_REVEAL_ENVELOPE")
        }
        if (cmd.sealedRoleCardsByPlayer.keys.any { it !in activeIds }) {
            return GameTransitionOutcome.Rejected("UNEXPECTED_SEALED_CARD_KEYS")
        }
        for (pid in activeIds) {
            val ct = cmd.sealedRoleCardsByPlayer[pid]
            if (ct == null || ct.isEmpty()) {
                return GameTransitionOutcome.Rejected("MISSING_SEALED_CARD_FOR_${pid.value}")
            }
        }
        val copiedCards = LinkedHashMap<PlayerId, ByteArray>(activeIds.size)
        for (pid in activeIds) {
            copiedCards[pid] = cmd.sealedRoleCardsByPlayer.getValue(pid).copyOf()
        }
        state = state.copy(
            phase = MafiaPhase.ROLE_REVEAL,
            dealerPlayerId = cmd.dealerPlayerId,
            sealedRoleCardsByPlayer = copiedCards,
            dealerSealedRevealEnvelope = cmd.dealerSealedRevealEnvelope.copyOf(),
            revealCommitmentHash = cmd.revealCommitmentHash.copyOf(),
            roleRevealStartedAtLogicalMs = cmd.nowLogicalMs,
            roleRevealGraceDeadlineLogicalMs = cmd.nowLogicalMs + config.roleRevealGraceMs,
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            phaseDeadlineLogicalMs = cmd.nowLogicalMs + config.roleRevealGraceMs,
            acknowledgedPlayers = emptySet(),
            alivePlayerIds = activeIds.toSet(),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MAFIA_SEALED_ROLE_DEAL_COMMITTED")
    }

    private fun handleAcknowledgeRoleSeen(cmd: MafiaCommand.AcknowledgeRoleSeen): GameTransitionOutcome {
        if (state.phase != MafiaPhase.ROLE_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_ROLE_REVEAL")
        }
        val activeAlive = state.eligibleAliveActivePlayerIds()
        if (cmd.playerId !in activeAlive) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        val updatedAck = state.acknowledgedPlayers + cmd.playerId
        if (activeAlive.all { it in updatedAck }) {
            state = state.copy(acknowledgedPlayers = updatedAck)
            return enterDayDiscussion(
                round = 1,
                nowMs = cmd.nowLogicalMs,
                summary = "ALL_ROLES_ACKNOWLEDGED_DAY_1_STARTED"
            )
        }
        state = state.copy(
            acknowledgedPlayers = updatedAck,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MAFIA_ROLE_ACKNOWLEDGED_${cmd.playerId.value}")
    }

    private fun handleExpireRoleRevealGrace(cmd: MafiaCommand.ExpireRoleRevealGrace): GameTransitionOutcome {
        if (state.phase != MafiaPhase.ROLE_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_ROLE_REVEAL")
        }
        if (cmd.nowLogicalMs < state.roleRevealGraceDeadlineLogicalMs) {
            return GameTransitionOutcome.Rejected("ROLE_REVEAL_GRACE_NOT_EXPIRED")
        }
        return enterDayDiscussion(
            round = 1,
            nowMs = cmd.nowLogicalMs,
            summary = "ROLE_REVEAL_GRACE_EXPIRED_DAY_1_STARTED"
        )
    }

    private fun handleAdvanceDiscussion(cmd: MafiaCommand.AdvanceDiscussion): GameTransitionOutcome {
        if (state.phase != MafiaPhase.DAY_DISCUSSION) {
            return GameTransitionOutcome.Rejected("NOT_IN_DAY_DISCUSSION")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        val eligible = state.eligibleAliveActivePlayerIds()
        if (cmd.actorPlayerId !in eligible) {
            return GameTransitionOutcome.Rejected("DEAD_OR_INACTIVE_PLAYER")
        }
        val updatedSkips = state.discussionSkipVotes + cmd.actorPlayerId
        val majority = (eligible.size / 2) + 1
        if (updatedSkips.size >= majority) {
            return enterDayVoting(cmd.nowLogicalMs, "DISCUSSION_SKIPPED_TO_VOTING")
        }
        state = state.copy(
            discussionSkipVotes = updatedSkips,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("DISCUSSION_SKIP_VOTE_${cmd.actorPlayerId.value}")
    }

    private fun handleExpireDiscussionTimer(cmd: MafiaCommand.ExpireDiscussionTimer): GameTransitionOutcome {
        if (state.phase != MafiaPhase.DAY_DISCUSSION) {
            return GameTransitionOutcome.Rejected("NOT_IN_DAY_DISCUSSION")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        if (cmd.nowLogicalMs < state.phaseDeadlineLogicalMs) {
            return GameTransitionOutcome.Rejected("DISCUSSION_TIMER_NOT_EXPIRED")
        }
        return enterDayVoting(cmd.nowLogicalMs, "DISCUSSION_EXPIRED_TO_VOTING")
    }

    private fun handleCastDayVote(cmd: MafiaCommand.CastDayVote): GameTransitionOutcome {
        if (state.phase != MafiaPhase.DAY_VOTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_DAY_VOTING")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        if (state.pendingDayEliminationPlayerId != null) {
            return GameTransitionOutcome.Rejected("AWAITING_DAY_ELIMINATION_COMMIT")
        }
        val eligible = state.eligibleAliveActivePlayerIds()
        if (cmd.voterPlayerId !in eligible) {
            return GameTransitionOutcome.Rejected("VOTER_DEAD_OR_INACTIVE")
        }
        if (cmd.voterPlayerId in state.dayVotesByVoter) {
            return GameTransitionOutcome.Rejected("DUPLICATE_DAY_VOTE")
        }
        val target = cmd.targetPlayerId
        if (target != null) {
            if (target !in eligible) {
                return GameTransitionOutcome.Rejected("TARGET_DEAD_OR_INACTIVE")
            }
            if (target == cmd.voterPlayerId) {
                return GameTransitionOutcome.Rejected("CANNOT_VOTE_FOR_SELF")
            }
        }
        val updatedVotes = state.dayVotesByVoter.toMutableMap().apply {
            put(cmd.voterPlayerId, target)
        }
        state = state.copy(
            dayVotesByVoter = updatedVotes,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return if (eligible.all { it in updatedVotes }) {
            resolveDayVoting(cmd.nowLogicalMs)
        } else {
            GameTransitionOutcome.Applied("DAY_VOTE_CAST_${cmd.voterPlayerId.value}")
        }
    }

    private fun handleFinalizeDayVoting(cmd: MafiaCommand.FinalizeDayVoting): GameTransitionOutcome {
        if (state.phase != MafiaPhase.DAY_VOTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_DAY_VOTING")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        if (state.pendingDayEliminationPlayerId != null) {
            return GameTransitionOutcome.Rejected("AWAITING_DAY_ELIMINATION_COMMIT")
        }
        val eligible = state.eligibleAliveActivePlayerIds()
        val allVoted = eligible.all { it in state.dayVotesByVoter }
        if (!allVoted) {
            if (!cmd.forceOnTimeout) {
                return GameTransitionOutcome.Rejected("NOT_ALL_PLAYERS_VOTED")
            }
            if (cmd.nowLogicalMs < state.phaseDeadlineLogicalMs) {
                return GameTransitionOutcome.Rejected("DAY_VOTING_TIMER_NOT_EXPIRED")
            }
        }
        return resolveDayVoting(cmd.nowLogicalMs)
    }

    private fun handleFinishDefense(cmd: MafiaCommand.FinishDefense): GameTransitionOutcome {
        if (state.phase != MafiaPhase.DEFENSE) {
            return GameTransitionOutcome.Rejected("NOT_IN_DEFENSE")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        val eligible = state.eligibleAliveActivePlayerIds()
        if (cmd.actorPlayerId !in eligible) {
            return GameTransitionOutcome.Rejected("DEAD_OR_INACTIVE_PLAYER")
        }
        val speaker = state.defenseSpeakerPlayerId
        val timedOut = cmd.nowLogicalMs >= state.phaseDeadlineLogicalMs
        if (cmd.actorPlayerId != speaker && !timedOut) {
            return GameTransitionOutcome.Rejected("ONLY_SPEAKER_CAN_FINISH_DEFENSE_EARLY")
        }
        state = state.copy(
            phase = MafiaPhase.ELIMINATION_VOTE,
            eliminationVotesByVoter = emptyMap(),
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            phaseDeadlineLogicalMs = cmd.nowLogicalMs + config.dayVotingMs,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ELIMINATION_VOTE_STARTED")
    }

    private fun handleCastEliminationVote(cmd: MafiaCommand.CastEliminationVote): GameTransitionOutcome {
        if (state.phase != MafiaPhase.ELIMINATION_VOTE) {
            return GameTransitionOutcome.Rejected("NOT_IN_ELIMINATION_VOTE")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        if (state.pendingDayEliminationPlayerId != null) {
            return GameTransitionOutcome.Rejected("AWAITING_DAY_ELIMINATION_COMMIT")
        }
        val nominee = state.nominatedPlayerId ?: return GameTransitionOutcome.Rejected("NO_NOMINATED_PLAYER")
        val eligible = state.eligibleAliveActivePlayerIds()
        if (cmd.voterPlayerId !in eligible) {
            return GameTransitionOutcome.Rejected("VOTER_DEAD_OR_INACTIVE")
        }
        if (cmd.voterPlayerId == nominee) {
            return GameTransitionOutcome.Rejected("NOMINEE_CANNOT_VOTE_ON_SELF")
        }
        if (cmd.voterPlayerId in state.eliminationVotesByVoter) {
            return GameTransitionOutcome.Rejected("DUPLICATE_ELIMINATION_VOTE")
        }
        val updatedVotes = state.eliminationVotesByVoter.toMutableMap().apply {
            put(cmd.voterPlayerId, cmd.approveElimination)
        }
        state = state.copy(
            eliminationVotesByVoter = updatedVotes,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        val voters = eligible - nominee
        return if (voters.all { it in updatedVotes }) {
            resolveEliminationVote(nominee, cmd.nowLogicalMs)
        } else {
            GameTransitionOutcome.Applied("ELIMINATION_VOTE_CAST_${cmd.voterPlayerId.value}")
        }
    }

    private fun handleFinalizeEliminationVote(cmd: MafiaCommand.FinalizeEliminationVote): GameTransitionOutcome {
        if (state.phase != MafiaPhase.ELIMINATION_VOTE) {
            return GameTransitionOutcome.Rejected("NOT_IN_ELIMINATION_VOTE")
        }
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        if (state.pendingDayEliminationPlayerId != null) {
            return GameTransitionOutcome.Rejected("AWAITING_DAY_ELIMINATION_COMMIT")
        }
        val nominee = state.nominatedPlayerId ?: return GameTransitionOutcome.Rejected("NO_NOMINATED_PLAYER")
        val voters = state.eligibleAliveActivePlayerIds() - nominee
        val allVoted = voters.all { it in state.eliminationVotesByVoter }
        if (!allVoted) {
            if (!cmd.forceOnTimeout) {
                return GameTransitionOutcome.Rejected("NOT_ALL_PLAYERS_VOTED")
            }
            if (cmd.nowLogicalMs < state.phaseDeadlineLogicalMs) {
                return GameTransitionOutcome.Rejected("ELIMINATION_VOTE_TIMER_NOT_EXPIRED")
            }
        }
        return resolveEliminationVote(nominee, cmd.nowLogicalMs)
    }

    private fun handleCommitDayEliminationResult(
        context: GameSessionContext,
        cmd: MafiaCommand.CommitDayEliminationResult
    ): GameTransitionOutcome {
        if (cmd.dayRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        val pendingId = state.pendingDayEliminationPlayerId
            ?: return GameTransitionOutcome.Rejected("NO_PENDING_DAY_ELIMINATION")
        if (pendingId != cmd.eliminatedPlayerId) {
            return GameTransitionOutcome.Rejected("DAY_ELIMINATION_PLAYER_MISMATCH")
        }
        if (!config.revealEliminatedRole && cmd.revealedRole != null) {
            return GameTransitionOutcome.Rejected("ROLE_REVEAL_DISABLED")
        }
        if (config.revealEliminatedRole && cmd.revealedRole == null) {
            return GameTransitionOutcome.Rejected("REVEALED_ROLE_REQUIRED")
        }

        val updatedElims = state.eliminatedHistory + MafiaEliminationRecord(
            playerId = cmd.eliminatedPlayerId,
            roundNumber = cmd.dayRound,
            isDayElimination = true,
            revealedRole = cmd.revealedRole,
            eliminatedAtLogicalMs = cmd.nowLogicalMs
        )
        val updatedAlive = state.alivePlayerIds - cmd.eliminatedPlayerId
        val playerName = state.participants[cmd.eliminatedPlayerId]?.displayName ?: cmd.eliminatedPlayerId.value
        val roleSuffix = cmd.revealedRole?.let { " (نقش: ${it.titleFa})" } ?: ""
        val summaryFa = "$playerName با رأی روز حذف شد$roleSuffix."

        if (cmd.finalRevealPayload != null) {
            val verifyError = verifyFinalReveal(
                context = context,
                revealPayload = cmd.finalRevealPayload,
                salt = cmd.salt,
                eliminatedHistory = updatedElims,
                aliveAfter = updatedAlive
            )
            if (verifyError != null) {
                return GameTransitionOutcome.Rejected(verifyError)
            }
            val eligibleAliveAfter = updatedAlive.filterTo(LinkedHashSet()) { it in state.activePlayerIds }
            val winnerResult = evaluateWinnerFromRoles(cmd.finalRevealPayload.roleByPlayerId, eligibleAliveAfter)
                ?: return GameTransitionOutcome.Rejected("GAME_NOT_OVER_FOR_FINAL_REVEAL")
            return finishWithWinner(
                winnerTeam = winnerResult.first,
                reason = winnerResult.second,
                roleByPlayerId = cmd.finalRevealPayload.roleByPlayerId,
                updatedAlive = updatedAlive,
                updatedElims = updatedElims,
                summaryFa = summaryFa,
                nowMs = cmd.nowLogicalMs,
                morningReport = null,
                sealedDetectiveReport = null
            )
        }

        state = state.copy(
            alivePlayerIds = updatedAlive,
            eliminatedHistory = updatedElims,
            pendingDayEliminationPlayerId = null,
            nominatedPlayerId = null,
            defenseSpeakerPlayerId = null,
            dayVotesByVoter = emptyMap(),
            eliminationVotesByVoter = emptyMap(),
            lastDayOutcomeSummaryFa = summaryFa,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return enterNightActions(cmd.nowLogicalMs, "DAY_ELIMINATION_COMMITTED_NIGHT_STARTED")
    }

    private fun handleSubmitSealedNightAction(cmd: MafiaCommand.SubmitSealedNightAction): GameTransitionOutcome {
        if (state.phase != MafiaPhase.NIGHT_ACTIONS) {
            return GameTransitionOutcome.Rejected("NOT_IN_NIGHT_ACTIONS")
        }
        if (cmd.nightRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("NIGHT_ROUND_MISMATCH")
        }
        val eligible = state.eligibleAliveActivePlayerIds()
        if (cmd.actorPlayerId !in eligible) {
            return GameTransitionOutcome.Rejected("DEAD_OR_INACTIVE_PLAYER")
        }
        if (cmd.actorPlayerId in state.sealedNightActionsByPlayer) {
            return GameTransitionOutcome.Rejected("NIGHT_ACTION_ALREADY_SUBMITTED")
        }
        if (cmd.sealedActionPayload.isEmpty()) {
            return GameTransitionOutcome.Rejected("EMPTY_SEALED_NIGHT_ACTION")
        }
        val updated = LinkedHashMap<PlayerId, ByteArray>(state.sealedNightActionsByPlayer.size + 1)
        for ((k, v) in state.sealedNightActionsByPlayer) updated[k] = v
        updated[cmd.actorPlayerId] = cmd.sealedActionPayload.copyOf()

        if (eligible.all { it in updated }) {
            state = state.copy(
                phase = MafiaPhase.NIGHT_RESOLVE_PENDING,
                sealedNightActionsByPlayer = updated,
                phaseDeadlineLogicalMs = 0L,
                lastEventLogicalMs = cmd.nowLogicalMs
            )
            return GameTransitionOutcome.Applied("ALL_NIGHT_ACTIONS_RECEIVED_RESOLVE_PENDING")
        }
        state = state.copy(
            sealedNightActionsByPlayer = updated,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("SEALED_NIGHT_ACTION_SUBMITTED_${cmd.actorPlayerId.value}")
    }

    private fun handleExpireNightActionsTimer(cmd: MafiaCommand.ExpireNightActionsTimer): GameTransitionOutcome {
        if (state.phase != MafiaPhase.NIGHT_ACTIONS) {
            return GameTransitionOutcome.Rejected("NOT_IN_NIGHT_ACTIONS")
        }
        if (cmd.nightRound != state.dayRound) {
            return GameTransitionOutcome.Rejected("NIGHT_ROUND_MISMATCH")
        }
        if (cmd.nowLogicalMs < state.phaseDeadlineLogicalMs) {
            return GameTransitionOutcome.Rejected("NIGHT_ACTIONS_TIMER_NOT_EXPIRED")
        }
        state = state.copy(
            phase = MafiaPhase.NIGHT_RESOLVE_PENDING,
            phaseDeadlineLogicalMs = 0L,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("NIGHT_ACTIONS_EXPIRED_RESOLVE_PENDING")
    }

    private fun handleCommitNightResolution(
        context: GameSessionContext,
        cmd: MafiaCommand.CommitNightResolution
    ): GameTransitionOutcome {
        if (state.phase != MafiaPhase.NIGHT_RESOLVE_PENDING) {
            return GameTransitionOutcome.Rejected("NOT_IN_NIGHT_RESOLVE_PENDING")
        }
        if (cmd.nightRound != state.dayRound || cmd.morningReport.roundNumber != state.dayRound) {
            return GameTransitionOutcome.Rejected("NIGHT_ROUND_MISMATCH")
        }
        val elims = cmd.morningReport.eliminatedPlayerIds
        if (elims.toSet().size != elims.size) {
            return GameTransitionOutcome.Rejected("DUPLICATE_ELIMINATED_PLAYER_IN_REPORT")
        }
        if (!elims.all { it in state.alivePlayerIds }) {
            return GameTransitionOutcome.Rejected("ELIMINATED_PLAYER_NOT_ALIVE")
        }
        if (cmd.morningReport.wasQuietNight != elims.isEmpty()) {
            return GameTransitionOutcome.Rejected("QUIET_NIGHT_FLAG_MISMATCH")
        }
        if (!config.revealEliminatedRole && cmd.morningReport.revealedRolesByPlayerId.isNotEmpty()) {
            return GameTransitionOutcome.Rejected("ROLE_REVEAL_DISABLED")
        }
        if (config.revealEliminatedRole && elims.any { it !in cmd.morningReport.revealedRolesByPlayerId }) {
            return GameTransitionOutcome.Rejected("REVEALED_ROLE_REQUIRED")
        }

        val updatedElims = state.eliminatedHistory + elims.map { pid ->
            MafiaEliminationRecord(
                playerId = pid,
                roundNumber = cmd.nightRound,
                isDayElimination = false,
                revealedRole = cmd.morningReport.revealedRolesByPlayerId[pid],
                eliminatedAtLogicalMs = cmd.nowLogicalMs
            )
        }
        val updatedAlive = state.alivePlayerIds - elims.toSet()
        val updatedDetReports = if (cmd.sealedDetectiveReport != null && cmd.sealedDetectiveReport.isNotEmpty()) {
            LinkedHashMap(state.sealedDetectiveReportsByNight).apply {
                put(cmd.nightRound, cmd.sealedDetectiveReport.copyOf())
            }
        } else {
            state.sealedDetectiveReportsByNight
        }
        val updatedDealerEnv = cmd.updatedDealerSealedEnvelope?.takeIf { it.isNotEmpty() }?.copyOf()
            ?: state.dealerSealedRevealEnvelope

        if (cmd.finalRevealPayload != null) {
            val verifyError = verifyFinalReveal(
                context = context,
                revealPayload = cmd.finalRevealPayload,
                salt = cmd.salt,
                eliminatedHistory = updatedElims,
                aliveAfter = updatedAlive
            )
            if (verifyError != null) {
                return GameTransitionOutcome.Rejected(verifyError)
            }
            val eligibleAliveAfter = updatedAlive.filterTo(LinkedHashSet()) { it in state.activePlayerIds }
            val winnerResult = evaluateWinnerFromRoles(cmd.finalRevealPayload.roleByPlayerId, eligibleAliveAfter)
                ?: return GameTransitionOutcome.Rejected("GAME_NOT_OVER_FOR_FINAL_REVEAL")
            state = state.copy(dealerSealedRevealEnvelope = updatedDealerEnv)
            return finishWithWinner(
                winnerTeam = winnerResult.first,
                reason = winnerResult.second,
                roleByPlayerId = cmd.finalRevealPayload.roleByPlayerId,
                updatedAlive = updatedAlive,
                updatedElims = updatedElims,
                summaryFa = cmd.morningReport.summaryFa,
                nowMs = cmd.nowLogicalMs,
                morningReport = cmd.morningReport,
                sealedDetectiveReport = cmd.sealedDetectiveReport?.takeIf { it.isNotEmpty() }?.copyOf()
            )
        }

        state = state.copy(
            phase = MafiaPhase.MORNING_REPORT,
            alivePlayerIds = updatedAlive,
            eliminatedHistory = updatedElims,
            dealerSealedRevealEnvelope = updatedDealerEnv,
            sealedNightActionsByPlayer = emptyMap(),
            sealedDetectiveReportsByNight = updatedDetReports,
            lastMorningReport = cmd.morningReport,
            morningReportsHistory = state.morningReportsHistory + cmd.morningReport,
            morningReportAckPlayers = emptySet(),
            phaseStartedAtLogicalMs = cmd.nowLogicalMs,
            phaseDeadlineLogicalMs = cmd.nowLogicalMs + config.morningReportDurationMs,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("NIGHT_RESOLVED_MORNING_REPORT_R${cmd.nightRound}")
    }

    private fun handleAdvanceAfterMorningReport(cmd: MafiaCommand.AdvanceAfterMorningReport): GameTransitionOutcome {
        if (state.phase != MafiaPhase.MORNING_REPORT) {
            return GameTransitionOutcome.Rejected("NOT_IN_MORNING_REPORT")
        }
        if (cmd.roundNumber != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        val eligible = state.eligibleAliveActivePlayerIds()
        if (cmd.actorPlayerId !in eligible) {
            return GameTransitionOutcome.Rejected("DEAD_OR_INACTIVE_PLAYER")
        }
        val updatedAcks = state.morningReportAckPlayers + cmd.actorPlayerId
        val requiredAcks = if (eligible.size <= 2) 1 else (eligible.size / 2) + 1
        if (updatedAcks.size >= requiredAcks) {
            state = state.copy(morningReportAckPlayers = updatedAcks)
            return enterDayDiscussion(
                round = state.dayRound + 1,
                nowMs = cmd.nowLogicalMs,
                summary = "MORNING_REPORT_ADVANCED_DAY_${state.dayRound + 1}_STARTED"
            )
        }
        state = state.copy(
            morningReportAckPlayers = updatedAcks,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MORNING_REPORT_ACK_${cmd.actorPlayerId.value}")
    }

    private fun handleExpireMorningReportTimer(cmd: MafiaCommand.ExpireMorningReportTimer): GameTransitionOutcome {
        if (state.phase != MafiaPhase.MORNING_REPORT) {
            return GameTransitionOutcome.Rejected("NOT_IN_MORNING_REPORT")
        }
        if (cmd.roundNumber != state.dayRound) {
            return GameTransitionOutcome.Rejected("DAY_ROUND_MISMATCH")
        }
        if (cmd.nowLogicalMs < state.phaseDeadlineLogicalMs) {
            return GameTransitionOutcome.Rejected("MORNING_REPORT_TIMER_NOT_EXPIRED")
        }
        return enterDayDiscussion(
            round = state.dayRound + 1,
            nowMs = cmd.nowLogicalMs,
            summary = "MORNING_REPORT_EXPIRED_DAY_${state.dayRound + 1}_STARTED"
        )
    }

    private fun handleCancelDealerUnavailable(cmd: MafiaCommand.CancelDealerUnavailable): GameTransitionOutcome {
        if (!state.dealerUnavailable) {
            return GameTransitionOutcome.Rejected("DEALER_IS_AVAILABLE")
        }
        state = state.copy(
            phase = MafiaPhase.FINISHED,
            terminationReason = MafiaTerminationReason.DEALER_UNAVAILABLE,
            standings = computeStandings(emptySet(), emptySet()),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MAFIA_CANCELLED_DEALER_UNAVAILABLE")
    }

    // -------------------------------------------------------------------------
    // Internal Transitions & Verification
    // -------------------------------------------------------------------------

    private fun enterDayDiscussion(round: Int, nowMs: Long, summary: String): GameTransitionOutcome {
        state = state.copy(
            phase = MafiaPhase.DAY_DISCUSSION,
            dayRound = round,
            discussionSkipVotes = emptySet(),
            dayVotesByVoter = emptyMap(),
            nominatedPlayerId = null,
            defenseSpeakerPlayerId = null,
            eliminationVotesByVoter = emptyMap(),
            pendingDayEliminationPlayerId = null,
            sealedNightActionsByPlayer = emptyMap(),
            morningReportAckPlayers = emptySet(),
            phaseStartedAtLogicalMs = nowMs,
            phaseDeadlineLogicalMs = nowMs + config.dayDiscussionMs,
            lastEventLogicalMs = nowMs
        )
        return GameTransitionOutcome.Applied(summary)
    }

    private fun enterDayVoting(nowMs: Long, summary: String): GameTransitionOutcome {
        state = state.copy(
            phase = MafiaPhase.DAY_VOTING,
            discussionSkipVotes = emptySet(),
            dayVotesByVoter = emptyMap(),
            nominatedPlayerId = null,
            defenseSpeakerPlayerId = null,
            eliminationVotesByVoter = emptyMap(),
            pendingDayEliminationPlayerId = null,
            phaseStartedAtLogicalMs = nowMs,
            phaseDeadlineLogicalMs = nowMs + config.dayVotingMs,
            lastEventLogicalMs = nowMs
        )
        return GameTransitionOutcome.Applied(summary)
    }

    private fun enterNightActions(nowMs: Long, summary: String): GameTransitionOutcome {
        state = state.copy(
            phase = MafiaPhase.NIGHT_ACTIONS,
            discussionSkipVotes = emptySet(),
            dayVotesByVoter = emptyMap(),
            nominatedPlayerId = null,
            defenseSpeakerPlayerId = null,
            eliminationVotesByVoter = emptyMap(),
            pendingDayEliminationPlayerId = null,
            sealedNightActionsByPlayer = emptyMap(),
            phaseStartedAtLogicalMs = nowMs,
            phaseDeadlineLogicalMs = nowMs + config.nightActionsMs,
            lastEventLogicalMs = nowMs
        )
        return GameTransitionOutcome.Applied(summary)
    }

    private fun resolveDayVoting(nowMs: Long): GameTransitionOutcome {
        val eligible = state.eligibleAliveActivePlayerIds()
        val counts = LinkedHashMap<PlayerId, Int>()
        for (target in state.dayVotesByVoter.values) {
            if (target != null && target in eligible) {
                counts[target] = (counts[target] ?: 0) + 1
            }
        }
        val nominationThreshold = maxOf(1, eligible.size / 2)
        val maxVotes = counts.values.maxOrNull() ?: 0
        val leaders = if (maxVotes >= nominationThreshold) {
            counts.filterValues { it == maxVotes }.keys
        } else {
            emptySet()
        }
        if (leaders.size != 1) {
            state = state.copy(
                lastDayOutcomeSummaryFa = "در رأی‌گیری روز اجماع حاصل نشد؛ کسی حذف نشد و شب آغاز می‌شود."
            )
            return enterNightActions(nowMs, "DAY_VOTE_NO_NOMINATION_NIGHT_STARTED")
        }
        val nominee = leaders.first()
        return if (config.enableDefensePhase) {
            state = state.copy(
                phase = MafiaPhase.DEFENSE,
                nominatedPlayerId = nominee,
                defenseSpeakerPlayerId = nominee,
                eliminationVotesByVoter = emptyMap(),
                phaseStartedAtLogicalMs = nowMs,
                phaseDeadlineLogicalMs = nowMs + config.defenseMs,
                lastEventLogicalMs = nowMs
            )
            GameTransitionOutcome.Applied("DAY_VOTE_NOMINATED_DEFENSE_${nominee.value}")
        } else {
            state = state.copy(
                nominatedPlayerId = nominee,
                pendingDayEliminationPlayerId = nominee,
                lastEventLogicalMs = nowMs
            )
            GameTransitionOutcome.Applied("DAY_VOTE_ELIMINATION_PENDING_${nominee.value}")
        }
    }

    private fun resolveEliminationVote(nominee: PlayerId, nowMs: Long): GameTransitionOutcome {
        val yesCount = state.eliminationVotesByVoter.values.count { it }
        val noCount = state.eliminationVotesByVoter.values.count { !it }
        return if (yesCount > noCount) {
            state = state.copy(
                pendingDayEliminationPlayerId = nominee,
                lastEventLogicalMs = nowMs
            )
            GameTransitionOutcome.Applied("ELIMINATION_VOTE_APPROVED_${nominee.value}")
        } else {
            val name = state.participants[nominee]?.displayName ?: nominee.value
            state = state.copy(
                lastDayOutcomeSummaryFa = "رأی حذف $name به تصویب نرسید؛ شب آغاز می‌شود."
            )
            enterNightActions(nowMs, "ELIMINATION_VOTE_SPARED_${nominee.value}")
        }
    }

    private fun verifyFinalReveal(
        context: GameSessionContext,
        revealPayload: MafiaRevealPayload,
        salt: ByteArray?,
        eliminatedHistory: List<MafiaEliminationRecord>,
        aliveAfter: Set<PlayerId>
    ): String? {
        if (salt == null || salt.size !in HiddenStateCommitment.MIN_SALT_BYTES..HiddenStateCommitment.MAX_SALT_BYTES) {
            return "INVALID_REVEAL_SALT"
        }
        val dealContext = HiddenDealContext(
            roomId = context.roomId,
            matchId = state.matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        val revealBytes = MafiaRevealPayloadCodec.encode(revealPayload)
        val valid = HiddenStateCommitment.verifyCommitment(
            expectedHash = state.revealCommitmentHash,
            context = dealContext,
            revealPayload = revealBytes,
            salt = salt
        )
        if (!valid) {
            return "INVALID_REVEAL_COMMITMENT"
        }
        if (!aliveAfter.all { it in revealPayload.roleByPlayerId }) {
            return "MISSING_ROLE_IN_FINAL_REVEAL"
        }
        for (elim in eliminatedHistory) {
            val trueRole = revealPayload.roleByPlayerId[elim.playerId]
                ?: return "MISSING_ELIMINATED_ROLE_IN_FINAL_REVEAL"
            if (elim.revealedRole != null && elim.revealedRole != trueRole) {
                return "ELIMINATED_ROLE_MISMATCH_WITH_COMMITMENT"
            }
        }
        return null
    }

    private fun evaluateWinnerFromRoles(
        roleByPlayerId: Map<PlayerId, MafiaRole>,
        aliveAfter: Set<PlayerId>
    ): Pair<MafiaWinnerTeam, MafiaTerminationReason>? {
        val eligibleAlive = aliveAfter.filterTo(LinkedHashSet()) { it in state.activePlayerIds }
        val aliveMafia = eligibleAlive.count { roleByPlayerId[it]?.isMafiaTeam == true }
        val aliveCitizens = eligibleAlive.count { roleByPlayerId[it]?.isMafiaTeam == false }
        return when {
            aliveMafia == 0 -> MafiaWinnerTeam.CITIZENS to MafiaTerminationReason.CITIZENS_ELIMINATED_ALL_MAFIA
            aliveMafia >= aliveCitizens -> MafiaWinnerTeam.MAFIA to MafiaTerminationReason.MAFIA_REACHED_PARITY
            else -> null
        }
    }

    private fun finishWithWinner(
        winnerTeam: MafiaWinnerTeam,
        reason: MafiaTerminationReason,
        roleByPlayerId: Map<PlayerId, MafiaRole>,
        updatedAlive: Set<PlayerId>,
        updatedElims: List<MafiaEliminationRecord>,
        summaryFa: String,
        nowMs: Long,
        morningReport: MafiaMorningReport?,
        sealedDetectiveReport: ByteArray?
    ): GameTransitionOutcome {
        val winners = roleByPlayerId.entries
            .filter { (_, role) ->
                (winnerTeam == MafiaWinnerTeam.MAFIA && role.isMafiaTeam) ||
                    (winnerTeam == MafiaWinnerTeam.CITIZENS && !role.isMafiaTeam)
            }
            .map { it.key }
            .toSet()

        val updatedDetReports = if (sealedDetectiveReport != null) {
            LinkedHashMap(state.sealedDetectiveReportsByNight).apply {
                put(state.dayRound, sealedDetectiveReport)
            }
        } else {
            state.sealedDetectiveReportsByNight
        }

        state = state.copy(
            phase = MafiaPhase.FINISHED,
            alivePlayerIds = updatedAlive,
            eliminatedHistory = updatedElims,
            pendingDayEliminationPlayerId = null,
            nominatedPlayerId = null,
            defenseSpeakerPlayerId = null,
            dayVotesByVoter = emptyMap(),
            eliminationVotesByVoter = emptyMap(),
            sealedNightActionsByPlayer = emptyMap(),
            sealedDetectiveReportsByNight = updatedDetReports,
            lastDayOutcomeSummaryFa = if (morningReport == null) summaryFa else state.lastDayOutcomeSummaryFa,
            lastMorningReport = morningReport ?: state.lastMorningReport,
            morningReportsHistory = if (morningReport != null) state.morningReportsHistory + morningReport else state.morningReportsHistory,
            finalRevealedRolesByPlayerId = LinkedHashMap(roleByPlayerId),
            winnerTeam = winnerTeam,
            terminationReason = reason,
            standings = computeStandings(winners, updatedAlive),
            phaseDeadlineLogicalMs = 0L,
            lastEventLogicalMs = nowMs
        )
        return GameTransitionOutcome.Applied("MAFIA_FINISHED_${winnerTeam.name}")
    }

    private fun computeStandings(
        winnerIds: Set<PlayerId>,
        aliveIds: Set<PlayerId>
    ): List<PlayerMatchStanding> {
        val scores = LinkedHashMap<PlayerId, Int>()
        for (pid in state.participants.keys.sortedBy { it.value }) {
            val score = if (pid in winnerIds) {
                MafiaConstants.POINTS_WINNING_TEAM +
                    if (pid in aliveIds) MafiaConstants.POINTS_SURVIVAL_BONUS else 0
            } else {
                0
            }
            scores[pid] = score
        }
        val sorted = scores.entries.sortedWith(compareByDescending<Map.Entry<PlayerId, Int>> { it.value }.thenBy { it.key.value })
        val standings = ArrayList<PlayerMatchStanding>(sorted.size)
        var lastScore: Int? = null
        var lastRank = 0
        sorted.forEachIndexed { idx, entry ->
            val rank = if (lastScore != null && entry.value == lastScore) {
                lastRank
            } else {
                idx + 1
            }
            lastScore = entry.value
            lastRank = rank
            standings += PlayerMatchStanding(
                playerId = entry.key,
                totalScore = entry.value,
                rank = rank
            )
        }
        return standings
    }

    private fun syncParticipants(context: GameSessionContext) {
        if (context.participants.isNotEmpty()) {
            state = state.copy(participants = context.participants)
        }
    }

    companion object {
        private fun createInitialState(
            config: MafiaConfig,
            initialParticipants: List<GameParticipantSnapshot>,
            matchSeed: ByteArray
        ): MafiaMatchState {
            val matchId = "mafia-" + matchSeed.take(8).joinToString("") { "%02x".format(it) }
            val map = LinkedHashMap<PlayerId, GameParticipantSnapshot>(initialParticipants.size)
            for (p in initialParticipants.sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))) {
                map[p.playerId] = p
            }
            val activeIds = map.values.filter { it.isActive }.mapTo(LinkedHashSet()) { it.playerId }
            return MafiaMatchState(
                matchId = matchId,
                config = config,
                phase = MafiaPhase.DEALING_PENDING,
                dayRound = 1,
                participants = map,
                alivePlayerIds = activeIds
            )
        }
    }
}
