package com.example.ui.codenames

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.model.TableThemeOverride
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesTeam
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

/**
 * حالات اتمسفر میز عملیات ۵×۵ کدنیمز متناسب با نوبت تیم فعال یا پایان بازی.
 */
internal enum class CodenamesTableMood {
    RED_TURN,
    BLUE_TURN,
    DUET_TURN,
    VICTORY_RED,
    VICTORY_BLUE,
    VICTORY_GOLD,
    ASSASSIN_LOSS,
}

/**
 * پالت میز فیزیکی چوب گردوی کهنه، زه برنجی دوبل و مخمل جاسوسی قرمز/آبی/زمردی برای بازی کدنیمز.
 */
internal object CodenamesTablePalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61B120C)
    val WalnutCardInner = Color(0xEC130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    // نوبت تیم قرمز: مخمل mahogany-crimson جاسوسی با نور برنجی گرم
    val RedCenter = Color(0xFF4A1920)
    val RedMid = Color(0xFF2B0E13)
    val RedEdge = Color(0xFF110507)
    val RedGlow = Color(0x45E54B55)

    // نوبت تیم آبی: مخمل midnight-sapphire جاسوسی با نور نقره‌ای-برنجی خنک
    val BlueCenter = Color(0xFF142E4F)
    val BlueMid = Color(0xFF0C1C31)
    val BlueEdge = Color(0xFF050B14)
    val BlueGlow = Color(0x425AA2F8)

    // حالت دوئت: مخمل زمردی همکاری
    val DuetCenter = Color(0xFF143C2F)
    val DuetMid = Color(0xFF0B241C)
    val DuetEdge = Color(0xFF05100D)
    val DuetGlow = Color(0x4034D399)

    // پایان بازی / قاتل
    val VictoryGoldGlow = Color(0x52FDE68A)
    val AssassinCenter = Color(0xFF2E1216)
    val AssassinMid = Color(0xFF180A0D)
    val AssassinEdge = Color(0xFF090405)

    val RubyAccent = Color(0xFFD63B43)
    val RubyBright = Color(0xFFFF8F96)
    val SapphireAccent = Color(0xFF2D76CE)
    val SapphireBright = Color(0xFF8EC5FF)
    val EmeraldAccent = Color(0xFF168A5C)
    val EmeraldBright = Color(0xFF6EE7B7)

    val ObsidianDossier = Color(0xEB101620)
    val ObsidianPlaque = Color(0xEB0C1119)
    val IvoryCream = Color(0xFFFFF5DF)
    val TextMutedWarm = Color(0xFFD5C8B3)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، شمارنده‌ها و نسبت‌ها درون متن فارسی RTL. */
internal fun cnBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val CodenamesTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun cnTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = CodenamesTightLineHeightStyle,
)

internal fun cnBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        CodenamesTablePalette.BrassBright,
        CodenamesTablePalette.BrassMid,
        CodenamesTablePalette.BrassDeep,
        CodenamesTablePalette.BrassMid,
    )
)

internal fun resolveCodenamesTableMood(
    mode: CodenamesMode,
    currentTeam: CodenamesTeam?,
    isMatchFinished: Boolean,
    winningTeam: CodenamesTeam?,
    duetVictory: Boolean?,
    assassinTriggered: Boolean,
): CodenamesTableMood = when {
    isMatchFinished && assassinTriggered -> CodenamesTableMood.ASSASSIN_LOSS
    isMatchFinished && mode == CodenamesMode.CLASSIC_TEAMS -> when (winningTeam) {
        CodenamesTeam.RED -> CodenamesTableMood.VICTORY_RED
        CodenamesTeam.BLUE -> CodenamesTableMood.VICTORY_BLUE
        null -> CodenamesTableMood.VICTORY_GOLD
    }
    isMatchFinished && mode == CodenamesMode.DUET_COOP -> {
        if (duetVictory == true) CodenamesTableMood.VICTORY_GOLD else CodenamesTableMood.ASSASSIN_LOSS
    }
    mode == CodenamesMode.DUET_COOP -> CodenamesTableMood.DUET_TURN
    currentTeam == CodenamesTeam.RED -> CodenamesTableMood.RED_TURN
    else -> CodenamesTableMood.BLUE_TURN
}

