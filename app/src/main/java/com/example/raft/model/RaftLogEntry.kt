package com.example.raft.model

/**
 * نوع مدخل‌های لاگ در موتور Raft.
 * مدخل [CONFIGURATION] تغییرات تک‌سروری عضویت (§4.1) را با کدگذاری باینری قطعی در لاگ ثبت می‌کند.
 */
enum class RaftLogEntryType {
    NO_OP,
    COMMAND,
    CONFIGURATION
}

/**
 * یک مدخل غیرقابل‌تغییر در لاگ تکرارشونده Raft.
 */
data class RaftLogEntry(
    val index: Long,
    val term: Long,
    val type: RaftLogEntryType,
    val actionId: ActionId?,
    val envelope: VersionedPayloadEnvelope
) {
    init {
        require(index >= 1L) { "RaftLogEntry index must be >= 1, got $index" }
        require(term >= 1L) { "RaftLogEntry term must be >= 1, got $term" }
        if (type == RaftLogEntryType.COMMAND) {
            require(actionId != null) { "COMMAND log entry must carry a stable ActionId" }
        }
    }
}

/**
 * وضعیت پایدار اجباری Raft که پیش از ارسال پاسخ‌های حساس باید به حافظه پایدار نوشته شود.
 */
data class RaftHardState(
    val currentTerm: Long = 0L,
    val votedFor: RaftNodeId? = null,
    val durableCommitIndex: Long = 0L
) {
    init {
        require(currentTerm >= 0L) { "currentTerm must be >= 0" }
        require(durableCommitIndex >= 0L) { "durableCommitIndex must be >= 0" }
    }
}

/**
 * فراداده اسنپ‌شات برای فازهای بعدی.
 * قید غیرقابل‌نقض: هرگز نباید روی وضعیت تعهدنشده یا اعمال‌نشده اسنپ‌شات ثبت شود.
 */
data class RaftSnapshotMetadata(
    val lastIncludedIndex: Long = 0L,
    val lastIncludedTerm: Long = 0L,
    val configurationPlaceholder: String = ""
) {
    init {
        require(lastIncludedIndex >= 0L) { "lastIncludedIndex must be >= 0" }
        require(lastIncludedTerm >= 0L) { "lastIncludedTerm must be >= 0" }
    }
}
