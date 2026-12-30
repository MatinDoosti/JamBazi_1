package com.example.ui.pantomime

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
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeTurnOutcome
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * حالات اتمسفر صحنه تئاتر «پانتومیم» متناسب با فاز بازی، زمان باقی‌مانده و نتیجه هر نوبت.
 */
internal enum class PantomimeStageMood {
    SETUP_CURTAIN,
    ACTING_SPOTLIGHT,
    ACTING_URGENT,
    OUTCOME_POSITIVE,
    OUTCOME_FOUL,
    VICTORY,
}

/**
 * پالت میز فیزیکی چوب گردو، زه برنجی دوبل و مخمل زرشکی-ارغوانی صحنه تئاتر ایرانی.
 */
internal object PantomimeStagePalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61B110D)
    val WalnutCardInner = Color(0xED120B08)
    val LightCard = Color(0xFAFAF5EA)
    val LightBorder = Color(0xFFBA8D3A)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF815617)

    // Setup / Category Pick / Preview curtain: deep burgundy-plum velvet
    val CurtainCenter = Color(0xFF471226)
    val CurtainMid = Color(0xFF250814)
    val CurtainEdge = Color(0xFF0E0308)
    val CurtainGlow = Color(0x3CFDE68A)

    // Active Performance: warm spotlight-gold over deep crimson velvet
    val ActingCenter = Color(0xFF561826)
    val ActingMid = Color(0xFF2E0B14)
    val ActingEdge = Color(0xFF100408)
    val ActingGlow = Color(0x52FBBF24)

    // Low-time urgency: crimson-amber warning wash
    val UrgentCenter = Color(0xFF5E161E)
    val UrgentMid = Color(0xFF330A0F)
    val UrgentEdge = Color(0xFF120306)
    val UrgentGlow = Color(0x58EF4444)

    // Point Awarded: celebratory emerald-gold
    val PositiveCenter = Color(0xFF134834)
    val PositiveMid = Color(0xFF0A261C)
    val PositiveEdge = Color(0xFF05110C)
    val PositiveGlow = Color(0x4C34D399)

    // Foul / Timeout: crisp crimson-walnut
    val FoulCenter = Color(0xFF511722)
    val FoulMid = Color(0xFF2C0C13)
    val FoulEdge = Color(0xFF120508)
    val FoulGlow = Color(0x48F87171)

    // Victory Podium: gilded walnut-gold
    val VictoryCenter = Color(0xFF432C14)
    val VictoryMid = Color(0xFF23160A)
    val VictoryEdge = Color(0xFF0C0804)
    val VictoryGlow = Color(0x56FDE68A)

    val ParchmentBg = Color(0xFFFCF3DF)
    val InkOnParchment = Color(0xFF261A10)
    val HintOnParchment = Color(0xFF6B3E16)
    val IvoryCream = Color(0xFFFFF6E3)
    val TextMutedWarm = Color(0xFFD6CCBE)
    val ObsidianDeck = Color(0xF2150D12)

    val EmeraldAccent = Color(0xFF10B981)
    val EmeraldDeep = Color(0xFF047857)
    val RubyAccent = Color(0xFFDC2626)
    val RubyDeep = Color(0xFF991B1B)
    val RubyBright = Color(0xFFFCA5A5)
    val AmberUrgent = Color(0xFFF59E0B)
    val SkipIndigo = Color(0xFF6366F1)
    val SkipIndigoDeep = Color(0xFF3730A3)
}

/** ایزوله‌سازی BiDi برای اعداد، دورها، تایمر و امتیازها داخل متن فارسی RTL. */
internal fun pmBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val PantomimeTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun pmTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = PantomimeTightLineHeightStyle,
)

internal fun pmBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        PantomimeStagePalette.BrassBright,
        PantomimeStagePalette.BrassMid,
        PantomimeStagePalette.BrassDeep,
        PantomimeStagePalette.BrassMid,
    )
)

/** نشان هندسی متمایز برای هر تیم (سازگار با کوررنگی در کنار رنگ تیم). */
internal fun pmTeamCrestGlyph(colorToken: String): String = when (colorToken) {
    "crimson" -> "◆"
    "teal" -> "●"
    "amber" -> "▲"
    "indigo" -> "■"
    "emerald" -> "★"
    "violet" -> "✦"
    else -> "❖"
}

