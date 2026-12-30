package com.example.ui.esmfamil

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

/**
 * حالات اتمسفر میز تحریر گردو و ماهوت کلاسیک بازی «اسم فامیل» بر اساس فاز جاری.
 */
internal enum class EsmFamilDeskMood {
    WRITING,
    LOCKED_COLLECTING,
    REVIEW_SCORING,
    ROUND_RESULTS,
    VICTORY,
}

/**
 * پالت میز فیزیکی چوب گردو، زه برنجی دوبل و ماهوت سبز زمردی/زرشکی کلاسیک.
 */
internal object EsmFamilDeskPalette {
    val WalnutDeep = Color(0xFF140C07)
    val WalnutCard = Color(0xF51D130D)
    val WalnutHud = Color(0xEA1A110B)
    val WalnutInner = Color(0xEC140C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF7D5418)

    // Writing desk: deep emerald-slate banker felt with warm brass lamp glow
    val WritingCenter = Color(0xFF17453F)
    val WritingMid = Color(0xFF0C2825)
    val WritingEdge = Color(0xFF051211)
    val WritingGlow = Color(0x40FDE68A)

    // Locked / collecting: warm amber-walnut anticipation
    val LockedCenter = Color(0xFF3E2D18)
    val LockedMid = Color(0xFF21170C)
    val LockedEdge = Color(0xFF0E0905)
    val LockedGlow = Color(0x48F59E0B)

    // Review & scoring ledger: deep burgundy-amber felt
    val ReviewCenter = Color(0xFF4C1C26)
    val ReviewMid = Color(0xFF2A0F15)
    val ReviewEdge = Color(0xFF110609)
    val ReviewGlow = Color(0x44FBBF24)

    // Round results: deep sapphire-slate parlor felt
    val ResultsCenter = Color(0xFF17364A)
    val ResultsMid = Color(0xFF0C1F2B)
    val ResultsEdge = Color(0xFF050E14)
    val ResultsGlow = Color(0x3CFDE68A)

    // Victory podium: gilded walnut-gold
    val VictoryCenter = Color(0xFF473114)
    val VictoryMid = Color(0xFF261808)
    val VictoryEdge = Color(0xFF0E0803)
    val VictoryGlow = Color(0x5AFDE68A)

    val IvoryCream = Color(0xFFFFF7E6)
    val TextMutedWarm = Color(0xFFD8CEBF)

    // High-contrast beveled action colors
    val StopCrimsonTop = Color(0xFFDC2626)
    val StopCrimsonLip = Color(0xFF991B1B)
    val EmeraldTop = Color(0xFF10B981)
    val EmeraldLip = Color(0xFF047857)
    val BrassActionTop = Color(0xFFE6B655)
    val BrassActionLip = Color(0xFF8C5E14)
    val SlateActionTop = Color(0xFF475569)
    val SlateActionLip = Color(0xFF1E293B)

    // Podium medals
    val MedalGold = Color(0xFFF5C451)
    val MedalSilver = Color(0xFFCBD5E1)
    val MedalBronze = Color(0xFFD99058)
}

/** ایزوله‌سازی BiDi برای اعداد، دورها، شمارنده‌ها و امتیازها درون متن فارسی RTL. */
internal fun efBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val EsmFamilTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun efTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = EsmFamilTightLineHeightStyle,
)

internal fun efBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        EsmFamilDeskPalette.BrassBright,
        EsmFamilDeskPalette.BrassMid,
        EsmFamilDeskPalette.BrassDeep,
        EsmFamilDeskPalette.BrassMid,
    )
)

internal fun resolveEsmFamilDeskMood(phase: EsmFamilRoundPhase): EsmFamilDeskMood = when (phase) {
    EsmFamilRoundPhase.LOCKED_COLLECTING -> EsmFamilDeskMood.LOCKED_COLLECTING
    EsmFamilRoundPhase.REVIEW_AND_SCORING -> EsmFamilDeskMood.REVIEW_SCORING
    EsmFamilRoundPhase.ROUND_RESULTS -> EsmFamilDeskMood.ROUND_RESULTS
    EsmFamilRoundPhase.MATCH_FINISHED -> EsmFamilDeskMood.VICTORY
    else -> EsmFamilDeskMood.WRITING
}

