package com.example.ui.spy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.spy.SpyLocation
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundWinnerSide
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlinx.coroutines.delay

/**
 * حالات نورپردازی و مخمل میز عملیات جاسوس متناسب با فاز فعال بازی.
 */
internal enum class SpyNoirMood {
    BRIEFING,
    ALERT,
    VICTORY,
}

/**
 * پالت میز چوب گردوی کهنه، زه برنجی دوبل و مخمل اطلاعاتی نوآر برای بازی جاسوس.
 */
internal object SpyNoirPalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61B120C)
    val WalnutCardInner = Color(0xEC130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    // فاز معرفی و گفت‌وگو: مخمل slate-emerald اطلاعاتی با نور گرم چراغ رومیزی
    val BriefingCenter = Color(0xFF143530)
    val BriefingMid = Color(0xFF0C201E)
    val BriefingEdge = Color(0xFF060E0E)
    val BriefingGlow = Color(0x3D10B981)

    // فاز اتهام / رأی‌گیری / حدس جاسوس: مخمل crimson-burgundy پرتنش
    val AlertCenter = Color(0xFF451721)
    val AlertMid = Color(0xFF250B11)
    val AlertEdge = Color(0xFF0E0406)
    val AlertGlow = Color(0x45E04356)

    // فاز افشا و نتیجه
    val VictoryGlow = Color(0x52FDE68A)

    val EmeraldAccent = Color(0xFF0E7454)
    val EmeraldBright = Color(0xFF6EE7B7)
    val CrimsonAccent = Color(0xFFB42336)
    val CrimsonBright = Color(0xFFFF8C9A)
    val TealAction = Color(0xFF0E7490)
    val TealDeep = Color(0xFF155E75)

    val ObsidianDossier = Color(0xEA10161F)
    val ObsidianPlaque = Color(0xEA0C1118)
    val ParchmentLight = Color(0xFFF6EED9)
    val ParchmentInk = Color(0xFF251A10)
    val IvoryCream = Color(0xFFFFF5DF)
    val TextMutedWarm = Color(0xFFD5C8B3)
    val CrossedMuted = Color(0xFF8C8173)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، زمان‌سنج‌ها و شمارنده‌ها درون متن فارسی RTL. */
internal fun spyBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val SpyTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun spyTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = SpyTightLineHeightStyle,
)

internal fun spyBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        SpyNoirPalette.BrassBright,
        SpyNoirPalette.BrassMid,
        SpyNoirPalette.BrassDeep,
        SpyNoirPalette.BrassMid,
    )
)

internal fun formatSpyTimerFa(remainingMs: Long): String {
    val totalSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val mm = PersianDigits.format(mins)
    val ss = PersianDigits.format(secs).padStart(2, '۰')
    return spyBidiIsolate("$mm:$ss")
}

/**
 * قاب میز عملیات چوب گردو و مخمل چندحالته برای بازی جاسوس (Briefing / Alert / Victory).
 * - بافت چوب گردو (`bg_mp_wood_table.webp`) و پس‌زمینه پرونده نوآر (`bg_game_spy.webp`)
 * - سطح مخملی، خطوط رادار اطلاعاتی، زه برنجی دوبل و چهار پرچ برنجی کش‌شده با `drawWithCache`
 * - احترام کامل به `LocalJamBaziTableVisualPrefs.current.tableThemeOverride`
 */
