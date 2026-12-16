package com.example.governance

import com.example.raft.core.RaftStateMachine
import com.example.raft.model.ActionId
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.VersionedPayloadEnvelope

/**
 * ماشین وضعیت قطعی و خالص حاکمیت اتاق که صرفاً از روی مدخل‌های تعهدشده لاگ Raft اجرا می‌شود.
 *
 * ویژگی‌ها:
 * - بدون وابستگی به Android، UI، ساعت سیستم یا شبکه.
 * - قابل بازپخش کامل پس از کرش و راه‌اندازی مجدد؛ هر دو گره با پیشوند تعهدشده یکسان،
 *   وضعیت [RoomState] دقیقاً یکسان تولید می‌کنند.
 * - جداسازی کامل میان رهبر فنی Raft و میزبان انسانی اتاق (`humanHostPlayerId`).
 * - پیاده‌سازی دقیق حالت الف (Ready-Lock)، حالت ب (ارتقای قطعی میزبان بر اساس کمترین joinOrder و شکست تساوی playerId)،
 *   سقف ۱۲ بازیکن و رأی‌گیری اکثریت قاطع پایان زودهنگام (مهلت ۲۰ ثانیه، انتظار ۳۰ ثانیه و بازمحاسبه پویا در خروج بازیکن).
 */
