package com.example.domain.model

import com.example.ui.theme.AppThemeMode

/**
 * تنظیمات سطح برنامه که در DataStore Preferences ذخیره می‌شوند.
 * هیچ داده حساس بازی، کلید امنیتی یا راز اتاق در این مدل قرار نمی‌گیرد.
 */
data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)
