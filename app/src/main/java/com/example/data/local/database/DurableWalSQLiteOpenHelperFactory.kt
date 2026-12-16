package com.example.data.local.database

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory

/**
 * کارخانه سفارشی [SupportSQLiteOpenHelper.Factory] برای تضمین فعال بودن WAL
 * و اعمال پایدار `PRAGMA synchronous = FULL` و `PRAGMA foreign_keys = ON`.
 *
 * چرا یک‌بار اجرا کافی نیست؟
 * در SQLite اندروید، `journal_mode=WAL` در سرآیند فایل ذخیره می‌شود، اما `PRAGMA synchronous`
 * یک تنظیم سطح اتصال است و حالت پیش‌فرض اندروید برای WAL روی `NORMAL (1)` قرار دارد.
 * بنابراین این لایه تنظیمات دوام را در `onConfigure`، پس از `onOpen` و هنگام دریافت اتصال خارج از تراکنش اعمال می‌کند.
 *
 * محدودیت پلتفرم:
 * این لایه بر اتصال نوشتن اصلی (primary write connection) که تراکنش‌های COMMIT و checkpoint روی آن انجام می‌شود
 * کنترل کامل دارد، اما تضمین سخت‌افزاری در برابر خرابی دیسک، کش حافظه فلش یا سیستم‌عامل آسیب‌دیده ایجاد نمی‌کند.
 */
class DurableWalSQLiteOpenHelperFactory(
    private val delegateFactory: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory()
) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val delegateCallback = configuration.callback
        val wrappedCallback = object : SupportSQLiteOpenHelper.Callback(delegateCallback.version) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                db.enableWriteAheadLogging()
                db.setForeignKeyConstraintsEnabled(true)
                applyConnectionDurabilityPragmas(db)
                delegateCallback.onConfigure(db)
            }

            override fun onCreate(db: SupportSQLiteDatabase) {
                delegateCallback.onCreate(db)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                delegateCallback.onUpgrade(db, oldVersion, newVersion)
            }

            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                delegateCallback.onDowngrade(db, oldVersion, newVersion)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                delegateCallback.onOpen(db)
                applyConnectionDurabilityPragmas(db)
            }

            override fun onCorruption(db: SupportSQLiteDatabase) {
                delegateCallback.onCorruption(db)
            }
        }

        val wrappedConfig = SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
            .name(configuration.name)
            .callback(wrappedCallback)
            .noBackupDirectory(configuration.useNoBackupDirectory)
            .allowDataLossOnRecovery(configuration.allowDataLossOnRecovery)
            .build()

        val delegateHelper = delegateFactory.create(wrappedConfig).apply {
            setWriteAheadLoggingEnabled(true)
        }

        return DurableWalSQLiteOpenHelper(delegateHelper)
    }

    private class DurableWalSQLiteOpenHelper(
        private val delegate: SupportSQLiteOpenHelper
    ) : SupportSQLiteOpenHelper {

        override val databaseName: String?
            get() = delegate.databaseName

        override fun setWriteAheadLoggingEnabled(enabled: Boolean) {
            delegate.setWriteAheadLoggingEnabled(true)
        }

        override val writableDatabase: SupportSQLiteDatabase
            get() = delegate.writableDatabase.also { db ->
                if (!db.inTransaction()) {
                    applyConnectionDurabilityPragmas(db)
                }
            }

        override val readableDatabase: SupportSQLiteDatabase
            get() = delegate.readableDatabase.also { db ->
                if (!db.inTransaction()) {
                    applyConnectionDurabilityPragmas(db)
                }
            }

        override fun close() {
            delegate.close()
        }
    }

    companion object {
        fun applyConnectionDurabilityPragmas(db: SupportSQLiteDatabase) {
            db.execSQL("PRAGMA synchronous = FULL")
            db.execSQL("PRAGMA foreign_keys = ON")
        }

        fun readDurabilityStatus(db: SupportSQLiteDatabase): DatabaseDurabilityStatus {
            val journalMode = db.query("PRAGMA journal_mode").use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
            }
            val synchronousMode = db.query("PRAGMA synchronous").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }
            val foreignKeysEnabled = db.query("PRAGMA foreign_keys").use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) == 1
            }
            return DatabaseDurabilityStatus(
                journalMode = journalMode,
                synchronousMode = synchronousMode,
                foreignKeysEnabled = foreignKeysEnabled
            )
        }
    }
}