/**
 * پوسته میز تحریر کلاسیک ایرانی با چوب گردو، زه برنجی دوبل و ماهوت رومیزی پویا،
 * کش‌شده با `drawWithCache` و سازگار با تنظیمات پوسته میز کاربر.
 */
@Composable
internal fun EsmFamilWritingDeskShell(
    mood: EsmFamilDeskMood,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = if (mood == EsmFamilDeskMood.VICTORY) {
                GameSurfaceTheme.ROYAL_PARLOR
            } else {
                GameSurfaceTheme.PAPER_NOTEBOOK
            },
            respectTableThemeOverride = true,
            showInnerTrim = true,
            modifier = modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 7.dp.toPx()
                        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        val stroke = Stroke(width = 1.dp.toPx())
                        val trimColor = when (mood) {
                            EsmFamilDeskMood.WRITING -> EsmFamilDeskPalette.BrassBright.copy(alpha = 0.60f)
                            EsmFamilDeskMood.LOCKED_COLLECTING -> Color(0xFFF59E0B).copy(alpha = 0.72f)
                            EsmFamilDeskMood.REVIEW_SCORING -> Color(0xFFFCA5A5).copy(alpha = 0.66f)
                            EsmFamilDeskMood.ROUND_RESULTS -> EsmFamilDeskPalette.BrassBright.copy(alpha = 0.68f)
                            EsmFamilDeskMood.VICTORY -> EsmFamilDeskPalette.BrassBright.copy(alpha = 0.90f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = trimColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    (size.width - inset * 2f).coerceAtLeast(1f),
                                    (size.height - inset * 2f).coerceAtLeast(1f),
                                ),
                                cornerRadius = corner,
                                style = stroke,
                            )
                        }
                    },
                content = content,
            )
        }
        return
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val animDuration = if (animationsEnabled) animSpeed.scaleDurationMs(420) else 0

    val targetCenter = when (mood) {
        EsmFamilDeskMood.WRITING -> EsmFamilDeskPalette.WritingCenter
        EsmFamilDeskMood.LOCKED_COLLECTING -> EsmFamilDeskPalette.LockedCenter
        EsmFamilDeskMood.REVIEW_SCORING -> EsmFamilDeskPalette.ReviewCenter
        EsmFamilDeskMood.ROUND_RESULTS -> EsmFamilDeskPalette.ResultsCenter
        EsmFamilDeskMood.VICTORY -> EsmFamilDeskPalette.VictoryCenter
    }
    val targetMid = when (mood) {
        EsmFamilDeskMood.WRITING -> EsmFamilDeskPalette.WritingMid
        EsmFamilDeskMood.LOCKED_COLLECTING -> EsmFamilDeskPalette.LockedMid
        EsmFamilDeskMood.REVIEW_SCORING -> EsmFamilDeskPalette.ReviewMid
        EsmFamilDeskMood.ROUND_RESULTS -> EsmFamilDeskPalette.ResultsMid
        EsmFamilDeskMood.VICTORY -> EsmFamilDeskPalette.VictoryMid
    }
    val targetEdge = when (mood) {
        EsmFamilDeskMood.WRITING -> EsmFamilDeskPalette.WritingEdge
        EsmFamilDeskMood.LOCKED_COLLECTING -> EsmFamilDeskPalette.LockedEdge
        EsmFamilDeskMood.REVIEW_SCORING -> EsmFamilDeskPalette.ReviewEdge
        EsmFamilDeskMood.ROUND_RESULTS -> EsmFamilDeskPalette.ResultsEdge
        EsmFamilDeskMood.VICTORY -> EsmFamilDeskPalette.VictoryEdge
    }
    val targetGlow = when (mood) {
        EsmFamilDeskMood.WRITING -> EsmFamilDeskPalette.WritingGlow
        EsmFamilDeskMood.LOCKED_COLLECTING -> EsmFamilDeskPalette.LockedGlow
        EsmFamilDeskMood.REVIEW_SCORING -> EsmFamilDeskPalette.ReviewGlow
        EsmFamilDeskMood.ROUND_RESULTS -> EsmFamilDeskPalette.ResultsGlow
        EsmFamilDeskMood.VICTORY -> EsmFamilDeskPalette.VictoryGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "ef_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "ef_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "ef_felt_e")
    val lampGlow by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "ef_lamp_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EsmFamilDeskPalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_esmfamil_study_desk),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.90f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val railPad = 5.dp.toPx()
                    val innerPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val rivetRadius = 2.2.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val brassGrad = Brush.linearGradient(
                        listOf(
                            EsmFamilDeskPalette.BrassBright.copy(alpha = 0.90f),
                            EsmFamilDeskPalette.BrassMid.copy(alpha = 0.72f),
                            EsmFamilDeskPalette.BrassDeep.copy(alpha = 0.84f),
                            EsmFamilDeskPalette.BrassMid.copy(alpha = 0.76f),
                        )
                    )
                    val feltTopLeft = Offset(railPad, railPad)
                    val feltSize = Size(
                        (size.width - railPad * 2f).coerceAtLeast(1f),
                        (size.height - railPad * 2f).coerceAtLeast(1f),
                    )
                    val innerTopLeft = Offset(innerPad, innerPad)
                    val innerSize = Size(
                        (size.width - innerPad * 2f).coerceAtLeast(1f),
                        (size.height - innerPad * 2f).coerceAtLeast(1f),
                    )
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = 0.34f),
                            feltMid.copy(alpha = 0.48f),
                            feltEdge.copy(alpha = 0.68f),
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = maxOf(size.width, size.height) * 0.84f,
                    )
                    // Warm banker desk-lamp overhead cone glow
                    val lampBrush = Brush.radialGradient(
                        colors = listOf(lampGlow.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.06f),
                        radius = maxOf(size.width, size.height) * 0.62f,
                    )
                    // Subtle brass desk-blotter corner brackets
                    val filigreeLen = 20.dp.toPx()
                    val filigreeStroke = Stroke(width = 1.3.dp.toPx())
                    val filigreeColor = EsmFamilDeskPalette.BrassMid.copy(alpha = 0.28f)
                    val bracketInset = 17.dp.toPx()
                    val brackets = listOf(
                        Path().apply {
                            moveTo(bracketInset, bracketInset + filigreeLen)
                            lineTo(bracketInset, bracketInset)
                            lineTo(bracketInset + filigreeLen, bracketInset)
                        },
                        Path().apply {
                            moveTo(size.width - bracketInset - filigreeLen, bracketInset)
                            lineTo(size.width - bracketInset, bracketInset)
                            lineTo(size.width - bracketInset, bracketInset + filigreeLen)
                        },
                        Path().apply {
                            moveTo(bracketInset, size.height - bracketInset - filigreeLen)
                            lineTo(bracketInset, size.height - bracketInset)
                            lineTo(bracketInset + filigreeLen, size.height - bracketInset)
                        },
                        Path().apply {
                            moveTo(size.width - bracketInset - filigreeLen, size.height - bracketInset)
                            lineTo(size.width - bracketInset, size.height - bracketInset)
                            lineTo(size.width - bracketInset, size.height - bracketInset - filigreeLen)
                        },
                    )
                    val rivets = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    onDrawBehind {
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                        )
                        drawRect(brush = lampBrush)
                        brackets.forEach { drawPath(it, color = filigreeColor, style = filigreeStroke) }
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = EsmFamilDeskPalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { center ->
                            drawCircle(color = EsmFamilDeskPalette.BrassDeep, radius = rivetRadius, center = center)
                            drawCircle(
                                color = EsmFamilDeskPalette.BrassBright.copy(alpha = 0.85f),
                                radius = rivetRadius * 0.45f,
                                center = Offset(center.x - 0.5f, center.y - 0.5f),
                            )
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * نشانگر مدال رتبه برای جدول رده‌بندی (طلا، نقره، برنز، برنجی تیره).
 */
@Composable
internal fun EsmFamilRankCrest(
    rank: Int,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (rank) {
        1 -> EsmFamilDeskPalette.MedalGold
        2 -> EsmFamilDeskPalette.MedalSilver
        3 -> EsmFamilDeskPalette.MedalBronze
        else -> EsmFamilDeskPalette.WalnutInner
    }
    val fgColor = if (rank in 1..3) Color(0xFF1F160C) else EsmFamilDeskPalette.IvoryCream
    val borderColor = if (rank in 1..3) {
        EsmFamilDeskPalette.BrassBright
    } else {
        EsmFamilDeskPalette.BrassMid.copy(alpha = 0.45f)
    }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.3.dp, borderColor),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = efBidiIsolate(PersianDigits.format(rank)),
                style = efTightTextStyle(
                    MaterialTheme.typography.labelLarge,
                    if (size <= 32.dp) 13.sp else 15.sp,
                    18.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Black,
                color = fgColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * پلاک فشرده‌ی اطلاعاتی (دور، تعداد فیلد پرشده، وضعیت تأیید) روی نوار بالای میز تحریر.
 */
@Composable
internal fun EsmFamilDeskPill(
    text: String,
    accentColor: Color = EsmFamilDeskPalette.BrassBright,
    containerColor: Color = EsmFamilDeskPalette.WalnutHud,
    borderColor: Color = accentColor.copy(alpha = 0.50f),
    compact: Boolean = false,
    tabularNums: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = text,
            style = efTightTextStyle(
                MaterialTheme.typography.labelMedium,
                if (compact) 11.sp else 12.sp,
                if (compact) 14.sp else 16.sp,
                tabularNums = tabularNums,
            ),
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp,
            ),
        )
    }
}

