package com.example.ui.trivia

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
import com.example.game.trivia.TriviaPhase
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * حالات اتمسفر استودیوی کوییز میز «اطلاعات عمومی» متناسب با فاز بازی و نتیجه پاسخ بازیکن.
 */
internal enum class TriviaTableMood {
    QUESTION_ACTIVE,
    CATEGORY_SELECTION,
    REVEAL_CORRECT,
    REVEAL_WRONG,
    VICTORY,
}

/**
 * پالت میز فیزیکی چوب گردو، زه برنجی دوبل و مخمل سورمه‌ای-نیلی استودیوی کوییز ایرانی.
 */
internal object TriviaTablePalette {
    val WalnutDeep = Color(0xFF140B06)
    val WalnutCard = Color(0xF61A110C)
    val WalnutCardInner = Color(0xEC130C08)

    val BrassBright = Color(0xFFFDE68A)
    val BrassMid = Color(0xFFD4A24C)
    val BrassDeep = Color(0xFF8A5E1A)

    // پرسش فعال: مخمل midnight-sapphire استودیویی با نورافکن برنجی
    val StageCenter = Color(0xFF1A2856)
    val StageMid = Color(0xFF0E1635)
    val StageEdge = Color(0xFF070A18)
    val StageGlow = Color(0x3CFBBF24)

    // انتخاب موضوع
    val CategoryCenter = Color(0xFF281E52)
    val CategoryMid = Color(0xFF141030)
    val CategoryEdge = Color(0xFF070514)
    val CategoryGlow = Color(0x3AA78BFA)

    // پاسخ درست: هاله زمردی-طلایی
    val CorrectCenter = Color(0xFF134634)
    val CorrectMid = Color(0xFF0B271D)
    val CorrectEdge = Color(0xFF05110C)
    val CorrectGlow = Color(0x4C34D399)

    // پاسخ نادرست / اتمام زمان: هشدار یاقوتی-گردویی
    val WrongCenter = Color(0xFF4F1720)
    val WrongMid = Color(0xFF2B0C12)
    val WrongEdge = Color(0xFF120508)
    val WrongGlow = Color(0x48F87171)

    // سکو و قهرمانی: گردویی-طلایی گرم
    val VictoryCenter = Color(0xFF3E2B14)
    val VictoryMid = Color(0xFF22160A)
    val VictoryEdge = Color(0xFF0D0804)
    val VictoryGlow = Color(0x52FDE68A)

    val EmeraldAccent = Color(0xFF10B981)
    val EmeraldDeep = Color(0xFF047857)
    val EmeraldBright = Color(0xFF6EE7B7)

    val RubyAccent = Color(0xFFDC2626)
    val RubyDeep = Color(0xFF991B1B)
    val RubyBright = Color(0xFFFCA5A5)

    val ObsidianPanel = Color(0xF0101423)
    val ObsidianPlaque = Color(0xEE0B0E1A)
    val IvoryCream = Color(0xFFFFF6E3)
    val TextMutedWarm = Color(0xFFD6CCBE)

    val LightCard = Color(0xFFFBF7EF)
    val LightCardInner = Color(0xFFF2EADF)
    val LightInk = Color(0xFF1A1D2B)
    val LightMuted = Color(0xFF5A564D)
    val LightBorder = Color(0xFFCBB894)
}

/** ایزوله‌سازی BiDi برای نمایش دقیق اعداد، نسبت‌ها، تایمر و زنجیره درون متن فارسی RTL. */
internal fun tvBidiIsolate(text: String): String = "\u2066$text\u2069"

internal val TriviaTightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

internal fun tvTightTextStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    tabularNums: Boolean = false,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontFeatureSettings = if (tabularNums) "tnum" else base.fontFeatureSettings,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = TriviaTightLineHeightStyle,
)

internal fun tvBrassBorderBrush(): Brush = Brush.linearGradient(
    listOf(
        TriviaTablePalette.BrassBright,
        TriviaTablePalette.BrassMid,
        TriviaTablePalette.BrassDeep,
        TriviaTablePalette.BrassMid,
    )
)

