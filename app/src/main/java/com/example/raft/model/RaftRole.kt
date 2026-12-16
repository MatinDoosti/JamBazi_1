package com.example.raft.model

/**
 * نقش‌های استاندارد گره در الگوریتم Raft.
 */
enum class RaftRole {
    FOLLOWER,
    PRE_CANDIDATE,
    CANDIDATE,
    LEADER
}
