package com.example.data.repository

import com.example.data.local.dao.SavedGameConfigPresetDao
import com.example.data.local.entity.SavedGameConfigPresetEntity
import com.example.data.local.entity.SavedGameConfigPresetWithEntries
import com.example.domain.model.SavedGameConfigPreset
import com.example.domain.repository.GameConfigPresetRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomGameConfigPresetRepository(
    private val dao: SavedGameConfigPresetDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : GameConfigPresetRepository {

    override fun observePresetsForGame(gameId: String): Flow<List<SavedGameConfigPreset>> {
        return dao.observePresetsForGame(gameId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeAllPresets(): Flow<List<SavedGameConfigPreset>> {
        return dao.observeAllPresets().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getPresetById(presetId: Long): SavedGameConfigPreset? = withContext(ioDispatcher) {
        dao.getPresetById(presetId)?.toDomain()
    }

    override suspend fun savePreset(
        preset: SavedGameConfigPreset,
        nowEpochMs: Long
    ): Long = withContext(ioDispatcher) {
        require(preset.gameId.isNotBlank()) { "شناسه بازی نمی‌تواند خالی باشد." }
        require(preset.presetNameFa.isNotBlank()) { "نام پیش‌تنظیم فارسی نمی‌تواند خالی باشد." }
        require(preset.configSchemaVersion >= 1) { "نسخه طرح تنظیمات باید حداقل ۱ باشد." }

        val existingCreatedAt = if (preset.id != 0L) {
            dao.getPresetById(preset.id)?.preset?.createdAtEpochMs
        } else {
            null
        }
        val createdAt = existingCreatedAt
            ?: preset.createdAtEpochMs.takeIf { it > 0L }
            ?: nowEpochMs

        val entity = SavedGameConfigPresetEntity(
            presetId = preset.id,
            gameId = preset.gameId.trim(),
            presetNameFa = preset.presetNameFa.trim(),
            configSchemaVersion = preset.configSchemaVersion,
            isDefault = preset.isDefault,
            createdAtEpochMs = createdAt,
            updatedAtEpochMs = nowEpochMs
        )
        dao.savePresetWithEntries(entity, preset.entries)
    }

    override suspend fun deletePreset(presetId: Long) = withContext(ioDispatcher) {
        dao.deletePresetById(presetId)
    }

    private fun SavedGameConfigPresetWithEntries.toDomain(): SavedGameConfigPreset {
        return SavedGameConfigPreset(
            id = preset.presetId,
            gameId = preset.gameId,
            presetNameFa = preset.presetNameFa,
            configSchemaVersion = preset.configSchemaVersion,
            isDefault = preset.isDefault,
            entries = entries.associate { it.settingKey to it.settingValue },
            createdAtEpochMs = preset.createdAtEpochMs,
            updatedAtEpochMs = preset.updatedAtEpochMs
        )
    }
}
