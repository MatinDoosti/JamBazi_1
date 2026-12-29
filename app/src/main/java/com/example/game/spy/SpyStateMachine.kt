package com.example.game.spy

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.PlayerMatchStanding
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.raft.model.ActionId

/**
 * ماشین وضعیت خالص و ۱۰۰٪ قطعی برای بازی «جاسوس» (Spy) با پشتیبانی از ۵ حالت:
 * ساده، کلاسیک (بانقش)، جاسوس سیاه (کلانتر/جوکر/راهنما)، جاسوس کور و مستر وایت.
 *
 * ویژگی‌های کلیدی:
 * - هیچ کلید خصوصی، مکان/کلمه مخفی یا نقش پنهان پیش از تعهد معتبر `CommitRoundReveal` در وضعیت عمومی ذخیره نمی‌شود.
 * - راستی‌آزمایی قطعی تعهد SHA-256 (`revealCommitmentHash`) و تطابق نقش حذف‌های میان‌دور با افشای پایان راند.
 * - جلوگیری از بن‌بست در قطع اتصال، خروج بازیکن، انقضای مهلت نمایش نقش، رأی‌گیری و حدس جاسوس/مستر وایت.
 * - رتبه‌بندی مسابقه‌ای استاندارد (`1, 1, 3`).
 */
