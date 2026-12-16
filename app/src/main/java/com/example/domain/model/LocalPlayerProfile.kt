package com.example.domain.model

/**
 * نمایه محلی بازیکن روی این دستگاه (بدون کلید خصوصی رمزنگاری یا داده ابری).
 */
data class LocalPlayerProfile(
    val displayNameFa: String,
    val avatarToken: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)
