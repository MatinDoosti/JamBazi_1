package com.example.ui.football

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.football.FootballCollisionKind
import com.example.game.football.FootballConstants
import com.example.game.football.FootballFinishReason
import com.example.game.football.FootballMatchState
import com.example.game.football.FootballPhase
import com.example.game.football.FootballPhysicsEngine
import com.example.game.football.FootballPhysicsWorld
import com.example.game.football.FootballShotOutcome
import com.example.game.football.FootballTeam
import com.example.governance.PlayerId
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import kotlinx.coroutines.delay
import kotlin.math.hypot

/**
 * صفحه گیم‌پلی تمام‌صفحه و بدون اسکرول «فوتبال انگشتی» (Flick Football).
 *
 * ویژگی‌ها:
 * - بازپخش کاملاً قطعی ۶۰ فریم بر ثانیه از روی `state.lastShotEvent` (بدون استریم فریم‌ها روی شبکه!)
 * - نشانه‌گیری کششی تیروکمانی (Pull-back slingshot) با خط هدف نقطه‌چین و حلقه قدرت رنگی
 * - افکت‌های صوتی و لمسی زنده: `BALL_KICK`, `CAP_COLLIDE`, `GOAL_POST_CLANG`, `WHISTLE_BLOW`, `GOAL_CHEER`
 * - بنر «گُـــل!! ⚽🔥» + کاغذرنگی و بنر «خطا! گل مستقیم از ضربه شروع حساب نمی‌شود»
 */
