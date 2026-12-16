package com.example.data.repository

import com.example.data.local.dao.LocalPlayerProfileDao
import com.example.data.local.entity.LocalPlayerProfileEntity
import com.example.domain.model.LocalPlayerProfile
import com.example.domain.repository.LocalPlayerProfileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomLocalPlayerProfileRepository(
    private val dao: LocalPlayerProfileDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : LocalPlayerProfileRepository {

    override fun observeProfile(): Flow<LocalPlayerProfile?> {
        return dao.observeProfile().map { entity -> entity?.toDomain() }
    }

    override suspend fun getProfile(): LocalPlayerProfile? = withContext(ioDispatcher) {
        dao.getProfile()?.toDomain()
    }

    override suspend fun saveProfile(
        displayNameFa: String,
        avatarToken: String,
        nowEpochMs: Long
    ): LocalPlayerProfile = withContext(ioDispatcher) {
        val trimmedName = displayNameFa.trim()
        require(trimmedName.isNotEmpty()) { "نام نمایشی فارسی بازیکن نمی‌تواند خالی باشد." }
        val trimmedAvatar = avatarToken.trim()
        require(trimmedAvatar.isNotEmpty()) { "شناسه آواتار نمی‌تواند خالی باشد." }

        val existing = dao.getProfile()
        val createdAt = existing?.createdAtEpochMs ?: nowEpochMs
        val entity = LocalPlayerProfileEntity(
            profileId = LocalPlayerProfileEntity.SINGLETON_PROFILE_ID,
            displayNameFa = trimmedName,
            avatarToken = trimmedAvatar,
            createdAtEpochMs = createdAt,
            updatedAtEpochMs = nowEpochMs
        )
        dao.upsert(entity)
        entity.toDomain()
    }

    override suspend fun clearProfile() = withContext(ioDispatcher) {
        dao.deleteAll()
    }

    private fun LocalPlayerProfileEntity.toDomain(): LocalPlayerProfile = LocalPlayerProfile(
        displayNameFa = displayNameFa,
        avatarToken = avatarToken,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}
