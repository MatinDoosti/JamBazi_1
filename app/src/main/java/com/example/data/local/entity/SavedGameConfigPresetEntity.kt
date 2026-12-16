package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_game_config_presets",
    indices = [
        Index(
            value = ["game_id", "preset_name_fa"],
            unique = true,
            name = "index_saved_game_config_presets_game_id_preset_name_fa"
        ),
        Index(
            value = ["game_id", "is_default"],
            name = "index_saved_game_config_presets_game_id_is_default"
        )
    ]
)
data class SavedGameConfigPresetEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "preset_id")
    val presetId: Long = 0L,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "preset_name_fa")
    val presetNameFa: String,
    @ColumnInfo(name = "config_schema_version")
    val configSchemaVersion: Int,
    @ColumnInfo(name = "is_default")
    val isDefault: Boolean,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
