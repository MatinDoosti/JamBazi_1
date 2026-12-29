package com.example.ui.mensch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschMoveEvent
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.MenschRules
import com.example.game.mensch.PawnPosition
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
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
import com.example.ui.motion.TileImpactRipple
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * مختصات شبکه ۱۱×۱۱ برای ۴۰ خانه مسیر بیرونی منچ (ساعتگرد از خانه شروع قرمز ۰).
 */
private val MENSCH_TRACK_COORDS: List<Pair<Float, Float>> = listOf(
    0.5f to 4.5f, 1.5f to 4.5f, 2.5f to 4.5f, 3.5f to 4.5f, 4.5f to 4.5f, // 0..4 (Red Entry = 0)
    4.5f to 3.5f, 4.5f to 2.5f, 4.5f to 1.5f, 4.5f to 0.5f, 5.5f to 0.5f, // 5..9
    6.5f to 0.5f, 6.5f to 1.5f, 6.5f to 2.5f, 6.5f to 3.5f, 6.5f to 4.5f, // 10..14 (Blue Entry = 10)
    7.5f to 4.5f, 8.5f to 4.5f, 9.5f to 4.5f, 10.5f to 4.5f, 10.5f to 5.5f, // 15..19
    10.5f to 6.5f, 9.5f to 6.5f, 8.5f to 6.5f, 7.5f to 6.5f, 6.5f to 6.5f, // 20..24 (Green Entry = 20)
    6.5f to 7.5f, 6.5f to 8.5f, 6.5f to 9.5f, 6.5f to 10.5f, 5.5f to 10.5f, // 25..29
    4.5f to 10.5f, 4.5f to 9.5f, 4.5f to 8.5f, 4.5f to 7.5f, 4.5f to 6.5f, // 30..34 (Yellow Entry = 30)
    3.5f to 6.5f, 2.5f to 6.5f, 1.5f to 6.5f, 0.5f to 6.5f, 0.5f to 5.5f  // 35..39
)

private val HOME_YARD_SLOTS: Map<MenschColor, List<Pair<Float, Float>>> = mapOf(
    MenschColor.RED to listOf(1.15f to 1.15f, 2.85f to 1.15f, 1.15f to 2.85f, 2.85f to 2.85f),
    MenschColor.BLUE to listOf(8.15f to 1.15f, 9.85f to 1.15f, 8.15f to 2.85f, 9.85f to 2.85f),
    MenschColor.GREEN to listOf(8.15f to 8.15f, 9.85f to 8.15f, 8.15f to 9.85f, 9.85f to 9.85f),
    MenschColor.YELLOW to listOf(1.15f to 8.15f, 2.85f to 8.15f, 1.15f to 9.85f, 2.85f to 9.85f)
)

private val FINISH_LANE_COORDS: Map<MenschColor, List<Pair<Float, Float>>> = mapOf(
    MenschColor.RED to listOf(1.5f to 5.5f, 2.5f to 5.5f, 3.5f to 5.5f, 4.5f to 5.5f),
    MenschColor.BLUE to listOf(5.5f to 1.5f, 5.5f to 2.5f, 5.5f to 3.5f, 5.5f to 4.5f),
    MenschColor.GREEN to listOf(9.5f to 5.5f, 8.5f to 5.5f, 7.5f to 5.5f, 6.5f to 5.5f),
    MenschColor.YELLOW to listOf(5.5f to 9.5f, 5.5f to 8.5f, 5.5f to 7.5f, 5.5f to 6.5f)
)

private fun gridCoordForPosition(
    color: MenschColor,
    pawnIndex: Int,
    pos: PawnPosition
): Pair<Float, Float> = when (pos) {
    PawnPosition.HomeBase -> HOME_YARD_SLOTS.getValue(color)[pawnIndex.coerceIn(0, 3)]
    is PawnPosition.Track -> {
        val globalIdx = MenschRules.globalTrackIndex(color.entryTrackIndex, pos.stepsFromEntry)
        MENSCH_TRACK_COORDS[globalIdx]
    }
    is PawnPosition.FinishLane -> FINISH_LANE_COORDS.getValue(color)[pos.slot.coerceIn(0, 3)]
}

private fun buildStepCoordinatesPath(
    color: MenschColor,
    pawnIndex: Int,
    fromPos: PawnPosition,
    toPos: PawnPosition
): List<Pair<Float, Float>> {
    val coords = mutableListOf<Pair<Float, Float>>()
    coords += gridCoordForPosition(color, pawnIndex, fromPos)
    when (fromPos) {
        PawnPosition.HomeBase -> coords += gridCoordForPosition(color, pawnIndex, toPos)
        is PawnPosition.Track -> {
            val endSteps = when (toPos) {
                is PawnPosition.Track -> toPos.stepsFromEntry
                is PawnPosition.FinishLane -> MenschConstants.TRACK_SIZE + toPos.slot
                PawnPosition.HomeBase -> fromPos.stepsFromEntry
            }
            for (s in (fromPos.stepsFromEntry + 1)..endSteps) {
                val intermediate = if (s < MenschConstants.TRACK_SIZE) {
                    PawnPosition.Track(s)
                } else {
                    PawnPosition.FinishLane(s - MenschConstants.TRACK_SIZE)
                }
                coords += gridCoordForPosition(color, pawnIndex, intermediate)
            }
        }
        is PawnPosition.FinishLane -> {
            if (toPos is PawnPosition.FinishLane) {
                for (slot in (fromPos.slot + 1)..toPos.slot) {
                    coords += gridCoordForPosition(color, pawnIndex, PawnPosition.FinishLane(slot))
                }
            } else {
                coords += gridCoordForPosition(color, pawnIndex, toPos)
            }
        }
    }
    return coords
}

/**
 * صفحه گیم‌پلی رومیزی چوب گردو و لاکی «منچ» (Phase 73) — تمام‌صفحه، تطبیق‌پذیر و بدون اسکرول در Portrait و Landscape.
 */
