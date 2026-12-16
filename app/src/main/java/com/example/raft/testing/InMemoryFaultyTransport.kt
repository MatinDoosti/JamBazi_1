package com.example.raft.testing

import com.example.raft.core.LogicalClock
import com.example.raft.core.RaftRandom
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.RaftHardState
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.storage.RaftStorage
import com.example.raft.transport.RaftTransport

enum class FaultDeliveryAction {
    DELIVER,
    DROP,
    DUPLICATE
}

data class QueuedRaftMessage(
    val sequenceId: Long,
    val from: RaftNodeId,
    val to: RaftNodeId,
    val message: RaftMessage,
    val sentAtMs: Long,
    val deliverAtMs: Long
)

/**
 * رکورد ممیزی برای هر پیام خروجی در لحظه دقیق ارسال [RaftTransport.send]
 * جهت راستی‌آزمایی ترتیب پایداری (Persistent Vote & Log Ordering).
 */
data class SentMessageAudit(
    val sequenceId: Long,
    val from: RaftNodeId,
    val to: RaftNodeId,
    val message: RaftMessage,
    val sentAtMs: Long,
    val senderPersistedHardState: RaftHardState?,
    val senderPersistedLastLogIndex: Long?
)

/**
 * شبیه‌ساز قطعی شبکه خطادار درون‌حافظه‌ای برای Raft (بدون هیچ شبکه واقعی یا نخ غیرقطعی).
 *
 * قابلیت‌ها:
 * - تاخیر پایه و جیتر قطعی (بذرپذیر)
 * - حذف تصادفی یا شرطی پیام (drop)
 * - تکرار پیام (duplication)
 * - جابه‌جایی ترتیب تحویل (reordering)
 * - جداسازی جهت‌دار (asymmetric / directed partition)
 * - جداسازی متقارن گروهی (partition)
 * - قطع و وصل کامل گره (disconnect / reconnect)
 * - ثبت ممیزی تمام پیام‌های ارسالی همراه با وضعیت پایدار فرستنده در لحظه ارسال
 */
