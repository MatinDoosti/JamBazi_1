package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.data.local.entity.LocalPlayerProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalPlayerProfileDao {
    @Query("SELECT * FROM local_player_profile WHERE profile_id = :profileId LIMIT 1")
    fun observeProfile(profileId: Int = LocalPlayerProfileEntity.SINGLETON_PROFILE_ID): Flow<LocalPlayerProfileEntity?>

    @Query("SELECT * FROM local_player_profile WHERE profile_id = :profileId LIMIT 1")
    suspend fun getProfile(profileId: Int = LocalPlayerProfileEntity.SINGLETON_PROFILE_ID): LocalPlayerProfileEntity?

    @Upsert
    suspend fun upsert(profile: LocalPlayerProfileEntity)

    @Query("DELETE FROM local_player_profile")
    suspend fun deleteAll()
}
