package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class SavedGameConfigPresetWithEntries(
    @Embedded
    val preset: SavedGameConfigPresetEntity,
    @Relation(
        parentColumn = "preset_id",
        entityColumn = "preset_id"
    )
    val entries: List<SavedGameConfigEntryEntity>
)
