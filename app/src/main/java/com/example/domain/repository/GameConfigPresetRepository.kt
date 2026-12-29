package com.example.domain.repository

import com.example.domain.model.SavedGameConfigPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface GameConfigPresetRepository {
    fun observePresetsForGame(gameId: String): Flow<List<SavedGameConfigPreset>>
    fun observeAllPresets(): Flow<List<SavedGameConfigPreset>> = flowOf(emptyList())
    suspend fun getPresetById(presetId: Long): SavedGameConfigPreset?
    suspend fun savePreset(
        preset: SavedGameConfigPreset,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long
    suspend fun deletePreset(presetId: Long)
}
