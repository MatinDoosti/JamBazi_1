package com.example.raft.testing

import com.example.raft.model.ClusterConfigCodec
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole

/**
 * خطای صریح نقض یکی از ناورداهای ایمنی Raft در طول شبیه‌سازی.
 */
class RaftInvariantViolationException(message: String) : AssertionError(message)

/**
 * راستی‌آزمای اجرایی ناورداهای ایمنی Raft (آزمون اجرایی؛ نه اثبات صوری ریاضی).
 *
 * ناورداهای تحت کنترل پیوسته:
 * 1. Election Safety: حداکثر یک رهبر در هر دوره در کل تاریخچه اجرا (حتی در طول تغییرات عضویت §4.1).
 * 2. Leader Append-Only: رهبر در دوره خود هرگز مدخل قبلی لاگش را حذف یا بازنویسی نمی‌کند.
 * 3. Log Matching: دو لاگ دارای مدخل هم‌اندیس و هم‌دوره، پیشوند کاملاً یکسان دارند.
 * 4. Leader Completeness: هر رهبر در دوره بالاتر تمام مدخل‌های تعهدشده دوره‌های قبل را در لاگ خود دارد.
 * 5. State Machine Safety: هیچ دو گره‌ای در اندیس یکسان، مدخل متفاوتی اعمال نمی‌کنند.
 * 6. No Uncommitted Application: هرگز مدخلی فراتر از commitIndex یا durableCommitIndex اعمال نمی‌شود.
 * 7. No Duplicate Action Application: هیچ ActionId بیش از یک بار روی ماشین وضعیت یک گره اجرا نمی‌شود.
 * 8. Persistent Vote & Log Ordering: رأی مثبت و AppendEntriesResponse(success=true) تنها پس از پایدارسازی ارسال می‌شوند.
 * 9. Quorum Commitment: هر مدخل تعهدشده در لحظه تعهد در حافظه پایدار حداقل یک اکثریت از رأی‌دهندگان پیکربندی فعال همان اندیس ثبت شده است.
 * 10. Single-Server Membership Safety (§4.1): هر انتقال پیکربندی تعهدشده حداکثر یک رأی‌دهنده را تغییر می‌دهد و هیچ رهبری بیش از یک تغییر پیکربندی تعهدنشده در لاگ ندارد.
 */
class RaftSafetyInvariantChecker {

    private val leadersByTerm = mutableMapOf<Long, MutableSet<RaftNodeId>>()
    private val leaderObservedEntries = mutableMapOf<Pair<Long, RaftNodeId>, MutableMap<Long, RaftLogEntry>>()
    private val leaderMaxLastIndex = mutableMapOf<Pair<Long, RaftNodeId>, Long>()
    private val committedEntriesHistory = sortedMapOf<Long, RaftLogEntry>()
    private val quorumVerifiedCommitIndices = mutableSetOf<Long>()
    private var verifiedAuditCount: Int = 0

    var totalChecksPerformed: Long = 0L
        private set

    fun leadersObservedByTerm(): Map<Long, Set<RaftNodeId>> =
        leadersByTerm.mapValues { it.value.toSet() }

    fun committedHistorySnapshot(): Map<Long, RaftLogEntry> = committedEntriesHistory.toMap()

