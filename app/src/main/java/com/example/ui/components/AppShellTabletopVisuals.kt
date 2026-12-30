package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.domain.model.TableThemeOverride
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * حالات اتمسفر میز فیزیکی برای پوسته‌های ناوبری جمع‌بازی (خانه، لابی و پرده تحویل گوشی).
 */
internal enum class AppShellSalonMood {
    ROYAL_PARLOR,
    LAN_LOBBY,
    SEALED_DOSSIER,
}

/**
 * پالت هماهنگ چوب گردوی کنده‌کاری‌شده، زه برنجی دوبل و مخمل سالن‌های جمع‌بازی (حالت تیره).
 */
internal object AppShellSalonPalette {
    val WalnutDeep = Color(0xFF140D09)
    val WalnutPanel = Color(0xEE1E1510)
    val WalnutCard = Color(0xF01B1410)
    val WalnutInner = Color(0xEC130E0B)
    val WalnutOverlay = Color(0xF51A130F)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF7A5319)

    val IvoryText = Color(0xFFFFF8EB)
    val MutedCream = Color(0xFFD7CEBC)
    val EmeraldGlow = Color(0xFF10B981)
    val SapphireGlow = Color(0xFF38BDF8)
    val CrimsonSealTop = Color(0xFFB91C1C)
    val CrimsonSealDeep = Color(0xFF6B1014)
    val CrimsonAccent = Color(0xFFF87171)

    // Royal Parlor (Home Screen)
    val ParlorCenter = Color(0xFF183D38)
    val ParlorMid = Color(0xFF0E2524)
    val ParlorEdge = Color(0xFF071314)
    val ParlorGlow = Color(0x3CFDE68A)

    // LAN Room Lobby
    val LobbyCenter = Color(0xFF173540)
    val LobbyMid = Color(0xFF0E212B)
    val LobbyEdge = Color(0xFF061117)
    val LobbyGlow = Color(0x3438BDF8)

    // Sealed Dossier (Pass-and-Play Privacy Handoff Curtain)
    val DossierCenter = Color(0xFF1E1C36)
    val DossierMid = Color(0xFF111022)
    val DossierEdge = Color(0xFF080710)
    val DossierGlow = Color(0x3AD4A24C)
}

/**
 * پالت روشن عاجی و کاغذ پوستی گرم برای سالن‌های جمع‌بازی (حالت روشن با کنتراست بالا).
 */
internal object AppShellLightPalette {
    val BaseBackground = Color(0xFFF3ECE0)
    val PanelSurface = Color(0xFFFFFBF4)
    val CardSurface = Color(0xFFFCF7EE)
    val InnerSurface = Color(0xFFEDE4D4)
    val OverlaySurface = Color(0xFFFFFCF7)

    val AccentGold = Color(0xFFB37D16)
    val AccentGoldDeep = Color(0xFF7A5310)
    val AccentEmerald = Color(0xFF0E6B53)
    val AccentSapphire = Color(0xFF1F5D8C)

    val InkPrimary = Color(0xFF231A12)
    val InkSecondary = Color(0xFF5D4C3B)

    // Royal Parlor (Home Screen Light)
    val ParlorCenter = Color(0xFFFCF7EE)
    val ParlorMid = Color(0xFFF3EADF)
    val ParlorEdge = Color(0xFFE5D8C5)
    val ParlorGlow = Color(0x33D4A24C)

    // LAN Room Lobby Light
    val LobbyCenter = Color(0xFFF5F8FA)
    val LobbyMid = Color(0xFFE9EFF4)
    val LobbyEdge = Color(0xFFD8E3EC)
    val LobbyGlow = Color(0x261F5D8C)

    // Sealed Dossier Light
    val DossierCenter = Color(0xFFF4F1F9)
    val DossierMid = Color(0xFFE9E4F2)
    val DossierEdge = Color(0xFFDCD5E9)
    val DossierGlow = Color(0x267C3AED)
}

/**
 * رنگ‌های داینامیک پوسته بر اساس تم واقعی روشن/تیره برنامه.
 */
@Composable
internal fun shellPanelColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.WalnutPanel else AppShellLightPalette.PanelSurface

@Composable
internal fun shellCardColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.WalnutCard else AppShellLightPalette.CardSurface

@Composable
internal fun shellPrimaryTextColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.IvoryText else AppShellLightPalette.InkPrimary

@Composable
internal fun shellSecondaryTextColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.MutedCream else AppShellLightPalette.InkSecondary

@Composable
internal fun shellInnerColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.WalnutInner else AppShellLightPalette.InnerSurface

@Composable
internal fun shellOverlayColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.WalnutOverlay else AppShellLightPalette.OverlaySurface

@Composable
internal fun shellAccentColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.BrassBright else AppShellLightPalette.AccentGold

