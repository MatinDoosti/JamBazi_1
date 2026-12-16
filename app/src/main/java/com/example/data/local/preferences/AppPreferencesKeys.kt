package com.example.data.local.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * کلیدهای تایپ‌شده برای تنظیمات سبک و غیرحساس برنامه در DataStore Preferences.
 * هرگز نباید گذرواژه، کلید خصوصی رمزنگاری، راز اتاق یا پاسخ مخفی بازی در این فایل ذخیره شود.
 */
object AppPreferencesKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
}