@Composable
internal fun SpyNoirTableShell(
    mood: SpyNoirMood,
    winnerSide: SpyRoundWinnerSide? = null,
    backdropDrawableRes: Int? = R.drawable.bg_noir_mystery_desk,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.NOIR_NIGHT,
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
                        val color = when (mood) {
                            SpyNoirMood.VICTORY -> SpyNoirPalette.BrassBright.copy(alpha = 0.78f)
                            SpyNoirMood.ALERT -> SpyNoirPalette.CrimsonBright.copy(alpha = 0.68f)
                            SpyNoirMood.BRIEFING -> SpyNoirPalette.BrassMid.copy(alpha = 0.56f)
                        }
                        onDrawBehind {
                            drawRoundRect(
                                color = color,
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

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 520 else 0

    val targetCenter = when (mood) {
        SpyNoirMood.BRIEFING -> SpyNoirPalette.BriefingCenter
        SpyNoirMood.ALERT -> SpyNoirPalette.AlertCenter
        SpyNoirMood.VICTORY -> when (winnerSide) {
            SpyRoundWinnerSide.CITIZENS -> Color(0xFF153B2F)
            SpyRoundWinnerSide.SPIES -> Color(0xFF47151E)
            SpyRoundWinnerSide.NONE_CANCELLED, null -> Color(0xFF3A2914)
        }
    }
    val targetMid = when (mood) {
        SpyNoirMood.BRIEFING -> SpyNoirPalette.BriefingMid
        SpyNoirMood.ALERT -> SpyNoirPalette.AlertMid
        SpyNoirMood.VICTORY -> when (winnerSide) {
            SpyRoundWinnerSide.CITIZENS -> Color(0xFF0A211A)
            SpyRoundWinnerSide.SPIES -> Color(0xFF260A10)
            SpyRoundWinnerSide.NONE_CANCELLED, null -> Color(0xFF21160A)
        }
    }
    val targetEdge = when (mood) {
        SpyNoirMood.BRIEFING -> SpyNoirPalette.BriefingEdge
        SpyNoirMood.ALERT -> SpyNoirPalette.AlertEdge
        SpyNoirMood.VICTORY -> Color(0xFF090605)
    }
    val targetGlow = when (mood) {
        SpyNoirMood.BRIEFING -> SpyNoirPalette.BriefingGlow
        SpyNoirMood.ALERT -> SpyNoirPalette.AlertGlow
        SpyNoirMood.VICTORY -> SpyNoirPalette.VictoryGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "spy_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "spy_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "spy_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "spy_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015)),
    ) {
        if (backdropDrawableRes != null) {
            Image(
                painter = painterResource(id = backdropDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(
                        when (mood) {
                            SpyNoirMood.BRIEFING -> 0.56f
                            SpyNoirMood.ALERT -> 0.44f
                            SpyNoirMood.VICTORY -> 0.52f
                        }
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val railPad = 6.dp.toPx()
                    val innerRailPad = 10.dp.toPx()
                    val outerCorner = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                    val innerCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    val brassGrad = Brush.linearGradient(
                        listOf(
                            SpyNoirPalette.BrassBright.copy(alpha = 0.85f),
                            SpyNoirPalette.BrassMid.copy(alpha = 0.72f),
                            SpyNoirPalette.BrassDeep.copy(alpha = 0.78f),
                            SpyNoirPalette.BrassMid.copy(alpha = 0.75f),
                        )
                    )
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.9.dp.toPx())
                    val ringStroke = Stroke(width = 0.85.dp.toPx())
                    val rivetRadius = 2.6.dp.toPx()
                    val rivetInset = 13.dp.toPx()

                    val feltRectTopLeft = Offset(railPad, railPad)
                    val feltRectSize = Size(
                        (size.width - railPad * 2f).coerceAtLeast(1f),
                        (size.height - railPad * 2f).coerceAtLeast(1f),
                    )
                    val innerRectTopLeft = Offset(innerRailPad, innerRailPad)
                    val innerRectSize = Size(
                        (size.width - innerRailPad * 2f).coerceAtLeast(1f),
                        (size.height - innerRailPad * 2f).coerceAtLeast(1f),
                    )
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.40f
                    val maxR = minOf(size.width, size.height) * 0.45f
                    val radarTint = when (mood) {
                        SpyNoirMood.ALERT -> SpyNoirPalette.CrimsonBright.copy(alpha = 0.11f)
                        SpyNoirMood.VICTORY -> SpyNoirPalette.BrassBright.copy(alpha = 0.10f)
                        SpyNoirMood.BRIEFING -> SpyNoirPalette.EmeraldBright.copy(alpha = 0.11f)
                    }
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = if (mood == SpyNoirMood.BRIEFING) 0.54f else 0.64f),
                            feltMid.copy(alpha = if (mood == SpyNoirMood.BRIEFING) 0.72f else 0.80f),
                            feltEdge.copy(alpha = 0.88f),
                        ),
                        center = Offset(cx, cy),
                        radius = maxOf(size.width, size.height) * 0.78f,
                    )
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = Offset(cx, size.height * 0.24f),
                        radius = maxOf(size.width, size.height) * 0.56f,
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(Color(0x55000000), Color.Transparent, Color(0x66000000)),
                    )
                    val rivets = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    val sweepBrush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, radarTint, Color.Transparent),
                        center = Offset(cx, cy),
                    )

                    onDrawBehind {
                        drawRect(brush = vignetteBrush)
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = outerCorner,
                        )
                        drawRoundRect(
                            brush = glowBrush,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = outerCorner,
                        )
                        // Subtle intelligence radar reticle lines
                        for (step in 1..3) {
                            drawCircle(
                                color = radarTint,
                                radius = maxR * (step / 3f),
                                center = Offset(cx, cy),
                                style = ringStroke,
                            )
                        }
                        drawLine(
                            color = radarTint,
                            start = Offset(cx - maxR, cy),
                            end = Offset(cx + maxR, cy),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                        drawLine(
                            color = radarTint,
                            start = Offset(cx, cy - maxR),
                            end = Offset(cx, cy + maxR),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                        drawArc(
                            brush = sweepBrush,
                            startAngle = -55f,
                            sweepAngle = 62f,
                            useCenter = true,
                            topLeft = Offset(cx - maxR, cy - maxR),
                            size = Size(maxR * 2f, maxR * 2f),
                        )
                        // Double inlaid brass rails
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltRectTopLeft,
                            size = feltRectSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = SpyNoirPalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = innerRectTopLeft,
                            size = innerRectSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        // Four corner brass rivets
                        rivets.forEach { pos ->
                            drawCircle(
                                color = SpyNoirPalette.BrassDeep,
                                radius = rivetRadius + 0.8f,
                                center = pos,
                            )
                            drawCircle(
                                color = SpyNoirPalette.BrassBright,
                                radius = rivetRadius,
                                center = pos,
                            )
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * نوار وضعیت فشرده تک‌ردیفه میز عملیات جاسوس با دکمه‌های ۴۸dp و منوی خروج امن.
 */
@Composable
internal fun SpyCompactHudBar(
    phase: SpyRoundPhase,
    mood: SpyNoirMood,
    roundIndex: Int,
    totalRounds: Int,
    titleFa: String,
    compact: Boolean,
    onProposeEarlyTermination: (() -> Unit)?,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    trailingExtra: (@Composable () -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.48f), RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = SpyNoirPalette.WalnutCard.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpyPhaseMedallion(
                phase = phase,
                mood = mood,
                roundIndex = roundIndex,
                totalRounds = totalRounds,
                phaseLabelFa = titleFa,
                compact = compact,
                modifier = Modifier.weight(1f),
            )

            trailingExtra?.invoke()

            LocalSessionChatAction.current?.invoke()

            if (onProposeEarlyTermination != null) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("spy_match_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "گزینه‌های مسابقه",
                            tint = SpyNoirPalette.IvoryCream,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = SpyNoirPalette.WalnutCard,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "پیشنهاد پایان زودهنگام مسابقه",
                                    color = SpyNoirPalette.IvoryCream,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = SpyNoirPalette.BrassBright,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onProposeEarlyTermination()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "خروج امن از اتاق",
                                    color = SpyNoirPalette.CrimsonBright,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = null,
                                    tint = SpyNoirPalette.CrimsonBright,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestLeaveRoom()
                            },
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = onRequestLeaveRoom,
                    modifier = Modifier.testTag("spy_results_leave_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "خروج امن از اتاق",
                        tint = SpyNoirPalette.CrimsonBright,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * مدالیون برنجی فشرده نمایش فاز جاری و شماره راند (با ایزوله‌سازی BiDi).
 */
@Composable
internal fun SpyPhaseMedallion(
    phase: SpyRoundPhase,
    mood: SpyNoirMood,
    roundIndex: Int,
    totalRounds: Int,
    phaseLabelFa: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val icon: ImageVector = when (phase) {
        SpyRoundPhase.ROLE_REVEAL -> Icons.Rounded.VisibilityOff
        SpyRoundPhase.DISCUSSION -> Icons.Rounded.RecordVoiceOver
        SpyRoundPhase.VOTING, SpyRoundPhase.FINAL_VOTING -> Icons.Rounded.Gavel
        SpyRoundPhase.SPY_GUESS -> Icons.Rounded.Shield
        SpyRoundPhase.ROUND_REVEAL, SpyRoundPhase.MATCH_FINISHED -> Icons.Rounded.EmojiEvents
        else -> Icons.Rounded.Explore
    }
    val accent = when (mood) {
        SpyNoirMood.ALERT -> SpyNoirPalette.CrimsonBright
        SpyNoirMood.VICTORY -> SpyNoirPalette.BrassBright
        SpyNoirMood.BRIEFING -> SpyNoirPalette.EmeraldBright
    }
    val badgeBg = when (mood) {
        SpyNoirMood.ALERT -> Color(0xFF4F1622)
        SpyNoirMood.VICTORY -> Color(0xFF3E2C12)
        SpyNoirMood.BRIEFING -> Color(0xFF103730)
    }

    val crestDrawableRes: Int? = when (phase) {
        SpyRoundPhase.ROLE_REVEAL -> R.drawable.ic_noir_sealed_envelope
        SpyRoundPhase.VOTING, SpyRoundPhase.FINAL_VOTING -> R.drawable.ic_noir_vote_gavel
        SpyRoundPhase.SPY_GUESS -> R.drawable.ic_spy_classified_badge
        else -> null
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
    ) {
        Surface(
            modifier = Modifier.size(if (compact) 32.dp else 36.dp),
            shape = CircleShape,
            color = badgeBg,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (crestDrawableRes != null) {
                    Image(
                        painter = painterResource(id = crestDrawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(if (compact) 17.dp else 19.dp),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = phaseLabelFa,
                style = spyTightTextStyle(
                    MaterialTheme.typography.titleSmall,
                    fontSize = if (compact) 13.sp else 14.sp,
                    lineHeight = if (compact) 16.sp else 18.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = SpyNoirPalette.IvoryCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val roundLabel = if (phase == SpyRoundPhase.MATCH_FINISHED) {
                "پایان پرونده مسابقه"
            } else {
                val rStr = spyBidiIsolate("${PersianDigits.format(roundIndex)}/${PersianDigits.format(totalRounds)}")
                "راند $rStr"
            }
            Text(
                text = roundLabel,
                style = spyTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 12.sp else 14.sp,
                    tabularNums = true,
                ),
                color = SpyNoirPalette.TextMutedWarm,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * پلاک برنجی زمان‌سنج فشرده با ارقام هم‌عرض و رنگ‌تغییر هشدار هنگام اتمام زمان.
 */
@Composable
internal fun SpyTimerPlaque(
    remainingMs: Long,
    urgentThresholdSec: Int = 30,
    compact: Boolean = false,
    testTag: String = "spy_discussion_timer",
    modifier: Modifier = Modifier,
) {
    val totalSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val isUrgent = totalSec <= urgentThresholdSec
    val formatted = formatSpyTimerFa(remainingMs)
    val borderColor = if (isUrgent) {
        SpyNoirPalette.CrimsonBright.copy(alpha = 0.88f)
    } else {
        SpyNoirPalette.BrassMid.copy(alpha = 0.65f)
    }
    val bgColor = if (isUrgent) Color(0xFF42101A) else SpyNoirPalette.ObsidianPlaque
    val fgColor = if (isUrgent) SpyNoirPalette.CrimsonBright else SpyNoirPalette.BrassBright

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isUrgent) 1.6.dp else 1.2.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "زمان باقی‌مانده راند",
                tint = fgColor,
                modifier = Modifier.size(if (compact) 16.dp else 20.dp),
            )
            Text(
                text = formatted,
                style = spyTightTextStyle(
                    MaterialTheme.typography.titleLarge,
                    fontSize = if (compact) 18.sp else 24.sp,
                    lineHeight = if (compact) 21.sp else 28.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.ExtraBold,
                color = fgColor,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

/**
 * مهر کج «محرمانه» روی پرونده نقش‌ها.
 */
@Composable
internal fun SpyTopSecretStamp(
    textFa: String,
    accent: Color = SpyNoirPalette.CrimsonBright,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.graphicsLayer { rotationZ = -5f },
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.82f)),
    ) {
        Text(
            text = textFa,
            style = spyTightTextStyle(
                MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 10.sp else 11.sp,
                lineHeight = if (compact) 12.sp else 14.sp,
            ),
            fontWeight = FontWeight.Black,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 3.dp),
        )
    }
}

/**
 * کاشی مکان برنجی فشرده برای جدول یادداشت شخصی (خط‌زدن محلی) و حدس مکان جاسوس.
 */
@Composable
internal fun SpyLocationTile(
    location: SpyLocation,
    isCrossed: Boolean,
    compact: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCategory: Boolean = false,
) {
    val bgColor = if (isCrossed) {
        SpyNoirPalette.ObsidianPlaque.copy(alpha = 0.55f)
    } else {
        SpyNoirPalette.WalnutCard.copy(alpha = 0.94f)
    }
    val borderColor = if (isCrossed) {
        SpyNoirPalette.CrossedMuted.copy(alpha = 0.35f)
    } else {
        SpyNoirPalette.BrassMid.copy(alpha = 0.48f)
    }
    val textColor = if (isCrossed) SpyNoirPalette.CrossedMuted else SpyNoirPalette.IvoryCream

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 6.dp else 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = if (isCrossed) SpyNoirPalette.CrossedMuted else SpyNoirPalette.BrassMid,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = location.nameFa,
                    style = spyTightTextStyle(
                        MaterialTheme.typography.labelLarge,
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        lineHeight = if (compact) 14.sp else 16.sp,
                    ),
                    fontWeight = if (isCrossed) FontWeight.Normal else FontWeight.SemiBold,
                    color = textColor,
                    textDecoration = if (isCrossed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showCategory && location.categoryFa.isNotBlank()) {
                    Text(
                        text = location.categoryFa,
                        style = spyTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            lineHeight = 11.5.sp,
                        ),
                        color = SpyNoirPalette.TextMutedWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * کارت پرونده مظنون/بازیکن با قاب چوب گردو و حاشیه برنجی برای رأی‌گیری و انتخاب هدف.
 */
@Composable
internal fun SpySuspectDossierCard(
    displayName: String,
    subtitle: String?,
    trailingBadge: String?,
    enabled: Boolean,
    isHighlighted: Boolean = false,
    compact: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isHighlighted -> Color(0xFF451923)
        enabled -> SpyNoirPalette.ObsidianDossier
        else -> SpyNoirPalette.ObsidianPlaque.copy(alpha = 0.62f)
    }
    val borderColor = when {
        isHighlighted -> SpyNoirPalette.CrimsonBright.copy(alpha = 0.85f)
        enabled -> SpyNoirPalette.BrassMid.copy(alpha = 0.56f)
        else -> SpyNoirPalette.CrossedMuted.copy(alpha = 0.30f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 7.dp else 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isHighlighted) SpyNoirPalette.CrimsonAccent else SpyNoirPalette.WalnutCard,
                    border = BorderStroke(1.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.55f)),
                    modifier = Modifier.size(if (compact) 28.dp else 32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isHighlighted) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (isHighlighted) SpyNoirPalette.IvoryCream else SpyNoirPalette.BrassBright,
                            modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = displayName,
                        style = spyTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            fontSize = if (compact) 12.5.sp else 14.sp,
                            lineHeight = if (compact) 15.sp else 18.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) SpyNoirPalette.IvoryCream else SpyNoirPalette.TextMutedWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                            ),
                            color = SpyNoirPalette.TextMutedWarm,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (!trailingBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SpyNoirPalette.WalnutCardInner,
                    border = BorderStroke(0.9.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = trailingBadge,
                        style = spyTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.5.sp else 11.5.sp,
                            lineHeight = 14.sp,
                            tabularNums = true,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = SpyNoirPalette.BrassBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * لایه تیره مستقل (sibling) برای پوشش پرونده‌ها و مودال‌های درون‌درختی بدون ادغام Semantics.
 */
@Composable
internal fun SpyDossierModalOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 460.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    // Separate sibling scrim to avoid merging semantics with overlay controls
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(30f)
            .background(Color(0xBC060403))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(31f)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SpyNoirPalette.WalnutCard,
                border = BorderStroke(1.5.dp, spyBrassBorderBrush()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    content = content,
                )
            }
        }
    }
}

/**
 * مهر/اعلان غیرمسدودکننده گذار فاز نوآر در بازی جاسوس (اتهام / رأی‌گیری نهایی / حدس جاسوس / افشا).
 * - تابع سرعت انیمیشن سراسری ([LocalGameAnimationSpeed]) و تنظیم انیمیشن کاربر
 * - آنی در تست‌ها (`GamePacingConfig.instantForTests = true`) و بدون `shadowElevation`
 */
@Composable
internal fun SpyNoirTransitionBanner(
    triggerKey: Any?,
    drawableRes: Int,
    titleFa: String,
    accent: Color = SpyNoirPalette.BrassBright,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    var visible by remember(triggerKey) { mutableStateOf(false) }

    LaunchedEffect(triggerKey, animationsEnabled, animSpeed) {
        if (triggerKey == null || !animationsEnabled || GamePacingConfig.instantForTests) {
            visible = false
            return@LaunchedEffect
        }
        visible = true
        delay(animSpeed.scaleDurationMs(1350).coerceIn(350, 2600).toLong())
        visible = false
    }

    val enterMs = animSpeed.scaleDurationMs(220).coerceIn(100, 460)
    val exitMs = animSpeed.scaleDurationMs(240).coerceIn(100, 480)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(enterMs)) + scaleIn(initialScale = 0.88f, animationSpec = tween(enterMs, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(exitMs)) + scaleOut(targetScale = 0.94f, animationSpec = tween(exitMs)),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF011141C),
                border = BorderStroke(1.4.dp, accent.copy(alpha = 0.82f)),
                modifier = Modifier
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                    .testTag("spy_noir_transition_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = titleFa,
                        style = spyTightTextStyle(MaterialTheme.typography.titleSmall, 13.5.sp, 17.sp),
                        fontWeight = FontWeight.Black,
                        color = SpyNoirPalette.IvoryCream,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
