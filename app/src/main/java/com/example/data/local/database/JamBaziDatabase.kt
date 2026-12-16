package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.LocalPlayerProfileDao
import com.example.data.local.dao.SavedGameConfigPresetDao
import com.example.data.local.entity.LocalPlayerProfileEntity
import com.example.data.local.entity.SavedGameConfigEntryEntity
import com.example.data.local.entity.SavedGameConfigPresetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پایگاه‌داده محلی آفلاین «جمع‌بازی» مبتنی بر Room + SQLite WAL + `PRAGMA synchronous = FULL`.
 *
 * در فاز ۲ تنها شامل جداول پایه محلی (نمایه بازیکن محلی و پیش‌تنظیم‌های ذخیره‌شده بازی‌ها) است
 * و هیچ جدول موقت UI، داده متای استاتیک پلاگین، لاگ Raft یا وضعیت اتاق آنلاین در آن قرار ندارد.
 */
@Database(
    entities = [
        LocalPlayerProfileEntity::class,
        SavedGameConfigPresetEntity::class,
        SavedGameConfigEntryEntity::class
    ],
    version = JamBaziDatabaseMigrations.CURRENT_SCHEMA_VERSION,
    exportSchema = true
)
abstract class JamBaziDatabase : RoomDatabase() {

    abstract fun localPlayerProfileDao(): LocalPlayerProfileDao
    abstract fun savedGameConfigPresetDao(): SavedGameConfigPresetDao

    suspend fun readDurabilityStatus(): DatabaseDurabilityStatus = withContext(Dispatchers.IO) {
        DurableWalSQLiteOpenHelperFactory.readDurabilityStatus(openHelper.writableDatabase)
    }

    companion object {
        const val DATABASE_NAME: String = "jambazi_local.db"

        fun create(
            context: Context,
            databaseName: String = DATABASE_NAME
        ): JamBaziDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                JamBaziDatabase::class.java,
                databaseName
            )
                .openHelperFactory(DurableWalSQLiteOpenHelperFactory())
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(*JamBaziDatabaseMigrations.ALL)
                // هیچ‌گونه fallbackToDestructiveMigration() هرگز نباید اضافه شود.
                .build()
        }
    }
}
