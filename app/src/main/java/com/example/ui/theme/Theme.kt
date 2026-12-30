package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * وضعیت واقعی حالت تیره/روشن در داخل «جمع‌بازی» (مستقل از تم سیستم‌عامل پس از جابه‌جایی دستی کاربر).
 */
val LocalJamBaziIsDarkTheme = compositionLocalOf { true }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0E6B53),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4EFE6),
    onPrimaryContainer = Color(0xFF073B2D),
    secondary = Color(0xFFB37D16),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E7C3),
    onSecondaryContainer = Color(0xFF473004),
    tertiary = Color(0xFF1F5D8C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E8F7),
    onTertiaryContainer = Color(0xFF0B2E4A),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF5EFE3),
    onBackground = Color(0xFF231A12),
    surface = Color(0xFFFFFBF4),
    onSurface = Color(0xFF231A12),
    surfaceVariant = Color(0xFFECE2D0),
    onSurfaceVariant = Color(0xFF5D4C3B),
    outline = Color(0xFFC5B191),
    outlineVariant = Color(0xFFDCD0BA)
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
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalJamBaziIsDarkTheme provides useDarkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JamBaziTypography,
            shapes = JamBaziShapes,
            content = content
        )
    }
}
