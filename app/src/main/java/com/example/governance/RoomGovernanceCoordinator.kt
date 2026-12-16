package com.example.governance

import com.example.raft.core.LeadershipTransferResult
import com.example.raft.core.LearnerCatchUpStatus
import com.example.raft.core.MembershipChange
import com.example.raft.core.MembershipChangeResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.model.ActionId
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole

/**
 * نتیجه هماهنگ‌شده خروج باوقار (Graceful Leave) یک بازیکن/گره:
 * شامل نتیجه ثبت فرمان حاکمیتی `LeaveRoom` و در صورت نیاز نتیجه انتقال رهبری فنی (§3.10).
 */
data class GracefulLeaveOutcome(
    val governanceProposal: ProposalResult,
    val leadershipTransfer: LeadershipTransferResult?
)

/**
 * هماهنگ‌کننده خالص حاکمیت اتاق بر بستر [RaftNode] و [RoomGovernanceStateMachine].
 *
 * تفکیک صریح مسئولیت‌ها:
 * - [technicalRaftLeaderId]: هماهنگ‌کننده فنی Raft (کاملاً نامرئی برای قوانین بازی و قابل تغییر مستقل).
 * - [humanHostPlayerId]: میزبان انسانی اتاق در حالت ب (null در حالت الف) که کاملاً جدا از رهبر فنی است.
 */
