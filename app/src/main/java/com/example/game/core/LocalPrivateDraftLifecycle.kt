package com.example.game.core

import com.example.governance.PlayerId

/**
 * مراحل ۴گانه چرخه حیات «پیش‌نویس محلی خصوصی» (مطابق `docs/PHASES.md` فاز ۶ برای بازی‌هایی مانند «اسم فامیل»):
 * 1. [LOCAL_TYPING]: نوشتن کاملاً محلی روی دستگاه بازیکن؛ هیچ داده‌ای پیش از استاپ/قفل به شبکه یا Raft ارسال نمی‌شود.
 * 2. [LOCK_FLUSHING]: قفل شدن پیش‌نویس در لحظه فشار استاپ یا دریافت قفل دور و تهیه تصویر ثابت (snapshot) برای ارسال به Raft.
 * 3. [COMMITTED_REVEALED]: تأیید ثبت و افشای رسمی پاسخ‌ها در لاگ تعهدشده Raft جهت داوری و امتیازدهی.
 * 4. [CLEARED]: پاک‌سازی کامل پیش‌نویس محلی پس از پایان دور، پایان مسابقه یا توقف زودهنگام.
 */
enum class LocalPrivateDraftStage {
    LOCAL_TYPING,
    LOCK_FLUSHING,
    COMMITTED_REVEALED,
    CLEARED
}

data class LocalPrivateDraftSnapshot(
    val playerId: PlayerId,
    val roundIndex: Int,
    val stage: LocalPrivateDraftStage,
    val entries: Map<String, String>
)

/**
 * کنترلر خالص و کاملاً محلی پیش‌نویس ۴ مرحله‌ای بازیکن در یک دور.
 * تضمین می‌کند:
 * - ویرایش فقط در مرحله [LocalPrivateDraftStage.LOCAL_TYPING] مجاز است.
 * - پس از ورود به [LocalPrivateDraftStage.LOCK_FLUSHING] هیچ ویرایش بعدی پذیرفته نمی‌شود (ضد تقلب محلی).
 * - در [LocalPrivateDraftStage.CLEARED] تمام متن‌های پیش‌نویس از حافظه پاک می‌شوند.
 */
class LocalPrivateDraftController(
    val playerId: PlayerId
) {
    private var currentRoundIndex: Int = 0
    private var stage: LocalPrivateDraftStage = LocalPrivateDraftStage.CLEARED
    private var allowedCategories: Set<String> = emptySet()
    private val draftEntries = LinkedHashMap<String, String>()

    fun snapshot(): LocalPrivateDraftSnapshot = LocalPrivateDraftSnapshot(
        playerId = playerId,
        roundIndex = currentRoundIndex,
        stage = stage,
        entries = draftEntries.toMap()
    )

    /**
     * مرحله ۱: آغاز پیش‌نویس محلی برای یک دور جدید.
     */
    fun beginRoundDraft(roundIndex: Int, categories: List<String>) {
        require(roundIndex >= 1) { "roundIndex must be >= 1" }
        require(categories.isNotEmpty()) { "categories must not be empty" }
        currentRoundIndex = roundIndex
        allowedCategories = categories.toSet()
        draftEntries.clear()
        for (cat in categories) {
            draftEntries[cat] = ""
        }
        stage = LocalPrivateDraftStage.LOCAL_TYPING
    }

    /**
     * ویرایش پاسخ محلی؛ صرفاً در مرحله [LocalPrivateDraftStage.LOCAL_TYPING] مجاز است.
     */
    fun updateAnswer(category: String, value: String): Boolean {
        if (stage != LocalPrivateDraftStage.LOCAL_TYPING) return false
        if (category !in allowedCategories) return false
        draftEntries[category] = value
        return true
    }

    /**
     * مرحله ۲: قفل کردن پیش‌نویس محلی برای ارسال هنگام «استاپ» یا دریافت رویداد قفل دور.
     * تصویر غیرقابل‌تغییر پاسخ‌ها را برای بسته‌بندی در فرمان Raft برمی‌گرداند.
     */
    fun lockForFlush(roundIndex: Int): Map<String, String>? {
        if (roundIndex != currentRoundIndex) return null
        if (stage != LocalPrivateDraftStage.LOCAL_TYPING && stage != LocalPrivateDraftStage.LOCK_FLUSHING) {
            return null
        }
        stage = LocalPrivateDraftStage.LOCK_FLUSHING
        return draftEntries.toMap()
    }

    /**
     * مرحله ۳: تأیید تعهد و افشای رسمی پاسخ‌ها در وضعیت تعهدشده Raft.
     */
    fun markCommittedRevealed(roundIndex: Int): Boolean {
        if (roundIndex != currentRoundIndex) return false
        if (stage != LocalPrivateDraftStage.LOCK_FLUSHING && stage != LocalPrivateDraftStage.LOCAL_TYPING) {
            return false
        }
        stage = LocalPrivateDraftStage.COMMITTED_REVEALED
        return true
    }

    /**
     * مرحله ۴: پاک‌سازی کامل پیش‌نویس محلی در پایان دور یا پایان مسابقه/توقف زودهنگام.
     */
    fun clearDraft() {
        draftEntries.clear()
        allowedCategories = emptySet()
        currentRoundIndex = 0
        stage = LocalPrivateDraftStage.CLEARED
    }
}
