package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_player_profile")
data class LocalPlayerProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "profile_id")
    val profileId: Int = SINGLETON_PROFILE_ID,
    @ColumnInfo(name = "display_name_fa")
    val displayNameFa: String,
    @ColumnInfo(name = "avatar_token")
    val avatarToken: String,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
) {
    companion object {
        const val SINGLETON_PROFILE_ID: Int = 1
    }
}
