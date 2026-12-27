package com.example.ui.daberna

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.util.PersianDigits
import com.example.domain.model.GameAnimationSpeed
import com.example.game.daberna.DabernaCard
import com.example.game.daberna.DabernaCardGenerator
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPlayerState
import com.example.game.daberna.DabernaPrizeAward
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.DabernaVariant
import com.example.game.daberna.PersianNumberWords
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.launch

/**
 * پالت رنگ اصیل دبرنای فیزیکی ایرانی (چوب گردو، کیسه مخمل زرشکی، کارت‌های کاغذی چهاررنگ و مهره‌های شیشه‌ای).
 */
internal object DabernaPalette {
    val VelvetTop = Color(0xFFB91C3C)
    val VelvetDeep = Color(0xFF5D0E1F)
    val VelvetEmeraldTop = Color(0xFF0E7454)
    val VelvetEmeraldDeep = Color(0xFF063B2A)

    val WoodLight = Color(0xFFFDF1D6)
    val WoodMid = Color(0xFFE6C285)
    val WoodWarm = Color(0xFFC89B5B)
    val WoodEdge = Color(0xFF8C5628)
    val WoodTray = Color(0xFF34180B)
    val WoodTrayDeep = Color(0xFF1F0E06)
    val WoodDark = Color(0xFF3B1C0A)

    val ParchmentTop = Color(0xFFFFFDF6)
    val ParchmentMid = Color(0xFFF8ECD4)
    val ParchmentBottom = Color(0xFFECD7B0)

    val CrimsonInk = Color(0xFF9F1239)
    val TealInk = Color(0xFF0F766E)
    val IndigoInk = Color(0xFF1E3A8A)
    val OchreInk = Color(0xFF92400E)

    val GoldBright = Color(0xFFFDE047)
    val GoldAmber = Color(0xFFF59E0B)
    val GoldDeep = Color(0xFFB45309)

    val RubyTop = Color(0xFFFB7185)
    val RubyMid = Color(0xFFBE123C)
    val RubyDeep = Color(0xFF7F1D2C)

    val EmeraldBright = Color(0xFF10B981)
    val EmeraldDeep = Color(0xFF065F46)

    val SlateCard = Color(0xFF1E293B)
    val SlateBorder = Color(0xFF64748B)
}

/**
 * تم چاپی سنتی برای تفکیک بصری کارت‌های ۱، ۲ و ۳ (زمردی، یاقوتی، لاجوردی، زعفرانی).
 */
internal data class DabernaTicketTheme(
    val headerTop: Color,
    val headerBottom: Color,
    val inkColor: Color,
    val accentColor: Color,
    val chipCenter: Color,
    val chipMid: Color,
    val chipRim: Color
)

internal fun ticketThemeFor(cardIndex: Int): DabernaTicketTheme = when (cardIndex % 4) {
    0 -> DabernaTicketTheme(
        headerTop = Color(0xFF117A5A),
        headerBottom = Color(0xFF0A4E39),
        inkColor = Color(0xFF0E6248),
        accentColor = Color(0xFF10B981),
        chipCenter = Color(0xA66EE7B7),
        chipMid = Color(0xB3059669),
        chipRim = Color(0xD9064E3B)
    )
    1 -> DabernaTicketTheme(
        headerTop = Color(0xFFB91C3C),
        headerBottom = Color(0xFF7F1128),
        inkColor = DabernaPalette.CrimsonInk,
        accentColor = Color(0xFFFB7185),
        chipCenter = Color(0xA6FDA4AF),
        chipMid = Color(0xB3BE123C),
        chipRim = Color(0xD96D0E25)
    )
    2 -> DabernaTicketTheme(
        headerTop = Color(0xFF254AA5),
        headerBottom = Color(0xFF172E69),
        inkColor = DabernaPalette.IndigoInk,
        accentColor = Color(0xFF60A5FA),
        chipCenter = Color(0xA693C5FD),
        chipMid = Color(0xB31D4ED8),
        chipRim = Color(0xD91E3A8A)
    )
    else -> DabernaTicketTheme(
        headerTop = Color(0xFFB45309),
        headerBottom = Color(0xFF78350F),
        inkColor = DabernaPalette.OchreInk,
        accentColor = Color(0xFFFBBF24),
        chipCenter = Color(0xA6FEF08A),
        chipMid = Color(0xB3D97706),
        chipRim = Color(0xD978350F)
    )
}

internal fun dabernaBidiIsolate(text: String): String = "\u2066$text\u2069"

internal fun dabernaStiffnessFactor(speed: GameAnimationSpeed): Float = when (speed) {
    GameAnimationSpeed.SLOW -> 0.65f
    GameAnimationSpeed.NORMAL -> 1.0f
    GameAnimationSpeed.FAST -> 1.55f
}

/**
 * کیسه مخمل زرشکی بنددار با بافت نرم، منگوله طلایی و شمارنده مهره‌های باقی‌مانده.
 */
