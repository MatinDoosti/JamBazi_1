package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "saved_game_config_entries",
    primaryKeys = ["preset_id", "setting_key"],
    foreignKeys = [
        ForeignKey(
            entity = SavedGameConfigPresetEntity::class,
            parentColumns = ["preset_id"],
            childColumns = ["preset_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["preset_id"],
            name = "index_saved_game_config_entries_preset_id"
        )
    ]
)
data class SavedGameConfigEntryEntity(
    @ColumnInfo(name = "preset_id")
    val presetId: Long,
    @ColumnInfo(name = "setting_key")
    val settingKey: String,
    @ColumnInfo(name = "setting_value")
    val settingValue: String
)
