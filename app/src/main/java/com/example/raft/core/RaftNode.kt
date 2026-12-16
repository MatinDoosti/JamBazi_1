package com.example.raft.core

import com.example.raft.model.ActionId
import com.example.raft.model.ClusterConfigCodec
import com.example.raft.model.MembershipChangeBoundary
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftHardState
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.RaftSnapshotMetadata
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.storage.RaftStorage
import com.example.raft.transport.RaftTransport

/**
 * موتور خالص، قطعی و مستقل از اندروید برای الگوریتم اجماع Raft.
 *
 * قواعد ایمنی رعایت‌شده مطابق مقاله Ongaro & Ousterhout:
 * - Election Safety (§5.2): حداکثر یک رأی در هر دوره با پایدارسازی پیش از ارسال پاسخ مثبت.
 * - Election Restriction (§5.4.1): رد کاندیداهای با لاگ قدیمی‌تر.
 * - Current-Term Commit Rule (§5.4.2): عدم تعهد مستقیم مدخل‌های دوره قبلی صرفاً با شمارش نسخه؛
 *   تعهد غیرمستقیم تنها پس از تکرار و تعهد یک مدخل دوره جاری (شامل NO_OP ابتدای رهبری).
 * - Log Matching (§5.3): بررسی prevLogIndex/prevLogTerm، حذف اتمیک پسوند متعارض بدون بریدن پیشوند منطبق.
 * - Single-Server Membership Changes (§4.1–4.2): حداکثر یک تغییر عضویت تعهدنشده، پیش‌شرط تعهد دوره جاری،
 *   فعال‌سازی فوری هنگام افزودن، بازگشت قطعی هنگام کوتاه‌سازی، همگام‌سازی غیررأی‌دهنده پیش از ارتقا،
 *   خروج ایمن رهبر (§4.2.2) و مهار رأی‌خواهی مزاحم گره‌های جدا/حذف‌شده (§4.2.3).
 * - Leadership Transfer (§3.10): انتقال سریع رهبری با `TimeoutNow` و انصراف تمیز در تایم‌اوت.
 * - PreVote (§9.6) و CheckQuorum (§6.2).
 * - Durability Ordering: ذخیره پایدار term/votedFor، مدخل‌های لاگ و durableCommitIndex پیش از
 *   ارسال پاسخ مثبت یا اعلام وضعیت تعهدشده.
 */