@Composable
fun VelvetDrawPouchBadge(
    remainingCount: Int,
    totalCount: Int,
    onClick: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ratio = if (totalCount > 0) (remainingCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val pouchSize = if (compact) 28.dp else 36.dp

    Surface(
        modifier = modifier
            .shadow(if (compact) 4.dp else 6.dp, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF350A14).copy(alpha = 0.92f),
        border = BorderStroke(1.3.dp, DabernaPalette.GoldAmber.copy(alpha = 0.78f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(pouchSize)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val pouch = Path().apply {
                            moveTo(w * 0.28f, h * 0.27f)
                            quadraticTo(w * 0.20f, h * 0.08f, w * 0.40f, h * 0.14f)
                            quadraticTo(w * 0.50f, h * 0.05f, w * 0.60f, h * 0.14f)
                            quadraticTo(w * 0.80f, h * 0.08f, w * 0.72f, h * 0.27f)
                            quadraticTo(w * 0.94f, h * 0.62f, w * 0.78f, h * 0.89f)
                            quadraticTo(w * 0.50f, h * 0.99f, w * 0.22f, h * 0.89f)
                            quadraticTo(w * 0.06f, h * 0.62f, w * 0.28f, h * 0.27f)
                            close()
                        }
                        val velvetBrush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFD9264B),
                                DabernaPalette.VelvetTop,
                                DabernaPalette.VelvetDeep
                            ),
                            center = Offset(w * 0.38f, h * 0.48f),
                            radius = w * 0.62f
                        )
                        val shadowBrush = Brush.radialGradient(
                            colors = listOf(Color(0x88000000), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.94f),
                            radius = w * 0.44f
                        )
                        val sheenBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(w * 0.25f, h * 0.32f),
                            end = Offset(w * 0.55f, h * 0.72f)
                        )
                        val cordStroke = 2.dp.toPx()
                        val outlineStroke = 1.1.dp.toPx()
                        onDrawBehind {
                            drawCircle(
                                brush = shadowBrush,
                                radius = w * 0.42f,
                                center = Offset(w * 0.5f, h * 0.93f)
                            )
                            drawPath(path = pouch, brush = velvetBrush)
                            drawPath(path = pouch, brush = sheenBrush)
                            drawPath(
                                path = pouch,
                                color = Color(0xFF2B0710),
                                style = Stroke(width = outlineStroke)
                            )
                            // Velvet crease lines
                            drawLine(
                                color = Color(0x442B0710),
                                start = Offset(w * 0.42f, h * 0.30f),
                                end = Offset(w * 0.34f, h * 0.76f),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color(0x442B0710),
                                start = Offset(w * 0.58f, h * 0.30f),
                                end = Offset(w * 0.66f, h * 0.76f),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            // Gold drawstring cord & tassel
                            drawLine(
                                color = DabernaPalette.GoldBright,
                                start = Offset(w * 0.25f, h * 0.29f),
                                end = Offset(w * 0.75f, h * 0.29f),
                                strokeWidth = cordStroke,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = DabernaPalette.GoldAmber,
                                start = Offset(w * 0.65f, h * 0.29f),
                                end = Offset(w * 0.72f, h * 0.45f),
                                strokeWidth = 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = DabernaPalette.GoldBright,
                                radius = 2.1.dp.toPx(),
                                center = Offset(w * 0.72f, h * 0.46f)
                            )
                        }
                    }
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = dabernaBidiIsolate(
                        "${PersianDigits.format(remainingCount)}/${PersianDigits.format(totalCount)}"
                    ),
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.Black,
                    color = DabernaPalette.GoldBright,
                    maxLines = 1
                )
                Text(
                    text = "مانده در کیسه",
                    fontSize = if (compact) 8.sp else 9.sp,
                    color = Color(0xFFFDE68A).copy(alpha = 0.80f),
                    maxLines = 1
                )
                if (!compact) {
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(DabernaPalette.GoldAmber)
                        )
                    }
                }
            }
        }
    }
}

/**
 * مهره چوبی استوانه‌ای سه‌بعدی با رگه‌های چوب خراطی‌شده، حلقه حکاکی‌شده زرشکی و انیمیشن پرش و چرخش از کیسه.
 */