class InMemoryFaultyTransport(
    private val clock: LogicalClock,
    private val random: RaftRandom = SeededRaftRandom(1L),
    private val storageLookup: (RaftNodeId) -> RaftStorage? = { null }
) : RaftTransport {

    var baseDelayMs: Long = 10L
    var maxJitterMs: Long = 0L
    var dropRate: Double = 0.0
    var duplicateRate: Double = 0.0
    var reorderRate: Double = 0.0
    var reorderExtraDelayMaxMs: Long = 200L
    var messageInterceptor: ((QueuedRaftMessage) -> FaultDeliveryAction)? = null

    private val blockedDirectedLinks = mutableSetOf<Pair<RaftNodeId, RaftNodeId>>()
    private val disconnectedNodes = mutableSetOf<RaftNodeId>()
    private val queue = mutableListOf<QueuedRaftMessage>()
    private val auditLog = mutableListOf<SentMessageAudit>()
    private var nextSequenceId: Long = 1L

    var totalSentCount: Long = 0L
        private set
    var totalDeliveredCount: Long = 0L
        private set
    var totalDroppedCount: Long = 0L
        private set
    var totalDuplicatedCount: Long = 0L
        private set

    override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) {
        val now = clock.nowMs()
        val seq = nextSequenceId++
        totalSentCount += 1L

        val senderStorage = storageLookup(from)
        auditLog += SentMessageAudit(
            sequenceId = seq,
            from = from,
            to = to,
            message = message,
            sentAtMs = now,
            senderPersistedHardState = senderStorage?.loadHardState(),
            senderPersistedLastLogIndex = senderStorage?.lastLogIndexAndTerm()?.first
        )

        if (!isLinkOpen(from, to)) {
            totalDroppedCount += 1L
            return
        }

        val delay = computeDelayMs()
        val candidate = QueuedRaftMessage(
            sequenceId = seq,
            from = from,
            to = to,
            message = message,
            sentAtMs = now,
            deliverAtMs = now + delay
        )

        val interceptorAction = messageInterceptor?.invoke(candidate)
        if (interceptorAction == FaultDeliveryAction.DROP) {
            totalDroppedCount += 1L
            return
        }

        if (interceptorAction == null && dropRate > 0.0 && random.nextDouble() < dropRate) {
            totalDroppedCount += 1L
            return
        }

        enqueueSorted(candidate)

        val shouldDuplicate = interceptorAction == FaultDeliveryAction.DUPLICATE ||
            (duplicateRate > 0.0 && random.nextDouble() < duplicateRate)
        if (shouldDuplicate) {
            totalDuplicatedCount += 1L
            val dupExtraDelay = 1L + random.nextLong(1L, maxOf(2L, baseDelayMs + maxJitterMs + 25L))
            val dup = candidate.copy(
                sequenceId = nextSequenceId++,
                deliverAtMs = candidate.deliverAtMs + dupExtraDelay
            )
            enqueueSorted(dup)
        }
    }

    fun isLinkOpen(from: RaftNodeId, to: RaftNodeId): Boolean {
        if (from in disconnectedNodes || to in disconnectedNodes) return false
        return (from to to) !in blockedDirectedLinks
    }

    fun blockLink(from: RaftNodeId, to: RaftNodeId) {
        blockedDirectedLinks += (from to to)
    }

    fun healLink(from: RaftNodeId, to: RaftNodeId) {
        blockedDirectedLinks -= (from to to)
    }

    fun partition(groupA: Set<RaftNodeId>, groupB: Set<RaftNodeId>) {
        for (a in groupA) {
            for (b in groupB) {
                blockLink(a, b)
                blockLink(b, a)
            }
        }
    }

    fun disconnectNode(nodeId: RaftNodeId) {
        disconnectedNodes += nodeId
    }

    fun reconnectNode(nodeId: RaftNodeId) {
        disconnectedNodes -= nodeId
    }

    fun healAll() {
        blockedDirectedLinks.clear()
        disconnectedNodes.clear()
    }

    fun resetFaultRates() {
        dropRate = 0.0
        duplicateRate = 0.0
        reorderRate = 0.0
        maxJitterMs = 0L
        messageInterceptor = null
    }

    fun pendingMessagesSnapshot(): List<QueuedRaftMessage> = queue.toList()

    fun sentMessageAuditSnapshot(): List<SentMessageAudit> = auditLog.toList()

    fun dropAllMessagesForNode(nodeId: RaftNodeId) {
        val before = queue.size
        queue.removeAll { it.from == nodeId || it.to == nodeId }
        totalDroppedCount += (before - queue.size).toLong()
    }

    fun dropPendingMessage(sequenceId: Long): Boolean {
        val removed = queue.removeAll { it.sequenceId == sequenceId }
        if (removed) {
            totalDroppedCount += 1L
        }
        return removed
    }

    fun duplicatePendingMessage(sequenceId: Long, extraDelayMs: Long = 5L): Boolean {
        val existing = queue.firstOrNull { it.sequenceId == sequenceId } ?: return false
        totalDuplicatedCount += 1L
        enqueueSorted(
            existing.copy(
                sequenceId = nextSequenceId++,
                deliverAtMs = existing.deliverAtMs + extraDelayMs.coerceAtLeast(0L)
            )
        )
        return true
    }

    /**
     * معکوس کردن زمان‌بندی تحویل پیام‌های در صف برای آزمون قطعی جابه‌جایی ترتیب (reordering).
     */
    fun reversePendingDeliveryOrder() {
        if (queue.size <= 1) return
        val baseTime = clock.nowMs()
        val reversed = queue.reversed().mapIndexed { idx, msg ->
            msg.copy(
                sequenceId = nextSequenceId++,
                deliverAtMs = baseTime + idx.toLong()
            )
        }
        queue.clear()
        for (msg in reversed) {
            enqueueSorted(msg)
        }
    }

    /**
     * استخراج تمام پیام‌هایی که زمان تحویلشان تا [clock.nowMs] رسیده است.
     * در لحظه تحویل نیز وضعیت پارتیشن بررسی می‌شود تا پیام‌های داخل لوله هنگام قطع لینک حذف شوند.
     */
    fun pollNextDueMessage(): QueuedRaftMessage? {
        val now = clock.nowMs()
        while (queue.isNotEmpty() && queue.first().deliverAtMs <= now) {
            val next = queue.removeAt(0)
            if (!isLinkOpen(next.from, next.to)) {
                totalDroppedCount += 1L
                continue
            }
            totalDeliveredCount += 1L
            return next
        }
        return null
    }

    fun pollMessageBySequenceId(sequenceId: Long): QueuedRaftMessage? {
        val idx = queue.indexOfFirst { it.sequenceId == sequenceId }
        if (idx < 0) return null
        val msg = queue.removeAt(idx)
        if (!isLinkOpen(msg.from, msg.to)) {
            totalDroppedCount += 1L
            return null
        }
        totalDeliveredCount += 1L
        return msg
    }

    private fun computeDelayMs(): Long {
        val jitter = if (maxJitterMs > 0L) random.nextLong(0L, maxJitterMs + 1L) else 0L
        val reorderDelay = if (reorderRate > 0.0 && random.nextDouble() < reorderRate) {
            random.nextLong(1L, maxOf(2L, reorderExtraDelayMaxMs + 1L))
        } else {
            0L
        }
        return (baseDelayMs + jitter + reorderDelay).coerceAtLeast(0L)
    }

    private fun enqueueSorted(msg: QueuedRaftMessage) {
        val insertIndex = queue.indexOfFirst { existing ->
            msg.deliverAtMs < existing.deliverAtMs ||
                (msg.deliverAtMs == existing.deliverAtMs && msg.sequenceId < existing.sequenceId)
        }
        if (insertIndex < 0) {
            queue.add(msg)
        } else {
            queue.add(insertIndex, msg)
        }
    }
}