internal fun resolveTriviaTableMood(
    phase: TriviaPhase,
    viewerIsCorrect: Boolean?,
): TriviaTableMood = when (phase) {
    TriviaPhase.CATEGORY_SELECTION -> TriviaTableMood.CATEGORY_SELECTION
    TriviaPhase.QUESTION_ACTIVE -> TriviaTableMood.QUESTION_ACTIVE
    TriviaPhase.ANSWER_REVEAL -> when (viewerIsCorrect) {
        true -> TriviaTableMood.REVEAL_CORRECT
        false -> TriviaTableMood.REVEAL_WRONG
        null -> TriviaTableMood.QUESTION_ACTIVE
    }
    TriviaPhase.MATCH_FINISHED -> TriviaTableMood.VICTORY
}

/**
 * قاب میز استودیوی کوییز چوب گردو و مخمل سورمه‌ای-نیلی با زه برنجی دوبل و حلقه نورافکن مرکزی (`drawWithCache`).
 * - احترام کامل به `LocalJamBaziTableVisualPrefs.current.tableThemeOverride`.
 */
@Composable
internal fun TriviaTableShell(
    mood: TriviaTableMood,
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
                            TriviaTableMood.QUESTION_ACTIVE -> TriviaTablePalette.BrassBright.copy(alpha = 0.56f)
                            TriviaTableMood.CATEGORY_SELECTION -> Color(0xFFA78BFA).copy(alpha = 0.62f)
                            TriviaTableMood.REVEAL_CORRECT -> TriviaTablePalette.EmeraldBright.copy(alpha = 0.72f)
                            TriviaTableMood.REVEAL_WRONG -> TriviaTablePalette.RubyBright.copy(alpha = 0.72f)
                            TriviaTableMood.VICTORY -> TriviaTablePalette.BrassBright.copy(alpha = 0.85f)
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
    val animDuration = if (animationsEnabled && !GamePacingConfig.instantForTests) 420 else 0

    val targetCenter = when (mood) {
        TriviaTableMood.QUESTION_ACTIVE -> TriviaTablePalette.StageCenter
        TriviaTableMood.CATEGORY_SELECTION -> TriviaTablePalette.CategoryCenter
        TriviaTableMood.REVEAL_CORRECT -> TriviaTablePalette.CorrectCenter
        TriviaTableMood.REVEAL_WRONG -> TriviaTablePalette.WrongCenter
        TriviaTableMood.VICTORY -> TriviaTablePalette.VictoryCenter
    }
    val targetMid = when (mood) {
        TriviaTableMood.QUESTION_ACTIVE -> TriviaTablePalette.StageMid
        TriviaTableMood.CATEGORY_SELECTION -> TriviaTablePalette.CategoryMid
        TriviaTableMood.REVEAL_CORRECT -> TriviaTablePalette.CorrectMid
        TriviaTableMood.REVEAL_WRONG -> TriviaTablePalette.WrongMid
        TriviaTableMood.VICTORY -> TriviaTablePalette.VictoryMid
    }
    val targetEdge = when (mood) {
        TriviaTableMood.QUESTION_ACTIVE -> TriviaTablePalette.StageEdge
        TriviaTableMood.CATEGORY_SELECTION -> TriviaTablePalette.CategoryEdge
        TriviaTableMood.REVEAL_CORRECT -> TriviaTablePalette.CorrectEdge
        TriviaTableMood.REVEAL_WRONG -> TriviaTablePalette.WrongEdge
        TriviaTableMood.VICTORY -> TriviaTablePalette.VictoryEdge
    }
    val targetGlow = when (mood) {
        TriviaTableMood.QUESTION_ACTIVE -> TriviaTablePalette.StageGlow
        TriviaTableMood.CATEGORY_SELECTION -> TriviaTablePalette.CategoryGlow
        TriviaTableMood.REVEAL_CORRECT -> TriviaTablePalette.CorrectGlow
        TriviaTableMood.REVEAL_WRONG -> TriviaTablePalette.WrongGlow
        TriviaTableMood.VICTORY -> TriviaTablePalette.VictoryGlow
    }

    val feltCenter by animateColorAsState(targetCenter, tween(animDuration, easing = FastOutSlowInEasing), label = "tv_felt_c")
    val feltMid by animateColorAsState(targetMid, tween(animDuration, easing = FastOutSlowInEasing), label = "tv_felt_m")
    val feltEdge by animateColorAsState(targetEdge, tween(animDuration, easing = FastOutSlowInEasing), label = "tv_felt_e")
    val spotlightColor by animateColorAsState(targetGlow, tween(animDuration, easing = FastOutSlowInEasing), label = "tv_glow")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TriviaTablePalette.WalnutDeep),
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
                    val innerRailPad = 9.dp.toPx()
                    val outerCorner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val innerCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    val brassGrad = Brush.linearGradient(
                        listOf(
                            TriviaTablePalette.BrassBright.copy(alpha = 0.88f),
                            TriviaTablePalette.BrassMid.copy(alpha = 0.72f),
                            TriviaTablePalette.BrassDeep.copy(alpha = 0.80f),
                            TriviaTablePalette.BrassMid.copy(alpha = 0.74f),
                        )
                    )
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    val innerStroke = Stroke(width = 0.85.dp.toPx())
                    val ringStroke = Stroke(width = 1.dp.toPx())
                    val rivetRadius = 2.3.dp.toPx()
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
                    val cy = size.height * 0.36f
                    val stageCenter = Offset(cx, cy)
                    val stageRadius = size.minDimension * 0.44f

                    val feltBrush = Brush.radialGradient(
                        colors = listOf(
                            feltCenter.copy(alpha = 0.36f),
                            feltMid.copy(alpha = 0.42f),
                            feltEdge.copy(alpha = 0.52f),
                        ),
                        center = Offset(cx, size.height * 0.45f),
                        radius = maxOf(size.width, size.height) * 0.80f,
                    )
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(spotlightColor, Color.Transparent),
                        center = Offset(cx, size.height * 0.24f),
                        radius = maxOf(size.width, size.height) * 0.58f,
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(Color(0x38000000), Color.Transparent, Color(0x48000000)),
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
                        // حلقه‌های نورافکن استودیوی کوییز
                        drawCircle(
                            color = TriviaTablePalette.BrassBright.copy(alpha = 0.08f),
                            radius = stageRadius,
                            center = stageCenter,
                            style = ringStroke,
                        )
                        drawCircle(
                            color = TriviaTablePalette.BrassMid.copy(alpha = 0.055f),
                            radius = stageRadius * 1.32f,
                            center = stageCenter,
                            style = ringStroke,
                        )
                        drawRoundRect(
                            brush = brassGrad,
                            topLeft = feltTopLeft,
                            size = feltSize,
                            cornerRadius = outerCorner,
                            style = outerStroke,
                        )
                        drawRoundRect(
                            color = TriviaTablePalette.BrassBright.copy(alpha = 0.26f),
                            topLeft = innerTopLeft,
                            size = innerSize,
                            cornerRadius = innerCorner,
                            style = innerStroke,
                        )
                        rivets.forEach { pos ->
                            drawCircle(
                                color = TriviaTablePalette.BrassDeep,
                                radius = rivetRadius + 0.8f,
                                center = pos,
                            )
                            drawCircle(
                                color = TriviaTablePalette.BrassBright,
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
 * لایه تیره مستقل (sibling) برای پنجره‌های کمکی درون‌درختی بدون ادغام Semantics.
 */
@Composable
internal fun TriviaSiblingModalOverlay(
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
        val isDark = LocalJamBaziIsDarkTheme.current
        Surface(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) TriviaTablePalette.WalnutCard else TriviaTablePalette.LightCard,
            border = BorderStroke(1.5.dp, tvBrassBorderBrush()),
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