class RaftNode(
    val nodeId: RaftNodeId,
    clusterConfig: RaftClusterConfig,
    val storage: RaftStorage,
    private val transport: RaftTransport,
    private val clock: RaftClock,
    private val random: RaftRandom,
    val timingConfig: RaftTimingConfig = RaftTimingConfig(),
    val stateMachine: IdempotentActionExecutor = IdempotentActionExecutor(durableStorage = storage)
) : MembershipChangeBoundary {

    val initialClusterConfig: RaftClusterConfig = clusterConfig

    var clusterConfig: RaftClusterConfig = initialClusterConfig
        private set

    var committedClusterConfig: RaftClusterConfig = initialClusterConfig
        private set

    var latestConfigLogIndex: Long = 0L
        private set

    var committedConfigLogIndex: Long = 0L
        private set

    var role: RaftRole = RaftRole.FOLLOWER
        private set

    var currentTerm: Long = 0L
        private set

    var votedFor: RaftNodeId? = null
        private set

    var leaderId: RaftNodeId? = null
        private set

    var commitIndex: Long = 0L
        private set

    var lastApplied: Long = 0L
        private set

    var electionDeadlineMs: Long = 0L
        private set

    var nextHeartbeatDeadlineMs: Long = Long.MAX_VALUE
        private set

    var noOpEntryIndexInCurrentTerm: Long? = null
        private set

    var noOpCommittedInCurrentTerm: Boolean = false
        private set

    var leadershipTransferTarget: RaftNodeId? = null
        private set

    var leadershipTransferDeadlineMs: Long = Long.MAX_VALUE
        private set

    private var snapshotMetadata: RaftSnapshotMetadata = RaftSnapshotMetadata()
    private val preVotesReceived = mutableSetOf<RaftNodeId>()
    private val votesReceived = mutableSetOf<RaftNodeId>()
    private val nextIndex = mutableMapOf<RaftNodeId, Long>()
    private val matchIndex = mutableMapOf<RaftNodeId, Long>()
    private val lastQuorumContactMs = mutableMapOf<RaftNodeId, Long>()
    private var lastLeaderContactMs: Long = Long.MIN_VALUE

    internal var onBeforeAdvanceLastApplied: ((RaftLogEntry) -> Unit)? = null

    init {
        recoverFromStorage()
    }

    override val isDynamicMembershipSupported: Boolean
        get() = true

    fun hasUncommittedConfigChange(): Boolean = latestConfigLogIndex > commitIndex

    override fun canAcceptMembershipChangeNow(): Boolean {
        return isDynamicMembershipSupported &&
            role == RaftRole.LEADER &&
            clusterConfig.isVoter(nodeId) &&
            noOpCommittedInCurrentTerm &&
            !hasUncommittedConfigChange() &&
            leadershipTransferTarget == null
    }

    fun nextIndexSnapshot(): Map<RaftNodeId, Long> = nextIndex.toMap()

    fun matchIndexSnapshot(): Map<RaftNodeId, Long> = matchIndex.toMap()

    fun snapshotMetadata(): RaftSnapshotMetadata = snapshotMetadata

    fun lastLogIndexAndTerm(): Pair<Long, Long> {
        val (logIdx, logTerm) = storage.lastLogIndexAndTerm()
        return if (logIdx >= snapshotMetadata.lastIncludedIndex) {
            logIdx to logTerm
        } else {
            snapshotMetadata.lastIncludedIndex to snapshotMetadata.lastIncludedTerm
        }
    }

    fun learnerCatchUpStatus(targetNodeId: RaftNodeId): LearnerCatchUpStatus {
        val (lastIdx, _) = lastLogIndexAndTerm()
        val peerMatch = matchIndex[targetNodeId] ?: 0L
        val isNonVoter = clusterConfig.isNonVoter(targetNodeId)
        val lag = (lastIdx - peerMatch).coerceAtLeast(0L)
        val caughtUp = isNonVoter && (
            lastIdx == 0L ||
                (peerMatch >= commitIndex && lag <= timingConfig.learnerCatchUpMaxLagEntries)
            )
        return LearnerCatchUpStatus(
            nodeId = targetNodeId,
            isNonVoter = isNonVoter,
            matchIndex = peerMatch,
            leaderLastLogIndex = lastIdx,
            leaderCommitIndex = commitIndex,
            caughtUp = caughtUp
        )
    }

    fun isLearnerCaughtUp(targetNodeId: RaftNodeId): Boolean =
        learnerCatchUpStatus(targetNodeId).caughtUp

    private fun recoverFromStorage() {
        val hardState = storage.loadHardState()
        snapshotMetadata = storage.loadSnapshotMetadata()
        currentTerm = hardState.currentTerm
        votedFor = hardState.votedFor
        role = RaftRole.FOLLOWER
        leaderId = null
        lastLeaderContactMs = Long.MIN_VALUE
        preVotesReceived.clear()
        votesReceived.clear()
        lastQuorumContactMs.clear()
        clearLeadershipTransferState()

        val (lastIdx, _) = lastLogIndexAndTerm()
        commitIndex = minOf(
            maxOf(hardState.durableCommitIndex, snapshotMetadata.lastIncludedIndex),
            lastIdx
        )
        recomputeClusterConfigFromStorage()
        lastApplied = snapshotMetadata.lastIncludedIndex
        applyCommittedEntries()
        resetElectionDeadline()
    }

    private fun recomputeClusterConfigFromStorage() {
        val baseConfig = ClusterConfigCodec.decodeCanonicalStringOrNull(snapshotMetadata.configurationPlaceholder)
            ?: initialClusterConfig
        var activeConfig = baseConfig
        var latestIdx = snapshotMetadata.lastIncludedIndex
        var committedCfg = baseConfig
        var committedIdx = snapshotMetadata.lastIncludedIndex

        val (lastIdx, _) = lastLogIndexAndTerm()
        val scanStart = snapshotMetadata.lastIncludedIndex + 1L
        if (scanStart <= lastIdx) {
            val entries = storage.loadLogRange(scanStart, lastIdx)
            for (entry in entries) {
                if (entry.type == RaftLogEntryType.CONFIGURATION) {
                    val decoded = ClusterConfigCodec.decodeFromEnvelope(entry.envelope)
                    activeConfig = decoded
                    latestIdx = entry.index
                    if (entry.index <= commitIndex) {
                        committedCfg = decoded
                        committedIdx = entry.index
                    }
                }
            }
        }

        clusterConfig = activeConfig
        latestConfigLogIndex = latestIdx
        committedClusterConfig = committedCfg
        committedConfigLogIndex = committedIdx

        if (!clusterConfig.isVoter(nodeId) && (role == RaftRole.CANDIDATE || role == RaftRole.PRE_CANDIDATE)) {
            role = RaftRole.FOLLOWER
            votesReceived.clear()
            preVotesReceived.clear()
        }
    }

    /**
     * ارزیابی تایمرهای منطقی گره در زمان فعلی [clock].
     */
    fun tick() {
        val now = clock.nowMs()
        when (role) {
            RaftRole.LEADER -> {
                if (clusterConfig.isVoter(nodeId)) {
                    lastQuorumContactMs[nodeId] = now
                }
                if (timingConfig.enableCheckQuorum) {
                    val activeVoterCount = clusterConfig.voters.count { voter ->
                        val lastContact = lastQuorumContactMs[voter] ?: Long.MIN_VALUE
                        lastContact != Long.MIN_VALUE && (now - lastContact) < timingConfig.minElectionTimeoutMs
                    }
                    if (!clusterConfig.hasQuorum(activeVoterCount)) {
                        stepDownForLostQuorum()
                        return
                    }
                }
                val transferTarget = leadershipTransferTarget
                if (transferTarget != null && now >= leadershipTransferDeadlineMs) {
                    abortLeadershipTransfer()
                }
                if (now >= nextHeartbeatDeadlineMs) {
                    broadcastAppendEntries()
                    val activeTransferTarget = leadershipTransferTarget
                    if (activeTransferTarget != null && isPeerCaughtUpForTransfer(activeTransferTarget)) {
                        sendTimeoutNow(activeTransferTarget)
                    }
                    nextHeartbeatDeadlineMs = now + timingConfig.heartbeatIntervalMs
                }
            }
            RaftRole.FOLLOWER, RaftRole.PRE_CANDIDATE, RaftRole.CANDIDATE -> {
                // صرف متصل بودن مجوز کاندیداتوری نیست؛ فقط اعضای واجد رأی می‌توانند انتخابات شروع کنند.
                if (clusterConfig.isVoter(nodeId) && now >= electionDeadlineMs) {
                    if (timingConfig.enablePreVote && role != RaftRole.CANDIDATE) {
                        startPreVote()
                    } else {
                        startElection(isLeadershipTransfer = false)
                    }
                }
            }
        }
    }

    /**
     * پیشنهاد یک فرمان کاربردی جدید با [actionId] یکتا.
     */
    fun proposeCommand(
        actionId: ActionId,
        envelope: VersionedPayloadEnvelope
    ): ProposalResult {
        if (!clusterConfig.isVoter(nodeId)) {
            return ProposalResult.NotVotingMember
        }
        if (role != RaftRole.LEADER) {
            return ProposalResult.NotLeader(leaderId)
        }
        val activeTransferTarget = leadershipTransferTarget
        if (activeTransferTarget != null) {
            return ProposalResult.LeadershipTransferInProgress(activeTransferTarget)
        }

        val existingIndex = findExistingActionIndex(actionId)
        if (existingIndex != null) {
            return ProposalResult.DuplicateActionId(
                actionId = actionId,
                existingIndex = existingIndex,
                alreadyApplied = stateMachine.isActionApplied(actionId)
            )
        }

        val (lastIdx, _) = lastLogIndexAndTerm()
        val entry = RaftLogEntry(
            index = lastIdx + 1L,
            term = currentTerm,
            type = RaftLogEntryType.COMMAND,
            actionId = actionId,
            envelope = envelope
        )
        storage.appendEntries(listOf(entry))
        matchIndex[nodeId] = entry.index
        nextIndex[nodeId] = entry.index + 1L

        advanceLeaderCommitIndex()
        if (role == RaftRole.LEADER) {
            broadcastAppendEntries()
            nextHeartbeatDeadlineMs = clock.nowMs() + timingConfig.heartbeatIntervalMs
        }

        return ProposalResult.Accepted(
            index = entry.index,
            term = entry.term,
            actionId = actionId
        )
    }

    /**
     * پیشنهاد یک تغییر عضویت تک‌سروری (§4.1–4.2 Ongaro).
     */
    fun proposeMembershipChange(
        change: MembershipChange,
        actionId: ActionId? = null,
        requireLearnerCatchUp: Boolean = true
    ): MembershipChangeResult {
        if (role != RaftRole.LEADER) {
            return MembershipChangeResult.NotLeader(leaderId)
        }
        if (!clusterConfig.isVoter(nodeId)) {
            return MembershipChangeResult.NotVotingMember
        }
        val activeTransferTarget = leadershipTransferTarget
        if (activeTransferTarget != null) {
            return MembershipChangeResult.LeadershipTransferInProgress(activeTransferTarget)
        }
        if (!noOpCommittedInCurrentTerm) {
            return MembershipChangeResult.CurrentTermNotCommitted
        }
        if (hasUncommittedConfigChange()) {
            return MembershipChangeResult.ConcurrentChangeInProgress(latestConfigLogIndex)
        }
        if (actionId != null) {
            val existingIndex = findExistingActionIndex(actionId)
            if (existingIndex != null) {
                return MembershipChangeResult.DuplicateActionId(actionId, existingIndex)
            }
        }

        val targetConfig = when (change) {
            is MembershipChange.AddNonVoter -> {
                if (clusterConfig.isMember(change.targetNodeId)) {
                    return MembershipChangeResult.InvalidChange(
                        "Node ${change.targetNodeId.value} is already a member of the cluster"
                    )
                }
                if (clusterConfig.allNodes.size >= timingConfig.maxClusterSize) {
                    return MembershipChangeResult.InvalidChange(
                        "Cluster capacity limit (${timingConfig.maxClusterSize}) reached"
                    )
                }
                clusterConfig.withAddedNonVoter(change.targetNodeId)
            }
            is MembershipChange.PromoteToVoter -> {
                if (!clusterConfig.isNonVoter(change.targetNodeId)) {
                    return MembershipChangeResult.InvalidChange(
                        "Node ${change.targetNodeId.value} is not a non-voting learner"
                    )
                }
                if (requireLearnerCatchUp) {
                    val status = learnerCatchUpStatus(change.targetNodeId)
                    if (!status.caughtUp) {
                        return MembershipChangeResult.LearnerNotCaughtUp(
                            nodeId = change.targetNodeId,
                            learnerMatchIndex = status.matchIndex,
                            leaderLastLogIndex = status.leaderLastLogIndex,
                            maxAllowedLag = timingConfig.learnerCatchUpMaxLagEntries
                        )
                    }
                }
                clusterConfig.withPromotedToVoter(change.targetNodeId)
            }
            is MembershipChange.AddVoter -> {
                if (clusterConfig.isVoter(change.targetNodeId)) {
                    return MembershipChangeResult.InvalidChange(
                        "Node ${change.targetNodeId.value} is already a voter"
                    )
                }
                if (!clusterConfig.isMember(change.targetNodeId) &&
                    clusterConfig.allNodes.size >= timingConfig.maxClusterSize
                ) {
                    return MembershipChangeResult.InvalidChange(
                        "Cluster capacity limit (${timingConfig.maxClusterSize}) reached"
                    )
                }
                clusterConfig.withAddedVoter(change.targetNodeId)
            }
            is MembershipChange.DemoteToNonVoter -> {
                if (!clusterConfig.isVoter(change.targetNodeId)) {
                    return MembershipChangeResult.InvalidChange(
                        "Node ${change.targetNodeId.value} is not a voter"
                    )
                }
                if (clusterConfig.voters.size <= 1) {
                    return MembershipChangeResult.InvalidChange(
                        "Cannot demote the last remaining voter (${change.targetNodeId.value})"
                    )
                }
                clusterConfig.withDemotedToNonVoter(change.targetNodeId)
            }
            is MembershipChange.RemoveServer -> {
                if (!clusterConfig.isMember(change.targetNodeId)) {
                    return MembershipChangeResult.InvalidChange(
                        "Node ${change.targetNodeId.value} is not a cluster member"
                    )
                }
                if (clusterConfig.isVoter(change.targetNodeId) && clusterConfig.voters.size <= 1) {
                    return MembershipChangeResult.InvalidChange(
                        "Cannot remove the last remaining voter (${change.targetNodeId.value})"
                    )
                }
                clusterConfig.withRemovedServer(change.targetNodeId)
            }
        }

        val voterDelta = clusterConfig.voterSymmetricDifferenceCount(targetConfig)
        check(voterDelta <= 1) {
            "Single-server §4.1 invariant violated: voter delta=$voterDelta"
        }

        val oldConfig = clusterConfig
        val (lastIdx, _) = lastLogIndexAndTerm()
        val entry = RaftLogEntry(
            index = lastIdx + 1L,
            term = currentTerm,
            type = RaftLogEntryType.CONFIGURATION,
            actionId = actionId,
            envelope = ClusterConfigCodec.encodeToEnvelope(targetConfig)
        )
        storage.appendEntries(listOf(entry))

        // فعال‌سازی فوری پیکربندی جدید بلافاصله پس از پایدارسازی مدخل در لاگ (§4.1)
        clusterConfig = targetConfig
        latestConfigLogIndex = entry.index

        val now = clock.nowMs()
        for (addedPeer in targetConfig.allNodes - oldConfig.allNodes) {
            nextIndex[addedPeer] = 1L
            matchIndex[addedPeer] = 0L
            if (targetConfig.isVoter(addedPeer)) {
                lastQuorumContactMs[addedPeer] = now
            }
        }
        for (promotedVoter in targetConfig.voters - oldConfig.voters) {
            lastQuorumContactMs[promotedVoter] = now
        }
        for (removedPeer in oldConfig.allNodes - targetConfig.allNodes) {
            if (removedPeer != nodeId) {
                nextIndex.remove(removedPeer)
                matchIndex.remove(removedPeer)
                lastQuorumContactMs.remove(removedPeer)
            }
        }

        matchIndex[nodeId] = entry.index
        nextIndex[nodeId] = entry.index + 1L

        advanceLeaderCommitIndex()
        if (role == RaftRole.LEADER) {
            broadcastAppendEntries()
            nextHeartbeatDeadlineMs = now + timingConfig.heartbeatIntervalMs
        }

        return MembershipChangeResult.Accepted(
            index = entry.index,
            term = entry.term,
            targetConfig = targetConfig
        )
    }

    /**
     * آغاز انتقال رهبری (§3.10 Ongaro) به رأی‌دهنده هدف [targetId].
     */
    fun transferLeadership(targetId: RaftNodeId): LeadershipTransferResult {
        if (role != RaftRole.LEADER) {
            return LeadershipTransferResult.NotLeader(leaderId)
        }
        if (targetId == nodeId) {
            return LeadershipTransferResult.TargetIsSelf
        }
        if (!clusterConfig.isVoter(targetId)) {
            return LeadershipTransferResult.TargetNotVoter(targetId)
        }
        val existingTarget = leadershipTransferTarget
        if (existingTarget != null) {
            return LeadershipTransferResult.AlreadyInProgress(existingTarget)
        }
        if (hasUncommittedConfigChange()) {
            return LeadershipTransferResult.MembershipChangeInProgress(latestConfigLogIndex)
        }

        val deadline = clock.nowMs() + timingConfig.leadershipTransferTimeoutMs
        leadershipTransferTarget = targetId
        leadershipTransferDeadlineMs = deadline

        if (isPeerCaughtUpForTransfer(targetId)) {
            sendTimeoutNow(targetId)
        } else {
            // همگام‌سازی سریع لاگ هدف پیش از ارسال TimeoutNow
            sendAppendEntriesTo(targetId)
        }

        return LeadershipTransferResult.Started(
            targetId = targetId,
            deadlineMs = deadline
        )
    }

    fun abortLeadershipTransfer() {
        clearLeadershipTransferState()
    }

    /**
     * ثبت فراداده اسنپ‌شات با رعایت قید ممنوعیت اسنپ‌شات وضعیت تعهدنشده یا اعمال‌نشده.
     * در صورت خالی بودن [configurationPlaceholder]، پیکربندی متعهدشده فعلی با کدگذاری قطعی ثبت می‌شود.
     */
    fun recordSnapshotMetadata(
        lastIncludedIndex: Long,
        configurationPlaceholder: String = ""
    ): RaftSnapshotMetadata {
        require(lastIncludedIndex >= snapshotMetadata.lastIncludedIndex) {
            "Snapshot index cannot move backwards ($lastIncludedIndex < ${snapshotMetadata.lastIncludedIndex})"
        }
        require(lastIncludedIndex <= commitIndex) {
            "Cannot snapshot uncommitted index $lastIncludedIndex (commitIndex=$commitIndex)"
        }
        require(lastIncludedIndex <= lastApplied) {
            "Cannot snapshot unapplied index $lastIncludedIndex (lastApplied=$lastApplied)"
        }
        val term = if (lastIncludedIndex == 0L) {
            0L
        } else {
            termAt(lastIncludedIndex)
                ?: error("Missing log term at committed/applied index $lastIncludedIndex")
        }
        val effectiveConfigString = configurationPlaceholder.ifEmpty {
            ClusterConfigCodec.encodeCanonicalString(committedClusterConfig)
        }
        val updated = RaftSnapshotMetadata(
            lastIncludedIndex = lastIncludedIndex,
            lastIncludedTerm = term,
            configurationPlaceholder = effectiveConfigString
        )
        storage.saveSnapshotMetadata(updated)
        snapshotMetadata = updated
        return updated
    }

    /**
     * دریافت و پردازش یک پیام RPC از همتای [from].
     */
    fun onMessage(from: RaftNodeId, message: RaftMessage) {
        when (message) {
            is RaftMessage.PreVoteRequest -> handlePreVoteRequest(from, message)
            is RaftMessage.PreVoteResponse -> handlePreVoteResponse(from, message)
            is RaftMessage.RequestVoteRequest -> handleRequestVoteRequest(from, message)
            is RaftMessage.RequestVoteResponse -> handleRequestVoteResponse(from, message)
            is RaftMessage.AppendEntriesRequest -> handleAppendEntriesRequest(from, message)
            is RaftMessage.AppendEntriesResponse -> handleAppendEntriesResponse(from, message)
            is RaftMessage.TimeoutNowRequest -> handleTimeoutNowRequest(from, message)
            is RaftMessage.TimeoutNowResponse -> handleTimeoutNowResponse(from, message)
            is RaftMessage.InstallSnapshotRequest -> handleInstallSnapshotRequest(from, message)
            is RaftMessage.InstallSnapshotResponse -> handleInstallSnapshotResponse(from, message)
        }
    }

    /**
     * فاز پیش‌رأی (§9.6 Ongaro): بدون افزایش currentTerm و بدون تغییر votedFor،
     * بررسی می‌کند آیا کاندیدا شانس کسب اکثریت دارد یا خیر تا گره جداشده هنگام بازگشت
     * رهبر سالم خوشه را مختل نکند.
     */
    private fun startPreVote() {
        check(clusterConfig.isVoter(nodeId)) { "Non-voting node ${nodeId.value} cannot start PreVote" }

        role = RaftRole.PRE_CANDIDATE
        leaderId = null
        preVotesReceived.clear()
        preVotesReceived.add(nodeId)
        resetElectionDeadline()

        if (clusterConfig.hasQuorum(preVotesReceived.size)) {
            startElection(isLeadershipTransfer = false)
            return
        }

        val (lastIdx, lastTerm) = lastLogIndexAndTerm()
        val request = RaftMessage.PreVoteRequest(
            term = currentTerm + 1L,
            candidateId = nodeId,
            lastLogIndex = lastIdx,
            lastLogTerm = lastTerm
        )
        for (peer in clusterConfig.voters) {
            if (peer != nodeId) {
                transport.send(from = nodeId, to = peer, message = request)
            }
        }
    }

    private fun handlePreVoteRequest(
        from: RaftNodeId,
        request: RaftMessage.PreVoteRequest
    ) {
        // PreVote هرگز currentTerm یا votedFor گیرنده را تغییر نمی‌دهد و باعث عقب‌نشینی رهبر سالم نمی‌شود.
        val hasActiveLeader = hasActiveLeaderContact()
        val votersValid = clusterConfig.isVoter(nodeId) && clusterConfig.isVoter(request.candidateId)
        val (myLastIndex, myLastTerm) = lastLogIndexAndTerm()
        val candidateLogUpToDate = (request.lastLogTerm > myLastTerm) ||
            (request.lastLogTerm == myLastTerm && request.lastLogIndex >= myLastIndex)

        val grant = !hasActiveLeader &&
            votersValid &&
            request.term > currentTerm &&
            candidateLogUpToDate

        transport.send(
            from = nodeId,
            to = from,
            message = RaftMessage.PreVoteResponse(
                term = currentTerm,
                voterId = nodeId,
                voteGranted = grant
            )
        )
    }

    private fun handlePreVoteResponse(
        from: RaftNodeId,
        response: RaftMessage.PreVoteResponse
    ) {
        if (response.term > currentTerm) {
            stepDownToFollower(newTerm = response.term, newLeaderId = null)
            return
        }
        if (role != RaftRole.PRE_CANDIDATE) {
            return
        }
        if (!clusterConfig.isVoter(from) || from != response.voterId) {
            return
        }
        if (response.voteGranted) {
            preVotesReceived.add(response.voterId)
            if (clusterConfig.hasQuorum(preVotesReceived.size)) {
                startElection(isLeadershipTransfer = false)
            }
        }
    }

    private fun startElection(isLeadershipTransfer: Boolean) {
        check(clusterConfig.isVoter(nodeId)) { "Non-voting node ${nodeId.value} cannot start an election" }

        currentTerm += 1L
        role = RaftRole.CANDIDATE
        votedFor = nodeId
        leaderId = null
        noOpEntryIndexInCurrentTerm = null
        noOpCommittedInCurrentTerm = false
        clearLeadershipTransferState()
        preVotesReceived.clear()
        votesReceived.clear()
        votesReceived.add(nodeId)

        // ترتیب حیاتی پایداری: ذخیره currentTerm و votedFor پیش از ارسال هرگونه RequestVote
        persistHardState()
        resetElectionDeadline()

        if (clusterConfig.hasQuorum(votesReceived.size)) {
            becomeLeader()
            return
        }

        val (lastIdx, lastTerm) = lastLogIndexAndTerm()
        val request = RaftMessage.RequestVoteRequest(
            term = currentTerm,
            candidateId = nodeId,
            lastLogIndex = lastIdx,
            lastLogTerm = lastTerm,
            isLeadershipTransfer = isLeadershipTransfer
        )
        for (peer in clusterConfig.voters) {
            if (peer != nodeId) {
                transport.send(from = nodeId, to = peer, message = request)
            }
        }
    }

    private fun becomeLeader() {
        check(clusterConfig.isVoter(nodeId)) { "Non-voting node ${nodeId.value} cannot become leader" }

        role = RaftRole.LEADER
        leaderId = nodeId
        noOpCommittedInCurrentTerm = false
        clearLeadershipTransferState()

        val (lastIdxBeforeNoOp, _) = lastLogIndexAndTerm()
        val noOpEntry = RaftLogEntry(
            index = lastIdxBeforeNoOp + 1L,
            term = currentTerm,
            type = RaftLogEntryType.NO_OP,
            actionId = null,
            envelope = VersionedPayloadEnvelope.noOp()
        )
        // ثبت و پایدارسازی NO_OP دوره جاری در ابتدای رهبری (مطابق §5.4.2 و پیش‌شرط §4.1)
        storage.appendEntries(listOf(noOpEntry))
        noOpEntryIndexInCurrentTerm = noOpEntry.index

        nextIndex.clear()
        matchIndex.clear()
        for (peer in clusterConfig.allNodes) {
            if (peer == nodeId) {
                matchIndex[peer] = noOpEntry.index
                nextIndex[peer] = noOpEntry.index + 1L
            } else {
                nextIndex[peer] = noOpEntry.index + 1L
                matchIndex[peer] = 0L
            }
        }

        val now = clock.nowMs()
        lastQuorumContactMs.clear()
        for (voter in clusterConfig.voters) {
            lastQuorumContactMs[voter] = now
        }

        advanceLeaderCommitIndex()
        if (role == RaftRole.LEADER) {
            broadcastAppendEntries()
            nextHeartbeatDeadlineMs = now + timingConfig.heartbeatIntervalMs
        }
    }

    private fun handleTimeoutNowRequest(
        from: RaftNodeId,
        request: RaftMessage.TimeoutNowRequest
    ) {
        if (request.term < currentTerm) {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.TimeoutNowResponse(
                    term = currentTerm,
                    targetId = nodeId,
                    accepted = false,
                    reason = "STALE_TERM"
                )
            )
            return
        }
        if (!clusterConfig.isVoter(nodeId) || !clusterConfig.isVoter(request.leaderId)) {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.TimeoutNowResponse(
                    term = currentTerm,
                    targetId = nodeId,
                    accepted = false,
                    reason = "NOT_VOTER"
                )
            )
            return
        }
        if (request.term > currentTerm) {
            stepDownToFollower(newTerm = request.term, newLeaderId = request.leaderId)
        }
        if (role == RaftRole.LEADER) {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.TimeoutNowResponse(
                    term = currentTerm,
                    targetId = nodeId,
                    accepted = false,
                    reason = "ALREADY_LEADER"
                )
            )
            return
        }

        transport.send(
            from = nodeId,
            to = from,
            message = RaftMessage.TimeoutNowResponse(
                term = currentTerm,
                targetId = nodeId,
                accepted = true
            )
        )
        // آغاز فوری انتخابات با دور زدن PreVote صرفاً به درخواست TimeoutNow رهبر فعال (§3.10)
        startElection(isLeadershipTransfer = true)
    }

    private fun handleTimeoutNowResponse(
        from: RaftNodeId,
        response: RaftMessage.TimeoutNowResponse
    ) {
        if (response.term > currentTerm) {
            stepDownToFollower(newTerm = response.term, newLeaderId = null)
            return
        }
        if (role == RaftRole.LEADER && from == leadershipTransferTarget && !response.accepted) {
            abortLeadershipTransfer()
        }
    }

    private fun handleRequestVoteRequest(
        from: RaftNodeId,
        request: RaftMessage.RequestVoteRequest
    ) {
        // محافظت §4.2.3 در برابر گره حذف‌شده/مزاحم هنگام تماس فعال با رهبر
        // (در انتقال رهبری صریح با TimeoutNow، این گارد به‌صورت کنترل‌شده دور زده می‌شود)
        if (timingConfig.enablePreVote && !request.isLeadershipTransfer && hasActiveLeaderContact()) {
            return
        }

        // حتی در حالت isLeadershipTransfer = true، گیرنده و کاندیدا باید رأی‌دهنده فعال در پیکربندی
        // فعلی باشند؛ گره حذف‌شده یا غیررأی‌دهنده هرگز نباید دوره را بالا ببرد یا رهبر سالم را برکنار کند (§4.2.3).
        if (!clusterConfig.isVoter(nodeId) || !clusterConfig.isVoter(request.candidateId)) {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.RequestVoteResponse(
                    term = currentTerm,
                    voterId = nodeId,
                    voteGranted = false
                )
            )
            return
        }

        if (request.term < currentTerm) {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.RequestVoteResponse(
                    term = currentTerm,
                    voterId = nodeId,
                    voteGranted = false
                )
            )
            return
        }

        if (request.term > currentTerm) {
            stepDownToFollower(newTerm = request.term, newLeaderId = null)
        }

        val (myLastIndex, myLastTerm) = lastLogIndexAndTerm()
        val candidateLogUpToDate = (request.lastLogTerm > myLastTerm) ||
            (request.lastLogTerm == myLastTerm && request.lastLogIndex >= myLastIndex)

        val canGrantVote = (votedFor == null || votedFor == request.candidateId) && candidateLogUpToDate

        if (canGrantVote) {
            val voteChanged = votedFor != request.candidateId
            votedFor = request.candidateId
            if (voteChanged) {
                // ترتیب حیاتی #1: پایدارسازی رأی پیش از ارسال پاسخ مثبت
                persistHardState()
            }
            resetElectionDeadline()
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.RequestVoteResponse(
                    term = currentTerm,
                    voterId = nodeId,
                    voteGranted = true
                )
            )
        } else {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.RequestVoteResponse(
                    term = currentTerm,
                    voterId = nodeId,
                    voteGranted = false
                )
            )
        }
    }

    private fun handleRequestVoteResponse(
        from: RaftNodeId,
        response: RaftMessage.RequestVoteResponse
    ) {
        if (response.term > currentTerm) {
            stepDownToFollower(newTerm = response.term, newLeaderId = null)
            return
        }
        if (role != RaftRole.CANDIDATE || response.term != currentTerm) {
            return
        }
        if (!clusterConfig.isVoter(from) || from != response.voterId) {
            return
        }
        if (response.voteGranted) {
            votesReceived.add(response.voterId)
            if (clusterConfig.hasQuorum(votesReceived.size)) {
                becomeLeader()
            }
        }
    }

    private fun handleAppendEntriesRequest(
        from: RaftNodeId,
        request: RaftMessage.AppendEntriesRequest
    ) {
        if (request.term < currentTerm) {
            transport.send(
                from = nodeId,
                to = from,
                message = RaftMessage.AppendEntriesResponse(
                    term = currentTerm,
                    followerId = nodeId,
                    success = false,
                    matchIndex = 0L
                )
            )
            return
        }

        if (request.term > currentTerm) {
            stepDownToFollower(newTerm = request.term, newLeaderId = request.leaderId)
        } else {
            if (role == RaftRole.CANDIDATE || role == RaftRole.PRE_CANDIDATE) {
                role = RaftRole.FOLLOWER
                votesReceived.clear()
                preVotesReceived.clear()
            }
            leaderId = request.leaderId
        }

        // ضربان قلب یا AppendEntries معتبر رهبر، انتخابات غیرضروری را متوقف و تماس رهبر را ثبت می‌کند
        lastLeaderContactMs = clock.nowMs()
        resetElectionDeadline()

        val (myLastIndex, _) = lastLogIndexAndTerm()

        // بررسی سازگاری prevLogIndex و prevLogTerm (§5.3)
        if (request.prevLogIndex > 0L) {
            if (request.prevLogIndex < snapshotMetadata.lastIncludedIndex) {
                val match = minOf(
                    myLastIndex,
                    request.entries.lastOrNull()?.index ?: request.prevLogIndex
                )
                transport.send(
                    from = nodeId,
                    to = from,
                    message = RaftMessage.AppendEntriesResponse(
                        term = currentTerm,
                        followerId = nodeId,
                        success = true,
                        matchIndex = match
                    )
                )
                return
            }

            val localPrevTerm = termAt(request.prevLogIndex)
            if (localPrevTerm == null) {
                transport.send(
                    from = nodeId,
                    to = from,
                    message = RaftMessage.AppendEntriesResponse(
                        term = currentTerm,
                        followerId = nodeId,
                        success = false,
                        matchIndex = 0L,
                        conflictTerm = null,
                        conflictIndex = myLastIndex + 1L
                    )
                )
                return
            }

            if (localPrevTerm != request.prevLogTerm) {
                val firstIndexOfConflictTerm = findFirstIndexOfTerm(localPrevTerm)
                transport.send(
                    from = nodeId,
                    to = from,
                    message = RaftMessage.AppendEntriesResponse(
                        term = currentTerm,
                        followerId = nodeId,
                        success = false,
                        matchIndex = 0L,
                        conflictTerm = localPrevTerm,
                        conflictIndex = firstIndexOfConflictTerm
                    )
                )
                return
            }
        }

        // تشخیص تعارض و افزودن/جایگزینی پایدار بدون بریدن پیشوند منطبق (مقاوم در برابر پیام تکراری/نامرتب)
        if (request.entries.isNotEmpty()) {
            var firstMismatchOffset: Int? = null
            var hasConflict = false

            for (i in request.entries.indices) {
                val incoming = request.entries[i]
                if (incoming.index <= snapshotMetadata.lastIncludedIndex) continue
                val existing = storage.loadEntry(incoming.index)
                if (existing == null) {
                    firstMismatchOffset = i
                    hasConflict = false
                    break
                }
                if (existing.term != incoming.term) {
                    check(incoming.index > commitIndex) {
                        "Protocol violation: attempted to overwrite committed entry at index ${incoming.index} (commitIndex=$commitIndex)"
                    }
                    firstMismatchOffset = i
                    hasConflict = true
                    break
                }
            }

            if (firstMismatchOffset != null) {
                val entriesToPersist = request.entries.subList(firstMismatchOffset, request.entries.size)
                // ترتیب حیاتی #2: پایدارسازی مدخل‌ها پیش از ارسال AppendEntriesResponse(success=true)
                if (hasConflict) {
                    storage.replaceSuffix(
                        fromIndexInclusive = entriesToPersist.first().index,
                        entries = entriesToPersist
                    )
                    // بازمحاسبه پیکربندی برای بازگشت قطعی در صورت حذف مدخل CONFIGURATION تعهدنشده (§4.1)
                    recomputeClusterConfigFromStorage()
                } else {
                    storage.appendEntries(entriesToPersist)
                    if (entriesToPersist.any { it.type == RaftLogEntryType.CONFIGURATION }) {
                        // فعال‌سازی فوری پیکربندی جدید بلافاصله پس از افزودن به لاگ (§4.1)
                        recomputeClusterConfigFromStorage()
                    }
                }
            }
        }

        val (updatedLastIndex, _) = lastLogIndexAndTerm()
        val lastNewEntryIndex = request.entries.lastOrNull()?.index ?: request.prevLogIndex

        // پیشروی commitIndex پیرو (قانون ۵ شکل ۲ مقاله Raft)
        if (request.leaderCommit > commitIndex) {
            val targetCommit = minOf(request.leaderCommit, minOf(lastNewEntryIndex, updatedLastIndex))
            if (targetCommit > commitIndex) {
                advanceCommitIndexDurably(targetCommit)
            }
        }

        transport.send(
            from = nodeId,
            to = from,
            message = RaftMessage.AppendEntriesResponse(
                term = currentTerm,
                followerId = nodeId,
                success = true,
                matchIndex = minOf(lastNewEntryIndex, updatedLastIndex)
            )
        )
    }

    private fun handleAppendEntriesResponse(
        from: RaftNodeId,
        response: RaftMessage.AppendEntriesResponse
    ) {
        if (response.term > currentTerm) {
            stepDownToFollower(newTerm = response.term, newLeaderId = null)
            return
        }
        if (role != RaftRole.LEADER || response.term != currentTerm) {
            return
        }
        if (from != response.followerId || !clusterConfig.isMember(from)) {
            return
        }

        if (clusterConfig.isVoter(from)) {
            lastQuorumContactMs[from] = clock.nowMs()
        }

        if (response.success) {
            val prevMatch = matchIndex[from] ?: 0L
            val newMatch = maxOf(prevMatch, response.matchIndex)
            matchIndex[from] = newMatch
            nextIndex[from] = maxOf(nextIndex[from] ?: 1L, newMatch + 1L)
            advanceLeaderCommitIndex()
            if (role != RaftRole.LEADER) {
                return
            }

            val transferTarget = leadershipTransferTarget
            if (transferTarget == from) {
                if (isPeerCaughtUpForTransfer(from)) {
                    sendTimeoutNow(from)
                } else {
                    // تسریع همگام‌سازی هدف انتقال بدون صبر تا ضربان قلب بعدی
                    sendAppendEntriesTo(from)
                }
            } else if (newMatch < lastLogIndexAndTerm().first) {
                // همگام‌سازی سریع برای پیروان یا غیررأی‌دهندگان جامانده در صورت تکه‌بندی ارسال
                sendAppendEntriesTo(from)
            }
        } else {
            val currentNext = nextIndex[from] ?: 1L
            val newNext = computeBacktrackNextIndex(
                currentNext = currentNext,
                conflictTerm = response.conflictTerm,
                conflictIndex = response.conflictIndex
            )
            nextIndex[from] = newNext
            sendAppendEntriesTo(from)
        }
    }

    private fun handleInstallSnapshotRequest(
        from: RaftNodeId,
        request: RaftMessage.InstallSnapshotRequest
    ) {
        if (request.term > currentTerm) {
            stepDownToFollower(newTerm = request.term, newLeaderId = request.leaderId)
        }
        if (request.term == currentTerm) {
            leaderId = request.leaderId
            lastLeaderContactMs = clock.nowMs()
            resetElectionDeadline()
        }
        // مرز صریح معوق: نصب کامل اسنپ‌شات در فازهای بعدی پیاده‌سازی می‌شود
        transport.send(
            from = nodeId,
            to = from,
            message = RaftMessage.InstallSnapshotResponse(
                term = currentTerm,
                followerId = nodeId,
                accepted = false,
                unsupportedReason = INSTALL_SNAPSHOT_DEFERRED_REASON
            )
        )
    }

    private fun handleInstallSnapshotResponse(
        from: RaftNodeId,
        response: RaftMessage.InstallSnapshotResponse
    ) {
        if (response.term > currentTerm) {
            stepDownToFollower(newTerm = response.term, newLeaderId = null)
            return
        }
        if (role == RaftRole.LEADER && response.term == currentTerm && clusterConfig.isVoter(from)) {
            lastQuorumContactMs[from] = clock.nowMs()
        }
    }

    private fun broadcastAppendEntries() {
        for (peer in clusterConfig.allNodes) {
            if (peer != nodeId) {
                sendAppendEntriesTo(peer)
            }
        }
    }

    private fun sendTimeoutNow(targetId: RaftNodeId) {
        transport.send(
            from = nodeId,
            to = targetId,
            message = RaftMessage.TimeoutNowRequest(
                term = currentTerm,
                leaderId = nodeId
            )
        )
    }

    private fun sendAppendEntriesTo(peer: RaftNodeId) {
        val (lastIdx, _) = lastLogIndexAndTerm()
        val peerNext = (nextIndex[peer] ?: (lastIdx + 1L)).coerceAtLeast(1L)

        if (peerNext <= snapshotMetadata.lastIncludedIndex) {
            transport.send(
                from = nodeId,
                to = peer,
                message = RaftMessage.InstallSnapshotRequest(
                    term = currentTerm,
                    leaderId = nodeId,
                    metadata = snapshotMetadata,
                    offset = 0L,
                    data = ByteArray(0),
                    done = true
                )
            )
            return
        }

        val prevLogIndex = peerNext - 1L
        val prevLogTerm = if (prevLogIndex == 0L) 0L else (termAt(prevLogIndex) ?: 0L)
        val entries = if (peerNext <= lastIdx) {
            val endIndex = minOf(lastIdx, peerNext + timingConfig.maxEntriesPerAppend.toLong() - 1L)
            storage.loadLogRange(peerNext, endIndex)
        } else {
            emptyList()
        }

        transport.send(
            from = nodeId,
            to = peer,
            message = RaftMessage.AppendEntriesRequest(
                term = currentTerm,
                leaderId = nodeId,
                prevLogIndex = prevLogIndex,
                prevLogTerm = prevLogTerm,
                entries = entries,
                leaderCommit = commitIndex
            )
        )
    }

    /**
     * پیشروی commitIndex رهبر مطابق §5.4.2 و خروج ایمن رهبر حذف‌شده مطابق §4.2.2:
     * هرگز مدخل دوره قبلی را صرفاً به‌دلیل تکرار روی اکثریت تعهد نمی‌کند؛
     * فقط زمانی commitIndex تا N پیش می‌رود که entry(N).term == currentTerm و N روی اکثریت رأی‌دهندگان فعلی تکرار شده باشد.
     */
    private fun advanceLeaderCommitIndex() {
        if (role != RaftRole.LEADER) return
        val (lastIdx, _) = lastLogIndexAndTerm()

        var targetCommit = commitIndex
        for (candidateIndex in lastIdx downTo (commitIndex + 1L)) {
            val entryTerm = termAt(candidateIndex) ?: continue
            if (entryTerm != currentTerm) {
                continue
            }
            val replicatedVoterCount = clusterConfig.voters.count { voter ->
                (matchIndex[voter] ?: 0L) >= candidateIndex
            }
            if (clusterConfig.hasQuorum(replicatedVoterCount)) {
                targetCommit = candidateIndex
                break
            }
        }

        if (targetCommit > commitIndex) {
            advanceCommitIndexDurably(targetCommit)
            val noOpIndex = noOpEntryIndexInCurrentTerm
            if (noOpIndex != null && commitIndex >= noOpIndex) {
                noOpCommittedInCurrentTerm = true
            }

            // §4.2.2: اگر پیکربندی تعهدشده خود رهبر را از رأی‌دهندگان حذف کرده است،
            // رهبر یک اعلان پایانی به پیروان می‌فرستد و تمیز به FOLLOWER عقب‌نشینی می‌کند.
            if (!clusterConfig.isVoter(nodeId) && commitIndex >= latestConfigLogIndex) {
                broadcastAppendEntries()
                stepDownAfterRemoval()
            }
        }
    }

    /**
     * ترتیب حیاتی #3: ذخیره پایدار durableCommitIndex پیش از به‌روزرسانی commitIndex و اعمال روی ماشین وضعیت.
     */
    private fun advanceCommitIndexDurably(newCommitIndex: Long) {
        check(newCommitIndex >= commitIndex) {
            "commitIndex cannot move backwards ($newCommitIndex < $commitIndex)"
        }
        if (newCommitIndex == commitIndex) return

        storage.saveHardState(
            RaftHardState(
                currentTerm = currentTerm,
                votedFor = votedFor,
                durableCommitIndex = newCommitIndex
            )
        )
        commitIndex = newCommitIndex
        recomputeClusterConfigFromStorage()
        applyCommittedEntries()
    }

    private fun applyCommittedEntries() {
        while (lastApplied < commitIndex) {
            val nextToApply = lastApplied + 1L
            val entry = storage.loadEntry(nextToApply)
                ?: error("Missing committed log entry at index $nextToApply (commitIndex=$commitIndex)")
            stateMachine.apply(entry)
            onBeforeAdvanceLastApplied?.invoke(entry)
            lastApplied = nextToApply
        }
    }

    private fun hasActiveLeaderContact(): Boolean {
        if (role == RaftRole.LEADER) return true
        val now = clock.nowMs()
        return leaderId != null &&
            lastLeaderContactMs != Long.MIN_VALUE &&
            (now - lastLeaderContactMs) < timingConfig.minElectionTimeoutMs
    }

    private fun isPeerCaughtUpForTransfer(targetId: RaftNodeId): Boolean {
        val (lastIdx, _) = lastLogIndexAndTerm()
        return (matchIndex[targetId] ?: 0L) >= lastIdx
    }

    private fun clearLeadershipTransferState() {
        leadershipTransferTarget = null
        leadershipTransferDeadlineMs = Long.MAX_VALUE
    }

    /**
     * عقب‌نشینی ایمن رهبر پس از تعهد پیکربندی که خود او را از رأی‌دهندگان حذف کرده است (§4.2.2).
     */
    private fun stepDownAfterRemoval() {
        role = RaftRole.FOLLOWER
        leaderId = null
        noOpEntryIndexInCurrentTerm = null
        noOpCommittedInCurrentTerm = false
        clearLeadershipTransferState()
        preVotesReceived.clear()
        votesReceived.clear()
        nextIndex.clear()
        matchIndex.clear()
        lastQuorumContactMs.clear()
        nextHeartbeatDeadlineMs = Long.MAX_VALUE
        resetElectionDeadline()
    }

    /**
     * عقب‌نشینی رهبر منزوی پس از عدم دریافت تایید اکثریت در بازه CheckQuorum (§6.2).
     */
    private fun stepDownForLostQuorum() {
        role = RaftRole.FOLLOWER
        leaderId = null
        noOpEntryIndexInCurrentTerm = null
        noOpCommittedInCurrentTerm = false
        clearLeadershipTransferState()
        preVotesReceived.clear()
        votesReceived.clear()
        nextIndex.clear()
        matchIndex.clear()
        lastQuorumContactMs.clear()
        nextHeartbeatDeadlineMs = Long.MAX_VALUE
        resetElectionDeadline()
    }

    private fun stepDownToFollower(newTerm: Long, newLeaderId: RaftNodeId?) {
        val termChanged = newTerm != currentTerm
        currentTerm = newTerm
        if (termChanged) {
            votedFor = null
        }
        role = RaftRole.FOLLOWER
        leaderId = newLeaderId
        noOpEntryIndexInCurrentTerm = null
        noOpCommittedInCurrentTerm = false
        clearLeadershipTransferState()
        preVotesReceived.clear()
        votesReceived.clear()
        nextIndex.clear()
        matchIndex.clear()
        lastQuorumContactMs.clear()
        nextHeartbeatDeadlineMs = Long.MAX_VALUE
        if (termChanged) {
            persistHardState()
        }
        resetElectionDeadline()
    }

    private fun persistHardState() {
        storage.saveHardState(
            RaftHardState(
                currentTerm = currentTerm,
                votedFor = votedFor,
                durableCommitIndex = commitIndex
            )
        )
    }

    private fun resetElectionDeadline() {
        val timeout = random.nextLong(
            timingConfig.minElectionTimeoutMs,
            timingConfig.maxElectionTimeoutMs + 1L
        )
        electionDeadlineMs = clock.nowMs() + timeout
    }

    private fun termAt(index: Long): Long? {
        if (index == 0L) return 0L
        if (index == snapshotMetadata.lastIncludedIndex) return snapshotMetadata.lastIncludedTerm
        return storage.loadEntry(index)?.term
    }

    private fun findFirstIndexOfTerm(term: Long): Long {
        val (lastIdx, _) = lastLogIndexAndTerm()
        val start = snapshotMetadata.lastIncludedIndex + 1L
        if (start > lastIdx) return start
        val entries = storage.loadLogRange(start, lastIdx)
        return entries.firstOrNull { it.term == term }?.index ?: start
    }

    private fun computeBacktrackNextIndex(
        currentNext: Long,
        conflictTerm: Long?,
        conflictIndex: Long?
    ): Long {
        if (conflictTerm != null) {
            val (lastIdx, _) = lastLogIndexAndTerm()
            val start = snapshotMetadata.lastIncludedIndex + 1L
            if (start <= lastIdx) {
                val entries = storage.loadLogRange(start, lastIdx)
                val lastInLeaderWithTerm = entries.lastOrNull { it.term == conflictTerm }
                if (lastInLeaderWithTerm != null) {
                    return (lastInLeaderWithTerm.index + 1L).coerceAtLeast(1L)
                }
            }
        }
        if (conflictIndex != null && conflictIndex >= 1L) {
            return minOf(conflictIndex, maxOf(1L, currentNext - 1L))
        }
        return maxOf(1L, currentNext - 1L)
    }

    private fun findExistingActionIndex(actionId: ActionId): Long? {
        val (lastIdx, _) = lastLogIndexAndTerm()
        val start = snapshotMetadata.lastIncludedIndex + 1L
        if (start <= lastIdx) {
            val entries = storage.loadLogRange(start, lastIdx)
            val inLog = entries.firstOrNull { it.actionId == actionId }
            if (inLog != null) return inLog.index
        }
        return stateMachine.executedCommandsSnapshot()
            .firstOrNull { it.actionId == actionId }
            ?.logIndex
    }

    companion object {
        const val INSTALL_SNAPSHOT_DEFERRED_REASON: String = "INSTALL_SNAPSHOT_DEFERRED_TO_FUTURE_PHASE"
    }
}
