package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardBackStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.ui.carddeck.CardBackPatternCanvas
import com.example.ui.feedback.JamBaziFeedbackController
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.UnoCardIvoryRim
import com.example.ui.theme.UnoObsidianBack
import com.example.ui.theme.UnoYellowVivid
import kotlin.math.roundToInt

enum class DealtCardTargetKind {
    LOCAL_HAND,
    OPPONENT_SEAT,
    CENTER_TABLE
}

data class DealtCardPlanItem(
    val sequenceIndex: Int,
    val startDelayMs: Int,
    val durationMs: Int,
    val targetKind: DealtCardTargetKind,
    val targetSlotIndex: Int,
    val opponentSeatIndex: Int = 0,
    val totalTargetsInGroup: Int = 1,
    val flipOnArrival: Boolean = (targetKind == DealtCardTargetKind.LOCAL_HAND || targetKind == DealtCardTargetKind.CENTER_TABLE),
    val targetRotationDeg: Float = 0f
)

data class TabletopDealingPlan(
    val dealKey: String,
    val items: List<DealtCardPlanItem>,
    val totalDurationMs: Int
)

/**
 * برنامه‌ریز قطعی زمان‌بندی پخش کارت روی میز (قابل آزمون مستقیم در JVM بدون نیاز به UI).
 */
object TabletopDealingPlanner {

    fun buildRoundRobinDealPlan(
        dealKey: String,
        localHandCount: Int,
        opponentHandCounts: List<Int>,
        includeStarterTableCard: Boolean = true,
        staggerMs: Int = 70,
        flightMs: Int = 250
    ): TabletopDealingPlan {
        val safeLocal = localHandCount.coerceIn(0, 12)
        val safeOpps = opponentHandCounts.map { it.coerceIn(0, 12) }
        val maxPerSeat = maxOf(safeLocal, safeOpps.maxOrNull() ?: 0)
        val items = mutableListOf<DealtCardPlanItem>()
        var seq = 0

        for (roundIdx in 0 until maxPerSeat) {
            for (oppIdx in safeOpps.indices) {
                if (roundIdx < safeOpps[oppIdx]) {
                    items += DealtCardPlanItem(
                        sequenceIndex = seq,
                        startDelayMs = seq * staggerMs,
                        durationMs = flightMs,
                        targetKind = DealtCardTargetKind.OPPONENT_SEAT,
                        targetSlotIndex = roundIdx,
                        opponentSeatIndex = oppIdx,
                        totalTargetsInGroup = safeOpps.size.coerceAtLeast(1),
                        flipOnArrival = false,
                        targetRotationDeg = ((roundIdx % 3) - 1) * 5f
                    )
                    seq += 1
                }
            }
            if (roundIdx < safeLocal) {
                items += DealtCardPlanItem(
                    sequenceIndex = seq,
                    startDelayMs = seq * staggerMs,
                    durationMs = flightMs,
                    targetKind = DealtCardTargetKind.LOCAL_HAND,
                    targetSlotIndex = roundIdx,
                    totalTargetsInGroup = safeLocal.coerceAtLeast(1),
                    flipOnArrival = true,
                    targetRotationDeg = ((roundIdx - (safeLocal - 1) / 2f) * 2.2f).coerceIn(-8f, 8f)
                )
                seq += 1
            }
        }

        if (includeStarterTableCard) {
            items += DealtCardPlanItem(
                sequenceIndex = seq,
                startDelayMs = seq * staggerMs,
                durationMs = flightMs,
                targetKind = DealtCardTargetKind.CENTER_TABLE,
                targetSlotIndex = 0,
                totalTargetsInGroup = 1,
                flipOnArrival = true,
                targetRotationDeg = 0f
            )
        }

        val totalMs = items.maxOfOrNull { it.startDelayMs + it.durationMs } ?: 0
        return TabletopDealingPlan(dealKey = dealKey, items = items, totalDurationMs = totalMs)
    }