class RoomGovernanceCoordinator(
    val raftNode: RaftNode,
    val governanceStateMachine: RoomGovernanceStateMachine
) {
    val technicalRaftLeaderId: RaftNodeId?
        get() = raftNode.leaderId

    val humanHostPlayerId: PlayerId?
        get() = governanceStateMachine.state.humanHostPlayerId

    val roomState: RoomState
        get() = governanceStateMachine.state

    /**
     * مرحله ۱ پیوستن (§4.2.1): افزودن گره جدید به‌عنوان غیررأی‌دهنده (Learner) تا بدون
     * مختل کردن اکثریت، لاگ را همگام‌سازی کند.
     */
    fun admitJoinerAsNonVoter(
        nodeId: RaftNodeId,
        actionId: ActionId
    ): MembershipChangeResult {
        return raftNode.proposeMembershipChange(
            change = MembershipChange.AddNonVoter(nodeId),
            actionId = actionId
        )
    }

    fun joinerCatchUpStatus(nodeId: RaftNodeId): LearnerCatchUpStatus =
        raftNode.learnerCatchUpStatus(nodeId)

    /**
     * مرحله ۲ پیوستن (§4.1–4.2.1): ارتقای گره غیررأی‌دهنده به رأی‌دهنده فقط پس از همگام‌سازی کامل.
     */
    fun promoteCaughtUpJoinerToVoter(
        nodeId: RaftNodeId,
        actionId: ActionId
    ): MembershipChangeResult {
        return raftNode.proposeMembershipChange(
            change = MembershipChange.PromoteToVoter(nodeId),
            actionId = actionId,
            requireLearnerCatchUp = true
        )
    }

    fun removeNodeFromCluster(
        nodeId: RaftNodeId,
        actionId: ActionId
    ): MembershipChangeResult {
        return raftNode.proposeMembershipChange(
            change = MembershipChange.RemoveServer(nodeId),
            actionId = actionId
        )
    }

    fun proposeGovernanceCommand(
        actionId: ActionId,
        command: RoomGovernanceCommand
    ): ProposalResult {
        return raftNode.proposeCommand(
            actionId = actionId,
            envelope = RoomGovernanceCodec.encodeToEnvelope(command)
        )
    }

    fun createRoom(
        actionId: ActionId,
        roomId: RoomId,
        mode: RoomGovernanceMode,
        creatorPlayerId: PlayerId,
        creatorNodeId: RaftNodeId,
        creatorDisplayName: String,
        settings: LobbySettings
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.CreateRoom(
            roomId = roomId,
            mode = mode,
            creatorPlayerId = creatorPlayerId,
            creatorNodeId = creatorNodeId,
            creatorDisplayName = creatorDisplayName,
            settings = settings
        )
    )

    fun joinRoom(
        actionId: ActionId,
        playerId: PlayerId,
        nodeId: RaftNodeId,
        displayName: String
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.JoinRoom(
            playerId = playerId,
            nodeId = nodeId,
            displayName = displayName
        )
    )

    fun reconnectPlayer(
        actionId: ActionId,
        playerId: PlayerId,
        nodeId: RaftNodeId,
        displayName: String
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.ReconnectPlayer(
            playerId = playerId,
            nodeId = nodeId,
            displayName = displayName
        )
    )

    fun leaveRoom(
        actionId: ActionId,
        playerId: PlayerId
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.LeaveRoom(playerId = playerId)
    )

    fun markPlayerDisconnected(
        actionId: ActionId,
        playerId: PlayerId,
        permanentDeparture: Boolean
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.MarkPlayerDisconnected(
            playerId = playerId,
            permanentDeparture = permanentDeparture
        )
    )

    fun kickPlayer(
        actionId: ActionId,
        actorPlayerId: PlayerId,
        targetPlayerId: PlayerId
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.KickPlayer(
            actorPlayerId = actorPlayerId,
            targetPlayerId = targetPlayerId
        )
    )

    fun updateLobbySettings(
        actionId: ActionId,
        actorPlayerId: PlayerId,
        newSettings: LobbySettings
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.UpdateLobbySettings(
            actorPlayerId = actorPlayerId,
            newSettings = newSettings
        )
    )

    fun setPlayerReady(
        actionId: ActionId,
        playerId: PlayerId,
        ready: Boolean
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.SetPlayerReady(
            playerId = playerId,
            ready = ready
        )
    )

    fun startMatch(
        actionId: ActionId,
        actorPlayerId: PlayerId
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.StartMatch(actorPlayerId = actorPlayerId)
    )

    fun transferHumanHost(
        actionId: ActionId,
        actorPlayerId: PlayerId,
        targetPlayerId: PlayerId
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.TransferHumanHost(
            actorPlayerId = actorPlayerId,
            targetPlayerId = targetPlayerId
        )
    )

    fun proposeEarlyTermination(
        actionId: ActionId,
        proposerPlayerId: PlayerId,
        voteId: String,
        nowLogicalMs: Long
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.ProposeEarlyTermination(
            proposerPlayerId = proposerPlayerId,
            voteId = voteId,
            nowLogicalMs = nowLogicalMs
        )
    )

    fun castEarlyTerminationVote(
        actionId: ActionId,
        voterPlayerId: PlayerId,
        voteId: String,
        approve: Boolean,
        nowLogicalMs: Long
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.CastEarlyTerminationVote(
            voterPlayerId = voterPlayerId,
            voteId = voteId,
            approve = approve,
            nowLogicalMs = nowLogicalMs
        )
    )

    fun resolveEarlyTerminationTimeout(
        actionId: ActionId,
        voteId: String,
        nowLogicalMs: Long
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.ResolveEarlyTerminationTimeout(
            voteId = voteId,
            nowLogicalMs = nowLogicalMs
        )
    )

    fun completeMatch(
        actionId: ActionId,
        gameId: String
    ): ProposalResult = proposeGovernanceCommand(
        actionId = actionId,
        command = RoomGovernanceCommand.CompleteMatch(gameId = gameId)
    )

    /**
     * خروج باوقار یک بازیکن و در صورت رهبر فنی بودن گره خروجی، آغاز انتقال رهبری (§3.10)
     * به رأی‌دهنده واجد شرایط بعدی.
     */
    fun initiateGracefulLeave(
        leaveActionId: ActionId,
        leavingPlayerId: PlayerId,
        leavingNodeId: RaftNodeId,
        preferredNextLeader: RaftNodeId? = null
    ): GracefulLeaveOutcome {
        val govResult = leaveRoom(actionId = leaveActionId, playerId = leavingPlayerId)
        val transferResult = if (
            govResult is ProposalResult.Accepted &&
            leavingNodeId == raftNode.nodeId &&
            raftNode.role == RaftRole.LEADER
        ) {
            val nextVoter = preferredNextLeader?.takeIf {
                it != leavingNodeId && raftNode.clusterConfig.isVoter(it)
            } ?: raftNode.clusterConfig.voters
                .filter { it != leavingNodeId }
                .minByOrNull { it.value }
            nextVoter?.let { raftNode.transferLeadership(it) }
        } else {
            null
        }
        return GracefulLeaveOutcome(
            governanceProposal = govResult,
            leadershipTransfer = transferResult
        )
    }
}
