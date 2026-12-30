package com.example.ui.golyapooch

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.TableThemeOverride
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRoundOutcomeKind
import com.example.game.golyapooch.GolYaPoochTeam
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * حالات اتمسفر میز تالار سنتی ایرانی در بازی «گل یا پوچ».
 */
internal enum class GolYaPoochTableMood {
    HIDING,
    GUESSING,
    REVEAL_GOL_FOUND,
    REVEAL_OUTSMARTED,
    VICTORY,
}

/**
 * پالت میز فیزیکی چوب گردوی منبت، زه برنجی دوبل و مخمل تالار ایرانی برای «گل یا پوچ».
 */
internal object GolYaPoochTablePalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61B110C)
    val WalnutCardInner = Color(0xEC130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    // فاز پنهان کردن گل: گرمای کهربایی-فیروزه‌ای تالار ایرانی
    val HidingCenter = Color(0xFF184245)
    val HidingMid = Color(0xFF0E262A)
    val HidingEdge = Color(0xFF071113)
    val HidingGlow = Color(0x40F59E0B)

    // فاز حدس و تعلیق: مخمل یاقوتی-گردویی عمیق
    val GuessingCenter = Color(0xFF4D1622)
    val GuessingMid = Color(0xFF2B0B13)
    val GuessingEdge = Color(0xFF110408)
    val GuessingGlow = Color(0x42E11D48)

    // فاز رو شدن با یافتن گل / قهرمانی: هاله زمردی-طلایی
    val VictoryCenter = Color(0xFF174532)
    val VictoryMid = Color(0xFF0C261B)
    val VictoryEdge = Color(0xFF05110C)
    val VictoryGlow = Color(0x52FDE68A)

    // فاز دفاع / پوچ: یاقوتی-برنجی
    val OutsmartCenter = Color(0xFF451A19)
    val OutsmartMid = Color(0xFF260D0D)
    val OutsmartEdge = Color(0xFF0F0505)
    val OutsmartGlow = Color(0x44F59E0B)

    val RubyAccent = Color(0xFFD63B43)
    val RubyBright = Color(0xFFFF8F96)
    val TurquoiseAccent = Color(0xFF14B8A6)
    val TurquoiseBright = Color(0xFF5EEAD4)
    val EmeraldAccent = Color(0xFF168A5C)
    val EmeraldBright = Color(0xFF6EE7B7)
    val SapphireAction = Color(0xFF2563EB)

    val ObsidianCoaster = Color(0xEB101014)
    val ObsidianPlaque = Color(0xEB110C0B)
    val IvoryCream = Color(0xFFFFF5DF)
    val TextMutedWarm = Color(0xFFD9C9B3)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، نسبت‌ها و شمارنده‌ها درون متن فارسی RTL. */
internal fun gypBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val GolYaPoochTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun gypTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = GolYaPoochTightLineHeightStyle,
)

internal fun gypBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        GolYaPoochTablePalette.BrassBright,
        GolYaPoochTablePalette.BrassMid,
        GolYaPoochTablePalette.BrassDeep,
        GolYaPoochTablePalette.BrassMid,
    )
)

internal fun resolveGolYaPoochTableMood(state: GolYaPoochMatchState): GolYaPoochTableMood = when (state.phase) {
    GolYaPoochPhase.HIDING -> GolYaPoochTableMood.HIDING
    GolYaPoochPhase.GUESSING -> GolYaPoochTableMood.GUESSING
    GolYaPoochPhase.REVEAL -> {
        if (state.lastReveal?.outcomeKind == GolYaPoochRoundOutcomeKind.GUESSER_FOUND_GOL) {
            GolYaPoochTableMood.REVEAL_GOL_FOUND
        } else {
            GolYaPoochTableMood.REVEAL_OUTSMARTED
        }
    }
    GolYaPoochPhase.MATCH_FINISHED -> GolYaPoochTableMood.VICTORY
}

