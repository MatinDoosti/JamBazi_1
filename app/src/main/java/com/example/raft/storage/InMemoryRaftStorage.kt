package com.example.raft.storage

import com.example.raft.model.ActionId
import com.example.raft.model.RaftHardState
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftSnapshotMetadata
import com.example.raft.model.VersionedPayloadEnvelope

/**
 * استثنای قطعی شبیه‌سازی کرش گره بلافاصله پس از تکمیل نوشتن پایدار و پیش از ارسال پاسخ شبکه.
 */
class SimulatedNodeCrashException(
    val nodeId: RaftNodeId?,
    val reason: String
) : RuntimeException("Simulated node crash (${nodeId?.value ?: "unknown"}): $reason")

enum class PersistenceEventType {
    HARD_STATE_SAVED,
    ENTRIES_APPENDED,
    SUFFIX_TRUNCATED,
    SUFFIX_REPLACED,
    SNAPSHOT_METADATA_SAVED,
    APPLIED_ACTION_RECORDED
}

data class PersistenceEvent(
    val sequence: Long,
    val type: PersistenceEventType,
    val hardState: RaftHardState? = null,
    val affectedFromIndex: Long? = null,
    val affectedToIndex: Long? = null
)

/**
 * پیاده‌سازی خالص و حافظه‌ای [RaftStorage] برای اجرای سریع، قطعی و قابل ممیزی در آزمون‌های JVM.
 *
 * ویژگی‌ها:
 * - کپی عمیق محموله‌های بایتی جهت جداسازی کامل
 * - ثبت دنباله دقیق رخدادهای پایدارسازی برای بررسی ترتیب دوام (Durability Ordering)
 * - قلاب‌های تزریق کرش بلافاصله پس از پایدارسازی و پیش از بازگشت به فرستنده پیام
 */
