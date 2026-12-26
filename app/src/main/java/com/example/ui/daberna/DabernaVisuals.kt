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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.daberna.DabernaCard
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPrizeAward
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.PersianNumberWords
import com.example.governance.PlayerId
import com.example.ui.motion.GamePacingConfig
import kotlinx.coroutines.launch

/**
 * پالت رنگ اصیل دبرنای ایرانی (چوب گردو، کیسه مخمل زرشکی، کارت پوستی کرم و مهره‌های یاقوتی/طلایی).
 */
internal object DabernaPalette {
    val VelvetTop = Color(0xFFB91C3C)
    val VelvetDeep = Color(0xFF5D0E1F)
    val WoodLight = Color(0xFFFDF1D6)
    val WoodMid = Color(0xFFE8C88E)
    val WoodEdge = Color(0xFF9C6631)
    val WoodDark = Color(0xFF43210D)
    val ParchmentTop = Color(0xFFFFFCF3)
    val ParchmentBottom = Color(0xFFF2E2C2)
    val CrimsonInk = Color(0xFF9F1239)
    val TealInk = Color(0xFF0F766E)
    val GoldBright = Color(0xFFFDE047)
    val GoldAmber = Color(0xFFF59E0B)
    val GoldDeep = Color(0xFFB45309)
    val RubyTop = Color(0xFFFB7185)
    val RubyMid = Color(0xFFBE123C)
    val RubyDeep = Color(0xFF7F1D2C)
}

/**
 * کیسه مخمل زرشکی مهره‌کشی همراه با شمارنده مهره‌های باقی‌مانده.
 */
