package com.example.ui.football

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.football.FootballCollisionKind
import com.example.game.football.FootballConstants
import com.example.game.football.FootballFinishReason
import com.example.game.football.FootballMatchState
import com.example.game.football.FootballPhase
import com.example.game.football.FootballPhysicsEngine
import com.example.game.football.FootballShotOutcome
import com.example.game.football.FootballTeam
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * صفحه گیم‌پلی تمام‌صفحه، بدون اسکرول و تطبیقی «فوتبال انگشتی» (Flick Football) — نسخه استادیوم چوب گردو و برنج.
 *
 * ویژگی‌ها:
 * - پس‌زمینه چوب گردو و زه برنجی دوبل با لایه زمین کش‌شده (`FootballPitchStaticLayer`) برای رندر روان ۶۰ فریم بر ثانیه
 * - مختصات زمین و نتیجه کاملاً چپ‌به‌راست (`LayoutDirection.Ltr`) درون رابط کاربری راست‌به‌چپ فارسی
 * - چیدمان دوقسمتی افقی بدون اسکرول (پنل تاکتیکی + زمین قدکامل) و چیدمان فشرده عمودی (`320×470dp`)
 * - بازپخش قطعی فیزیک از روی `state.lastShotEvent`، نشانه‌گیری کششی تیروکمانی با نشانگر درصد قدرت شوت
 * - بازخورد لمسی استاندارد (`rememberTabletopHaptics`) و احترام کامل به تنظیمات سرعت و انیمیشن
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
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val density = LocalDensity.current
    val resources = LocalContext.current.resources
    val scope = rememberCoroutineScope()
    val sprites = remember(resources) {
        FootballSpriteAssets(
            ballBitmap = ImageBitmap.imageResource(resources, R.drawable.ic_football_ball),
            discBlueBitmap = ImageBitmap.imageResource(resources, R.drawable.ic_football_disc_blue),
            discRedBitmap = ImageBitmap.imageResource(resources, R.drawable.ic_football_disc_red),
        )
    }
    val pitchShakeX = remember { Animatable(0f) }
    val triggerMicroShake: (Float) -> Unit = { peakDp ->
        if (animationsEnabled && !GamePacingConfig.instantForTests) {
            scope.launch {
                val peakPx = with(density) { peakDp.dp.toPx() }
                val stepMs = animationSpeed.scaleDurationMs(34).coerceAtLeast(16)
                for (factor in listOf(-1f, 1f, -0.65f, 0.55f, -0.25f, 0f)) {
                    pitchShakeX.animateTo(peakPx * factor, tween(durationMillis = stepMs))
                }
            }
        }
    }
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

    val jerseyPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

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
                                if (col.intensity >= 0.45f) haptics.lightTap()
                                Color(0xFFFEF08A)
                            }
                            FootballCollisionKind.GOALPOST_CLANG -> {
                                GameSfxSynthesizer.play(GameSfxCue.GOAL_POST_CLANG, effectiveSound)
                                haptics.accentPulse()
                                triggerMicroShake(3.2f)
                                Color(0xFFF97316)
                            }
                            FootballCollisionKind.CAP_CAP -> {
                                GameSfxSynthesizer.play(GameSfxCue.CAP_COLLIDE, effectiveSound)
                                if (col.intensity >= 0.5f) haptics.lightTap()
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
                            haptics.accentPulse()
                            activeBannerFa = FootballConstants.KICKOFF_FOUL_BANNER_FA
                            activeBannerIsFoul = true
                            activeBannerIsGoal = false
                        } else {
                            GameSfxSynthesizer.play(GameSfxCue.GOAL_CHEER, effectiveSound)
                            haptics.accentPulse()
                            triggerMicroShake(4.0f)
                            activeBannerFa = if (updatedState.isGoldenGoal) "گل طلایی!" else FootballConstants.GOAL_BANNER_FA
                            activeBannerIsGoal = true
                            activeBannerIsFoul = false
                            showConfetti = animationsEnabled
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

            if (ev.isKickoffFoul) {
                delay(animationSpeed.scaleDurationMs(1_600).coerceAtLeast(350).toLong())
                activeBannerFa = null
                activeBannerIsFoul = false
            } else if (ev.goalScoredBy != null) {
                delay(animationSpeed.scaleDurationMs(1_500).coerceAtLeast(350).toLong())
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

    LaunchedEffect(state.phase) {
        if (state.phase == FootballPhase.MATCH_FINISHED && !GamePacingConfig.instantForTests) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, effectiveSound)
            haptics.accentPulse()
            showConfetti = animationsEnabled
        }
    }

    val canHumanInteract = state.phase == FootballPhase.PLAYING &&
        !isAnimatingShot &&
        !isBotThinking &&
        (isPassAndPlay || (localPlayerId != null && state.activePlayerId == localPlayerId))

    val turnPulse: Float = if (animationsEnabled && !GamePacingConfig.instantForTests && canHumanInteract) {
        val infinite = rememberInfiniteTransition(label = "football_turn_pulse")
        val animated by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_150, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "turn_ring_pulse"
        )
        animated
    } else {
        0.35f
    }

    val isIce = state.config.variant.isIcePitch
    val isVictory = state.phase == FootballPhase.MATCH_FINISHED
    val botActiveDisplay = isBotThinking || (isAnimatingShot && state.lastShotEvent?.shooterTeam != FootballTeam.BOTTOM_ONE && isSoloAi)

    val turnLabel = remember(state.phase, state.activeTeam, state.activePlayerId, isPassAndPlay, isSoloAi, botActiveDisplay, localPlayerId) {
        when {
            state.phase == FootballPhase.MATCH_FINISHED -> "پایان مسابقه"
            botActiveDisplay -> "ربات در حال شوت..."
            !isPassAndPlay && localPlayerId != null && state.activePlayerId == localPlayerId ->
                "نوبت شما (${if (state.activeTeam == FootballTeam.BOTTOM_ONE) "پایین" else "بالا"})"
            !isPassAndPlay && !isSoloAi && localPlayerId != null && state.activePlayerId != localPlayerId ->
                "نوبت حریف..."
            else -> "نوبت: ${state.displayNameOf(state.activeTeam)}"
        }
    }

    FootballTableShell(
        isIce = isIce,
        isVictory = isVictory,
        modifier = modifier.testTag("football_gameplay_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FootballLandscapeSidePanel(
                        state = state,
                        turnLabel = turnLabel,
                        isSoundMuted = localSoundMuted,
                        aimPreview = aimPreview,
                        canHumanInteract = canHumanInteract,
                        onToggleMute = {
                            haptics.lightTap()
                            localSoundMuted = !localSoundMuted
                        },
                        onResign = {
                            haptics.lightTap()
                            onResign()
                        },
                        onExit = {
                            haptics.lightTap()
                            onExit()
                        },
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                    )

                    FootballStadiumPitchContainer(
                        state = state,
                        displayedWorld = displayedWorld,
                        isIce = isIce,
                        canHumanInteract = canHumanInteract,
                        turnPulse = turnPulse,
                        aimPreview = aimPreview,
                        sparks = sparks,
                        animNowNs = animNowNs,
                        rippleTeam = rippleTeam,
                        rippleStrength = rippleStrength,
                        jerseyPaint = jerseyPaint,
                        sprites = sprites,
                        isAnimatingShot = isAnimatingShot,
                        activeBannerFa = activeBannerFa,
                        activeBannerIsFoul = activeBannerIsFoul,
                        activeBannerIsGoal = activeBannerIsGoal,
                        showFloatingPowerPill = false,
                        onAimChanged = { aimPreview = it },
                        onPickCap = { haptics.lightTap() },
                        onReleaseShot = { capIdx, qx, qy ->
                            haptics.lightTap()
                            updatedOnFlickShot(capIdx, qx, qy)
                        },
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .graphicsLayer { translationX = pitchShakeX.value }
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 6.dp)
                ) {
                    FootballPortraitScoreboardBar(
                        state = state,
                        turnLabel = turnLabel,
                        isCompact = isCompactPortrait,
                        isSoundMuted = localSoundMuted,
                        onToggleMute = {
                            haptics.lightTap()
                            localSoundMuted = !localSoundMuted
                        },
                        onResign = {
                            haptics.lightTap()
                            onResign()
                        },
                        onExit = {
                            haptics.lightTap()
                            onExit()
                        }
                    )

                    FootballStadiumPitchContainer(
                        state = state,
                        displayedWorld = displayedWorld,
                        isIce = isIce,
                        canHumanInteract = canHumanInteract,
                        turnPulse = turnPulse,
                        aimPreview = aimPreview,
                        sparks = sparks,
                        animNowNs = animNowNs,
                        rippleTeam = rippleTeam,
                        rippleStrength = rippleStrength,
                        jerseyPaint = jerseyPaint,
                        sprites = sprites,
                        isAnimatingShot = isAnimatingShot,
                        activeBannerFa = activeBannerFa,
                        activeBannerIsFoul = activeBannerIsFoul,
                        activeBannerIsGoal = activeBannerIsGoal,
                        showFloatingPowerPill = true,
                        onAimChanged = { aimPreview = it },
                        onPickCap = { haptics.lightTap() },
                        onReleaseShot = { capIdx, qx, qy ->
                            haptics.lightTap()
                            updatedOnFlickShot(capIdx, qx, qy)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer { translationX = pitchShakeX.value }
                    )
                }
            }
        }

        // Celebratory Confetti Cannon on goals & match victory
        ConfettiCannonOverlay(
            active = showConfetti && animationsEnabled && !GamePacingConfig.instantForTests,
            modifier = Modifier.fillMaxSize(),
            particleCount = 60,
            durationMs = 2_400
        )

        // Victory Podium Overlay (sibling scrim, unmerged semantics)
        if (state.phase == FootballPhase.MATCH_FINISHED) {
            FootballVictoryOverlay(
                state = state,
                onRematch = {
                    haptics.lightTap()
                    onRematch()
                },
                onExit = {
                    haptics.lightTap()
                    onExit()
                }
            )
        }
    }
}