/**
 * قاب میز عملیات چوب گردو و مخمل چندحالته برای بازی کدنیمز (نوبت قرمز / آبی / دوئت / پیروزی / قاتل).
 * - بافت چوب گردو (`bg_mp_wood_table.webp`) و پس‌زمینه کدنیمز (`bg_game_codenames.webp`)
 * - تغییر نرم رنگ مخمل، زه برنجی دوبل و پرچ‌های گوشه کش‌شده با `drawWithCache`
 * - احترام کامل به `LocalJamBaziTableVisualPrefs.current.tableThemeOverride`
 */
@Composable
internal fun CodenamesTableShell(
    mood: CodenamesTableMood,
    backdropDrawableRes: Int? = R.drawable.bg_game_codenames,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.WOOD_BOARD,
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
                            CodenamesTableMood.RED_TURN,
                            CodenamesTableMood.VICTORY_RED -> CodenamesTablePalette.RubyBright.copy(alpha = 0.65f)
                            CodenamesTableMood.BLUE_TURN,
                            CodenamesTableMood.VICTORY_BLUE -> CodenamesTablePalette.SapphireBright.copy(alpha = 0.65f)
                            CodenamesTableMood.DUET_TURN -> CodenamesTablePalette.EmeraldBright.copy(alpha = 0.62f)
                            CodenamesTableMood.VICTORY_GOLD -> CodenamesTablePalette.BrassBright.copy(alpha = 0.78f)
                            CodenamesTableMood.ASSASSIN_LOSS -> CodenamesTablePalette.RubyAccent.copy(alpha = 0.8f)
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
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 460 else 0

    val targetCenter = when (mood) {
        CodenamesTableMood.RED_TURN, CodenamesTableMood.VICTORY_RED -> CodenamesTablePalette.RedCenter
        CodenamesTableMood.BLUE_TURN, CodenamesTableMood.VICTORY_BLUE -> CodenamesTablePalette.BlueCenter
        CodenamesTableMood.DUET_TURN -> CodenamesTablePalette.DuetCenter
        CodenamesTableMood.VICTORY_GOLD -> Color(0xFF3A2914)
        CodenamesTableMood.ASSASSIN_LOSS -> CodenamesTablePalette.AssassinCenter
    }
    val targetMid = when (mood) {
        CodenamesTableMood.RED_TURN, CodenamesTableMood.VICTORY_RED -> CodenamesTablePalette.RedMid
        CodenamesTableMood.BLUE_TURN, CodenamesTableMood.VICTORY_BLUE -> CodenamesTablePalette.BlueMid
        CodenamesTableMood.DUET_TURN -> CodenamesTablePalette.DuetMid
        CodenamesTableMood.VICTORY_GOLD -> Color(0xFF21160A)
        CodenamesTableMood.ASSASSIN_LOSS -> CodenamesTablePalette.AssassinMid
    }
    val targetEdge = when (mood) {
        CodenamesTableMood.RED_TURN, CodenamesTableMood.VICTORY_RED -> CodenamesTablePalette.RedEdge
        CodenamesTableMood.BLUE_TURN, CodenamesTableMood.VICTORY_BLUE -> CodenamesTablePalette.BlueEdge
        CodenamesTableMood.DUET_TURN -> CodenamesTablePalette.DuetEdge
        CodenamesTableMood.VICTORY_GOLD -> Color(0xFF090605)
        CodenamesTableMood.ASSASSIN_LOSS -> CodenamesTablePalette.AssassinEdge
    }
    val targetGlow = when (mood) {
        CodenamesTableMood.RED_TURN -> CodenamesTablePalette.RedGlow
        CodenamesTableMood.BLUE_TURN -> CodenamesTablePalette.BlueGlow
        CodenamesTableMood.DUET_TURN -> CodenamesTablePalette.DuetGlow
        CodenamesTableMood.VICTORY_RED,
        CodenamesTableMood.VICTORY_BLUE,
        CodenamesTableMood.VICTORY_GOLD -> CodenamesTablePalette.VictoryGoldGlow
        CodenamesTableMood.ASSASSIN_LOSS -> CodenamesTablePalette.RedGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "cn_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "cn_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "cn_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "cn_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CodenamesTablePalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_codenames_ops_desk),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.92f),
        )
        if (backdropDrawableRes != null) {
            Image(
                painter = painterResource(id = backdropDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.08f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val railPad = 5.dp.toPx()
                    val innerRailPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val brassGrad = Brush.linearGradient(
                        listOf(
                            CodenamesTablePalette.BrassBright.copy(alpha = 0.85f),
                            CodenamesTablePalette.BrassMid.copy(alpha = 0.72f),
                            CodenamesTablePalette.BrassDeep.copy(alpha = 0.78f),
                            CodenamesTablePalette.BrassMid.copy(alpha = 0.74f),
                        )
                    )
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val rivetRadius = 2.4.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val feltTopLeft = Offset(railPad, railPad)
                    val feltSize = Size(
                        (size.width - railPad * 2f).coerceAtLeast(1f),
                        (size.height - railPad * 2f).coerceAtLeast(1f),
                    )
                    val innerTopLeft = Offset(innerRailPad, innerRailPad)
                    val innerSize = Size(
                        (size.width - innerRailPad * 2f).coerceAtLeast(1f),
                        (size.height - innerRailPad * 2f).coerceAtLeast(1f),
                    )
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.44f
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = 0.44f),
                            feltMid.copy(alpha = 0.54f),
                            feltEdge.copy(alpha = 0.72f),
                        ),
                        center = Offset(cx, cy),
                        radius = maxOf(size.width, size.height) * 0.78f,
                    )
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(cx, size.height * 0.25f),
                        radius = maxOf(size.width, size.height) * 0.56f,
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(Color(0x46000000), Color.Transparent, Color(0x58000000)),
                    )
                    val rivets = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    onDrawBehind {
                        drawRect(brush = vignetteBrush)
                        drawRoundRect(
                            brush = feltBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                        )
                        drawRoundRect(
                            brush = glowBrush,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                        )
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = CodenamesTablePalette.BrassBright.copy(alpha = 0.26f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pos ->
                            drawCircle(
                                color = CodenamesTablePalette.BrassDeep,
                                radius = rivetRadius + 0.8f,
                                center = pos,
                            )
                            drawCircle(
                                color = CodenamesTablePalette.BrassBright,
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
 * نوار وضعیت فشرده تک‌ردیفه میز کدنیمز با دکمه‌های ۴۸dp (بدون اندازه اجباری کمتر از ۴۸dp روی IconButton).
 */
@Composable
internal fun CodenamesCompactHudBar(
    roleTitleFa: String,
    compact: Boolean,
    showDuetInfoButton: Boolean,
    onToggleDuetInfo: () -> Unit,
    showKeycardToggle: Boolean,
    hideKeycardOverlay: Boolean,
    onToggleKeycard: () -> Unit,
    showEarlyTermButton: Boolean,
    onProposeEarlyTermination: () -> Unit,
    onRequestLeave: () -> Unit,
    modifier: Modifier = Modifier,
    scoreContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, CodenamesTablePalette.BrassMid.copy(alpha = 0.52f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = CodenamesTablePalette.WalnutCard.copy(alpha = 0.94f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "کدنیمز",
                    style = cnTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        fontSize = if (compact) 12.5.sp else 14.sp,
                        lineHeight = if (compact) 15.sp else 17.sp,
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = CodenamesTablePalette.BrassBright,
                    maxLines = 1,
                )
                Text(
                    text = roleTitleFa,
                    style = cnTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        lineHeight = 12.sp,
                    ),
                    color = CodenamesTablePalette.TextMutedWarm,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            scoreContent?.invoke()

            LocalSessionChatAction.current?.invoke()

            if (showDuetInfoButton) {
                IconButton(
                    onClick = onToggleDuetInfo,
                    modifier = Modifier.testTag("cn_duet_info_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "راهنمای حالت دوئت",
                        tint = CodenamesTablePalette.EmeraldBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (showKeycardToggle) {
                IconButton(
                    onClick = onToggleKeycard,
                    modifier = Modifier.testTag("codenames_toggle_keycard_button"),
                ) {
                    Icon(
                        imageVector = if (hideKeycardOverlay) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (hideKeycardOverlay) "نمایش نقشه کلید" else "مخفی کردن نقشه کلید",
                        tint = CodenamesTablePalette.BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (showEarlyTermButton) {
                IconButton(
                    onClick = onProposeEarlyTermination,
                    modifier = Modifier.testTag("cn_early_term_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = "پیشنهاد پایان زودهنگام",
                        tint = CodenamesTablePalette.IvoryCream,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            IconButton(
                onClick = onRequestLeave,
                modifier = Modifier.testTag("cn_leave_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "خروج از اتاق",
                    tint = CodenamesTablePalette.RubyBright,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * پلاک برنجی فشرده شمارنده مأموران باقی‌مانده تیم (با ایزوله‌سازی BiDi، نشان مجسمه‌ای و ارقام هم‌عرض).
 */
@Composable
internal fun CodenamesAgentCountPlaque(
    prefixFa: String,
    countText: String,
    fillColor: Color,
    borderColor: Color,
    contentColor: Color,
    isActiveTurn: Boolean,
    compact: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    crestRes: Int? = null,
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = fillColor,
        border = BorderStroke(
            width = if (isActiveTurn) 1.7.dp else 1.dp,
            color = if (isActiveTurn) CodenamesTablePalette.BrassBright else borderColor,
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 4.dp else 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (crestRes != null) {
                Image(
                    painter = painterResource(id = crestRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 14.dp else 17.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(if (compact) 6.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (isActiveTurn) CodenamesTablePalette.BrassBright else contentColor.copy(alpha = 0.65f)),
                )
            }
            Text(
                text = "$prefixFa ${cnBidiIsolate(countText)}",
                style = cnTightTextStyle(
                    MaterialTheme.typography.labelLarge,
                    fontSize = if (compact) 11.sp else 12.5.sp,
                    lineHeight = if (compact) 13.5.sp else 15.5.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * بنر تشریفاتی برنجی و ابسیدین غیرمسدودکننده برای رویدادهای مهم کدنیمز (سرنخ جدید، قاتل، پیروزی).
 */
@Composable
internal fun CodenamesCeremonialBanner(
    titleFa: String,
    subtitleFa: String? = null,
    accentColor: Color = CodenamesTablePalette.BrassBright,
    crestRes: Int? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .testTag("cn_ceremonial_banner"),
        shape = RoundedCornerShape(16.dp),
        color = CodenamesTablePalette.ObsidianDossier.copy(alpha = 0.96f),
        border = BorderStroke(1.6.dp, accentColor.copy(alpha = 0.88f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (crestRes != null) {
                Image(
                    painter = painterResource(id = crestRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = titleFa,
                    style = cnTightTextStyle(MaterialTheme.typography.titleMedium, 14.5.sp, 18.sp),
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitleFa.isNullOrBlank()) {
                    Text(
                        text = subtitleFa,
                        style = cnTightTextStyle(MaterialTheme.typography.labelMedium, 11.5.sp, 14.sp),
                        color = CodenamesTablePalette.IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * لایه تیره مستقل (sibling) برای پوشش‌های درون‌درختی بدون ادغام Semantics.
 */
@Composable
internal fun CodenamesSiblingModalOverlay(
    onDismiss: () -> Unit,
    maxWidth: Dp = 440.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    // Separate sibling scrim to preserve unmerged Compose semantics
    Box(
        modifier = Modifier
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
        Surface(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = 480.dp),
            shape = RoundedCornerShape(18.dp),
            color = CodenamesTablePalette.WalnutCard,
            border = BorderStroke(1.5.dp, cnBrassBorderBrush()),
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
