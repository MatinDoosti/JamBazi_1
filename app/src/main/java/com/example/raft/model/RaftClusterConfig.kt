package com.example.raft.model

/**
 * عضویت یک گره در پیکربندی کلاستر همراه با صلاحدید صریح رأی‌دهی.
 * صرف متصل بودن یک گره به معنای مجاز بودن برای کاندیداتوری یا رأی‌دهی نیست.
 */
data class ClusterMember(
    val nodeId: RaftNodeId,
    val votingEligible: Boolean = true
)

/**
 * پیکربندی ثابت کلاستر برای فاز ۳ با مرز صریح تفکیک اعضای رأی‌دهنده و غیررأی‌دهنده.
 * تغییر عضویت پویا (Single-Server Membership Changes §4.1) در فاز ۴ روی همین مرز ساخته می‌شود.
 */
data class RaftClusterConfig(
    val members: Map<RaftNodeId, ClusterMember>
) {
    val allNodes: Set<RaftNodeId> = members.keys
    val voters: Set<RaftNodeId> = members.values
        .filter { it.votingEligible }
        .map { it.nodeId }
        .toSet()
    val nonVoters: Set<RaftNodeId> = allNodes - voters

    val quorumSize: Int = (voters.size / 2) + 1

    init {
        require(voters.isNotEmpty()) { "Raft cluster must contain at least one voting-eligible member" }
    }

    fun isMember(nodeId: RaftNodeId): Boolean = nodeId in members

    fun isVoter(nodeId: RaftNodeId): Boolean = nodeId in voters

    fun isNonVoter(nodeId: RaftNodeId): Boolean = nodeId in nonVoters

    fun hasQuorum(voterCount: Int): Boolean = voterCount >= quorumSize

    fun withAddedNonVoter(nodeId: RaftNodeId): RaftClusterConfig {
        require(nodeId !in members) { "Node ${nodeId.value} is already a cluster member" }
        val updated = LinkedHashMap(members)
        updated[nodeId] = ClusterMember(nodeId = nodeId, votingEligible = false)
        return RaftClusterConfig(updated)
    }

    fun withPromotedToVoter(nodeId: RaftNodeId): RaftClusterConfig {
        val current = members[nodeId]
            ?: throw IllegalArgumentException("Node ${nodeId.value} is not a cluster member")
        require(!current.votingEligible) { "Node ${nodeId.value} is already a voter" }
        val updated = LinkedHashMap(members)
        updated[nodeId] = ClusterMember(nodeId = nodeId, votingEligible = true)
        return RaftClusterConfig(updated)
    }

    fun withAddedVoter(nodeId: RaftNodeId): RaftClusterConfig {
        val current = members[nodeId]
        require(current == null || !current.votingEligible) {
            "Node ${nodeId.value} is already a voter"
        }
        val updated = LinkedHashMap(members)
        updated[nodeId] = ClusterMember(nodeId = nodeId, votingEligible = true)
        return RaftClusterConfig(updated)
    }

    fun withDemotedToNonVoter(nodeId: RaftNodeId): RaftClusterConfig {
        val current = members[nodeId]
            ?: throw IllegalArgumentException("Node ${nodeId.value} is not a cluster member")
        require(current.votingEligible) { "Node ${nodeId.value} is already a non-voter" }
        require(voters.size > 1) { "Cannot demote the last remaining voter (${nodeId.value})" }
        val updated = LinkedHashMap(members)
        updated[nodeId] = ClusterMember(nodeId = nodeId, votingEligible = false)
        return RaftClusterConfig(updated)
    }

    fun withRemovedServer(nodeId: RaftNodeId): RaftClusterConfig {
        val current = members[nodeId]
            ?: throw IllegalArgumentException("Node ${nodeId.value} is not a cluster member")
        if (current.votingEligible) {
            require(voters.size > 1) { "Cannot remove the last remaining voter (${nodeId.value})" }
        }
        val updated = LinkedHashMap(members)
        updated.remove(nodeId)
        return RaftClusterConfig(updated)
    }

    /**
     * تعداد گره‌هایی که حق رأی آن‌ها میان دو پیکربندی تغییر کرده است (مطابق قید تک‌سروری §4.1 باید <= ۱ باشد).
     */
    fun voterSymmetricDifferenceCount(other: RaftClusterConfig): Int {
        val added = other.voters - voters
        val removed = voters - other.voters
        return added.size + removed.size
    }

    companion object {
        const val MAX_CLUSTER_SIZE: Int = 12

        fun fixedVoters(ids: Collection<RaftNodeId>): RaftClusterConfig {
            return RaftClusterConfig(
                members = ids.associateWith { ClusterMember(nodeId = it, votingEligible = true) }
            )
        }

        fun withNonVoters(
            voters: Collection<RaftNodeId>,
            nonVoters: Collection<RaftNodeId>
        ): RaftClusterConfig {
            val map = LinkedHashMap<RaftNodeId, ClusterMember>()
            voters.forEach { map[it] = ClusterMember(it, votingEligible = true) }
            nonVoters.forEach {
                require(it !in map) { "Node ${it.value} cannot be both voter and non-voter" }
                map[it] = ClusterMember(it, votingEligible = false)
            }
            return RaftClusterConfig(map)
        }
    }
}

/**
 * مرز صریح تغییرات تک‌سروری عضویت (§4.1) و پیش‌شرط تعهد NO_OP دوره جاری.
 */
interface MembershipChangeBoundary {
    val isDynamicMembershipSupported: Boolean
        get() = false

    fun canAcceptMembershipChangeNow(): Boolean
}
