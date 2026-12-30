package com.example.ui.dotsandboxes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.PlayerMatchStanding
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
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.delay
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
 * صفحه گیم‌پلی تمام‌صفحه و بدون اسکرول «نقطه و خط» روی میز چوب گردو و برنج دوبل
 * با تخته کاغذ کتان-عاجی، پین‌های برنجی گنبدی سه‌بعدی، چیدمان دو-ستونه در لندسکیپ (`844×390dp`)،
 * و چیدمان فشرده بدون بریدگی در پرتره کوچک (`320×470dp`).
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
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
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

    val animSpeed = LocalGameAnimationSpeed.current
    val isMatchFinished = dbState.phase == DotsAndBoxesPhase.MATCH_FINISHED
    var ceremonyBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    LaunchedEffect(boxComboKey, animationsEnabled, animSpeed) {
        if (boxComboKey != null) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
            if (animationsEnabled && !GamePacingConfig.instantForTests) {
                val count = dbState.lastCompletedBoxes.size
                val isChain = count >= 2
                val label = when {
                    count >= 3 -> "زنجیره ${dbBidiIsolate("${PersianDigits.format(count)}×")}!"
                    count == 2 -> "زنجیره ${dbBidiIsolate("۲×")}!"
                    dbState.lastMoveGrantedBonusTurn -> "نوبت اضافه!"
                    else -> "خانه ثبت شد!"
                }
                ceremonyBanner = (if (isChain) R.drawable.ic_dab_combo_spark else R.drawable.ic_dab_box_seal) to label
                delay(animSpeed.scaleDurationMs(if (isChain) 1500 else 1050).toLong())
                ceremonyBanner = null
            } else {
                ceremonyBanner = null
            }
        }
    }
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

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
            val cntFa = dbBidiIsolate(PersianDigits.format(dbState.lastCompletedBoxes.size))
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

    DotsAndBoxesTableShell(
        isVictory = isMatchFinished,
        accentGlowColor = if (isMatchFinished) DotsAndBoxesTablePalette.BrassBright else currentTurnColor,
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("dots_and_boxes_gameplay_screen")
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompact = isLandscape || isCompactPortrait

            ceremonyBanner?.let { (iconRes, bannerLabel) ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DotsAndBoxesTablePalette.ObsidianPlaque.copy(alpha = 0.94f),
                    border = BorderStroke(1.4.dp, DotsAndBoxesTablePalette.BrassBright),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (isCompact) 42.dp else 54.dp)
                        .zIndex(24f)
                        .testTag("db_ceremony_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = bannerLabel,
                            style = dbTightTextStyle(
                                base = MaterialTheme.typography.labelLarge,
                                fontSize = if (isCompact) 11.5.sp else 13.sp,
                                lineHeight = if (isCompact) 14.sp else 16.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = DotsAndBoxesTablePalette.BrassBright,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isLandscape) {
                // چیدمان دو-ستونه بدون اسکرول در حالت افقی (844×390dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // تخته مربعی بزرگ برنجی-کتانی
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val boardSide = minOf(maxWidth, maxHeight, 520.dp)
                        DotsAndBoxesBoardWithEffects(
                            dbState = dbState,
                            isLocalTurn = isLocalTurn,
                            boardSide = boardSide,
                            animationsEnabled = animationsEnabled,
                            onClaimEdge = onClaimWithFeedback
                        )
                    }

                    // نوار کناری تاکتیکی: HUD، پیشرفت، کارت‌های امتیاز، وضعیت و زنجیره
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DotsAndBoxesHudHeader(
                            dbState = dbState,
                            liveRemainingMs = liveRemainingMs,
                            compact = true,
                            showMenu = showMenu,
                            onShowMenuChange = { showMenu = it },
                            onProposeEarlyTermination = onProposeEarlyTermination,
                            onRequestLeaveDialog = { showLeaveDialog = true }
                        )

                        EarlyTerminationVoteBanner(
                            roomState = snapshot.roomState,
                            localPlayerId = localId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote,
                            syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                            syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                        )

                        // شبکه دو ستونه کارت امتیاز بازیکنان (تا ۶ بازیکن بدون اسکرول)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .testTag("db_score_strip"),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            dbState.turnOrder.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    pair.forEach { playerId ->
                                        DotsAndBoxesScoreCard(
                                            snapshot = snapshot,
                                            dbState = dbState,
                                            playerId = playerId,
                                            localId = localId,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        DotsAndBoxesTurnStatusBanner(
                            dbState = dbState,
                            currentTurnColor = currentTurnColor,
                            isLocalTurn = isLocalTurn,
                            liveStatusText = liveStatusText,
                            isEmoteStripOpen = isEmoteStripOpen,
                            onToggleEmoteStrip = { isEmoteStripOpen = !isEmoteStripOpen },
                            compact = true
                        )
                    }
                }
            } else {
                // چیدمان عمودی فشرده بدون اسکرول (پشتیبانی کامل از 320×470dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .align(Alignment.TopCenter)
                        .padding(
                            horizontal = if (isCompactPortrait) 6.dp else 10.dp,
                            vertical = if (isCompactPortrait) 4.dp else 6.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DotsAndBoxesHudHeader(
                        dbState = dbState,
                        liveRemainingMs = liveRemainingMs,
                        compact = isCompactPortrait,
                        showMenu = showMenu,
                        onShowMenuChange = { showMenu = it },
                        onProposeEarlyTermination = onProposeEarlyTermination,
                        onRequestLeaveDialog = { showLeaveDialog = true }
                    )

                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = localId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )

                    // نوار امتیاز بازیکنان (افقی فشرده برای ۲ تا ۶ بازیکن)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("db_score_strip"),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 6.dp, Alignment.CenterHorizontally)
                    ) {
                        dbState.turnOrder.forEach { playerId ->
                            DotsAndBoxesScoreCard(
                                snapshot = snapshot,
                                dbState = dbState,
                                playerId = playerId,
                                localId = localId,
                                compact = isCompactPortrait
                            )
                        }
                    }

                    // تخته مربعی مرکزی متناسب با فضای باقی‌مانده
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val boardSide = minOf(maxWidth, maxHeight, 520.dp)
                        DotsAndBoxesBoardWithEffects(
                            dbState = dbState,
                            isLocalTurn = isLocalTurn,
                            boardSide = boardSide,
                            animationsEnabled = animationsEnabled,
                            onClaimEdge = onClaimWithFeedback
                        )
                    }

                    DotsAndBoxesTurnStatusBanner(
                        dbState = dbState,
                        currentTurnColor = currentTurnColor,
                        isLocalTurn = isLocalTurn,
                        liveStatusText = liveStatusText,
                        isEmoteStripOpen = isEmoteStripOpen,
                        onToggleEmoteStrip = { isEmoteStripOpen = !isEmoteStripOpen },
                        compact = isCompactPortrait
                    )
                }
            }

            RadialBurstEffectOverlay(
                triggerKey = boxComboKey,
                colors = listOf(currentTurnColor, DotsAndBoxesTablePalette.BrassBright, DotsAndBoxesTablePalette.EmeraldAccent)
            )
            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = dbState.turnOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = false,
                topClearance = if (isCompact) 72.dp else 94.dp,
                bottomStripClearance = if (isCompact) 62.dp else 76.dp,
                bottomBubbleClearance = if (isCompact) 68.dp else 82.dp,
                compactViewport = isCompact
            )

            // مودال خروج امن با لایه تیره مستقل (sibling scrim) بدون ادغام Semantics
            if (showLeaveDialog) {
                DotsAndBoxesSiblingModalOverlay(
                    onDismiss = { showLeaveDialog = false },
                    maxWidth = 380.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "خروج از بازی نقطه و خط؟",
                            style = dbTightTextStyle(
                                base = MaterialTheme.typography.titleMedium,
                                fontSize = 17.sp,
                                lineHeight = 22.sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = DotsAndBoxesTablePalette.BrassBright,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "آیا مطمئن هستید می‌خواهید از میز فعلی خارج شوید؟",
                            style = dbTightTextStyle(
                                base = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            ),
                            color = DotsAndBoxesTablePalette.IvoryCream,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    showLeaveDialog = false
                                    onRequestLeaveRoom()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DotsAndBoxesTablePalette.RubyAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("db_leave_confirm_button")
                            ) {
                                Text("بله، خروج", fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { showLeaveDialog = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("db_leave_cancel_button")
                            ) {
                                Text(
                                    text = "ادامه بازی",
                                    color = DotsAndBoxesTablePalette.IvoryCream,
                                    fontWeight = FontWeight.Bold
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
private fun DotsAndBoxesHudHeader(
    dbState: DotsAndBoxesMatchState,
    liveRemainingMs: Long?,
    compact: Boolean,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onRequestLeaveDialog: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DotsAndBoxesTablePalette.ObsidianPlaque,
            border = BorderStroke(1.1.dp, DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.62f)),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 7.dp else 10.dp,
                    vertical = if (compact) 4.dp else 5.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "نقطه و خط",
                        style = dbTightTextStyle(
                            base = MaterialTheme.typography.titleSmall,
                            fontSize = if (compact) 12.sp else 14.sp,
                            lineHeight = if (compact) 14.sp else 17.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = DotsAndBoxesTablePalette.BrassBright,
                        maxLines = 1
                    )
                    Text(
                        text = "صفحه ${dbBidiIsolate("${PersianDigits.format(dbState.config.dotsRows)}×${PersianDigits.format(dbState.config.dotsCols)}")} • ${dbBidiIsolate(PersianDigits.format(dbState.remainingBoxesCount))} مانده",
                        style = dbTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            lineHeight = if (compact) 11.5.sp else 13.sp,
                            tabularNums = true
                        ),
                        color = DotsAndBoxesTablePalette.TextMutedWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("db_remaining_boxes_text")
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = DotsAndBoxesTablePalette.WalnutCardInner,
                    border = BorderStroke(0.9.dp, DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("db_boxes_progress_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 6.dp else 8.dp,
                            vertical = if (compact) 2.5.dp else 3.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridOn,
                            contentDescription = null,
                            modifier = Modifier.size(if (compact) 11.dp else 12.dp),
                            tint = DotsAndBoxesTablePalette.BrassBright
                        )
                        Text(
                            text = dbBidiIsolate("${PersianDigits.format(dbState.claimedBoxesCount)}/${PersianDigits.format(dbState.config.totalBoxes)}"),
                            style = dbTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 10.sp else 11.sp,
                                lineHeight = if (compact) 12.sp else 13.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = DotsAndBoxesTablePalette.IvoryCream,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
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
            Box {
                // دکمه منو بدون محدودیت size تا هدف لمسی استاندارد ۴۸dp حفظ شود
                IconButton(
                    onClick = { onShowMenuChange(true) },
                    modifier = Modifier.testTag("db_menu_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 34.dp else 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DotsAndBoxesTablePalette.ObsidianPlaque)
                            .border(
                                width = 1.dp,
                                color = DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.58f),
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "گزینه‌های مسابقه",
                            tint = DotsAndBoxesTablePalette.IvoryCream,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { onShowMenuChange(false) },
                    containerColor = DotsAndBoxesTablePalette.WalnutCard
                ) {
                    DropdownMenuItem(
                        text = { Text("پیشنهاد پایان زودهنگام بازی", color = DotsAndBoxesTablePalette.IvoryCream) },
                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = DotsAndBoxesTablePalette.BrassBright) },
                        onClick = {
                            onShowMenuChange(false)
                            onProposeEarlyTermination()
                        },
                        modifier = Modifier.testTag("db_propose_early_termination_item")
                    )
                    DropdownMenuItem(
                        text = { Text("خروج امن از اتاق", color = Color(0xFFFCA5A5)) },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                tint = Color(0xFFF87171)
                            )
                        },
                        onClick = {
                            onShowMenuChange(false)
                            onRequestLeaveDialog()
                        },
                        modifier = Modifier.testTag("db_leave_room_item")
                    )
                }
            }
        }
    }
}

@Composable
private fun DotsAndBoxesScoreCard(
    snapshot: LiveSessionUiSnapshot,
    dbState: DotsAndBoxesMatchState,
    playerId: PlayerId,
    localId: PlayerId?,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val participant = dbState.participants[playerId]
    val rawName = participant?.displayName ?: playerId.value
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val color = playerAccentColor(dbState.turnOrder, playerId)
    val score = dbState.scores[playerId] ?: 0
    val isTurn = dbState.currentTurnPlayerId == playerId
    val isActive = participant?.isActive == true
    val isYou = playerId == localId
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animMs = if (animationsEnabled && !GamePacingConfig.instantForTests) 240 else 0

    val chipContainerColor by animateColorAsState(
        targetValue = if (isTurn) {
            lerp(DotsAndBoxesTablePalette.WalnutCard, color, 0.24f)
        } else {
            DotsAndBoxesTablePalette.ObsidianPlaque
        },
        animationSpec = tween(durationMillis = animMs),
        label = "db_chip_bg_${playerId.value}"
    )
    val borderBrush = if (isTurn) {
        Brush.linearGradient(listOf(DotsAndBoxesTablePalette.BrassBright, color, DotsAndBoxesTablePalette.BrassBright))
    } else {
        Brush.linearGradient(
            listOf(
                DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.28f),
                DotsAndBoxesTablePalette.BrassDeep.copy(alpha = 0.22f)
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
        color = chipContainerColor,
        border = BorderStroke(width = if (isTurn) 1.7.dp else 1.dp, brush = borderBrush),
        modifier = modifier
            .activeTurnGlow(isTurn = isTurn && animationsEnabled && !GamePacingConfig.instantForTests, glowColor = color, cornerRadius = 12.dp)
            .testTag("db_player_score_${playerId.value}")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 10.dp,
                vertical = if (compact) 3.5.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            PlayerAvatarBadge(
                avatarToken = snapshot.participantAvatars[playerId]
                    ?: if (isYou) snapshot.localAvatarToken else BotPlayerCatalog.avatarTokenFor(playerId),
                displayName = shortName,
                fallbackSeed = playerId.value,
                size = if (compact) 20.dp else 26.dp,
                isTurn = isTurn
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 6.5.dp else 8.dp)
                            .background(if (isActive) color else Color.Gray, CircleShape)
                    )
                    if (isBot) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = "ربات",
                            tint = DotsAndBoxesTablePalette.TextMutedWarm,
                            modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                        )
                    }
                    Text(
                        text = if (isYou) "شما" else shortName,
                        style = dbTightTextStyle(
                            base = MaterialTheme.typography.labelMedium,
                            fontSize = if (compact) 10.5.sp else 12.sp,
                            lineHeight = if (compact) 12.5.sp else 14.5.sp
                        ),
                        fontWeight = if (isTurn) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isActive) DotsAndBoxesTablePalette.IvoryCream else Color(0xFF9EA9BC)
                    )
                }
                Text(
                    text = "${dbBidiIsolate(PersianDigits.format(score))} خانه",
                    style = dbTightTextStyle(
                        base = MaterialTheme.typography.labelMedium,
                        fontSize = if (compact) 10.sp else 11.5.sp,
                        lineHeight = if (compact) 12.sp else 14.sp,
                        tabularNums = true
                    ),
                    fontWeight = FontWeight.Black,
                    color = lerp(color, DotsAndBoxesTablePalette.IvoryCream, 0.42f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DotsAndBoxesTurnStatusBanner(
    dbState: DotsAndBoxesMatchState,
    currentTurnColor: Color,
    isLocalTurn: Boolean,
    liveStatusText: String,
    isEmoteStripOpen: Boolean,
    onToggleEmoteStrip: () -> Unit,
    compact: Boolean,
) {
    val hasChainBonus = dbState.lastMoveGrantedBonusTurn && dbState.lastCompletedBoxes.isNotEmpty()
    Surface(
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        color = lerp(DotsAndBoxesTablePalette.ObsidianPanel, currentTurnColor, if (isLocalTurn) 0.20f else 0.08f),
        border = BorderStroke(
            width = if (isLocalTurn || hasChainBonus) 1.4.dp else 1.dp,
            brush = if (hasChainBonus) {
                dbBrassBorderBrush()
            } else {
                Brush.linearGradient(
                    listOf(
                        if (isLocalTurn) currentTurnColor else DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.42f),
                        if (isLocalTurn) currentTurnColor else DotsAndBoxesTablePalette.BrassDeep.copy(alpha = 0.35f)
                    )
                )
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = if (compact) 96.dp else 120.dp)
            .testTag("db_turn_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 4.dp else 7.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 8.dp else 10.dp)
                        .background(currentTurnColor, CircleShape)
                        .border(0.8.dp, DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.7f), CircleShape)
                )
                Text(
                    text = liveStatusText,
                    style = dbTightTextStyle(
                        base = MaterialTheme.typography.bodySmall,
                        fontSize = if (compact) 11.sp else 12.5.sp,
                        lineHeight = if (compact) 14.sp else 16.sp
                    ).copy(textDirection = TextDirection.Rtl),
                    fontWeight = FontWeight.Bold,
                    color = DotsAndBoxesTablePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dab_live_status_pill")
                )
                if (dbState.lastTurnTimedOutPlayerId != null) {
                    Text(
                        text = "تایم‌اوت",
                        style = dbTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.testTag("db_timeout_notice")
                    )
                }
                TabletopEmoteTriggerButton(
                    isOpen = isEmoteStripOpen,
                    onToggle = onToggleEmoteStrip,
                    compact = compact
                )
            }

            if (hasChainBonus) {
                val bonusCountFa = dbBidiIsolate("×${PersianDigits.format(dbState.lastCompletedBoxes.size)}")
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("db_bonus_turn_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 3.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_dab_combo_spark),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                        )
                        Text(
                            text = "جایزه! یک خط دیگر بکش • $bonusCountFa زنجیره",
                            style = dbTightTextStyle(
                                base = MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 10.5.sp else 11.5.sp,
                                lineHeight = if (compact) 13.sp else 15.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Black,
                            color = DotsAndBoxesTablePalette.BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DotsAndBoxesBoardWithEffects(
    dbState: DotsAndBoxesMatchState,
    isLocalTurn: Boolean,
    boardSide: androidx.compose.ui.unit.Dp,
    animationsEnabled: Boolean,
    onClaimEdge: (BoardEdge) -> Unit,
) {
    Box(
        modifier = Modifier.size(boardSide),
        contentAlignment = Alignment.Center
    ) {
        DotsAndBoxesInteractiveBoard(
            dbState = dbState,
            isLocalTurn = isLocalTurn,
            onClaimEdge = onClaimEdge,
            modifier = Modifier.fillMaxSize()
        )

        val bonusBoxesCount = dbState.lastCompletedBoxes.size
        val bonusPopupTrigger = if (bonusBoxesCount > 0) {
            "db_bonus_pop:${dbState.turnSequenceNumber}:$bonusBoxesCount"
        } else {
            null
        }
        if (animationsEnabled && !GamePacingConfig.instantForTests && bonusPopupTrigger != null) {
            ImpactBurstEffect(
                trigger = bonusPopupTrigger,
                style = ImpactBurstStyle.STARBURST,
                size = 108.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(9f)
            )
            FloatingDeltaPopup(
                text = "${dbBidiIsolate("+${PersianDigits.format(bonusBoxesCount)}")} نوبت جایزه!",
                trigger = bonusPopupTrigger,
                positive = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .zIndex(10f)
            )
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
    val isDark = LocalJamBaziIsDarkTheme.current
    val onSurfaceColor = if (isDark) DotsAndBoxesTablePalette.InkLight else DotsAndBoxesTablePalette.InkDark
    val unclaimedEdgeColor = if (isLocalTurn) {
        onSurfaceColor.copy(alpha = if (isDark) 0.30f else 0.25f)
    } else {
        onSurfaceColor.copy(alpha = 0.12f)
    }
    val lastEdgeColor = dbState.lastClaimedBy?.let { playerAccentColor(dbState.turnOrder, it) }
        ?: DotsAndBoxesTablePalette.BrassBright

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
                    durationMillis = animSpeed.scaleDurationMs(340),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            lastAnimatedEdgeKey = currentLastEdgeKey
            lastEdgeAnim.snapTo(1f)
        }
    }

    val lastEdgePulseState: State<Float> = if (animationsEnabled && !GamePacingConfig.instantForTests && dbState.lastClaimedEdge != null) {
        val pulseTransition = rememberInfiniteTransition(label = "db_last_edge_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = animSpeed.scaleDurationMs(950), easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "db_last_edge_pulse_alpha"
        )
    } else {
        rememberUpdatedState(0.9f)
    }

    val edgePaddingDp = 16.dp

    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(22.dp),
        color = DotsAndBoxesTablePalette.WalnutCard,
        border = BorderStroke(2.2.dp, dbBrassBorderBrush()),
    ) {
        // فضای مختصات بوم و لمس خطوط همواره چپ‌به‌راست (LTR) است تا کلیک‌ها و برچسب خانه‌ها آینه‌ای نشوند
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                // لایه استاتیک کش‌شده کاغذ کتان-عاجی و خطوط گراف
                DotsAndBoxesBoardStaticBackground(
                    dotsCols = dotsCols,
                    edgePaddingDp = edgePaddingDp,
                    isDark = isDark
                )

                val density = LocalDensity.current
                val boardWidthPx = with(density) { maxWidth.toPx() }
                val boardHeightPx = with(density) { maxHeight.toPx() }
                val boardSidePx = minOf(boardWidthPx, boardHeightPx)
                val edgePaddingPx = with(density) { edgePaddingDp.toPx() }.coerceAtMost(boardSidePx * 0.14f)
                val usablePx = (boardSidePx - 2f * edgePaddingPx).coerceAtLeast(1f)
                val stepPx = (usablePx / (dotsCols - 1).coerceAtLeast(1)).coerceAtLeast(1f)
                val lineStrokePx = (stepPx * 0.14f).coerceIn(6f, 14f)

                fun dotOffset(row: Int, col: Int): Offset = Offset(
                    x = edgePaddingPx + col * stepPx,
                    y = edgePaddingPx + row * stepPx
                )

                // لایه پویا: خانه‌های تصاحب‌شده با الگوی کوررنگی، خطوط لعاب‌دار، و پین‌های برنجی گنبدی سه‌بعدی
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
                    val unclaimedStroke = (lineStroke * 0.44f).coerceIn(2.6f, 5.5f)
                    val dotRadius = (step * 0.145f).coerceIn(5.8f, 12.5f)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(step * 0.11f, step * 0.11f), 0f)

                    // ۱) خانه‌های تکمیل‌شده با رنگ بازیکن، الگوی هندسی کوررنگی و کادر داخلی برجسته
                    for (r in 0 until dbState.config.boxRows) {
                        for (c in 0 until dbState.config.boxCols) {
                            val owner = dbState.boxOwners[r][c] ?: continue
                            val playerIndex = dbState.turnOrder.indexOf(owner).takeIf { it >= 0 } ?: 0
                            val color = DotsAndBoxesPlayerPalette[playerIndex % DotsAndBoxesPlayerPalette.size]
                            val inset = lineStroke * 0.56f
                            val isNewlyClaimed = dbState.lastCompletedBoxes.any { it.row == r && it.col == c }
                            val fillLeft = pad + c * step + inset
                            val fillTop = pad + r * step + inset
                            val fillSize = (step - 2f * inset).coerceAtLeast(4f)
                            drawRoundRect(
                                color = color.copy(
                                    alpha = if (isDark) {
                                        if (isNewlyClaimed) 0.42f else 0.28f
                                    } else {
                                        if (isNewlyClaimed) 0.30f else 0.20f
                                    }
                                ),
                                topLeft = Offset(fillLeft, fillTop),
                                size = Size(fillSize, fillSize),
                                cornerRadius = CornerRadius(step * 0.16f, step * 0.16f)
                            )
                            drawCapturedBoxPattern(
                                playerIndex = playerIndex,
                                left = fillLeft,
                                top = fillTop,
                                boxSize = fillSize,
                                patternColor = color.copy(alpha = if (isDark) 0.28f else 0.22f)
                            )
                            drawRoundRect(
                                color = if (isNewlyClaimed) {
                                    DotsAndBoxesTablePalette.BrassBright.copy(alpha = 0.90f)
                                } else {
                                    color.copy(alpha = 0.48f)
                                },
                                topLeft = Offset(fillLeft, fillTop),
                                size = Size(fillSize, fillSize),
                                cornerRadius = CornerRadius(step * 0.16f, step * 0.16f),
                                style = Stroke(width = if (isNewlyClaimed) 2.2f else 1.2f)
                            )
                        }
                    }

                    // ۲) خطوط افقی (راهنمای خط‌چین یا نوار لعابی برآمده)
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
                                drawBeveledEdgeBar(
                                    start = start,
                                    end = animatedEnd,
                                    edgeColor = edgeColor,
                                    strokeWidth = lineStroke,
                                    isLastEdge = isLast,
                                    lastEdgePulseAlpha = lastEdgePulseState.value
                                )
                            }
                        }
                    }

                    // ۳) خطوط عمودی (راهنمای خط‌چین یا نوار لعابی برآمده)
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
                                drawBeveledEdgeBar(
                                    start = start,
                                    end = animatedEnd,
                                    edgeColor = edgeColor,
                                    strokeWidth = lineStroke,
                                    isLastEdge = isLast,
                                    lastEdgePulseAlpha = lastEdgePulseState.value
                                )
                            }
                        }
                    }

                    // ۴) پین‌های برنجی گنبدی سه‌بعدی در تمام رئوس شبکه
                    val lastEdge = dbState.lastClaimedEdge
                    for (r in 0 until dotsRows) {
                        for (c in 0 until dotsCols) {
                            val center = Offset(pad + c * step, pad + r * step)
                            val isActivePeg = lastEdge != null && (
                                (lastEdge.orientation == EdgeOrientation.HORIZONTAL && r == lastEdge.row && (c == lastEdge.col || c == lastEdge.col + 1)) ||
                                    (lastEdge.orientation == EdgeOrientation.VERTICAL && c == lastEdge.col && (r == lastEdge.row || r == lastEdge.row + 1))
                                )
                            drawBrassDomedPeg(
                                center = center,
                                radius = dotRadius,
                                isActivePeg = isActivePeg,
                                activeColor = lastEdgeColor
                            )
                        }
                    }
                }

                // نمایش نام کامل بازیکن مالک در مرکز هر خانه تکمیل‌شده (سازگار با assertهای قبلی)
                for (r in 0 until dbState.config.boxRows) {
                    for (c in 0 until dbState.config.boxCols) {
                        val owner = dbState.boxOwners[r][c] ?: continue
                        val color = playerAccentColor(dbState.turnOrder, owner)
                        val labelColor = lerp(color, onSurfaceColor, if (isDark) 0.48f else 0.36f)
                        val displayName = (dbState.participants[owner]?.displayName ?: owner.value).trim()
                        val centerX = edgePaddingPx + (c + 0.5f) * stepPx
                        val centerY = edgePaddingPx + (r + 0.5f) * stepPx
                        val boxInteriorPx = (stepPx - lineStrokePx * 1.15f).coerceAtLeast(22f)
                        val boxInteriorDp = with(density) { boxInteriorPx.toDp() }
                        val baseFontSp = when {
                            dotsCols >= 7 -> 8.2f
                            dotsCols == 6 -> 9.6f
                            else -> 11.2f
                        }
                        val lengthScale = when {
                            displayName.length >= 12 -> 0.80f
                            displayName.length >= 8 -> 0.88f
                            else -> 1.0f
                        }
                        val computedFontSize = (baseFontSp * lengthScale).coerceAtLeast(7.5f).sp
                        val boxPopScale = remember(r, c, owner) { Animatable(1f) }
                        LaunchedEffect(owner, animationsEnabled) {
                            if (animationsEnabled && !GamePacingConfig.instantForTests) {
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
                            Image(
                                painter = painterResource(id = R.drawable.ic_dab_box_seal),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                alpha = 0.24f,
                                modifier = Modifier.fillMaxSize(0.76f)
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = displayName,
                                    style = dbTightTextStyle(
                                        base = MaterialTheme.typography.labelMedium,
                                        fontSize = computedFontSize,
                                        lineHeight = (computedFontSize.value * 1.15f).sp
                                    ).copy(textDirection = TextDirection.Rtl),
                                    fontWeight = FontWeight.ExtraBold,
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
 * صفحه نتایج نهایی «نقطه و خط» با کارت قهرمانی چوب گردو و زه برنجی دوبل،
 * چیدمان بدون اسکرول در لندسکیپ (`844×390dp`) و پرتره کوچک (`320×470dp`)
 * و دکمه‌های کنار هم «دست دوباره» و «خروج».
 */
@Composable
fun DotsAndBoxesResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    dbState: DotsAndBoxesMatchState,
    onReturnToLobby: () -> Unit,
    onReplaySoloMatch: () -> Unit = {},
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberTabletopHaptics()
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
            "تمام ${dbBidiIsolate(PersianDigits.format(dbState.config.totalBoxes))} خانه تکمیل شد."
        DotsAndBoxesFinishReason.EARLY_TERMINATION ->
            "پایان زودهنگام با رأی‌گیری."
        DotsAndBoxesFinishReason.INSUFFICIENT_ACTIVE_PLAYERS ->
            "کاهش بازیکنان فعال."
        null -> "مسابقه به پایان رسید."
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    LaunchedEffect(Unit) {
        haptics.accentPulse()
        GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
    }

    DotsAndBoxesTableShell(
        isVictory = true,
        accentGlowColor = DotsAndBoxesTablePalette.BrassBright,
        modifier = modifier
    ) {
        ConfettiCannonOverlay(
            active = animationsEnabled && !GamePacingConfig.instantForTests,
            modifier = Modifier.zIndex(20f)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("db_results_screen")
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompact = isLandscape || isCompactPortrait
            val useTwoColumns = (isLandscape && dbState.standings.size >= 2) ||
                (isCompactPortrait && dbState.standings.size >= 3)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isCompactPortrait) 8.dp else 14.dp,
                        vertical = if (isCompact) 6.dp else 10.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
            ) {
                // نوار بالای فشرده با دکمه خروج ۴۸dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isLandscape) 720.dp else 560.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "نتیجه نهایی نقطه و خط",
                        style = dbTightTextStyle(
                            base = MaterialTheme.typography.titleMedium,
                            fontSize = if (isCompact) 14.sp else 17.sp,
                            lineHeight = if (isCompact) 18.sp else 21.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = DotsAndBoxesTablePalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            haptics.lightTap()
                            onRequestLeaveRoom()
                        },
                        modifier = Modifier.testTag("db_results_leave_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isCompact) 34.dp else 38.dp)
                                .clip(CircleShape)
                                .background(DotsAndBoxesTablePalette.ObsidianPlaque)
                                .border(1.dp, DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.58f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج امن از اتاق",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // کارت قهرمانی چوب گردو و زه برنجی دوبل در مرکز
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = if (isLandscape) 700.dp else 540.dp)
                            .fillMaxWidth()
                            .testTag("db_winner_card"),
                        shape = RoundedCornerShape(if (isCompact) 18.dp else 24.dp),
                        color = DotsAndBoxesTablePalette.WalnutCard,
                        border = BorderStroke(2.dp, dbBrassBorderBrush()),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (isCompact) 10.dp else 16.dp,
                                    vertical = if (isCompact) 10.dp else 16.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 12.dp)
                        ) {
                            if (isLandscape) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DotsAndBoxesTrophyCrest(sizeDp = 42)
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text(
                                            text = winnerNames.ifBlank { "پایان مسابقه" },
                                            style = dbTightTextStyle(
                                                base = MaterialTheme.typography.titleLarge,
                                                fontSize = 18.sp,
                                                lineHeight = 22.sp
                                            ),
                                            fontWeight = FontWeight.Black,
                                            color = DotsAndBoxesTablePalette.BrassBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (winners.size > 1) "برندگان مشترک • $finishReasonText" else "برنده مسابقه • $finishReasonText",
                                            style = dbTightTextStyle(
                                                base = MaterialTheme.typography.labelSmall,
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp
                                            ),
                                            color = DotsAndBoxesTablePalette.TextMutedWarm,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                DotsAndBoxesTrophyCrest(sizeDp = if (isCompactPortrait) 44 else 60)
                                Text(
                                    text = winnerNames.ifBlank { "پایان مسابقه" },
                                    style = dbTightTextStyle(
                                        base = MaterialTheme.typography.headlineSmall,
                                        fontSize = if (isCompactPortrait) 17.sp else 21.sp,
                                        lineHeight = if (isCompactPortrait) 21.sp else 26.sp
                                    ),
                                    fontWeight = FontWeight.Black,
                                    color = DotsAndBoxesTablePalette.BrassBright,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (winners.size > 1) "برندگان مشترک مسابقه • $finishReasonText" else "برنده مسابقه • $finishReasonText",
                                    style = dbTightTextStyle(
                                        base = MaterialTheme.typography.labelSmall,
                                        fontSize = if (isCompactPortrait) 10.5.sp else 12.sp,
                                        lineHeight = if (isCompactPortrait) 13.5.sp else 16.sp
                                    ),
                                    color = DotsAndBoxesTablePalette.TextMutedWarm,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // جدول رده‌بندی نهایی (دو ستونه در لندسکیپ یا صفحه‌های کوچک با بیش از ۲ بازیکن)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                                shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp),
                                color = DotsAndBoxesTablePalette.ObsidianPanel,
                                border = BorderStroke(1.1.dp, DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.48f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(if (isCompact) 7.dp else 12.dp)
                                        .testTag("db_results_list"),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
                                ) {
                                    if (useTwoColumns) {
                                        dbState.standings.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
                                            ) {
                                                pair.forEach { standing ->
                                                    DotsAndBoxesStandingCard(
                                                        standing = standing,
                                                        dbState = dbState,
                                                        localPlayerId = snapshot.localPlayerId,
                                                        compact = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    } else {
                                        dbState.standings.forEach { standing ->
                                            DotsAndBoxesStandingCard(
                                                standing = standing,
                                                dbState = dbState,
                                                localPlayerId = snapshot.localPlayerId,
                                                compact = isCompact,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            // دکمه‌های کنار هم «دست دوباره» و «خروج» همیشه بدون اسکرول قابل مشاهده
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                            ) {
                                if (isSoloAiSession) {
                                    BeveledGameButton(
                                        text = "دست دوباره",
                                        icon = Icons.Filled.Refresh,
                                        onClick = {
                                            haptics.lightTap()
                                            onReplaySoloMatch()
                                        },
                                        topColor = DotsAndBoxesTablePalette.EmeraldAccent,
                                        bottomLipColor = DotsAndBoxesTablePalette.EmeraldDeep,
                                        lipDepth = if (isCompact) 3.dp else 4.dp,
                                        contentPadding = PaddingValues(
                                            horizontal = if (isCompact) 10.dp else 16.dp,
                                            vertical = if (isCompact) 10.dp else 12.dp
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("db_replay_solo_button")
                                    )
                                    BeveledGameButton(
                                        text = "خروج",
                                        icon = Icons.Filled.Home,
                                        onClick = {
                                            haptics.lightTap()
                                            onRequestLeaveRoom()
                                        },
                                        topColor = Color(0xFF4B5563),
                                        bottomLipColor = Color(0xFF1F2937),
                                        lipDepth = if (isCompact) 3.dp else 4.dp,
                                        contentPadding = PaddingValues(
                                            horizontal = if (isCompact) 10.dp else 16.dp,
                                            vertical = if (isCompact) 10.dp else 12.dp
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("db_return_home_button")
                                    )
                                } else {
                                    BeveledGameButton(
                                        text = "دست دوباره",
                                        icon = Icons.Filled.Replay,
                                        onClick = {
                                            haptics.lightTap()
                                            onReturnToLobby()
                                        },
                                        topColor = DotsAndBoxesTablePalette.EmeraldAccent,
                                        bottomLipColor = DotsAndBoxesTablePalette.EmeraldDeep,
                                        lipDepth = if (isCompact) 3.dp else 4.dp,
                                        contentPadding = PaddingValues(
                                            horizontal = if (isCompact) 10.dp else 16.dp,
                                            vertical = if (isCompact) 10.dp else 12.dp
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("db_return_to_lobby_button")
                                    )
                                    BeveledGameButton(
                                        text = "خروج",
                                        icon = Icons.Filled.Home,
                                        onClick = {
                                            haptics.lightTap()
                                            onRequestLeaveRoom()
                                        },
                                        topColor = Color(0xFF4B5563),
                                        bottomLipColor = Color(0xFF1F2937),
                                        lipDepth = if (isCompact) 3.dp else 4.dp,
                                        contentPadding = PaddingValues(
                                            horizontal = if (isCompact) 10.dp else 16.dp,
                                            vertical = if (isCompact) 10.dp else 12.dp
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("db_results_exit_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DotsAndBoxesTrophyCrest(sizeDp: Int) {
    Surface(
        shape = CircleShape,
        color = DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.22f),
        border = BorderStroke(1.8.dp, dbBrassBorderBrush()),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "قهرمان",
                tint = DotsAndBoxesTablePalette.BrassBright,
                modifier = Modifier.size((sizeDp * 0.56f).dp)
            )
        }
    }
}

@Composable
private fun DotsAndBoxesStandingCard(
    standing: PlayerMatchStanding,
    dbState: DotsAndBoxesMatchState,
    localPlayerId: PlayerId?,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val name = dbState.participants[standing.playerId]?.displayName ?: standing.playerId.value
    val color = playerAccentColor(dbState.turnOrder, standing.playerId)
    val isWinner = standing.rank == 1
    val isYou = standing.playerId == localPlayerId
    val medal = when (standing.rank) {
        1 -> "🥇"
        2 -> "🥈"
        3 -> "🥉"
        else -> dbBidiIsolate(PersianDigits.format(standing.rank))
    }

    Surface(
        modifier = modifier.testTag("db_standing_${standing.playerId.value}"),
        shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
        color = if (isWinner) {
            DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.22f)
        } else {
            Color.White.copy(alpha = 0.05f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isWinner) {
                DotsAndBoxesTablePalette.BrassBright
            } else {
                DotsAndBoxesTablePalette.BrassMid.copy(alpha = 0.24f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 7.dp else 12.dp,
                    vertical = if (compact) 6.dp else 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 28.dp else 36.dp)
                    .background(color, CircleShape)
                    .border(
                        width = if (isWinner) 1.8.dp else 0.8.dp,
                        color = if (isWinner) DotsAndBoxesTablePalette.BrassBright else Color.White.copy(alpha = 0.3f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = medal,
                    fontSize = if (compact) 13.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (isYou) "$name (شما)" else name,
                    style = dbTightTextStyle(
                        base = MaterialTheme.typography.titleSmall,
                        fontSize = if (compact) 11.5.sp else 14.sp,
                        lineHeight = if (compact) 14.sp else 17.sp
                    ),
                    fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Medium,
                    color = DotsAndBoxesTablePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "رتبه ${dbBidiIsolate(PersianDigits.format(standing.rank))}",
                    style = dbTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.5.sp else 11.sp,
                        lineHeight = if (compact) 11.5.sp else 13.sp,
                        tabularNums = true
                    ),
                    color = DotsAndBoxesTablePalette.TextMutedWarm,
                    maxLines = 1
                )
            }
            Text(
                text = "${dbBidiIsolate(PersianDigits.format(standing.totalScore))} خانه",
                style = dbTightTextStyle(
                    base = MaterialTheme.typography.titleSmall,
                    fontSize = if (compact) 11.5.sp else 14.sp,
                    lineHeight = if (compact) 14.sp else 17.sp,
                    tabularNums = true
                ),
                fontWeight = FontWeight.Black,
                color = DotsAndBoxesTablePalette.BrassBright,
                maxLines = 1,
                modifier = Modifier.testTag("db_standing_score_${standing.playerId.value}")
            )
        }
    }
}