class SpyStateMachine(
    private val config: SpyConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<SpyMatchState, SpyCommand> {

    override val gameId: String = SpyConstants.GAME_ID

    private val appliedActions = LinkedHashSet<ActionId>()

    override var state: SpyMatchState = createInitialState(config, initialParticipants, matchSeed)
        private set

    override val isMatchFinished: Boolean
        get() = state.isMatchFinished

    override val finalStandings: List<PlayerMatchStanding>
        get() = state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: SpyCommand
    ): GameTransitionOutcome {
        if (!appliedActions.add(actionId)) {
            return GameTransitionOutcome.Applied("DUPLICATE_ACTION_ID_IGNORED")
        }
        syncParticipants(context)
        if (state.isMatchFinished) {
            return GameTransitionOutcome.Rejected("MATCH_ALREADY_FINISHED")
        }

        return when (command) {
            is SpyCommand.CommitSealedRoundDeal -> handleCommitSealedDeal(command)
            is SpyCommand.AcknowledgeRoleSeen -> handleAcknowledgeRoleSeen(command)
            is SpyCommand.ExpireRoleRevealGrace -> handleExpireRoleRevealGrace(command)
            is SpyCommand.StartAccusationVote -> handleStartAccusationVote(command)
            is SpyCommand.CastVote -> handleCastVote(command)
            is SpyCommand.ExpireVoteTimer -> handleExpireVoteTimer(command)
            is SpyCommand.ExpireDiscussionTimer -> handleExpireDiscussionTimer(command)
            is SpyCommand.OpenSpyLastChanceGuess -> handleOpenSpyLastChanceGuess(command)
            is SpyCommand.SubmitSpyLocationGuess -> handleSubmitSpyLocationGuess(command)
            is SpyCommand.ExpireSpyGuessTimer -> handleExpireSpyGuessTimer(command)
            is SpyCommand.SheriffShoot -> handleSheriffShoot(command)
            is SpyCommand.ResolveSheriffShotElimination -> handleResolveSheriffShotElimination(command)
            is SpyCommand.OpenMrWhiteGuess -> handleOpenMrWhiteGuess(command)
            is SpyCommand.SubmitMrWhiteWordGuess -> handleSubmitMrWhiteWordGuess(command)
            is SpyCommand.ResolveMultiEliminationStep -> handleResolveMultiEliminationStep(command)
            is SpyCommand.CommitRoundReveal -> handleCommitRoundReveal(context, command)
            is SpyCommand.AdvanceAfterRoundReveal -> handleAdvanceAfterRoundReveal(context, command)
            is SpyCommand.CancelRoundDealerUnavailable -> handleCancelRoundDealerUnavailable(command)
        }
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        syncParticipants(context)
        if (state.isMatchFinished) return null

        val activeIds = state.activePlayerIds
        if (activeIds.size < config.resolvedVariantMode.minPlayers && state.phase != SpyRoundPhase.ROUND_REVEAL) {
            val standings = computeCompetitionStandings(state.cumulativeScores)
            state = state.copy(
                phase = SpyRoundPhase.MATCH_FINISHED,
                standings = standings,
                terminationReason = SpyMatchTerminationReason.INSUFFICIENT_ACTIVE_PLAYERS
            )
            return GameTransitionOutcome.Applied("MATCH_FINISHED_INSUFFICIENT_PLAYERS")
        }

        val round = state.currentRound ?: return null
        val isLeaving = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED

        if (isLeaving &&
            playerId == round.dealerPlayerId &&
            round.revealedOutcome == null &&
            state.phase in setOf(
                SpyRoundPhase.ROLE_REVEAL,
                SpyRoundPhase.DISCUSSION,
                SpyRoundPhase.VOTING,
                SpyRoundPhase.FINAL_VOTING,
                SpyRoundPhase.SPY_GUESS
            )
        ) {
            state = state.copy(currentRound = round.copy(dealerUnavailable = true))
        }

        val currentRound = state.currentRound ?: return null
        val remainingIds = currentRound.remainingActivePlayerIds(activeIds)
        return when (state.phase) {
            SpyRoundPhase.ROLE_REVEAL -> {
                if (remainingIds.isNotEmpty() && remainingIds.all { it in currentRound.acknowledgedPlayers }) {
                    val nowMs = currentRound.lastEventLogicalMs
                    state = state.copy(
                        phase = SpyRoundPhase.DISCUSSION,
                        currentRound = currentRound.copy(
                            discussionResumedAtLogicalMs = nowMs,
                            lastEventLogicalMs = nowMs
                        ),
                        lastEventLogicalMs = nowMs
                    )
                    GameTransitionOutcome.Applied("ROLE_REVEAL_ADVANCED_ON_STATUS_CHANGE")
                } else {
                    null
                }
            }
            SpyRoundPhase.VOTING,
            SpyRoundPhase.FINAL_VOTING -> {
                val activeVote = currentRound.activeVote ?: return null
                if (currentRound.awaitingIndictmentResolution || currentRound.awaitingReveal) return null
                if (state.phase == SpyRoundPhase.VOTING && activeVote.accusedPlayerId == playerId && isLeaving) {
                    val nowMs = currentRound.lastEventLogicalMs
                    state = state.copy(
                        phase = SpyRoundPhase.DISCUSSION,
                        currentRound = currentRound.copy(
                            activeVote = null,
                            discussionResumedAtLogicalMs = nowMs
                        )
                    )
                    return GameTransitionOutcome.Applied("ACCUSATION_CANCELLED_ACCUSED_LEFT")
                }
                maybeResolveActiveVote(currentRound, activeVote, currentRound.lastEventLogicalMs)
            }
            SpyRoundPhase.SPY_GUESS -> {
                if (isLeaving && currentRound.caughtSpyPlayerId == playerId && !currentRound.awaitingReveal) {
                    state = state.copy(
                        currentRound = currentRound.copy(
                            spyGuessTimedOut = true,
                            awaitingReveal = true
                        )
                    )
                    GameTransitionOutcome.Applied("SPY_GUESS_FORFEITED_ON_LEAVE")
                } else {
                    null
                }
            }
            else -> null
        }
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        syncParticipants(context)
        val standings = computeCompetitionStandings(state.cumulativeScores)
        state = state.copy(
            phase = SpyRoundPhase.MATCH_FINISHED,
            standings = standings,
            terminationReason = SpyMatchTerminationReason.EARLY_TERMINATION
        )
        return GameTransitionOutcome.Applied("SPY_EARLY_TERMINATION")
    }

    // -------------------------------------------------------------------------
    // Command Handlers
    // -------------------------------------------------------------------------

    private fun handleCommitSealedDeal(cmd: SpyCommand.CommitSealedRoundDeal): GameTransitionOutcome {
        if (state.phase != SpyRoundPhase.DEALING_PENDING) {
            return GameTransitionOutcome.Rejected("NOT_IN_DEALING_PENDING")
        }
        if (cmd.roundIndex != state.currentRoundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        val activeIds = state.activePlayerIds
        val minRequired = config.resolvedVariantMode.minPlayers
        if (activeIds.size < minRequired) {
            return GameTransitionOutcome.Rejected("INSUFFICIENT_ACTIVE_PLAYERS")
        }
        if (cmd.dealerPlayerId !in activeIds) {
            return GameTransitionOutcome.Rejected("DEALER_NOT_ACTIVE")
        }
        if (cmd.startingAskerPlayerId !in activeIds) {
            return GameTransitionOutcome.Rejected("STARTING_ASKER_NOT_ACTIVE")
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

        val newRound = SpyRoundState(
            roundIndex = cmd.roundIndex,
            dealerPlayerId = cmd.dealerPlayerId,
            startingAskerPlayerId = cmd.startingAskerPlayerId,
            sealedRoleCardsByPlayer = copiedCards,
            dealerSealedRevealEnvelope = cmd.dealerSealedRevealEnvelope.copyOf(),
            revealCommitmentHash = cmd.revealCommitmentHash.copyOf(),
            roleRevealStartedAtLogicalMs = cmd.nowLogicalMs,
            roleRevealGraceDeadlineLogicalMs = cmd.nowLogicalMs + config.roleRevealGraceMs,
            acknowledgedPlayers = emptySet(),
            discussionRemainingMs = config.roundDurationMs,
            discussionResumedAtLogicalMs = null,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        state = state.copy(
            phase = SpyRoundPhase.ROLE_REVEAL,
            currentRound = newRound,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("SEALED_ROUND_DEAL_COMMITTED_R${cmd.roundIndex}")
    }

    private fun handleAcknowledgeRoleSeen(cmd: SpyCommand.AcknowledgeRoleSeen): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.ROLE_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_ROLE_REVEAL")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        val activeIds = state.activePlayerIds
        if (cmd.playerId !in activeIds) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        val updatedAck = round.acknowledgedPlayers + cmd.playerId
        val allAcked = activeIds.all { it in updatedAck }
        if (allAcked) {
            state = state.copy(
                phase = SpyRoundPhase.DISCUSSION,
                currentRound = round.copy(
                    acknowledgedPlayers = updatedAck,
                    discussionResumedAtLogicalMs = cmd.nowLogicalMs,
                    lastEventLogicalMs = cmd.nowLogicalMs
                ),
                lastEventLogicalMs = cmd.nowLogicalMs
            )
            return GameTransitionOutcome.Applied("ALL_ROLES_SEEN_DISCUSSION_STARTED")
        }
        state = state.copy(
            currentRound = round.copy(
                acknowledgedPlayers = updatedAck,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ROLE_ACKNOWLEDGED_${cmd.playerId.value}")
    }

    private fun handleExpireRoleRevealGrace(cmd: SpyCommand.ExpireRoleRevealGrace): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.ROLE_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_ROLE_REVEAL")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (cmd.nowLogicalMs < round.roleRevealGraceDeadlineLogicalMs) {
            return GameTransitionOutcome.Rejected("ROLE_REVEAL_GRACE_NOT_EXPIRED")
        }
        state = state.copy(
            phase = SpyRoundPhase.DISCUSSION,
            currentRound = round.copy(
                discussionResumedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ROLE_REVEAL_GRACE_EXPIRED_DISCUSSION_STARTED")
    }

    private fun handleStartAccusationVote(cmd: SpyCommand.StartAccusationVote): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.DISCUSSION) {
            return GameTransitionOutcome.Rejected("NOT_IN_DISCUSSION")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.awaitingReveal || round.awaitingIndictmentResolution || round.pendingSheriffShot != null) {
            return GameTransitionOutcome.Rejected("ROUND_AWAITING_RESOLUTION")
        }
        val remainingIds = round.remainingActivePlayerIds(state.activePlayerIds)
        if (cmd.accuserPlayerId !in remainingIds || cmd.accusedPlayerId !in remainingIds) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.accuserPlayerId == cmd.accusedPlayerId) {
            return GameTransitionOutcome.Rejected("CANNOT_ACCUSE_SELF")
        }
        val lastAccuse = round.lastAccusationAtByPlayer[cmd.accuserPlayerId]
        if (lastAccuse != null && (cmd.nowLogicalMs - lastAccuse) < config.accusationCooldownMs) {
            return GameTransitionOutcome.Rejected("ACCUSATION_COOLDOWN_ACTIVE")
        }

        val preservedRemainingMs = round.currentDiscussionRemainingMs(cmd.nowLogicalMs).coerceAtLeast(1_000L)
        val nextVoteSeq = round.voteSeqCounter + 1
        val vote = SpyVoteState(
            voteSeq = nextVoteSeq,
            isFinalVote = false,
            accuserPlayerId = cmd.accuserPlayerId,
            accusedPlayerId = cmd.accusedPlayerId,
            votesByVoter = mapOf(cmd.accuserPlayerId to cmd.accusedPlayerId),
            startedAtLogicalMs = cmd.nowLogicalMs,
            expiresAtLogicalMs = cmd.nowLogicalMs + config.votingDurationMs
        )
        val updatedCooldowns = round.lastAccusationAtByPlayer.toMutableMap().apply {
            put(cmd.accuserPlayerId, cmd.nowLogicalMs)
        }
        val updatedRound = round.copy(
            discussionRemainingMs = preservedRemainingMs,
            discussionResumedAtLogicalMs = null,
            lastAccusationAtByPlayer = updatedCooldowns,
            voteSeqCounter = nextVoteSeq,
            activeVote = vote,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        state = state.copy(
            phase = SpyRoundPhase.VOTING,
            currentRound = updatedRound,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ACCUSATION_VOTE_STARTED_${cmd.accusedPlayerId.value}")
    }

    private fun handleCastVote(cmd: SpyCommand.CastVote): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.VOTING && state.phase != SpyRoundPhase.FINAL_VOTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_VOTING")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.awaitingIndictmentResolution || round.awaitingReveal) {
            return GameTransitionOutcome.Rejected("VOTE_ALREADY_RESOLVED")
        }
        val vote = round.activeVote ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_VOTE")
        if (cmd.voteSeq != vote.voteSeq) {
            return GameTransitionOutcome.Rejected("VOTE_SEQ_MISMATCH")
        }
        val remainingIds = round.remainingActivePlayerIds(state.activePlayerIds)
        if (cmd.voterPlayerId !in remainingIds) {
            return GameTransitionOutcome.Rejected("VOTER_NOT_ACTIVE")
        }
        if (cmd.voterPlayerId in vote.votesByVoter) {
            return GameTransitionOutcome.Rejected("DUPLICATE_VOTE")
        }

        if (!vote.isFinalVote) {
            if (cmd.suspectPlayerId != null && cmd.suspectPlayerId != vote.accusedPlayerId) {
                return GameTransitionOutcome.Rejected("INVALID_ACCUSATION_VOTE_TARGET")
            }
        } else {
            val suspect = cmd.suspectPlayerId ?: return GameTransitionOutcome.Rejected("FINAL_VOTE_REQUIRES_SUSPECT")
            if (suspect !in remainingIds) {
                return GameTransitionOutcome.Rejected("SUSPECT_NOT_ACTIVE")
            }
            if (suspect == cmd.voterPlayerId) {
                return GameTransitionOutcome.Rejected("CANNOT_VOTE_FOR_SELF")
            }
        }

        val updatedVotes = vote.votesByVoter.toMutableMap().apply {
            put(cmd.voterPlayerId, cmd.suspectPlayerId)
        }
        val updatedVote = vote.copy(votesByVoter = updatedVotes)
        val updatedRound = round.copy(
            activeVote = updatedVote,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        state = state.copy(currentRound = updatedRound, lastEventLogicalMs = cmd.nowLogicalMs)

        return maybeResolveActiveVote(updatedRound, updatedVote, cmd.nowLogicalMs)
            ?: GameTransitionOutcome.Applied("VOTE_CAST_${cmd.voterPlayerId.value}")
    }

    private fun handleExpireVoteTimer(cmd: SpyCommand.ExpireVoteTimer): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.VOTING && state.phase != SpyRoundPhase.FINAL_VOTING) {
            return GameTransitionOutcome.Rejected("NOT_IN_VOTING")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.awaitingIndictmentResolution || round.awaitingReveal) {
            return GameTransitionOutcome.Rejected("VOTE_ALREADY_RESOLVED")
        }
        val vote = round.activeVote ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_VOTE")
        if (cmd.voteSeq != vote.voteSeq) {
            return GameTransitionOutcome.Rejected("VOTE_SEQ_MISMATCH")
        }
        if (cmd.nowLogicalMs < vote.expiresAtLogicalMs) {
            return GameTransitionOutcome.Rejected("VOTE_TIMER_NOT_EXPIRED")
        }
        return forceResolveVote(round, vote, cmd.nowLogicalMs)
    }

    private fun handleExpireDiscussionTimer(cmd: SpyCommand.ExpireDiscussionTimer): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.DISCUSSION) {
            return GameTransitionOutcome.Rejected("NOT_IN_DISCUSSION")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.awaitingReveal || round.awaitingIndictmentResolution || round.pendingSheriffShot != null) {
            return GameTransitionOutcome.Rejected("ROUND_AWAITING_RESOLUTION")
        }
        if (round.currentDiscussionRemainingMs(cmd.nowLogicalMs) > 0L) {
            return GameTransitionOutcome.Rejected("DISCUSSION_TIMER_NOT_EXPIRED")
        }
        val nextVoteSeq = round.voteSeqCounter + 1
        val finalVote = SpyVoteState(
            voteSeq = nextVoteSeq,
            isFinalVote = true,
            accuserPlayerId = null,
            accusedPlayerId = null,
            votesByVoter = emptyMap(),
            startedAtLogicalMs = cmd.nowLogicalMs,
            expiresAtLogicalMs = cmd.nowLogicalMs + config.votingDurationMs
        )
        state = state.copy(
            phase = SpyRoundPhase.FINAL_VOTING,
            currentRound = round.copy(
                discussionRemainingMs = 0L,
                discussionResumedAtLogicalMs = null,
                voteSeqCounter = nextVoteSeq,
                activeVote = finalVote,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("DISCUSSION_EXPIRED_FINAL_VOTING_STARTED")
    }

    private fun handleOpenSpyLastChanceGuess(cmd: SpyCommand.OpenSpyLastChanceGuess): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (config.resolvedVariantMode.usesSimilarWordCatalog) {
            return GameTransitionOutcome.Rejected("SPY_LOCATION_GUESS_NOT_AVAILABLE_IN_WORD_MODE")
        }
        if (!round.awaitingIndictmentResolution) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_INDICTMENT_RESOLUTION")
        }
        if (!config.allowSpyLastChanceGuess) {
            return GameTransitionOutcome.Rejected("SPY_LAST_CHANCE_GUESS_DISABLED")
        }
        if (round.indictedPlayerId != cmd.caughtSpyPlayerId) {
            return GameTransitionOutcome.Rejected("CAUGHT_SPY_MUST_MATCH_INDICTED_PLAYER")
        }
        if (round.pendingSpyGuess != null) {
            return GameTransitionOutcome.Rejected("SPY_ALREADY_GUESSED")
        }
        state = state.copy(
            phase = SpyRoundPhase.SPY_GUESS,
            currentRound = round.copy(
                awaitingIndictmentResolution = false,
                caughtSpyPlayerId = cmd.caughtSpyPlayerId,
                pendingMrWhiteGuessMode = false,
                spyGuessDeadlineLogicalMs = cmd.nowLogicalMs + config.spyGuessDurationMs,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("SPY_LAST_CHANCE_GUESS_OPENED_${cmd.caughtSpyPlayerId.value}")
    }

    private fun handleSubmitSpyLocationGuess(cmd: SpyCommand.SubmitSpyLocationGuess): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (config.resolvedVariantMode.usesSimilarWordCatalog) {
            return GameTransitionOutcome.Rejected("LOCATION_GUESS_DISABLED_IN_WORD_MODE")
        }
        if (round.awaitingReveal || round.pendingSheriffShot != null) {
            return GameTransitionOutcome.Rejected("ROUND_ALREADY_AWAITING_RESOLUTION")
        }
        val validLocation = state.enabledLocations.any { it.id == cmd.guessedLocationId }
        if (!validLocation) {
            return GameTransitionOutcome.Rejected("UNKNOWN_LOCATION_ID")
        }

        val remainingIds = round.remainingActivePlayerIds(state.activePlayerIds)
        return when (state.phase) {
            SpyRoundPhase.DISCUSSION -> {
                if (cmd.playerId !in remainingIds) {
                    return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
                }
                state = state.copy(
                    currentRound = round.copy(
                        pendingSpyGuess = SpyLocationGuess(
                            guesserPlayerId = cmd.playerId,
                            guessedLocationId = cmd.guessedLocationId,
                            isLastChance = false
                        ),
                        awaitingReveal = true,
                        lastEventLogicalMs = cmd.nowLogicalMs
                    ),
                    lastEventLogicalMs = cmd.nowLogicalMs
                )
                GameTransitionOutcome.Applied("VOLUNTARY_SPY_GUESS_SUBMITTED")
            }
            SpyRoundPhase.SPY_GUESS -> {
                if (round.pendingMrWhiteGuessMode) {
                    return GameTransitionOutcome.Rejected("MR_WHITE_REQUIRES_WORD_GUESS")
                }
                if (cmd.playerId != round.caughtSpyPlayerId) {
                    return GameTransitionOutcome.Rejected("ONLY_CAUGHT_SPY_MAY_GUESS")
                }
                state = state.copy(
                    currentRound = round.copy(
                        pendingSpyGuess = SpyLocationGuess(
                            guesserPlayerId = cmd.playerId,
                            guessedLocationId = cmd.guessedLocationId,
                            isLastChance = true
                        ),
                        awaitingReveal = true,
                        lastEventLogicalMs = cmd.nowLogicalMs
                    ),
                    lastEventLogicalMs = cmd.nowLogicalMs
                )
                GameTransitionOutcome.Applied("LAST_CHANCE_SPY_GUESS_SUBMITTED")
            }
            else -> GameTransitionOutcome.Rejected("INVALID_PHASE_FOR_SPY_GUESS")
        }
    }

    private fun handleExpireSpyGuessTimer(cmd: SpyCommand.ExpireSpyGuessTimer): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.SPY_GUESS) {
            return GameTransitionOutcome.Rejected("NOT_IN_SPY_GUESS")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.awaitingReveal) {
            return GameTransitionOutcome.Rejected("ROUND_ALREADY_AWAITING_REVEAL")
        }
        val deadline = round.spyGuessDeadlineLogicalMs ?: return GameTransitionOutcome.Rejected("NO_SPY_GUESS_DEADLINE")
        if (cmd.nowLogicalMs < deadline) {
            return GameTransitionOutcome.Rejected("SPY_GUESS_TIMER_NOT_EXPIRED")
        }
        state = state.copy(
            currentRound = round.copy(
                spyGuessTimedOut = true,
                awaitingReveal = true,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("SPY_GUESS_TIMER_EXPIRED")
    }

    private fun handleSheriffShoot(cmd: SpyCommand.SheriffShoot): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (config.resolvedVariantMode != SpyVariantMode.BLACK_SPY || !config.enableSheriff) {
            return GameTransitionOutcome.Rejected("SHERIFF_DISABLED")
        }
        if (state.phase != SpyRoundPhase.DISCUSSION) {
            return GameTransitionOutcome.Rejected("SHERIFF_CAN_ONLY_SHOOT_IN_DISCUSSION")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.sheriffShotUsed) {
            return GameTransitionOutcome.Rejected("SHERIFF_SHOT_ALREADY_USED")
        }
        if (round.pendingSheriffShot != null || round.awaitingReveal || round.awaitingIndictmentResolution) {
            return GameTransitionOutcome.Rejected("ROUND_AWAITING_RESOLUTION")
        }
        val remainingIds = round.remainingActivePlayerIds(state.activePlayerIds)
        if (cmd.shooterPlayerId !in remainingIds || cmd.targetPlayerId !in remainingIds) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }
        if (cmd.shooterPlayerId == cmd.targetPlayerId) {
            return GameTransitionOutcome.Rejected("CANNOT_SHOOT_SELF")
        }
        val preservedRemainingMs = round.currentDiscussionRemainingMs(cmd.nowLogicalMs).coerceAtLeast(1_000L)
        state = state.copy(
            currentRound = round.copy(
                discussionRemainingMs = preservedRemainingMs,
                discussionResumedAtLogicalMs = null,
                pendingSheriffShot = SpySheriffShot(
                    shooterPlayerId = cmd.shooterPlayerId,
                    targetPlayerId = cmd.targetPlayerId,
                    shotAtLogicalMs = cmd.nowLogicalMs
                ),
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("SHERIFF_SHOT_RECORDED_${cmd.targetPlayerId.value}")
    }

    private fun handleResolveSheriffShotElimination(
        cmd: SpyCommand.ResolveSheriffShotElimination
    ): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (config.resolvedVariantMode != SpyVariantMode.BLACK_SPY || !config.enableSheriff) {
            return GameTransitionOutcome.Rejected("SHERIFF_DISABLED")
        }
        if (state.phase != SpyRoundPhase.DISCUSSION) {
            return GameTransitionOutcome.Rejected("NOT_IN_DISCUSSION")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        val shot = round.pendingSheriffShot ?: return GameTransitionOutcome.Rejected("NO_PENDING_SHERIFF_SHOT")
        if (shot.shooterPlayerId != cmd.shooterPlayerId || shot.targetPlayerId != cmd.eliminatedSpyPlayerId) {
            return GameTransitionOutcome.Rejected("SHERIFF_SHOT_TARGET_MISMATCH")
        }
        val record = SpyEliminatedRecord(
            playerId = cmd.eliminatedSpyPlayerId,
            eliminatedRole = SpySecretRole.SPY,
            viaSheriffShot = true,
            eliminatedAtLogicalMs = cmd.nowLogicalMs
        )
        state = state.copy(
            phase = SpyRoundPhase.DISCUSSION,
            currentRound = round.copy(
                pendingSheriffShot = null,
                sheriffShotUsed = true,
                sheriffEliminatedSpyIds = round.sheriffEliminatedSpyIds + cmd.eliminatedSpyPlayerId,
                eliminatedPlayerIds = round.eliminatedPlayerIds + cmd.eliminatedSpyPlayerId,
                eliminatedHistory = round.eliminatedHistory + record,
                discussionResumedAtLogicalMs = cmd.nowLogicalMs,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("SHERIFF_SHOT_ELIMINATED_SPY_${cmd.eliminatedSpyPlayerId.value}")
    }

    private fun handleOpenMrWhiteGuess(cmd: SpyCommand.OpenMrWhiteGuess): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (config.resolvedVariantMode != SpyVariantMode.MR_WHITE) {
            return GameTransitionOutcome.Rejected("MR_WHITE_MODE_REQUIRED")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (!round.awaitingIndictmentResolution) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_INDICTMENT_RESOLUTION")
        }
        if (round.indictedPlayerId != cmd.mrWhitePlayerId) {
            return GameTransitionOutcome.Rejected("MR_WHITE_MUST_MATCH_INDICTED_PLAYER")
        }
        if (round.pendingMrWhiteGuess != null) {
            return GameTransitionOutcome.Rejected("MR_WHITE_ALREADY_GUESSED")
        }
        state = state.copy(
            phase = SpyRoundPhase.SPY_GUESS,
            currentRound = round.copy(
                awaitingIndictmentResolution = false,
                caughtSpyPlayerId = cmd.mrWhitePlayerId,
                pendingMrWhiteGuessMode = true,
                spyGuessDeadlineLogicalMs = cmd.nowLogicalMs + config.spyGuessDurationMs,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MR_WHITE_GUESS_OPENED_${cmd.mrWhitePlayerId.value}")
    }

    private fun handleSubmitMrWhiteWordGuess(cmd: SpyCommand.SubmitMrWhiteWordGuess): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (config.resolvedVariantMode != SpyVariantMode.MR_WHITE) {
            return GameTransitionOutcome.Rejected("MR_WHITE_MODE_REQUIRED")
        }
        if (state.phase != SpyRoundPhase.SPY_GUESS || !round.pendingMrWhiteGuessMode) {
            return GameTransitionOutcome.Rejected("NOT_IN_MR_WHITE_GUESS")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.awaitingReveal) {
            return GameTransitionOutcome.Rejected("ROUND_ALREADY_AWAITING_REVEAL")
        }
        if (cmd.playerId != round.caughtSpyPlayerId) {
            return GameTransitionOutcome.Rejected("ONLY_CAUGHT_MR_WHITE_MAY_GUESS")
        }
        val trimmed = cmd.guessedWordFa.trim()
        if (PersianWordNormalizer.normalize(trimmed).isEmpty()) {
            return GameTransitionOutcome.Rejected("EMPTY_MR_WHITE_GUESS")
        }
        state = state.copy(
            currentRound = round.copy(
                pendingMrWhiteGuess = SpyMrWhiteWordGuess(
                    guesserPlayerId = cmd.playerId,
                    guessedWordFa = trimmed,
                    guessedAtLogicalMs = cmd.nowLogicalMs
                ),
                awaitingReveal = true,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MR_WHITE_WORD_GUESS_SUBMITTED")
    }

    private fun handleResolveMultiEliminationStep(
        cmd: SpyCommand.ResolveMultiEliminationStep
    ): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.revealedOutcome != null) {
            return GameTransitionOutcome.Rejected("ROUND_ALREADY_REVEALED")
        }
        val validFromIndictment =
            (state.phase == SpyRoundPhase.VOTING || state.phase == SpyRoundPhase.FINAL_VOTING) &&
                round.awaitingIndictmentResolution &&
                round.indictedPlayerId == cmd.eliminatedPlayerId
        val validFromMrWhiteMiss =
            state.phase == SpyRoundPhase.SPY_GUESS &&
                round.pendingMrWhiteGuessMode &&
                round.caughtSpyPlayerId == cmd.eliminatedPlayerId &&
                (round.pendingMrWhiteGuess != null || round.spyGuessTimedOut)
        if (!validFromIndictment && !validFromMrWhiteMiss) {
            return GameTransitionOutcome.Rejected("NOT_AWAITING_MULTI_ELIMINATION")
        }
        if (cmd.eliminatedPlayerId in round.eliminatedPlayerIds) {
            return GameTransitionOutcome.Rejected("PLAYER_ALREADY_ELIMINATED")
        }
        val record = SpyEliminatedRecord(
            playerId = cmd.eliminatedPlayerId,
            eliminatedRole = cmd.eliminatedRole,
            viaSheriffShot = false,
            eliminatedAtLogicalMs = cmd.nowLogicalMs
        )
        val replenishedRemainingMs = if (round.discussionRemainingMs <= 0L) {
            maxOf(60_000L, config.roundDurationMs / 3L)
        } else {
            round.discussionRemainingMs
        }
        state = state.copy(
            phase = SpyRoundPhase.DISCUSSION,
            currentRound = round.copy(
                discussionRemainingMs = replenishedRemainingMs,
                discussionResumedAtLogicalMs = cmd.nowLogicalMs,
                indictedPlayerId = null,
                winningAccuserCandidate = null,
                awaitingIndictmentResolution = false,
                caughtSpyPlayerId = null,
                spyGuessDeadlineLogicalMs = null,
                pendingMrWhiteGuessMode = false,
                pendingMrWhiteGuess = null,
                spyGuessTimedOut = false,
                eliminatedPlayerIds = round.eliminatedPlayerIds + cmd.eliminatedPlayerId,
                eliminatedHistory = round.eliminatedHistory + record,
                awaitingReveal = false,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("MULTI_ELIMINATION_CONTINUED_${cmd.eliminatedPlayerId.value}")
    }

    private fun handleCommitRoundReveal(
        context: GameSessionContext,
        cmd: SpyCommand.CommitRoundReveal
    ): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex || cmd.revealPayload.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (round.revealedOutcome != null) {
            return GameTransitionOutcome.Rejected("ROUND_ALREADY_REVEALED")
        }
        if (!round.awaitingReveal && !round.awaitingIndictmentResolution && round.pendingSheriffShot == null) {
            return GameTransitionOutcome.Rejected("ROUND_NOT_READY_FOR_REVEAL")
        }

        // راستی‌آزمایی قطعی SHA-256 تعهد پایان دور — هرگونه دستکاری مکان، کلمات یا نقش‌ها فوراً رد می‌شود!
        val dealContext = HiddenDealContext(
            roomId = context.roomId,
            matchId = state.matchId,
            roundIndex = round.roundIndex,
            gameId = SpyConstants.GAME_ID
        )
        val revealBytes = SpyRevealPayloadCodec.encode(cmd.revealPayload)
        val commitmentValid = HiddenStateCommitment.verifyCommitment(
            expectedHash = round.revealCommitmentHash,
            context = dealContext,
            revealPayload = revealBytes,
            salt = cmd.salt
        )
        if (!commitmentValid) {
            return GameTransitionOutcome.Rejected("INVALID_REVEAL_COMMITMENT")
        }
        if (cmd.revealPayload.variantMode != config.resolvedVariantMode) {
            return GameTransitionOutcome.Rejected("VARIANT_MODE_MISMATCH_WITH_REVEAL")
        }

        val spySet = cmd.revealPayload.spyPlayerIds.toSet()
        if (round.caughtSpyPlayerId != null && round.caughtSpyPlayerId !in spySet) {
            return GameTransitionOutcome.Rejected("CAUGHT_SPY_MISMATCH_WITH_REVEAL")
        }
        for (elim in round.eliminatedHistory) {
            val truthRole = cmd.revealPayload.trueRoleByPlayerId[elim.playerId]
                ?: if (elim.playerId in spySet) SpySecretRole.SPY else SpySecretRole.CITIZEN
            if (elim.eliminatedRole != truthRole) {
                return GameTransitionOutcome.Rejected("ELIMINATED_ROLE_MISMATCH_WITH_REVEAL")
            }
        }
        if (!round.sheriffEliminatedSpyIds.all { it in spySet && it != cmd.revealPayload.jokerPlayerId }) {
            return GameTransitionOutcome.Rejected("SHERIFF_ELIMINATED_SPY_MISMATCH")
        }
        if (cmd.revealPayload.variantMode == SpyVariantMode.MR_WHITE) {
            val mrGuess = round.pendingMrWhiteGuess
            val isRealMrWhiteGuess = mrGuess != null && mrGuess.guesserPlayerId == cmd.revealPayload.mrWhitePlayerId
            val mrGuessCorrect = isRealMrWhiteGuess && PersianWordNormalizer.normalize(mrGuess.guessedWordFa).let { norm ->
                val expectedNorm = PersianWordNormalizer.normalize(
                    cmd.revealPayload.citizenWordFa ?: cmd.revealPayload.locationNameFa
                )
                norm.isNotEmpty() && norm == expectedNorm
            }
            if ((isRealMrWhiteGuess && !mrGuessCorrect) ||
                (mrGuess == null && round.spyGuessTimedOut && round.pendingMrWhiteGuessMode)
            ) {
                val caught = mrGuess?.guesserPlayerId ?: round.caughtSpyPlayerId
                val remainingAfter = if (caught != null) {
                    round.remainingActivePlayerIds(state.activePlayerIds) - caught
                } else {
                    round.remainingActivePlayerIds(state.activePlayerIds)
                }
                val remNonCitizens = spySet.count { it in remainingAfter }
                val remCitizens = remainingAfter.count { it !in spySet }
                if (remNonCitizens > 0 && remNonCitizens < remCitizens) {
                    return GameTransitionOutcome.Rejected("MULTI_ELIMINATION_REQUIRED_SPIES_REMAIN")
                }
            }
        }

        val (winnerSide, reason) = determineRoundOutcome(round, cmd.revealPayload, spySet)
        val nonCitizenSet: Set<PlayerId> = buildSet {
            addAll(spySet)
            cmd.revealPayload.jokerPlayerId?.let { add(it) }
            cmd.revealPayload.mrWhitePlayerId?.let { add(it) }
        }
        val spyWinScorers: Set<PlayerId> = buildSet {
            addAll(spySet)
            cmd.revealPayload.mrWhitePlayerId?.let { add(it) }
            if (reason == SpyRoundResolutionReason.SPIES_WIN_JOKER_EXECUTED) {
                cmd.revealPayload.jokerPlayerId?.let { add(it) }
            }
        }
        val roundParticipants = round.sealedRoleCardsByPlayer.keys
        val scoreDeltas = LinkedHashMap<PlayerId, Int>()
        val winningAccuser: PlayerId? = if (
            winnerSide == SpyRoundWinnerSide.CITIZENS &&
            round.winningAccuserCandidate != null &&
            round.winningAccuserCandidate !in nonCitizenSet &&
            round.winningAccuserCandidate in roundParticipants &&
            round.indictedPlayerId in spySet
        ) {
            round.winningAccuserCandidate
        } else {
            null
        }

        for (pid in roundParticipants.sortedBy { it.value }) {
            val delta = when (winnerSide) {
                SpyRoundWinnerSide.CITIZENS -> {
                    if (pid !in nonCitizenSet) {
                        SpyConstants.POINTS_CITIZEN_WIN +
                            if (pid == winningAccuser) SpyConstants.POINTS_WINNING_ACCUSER_BONUS else 0
                    } else {
                        0
                    }
                }
                SpyRoundWinnerSide.SPIES -> {
                    if (pid in spyWinScorers) SpyConstants.POINTS_SPY_WIN else 0
                }
                SpyRoundWinnerSide.NONE_CANCELLED -> 0
            }
            scoreDeltas[pid] = delta
        }

        val updatedCumulative = state.cumulativeScores.toMutableMap()
        for ((pid, delta) in scoreDeltas) {
            updatedCumulative[pid] = (updatedCumulative[pid] ?: 0) + delta
        }
        val updatedStandings = computeCompetitionStandings(updatedCumulative)

        val outcome = SpyRoundRevealedOutcome(
            roundIndex = round.roundIndex,
            revealPayload = cmd.revealPayload,
            winnerSide = winnerSide,
            reason = reason,
            indictedPlayerId = round.indictedPlayerId,
            winningAccuserPlayerId = winningAccuser,
            spyGuess = round.pendingSpyGuess,
            roundScoreDeltas = scoreDeltas,
            commitmentVerified = true,
            finalVotesSnapshot = round.lastCompletedVoteSnapshot,
            sheriffShot = round.pendingSheriffShot,
            mrWhiteGuess = round.pendingMrWhiteGuess,
            eliminatedHistory = round.eliminatedHistory
        )

        state = state.copy(
            phase = SpyRoundPhase.ROUND_REVEAL,
            currentRound = round.copy(
                awaitingIndictmentResolution = false,
                pendingSheriffShot = null,
                awaitingReveal = false,
                revealedOutcome = outcome,
                lastEventLogicalMs = cmd.nowLogicalMs
            ),
            completedRounds = state.completedRounds + outcome,
            usedLocationIds = state.usedLocationIds + cmd.revealPayload.locationId,
            cumulativeScores = updatedCumulative,
            standings = updatedStandings,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ROUND_REVEALED_${winnerSide.name}")
    }

    private fun handleAdvanceAfterRoundReveal(
        context: GameSessionContext,
        cmd: SpyCommand.AdvanceAfterRoundReveal
    ): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (state.phase != SpyRoundPhase.ROUND_REVEAL) {
            return GameTransitionOutcome.Rejected("NOT_IN_ROUND_REVEAL")
        }
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        val activeIds = state.activePlayerIds
        if (cmd.actorPlayerId !in activeIds) {
            return GameTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (context.governanceMode == RoomGovernanceMode.PLAYER_HOST) {
            val hostId = context.humanHostPlayerId
            if (hostId != null && hostId in activeIds && cmd.actorPlayerId != hostId) {
                return GameTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_ADVANCE")
            }
        }

        if (state.currentRoundIndex >= config.totalRounds) {
            state = state.copy(
                phase = SpyRoundPhase.MATCH_FINISHED,
                standings = computeCompetitionStandings(state.cumulativeScores),
                terminationReason = SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED,
                lastEventLogicalMs = cmd.nowLogicalMs
            )
            return GameTransitionOutcome.Applied("SPY_MATCH_FINISHED")
        }
        if (activeIds.size < config.resolvedVariantMode.minPlayers) {
            state = state.copy(
                phase = SpyRoundPhase.MATCH_FINISHED,
                standings = computeCompetitionStandings(state.cumulativeScores),
                terminationReason = SpyMatchTerminationReason.INSUFFICIENT_ACTIVE_PLAYERS,
                lastEventLogicalMs = cmd.nowLogicalMs
            )
            return GameTransitionOutcome.Applied("SPY_MATCH_FINISHED_INSUFFICIENT_PLAYERS")
        }

        state = state.copy(
            phase = SpyRoundPhase.DEALING_PENDING,
            currentRoundIndex = state.currentRoundIndex + 1,
            currentRound = null,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ADVANCED_TO_ROUND_${state.currentRoundIndex}")
    }

    private fun handleCancelRoundDealerUnavailable(
        cmd: SpyCommand.CancelRoundDealerUnavailable
    ): GameTransitionOutcome {
        val round = state.currentRound ?: return GameTransitionOutcome.Rejected("NO_ACTIVE_ROUND")
        if (cmd.roundIndex != round.roundIndex) {
            return GameTransitionOutcome.Rejected("ROUND_INDEX_MISMATCH")
        }
        if (!round.dealerUnavailable) {
            return GameTransitionOutcome.Rejected("DEALER_STILL_AVAILABLE")
        }
        if (round.revealedOutcome != null) {
            return GameTransitionOutcome.Rejected("ROUND_ALREADY_REVEALED")
        }
        val activeIds = state.activePlayerIds
        if (state.currentRoundIndex >= config.totalRounds || activeIds.size < config.resolvedVariantMode.minPlayers) {
            state = state.copy(
                phase = SpyRoundPhase.MATCH_FINISHED,
                standings = computeCompetitionStandings(state.cumulativeScores),
                terminationReason = if (activeIds.size < config.resolvedVariantMode.minPlayers) {
                    SpyMatchTerminationReason.INSUFFICIENT_ACTIVE_PLAYERS
                } else {
                    SpyMatchTerminationReason.ALL_ROUNDS_COMPLETED
                },
                lastEventLogicalMs = cmd.nowLogicalMs
            )
            return GameTransitionOutcome.Applied("ROUND_CANCELLED_MATCH_FINISHED")
        }
        state = state.copy(
            phase = SpyRoundPhase.DEALING_PENDING,
            currentRoundIndex = state.currentRoundIndex + 1,
            currentRound = null,
            lastEventLogicalMs = cmd.nowLogicalMs
        )
        return GameTransitionOutcome.Applied("ROUND_CANCELLED_DEALER_LEFT_NEXT_ROUND")
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun maybeResolveActiveVote(
        round: SpyRoundState,
        vote: SpyVoteState,
        nowLogicalMs: Long
    ): GameTransitionOutcome? {
        val remainingIds = round.remainingActivePlayerIds(state.activePlayerIds)
        if (!vote.isFinalVote) {
            val accused = vote.accusedPlayerId ?: return null
            val activeVotes = vote.votesByVoter.filterKeys { it in remainingIds }
            val yesVotes = activeVotes.values.count { it == accused }
            val majorityThreshold = (remainingIds.size / 2) + 1
            val remainingVoters = remainingIds.count { it !in activeVotes }
            return when {
                yesVotes >= majorityThreshold -> {
                    state = state.copy(
                        currentRound = round.copy(
                            activeVote = null,
                            lastCompletedVoteSnapshot = activeVotes,
                            indictedPlayerId = accused,
                            winningAccuserCandidate = vote.accuserPlayerId,
                            awaitingIndictmentResolution = true,
                            lastEventLogicalMs = nowLogicalMs
                        ),
                        lastEventLogicalMs = nowLogicalMs
                    )
                    GameTransitionOutcome.Applied("ACCUSATION_PASSED_${accused.value}")
                }
                (yesVotes + remainingVoters) < majorityThreshold || remainingVoters == 0 -> {
                    state = state.copy(
                        phase = SpyRoundPhase.DISCUSSION,
                        currentRound = round.copy(
                            activeVote = null,
                            lastCompletedVoteSnapshot = activeVotes,
                            discussionResumedAtLogicalMs = nowLogicalMs,
                            lastEventLogicalMs = nowLogicalMs
                        ),
                        lastEventLogicalMs = nowLogicalMs
                    )
                    GameTransitionOutcome.Applied("ACCUSATION_FAILED_RESUMED_DISCUSSION")
                }
                else -> null
            }
        } else {
            val allVoted = remainingIds.all { it in vote.votesByVoter }
            return if (allVoted) {
                forceResolveVote(round, vote, nowLogicalMs)
            } else {
                null
            }
        }
    }

    private fun forceResolveVote(
        round: SpyRoundState,
        vote: SpyVoteState,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        val remainingIds = round.remainingActivePlayerIds(state.activePlayerIds)
        val activeVotes = vote.votesByVoter.filterKeys { it in remainingIds }
        if (!vote.isFinalVote) {
            val accused = vote.accusedPlayerId
            val yesVotes = if (accused != null) activeVotes.values.count { it == accused } else 0
            val majorityThreshold = (remainingIds.size / 2) + 1
            return if (accused != null && yesVotes >= majorityThreshold) {
                state = state.copy(
                    currentRound = round.copy(
                        activeVote = null,
                        lastCompletedVoteSnapshot = activeVotes,
                        indictedPlayerId = accused,
                        winningAccuserCandidate = vote.accuserPlayerId,
                        awaitingIndictmentResolution = true,
                        lastEventLogicalMs = nowLogicalMs
                    ),
                    lastEventLogicalMs = nowLogicalMs
                )
                GameTransitionOutcome.Applied("ACCUSATION_PASSED_AT_TIMEOUT_${accused.value}")
            } else {
                state = state.copy(
                    phase = SpyRoundPhase.DISCUSSION,
                    currentRound = round.copy(
                        activeVote = null,
                        lastCompletedVoteSnapshot = activeVotes,
                        discussionResumedAtLogicalMs = nowLogicalMs,
                        lastEventLogicalMs = nowLogicalMs
                    ),
                    lastEventLogicalMs = nowLogicalMs
                )
                GameTransitionOutcome.Applied("ACCUSATION_TIMEOUT_RESUMED_DISCUSSION")
            }
        }

        // رأی‌گیری نهایی: بیشترین رأی (Plurality)؛ در تساوی یا نبود رأی -> هیچ اتهامی ثبت نمی‌شود و جاسوس برنده است!
        val counts = LinkedHashMap<PlayerId, Int>()
        for (suspect in activeVotes.values) {
            if (suspect != null && suspect in remainingIds) {
                counts[suspect] = (counts[suspect] ?: 0) + 1
            }
        }
        val maxVotes = counts.values.maxOrNull() ?: 0
        val topCandidates = if (maxVotes > 0) {
            counts.entries.filter { it.value == maxVotes }.map { it.key }
        } else {
            emptyList()
        }

        return if (topCandidates.size == 1) {
            val indicted = topCandidates.first()
            state = state.copy(
                currentRound = round.copy(
                    activeVote = null,
                    lastCompletedVoteSnapshot = activeVotes,
                    indictedPlayerId = indicted,
                    winningAccuserCandidate = null,
                    awaitingIndictmentResolution = true,
                    lastEventLogicalMs = nowLogicalMs
                ),
                lastEventLogicalMs = nowLogicalMs
            )
            GameTransitionOutcome.Applied("FINAL_VOTE_INDICTED_${indicted.value}")
        } else {
            state = state.copy(
                currentRound = round.copy(
                    activeVote = null,
                    lastCompletedVoteSnapshot = activeVotes,
                    indictedPlayerId = null,
                    winningAccuserCandidate = null,
                    awaitingReveal = true,
                    lastEventLogicalMs = nowLogicalMs
                ),
                lastEventLogicalMs = nowLogicalMs
            )
            GameTransitionOutcome.Applied("FINAL_VOTE_TIE_AWAITING_REVEAL")
        }
    }

    private fun determineRoundOutcome(
        round: SpyRoundState,
        reveal: SpyRoundRevealPayload,
        spySet: Set<PlayerId>
    ): Pair<SpyRoundWinnerSide, SpyRoundResolutionReason> {
        val shot = round.pendingSheriffShot
        if (shot != null) {
            return when {
                shot.shooterPlayerId != reveal.sheriffPlayerId ->
                    SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_NON_SHERIFF_FALSE_SHOT
                shot.targetPlayerId == reveal.jokerPlayerId ->
                    SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_JOKER_EXECUTED
                shot.targetPlayerId !in spySet ->
                    SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_SHERIFF_SHOT_INNOCENT
                else ->
                    SpyRoundWinnerSide.CITIZENS to SpyRoundResolutionReason.CITIZENS_WIN_SHERIFF_SHOT_ALL_SPIES
            }
        }

        val mrGuess = round.pendingMrWhiteGuess
        if (mrGuess != null) {
            if (mrGuess.guesserPlayerId != reveal.mrWhitePlayerId) {
                return SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_NON_SPY_FALSE_CLAIM
            }
            val expectedWord = reveal.citizenWordFa ?: reveal.locationNameFa
            val guessedNorm = PersianWordNormalizer.normalize(mrGuess.guessedWordFa)
            val expectedNorm = PersianWordNormalizer.normalize(expectedWord)
            if (guessedNorm.isNotEmpty() && guessedNorm == expectedNorm) {
                return SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_MR_WHITE_GUESSED_WORD
            }
            val remainingAfterMiss = round.remainingActivePlayerIds(state.activePlayerIds) - mrGuess.guesserPlayerId
            val remNonCitizens = spySet.count { it in remainingAfterMiss }
            val remCitizens = remainingAfterMiss.count { it !in spySet }
            return if (remNonCitizens > 0 && remNonCitizens >= remCitizens) {
                SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_PARITY_REACHED
            } else {
                SpyRoundWinnerSide.CITIZENS to SpyRoundResolutionReason.CITIZENS_WIN_SPY_WRONG_GUESS
            }
        }

        val guess = round.pendingSpyGuess
        if (guess != null) {
            return when {
                guess.guesserPlayerId !in spySet ->
                    SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_NON_SPY_FALSE_CLAIM
                guess.guessedLocationId == reveal.locationId ->
                    SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_SPY_GUESSED_LOCATION
                else ->
                    SpyRoundWinnerSide.CITIZENS to SpyRoundResolutionReason.CITIZENS_WIN_SPY_WRONG_GUESS
            }
        }

        if (round.spyGuessTimedOut) {
            if (round.pendingMrWhiteGuessMode) {
                val caught = round.caughtSpyPlayerId
                val remainingAfterTimeout = if (caught != null) {
                    round.remainingActivePlayerIds(state.activePlayerIds) - caught
                } else {
                    round.remainingActivePlayerIds(state.activePlayerIds)
                }
                val remNonCitizens = spySet.count { it in remainingAfterTimeout }
                val remCitizens = remainingAfterTimeout.count { it !in spySet }
                if (remNonCitizens > 0 && remNonCitizens >= remCitizens) {
                    return SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_PARITY_REACHED
                }
            }
            return SpyRoundWinnerSide.CITIZENS to SpyRoundResolutionReason.CITIZENS_WIN_SPY_GUESS_TIMEOUT
        }

        val indicted = round.indictedPlayerId
        if (indicted != null) {
            if (reveal.variantMode == SpyVariantMode.BLACK_SPY && indicted == reveal.jokerPlayerId) {
                return SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_JOKER_EXECUTED
            }
            if (reveal.variantMode == SpyVariantMode.MR_WHITE) {
                val remainingAfterIndict = round.remainingActivePlayerIds(state.activePlayerIds) - indicted
                val remNonCitizens = spySet.count { it in remainingAfterIndict }
                val remCitizens = remainingAfterIndict.count { it !in spySet }
                return when {
                    remNonCitizens == 0 ->
                        SpyRoundWinnerSide.CITIZENS to SpyRoundResolutionReason.CITIZENS_WIN_MR_WHITE_ALL_ELIMINATED
                    remNonCitizens >= remCitizens ->
                        SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_PARITY_REACHED
                    else ->
                        SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_WRONG_INDICTMENT
                }
            }
            return if (indicted in spySet) {
                SpyRoundWinnerSide.CITIZENS to SpyRoundResolutionReason.CITIZENS_WIN_CAUGHT_SPY_NO_GUESS
            } else {
                SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_WRONG_INDICTMENT
            }
        }
        return SpyRoundWinnerSide.SPIES to SpyRoundResolutionReason.SPIES_WIN_FINAL_VOTE_TIE
    }

    private fun syncParticipants(context: GameSessionContext) {
        val updatedScores = state.cumulativeScores.toMutableMap()
        for (pid in context.participants.keys) {
            if (pid !in updatedScores) {
                updatedScores[pid] = 0
            }
        }
        state = state.copy(
            participants = context.participants,
            cumulativeScores = updatedScores
        )
    }

    companion object {
        private fun createInitialState(
            config: SpyConfig,
            initialParticipants: List<GameParticipantSnapshot>,
            matchSeed: ByteArray
        ): SpyMatchState {
            val matchIdHex = matchSeed.take(16).joinToString("") { b ->
                "%02x".format(b.toInt() and 0xFF)
            }
            val participantsMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(initialParticipants.size)
            val scores = LinkedHashMap<PlayerId, Int>(initialParticipants.size)
            for (p in initialParticipants.sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))) {
                participantsMap[p.playerId] = p
                scores[p.playerId] = 0
            }
            return SpyMatchState(
                matchId = "spy-$matchIdHex",
                config = config,
                phase = SpyRoundPhase.DEALING_PENDING,
                currentRoundIndex = 1,
                participants = participantsMap,
                enabledLocations = config.enabledLocations(),
                enabledWordPairs = config.enabledWordPairs(),
                cumulativeScores = scores,
                standings = computeCompetitionStandings(scores)
            )
        }

        fun computeCompetitionStandings(scores: Map<PlayerId, Int>): List<PlayerMatchStanding> {
            val sorted = scores.entries.sortedWith(
                compareByDescending<Map.Entry<PlayerId, Int>> { it.value }
                    .thenBy { it.key.value }
            )
            val result = ArrayList<PlayerMatchStanding>(sorted.size)
            var previousScore: Int? = null
            var currentRank = 0
            sorted.forEachIndexed { idx, (pid, score) ->
                val prev = previousScore
                if (prev == null || score != prev) {
                    currentRank = idx + 1
                    previousScore = score
                }
                result += PlayerMatchStanding(
                    playerId = pid,
                    totalScore = score,
                    rank = currentRank
                )
            }
            return result
        }
    }
}