@Composable
fun MenschGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    menschState: MenschMatchState,
    onRollDice: () -> Unit,
    onMovePawn: (Int) -> Unit,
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
    val animationSpeed = LocalGameAnimationSpeed.current
    val currentSpeed by rememberUpdatedState(animationSpeed)
    val currentAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val currentColorMap by rememberUpdatedState(menschState.colorByPlayer)

    BackHandler { showLeaveDialog = true }

    val localId = snapshot.localPlayerId
    val isLocalTurn = menschState.currentTurnPlayerId == localId
    val canLocalRoll = isLocalTurn && menschState.phase == MenschPhase.AWAITING_ROLL
    val canLocalMove = isLocalTurn && menschState.phase == MenschPhase.AWAITING_MOVE

    val playerByColor = remember(menschState.colorByPlayer) {
        menschState.colorByPlayer.entries.associate { (pid, color) -> color to pid }
    }

    val turnTimeLimitMs = menschState.config.turnTimeLimitMs
    val fallbackRemainingMs = turnTimeLimitMs?.let { limitMs ->
        val startedAt = menschState.turnStartedAtLogicalMs
        if (startedAt == null) limitMs
        else (limitMs - (snapshot.currentMonotonicMs - startedAt).coerceAtLeast(0L)).coerceAtLeast(0L)
    }
    val baseRemainingMs = if (turnTimeLimitMs != null) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MENSCH_TURN] ?: fallbackRemainingMs
    } else null
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "mensch:${snapshot.roomState.roomId?.value}:${snapshot.roomState.completedMatchCount}:${menschState.turnSequenceNumber}:${menschState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = turnTimeLimitMs != null && menschState.phase != MenschPhase.MATCH_OVER
    )

    val spritePack = rememberMenschSpritePack()

    // انیمیشن گام‌به‌گام پرش مهره‌ها، انفجار ضربه اختصاصی، لرزش ظریف تخته و درخشش تاج مرکزی
    data class MenschVisualOverride(
        val gridX: Float,
        val gridY: Float,
        val liftGridUnits: Float = 0f,
        val scaleMultiplier: Float = 1f
    )
    data class MenschLandingRippleState(
        val gridX: Float,
        val gridY: Float,
        val color: Color,
        val seq: Int
    )
    data class MenschCaptureBurstState(
        val gridX: Float,
        val gridY: Float,
        val style: ImpactBurstStyle,
        val isCustomCaptureSprite: Boolean,
        val seq: Int
    )
    data class QueuedMenschAnim(
        val evt: MenschMoveEvent,
        val waitDiceRoll: Boolean,
        val actorColor: MenschColor?,
        val victimColor: MenschColor?,
        val targetRollCounter: Long
    )

    val lastEvt = menschState.lastMoveEvent
    val visualOverrides = remember { mutableStateMapOf<Pair<PlayerId, Int>, MenschVisualOverride>() }
    var landingRipple by remember { mutableStateOf<MenschLandingRippleState?>(null) }
    var captureBurst by remember { mutableStateOf<MenschCaptureBurstState?>(null) }
    val captureSpriteProgress = remember { Animatable(1f) }
    val boardShakeX = remember { Animatable(0f) }
    var effectSeq by remember { mutableIntStateOf(0) }
    var isAnimatingMove by remember { mutableStateOf(false) }

    var lastEnqueuedEventSeq by remember { mutableLongStateOf(lastEvt?.eventSeq ?: -1L) }
    var lastEnqueuedRollCounter by remember { mutableLongStateOf(menschState.rollCounter) }
    var completedEventSeq by remember { mutableLongStateOf(lastEvt?.eventSeq ?: -1L) }
    var completedRollCounter by remember { mutableLongStateOf(menschState.rollCounter) }
    var heldPawnsSnapshot by remember { mutableStateOf(menschState.pawnsByPlayer) }

    // Frame-0 synchronous move gating: before LaunchedEffect even runs, prevent pawn teleport / banner flash!
    val hasPendingEventFrame0 = animationsEnabled &&
        !GamePacingConfig.instantForTests &&
        lastEvt != null &&
        lastEvt.eventSeq != completedEventSeq &&
        (lastEvt.pawnIndex != null || menschState.rollCounter > completedRollCounter)
    val isMoveVisualBusy = isAnimatingMove || hasPendingEventFrame0

    if (!isMoveVisualBusy) {
        heldPawnsSnapshot = menschState.pawnsByPlayer
    }

    val effectivePawnsForRender = if (hasPendingEventFrame0 && !isAnimatingMove) {
        heldPawnsSnapshot
    } else {
        menschState.pawnsByPlayer
    }

    val animChannel = remember { Channel<QueuedMenschAnim>(Channel.UNLIMITED) }
    val shakeAmpPx = with(LocalDensity.current) { 4.dp.toPx() }

    LaunchedEffect(animChannel) {
        val anim = Animatable(0f)
        for (item in animChannel) {
            isAnimatingMove = true
            try {
                if (!currentAnimationsEnabled || GamePacingConfig.instantForTests) {
                    visualOverrides.clear()
                    completedEventSeq = item.evt.eventSeq
                    completedRollCounter = maxOf(completedRollCounter, item.targetRollCounter)
                    continue
                }
                val evt = item.evt
                val actorColor = item.actorColor
                val pawnIdx = evt.pawnIndex
                val fromPos = evt.fromPos
                val toPos = evt.toPos
                val victimId = evt.capturedPlayerId
                val victimIdx = evt.capturedPawnIndex
                val victimColor = item.victimColor

                if (victimId != null && victimIdx != null && victimColor != null && toPos != null) {
                    val (vx, vy) = gridCoordForPosition(victimColor, victimIdx, toPos)
                    visualOverrides[victimId to victimIdx] = MenschVisualOverride(vx, vy)
                }
                if (pawnIdx != null && fromPos != null && actorColor != null) {
                    val (fx, fy) = gridCoordForPosition(actorColor, pawnIdx, fromPos)
                    visualOverrides[evt.actorPlayerId to pawnIdx] = MenschVisualOverride(fx, fy)
                }

                if (item.waitDiceRoll) {
                    delay(GamePacingConfig.diceRollDurationMs(currentSpeed).toLong() + GamePacingConfig.diceSettleHoldMs())
                }

                if (pawnIdx != null && fromPos != null && toPos != null && actorColor != null) {
                    val path = buildStepCoordinatesPath(actorColor, pawnIdx, fromPos, toPos)
                    val perTileMs = GamePacingConfig.pawnHopPerTileMs(currentSpeed)
                    val actorColorVal = menschRichPrimary(actorColor)
                    for (i in 0 until path.lastIndex) {
                        val (ax, ay) = path[i]
                        val (bx, by) = path[i + 1]
                        anim.snapTo(0f)
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = perTileMs, easing = LinearEasing)
                        ) {
                            val t = value
                            visualOverrides[evt.actorPlayerId to pawnIdx] = MenschVisualOverride(
                                gridX = ax + (bx - ax) * t,
                                gridY = ay + (by - ay) * t,
                                liftGridUnits = sin(PI * t).toFloat() * 0.62f,
                                scaleMultiplier = 1f + sin(PI * t).toFloat() * 0.14f
                            )
                        }
                        effectSeq += 1
                        landingRipple = MenschLandingRippleState(bx, by, actorColorVal, effectSeq)
                        GameSfxSynthesizer.play(GameSfxCue.PAWN_HOP)
                    }
                    visualOverrides.remove(evt.actorPlayerId to pawnIdx)

                    if (victimId != null && victimIdx != null && victimColor != null) {
                        val (sx, sy) = gridCoordForPosition(victimColor, victimIdx, toPos)
                        val (hx, hy) = HOME_YARD_SLOTS.getValue(victimColor)[victimIdx.coerceIn(0, 3)]
                        effectSeq += 1
                        captureBurst = MenschCaptureBurstState(
                            gridX = sx,
                            gridY = sy,
                            style = ImpactBurstStyle.EXPLOSION,
                            isCustomCaptureSprite = true,
                            seq = effectSeq
                        )
                        GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                        haptics.accentPulse()
                        captureSpriteProgress.snapTo(0f)
                        // Crisp damped micro board shake (±4dp)
                        for (impulse in listOf(1f, -0.85f, 0.55f, -0.32f, 0f)) {
                            boardShakeX.animateTo(
                                targetValue = shakeAmpPx * impulse,
                                animationSpec = tween(durationMillis = 42, easing = LinearEasing)
                            )
                        }
                        val arcMs = GamePacingConfig.captureArcMs(currentSpeed)
                        anim.snapTo(0f)
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = arcMs, easing = FastOutSlowInEasing)
                        ) {
                            val t = value
                            visualOverrides[victimId to victimIdx] = MenschVisualOverride(
                                gridX = sx + (hx - sx) * t,
                                gridY = sy + (hy - sy) * t,
                                liftGridUnits = sin(PI * t).toFloat() * 2.25f,
                                scaleMultiplier = 1f + sin(PI * t).toFloat() * 0.28f
                            )
                        }
                        captureSpriteProgress.snapTo(1f)
                        visualOverrides.remove(victimId to victimIdx)
                    } else if (evt.enteredFinishLane) {
                        effectSeq += 1
                        captureBurst = MenschCaptureBurstState(
                            gridX = 5.5f,
                            gridY = 5.5f,
                            style = ImpactBurstStyle.STARBURST,
                            isCustomCaptureSprite = false,
                            seq = effectSeq
                        )
                        GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                    }
                }
                completedEventSeq = evt.eventSeq
                completedRollCounter = maxOf(completedRollCounter, item.targetRollCounter)
            } finally {
                visualOverrides.clear()
                boardShakeX.snapTo(0f)
                captureSpriteProgress.snapTo(1f)
                completedEventSeq = item.evt.eventSeq
                completedRollCounter = maxOf(completedRollCounter, item.targetRollCounter)
                isAnimatingMove = false
            }
        }
    }

    LaunchedEffect(captureBurst?.seq) {
        val currentBurst = captureBurst ?: return@LaunchedEffect
        if (currentBurst.isCustomCaptureSprite && currentAnimationsEnabled && !GamePacingConfig.instantForTests) {
            captureSpriteProgress.snapTo(0f)
            captureSpriteProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = GamePacingConfig.scaleDurationMs(480),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    LaunchedEffect(lastEvt?.eventSeq, menschState.rollCounter) {
        val rollChanged = menschState.rollCounter > lastEnqueuedRollCounter
        if (rollChanged) {
            lastEnqueuedRollCounter = menschState.rollCounter
            if (currentAnimationsEnabled && !GamePacingConfig.instantForTests) {
                GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL)
            }
        }
        if (lastEvt != null && lastEvt.eventSeq != lastEnqueuedEventSeq) {
            lastEnqueuedEventSeq = lastEvt.eventSeq
            animChannel.trySend(
                QueuedMenschAnim(
                    evt = lastEvt,
                    waitDiceRoll = rollChanged,
                    actorColor = currentColorMap[lastEvt.actorPlayerId],
                    victimColor = lastEvt.capturedPlayerId?.let { currentColorMap[it] },
                    targetRollCounter = menschState.rollCounter
                )
            )
        }
    }

    // Isolate pulsing selection glow strictly to draw phase via State<Float>
    val haloScaleState = if (canLocalMove && !isMoveVisualBusy && animationsEnabled && !GamePacingConfig.instantForTests) {
        val pulseTransition = rememberInfiniteTransition(label = "mensch_legal_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 660, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mensch_legal_pulse_scale"
        )
    } else {
        null
    }
    val haloScaleProvider: () -> Float = remember(haloScaleState) {
        { haloScaleState?.value ?: 1.05f }
    }

    val statusTextFa = remember(menschState, localId) {
        buildLiveMenschStatusText(menschState, localId)
    }

    val isMatchOver = menschState.phase == MenschPhase.MATCH_OVER
    LaunchedEffect(isMatchOver, isMoveVisualBusy) {
        if (isMatchOver && !isMoveVisualBusy) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val momentBannerInfo = remember(lastEvt?.eventSeq, menschState.phase, localId) {
        val evt = lastEvt ?: return@remember null
        val actorName = if (evt.actorPlayerId == localId) "شما" else {
            val raw = menschState.participants[evt.actorPlayerId]?.displayName ?: evt.actorPlayerId.value
            shortTabletopPlayerName(raw, evt.actorPlayerId).first
        }
        when {
            evt.capturedPlayerId != null -> {
                val victimName = if (evt.capturedPlayerId == localId) "شما" else {
                    val raw = menschState.participants[evt.capturedPlayerId]?.displayName ?: evt.capturedPlayerId.value
                    shortTabletopPlayerName(raw, evt.capturedPlayerId).first
                }
                Triple(
                    "$actorName مهره $victimName را زد!",
                    when {
                        evt.bonusRollFromCapture -> "جایزه تاس اضافه (بدون شمارش سه‌۶)!"
                        evt.bonusRollGranted -> "جایزه تاس دوباره!"
                        else -> "مهره به حیاط برگشت"
                    },
                    MenschPalette.CrimsonAlert
                )
            }
            evt.forfeitedTripleSix -> Triple(
                "سه بار ۶ پیاپی!",
                "نوبت $actorName سوخت",
                MenschPalette.AmberAlert
            )
            evt.bonusRollGranted || evt.rolledValue == 6 -> Triple(
                if (evt.actorPlayerId == localId) "۶ آوردی!" else "$actorName ۶ آورد!",
                if (evt.bonusRollGranted) "تاس جایزه فعال شد" else "مهره جدید وارد کن",
                SaffronGold
            )
            else -> null
        }
    }

    val tensionChipLabel = when {
        lastEvt?.forfeitedTripleSix == true -> "۳×۶ سوخت!"
        lastEvt?.capturedPlayerId != null && lastEvt.bonusRollFromCapture -> "زدی! جایزه"
        lastEvt?.capturedPlayerId != null -> "زدن مهره!"
        lastEvt?.bonusRollGranted == true || lastEvt?.rolledValue == 6 -> "۶ آوردی!"
        else -> null
    }
    val tensionChipColor = momentBannerInfo?.third ?: SaffronGold

    val rollDisplayVal = menschState.currentRoll ?: lastEvt?.rolledValue ?: 6

    MenschWoodTableShell(victoryGlow = isMatchOver && !isMoveVisualBusy) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("mensch_gameplay_screen")
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactViewport = maxHeight < 560.dp || maxWidth < 360.dp

            if (isLandscape) {
                // =============================================================
                // چیدمان افقی (Landscape) صفر-اسکرول: تخته بزرگ + ستون تاکتیکال
                // =============================================================
                val panelWidth = (maxWidth * 0.34f).coerceIn(228.dp, 296.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // بخش اصلی: تخته چوب گردو و لاکی منچ
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        MenschBoardCanvasWithOverlay(
                            menschState = menschState,
                            pawnsByPlayer = effectivePawnsForRender,
                            localPlayerId = localId,
                            canLocalMove = canLocalMove && !isMoveVisualBusy,
                            legalHaloScaleProvider = haloScaleProvider,
                            spritePack = spritePack,
                            tiltDegrees = if (animationsEnabled && !GamePacingConfig.instantForTests) 10f else 0f,
                            boardShakeXProvider = { boardShakeX.value },
                            visualOverrides = visualOverrides.mapValues { (_, v) -> Triple(v.gridX to v.gridY, v.liftGridUnits, v.scaleMultiplier) },
                            landingRipple = landingRipple?.let { Triple(it.gridX to it.gridY, it.color, it.seq) },
                            captureBurst = captureBurst?.let { Triple(it.gridX to it.gridY, it.style, it.seq) },
                            useCustomCaptureSprite = captureBurst?.isCustomCaptureSprite == true,
                            captureSpriteProgressProvider = { captureSpriteProgress.value },
                            onMovePawn = { pawnIdx ->
                                haptics.lightTap()
                                onMovePawn(pawnIdx)
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = momentBannerInfo != null && !isMoveVisualBusy,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(160)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                                .zIndex(8f)
                        ) {
                            momentBannerInfo?.let { (titleFa, subtitleFa, accentColor) ->
                                GameMomentBanner(
                                    titleFa = titleFa,
                                    subtitleFa = subtitleFa,
                                    icon = Icons.Filled.AutoAwesome,
                                    accentColor = accentColor,
                                    modifier = Modifier.testTag("mensch_moment_banner")
                                )
                            }
                        }

                        if (animationsEnabled && !isMoveVisualBusy && lastEvt != null && (lastEvt.capturedPlayerId != null || lastEvt.rolledValue == 6)) {
                            FloatingDeltaPopup(
                                text = when {
                                    lastEvt.capturedPlayerId != null && lastEvt.bonusRollFromCapture -> "زد! جایزه"
                                    lastEvt.capturedPlayerId != null -> "زد!"
                                    else -> "۶ جایزه!"
                                },
                                trigger = lastEvt.eventSeq,
                                positive = lastEvt.capturedPlayerId == null || lastEvt.actorPlayerId == localId,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(bottom = 44.dp)
                                    .zIndex(9f)
                            )
                        }
                    }

                    // ستون کنترلی تاکتیکال سمت کنار
                    Column(
                        modifier = Modifier
                            .width(panelWidth)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // ۱. نوار بالای ستون
                        MenschHudBar(
                            safeStartSquares = menschState.config.safeStartSquares,
                            liveRemainingMs = liveRemainingMs,
                            compact = true,
                            showMenu = showMenu,
                            onToggleMenu = { showMenu = it },
                            onProposeEarlyTermination = onProposeEarlyTermination,
                            onOpenLeaveDialog = { showLeaveDialog = true },
                            tensionChipLabel = null,
                            tensionChipColor = tensionChipColor
                        )

                        // ۲. بنر رأی‌گیری پایان زودهنگام (در صورت فعال بودن)
                        EarlyTerminationVoteBanner(
                            roomState = snapshot.roomState,
                            localPlayerId = localId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote,
                            syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                            syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                        )

                        // ۳. شبکه ۲×۲ صندلی بازیکنان (مطابق با ۴ گوشه تخته)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    MenschSeatBadgeCard(
                                        color = MenschColor.RED,
                                        playerId = playerByColor[MenschColor.RED],
                                        snapshot = snapshot,
                                        menschState = menschState,
                                        compact = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MenschSeatBadgeCard(
                                        color = MenschColor.BLUE,
                                        playerId = playerByColor[MenschColor.BLUE],
                                        snapshot = snapshot,
                                        menschState = menschState,
                                        compact = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    MenschSeatBadgeCard(
                                        color = MenschColor.YELLOW,
                                        playerId = playerByColor[MenschColor.YELLOW],
                                        snapshot = snapshot,
                                        menschState = menschState,
                                        compact = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MenschSeatBadgeCard(
                                        color = MenschColor.GREEN,
                                        playerId = playerByColor[MenschColor.GREEN],
                                        snapshot = snapshot,
                                        menschState = menschState,
                                        compact = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // ۴. وضعیت زنده + ایموت
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TabletopEmoteTriggerButton(
                                isOpen = isEmoteStripOpen,
                                onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                                compact = true
                            )
                            MenschStatusPill(
                                text = statusTextFa,
                                isLocalTurn = isLocalTurn,
                                alertAccent = momentBannerInfo?.third,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // ۵. سینی تاس بزرگ و دکمه برنجی «تاس بینداز»
                        MenschLandscapeDiceTrayPanel(
                            rollValue = rollDisplayVal,
                            rollCounter = menschState.rollCounter,
                            enabled = canLocalRoll,
                            isLocalTurn = isLocalTurn,
                            isAwaitingMove = canLocalMove,
                            tensionLabel = tensionChipLabel,
                            tensionAccent = tensionChipColor,
                            onClick = {
                                haptics.lightTap()
                                onRollDice()
                            }
                        )
                    }
                }
            } else {
                // =============================================================
                // چیدمان عمودی (Portrait) و فشرده (320×470dp) بدون اسکرول
                // =============================================================
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .align(Alignment.TopCenter)
                        .padding(
                            horizontal = if (isCompactViewport) 6.dp else 8.dp,
                            vertical = if (isCompactViewport) 3.dp else 6.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 3.dp else 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MenschHudBar(
                        safeStartSquares = menschState.config.safeStartSquares,
                        liveRemainingMs = liveRemainingMs,
                        compact = isCompactViewport,
                        showMenu = showMenu,
                        onToggleMenu = { showMenu = it },
                        onProposeEarlyTermination = onProposeEarlyTermination,
                        onOpenLeaveDialog = { showLeaveDialog = true },
                        tensionChipLabel = if (isCompactViewport) tensionChipLabel else null,
                        tensionChipColor = tensionChipColor
                    )

                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = localId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )

                    // دو صندلی بالا (قرمز چپ، آبی راست منطبق با تخته)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 5.dp else 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MenschSeatBadgeCard(
                                color = MenschColor.RED,
                                playerId = playerByColor[MenschColor.RED],
                                snapshot = snapshot,
                                menschState = menschState,
                                compact = isCompactViewport,
                                modifier = Modifier.weight(1f)
                            )
                            MenschSeatBadgeCard(
                                color = MenschColor.BLUE,
                                playerId = playerByColor[MenschColor.BLUE],
                                snapshot = snapshot,
                                menschState = menschState,
                                compact = isCompactViewport,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // تخته مربعی چوب گردوی منچ در مرکز
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        MenschBoardCanvasWithOverlay(
                            menschState = menschState,
                            pawnsByPlayer = effectivePawnsForRender,
                            localPlayerId = localId,
                            canLocalMove = canLocalMove && !isMoveVisualBusy,
                            legalHaloScaleProvider = haloScaleProvider,
                            spritePack = spritePack,
                            tiltDegrees = if (animationsEnabled && !GamePacingConfig.instantForTests && !isCompactViewport) 8f else 0f,
                            boardShakeXProvider = { boardShakeX.value },
                            visualOverrides = visualOverrides.mapValues { (_, v) -> Triple(v.gridX to v.gridY, v.liftGridUnits, v.scaleMultiplier) },
                            landingRipple = landingRipple?.let { Triple(it.gridX to it.gridY, it.color, it.seq) },
                            captureBurst = captureBurst?.let { Triple(it.gridX to it.gridY, it.style, it.seq) },
                            useCustomCaptureSprite = captureBurst?.isCustomCaptureSprite == true,
                            captureSpriteProgressProvider = { captureSpriteProgress.value },
                            onMovePawn = { pawnIdx ->
                                haptics.lightTap()
                                onMovePawn(pawnIdx)
                            },
                            modifier = Modifier
                                .aspectRatio(1f)
                                .fillMaxSize()
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = momentBannerInfo != null && !isCompactViewport && !isMoveVisualBusy,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp, start = 12.dp, end = 12.dp)
                                .zIndex(8f)
                        ) {
                            momentBannerInfo?.let { (titleFa, subtitleFa, accentColor) ->
                                GameMomentBanner(
                                    titleFa = titleFa,
                                    subtitleFa = subtitleFa,
                                    icon = Icons.Filled.AutoAwesome,
                                    accentColor = accentColor,
                                    modifier = Modifier.testTag("mensch_moment_banner")
                                )
                            }
                        }

                        if (animationsEnabled && !isMoveVisualBusy && lastEvt != null && (lastEvt.capturedPlayerId != null || lastEvt.rolledValue == 6)) {
                            FloatingDeltaPopup(
                                text = when {
                                    lastEvt.capturedPlayerId != null && lastEvt.bonusRollFromCapture -> "زد! جایزه"
                                    lastEvt.capturedPlayerId != null -> "زد!"
                                    else -> "۶ جایزه!"
                                },
                                trigger = lastEvt.eventSeq,
                                positive = lastEvt.capturedPlayerId == null || lastEvt.actorPlayerId == localId,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(bottom = 48.dp)
                                    .zIndex(9f)
                            )
                        }
                    }

                    // دو صندلی پایین (زرد چپ، سبز راست منطبق با تخته)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 5.dp else 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MenschSeatBadgeCard(
                                color = MenschColor.YELLOW,
                                playerId = playerByColor[MenschColor.YELLOW],
                                snapshot = snapshot,
                                menschState = menschState,
                                compact = isCompactViewport,
                                modifier = Modifier.weight(1f)
                            )
                            MenschSeatBadgeCard(
                                color = MenschColor.GREEN,
                                playerId = playerByColor[MenschColor.GREEN],
                                snapshot = snapshot,
                                menschState = menschState,
                                compact = isCompactViewport,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // نوار پایین: ایموت + وضعیت زنده + سینی تاس عاجی
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isCompactViewport) 1.dp else 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactViewport) 5.dp else 8.dp)
                    ) {
                        TabletopEmoteTriggerButton(
                            isOpen = isEmoteStripOpen,
                            onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                            compact = isCompactViewport
                        )
                        MenschStatusPill(
                            text = statusTextFa,
                            isLocalTurn = isLocalTurn,
                            alertAccent = if (isCompactViewport) momentBannerInfo?.third else null,
                            compact = isCompactViewport,
                            modifier = Modifier.weight(1f)
                        )
                        MenschCompactDiceTrayButton(
                            rollValue = rollDisplayVal,
                            rollCounter = menschState.rollCounter,
                            enabled = canLocalRoll,
                            isLocalTurn = isLocalTurn,
                            isAwaitingMove = canLocalMove,
                            compact = isCompactViewport,
                            onClick = {
                                haptics.lightTap()
                                onRollDice()
                            }
                        )
                    }
                }
            }

            ConfettiCannonOverlay(
                active = isMatchOver && !isMoveVisualBusy && animationsEnabled,
                modifier = Modifier.zIndex(20f)
            )

            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = menschState.turnOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = true,
                topClearance = if (isLandscape) 44.dp else 52.dp,
                bottomStripClearance = if (isCompactViewport || isLandscape) 78.dp else 110.dp,
                bottomBubbleClearance = if (isCompactViewport || isLandscape) 86.dp else 116.dp,
                compactViewport = isCompactViewport || isLandscape
            )
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("خروج از بازی منچ") },
            text = { Text("آیا مطمئن هستید که می‌خواهید بازی را ترک کرده و به صفحه اصلی بازگردید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        onRequestLeaveRoom()
                    }
                ) { Text("بله، خروج") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("ادامه بازی") }
            }
        )
    }
}

