package com.example.raft.core

/**
 * پارامترهای زمان‌بندی Raft هم‌تراز با معماری مصوب فاز ۰.
 */
data class RaftTimingConfig(
    val heartbeatIntervalMs: Long = 1_000L,
    val minElectionTimeoutMs: Long = 4_000L,
    val maxElectionTimeoutMs: Long = 6_500L,
    val maxEntriesPerAppend: Int = Int.MAX_VALUE,
    val enablePreVote: Boolean = true,
    val enableCheckQuorum: Boolean = true,
    val learnerCatchUpMaxLagEntries: Long = 0L,
    val leadershipTransferTimeoutMs: Long = minElectionTimeoutMs,
    val maxClusterSize: Int = 12
) {
    init {
        require(heartbeatIntervalMs > 0L) { "heartbeatIntervalMs must be > 0" }
        require(minElectionTimeoutMs > heartbeatIntervalMs) {
            "minElectionTimeoutMs ($minElectionTimeoutMs) must exceed heartbeatIntervalMs ($heartbeatIntervalMs)"
        }
        require(maxElectionTimeoutMs >= minElectionTimeoutMs) {
            "maxElectionTimeoutMs ($maxElectionTimeoutMs) must be >= minElectionTimeoutMs ($minElectionTimeoutMs)"
        }
        require(maxEntriesPerAppend >= 1) { "maxEntriesPerAppend must be >= 1" }
        require(learnerCatchUpMaxLagEntries >= 0L) { "learnerCatchUpMaxLagEntries must be >= 0" }
        require(leadershipTransferTimeoutMs > 0L) { "leadershipTransferTimeoutMs must be > 0" }
        require(maxClusterSize >= 1) { "maxClusterSize must be >= 1" }
    }
}