/**
 * پوشش مودال با scrim مجزا (برادر و نه والد) جهت حفظ تمیزی درخت معنایی Compose Semantics.
 */
@Composable
internal fun EsmFamilSiblingModalOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 440.dp,
    maxHeight: Dp = 360.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .pointerInput(onDismiss) {
                    detectTapGestures(onTap = { onDismiss() })
                },
        )
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = maxWidth)
                .heightIn(max = maxHeight)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = EsmFamilDeskPalette.WalnutCard,
            border = BorderStroke(1.8.dp, efBrassBorderBrush()),
        ) {
            Box(content = content)
        }
    }
}

/**
 * بنر مهر استاپ با زنگ کلاسیک برای اعلام غیرمسدودکننده پایان زمان نوشتن.
 */
@Composable
internal fun EsmFamilStopStampBanner(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .testTag("esmfamil_stop_stamp_banner"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xF64A1616),
        border = BorderStroke(1.8.dp, EsmFamilDeskPalette.BrassBright),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_ef_stop_bell),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "استاپ! — پایان نوشتن",
                    style = efTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 18.sp),
                    fontWeight = FontWeight.Black,
                    color = EsmFamilDeskPalette.BrassBright,
                )
                Text(
                    text = "برگه‌ها قفل شد و در حال جمع‌آوری است",
                    style = efTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp),
                    color = Color(0xFFFFE4E6),
                )
            }
        }
    }
}