@Composable
private fun MenschHudBar(
    safeStartSquares: Boolean,
    liveRemainingMs: Long?,
    compact: Boolean,
    showMenu: Boolean,
    onToggleMenu: (Boolean) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onOpenLeaveDialog: () -> Unit,
    tensionChipLabel: String?,
    tensionChipColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MenschPalette.ObsidianSurface,
            border = BorderStroke(0.9.dp, MenschPalette.BrassMid.copy(alpha = 0.55f)),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 3.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "منچ",
                        style = menschTightTextStyle(
                            base = MaterialTheme.typography.titleSmall,
                            fontSize = if (compact) 11.5.sp else 13.5.sp,
                            lineHeight = if (compact) 13.sp else 15.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = MenschPalette.BrassBright,
                        maxLines = 1
                    )
                    Text(
                        text = if (safeStartSquares) "خانه امن" else "۴۰ خانه کلاسیک",
                        style = menschTightTextStyle(
                            base = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 8.5.sp else 9.5.sp,
                            lineHeight = if (compact) 9.5.sp else 11.sp
                        ),
                        color = Color(0xFFD6DEEC),
                        maxLines = 1
                    )
                }
                if (tensionChipLabel != null) {
                    MenschTensionPill(
                        label = tensionChipLabel,
                        accentColor = tensionChipColor,
                        heightCap = 20.dp
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            LocalInGameUtilityHudActions.current?.invoke()
            LocalSessionChatAction.current?.invoke()
            if (liveRemainingMs != null) {
                CompactGamePhaseTimerPill(
                    remainingMs = liveRemainingMs,
                    urgentThresholdSec = 4,
                    unitSuffix = "ث",
                    testTag = "mensch_turn_timer_chip"
                )
            }
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MenschPalette.ObsidianSurface,
                border = BorderStroke(0.8.dp, MenschPalette.BrassMid.copy(alpha = 0.45f))
            ) {
                Box {
                    IconButton(
                        onClick = { onToggleMenu(true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mensch_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "منوی بازی",
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { onToggleMenu(false) }
                    ) {
                        DropdownMenuItem(
                            text = { Text("پیشنهاد پایان زودهنگام") },
                            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                            onClick = {
                                onToggleMenu(false)
                                onProposeEarlyTermination()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("خروج امن از اتاق") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                            onClick = {
                                onToggleMenu(false)
                                onOpenLeaveDialog()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenschStatusPill(
    text: String,
    isLocalTurn: Boolean,
    alertAccent: Color?,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            alertAccent != null -> alertAccent
            isLocalTurn -> SaffronGold
            else -> Color(0x38FFFFFF)
        },
        animationSpec = tween(durationMillis = 220),
        label = "mensch_status_border"
    )
    Surface(
        shape = RoundedCornerShape(if (compact) 11.dp else 14.dp),
        color = MenschPalette.ObsidianSurface,
        border = BorderStroke(
            width = if (isLocalTurn || alertAccent != null) 1.3.dp else 0.8.dp,
            color = borderColor
        ),
        modifier = modifier
            .heightIn(min = if (compact) 40.dp else 46.dp, max = if (compact) 48.dp else 56.dp)
            .testTag("mensch_live_status_pill")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = text,
                style = menschTightTextStyle(
                    base = MaterialTheme.typography.bodySmall,
                    fontSize = if (compact) 9.8.sp else 11.5.sp,
                    lineHeight = if (compact) 12.sp else 14.5.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenschBoardCanvasWithOverlay(
    menschState: MenschMatchState,
    pawnsByPlayer: Map<PlayerId, List<PawnPosition>>,
    localPlayerId: PlayerId,
    canLocalMove: Boolean,
    legalHaloScaleProvider: () -> Float,
    spritePack: MenschSpritePack,
    tiltDegrees: Float,
    boardShakeXProvider: () -> Float,
    visualOverrides: Map<Pair<PlayerId, Int>, Triple<Pair<Float, Float>, Float, Float>>,
    landingRipple: Triple<Pair<Float, Float>, Color, Int>?,
    captureBurst: Triple<Pair<Float, Float>, ImpactBurstStyle, Int>?,
    useCustomCaptureSprite: Boolean,
    captureSpriteProgressProvider: () -> Float,
    onMovePawn: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalSet = remember(menschState.legalPawnIndices, canLocalMove) {
        if (canLocalMove) menschState.legalPawnIndices.toSet() else emptySet()
    }

    data class RenderedPawn(
        val playerId: PlayerId,
        val color: MenschColor,
        val pawnIndex: Int,
        val gridX: Float,
        val gridY: Float,
        val liftGridUnits: Float,
        val scaleMultiplier: Float,
        val isLegal: Boolean,
        val isMoving: Boolean
    )

    data class StackBadgeInfo(
        val gridX: Float,
        val gridY: Float,
        val count: Int,
        val accentColor: Color
    )

    val (renderedPawns, stackBadges) = remember(menschState.turnOrder, menschState.colorByPlayer, pawnsByPlayer, visualOverrides, legalSet) {
        val rawList = ArrayList<RenderedPawn>(16)
        val cellBuckets = HashMap<Pair<Int, Int>, MutableList<Int>>()

        for (pid in menschState.turnOrder) {
            val color = menschState.colorByPlayer[pid] ?: continue
            val pawns = pawnsByPlayer[pid].orEmpty()
            pawns.forEachIndexed { idx, pos ->
                val override = visualOverrides[pid to idx]
                val (gx, gy) = override?.first ?: gridCoordForPosition(color, idx, pos)
                val lift = override?.second ?: 0f
                val scale = override?.third ?: 1f

                val outIdx = rawList.size
                rawList += RenderedPawn(
                    playerId = pid,
                    color = color,
                    pawnIndex = idx,
                    gridX = gx,
                    gridY = gy,
                    liftGridUnits = lift,
                    scaleMultiplier = scale,
                    isLegal = pid == localPlayerId && idx in legalSet,
                    isMoving = override != null
                )
                if (override == null) {
                    val bucketKey = (gx * 10f).roundToInt() to (gy * 10f).roundToInt()
                    cellBuckets.getOrPut(bucketKey) { mutableListOf() }.add(outIdx)
                }
            }
        }

        val badges = mutableListOf<StackBadgeInfo>()
        for ((bucketKey, indices) in cellBuckets) {
            if (indices.size > 1) {
                val offsets = if (indices.size == 2) {
                    listOf(-0.18f to -0.10f, 0.18f to 0.10f)
                } else {
                    listOf(-0.18f to -0.16f, 0.18f to 0.16f, 0.18f to -0.16f, -0.18f to 0.16f)
                }
                val stackScale = if (indices.size == 2) 0.78f else 0.68f
                indices.forEachIndexed { order, listIdx ->
                    val (ox, oy) = offsets[order % offsets.size]
                    val item = rawList[listIdx]
                    rawList[listIdx] = item.copy(
                        gridX = item.gridX + ox,
                        gridY = item.gridY + oy,
                        scaleMultiplier = item.scaleMultiplier * stackScale
                    )
                }
                badges += StackBadgeInfo(
                    gridX = bucketKey.first / 10f + 0.30f,
                    gridY = bucketKey.second / 10f - 0.32f,
                    count = indices.size,
                    accentColor = menschRichPrimary(rawList[indices.first()].color)
                )
            }
        }
        rawList.toList() to badges.toList()
    }

    // Precompute legal destination previews + detect vulnerable opponent captures
    data class DestinationPreview(
        val fromGrid: Pair<Float, Float>,
        val toGrid: Pair<Float, Float>,
        val isCapture: Boolean
    )

    val destinationPreviews = remember(menschState.currentRoll, menschState.colorByPlayer, menschState.config, pawnsByPlayer, legalSet, localPlayerId) {
        val roll = menschState.currentRoll ?: return@remember emptyList()
        val localColor = menschState.colorByPlayer[localPlayerId] ?: return@remember emptyList()
        val localPawns = pawnsByPlayer[localPlayerId].orEmpty()
        legalSet.mapNotNull { idx ->
            val fromPos = localPawns.getOrNull(idx) ?: return@mapNotNull null
            val target = MenschRules.targetPositionForMove(fromPos, roll) ?: return@mapNotNull null
            val isCapture = if (target is PawnPosition.Track) {
                val targetGlobal = MenschRules.globalTrackIndex(localColor.entryTrackIndex, target.stepsFromEntry)
                menschState.turnOrder.any { oppId ->
                    if (oppId == localPlayerId) return@any false
                    val oppColor = menschState.colorByPlayer[oppId] ?: return@any false
                    pawnsByPlayer[oppId].orEmpty().any { oppPos ->
                        oppPos is PawnPosition.Track &&
                            MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry) == targetGlobal &&
                            !MenschRules.isTrackCellSafeForDefender(oppPos, menschState.config)
                    }
                }
            } else {
                false
            }
            DestinationPreview(
                fromGrid = gridCoordForPosition(localColor, idx, fromPos),
                toGrid = gridCoordForPosition(localColor, idx, target),
                isCapture = isCapture
            )
        }
    }

    val density = LocalDensity.current
    var boardSizePx by remember { mutableFloatStateOf(0f) }
    val cellPx = boardSizePx / 11f
    val dashedPathEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        // Zero nested BoxWithConstraints inside perspective-tilted layer to avoid SurfaceSyncGroup stalls
        Box(
            modifier = modifier
                .onSizeChanged { boardSizePx = minOf(it.width, it.height).toFloat() }
                .graphicsLayer {
                    rotationX = tiltDegrees
                    cameraDistance = 16f * density.density
                    translationX = boardShakeXProvider()
                }
                .testTag("mensch_board_canvas"),
            contentAlignment = Alignment.TopStart
        ) {
            // لایه ۱: صفحه چوب گردوی کش‌شده با تاج مرکزی و ستاره‌های امن اختصاصی WebP
            MenschStaticBoardCanvas(
                trackCoords = MENSCH_TRACK_COORDS,
                homeYardSlots = HOME_YARD_SLOTS,
                finishLaneCoords = FINISH_LANE_COORDS,
                safeStartSquares = menschState.config.safeStartSquares,
                spritePack = spritePack,
                modifier = Modifier.fillMaxSize()
            )

            // لایه ۲: پیش‌نمایش مقصد + هشدار قرمز ضربه (Crosshair) + اسپرایت مهره‌های سه‌بعدی WebP
            Canvas(modifier = Modifier.fillMaxSize()) {
                val side = minOf(size.width, size.height)
                val cell = side / 11f
                val pulseScale = legalHaloScaleProvider()

                if (canLocalMove && destinationPreviews.isNotEmpty()) {
                    destinationPreviews.forEach { preview ->
                        val fromCenter = Offset(preview.fromGrid.first * cell, preview.fromGrid.second * cell)
                        val destCenter = Offset(preview.toGrid.first * cell, preview.toGrid.second * cell)
                        if (destinationPreviews.size == 1) {
                            drawLine(
                                color = if (preview.isCapture) Color(0xCCEF4444) else SaffronGold.copy(alpha = 0.78f),
                                start = fromCenter,
                                end = destCenter,
                                strokeWidth = (cell * 0.06f).coerceIn(1.8f, 3.2f),
                                cap = StrokeCap.Round,
                                pathEffect = dashedPathEffect
                            )
                        }
                        if (preview.isCapture) {
                            val r = cell * 0.45f * pulseScale.coerceIn(0.95f, 1.15f)
                            drawCircle(color = Color(0x42EF4444), radius = r * 1.06f, center = destCenter)
                            drawCircle(
                                color = Color(0xFFEF4444),
                                radius = r,
                                center = destCenter,
                                style = Stroke(width = (cell * 0.08f).coerceIn(2.0f, 3.6f))
                            )
                            val tick = r * 0.34f
                            val strokeW = (cell * 0.065f).coerceIn(1.8f, 3.0f)
                            drawLine(Color(0xFFFECACA), Offset(destCenter.x - r - tick * 0.3f, destCenter.y), Offset(destCenter.x - r + tick, destCenter.y), strokeW, StrokeCap.Round)
                            drawLine(Color(0xFFFECACA), Offset(destCenter.x + r - tick, destCenter.y), Offset(destCenter.x + r + tick * 0.3f, destCenter.y), strokeW, StrokeCap.Round)
                            drawLine(Color(0xFFFECACA), Offset(destCenter.x, destCenter.y - r - tick * 0.3f), Offset(destCenter.x, destCenter.y - r + tick), strokeW, StrokeCap.Round)
                            drawLine(Color(0xFFFECACA), Offset(destCenter.x, destCenter.y + r - tick), Offset(destCenter.x, destCenter.y + r + tick * 0.3f), strokeW, StrokeCap.Round)
                        } else {
                            drawCircle(
                                color = SaffronGold.copy(alpha = 0.28f),
                                radius = cell * 0.42f * pulseScale.coerceIn(0.95f, 1.15f),
                                center = destCenter
                            )
                            drawCircle(
                                color = SaffronGold,
                                radius = cell * 0.42f,
                                center = destCenter,
                                style = Stroke(width = (cell * 0.07f).coerceIn(2.0f, 3.2f))
                            )
                        }
                    }
                }

                renderedPawns
                    .sortedWith(compareBy<RenderedPawn> { it.isMoving }.thenBy { it.gridY })
                    .forEach { pawn ->
                        val idleLegalLift = if (pawn.isLegal && !pawn.isMoving) cell * 0.09f else 0f
                        val pawnBitmap = spritePack.pawnByColor[pawn.color]
                        if (pawnBitmap != null) {
                            drawMenschPawnSprite(
                                center = Offset(pawn.gridX * cell, pawn.gridY * cell),
                                cell = cell,
                                color = pawn.color,
                                pawnBitmap = pawnBitmap,
                                isLegal = pawn.isLegal,
                                legalHaloScale = pulseScale,
                                liftPx = pawn.liftGridUnits * cell + idleLegalLift,
                                scaleMultiplier = pawn.scaleMultiplier
                            )
                        } else {
                            drawTurnedTabletopPawn(
                                center = Offset(pawn.gridX * cell, pawn.gridY * cell),
                                cell = cell,
                                color = pawn.color,
                                isLegal = pawn.isLegal,
                                legalHaloScale = pulseScale,
                                liftPx = pawn.liftGridUnits * cell + idleLegalLift,
                                scaleMultiplier = pawn.scaleMultiplier
                            )
                        }
                    }
            }

            if (cellPx > 0f) {
                // لایه ۳: نشان شمارنده مهره‌های هم‌خانه (`×2`, `×3`, ...)
                stackBadges.forEach { badge ->
                    MenschStackCountBadge(
                        count = badge.count,
                        accentColor = badge.accentColor,
                        modifier = Modifier
                            .absoluteOffset {
                                IntOffset(
                                    x = (badge.gridX * cellPx - with(density) { 10.dp.toPx() }).roundToInt(),
                                    y = (badge.gridY * cellPx - with(density) { 7.dp.toPx() }).roundToInt()
                                )
                            }
                            .zIndex(6f)
                    )
                }

                landingRipple?.let { (coord, color, seq) ->
                    TileImpactRipple(
                        center = Offset(coord.first * cellPx, coord.second * cellPx),
                        color = color,
                        trigger = seq,
                        maxRadiusPx = cellPx * 0.65f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                captureBurst?.let { (coord, style, seq) ->
                    if (useCustomCaptureSprite) {
                        val spriteSizeDp = with(density) { (cellPx * 2.35f).toDp() }
                        val halfPx = with(density) { spriteSizeDp.toPx() / 2f }
                        Image(
                            painter = painterResource(id = R.drawable.ic_mensch_capture_burst),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .absoluteOffset {
                                    IntOffset(
                                        x = (coord.first * cellPx - halfPx).roundToInt(),
                                        y = (coord.second * cellPx - halfPx).roundToInt()
                                    )
                                }
                                .size(spriteSizeDp)
                                .graphicsLayer {
                                    val p = captureSpriteProgressProvider().coerceIn(0f, 1f)
                                    val scale = if (p < 0.35f) {
                                        0.35f + (p / 0.35f) * 1.05f
                                    } else {
                                        1.40f - ((p - 0.35f) / 0.65f) * 0.35f
                                    }
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = if (p >= 0.99f) 0f else (1f - (p * p * 0.92f)).coerceIn(0f, 1f)
                                }
                                .zIndex(7f)
                        )
                    } else {
                        val burstSizeDp = with(density) { (cellPx * 2.7f).toDp() }
                        val burstHalfPx = with(density) { burstSizeDp.toPx() / 2f }
                        ImpactBurstEffect(
                            trigger = seq,
                            style = style,
                            size = burstSizeDp,
                            modifier = Modifier
                                .absoluteOffset {
                                    IntOffset(
                                        x = (coord.first * cellPx - burstHalfPx).roundToInt(),
                                        y = (coord.second * cellPx - burstHalfPx).roundToInt()
                                    )
                                }
                                .zIndex(7f)
                        )
                    }
                }

                // لایه لمسی دقیق روی مهره‌های مجاز
                val hitSizeDp = with(density) { (cellPx * 1.15f).toDp().coerceIn(30.dp, 48.dp) }
                val hitHalfPx = with(density) { hitSizeDp.toPx() / 2f }

                renderedPawns.forEach { pawn ->
                    val centerX = pawn.gridX * cellPx
                    val centerY = pawn.gridY * cellPx
                    val pawnRoleLabel = "مهره ${PersianDigits.format(pawn.pawnIndex + 1)} ${pawn.color.titleFa}"
                    Box(
                        modifier = Modifier
                            .absoluteOffset {
                                IntOffset(
                                    x = (centerX - hitHalfPx).roundToInt(),
                                    y = (centerY - hitHalfPx).roundToInt()
                                )
                            }
                            .size(hitSizeDp)
                            .zIndex(if (pawn.isLegal) 5f else 1f)
                            .clip(CircleShape)
                            .semantics { contentDescription = pawnRoleLabel }
                            .testTag("mensch_pawn_${pawn.color.name.lowercase()}_${pawn.pawnIndex}")
                            .then(
                                if (pawn.isLegal) {
                                    Modifier.clickable(role = Role.Button) {
                                        onMovePawn(pawn.pawnIndex)
                                    }
                                } else Modifier
                            )
                    )
                }
            }
        }
    }
}

private fun buildLiveMenschStatusText(
    state: MenschMatchState,
    localId: PlayerId
): String {
    fun nameFor(pid: PlayerId): String {
        if (pid == localId) return "شما"
        val raw = state.participants[pid]?.displayName ?: pid.value
        return shortTabletopPlayerName(raw, pid).first
    }

    val evt = state.lastMoveEvent
    val turnPlayerId = state.currentTurnPlayerId
    val turnName = turnPlayerId?.let(::nameFor) ?: "—"

    if (evt != null) {
        val actorName = nameFor(evt.actorPlayerId)
        if (evt.timedOutAutoPass) {
            return "زمان $actorName تمام شد؛ نوبت $turnName است."
        }
        if (evt.capturedPlayerId != null) {
            val victimName = nameFor(evt.capturedPlayerId)
            val suffix = when {
                evt.bonusRollFromCapture -> " و تاس جایزه دارد!"
                evt.bonusRollGranted -> " و تاس جایزه ۶ دارد!"
                else -> " • نوبت $turnName"
            }
            return "$actorName مهره $victimName را زد$suffix"
        }
        if (evt.forfeitedTripleSix) {
            return "$actorName ۳ بار پیاپی ۶ آورد؛ نوبت $turnName"
        }
        if (evt.noLegalMoves) {
            return if (evt.emptyMaxAttempts > 0 && state.currentTurnPlayerId == evt.actorPlayerId) {
                val nextAttempt = (evt.emptyAttemptNumber + 1).coerceAtMost(evt.emptyMaxAttempts)
                "تاس ${menschBidiIsolate(PersianDigits.format(evt.rolledValue))} — تلاش ${menschBidiIsolate("${PersianDigits.format(nextAttempt)}/${PersianDigits.format(evt.emptyMaxAttempts)}")} برای ۶ ($actorName)"
            } else {
                "تاس ${menschBidiIsolate(PersianDigits.format(evt.rolledValue))} — حرکت مجازی نیست؛ نوبت $turnName"
            }
        }
        if (evt.enteredFinishLane && state.phase == MenschPhase.AWAITING_ROLL) {
            return "$actorName مهره‌ای را به خانه پایان رساند! نوبت $turnName"
        }
    }

    return when (state.phase) {
        MenschPhase.AWAITING_ROLL -> {
            if (state.emptyRollAttemptsUsed > 0) {
                val attemptNum = state.emptyRollAttemptsUsed + 1
                "نوبت $turnName — تلاش ${menschBidiIsolate("${PersianDigits.format(attemptNum)}/${PersianDigits.format(MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS)}")} برای ۶"
            } else if (evt?.bonusRollGranted == true && evt.actorPlayerId == turnPlayerId) {
                if (evt.bonusRollFromCapture) {
                    if (turnPlayerId == localId) "جایزه زدن مهره! دوباره تاس بیندازید"
                    else "$turnName تاس جایزه دارد!"
                } else {
                    if (turnPlayerId == localId) "تاس ۶ جایزه! دوباره تاس بیندازید"
                    else "$turnName تاس ۶ جایزه دارد!"
                }
            } else {
                if (turnPlayerId == localId) "نوبت شماست؛ تاس بیندازید"
                else "نوبت $turnName برای تاس"
            }
        }
        MenschPhase.AWAITING_MOVE -> {
            val rollStr = menschBidiIsolate(PersianDigits.format(state.currentRoll ?: 0))
            if (turnPlayerId == localId) {
                "تاس $rollStr آمد؛ روی یک مهره درخشان بزنید"
            } else {
                "$turnName تاس $rollStr آورد و در حال حرکت است..."
            }
        }
        MenschPhase.MATCH_OVER -> "مسابقه منچ به پایان رسید!"
    }
}
