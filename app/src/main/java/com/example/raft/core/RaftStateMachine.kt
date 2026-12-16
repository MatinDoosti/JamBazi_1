package com.example.raft.core

import com.example.raft.model.ActionId
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftLogEntryType
import com.example.raft.storage.RaftStorage

/**
 * قرارداد ماشین وضعیت کاربردی که تنها مدخل‌های تعهدشده (committed) را به ترتیب دریافت می‌کند.
 *
 * اگر [isDurableStateMachine] برابر `true` باشد (پیش‌فرض)، فرض می‌شود وضعیت ماشین در حافظه پایدار
 * (مانند SQLite هم‌تراکنش با `RaftStorage`) ذخیره شده و در بازپخش پس از کرش (پنجره 2B) نباید
 * مجدداً فراخوانی شود. برای ماشین‌های وضعیت خالصِ بازپخش‌شونده درون‌حافظه‌ای که در راه‌اندازی مجدد
 * از روی لاگ بازسازی می‌شوند، این مقدار `false` تنظیم می‌شود.
 */
interface RaftStateMachine {
    val isDurableStateMachine: Boolean
        get() = true

    fun apply(entry: RaftLogEntry)
}

/**
 * رکورد یک فرمان کاربردی که واقعاً روی ماشین وضعیت اعمال شده است.
 */
data class AppliedCommandRecord(
    val logIndex: Long,
    val term: Long,
    val actionId: ActionId,
    val payloadBytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AppliedCommandRecord) return false
        return logIndex == other.logIndex &&
            term == other.term &&
            actionId == other.actionId &&
            payloadBytes.contentEquals(other.payloadBytes)
    }

    override fun hashCode(): Int {
        var result = logIndex.hashCode()
        result = 31 * result + term.hashCode()
        result = 31 * result + actionId.hashCode()
        result = 31 * result + payloadBytes.contentHashCode()
        return result
    }
}

/**
 * پوشش یکتایی‌ساز (idempotency guard) روی ماشین وضعیت:
 * - مدخل‌های NO_OP و CONFIGURATION را بدون اجرای فرمان کاربردی رد می‌کند.
 * - مدخل‌های COMMAND با [ActionId] تکراری را هرگز دوبار به ماشین وضعیت زیرین تحویل نمی‌دهد.
 * - در صورت تزریق [durableStorage]، شناسه‌های اعمال‌شده را به‌صورت پایدار (و درون تراکنش اتمیک
 *   همراه با [delegate]) ثبت می‌کند تا حتی در صورت کرش بین اجرای فرمان و پیشروی `lastApplied`
 *   و راه‌اندازی مجدد کامل، [delegate] پایدار هرگز دو بار اجرا نشود.
 * - تاریخچه تمام مدخل‌های اعمال‌شده را برای بررسی ناورداهای ایمنی (State Machine Safety) حفظ می‌کند.
 */
class IdempotentActionExecutor(
    private val delegate: RaftStateMachine? = null,
    private val durableStorage: RaftStorage? = null
) : RaftStateMachine {

    private val appliedActionIds = LinkedHashSet<ActionId>()
    private val appliedByIndex = LinkedHashMap<Long, RaftLogEntry>()
    private val executedCommands = mutableListOf<AppliedCommandRecord>()
    private var duplicateSkippedCount: Int = 0
    private var durableDuplicateSkippedCount: Int = 0

    override fun apply(entry: RaftLogEntry) {
        if (entry.index in appliedByIndex) {
            return
        }
        appliedByIndex[entry.index] = entry

        if (entry.type == RaftLogEntryType.NO_OP || entry.type == RaftLogEntryType.CONFIGURATION) {
            return
        }

        val actionId = requireNotNull(entry.actionId) {
            "COMMAND entry at index ${entry.index} must have an ActionId"
        }

        if (!appliedActionIds.add(actionId)) {
            duplicateSkippedCount += 1
            return
        }

        executedCommands += AppliedCommandRecord(
            logIndex = entry.index,
            term = entry.term,
            actionId = actionId,
            payloadBytes = entry.envelope.payload.copyOf()
        )

        val storage = durableStorage
        if (storage != null) {
            val alreadyDurablyRecorded = actionId in storage.loadAppliedActionIds()
            if (alreadyDurablyRecorded && (delegate == null || delegate.isDurableStateMachine)) {
                durableDuplicateSkippedCount += 1
                return
            }
            storage.runAtomically {
                delegate?.apply(entry)
                if (!alreadyDurablyRecorded) {
                    storage.recordAppliedAction(actionId, entry.index)
                }
            }
        } else {
            delegate?.apply(entry)
        }
    }

    fun isActionApplied(actionId: ActionId): Boolean =
        actionId in appliedActionIds || (durableStorage?.loadAppliedActionIds()?.contains(actionId) == true)

    fun appliedActionIdsSnapshot(): Set<ActionId> = appliedActionIds.toSet()

    fun appliedEntriesByIndex(): Map<Long, RaftLogEntry> = appliedByIndex.toMap()

    fun executedCommandsSnapshot(): List<AppliedCommandRecord> = executedCommands.toList()

    fun duplicateSkippedCount(): Int = duplicateSkippedCount

    fun durableDuplicateSkippedCount(): Int = durableDuplicateSkippedCount
}