@Composable
fun WoodenBarrelTile(
    number: Int?,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val scale = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }
    val liftY = remember { Animatable(0f) }

    LaunchedEffect(number, animationsEnabled, animSpeed) {
        if (number != null && !GamePacingConfig.instantForTests && animationsEnabled) {
            val sf = dabernaStiffnessFactor(animSpeed)
            scale.snapTo(0.38f)
            spin.snapTo(-34f)
            liftY.snapTo(-18f)
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow * sf
                    )
                )
            }
            launch {
                spin.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = Spring.StiffnessMedium * sf
                    )
                )
            }
            launch {
                liftY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium * sf
                    )
                )
            }
        } else {
            scale.snapTo(1f)
            spin.snapTo(0f)
            liftY.snapTo(0f)
        }
    }

    val hasNumber = number != null
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = spin.value
                translationY = liftY.value
            }
            .drawWithCache {
                val r = this.size.minDimension / 2f
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val shadowOffsetY = (size.value * 0.085f).dp.toPx()
                val barrelDepthY = (size.value * 0.05f).dp.toPx()

                val shadowBrush = Brush.radialGradient(
                    colors = listOf(Color(0x99000000), Color(0x44000000), Color.Transparent),
                    center = Offset(cx, cy + shadowOffsetY),
                    radius = r * 1.04f
                )
                val sideBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF5A3316),
                        Color(0xFF9C6631),
                        Color(0xFFC58D4E),
                        Color(0xFF8C5628),
                        Color(0xFF47240E)
                    ),
                    startX = cx - r,
                    endX = cx + r
                )
                val topWoodBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF8E7),
                        DabernaPalette.WoodLight,
                        DabernaPalette.WoodMid,
                        DabernaPalette.WoodWarm
                    ),
                    center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                    radius = r * 1.38f
                )
                val rimHighlightBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.Transparent,
                        Color(0x33000000)
                    ),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
                val ringColor = if (hasNumber) DabernaPalette.CrimsonInk else Color(0x447C4A22)
                val ringWidth = (size.value * 0.032f).coerceAtLeast(1.3f).dp.toPx()
                val outerStroke = (size.value * 0.022f).coerceAtLeast(1.1f).dp.toPx()

                onDrawBehind {
                    // Grounded soft shadow on tabletop
                    drawCircle(
                        brush = shadowBrush,
                        radius = r * 1.02f,
                        center = Offset(cx + 1.dp.toPx(), cy + shadowOffsetY)
                    )
                    // 3D turned-wood side cylinder thickness
                    drawCircle(
                        brush = sideBrush,
                        radius = r * 0.94f,
                        center = Offset(cx, cy + barrelDepthY)
                    )
                    // Main wood top disc
                    drawCircle(
                        brush = topWoodBrush,
                        radius = r * 0.92f,
                        center = Offset(cx, cy)
                    )
                    // Concentric lathe wood-grain rings
                    drawCircle(
                        color = Color(0x1E8C5628),
                        radius = r * 0.85f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0x188C5628),
                        radius = r * 0.62f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0x148C5628),
                        radius = r * 0.44f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.7.dp.toPx())
                    )
                    // Subtle top chamfer highlight
                    drawCircle(
                        brush = rimHighlightBrush,
                        radius = r * 0.91f,
                        center = Offset(cx, cy),
                        style = Stroke(width = outerStroke * 1.4f)
                    )
                    // Burned outer edge rim
                    drawCircle(
                        color = Color(0xFF6B3D1A),
                        radius = r * 0.92f,
                        center = Offset(cx, cy),
                        style = Stroke(width = outerStroke)
                    )
                    // Classic burned crimson lacquer ring
                    drawCircle(
                        color = ringColor,
                        radius = r * 0.74f,
                        center = Offset(cx, cy),
                        style = Stroke(width = ringWidth)
                    )
                    // Tiny top-left specular gleam
                    drawArc(
                        color = Color.White.copy(alpha = 0.42f),
                        startAngle = 205f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
                        size = Size(r * 1.64f, r * 1.64f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (number != null) PersianDigits.format(number) else "؟",
            fontSize = (size.value * 0.36f).sp,
            fontWeight = FontWeight.Black,
            color = if (hasNumber) DabernaPalette.WoodDark else DabernaPalette.WoodEdge,
            maxLines = 1
        )
    }
}

/**
 * ریل چوبی حکاکی‌شده برای نمایش ۵ تا ۶ مهره اخیر (جدیدترین مهره بزرگ‌تر و درخشان‌تر).
 */