class InMemoryRaftStorage(
    private val ownerNodeId: RaftNodeId? = null
) : RaftStorage {

    private var hardState: RaftHardState = RaftHardState()
    private var snapshotMetadata: RaftSnapshotMetadata = RaftSnapshotMetadata()
    private val logEntries = java.util.TreeMap<Long, RaftLogEntry>()
    private val appliedActions = linkedMapOf<ActionId, Long>()
    private val auditTrail = mutableListOf<PersistenceEvent>()
    private var eventSeq: Long = 0L

    var crashAfterNextVoteSave: Boolean = false
    var crashAfterNextLogAppend: Boolean = false
    var crashAfterNextCommitSave: Boolean = false

    override fun loadHardState(): RaftHardState = hardState

    override fun saveHardState(hardState: RaftHardState) {
        val previous = this.hardState
        this.hardState = hardState
        recordEvent(
            PersistenceEvent(
                sequence = ++eventSeq,
                type = PersistenceEventType.HARD_STATE_SAVED,
                hardState = hardState
            )
        )

        if (crashAfterNextVoteSave && hardState.votedFor != null &&
            (hardState.votedFor != previous.votedFor || hardState.currentTerm != previous.currentTerm)
        ) {
            crashAfterNextVoteSave = false
            throw SimulatedNodeCrashException(
                nodeId = ownerNodeId,
                reason = "Crash injected immediately after persisting vote (${hardState.votedFor.value}) in term ${hardState.currentTerm}"
            )
        }

        if (crashAfterNextCommitSave && hardState.durableCommitIndex > previous.durableCommitIndex) {
            crashAfterNextCommitSave = false
            throw SimulatedNodeCrashException(
                nodeId = ownerNodeId,
                reason = "Crash injected immediately after persisting durableCommitIndex=${hardState.durableCommitIndex}"
            )
        }
    }

    override fun appendEntries(entries: List<RaftLogEntry>) {
        if (entries.isEmpty()) return
        validateContiguousEntries(entries)
        for (entry in entries) {
            logEntries[entry.index] = deepCopy(entry)
        }
        recordEvent(
            PersistenceEvent(
                sequence = ++eventSeq,
                type = PersistenceEventType.ENTRIES_APPENDED,
                affectedFromIndex = entries.first().index,
                affectedToIndex = entries.last().index
            )
        )

        if (crashAfterNextLogAppend) {
            crashAfterNextLogAppend = false
            throw SimulatedNodeCrashException(
                nodeId = ownerNodeId,
                reason = "Crash injected immediately after persisting log entries ${entries.first().index}..${entries.last().index}"
            )
        }
    }

    override fun truncateSuffix(fromIndexInclusive: Long) {
        require(fromIndexInclusive >= 1L) { "fromIndexInclusive must be >= 1, got $fromIndexInclusive" }
        val tailKeys = logEntries.tailMap(fromIndexInclusive).keys.toList()
        if (tailKeys.isEmpty()) return
        val maxDeleted = tailKeys.last()
        for (key in tailKeys) {
            logEntries.remove(key)
        }
        recordEvent(
            PersistenceEvent(
                sequence = ++eventSeq,
                type = PersistenceEventType.SUFFIX_TRUNCATED,
                affectedFromIndex = fromIndexInclusive,
                affectedToIndex = maxDeleted
            )
        )
    }

    override fun replaceSuffix(fromIndexInclusive: Long, entries: List<RaftLogEntry>) {
        require(fromIndexInclusive >= 1L) { "fromIndexInclusive must be >= 1, got $fromIndexInclusive" }
        if (entries.isNotEmpty()) {
            validateContiguousEntries(entries)
            require(entries.first().index == fromIndexInclusive) {
                "Replacement entries must start at fromIndexInclusive=$fromIndexInclusive, got ${entries.first().index}"
            }
        }

        val tailKeys = logEntries.tailMap(fromIndexInclusive).keys.toList()
        for (key in tailKeys) {
            logEntries.remove(key)
        }
        for (entry in entries) {
            logEntries[entry.index] = deepCopy(entry)
        }

        recordEvent(
            PersistenceEvent(
                sequence = ++eventSeq,
                type = PersistenceEventType.SUFFIX_REPLACED,
                affectedFromIndex = fromIndexInclusive,
                affectedToIndex = entries.lastOrNull()?.index ?: tailKeys.lastOrNull()
            )
        )

        if (crashAfterNextLogAppend && entries.isNotEmpty()) {
            crashAfterNextLogAppend = false
            throw SimulatedNodeCrashException(
                nodeId = ownerNodeId,
                reason = "Crash injected immediately after replacing log suffix from $fromIndexInclusive"
            )
        }
    }

    override fun loadEntry(index: Long): RaftLogEntry? = logEntries[index]?.let(::deepCopy)

    override fun loadLogRange(fromIndexInclusive: Long, toIndexInclusive: Long): List<RaftLogEntry> {
        if (fromIndexInclusive > toIndexInclusive) return emptyList()
        return logEntries.subMap(fromIndexInclusive, true, toIndexInclusive, true)
            .values
            .map(::deepCopy)
    }

    override fun lastLogIndexAndTerm(): Pair<Long, Long> {
        val last = logEntries.lastEntry()?.value ?: return 0L to 0L
        return last.index to last.term
    }

    override fun loadSnapshotMetadata(): RaftSnapshotMetadata = snapshotMetadata

    override fun saveSnapshotMetadata(metadata: RaftSnapshotMetadata) {
        snapshotMetadata = metadata
        recordEvent(
            PersistenceEvent(
                sequence = ++eventSeq,
                type = PersistenceEventType.SNAPSHOT_METADATA_SAVED,
                affectedFromIndex = metadata.lastIncludedIndex,
                affectedToIndex = metadata.lastIncludedIndex
            )
        )
    }

    override fun loadAppliedActionIds(): Set<ActionId> = appliedActions.keys.toSet()

    override fun recordAppliedAction(actionId: ActionId, logIndex: Long) {
        appliedActions.putIfAbsent(actionId, logIndex)
        recordEvent(
            PersistenceEvent(
                sequence = ++eventSeq,
                type = PersistenceEventType.APPLIED_ACTION_RECORDED,
                affectedFromIndex = logIndex,
                affectedToIndex = logIndex
            )
        )
    }

    override fun runAtomically(block: () -> Unit) {
        val snapshot = LinkedHashMap(appliedActions)
        try {
            block()
        } catch (t: Throwable) {
            appliedActions.clear()
            appliedActions.putAll(snapshot)
            throw t
        }
    }

    fun allPersistedEntries(): List<RaftLogEntry> = logEntries.values.map(::deepCopy)

    fun persistenceAuditTrail(): List<PersistenceEvent> = auditTrail.toList()

    private fun recordEvent(event: PersistenceEvent) {
        auditTrail += event
    }

    private fun validateContiguousEntries(entries: List<RaftLogEntry>) {
        for (i in 1 until entries.size) {
            require(entries[i].index == entries[i - 1].index + 1L) {
                "Log entries must be contiguous: ${entries[i - 1].index} -> ${entries[i].index}"
            }
        }
    }

    private fun deepCopy(entry: RaftLogEntry): RaftLogEntry = entry.copy(
        envelope = VersionedPayloadEnvelope(
            schemaVersion = entry.envelope.schemaVersion,
            contentType = entry.envelope.contentType,
            payload = entry.envelope.payload.copyOf()
        )
    )
}
