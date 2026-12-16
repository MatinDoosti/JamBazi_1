package com.example.data.local.database

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JamBaziMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        JamBaziDatabase::class.java,
        emptyList(),
        DurableWalSQLiteOpenHelperFactory()
    )

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val createdDbNames = mutableListOf<String>()

    @After
    fun tearDown() {
        createdDbNames.forEach { context.deleteDatabase(it) }
        createdDbNames.clear()
    }

    @Test
    fun exportedSchemaV1_opensAndReopensThroughJamBaziDatabaseWithDataIntact() = runBlocking {
        val dbName = "schema_v1_${UUID.randomUUID()}.db"
        createdDbNames += dbName

        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO local_player_profile (profile_id, display_name_fa, avatar_token, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (1, 'آرش', 'avatar_indigo_01', 1000, 1000)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO saved_game_config_presets (preset_id, game_id, preset_name_fa, config_schema_version, is_default, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (10, 'test_contract_sample', 'دورهمی خانوادگی', 1, 1, 1100, 1100)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO saved_game_config_entries (preset_id, setting_key, setting_value)
                VALUES (10, 'rounds', '5')
                """.trimIndent()
            )
        }

        val roomDb = JamBaziDatabase.create(context, dbName)
        try {
            val durability = roomDb.readDurabilityStatus()
            assertTrue(durability.isDurableWal)

            val profile = roomDb.localPlayerProfileDao().getProfile()
            assertNotNull(profile)
            assertEquals("آرش", profile?.displayNameFa)

            val preset = roomDb.savedGameConfigPresetDao().getPresetById(10L)
            assertNotNull(preset)
            assertEquals("دورهمی خانوادگی", preset?.preset?.presetNameFa)
            assertEquals(1, preset?.entries?.size)
            assertEquals("5", preset?.entries?.first()?.settingValue)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun realisticMigrationPathV1ToV2_preservesRecordsCreatesColumnIndexAndReopens() {
        val dbName = "realistic_migration_${UUID.randomUUID()}.db"
        createdDbNames += dbName

        // ساخت پایگاه‌داده واقعی نسخه ۱ دقیقاً از فایل طرح صادرشده app/schemas/.../1.json
        helper.createDatabase(dbName, 1).use { v1Db ->
            v1Db.execSQL(
                """
                INSERT INTO local_player_profile (profile_id, display_name_fa, avatar_token, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (1, 'نیلوفر', 'avatar_gold_03', 5000, 5200)
                """.trimIndent()
            )
            v1Db.execSQL(
                """
                INSERT INTO saved_game_config_presets (preset_id, game_id, preset_name_fa, config_schema_version, is_default, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (21, 'test_contract_sample', 'پیکربندی دوستانه', 1, 1, 5300, 5400)
                """.trimIndent()
            )
            v1Db.execSQL(
                """
                INSERT INTO saved_game_config_entries (preset_id, setting_key, setting_value)
                VALUES (21, 'rounds', '6'), (21, 'fast_mode', 'true')
                """.trimIndent()
            )
        }

        // مهاجرت واقع‌گرایانه نسخه ۱ به ۲ برای آزمون مسیر تکامل غیرمخرب طرح
        val realisticMigration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    ALTER TABLE saved_game_config_presets
                    ADD COLUMN last_used_at_epoch_ms INTEGER NOT NULL DEFAULT 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_saved_game_config_presets_last_used_at_epoch_ms
                    ON saved_game_config_presets (last_used_at_epoch_ms)
                    """.trimIndent()
                )
            }
        }

        val openHelperFactory = DurableWalSQLiteOpenHelperFactory()
        val v2Helper = openHelperFactory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        fail("Existing v1 database must be upgraded via migration, not recreated")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        assertEquals(1, oldVersion)
                        assertEquals(2, newVersion)
                        realisticMigration1To2.migrate(db)
                    }
                })
                .build()
        )

        v2Helper.use { openHelper ->
            val migratedDb = openHelper.writableDatabase
            assertEquals(2, migratedDb.version)

            val columns = readColumnNames(migratedDb, "saved_game_config_presets")
            assertTrue("Expected new column last_used_at_epoch_ms", "last_used_at_epoch_ms" in columns)

            val indices = readIndexNames(migratedDb, "saved_game_config_presets")
            assertTrue("index_saved_game_config_presets_game_id_preset_name_fa" in indices)
            assertTrue("index_saved_game_config_presets_game_id_is_default" in indices)
            assertTrue("index_saved_game_config_presets_last_used_at_epoch_ms" in indices)

            val foreignKeys = readForeignKeyTables(migratedDb, "saved_game_config_entries")
            assertTrue("saved_game_config_presets" in foreignKeys)
        }

        // بازگشایی مجدد پس از مهاجرت و تأیید حفظ کامل رکوردها و وضعیت دوام
        val reopenedHelper = openHelperFactory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        fail("Reopened v2 database must not trigger onCreate")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        fail("Reopened v2 database must not trigger onUpgrade")
                    }
                })
                .build()
        )

        reopenedHelper.use { openHelper ->
            val db = openHelper.writableDatabase
            val durability = DurableWalSQLiteOpenHelperFactory.readDurabilityStatus(db)
            assertTrue(durability.isDurableWal)

            db.query("SELECT display_name_fa, avatar_token FROM local_player_profile WHERE profile_id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("نیلوفر", c.getString(0))
                assertEquals("avatar_gold_03", c.getString(1))
            }
            db.query("SELECT preset_name_fa, last_used_at_epoch_ms FROM saved_game_config_presets WHERE preset_id = 21").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("پیکربندی دوستانه", c.getString(0))
                assertEquals(0L, c.getLong(1))
            }
            db.query("SELECT COUNT(*) FROM saved_game_config_entries WHERE preset_id = 21").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(2, c.getInt(0))
            }
        }
    }

    @Test
    fun missingMigrationPath_throwsIllegalStateExceptionAndNeverDestroysUserData() = runBlocking {
        val dbName = "no_destructive_fallback_${UUID.randomUUID()}.db"
        createdDbNames += dbName

        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO local_player_profile (profile_id, display_name_fa, avatar_token, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES (1, 'کیان', 'avatar_coral_04', 9000, 9000)
                """.trimIndent()
            )
            // شبیه‌سازی ناسازگاری نسخه بدون وجود Migration ثبت‌شده
            db.version = 2
        }

        val mismatchedRoomDb = JamBaziDatabase.create(context, dbName)
        try {
            mismatchedRoomDb.localPlayerProfileDao().getProfile()
            fail("Opening a mismatched schema version without Migration must fail instead of wiping data")
        } catch (_: IllegalStateException) {
            // رفتار صحیح: هیچ fallbackToDestructiveMigration وجود ندارد
        } finally {
            mismatchedRoomDb.close()
        }

        // تأیید اینکه داده‌های کاربر به‌صورت خاموش پاک نشده‌اند
        val verifyHelper = DurableWalSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        verifyHelper.use { openHelper ->
            openHelper.writableDatabase
                .query("SELECT display_name_fa FROM local_player_profile WHERE profile_id = 1")
                .use { cursor ->
                    assertTrue("Existing user row must remain intact after migration refusal", cursor.moveToFirst())
                    assertEquals("کیان", cursor.getString(0))
                }
        }
    }

    private fun readColumnNames(db: SupportSQLiteDatabase, tableName: String): Set<String> {
        val names = mutableSetOf<String>()
        db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
            val nameIdx = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                names += cursor.getString(nameIdx)
            }
        }
        return names
    }

    private fun readIndexNames(db: SupportSQLiteDatabase, tableName: String): Set<String> {
        val names = mutableSetOf<String>()
        db.query("PRAGMA index_list(`$tableName`)").use { cursor ->
            val nameIdx = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                names += cursor.getString(nameIdx)
            }
        }
        return names
    }

    private fun readForeignKeyTables(db: SupportSQLiteDatabase, tableName: String): Set<String> {
        val tables = mutableSetOf<String>()
        db.query("PRAGMA foreign_key_list(`$tableName`)").use { cursor ->
            val tableIdx = cursor.getColumnIndexOrThrow("table")
            while (cursor.moveToNext()) {
                tables += cursor.getString(tableIdx)
            }
        }
        return tables
    }
}