/**
 * راهنمای سریع قوانین و سیستم امتیازدهی «اسم فامیل» داخل مودال برنجی-گردویی.
 */
@Composable
internal fun EsmFamilRulesModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EsmFamilSiblingModalOverlay(
        onDismiss = onDismiss,
        maxWidth = 430.dp,
        maxHeight = 360.dp,
        modifier = modifier.testTag("esmfamil_rules_modal"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = EsmFamilDeskPalette.BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "راهنمای اسم فامیل",
                        style = efTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                        fontWeight = FontWeight.Black,
                        color = EsmFamilDeskPalette.BrassBright,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("esmfamil_rules_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن راهنما",
                        tint = EsmFamilDeskPalette.IvoryCream,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "۱. برای هر ستون، واژه‌ای فارسی بنویسید که با حرف مهرشده‌ی راند شروع شود.",
                    style = efTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = EsmFamilDeskPalette.IvoryCream,
                )
                Text(
                    text = "۲. با پر شدن برگه‌ها یا قبل از پایان زمان، دکمه‌ی «استپ!» را بزنید تا دور قفل شود.",
                    style = efTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    color = EsmFamilDeskPalette.IvoryCream,
                )
                Text(
                    text = "۳. امتیاز هر پاسخ در مرحله‌ی داوری (سازگار با کوررنگی):",
                    style = efTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                    fontWeight = FontWeight.Bold,
                    color = EsmFamilDeskPalette.BrassBright,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_SOLO_UNIQUE, labelPrefix = "تک‌نفره")
                    EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_UNIQUE, labelPrefix = "یکتا")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_DUPLICATE, labelPrefix = "تکراری")
                    EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_INVALID, labelPrefix = "خالی/رد")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "مجموع امتیاز در پایان ${efBidiIsolate("همه‌ی راندها")} برنده‌ی میز تحریر را مشخص می‌کند.",
                    style = efTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 17.sp),
                    color = EsmFamilDeskPalette.TextMutedWarm,
                )
            }
        }
    }
}
