package com.example.data.local.raft

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * جدول تک‌ردیفی وضعیت سخت و پایدار Raft (`currentTerm`، `votedFor`، `durableCommitIndex`).
 */
@Entity(tableName = "raft_hard_state")
data class RaftHardStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "singleton_id")
    val singletonId: Int = SINGLETON_ID,
    @ColumnInfo(name = "current_term")
    val currentTerm: Long,
    @ColumnInfo(name = "voted_for")
    val votedFor: String?,
    @ColumnInfo(name = "durable_commit_index")
    val durableCommitIndex: Long
) {
    companion object {
        const val SINGLETON_ID: Int = 1
    }
}

/**
 * جدول مدخل‌های لاگ تکرارشونده Raft با پاکت باینری صریح و نسخه‌بندی‌شده.
 */
@Entity(
    tableName = "raft_log_entries",
    indices = [
        Index(value = ["term"]),
        Index(value = ["action_id"])
    ]
)
data class RaftLogEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "log_index")
    val logIndex: Long,
    @ColumnInfo(name = "term")
    val term: Long,
    @ColumnInfo(name = "entry_type")
    val entryType: String,
    @ColumnInfo(name = "action_id")
    val actionId: String?,
    @ColumnInfo(name = "encoded_envelope", typeAffinity = ColumnInfo.BLOB)
    val encodedEnvelope: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RaftLogEntryEntity) return false
        return logIndex == other.logIndex &&
            term == other.term &&
            entryType == other.entryType &&
            actionId == other.actionId &&
            encodedEnvelope.contentEquals(other.encodedEnvelope)
    }

    override fun hashCode(): Int {
        var result = logIndex.hashCode()
        result = 31 * result + term.hashCode()
        result = 31 * result + entryType.hashCode()
        result = 31 * result + (actionId?.hashCode() ?: 0)
        result = 31 * result + encodedEnvelope.contentHashCode()
        return result
    }
}

/**
 * جدول تک‌ردیفی فراداده اسنپ‌شات برای مرز توسعه فازهای آینده.
 */
@Entity(tableName = "raft_snapshot_metadata")
data class RaftSnapshotMetadataEntity(
    @PrimaryKey
    @ColumnInfo(name = "singleton_id")
    val singletonId: Int = SINGLETON_ID,
    @ColumnInfo(name = "last_included_index")
    val lastIncludedIndex: Long,
    @ColumnInfo(name = "last_included_term")
    val lastIncludedTerm: Long,
    @ColumnInfo(name = "configuration_placeholder")
    val configurationPlaceholder: String
) {
    companion object {
        const val SINGLETON_ID: Int = 1
    }
}

/**
 * جدول پایدار شناسه‌های فرمان‌های اعمال‌شده جهت جلوگیری از اعمال تکراری روی ماشین وضعیت
 * در صورت کرش میان اعمال فرمان و پیشروی `lastApplied` یا راه‌اندازی مجدد کامل.
 */
@Entity(tableName = "raft_applied_actions")
data class RaftAppliedActionEntity(
    @PrimaryKey
    @ColumnInfo(name = "action_id")
    val actionId: String,
    @ColumnInfo(name = "log_index")
    val logIndex: Long
)