@Composable
private fun FootballStadiumPitchContainer(
    state: FootballMatchState,
    displayedWorld: com.example.game.football.FootballPhysicsWorld,
    isIce: Boolean,
    canHumanInteract: Boolean,
    turnPulse: Float,
    aimPreview: FootballAimPreview?,
    sparks: List<ImpactSparkFx>,
    animNowNs: Long,
    rippleTeam: FootballTeam?,
    rippleStrength: Float,
    jerseyPaint: Paint,
    sprites: FootballSpriteAssets,
    isAnimatingShot: Boolean,
    activeBannerFa: String?,
    activeBannerIsFoul: Boolean,
    activeBannerIsGoal: Boolean,
    showFloatingPowerPill: Boolean,
    onAimChanged: (FootballAimPreview?) -> Unit,
    onPickCap: () -> Unit,
    onReleaseShot: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val updatedState by rememberUpdatedState(state)
    val updatedDisplayedWorld by rememberUpdatedState(displayedWorld)
    val updatedCanInteract by rememberUpdatedState(canHumanInteract)
    val updatedOnAimChanged by rememberUpdatedState(onAimChanged)
    val updatedOnPickCap by rememberUpdatedState(onPickCap)
    val updatedOnReleaseShot by rememberUpdatedState(onReleaseShot)

    // Strict LTR coordinate system for physics pitch rendering and drag gestures inside RTL UI
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val canvasWidthPx = with(density) { maxWidth.toPx() }
            val canvasHeightPx = with(density) { maxHeight.toPx() }
            val viewport = remember(canvasWidthPx, canvasHeightPx) {
                FootballPitchViewport.compute(canvasWidthPx, canvasHeightPx)
            }
            val updatedViewport by rememberUpdatedState(viewport)

            Box(modifier = Modifier.fillMaxSize()) {
                // Static cached walnut frame, mowed emerald stripes (or ice), chalk markings & brass goalposts
                FootballPitchStaticLayer(
                    viewport = viewport,
                    isIce = isIce,
                    modifier = Modifier.fillMaxSize()
                )

                // Lightweight 60fps dynamic overlay (caps, ball, slingshot guide, rippling net, sparks)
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
                                updatedOnPickCap()

                                var curPreview = FootballAimPreview(
                                    capIndex = chosenIdx,
                                    capX = chosenCap.x,
                                    capY = chosenCap.y,
                                    pullDx = 0f,
                                    pullDy = 0f,
                                    powerFraction = 0f,
                                    isCancelled = true
                                )
                                updatedOnAimChanged(curPreview)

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
                                    updatedOnAimChanged(curPreview)
                                    if (!change.pressed) break
                                }

                                updatedOnAimChanged(null)
                                if (!curPreview.isCancelled && updatedCanInteract) {
                                    val pullLen = hypot(curPreview.pullDx, curPreview.pullDy).coerceAtLeast(1f)
                                    val dirX = -curPreview.pullDx / pullLen
                                    val dirY = -curPreview.pullDy / pullLen
                                    val speed = FootballConstants.MAX_SHOT_SPEED * (0.16f + 0.84f * curPreview.powerFraction)
                                    val (qx, qy) = FootballPhysicsEngine.quantizeVelocity(dirX * speed, dirY * speed)
                                    if (FootballPhysicsEngine.isValidShotMagnitude(qx, qy)) {
                                        updatedOnReleaseShot(chosenIdx, qx, qy)
                                    }
                                }
                            }
                        }
                ) {
                    drawFootballDynamicLayer(
                        viewport = viewport,
                        world = displayedWorld,
                        colorP1 = state.colorOf(FootballTeam.BOTTOM_ONE),
                        colorP2 = state.colorOf(FootballTeam.TOP_TWO),
                        activeTeam = state.activeTeam,
                        highlightTurnRings = canHumanInteract,
                        turnPulsePhase = turnPulse,
                        aimPreview = aimPreview,
                        sparks = sparks,
                        nowNs = animNowNs,
                        goalNetRippleSide = rippleTeam,
                        goalNetRippleStrength = rippleStrength,
                        jerseyPaint = jerseyPaint,
                        drawGoalRippleOverlay = true,
                        sprites = sprites
                    )
                }

                // Switch back to RTL for Persian overlay pills & banners
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = state.phase == FootballPhase.PLAYING &&
                                state.isKickoffTurn &&
                                activeBannerFa == null &&
                                !isAnimatingShot &&
                                aimPreview == null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = FootballTablePalette.WalnutCard,
                                border = BorderStroke(1.2.dp, FootballTablePalette.BrassBright.copy(alpha = 0.85f)),
                                modifier = Modifier.testTag("football_kickoff_pill")
                            ) {
                                Text(
                                    text = "ضربه شروع • گل مستقیم حساب نمی‌شود",
                                    style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = FootballTablePalette.BrassBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (showFloatingPowerPill && aimPreview != null) {
                            val pct = (aimPreview.powerFraction * 100f).roundToInt()
                            val pctText = if (aimPreview.isCancelled) {
                                "رها کنید برای لغو"
                            } else {
                                "قدرت شوت: ${fbBidiIsolate("${PersianDigits.format(pct)}%")}"
                            }
                            val accent = if (aimPreview.isCancelled) {
                                FootballTablePalette.TextMutedWarm
                            } else {
                                fbPowerColor(aimPreview.powerFraction)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = FootballTablePalette.ObsidianPlaque,
                                border = BorderStroke(1.4.dp, accent),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp)
                                    .testTag("football_shot_power_pill")
                            ) {
                                Text(
                                    text = pctText,
                                    style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 11.5.sp, 14.sp, tabularNums = true),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (state.phase == FootballPhase.PLAYING && state.isGoldenGoal && activeBannerFa == null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xEE854D0E),
                                border = BorderStroke(1.4.dp, FootballTablePalette.BrassBright),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = "گل طلایی! اولین گل قهرمان است ⚡",
                                    style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = FootballTablePalette.IvoryCream,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = activeBannerFa != null && state.phase != FootballPhase.MATCH_FINISHED,
                            enter = scaleIn(initialScale = 0.72f) + fadeIn(),
                            exit = scaleOut(targetScale = 0.85f) + fadeOut(),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            val bannerText = activeBannerFa.orEmpty()
                            Box(contentAlignment = Alignment.Center) {
                                if (activeBannerIsGoal) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_football_goal_burst),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(126.dp)
                                            .graphicsLayer {
                                                val scale = 0.96f + turnPulse * 0.14f
                                                scaleX = scale
                                                scaleY = scale
                                                alpha = 0.92f
                                            }
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = when {
                                        activeBannerIsGoal -> Color(0xF2063B28)
                                        activeBannerIsFoul -> Color(0xF25C2B09)
                                        else -> FootballTablePalette.WalnutCard
                                    },
                                    border = BorderStroke(
                                        width = 2.dp,
                                        color = when {
                                            activeBannerIsGoal -> FootballTablePalette.BrassBright
                                            activeBannerIsFoul -> Color(0xFFFBBF24)
                                            else -> FootballTablePalette.BrassMid
                                        }
                                    ),
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp)
                                        .testTag(if (activeBannerIsFoul) "football_foul_banner" else "football_goal_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (activeBannerIsFoul) {
                                            Icon(
                                                imageVector = Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = FootballTablePalette.BrassBright,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        } else if (activeBannerIsGoal) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_football_goal_burst),
                                                contentDescription = null,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                        Text(
                                            text = bannerText,
                                            style = if (activeBannerIsGoal) {
                                                fbTightTextStyle(MaterialTheme.typography.titleLarge, 20.sp, 26.sp)
                                            } else {
                                                fbTightTextStyle(MaterialTheme.typography.titleSmall, 14.sp, 19.sp)
                                            },
                                            fontWeight = FontWeight.Black,
                                            color = FootballTablePalette.BrassBright,
                                            textAlign = TextAlign.Center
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
}

@Composable
private fun FootballLandscapeSidePanel(
    state: FootballMatchState,
    turnLabel: String,
    isSoundMuted: Boolean,
    aimPreview: FootballAimPreview?,
    canHumanInteract: Boolean,
    onToggleMute: () -> Unit,
    onResign: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p1Color = Color(state.colorOf(FootballTeam.BOTTOM_ONE).primaryArgb)
    val p2Color = Color(state.colorOf(FootballTeam.TOP_TWO).primaryArgb)
    val isP1Turn = state.activeTeam == FootballTeam.BOTTOM_ONE && state.phase == FootballPhase.PLAYING
    val isP2Turn = state.activeTeam == FootballTeam.TOP_TWO && state.phase == FootballPhase.PLAYING

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FootballTablePalette.WalnutCard,
        border = BorderStroke(1.6.dp, fbBrassBorderBrush()),
        modifier = modifier.testTag("football_scoreboard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top controls row — all unsized >= 48.dp M3 IconButtons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("football_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج",
                            tint = FootballTablePalette.BrassBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "فوتبال انگشتی",
                        style = fbTightTextStyle(MaterialTheme.typography.titleSmall, 14.sp, 18.sp),
                        fontWeight = FontWeight.Black,
                        color = FootballTablePalette.IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("football_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isSoundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "صدا",
                            tint = if (isSoundMuted) FootballTablePalette.TextMutedWarm else FootballTablePalette.EmeraldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (state.phase == FootballPhase.PLAYING) {
                        IconButton(
                            onClick = onResign,
                            modifier = Modifier.testTag("football_resign_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "انصراف",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Carved obsidian & brass scoreboard plaque
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FootballTablePalette.ObsidianPlaque,
                border = BorderStroke(1.2.dp, FootballTablePalette.BrassMid.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FootballTeamPlaqueChip(
                        name = state.displayNameOf(FootballTeam.BOTTOM_ONE),
                        teamColor = p1Color,
                        isTurn = isP1Turn,
                        isDashedRing = false,
                        modifier = Modifier.weight(1f)
                    )
                    FootballScorePill(
                        scoreP1 = state.scoreP1,
                        scoreP2 = state.scoreP2,
                        fontSizeSp = 22
                    )
                    FootballTeamPlaqueChip(
                        name = state.displayNameOf(FootballTeam.TOP_TWO),
                        teamColor = p2Color,
                        isTurn = isP2Turn,
                        isDashedRing = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Status badges: Turn label + Variant + Clock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FootballTablePalette.BrassMid.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, FootballTablePalette.BrassMid.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = state.config.variant.titleFa,
                        style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = FootballTablePalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = turnLabel,
                    style = fbTightTextStyle(MaterialTheme.typography.labelMedium, 12.sp, 16.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = FootballTablePalette.BrassBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .testTag("football_turn_label")
                )

                val remMs = state.remainingClockMs
                if (remMs != null) {
                    FootballClockBadge(remMs = remMs, isGoldenGoal = state.isGoldenGoal)
                }
            }

            // Tactical shot power gauge & concise Persian hint
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FootballTablePalette.WalnutCardInner,
                border = BorderStroke(1.dp, FootballTablePalette.BrassMid.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activeAim = aimPreview
                    val pct = if (activeAim != null && !activeAim.isCancelled) {
                        (activeAim.powerFraction * 100f).roundToInt()
                    } else {
                        0
                    }
                    val barColor = if (activeAim != null && !activeAim.isCancelled) {
                        fbPowerColor(activeAim.powerFraction)
                    } else {
                        FootballTablePalette.BrassMid
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (activeAim?.isCancelled == true) {
                                "رها کنید برای لغو"
                            } else {
                                "قدرت شوت"
                            },
                            style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp),
                            fontWeight = FontWeight.Bold,
                            color = FootballTablePalette.IvoryCream
                        )
                        Text(
                            text = fbBidiIsolate("${PersianDigits.format(pct)}%"),
                            style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 12.sp, 14.sp, tabularNums = true),
                            fontWeight = FontWeight.Black,
                            color = barColor,
                            modifier = Modifier.testTag("football_shot_power_pill")
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (activeAim != null && !activeAim.isCancelled) activeAim.powerFraction else 0f },
                        color = barColor,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = if (canHumanInteract) {
                            "مهره دارای حلقه طلایی را به عقب بکشید و رها کنید"
                        } else {
                            "منتظر اتمام حرکت باشید..."
                        },
                        style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 14.sp),
                        color = FootballTablePalette.TextMutedWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FootballPortraitScoreboardBar(
    state: FootballMatchState,
    turnLabel: String,
    isCompact: Boolean,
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
        shape = RoundedCornerShape(16.dp),
        color = FootballTablePalette.WalnutCard,
        border = BorderStroke(1.3.dp, fbBrassBorderBrush()),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("football_scoreboard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 2.dp else 6.dp, vertical = if (isCompact) 2.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 0.dp else 2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("football_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "خروج",
                        tint = FootballTablePalette.BrassBright,
                        modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                    )
                }

                FootballTeamPlaqueChip(
                    name = state.displayNameOf(FootballTeam.BOTTOM_ONE),
                    teamColor = p1Color,
                    isTurn = isP1Turn,
                    isDashedRing = false,
                    isCompact = isCompact,
                    modifier = Modifier.weight(1f)
                )

                FootballScorePill(
                    scoreP1 = state.scoreP1,
                    scoreP2 = state.scoreP2,
                    fontSizeSp = if (isCompact) 16 else 19
                )

                FootballTeamPlaqueChip(
                    name = state.displayNameOf(FootballTeam.TOP_TWO),
                    teamColor = p2Color,
                    isTurn = isP2Turn,
                    isDashedRing = true,
                    isCompact = isCompact,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("football_mute_button")
                ) {
                    Icon(
                        imageVector = if (isSoundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "صدا",
                        tint = if (isSoundMuted) FootballTablePalette.TextMutedWarm else FootballTablePalette.EmeraldBright,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FootballTablePalette.BrassMid.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = state.config.variant.titleFa,
                        style = fbTightTextStyle(MaterialTheme.typography.labelSmall, if (isCompact) 9.5.sp else 10.5.sp, 13.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = FootballTablePalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = turnLabel,
                    style = fbTightTextStyle(MaterialTheme.typography.labelSmall, if (isCompact) 10.sp else 11.5.sp, 14.sp),
                    fontWeight = FontWeight.Bold,
                    color = FootballTablePalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("football_turn_label")
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val remMs = state.remainingClockMs
                    if (remMs != null) {
                        FootballClockBadge(remMs = remMs, isGoldenGoal = state.isGoldenGoal)
                    }
                    if (state.phase == FootballPhase.PLAYING) {
                        IconButton(
                            onClick = onResign,
                            modifier = Modifier.testTag("football_resign_button")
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
private fun FootballTeamPlaqueChip(
    name: String,
    teamColor: Color,
    isTurn: Boolean,
    isDashedRing: Boolean,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isTurn) teamColor.copy(alpha = 0.28f) else Color.Transparent)
            .padding(horizontal = if (isCompact) 3.dp else 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isDashedRing) Arrangement.Start else Arrangement.End
    ) {
        if (isDashedRing) {
            FootballTeamDot(teamColor = teamColor, isTurn = isTurn, isDashed = true)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = name,
            style = fbTightTextStyle(MaterialTheme.typography.labelMedium, if (isCompact) 10.sp else 11.5.sp, 14.sp),
            fontWeight = if (isTurn) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = FootballTablePalette.IvoryCream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!isDashedRing) {
            Spacer(Modifier.width(4.dp))
            FootballTeamDot(teamColor = teamColor, isTurn = isTurn, isDashed = false)
        }
    }
}

@Composable
private fun FootballTeamDot(
    teamColor: Color,
    isTurn: Boolean,
    isDashed: Boolean
) {
    val borderCol = if (isTurn) FootballTablePalette.BrassBright else Color.White.copy(alpha = if (isDashed) 0.85f else 0.45f)
    Surface(
        shape = CircleShape,
        color = teamColor,
        border = BorderStroke(if (isDashed) 2.dp else 1.2.dp, borderCol),
        modifier = Modifier.size(12.dp)
    ) {}
}

@Composable
private fun FootballScorePill(
    scoreP1: Int,
    scoreP2: Int,
    fontSizeSp: Int
) {
    // Keep exact LTR score format ("۰ - ۰" / "۱ - ۰") without BiDi control chars inside football_score_text
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = FootballTablePalette.ObsidianPlaque,
            border = BorderStroke(1.3.dp, FootballTablePalette.BrassMid.copy(alpha = 0.85f)),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = "${PersianDigits.format(scoreP1)} - ${PersianDigits.format(scoreP2)}",
                style = fbTightTextStyle(
                    MaterialTheme.typography.titleMedium,
                    fontSizeSp.sp,
                    (fontSizeSp + 4).sp,
                    tabularNums = true
                ),
                fontWeight = FontWeight.Black,
                color = FootballTablePalette.BrassBright,
                maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("football_score_text")
            )
        }
    }
}

@Composable
private fun FootballClockBadge(
    remMs: Long,
    isGoldenGoal: Boolean
) {
    val totalSec = ((remMs + 999L) / 1000L).toInt().coerceAtLeast(0)
    val mm = totalSec / 60
    val ss = totalSec % 60
    val clockStr = fbBidiIsolate("${PersianDigits.format(mm)}:${PersianDigits.format(ss).padStart(2, '۰')}")
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (totalSec <= 15 && !isGoldenGoal) Color(0xFF991B1B) else FootballTablePalette.ObsidianPlaque,
        border = BorderStroke(1.dp, if (isGoldenGoal) FootballTablePalette.BrassBright else Color.White.copy(alpha = 0.22f))
    ) {
        Text(
            text = if (isGoldenGoal) "گل طلایی" else clockStr,
            style = fbTightTextStyle(MaterialTheme.typography.labelSmall, 10.5.sp, 13.sp, tabularNums = true),
            fontWeight = FontWeight.Bold,
            color = if (isGoldenGoal) FootballTablePalette.BrassBright else FootballTablePalette.IvoryCream,
            maxLines = 1,
            modifier = Modifier
                .padding(horizontal = 7.dp, vertical = 3.dp)
                .testTag("football_clock_text")
        )
    }
}

private fun fbPowerColor(fraction: Float): Color = when {
    fraction < 0.5f -> androidx.compose.ui.graphics.lerp(
        FootballTablePalette.EmeraldAccent,
        Color(0xFFF59E0B),
        fraction * 2f
    )
    else -> androidx.compose.ui.graphics.lerp(
        Color(0xFFF59E0B),
        Color(0xFFEF4444),
        (fraction - 0.5f) * 2f
    )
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
        FootballFinishReason.TIME_UP -> "تمام وقت! • پایان وقت قانونی ۲ دقیقه‌ای"
        FootballFinishReason.GOLDEN_GOAL -> "پیروزی با گل طلایی! ⚡"
        FootballFinishReason.RESIGNATION -> "انصراف حریف"
        null -> "پایان مسابقه"
    }
    val scoreline = fbBidiIsolate("${PersianDigits.format(state.scoreP1)} - ${PersianDigits.format(state.scoreP2)}")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("football_victory_overlay")
    ) {
        FootballSiblingModalOverlay(
            onDismiss = {},
            maxWidth = 440.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(FootballTablePalette.BrassMid.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = FootballTablePalette.BrassBright,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = "قهرمان مسابقه: $winnerName",
                    style = fbTightTextStyle(MaterialTheme.typography.titleLarge, 19.sp, 24.sp),
                    fontWeight = FontWeight.Black,
                    color = FootballTablePalette.BrassBright,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "$reasonFa • ${state.config.variant.titleFa}",
                    style = fbTightTextStyle(MaterialTheme.typography.bodySmall, 12.5.sp, 17.sp),
                    color = FootballTablePalette.EmeraldBright,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FootballTablePalette.ObsidianPlaque,
                    border = BorderStroke(1.2.dp, FootballTablePalette.BrassMid.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${state.displayNameOf(FootballTeam.BOTTOM_ONE)}  $scoreline  ${state.displayNameOf(FootballTeam.TOP_TWO)}",
                        style = fbTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 20.sp, tabularNums = true),
                        fontWeight = FontWeight.ExtraBold,
                        color = FootballTablePalette.IvoryCream,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExit,
                        border = BorderStroke(1.4.dp, FootballTablePalette.BrassMid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("football_victory_exit_button")
                    ) {
                        Text(
                            text = "خروج",
                            color = FootballTablePalette.BrassBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onRematch,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FootballTablePalette.EmeraldAccent,
                            contentColor = Color(0xFF042F1F)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("football_rematch_button")
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "دست دوباره",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