@Composable
internal fun shellAccentDeepColor(): Color =
    if (LocalJamBaziIsDarkTheme.current) AppShellSalonPalette.BrassMid else AppShellLightPalette.AccentGoldDeep

@Composable
internal fun shellBrassBorderColor(alpha: Float = 0.55f): Color =
    if (LocalJamBaziIsDarkTheme.current) {
        AppShellSalonPalette.BrassMid.copy(alpha = alpha)
    } else {
        AppShellLightPalette.AccentGold.copy(alpha = (alpha * 0.72f).coerceIn(0f, 1f))
    }

/**
 * ایزوله‌سازی عددی/کدی LTR درون متن فارسی RTL برای جلوگیری از به‌هم‌ریختگی ترتیب کاراکترها.
 */
internal fun shellBidiIsolate(text: String): String = "\u2066$text\u2069"

/**
 * تایپوگرافی فشرده و تراز فارسی بدون padding اضافه فونت، همراه با گزینه اعداد هم‌عرض.
 */
internal fun shellTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit = base.fontSize,
    lineHeight: TextUnit = base.lineHeight,
    tabularNums: Boolean = false
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

/**
 * گرادیانت برنجی کهنه برای کادر کارت‌ها و پانل‌های پوسته‌های ناوبری.
 */
internal fun shellBrassBorderBrush(alpha: Float = 0.85f): Brush = Brush.linearGradient(
    colors = listOf(
        AppShellSalonPalette.BrassBright.copy(alpha = alpha),
        AppShellSalonPalette.BrassMid.copy(alpha = alpha * 0.78f),
        AppShellSalonPalette.BrassDeep.copy(alpha = alpha * 0.82f),
        AppShellSalonPalette.BrassMid.copy(alpha = alpha * 0.90f),
    )
)

/**
 * پالت تاریک کنتراست‌بالای چوب گردو و برنج کهنه برای خوانایی کامل تمام کارت‌ها، فیلدها،
 * کلیدها و دکمه‌های Material 3 روی پس‌زمینه میز فیزیکی.
 */
internal fun shellSalonDarkColorScheme(): androidx.compose.material3.ColorScheme =
    androidx.compose.material3.darkColorScheme(
        primary = AppShellSalonPalette.BrassBright,
        onPrimary = AppShellSalonPalette.WalnutDeep,
        primaryContainer = Color(0xFF283A3B),
        onPrimaryContainer = AppShellSalonPalette.BrassBright,
        secondary = Color(0xFF6EE7B7),
        onSecondary = Color(0xFF062C1E),
        secondaryContainer = Color(0xFF163A30),
        onSecondaryContainer = Color(0xFFA7F3D0),
        tertiary = Color(0xFF7DD3FC),
        onTertiary = Color(0xFF082230),
        tertiaryContainer = Color(0xFF173140),
        onTertiaryContainer = Color(0xFFBAE6FD),
        background = AppShellSalonPalette.WalnutDeep,
        onBackground = AppShellSalonPalette.IvoryText,
        surface = AppShellSalonPalette.WalnutPanel,
        onSurface = AppShellSalonPalette.IvoryText,
        surfaceVariant = Color(0xFF282019),
        onSurfaceVariant = AppShellSalonPalette.MutedCream,
        outline = AppShellSalonPalette.BrassMid.copy(alpha = 0.55f),
        outlineVariant = AppShellSalonPalette.BrassMid.copy(alpha = 0.28f),
        error = AppShellSalonPalette.CrimsonAccent,
        onError = Color(0xFF2B0608),
        errorContainer = Color(0xFF4B1418),
        onErrorContainer = Color(0xFFFECACA),
    )

/**
 * پالت روشن عاجی و کاغذ پوستی گرم برای صفحات پوسته، لابی و تنظیمات.
 */
internal fun shellSalonLightColorScheme(): androidx.compose.material3.ColorScheme =
    androidx.compose.material3.lightColorScheme(
        primary = AppShellLightPalette.AccentEmerald,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD4EFE6),
        onPrimaryContainer = Color(0xFF073B2D),
        secondary = AppShellLightPalette.AccentGold,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF6E7C3),
        onSecondaryContainer = Color(0xFF473004),
        tertiary = AppShellLightPalette.AccentSapphire,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD6E8F7),
        onTertiaryContainer = Color(0xFF0B2E4A),
        background = AppShellLightPalette.BaseBackground,
        onBackground = AppShellLightPalette.InkPrimary,
        surface = AppShellLightPalette.PanelSurface,
        onSurface = AppShellLightPalette.InkPrimary,
        surfaceVariant = AppShellLightPalette.InnerSurface,
        onSurfaceVariant = AppShellLightPalette.InkSecondary,
        outline = Color(0xFFC5B191),
        outlineVariant = Color(0xFFDCD0BA),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
    )