    fun buildChaharBargWavePlan(
        dealKey: String,
        waveIndex: Int,
        localHandCount: Int,
        opponentHandCounts: List<Int>,
        tableDealCount: Int = if (waveIndex == 1) 4 else 0,
        staggerMs: Int? = null,
        flightMs: Int = 300
    ): TabletopDealingPlan {
        val safeTable = tableDealCount.coerceIn(0, 6)
        val safeLocal = localHandCount.coerceIn(0, 8)
        val safeOpps = opponentHandCounts.map { it.coerceIn(0, 8) }
        val totalItems = safeTable + safeLocal + safeOpps.sum()
        val resolvedStagger = staggerMs ?: if (totalItems <= 1) {
            0
        } else {
            ((1280 - flightMs) / (totalItems - 1)).coerceIn(52, 96)
        }
        val items = mutableListOf<DealtCardPlanItem>()
        var seq = 0

        for (tIdx in 0 until safeTable) {
            val angle = when (tIdx % 4) {
                0 -> -6f
                1 -> 4f
                2 -> -3f
                else -> 7f
            }
            items += DealtCardPlanItem(
                sequenceIndex = seq,
                startDelayMs = seq * resolvedStagger,
                durationMs = flightMs,
                targetKind = DealtCardTargetKind.CENTER_TABLE,
                targetSlotIndex = tIdx,
                totalTargetsInGroup = safeTable.coerceAtLeast(1),
                flipOnArrival = true,
                targetRotationDeg = angle
            )
            seq += 1
        }

        val maxPerSeat = maxOf(safeLocal, safeOpps.maxOrNull() ?: 0)
        for (roundIdx in 0 until maxPerSeat) {
            for (oppIdx in safeOpps.indices) {
                if (roundIdx < safeOpps[oppIdx]) {
                    items += DealtCardPlanItem(
                        sequenceIndex = seq,
                        startDelayMs = seq * resolvedStagger,
                        durationMs = flightMs,
                        targetKind = DealtCardTargetKind.OPPONENT_SEAT,
                        targetSlotIndex = roundIdx,
                        opponentSeatIndex = oppIdx,
                        totalTargetsInGroup = safeOpps.size.coerceAtLeast(1),
                        flipOnArrival = false,
                        targetRotationDeg = ((roundIdx % 3) - 1) * 4f
                    )
                    seq += 1
                }
            }
            if (roundIdx < safeLocal) {
                items += DealtCardPlanItem(
                    sequenceIndex = seq,
                    startDelayMs = seq * resolvedStagger,
                    durationMs = flightMs,
                    targetKind = DealtCardTargetKind.LOCAL_HAND,
                    targetSlotIndex = roundIdx,
                    totalTargetsInGroup = safeLocal.coerceAtLeast(1),
                    flipOnArrival = true,
                    targetRotationDeg = ((roundIdx - (safeLocal - 1) / 2f) * 2.5f).coerceIn(-8f, 8f)
                )
                seq += 1
            }
        }

        val totalMs = items.maxOfOrNull { it.startDelayMs + it.durationMs } ?: 0
        return TabletopDealingPlan(dealKey = dealKey, items = items, totalDurationMs = totalMs)
    }

