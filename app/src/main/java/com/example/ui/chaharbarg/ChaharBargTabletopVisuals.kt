package com.example.ui.chaharbarg

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.ui.carddeck.LocalUsePersianRoyalCardBack
import com.example.ui.carddeck.PlayingCardAssetCatalog
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * پالت میز ورق چوب گردو و فرش زرشکی «چهاربرگ / پاسور ۱۱»:
 * قاب گردوی کهنه، زه برنجی دوبل، مخمل زرشکی شاهانه (هماهنگ با تم پیش‌فرض فرش)،
 * مدالیون زمردی سور، پلاک ابسیدین و عاج گرم.
 */
internal object CbPalette {
    val WalnutDeep = Color(0xFF1A0E07)
    val WalnutCard = Color(0xFA1F120C)
    val WalnutCardInner = Color(0xE8160C08)
    val WalnutMid = Color(0xFF3E2212)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val CarpetFeltCenter = Color(0xFF6B1829)
    val CarpetFeltMid = Color(0xFF4C0F1C)
    val CarpetFeltEdge = Color(0xFF28070F)

    val SurEmeraldBright = Color(0xFF6EE7B7)
    val SurEmerald = Color(0xFF0E7A56)
    val SurEmeraldDeep = Color(0xFF053827)

    val ObsidianPlaque = Color(0xDE110E0E)
    val ObsidianMySide = Color(0xE60B2A20)
    val ObsidianOppSide = Color(0xE6261118)

    val IvoryCream = Color(0xFFFFF4DC)
    val TextMutedWarm = Color(0xFFD8CCB4)
    val CrimsonButton = Color(0xFFA91D2C)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد و نسبت‌ها (مثل `۶۵ - ۴۱` یا `۴۲/۶۲`) درون متن فارسی RTL. */
internal fun cbBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val CbTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun cbTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = CbTightLineHeightStyle
)

/**
 * قاب میز ورق اصیل ایرانی چهاربرگ:
 * - حاشیه چوب گردوی واقعی (`bg_mp_wood_table.webp`)
 * - صفحه مخمل زرشکی شاهانه با نور سقفی گرم، بافت ریز، حاشیه برنجی دوبل و پرچ‌های گوشه
 * - همه گرادیان‌ها و مسیرها در `drawWithCache` کش می‌شوند (صفر تخصیص حافظه در هر فریم)
 * - در صورت انتخاب تم دلخواه کاربر، از [GameTableBackground] با رعایت override استفاده می‌کند.
 */
@Composable
fun ChaharBargWoodCarpetTableShell(
    modifier: Modifier = Modifier,
    victoryGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    CompositionLocalProvider(LocalUsePersianRoyalCardBack provides true) {
        if (overridePref != TableThemeOverride.AUTO) {
            GameTableBackground(
                theme = GameSurfaceTheme.CASINO_FELT_GREEN,
                respectTableThemeOverride = true,
                showInnerTrim = true,
                modifier = modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val inset = 7.dp.toPx()
                            val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                            val brassStroke = Stroke(width = 1.dp.toPx())
                            val brassColor = if (victoryGlow) {
                                CbPalette.BrassBright.copy(alpha = 0.70f)
                            } else {
                                CbPalette.BrassMid.copy(alpha = 0.48f)
                            }
                            onDrawBehind {
                                drawRoundRect(
                                    color = brassColor,
                                    topLeft = Offset(inset, inset),
                                    size = Size(
                                        (size.width - inset * 2f).coerceAtLeast(1f),
                                        (size.height - inset * 2f).coerceAtLeast(1f)
                                    ),
                                    cornerRadius = corner,
                                    style = brassStroke
                                )
                            }
                        },
                    content = content
                )
            }
            return@CompositionLocalProvider
        }

        ChaharBargEmeraldFeltWalnutFrame(
            victoryGlow = victoryGlow,
            modifier = modifier,
            content = content
        )
    }
}