internal fun shellSalonColorScheme(isDark: Boolean): androidx.compose.material3.ColorScheme =
    if (isDark) shellSalonDarkColorScheme() else shellSalonLightColorScheme()

/**
 * پس‌زمینه ثابت و اختصاصی پوسته‌های ناوبری جمع‌بازی (خانه، لابی و تنظیمات).
 * به‌صورت پیش‌فرض به [TableThemeOverride] داخل بازی وابسته نیست تا تغییر تم میز هرگز
 * پس‌زمینه صفحه خانه یا لابی را دگرگون نکند.
 */
@Composable
internal fun AppShellTabletopSurface(
    mood: AppShellSalonMood,
    modifier: Modifier = Modifier,
    respectTableThemeOverride: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (respectTableThemeOverride && overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = when (mood) {
                AppShellSalonMood.ROYAL_PARLOR -> GameSurfaceTheme.ROYAL_PARLOR
                AppShellSalonMood.LAN_LOBBY -> GameSurfaceTheme.PERSIAN_TERMEH_NAVY
                AppShellSalonMood.SEALED_DOSSIER -> GameSurfaceTheme.NOIR_NIGHT
            },
            modifier = modifier.fillMaxSize(),
            respectTableThemeOverride = true,
            showInnerTrim = true,
            content = content
        )
        return
    }

    val (center, mid, edge, glow) = if (isDark) {
        when (mood) {
            AppShellSalonMood.ROYAL_PARLOR -> QuadColors(
                AppShellSalonPalette.ParlorCenter,
                AppShellSalonPalette.ParlorMid,
                AppShellSalonPalette.ParlorEdge,
                AppShellSalonPalette.ParlorGlow
            )
            AppShellSalonMood.LAN_LOBBY -> QuadColors(
                AppShellSalonPalette.LobbyCenter,
                AppShellSalonPalette.LobbyMid,
                AppShellSalonPalette.LobbyEdge,
                AppShellSalonPalette.LobbyGlow
            )
            AppShellSalonMood.SEALED_DOSSIER -> QuadColors(
                AppShellSalonPalette.DossierCenter,
                AppShellSalonPalette.DossierMid,
                AppShellSalonPalette.DossierEdge,
                AppShellSalonPalette.DossierGlow
            )
        }
    } else {
        when (mood) {
            AppShellSalonMood.ROYAL_PARLOR -> QuadColors(
                AppShellLightPalette.ParlorCenter,
                AppShellLightPalette.ParlorMid,
                AppShellLightPalette.ParlorEdge,
                AppShellLightPalette.ParlorGlow
            )
            AppShellSalonMood.LAN_LOBBY -> QuadColors(
                AppShellLightPalette.LobbyCenter,
                AppShellLightPalette.LobbyMid,
                AppShellLightPalette.LobbyEdge,
                AppShellLightPalette.LobbyGlow
            )
            AppShellSalonMood.SEALED_DOSSIER -> QuadColors(
                AppShellLightPalette.DossierCenter,
                AppShellLightPalette.DossierMid,
                AppShellLightPalette.DossierEdge,
                AppShellLightPalette.DossierGlow
            )
        }
    }

    val baseBg = if (isDark) AppShellSalonPalette.WalnutDeep else AppShellLightPalette.BaseBackground
    val trimOuterAlpha = if (isDark) 0.70f else 0.55f
    val trimInnerColor = if (isDark) {
        AppShellSalonPalette.BrassBright.copy(alpha = 0.22f)
    } else {
        AppShellLightPalette.AccentGold.copy(alpha = 0.26f)
    }
    val filigreeColor = if (isDark) {
        AppShellSalonPalette.BrassBright.copy(alpha = 0.28f)
    } else {
        AppShellLightPalette.AccentGoldDeep.copy(alpha = 0.30f)
    }
    val topVignetteAlpha = if (isDark) 0.28f else 0.04f
    val bottomVignetteAlpha = if (isDark) 0.36f else 0.08f
    val rivetFill = if (isDark) {
        AppShellSalonPalette.BrassBright.copy(alpha = 0.78f)
    } else {
        AppShellLightPalette.AccentGold.copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val outerInset = 5.dp.toPx()
                    val innerInset = 11.dp.toPx()
                    val outerRadius = 18.dp.toPx()
                    val innerRadius = 13.dp.toPx()
                    val rivetOffset = 20.dp.toPx()
                    val rivetRadius = 2.6.dp.toPx()
                    val filigreeLen = 18.dp.toPx()

                    val feltBrush = Brush.radialGradient(
                        colors = listOf(center, mid, edge),
                        center = Offset(w * 0.5f, h * 0.38f),
                        radius = maxOf(w, h) * 0.85f
                    )
                    val warmHaloBrush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.30f),
                        radius = minOf(w, h) * 0.68f
                    )
                    val outerBrassBrush = Brush.linearGradient(
                        colors = listOf(
                            AppShellSalonPalette.BrassBright.copy(alpha = trimOuterAlpha),
                            AppShellSalonPalette.BrassMid.copy(alpha = trimOuterAlpha * 0.62f),
                            AppShellSalonPalette.BrassDeep.copy(alpha = trimOuterAlpha * 0.72f),
                            AppShellSalonPalette.BrassMid.copy(alpha = trimOuterAlpha * 0.82f),
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val dashedSeal = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    val outerStroke = Stroke(width = 1.6.dp.toPx())
                    val innerStroke = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = if (mood == AppShellSalonMood.SEALED_DOSSIER) dashedSeal else null
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = topVignetteAlpha),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = bottomVignetteAlpha)
                        )
                    )
                    val cornerPath = Path().apply {
                        val inset = 15.dp.toPx()
                        moveTo(inset, inset + filigreeLen)
                        lineTo(inset, inset)
                        lineTo(inset + filigreeLen, inset)
                        moveTo(w - inset - filigreeLen, inset)
                        lineTo(w - inset, inset)
                        lineTo(w - inset, inset + filigreeLen)
                        moveTo(inset, h - inset - filigreeLen)
                        lineTo(inset, h - inset)
                        lineTo(inset + filigreeLen, h - inset)
                        moveTo(w - inset - filigreeLen, h - inset)
                        lineTo(w - inset, h - inset)
                        lineTo(w - inset, h - inset - filigreeLen)
                    }
                    val rivets = listOf(
                        Offset(rivetOffset, rivetOffset),
                        Offset(w - rivetOffset, rivetOffset),
                        Offset(rivetOffset, h - rivetOffset),
                        Offset(w - rivetOffset, h - rivetOffset),
                    )

                    onDrawBehind {
                        drawRect(brush = feltBrush)
                        drawRect(brush = warmHaloBrush)
                        drawRect(brush = vignetteBrush)
                        if (w > innerInset * 3 && h > innerInset * 3) {
                            drawRoundRect(
                                brush = outerBrassBrush,
                                topLeft = Offset(outerInset, outerInset),
                                size = Size(w - outerInset * 2f, h - outerInset * 2f),
                                cornerRadius = CornerRadius(outerRadius, outerRadius),
                                style = outerStroke
                            )
                            drawRoundRect(
                                color = trimInnerColor,
                                topLeft = Offset(innerInset, innerInset),
                                size = Size(w - innerInset * 2f, h - innerInset * 2f),
                                cornerRadius = CornerRadius(innerRadius, innerRadius),
                                style = innerStroke
                            )
                            drawPath(
                                path = cornerPath,
                                color = filigreeColor,
                                style = Stroke(width = 1.1.dp.toPx())
                            )
                            rivets.forEach { centerOffset ->
                                drawCircle(
                                    color = AppShellSalonPalette.BrassDeep.copy(alpha = if (isDark) 1f else 0.45f),
                                    radius = rivetRadius + 1.dp.toPx(),
                                    center = centerOffset
                                )
                                drawCircle(
                                    color = rivetFill,
                                    radius = rivetRadius,
                                    center = centerOffset
                                )
                            }
                        }
                    }
                }
        )

        content()
    }
}

