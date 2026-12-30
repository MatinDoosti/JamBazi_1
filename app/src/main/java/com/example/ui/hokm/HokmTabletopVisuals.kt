package com.example.ui.hokm

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.carddeck.PlayingSuit
import com.example.ui.carddeck.LocalUsePersianRoyalCardBack
import com.example.ui.carddeck.PlayingCardAssetCatalog
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold

/**
 * پالت میز ورق چوب گردو و مخمل زمردی «حکم»:
 * قاب گردوی کهنه، زه برنجی دوبل، مخمل زمردی و زرشکی، پلاک ابسیدین و عاج گرم.
 */
internal object HokmPalette {
    val WalnutDeep = Color(0xFF1A0E07)
    val WalnutCard = Color(0xFA1E120B)
    val WalnutMid = Color(0xFF3E2212)
    val WalnutHighlight = Color(0xFF6B3D22)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    val EmeraldFeltCenter = Color(0xFF17664B)
    val EmeraldFeltMid = Color(0xFF0E4936)
    val EmeraldFeltEdge = Color(0xFF06241A)

    val BurgundyCore = Color(0xFF6E1624)
    val BurgundyEdge = Color(0xFF360B12)

    val ObsidianPlaque = Color(0xDE101411)
    val ObsidianMySide = Color(0xE60B291F)
    val ObsidianOppSide = Color(0xE6261218)

    val IvoryCream = Color(0xFFFFF4DC)
    val IvoryButton = Color(0xFFF8EED8)
    val SuitCrimson = Color(0xFFC81E2B)
    val SuitCrimsonBright = Color(0xFFFF7A7A)
    val SuitEbony = Color(0xFF161B24)
    val KotGold = Color(0xFFF5B727)
    val TextMutedWarm = Color(0xFFD8CCB4)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد و نسبت‌ها (مثل `۳ - ۲` یا `۵/۷`) درون متن فارسی RTL. */
internal fun hokmBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val HokmTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

internal fun hokmTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = HokmTightLineHeightStyle
)

/**
 * قاب میز ورق اصیل ایرانی:
 * - حاشیه چوب گردوی واقعی (`bg_mp_wood_table.webp`)
 * - صفحه مخمل زمردی درونی با نور گرم سقفی، سایه گوشه‌ها و پرچ‌های برنجی
 * - زه برنجی دوبل کش‌شده در `drawWithCache` (صفر تخصیص حافظه در هر فریم)
 * - در صورت انتخاب تم دلخواه کاربر، از [GameTableBackground] با رعایت override استفاده می‌کند.
 */
@Composable
fun HokmWoodFeltTableShell(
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
                                HokmPalette.BrassBright.copy(alpha = 0.68f)
                            } else {
                                HokmPalette.BrassMid.copy(alpha = 0.45f)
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

        HokmEmeraldFeltWalnutFrame(
            victoryGlow = victoryGlow,
            modifier = modifier,
            content = content
        )
    }
}

