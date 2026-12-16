package com.example.raft.model

/**
 * پیام‌های استاندارد RPC در Raft.
 * `InstallSnapshot` به‌عنوان مرز صریح معوق (deferred boundary) برای فازهای بعدی تعریف شده است.
 */
sealed interface RaftMessage {
    val term: Long

    data class PreVoteRequest(
        override val term: Long,
        val candidateId: RaftNodeId,
        val lastLogIndex: Long,
        val lastLogTerm: Long
    ) : RaftMessage

    data class PreVoteResponse(
        override val term: Long,
        val voterId: RaftNodeId,
        val voteGranted: Boolean
    ) : RaftMessage

    data class RequestVoteRequest(
        override val term: Long,
        val candidateId: RaftNodeId,
        val lastLogIndex: Long,
        val lastLogTerm: Long,
        val isLeadershipTransfer: Boolean = false
    ) : RaftMessage

    data class RequestVoteResponse(
        override val term: Long,
        val voterId: RaftNodeId,
        val voteGranted: Boolean
    ) : RaftMessage

    data class AppendEntriesRequest(
        override val term: Long,
        val leaderId: RaftNodeId,
        val prevLogIndex: Long,
        val prevLogTerm: Long,
        val entries: List<RaftLogEntry>,
        val leaderCommit: Long
    ) : RaftMessage

    data class AppendEntriesResponse(
        override val term: Long,
        val followerId: RaftNodeId,
        val success: Boolean,
        val matchIndex: Long,
        val conflictTerm: Long? = null,
        val conflictIndex: Long? = null
    ) : RaftMessage

    /**
     * پیام صریح انتقال رهبری (§3.10 Ongaro): رهبر فعال پس از همگام‌سازی کامل هدف،
     * از رأی‌دهنده هدف می‌خواهد فوراً و بدون انتظار برای PreVote انتخابات را آغاز کند.
     */
    data class TimeoutNowRequest(
        override val term: Long,
        val leaderId: RaftNodeId
    ) : RaftMessage

    data class TimeoutNowResponse(
        override val term: Long,
        val targetId: RaftNodeId,
        val accepted: Boolean,
        val reason: String? = null
    ) : RaftMessage

    data class InstallSnapshotRequest(
        override val term: Long,
        val leaderId: RaftNodeId,
        val metadata: RaftSnapshotMetadata,
        val offset: Long,
        val data: ByteArray,
        val done: Boolean
    ) : RaftMessage {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is InstallSnapshotRequest) return false
            return term == other.term &&
                leaderId == other.leaderId &&
                metadata == other.metadata &&
                offset == other.offset &&
                data.contentEquals(other.data) &&
                done == other.done
        }

        override fun hashCode(): Int {
            var result = term.hashCode()
            result = 31 * result + leaderId.hashCode()
            result = 31 * result + metadata.hashCode()
            result = 31 * result + offset.hashCode()
            result = 31 * result + data.contentHashCode()
            result = 31 * result + done.hashCode()
            return result
        }
    }

    data class InstallSnapshotResponse(
        override val term: Long,
        val followerId: RaftNodeId,
        val accepted: Boolean,
        val unsupportedReason: String? = null
    ) : RaftMessage
}