    fun verify(cluster: DeterministicRaftCluster) {
        totalChecksPerformed += 1L
        val liveNodes = cluster.liveNodesSnapshot()
        val allStorages = cluster.allStoragesSnapshot()

        // 1. Election Safety, 2. Leader Append-Only, & 10b. At most 1 uncommitted config per leader
        for ((nodeId, node) in liveNodes) {
            if (node.role == RaftRole.LEADER) {
                val termLeaders = leadersByTerm.getOrPut(node.currentTerm) { linkedSetOf() }
                termLeaders += nodeId
                if (termLeaders.size > 1) {
                    throw RaftInvariantViolationException(
                        "Election Safety violated in term ${node.currentTerm}: leaders=$termLeaders"
                    )
                }

                val key = node.currentTerm to nodeId
                val storage = cluster.storage(nodeId)
                val currentEntries = storage.allPersistedEntries()
                val currentLastIndex = storage.lastLogIndexAndTerm().first
                val prevMax = leaderMaxLastIndex[key] ?: 0L
                if (currentLastIndex < prevMax) {
                    throw RaftInvariantViolationException(
                        "Leader Append-Only violated on ${nodeId.value} term ${node.currentTerm}: " +
                            "lastLogIndex shrank $prevMax -> $currentLastIndex"
                    )
                }
                leaderMaxLastIndex[key] = currentLastIndex

                val observed = leaderObservedEntries.getOrPut(key) { linkedMapOf() }
                var uncommittedConfigCount = 0
                for (entry in currentEntries) {
                    val prev = observed[entry.index]
                    if (prev != null && prev != entry) {
                        throw RaftInvariantViolationException(
                            "Leader Append-Only violated on ${nodeId.value} term ${node.currentTerm} " +
                                "at index ${entry.index}: prev=$prev, current=$entry"
                        )
                    }
                    observed[entry.index] = entry
                    if (entry.type == RaftLogEntryType.CONFIGURATION && entry.index > node.commitIndex) {
                        uncommittedConfigCount += 1
                    }
                }
                if (uncommittedConfigCount > 1) {
                    throw RaftInvariantViolationException(
                        "Single-Server §4.1 violated on leader ${nodeId.value}: " +
                            "$uncommittedConfigCount uncommitted CONFIGURATION entries in log"
                    )
                }
            }
        }

        // 3. Log Matching (across ALL persisted logs, live or crashed)
        val logsByNode = allStorages.mapValues { (_, storage) ->
            storage.allPersistedEntries().associateBy { it.index }
        }
        val nodeIds = logsByNode.keys.toList()
        for (i in nodeIds.indices) {
            for (j in (i + 1) until nodeIds.size) {
                val idA = nodeIds[i]
                val idB = nodeIds[j]
                val logA = logsByNode.getValue(idA)
                val logB = logsByNode.getValue(idB)
                val sharedIndices = logA.keys.intersect(logB.keys).sorted()
                var highestSameTermIndex: Long? = null
                for (idx in sharedIndices) {
                    val eA = logA.getValue(idx)
                    val eB = logB.getValue(idx)
                    if (eA.term == eB.term) {
                        if (eA != eB) {
                            throw RaftInvariantViolationException(
                                "Log Matching violated between ${idA.value} and ${idB.value} at index $idx term ${eA.term}: $eA != $eB"
                            )
                        }
                        highestSameTermIndex = idx
                    }
                }
                if (highestSameTermIndex != null) {
                    val minCommonStart = maxOf(
                        allStorages.getValue(idA).loadSnapshotMetadata().lastIncludedIndex,
                        allStorages.getValue(idB).loadSnapshotMetadata().lastIncludedIndex
                    ) + 1L
                    for (prefixIdx in minCommonStart..highestSameTermIndex) {
                        val eA = logA[prefixIdx]
                        val eB = logB[prefixIdx]
                        if (eA == null || eB == null || eA != eB) {
                            throw RaftInvariantViolationException(
                                "Log Matching prefix violated between ${idA.value} and ${idB.value} " +
                                    "at index $prefixIdx (matched at $highestSameTermIndex): A=$eA, B=$eB"
                            )
                        }
                    }
                }
            }
        }

        // 6. No Uncommitted Application & 7. No Duplicate Action Application & collect committed history
        val newlyCommittedIndices = mutableListOf<Long>()
        for ((nodeId, node) in liveNodes) {
            val lastLogIndex = node.lastLogIndexAndTerm().first
            val durableCommit = node.storage.loadHardState().durableCommitIndex
            if (node.lastApplied > node.commitIndex) {
                throw RaftInvariantViolationException(
                    "No Uncommitted Application violated on ${nodeId.value}: lastApplied=${node.lastApplied} > commitIndex=${node.commitIndex}"
                )
            }
            if (node.commitIndex > lastLogIndex) {
                throw RaftInvariantViolationException(
                    "No Uncommitted Application violated on ${nodeId.value}: commitIndex=${node.commitIndex} > lastLogIndex=$lastLogIndex"
                )
            }
            if (node.commitIndex > durableCommit) {
                throw RaftInvariantViolationException(
                    "Durable commit ordering violated on ${nodeId.value}: volatile commitIndex=${node.commitIndex} > durableCommitIndex=$durableCommit"
                )
            }

            val appliedByIndex = node.stateMachine.appliedEntriesByIndex()
            val maxAppliedKey = appliedByIndex.keys.maxOrNull() ?: 0L
            if (maxAppliedKey > node.commitIndex) {
                throw RaftInvariantViolationException(
                    "No Uncommitted Application violated on ${nodeId.value}: applied key $maxAppliedKey > commitIndex=${node.commitIndex}"
                )
            }

            val executed = node.stateMachine.executedCommandsSnapshot()
            val distinctActionCount = executed.map { it.actionId }.distinct().size
            if (distinctActionCount != executed.size) {
                throw RaftInvariantViolationException(
                    "No Duplicate Action Application violated on ${nodeId.value}: executed=${executed.map { it.actionId.value }}"
                )
            }

            val startIdx = node.snapshotMetadata().lastIncludedIndex + 1L
            for (idx in startIdx..node.commitIndex) {
                val entry = node.storage.loadEntry(idx)
                    ?: throw RaftInvariantViolationException(
                        "Committed index $idx missing from storage of ${nodeId.value}"
                    )
                val existingCommitted = committedEntriesHistory[idx]
                if (existingCommitted != null && existingCommitted != entry) {
                    throw RaftInvariantViolationException(
                        "Committed entry mismatch at index $idx: previous=$existingCommitted, current=$entry on ${nodeId.value}"
                    )
                }
                if (existingCommitted == null) {
                    newlyCommittedIndices += idx
                }
                committedEntriesHistory[idx] = entry
            }
        }

        // 10a. Single-Server Configuration Transition Safety across committed history
        var runningConfig: RaftClusterConfig = cluster.clusterConfig
        for ((idx, entry) in committedEntriesHistory) {
            if (entry.type == RaftLogEntryType.CONFIGURATION) {
                val nextConfig = ClusterConfigCodec.decodeFromEnvelope(entry.envelope)
                val delta = runningConfig.voterSymmetricDifferenceCount(nextConfig)
                if (delta > 1) {
                    throw RaftInvariantViolationException(
                        "Single-Server §4.1 violated at committed config index $idx: voter delta=$delta " +
                            "(prev=${runningConfig.voters}, next=${nextConfig.voters})"
                    )
                }
                runningConfig = nextConfig
            }
        }

        // 4. Leader Completeness
        for ((nodeId, node) in liveNodes) {
            if (node.role != RaftRole.LEADER) continue
            val leaderSnap = node.snapshotMetadata().lastIncludedIndex
            for ((idx, committedEntry) in committedEntriesHistory) {
                if (idx <= leaderSnap) continue
                if (node.currentTerm >= committedEntry.term) {
                    val leaderEntry = node.storage.loadEntry(idx)
                    if (leaderEntry != committedEntry) {
                        throw RaftInvariantViolationException(
                            "Leader Completeness violated on leader ${nodeId.value} (term ${node.currentTerm}) " +
                                "at committed index $idx: expected=$committedEntry, actual=$leaderEntry"
                        )
                    }
                }
            }
        }

        // 5. State Machine Safety
        val liveList = liveNodes.values.toList()
        for (i in liveList.indices) {
            val appliedA = liveList[i].stateMachine.appliedEntriesByIndex()
            for (j in (i + 1) until liveList.size) {
                val appliedB = liveList[j].stateMachine.appliedEntriesByIndex()
                for (idx in appliedA.keys.intersect(appliedB.keys)) {
                    if (appliedA[idx] != appliedB[idx]) {
                        throw RaftInvariantViolationException(
                            "State Machine Safety violated at index $idx between ${liveList[i].nodeId.value} " +
                                "and ${liveList[j].nodeId.value}: ${appliedA[idx]} != ${appliedB[idx]}"
                        )
                    }
                }
            }
        }

        // 8. Persistent Vote & Log Ordering (from send-time audit records)
        val audits = cluster.transport.sentMessageAuditSnapshot()
        while (verifiedAuditCount < audits.size) {
            val audit = audits[verifiedAuditCount]
            verifiedAuditCount += 1
            verifySendTimeDurability(audit)
        }

        // 9. Quorum Commitment against the active configuration at the committed index
        for (idx in newlyCommittedIndices.distinct().sorted()) {
            if (idx in quorumVerifiedCommitIndices) continue
            val committedEntry = committedEntriesHistory.getValue(idx)
            val activeConfigAtIndex = activeCommittedConfigAt(cluster.clusterConfig, idx)
            val voters = activeConfigAtIndex.voters
            val quorum = activeConfigAtIndex.quorumSize
            val votersHoldingEntry = voters.count { voterId ->
                val storage = allStorages[voterId] ?: return@count false
                val snap = storage.loadSnapshotMetadata()
                snap.lastIncludedIndex >= idx || storage.loadEntry(idx) == committedEntry
            }
            if (votersHoldingEntry < quorum) {
                throw RaftInvariantViolationException(
                    "Quorum Commitment violated for committed index $idx (term ${committedEntry.term}): " +
                        "present on only $votersHoldingEntry/$quorum voters of active config $voters"
                )
            }
            quorumVerifiedCommitIndices += idx
        }
    }