internal fun resolvePantomimeStageMood(
    phase: PantomimePhase,
    remainingSeconds: Int?,
    lastOutcome: PantomimeTurnOutcome?,
): PantomimeStageMood = when (phase) {
    PantomimePhase.TEAM_SETUP,
    PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY,
    PantomimePhase.ACTOR_PREVIEW -> PantomimeStageMood.SETUP_CURTAIN
    PantomimePhase.ACTING_LIVE -> if (remainingSeconds != null && remainingSeconds <= 10) {
        PantomimeStageMood.ACTING_URGENT
    } else {
        PantomimeStageMood.ACTING_SPOTLIGHT
    }
    PantomimePhase.TURN_SUMMARY -> when (lastOutcome) {
        PantomimeTurnOutcome.GUESSED_CORRECT -> PantomimeStageMood.OUTCOME_POSITIVE
        PantomimeTurnOutcome.FAILED_FOULS,
        PantomimeTurnOutcome.TIME_EXPIRED -> PantomimeStageMood.OUTCOME_FOUL
        else -> PantomimeStageMood.SETUP_CURTAIN
    }
    PantomimePhase.MATCH_FINISHED -> PantomimeStageMood.VICTORY
}

/**
 * پوسته صحنه تئاتر فیزیکی چوب گردو + زه برنجی دوبل + مخمل زرشکی با نورافکن گرم،
 * با کش کامل در `drawWithCache` و احترام به تنظیمات پوسته میز کاربر.
 */
