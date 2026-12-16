package com.example.ui.home

import com.example.core.gameapi.GameMetadata
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.AppThemeMode

/**
 * دیالوگ‌های پیش‌نمایش در فاز ۱ (بدون پیاده‌سازی واقعی اتاق یا شبکه).
 */
enum class HomePlaceholderDialog {
    CREATE_ROOM,
    JOIN_ROOM
}

/**
 * وضعیت یکپارچه پوسته برنامه در فاز ۱.
 */
data class HomeUiState(
    val catalogGames: List<GameMetadata> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val destination: AppDestination = AppDestination.Home,
    val activePlaceholderDialog: HomePlaceholderDialog? = null
)