    private fun activeCommittedConfigAt(
        initialConfig: RaftClusterConfig,
        index: Long
    ): RaftClusterConfig {
        var config = initialConfig
        for ((entryIdx, entry) in committedEntriesHistory) {
            if (entryIdx > index) break
            if (entry.type == RaftLogEntryType.CONFIGURATION) {
                config = ClusterConfigCodec.decodeFromEnvelope(entry.envelope)
            }
        }
        return config
    }

    private fun verifySendTimeDurability(audit: SentMessageAudit) {
        val hardState = audit.senderPersistedHardState ?: return
        when (val msg = audit.message) {
            is RaftMessage.RequestVoteResponse -> {
                if (msg.voteGranted) {
                    if (hardState.currentTerm < msg.term) {
                        throw RaftInvariantViolationException(
                            "Persistent Vote Ordering violated on ${audit.from.value}: " +
                                "sent voteGranted=true for term ${msg.term} while persisted term=${hardState.currentTerm}"
                        )
                    }
                    if (hardState.currentTerm == msg.term && hardState.votedFor != audit.to) {
                        throw RaftInvariantViolationException(
                            "Persistent Vote Ordering violated on ${audit.from.value}: " +
                                "sent voteGranted=true to ${audit.to.value} in term ${msg.term} " +
                                "while persisted votedFor=${hardState.votedFor?.value}"
                        )
                    }
                }
            }
            is RaftMessage.AppendEntriesResponse -> {
                if (msg.success) {
                    val lastPersisted = audit.senderPersistedLastLogIndex ?: 0L
                    if (hardState.currentTerm < msg.term) {
                        throw RaftInvariantViolationException(
                            "Persistent Term Ordering violated on ${audit.from.value}: " +
                                "sent AppendEntriesResponse(success=true) for term ${msg.term} " +
                                "while persisted term=${hardState.currentTerm}"
                        )
                    }
                    if (lastPersisted < msg.matchIndex) {
                        throw RaftInvariantViolationException(
                            "Persistent Log Ordering violated on ${audit.from.value}: " +
                                "sent AppendEntriesResponse(success=true, matchIndex=${msg.matchIndex}) " +
                                "while persisted lastLogIndex=$lastPersisted"
                        )
                    }
                }
            }
            else -> Unit
        }
    }
}
