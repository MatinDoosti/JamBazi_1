package com.example.ui.sheryadetnare

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.model.TableThemeOverride
import com.example.game.sheryadetnare.SherYadetNareOutcome
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * حالات اتمسفر تالار موسیقی ایرانی «شعر یادت نره» متناسب با فاز، زمان و نتیجه هر دور.
 */
internal enum class SherSalonMood {
    LISTENING_PROMPT,
    TENSION_COUNTDOWN,
    REVEAL_CORRECT,
    REVEAL_WRONG,
    VICTORY,
}

/**
 * پالت تالار شعر و موسیقی چوب گردو، زه برنجی دوبل، مخمل ارغوانی شبانه و کاغذ عاجی.
 */
internal object SherSalonPalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61B120C)
    val WalnutCardInner = Color(0xED130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF815617)

    // Listening / Performing / Lyric Prompt: deep royal-plum midnight velvet
    val PlumCenter = Color(0xFF311B45)
    val PlumMid = Color(0xFF1A0F29)
    val PlumEdge = Color(0xFF0A0612)
    val PlumGlow = Color(0x3DFDE68A)

    // Guessing / Countdown Tension: warm amber-crimson spotlight
    val TensionCenter = Color(0xFF4B2118)
    val TensionMid = Color(0xFF28110D)
    val TensionEdge = Color(0xFF100706)
    val TensionGlow = Color(0x4AF59E0B)

    // Correct Reveal: celebratory emerald-gold
    val CorrectCenter = Color(0xFF134834)
    val CorrectMid = Color(0xFF0A261C)
    val CorrectEdge = Color(0xFF05110C)
    val CorrectGlow = Color(0x4834D399)

    // Wrong / Timeout Reveal: crisp crimson-walnut
    val WrongCenter = Color(0xFF4E1722)
    val WrongMid = Color(0xFF2A0C13)
    val WrongEdge = Color(0xFF120508)
    val WrongGlow = Color(0x44F87171)

    // Victory Podium: gilded walnut-gold
    val VictoryCenter = Color(0xFF412B14)
    val VictoryMid = Color(0xFF22160A)
    val VictoryEdge = Color(0xFF0C0804)
    val VictoryGlow = Color(0x52FDE68A)

    val ParchmentBg = Color(0xFFFCF3DF)
    val ParchmentDark = Color(0xF51E1510)
    val InkOnParchment = Color(0xFF261A10)
    val IvoryCream = Color(0xFFFFF6E3)
    val TextMutedWarm = Color(0xFFD6CCBE)
    val ObsidianDeck = Color(0xF2100B16)

    val EmeraldAccent = Color(0xFF10B981)
    val EmeraldDeep = Color(0xFF047857)
    val EmeraldBright = Color(0xFF6EE7B7)

    val RubyAccent = Color(0xFFDC2626)
    val RubyDeep = Color(0xFF991B1B)
    val RubyBright = Color(0xFFFCA5A5)

    val TurquoiseAccent = Color(0xFF2DD4BF)
    val AmberUrgent = Color(0xFFF59E0B)

    val LightCard = Color(0xFFFBF7EF)
    val LightCardInner = Color(0xFFF2EADF)
    val LightInk = Color(0xFF231A10)
    val LightMuted = Color(0xFF5D5040)
    val LightBorder = Color(0xFFCBB894)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، نسبت دور، تایمر و امتیاز درون متن فارسی RTL. */
internal fun synBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val SherTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun synTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = SherTightLineHeightStyle,
)

internal fun synBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        SherSalonPalette.BrassBright,
        SherSalonPalette.BrassMid,
        SherSalonPalette.BrassDeep,
        SherSalonPalette.BrassMid,
    )
)