@Composable
fun RecentTilesStrip(
    recentTiles: List<Int>,
    maxVisible: Int = 6,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F0D05), Color(0xFF2E1409))
                )
            )
            .border(
                width = 1.dp,
                color = DabernaPalette.GoldAmber.copy(alpha = 0.42f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .testTag("daberna_recent_calls_rail"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (recentTiles.isEmpty()) {
            Text(
                text = "هنوز مهره‌ای کشیده نشده",
                fontSize = 9.5.sp,
                color = Color(0xFFFDE68A).copy(alpha = 0.72f),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        } else {
            recentTiles.take(maxVisible).forEachIndexed { idx, num ->
                val isLatest = idx == 0
                val tokenSize = when (idx) {
                    0 -> 28.dp
                    1 -> 24.dp
                    else -> 21.dp
                }
                val tokenAlpha = when (idx) {
                    0 -> 1f
                    1 -> 0.94f
                    2 -> 0.85f
                    else -> 0.72f
                }
                Box(
                    modifier = Modifier
                        .size(tokenSize)
                        .graphicsLayer { alpha = tokenAlpha }
                        .shadow(if (isLatest) 3.dp else 1.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (isLatest) {
                                    listOf(Color(0xFFFFFBEB), DabernaPalette.GoldAmber, Color(0xFFD97706))
                                } else {
                                    listOf(DabernaPalette.WoodLight, DabernaPalette.WoodMid, DabernaPalette.WoodWarm)
                                },
                                center = Offset(10f, 10f)
                            )
                        )
                        .border(
                            width = if (isLatest) 1.5.dp else 0.9.dp,
                            color = if (isLatest) DabernaPalette.CrimsonInk else DabernaPalette.WoodEdge,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(num),
                        fontSize = when (idx) {
                            0 -> 11.5.sp
                            1 -> 10.sp
                            else -> 9.sp
                        },
                        fontWeight = if (isLatest) FontWeight.Black else FontWeight.Bold,
                        color = DabernaPalette.WoodDark,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * نوار جوایز مرحله‌ای اصیل دبرنا: «تک‌خط»، «دوخط» و «دبرنا».
 */
@Composable
fun DabernaPrizeTrackerRow(
    prizes: Map<DabernaPrizeType, DabernaPrizeAward>,
    availableToMe: List<DabernaPrizeType>,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        DabernaPrizeType.entries.forEach { prize ->
            val award = prizes[prize]
            val ready = award == null && prize in availableToMe
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = when {
                    ready -> Color(0xFF15803D)
                    award != null -> Color(0xFF3E180B).copy(alpha = 0.92f)
                    else -> Color(0xFF281208).copy(alpha = 0.78f)
                },
                border = BorderStroke(
                    width = if (ready) 1.6.dp else 0.9.dp,
                    color = when {
                        ready -> DabernaPalette.GoldBright
                        award != null -> DabernaPalette.GoldAmber.copy(alpha = 0.78f)
                        else -> Color(0x44FDE68A)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 4.dp else 6.dp,
                        vertical = if (compact) 3.dp else 4.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (award != null) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = DabernaPalette.GoldBright,
                            modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    } else if (ready) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = DabernaPalette.GoldBright,
                            modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${prize.titleFa} ${dabernaBidiIsolate("+${PersianDigits.format(prize.points)}")}",
                            fontSize = if (compact) 9.sp else 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (ready || award != null) Color.White else Color(0xFFFDE68A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (award != null) {
                            Text(
                                text = award.winnerName,
                                fontSize = 8.sp,
                                color = DabernaPalette.GoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * نشانگر تنش رقبا در بالای میز: با رسیدن به ۱ یا ۲ عدد مانده به خط/دبرنا به‌نرمی می‌تپد.
 */
@Composable
fun DabernaOpponentTensionBadge(
    rival: DabernaPlayerState,
    singleLineAwarded: Boolean,
    pulseScale: Float,
    modifier: Modifier = Modifier
) {
    val remDaberna = rival.closestRemainingToDaberna()
    val remLine = rival.closestRemainingToLine()
    val isUrgentDaberna = remDaberna in 1..2
    val isUrgentLine = !singleLineAwarded && remLine == 1
    val isUrgent = isUrgentDaberna || isUrgentLine

    val badgeLabel = when {
        remDaberna == 0 -> "دبرنا!"
        remDaberna == 1 -> "۱ تا دبرنا!"
        remDaberna == 2 -> "۲ تا دبرنا!"
        isUrgentLine -> "۱ تا خط!"
        else -> "${PersianDigits.format(remDaberna)} تا دبرنا"
    }

    val bgColor = when {
        remDaberna <= 1 -> Color(0xFF7F1D2C).copy(alpha = 0.94f)
        isUrgent -> Color(0xFF78350F).copy(alpha = 0.92f)
        else -> Color(0xFF2B1208).copy(alpha = 0.85f)
    }
    val borderColor = when {
        remDaberna <= 1 -> Color(0xFFFB7185)
        isUrgent -> DabernaPalette.GoldBright
        else -> Color(0x40FDE68A)
    }
    val accentText = when {
        remDaberna <= 1 -> Color(0xFFFECDD3)
        isUrgent -> DabernaPalette.GoldBright
        else -> Color(0xFFFDE68A).copy(alpha = 0.88f)
    }

    Surface(
        modifier = modifier.graphicsLayer {
            if (isUrgent) {
                scaleX = pulseScale
                scaleY = pulseScale
            }
        },
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(if (isUrgent) 1.3.dp else 0.9.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isUrgent) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (remDaberna <= 1) Color(0xFFFB7185) else DabernaPalette.GoldBright)
                )
            }
            Text(
                text = rival.displayName,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF8E7),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badgeLabel,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                color = accentText,
                maxLines = 1
            )
        }
    }
}

/**
 * کارت چاپی اصیل دبرنای ایرانی روی مقوای کرم-عاجی:
 * - نوار سرکارت رنگی متمایز برای هر کارت (زمردی / یاقوتی / لاجوردی / زعفرانی)
 * - شبکه کاملاً چپ‌به‌راست (LTR) برای حفظ ترتیب ستون‌های ۱–۹ تا ۸۰–۹۰ درون رابط راست‌به‌چپ فارسی
 * - مهره‌های شیشه‌ای/اکریلیک نیمه‌شفاف با هایلایت کمانی و سایه تماسی
 * - لرزش افقی ملایم روی ضربه اشتباه (عدد هنوز خارج‌نشده)
 */
@Composable
fun DabernaParchmentCardView(
    card: DabernaCard,
    variant: DabernaVariant,
    markedNumbers: Set<Int>,
    drawnSet: Set<Int>,
    currentTile: Int?,
    isManualMode: Boolean,
    isInteractive: Boolean,
    compact: Boolean = false,
    showColumnGuide: Boolean = true,
    maxCellHeight: Dp? = null,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animateHint = isManualMode && animationsEnabled && !GamePacingConfig.instantForTests
    val shimmerAlpha = if (animateHint) {
        val shimmerTransition = rememberInfiniteTransition(label = "daberna_hint")
        val value by shimmerTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 740, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "daberna_hint_alpha"
        )
        value
    } else {
        0.78f
    }

    val theme = remember(card.cardIndex) { ticketThemeFor(card.cardIndex) }
    val completedRows = remember(card, markedNumbers) {
        (0 until card.rows).filter { card.isRowComplete(it, markedNumbers) }.toSet()
    }
    val remaining = remember(card, markedNumbers) {
        card.remainingForDaberna(markedNumbers)
    }

    val ticketShape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    val innerShape = RoundedCornerShape(if (compact) 9.dp else 12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (compact) 8.dp else 14.dp, ticketShape)
            .clip(ticketShape)
            .drawWithCache {
                val paperBrush = Brush.verticalGradient(
                    colors = listOf(
                        DabernaPalette.ParchmentTop,
                        DabernaPalette.ParchmentMid,
                        DabernaPalette.ParchmentBottom
                    )
                )
                val bevelStroke = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Transparent,
                        Color(0x285A3316)
                    )
                )
                val w = size.width
                val h = size.height
                val grainColor = Color(0x0D6B4226)
                val step = 18.dp.toPx()
                val fiberOffsets = buildList {
                    var y = 6.dp.toPx()
                    var rowIdx = 0
                    while (y < h) {
                        val xStart = ((rowIdx * 23) % 40).dp.toPx()
                        add(Offset(xStart, y) to Offset((xStart + 28.dp.toPx()).coerceAtMost(w), y))
                        val x2 = w * 0.55f + ((rowIdx * 17) % 30).dp.toPx()
                        if (x2 < w) {
                            add(Offset(x2, y + 4.dp.toPx()) to Offset((x2 + 22.dp.toPx()).coerceAtMost(w), y + 4.dp.toPx()))
                        }
                        y += step
                        rowIdx++
                    }
                }
                onDrawBehind {
                    drawRect(brush = paperBrush)
                    fiberOffsets.forEach { (start, end) ->
                        drawLine(color = grainColor, start = start, end = end, strokeWidth = 0.8.dp.toPx())
                    }
                    drawRoundRect(
                        brush = bevelStroke,
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            .border(
                width = if (compact) 2.dp else 2.8.dp,
                color = theme.inkColor,
                shape = ticketShape
            )
            .padding(if (compact) 3.dp else 5.dp)
            .border(
                width = 1.dp,
                color = theme.inkColor.copy(alpha = 0.52f),
                shape = innerShape
            )
            .clip(innerShape)
            .testTag("daberna_card_grid")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Colored traditional printed ticket header band (RTL for Persian text)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(theme.headerBottom, theme.headerTop, theme.headerBottom)
                        )
                    )
                    .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.24f),
                            border = BorderStroke(0.8.dp, DabernaPalette.GoldBright.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = dabernaBidiIsolate("#${PersianDigits.format(card.cardIndex + 1)}"),
                                fontSize = if (compact) 8.5.sp else 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = DabernaPalette.GoldBright,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "کارت ${PersianDigits.format(card.cardIndex + 1)} دبرنا • ${dabernaBidiIsolate("${PersianDigits.format(card.rows)}×${PersianDigits.format(card.cols)}")}",
                            fontSize = if (compact) 9.5.sp else 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFFDF6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (remaining == 0) Color(0xFF15803D) else Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(
                            0.8.dp,
                            if (remaining == 0) DabernaPalette.GoldBright else Color.White.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (remaining == 0) "دبرنا کامل!" else "مانده: ${PersianDigits.format(remaining)}",
                            fontSize = if (compact) 8.5.sp else 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (remaining == 0) DabernaPalette.GoldBright else Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Gold hairline divider under printed header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(DabernaPalette.GoldAmber.copy(alpha = 0.72f))
            )

            // STRICT LTR 9-column (or 6-column) number grid so columns 1-9 .. 80-90 NEVER mirror in RTL!
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 3.dp else 5.dp, vertical = if (compact) 3.dp else 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
                ) {
                    if (showColumnGuide && !compact) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (c in 0 until card.cols) {
                                val range = DabernaCardGenerator.columnRange(variant, c)
                                Text(
                                    text = "${PersianDigits.format(range.first)}-${PersianDigits.format(range.last)}",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.inkColor.copy(alpha = 0.62f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    for (r in 0 until card.rows) {
                        val isRowDone = r in completedRows
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (isRowDone) {
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0x45F59E0B),
                                                Color(0x30FDE047),
                                                Color(0x45F59E0B)
                                            )
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    }
                                )
                                .then(
                                    if (isRowDone) {
                                        Modifier.border(
                                            width = 1.4.dp,
                                            color = DabernaPalette.GoldDeep.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                    } else Modifier
                                )
                                .padding(if (compact) 1.dp else 1.5.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 1.5.dp else 2.dp)
                        ) {
                            for (c in 0 until card.cols) {
                                val value = card.valueAt(r, c)
                                val isMarked = value != null && value in markedNumbers
                                val isDrawn = value != null && value in drawnSet
                                val isDrawnUnmarked = isDrawn && !isMarked
                                val isCurrentMatch = value != null && value == currentTile

                                DabernaCardCell(
                                    number = value,
                                    theme = theme,
                                    isMarked = isMarked,
                                    isDrawn = isDrawn,
                                    isDrawnHint = isManualMode && isDrawnUnmarked,
                                    isCurrentMatch = isCurrentMatch,
                                    useAlternateChipTint = (r + c) % 2 == 1,
                                    shimmerAlpha = shimmerAlpha,
                                    isNineCol = card.cols >= 9,
                                    compact = compact,
                                    isInteractive = isInteractive,
                                    onValidClick = { onCellClick(r, c) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (maxCellHeight != null) {
                                                Modifier.height(maxCellHeight)
                                            } else {
                                                Modifier
                                                    .heightIn(
                                                        min = if (compact) 30.dp else 44.dp,
                                                        max = if (compact) 46.dp else 60.dp
                                                    )
                                                    .aspectRatio(
                                                        when {
                                                            compact && card.cols >= 9 -> 0.96f
                                                            card.cols >= 9 -> 0.88f
                                                            else -> 1.24f
                                                        }
                                                    )
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DabernaCardCell(
    number: Int?,
    theme: DabernaTicketTheme,
    isMarked: Boolean,
    isDrawn: Boolean,
    isDrawnHint: Boolean,
    isCurrentMatch: Boolean,
    useAlternateChipTint: Boolean,
    shimmerAlpha: Float,
    isNineCol: Boolean,
    compact: Boolean,
    isInteractive: Boolean,
    onValidClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val chipScale = remember { Animatable(if (isMarked) 1f else 0f) }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(isMarked, animationsEnabled, animSpeed) {
        if (isMarked) {
            if (GamePacingConfig.instantForTests || !animationsEnabled) {
                chipScale.snapTo(1f)
            } else {
                val sf = dabernaStiffnessFactor(animSpeed)
                chipScale.snapTo(0.28f)
                chipScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.50f,
                        stiffness = Spring.StiffnessMedium * sf
                    )
                )
            }
        } else {
            chipScale.snapTo(0f)
        }
    }

    val cellTag = if (number != null) "daberna_cell_$number" else "daberna_cell_empty"
    val canTap = isInteractive && number != null && !isMarked

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = shakeX.value
            }
            .clip(RoundedCornerShape(5.dp))
            .background(
                when {
                    number == null -> theme.inkColor.copy(alpha = 0.08f)
                    isDrawnHint && isCurrentMatch -> Color(0xFFFFF0B8)
                    isDrawnHint -> Color(0xFFFEF8DF)
                    else -> Color(0xFFFFFDF7)
                }
            )
            .border(
                width = when {
                    isDrawnHint && isCurrentMatch -> 2.dp
                    isDrawnHint -> 1.5.dp
                    else -> 0.75.dp
                },
                color = when {
                    isDrawnHint && isCurrentMatch -> DabernaPalette.CrimsonInk.copy(alpha = shimmerAlpha)
                    isDrawnHint -> DabernaPalette.GoldAmber.copy(alpha = shimmerAlpha)
                    else -> theme.inkColor.copy(alpha = 0.34f)
                },
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(enabled = canTap) {
                if (isDrawn) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValidClick()
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (!GamePacingConfig.instantForTests && animationsEnabled) {
                        scope.launch {
                            val offsets = listOf(-6f, 6f, -4f, 4f, -2f, 0f)
                            for (target in offsets) {
                                shakeX.animateTo(target, tween(durationMillis = 36))
                            }
                        }
                    }
                }
            }
            .testTag(cellTag),
        contentAlignment = Alignment.Center
    ) {
        if (number == null) {
            // Ornamental muted Persian rosette on blank cardstock cell
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .drawWithCache {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension * 0.25f
                        val outerColor = theme.inkColor.copy(alpha = 0.20f)
                        val petalColor = theme.accentColor.copy(alpha = 0.16f)
                        val dotColor = DabernaPalette.GoldDeep.copy(alpha = 0.24f)
                        onDrawBehind {
                            drawCircle(
                                color = outerColor,
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 0.9.dp.toPx())
                            )
                            drawCircle(color = petalColor, radius = r * 0.44f, center = Offset(cx + r * 0.85f, cy))
                            drawCircle(color = petalColor, radius = r * 0.44f, center = Offset(cx - r * 0.85f, cy))
                            drawCircle(color = petalColor, radius = r * 0.44f, center = Offset(cx, cy + r * 0.85f))
                            drawCircle(color = petalColor, radius = r * 0.44f, center = Offset(cx, cy - r * 0.85f))
                            drawCircle(color = dotColor, radius = r * 0.34f, center = Offset(cx, cy))
                        }
                    }
            )
        } else {
            // Crisp high-contrast printed numeral (stays subtly readable beneath translucent glass chip)
            val fontSize = when {
                compact && isNineCol -> 12.5.sp
                compact -> 15.sp
                isNineCol -> 15.5.sp
                else -> 19.sp
            }
            Text(
                text = PersianDigits.format(number),
                fontSize = fontSize,
                fontWeight = FontWeight.Black,
                color = when {
                    isDrawnHint && isCurrentMatch -> DabernaPalette.CrimsonInk
                    isDrawnHint -> theme.inkColor
                    else -> Color(0xFF1E1410)
                },
                maxLines = 1
            )

            // Physical translucent glass/acrylic marker chip with specular crescent & contact shadow
            if (isMarked && chipScale.value > 0.01f) {
                val centerTint = if (useAlternateChipTint) Color(0x99FEF08A) else theme.chipCenter
                val midTint = if (useAlternateChipTint) Color(0xADF59E0B) else theme.chipMid
                val rimTint = if (useAlternateChipTint) Color(0xD6B45309) else theme.chipRim

                Box(
                    modifier = Modifier
                        .fillMaxSize(0.86f)
                        .graphicsLayer {
                            scaleX = chipScale.value
                            scaleY = chipScale.value
                        }
                        .drawWithCache {
                            val r = size.minDimension / 2f
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val shadowColor = Color(0x52000000)
                            val glassBrush = Brush.radialGradient(
                                colors = listOf(centerTint, midTint, rimTint),
                                center = Offset(cx - r * 0.22f, cy - r * 0.24f),
                                radius = r * 1.18f
                            )
                            val specularColor = Color.White.copy(alpha = 0.68f)
                            val causticColor = Color.White.copy(alpha = 0.30f)
                            val rimStroke = 1.2.dp.toPx()

                            onDrawBehind {
                                // Contact shadow on cardstock beneath glass disc
                                drawCircle(
                                    color = shadowColor,
                                    radius = r * 0.94f,
                                    center = Offset(cx + 0.6.dp.toPx(), cy + 1.8.dp.toPx())
                                )
                                // Translucent colored glass dome
                                drawCircle(
                                    brush = glassBrush,
                                    radius = r * 0.93f,
                                    center = Offset(cx, cy)
                                )
                                // Outer beveled glass rim
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.62f),
                                    radius = r * 0.91f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = rimStroke)
                                )
                                // Bottom-right internal caustic reflection
                                drawArc(
                                    color = causticColor,
                                    startAngle = 25f,
                                    sweepAngle = 70f,
                                    useCenter = false,
                                    topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
                                    size = Size(r * 1.44f, r * 1.44f),
                                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                )
                                // Top-left glossy specular highlight crescent
                                drawOval(
                                    color = specularColor,
                                    topLeft = Offset(cx - r * 0.56f, cy - r * 0.68f),
                                    size = Size(r * 0.78f, r * 0.36f)
                                )
                            }
                        }
                )
            }
        }
    }
}

/**
 * تخته مادر چوبی ۱ تا ۹۰ (یا ۱ تا ۶۰) با خانه‌های تراش‌خورده و مهره‌های مینیاتوری چوبی.
 */
@Composable
fun DabernaMasterBoardGrid(
    maxNumber: Int,
    drawnSet: Set<Int>,
    currentTile: Int?,
    compact: Boolean = false,
    fillAvailableHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cols = 10
    val rows = (maxNumber + cols - 1) / cols
    val trayShape = RoundedCornerShape(14.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier)
                .shadow(10.dp, trayShape)
                .clip(trayShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF3E1D0E), DabernaPalette.WoodTray, DabernaPalette.WoodTrayDeep)
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(DabernaPalette.GoldAmber, Color(0xFF78350F), DabernaPalette.GoldBright)
                    ),
                    shape = trayShape
                )
                .padding(if (compact) 4.dp else 6.dp)
                .testTag("daberna_party_caller_board"),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.5.dp)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fillAvailableHeight) Modifier.weight(1f) else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.5.dp)
                ) {
                    for (c in 0 until cols) {
                        val num = r * cols + c + 1
                        if (num > maxNumber) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val isCurrent = num == currentTile
                            val isDrawn = num in drawnSet
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (fillAvailableHeight) {
                                            Modifier.fillMaxSize()
                                        } else {
                                            Modifier.aspectRatio(if (compact) 1.45f else 1.15f)
                                        }
                                    )
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isCurrent -> Brush.radialGradient(
                                                listOf(Color(0xFFFFF7D6), DabernaPalette.GoldBright, DabernaPalette.GoldAmber)
                                            )
                                            isDrawn -> Brush.radialGradient(
                                                listOf(DabernaPalette.WoodLight, DabernaPalette.WoodMid, DabernaPalette.WoodWarm)
                                            )
                                            else -> Brush.verticalGradient(
                                                listOf(Color(0x450F0602), Color(0x2829140A))
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (isCurrent) 1.8.dp else if (isDrawn) 1.dp else 0.6.dp,
                                        color = when {
                                            isCurrent -> DabernaPalette.CrimsonInk
                                            isDrawn -> DabernaPalette.WoodEdge
                                            else -> Color(0x26FDE68A)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = PersianDigits.format(num),
                                    fontSize = if (compact) 9.5.sp else 11.sp,
                                    fontWeight = if (isDrawn || isCurrent) FontWeight.Black else FontWeight.Medium,
                                    color = when {
                                        isCurrent -> DabernaPalette.CrimsonInk
                                        isDrawn -> DabernaPalette.WoodDark
                                        else -> Color(0x66FDF1D6)
                                    },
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
 * پنجره مودال تخته مادر ۱ تا ۹۰ (یا ۱ تا ۶۰) به‌صورت سازگار با افقی (Landscape) و بدون برش!
 */
@Composable
fun DabernaMasterBoardSheet(
    maxNumber: Int,
    drawnNumbers: List<Int>,
    currentTile: Int?,
    onDismiss: () -> Unit
) {
    val drawnSet = remember(drawnNumbers) { drawnNumbers.toSet() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(min = 290.dp, max = 560.dp)
                    .testTag("daberna_master_board_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF2D1409),
                border = BorderStroke(2.dp, DabernaPalette.GoldAmber),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WoodenBarrelTile(number = currentTile, size = 38.dp)
                            Column {
                                Text(
                                    text = "تخته مادر ۱ تا ${PersianDigits.format(maxNumber)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = DabernaPalette.GoldBright
                                )
                                val countLabel = dabernaBidiIsolate(
                                    "${PersianDigits.format(drawnNumbers.size)}/${PersianDigits.format(maxNumber)}"
                                )
                                val lastWord = currentTile?.let { " • ${PersianNumberWords.toWords(it)}" } ?: ""
                                Text(
                                    text = "خارج‌شده: $countLabel$lastWord",
                                    fontSize = 10.sp,
                                    color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("daberna_master_board_close")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "بستن",
                                tint = DabernaPalette.GoldBright
                            )
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val useCompactGrid = maxWidth > 360.dp
                        DabernaMasterBoardGrid(
                            maxNumber = maxNumber,
                            drawnSet = drawnSet,
                            currentTile = currentTile,
                            compact = true,
                            fillAvailableHeight = useCompactGrid,
                            modifier = if (useCompactGrid) {
                                Modifier.heightIn(max = 250.dp)
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * پنجره پایان مسابقه فشرده و سازگار با Landscape (هم‌تراز با کهربا فاز ۶۷):
 * نمایش کامل برنده، نشان جوایز سه‌گانه، رده‌بندی همه بازیکنان و دکمه‌های کنار هم «دست دوباره» و «خروج».
 */
@Composable
fun DabernaResultOverlay(
    state: DabernaMatchState,
    viewerPlayerId: PlayerId?,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winner = state.players.firstOrNull { it.playerId == state.winnerPlayerId }
    val didIWin = winner != null && viewerPlayerId == winner.playerId

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(min = 290.dp, max = 500.dp)
                    .testTag("daberna_result_overlay"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF2B1309),
                border = BorderStroke(2.dp, DabernaPalette.GoldBright),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = DabernaPalette.GoldBright,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                state.config.partyCallerMode -> "تمام مهره‌ها خارج شدند!"
                                didIWin -> "دبرنا! شما برنده شدید!"
                                winner != null -> "دبرنا! ${winner.displayName} برنده شد!"
                                else -> "پایان مسابقه دبرنا"
                            },
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            color = DabernaPalette.GoldBright,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Compact prize winners summary strip (تک‌خط / دوخط / دبرنا)
                    if (!state.config.partyCallerMode && state.prizes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            DabernaPrizeType.entries.forEach { prize ->
                                val award = state.prizes[prize]
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (award != null) Color(0xFF4F220E) else Color(0xFF1D0D06),
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (award != null) DabernaPalette.GoldAmber.copy(alpha = 0.8f) else Color(0x28FFFFFF)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = prize.titleFa,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (award != null) DabernaPalette.GoldBright else Color(0x66FFFFFF),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (award != null) {
                                                "${award.winnerName} (${dabernaBidiIsolate("#${PersianDigits.format(award.cardIndex + 1)}")})"
                                            } else "—",
                                            fontSize = 8.5.sp,
                                            color = Color(0xFFFFF8E7).copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Full player standings
                    if (state.standings.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            state.standings.forEach { st ->
                                val player = state.playerState(st.playerId)
                                val name = player?.displayName ?: st.playerId.value
                                val isLocal = viewerPlayerId == st.playerId
                                val rankMedal = when (st.rank) {
                                    1 -> "🥇"
                                    2 -> "🥈"
                                    3 -> "🥉"
                                    else -> "${PersianDigits.format(st.rank)}."
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(9.dp),
                                    color = when {
                                        st.rank == 1 -> Color(0x38F59E0B)
                                        isLocal -> Color(0x2A10B981)
                                        else -> Color(0x16FFFFFF)
                                    },
                                    border = BorderStroke(
                                        width = if (st.rank == 1 || isLocal) 1.1.dp else 0.7.dp,
                                        color = when {
                                            st.rank == 1 -> DabernaPalette.GoldBright.copy(alpha = 0.82f)
                                            isLocal -> DabernaPalette.EmeraldBright.copy(alpha = 0.78f)
                                            else -> Color(0x22FFFFFF)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$rankMedal ${PersianDigits.format(st.rank)}. $name",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (st.rank == 1 || isLocal) FontWeight.Black else FontWeight.SemiBold,
                                            color = if (st.rank == 1) DabernaPalette.GoldBright else Color(0xFFFFF8E7),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val prizesCount = player?.prizesWon?.size ?: 0
                                        val rem = player?.closestRemainingToDaberna() ?: 0
                                        Text(
                                            text = "${PersianDigits.format(st.totalScore)} امتیاز • ${PersianDigits.format(prizesCount)} جایزه • مانده ${PersianDigits.format(rem)}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFDE68A),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Side-by-side "دست دوباره" and "خروج" buttons matching Kahroba Phase 67
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BeveledGameButton(
                            text = "دست دوباره",
                            icon = Icons.Filled.Refresh,
                            topColor = DabernaPalette.EmeraldBright,
                            bottomLipColor = DabernaPalette.EmeraldDeep,
                            cornerRadius = 11.dp,
                            lipDepth = 4.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("daberna_victory_rematch_btn"),
                            onClick = onRematch
                        )
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = DabernaPalette.SlateCard,
                            border = BorderStroke(1.2.dp, DabernaPalette.SlateBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(onClick = onExit)
                                .testTag("daberna_victory_exit_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "خروج",
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