@Composable
fun VelvetDrawPouchBadge(
    remainingCount: Int,
    totalCount: Int,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF3E0B16).copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, DabernaPalette.GoldAmber.copy(alpha = 0.72f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val w = size.width
                val h = size.height
                val pouch = Path().apply {
                    moveTo(w * 0.28f, h * 0.28f)
                    quadraticTo(w * 0.22f, h * 0.12f, w * 0.42f, h * 0.16f)
                    quadraticTo(w * 0.50f, h * 0.10f, w * 0.58f, h * 0.16f)
                    quadraticTo(w * 0.78f, h * 0.12f, w * 0.72f, h * 0.28f)
                    quadraticTo(w * 0.90f, h * 0.62f, w * 0.76f, h * 0.88f)
                    quadraticTo(w * 0.50f, h * 0.98f, w * 0.24f, h * 0.88f)
                    quadraticTo(w * 0.10f, h * 0.62f, w * 0.28f, h * 0.28f)
                    close()
                }
                drawPath(
                    path = pouch,
                    brush = Brush.verticalGradient(
                        listOf(DabernaPalette.VelvetTop, DabernaPalette.VelvetDeep)
                    )
                )
                drawPath(
                    path = pouch,
                    color = Color(0xFF2B0710),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // Gold drawstring
                drawLine(
                    color = DabernaPalette.GoldBright,
                    start = Offset(w * 0.26f, h * 0.30f),
                    end = Offset(w * 0.74f, h * 0.30f),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = DabernaPalette.GoldAmber,
                    radius = 2.2.dp.toPx(),
                    center = Offset(w * 0.68f, h * 0.44f)
                )
            }
            Column {
                Text(
                    text = "مانده: ${PersianDigits.format(remainingCount)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = DabernaPalette.GoldBright,
                    maxLines = 1
                )
                Text(
                    text = "از ${PersianDigits.format(totalCount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFDE68A).copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * مهره چوبی استوانه‌ای سه‌بعدی با حکاکی زرشکی و انیمیشن پرش و چرخش هنگام خروج از کیسه.
 */
@Composable
fun WoodenBarrelTile(
    number: Int?,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }

    LaunchedEffect(number) {
        if (number != null && !GamePacingConfig.instantForTests) {
            scale.snapTo(0.42f)
            spin.snapTo(-28f)
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                spin.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        } else {
            scale.snapTo(1f)
            spin.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = spin.value
            }
            .drawBehind {
                val r = this.size.minDimension / 2f
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                // Soft table shadow
                drawCircle(
                    color = Color(0x66000000),
                    radius = r * 0.96f,
                    center = Offset(cx, cy + 5.dp.toPx())
                )
                // Side bevel of thick turned wooden barrel
                drawCircle(
                    color = DabernaPalette.WoodEdge,
                    radius = r * 0.96f,
                    center = Offset(cx, cy + 2.5.dp.toPx())
                )
                // Top wood face with radial warmth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DabernaPalette.WoodLight,
                            DabernaPalette.WoodMid,
                            Color(0xFFC89B5B)
                        ),
                        center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                        radius = r * 1.3f
                    ),
                    radius = r * 0.93f,
                    center = Offset(cx, cy)
                )
                // Engraved outer ring
                drawCircle(
                    color = Color(0xFF7C4A22),
                    radius = r * 0.93f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Classic crimson lacquer ring
                drawCircle(
                    color = if (number != null) DabernaPalette.CrimsonInk else Color(0x447C4A22),
                    radius = r * 0.76f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (number != null) PersianDigits.format(number) else "؟",
            fontSize = (size.value * 0.37f).sp,
            fontWeight = FontWeight.Black,
            color = if (number != null) DabernaPalette.WoodDark else DabernaPalette.WoodEdge,
            maxLines = 1
        )
    }
}

/**
 * نوار ۶ مهره اخیر با مینی‌تایل‌های چوبی.
 */
@Composable
fun RecentTilesStrip(
    recentTiles: List<Int>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (recentTiles.isEmpty()) {
            Text(
                text = "هنوز مهره‌ای کشیده نشده",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFDE68A).copy(alpha = 0.72f),
                maxLines = 1
            )
        } else {
            recentTiles.take(6).forEachIndexed { idx, num ->
                val isLatest = idx == 0
                Box(
                    modifier = Modifier
                        .size(if (isLatest) 30.dp else 26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                if (isLatest) {
                                    listOf(Color(0xFFFFFBEB), DabernaPalette.GoldAmber)
                                } else {
                                    listOf(DabernaPalette.WoodLight, DabernaPalette.WoodMid)
                                }
                            )
                        )
                        .border(
                            width = if (isLatest) 1.5.dp else 1.dp,
                            color = if (isLatest) DabernaPalette.CrimsonInk else DabernaPalette.WoodEdge,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(num),
                        fontSize = if (isLatest) 12.sp else 11.sp,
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
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DabernaPrizeType.entries.forEach { prize ->
            val award = prizes[prize]
            val ready = award == null && prize in availableToMe
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = when {
                    ready -> Color(0xFF15803D)
                    award != null -> Color(0xFF3E180B).copy(alpha = 0.90f)
                    else -> Color(0xFF281208).copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    width = if (ready) 1.8.dp else 1.dp,
                    color = when {
                        ready -> DabernaPalette.GoldBright
                        award != null -> DabernaPalette.GoldAmber.copy(alpha = 0.75f)
                        else -> Color(0x44FDE68A)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (award != null) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = DabernaPalette.GoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    } else if (ready) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = DabernaPalette.GoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${prize.titleFa} (+${PersianDigits.format(prize.points)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (ready || award != null) Color.White else Color(0xFFFDE68A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (award != null) {
                            Text(
                                text = award.winnerName,
                                fontSize = 9.sp,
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
 * کارت اصیل و نوستالژیک دبرنای ایرانی روی کاغذ پوستی کرم با قاب دوخط زرشکی/فیروزه‌ای،
 * خانه‌های خالی گل‌دار، اعداد درشت فارسی، مهره‌های یاقوتی/طلایی فنری و درخشش راهنما در حالت دستی.
 */
@Composable
fun DabernaParchmentCardView(
    card: DabernaCard,
    markedNumbers: Set<Int>,
    drawnSet: Set<Int>,
    currentTile: Int?,
    isManualMode: Boolean,
    isInteractive: Boolean,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shimmerTransition = rememberInfiniteTransition(label = "daberna_hint")
    val shimmerAlpha by shimmerTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "daberna_hint_alpha"
    )

    val completedRows = remember(card, markedNumbers) {
        (0 until card.rows).filter { card.isRowComplete(it, markedNumbers) }.toSet()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(DabernaPalette.ParchmentTop, DabernaPalette.ParchmentBottom)
                )
            )
            .border(3.dp, DabernaPalette.CrimsonInk, RoundedCornerShape(16.dp))
            .padding(5.dp)
            .border(1.4.dp, DabernaPalette.TealInk, RoundedCornerShape(12.dp))
            .padding(5.dp)
            .testTag("daberna_card_grid")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Tiny ornamental header inside card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "کارت ${PersianDigits.format(card.cardIndex + 1)} • ${PersianDigits.format(card.rows)}×${PersianDigits.format(card.cols)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DabernaPalette.CrimsonInk
                )
                val remaining = card.remainingForDaberna(markedNumbers)
                Text(
                    text = if (remaining == 0) "دبرنا کامل!" else "مانده تا دبرنا: ${PersianDigits.format(remaining)}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (remaining == 0) Color(0xFF15803D) else DabernaPalette.TealInk
                )
            }

            // Card Matrix
            for (r in 0 until card.rows) {
                val isRowDone = r in completedRows
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isRowDone) Color(0x30F59E0B) else Color.Transparent
                        )
                        .then(
                            if (isRowDone) {
                                Modifier.border(
                                    1.4.dp,
                                    DabernaPalette.GoldDeep.copy(alpha = 0.72f),
                                    RoundedCornerShape(8.dp)
                                )
                            } else Modifier
                        )
                        .padding(1.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (c in 0 until card.cols) {
                        val value = card.valueAt(r, c)
                        val isMarked = value != null && value in markedNumbers
                        val isDrawnUnmarked = value != null && value in drawnSet && !isMarked
                        val isCurrentMatch = value != null && value == currentTile
                        val useGoldChip = (r + c) % 2 == 1

                        DabernaCardCell(
                            number = value,
                            isMarked = isMarked,
                            isDrawnHint = isManualMode && isDrawnUnmarked,
                            isCurrentMatch = isCurrentMatch,
                            useGoldChip = useGoldChip,
                            shimmerAlpha = shimmerAlpha,
                            compact = card.cols >= 9,
                            enabled = isInteractive && value != null && !isMarked,
                            onClick = { onCellClick(r, c) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp, max = 56.dp)
                                .aspectRatio(if (card.cols >= 9) 0.86f else 1.15f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DabernaCardCell(
    number: Int?,
    isMarked: Boolean,
    isDrawnHint: Boolean,
    isCurrentMatch: Boolean,
    useGoldChip: Boolean,
    shimmerAlpha: Float,
    compact: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipScale = remember { Animatable(if (isMarked) 1f else 0f) }
    LaunchedEffect(isMarked) {
        if (isMarked) {
            if (GamePacingConfig.instantForTests) {
                chipScale.snapTo(1f)
            } else {
                chipScale.snapTo(0.3f)
                chipScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        } else {
            chipScale.snapTo(0f)
        }
    }

    val cellTag = if (number != null) "daberna_cell_$number" else "daberna_cell_empty"

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    number == null -> Color(0x180F766E)
                    isDrawnHint && isCurrentMatch -> Color(0xFFFFF3C4)
                    isDrawnHint -> Color(0xFFFEF9E7)
                    else -> Color(0xFFFFFDF7)
                }
            )
            .border(
                width = when {
                    isDrawnHint && isCurrentMatch -> 2.dp
                    isDrawnHint -> 1.6.dp
                    else -> 0.8.dp
                },
                color = when {
                    isDrawnHint && isCurrentMatch -> DabernaPalette.CrimsonInk.copy(alpha = shimmerAlpha)
                    isDrawnHint -> DabernaPalette.GoldAmber.copy(alpha = shimmerAlpha)
                    else -> DabernaPalette.TealInk.copy(alpha = 0.38f)
                },
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(cellTag),
        contentAlignment = Alignment.Center
    ) {
        if (number == null) {
            // Floral ornamental Persian blank cell
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.24f
                drawCircle(
                    color = DabernaPalette.TealInk.copy(alpha = 0.22f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
                for (i in 0 until 4) {
                    val ox = when (i) {
                        0 -> r * 0.9f
                        1 -> -r * 0.9f
                        else -> 0f
                    }
                    val oy = when (i) {
                        2 -> r * 0.9f
                        3 -> -r * 0.9f
                        else -> 0f
                    }
                    drawCircle(
                        color = DabernaPalette.CrimsonInk.copy(alpha = 0.16f),
                        radius = r * 0.48f,
                        center = Offset(cx + ox, cy + oy)
                    )
                }
                drawCircle(
                    color = DabernaPalette.GoldDeep.copy(alpha = 0.26f),
                    radius = r * 0.36f,
                    center = Offset(cx, cy)
                )
            }
        } else {
            Text(
                text = PersianDigits.format(number),
                fontSize = if (compact) 14.sp else 18.sp,
                fontWeight = FontWeight.Black,
                color = if (isDrawnHint) DabernaPalette.CrimsonInk else Color(0xFF1F1612),
                maxLines = 1
            )

            // Glossy bouncy ruby/gold daub chip overlaid when marked
            if (isMarked && chipScale.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.84f)
                        .graphicsLayer {
                            scaleX = chipScale.value
                            scaleY = chipScale.value
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (useGoldChip) {
                                    listOf(
                                        Color(0xE8FEF08A),
                                        Color(0xDDF59E0B),
                                        Color(0xE8B45309)
                                    )
                                } else {
                                    listOf(
                                        Color(0xE8FB7185),
                                        Color(0xDDBE123C),
                                        Color(0xE87F1D2C)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            color = Color.White.copy(alpha = 0.72f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(number),
                        fontSize = if (compact) 12.sp else 16.sp,
                        fontWeight = FontWeight.Black,
                        color = if (useGoldChip) Color(0xFF3E180B) else Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * جدول مرجع ۱ تا ۹۰ (یا ۱ تا ۶۰) برای نمایش روی صفحه میزبان دورهمی یا درون شیت جداگانه.
 */
@Composable
fun DabernaMasterBoardGrid(
    maxNumber: Int,
    drawnSet: Set<Int>,
    currentTile: Int?,
    modifier: Modifier = Modifier
) {
    val cols = 10
    val rows = (maxNumber + cols - 1) / cols
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF281209).copy(alpha = 0.90f))
            .border(1.5.dp, DabernaPalette.GoldAmber.copy(alpha = 0.60f), RoundedCornerShape(14.dp))
            .padding(6.dp)
            .testTag("daberna_party_caller_board"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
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
                                .aspectRatio(1.12f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isCurrent -> DabernaPalette.CrimsonInk
                                        isDrawn -> DabernaPalette.GoldAmber
                                        else -> Color(0x28FFF8E7)
                                    }
                                )
                                .border(
                                    width = if (isCurrent) 1.6.dp else 0.6.dp,
                                    color = when {
                                        isCurrent -> DabernaPalette.GoldBright
                                        isDrawn -> Color(0xFF78350F)
                                        else -> Color(0x22FDE68A)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PersianDigits.format(num),
                                fontSize = 11.sp,
                                fontWeight = if (isDrawn || isCurrent) FontWeight.Black else FontWeight.Medium,
                                color = when {
                                    isCurrent -> Color.White
                                    isDrawn -> Color(0xFF2A1205)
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

/**
 * شیت مودال جدول کامل ۱ تا ۹۰ (یا ۱ تا ۶۰) برای بررسی سریع هر عدد خارج‌شده.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DabernaMasterBoardSheet(
    maxNumber: Int,
    drawnNumbers: List<Int>,
    currentTile: Int?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val drawnSet = remember(drawnNumbers) { drawnNumbers.toSet() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF33180C),
        contentColor = Color(0xFFFFF8E7)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "جدول ۱ تا ${PersianDigits.format(maxNumber)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = DabernaPalette.GoldBright
                    )
                    Text(
                        text = "${PersianDigits.format(drawnNumbers.size)} مهره خارج شده • ${PersianDigits.format(maxNumber - drawnNumbers.size)} مهره در کیسه",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDE68A).copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Color(0xFFFDE68A))
                }
            }

            if (currentTile != null) {
                Text(
                    text = "آخرین مهره: ${PersianDigits.format(currentTile)} — ${PersianNumberWords.toWords(currentTile)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            DabernaMasterBoardGrid(
                maxNumber = maxNumber,
                drawnSet = drawnSet,
                currentTile = currentTile
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

/**
 * کارت پایان مسابقه با تاج برنده، جدول رده‌بندی امتیازها و دکمه‌های شروع مجدد / خروج.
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xAA160904)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .testTag("daberna_result_overlay"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF3E1B0E),
            border = BorderStroke(2.5.dp, DabernaPalette.GoldAmber)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = DabernaPalette.GoldBright,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = when {
                        state.config.partyCallerMode -> "تمام مهره‌ها خارج شدند!"
                        didIWin -> "دبرنا! شما برنده شدید!"
                        winner != null -> "دبرنا! ${winner.displayName} برنده شد!"
                        else -> "پایان بازی دبرنا"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = DabernaPalette.GoldBright,
                    textAlign = TextAlign.Center
                )
                if (state.standings.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.standings.forEach { st ->
                            val player = state.playerState(st.playerId)
                            val name = player?.displayName ?: st.playerId.value
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (st.rank == 1) Color(0xFF5C2810) else Color(0xFF2B1209),
                                border = BorderStroke(
                                    1.dp,
                                    if (st.rank == 1) DabernaPalette.GoldBright else Color(0x33FDE68A)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${PersianDigits.format(st.rank)}. $name",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (st.rank == 1) FontWeight.Black else FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${PersianDigits.format(st.totalScore)} امتیاز",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = DabernaPalette.GoldBright
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onExit,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("بازگشت", color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DabernaPalette.GoldAmber,
                            contentColor = Color(0xFF2B1206)
                        ),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("دوباره بازی!", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