internal fun resolveSherSalonMood(
    phase: SherYadetNarePhase,
    remainingSeconds: Int,
    lastOutcome: SherYadetNareOutcome?,
): SherSalonMood = when (phase) {
    SherYadetNarePhase.AWAITING_ANSWER -> {
        if (remainingSeconds <= 7) SherSalonMood.TENSION_COUNTDOWN else SherSalonMood.LISTENING_PROMPT
    }
    SherYadetNarePhase.TURN_REVEAL -> when (lastOutcome) {
        SherYadetNareOutcome.CORRECT, SherYadetNareOutcome.CORRECT_WITH_HINT -> SherSalonMood.REVEAL_CORRECT
        SherYadetNareOutcome.WRONG_ANSWER, SherYadetNareOutcome.TIME_EXPIRED, SherYadetNareOutcome.SKIPPED -> SherSalonMood.REVEAL_WRONG
        null -> SherSalonMood.LISTENING_PROMPT
    }
    SherYadetNarePhase.MATCH_FINISHED -> SherSalonMood.VICTORY
}

/**
 * قاب تالار موسیقی چوب گردو و مخمل ارغوانی-برنجی (`drawWithCache`):
 * - الگوی چوب گردو (`bg_mp_wood_table.webp`) با احترام کامل به `tableThemeOverride`.
 * - زه برنجی دوبل، پرچ‌های گوشه، نورافکن گرم سقفی و نقش شمسه / حلقه‌های آکوستیک ظریف.
 */
