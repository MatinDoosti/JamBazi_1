package com.example.raft.testing

import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.LeadershipTransferResult
import com.example.raft.core.LogicalClock
import com.example.raft.core.MembershipChange
import com.example.raft.core.MembershipChangeResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftNode
import com.example.raft.core.RaftStateMachine
import com.example.raft.core.RaftTimingConfig
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.storage.InMemoryRaftStorage
import com.example.raft.storage.SimulatedNodeCrashException

/**
 * شبیه‌ساز قطعی خوشه Raft مبتنی بر ساعت منطقی، RNG بذرپذیر و شبکه خطادار.
 * از افزودن پویا و عضویت تک‌سروری (§4.1)، انتقال رهبری (§3.10) و تزریق ماشین وضعیت سفارشی پشتیبانی می‌کند.
 * هیچ نخ پس‌زمینه یا خواب واقعی (Thread.sleep) وجود ندارد؛ تمام اجراها با بذر یکسان ۱۰۰٪ تکرارپذیرند.
 */
class DeterministicRaftCluster(
    val clusterConfig: RaftClusterConfig,
    val timingConfig: RaftTimingConfig = RaftTimingConfig(),
    val seed: Long = 42L,
    private val stateMachineDelegateFactory: ((RaftNodeId) -> RaftStateMachine?)? = null
) {
    val clock: LogicalClock = LogicalClock(0L)
    private val masterRandom = SeededRaftRandom(seed)
    private val storages = linkedMapOf<RaftNodeId, InMemoryRaftStorage>()
    private val liveNodes = linkedMapOf<RaftNodeId, RaftNode>()
    private val crashedNodeIds = linkedSetOf<RaftNodeId>()
    private val nodeRandoms = linkedMapOf<RaftNodeId, SeededRaftRandom>()
    private val nodeInitialConfigs = linkedMapOf<RaftNodeId, RaftClusterConfig>()
    private val nodeDelegates = linkedMapOf<RaftNodeId, RaftStateMachine>()

    val transport: InMemoryFaultyTransport = InMemoryFaultyTransport(
        clock = clock,
        random = SeededRaftRandom(seed xor 0x5A5A5A5AL),
        storageLookup = { id -> storages[id] }
    )

    var invariantChecker: RaftSafetyInvariantChecker? = null

    /**
     * قلاب اختیاری فاز ۵ برای جایگزینی لایه ارسال خروجی گره‌ها (مثلاً پل رمزنگاری‌شده AEAD)
     * بدون ایجاد وابستگی مستقیم میان پکیج `raft` و `security`.
     */
    var outboundTransportOverride: com.example.raft.transport.RaftTransport? = null

    /**
     * قلاب اختیاری فاز ۵ برای رمزگشایی و فیلتر ضدبازپخش پیام‌های ورودی پیش از تحویل به `RaftNode.onMessage`.
     * برگرداندن `null` به معنای رد و حذف پیام در مرز امنیتی است.
     */
    var inboundMessageFilter: ((QueuedRaftMessage) -> com.example.raft.model.RaftMessage?)? = null

    private val dynamicOutboundTransport = object : com.example.raft.transport.RaftTransport {
        override fun send(
            from: RaftNodeId,
            to: RaftNodeId,
            message: com.example.raft.model.RaftMessage
        ) {
            val activeTransport = outboundTransportOverride ?: transport
            activeTransport.send(from, to, message)
        }
    }

    init {
        for (id in clusterConfig.allNodes) {
            val storage = InMemoryRaftStorage(ownerNodeId = id)
            storages[id] = storage
            val nodeRandom = SeededRaftRandom(masterRandom.nextLong(1L, Long.MAX_VALUE))
            nodeRandoms[id] = nodeRandom
            nodeInitialConfigs[id] = clusterConfig
            liveNodes[id] = createNode(id, clusterConfig, storage, nodeRandom)
        }
    }

    private fun createNode(
        nodeId: RaftNodeId,
        initialConfig: RaftClusterConfig,
        storage: InMemoryRaftStorage,
        random: SeededRaftRandom
    ): RaftNode {
        val delegate = stateMachineDelegateFactory?.invoke(nodeId)
        if (delegate != null) {
            nodeDelegates[nodeId] = delegate
        } else {
            nodeDelegates.remove(nodeId)
        }
        return RaftNode(
            nodeId = nodeId,
            clusterConfig = initialConfig,
            storage = storage,
            transport = dynamicOutboundTransport,
            clock = clock,
            random = random,
            timingConfig = timingConfig,
            stateMachine = IdempotentActionExecutor(
                delegate = delegate,
                durableStorage = storage
            )
        )
    }

    /**
     * ثبت یک گره فیزیکی جدید در شبیه‌ساز (پیش از افزودن آن از طریق عضویت پویا §4.1).
     * گره جدید در ابتدا صرفاً با پیکربندی پایه (معمولاً غیررأی‌دهنده) بالا می‌آید و تا زمان
     * دریافت و تعهد تغییر عضویت، حق رأی ندارد.
     */
    fun addNode(
        nodeId: RaftNodeId,
        initialConfig: RaftClusterConfig = findLeader()?.committedClusterConfig ?: clusterConfig
    ): RaftNode {
        require(nodeId !in storages) { "Node ${nodeId.value} is already registered in cluster" }
        val storage = InMemoryRaftStorage(ownerNodeId = nodeId)
        storages[nodeId] = storage
        val nodeRandom = SeededRaftRandom(masterRandom.nextLong(1L, Long.MAX_VALUE))
        nodeRandoms[nodeId] = nodeRandom
        nodeInitialConfigs[nodeId] = initialConfig
        val node = createNode(nodeId, initialConfig, storage, nodeRandom)
        liveNodes[nodeId] = node
        invariantChecker?.verify(this)
        return node
    }

    fun node(nodeId: RaftNodeId): RaftNode =
        liveNodes[nodeId] ?: error("Node ${nodeId.value} is currently crashed or unknown")

    fun nodeOrNull(nodeId: RaftNodeId): RaftNode? = liveNodes[nodeId]

    fun stateMachineDelegate(nodeId: RaftNodeId): RaftStateMachine? = nodeDelegates[nodeId]

    fun storage(nodeId: RaftNodeId): InMemoryRaftStorage =
        storages[nodeId] ?: error("Unknown node ${nodeId.value}")

    fun liveNodesSnapshot(): Map<RaftNodeId, RaftNode> = liveNodes.toMap()

    fun allStoragesSnapshot(): Map<RaftNodeId, InMemoryRaftStorage> = storages.toMap()

    fun allRegisteredNodeIds(): Set<RaftNodeId> = storages.keys.toSet()

    fun isCrashed(nodeId: RaftNodeId): Boolean = nodeId in crashedNodeIds

    fun leaders(): List<RaftNode> = liveNodes.values.filter { it.role == RaftRole.LEADER }

    fun findLeader(): RaftNode? = leaders().maxByOrNull { it.currentTerm }

    fun crashNode(nodeId: RaftNodeId) {
        if (nodeId in crashedNodeIds) return
        liveNodes.remove(nodeId)
        crashedNodeIds += nodeId
        transport.dropAllMessagesForNode(nodeId)
    }

    fun restartNode(nodeId: RaftNodeId): RaftNode {
        require(nodeId in storages) { "Unknown node ${nodeId.value}" }
        crashedNodeIds -= nodeId
        val storage = storages.getValue(nodeId)
        val random = nodeRandoms.getValue(nodeId)
        val initialCfg = nodeInitialConfigs.getValue(nodeId)
        val restarted = createNode(nodeId, initialCfg, storage, random)
        liveNodes[nodeId] = restarted
        invariantChecker?.verify(this)
        return restarted
    }

    fun proposeToLeader(
        actionId: ActionId,
        commandText: String
    ): ProposalResult {
        return proposeEnvelopeToLeader(actionId, VersionedPayloadEnvelope.utf8Command(commandText))
    }

    fun proposeEnvelopeToLeader(
        actionId: ActionId,
        envelope: VersionedPayloadEnvelope
    ): ProposalResult {
        val leader = findLeader() ?: return ProposalResult.NotLeader(null)
        val result = try {
            leader.proposeCommand(actionId, envelope)
        } catch (_: SimulatedNodeCrashException) {
            crashNode(leader.nodeId)
            ProposalResult.NotLeader(null)
        }
        invariantChecker?.verify(this)
        return result
    }

    fun proposeMembershipChangeToLeader(
        change: MembershipChange,
        actionId: ActionId? = null,
        requireLearnerCatchUp: Boolean = true
    ): MembershipChangeResult {
        val leader = findLeader() ?: return MembershipChangeResult.NotLeader(null)
        val result = try {
            leader.proposeMembershipChange(
                change = change,
                actionId = actionId,
                requireLearnerCatchUp = requireLearnerCatchUp
            )
        } catch (_: SimulatedNodeCrashException) {
            crashNode(leader.nodeId)
            MembershipChangeResult.NotLeader(null)
        }
        invariantChecker?.verify(this)
        return result
    }

    fun transferLeadershipFromLeader(targetId: RaftNodeId): LeadershipTransferResult {
        val leader = findLeader() ?: return LeadershipTransferResult.NotLeader(null)
        val result = try {
            leader.transferLeadership(targetId)
        } catch (_: SimulatedNodeCrashException) {
            crashNode(leader.nodeId)
            LeadershipTransferResult.NotLeader(null)
        }
        invariantChecker?.verify(this)
        return result
    }

    fun tickAll() {
        val ids = liveNodes.keys.toList()
        for (id in ids) {
            val node = liveNodes[id] ?: continue
            try {
                node.tick()
            } catch (_: SimulatedNodeCrashException) {
                crashNode(id)
            }
            invariantChecker?.verify(this)
        }
    }

    fun deliverDueMessages(maxDeliveries: Int = 5_000): Int {
        var delivered = 0
        while (delivered < maxDeliveries) {
            val queued = transport.pollNextDueMessage() ?: break
            val target = liveNodes[queued.to]
            if (target != null) {
                val filteredMessage = inboundMessageFilter?.invoke(queued)
                val messageToDeliver = if (inboundMessageFilter != null) filteredMessage else queued.message
                if (messageToDeliver != null) {
                    try {
                        target.onMessage(queued.from, messageToDeliver)
                    } catch (_: SimulatedNodeCrashException) {
                        crashNode(queued.to)
                    }
                    delivered += 1
                    invariantChecker?.verify(this)
                }
            }
        }
        return delivered
    }

    fun deliverSpecificMessage(sequenceId: Long): Boolean {
        val queued = transport.pollMessageBySequenceId(sequenceId) ?: return false
        val target = liveNodes[queued.to] ?: return false
        val messageToDeliver = if (inboundMessageFilter != null) {
            inboundMessageFilter?.invoke(queued) ?: return false
        } else {
            queued.message
        }
        try {
            target.onMessage(queued.from, messageToDeliver)
        } catch (_: SimulatedNodeCrashException) {
            crashNode(queued.to)
        }
        invariantChecker?.verify(this)
        return true
    }

    fun step(deltaMs: Long) {
        clock.advanceBy(deltaMs)
        tickAll()
        deliverDueMessages()
    }

    fun runUntil(
        maxDurationMs: Long,
        stepMs: Long = 50L,
        predicate: () -> Boolean
    ): Boolean {
        if (predicate()) return true
        var elapsed = 0L
        while (elapsed < maxDurationMs) {
            step(stepMs)
            elapsed += stepMs
            if (predicate()) return true
        }
        return false
    }

    companion object {
        fun create(
            voterCount: Int,
            nonVoterCount: Int = 0,
            timingConfig: RaftTimingConfig = RaftTimingConfig(),
            seed: Long = 42L,
            stateMachineDelegateFactory: ((RaftNodeId) -> RaftStateMachine?)? = null
        ): DeterministicRaftCluster {
            require(voterCount >= 1) { "voterCount must be >= 1" }
            require(nonVoterCount >= 0) { "nonVoterCount must be >= 0" }
            val voters = (1..voterCount).map { RaftNodeId("n$it") }
            val nonVoters = (1..nonVoterCount).map { RaftNodeId("nv$it") }
            return DeterministicRaftCluster(
                clusterConfig = RaftClusterConfig.withNonVoters(voters, nonVoters),
                timingConfig = timingConfig,
                seed = seed,
                stateMachineDelegateFactory = stateMachineDelegateFactory
            )
        }
    }
}
