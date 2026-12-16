package com.example.raft.core

import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftNodeId

/**
 * نتیجه قطعی پیشنهاد یک فرمان کاربردی به یک گره Raft.
 */
sealed interface ProposalResult {
    data class Accepted(
        val index: Long,
        val term: Long,
        val actionId: ActionId
    ) : ProposalResult

    data class DuplicateActionId(
        val actionId: ActionId,
        val existingIndex: Long,
        val alreadyApplied: Boolean
    ) : ProposalResult

    data class NotLeader(
        val knownLeaderId: RaftNodeId?
    ) : ProposalResult

    data object NotVotingMember : ProposalResult

    data class LeadershipTransferInProgress(
        val targetId: RaftNodeId
    ) : ProposalResult
}

/**
 * تغییرات تک‌سروری عضویت خوشه (§4.1–4.2 Ongaro).
 * هر عملیات حداکثر یک عضو رأی‌دهنده را اضافه یا حذف می‌کند.
 */
sealed interface MembershipChange {
    val targetNodeId: RaftNodeId

    /** افزودن گره جدید به‌عنوان غیررأی‌دهنده (Learner/Observer) برای همگام‌سازی پیش از ارتقا (§4.2.1). */
    data class AddNonVoter(override val targetNodeId: RaftNodeId) : MembershipChange

    /** ارتقای یک گره غیررأی‌دهنده همگام‌شده به رأی‌دهنده. */
    data class PromoteToVoter(override val targetNodeId: RaftNodeId) : MembershipChange

    /** افزودن مستقیم تک‌سروری یک گره به‌عنوان رأی‌دهنده (یا ارتقای غیررأی‌دهنده موجود). */
    data class AddVoter(override val targetNodeId: RaftNodeId) : MembershipChange

    /** تنزل یک رأی‌دهنده به غیررأی‌دهنده (با حفظ حداقل یک رأی‌دهنده). */
    data class DemoteToNonVoter(override val targetNodeId: RaftNodeId) : MembershipChange

    /** حذف یک گره (رأی‌دهنده یا غیررأی‌دهنده) از خوشه (شامل حذف ایمن خود رهبر §4.2.2). */
    data class RemoveServer(override val targetNodeId: RaftNodeId) : MembershipChange
}

/**
 * نتیجه قطعی پیشنهاد تغییر عضویت تک‌سروری (§4.1).
 */
sealed interface MembershipChangeResult {
    data class Accepted(
        val index: Long,
        val term: Long,
        val targetConfig: RaftClusterConfig
    ) : MembershipChangeResult

    data class DuplicateActionId(
        val actionId: ActionId,
        val existingIndex: Long
    ) : MembershipChangeResult

    data class NotLeader(
        val knownLeaderId: RaftNodeId?
    ) : MembershipChangeResult

    data object NotVotingMember : MembershipChangeResult

    data class LeadershipTransferInProgress(
        val targetId: RaftNodeId
    ) : MembershipChangeResult

    /** رهبر هنوز دست‌کم یک مدخل (مانند NO_OP) را در دوره جاری تعهد نکرده است. */
    data object CurrentTermNotCommitted : MembershipChangeResult

    /** قانون §4.1: حداکثر یک تغییر عضویت تعهدنشده در هر لحظه مجاز است. */
    data class ConcurrentChangeInProgress(
        val uncommittedConfigIndex: Long
    ) : MembershipChangeResult

    /** غیررأی‌دهنده هنوز به اندازه کافی با لاگ رهبر همگام نشده است (§4.2.1). */
    data class LearnerNotCaughtUp(
        val nodeId: RaftNodeId,
        val learnerMatchIndex: Long,
        val leaderLastLogIndex: Long,
        val maxAllowedLag: Long
    ) : MembershipChangeResult

    data class InvalidChange(
        val reason: String
    ) : MembershipChangeResult
}

/**
 * وضعیت همگام‌سازی یک گره غیررأی‌دهنده (Learner) پیش از ارتقا به رأی‌دهنده.
 */
data class LearnerCatchUpStatus(
    val nodeId: RaftNodeId,
    val isNonVoter: Boolean,
    val matchIndex: Long,
    val leaderLastLogIndex: Long,
    val leaderCommitIndex: Long,
    val caughtUp: Boolean
)

/**
 * نتیجه قطعی درخواست انتقال رهبری (§3.10 Ongaro).
 */
sealed interface LeadershipTransferResult {
    data class Started(
        val targetId: RaftNodeId,
        val deadlineMs: Long
    ) : LeadershipTransferResult

    data class NotLeader(
        val knownLeaderId: RaftNodeId?
    ) : LeadershipTransferResult

    data object TargetIsSelf : LeadershipTransferResult

    data class TargetNotVoter(
        val targetId: RaftNodeId
    ) : LeadershipTransferResult

    data class AlreadyInProgress(
        val currentTargetId: RaftNodeId
    ) : LeadershipTransferResult

    data class MembershipChangeInProgress(
        val uncommittedConfigIndex: Long
    ) : LeadershipTransferResult
}