@Composable
fun FootballGameplayScreen(
    state: FootballMatchState,
    localPlayerId: PlayerId?,
    isPassAndPlay: Boolean = false,
    isSoloAi: Boolean = false,
    isBotThinking: Boolean = false,
    soundEnabled: Boolean = true,
    onFlickShot: (capIndex: Int, quantizedVx: Int, quantizedVy: Int) -> Unit = { _, _, _ -> },
    onResign: () -> Unit = {},
    onRematch: () -> Unit = {},
    onExit: () -> Unit = {},
    onPlaybackBusyChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var localSoundMuted by remember { mutableStateOf(false) }
    val effectiveSound = soundEnabled && !localSoundMuted

    var displayedWorld by remember { mutableStateOf(state.world) }
    var lastAnimatedSeq by remember { mutableLongStateOf(state.lastShotEvent?.shotSequence ?: 0L) }
    var isAnimatingShot by remember { mutableStateOf(false) }
    var activeBannerFa by remember { mutableStateOf<String?>(null) }
    var activeBannerIsFoul by remember { mutableStateOf(false) }
    var activeBannerIsGoal by remember { mutableStateOf(false) }
    var showConfetti by remember { mutableStateOf(false) }
    var rippleTeam by remember { mutableStateOf<FootballTeam?>(null) }
    var rippleStrength by remember { mutableFloatStateOf(0f) }
    var animNowNs by remember { mutableLongStateOf(0L) }
    var sparkSeq by remember { mutableLongStateOf(0L) }
    val sparks = remember { mutableStateListOf<ImpactSparkFx>() }
    var aimPreview by remember { mutableStateOf<FootballAimPreview?>(null) }

    val updatedState by rememberUpdatedState(state)
    val updatedOnFlickShot by rememberUpdatedState(onFlickShot)
    val updatedOnPlaybackBusy by rememberUpdatedState(onPlaybackBusyChanged)

    // Keep displayedWorld synchronized when match resets (rematch / formation change) with no shot event
    LaunchedEffect(state.lastShotEvent?.shotSequence, state.world) {
        val ev = state.lastShotEvent
        if (ev == null) {
            displayedWorld = state.world
            lastAnimatedSeq = 0L
            isAnimatingShot = false
            activeBannerFa = null
            activeBannerIsFoul = false
            activeBannerIsGoal = false
            showConfetti = false
            rippleTeam = null
            rippleStrength = 0f
            sparks.clear()
            updatedOnPlaybackBusy(false)
            return@LaunchedEffect
        }
        if (ev.shotSequence == lastAnimatedSeq) {
            if (!isAnimatingShot) {
                displayedWorld = state.world
            }
            return@LaunchedEffect
        }

        // New shot arrived! Replay exact deterministic physics at 60Hz
        lastAnimatedSeq = ev.shotSequence
        aimPreview = null

        if (GamePacingConfig.instantForTests) {
            displayedWorld = state.world
            isAnimatingShot = false
            updatedOnPlaybackBusy(false)
            when (ev.outcome) {
                FootballShotOutcome.KICKOFF_FOUL -> {
                    activeBannerFa = FootballConstants.KICKOFF_FOUL_BANNER_FA
                    activeBannerIsFoul = true
                    activeBannerIsGoal = false
                    showConfetti = false
                }
                FootballShotOutcome.GOAL_P1, FootballShotOutcome.GOAL_P2 -> {
                    activeBannerFa = FootballConstants.GOAL_BANNER_FA
                    activeBannerIsGoal = true
                    activeBannerIsFoul = false
                    showConfetti = true
                }
                FootballShotOutcome.NORMAL_STOP -> {
                    activeBannerFa = null
                    activeBannerIsFoul = false
                    activeBannerIsGoal = false
                    showConfetti = false
                }
            }
            return@LaunchedEffect
        }

        isAnimatingShot = true
        updatedOnPlaybackBusy(true)
        activeBannerFa = null
        activeBannerIsFoul = false
        activeBannerIsGoal = false
        showConfetti = false
        rippleTeam = null
        rippleStrength = 0f

        try {
            var simWorld = FootballPhysicsEngine.applyShotImpulse(
                world = ev.preShotWorld,
                capIndex = ev.capIndex,
                quantizedVx = ev.quantizedVx,
                quantizedVy = ev.quantizedVy
            )
            displayedWorld = simWorld
            GameSfxSynthesizer.play(GameSfxCue.BALL_KICK, effectiveSound)

            val fixedStepNs = 16_666_667L
            var accumNs = 0L
            var prevNs = withFrameNanos { it }
            animNowNs = prevNs
            var ticks = 0
            var goalTriggered = false
            var postGoalCoast = 0

            while (ticks < FootballConstants.MAX_SIM_TICKS) {
                val frameNs = withFrameNanos { it }
                val deltaNs = (frameNs - prevNs).coerceIn(0L, 66_666_667L)
                prevNs = frameNs
                animNowNs = frameNs
                accumNs += deltaNs

                // Expire old spark rings (> 0.36s)
                sparks.removeAll { frameNs - it.createdAtNs > 360_000_000L }
                if (rippleStrength > 0f) {
                    rippleStrength = (rippleStrength - deltaNs / 950_000_000f).coerceAtLeast(0f)
                }

                while (accumNs >= fixedStepNs && ticks < FootballConstants.MAX_SIM_TICKS) {
                    accumNs -= fixedStepNs
                    ticks++
                    val res = FootballPhysicsEngine.stepTick(simWorld, recordCollisions = true)
                    simWorld = res.world

                    for (col in res.collisions) {
                        val sparkColor = when (col.kind) {
                            FootballCollisionKind.CAP_BALL -> {
                                GameSfxSynthesizer.play(GameSfxCue.BALL_KICK, effectiveSound)
                                Color(0xFFFEF08A)
                            }
                            FootballCollisionKind.GOALPOST_CLANG -> {
                                GameSfxSynthesizer.play(GameSfxCue.GOAL_POST_CLANG, effectiveSound)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                Color(0xFFF97316)
                            }
                            FootballCollisionKind.CAP_CAP -> {
                                GameSfxSynthesizer.play(GameSfxCue.CAP_COLLIDE, effectiveSound)
                                Color(0xFF93C5FD)
                            }
                            FootballCollisionKind.WALL_BOUNCE -> Color(0xFFE2E8F0)
                            FootballCollisionKind.NET_ABSORB -> Color(0xFFFFFFFF)
                        }
                        if (col.intensity >= 0.14f && sparks.size < 16) {
                            sparks.add(
                                ImpactSparkFx(
                                    id = ++sparkSeq,
                                    x = col.x,
                                    y = col.y,
                                    intensity = col.intensity,
                                    color = sparkColor,
                                    createdAtNs = frameNs
                                )
                            )
                        }
                    }

                    if (!goalTriggered && res.goalScoredBy != null) {
                        goalTriggered = true
                        if (ev.isKickoffFoul) {
                            GameSfxSynthesizer.play(GameSfxCue.WHISTLE_BLOW, effectiveSound)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeBannerFa = FootballConstants.KICKOFF_FOUL_BANNER_FA
                            activeBannerIsFoul = true
                            activeBannerIsGoal = false
                        } else {
                            GameSfxSynthesizer.play(GameSfxCue.GOAL_CHEER, effectiveSound)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeBannerFa = FootballConstants.GOAL_BANNER_FA
                            activeBannerIsGoal = true
                            activeBannerIsFoul = false
                            showConfetti = true
                            rippleTeam = res.goalScoredBy
                            rippleStrength = 1f
                        }
                    }

                    if (goalTriggered) {
                        postGoalCoast++
                        if (postGoalCoast >= FootballConstants.POST_GOAL_COAST_TICKS || res.allStopped) {
                            ticks = FootballConstants.MAX_SIM_TICKS
                            break
                        }
                    } else if (res.allStopped) {
                        ticks = FootballConstants.MAX_SIM_TICKS
                        break
                    }
                }
                displayedWorld = simWorld
            }

            // Hold dramatic banner briefly before resetting to kickoff formation
            if (ev.isKickoffFoul) {
                delay(1_650L)
                activeBannerFa = null
                activeBannerIsFoul = false
            } else if (ev.goalScoredBy != null) {
                delay(1_550L)
                if (updatedState.phase != FootballPhase.MATCH_FINISHED) {
                    activeBannerFa = null
                    activeBannerIsGoal = false
                    showConfetti = false
                    rippleTeam = null
                    rippleStrength = 0f
                }
            }
            displayedWorld = updatedState.world
        } finally {
            sparks.clear()
            isAnimatingShot = false
            updatedOnPlaybackBusy(false)
        }
    }

    // Play subtle whistle on match finish
    LaunchedEffect(state.phase) {
        if (state.phase == FootballPhase.MATCH_FINISHED && !GamePacingConfig.instantForTests) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, effectiveSound)
            showConfetti = true
        }
    }

    val canHumanInteract = state.phase == FootballPhase.PLAYING &&
        !isAnimatingShot &&
        !isBotThinking &&
        (isPassAndPlay || (localPlayerId != null && state.activePlayerId == localPlayerId))

    val infinite = rememberInfiniteTransition(label = "football_turn_pulse")
    val turnPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "turn_ring_pulse"
    )

    val isIce = state.config.variant.isIcePitch
    val bgBrush = remember(isIce) {
        if (isIce) {
            Brush.verticalGradient(listOf(Color(0xFF082032), Color(0xFF0C3B5E), Color(0xFF082032)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF03170F), Color(0xFF072C1D), Color(0xFF03170F)))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("football_gameplay_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Stadium Scoreboard Bar
            FootballScoreboardBar(
                state = state,
                localPlayerId = localPlayerId,
                isPassAndPlay = isPassAndPlay,
                isSoloAi = isSoloAi,
                isBotThinking = isBotThinking || (isAnimatingShot && state.lastShotEvent?.shooterTeam != FootballTeam.BOTTOM_ONE && isSoloAi),
                isSoundMuted = localSoundMuted,
                onToggleMute = { localSoundMuted = !localSoundMuted },
                onResign = onResign,
                onExit = onExit
            )

            // Main Full-Height Responsive Stadium Pitch (Non-Scrolling)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val canvasWidthPx = with(density) { maxWidth.toPx() }
                val canvasHeightPx = with(density) { maxHeight.toPx() }
                val viewport = remember(canvasWidthPx, canvasHeightPx) {
                    FootballPitchViewport.compute(canvasWidthPx, canvasHeightPx)
                }
                val updatedViewport by rememberUpdatedState(viewport)
                val updatedDisplayedWorld by rememberUpdatedState(displayedWorld)
                val updatedCanInteract by rememberUpdatedState(canHumanInteract)

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("football_pitch_canvas")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (!updatedCanInteract) return@awaitEachGesture
                                val st = updatedState
                                val vp = updatedViewport
                                val world = updatedDisplayedWorld
                                val downLogical = vp.toLogical(down.position)

                                val validRange = st.validCapIndicesFor(st.activeTeam)
                                val hitRadius = FootballConstants.CAP_RADIUS * 1.48f
                                var chosenIdx = -1
                                var bestDist = hitRadius

                                for (idx in validRange) {
                                    val cap = world.caps.getOrNull(idx) ?: continue
                                    val d = hypot(downLogical.x - cap.x, downLogical.y - cap.y)
                                    if (d <= bestDist) {
                                        bestDist = d
                                        chosenIdx = idx
                                    }
                                }
                                if (chosenIdx < 0) return@awaitEachGesture
                                val chosenCap = world.caps[chosenIdx]
                                down.consume()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                                var curPreview = FootballAimPreview(
                                    capIndex = chosenIdx,
                                    capX = chosenCap.x,
                                    capY = chosenCap.y,
                                    pullDx = 0f,
                                    pullDy = 0f,
                                    powerFraction = 0f,
                                    isCancelled = true
                                )
                                aimPreview = curPreview

                                val pointerId = down.id
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    change.consume()
                                    val logicalPos = vp.toLogical(change.position)
                                    val pdx = logicalPos.x - chosenCap.x
                                    val pdy = logicalPos.y - chosenCap.y
                                    val pullDist = hypot(pdx, pdy)
                                    val isCancel = pullDist < FootballConstants.MIN_DRAG_CANCEL_LOGICAL
                                    val power = if (isCancel) 0f else {
                                        ((pullDist - FootballConstants.MIN_DRAG_CANCEL_LOGICAL) /
                                            (FootballConstants.MAX_DRAG_PULL_LOGICAL - FootballConstants.MIN_DRAG_CANCEL_LOGICAL))
                                            .coerceIn(0f, 1f)
                                    }
                                    curPreview = FootballAimPreview(
                                        capIndex = chosenIdx,
                                        capX = chosenCap.x,
                                        capY = chosenCap.y,
                                        pullDx = pdx,
                                        pullDy = pdy,
                                        powerFraction = power,
                                        isCancelled = isCancel
                                    )
                                    aimPreview = curPreview
                                    if (!change.pressed) break
                                }

                                aimPreview = null
                                if (!curPreview.isCancelled && updatedCanInteract) {
                                    val pullLen = hypot(curPreview.pullDx, curPreview.pullDy).coerceAtLeast(1f)
                                    val dirX = -curPreview.pullDx / pullLen
                                    val dirY = -curPreview.pullDy / pullLen
                                    val speed = FootballConstants.MAX_SHOT_SPEED * (0.16f + 0.84f * curPreview.powerFraction)
                                    val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(dirX * speed, dirY * speed)
                                    if (FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) {
                                        updatedOnFlickShot(chosenIdx, qx, qy)
                                    }
                                }
                            }
                        }
                ) {
                    drawFootballStadium(
                        viewport = viewport,
                        world = displayedWorld,
                        colorP1 = state.colorOf(FootballTeam.BOTTOM_ONE),
                        colorP2 = state.colorOf(FootballTeam.TOP_TWO),
                        activeTeam = state.activeTeam,
                        highlightTurnRings = canHumanInteract,
                        turnPulsePhase = turnPulse,
                        aimPreview = aimPreview,
                        sparks = sparks.toList(),
                        nowNs = animNowNs,
                        goalNetRippleSide = rippleTeam,
                        goalNetRippleStrength = rippleStrength
                    )
                }

                // Slim kickoff reminder pill (non-blocking at top edge of pitch)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.phase == FootballPhase.PLAYING &&
                        state.isKickoffTurn &&
                        activeBannerFa == null &&
                        !isAnimatingShot,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xE678350F),
                        border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                        modifier = Modifier.testTag("football_kickoff_pill")
                    ) {
                        Text(
                            text = "ضربه شروع • گل مستقیم حساب نمی‌شود",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFEF3C7),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Golden Goal badge in overtime
                if (state.phase == FootballPhase.PLAYING && state.isGoldenGoal && activeBannerFa == null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xE6B45309),
                        border = BorderStroke(1.4.dp, Color(0xFFFDE047)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "گل طلایی! اولین گل قهرمان است ⚡",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFFFBEB),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }

                // Dramatic Goal / Kickoff-Foul Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeBannerFa != null && state.phase != FootballPhase.MATCH_FINISHED,
                    enter = scaleIn(initialScale = 0.72f) + fadeIn(),
                    exit = scaleOut(targetScale = 0.85f) + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    val bannerText = activeBannerFa.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = when {
                            activeBannerIsGoal -> Color(0xF0064E3B)
                            activeBannerIsFoul -> Color(0xF078350F)
                            else -> Color(0xEB0F172A)
                        },
                        border = BorderStroke(
                            width = 2.dp,
                            color = when {
                                activeBannerIsGoal -> Color(0xFFFDE047)
                                activeBannerIsFoul -> Color(0xFFFBBF24)
                                else -> Color.White.copy(alpha = 0.4f)
                            }
                        ),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .testTag(if (activeBannerIsFoul) "football_foul_banner" else "football_goal_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (activeBannerIsFoul) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = bannerText,
                                style = if (activeBannerIsGoal) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = if (activeBannerIsGoal) Color(0xFFFEF08A) else Color(0xFFFEF3C7),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Celebratory Confetti Cannon on goals & match victory
        ConfettiCannonOverlay(
            active = showConfetti && !GamePacingConfig.instantForTests,
            modifier = Modifier.fillMaxSize(),
            particleCount = 64,
            durationMs = 2_400
        )

        // Victory Podium Overlay
        if (state.phase == FootballPhase.MATCH_FINISHED) {
            FootballVictoryOverlay(
                state = state,
                onRematch = onRematch,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun FootballScoreboardBar(
    state: FootballMatchState,
    localPlayerId: PlayerId?,
    isPassAndPlay: Boolean,
    isSoloAi: Boolean,
    isBotThinking: Boolean,
    isSoundMuted: Boolean,
    onToggleMute: () -> Unit,
    onResign: () -> Unit,
    onExit: () -> Unit
) {
    val p1Color = Color(state.colorOf(FootballTeam.BOTTOM_ONE).primaryArgb)
    val p2Color = Color(state.colorOf(FootballTeam.TOP_TWO).primaryArgb)
    val isP1Turn = state.activeTeam == FootballTeam.BOTTOM_ONE && state.phase == FootballPhase.PLAYING
    val isP2Turn = state.activeTeam == FootballTeam.TOP_TWO && state.phase == FootballPhase.PLAYING

    Surface(
        color = Color(0xDD04150E),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("football_scoreboard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("football_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "خروج",
                        tint = Color(0xFFD1FAE5)
                    )
                }

                // Player 1 badge (bottom team)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isP1Turn) p1Color.copy(alpha = 0.28f) else Color.Transparent)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = state.displayNameOf(FootballTeam.BOTTOM_ONE),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isP1Turn) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(p1Color)
                    )
                }

                // Center crisp score pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F172A),
                    border = BorderStroke(1.2.dp, Color(0xFF34D399).copy(alpha = 0.65f)),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "${PersianDigits.format(state.scoreP1)} - ${PersianDigits.format(state.scoreP2)}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFEF08A),
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .testTag("football_score_text")
                    )
                }

                // Player 2 badge (top team)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isP2Turn) p2Color.copy(alpha = 0.28f) else Color.Transparent)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(p2Color)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = state.displayNameOf(FootballTeam.TOP_TWO),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isP2Turn) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isSoundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "صدا",
                        tint = if (isSoundMuted) Color(0xFF94A3B8) else Color(0xFF6EE7B7),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Secondary status strip: Variant, Turn label, Timed Clock, Resign
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = state.config.variant.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA7F3D0),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                val turnLabel = when {
                    state.phase == FootballPhase.MATCH_FINISHED -> "پایان مسابقه"
                    isBotThinking -> "ربات در حال شوت..."
                    !isPassAndPlay && localPlayerId != null && state.activePlayerId == localPlayerId ->
                        "نوبت شما (${if (state.activeTeam == FootballTeam.BOTTOM_ONE) "پایین" else "بالا"})"
                    !isPassAndPlay && !isSoloAi && localPlayerId != null && state.activePlayerId != localPlayerId ->
                        "نوبت حریف..."
                    else -> "نوبت: ${state.displayNameOf(state.activeTeam)}"
                }
                Text(
                    text = turnLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFDE047),
                    modifier = Modifier.testTag("football_turn_label")
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val remMs = state.remainingClockMs
                    if (remMs != null) {
                        val totalSec = ((remMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                        val mm = totalSec / 60
                        val ss = totalSec % 60
                        val clockStr = "${PersianDigits.format(mm)}:${PersianDigits.format(ss).padStart(2, '۰')}"
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (totalSec <= 15 && !state.isGoldenGoal) Color(0xFF991B1B) else Color(0xFF1E293B)
                        ) {
                            Text(
                                text = if (state.isGoldenGoal) "گل طلایی" else clockStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isGoldenGoal) Color(0xFFFDE047) else Color.White,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("football_clock_text")
                            )
                        }
                    }
                    if (state.phase == FootballPhase.PLAYING) {
                        IconButton(
                            onClick = onResign,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "انصراف",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FootballVictoryOverlay(
    state: FootballMatchState,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val winnerTeam = state.winnerTeam
    val winnerName = winnerTeam?.let { state.displayNameOf(it) } ?: "مساوی"
    val reasonFa = when (state.finishReason) {
        FootballFinishReason.GOAL_TARGET_REACHED -> "کسب حد نصاب گل قهرمانی!"
        FootballFinishReason.TIME_UP -> "پایان وقت قانونی ۲ دقیقه‌ای"
        FootballFinishReason.GOLDEN_GOAL -> "پیروزی با گل طلایی! ⚡"
        FootballFinishReason.RESIGNATION -> "انصراف حریف"
        null -> "پایان مسابقه"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA020617))
            .testTag("football_victory_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFA06291A),
            border = BorderStroke(2.dp, Color(0xFFFDE047)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(38.dp)
                    )
                }
                Text(
                    text = "قهرمان مسابقه: $winnerName",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFEF08A),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reasonFa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA7F3D0),
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A),
                    border = BorderStroke(1.dp, Color(0x5534D399))
                ) {
                    Text(
                        text = "${state.displayNameOf(FootballTeam.BOTTOM_ONE)}  ${PersianDigits.format(state.scoreP1)} - ${PersianDigits.format(state.scoreP2)}  ${state.displayNameOf(FootballTeam.TOP_TWO)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExit,
                        border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("خروج", color = Color(0xFFD1FAE5), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color(0xFF042F1F)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("football_rematch_button")
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بازی مجدد", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