@Composable
internal fun SherSalonTableShell(
    mood: SherSalonMood,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val overridePref = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    if (overridePref != TableThemeOverride.AUTO) {
        GameTableBackground(
            theme = GameSurfaceTheme.PARTY_STAGE,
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
                            SherSalonMood.LISTENING_PROMPT -> SherSalonPalette.BrassBright.copy(alpha = 0.56f)
                            SherSalonMood.TENSION_COUNTDOWN -> SherSalonPalette.AmberUrgent.copy(alpha = 0.72f)
                            SherSalonMood.REVEAL_CORRECT -> SherSalonPalette.EmeraldBright.copy(alpha = 0.74f)
                            SherSalonMood.REVEAL_WRONG -> SherSalonPalette.RubyBright.copy(alpha = 0.74f)
                            SherSalonMood.VICTORY -> SherSalonPalette.BrassBright.copy(alpha = 0.88f)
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
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 400 else 0

    val targetCenter = when (mood) {
        SherSalonMood.LISTENING_PROMPT -> SherSalonPalette.PlumCenter
        SherSalonMood.TENSION_COUNTDOWN -> SherSalonPalette.TensionCenter
        SherSalonMood.REVEAL_CORRECT -> SherSalonPalette.CorrectCenter
        SherSalonMood.REVEAL_WRONG -> SherSalonPalette.WrongCenter
        SherSalonMood.VICTORY -> SherSalonPalette.VictoryCenter
    }
    val targetMid = when (mood) {
        SherSalonMood.LISTENING_PROMPT -> SherSalonPalette.PlumMid
        SherSalonMood.TENSION_COUNTDOWN -> SherSalonPalette.TensionMid
        SherSalonMood.REVEAL_CORRECT -> SherSalonPalette.CorrectMid
        SherSalonMood.REVEAL_WRONG -> SherSalonPalette.WrongMid
        SherSalonMood.VICTORY -> SherSalonPalette.VictoryMid
    }
    val targetEdge = when (mood) {
        SherSalonMood.LISTENING_PROMPT -> SherSalonPalette.PlumEdge
        SherSalonMood.TENSION_COUNTDOWN -> SherSalonPalette.TensionEdge
        SherSalonMood.REVEAL_CORRECT -> SherSalonPalette.CorrectEdge
        SherSalonMood.REVEAL_WRONG -> SherSalonPalette.WrongEdge
        SherSalonMood.VICTORY -> SherSalonPalette.VictoryEdge
    }
    val targetGlow = when (mood) {
        SherSalonMood.LISTENING_PROMPT -> SherSalonPalette.PlumGlow
        SherSalonMood.TENSION_COUNTDOWN -> SherSalonPalette.TensionGlow
        SherSalonMood.REVEAL_CORRECT -> SherSalonPalette.CorrectGlow
        SherSalonMood.REVEAL_WRONG -> SherSalonPalette.WrongGlow
        SherSalonMood.VICTORY -> SherSalonPalette.VictoryGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "syn_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "syn_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "syn_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "syn_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SherSalonPalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_poetry_persian_salon),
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
                    val innerPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val ringStroke = Stroke(width = 1.dp.toPx())
                    val rivetRadius = 2.2.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val brassGrad = Brush.linearGradient(
                        listOf(
                            SherSalonPalette.BrassBright.copy(alpha = 0.9f),
                            SherSalonPalette.BrassMid.copy(alpha = 0.72f),
                            SherSalonPalette.BrassDeep.copy(alpha = 0.84f),
                            SherSalonPalette.BrassMid.copy(alpha = 0.76f),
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
                    val stageCenter = Offset(size.width * 0.5f, size.height * 0.44f)
                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = 0.34f),
                            feltMid.copy(alpha = 0.42f),
                            feltEdge.copy(alpha = 0.54f),
                        ),
                        center = stageCenter,
                        radius = maxOf(size.width, size.height) * 0.80f,
                    )
                    val overheadBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = maxOf(size.width, size.height) * 0.65f,
                    )
                    // Subtle gilded acoustic rings & 8-point Persian rosette motif
                    val rosetteRadius = size.minDimension * 0.34f
                    val rosettePath = Path().apply {
                        val pts = 16
                        for (i in 0 until pts) {
                            val angle = i * (2.0 * PI / pts)
                            val r = if (i % 2 == 0) rosetteRadius else rosetteRadius * 0.76f
                            val px = stageCenter.x + (cos(angle) * r).toFloat()
                            val py = stageCenter.y + (sin(angle) * r).toFloat()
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
                    val ringRadii = listOf(
                        size.minDimension * 0.24f,
                        size.minDimension * 0.36f,
                        size.minDimension * 0.48f,
                    )
                    val ringTint = SherSalonPalette.BrassBright.copy(alpha = 0.08f)
                    val rosetteTint = SherSalonPalette.BrassMid.copy(alpha = 0.09f)

                    onDrawBehind {
                        drawRoundRect(brush = feltBrush, topLeft = feltTopLeft, size = feltSize, cornerRadius = outerCorner)
                        drawRect(brush = overheadBrush)
                        ringRadii.forEach { r ->
                            drawCircle(color = ringTint, radius = r, center = stageCenter, style = ringStroke)
                        }
                        drawPath(path = rosettePath, color = rosetteTint, style = ringStroke)
                        drawRoundRect(brush = brassGrad, topLeft = feltTopLeft, size = feltSize, cornerRadius = outerCorner, style = outerStroke)
                        drawRoundRect(
                            color = SherSalonPalette.BrassBright.copy(alpha = 0.24f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pos ->
                            drawCircle(color = SherSalonPalette.BrassDeep, radius = rivetRadius + 0.8f, center = pos)
                            drawCircle(color = SherSalonPalette.BrassBright, radius = rivetRadius, center = pos)
                        }
                    }
                },
            content = content,
        )
    }
}

/**
 * لایه تیره مستقل (sibling) برای پنجره‌های کمکی و دیالوگ‌ها بدون ادغام Semantics.
 */
@Composable
internal fun SherSalonSiblingModalOverlay(
    onDismiss: () -> Unit,
    maxWidth: Dp = 560.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    // Separate sibling scrim to preserve unmerged Compose semantics
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
            .background(Color(0xBC08040A))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(31f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isDark = LocalJamBaziIsDarkTheme.current
        Surface(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = 370.dp),
            shape = RoundedCornerShape(22.dp),
            color = if (isDark) SherSalonPalette.WalnutCard else SherSalonPalette.LightCard,
            border = BorderStroke(2.dp, synBrassBorderBrush()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                content = content,
            )
        }
    }
}
