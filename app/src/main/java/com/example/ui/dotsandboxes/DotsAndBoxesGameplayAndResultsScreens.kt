package com.example.ui.dotsandboxes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesFinishReason
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.MatchVictoryHeader
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.R
import com.example.ui.theme.SaffronGold
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * پالت رنگ متمایز و خوانا برای حداکثر ۶ بازیکن روی صفحه «نقطه و خط».
 */
private val DotsAndBoxesPlayerPalette: List<Color> = listOf(
    Color(0xFF0E7C7B), // فیروزه‌ای ایرانی
    Color(0xFFD64550), // سرخ اناری
    Color(0xFF2D8A4E), // سبز زمردی
    Color(0xFFF59E0B), // کهربایی طلایی
    Color(0xFF8B5CF6), // بنفش لاجوردی
    Color(0xFF2563EB)  // آبی آسمانی
)

private fun playerAccentColor(turnOrder: List<PlayerId>, playerId: PlayerId): Color {
    val index = turnOrder.indexOf(playerId).takeIf { it >= 0 } ?: 0
    return DotsAndBoxesPlayerPalette[index % DotsAndBoxesPlayerPalette.size]
}

/**
 * صفحه گیم‌پلی تمام‌صفحه و قفل‌شده (بدون اسکرول عمودی) بازی «نقطه و خط» (Dots and Boxes).
 */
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
    var showLeaveDialog by remember { mutableStateOf(false) }
    var isEmoteStripOpen by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()
    val onClaimWithFeedback: (BoardEdge) -> Unit = { edge ->
        haptics.lightTap()
        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
        onClaimEdge(edge)
    }
    BackHandler { showLeaveDialog = true }

    val localId = snapshot.localPlayerId
    val isLocalTurn = dbState.currentTurnPlayerId == localId
    val currentTurnId = dbState.currentTurnPlayerId
    val currentTurnRaw = currentTurnId?.let { id -> dbState.participants[id]?.displayName ?: id.value } ?: "—"
    val (currentTurnShort, _) = if (currentTurnId != null) {
        shortTabletopPlayerName(currentTurnRaw, currentTurnId)
    } else {
        "—" to false
    }
    val currentTurnColor = currentTurnId?.let { id ->
        playerAccentColor(dbState.turnOrder, id)
    } ?: SaffronGold

    val turnTimeLimitMs = dbState.config.turnTimeLimitMs
    val fallbackRemainingMs = turnTimeLimitMs?.let { limitMs ->
        val startedAt = dbState.turnStartedAtLogicalMs
        if (startedAt == null) {
            limitMs
        } else {
            val elapsed = (snapshot.currentMonotonicMs - startedAt).coerceAtLeast(0L)
            (limitMs - elapsed).coerceAtLeast(0L)
        }
    }
    val baseRemainingMs = if (turnTimeLimitMs != null) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.DOTS_AND_BOXES_TURN] ?: fallbackRemainingMs
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "db:${snapshot.roomState.roomId?.value}:${snapshot.roomState.completedMatchCount}:${dbState.turnSequenceNumber}:${dbState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = turnTimeLimitMs != null && dbState.phase == DotsAndBoxesPhase.PLAYING
    )

    val completedBoxCount = remember(dbState.boxOwners) {
        dbState.boxOwners.sumOf { row -> row.count { it != null } }
    }
    val boxComboKey = if (completedBoxCount > 0 && dbState.lastCompletedBoxes.isNotEmpty()) {
        "db_box:${dbState.turnSequenceNumber}:$completedBoxCount"
    } else {
        null
    }

    val isMatchFinished = dbState.phase == DotsAndBoxesPhase.MATCH_FINISHED
    LaunchedEffect(boxComboKey) {
        if (boxComboKey != null) {
            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
        }
    }
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }
    GameTableBackground(
        theme = GameSurfaceTheme.WOOD_BOARD,
        backdropDrawableRes = R.drawable.bg_game_dots_and_boxes,
        backdropScrimAlpha = 0.20f,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            (if (isMatchFinished) SaffronGold else currentTurnColor).copy(alpha = if (isMatchFinished) 0.24f else 0.14f),
                            Color.Transparent
                        ),
                        radius = 900f
                    )
                )
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("dots_and_boxes_gameplay_screen")
        ) {
            val isCompactViewport = maxHeight < 520.dp || maxWidth < 360.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = if (isCompactViewport) 4.dp else 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار HUD فشرده بالا (عنوان، شمارنده خانه‌ها، چت، تایمر و منو)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC0A0F1A),
                        border = BorderStroke(0.9.dp, Color(0x44FFFFFF)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column {
                                Text(
                                    text = "نقطه و خط",
                                    style = if (isCompactViewport) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "صفحه ${PersianDigits.format(dbState.config.dotsRows)}×${PersianDigits.format(dbState.config.dotsCols)} • ${PersianDigits.format(dbState.remainingBoxesCount)} مانده",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFFD6DEEC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("db_remaining_boxes_text")
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0x33FFFFFF),
                                border = BorderStroke(0.8.dp, Color(0x55FFFFFF)),
                                modifier = Modifier.testTag("db_boxes_progress_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = SaffronGold
                                    )
                                    Text(
                                        text = "${PersianDigits.format(dbState.claimedBoxesCount)}/${PersianDigits.format(dbState.config.totalBoxes)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LocalInGameUtilityHudActions.current?.invoke()
                        LocalSessionChatAction.current?.invoke()
                        if (liveRemainingMs != null) {
                            CompactGamePhaseTimerPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = 3,
                                unitSuffix = "ث",
                                testTag = "db_turn_timer_chip"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xCC0A0F1A),
                            border = BorderStroke(0.8.dp, Color(0x44FFFFFF))
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier
                                        .size(if (isCompactViewport) 38.dp else 44.dp)
                                        .testTag("db_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "گزینه‌های مسابقه",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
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
                                            showLeaveDialog = true
                                        },
                                        modifier = Modifier.testTag("db_leave_room_item")
                                    )
                                }
                            }
                        }
                    }
                }

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = localId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                )

                // ۲. نوار امتیاز رنگ‌بندی‌شده بازیکنان در بالای تخته
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("db_score_strip"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    dbState.turnOrder.forEach { playerId ->
                        val participant = dbState.participants[playerId]
                        val rawName = participant?.displayName ?: playerId.value
                        val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
                        val color = playerAccentColor(dbState.turnOrder, playerId)
                        val score = dbState.scores[playerId] ?: 0
                        val isTurn = dbState.currentTurnPlayerId == playerId
                        val isActive = participant?.isActive == true
                        val isYou = playerId == localId

                        val chipContainerColor by animateColorAsState(
                            targetValue = if (isTurn) {
                                lerp(Color(0xE00A0F1A), color, 0.28f)
                            } else {
                                Color(0xC20A0F1A)
                            },
                            animationSpec = tween(durationMillis = 260),
                            label = "db_chip_bg_${playerId.value}"
                        )
                        val chipBorderColor by animateColorAsState(
                            targetValue = if (isTurn) color else Color(0x4DFFFFFF),
                            animationSpec = tween(durationMillis = 260),
                            label = "db_chip_border_${playerId.value}"
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipContainerColor,
                            border = BorderStroke(
                                width = if (isTurn) 1.8.dp else 0.9.dp,
                                color = chipBorderColor
                            ),
                            modifier = Modifier
                                .activeTurnGlow(isTurn = isTurn, glowColor = color, cornerRadius = 12.dp)
                                .testTag("db_player_score_${playerId.value}")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (isCompactViewport) 8.dp else 10.dp,
                                    vertical = if (isCompactViewport) 4.dp else 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayerAvatarBadge(
                                    avatarToken = snapshot.participantAvatars[playerId]
                                        ?: if (isYou) snapshot.localAvatarToken else BotPlayerCatalog.avatarTokenFor(playerId),
                                    displayName = shortName,
                                    fallbackSeed = playerId.value,
                                    size = if (isCompactViewport) 22.dp else 26.dp,
                                    isTurn = isTurn
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(if (isActive) color else Color.Gray, CircleShape)
                                        )
                                        if (isBot) {
                                            Icon(
                                                imageVector = Icons.Filled.SmartToy,
                                                contentDescription = null,
                                                tint = Color(0xFFDCE4F2),
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isYou) "شما" else shortName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isActive) Color.White else Color(0xFF9EA9BC)
                                        )
                                    }
                                    Text(
                                        text = "${PersianDigits.format(score)} خانه",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = if (isCompactViewport) 11.sp else 12.sp
                                        ),
                                        color = lerp(color, Color.White, 0.35f)
                                    )
                                }
                            }
                        }
                    }
                }

                // ۳. فضای میانی منعطف با تخته مربعی کاملاً متناسب با عرض و ارتفاع صفحه
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val boardSide = minOf(maxWidth, maxHeight, 520.dp)
                    DotsAndBoxesInteractiveBoard(
                        dbState = dbState,
                        isLocalTurn = isLocalTurn,
                        onClaimEdge = onClaimWithFeedback,
                        modifier = Modifier.size(boardSide)
                    )

                    // نشانگر شناور +۱ / +۲ هنگام تصاحب مربع و دریافت نوبت جایزه
                    val bonusBoxesCount = dbState.lastCompletedBoxes.size
                    val bonusPopupTrigger = if (bonusBoxesCount > 0) {
                        "db_bonus_pop:${dbState.turnSequenceNumber}:$bonusBoxesCount"
                    } else null
                    val animationsEnabled = LocalTabletopAnimationsEnabled.current
                    if (animationsEnabled && bonusPopupTrigger != null) {
                        ImpactBurstEffect(
                            trigger = bonusPopupTrigger,
                            style = ImpactBurstStyle.STARBURST,
                            size = 110.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .zIndex(9f)
                        )
                        FloatingDeltaPopup(
                            text = "\u2066+${PersianDigits.format(bonusBoxesCount)}\u2069 نوبت جایزه!",
                            trigger = bonusPopupTrigger,
                            positive = true,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                                .zIndex(10f)
                        )
                    }
                }

                // ۴. کپسول زنده گزارش وضعیت حرکت‌ها و نوبت در پایین صفحه
                val lastClaimedId = dbState.lastClaimedBy
                val lastClaimedShort = lastClaimedId?.let { pid ->
                    val raw = dbState.participants[pid]?.displayName ?: pid.value
                    shortTabletopPlayerName(raw, pid).first
                }
                val liveStatusText = when {
                    dbState.lastTurnTimedOutPlayerId != null -> {
                        val timedOutRaw = dbState.participants[dbState.lastTurnTimedOutPlayerId]?.displayName
                            ?: dbState.lastTurnTimedOutPlayerId.value
                        val timedOutShort = shortTabletopPlayerName(timedOutRaw, dbState.lastTurnTimedOutPlayerId).first
                        "زمان نوبت $timedOutShort تمام شد • نوبت منتقل گردید"
                    }
                    dbState.lastCompletedBoxes.isNotEmpty() && lastClaimedId != null -> {
                        val cntFa = PersianDigits.format(dbState.lastCompletedBoxes.size)
                        if (lastClaimedId == localId) {
                            if (dbState.lastMoveGrantedBonusTurn) {
                                "شما $cntFa مربع گرفتید — نوبت دوباره شماست!"
                            } else {
                                "شما $cntFa مربع گرفتید!"
                            }
                        } else {
                            if (dbState.lastMoveGrantedBonusTurn) {
                                "$lastClaimedShort $cntFa مربع تصاحب کرد و دوباره نوبتش است!"
                            } else {
                                "$lastClaimedShort $cntFa مربع تصاحب کرد!"
                            }
                        }
                    }
                    lastClaimedId != null -> {
                        when {
                            isLocalTurn && lastClaimedId != localId -> "$lastClaimedShort یک خط کشید • نوبت شماست!"
                            lastClaimedId == localId -> "شما یک خط کشیدید • نوبت $currentTurnShort"
                            else -> "$lastClaimedShort یک خط کشید • نوبت $currentTurnShort"
                        }
                    }
                    isLocalTurn -> "نوبت شماست — خط بین دو نقطه را لمس کنید"
                    else -> "نوبت $currentTurnShort — در انتظار حرکت..."
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = lerp(Color(0xDA0A0F1A), currentTurnColor, if (isLocalTurn) 0.22f else 0.08f),
                    border = BorderStroke(
                        width = if (isLocalTurn) 1.4.dp else 0.9.dp,
                        color = if (isLocalTurn) currentTurnColor else Color(0x44FFFFFF)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_turn_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isCompactViewport) 6.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(currentTurnColor, CircleShape)
                            )
                            Text(
                                text = liveStatusText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    textDirection = TextDirection.Rtl
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dab_live_status_pill")
                            )
                            if (dbState.lastTurnTimedOutPlayerId != null) {
                                Text(
                                    text = "تایم‌اوت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFF8A80),
                                    modifier = Modifier.testTag("db_timeout_notice")
                                )
                            }
                            TabletopEmoteTriggerButton(
                                isOpen = isEmoteStripOpen,
                                onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                                compact = isCompactViewport
                            )
                        }

                        if (dbState.lastMoveGrantedBonusTurn && dbState.lastCompletedBoxes.isNotEmpty()) {
                            val bonusCountFa = PersianDigits.format(dbState.lastCompletedBoxes.size)
                            GameMomentBanner(
                                titleFa = "جایزه +$bonusCountFa مربع و تکرار نوبت!",
                                subtitleFa = null,
                                icon = Icons.Filled.AutoAwesome,
                                accentColor = SaffronGold,
                                modifier = Modifier.testTag("db_bonus_turn_badge")
                            )
                        }
                    }
                }
            }

            RadialBurstEffectOverlay(
                triggerKey = boxComboKey,
                colors = listOf(currentTurnColor, Color(0xFFFFCA3A), Color(0xFF10B981))
            )
            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = dbState.turnOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = false,
                topClearance = if (isCompactViewport) 88.dp else 98.dp,
                bottomStripClearance = if (isCompactViewport) 68.dp else 78.dp,
                bottomBubbleClearance = if (isCompactViewport) 72.dp else 82.dp,
                compactViewport = isCompactViewport
            )
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("خروج از بازی نقطه و خط؟") },
            text = { Text("آیا مطمئن هستید می‌خواهید از میز فعلی خارج شوید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        onRequestLeaveRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("بله، خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("ادامه بازی")
                }
            }
        )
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
    val isDark = isSystemInDarkTheme()
    val boardSurfaceColor = if (isDark) Color(0xEC111827) else Color(0xF5FBF8F1)
    val onSurfaceColor = if (isDark) Color(0xFFF3F6FC) else Color(0xFF17202A)
    val unclaimedEdgeColor = if (isLocalTurn) {
        onSurfaceColor.copy(alpha = 0.28f)
    } else {
        onSurfaceColor.copy(alpha = 0.14f)
    }
    val dotColor = onSurfaceColor
    val dotInnerColor = boardSurfaceColor
    val lastEdgeColor = dbState.lastClaimedBy?.let { playerAccentColor(dbState.turnOrder, it) } ?: SaffronGold
    val lastEdgeGlowColor = lastEdgeColor.copy(alpha = 0.36f)

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val lastEdgeAnim = remember { Animatable(1f) }
    var lastAnimatedEdgeKey by remember { mutableStateOf<String?>(null) }
    val currentLastEdgeKey = dbState.lastClaimedEdge?.let { "${it.orientation}:${it.row}:${it.col}" }
    LaunchedEffect(currentLastEdgeKey, animationsEnabled, animSpeed) {
        if (animationsEnabled && !GamePacingConfig.instantForTests && currentLastEdgeKey != null && currentLastEdgeKey != lastAnimatedEdgeKey) {
            lastAnimatedEdgeKey = currentLastEdgeKey
            lastEdgeAnim.snapTo(0f)
            lastEdgeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = animSpeed.scaleDurationMs(380),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            lastAnimatedEdgeKey = currentLastEdgeKey
            lastEdgeAnim.snapTo(1f)
        }
    }

    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(24.dp),
        color = boardSurfaceColor,
        border = BorderStroke(2.dp, Color(0x99E0B366)),
        shadowElevation = 10.dp
    ) {
        // فضای مختصات بوم و لمس خطوط همواره چپ‌به‌راست (LTR) است تا کلیک‌ها و برچسب خانه‌ها آینه‌ای نشوند
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                val density = LocalDensity.current
                val boardWidthPx = with(density) { maxWidth.toPx() }
                val boardHeightPx = with(density) { maxHeight.toPx() }
                val boardSidePx = minOf(boardWidthPx, boardHeightPx)
                val edgePaddingPx = with(density) { 18.dp.toPx() }.coerceAtMost(boardSidePx * 0.14f)
                val usablePx = (boardSidePx - 2f * edgePaddingPx).coerceAtLeast(1f)
                val stepPx = (usablePx / (dotsCols - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                val lineStrokePx = (stepPx * 0.14f).coerceIn(6f, 14f)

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
                    val pad = edgePaddingPx.coerceAtMost(canvasSide * 0.14f)
                    val step = ((canvasSide - 2f * pad) / (dotsCols - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                    val lineStroke = (step * 0.14f).coerceIn(6f, 14f)
                    val unclaimedStroke = (lineStroke * 0.45f).coerceIn(3f, 6f)
                    val dotRadius = (step * 0.14f).coerceIn(6f, 12.5f)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(step * 0.12f, step * 0.12f), 0f)

                    // ۰) بافت ملایم کاغذ شطرنجی میز گراف
                    val fineStep = (step / 4f).coerceAtLeast(8f)
                    val fineColor = onSurfaceColor.copy(alpha = if (isDark) 0.05f else 0.055f)
                    var gx = pad
                    while (gx <= canvasSide - pad + 1f) {
                        drawLine(fineColor, Offset(gx, pad), Offset(gx, canvasSide - pad), strokeWidth = 0.7f)
                        gx += fineStep
                    }
                    var gy = pad
                    while (gy <= canvasSide - pad + 1f) {
                        drawLine(fineColor, Offset(pad, gy), Offset(canvasSide - pad, gy), strokeWidth = 0.7f)
                        gy += fineStep
                    }

                    // ۱) پس‌زمینه خانه‌های کامل‌شده با درخشش گوشه
                    for (r in 0 until dbState.config.boxRows) {
                        for (c in 0 until dbState.config.boxCols) {
                            val owner = dbState.boxOwners[r][c] ?: continue
                            val color = playerAccentColor(dbState.turnOrder, owner)
                            val inset = lineStroke * 0.55f
                            val isNewlyClaimed = dbState.lastCompletedBoxes.any { it.row == r && it.col == c }
                            val fillSize = (step - 2f * inset).coerceAtLeast(4f)
                            drawRoundRect(
                                color = color.copy(alpha = if (isDark) (if (isNewlyClaimed) 0.42f else 0.30f) else (if (isNewlyClaimed) 0.32f else 0.22f)),
                                topLeft = Offset(pad + c * step + inset, pad + r * step + inset),
                                size = Size(fillSize, fillSize),
                                cornerRadius = CornerRadius(step * 0.16f, step * 0.16f)
                            )
                            drawRoundRect(
                                color = color.copy(alpha = if (isNewlyClaimed) 0.85f else 0.42f),
                                topLeft = Offset(pad + c * step + inset, pad + r * step + inset),
                                size = Size(fillSize, fillSize),
                                cornerRadius = CornerRadius(step * 0.16f, step * 0.16f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (isNewlyClaimed) 2.2f else 1.2f)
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
                                val drawProg = if (isLast) lastEdgeAnim.value else 1f
                                val animatedEnd = Offset(
                                    x = start.x + (end.x - start.x) * drawProg,
                                    y = start.y + (end.y - start.y) * drawProg
                                )
                                if (isLast) {
                                    drawLine(
                                        color = lastEdgeGlowColor,
                                        start = start,
                                        end = animatedEnd,
                                        strokeWidth = lineStroke * 2.25f,
                                        cap = StrokeCap.Round
                                    )
                                }
                                drawLine(
                                    color = edgeColor,
                                    start = start,
                                    end = animatedEnd,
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
                                val drawProg = if (isLast) lastEdgeAnim.value else 1f
                                val animatedEnd = Offset(
                                    x = start.x + (end.x - start.x) * drawProg,
                                    y = start.y + (end.y - start.y) * drawProg
                                )
                                if (isLast) {
                                    drawLine(
                                        color = lastEdgeGlowColor,
                                        start = start,
                                        end = animatedEnd,
                                        strokeWidth = lineStroke * 2.25f,
                                        cap = StrokeCap.Round
                                    )
                                }
                                drawLine(
                                    color = edgeColor,
                                    start = start,
                                    end = animatedEnd,
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // ۴) پین‌های درخشان چوبی/نئونی نقاط اصلی شبکه
                    val lastEdge = dbState.lastClaimedEdge
                    for (r in 0 until dotsRows) {
                        for (c in 0 until dotsCols) {
                            val center = Offset(pad + c * step, pad + r * step)
                            val isActivePeg = lastEdge != null && (
                                (lastEdge.orientation == EdgeOrientation.HORIZONTAL && r == lastEdge.row && (c == lastEdge.col || c == lastEdge.col + 1)) ||
                                    (lastEdge.orientation == EdgeOrientation.VERTICAL && c == lastEdge.col && (r == lastEdge.row || r == lastEdge.row + 1))
                                )
                            // هاله نئونی دور پین
                            drawCircle(
                                color = (if (isActivePeg) lastEdgeColor else SaffronGold).copy(alpha = if (isActivePeg) 0.38f else 0.16f),
                                radius = dotRadius * (if (isActivePeg) 1.75f else 1.38f),
                                center = center
                            )
                            // حلقه بیرونی تیره/چوبی
                            drawCircle(
                                color = if (isActivePeg) lastEdgeColor else dotColor,
                                radius = dotRadius,
                                center = center
                            )
                            // هسته داخلی براق
                            drawCircle(
                                color = if (isActivePeg) Color(0xFFFFF8E8) else dotInnerColor,
                                radius = dotRadius * 0.38f,
                                center = center
                            )
                        }
                    }
                }

                // نمایش نام کامل بازیکن مالک در مرکز هر خانه کامل‌شده با انیمیشن پاپ
                for (r in 0 until dbState.config.boxRows) {
                    for (c in 0 until dbState.config.boxCols) {
                        val owner = dbState.boxOwners[r][c] ?: continue
                        val color = playerAccentColor(dbState.turnOrder, owner)
                        val labelColor = lerp(color, onSurfaceColor, if (isDark) 0.45f else 0.32f)
                        val displayName = (dbState.participants[owner]?.displayName ?: owner.value).trim()
                        val centerX = edgePaddingPx + (c + 0.5f) * stepPx
                        val centerY = edgePaddingPx + (r + 0.5f) * stepPx
                        val boxInteriorPx = (stepPx - lineStrokePx * 1.15f).coerceAtLeast(22f)
                        val boxInteriorDp = with(density) { boxInteriorPx.toDp() }
                        val baseFontSp = when {
                            dotsCols >= 7 -> 8.5f
                            dotsCols == 6 -> 10f
                            else -> 11.5f
                        }
                        val lengthScale = when {
                            displayName.length >= 12 -> 0.80f
                            displayName.length >= 8 -> 0.88f
                            else -> 1.0f
                        }
                        val computedFontSize = (baseFontSp * lengthScale).coerceAtLeast(7.5f).sp
                        val boxPopScale = remember(r, c, owner) { Animatable(1f) }
                        LaunchedEffect(owner, animationsEnabled) {
                            if (animationsEnabled) {
                                boxPopScale.snapTo(0.45f)
                                boxPopScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            } else {
                                boxPopScale.snapTo(1f)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (centerX - boxInteriorPx / 2f).roundToInt(),
                                        y = (centerY - boxInteriorPx / 2f).roundToInt()
                                    )
                                }
                                .size(boxInteriorDp)
                                .graphicsLayer {
                                    scaleX = boxPopScale.value
                                    scaleY = boxPopScale.value
                                }
                                .padding(horizontal = 2.dp, vertical = 1.dp)
                                .testTag("db_box_${r}_${c}"),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = computedFontSize,
                                        lineHeight = (computedFontSize.value * 1.15f).sp,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    color = labelColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // نواحی لمسی گسترده و دسترس‌پذیر برای تک‌تک اضلاع افقی و عمودی
                val longAxisPx = (stepPx * 0.72f).coerceAtLeast(24f)
                val shortAxisPx = (stepPx * 0.46f).coerceIn(24f, with(density) { 46.dp.toPx() })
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
}

private fun findNearestUnclaimedEdge(
    tap: Offset,
    dbState: DotsAndBoxesMatchState,
    edgePaddingPx: Float,
    stepPx: Float
): BoardEdge? {
    val maxSnapRadius = (stepPx * 0.48f).coerceAtLeast(26f)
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
 * صفحه نتایج نهایی بازی «نقطه و خط» با کنتراست بالا و جریان اختصاصی بازی مجدد تک‌نفره.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DotsAndBoxesResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    dbState: DotsAndBoxesMatchState,
    onReturnToLobby: () -> Unit,
    onReplaySoloMatch: () -> Unit = {},
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winners = dbState.standings.filter { it.rank == 1 }
    val winnerNames = winners.joinToString(" و ") { standing ->
        val pid = standing.playerId
        val raw = dbState.participants[pid]?.displayName ?: pid.value
        shortTabletopPlayerName(raw, pid).first
    }

    val isSoloAiSession = snapshot.roomState.participants.values.any {
        it.playerId != snapshot.localPlayerId && BotPlayerCatalog.isBotPlayerId(it.playerId)
    } && snapshot.roomState.participants.values.count { !BotPlayerCatalog.isBotPlayerId(it.playerId) } <= 1

    val finishReasonText = when (dbState.finishReason) {
        DotsAndBoxesFinishReason.ALL_BOXES_CLAIMED ->
            "تمام ${PersianDigits.format(dbState.config.totalBoxes)} خانه صفحه تکمیل شد."
        DotsAndBoxesFinishReason.EARLY_TERMINATION ->
            "مسابقه با رأی‌گیری پایان زودهنگام به اتمام رسید."
        DotsAndBoxesFinishReason.INSUFFICIENT_ACTIVE_PLAYERS ->
            "مسابقه به دلیل کاهش تعداد بازیکنان فعال به پایان رسید."
        null -> "مسابقه به پایان رسید."
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    LaunchedEffect(Unit) {
        GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
    }

    GameTableBackground(
        theme = GameSurfaceTheme.WOOD_BOARD,
        backdropDrawableRes = R.drawable.bg_game_dots_and_boxes,
        backdropScrimAlpha = 0.20f,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(SaffronGold.copy(alpha = 0.28f), Color.Transparent),
                        radius = 950f
                    )
                )
        )
        ConfettiCannonOverlay(
            active = animationsEnabled && !GamePacingConfig.instantForTests,
            modifier = Modifier.zIndex(20f)
        )
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("db_results_screen"),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    title = {
                        Column {
                            Text(
                                text = "نتیجه نهایی نقطه و خط",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = finishReasonText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE3D5BC)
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
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSoloAiSession) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onReplaySoloMatch,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("db_replay_solo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازی مجدد")
                                }
                                OutlinedButton(
                                    onClick = onRequestLeaveRoom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("db_return_home_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازگشت به خانه")
                                }
                            }
                        } else {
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
                                    text = "بازگشت به لابی اتاق",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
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
                        MatchVictoryHeader(
                            titleFa = winnerNames.ifBlank { "پایان مسابقه" },
                            subtitleFa = if (winners.size > 1) "برندگان مشترک مسابقه • $finishReasonText" else "برنده مسابقه • $finishReasonText",
                            accentColor = SaffronGold,
                            icon = Icons.Filled.EmojiEvents,
                            modifier = Modifier.testTag("db_winner_card")
                        )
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
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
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
                                                color = if (isWinner) SaffronGold else Color.Transparent,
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
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium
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
}
