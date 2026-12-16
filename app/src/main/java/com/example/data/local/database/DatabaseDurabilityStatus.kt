package com.example.data.local.database

/**
 * وضعیت مؤثر دوام و حالت ژورنال SQLite که از اتصال فعال پایگاه‌داده خوانده می‌شود.
 */
data class DatabaseDurabilityStatus(
    val journalMode: String,
    val synchronousMode: Int,
    val foreignKeysEnabled: Boolean
) {
    val isWalEnabled: Boolean
        get() = journalMode.equals("wal", ignoreCase = true)

    val isSynchronousFull: Boolean
        get() = synchronousMode == SYNCHRONOUS_FULL

    val isDurableWal: Boolean
        get() = isWalEnabled && isSynchronousFull && foreignKeysEnabled

    companion object {
        const val SYNCHRONOUS_OFF: Int = 0
        const val SYNCHRONOUS_NORMAL: Int = 1
        const val SYNCHRONOUS_FULL: Int = 2
        const val SYNCHRONOUS_EXTRA: Int = 3
    }
}
