package com.example.raft.storage

import com.example.raft.model.ActionId
import com.example.raft.model.RaftHardState
import com.example.raft.model.RaftLogEntry
import com.example.raft.model.RaftSnapshotMetadata

/**
 * قرارداد انتزاعی ذخیره‌سازی پایدار برای موتور خالص Raft (کاملاً مستقل از Room و اندروید).
 *
 * تضمین‌های ترتیبی اجباری هر پیاده‌سازی:
 * 1. [saveHardState] باید به‌صورت اتمیک و پایدار پیش از بازگشت کامل شود.
 * 2. [appendEntries]، [truncateSuffix] و [replaceSuffix] باید اتمیک و پایدار باشند.
 * 3. هیچ عملیات نوشتنی نباید پیش از تکمیل پایداری، موفق گزارش شود.
 * 4. ثبت پایدار شناسه‌های اعمال‌شده ([recordAppliedAction]) و [runAtomically] از اجرای تکراری
 *    فرمان‌ها روی ماشین وضعیت پایدار پس از کرش در پنجره بین commit و پیشروی lastApplied جلوگیری می‌کند.
 */
interface RaftStorage {
    fun loadHardState(): RaftHardState
    fun saveHardState(hardState: RaftHardState)

    fun appendEntries(entries: List<RaftLogEntry>)
    fun truncateSuffix(fromIndexInclusive: Long)

    /**
     * حذف اتمیک پسوند متعارض از [fromIndexInclusive] به بعد و افزودن مدخل‌های جدید در یک تراکنش واحد.
     */
    fun replaceSuffix(fromIndexInclusive: Long, entries: List<RaftLogEntry>)

    fun loadEntry(index: Long): RaftLogEntry?
    fun loadLogRange(fromIndexInclusive: Long, toIndexInclusive: Long): List<RaftLogEntry>
    fun lastLogIndexAndTerm(): Pair<Long, Long>

    fun loadSnapshotMetadata(): RaftSnapshotMetadata
    fun saveSnapshotMetadata(metadata: RaftSnapshotMetadata)

    fun loadAppliedActionIds(): Set<ActionId> = emptySet()
    fun recordAppliedAction(actionId: ActionId, logIndex: Long) {}
    fun runAtomically(block: () -> Unit) {
        block()
    }
}
