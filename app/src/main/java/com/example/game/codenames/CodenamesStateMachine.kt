package com.example.game.codenames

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
 * ماشین وضعیت قطعی و خالص بازی «کدنیمز» (حالت کلاسیک تیمی ۵×۵ و حالت همکاری دوئت با تایمر منطقی اختیاری).
 *
 * اصول امنیت و قطعیت:
 * - تنها از زمان منطقی (`nowLogicalMs`) و `matchSeed` استفاده می‌کند و فاقد هرگونه `Random` یا ساعت محلی است.
 * - تا پیش از افشای هر کارت با [CodenamesCommand.RevealGuessedCard] و تأیید تعهد SHA-256 همان کارت،
 *   هیچ رنگی از کارت‌های کشف‌نشده در وضعیت عمومی ثبت نمی‌شود.
 */
class CodenamesStateMachine(
    rawConfig: CodenamesConfig,
    initialParticipants: List<GameParticipantSnapshot>,
    matchSeed: ByteArray
) : GameSessionStateMachine<CodenamesMatchState, CodenamesCommand> {

    override val gameId: String = CodenamesConstants.GAME_ID

    private val matchId: String = buildDeterministicMatchId(matchSeed)
    private val effectiveConfig: CodenamesConfig = run {
        val activeCount = initialParticipants.count { it.isActive }
        val resolvedMode = rawConfig.resolveModeForPlayerCount(activeCount)
        rawConfig.copy(mode = resolvedMode, isAutoMode = false)
    }

    override var state: CodenamesMatchState = run {
        val partMap = LinkedHashMap<PlayerId, GameParticipantSnapshot>(initialParticipants.size)
        for (p in initialParticipants.sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))) {
            partMap[p.playerId] = p
        }
        val scores = partMap.keys.associateWith { 0 }
        CodenamesMatchState(
            matchId = matchId,
            config = effectiveConfig,
            phase = CodenamesPhase.TEAM_SETUP,
            participants = partMap,
            scores = scores,
            standings = computeCompetitionStandings(scores)
        )
    }
        private set

    override val isMatchFinished: Boolean
        get() = state.phase == CodenamesPhase.MATCH_FINISHED

    override val finalStandings: List<PlayerMatchStanding>
        get() = state.standings

    override fun applyCommand(
        context: GameSessionContext,
        actionId: ActionId,
        command: CodenamesCommand
    ): GameTransitionOutcome {
        syncParticipantsFromContext(context)
        return when (command) {
            is CodenamesCommand.AssignTeamRole -> handleAssignTeamRole(context, command)
            is CodenamesCommand.AutoAssignTeams -> handleAutoAssignTeams(context, command)
            is CodenamesCommand.LockTeamsToStartDeal -> handleLockTeamsToStartDeal(context, command)
            is CodenamesCommand.CommitCodenamesDeal -> handleCommitDeal(command)
            is CodenamesCommand.SubmitClue -> handleSubmitClue(command)
            is CodenamesCommand.ExpireClueTimer -> handleExpireClueTimer(command)
            is CodenamesCommand.ToggleCardSuggestion -> handleToggleSuggestion(command)
            is CodenamesCommand.ConfirmCardGuess -> handleConfirmGuess(command)
            is CodenamesCommand.RevealGuessedCard -> handleRevealCard(context, command)
            is CodenamesCommand.EndGuessTurn -> handleEndGuessTurn(command)
            is CodenamesCommand.ExpireGuessTimer -> handleExpireGuessTimer(command)
            is CodenamesCommand.CommitFullBoardReveal -> handleCommitFullReveal(context, command)
            is CodenamesCommand.CancelRoundDealerUnavailable -> handleCancelDealerUnavailable(command)
        }
    }

    override fun onParticipantStatusChanged(
        context: GameSessionContext,
        playerId: PlayerId,
        newStatus: ParticipantStatus
    ): GameTransitionOutcome? {
        syncParticipantsFromContext(context)
        val permanentRemoval = newStatus == ParticipantStatus.LEFT || newStatus == ParticipantStatus.KICKED

        if (permanentRemoval && state.cards.isNotEmpty()) {
            val cleanedCards = state.cards.map { card ->
                if (playerId in card.suggestedByPlayerIds) {
                    card.copy(suggestedByPlayerIds = card.suggestedByPlayerIds - playerId)
                } else {
                    card
                }
            }
            if (cleanedCards != state.cards) {
                state = state.copy(cards = cleanedCards)
            }
        }

        if (state.phase == CodenamesPhase.MATCH_FINISHED) {
            if (permanentRemoval && state.dealerPlayerId == playerId && !state.fullBoardRevealed) {
                state = state.copy(dealerUnavailable = true)
            }
            return null
        }

        if (state.phase == CodenamesPhase.TEAM_SETUP) {
            if (permanentRemoval && playerId in state.roleAssignments) {
                state = state.copy(roleAssignments = state.roleAssignments - playerId)
            }
            if (state.activePlayerIds.size < effectiveConfig.mode.minPlayers) {
                return finishMatch(
                    reason = CodenamesMatchFinishReason.INSUFFICIENT_TEAM_PLAYERS,
                    winningTeam = null,
                    duetVictory = if (effectiveConfig.mode == CodenamesMode.DUET_COOP) false else null,
                    nowLogicalMs = state.lastEventLogicalMs
                )
            }
            return null
        }

        // در میانه مسابقه: بررسی در دسترس بودن پخش‌کننده و کفایت تیم‌ها در صورت خروج دائمی
        if (permanentRemoval) {
            val updatedRoles = state.roleAssignments - playerId
            state = state.copy(roleAssignments = updatedRoles)

            if (state.dealerPlayerId == playerId &&
                (state.phase == CodenamesPhase.DEALING_PENDING || !state.fullBoardRevealed)
            ) {
                state = state.copy(dealerUnavailable = true)
            }

            if (!hasMinimumActiveTeamCoverage(state)) {
                return finishMatch(
                    reason = CodenamesMatchFinishReason.INSUFFICIENT_TEAM_PLAYERS,
                    winningTeam = null,
                    duetVictory = if (effectiveConfig.mode == CodenamesMode.DUET_COOP) false else null,
                    nowLogicalMs = state.lastEventLogicalMs
                )
            }
        }
        return null
    }

    override fun onEarlyTermination(context: GameSessionContext): GameTransitionOutcome {
        syncParticipantsFromContext(context)
        if (state.phase == CodenamesPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Applied("ALREADY_FINISHED")
        }
        return finishMatch(
            reason = CodenamesMatchFinishReason.EARLY_TERMINATION,
            winningTeam = null,
            duetVictory = if (effectiveConfig.mode == CodenamesMode.DUET_COOP) false else null,
            nowLogicalMs = state.lastEventLogicalMs
        )
    }

    // -------------------------------------------------------------------------
    // Phase Handlers
    // -------------------------------------------------------------------------

    private fun handleAssignTeamRole(
        context: GameSessionContext,
        cmd: CodenamesCommand.AssignTeamRole
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.TEAM_SETUP) {
            return GameTransitionOutcome.Rejected("ROLE_ASSIGNMENT_ONLY_IN_TEAM_SETUP")
        }
        if (cmd.actorPlayerId !in state.activePlayerIds) {
            return GameTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (cmd.targetPlayerId !in state.activePlayerIds) {
            return GameTransitionOutcome.Rejected("TARGET_NOT_ACTIVE")
        }
        val canAssignOther = context.governanceMode == RoomGovernanceMode.PLAYER_HOST &&
            context.humanHostPlayerId == cmd.actorPlayerId
        if (cmd.actorPlayerId != cmd.targetPlayerId && !canAssignOther) {
            return GameTransitionOutcome.Rejected("CANNOT_ASSIGN_OTHER_PLAYER_ROLE")
        }
        if (!isRoleValidForMode(cmd.role, effectiveConfig.mode)) {
            return GameTransitionOutcome.Rejected("ROLE_INCOMPATIBLE_WITH_MODE")
        }

        val updated = state.roleAssignments.toMutableMap()
        updated[cmd.targetPlayerId] = cmd.role
        state = state.copy(
            roleAssignments = updated,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("ASSIGNED_${cmd.role.wireCode}")
    }

    private fun handleAutoAssignTeams(
        context: GameSessionContext,
        cmd: CodenamesCommand.AutoAssignTeams
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.TEAM_SETUP) {
            return GameTransitionOutcome.Rejected("AUTO_ASSIGN_ONLY_IN_TEAM_SETUP")
        }
        if (cmd.actorPlayerId !in state.activePlayerIds) {
            return GameTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (!canActorManageTeams(context, cmd.actorPlayerId)) {
            return GameTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_MANAGE_TEAMS")
        }
        val sortedActive = state.participants.values
            .filter { it.isActive }
            .sortedWith(compareBy({ it.joinOrder }, { it.playerId.value }))
            .map { it.playerId }

        if (sortedActive.size < effectiveConfig.mode.minPlayers ||
            sortedActive.size > effectiveConfig.mode.maxPlayers
        ) {
            return GameTransitionOutcome.Rejected("PLAYER_COUNT_INVALID_FOR_MODE")
        }

        val assigned = LinkedHashMap<PlayerId, CodenamesTeamRole>(sortedActive.size)
        when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                assigned[sortedActive[0]] = CodenamesTeamRole.RED_SPYMASTER
                assigned[sortedActive[1]] = CodenamesTeamRole.BLUE_SPYMASTER
                sortedActive.drop(2).forEachIndexed { idx, pid ->
                    assigned[pid] = if (idx % 2 == 0) {
                        CodenamesTeamRole.RED_OPERATIVE
                    } else {
                        CodenamesTeamRole.BLUE_OPERATIVE
                    }
                }
            }
            CodenamesMode.DUET_COOP -> {
                sortedActive.forEachIndexed { idx, pid ->
                    assigned[pid] = if (idx % 2 == 0) {
                        CodenamesTeamRole.SIDE_A
                    } else {
                        CodenamesTeamRole.SIDE_B
                    }
                }
            }
        }
        state = state.copy(
            roleAssignments = assigned,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("AUTO_ASSIGNED_TEAMS")
    }

    private fun handleLockTeamsToStartDeal(
        context: GameSessionContext,
        cmd: CodenamesCommand.LockTeamsToStartDeal
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.TEAM_SETUP) {
            return GameTransitionOutcome.Rejected("LOCK_TEAMS_ONLY_IN_TEAM_SETUP")
        }
        if (cmd.actorPlayerId !in state.activePlayerIds) {
            return GameTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (!canActorManageTeams(context, cmd.actorPlayerId)) {
            return GameTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_MANAGE_TEAMS")
        }
        if (!state.canLockTeamsToStart()) {
            return GameTransitionOutcome.Rejected("TEAMS_INCOMPLETE")
        }
        state = state.copy(
            phase = CodenamesPhase.DEALING_PENDING,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("TEAMS_LOCKED_DEALING_PENDING")
    }

    private fun handleCommitDeal(
        cmd: CodenamesCommand.CommitCodenamesDeal
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.DEALING_PENDING) {
            return GameTransitionOutcome.Rejected("DEAL_ONLY_IN_DEALING_PENDING")
        }
        if (cmd.words.size != CodenamesConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("INVALID_BOARD_WORD_COUNT")
        }
        val normalizedWords = cmd.words.map { PersianWordNormalizer.normalize(it) }
        if (normalizedWords.any { it.isEmpty() } || normalizedWords.toSet().size != CodenamesConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("DUPLICATE_OR_BLANK_BOARD_WORDS")
        }
        if (cmd.cardCommitments.size != CodenamesConstants.BOARD_SIZE ||
            cmd.cardCommitments.any { it.size != HiddenStateCommitment.HASH_SIZE_BYTES }
        ) {
            return GameTransitionOutcome.Rejected("INVALID_CARD_COMMITMENTS")
        }
        if (cmd.fullRevealCommitmentHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
            return GameTransitionOutcome.Rejected("INVALID_FULL_COMMITMENT_HASH")
        }

        val activeIds = state.activePlayerIds
        when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                if (cmd.startingTeam == null) {
                    return GameTransitionOutcome.Rejected("CLASSIC_REQUIRES_STARTING_TEAM")
                }
                if (cmd.duetSideBCardCommitments.isNotEmpty()) {
                    return GameTransitionOutcome.Rejected("CLASSIC_FORBIDS_DUET_COMMITMENTS")
                }
                val expectedSpymasters = activeIds.filter { pid ->
                    state.roleAssignments[pid]?.isClassicSpymaster == true
                }.toSet()
                if (cmd.sealedKeycardsByPlayer.keys != expectedSpymasters) {
                    return GameTransitionOutcome.Rejected("CLASSIC_SEALED_KEYCARDS_MUST_MATCH_SPYMASTERS_ONLY")
                }
            }
            CodenamesMode.DUET_COOP -> {
                if (cmd.startingTeam != null) {
                    return GameTransitionOutcome.Rejected("DUET_FORBIDS_STARTING_TEAM")
                }
                if (cmd.duetSideBCardCommitments.size != CodenamesConstants.BOARD_SIZE ||
                    cmd.duetSideBCardCommitments.any { it.size != HiddenStateCommitment.HASH_SIZE_BYTES }
                ) {
                    return GameTransitionOutcome.Rejected("DUET_REQUIRES_SIDE_B_COMMITMENTS")
                }
                if (cmd.sealedKeycardsByPlayer.keys != activeIds) {
                    return GameTransitionOutcome.Rejected("DUET_SEALED_KEYCARDS_MUST_MATCH_ACTIVE_PLAYERS")
                }
            }
        }

        val cards = cmd.words.mapIndexed { idx, w ->
            CodenamesCardState(index = idx, wordFa = w.trim())
        }
        val redCount = if (effectiveConfig.mode == CodenamesMode.CLASSIC_TEAMS) {
            if (cmd.startingTeam == CodenamesTeam.RED) 9 else 8
        } else 0
        val blueCount = if (effectiveConfig.mode == CodenamesMode.CLASSIC_TEAMS) {
            if (cmd.startingTeam == CodenamesTeam.BLUE) 9 else 8
        } else 0

        state = state.copy(
            phase = CodenamesPhase.SPYMASTER_CLUE,
            dealerPlayerId = cmd.dealerPlayerId,
            startingTeam = cmd.startingTeam,
            currentTeam = cmd.startingTeam,
            duetClueGiverSide = if (effectiveConfig.mode == CodenamesMode.DUET_COOP) CodenamesDuetSide.SIDE_A else null,
            cards = cards,
            cardCommitments = cmd.cardCommitments.map { it.copyOf() },
            duetSideBCardCommitments = cmd.duetSideBCardCommitments.map { it.copyOf() },
            fullRevealCommitmentHash = cmd.fullRevealCommitmentHash.copyOf(),
            sealedKeycardsByPlayer = cmd.sealedKeycardsByPlayer.mapValues { (_, v) -> v.copyOf() },
            dealerSealedRevealEnvelope = cmd.dealerSealedRevealEnvelope.copyOf(),
            redRemaining = redCount,
            blueRemaining = blueCount,
            duetAgentsFound = 0,
            duetTokensRemaining = if (effectiveConfig.mode == CodenamesMode.DUET_COOP) effectiveConfig.duetTimerTokens else 0,
            turnCounter = 1,
            turnPhaseStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("COMMITTED_CODENAMES_DEAL")
    }

    private fun handleSubmitClue(
        cmd: CodenamesCommand.SubmitClue
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.SPYMASTER_CLUE) {
            return GameTransitionOutcome.Rejected("CLUE_ONLY_IN_SPYMASTER_PHASE")
        }
        if (!state.isActiveSpymasterForCurrentTurn(cmd.spymasterPlayerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE_SPYMASTER_FOR_TURN")
        }
        if (cmd.count !in CodenamesConstants.CLUE_COUNT_UNLIMITED..CodenamesConstants.MAX_CLUE_COUNT) {
            return GameTransitionOutcome.Rejected("INVALID_CLUE_COUNT")
        }

        val trimmed = cmd.clueWordFa.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) {
            return GameTransitionOutcome.Rejected("CLUE_MUST_BE_SINGLE_NON_EMPTY_WORD")
        }

        val normClue = PersianWordNormalizer.normalize(trimmed)
        if (normClue.isEmpty() || ' ' in normClue) {
            return GameTransitionOutcome.Rejected("CLUE_MUST_BE_SINGLE_WORD")
        }

        if (effectiveConfig.enforceBoardWordClueCheck) {
            val violatesBoard = state.cards.any { card ->
                val stillRelevant = when (effectiveConfig.mode) {
                    CodenamesMode.CLASSIC_TEAMS -> !card.isRevealedClassic
                    CodenamesMode.DUET_COOP -> !card.isDuetGreenSolved
                }
                if (!stillRelevant) {
                    false
                } else {
                    val normCard = PersianWordNormalizer.normalize(card.wordFa)
                    normCard.isNotEmpty() &&
                        (normClue == normCard || normClue.contains(normCard) || normCard.contains(normClue))
                }
            }
            if (violatesBoard) {
                return GameTransitionOutcome.Rejected("CLUE_MATCHES_OR_CONTAINS_BOARD_WORD")
            }
        }

        val entry = CodenamesClueEntry(
            turnNumber = state.turnCounter,
            spymasterPlayerId = cmd.spymasterPlayerId,
            team = state.currentTeam,
            duetSide = state.duetClueGiverSide,
            wordFa = trimmed,
            count = cmd.count,
            givenAtLogicalMs = cmd.nowLogicalMs
        )
        val guessesAllowed = if (cmd.count <= 0) {
            CodenamesConstants.GUESSES_UNLIMITED
        } else {
            cmd.count + 1
        }
        state = state.copy(
            phase = CodenamesPhase.OPERATIVE_GUESS,
            clueHistory = state.clueHistory + entry,
            currentClue = entry,
            guessesRemaining = guessesAllowed,
            guessesMadeThisTurn = 0,
            pendingRevealCardIndex = null,
            pendingRevealGuessPlayerId = null,
            turnPhaseStartedAtLogicalMs = cmd.nowLogicalMs,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("CLUE_SUBMITTED_${trimmed}_${cmd.count}")
    }

    private fun handleExpireClueTimer(
        cmd: CodenamesCommand.ExpireClueTimer
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.SPYMASTER_CLUE) {
            return GameTransitionOutcome.Rejected("NOT_IN_SPYMASTER_CLUE")
        }
        val limitMs = effectiveConfig.turnTimerMs
            ?: return GameTransitionOutcome.Rejected("TIMER_DISABLED")
        if (cmd.expectedTurnCounter != state.turnCounter) {
            return GameTransitionOutcome.Rejected("STALE_TURN_COUNTER")
        }
        val started = state.turnPhaseStartedAtLogicalMs
            ?: return GameTransitionOutcome.Rejected("TURN_START_UNSET")
        if (cmd.nowLogicalMs < started + limitMs) {
            return GameTransitionOutcome.Rejected("CLUE_TIMER_NOT_EXPIRED")
        }
        return advanceToNextTurnOrFinish(nowLogicalMs = cmd.nowLogicalMs, summary = "CLUE_TIMER_EXPIRED")
    }

    private fun handleToggleSuggestion(
        cmd: CodenamesCommand.ToggleCardSuggestion
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.OPERATIVE_GUESS || state.pendingRevealCardIndex != null) {
            return GameTransitionOutcome.Rejected("SUGGESTIONS_UNAVAILABLE")
        }
        if (!state.isActiveGuesserForCurrentTurn(cmd.playerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE_GUESSER")
        }
        if (cmd.cardIndex !in 0 until CodenamesConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("INVALID_CARD_INDEX")
        }
        val target = state.cards[cmd.cardIndex]
        if (!target.isGuessableFor(effectiveConfig.mode, state.duetClueGiverSide)) {
            return GameTransitionOutcome.Rejected("CARD_ALREADY_REVEALED")
        }
        val updatedSuggestions = if (cmd.playerId in target.suggestedByPlayerIds) {
            target.suggestedByPlayerIds - cmd.playerId
        } else {
            target.suggestedByPlayerIds + cmd.playerId
        }
        val updatedCards = state.cards.toMutableList()
        updatedCards[cmd.cardIndex] = target.copy(suggestedByPlayerIds = updatedSuggestions)
        state = state.copy(
            cards = updatedCards,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("TOGGLED_SUGGESTION_${cmd.cardIndex}")
    }

    private fun handleConfirmGuess(
        cmd: CodenamesCommand.ConfirmCardGuess
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.OPERATIVE_GUESS) {
            return GameTransitionOutcome.Rejected("GUESS_ONLY_IN_OPERATIVE_PHASE")
        }
        if (state.pendingRevealCardIndex != null) {
            return GameTransitionOutcome.Rejected("AWAITING_CARD_REVEAL")
        }
        if (!state.isActiveGuesserForCurrentTurn(cmd.playerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE_GUESSER")
        }
        if (cmd.cardIndex !in 0 until CodenamesConstants.BOARD_SIZE) {
            return GameTransitionOutcome.Rejected("INVALID_CARD_INDEX")
        }
        val target = state.cards[cmd.cardIndex]
        if (!target.isGuessableFor(effectiveConfig.mode, state.duetClueGiverSide)) {
            return GameTransitionOutcome.Rejected("CARD_NOT_GUESSABLE")
        }
        state = state.copy(
            pendingRevealCardIndex = cmd.cardIndex,
            pendingRevealGuessPlayerId = cmd.playerId,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("GUESS_CONFIRMED_${cmd.cardIndex}")
    }

    private fun handleRevealCard(
        context: GameSessionContext,
        cmd: CodenamesCommand.RevealGuessedCard
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.OPERATIVE_GUESS || state.pendingRevealCardIndex != cmd.cardIndex) {
            return GameTransitionOutcome.Rejected("NO_MATCHING_PENDING_GUESS")
        }
        val idx = cmd.cardIndex
        val dealContext = HiddenDealContext(
            roomId = context.roomId,
            matchId = state.matchId,
            roundIndex = 1,
            gameId = CodenamesConstants.GAME_ID
        )
        val sideTag = when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> CodenamesConstants.SIDE_TAG_CLASSIC
            CodenamesMode.DUET_COOP -> {
                if (state.duetClueGiverSide == CodenamesDuetSide.SIDE_B) {
                    CodenamesConstants.SIDE_TAG_DUET_B
                } else {
                    CodenamesConstants.SIDE_TAG_DUET_A
                }
            }
        }
        val expectedHash = when (sideTag) {
            CodenamesConstants.SIDE_TAG_DUET_B -> state.duetSideBCardCommitments[idx]
            else -> state.cardCommitments[idx]
        }
        val validCommitment = CodenamesCommitment.verifyCardCommitment(
            expectedHash = expectedHash,
            context = dealContext,
            sideTag = sideTag,
            cardIndex = idx,
            color = cmd.revealedColor,
            salt = cmd.salt
        )
        if (!validCommitment) {
            return GameTransitionOutcome.Rejected("INVALID_CARD_COMMITMENT")
        }

        val guesser = state.pendingRevealGuessPlayerId
        val updatedCards = state.cards.toMutableList()
        val oldCard = updatedCards[idx]

        when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                updatedCards[idx] = oldCard.copy(
                    revealedColor = cmd.revealedColor,
                    revealedByPlayerId = guesser,
                    suggestedByPlayerIds = emptySet()
                )
                val nextRed = if (cmd.revealedColor == CodenamesCardColor.RED) {
                    (state.redRemaining - 1).coerceAtLeast(0)
                } else state.redRemaining
                val nextBlue = if (cmd.revealedColor == CodenamesCardColor.BLUE) {
                    (state.blueRemaining - 1).coerceAtLeast(0)
                } else state.blueRemaining

                state = state.copy(
                    cards = updatedCards,
                    redRemaining = nextRed,
                    blueRemaining = nextBlue,
                    pendingRevealCardIndex = null,
                    pendingRevealGuessPlayerId = null,
                    lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
                )

                val turnTeam = state.currentTeam ?: CodenamesTeam.RED
                return when {
                    cmd.revealedColor == CodenamesCardColor.ASSASSIN -> finishMatch(
                        reason = CodenamesMatchFinishReason.CLASSIC_ASSASSIN_HIT,
                        winningTeam = turnTeam.opponent(),
                        duetVictory = null,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                    nextRed == 0 -> finishMatch(
                        reason = CodenamesMatchFinishReason.CLASSIC_ALL_CARDS_FOUND,
                        winningTeam = CodenamesTeam.RED,
                        duetVictory = null,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                    nextBlue == 0 -> finishMatch(
                        reason = CodenamesMatchFinishReason.CLASSIC_ALL_CARDS_FOUND,
                        winningTeam = CodenamesTeam.BLUE,
                        duetVictory = null,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                    cmd.revealedColor == turnTeam.cardColor() -> {
                        val nextGuesses = if (state.guessesRemaining == CodenamesConstants.GUESSES_UNLIMITED) {
                            CodenamesConstants.GUESSES_UNLIMITED
                        } else {
                            (state.guessesRemaining - 1).coerceAtLeast(0)
                        }
                        val nextMade = state.guessesMadeThisTurn + 1
                        state = state.copy(
                            guessesRemaining = nextGuesses,
                            guessesMadeThisTurn = nextMade
                        )
                        if (nextGuesses == 0) {
                            advanceToNextTurnOrFinish(cmd.nowLogicalMs, "CARD_REVEALED_TURN_COMPLETE")
                        } else {
                            GameTransitionOutcome.Applied("CARD_${idx}_CORRECT")
                        }
                    }
                    else -> {
                        advanceToNextTurnOrFinish(cmd.nowLogicalMs, "CARD_${idx}_TURN_ENDED")
                    }
                }
            }

            CodenamesMode.DUET_COOP -> {
                val updatedCard = when (state.duetClueGiverSide) {
                    CodenamesDuetSide.SIDE_B -> oldCard.copy(
                        revealedSideBColor = cmd.revealedColor,
                        revealedColor = if (cmd.revealedColor == CodenamesCardColor.GREEN_AGENT ||
                            cmd.revealedColor == CodenamesCardColor.ASSASSIN
                        ) cmd.revealedColor else oldCard.revealedColor,
                        revealedByPlayerId = guesser,
                        suggestedByPlayerIds = emptySet()
                    )
                    else -> oldCard.copy(
                        revealedSideAColor = cmd.revealedColor,
                        revealedColor = if (cmd.revealedColor == CodenamesCardColor.GREEN_AGENT ||
                            cmd.revealedColor == CodenamesCardColor.ASSASSIN
                        ) cmd.revealedColor else oldCard.revealedColor,
                        revealedByPlayerId = guesser,
                        suggestedByPlayerIds = emptySet()
                    )
                }
                updatedCards[idx] = updatedCard
                val nextGreenFound = updatedCards.count { it.isDuetGreenSolved }

                state = state.copy(
                    cards = updatedCards,
                    duetAgentsFound = nextGreenFound,
                    pendingRevealCardIndex = null,
                    pendingRevealGuessPlayerId = null,
                    lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
                )

                return when {
                    cmd.revealedColor == CodenamesCardColor.ASSASSIN -> finishMatch(
                        reason = CodenamesMatchFinishReason.DUET_ASSASSIN_HIT,
                        winningTeam = null,
                        duetVictory = false,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                    nextGreenFound >= CodenamesConstants.DUET_TOTAL_GREEN_AGENTS -> finishMatch(
                        reason = CodenamesMatchFinishReason.DUET_ALL_AGENTS_FOUND,
                        winningTeam = null,
                        duetVictory = true,
                        nowLogicalMs = cmd.nowLogicalMs
                    )
                    cmd.revealedColor == CodenamesCardColor.GREEN_AGENT -> {
                        val nextGuesses = if (state.guessesRemaining == CodenamesConstants.GUESSES_UNLIMITED) {
                            CodenamesConstants.GUESSES_UNLIMITED
                        } else {
                            (state.guessesRemaining - 1).coerceAtLeast(0)
                        }
                        state = state.copy(
                            guessesRemaining = nextGuesses,
                            guessesMadeThisTurn = state.guessesMadeThisTurn + 1
                        )
                        if (nextGuesses == 0) {
                            advanceToNextTurnOrFinish(cmd.nowLogicalMs, "DUET_GREEN_TURN_COMPLETE")
                        } else {
                            GameTransitionOutcome.Applied("DUET_CARD_${idx}_GREEN")
                        }
                    }
                    else -> {
                        advanceToNextTurnOrFinish(cmd.nowLogicalMs, "DUET_CARD_${idx}_NEUTRAL_END")
                    }
                }
            }
        }
    }

    private fun handleEndGuessTurn(cmd: CodenamesCommand.EndGuessTurn): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.OPERATIVE_GUESS) {
            return GameTransitionOutcome.Rejected("END_TURN_ONLY_IN_GUESS_PHASE")
        }
        if (state.pendingRevealCardIndex != null) {
            return GameTransitionOutcome.Rejected("AWAITING_CARD_REVEAL")
        }
        if (!state.isActiveGuesserForCurrentTurn(cmd.playerId)) {
            return GameTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE_GUESSER")
        }
        if (state.guessesMadeThisTurn < 1) {
            return GameTransitionOutcome.Rejected("MUST_MAKE_AT_LEAST_ONE_GUESS")
        }
        return advanceToNextTurnOrFinish(cmd.nowLogicalMs, "OPERATIVE_ENDED_TURN")
    }

    private fun handleExpireGuessTimer(cmd: CodenamesCommand.ExpireGuessTimer): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.OPERATIVE_GUESS || state.pendingRevealCardIndex != null) {
            return GameTransitionOutcome.Rejected("NOT_IN_EXPIREABLE_GUESS_PHASE")
        }
        val limitMs = effectiveConfig.turnTimerMs
            ?: return GameTransitionOutcome.Rejected("TIMER_DISABLED")
        if (cmd.expectedTurnCounter != state.turnCounter) {
            return GameTransitionOutcome.Rejected("STALE_TURN_COUNTER")
        }
        val started = state.turnPhaseStartedAtLogicalMs
            ?: return GameTransitionOutcome.Rejected("TURN_START_UNSET")
        if (cmd.nowLogicalMs < started + limitMs) {
            return GameTransitionOutcome.Rejected("GUESS_TIMER_NOT_EXPIRED")
        }
        return advanceToNextTurnOrFinish(cmd.nowLogicalMs, "GUESS_TIMER_EXPIRED")
    }

    private fun handleCommitFullReveal(
        context: GameSessionContext,
        cmd: CodenamesCommand.CommitFullBoardReveal
    ): GameTransitionOutcome {
        if (state.phase != CodenamesPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("FULL_REVEAL_ONLY_WHEN_FINISHED")
        }
        if (state.fullBoardRevealed) {
            return GameTransitionOutcome.Rejected("FULL_BOARD_ALREADY_REVEALED")
        }
        val expectedFullHash = state.fullRevealCommitmentHash
            ?: return GameTransitionOutcome.Rejected("MISSING_FULL_COMMITMENT_HASH")

        val dealContext = HiddenDealContext(
            roomId = context.roomId,
            matchId = state.matchId,
            roundIndex = 1,
            gameId = CodenamesConstants.GAME_ID
        )
        val encodedReveal = CodenamesFullRevealPayloadCodec.encode(cmd.revealPayload)
        if (!HiddenStateCommitment.verifyCommitment(expectedFullHash, dealContext, encodedReveal, cmd.fullRevealSalt)) {
            return GameTransitionOutcome.Rejected("INVALID_FULL_BOARD_COMMITMENT")
        }

        val payload = cmd.revealPayload
        if (payload.classicOrSideAColors.size != CodenamesConstants.BOARD_SIZE ||
            payload.cardSalts.size != CodenamesConstants.BOARD_SIZE
        ) {
            return GameTransitionOutcome.Rejected("INVALID_FULL_REVEAL_DIMENSIONS")
        }

        when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                for (i in 0 until CodenamesConstants.BOARD_SIZE) {
                    val ok = CodenamesCommitment.verifyCardCommitment(
                        expectedHash = state.cardCommitments[i],
                        context = dealContext,
                        sideTag = CodenamesConstants.SIDE_TAG_CLASSIC,
                        cardIndex = i,
                        color = payload.classicOrSideAColors[i],
                        salt = payload.cardSalts[i]
                    )
                    if (!ok) return GameTransitionOutcome.Rejected("INVALID_CARD_COMMITMENT_AT_$i")
                }
            }
            CodenamesMode.DUET_COOP -> {
                if (payload.sideBColors.size != CodenamesConstants.BOARD_SIZE ||
                    payload.sideBCardSalts.size != CodenamesConstants.BOARD_SIZE
                ) {
                    return GameTransitionOutcome.Rejected("INVALID_DUET_FULL_REVEAL_DIMENSIONS")
                }
                for (i in 0 until CodenamesConstants.BOARD_SIZE) {
                    val okA = CodenamesCommitment.verifyCardCommitment(
                        expectedHash = state.cardCommitments[i],
                        context = dealContext,
                        sideTag = CodenamesConstants.SIDE_TAG_DUET_A,
                        cardIndex = i,
                        color = payload.classicOrSideAColors[i],
                        salt = payload.cardSalts[i]
                    )
                    val okB = CodenamesCommitment.verifyCardCommitment(
                        expectedHash = state.duetSideBCardCommitments[i],
                        context = dealContext,
                        sideTag = CodenamesConstants.SIDE_TAG_DUET_B,
                        cardIndex = i,
                        color = payload.sideBColors[i],
                        salt = payload.sideBCardSalts[i]
                    )
                    if (!okA || !okB) return GameTransitionOutcome.Rejected("INVALID_DUET_CARD_COMMITMENT_AT_$i")
                }
            }
        }

        val revealedCards = state.cards.mapIndexed { i, card ->
            when (effectiveConfig.mode) {
                CodenamesMode.CLASSIC_TEAMS -> card.copy(
                    revealedColor = payload.classicOrSideAColors[i],
                    suggestedByPlayerIds = emptySet()
                )
                CodenamesMode.DUET_COOP -> {
                    val colA = payload.classicOrSideAColors[i]
                    val colB = payload.sideBColors[i]
                    val combined = when {
                        colA == CodenamesCardColor.ASSASSIN || colB == CodenamesCardColor.ASSASSIN ->
                            CodenamesCardColor.ASSASSIN
                        colA == CodenamesCardColor.GREEN_AGENT || colB == CodenamesCardColor.GREEN_AGENT ->
                            CodenamesCardColor.GREEN_AGENT
                        else -> CodenamesCardColor.NEUTRAL
                    }
                    card.copy(
                        revealedColor = combined,
                        revealedSideAColor = colA,
                        revealedSideBColor = colB,
                        suggestedByPlayerIds = emptySet()
                    )
                }
            }
        }

        state = state.copy(
            cards = revealedCards,
            fullBoardRevealed = true,
            fullRevealCommitmentVerified = true,
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, cmd.nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("FULL_BOARD_REVEALED_AND_VERIFIED")
    }

    private fun handleCancelDealerUnavailable(
        cmd: CodenamesCommand.CancelRoundDealerUnavailable
    ): GameTransitionOutcome {
        if (state.phase == CodenamesPhase.MATCH_FINISHED) {
            return GameTransitionOutcome.Rejected("MATCH_ALREADY_FINISHED")
        }
        return finishMatch(
            reason = CodenamesMatchFinishReason.DEALER_UNAVAILABLE,
            winningTeam = null,
            duetVictory = if (effectiveConfig.mode == CodenamesMode.DUET_COOP) false else null,
            nowLogicalMs = cmd.nowLogicalMs
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun advanceToNextTurnOrFinish(
        nowLogicalMs: Long,
        summary: String
    ): GameTransitionOutcome {
        val clearedCards = state.cards.map { card ->
            if (card.suggestedByPlayerIds.isEmpty()) card else card.copy(suggestedByPlayerIds = emptySet())
        }
        return when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                val nextTeam = (state.currentTeam ?: CodenamesTeam.RED).opponent()
                state = state.copy(
                    phase = CodenamesPhase.SPYMASTER_CLUE,
                    currentTeam = nextTeam,
                    cards = clearedCards,
                    currentClue = null,
                    guessesRemaining = 0,
                    guessesMadeThisTurn = 0,
                    pendingRevealCardIndex = null,
                    pendingRevealGuessPlayerId = null,
                    turnCounter = state.turnCounter + 1,
                    turnPhaseStartedAtLogicalMs = nowLogicalMs,
                    lastEventLogicalMs = maxOf(state.lastEventLogicalMs, nowLogicalMs)
                )
                GameTransitionOutcome.Applied(summary)
            }
            CodenamesMode.DUET_COOP -> {
                val nextTokens = (state.duetTokensRemaining - 1).coerceAtLeast(0)
                if (nextTokens == 0) {
                    state = state.copy(
                        cards = clearedCards,
                        duetTokensRemaining = 0
                    )
                    finishMatch(
                        reason = CodenamesMatchFinishReason.DUET_OUT_OF_TOKENS,
                        winningTeam = null,
                        duetVictory = false,
                        nowLogicalMs = nowLogicalMs
                    )
                } else {
                    val nextSide = (state.duetClueGiverSide ?: CodenamesDuetSide.SIDE_A).opposite()
                    state = state.copy(
                        phase = CodenamesPhase.SPYMASTER_CLUE,
                        duetClueGiverSide = nextSide,
                        cards = clearedCards,
                        currentClue = null,
                        guessesRemaining = 0,
                        guessesMadeThisTurn = 0,
                        pendingRevealCardIndex = null,
                        pendingRevealGuessPlayerId = null,
                        duetTokensRemaining = nextTokens,
                        turnCounter = state.turnCounter + 1,
                        turnPhaseStartedAtLogicalMs = nowLogicalMs,
                        lastEventLogicalMs = maxOf(state.lastEventLogicalMs, nowLogicalMs)
                    )
                    GameTransitionOutcome.Applied(summary)
                }
            }
        }
    }

    private fun finishMatch(
        reason: CodenamesMatchFinishReason,
        winningTeam: CodenamesTeam?,
        duetVictory: Boolean?,
        nowLogicalMs: Long
    ): GameTransitionOutcome {
        val finalScores = computeFinalScores(winningTeam = winningTeam, duetVictory = duetVictory)
        state = state.copy(
            phase = CodenamesPhase.MATCH_FINISHED,
            winningTeam = winningTeam,
            duetVictory = duetVictory,
            finishReason = reason,
            currentClue = null,
            guessesRemaining = 0,
            pendingRevealCardIndex = null,
            pendingRevealGuessPlayerId = null,
            scores = finalScores,
            standings = computeCompetitionStandings(finalScores),
            lastEventLogicalMs = maxOf(state.lastEventLogicalMs, nowLogicalMs)
        )
        return GameTransitionOutcome.Applied("MATCH_FINISHED_${reason.name}")
    }

    private fun computeFinalScores(
        winningTeam: CodenamesTeam?,
        duetVictory: Boolean?
    ): Map<PlayerId, Int> {
        val scores = LinkedHashMap<PlayerId, Int>(state.participants.size)
        when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                for (pid in state.participants.keys) {
                    val team = state.roleAssignments[pid]?.classicTeam
                    scores[pid] = if (winningTeam != null && team == winningTeam) 10 else 0
                }
            }
            CodenamesMode.DUET_COOP -> {
                val pts = if (duetVictory == true) {
                    CodenamesConstants.DUET_TOTAL_GREEN_AGENTS + state.duetTokensRemaining
                } else {
                    state.duetAgentsFound
                }
                for (pid in state.participants.keys) {
                    val status = state.participants[pid]?.status
                    val permanentlyGone = status == ParticipantStatus.LEFT || status == ParticipantStatus.KICKED
                    scores[pid] = if (!permanentlyGone) pts else 0
                }
            }
        }
        return scores
    }

    private fun canActorManageTeams(context: GameSessionContext, actorPlayerId: PlayerId): Boolean {
        if (context.governanceMode != RoomGovernanceMode.PLAYER_HOST) return true
        val hostId = context.humanHostPlayerId ?: return true
        return hostId !in state.activePlayerIds || actorPlayerId == hostId
    }

    private fun hasMinimumActiveTeamCoverage(matchState: CodenamesMatchState): Boolean {
        return when (effectiveConfig.mode) {
            CodenamesMode.CLASSIC_TEAMS -> {
                matchState.playersWithRole(CodenamesTeamRole.RED_SPYMASTER).isNotEmpty() &&
                    matchState.playersWithRole(CodenamesTeamRole.RED_OPERATIVE).isNotEmpty() &&
                    matchState.playersWithRole(CodenamesTeamRole.BLUE_SPYMASTER).isNotEmpty() &&
                    matchState.playersWithRole(CodenamesTeamRole.BLUE_OPERATIVE).isNotEmpty()
            }
            CodenamesMode.DUET_COOP -> {
                matchState.playersWithRole(CodenamesTeamRole.SIDE_A).isNotEmpty() &&
                    matchState.playersWithRole(CodenamesTeamRole.SIDE_B).isNotEmpty()
            }
        }
    }

    private fun isRoleValidForMode(role: CodenamesTeamRole, mode: CodenamesMode): Boolean = when (mode) {
        CodenamesMode.CLASSIC_TEAMS -> role.classicTeam != null
        CodenamesMode.DUET_COOP -> role.duetSide != null
    }

    private fun syncParticipantsFromContext(context: GameSessionContext) {
        if (context.participants != state.participants) {
            state = state.copy(participants = context.participants)
        }
    }

    companion object {
        private fun buildDeterministicMatchId(seed: ByteArray): String {
            val hex = seed.take(8).joinToString("") { "%02x".format(it) }
            return "cn-$hex"
        }

        fun computeCompetitionStandings(scores: Map<PlayerId, Int>): List<PlayerMatchStanding> {
            val sorted = scores.entries.sortedWith(
                compareByDescending<Map.Entry<PlayerId, Int>> { it.value }
                    .thenBy { it.key.value }
            )
            val standings = ArrayList<PlayerMatchStanding>(sorted.size)
            var previousScore: Int? = null
            var currentRank = 0
            sorted.forEachIndexed { idx, entry ->
                if (previousScore == null || entry.value != previousScore) {
                    currentRank = idx + 1
                    previousScore = entry.value
                }
                standings += PlayerMatchStanding(
                    playerId = entry.key,
                    totalScore = entry.value,
                    rank = currentRank
                )
            }
            return standings
        }
    }
}