@Composable
private fun HokmEmeraldFeltWalnutFrame(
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
            .background(HokmPalette.WalnutDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_mp_wood_table),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            if (hasFeltBg) {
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
                                HokmPalette.EmeraldFeltCenter,
                                HokmPalette.EmeraldFeltMid,
                                HokmPalette.EmeraldFeltEdge
                            )
                        },
                        center = Offset(w * 0.5f, h * 0.46f),
                        radius = maxDim * 0.62f
                    )
                    val warmLampBrush = Brush.radialGradient(
                        colors = if (victoryGlow) {
                            listOf(Color(0x52FDE68A), Color(0x20E5A408), Color.Transparent)
                        } else {
                            listOf(Color(0x28FFF3CC), Color(0x0BFFF3CC), Color.Transparent)
                        },
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = minDim * 0.78f
                    )
                    val railBrush = Brush.linearGradient(
                        colors = listOf(
                            HokmPalette.BrassDeep.copy(alpha = 0.85f),
                            HokmPalette.BrassBright.copy(alpha = 0.92f),
                            HokmPalette.BrassMid.copy(alpha = 0.82f),
                            HokmPalette.BrassDeep.copy(alpha = 0.85f)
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
                    val outerStroke = Stroke(width = 1.6.dp.toPx())
                    val innerStroke = Stroke(width = 0.8.dp.toPx())
                    val recessShadowStroke = Stroke(width = 4.dp.toPx())
                    val feltVignette = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x5E020F0A)),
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
                        colors = listOf(HokmPalette.BrassBright, HokmPalette.BrassMid, HokmPalette.BrassDeep)
                    )
                    // بافت ظریف مورب مخمل با خطوط کش‌شده سبک
                    val weaveColor = Color.White.copy(alpha = if (hasFeltBg) 0.008f else 0.018f)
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
                        // سایه گودشدگی مخمل زیر قاب گردو
                        drawRoundRect(
                            color = Color(0x66000000),
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = recessShadowStroke
                        )
                        // زه برنجی دوبل
                        drawRoundRect(
                            brush = railBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = feltCorner,
                            style = outerStroke
                        )
                        drawRoundRect(
                            color = HokmPalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = Offset(innerInset, innerInset),
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke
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
 * تاج طلایی حاکم — برداری کش‌شده در Canvas بدون وابستگی به فونت ایموجی دستگاه.
 */
@Composable
internal fun HokmHakemCrownBadge(
    compact: Boolean,
    sizeOverride: Dp? = null,
    modifier: Modifier = Modifier
) {
    val sizeDp = sizeOverride ?: if (compact) 16.dp else 20.dp
    val context = LocalContext.current
    val crownRes = PlayingCardAssetCatalog.hakemCrownDrawableRes
    val hasCrown = remember(context, crownRes) {
        runCatching { context.resources.getResourceName(crownRes) }.isSuccess
    }
    if (hasCrown) {
        Image(
            painter = painterResource(id = crownRes),
            contentDescription = "تاج حاکم",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(sizeDp)
        )
        return
    }
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.66f, h * 0.52f)
            lineTo(w * 0.92f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.78f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(HokmPalette.BrassBright, SaffronGold, HokmPalette.BrassDeep)
            )
        )
        drawPath(
            path = path,
            color = Color(0xFF4A2B05),
            style = Stroke(width = 0.8f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        drawLine(
            color = HokmPalette.BrassBright,
            start = Offset(w * 0.16f, h * 0.86f),
            end = Offset(w * 0.84f, h * 0.86f),
            strokeWidth = (h * 0.10f).coerceAtLeast(1f),
            cap = StrokeCap.Round
        )
    }
}

/**
 * مدالیون برجسته برنجی/میناکاری برای نمایش خال حکم فعال در مرکز بالای میز.
 * تگ `hokm_trump_badge` حفظ می‌شود.
 */