class RoomGovernanceStateMachine(
    override val isDurableStateMachine: Boolean = false,
    private val onStateCommitted: ((RoomState, GovernanceTransitionRecord) -> Unit)? = null
) : RaftStateMachine {

    var state: RoomState = RoomState()
        private set

    private val transitions = mutableListOf<GovernanceTransitionRecord>()
    private val appliedGovernanceActionIds = LinkedHashSet<ActionId>()

    fun transitionHistory(): List<GovernanceTransitionRecord> = transitions.toList()

    override fun apply(entry: RaftLogEntry) {
        if (entry.type != RaftLogEntryType.COMMAND) return
        if (entry.envelope.contentType != VersionedPayloadEnvelope.CONTENT_TYPE_GOVERNANCE_COMMAND) return

        val actionId = requireNotNull(entry.actionId) {
            "Governance COMMAND entry at index ${entry.index} must have an ActionId"
        }
        if (!appliedGovernanceActionIds.add(actionId)) {
            return
        }

        val command = RoomGovernanceCodec.decodeFromEnvelope(entry.envelope)
        val (nextState, outcome) = reduce(state, command)
        state = nextState

        val record = GovernanceTransitionRecord(
            logIndex = entry.index,
            term = entry.term,
            actionId = actionId,
            command = command,
            outcome = outcome
        )
        transitions += record
        onStateCommitted?.invoke(nextState, record)
    }

    /**
     * تابع انتقال کاملاً خالص و قطعی (Pure Reducer).
     */
    fun reduce(
        current: RoomState,
        command: RoomGovernanceCommand
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        return when (command) {
            is RoomGovernanceCommand.CreateRoom -> handleCreateRoom(current, command)
            is RoomGovernanceCommand.JoinRoom -> handleJoinRoom(current, command)
            is RoomGovernanceCommand.ReconnectPlayer -> handleReconnectPlayer(current, command)
            is RoomGovernanceCommand.LeaveRoom -> handleLeaveRoom(current, command)
            is RoomGovernanceCommand.MarkPlayerDisconnected -> handleMarkDisconnected(current, command)
            is RoomGovernanceCommand.KickPlayer -> handleKickPlayer(current, command)
            is RoomGovernanceCommand.UpdateLobbySettings -> handleUpdateLobbySettings(current, command)
            is RoomGovernanceCommand.SetPlayerReady -> handleSetPlayerReady(current, command)
            is RoomGovernanceCommand.StartMatch -> handleStartMatch(current, command)
            is RoomGovernanceCommand.TransferHumanHost -> handleTransferHumanHost(current, command)
            is RoomGovernanceCommand.ProposeEarlyTermination -> handleProposeEarlyTermination(current, command)
            is RoomGovernanceCommand.CastEarlyTerminationVote -> handleCastEarlyTerminationVote(current, command)
            is RoomGovernanceCommand.ResolveEarlyTerminationTimeout -> handleResolveEarlyTerminationTimeout(current, command)
            is RoomGovernanceCommand.CompleteMatch -> handleCompleteMatch(current, command)
        }
    }

    private fun handleCreateRoom(
        current: RoomState,
        cmd: RoomGovernanceCommand.CreateRoom
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.UNINITIALIZED) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_ALREADY_INITIALIZED")
        }
        if (cmd.creatorDisplayName.isBlank()) {
            return current to GovernanceTransitionOutcome.Rejected("BLANK_DISPLAY_NAME")
        }

        val creator = RoomParticipant(
            playerId = cmd.creatorPlayerId,
            nodeId = cmd.creatorNodeId,
            displayName = cmd.creatorDisplayName.trim(),
            joinOrder = 1L,
            status = ParticipantStatus.ACTIVE,
            isReady = false
        )
        val hostId = when (cmd.mode) {
            RoomGovernanceMode.HOSTLESS_READY_LOCK -> null
            RoomGovernanceMode.PLAYER_HOST -> cmd.creatorPlayerId
        }
        val next = RoomState(
            roomId = cmd.roomId,
            mode = cmd.mode,
            phase = RoomPhase.LOBBY,
            settings = cmd.settings,
            humanHostPlayerId = hostId,
            participants = linkedMapOf(cmd.creatorPlayerId to creator),
            nextJoinOrder = 2L,
            readyLockState = ReadyLockState.UNLOCKED,
            settingsVersion = 1L
        )
        return next to GovernanceTransitionOutcome.Applied("ROOM_CREATED")
    }

    private fun handleJoinRoom(
        current: RoomState,
        cmd: RoomGovernanceCommand.JoinRoom
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY) {
            return current to GovernanceTransitionOutcome.Rejected("JOIN_ONLY_ALLOWED_IN_LOBBY")
        }
        if (cmd.displayName.isBlank()) {
            return current to GovernanceTransitionOutcome.Rejected("BLANK_DISPLAY_NAME")
        }
        val settings = current.settings
            ?: return current to GovernanceTransitionOutcome.Rejected("MISSING_SETTINGS")

        val existing = current.participants[cmd.playerId]
        if (existing != null) {
            if (existing.status == ParticipantStatus.KICKED) {
                return current to GovernanceTransitionOutcome.Rejected("PLAYER_KICKED_CANNOT_REJOIN")
            }
            if (existing.occupiesSeat) {
                // هم‌توانی پیوستن تکراری بازیکن حاضر بدون دوگانه‌سازی صندلی
                return current to GovernanceTransitionOutcome.Rejected("PLAYER_ALREADY_IN_ROOM")
            }
        }

        val occupiedCount = current.seatedParticipants.size
        val effectiveCap = minOf(settings.maxPlayers, RoomGovernanceConstants.MAX_ROOM_PLAYERS)
        if (occupiedCount >= effectiveCap) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_CAPACITY_REACHED")
        }

        // پیوستن بازیکن جدید در لابی قفل آمادگی را باز و آمادگی‌ها را بازنشانی می‌کند تا شروع مسابقه‌ای مسابقه‌وار نشود
        val updatedParticipants = LinkedHashMap<PlayerId, RoomParticipant>()
        for ((pid, p) in current.participants) {
            updatedParticipants[pid] = p.copy(isReady = false)
        }
        val joinOrder = existing?.joinOrder ?: current.nextJoinOrder
        val nextJoinOrder = if (existing != null) current.nextJoinOrder else current.nextJoinOrder + 1L
        updatedParticipants[cmd.playerId] = RoomParticipant(
            playerId = cmd.playerId,
            nodeId = cmd.nodeId,
            displayName = cmd.displayName.trim(),
            joinOrder = joinOrder,
            status = ParticipantStatus.ACTIVE,
            isReady = false
        )

        val nextHost = if (current.mode == RoomGovernanceMode.PLAYER_HOST && current.humanHostPlayerId == null) {
            cmd.playerId
        } else {
            current.humanHostPlayerId
        }

        val next = current.copy(
            participants = updatedParticipants,
            nextJoinOrder = nextJoinOrder,
            humanHostPlayerId = nextHost,
            readyLockState = ReadyLockState.UNLOCKED
        )
        return next to GovernanceTransitionOutcome.Applied("PLAYER_JOINED:${cmd.playerId.value}")
    }

    private fun handleReconnectPlayer(
        current: RoomState,
        cmd: RoomGovernanceCommand.ReconnectPlayer
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY && current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_NOT_ACTIVE")
        }
        val existing = current.participants[cmd.playerId]
            ?: return current to GovernanceTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (existing.status == ParticipantStatus.KICKED || existing.status == ParticipantStatus.LEFT) {
            return current to GovernanceTransitionOutcome.Rejected("PLAYER_PERMANENTLY_ABSENT")
        }
        if (existing.status == ParticipantStatus.ACTIVE && existing.nodeId == cmd.nodeId) {
            return current to GovernanceTransitionOutcome.Applied("PLAYER_ALREADY_CONNECTED:${cmd.playerId.value}")
        }

        val updated = LinkedHashMap(current.participants)
        updated[cmd.playerId] = existing.copy(
            nodeId = cmd.nodeId,
            displayName = if (cmd.displayName.isNotBlank()) cmd.displayName.trim() else existing.displayName,
            status = ParticipantStatus.ACTIVE,
            isReady = false
        )
        val next = current.copy(
            participants = updated,
            readyLockState = if (current.phase == RoomPhase.LOBBY) ReadyLockState.UNLOCKED else current.readyLockState
        )
        return next to GovernanceTransitionOutcome.Applied("PLAYER_RECONNECTED:${cmd.playerId.value}")
    }

    private fun handleLeaveRoom(
        current: RoomState,
        cmd: RoomGovernanceCommand.LeaveRoom
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY && current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_NOT_ACTIVE")
        }
        val existing = current.participants[cmd.playerId]
            ?: return current to GovernanceTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!existing.occupiesSeat) {
            return current to GovernanceTransitionOutcome.Rejected("PLAYER_ALREADY_LEFT")
        }

        val updated = LinkedHashMap(current.participants)
        updated[cmd.playerId] = existing.copy(
            status = ParticipantStatus.LEFT,
            isReady = false
        )
        return applyParticipantDepartureEffects(
            current = current,
            departedPlayerId = cmd.playerId,
            permanentDeparture = true,
            updatedParticipants = updated,
            summaryPrefix = "PLAYER_LEFT:${cmd.playerId.value}"
        )
    }

    private fun handleMarkDisconnected(
        current: RoomState,
        cmd: RoomGovernanceCommand.MarkPlayerDisconnected
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY && current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_NOT_ACTIVE")
        }
        val existing = current.participants[cmd.playerId]
            ?: return current to GovernanceTransitionOutcome.Rejected("UNKNOWN_PLAYER")
        if (!existing.occupiesSeat) {
            return current to GovernanceTransitionOutcome.Rejected("PLAYER_NOT_SEATED")
        }

        val nextStatus = if (cmd.permanentDeparture) ParticipantStatus.LEFT else ParticipantStatus.DISCONNECTED
        val updated = LinkedHashMap(current.participants)
        updated[cmd.playerId] = existing.copy(
            status = nextStatus,
            isReady = false
        )
        return applyParticipantDepartureEffects(
            current = current,
            departedPlayerId = cmd.playerId,
            permanentDeparture = cmd.permanentDeparture,
            updatedParticipants = updated,
            summaryPrefix = if (cmd.permanentDeparture) {
                "PLAYER_PERMANENTLY_DISCONNECTED:${cmd.playerId.value}"
            } else {
                "PLAYER_DISCONNECTED:${cmd.playerId.value}"
            }
        )
    }

    private fun handleKickPlayer(
        current: RoomState,
        cmd: RoomGovernanceCommand.KickPlayer
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY && current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_NOT_ACTIVE")
        }
        if (current.mode != RoomGovernanceMode.PLAYER_HOST) {
            return current to GovernanceTransitionOutcome.Rejected("KICK_NOT_ALLOWED_IN_HOSTLESS_MODE")
        }
        if (current.humanHostPlayerId != cmd.actorPlayerId) {
            return current to GovernanceTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_KICK")
        }
        if (cmd.actorPlayerId == cmd.targetPlayerId) {
            return current to GovernanceTransitionOutcome.Rejected("HOST_CANNOT_SELF_KICK")
        }
        val target = current.participants[cmd.targetPlayerId]
            ?: return current to GovernanceTransitionOutcome.Rejected("UNKNOWN_TARGET_PLAYER")
        if (!target.occupiesSeat) {
            return current to GovernanceTransitionOutcome.Rejected("TARGET_NOT_IN_ROOM")
        }
        if (current.activeParticipants.size <= 1) {
            return current to GovernanceTransitionOutcome.Rejected("CANNOT_LOCKOUT_LAST_PLAYER")
        }

        val updated = LinkedHashMap(current.participants)
        updated[cmd.targetPlayerId] = target.copy(
            status = ParticipantStatus.KICKED,
            isReady = false
        )
        return applyParticipantDepartureEffects(
            current = current,
            departedPlayerId = cmd.targetPlayerId,
            permanentDeparture = true,
            updatedParticipants = updated,
            summaryPrefix = "PLAYER_KICKED:${cmd.targetPlayerId.value}"
        )
    }

    private fun handleUpdateLobbySettings(
        current: RoomState,
        cmd: RoomGovernanceCommand.UpdateLobbySettings
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY) {
            return current to GovernanceTransitionOutcome.Rejected("SETTINGS_ONLY_EDITABLE_IN_LOBBY")
        }
        val actor = current.participants[cmd.actorPlayerId]
        if (actor == null || !actor.isActive) {
            return current to GovernanceTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (current.mode == RoomGovernanceMode.PLAYER_HOST && current.humanHostPlayerId != cmd.actorPlayerId) {
            return current to GovernanceTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_EDIT_SETTINGS")
        }
        val seatedCount = current.seatedParticipants.size
        if (cmd.newSettings.maxPlayers < seatedCount) {
            return current to GovernanceTransitionOutcome.Rejected("MAX_PLAYERS_BELOW_CURRENT_SEATED_COUNT")
        }

        // قانون مصوب Ready-Lock: هر تغییر تعهدشده در تنظیمات لابی، آمادگی تمام بازیکنان را بازنشانی و قفل را باز می‌کند
        val resetParticipants = LinkedHashMap<PlayerId, RoomParticipant>()
        for ((pid, p) in current.participants) {
            resetParticipants[pid] = p.copy(isReady = false)
        }
        val next = current.copy(
            settings = cmd.newSettings,
            participants = resetParticipants,
            readyLockState = ReadyLockState.UNLOCKED,
            settingsVersion = current.settingsVersion + 1L
        )
        return next to GovernanceTransitionOutcome.Applied("LOBBY_SETTINGS_UPDATED:v${next.settingsVersion}")
    }

    private fun handleSetPlayerReady(
        current: RoomState,
        cmd: RoomGovernanceCommand.SetPlayerReady
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY) {
            return current to GovernanceTransitionOutcome.Rejected("READY_ONLY_VALID_IN_LOBBY")
        }
        val settings = current.settings
            ?: return current to GovernanceTransitionOutcome.Rejected("MISSING_SETTINGS")
        val player = current.participants[cmd.playerId]
        if (player == null || !player.isActive) {
            return current to GovernanceTransitionOutcome.Rejected("PLAYER_NOT_ACTIVE")
        }

        val updated = LinkedHashMap(current.participants)
        updated[cmd.playerId] = player.copy(isReady = cmd.ready)

        val activeAfter = updated.values.filter { it.isActive }
        val allActiveReady = activeAfter.size >= settings.minPlayersToStart &&
            activeAfter.all { it.isReady }

        val nextLockState = if (allActiveReady) ReadyLockState.LOCKED else ReadyLockState.UNLOCKED
        val next = current.copy(
            participants = updated,
            readyLockState = nextLockState
        )
        return next to GovernanceTransitionOutcome.Applied(
            "PLAYER_READY:${cmd.playerId.value}=${cmd.ready}:lock=$nextLockState"
        )
    }

    private fun handleStartMatch(
        current: RoomState,
        cmd: RoomGovernanceCommand.StartMatch
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.LOBBY) {
            return current to GovernanceTransitionOutcome.Rejected("MATCH_START_ONLY_IN_LOBBY")
        }
        val settings = current.settings
            ?: return current to GovernanceTransitionOutcome.Rejected("MISSING_SETTINGS")
        val actor = current.participants[cmd.actorPlayerId]
        if (actor == null || !actor.isActive) {
            return current to GovernanceTransitionOutcome.Rejected("ACTOR_NOT_ACTIVE")
        }
        if (current.mode == RoomGovernanceMode.PLAYER_HOST && current.humanHostPlayerId != cmd.actorPlayerId) {
            return current to GovernanceTransitionOutcome.Rejected("ONLY_HUMAN_HOST_CAN_START_MATCH")
        }

        val active = current.activeParticipants
        if (active.size < settings.minPlayersToStart) {
            return current to GovernanceTransitionOutcome.Rejected("INSUFFICIENT_ACTIVE_PLAYERS")
        }
        if (active.size > settings.maxPlayers) {
            return current to GovernanceTransitionOutcome.Rejected("TOO_MANY_PLAYERS")
        }
        if (!active.all { it.isReady } || current.readyLockState != ReadyLockState.LOCKED) {
            return current to GovernanceTransitionOutcome.Rejected("READY_LOCK_NOT_SATISFIED")
        }

        val clearedReady = LinkedHashMap<PlayerId, RoomParticipant>()
        for ((pid, p) in current.participants) {
            clearedReady[pid] = p.copy(isReady = false)
        }
        val next = current.copy(
            phase = RoomPhase.IN_MATCH,
            participants = clearedReady,
            readyLockState = ReadyLockState.UNLOCKED,
            activeVote = null
        )
        return next to GovernanceTransitionOutcome.Applied("MATCH_STARTED")
    }

    private fun handleTransferHumanHost(
        current: RoomState,
        cmd: RoomGovernanceCommand.TransferHumanHost
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.mode != RoomGovernanceMode.PLAYER_HOST) {
            return current to GovernanceTransitionOutcome.Rejected("HOST_TRANSFER_ONLY_IN_PLAYER_HOST_MODE")
        }
        if (current.phase != RoomPhase.LOBBY && current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("ROOM_NOT_ACTIVE")
        }
        if (current.humanHostPlayerId != cmd.actorPlayerId) {
            return current to GovernanceTransitionOutcome.Rejected("ONLY_CURRENT_HOST_CAN_TRANSFER")
        }
        if (cmd.actorPlayerId == cmd.targetPlayerId) {
            return current to GovernanceTransitionOutcome.Rejected("CANNOT_TRANSFER_HOST_TO_SELF")
        }
        val target = current.participants[cmd.targetPlayerId]
        if (target == null || !target.isActive) {
            return current to GovernanceTransitionOutcome.Rejected("TRANSFER_TARGET_NOT_ACTIVE")
        }

        val next = current.copy(humanHostPlayerId = cmd.targetPlayerId)
        return next to GovernanceTransitionOutcome.Applied("HUMAN_HOST_TRANSFERRED:${cmd.targetPlayerId.value}")
    }

    private fun handleProposeEarlyTermination(
        current: RoomState,
        cmd: RoomGovernanceCommand.ProposeEarlyTermination
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("EARLY_TERMINATION_ONLY_IN_MATCH")
        }
        if (cmd.voteId.isBlank()) {
            return current to GovernanceTransitionOutcome.Rejected("BLANK_VOTE_ID")
        }
        val proposer = current.participants[cmd.proposerPlayerId]
        if (proposer == null || !proposer.isActive) {
            return current to GovernanceTransitionOutcome.Rejected("PROPOSER_NOT_ACTIVE")
        }
        val existingVote = current.activeVote
        if (existingVote != null && existingVote.isOpen) {
            if (cmd.nowLogicalMs < existingVote.expiresAtLogicalMs) {
                return current to GovernanceTransitionOutcome.Rejected("VOTE_ALREADY_OPEN")
            }
            // انقضای رأی‌گیری قبلی پیش از ارزیابی دوره انتظار
            val expired = existingVote.copy(resolution = VoteResolution.EXPIRED_TIMEOUT)
            val cooldownEnd = existingVote.expiresAtLogicalMs + RoomGovernanceConstants.EARLY_TERMINATION_COOLDOWN_MS
            val afterExpiry = current.copy(
                activeVote = null,
                lastCompletedVote = expired,
                nextEarlyTerminationAllowedAtMs = cooldownEnd
            )
            return handleProposeEarlyTermination(afterExpiry, cmd)
        }
        if (cmd.nowLogicalMs < current.nextEarlyTerminationAllowedAtMs) {
            return current to GovernanceTransitionOutcome.Rejected("EARLY_TERMINATION_COOLDOWN_ACTIVE")
        }

        val electorate = current.activeParticipants.map { it.playerId }.toSet()
        if (electorate.isEmpty()) {
            return current to GovernanceTransitionOutcome.Rejected("EMPTY_ELECTORATE")
        }

        val initialVote = EarlyTerminationVoteState(
            voteId = cmd.voteId,
            proposedBy = cmd.proposerPlayerId,
            startedAtLogicalMs = cmd.nowLogicalMs,
            expiresAtLogicalMs = cmd.nowLogicalMs + RoomGovernanceConstants.EARLY_TERMINATION_VOTE_DURATION_MS,
            eligibleVoters = electorate,
            votes = linkedMapOf(cmd.proposerPlayerId to true),
            resolution = VoteResolution.OPEN
        )
        return evaluateVoteState(current, initialVote, cmd.nowLogicalMs, "EARLY_TERMINATION_PROPOSED:${cmd.voteId}")
    }

    private fun handleCastEarlyTerminationVote(
        current: RoomState,
        cmd: RoomGovernanceCommand.CastEarlyTerminationVote
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("EARLY_TERMINATION_ONLY_IN_MATCH")
        }
        val vote = current.activeVote
        if (vote == null || !vote.isOpen || vote.voteId != cmd.voteId) {
            return current to GovernanceTransitionOutcome.Rejected("NO_MATCHING_OPEN_VOTE")
        }
        if (cmd.nowLogicalMs >= vote.expiresAtLogicalMs) {
            val expired = vote.copy(resolution = VoteResolution.EXPIRED_TIMEOUT)
            val next = current.copy(
                activeVote = null,
                lastCompletedVote = expired,
                nextEarlyTerminationAllowedAtMs = vote.expiresAtLogicalMs + RoomGovernanceConstants.EARLY_TERMINATION_COOLDOWN_MS
            )
            return next to GovernanceTransitionOutcome.Rejected("VOTE_EXPIRED")
        }
        if (cmd.voterPlayerId !in vote.eligibleVoters) {
            return current to GovernanceTransitionOutcome.Rejected("VOTER_NOT_IN_ELECTORATE")
        }
        if (cmd.voterPlayerId in vote.votes) {
            // جلوگیری قطعی از رأی تکراری حتی با ActionId متفاوت
            return current to GovernanceTransitionOutcome.Rejected("DUPLICATE_PLAYER_VOTE")
        }

        val updatedVotes = LinkedHashMap(vote.votes)
        updatedVotes[cmd.voterPlayerId] = cmd.approve
        val updatedVote = vote.copy(votes = updatedVotes)
        return evaluateVoteState(
            current = current,
            vote = updatedVote,
            nowLogicalMs = cmd.nowLogicalMs,
            baseSummary = "VOTE_CAST:${cmd.voterPlayerId.value}=${cmd.approve}"
        )
    }

    private fun handleResolveEarlyTerminationTimeout(
        current: RoomState,
        cmd: RoomGovernanceCommand.ResolveEarlyTerminationTimeout
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        val vote = current.activeVote
        if (vote == null || !vote.isOpen || vote.voteId != cmd.voteId) {
            return current to GovernanceTransitionOutcome.Rejected("NO_MATCHING_OPEN_VOTE")
        }
        if (cmd.nowLogicalMs < vote.expiresAtLogicalMs) {
            return current to GovernanceTransitionOutcome.Rejected("VOTE_NOT_YET_EXPIRED")
        }
        val expired = vote.copy(resolution = VoteResolution.EXPIRED_TIMEOUT)
        val next = current.copy(
            activeVote = null,
            lastCompletedVote = expired,
            nextEarlyTerminationAllowedAtMs = vote.expiresAtLogicalMs + RoomGovernanceConstants.EARLY_TERMINATION_COOLDOWN_MS
        )
        return next to GovernanceTransitionOutcome.Applied("VOTE_EXPIRED:${cmd.voteId}")
    }

    private fun handleCompleteMatch(
        current: RoomState,
        cmd: RoomGovernanceCommand.CompleteMatch
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (current.phase != RoomPhase.IN_MATCH) {
            return current to GovernanceTransitionOutcome.Rejected("COMPLETE_MATCH_ONLY_IN_MATCH")
        }
        val settings = current.settings
            ?: return current to GovernanceTransitionOutcome.Rejected("MISSING_SETTINGS")
        if (cmd.gameId.isBlank() || settings.selectedGameId != cmd.gameId) {
            return current to GovernanceTransitionOutcome.Rejected("GAME_ID_MISMATCH")
        }

        val resetReady = LinkedHashMap<PlayerId, RoomParticipant>()
        for ((pid, p) in current.participants) {
            resetReady[pid] = p.copy(isReady = false)
        }
        val cancelledVote = current.activeVote?.copy(resolution = VoteResolution.CANCELLED_NO_MATCH)
        val next = current.copy(
            phase = RoomPhase.LOBBY,
            participants = resetReady,
            readyLockState = ReadyLockState.UNLOCKED,
            activeVote = null,
            lastCompletedVote = cancelledVote ?: current.lastCompletedVote,
            completedMatchCount = current.completedMatchCount + 1
        )
        return next to GovernanceTransitionOutcome.Applied("MATCH_COMPLETED:${cmd.gameId}")
    }

    /**
     * اعمال آثار قطعی خروج/قطع اتصال/اخراج یک بازیکن:
     * 1. باز کردن Ready-Lock در لابی
     * 2. ارتقای قطعی میزبان انسانی در حالت ب (در خروج دائمی یا قطع دائمی میزبان)
     * 3. بازمحاسبه پویای اکثریت قاطع در رأی‌گیری باز پایان زودهنگام
     * 4. بستن اتاق اگر هیچ بازیکن فعالی باقی نماند
     */
    private fun applyParticipantDepartureEffects(
        current: RoomState,
        departedPlayerId: PlayerId,
        permanentDeparture: Boolean,
        updatedParticipants: LinkedHashMap<PlayerId, RoomParticipant>,
        summaryPrefix: String
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        val remainingActive = updatedParticipants.values
            .filter { it.isActive }
            .sortedWith(compareBy<RoomParticipant>({ it.joinOrder }, { it.playerId.value }))

        val nextHost: PlayerId? = when (current.mode) {
            RoomGovernanceMode.HOSTLESS_READY_LOCK -> null
            RoomGovernanceMode.PLAYER_HOST -> {
                if (permanentDeparture && current.humanHostPlayerId == departedPlayerId) {
                    // قانون قطعی مصوب معماری: کمترین joinOrder و شکست تساوی با کمترین playerId
                    remainingActive.firstOrNull()?.playerId
                } else {
                    current.humanHostPlayerId
                }
            }
        }

        if (remainingActive.isEmpty() && permanentDeparture) {
            val closedVote = current.activeVote?.copy(resolution = VoteResolution.CANCELLED_NO_MATCH)
            val next = current.copy(
                phase = RoomPhase.CLOSED,
                humanHostPlayerId = null,
                participants = updatedParticipants,
                readyLockState = ReadyLockState.UNLOCKED,
                activeVote = null,
                lastCompletedVote = closedVote ?: current.lastCompletedVote
            )
            return next to GovernanceTransitionOutcome.Applied("$summaryPrefix:ROOM_CLOSED")
        }

        val readyLockAfter = if (current.phase == RoomPhase.LOBBY) {
            ReadyLockState.UNLOCKED
        } else {
            current.readyLockState
        }

        var intermediate = current.copy(
            humanHostPlayerId = nextHost,
            participants = updatedParticipants,
            readyLockState = readyLockAfter
        )

        val openVote = intermediate.activeVote
        if (openVote != null && openVote.isOpen && departedPlayerId in openVote.eligibleVoters) {
            val reducedElectorate = openVote.eligibleVoters - departedPlayerId
            val reducedVotes = openVote.votes.filterKeys { it in reducedElectorate }
            val adjustedVote = openVote.copy(
                eligibleVoters = reducedElectorate,
                votes = reducedVotes
            )
            val (afterVote, _) = evaluateVoteState(
                current = intermediate,
                vote = adjustedVote,
                nowLogicalMs = openVote.startedAtLogicalMs,
                baseSummary = summaryPrefix
            )
            intermediate = afterVote
        }

        val hostTag = if (current.humanHostPlayerId != intermediate.humanHostPlayerId) {
            ":HOST_PROMOTED=${intermediate.humanHostPlayerId?.value ?: "none"}"
        } else {
            ""
        }
        return intermediate to GovernanceTransitionOutcome.Applied("$summaryPrefix$hostTag")
    }

    private fun evaluateVoteState(
        current: RoomState,
        vote: EarlyTerminationVoteState,
        nowLogicalMs: Long,
        baseSummary: String
    ): Pair<RoomState, GovernanceTransitionOutcome> {
        if (vote.eligibleVoters.isEmpty()) {
            val cancelled = vote.copy(resolution = VoteResolution.CANCELLED_NO_MATCH)
            val next = current.copy(
                activeVote = null,
                lastCompletedVote = cancelled
            )
            return next to GovernanceTransitionOutcome.Applied("$baseSummary:VOTE_CANCELLED")
        }

        val yes = vote.yesVotesCount
        val required = vote.requiredYesVotes
        val maxPossibleYes = yes + vote.undecidedCount

        return when {
            yes >= required -> {
                val passed = vote.copy(resolution = VoteResolution.PASSED_EARLY_TERMINATION)
                val resetReady = LinkedHashMap<PlayerId, RoomParticipant>()
                for ((pid, p) in current.participants) {
                    resetReady[pid] = p.copy(isReady = false)
                }
                val next = current.copy(
                    phase = RoomPhase.LOBBY,
                    participants = resetReady,
                    readyLockState = ReadyLockState.UNLOCKED,
                    activeVote = null,
                    lastCompletedVote = passed,
                    completedMatchCount = current.completedMatchCount + 1
                )
                next to GovernanceTransitionOutcome.Applied("$baseSummary:EARLY_TERMINATION_PASSED")
            }
            maxPossibleYes < required -> {
                val failed = vote.copy(resolution = VoteResolution.FAILED_REJECTED)
                val cooldownBase = maxOf(nowLogicalMs, vote.startedAtLogicalMs)
                val next = current.copy(
                    activeVote = null,
                    lastCompletedVote = failed,
                    nextEarlyTerminationAllowedAtMs = cooldownBase + RoomGovernanceConstants.EARLY_TERMINATION_COOLDOWN_MS
                )
                next to GovernanceTransitionOutcome.Applied("$baseSummary:EARLY_TERMINATION_REJECTED")
            }
            else -> {
                val next = current.copy(activeVote = vote)
                next to GovernanceTransitionOutcome.Applied("$baseSummary:VOTE_OPEN($yes/$required)")
            }
        }
    }
}
