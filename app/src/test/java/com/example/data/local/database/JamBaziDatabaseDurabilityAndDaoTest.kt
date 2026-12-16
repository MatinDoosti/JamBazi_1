package com.example.data.local.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.RoomGameConfigPresetRepository
import com.example.data.repository.RoomLocalPlayerProfileRepository
import com.example.domain.model.SavedGameConfigPreset
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JamBaziDatabaseDurabilityAndDaoTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val createdDbNames = mutableListOf<String>()
    private val openedDatabases = mutableListOf<JamBaziDatabase>()

    private fun openNewDatabase(name: String = "test_jambazi_${UUID.randomUUID()}.db"): JamBaziDatabase {
        if (name !in createdDbNames) {
            createdDbNames += name
        }
        return JamBaziDatabase.create(context, name).also { openedDatabases += it }
    }

    @After
    fun tearDown() {
        openedDatabases.forEach { db ->
            if (db.isOpen) db.close()
        }
        openedDatabases.clear()
        createdDbNames.forEach { name ->
            context.deleteDatabase(name)
        }
        createdDbNames.clear()
    }

    @Test
    fun walAndSynchronousFull_areActiveOnInitialOpenAfterResetAttemptAndAfterReopen() = runBlocking {
        val dbName = "durability_${UUID.randomUUID()}.db"
        val db1 = openNewDatabase(dbName)

        val initialStatus = db1.readDurabilityStatus()
        assertTrue("Expected journal_mode=wal, got ${initialStatus.journalMode}", initialStatus.isWalEnabled)
        assertEquals(DatabaseDurabilityStatus.SYNCHRONOUS_FULL, initialStatus.synchronousMode)
        assertTrue("Expected PRAGMA foreign_keys=ON", initialStatus.foreignKeysEnabled)
        assertTrue(initialStatus.isDurableWal)

        // شبیه‌سازی تغییر ناخواسته روی اتصال و بررسی بازنشانی خودکار به FULL در دریافت مجدد اتصال
        db1.openHelper.writableDatabase.execSQL("PRAGMA synchronous = NORMAL")
        val reEnforcedStatus = db1.readDurabilityStatus()
        assertEquals(DatabaseDurabilityStatus.SYNCHRONOUS_FULL, reEnforcedStatus.synchronousMode)

        db1.close()

        val db2 = openNewDatabase(dbName)
        val reopenedStatus = db2.readDurabilityStatus()
        assertTrue(reopenedStatus.isWalEnabled)
        assertEquals(DatabaseDurabilityStatus.SYNCHRONOUS_FULL, reopenedStatus.synchronousMode)
        assertTrue(reopenedStatus.foreignKeysEnabled)
        assertTrue(reopenedStatus.isDurableWal)
    }

    @Test
    fun emptyDatabase_startsCleanlyWithNoProfileAndNoPresets() = runBlocking {
        val db = openNewDatabase()
        val profileRepo = RoomLocalPlayerProfileRepository(db.localPlayerProfileDao())
        val presetRepo = RoomGameConfigPresetRepository(db.savedGameConfigPresetDao())

        assertNull(profileRepo.getProfile())
        assertNull(profileRepo.observeProfile().first())
        assertTrue(presetRepo.observePresetsForGame("esm_famil").first().isEmpty())
    }

    @Test
    fun localPlayerProfile_insertUpdateObserveDeleteAndSurviveReopen() = runBlocking {
        val dbName = "profile_${UUID.randomUUID()}.db"
        val db1 = openNewDatabase(dbName)
        val repo1 = RoomLocalPlayerProfileRepository(db1.localPlayerProfileDao())

        val created = repo1.saveProfile(
            displayNameFa = "سارا",
            avatarToken = "avatar_turquoise_01",
            nowEpochMs = 1_000L
        )
        assertEquals("سارا", created.displayNameFa)
        assertEquals(1_000L, created.createdAtEpochMs)
        assertEquals(1_000L, created.updatedAtEpochMs)
        assertEquals(created, repo1.observeProfile().first())

        val updated = repo1.saveProfile(
            displayNameFa = "سارا احمدی",
            avatarToken = "avatar_saffron_02",
            nowEpochMs = 2_500L
        )
        assertEquals("سارا احمدی", updated.displayNameFa)
        assertEquals(1_000L, updated.createdAtEpochMs)
        assertEquals(2_500L, updated.updatedAtEpochMs)

        db1.close()

        val db2 = openNewDatabase(dbName)
        val repo2 = RoomLocalPlayerProfileRepository(db2.localPlayerProfileDao())
        val reopened = repo2.getProfile()
        assertNotNull(reopened)
        assertEquals("سارا احمدی", reopened?.displayNameFa)
        assertEquals("avatar_saffron_02", reopened?.avatarToken)
        assertEquals(1_000L, reopened?.createdAtEpochMs)
        assertEquals(2_500L, reopened?.updatedAtEpochMs)

        repo2.clearProfile()
        assertNull(repo2.observeProfile().first())
    }

    @Test
    fun savedGameConfigPreset_crudFlowOrderingUpdateAndCascadeDelete() = runBlocking {
        val dbName = "presets_${UUID.randomUUID()}.db"
        val db = openNewDatabase(dbName)
        val repo = RoomGameConfigPresetRepository(db.savedGameConfigPresetDao())

        val firstId = repo.savePreset(
            SavedGameConfigPreset(
                gameId = "test_contract_sample",
                presetNameFa = "تنظیم عادی",
                configSchemaVersion = 1,
                isDefault = true,
                entries = mapOf("rounds" to "3", "fast_mode" to "false")
            ),
            nowEpochMs = 100L
        )

        val secondId = repo.savePreset(
            SavedGameConfigPreset(
                gameId = "test_contract_sample",
                presetNameFa = "حالت سریع",
                configSchemaVersion = 1,
                isDefault = true,
                entries = mapOf("rounds" to "5", "fast_mode" to "true")
            ),
            nowEpochMs = 200L
        )

        val presets = repo.observePresetsForGame("test_contract_sample").first()
        assertEquals(2, presets.size)
        // پیش‌تنظیم پیش‌فرض باید اول فهرست باشد و پیش‌فرض قبلی به‌طور خودکار پاک شده باشد
        assertEquals(secondId, presets[0].id)
        assertTrue(presets[0].isDefault)
        assertEquals(mapOf("rounds" to "5", "fast_mode" to "true"), presets[0].entries)
        assertEquals(firstId, presets[1].id)
        assertEquals(false, presets[1].isDefault)

        // به‌روزرسانی مقادیر یک پیش‌تنظیم موجود
        repo.savePreset(
            presets[0].copy(entries = mapOf("rounds" to "7", "fast_mode" to "true")),
            nowEpochMs = 300L
        )
        val reloaded = repo.getPresetById(secondId)
        assertEquals(mapOf("rounds" to "7", "fast_mode" to "true"), reloaded?.entries)
        assertEquals(200L, reloaded?.createdAtEpochMs)
        assertEquals(300L, reloaded?.updatedAtEpochMs)

        // حذف والد باید رکوردهای فرزند در saved_game_config_entries را با CASCADE پاک کند
        repo.deletePreset(secondId)
        assertNull(repo.getPresetById(secondId))

        val orphanedEntryCount = db.openHelper.writableDatabase
            .query("SELECT COUNT(*) FROM saved_game_config_entries WHERE preset_id = $secondId")
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
        assertEquals(0, orphanedEntryCount)
    }

    @Test
    fun savePresetTransaction_rollsBackAtomicallyWhenUniqueConstraintFails() = runBlocking {
        val db = openNewDatabase()
        val repo = RoomGameConfigPresetRepository(db.savedGameConfigPresetDao())

        val existingId = repo.savePreset(
            SavedGameConfigPreset(
                gameId = "test_contract_sample",
                presetNameFa = "پیکربندی دورهمی",
                configSchemaVersion = 1,
                isDefault = true,
                entries = mapOf("rounds" to "4")
            ),
            nowEpochMs = 100L
        )

        try {
            repo.savePreset(
                SavedGameConfigPreset(
                    gameId = "test_contract_sample",
                    presetNameFa = "پیکربندی دورهمی",
                    configSchemaVersion = 1,
                    isDefault = true,
                    entries = mapOf("rounds" to "9")
                ),
                nowEpochMs = 200L
            )
            fail("Expected SQLiteConstraintException for duplicate (game_id, preset_name_fa)")
        } catch (_: SQLiteConstraintException) {
            // مورد انتظار
        }

        // چون clearDefaultForGame پیش از insertPreset اجرا می‌شود، بازگشت اتمیک تراکنش باید isDefault قبلی را حفظ کرده باشد
        val intactPreset = repo.getPresetById(existingId)
        assertNotNull(intactPreset)
        assertTrue("Transaction rollback must preserve previous default flag", intactPreset!!.isDefault)
        assertEquals(mapOf("rounds" to "4"), intactPreset.entries)
    }
}