@Composable
internal fun HokmTrumpMedallion(
    suit: PlayingSuit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val isRed = suit.isRed
    val suitInk = if (isRed) HokmPalette.SuitCrimsonBright else HokmPalette.IvoryCream
    val enamelBrush = if (isRed) {
        Brush.radialGradient(listOf(HokmPalette.BurgundyCore, HokmPalette.BurgundyEdge))
    } else {
        Brush.radialGradient(listOf(Color(0xFF1A4236), Color(0xFF0A1E18)))
    }
    val brassRimBrush = Brush.linearGradient(
        listOf(HokmPalette.BrassBright, HokmPalette.BrassMid, HokmPalette.BrassDeep, HokmPalette.BrassBright)
    )

    Box(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .testTag("hokm_trump_badge")
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF5C3A0B),
            modifier = Modifier
                .padding(top = 2.dp)
                .matchParentSize()
        ) {}
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(width = if (compact) 1.5.dp else 1.8.dp, brush = brassRimBrush),
            shadowElevation = 0.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
                modifier = Modifier
                    .background(enamelBrush)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
                    .padding(
                        horizontal = if (compact) 9.dp else 13.dp,
                        vertical = if (compact) 3.dp else 4.dp
                    )
            ) {
                val context = LocalContext.current
                val suitRes = remember(suit) { PlayingCardAssetCatalog.suitEmblemDrawableRes(suit) }
                val hasSuitAsset = remember(context, suitRes) {
                    runCatching { context.resources.getResourceName(suitRes) }.isSuccess
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 20.dp else 24.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.28f),
                            shape = CircleShape
                        )
                ) {
                    if (hasSuitAsset) {
                        Image(
                            painter = painterResource(id = suitRes),
                            contentDescription = suit.titleFa,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                        )
                    } else {
                        Text(
                            text = "${suit.symbol}\uFE0E",
                            style = hokmTightTextStyle(
                                base = MaterialTheme.typography.labelMedium,
                                fontSize = if (compact) 12.sp else 14.sp,
                                lineHeight = if (compact) 13.sp else 15.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = suitInk,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = "حکم: ${suit.titleFa}",
                    style = hokmTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 10.sp else 11.5.sp,
                        lineHeight = if (compact) 12.sp else 14.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = HokmPalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * پلاک امتیاز حاشیه‌برنجی برای گوشه‌های میز با اعداد ایزوله‌شده BiDi و ارتفاع کنترل‌شده در موبایل کوچک و Landscape.
 */
@Composable
internal fun HokmScorePlaque(
    title: String,
    matchScore: Int,
    targetPoints: Int,
    tricks: Int,
    isMySide: Boolean,
    compact: Boolean,
    landscape: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isMySide) HokmPalette.ObsidianMySide else HokmPalette.ObsidianOppSide
    val borderColor = if (isMySide) HokmPalette.BrassBright.copy(alpha = 0.85f) else HokmPalette.BrassMid.copy(alpha = 0.62f)
    val scoreText = hokmBidiIsolate("${PersianDigits.format(matchScore)}/${PersianDigits.format(targetPoints)}")
    val trickText = hokmBidiIsolate("${PersianDigits.format(tricks)}")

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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = title,
                    style = hokmTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                    fontWeight = FontWeight.Bold,
                    color = HokmPalette.IvoryCream,
                    maxLines = 1
                )
                Text(
                    text = scoreText,
                    style = hokmTightTextStyle(MaterialTheme.typography.titleSmall, 12.sp, 14.sp),
                    fontWeight = FontWeight.Black,
                    color = if (isMySide) SaffronGold else Color.White,
                    maxLines = 1
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "د:$trickText",
                        style = hokmTightTextStyle(MaterialTheme.typography.labelSmall, 9.sp, 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = HokmPalette.TextMutedWarm,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 0.5.dp else 1.5.dp),
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 10.dp,
                    vertical = if (compact) 2.5.dp else 4.dp
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = hokmTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            if (compact) 9.sp else 10.5.sp,
                            if (compact) 10.5.sp else 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = HokmPalette.IvoryCream,
                        maxLines = 1
                    )
                    if (compact) {
                        Text(
                            text = "($trickText)",
                            style = hokmTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                8.5.sp,
                                10.sp
                            ),
                            color = HokmPalette.TextMutedWarm,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = scoreText,
                    style = hokmTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 11.5.sp else 14.sp,
                        if (compact) 13.sp else 16.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = if (isMySide) SaffronGold else Color.White,
                    maxLines = 1
                )
                if (!compact) {
                    Text(
                        text = "دست: $trickText",
                        style = hokmTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            9.5.sp,
                            11.sp
                        ),
                        color = HokmPalette.TextMutedWarm,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * پنجره انتخاب خال حکم با قاب چوب گردو، زه برنجی دوبل و ۴ کارت میناکاری/عاجی برجسته.
 * پس‌زمینه تیره (scrim) به‌صورت خواهر/برادر خارج از این کارت رندر می‌شود تا semantics ادغام نشود.
 */
@Composable
internal fun HokmTrumpPickerModal(
    compact: Boolean,
    landscape: Boolean,
    onSelectSuit: (PlayingSuit) -> Unit,
    modifier: Modifier = Modifier
) {
    val brassBorder = Brush.linearGradient(
        listOf(HokmPalette.BrassBright, HokmPalette.BrassMid, HokmPalette.BrassDeep, HokmPalette.BrassMid)
    )
    Surface(
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = HokmPalette.WalnutCard,
        border = BorderStroke(width = if (compact) 1.5.dp else 1.8.dp, brush = brassBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .widthIn(max = if (landscape) 400.dp else if (compact) 298.dp else 360.dp)
            .testTag("hokm_trump_picker")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 14.dp,
                    vertical = if (compact) 8.dp else 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HokmHakemCrownBadge(compact = compact)
                Text(
                    text = "انتخاب حکم",
                    style = hokmTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 13.sp else 15.sp,
                        if (compact) 15.sp else 18.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = HokmPalette.BrassBright,
                    maxLines = 1
                )
            }
            Text(
                text = "شما حاکم هستید — یکی از ۴ خال را برگزینید",
                style = hokmTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    if (compact) 10.sp else 11.5.sp,
                    if (compact) 12.sp else 14.sp
                ),
                color = HokmPalette.TextMutedWarm,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                ) {
                    listOf(
                        PlayingSuit.SPADES,
                        PlayingSuit.HEARTS,
                        PlayingSuit.DIAMONDS,
                        PlayingSuit.CLUBS
                    ).forEach { suit ->
                        val isRed = suit.isRed
                        val tileBg = if (isRed) HokmPalette.IvoryButton else HokmPalette.IvoryCream
                        val inkColor = if (isRed) HokmPalette.SuitCrimson else HokmPalette.SuitEbony
                        Button(
                            onClick = { onSelectSuit(suit) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tileBg,
                                contentColor = inkColor
                            ),
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (isRed) HokmPalette.SuitCrimson.copy(alpha = 0.45f) else HokmPalette.BrassMid.copy(alpha = 0.72f)
                            ),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                            elevation = null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (landscape) 50.dp else if (compact) 48.dp else 56.dp)
                                .testTag("hokm_suit_${suit.name}")
                        ) {
                            val context = LocalContext.current
                            val suitRes = remember(suit) { PlayingCardAssetCatalog.suitEmblemDrawableRes(suit) }
                            val hasSuitAsset = remember(context, suitRes) {
                                runCatching { context.resources.getResourceName(suitRes) }.isSuccess
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (hasSuitAsset) {
                                    Image(
                                        painter = painterResource(id = suitRes),
                                        contentDescription = suit.titleFa,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(if (compact) 22.dp else 28.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${suit.symbol}\uFE0E",
                                        style = hokmTightTextStyle(
                                            MaterialTheme.typography.titleMedium,
                                            if (compact) 18.sp else 22.sp,
                                            if (compact) 20.sp else 24.sp
                                        ),
                                        fontWeight = FontWeight.Black,
                                        color = inkColor,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = suit.titleFa,
                                    style = hokmTightTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        if (compact) 9.5.sp else 11.sp,
                                        if (compact) 11.sp else 13.sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = inkColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * حلقه قطب‌نمای برنجی ظریف پشت ۴ کارت دور جاری در مرکز میز مخمل.
 */
@Composable
internal fun HokmCenterCompassRing(
    diameter: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(diameter)) {
        val radius = size.minDimension * 0.48f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
            color = HokmPalette.BrassBright.copy(alpha = 0.14f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = HokmPalette.BrassMid.copy(alpha = 0.08f),
            radius = radius * 0.88f,
            center = center,
            style = Stroke(width = 0.7.dp.toPx())
        )
        // چهار نشانه کوچک جهت‌های میز (شمال/جنوب/شرق/غرب)
        val tickInner = radius * 0.90f
        val tickOuter = radius * 1.02f
        val tickColor = HokmPalette.BrassBright.copy(alpha = 0.22f)
        drawLine(tickColor, Offset(center.x, center.y - tickInner), Offset(center.x, center.y - tickOuter), 1.4f, StrokeCap.Round)
        drawLine(tickColor, Offset(center.x, center.y + tickInner), Offset(center.x, center.y + tickOuter), 1.4f, StrokeCap.Round)
        drawLine(tickColor, Offset(center.x - tickInner, center.y), Offset(center.x - tickOuter, center.y), 1.4f, StrokeCap.Round)
        drawLine(tickColor, Offset(center.x + tickInner, center.y), Offset(center.x + tickOuter, center.y), 1.4f, StrokeCap.Round)
    }
}
