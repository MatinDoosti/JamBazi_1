package com.example.domain.repository

import com.example.domain.model.LocalPlayerProfile
import kotlinx.coroutines.flow.Flow

interface LocalPlayerProfileRepository {
    fun observeProfile(): Flow<LocalPlayerProfile?>
    suspend fun getProfile(): LocalPlayerProfile?
    suspend fun saveProfile(
        displayNameFa: String,
        avatarToken: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): LocalPlayerProfile
    suspend fun clearProfile()
}