/**
 * قاب میز تالار سنتی ایرانی با چوب گردوی منبت (`bg_mp_wood_table.webp`)، زه برنجی دوبل،
 * پرچ‌های گوشه و شمسه مرکزی کم‌رنگ با `drawWithCache` که نور مخمل آن متناسب با فاز بازی تغییر می‌کند.
 * - احترام کامل به `LocalJamBaziTableVisualPrefs.current.tableThemeOverride`.
 */
@Composable
internal fun GolYaPoochTableShell(
    mood: GolYaPoochTableMood,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.PERSIAN_CARPET_CRIMSON,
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
                            GolYaPoochTableMood.HIDING -> GolYaPoochTablePalette.TurquoiseBright.copy(alpha = 0.62f)
                            GolYaPoochTableMood.GUESSING -> GolYaPoochTablePalette.RubyBright.copy(alpha = 0.65f)
                            GolYaPoochTableMood.REVEAL_GOL_FOUND,
                            GolYaPoochTableMood.VICTORY -> GolYaPoochTablePalette.BrassBright.copy(alpha = 0.80f)
                            GolYaPoochTableMood.REVEAL_OUTSMARTED -> GolYaPoochTablePalette.BrassMid.copy(alpha = 0.72f)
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
        GolYaPoochTableMood.HIDING -> GolYaPoochTablePalette.HidingCenter
        GolYaPoochTableMood.GUESSING -> GolYaPoochTablePalette.GuessingCenter
        GolYaPoochTableMood.REVEAL_GOL_FOUND,
        GolYaPoochTableMood.VICTORY -> GolYaPoochTablePalette.VictoryCenter
        GolYaPoochTableMood.REVEAL_OUTSMARTED -> GolYaPoochTablePalette.OutsmartCenter
    }
    val targetMid = when (mood) {
        GolYaPoochTableMood.HIDING -> GolYaPoochTablePalette.HidingMid
        GolYaPoochTableMood.GUESSING -> GolYaPoochTablePalette.GuessingMid
        GolYaPoochTableMood.REVEAL_GOL_FOUND,
        GolYaPoochTableMood.VICTORY -> GolYaPoochTablePalette.VictoryMid
        GolYaPoochTableMood.REVEAL_OUTSMARTED -> GolYaPoochTablePalette.OutsmartMid
    }
    val targetEdge = when (mood) {
        GolYaPoochTableMood.HIDING -> GolYaPoochTablePalette.HidingEdge
        GolYaPoochTableMood.GUESSING -> GolYaPoochTablePalette.GuessingEdge
        GolYaPoochTableMood.REVEAL_GOL_FOUND,
        GolYaPoochTableMood.VICTORY -> GolYaPoochTablePalette.VictoryEdge
        GolYaPoochTableMood.REVEAL_OUTSMARTED -> GolYaPoochTablePalette.OutsmartEdge
    }
    val targetGlow = when (mood) {
        GolYaPoochTableMood.HIDING -> GolYaPoochTablePalette.HidingGlow
        GolYaPoochTableMood.GUESSING -> GolYaPoochTablePalette.GuessingGlow
        GolYaPoochTableMood.REVEAL_GOL_FOUND,
        GolYaPoochTableMood.VICTORY -> GolYaPoochTablePalette.VictoryGlow
        GolYaPoochTableMood.REVEAL_OUTSMARTED -> GolYaPoochTablePalette.OutsmartGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "gyp_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "gyp_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "gyp_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "gyp_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GolYaPoochTablePalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_golyapooch_persian_salon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.92f),
        )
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
                            GolYaPoochTablePalette.BrassBright.copy(alpha = 0.88f),
                            GolYaPoochTablePalette.BrassMid.copy(alpha = 0.72f),
                            GolYaPoochTablePalette.BrassDeep.copy(alpha = 0.80f),
                            GolYaPoochTablePalette.BrassMid.copy(alpha = 0.74f),
                        )
                    )
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val shamsehStroke = Stroke(width = 1.dp.toPx())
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
                    val cy = size.height * 0.48f
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = 0.24f),
                            feltMid.copy(alpha = 0.30f),
                            feltEdge.copy(alpha = 0.42f)
                        ),
                        center = Offset(cx, cy),
                        radius = maxOf(size.width, size.height) * 0.78f,
                    )
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = Offset(cx, size.height * 0.30f),
                        radius = maxOf(size.width, size.height) * 0.56f,
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(Color(0x52000000), Color.Transparent, Color(0x64000000)),
                    )

                    // شمسه / ترنج ۱۲ پر ایرانی در مرکز میز (یک‌بار کش می‌شود)
                    val rosetteRadius = size.minDimension * 0.34f
                    val outerStarPath = Path().apply {
                        val petals = 12
                        val step = (2.0 * PI) / (petals * 2)
                        for (i in 0 until petals * 2) {
                            val angle = i * step - PI / 2.0
                            val r = if (i % 2 == 0) rosetteRadius else rosetteRadius * 0.74f
                            val px = cx + (cos(angle) * r).toFloat()
                            val py = cy + (sin(angle) * r).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    val innerStarPath = Path().apply {
                        val petals = 8
                        val step = (2.0 * PI) / (petals * 2)
                        for (i in 0 until petals * 2) {
                            val angle = i * step - PI / 2.0
                            val r = if (i % 2 == 0) rosetteRadius * 0.56f else rosetteRadius * 0.38f
                            val px = cx + (cos(angle) * r).toFloat()
                            val py = cy + (sin(angle) * r).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }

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
                        // نقش شمسه ظریف تالار ایرانی
                        drawCircle(
                            color = GolYaPoochTablePalette.BrassBright.copy(alpha = 0.08f),
                            radius = rosetteRadius * 1.08f,
                            center = Offset(cx, cy),
                            style = shamsehStroke,
                        )
                        drawPath(
                            path = outerStarPath,
                            color = GolYaPoochTablePalette.BrassBright.copy(alpha = 0.09f),
                            style = shamsehStroke,
                        )
                        drawPath(
                            path = innerStarPath,
                            color = GolYaPoochTablePalette.BrassMid.copy(alpha = 0.07f),
                            style = shamsehStroke,
                        )
                        drawCircle(
                            color = GolYaPoochTablePalette.BrassBright.copy(alpha = 0.11f),
                            radius = rosetteRadius * 0.16f,
                            center = Offset(cx, cy),
                            style = shamsehStroke,
                        )
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = GolYaPoochTablePalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pos ->
                            drawCircle(
                                color = GolYaPoochTablePalette.BrassDeep,
                                radius = rivetRadius + 0.8f,
                                center = pos,
                            )
                            drawCircle(
                                color = GolYaPoochTablePalette.BrassBright,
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
 * نوار بالای فشرده تک‌ردیفه میز «گل یا پوچ» با دکمه‌های استاندارد ۴۸dp (بدون اندازه اجباری کمتر از ۴۸dp).
 */
@Composable
internal fun GolYaPoochCompactHudBar(
    variantTitleFa: String,
    roundNumber: Int,
    targetScore: Int,
    compact: Boolean,
    onExit: () -> Unit,
    onOpenGuide: (() -> Unit)?,
    onOpenQuickSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GolYaPoochTablePalette.BrassMid.copy(alpha = 0.50f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = GolYaPoochTablePalette.WalnutCard.copy(alpha = 0.94f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("golyapooch_exit_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "خروج",
                    tint = GolYaPoochTablePalette.IvoryCream,
                    modifier = Modifier.size(21.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "گل یا پوچ",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            fontSize = if (compact) 12.5.sp else 14.5.sp,
                            lineHeight = if (compact) 14.5.sp else 17.sp,
                        ),
                        fontWeight = FontWeight.Black,
                        color = GolYaPoochTablePalette.BrassBright,
                        maxLines = 1,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GolYaPoochTablePalette.ObsidianPlaque,
                        border = BorderStroke(0.75.dp, GolYaPoochTablePalette.BrassMid.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = "راند ${gypBidiIsolate(PersianDigits.format(roundNumber))}",
                            style = gypTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 9.sp else 10.sp,
                                lineHeight = 11.5.sp,
                                tabularNums = true,
                            ),
                            fontWeight = FontWeight.Bold,
                            color = GolYaPoochTablePalette.BrassBright,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = "$variantTitleFa • تا ${gypBidiIsolate(PersianDigits.format(targetScore))} امتیاز",
                    style = gypTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        lineHeight = 12.sp,
                        tabularNums = true,
                    ),
                    color = GolYaPoochTablePalette.TextMutedWarm,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LocalSessionChatAction.current?.invoke()

            if (onOpenGuide != null) {
                IconButton(onClick = onOpenGuide) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "راهنما",
                        tint = GolYaPoochTablePalette.BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (onOpenQuickSettings != null) {
                IconButton(onClick = onOpenQuickSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "تنظیمات",
                        tint = GolYaPoochTablePalette.IvoryCream,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * کارت پیروزی و گزارش پایانی چوب گردو و برنج دوبل با دکمه‌های هم‌عرض «دست دوباره» و «خروج»
 * کاملاً بدون اسکرول در هر دو حالت افقی (`844×390dp`) و عمودی فشرده (`320×470dp`).
 */
@Composable
internal fun GolYaPoochVictoryDebriefCard(
    state: GolYaPoochMatchState,
    compact: Boolean,
    onRematch: (() -> Unit)?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val winnerTeam = state.winnerTeam
    val winnerName = winnerTeam?.let { state.teamLabelFa(it) } ?: "قهرمان"
    val winnerAccent = when (winnerTeam) {
        GolYaPoochTeam.TEAM_A -> GolYaPoochTablePalette.RubyBright
        GolYaPoochTeam.TEAM_B -> GolYaPoochTablePalette.TurquoiseBright
        null -> GolYaPoochTablePalette.BrassBright
    }
    val scoreA = state.scoreForTeam(GolYaPoochTeam.TEAM_A)
    val scoreB = state.scoreForTeam(GolYaPoochTeam.TEAM_B)
    val totalRounds = state.roundNumber.coerceAtLeast(1)
    val directFinds = state.history.count { it.wasCorrect && !it.wasPoochKoni }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("golyapooch_victory_card"),
        shape = RoundedCornerShape(18.dp),
        color = GolYaPoochTablePalette.WalnutCard,
        border = BorderStroke(1.8.dp, gypBrassBorderBrush()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp),
        ) {
            // تاج و عنوان قهرمان
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("golyapooch_winner_banner"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = winnerAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, GolYaPoochTablePalette.BrassBright),
                    modifier = Modifier.size(if (compact) 30.dp else 38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = GolYaPoochTablePalette.BrassBright,
                            modifier = Modifier.size(if (compact) 17.dp else 22.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "قهرمانی $winnerName!",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.titleMedium,
                            fontSize = if (compact) 13.5.sp else 16.5.sp,
                            lineHeight = if (compact) 16.5.sp else 20.sp,
                        ),
                        fontWeight = FontWeight.Black,
                        color = GolYaPoochTablePalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.config.variant.titleFa,
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.sp else 11.sp,
                            lineHeight = 13.sp,
                        ),
                        color = GolYaPoochTablePalette.TextMutedWarm,
                        maxLines = 1,
                    )
                }
            }

            // نتیجه نهایی دو تیم با ایزوله‌سازی BiDi و ارقام هم‌عرض
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VictoryScoreTile(
                    labelFa = state.teamLabelFa(GolYaPoochTeam.TEAM_A),
                    score = scoreA,
                    targetScore = state.targetScore,
                    isWinner = winnerTeam == GolYaPoochTeam.TEAM_A,
                    accent = GolYaPoochTablePalette.RubyBright,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )
                VictoryScoreTile(
                    labelFa = state.teamLabelFa(GolYaPoochTeam.TEAM_B),
                    score = scoreB,
                    targetScore = state.targetScore,
                    isWinner = winnerTeam == GolYaPoochTeam.TEAM_B,
                    accent = GolYaPoochTablePalette.TurquoiseBright,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )
            }

            // آمار مختصر مسابقه
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GolYaPoochTablePalette.ObsidianPlaque,
                border = BorderStroke(0.8.dp, GolYaPoochTablePalette.BrassMid.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "راندها: ${gypBidiIsolate(PersianDigits.format(totalRounds))}",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.sp else 11.5.sp,
                            lineHeight = 13.5.sp,
                            tabularNums = true,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = GolYaPoochTablePalette.IvoryCream,
                        maxLines = 1,
                    )
                    Text(
                        text = "حدس درست: ${gypBidiIsolate(PersianDigits.format(directFinds))}",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.sp else 11.5.sp,
                            lineHeight = 13.5.sp,
                            tabularNums = true,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = GolYaPoochTablePalette.EmeraldBright,
                        maxLines = 1,
                    )
                }
            }

            // دکمه‌های کناری هم‌راستا: دست دوباره + خروج (بلافاصله قابل مشاهده بدون اسکرول)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onRematch != null) {
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GolYaPoochTablePalette.EmeraldAccent,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = if (compact) 8.dp else 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("golyapooch_rematch_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "دست دوباره",
                            style = gypTightTextStyle(
                                MaterialTheme.typography.labelLarge,
                                fontSize = if (compact) 12.sp else 13.5.sp,
                                lineHeight = 16.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.3.dp, GolYaPoochTablePalette.RubyBright.copy(alpha = 0.78f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = GolYaPoochTablePalette.ObsidianPlaque,
                        contentColor = GolYaPoochTablePalette.RubyBright,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = if (compact) 8.dp else 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(if (onRematch != null) 0.58f else 1f)
                        .heightIn(min = 48.dp)
                        .testTag("golyapooch_results_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "خروج",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            lineHeight = 16.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun VictoryScoreTile(
    labelFa: String,
    score: Int,
    targetScore: Int,
    isWinner: Boolean,
    accent: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (isWinner) accent.copy(alpha = 0.16f) else GolYaPoochTablePalette.ObsidianPlaque,
        border = BorderStroke(
            width = if (isWinner) 1.5.dp else 0.9.dp,
            color = if (isWinner) GolYaPoochTablePalette.BrassBright else accent.copy(alpha = 0.42f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isWinner) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = GolYaPoochTablePalette.BrassBright,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = labelFa,
                    style = gypTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 10.sp else 11.5.sp,
                        lineHeight = 13.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = GolYaPoochTablePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = gypBidiIsolate("${PersianDigits.format(score)} / ${PersianDigits.format(targetScore)}"),
                style = gypTightTextStyle(
                    MaterialTheme.typography.titleMedium,
                    fontSize = if (compact) 13.5.sp else 16.sp,
                    lineHeight = if (compact) 16.sp else 19.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Black,
                color = if (isWinner) GolYaPoochTablePalette.BrassBright else accent,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * لایه تیره مستقل (sibling) برای پوشش‌های درون‌درختی بدون ادغام Semantics.
 */
@Composable
internal fun GolYaPoochSiblingModalOverlay(
    onDismiss: () -> Unit,
    maxWidth: Dp = 420.dp,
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
                .heightIn(max = 420.dp),
            shape = RoundedCornerShape(18.dp),
            color = GolYaPoochTablePalette.WalnutCard,
            border = BorderStroke(1.5.dp, gypBrassBorderBrush()),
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