@Composable
internal fun PantomimeStageTableShell(
    mood: PantomimeStageMood,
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
                        val trimColor = when (mood) {
                            PantomimeStageMood.SETUP_CURTAIN -> PantomimeStagePalette.BrassBright.copy(alpha = 0.56f)
                            PantomimeStageMood.ACTING_SPOTLIGHT -> PantomimeStagePalette.BrassBright.copy(alpha = 0.78f)
                            PantomimeStageMood.ACTING_URGENT -> PantomimeStagePalette.RubyBright.copy(alpha = 0.80f)
                            PantomimeStageMood.OUTCOME_POSITIVE -> PantomimeStagePalette.EmeraldAccent.copy(alpha = 0.76f)
                            PantomimeStageMood.OUTCOME_FOUL -> PantomimeStagePalette.RubyBright.copy(alpha = 0.74f)
                            PantomimeStageMood.VICTORY -> PantomimeStagePalette.BrassBright.copy(alpha = 0.90f)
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
        PantomimeStageMood.SETUP_CURTAIN -> PantomimeStagePalette.CurtainCenter
        PantomimeStageMood.ACTING_SPOTLIGHT -> PantomimeStagePalette.ActingCenter
        PantomimeStageMood.ACTING_URGENT -> PantomimeStagePalette.UrgentCenter
        PantomimeStageMood.OUTCOME_POSITIVE -> PantomimeStagePalette.PositiveCenter
        PantomimeStageMood.OUTCOME_FOUL -> PantomimeStagePalette.FoulCenter
        PantomimeStageMood.VICTORY -> PantomimeStagePalette.VictoryCenter
    }
    val targetMid = when (mood) {
        PantomimeStageMood.SETUP_CURTAIN -> PantomimeStagePalette.CurtainMid
        PantomimeStageMood.ACTING_SPOTLIGHT -> PantomimeStagePalette.ActingMid
        PantomimeStageMood.ACTING_URGENT -> PantomimeStagePalette.UrgentMid
        PantomimeStageMood.OUTCOME_POSITIVE -> PantomimeStagePalette.PositiveMid
        PantomimeStageMood.OUTCOME_FOUL -> PantomimeStagePalette.FoulMid
        PantomimeStageMood.VICTORY -> PantomimeStagePalette.VictoryMid
    }
    val targetEdge = when (mood) {
        PantomimeStageMood.SETUP_CURTAIN -> PantomimeStagePalette.CurtainEdge
        PantomimeStageMood.ACTING_SPOTLIGHT -> PantomimeStagePalette.ActingEdge
        PantomimeStageMood.ACTING_URGENT -> PantomimeStagePalette.UrgentEdge
        PantomimeStageMood.OUTCOME_POSITIVE -> PantomimeStagePalette.PositiveEdge
        PantomimeStageMood.OUTCOME_FOUL -> PantomimeStagePalette.FoulEdge
        PantomimeStageMood.VICTORY -> PantomimeStagePalette.VictoryEdge
    }
    val targetGlow = when (mood) {
        PantomimeStageMood.SETUP_CURTAIN -> PantomimeStagePalette.CurtainGlow
        PantomimeStageMood.ACTING_SPOTLIGHT -> PantomimeStagePalette.ActingGlow
        PantomimeStageMood.ACTING_URGENT -> PantomimeStagePalette.UrgentGlow
        PantomimeStageMood.OUTCOME_POSITIVE -> PantomimeStagePalette.PositiveGlow
        PantomimeStageMood.OUTCOME_FOUL -> PantomimeStagePalette.FoulGlow
        PantomimeStageMood.VICTORY -> PantomimeStagePalette.VictoryGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "pm_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "pm_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "pm_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "pm_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PantomimeStagePalette.WalnutDeep),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_quiz_stage_studio),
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
                    val rivetRadius = 2.2.dp.toPx()
                    val rivetInset = 12.dp.toPx()

                    val brassGrad = Brush.linearGradient(
                        listOf(
                            PantomimeStagePalette.BrassBright.copy(alpha = 0.9f),
                            PantomimeStagePalette.BrassMid.copy(alpha = 0.72f),
                            PantomimeStagePalette.BrassDeep.copy(alpha = 0.84f),
                            PantomimeStagePalette.BrassMid.copy(alpha = 0.76f),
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
                            feltMid.copy(alpha = 0.44f),
                            feltEdge.copy(alpha = 0.56f),
                        ),
                        center = stageCenter,
                        radius = maxOf(size.width, size.height) * 0.82f,
                    )
                    val leftBeamBrush = Brush.verticalGradient(
                        colors = listOf(spotlightColor.copy(alpha = spotlightColor.alpha * 0.45f), Color.Transparent),
                        endY = size.height * 0.65f,
                    )
                    val overheadBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = maxOf(size.width, size.height) * 0.62f,
                    )
                    val leftBeam = Path().apply {
                        moveTo(size.width * 0.10f, railPad)
                        lineTo(size.width * 0.28f, railPad)
                        lineTo(size.width * 0.54f, size.height * 0.70f)
                        lineTo(size.width * 0.16f, size.height * 0.70f)
                        close()
                    }
                    val rightBeam = Path().apply {
                        moveTo(size.width * 0.72f, railPad)
                        lineTo(size.width * 0.90f, railPad)
                        lineTo(size.width * 0.84f, size.height * 0.70f)
                        lineTo(size.width * 0.46f, size.height * 0.70f)
                        close()
                    }
                    // Subtle brass curtain proscenium corner brackets
                    val filigreeLen = 22.dp.toPx()
                    val filigreeStroke = Stroke(width = 1.4.dp.toPx())
                    val filigreeColor = PantomimeStagePalette.BrassMid.copy(alpha = 0.28f)
                    val bracketInset = 18.dp.toPx()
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
                        drawRoundRect(brush = feltBrush, topLeft = feltTopLeft, size = feltSize, cornerRadius = outerCorner)
                        drawPath(path = leftBeam, brush = leftBeamBrush)
                        drawPath(path = rightBeam, brush = leftBeamBrush)
                        drawRect(brush = overheadBrush)
                        brackets.forEach { drawPath(it, color = filigreeColor, style = filigreeStroke) }
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = PantomimeStagePalette.BrassBright.copy(alpha = 0.28f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { center ->
                            drawCircle(color = PantomimeStagePalette.BrassDeep, radius = rivetRadius, center = center)
                            drawCircle(
                                color = PantomimeStagePalette.BrassBright.copy(alpha = 0.85f),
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
 * پوشش مودال استاندارد با scrim مجزا (برادر و نه والد) جهت حفظ تمیزی معنایی Compose Semantics.
 */
@Composable
internal fun PantomimeSiblingModalOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 440.dp,
    maxHeight: Dp = 360.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val cardColor = if (isDark) PantomimeStagePalette.WalnutCard else PantomimeStagePalette.LightCard
    val borderBrush = if (isDark) {
        pmBrassBorderBrush()
    } else {
        Brush.linearGradient(
            listOf(
                PantomimeStagePalette.LightBorder,
                PantomimeStagePalette.BrassMid,
                PantomimeStagePalette.LightBorder,
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.68f else 0.48f))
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
            color = cardColor,
            border = BorderStroke(1.8.dp, borderBrush),
        ) {
            Box(content = content)
        }
    }
}
