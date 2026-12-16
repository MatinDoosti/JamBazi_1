package com.example.ui.dotsandboxes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesFinishReason
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * پالت رنگ متمایز و خوانا برای حداکثر ۶ بازیکن روی صفحه «نقطه و خط».
 */
private val DotsAndBoxesPlayerPalette: List<Color> = listOf(
    Color(0xFF0E7C7B), // فیروزه‌ای ایرانی
    Color(0xFFD64550), // سرخ اناری
    Color(0xFF2D8A4E), // سبز زمردی
    Color(0xFFD9820B), // زعفرانی طلایی
    Color(0xFF7B4BB7), // بنفش لاجوردی
    Color(0xFF1F6FD5)  // آبی آسمانی
)

private fun playerAccentColor(turnOrder: List<PlayerId>, playerId: PlayerId): Color {
    val index = turnOrder.indexOf(playerId).takeIf { it >= 0 } ?: 0
    return DotsAndBoxesPlayerPalette[index % DotsAndBoxesPlayerPalette.size]
}

private fun shortPlayerInitial(displayName: String): String {
    val trimmed = displayName.trim()
    if (trimmed.isEmpty()) return "؟"
    return trimmed.take(2)
}

/**
 * صفحه گیم‌پلی زنده و تعاملی بازی «نقطه و خط» (Dots and Boxes).
 * همه خطوط، خانه‌ها، نوبت‌ها و امتیازها صرفاً از وضعیت تعهدشده Raft ([dbState]) رندر می‌شوند.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DotsAndBoxesGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    dbState: DotsAndBoxesMatchState,
    onClaimEdge: (BoardEdge) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val isLocalTurn = dbState.currentTurnPlayerId == snapshot.localPlayerId
    val currentTurnName = dbState.currentTurnPlayerId?.let { id ->
        dbState.participants[id]?.displayName ?: id.value
    } ?: "—"
    val currentTurnColor = dbState.currentTurnPlayerId?.let { id ->
        playerAccentColor(dbState.turnOrder, id)
    } ?: MaterialTheme.colorScheme.primary

    val remainingTimerSec: Int? = dbState.config.turnTimeLimitMs?.let { limitMs ->
        val startedAt = dbState.turnStartedAtLogicalMs
        if (startedAt == null) {
            (limitMs / 1_000L).toInt()
        } else {
            val elapsed = (snapshot.currentMonotonicMs - startedAt).coerceAtLeast(0L)
            ((limitMs - elapsed).coerceAtLeast(0L) / 1_000L).toInt()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("dots_and_boxes_gameplay_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "نقطه و خط",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "صفحه ${PersianDigits.format(dbState.config.dotsRows)}×${PersianDigits.format(dbState.config.dotsCols)} • ${PersianDigits.format(dbState.remainingBoxesCount)} خانه باقی‌مانده",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("db_remaining_boxes_text")
                        )
                    }
                },
                actions = {
                    if (remainingTimerSec != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (remainingTimerSec <= 5) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("db_turn_timer_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (remainingTimerSec <= 5) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                                Text(
                                    text = "${PersianDigits.format(remainingTimerSec)} ث",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (remainingTimerSec <= 5) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("db_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("پیشنهاد پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                },
                                modifier = Modifier.testTag("db_propose_early_termination_item")
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onRequestLeaveRoom()
                                },
                                modifier = Modifier.testTag("db_leave_room_item")
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote
                )

                // بنر نوبت و جایزه تکمیل خانه
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_turn_banner"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (isLocalTurn) {
                            currentTurnColor.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(currentTurnColor, CircleShape)
                                )
                                Text(
                                    text = if (isLocalTurn) {
                                        "نوبت شماست! یک خط خالی را لمس کنید"
                                    } else {
                                        "نوبت $currentTurnName"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${PersianDigits.format(dbState.claimedBoxesCount)}/${PersianDigits.format(dbState.config.totalBoxes)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        if (dbState.lastMoveGrantedBonusTurn && dbState.lastCompletedBoxes.isNotEmpty()) {
                            val bonusCountFa = PersianDigits.format(dbState.lastCompletedBoxes.size)
                            val bonusLabel = if (isLocalTurn) {
                                "آفرین! $bonusCountFa خانه کامل شد — دوباره نوبت شماست!"
                            } else {
                                "$currentTurnName $bonusCountFa خانه کامل کرد و نوبت جایزه گرفت!"
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.testTag("db_bonus_turn_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = bonusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        } else if (dbState.lastTurnTimedOutPlayerId != null) {
                            val timedOutName = dbState.participants[dbState.lastTurnTimedOutPlayerId]?.displayName
                                ?: dbState.lastTurnTimedOutPlayerId.value
                            Text(
                                text = "زمان نوبت $timedOutName به پایان رسید و نوبت به‌صورت خودکار منتقل شد.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("db_timeout_notice")
                            )
                        }
                    }
                }

                // نوار امتیاز بازیکنان (تا ۶ بازیکن)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("db_score_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dbState.turnOrder.forEach { playerId ->
                        val participant = dbState.participants[playerId]
                        val displayName = participant?.displayName ?: playerId.value
                        val color = playerAccentColor(dbState.turnOrder, playerId)
                        val score = dbState.scores[playerId] ?: 0
                        val isTurn = dbState.currentTurnPlayerId == playerId
                        val isActive = participant?.isActive == true

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isTurn) {
                                color.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isTurn) 2.dp else 1.dp,
                                color = if (isTurn) color else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("db_player_score_${playerId.value}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(
                                            if (isActive) color else color.copy(alpha = 0.4f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortPlayerInitial(displayName),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (playerId == snapshot.localPlayerId) "$displayName (شما)" else displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = "${PersianDigits.format(score)} خانه",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = color
                                    )
                                }
                            }
                        }
                    }
                }

                // صفحه تعاملی نقطه‌وخط
                DotsAndBoxesInteractiveBoard(
                    dbState = dbState,
                    isLocalTurn = isLocalTurn,
                    onClaimEdge = onClaimEdge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DotsAndBoxesInteractiveBoard(
    dbState: DotsAndBoxesMatchState,
    isLocalTurn: Boolean,
    onClaimEdge: (BoardEdge) -> Unit,
    modifier: Modifier = Modifier
) {
    val dotsRows = dbState.config.dotsRows
    val dotsCols = dbState.config.dotsCols
    val surfaceColor = MaterialTheme.colorScheme.surface
    val unclaimedEdgeColor = if (isLocalTurn) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val dotColor = MaterialTheme.colorScheme.onSurface
    val dotInnerColor = MaterialTheme.colorScheme.surface
    val lastEdgeGlowColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.38f)

    ElevatedCard(
        modifier = modifier.aspectRatio(1f),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(containerColor = surfaceColor)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val density = LocalDensity.current
            val boardWidthPx = with(density) { maxWidth.toPx() }
            val boardHeightPx = with(density) { maxHeight.toPx() }
            val boardSidePx = minOf(boardWidthPx, boardHeightPx)
            val edgePaddingPx = with(density) { 20.dp.toPx() }
            val usablePx = (boardSidePx - 2f * edgePaddingPx).coerceAtLeast(1f)
            val stepPx = usablePx / (dotsCols - 1).coerceAtLeast(1)

            fun dotOffset(row: Int, col: Int): Offset = Offset(
                x = edgePaddingPx + col * stepPx,
                y = edgePaddingPx + row * stepPx
            )

            // بوم اصلی (با چسباندن هوشمند لمس به نزدیک‌ترین ضلع خالی)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("db_board_canvas")
                    .pointerInput(dbState, isLocalTurn, stepPx, edgePaddingPx) {
                        detectTapGestures { tap ->
                            if (!isLocalTurn) return@detectTapGestures
                            val nearest = findNearestUnclaimedEdge(
                                tap = tap,
                                dbState = dbState,
                                edgePaddingPx = edgePaddingPx,
                                stepPx = stepPx
                            )
                            if (nearest != null) {
                                onClaimEdge(nearest)
                            }
                        }
                    }
            ) {
                val canvasSide = minOf(size.width, size.height)
                val pad = edgePaddingPx.coerceAtMost(canvasSide * 0.15f)
                val step = ((canvasSide - 2f * pad) / (dotsCols - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                val lineStroke = (step * 0.14f).coerceIn(6f, 14f)
                val unclaimedStroke = (lineStroke * 0.48f).coerceIn(3f, 6f)
                val dotRadius = (step * 0.14f).coerceIn(6.5f, 13f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(step * 0.12f, step * 0.12f), 0f)

                // ۱) پس‌زمینه خانه‌های کامل‌شده
                for (r in 0 until dbState.config.boxRows) {
                    for (c in 0 until dbState.config.boxCols) {
                        val owner = dbState.boxOwners[r][c] ?: continue
                        val color = playerAccentColor(dbState.turnOrder, owner)
                        val inset = lineStroke * 0.55f
                        drawRoundRect(
                            color = color.copy(alpha = 0.22f),
                            topLeft = Offset(pad + c * step + inset, pad + r * step + inset),
                            size = Size((step - 2f * inset).coerceAtLeast(4f), (step - 2f * inset).coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(step * 0.16f, step * 0.16f)
                        )
                    }
                }

                // ۲) خطوط افقی (خالی و پرشده)
                for (r in 0 until dotsRows) {
                    for (c in 0 until dotsCols - 1) {
                        val start = Offset(pad + c * step, pad + r * step)
                        val end = Offset(pad + (c + 1) * step, pad + r * step)
                        val owner = dbState.horizontalEdges[r][c]
                        if (owner == null) {
                            drawLine(
                                color = unclaimedEdgeColor,
                                start = start,
                                end = end,
                                strokeWidth = unclaimedStroke,
                                cap = StrokeCap.Round,
                                pathEffect = dashEffect
                            )
                        } else {
                            val edgeColor = playerAccentColor(dbState.turnOrder, owner)
                            val isLast = dbState.lastClaimedEdge == BoardEdge(EdgeOrientation.HORIZONTAL, r, c)
                            if (isLast) {
                                drawLine(
                                    color = lastEdgeGlowColor,
                                    start = start,
                                    end = end,
                                    strokeWidth = lineStroke * 2.1f,
                                    cap = StrokeCap.Round
                                )
                            }
                            drawLine(
                                color = edgeColor,
                                start = start,
                                end = end,
                                strokeWidth = lineStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // ۳) خطوط عمودی (خالی و پرشده)
                for (r in 0 until dotsRows - 1) {
                    for (c in 0 until dotsCols) {
                        val start = Offset(pad + c * step, pad + r * step)
                        val end = Offset(pad + c * step, pad + (r + 1) * step)
                        val owner = dbState.verticalEdges[r][c]
                        if (owner == null) {
                            drawLine(
                                color = unclaimedEdgeColor,
                                start = start,
                                end = end,
                                strokeWidth = unclaimedStroke,
                                cap = StrokeCap.Round,
                                pathEffect = dashEffect
                            )
                        } else {
                            val edgeColor = playerAccentColor(dbState.turnOrder, owner)
                            val isLast = dbState.lastClaimedEdge == BoardEdge(EdgeOrientation.VERTICAL, r, c)
                            if (isLast) {
                                drawLine(
                                    color = lastEdgeGlowColor,
                                    start = start,
                                    end = end,
                                    strokeWidth = lineStroke * 2.1f,
                                    cap = StrokeCap.Round
                                )
                            }
                            drawLine(
                                color = edgeColor,
                                start = start,
                                end = end,
                                strokeWidth = lineStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // ۴) نقاط اصلی شبکه
                for (r in 0 until dotsRows) {
                    for (c in 0 until dotsCols) {
                        val center = Offset(pad + c * step, pad + r * step)
                        drawCircle(color = dotColor, radius = dotRadius, center = center)
                        drawCircle(color = dotInnerColor, radius = dotRadius * 0.34f, center = center)
                    }
                }
            }

            // برچسب حروف اول بازیکن مالک در مرکز هر خانه کامل‌شده (با فونت فارسی Vazirmatn)
            for (r in 0 until dbState.config.boxRows) {
                for (c in 0 until dbState.config.boxCols) {
                    val owner = dbState.boxOwners[r][c] ?: continue
                    val color = playerAccentColor(dbState.turnOrder, owner)
                    val displayName = dbState.participants[owner]?.displayName ?: owner.value
                    val centerX = edgePaddingPx + (c + 0.5f) * stepPx
                    val centerY = edgePaddingPx + (r + 0.5f) * stepPx
                    val badgeSizePx = (stepPx * 0.62f).coerceAtLeast(18f)
                    val badgeSizeDp = with(density) { badgeSizePx.toDp() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (centerX - badgeSizePx / 2f).roundToInt(),
                                    y = (centerY - badgeSizePx / 2f).roundToInt()
                                )
                            }
                            .size(badgeSizeDp)
                            .testTag("db_box_${r}_${c}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortPlayerInitial(displayName),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (dotsRows >= 7) 10.sp else 13.sp
                            ),
                            color = color,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            // نواحی لمسی و دسترس‌پذیر دقیق برای تک‌تک اضلاع افقی و عمودی
            val longAxisPx = (stepPx * 0.68f).coerceAtLeast(24f)
            val shortAxisPx = (stepPx * 0.42f).coerceIn(22f, with(density) { 44.dp.toPx() })
            val longAxisDp = with(density) { longAxisPx.toDp() }
            val shortAxisDp = with(density) { shortAxisPx.toDp() }

            for (r in 0 until dotsRows) {
                for (c in 0 until dotsCols - 1) {
                    val edge = BoardEdge(EdgeOrientation.HORIZONTAL, r, c)
                    val claimed = dbState.horizontalEdges[r][c] != null
                    val mid = Offset(
                        x = (dotOffset(r, c).x + dotOffset(r, c + 1).x) / 2f,
                        y = dotOffset(r, c).y
                    )
                    val desc = "خط افقی سطر ${PersianDigits.format(r + 1)} ستون ${PersianDigits.format(c + 1)}"
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (mid.x - longAxisPx / 2f).roundToInt(),
                                    y = (mid.y - shortAxisPx / 2f).roundToInt()
                                )
                            }
                            .size(width = longAxisDp, height = shortAxisDp)
                            .semantics { contentDescription = desc }
                            .clickable(
                                enabled = isLocalTurn && !claimed,
                                role = Role.Button,
                                onClickLabel = "انتخاب خط"
                            ) {
                                onClaimEdge(edge)
                            }
                            .testTag("db_edge_h_${r}_${c}")
                    )
                }
            }

            for (r in 0 until dotsRows - 1) {
                for (c in 0 until dotsCols) {
                    val edge = BoardEdge(EdgeOrientation.VERTICAL, r, c)
                    val claimed = dbState.verticalEdges[r][c] != null
                    val mid = Offset(
                        x = dotOffset(r, c).x,
                        y = (dotOffset(r, c).y + dotOffset(r + 1, c).y) / 2f
                    )
                    val desc = "خط عمودی سطر ${PersianDigits.format(r + 1)} ستون ${PersianDigits.format(c + 1)}"
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (mid.x - shortAxisPx / 2f).roundToInt(),
                                    y = (mid.y - longAxisPx / 2f).roundToInt()
                                )
                            }
                            .size(width = shortAxisDp, height = longAxisDp)
                            .semantics { contentDescription = desc }
                            .clickable(
                                enabled = isLocalTurn && !claimed,
                                role = Role.Button,
                                onClickLabel = "انتخاب خط"
                            ) {
                                onClaimEdge(edge)
                            }
                            .testTag("db_edge_v_${r}_${c}")
                    )
                }
            }
        }
    }
}

private fun findNearestUnclaimedEdge(
    tap: Offset,
    dbState: DotsAndBoxesMatchState,
    edgePaddingPx: Float,
    stepPx: Float
): BoardEdge? {
    val maxSnapRadius = (stepPx * 0.44f).coerceAtLeast(24f)
    var bestEdge: BoardEdge? = null
    var bestDist = maxSnapRadius

    for (r in 0 until dbState.config.dotsRows) {
        for (c in 0 until dbState.config.dotsCols - 1) {
            if (dbState.horizontalEdges[r][c] != null) continue
            val midX = edgePaddingPx + (c + 0.5f) * stepPx
            val midY = edgePaddingPx + r * stepPx
            val d = hypot((tap.x - midX).toDouble(), (tap.y - midY).toDouble()).toFloat()
            if (d < bestDist) {
                bestDist = d
                bestEdge = BoardEdge(EdgeOrientation.HORIZONTAL, r, c)
            }
        }
    }
    for (r in 0 until dbState.config.dotsRows - 1) {
        for (c in 0 until dbState.config.dotsCols) {
            if (dbState.verticalEdges[r][c] != null) continue
            val midX = edgePaddingPx + c * stepPx
            val midY = edgePaddingPx + (r + 0.5f) * stepPx
            val d = hypot((tap.x - midX).toDouble(), (tap.y - midY).toDouble()).toFloat()
            if (d < bestDist) {
                bestDist = d
                bestEdge = BoardEdge(EdgeOrientation.VERTICAL, r, c)
            }
        }
    }
    return bestEdge
}

/**
 * صفحه نتایج نهایی بازی «نقطه و خط» با رتبه‌بندی مساوی‌دار (۱، ۱، ۳) و دکمه بازگشت به لابی.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DotsAndBoxesResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    dbState: DotsAndBoxesMatchState,
    onReturnToLobby: () -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winners = dbState.standings.filter { it.rank == 1 }
    val winnerNames = winners.mapNotNull { dbState.participants[it.playerId]?.displayName }
        .joinToString(" و ")

    val finishReasonText = when (dbState.finishReason) {
        DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED ->
            "تمام ${PersianDigits.format(dbState.config.totalBoxes)} خانه صفحه تکمیل شد."
        DotsAndBoxesFinishReason.EARLY_TERMINATION ->
            "مسابقه با رأی‌گیری پایان زودهنگام به اتمام رسید."
        DotsAndBoxesFinishReason.INSUFFICIENT_ACTIVE_PLAYERS ->
            "مسابقه به دلیل کاهش تعداد بازیکنان فعال به پایان رسید."
        null -> "مسابقه به پایان رسید."
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("db_results_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "نتیجه نهایی نقطه و خط",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = finishReasonText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRequestLeaveRoom,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("db_results_leave_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج امن از اتاق",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onReturnToLobby,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .heightIn(min = 54.dp)
                            .testTag("db_return_to_lobby_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "بازگشت به لابی / انتخاب بازی بعدی",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("db_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "winner_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("db_winner_card"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(40.dp)
                            )
                            Column {
                                Text(
                                    text = if (winners.size > 1) "برندگان مشترک مسابقه" else "برنده مسابقه",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = winnerNames.ifBlank { "پایان مسابقه" },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                items(
                    items = dbState.standings,
                    key = { it.playerId.value }
                ) { standing ->
                    val name = dbState.participants[standing.playerId]?.displayName ?: standing.playerId.value
                    val color = playerAccentColor(dbState.turnOrder, standing.playerId)
                    val isWinner = standing.rank == 1
                    val isYou = standing.playerId == snapshot.localPlayerId

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("db_standing_${standing.playerId.value}"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isWinner) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(color, CircleShape)
                                        .border(
                                            width = if (isWinner) 2.dp else 0.dp,
                                            color = if (isWinner) MaterialTheme.colorScheme.tertiary else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = PersianDigits.format(standing.rank),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isYou) "$name (شما)" else name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "رتبه ${PersianDigits.format(standing.rank)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = "${PersianDigits.format(standing.totalScore)} خانه",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = color,
                                modifier = Modifier.testTag("db_standing_score_${standing.playerId.value}")
                            )
                        }
                    }
                }
            }
        }
    }
}
