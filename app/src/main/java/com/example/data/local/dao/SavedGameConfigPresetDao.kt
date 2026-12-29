package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.SavedGameConfigEntryEntity
import com.example.data.local.entity.SavedGameConfigPresetEntity
import com.example.data.local.entity.SavedGameConfigPresetWithEntries
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedGameConfigPresetDao {

    @Transaction
    @Query(
        """
        SELECT * FROM saved_game_config_presets
        WHERE game_id = :gameId
        ORDER BY is_default DESC, updated_at_epoch_ms DESC, preset_id ASC
        """
    )
    fun observePresetsForGame(gameId: String): Flow<List<SavedGameConfigPresetWithEntries>>

    @Transaction
    @Query(
        """
        SELECT * FROM saved_game_config_presets
        ORDER BY is_default DESC, updated_at_epoch_ms DESC, preset_id ASC
        """
    )
    fun observeAllPresets(): Flow<List<SavedGameConfigPresetWithEntries>>

    @Transaction
    @Query("SELECT * FROM saved_game_config_presets WHERE preset_id = :presetId LIMIT 1")
    suspend fun getPresetById(presetId: Long): SavedGameConfigPresetWithEntries?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPreset(preset: SavedGameConfigPresetEntity): Long

    @Update
    suspend fun updatePreset(preset: SavedGameConfigPresetEntity): Int

    @Query("UPDATE saved_game_config_presets SET is_default = 0 WHERE game_id = :gameId")
    suspend fun clearDefaultForGame(gameId: String)

    @Query("DELETE FROM saved_game_config_entries WHERE preset_id = :presetId")
    suspend fun deleteEntriesForPreset(presetId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntries(entries: List<SavedGameConfigEntryEntity>)

    @Query("DELETE FROM saved_game_config_presets WHERE preset_id = :presetId")
    suspend fun deletePresetById(presetId: Long)

    /**
     * ذخیره اتمیک پیش‌تنظیم و تمام کلید-مقدارهای آن درون یک تراکنش واحد.
     * در صورت بروز هر خطا (مانند نقض قید یکتایی نام پیش‌تنظیم)، کل تراکنش بازگشت (rollback) می‌شود.
     */
    @Transaction
    suspend fun savePresetWithEntries(
        preset: SavedGameConfigPresetEntity,
        entries: Map<String, String>
    ): Long {
        if (preset.isDefault) {
            clearDefaultForGame(preset.gameId)
        }

        val resolvedPresetId = if (preset.presetId == 0L) {
            insertPreset(preset)
        } else {
            val updatedRows = updatePreset(preset)
            if (updatedRows == 0) {
                insertPreset(preset)
            } else {
                preset.presetId
            }
        }

        deleteEntriesForPreset(resolvedPresetId)
        if (entries.isNotEmpty()) {
            val entryEntities = entries.entries.map { (key, value) ->
                SavedGameConfigEntryEntity(
                    presetId = resolvedPresetId,
                    settingKey = key,
                    settingValue = value
                )
            }
            insertEntries(entryEntities)
        }
        return resolvedPresetId
    }
}