private data class QuadColors(
    val center: Color,
    val mid: Color,
    val edge: Color,
    val glow: Color
)

/**
 * لایه مودال هم‌سطح (Sibling-Scrim Overlay) برای پنجره‌های تأیید در پوسته‌های ناوبری
 * بدون ادغام درخت معنایی پس‌زمینه و بدون نیاز به AlertDialog سیستم.
 */
@Composable
internal fun AppShellSiblingModalOverlay(
    onDismiss: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    maxCardWidth: Dp = 420.dp,
    scrimAlpha: Float = 0.72f,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(40f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) scrimAlpha else scrimAlpha * 0.65f))
                .pointerInput(onDismiss) {
                    detectTapGestures(onTap = { onDismiss() })
                }
        )
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
                .widthIn(max = maxCardWidth)
                .verticalScroll(rememberScrollState())
                .testTag(testTag),
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) AppShellSalonPalette.WalnutOverlay else AppShellLightPalette.OverlaySurface,
            contentColor = if (isDark) AppShellSalonPalette.IvoryText else AppShellLightPalette.InkPrimary,
            border = BorderStroke(
                1.4.dp,
                if (isDark) shellBrassBorderBrush(0.85f) else Brush.linearGradient(
                    listOf(AppShellLightPalette.AccentGold, AppShellLightPalette.AccentGoldDeep.copy(alpha = 0.65f))
                )
            ),
            shadowElevation = 18.dp
        ) {
            Box(content = content)
        }
    }
}