@Composable
private fun ChaharBargEmeraldFeltWalnutFrame(
    victoryGlow: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val feltBgRes = PlayingCardAssetCatalog.emeraldFeltBgDrawableRes
    val hasFeltBg = remember(context, feltBgRes) {
        runCatching { context.resources.getResourceName(feltBgRes) }.isSuccess
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CbPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_mp_wood_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (hasFeltBg) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = feltBgRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val minDim = minOf(w, h)
                    val maxDim = maxOf(w, h)
                    val outerRail = (minDim * 0.022f).coerceIn(6.dp.toPx(), 12.dp.toPx())
                    val feltTopLeft = Offset(outerRail, outerRail)
                    val feltSize = Size(
                        (w - outerRail * 2f).coerceAtLeast(1f),
                        (h - outerRail * 2f).coerceAtLeast(1f)
                    )
                    val feltCorner = CornerRadius(
                        (minDim * 0.048f).coerceIn(14.dp.toPx(), 28.dp.toPx())
                    )
                    val feltBrush = Brush.radialGradient(
                        colors = if (hasFeltBg) {
                            listOf(Color.Transparent, Color(0x28041A12), Color(0x6402100B))
                        } else {
                            listOf(
                                CbPalette.SurEmerald,
                                Color(0xFF0E4936),
                                CbPalette.SurEmeraldDeep
                            )
                        },
                        center = Offset(w * 0.5f, h * 0.46f),
                        radius = maxDim * 0.62f
                    )
                    val warmLampBrush = Brush.radialGradient(
                        colors = if (victoryGlow) {
                            listOf(Color(0x52FDE68A), Color(0x20E5A408), Color.Transparent)
                        } else {
                            listOf(Color(0x26FFF3CC), Color(0x0DFFF3CC), Color.Transparent)
                        },
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = minDim * 0.78f
                    )
                    val railBrush = Brush.linearGradient(
                        colors = listOf(
                            CbPalette.BrassDeep.copy(alpha = 0.88f),
                            CbPalette.BrassBright.copy(alpha = 0.94f),
                            CbPalette.BrassMid.copy(alpha = 0.84f),
                            CbPalette.BrassDeep.copy(alpha = 0.88f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val innerInset = outerRail + 3.5.dp.toPx()
                    val innerSize = Size(
                        (w - innerInset * 2f).coerceAtLeast(1f),
                        (h - innerInset * 2f).coerceAtLeast(1f)
                    )
                    val innerCorner = CornerRadius(
                        (feltCorner.x - 3.dp.toPx()).coerceAtLeast(10.dp.toPx())
                    )
                    val carpetBorderInset = outerRail + 8.dp.toPx()
                    val carpetBorderSize = Size(
                        (w - carpetBorderInset * 2f).coerceAtLeast(1f),
                        (h - carpetBorderInset * 2f).coerceAtLeast(1f)
                    )
                    val carpetBorderCorner = CornerRadius(
                        (feltCorner.x - 6.dp.toPx()).coerceAtLeast(8.dp.toPx())
                    )
                    val outerStroke = Stroke(width = 1.6.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val motifStroke = Stroke(width = 0.6.dp.toPx())
                    val recessShadowStroke = Stroke(width = 4.dp.toPx())
                    val feltVignette = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x66120206)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxDim * 0.68f
                    )
                    val rivetR = 2.4.dp.toPx()
                    val rivetOff = outerRail + 11.dp.toPx()
                    val rivets = listOf(
                        Offset(rivetOff, rivetOff),
                        Offset(w - rivetOff, rivetOff),
                        Offset(rivetOff, h - rivetOff),
                        Offset(w - rivetOff, h - rivetOff)
                    )
                    val rivetBrush = Brush.radialGradient(
                        colors = listOf(CbPalette.BrassBright, CbPalette.BrassMid, CbPalette.BrassDeep)
                    )
                    val weaveColor = Color(0xFFFFE6B8).copy(alpha = 0.02f)
                    val weaveStep = 24.dp.toPx()

                    onDrawBehind {
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner
                        )
                        var x = feltTopLeft.x
                        while (x < feltTopLeft.x + feltSize.width) {
                            drawLine(
                                color = weaveColor,
                                start = Offset(x, feltTopLeft.y),
                                end = Offset(x, feltTopLeft.y + feltSize.height),
                                strokeWidth = 0.6f
                            )
                            x += weaveStep
                        }
                        drawRoundRect(
                            brush = feltVignette,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner
                        )
                        drawRoundRect(
                            brush = warmLampBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner
                        )
                        // سایه گودشدگی فرش زیر قاب گردو
                        drawRoundRect(
                            color = Color(0x66000000),
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = recessShadowStroke
                        )
                        // زه برنجی دوبل و خط ظریف ترمه
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = outerStroke
                        )
                        drawRoundRect(
                            color = CbPalette.BrassBright.copy(alpha = 0.30f),
                            topLeft = Offset(innerInset, innerInset),
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke
                        )
                        drawRoundRect(
                            color = CbPalette.BrassMid.copy(alpha = 0.14f),
                            topLeft = Offset(carpetBorderInset, carpetBorderInset),
                            size = carpetBorderSize,
                            cornerRadius = carpetBorderCorner,
                            style = motifStroke
                        )
                        rivets.forEach { pt ->
                            drawCircle(
                                color = Color(0x66000000),
                                radius = rivetR * 1.2f,
                                center = Offset(pt.x + 0.5f, pt.y + 0.8f)
                            )
                            drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * ترنج برنجی ظریف مرکز فرش زیر کارت‌های زمین چهاربرگ (الهام‌گرفته از شمسه ایرانی).
 */
@Composable
internal fun ChaharBargCenterMedallionRing(
    diameter: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(diameter)) {
        val radius = size.minDimension * 0.48f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
            color = CbPalette.BrassBright.copy(alpha = 0.14f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = CbPalette.BrassMid.copy(alpha = 0.09f),
            radius = radius * 0.86f,
            center = center,
            style = Stroke(width = 0.75.dp.toPx())
        )
        // ۸ پر شمسه ظریف در اطراف حلقه
        val diamond = Path()
        val rInner = radius * 0.86f
        val rOuter = radius * 1.03f
        val angles = listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)
        val tickColor = CbPalette.BrassBright.copy(alpha = 0.19f)
        angles.forEach { deg ->
            val rad = Math.toRadians(deg)
            val cos = kotlin.math.cos(rad).toFloat()
            val sin = kotlin.math.sin(rad).toFloat()
            drawLine(
                color = tickColor,
                start = Offset(center.x + cos * rInner, center.y + sin * rInner),
                end = Offset(center.x + cos * rOuter, center.y + sin * rOuter),
                strokeWidth = if (deg % 90.0 == 0.0) 1.5f else 0.9f,
                cap = StrokeCap.Round
            )
        }
        // لوزی مرکزی بسیار ملایم
        val dR = radius * 0.42f
        diamond.moveTo(center.x, center.y - dR)
        diamond.lineTo(center.x + dR, center.y)
        diamond.lineTo(center.x, center.y + dR)
        diamond.lineTo(center.x - dR, center.y)
        diamond.close()
        drawPath(
            path = diamond,
            color = CbPalette.BrassBright.copy(alpha = 0.07f),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
}

/**
 * پلاک امتیاز حاشیه‌برنجی برای گوشه‌های میز چهاربرگ با شمارنده خاج (`♣`) و اعداد ایزوله‌شده BiDi.
 * ارتفاع در حالت Landscape تک‌ردیفه و موبایل کوچک محدود می‌شود تا هرگز با زمین تداخل نکند.
 */
@Composable
internal fun ChaharBargScorePlaque(
    title: String,
    score: Int,
    clubsCount: Int,
    isMySide: Boolean,
    compact: Boolean,
    landscape: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isMySide) CbPalette.ObsidianMySide else CbPalette.ObsidianOppSide
    val borderColor = if (isMySide) {
        CbPalette.BrassBright.copy(alpha = 0.88f)
    } else {
        CbPalette.BrassMid.copy(alpha = 0.65f)
    }
    val scoreText = cbBidiIsolate(PersianDigits.format(score))
    val clubsText = cbBidiIsolate("♣${PersianDigits.format(clubsCount)}")

    Surface(
        shape = RoundedCornerShape(if (compact) 9.dp else 12.dp),
        color = bgColor,
        border = BorderStroke(1.1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(max = if (landscape) 34.dp else if (compact) 38.dp else 54.dp)
            .semantics(mergeDescendants = true) {}
    ) {
        if (landscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = title,
                    style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 11.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = CbPalette.IvoryCream,
                    maxLines = 1
                )
                Text(
                    text = scoreText,
                    style = cbTightTextStyle(MaterialTheme.typography.titleSmall, 12.sp, 14.sp),
                    fontWeight = FontWeight.Black,
                    color = if (isMySide) SaffronGold else Color.White,
                    maxLines = 1
                )
                if (clubsCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = clubsText,
                            style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 8.5.sp, 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = CbPalette.TextMutedWarm,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 0.5.dp else 1.5.dp),
                modifier = Modifier.padding(
                    horizontal = if (compact) 6.dp else 10.dp,
                    vertical = if (compact) 2.dp else 4.dp
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = cbTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            if (compact) 8.5.sp else 10.5.sp,
                            if (compact) 10.sp else 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = CbPalette.IvoryCream,
                        maxLines = 1
                    )
                    if (compact && clubsCount > 0) {
                        Text(
                            text = clubsText,
                            style = cbTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                8.sp,
                                9.5.sp
                            ),
                            color = CbPalette.TextMutedWarm,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = scoreText,
                    style = cbTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 11.5.sp else 14.sp,
                        if (compact) 13.sp else 16.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = if (isMySide) SaffronGold else Color.White,
                    maxLines = 1
                )
                if (!compact && clubsCount > 0) {
                    Text(
                        text = "خاج: ${cbBidiIsolate(PersianDigits.format(clubsCount))}",
                        style = cbTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            9.sp,
                            10.5.sp
                        ),
                        color = CbPalette.TextMutedWarm,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * مدالیون برجسته برنجی/زمردی شمارنده امتیاز «سور».
 * باید خارج از `mergeDescendants` پلاک امتیاز قرار بگیرد تا با `useUnmergedTree = true` هم مستقل پیدا شود.
 */
@Composable
internal fun ChaharBargSurMedallion(
    surPoints: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val sizeDp = if (compact) 22.dp else 26.dp
    val brassRim = Brush.linearGradient(
        listOf(CbPalette.BrassBright, CbPalette.BrassMid, CbPalette.BrassDeep, CbPalette.BrassBright)
    )
    val emeraldEnamel = Brush.radialGradient(
        listOf(CbPalette.SurEmerald, CbPalette.SurEmeraldDeep)
    )
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, brassRim),
        shadowElevation = 0.dp,
        modifier = modifier
            .size(sizeDp)
            .semantics {
                contentDescription = "امتیاز سور ${PersianDigits.format(surPoints)}"
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(emeraldEnamel)
        ) {
            Text(
                text = cbBidiIsolate(PersianDigits.format(surPoints)),
                style = cbTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 9.sp else 10.5.sp,
                    if (compact) 10.sp else 12.sp
                ),
                fontWeight = FontWeight.Black,
                color = CbPalette.BrassBright,
                maxLines = 1
            )
        }
    }
}

/**
 * پشته فیزیکی دسته‌کارت باقی‌مانده (دولایه پشت کارت + پلاک شمارنده برنجی).
 */
@Composable
internal fun ChaharBargDeckStackBadge(
    remainingCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val backStyle = LocalCardBackStyle.current
    val cardW = if (compact) 24.dp else 34.dp
    val cardH = if (compact) 34.dp else 48.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "دسته باقی‌مانده ${PersianDigits.format(remainingCount)} برگ"
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (remainingCount > 1) {
                StandardPlayingCardBack(
                    cardWidth = cardW,
                    cardHeight = cardH,
                    backStyle = backStyle,
                    modifier = Modifier.offset(x = (-2).dp, y = (-2).dp)
                )
            }
            StandardPlayingCardBack(
                cardWidth = cardW,
                cardHeight = cardH,
                backStyle = backStyle
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xE60B111A),
                border = BorderStroke(0.9.dp, SaffronGold.copy(alpha = 0.9f))
            ) {
                Text(
                    text = cbBidiIsolate(PersianDigits.format(remainingCount)),
                    style = cbTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (compact) 9.sp else 10.sp,
                        if (compact) 10.sp else 12.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = SaffronGoldLight,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
        if (!compact) {
            Text(
                text = "دسته",
                style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 8.5.sp, 10.sp),
                fontWeight = FontWeight.Bold,
                color = CbPalette.IvoryCream.copy(alpha = 0.9f)
            )
        }
    }
}

/**
 * پشته مینیاتوری کارت‌های جمع‌شده (برای بازیکن محلی و حریفان).
 */
@Composable
internal fun ChaharBargCapturedPileBadge(
    capturedCount: Int,
    compact: Boolean,
    micro: Boolean = false,
    modifier: Modifier = Modifier
) {
    val backStyle = LocalCardBackStyle.current
    Surface(
        shape = RoundedCornerShape(if (micro) 6.dp else 9.dp),
        color = CbPalette.ObsidianMySide.copy(alpha = 0.90f),
        border = BorderStroke(if (micro) 0.8.dp else 1.dp, CbPalette.BrassMid.copy(alpha = 0.78f)),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "کارت‌های جمع‌شده ${PersianDigits.format(capturedCount)} برگ"
        }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (micro) 3.dp else 4.dp),
                modifier = Modifier.padding(
                    horizontal = if (micro) 4.dp else 6.dp,
                    vertical = if (micro) 2.dp else 3.dp
                )
            ) {
                StandardPlayingCardBack(
                    cardWidth = if (micro) 9.dp else if (compact) 12.dp else 14.dp,
                    cardHeight = if (micro) 13.dp else if (compact) 17.dp else 20.dp,
                    backStyle = backStyle
                )
                Text(
                    text = cbBidiIsolate(PersianDigits.format(capturedCount)),
                    style = cbTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (micro) 8.5.sp else if (compact) 9.5.sp else 10.5.sp,
                        if (micro) 10.sp else 12.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = CbPalette.BrassBright,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * مدالیون ستاره‌ای سور / کُت با گرافیک WebP اختصاصی و بدون سایه سنگین نرم‌افزاری.
 */
@Composable
internal fun CardRoomSoorStarburstEmblem(
    size: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val burstRes = PlayingCardAssetCatalog.soorBurstDrawableRes
    val hasBurst = remember(context, burstRes) {
        runCatching { context.resources.getResourceName(burstRes) }.isSuccess
    }
    if (hasBurst) {
        Image(
            painter = painterResource(id = burstRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    }
}