    fun itemProgress(item: DealtCardPlanItem, elapsedMs: Int): Float {
        if (item.durationMs <= 0) return 1f
        return ((elapsedMs - item.startDelayMs).toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun isItemLanded(item: DealtCardPlanItem, elapsedMs: Int): Boolean =
        elapsedMs >= item.startDelayMs + item.durationMs

    fun revealedLocalCount(
        plan: TabletopDealingPlan,
        elapsedMs: Int,
        animationsEnabled: Boolean,
        skipped: Boolean
    ): Int {
        val localItems = plan.items.filter { it.targetKind == DealtCardTargetKind.LOCAL_HAND }
        if (!animationsEnabled || skipped || plan.totalDurationMs <= 0) return localItems.size
        return localItems.count { isItemLanded(it, elapsedMs) }
    }

    fun revealedTableCount(
        plan: TabletopDealingPlan,
        elapsedMs: Int,
        animationsEnabled: Boolean,
        skipped: Boolean
    ): Int {
        val tableItems = plan.items.filter { it.targetKind == DealtCardTargetKind.CENTER_TABLE }
        if (!animationsEnabled || skipped || plan.totalDurationMs <= 0) return tableItems.size
        return tableItems.count { isItemLanded(it, elapsedMs) }
    }

    fun quadraticBezier(start: Offset, control: Offset, end: Offset, t: Float): Offset {
        val u = 1f - t
        val x = u * u * start.x + 2f * u * t * control.x + t * t * end.x
        val y = u * u * start.y + 2f * u * t * control.y + t * t * end.y
        return Offset(x, y)
    }
}

@Stable
class TabletopDealController internal constructor(
    val plan: TabletopDealingPlan,
    val animationsEnabled: Boolean
) {
    internal var elapsedMs by mutableIntStateOf(if (animationsEnabled && plan.totalDurationMs > 0) 0 else plan.totalDurationMs)
    internal var skipped by mutableStateOf(!animationsEnabled || plan.totalDurationMs <= 0)

    val isDealing: Boolean
        get() = animationsEnabled && !skipped && elapsedMs < plan.totalDurationMs

    fun isLocalCardRevealed(index: Int, totalLocalCards: Int): Boolean {
        if (!isDealing) return true
        val localCount = plan.items.count { it.targetKind == DealtCardTargetKind.LOCAL_HAND }
        if (localCount == 0 || index >= totalLocalCards) return true
        val item = plan.items.firstOrNull {
            it.targetKind == DealtCardTargetKind.LOCAL_HAND && it.targetSlotIndex == index
        } ?: return true
        return TabletopDealingPlanner.isItemLanded(item, elapsedMs)
    }

    fun isTableCardRevealed(index: Int): Boolean {
        if (!isDealing) return true
        val tableItems = plan.items.filter { it.targetKind == DealtCardTargetKind.CENTER_TABLE }
        if (tableItems.isEmpty() || index >= tableItems.size) return true
        return TabletopDealingPlanner.isItemLanded(tableItems[index], elapsedMs)
    }

    fun skip() {
        skipped = true
        elapsedMs = plan.totalDurationMs
    }
}

@Composable
fun rememberTabletopDealController(
    dealKey: String,
    plan: TabletopDealingPlan,
    animationsEnabled: Boolean = LocalTabletopAnimationsEnabled.current,
    animationSpeed: GameAnimationSpeed = LocalGameAnimationSpeed.current
): TabletopDealController {
    val feedback: JamBaziFeedbackController? = LocalJamBaziFeedback.current
    val view = LocalView.current
    val controller = remember(dealKey, animationsEnabled) {
        TabletopDealController(plan = plan, animationsEnabled = animationsEnabled)
    }

    LaunchedEffect(controller, animationSpeed) {
        if (!animationsEnabled || controller.plan.totalDurationMs <= 0 || controller.skipped) {
            controller.elapsedMs = controller.plan.totalDurationMs
            controller.skipped = true
            return@LaunchedEffect
        }
        val anim = Animatable(0f)
        var emittedDealTicks = 0
        var lastDealSoundMs = -200
        val maxDealTicks = 4
        anim.animateTo(
            targetValue = controller.plan.totalDurationMs.toFloat(),
            animationSpec = tween(
                durationMillis = animationSpeed.scaleDurationMs(controller.plan.totalDurationMs),
                easing = LinearEasing
            )
        ) {
            if (controller.skipped) return@animateTo
            val curMs = value.roundToInt()
            controller.elapsedMs = curMs
            if (emittedDealTicks < maxDealTicks && curMs - lastDealSoundMs >= 110) {
                val hasStartedItem = controller.plan.items.any { curMs >= it.startDelayMs }
                if (hasStartedItem) {
                    lastDealSoundMs = curMs
                    emittedDealTicks++
                    GameSfxSynthesizer.play(GameSfxCue.CARD_DEAL_SOFT, enabled = feedback?.soundEnabled != false)
                }
            }
        }
        controller.elapsedMs = controller.plan.totalDurationMs
    }

    return controller
}

/**
 * لایه نمایش متحرک پخش کارت‌ها (کارت‌های پروازی در مسیر منحنی به دست بازیکنان و وسط میز).
 * لمس بدون مسدودسازی روی میز پخش را فوراً کامل می‌کند تا کنترل‌ها و کارت‌ها همیشه پاسخ‌گو بمانند.
 */
@Composable
fun TabletopDealingOverlay(
    controller: TabletopDealController,
    isUnoStyle: Boolean = false,
    unoAmbientTint: Color? = null,
    peripheralSideSeats: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!controller.isDealing) return
    val elapsedMs = controller.elapsedMs
    val localDensity = LocalDensity.current
    val cardBackStyle: CardBackStyle = LocalCardBackStyle.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(controller) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed && !it.previousPressed }) {
                            controller.skip()
                        }
                    }
                }
            }
            .testTag("tabletop_dealing_overlay")
    ) {
        val wPx = with(localDensity) { maxWidth.toPx() }
        val hPx = with(localDensity) { maxHeight.toPx() }
        val cardW = if (peripheralSideSeats) 52.dp else 46.dp
        val cardH = if (peripheralSideSeats) 74.dp else 66.dp
        val halfW = with(localDensity) { cardW.toPx() * 0.5f }
        val halfH = with(localDensity) { cardH.toPx() * 0.5f }
        val deckOrigin = if (peripheralSideSeats) {
            Offset(wPx * 0.50f, hPx * 0.44f)
        } else {
            Offset(wPx * 0.42f, hPx * 0.38f)
        }

        controller.plan.items.forEach { item ->
            val progress = TabletopDealingPlanner.itemProgress(item, elapsedMs)
            if (progress > 0f && progress < 1f) {
                val eased = 1f - (1f - progress) * (1f - progress)
                val targetCenter = when (item.targetKind) {
                    DealtCardTargetKind.OPPONENT_SEAT -> {
                        if (peripheralSideSeats) {
                            when (item.totalTargetsInGroup) {
                                3 -> when (item.opponentSeatIndex) {
                                    0 -> Offset(wPx * 0.95f, hPx * 0.48f)
                                    1 -> Offset(wPx * 0.50f, hPx * 0.04f)
                                    else -> Offset(wPx * 0.05f, hPx * 0.48f)
                                }
                                1 -> Offset(wPx * 0.50f, hPx * 0.04f)
                                else -> {
                                    val seatFrac = (item.opponentSeatIndex + 0.5f) / item.totalTargetsInGroup.coerceAtLeast(1)
                                    Offset(wPx * (0.14f + 0.72f * seatFrac), hPx * 0.06f)
                                }
                            }
                        } else {
                            val seatFrac = (item.opponentSeatIndex + 0.5f) / item.totalTargetsInGroup.coerceAtLeast(1)
                            Offset(wPx * (0.14f + 0.72f * seatFrac), hPx * 0.14f)
                        }
                    }
                    DealtCardTargetKind.CENTER_TABLE -> {
                        val tableFrac = (item.targetSlotIndex + 0.5f) / item.totalTargetsInGroup.coerceAtLeast(1)
                        if (peripheralSideSeats) {
                            Offset(wPx * (0.18f + 0.64f * tableFrac), hPx * 0.44f)
                        } else {
                            Offset(wPx * (0.28f + 0.44f * tableFrac), hPx * 0.42f)
                        }
                    }
                    DealtCardTargetKind.LOCAL_HAND -> {
                        val handFrac = (item.targetSlotIndex + 0.5f) / item.totalTargetsInGroup.coerceAtLeast(1)
                        if (peripheralSideSeats) {
                            Offset(wPx * (0.20f + 0.60f * handFrac), hPx * 0.88f)
                        } else {
                            Offset(wPx * (0.14f + 0.72f * handFrac), hPx * 0.84f)
                        }
                    }
                }
                val ctrl = Offset(
                    x = (deckOrigin.x + targetCenter.x) * 0.5f + if (item.sequenceIndex % 2 == 0) 28f else -28f,
                    y = minOf(deckOrigin.y, targetCenter.y) - hPx * 0.08f
                )
                val pos = TabletopDealingPlanner.quadraticBezier(deckOrigin, ctrl, targetCenter, eased)
                val spinDeg = (1f - eased) * 18f + eased * item.targetRotationDeg
                val flipDeg = if (item.flipOnArrival && eased > 0.6f) {
                    ((eased - 0.6f) / 0.4f) * 180f
                } else {
                    0f
                }
                val showFront = flipDeg >= 90f
                val cardShape = RoundedCornerShape(if (isUnoStyle) 8.dp else 6.dp)
                val backColor = when {
                    isUnoStyle -> UnoObsidianBack
                    else -> Color(0xFFFAFAFA)
                }
                val rimColor = when {
                    showFront && isUnoStyle -> PlayingCardIvoryFace
                    showFront -> Color(0xFF3E3E3E)
                    isUnoStyle -> unoAmbientTint ?: UnoYellowVivid
                    else -> Color(0xFF3E3E3E)
                }
                val bodyFill = if (showFront) {
                    if (isUnoStyle) (unoAmbientTint ?: UnoCardIvoryRim) else Color(0xFFFAFAFA)
                } else {
                    backColor
                }

                Box(
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset((pos.x - halfW).roundToInt(), (pos.y - halfH).roundToInt())
                        }
                        .graphicsLayer {
                            rotationZ = spinDeg
                            rotationY = flipDeg
                            cameraDistance = 14f * localDensity.density
                        }
                        .size(width = cardW, height = cardH)
                        .clip(cardShape)
                        .background(bodyFill)
                        .border(if (isUnoStyle) 1.5.dp else 1.dp, rimColor, cardShape)
                ) {
                    if (!showFront && !isUnoStyle) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(4.dp))
                        ) {
                            CardBackPatternCanvas(style = cardBackStyle)
                        }
                    }
                }
            }
        }

        if (!peripheralSideSeats) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xB8090E1A),
                border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clickable { controller.skip() }
                    .testTag("tabletop_deal_skip_hint")
            ) {
                Text(
                    text = "در حال پخش کارت... (رد کردن)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}
