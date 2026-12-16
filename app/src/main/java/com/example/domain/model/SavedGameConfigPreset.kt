package com.example.domain.model

/**
 * پیش‌تنظیم ذخیره‌شده محلی برای یک پلاگین بازی.
 * فراداده ایستای بازی در [com.example.core.gameapi.GameRegistry] می‌ماند و اینجا تنها تنظیمات انتخابی کاربر نگهداری می‌شود.
 */
data class SavedGameConfigPreset(
    val id: Long = 0L,
    val gameId: String,
    val presetNameFa: String,
    val configSchemaVersion: Int,
    val isDefault: Boolean = false,
    val entries: Map<String, String> = emptyMap(),
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)
