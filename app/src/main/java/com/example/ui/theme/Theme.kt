package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

private val LightColorScheme = lightColorScheme(
    primary = PersianIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4F7),
    onPrimaryContainer = PersianIndigoDeep,
    secondary = PersianTurquoise,
    onSecondary = Color.White,
    secondaryContainer = PersianTurquoiseContainer,
    onSecondaryContainer = PersianTurquoiseDarkContainer,
    tertiary = SaffronGold,
    onTertiary = Color.White,
    tertiaryContainer = SaffronGoldContainer,
    onTertiaryContainer = SaffronGoldDarkContainer,
    error = CoralSpark,
    onError = Color.White,
    errorContainer = CoralSparkContainer,
    onErrorContainer = Color(0xFF410E0B),
    background = WarmSandBackground,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = PersianTurquoiseLight,
    onPrimary = PersianIndigoDeep,
    primaryContainer = PersianIndigoLight,
    onPrimaryContainer = Color.White,
    secondary = SaffronGoldLight,
    onSecondary = SaffronGoldDarkContainer,
    secondaryContainer = SaffronGoldDarkContainer,
    onSecondaryContainer = SaffronGoldContainer,
    tertiary = CoralSpark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF5C1E16),
    onTertiaryContainer = CoralSparkContainer,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceSecondary,
    outline = NightOutline
)

/**
 * پوسته اصلی «جمع‌بازی».
 * جهت چیدمان را همواره و بدون وابستگی به زبان سیستم‌عامل روی RTL (راست‌به‌چپ) قفل می‌کند.
 */
@Composable
fun JamBaziTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JamBaziTypography,
            shapes = JamBaziShapes,
            content = content
        )
    }
}
