package com.example.data.local.raft

import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.RaftHardState
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftSnapshotMetadata
import com.example.raft.storage.RaftStorage

/**
 * آداپتور پایدار [RaftStorage] مبتنی بر Room/SQLite با WAL و `PRAGMA synchronous = FULL`.
 * موتور خالص [com.example.raft.core.RaftNode] هیچ وابستگی مستقیمی به این کلاس یا اندروید ندارد.
 */
class RoomRaftStorage(
    private val database: RaftLogDatabase
) : RaftStorage {

    private val dao: RaftStorageDao = database.raftStorageDao()

    override fun loadHardState(): RaftHardState {
        val entity = dao.loadHardState() ?: return RaftHardState()
        return RaftHardState(
            currentTerm = entity.currentTerm,
            votedFor = entity.votedFor?.let(::RaftNodeId),
            durableCommitIndex = entity.durableCommitIndex
        )
    }

    override fun saveHardState(hardState: RaftHardState) {
        database.runInTransaction {
            dao.saveHardState(
                RaftHardStateEntity(
                    singletonId = RaftHardStateEntity.SINGLETON_ID,
                    currentTerm = hardState.currentTerm,
                    votedFor = hardState.votedFor?.value,
                    durableCommitIndex = hardState.durableCommitIndex
                )
            )
        }
    }

    override fun appendEntries(entries: List<RaftLogEntry>) {
        if (entries.isEmpty()) return
        val entities = entries.map(::toEntity)
        database.runInTransaction {
            dao.insertEntries(entities)
        }
    }

    override fun truncateSuffix(fromIndexInclusive: Long) {
        require(fromIndexInclusive >= 1L) { "fromIndexInclusive must be >= 1, got $fromIndexInclusive" }
        database.runInTransaction {
            dao.deleteFromIndex(fromIndexInclusive)
        }
    }

    override fun replaceSuffix(fromIndexInclusive: Long, entries: List<RaftLogEntry>) {
        require(fromIndexInclusive >= 1L) { "fromIndexInclusive must be >= 1, got $fromIndexInclusive" }
        dao.replaceSuffix(
            fromIndexInclusive = fromIndexInclusive,
            entries = entries.map(::toEntity)
        )
    }

    override fun loadEntry(index: Long): RaftLogEntry? {
        return dao.loadEntry(index)?.let(::toDomain)
    }

    override fun loadLogRange(fromIndexInclusive: Long, toIndexInclusive: Long): List<RaftLogEntry> {
        if (fromIndexInclusive > toIndexInclusive) return emptyList()
        return dao.loadLogRange(fromIndexInclusive, toIndexInclusive).map(::toDomain)
    }

    override fun lastLogIndexAndTerm(): Pair<Long, Long> {
        val last = dao.loadLastEntry() ?: return 0L to 0L
        return last.logIndex to last.term
    }

    override fun loadSnapshotMetadata(): RaftSnapshotMetadata {
        val entity = dao.loadSnapshotMetadata() ?: return RaftSnapshotMetadata()
        return RaftSnapshotMetadata(
            lastIncludedIndex = entity.lastIncludedIndex,
            lastIncludedTerm = entity.lastIncludedTerm,
            configurationPlaceholder = entity.configurationPlaceholder
        )
    }

    override fun saveSnapshotMetadata(metadata: RaftSnapshotMetadata) {
        database.runInTransaction {
            dao.saveSnapshotMetadata(
                RaftSnapshotMetadataEntity(
                    singletonId = RaftSnapshotMetadataEntity.SINGLETON_ID,
                    lastIncludedIndex = metadata.lastIncludedIndex,
                    lastIncludedTerm = metadata.lastIncludedTerm,
                    configurationPlaceholder = metadata.configurationPlaceholder
                )
            )
        }
    }

    override fun loadAppliedActionIds(): Set<ActionId> {
        return dao.loadAppliedActionIds().map(::ActionId).toSet()
    }

    override fun recordAppliedAction(actionId: ActionId, logIndex: Long) {
        database.runInTransaction {
            dao.insertAppliedAction(
                RaftAppliedActionEntity(
                    actionId = actionId.value,
                    logIndex = logIndex
                )
            )
        }
    }

    override fun runAtomically(block: () -> Unit) {
        database.runInTransaction(Runnable { block() })
    }

    private fun toEntity(entry: RaftLogEntry): RaftLogEntryEntity {
        return RaftLogEntryEntity(
            logIndex = entry.index,
            term = entry.term,
            entryType = entry.type.name,
            actionId = entry.actionId?.value,
            encodedEnvelope = PayloadEnvelopeCodec.encode(entry.envelope)
        )
    }

    private fun toDomain(entity: RaftLogEntryEntity): RaftLogEntry {
        return RaftLogEntry(
            index = entity.logIndex,
            term = entity.term,
            type = RaftLogEntryType.valueOf(entity.entryType),
            actionId = entity.actionId?.let(::ActionId),
            envelope = PayloadEnvelopeCodec.decode(entity.encodedEnvelope)
        )
    }
}
