package com.example.ui.battleship

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.GameAnimationSpeed
import com.example.game.battleship.BattleshipBoardState
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipMatchState
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipRulesEngine
import com.example.game.battleship.BattleshipShipSpec
import com.example.game.battleship.BattleshipShotOutcome
import com.example.game.battleship.CellShotState
import com.example.game.battleship.GridCell
import com.example.game.battleship.PlacedShip
import com.example.game.battleship.ShipOrientation
import com.example.game.battleship.SonarPingResult
import com.example.game.battleship.fleetSpecs
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import kotlin.math.floor
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * صفحه گیم‌پلی غیرقابل اسکرول بازی #۱۸: «نبرد دریایی» — نسخه فیزیکی میز فرماندهی دریایی (Phase 70).
 *
 * - حالت افقی (Landscape): کنسول دوصفحه‌ای هم‌زمان (رادار حمله دشمن + نقشه ناوگان خود) + نوار فرماندهی تاکتیکی
 * - حالت عمودی (Portrait) و صفحه‌های فشرده: چیدمان کاملاً واکنش‌گرا با جدول مربعی خودکار و بدون برش
 * - پشتیبانی کامل از Solo-AI، Pass-and-Play (با محرمانگی سخت‌گیرانه ناوگان) و LAN Multiplayer
 */
@Composable
fun BattleshipGameplayScreen(
    state: BattleshipMatchState,
    localPlayerId: PlayerId?,
    isPassAndPlay: Boolean = false,
    isSoloAi: Boolean = false,
    isBotThinking: Boolean = false,
    soundEnabled: Boolean = true,
    onSubmitPlacement: (List<PlacedShip>) -> Unit = {},
    onFireShot: (row: Int, col: Int) -> Unit = { _, _ -> },
    onFireSalvo: (targets: List<GridCell>) -> Unit = {},
    onUseSonar: (centerRow: Int, centerCol: Int) -> Unit = { _, _ -> },
    onResign: () -> Unit = {},
    onRematch: () -> Unit = {},
    onExit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Defense-in-depth redaction: never display unsunk enemy ships in the UI
    val viewerId = when {
        state.phase == BattleshipPhase.MATCH_FINISHED -> localPlayerId
        isPassAndPlay && state.phase == BattleshipPhase.PLACEMENT -> {
            when {
                !state.boardOf(state.playerOneId).isReady -> state.playerOneId
                !state.boardOf(state.playerTwoId).isReady -> state.playerTwoId
                else -> state.activePlayerId
            }
        }
        isPassAndPlay -> state.activePlayerId
        else -> localPlayerId
    }
    val safeState = remember(state, viewerId) { state.redactedForViewer(viewerId) }
    val ownId = viewerId?.takeIf { safeState.isParticipant(it) } ?: safeState.playerOneId
    val enemyId = safeState.opponentOf(ownId) ?: safeState.playerTwoId
    val ownBoard = safeState.boardOf(ownId)
    val enemyBoard = safeState.boardOf(enemyId)
    val isMyTurn = safeState.phase == BattleshipPhase.BATTLE && safeState.activePlayerId == ownId && !isBotThinking
    val isFinished = safeState.phase == BattleshipPhase.MATCH_FINISHED
    val didWin = isFinished && safeState.winnerPlayerId == ownId

    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val density = LocalDensity.current
    val resources = LocalContext.current.resources
    val sprites = remember(resources) {
        BattleshipSpriteAssets(
            hitExplosion = ImageBitmap.imageResource(resources, R.drawable.ic_bs_hit_explosion),
            missSplash = ImageBitmap.imageResource(resources, R.drawable.ic_bs_miss_splash),
            radarPing = ImageBitmap.imageResource(resources, R.drawable.ic_bs_radar_ping),
        )
    }
    val speedScale = when (animSpeed) {
        GameAnimationSpeed.SLOW -> 1.35f
        GameAnimationSpeed.NORMAL -> 1.0f
        GameAnimationSpeed.FAST -> 0.65f
    }
    val haptics = rememberTabletopHaptics()

    // Shared ambient ocean shimmer & radar sweep (disabled when animations are off or instantForTests)
    val wavePhase = if (animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "ocean_wave")
        val value by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (5200 * speedScale).toInt().coerceAtLeast(2400), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ocean_wave_phase"
        )
        value
    } else {
        0f
    }

    // Combat feedback state (impact bursts, expanding splash ripple, hit shake, sunk banner, SFX & haptics)
    val shakeX = remember { Animatable(0f) }
    var burstTrigger by remember { mutableStateOf<Long?>(null) }
    var burstCell by remember { mutableStateOf<GridCell?>(null) }
    var burstStyle by remember { mutableStateOf(ImpactBurstStyle.WATER_SPLASH) }
    var burstOnOwnBoard by remember { mutableStateOf(false) }
    var bonusPopupTrigger by remember { mutableStateOf<Long?>(null) }
    var sunkBannerText by remember { mutableStateOf<String?>(null) }
    var lastHandledEventSeq by remember { mutableLongStateOf(safeState.lastEvent?.sequenceNumber ?: 0L) }
    var showOwnFleetPeek by remember { mutableStateOf(false) }
    var showResignDialog by remember { mutableStateOf(false) }

    LaunchedEffect(safeState.lastEvent?.sequenceNumber) {
        val ev = safeState.lastEvent ?: return@LaunchedEffect
        if (ev.sequenceNumber <= lastHandledEventSeq) return@LaunchedEffect
        lastHandledEventSeq = ev.sequenceNumber

        if (ev.sonarPing != null) {
            GameSfxSynthesizer.play(GameSfxCue.SONAR_PING, enabled = soundEnabled)
            haptics.lightTap()
            return@LaunchedEffect
        }
        if (ev.shots.isEmpty()) return@LaunchedEffect

        val anySunk = ev.shots.firstOrNull { it.outcome == BattleshipShotOutcome.SUNK }
        val anyHit = ev.shots.firstOrNull {
            it.outcome == BattleshipShotOutcome.HIT || it.outcome == BattleshipShotOutcome.SUNK
        }
        val primaryShot = anySunk ?: anyHit ?: ev.shots.first()

        burstCell = primaryShot.cell
        burstOnOwnBoard = ev.targetPlayerId == ownId
        burstStyle = if (anyHit != null) ImpactBurstStyle.EXPLOSION else ImpactBurstStyle.WATER_SPLASH
        burstTrigger = ev.sequenceNumber

        if (anyHit != null) {
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION, enabled = soundEnabled)
            haptics.accentPulse()
            if (ev.bonusTurnGranted && ev.actorPlayerId == ownId) {
                bonusPopupTrigger = ev.sequenceNumber
            }
            if (animationsEnabled) {
                val peakPx = with(density) { 3.dp.toPx() }
                val stepMs = (36 * speedScale).toInt().coerceAtLeast(18)
                for (factor in listOf(-1f, 1f, -0.65f, 0.65f, -0.3f, 0f)) {
                    shakeX.animateTo(peakPx * factor, tween(durationMillis = stepMs))
                }
            }
        } else {
            GameSfxSynthesizer.play(GameSfxCue.WATER_SPLASH, enabled = soundEnabled)
            haptics.lightTap()
        }

        if (anySunk?.sunkShipType != null) {
            val prefix = if (ev.targetPlayerId == ownId) "کشتی شما: " else ""
            sunkBannerText = "$prefix${anySunk.sunkShipType.titleFa} غرق شد!"
            val holdMs = if (GamePacingConfig.instantForTests) 0L else (2100 * speedScale).toLong()
            if (holdMs > 0L) delay(holdMs)
            sunkBannerText = null
        }
    }

    LaunchedEffect(isFinished) {
        if (isFinished && didWin) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
            haptics.accentPulse()
        }
    }

    BattleshipTableShell(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = shakeX.value }
            .testTag("battleship_screen")
    ) {
        when (safeState.phase) {
            BattleshipPhase.PLACEMENT -> {
                BattleshipPlacementView(
                    state = safeState,
                    ownBoard = ownBoard,
                    ownName = safeState.displayNameOf(ownId),
                    enemyName = safeState.displayNameOf(enemyId),
                    wavePhase = wavePhase,
                    animationsEnabled = animationsEnabled,
                    soundEnabled = soundEnabled,
                    onLightTap = { haptics.lightTap() },
                    onAccentTap = { haptics.accentPulse() },
                    onSubmitPlacement = onSubmitPlacement,
                    onExit = onExit
                )
            }
            BattleshipPhase.BATTLE, BattleshipPhase.MATCH_FINISHED -> {
                BattleshipBattleView(
                    state = safeState,
                    ownId = ownId,
                    enemyId = enemyId,
                    ownBoard = ownBoard,
                    enemyBoard = enemyBoard,
                    isMyTurn = isMyTurn,
                    isPassAndPlay = isPassAndPlay,
                    isSoloAi = isSoloAi,
                    isBotThinking = isBotThinking,
                    isFinished = isFinished,
                    wavePhase = wavePhase,
                    animationsEnabled = animationsEnabled,
                    speedScale = speedScale,
                    soundEnabled = soundEnabled,
                    burstTrigger = if (!burstOnOwnBoard) burstTrigger else null,
                    burstCell = if (!burstOnOwnBoard) burstCell else null,
                    ownBurstTrigger = if (burstOnOwnBoard) burstTrigger else null,
                    ownBurstCell = if (burstOnOwnBoard) burstCell else null,
                    burstStyle = burstStyle,
                    ownBoardHitFlash = burstOnOwnBoard && burstTrigger != null && burstStyle == ImpactBurstStyle.EXPLOSION,
                    bonusPopupTrigger = bonusPopupTrigger,
                    sunkBannerText = sunkBannerText,
                    sprites = sprites,
                    onLightTap = { haptics.lightTap() },
                    onFireShot = onFireShot,
                    onFireSalvo = onFireSalvo,
                    onUseSonar = onUseSonar,
                    onOpenOwnFleetPeek = { showOwnFleetPeek = true },
                    onRequestResign = { showResignDialog = true },
                    onExit = onExit
                )
            }
        }

        // Victory celebration confetti
        ConfettiCannonOverlay(active = isFinished && didWin && animationsEnabled)

        // Compact Landscape-safe Naval Victory Modal
        if (isFinished) {
            BattleshipVictoryDialog(
                state = safeState,
                ownId = ownId,
                isPassAndPlay = isPassAndPlay,
                onRematch = onRematch,
                onExit = onExit
            )
        }

        // Enlarged Own-Fleet peek dialog (for Portrait/Compact)
        if (showOwnFleetPeek) {
            AlertDialog(
                onDismissRequest = { showOwnFleetPeek = false },
                containerColor = Color(0xF7071A2B),
                shape = RoundedCornerShape(20.dp),
                title = {
                    Text(
                        text = "ناوگان شما (${safeState.displayNameOf(ownId)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BattleshipPalette.TextIce
                    )
                },
                text = {
                    BattleshipBoardWithCoords(
                        gridSize = safeState.gridSize,
                        ships = ownBoard.ships,
                        sunkShips = ownBoard.sunkShips,
                        incomingShots = ownBoard.incomingShots,
                        sonarPings = emptyList(),
                        wavePhase = wavePhase,
                        revealShips = true,
                        showSonarSweep = false,
                        animationsEnabled = animationsEnabled,
                        sprites = sprites,
                        testTag = "battleship_own_peek_grid",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showOwnFleetPeek = false }) {
                        Text("بستن", color = BattleshipPalette.TextCyan, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showResignDialog) {
            AlertDialog(
                onDismissRequest = { showResignDialog = false },
                containerColor = Color(0xF7071A2B),
                shape = RoundedCornerShape(20.dp),
                title = {
                    Text(
                        text = "تسلیم در نبرد؟",
                        color = BattleshipPalette.TextIce,
                        fontWeight = FontWeight.Black
                    )
                },
                text = {
                    Text(
                        text = "اگر تسلیم شوید، ناوگان حریف پیروز این نبرد خواهد شد.",
                        color = BattleshipPalette.TextMist
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showResignDialog = false
                            onResign()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("تسلیم می‌شوم", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResignDialog = false }) {
                        Text("ادامه نبرد", color = BattleshipPalette.TextCyan)
                    }
                }
            )
        }
    }
}

@Composable
private fun BattleshipPlacementView(
    state: BattleshipMatchState,
    ownBoard: BattleshipBoardState,
    ownName: String,
    enemyName: String,
    wavePhase: Float,
    animationsEnabled: Boolean,
    soundEnabled: Boolean,
    onLightTap: () -> Unit,
    onAccentTap: () -> Unit,
    onSubmitPlacement: (List<PlacedShip>) -> Unit,
    onExit: () -> Unit
) {
    val gridSize = state.gridSize
    val specs = remember(state.config.variant) { state.config.variant.fleetSpecs() }
    val draftShips = remember(ownName, state.config.variant, state.config.noAdjacentShips) {
        mutableStateListOf<PlacedShip>().apply {
            addAll(
                if (ownBoard.isReady && ownBoard.ships.isNotEmpty()) {
                    ownBoard.ships
                } else {
                    BattleshipRulesEngine.generateRandomFleet(state.config, Random(System.nanoTime()))
                }
            )
        }
    }
    var selectedShipId by remember(ownName, state.config.variant) {
        mutableStateOf(specs.firstOrNull()?.id ?: 0)
    }
    var orientation by remember { mutableStateOf(ShipOrientation.HORIZONTAL) }
    var invalidHintFa by remember { mutableStateOf<String?>(null) }
    var previewGhostShip by remember { mutableStateOf<PlacedShip?>(null) }
    var previewGhostValid by remember { mutableStateOf(false) }

    val selectedSpec = specs.firstOrNull { it.id == selectedShipId } ?: specs.first()
    val isWaitingForOpponent = ownBoard.isReady
    val placedCount = draftShips.size
    val allPlaced = placedCount == specs.size

    // Clear invalid ghost flash shortly after showing
    LaunchedEffect(previewGhostShip, previewGhostValid) {
        if (previewGhostShip != null) {
            delay(if (GamePacingConfig.instantForTests) 10L else 850L)
            previewGhostShip = null
        }
    }

    val handleRotate: () -> Unit = {
        val current = draftShips.firstOrNull { it.id == selectedSpec.id }
        val nextOrient = orientation.toggled()
        if (current != null) {
            val others = draftShips.filterNot { it.id == current.id }
            val rotated = current.copy(orientation = nextOrient)
            if (BattleshipRulesEngine.canPlaceShip(gridSize, others, rotated, state.config.noAdjacentShips)) {
                val idx = draftShips.indexOfFirst { it.id == current.id }
                if (idx >= 0) draftShips[idx] = rotated
                orientation = nextOrient
                previewGhostShip = null
                invalidHintFa = null
                GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                onLightTap()
            } else {
                orientation = nextOrient
                previewGhostShip = rotated
                previewGhostValid = false
                invalidHintFa = "در این موقعیت فضای کافی برای چرخش نیست."
            }
        } else {
            orientation = nextOrient
            invalidHintFa = null
            GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
            onLightTap()
        }
    }

    val handleRandomize: () -> Unit = {
        val newFleet = BattleshipRulesEngine.generateRandomFleet(state.config, Random(System.nanoTime()))
        draftShips.clear()
        draftShips.addAll(newFleet)
        previewGhostShip = null
        invalidHintFa = null
        GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL, enabled = soundEnabled)
        onLightTap()
    }

    val handleClear: () -> Unit = {
        draftShips.clear()
        selectedShipId = specs.firstOrNull()?.id ?: 0
        previewGhostShip = null
        invalidHintFa = "تمام کشتی‌ها پاک شدند؛ هر کشتی را انتخاب و روی دریا قرار دهید."
        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
        onLightTap()
    }

    val handleReady: () -> Unit = {
        val error = BattleshipRulesEngine.validateFleetPlacement(state.config, draftShips.toList())
        if (error != null) {
            invalidHintFa = error
        } else {
            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
            onAccentTap()
            onSubmitPlacement(draftShips.toList())
        }
    }

    val handleCellTap: (GridCell) -> Unit = tap@{ cell ->
        if (isWaitingForOpponent) return@tap
        val existingAtCell = draftShips.firstOrNull { it.occupies(cell) }
        if (existingAtCell != null && existingAtCell.id != selectedShipId) {
            selectedShipId = existingAtCell.id
            orientation = existingAtCell.orientation
            previewGhostShip = null
            invalidHintFa = null
            GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
            onLightTap()
            return@tap
        }
        val others = draftShips.filterNot { it.id == selectedSpec.id }
        val candidate = PlacedShip(
            id = selectedSpec.id,
            type = selectedSpec.type,
            row = cell.row,
            col = cell.col,
            orientation = orientation
        )
        if (BattleshipRulesEngine.canPlaceShip(gridSize, others, candidate, state.config.noAdjacentShips)) {
            val idx = draftShips.indexOfFirst { it.id == selectedSpec.id }
            if (idx >= 0) draftShips[idx] = candidate else draftShips += candidate
            previewGhostShip = null
            invalidHintFa = null
            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
            onLightTap()
            // Auto-advance selection to next unplaced ship for smooth manual placement
            val nextUnplaced = specs.firstOrNull { s -> draftShips.none { it.id == s.id } }
            if (nextUnplaced != null) {
                selectedShipId = nextUnplaced.id
            }
        } else {
            previewGhostShip = candidate
            previewGhostValid = false
            invalidHintFa = if (state.config.noAdjacentShips) {
                "جای نامجاز! کشتی‌ها نباید روی هم یا چسبیده باشند."
            } else {
                "جای نامجاز! کشتی از صفحه خارج می‌شود یا هم‌پوشانی دارد."
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        val isLandscape = maxWidth >= maxHeight
        val isCompact = maxHeight < 560.dp || maxWidth < 360.dp

        if (isLandscape) {
            // Zero-scroll Landscape Placement Console: board left, ship dock + controls right
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("battleship_placement_landscape"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Main framed ocean chart
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    BattleshipBoardWithCoords(
                        gridSize = gridSize,
                        ships = draftShips,
                        sunkShips = emptyList(),
                        incomingShots = emptyMap(),
                        sonarPings = emptyList(),
                        wavePhase = wavePhase,
                        revealShips = true,
                        highlightedShipId = if (!isWaitingForOpponent) selectedShipId else null,
                        ghostShip = previewGhostShip,
                        ghostValid = previewGhostValid,
                        animationsEnabled = animationsEnabled,
                        onCellTap = handleCellTap,
                        testTag = "battleship_placement_grid"
                    )
                }

                // Right tactical setup rail
                Column(
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                        .navalCommandFrame(cornerRadius = 14.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onExit, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "خروج",
                                tint = BattleshipPalette.TextIce,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "چیدمان • $ownName",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black,
                                color = BattleshipPalette.GoldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.config.variant.titleFa} • ${battleshipBidiIsolate("${PersianDigits.format(placedCount)}/${PersianDigits.format(specs.size)}")}",
                                fontSize = 9.5.sp,
                                color = BattleshipPalette.TextCyan,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.size(32.dp))
                    }

                    if (isWaitingForOpponent) {
                        WaitingForOpponentBanner(enemyName = enemyName)
                    } else {
                        Text(
                            text = invalidHintFa ?: "کشتی را انتخاب کرده و روی دریا لمس کنید.",
                            fontSize = 9.5.sp,
                            color = if (invalidHintFa != null) Color(0xFFFCA5A5) else BattleshipPalette.TextMist,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Ship Dock List (zero scroll, compact silhouette rows)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            specs.forEach { spec ->
                                val isSelected = spec.id == selectedShipId
                                val isPlaced = draftShips.any { it.id == spec.id }
                                PlacementShipRowCard(
                                    spec = spec,
                                    isSelected = isSelected,
                                    isPlaced = isPlaced,
                                    onClick = {
                                        selectedShipId = spec.id
                                        draftShips.firstOrNull { it.id == spec.id }?.let {
                                            orientation = it.orientation
                                        }
                                        previewGhostShip = null
                                        invalidHintFa = null
                                        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                                        onLightTap()
                                    }
                                )
                            }
                        }

                        // Compact tactile Rotate / Auto-Place / Clear row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CompactNavalButton(
                                text = "چرخش",
                                icon = Icons.AutoMirrored.Filled.RotateRight,
                                containerColor = Color(0xFF0284C7),
                                onClick = handleRotate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_rotate_button")
                            )
                            CompactNavalButton(
                                text = "تصادفی",
                                icon = Icons.Filled.Casino,
                                containerColor = Color(0xFF6D28D9),
                                onClick = handleRandomize,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_randomize_button")
                            )
                            CompactNavalButton(
                                text = "پاک",
                                icon = Icons.Filled.DeleteSweep,
                                containerColor = Color(0xFF475569),
                                onClick = handleClear,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("battleship_clear_button")
                            )
                        }

                        BeveledGameButton(
                            text = "آماده نبرد",
                            icon = Icons.Filled.Anchor,
                            enabled = allPlaced,
                            topColor = BattleshipPalette.SonarGreen,
                            bottomLipColor = BattleshipPalette.SonarGreenDeep,
                            cornerRadius = 12.dp,
                            lipDepth = 4.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = handleReady,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battleship_ready_button")
                        )
                    }
                }
            }
        } else {
            // Portrait & Compact Placement Layout (zero nested scroll traps)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.size(if (isCompact) 32.dp else 40.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "خروج",
                            tint = BattleshipPalette.TextIce,
                            modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "چیدمان ناوگان • $ownName",
                            fontSize = if (isCompact) 12.5.sp else 15.sp,
                            fontWeight = FontWeight.Black,
                            color = BattleshipPalette.GoldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(state.config.variant.titleFa)
                                if (state.config.noAdjacentShips) append(" • بدون چسبیدن")
                                append(" • ")
                                append(battleshipBidiIsolate("${PersianDigits.format(placedCount)}/${PersianDigits.format(specs.size)}"))
                            },
                            fontSize = if (isCompact) 9.sp else 10.5.sp,
                            color = BattleshipPalette.TextCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.size(if (isCompact) 32.dp else 40.dp))
                }

                if (isWaitingForOpponent) {
                    WaitingForOpponentBanner(enemyName = enemyName)
                } else {
                    Text(
                        text = invalidHintFa ?: "کشتی را انتخاب کنید، روی دریا لمس کنید یا بچرخانید.",
                        fontSize = if (isCompact) 9.sp else 10.5.sp,
                        color = if (invalidHintFa != null) Color(0xFFFCA5A5) else BattleshipPalette.TextMist,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BattleshipBoardWithCoords(
                        gridSize = gridSize,
                        ships = draftShips,
                        sunkShips = emptyList(),
                        incomingShots = emptyMap(),
                        sonarPings = emptyList(),
                        wavePhase = wavePhase,
                        revealShips = true,
                        highlightedShipId = if (!isWaitingForOpponent) selectedShipId else null,
                        ghostShip = previewGhostShip,
                        ghostValid = previewGhostValid,
                        animationsEnabled = animationsEnabled,
                        onCellTap = handleCellTap,
                        testTag = "battleship_placement_grid"
                    )
                }

                if (!isWaitingForOpponent) {
                    // Ship Dock Tray with top-down miniature silhouettes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 5.dp)
                    ) {
                        specs.forEach { spec ->
                            val isSelected = spec.id == selectedShipId
                            val isPlaced = draftShips.any { it.id == spec.id }
                            Surface(
                                selected = isSelected,
                                onClick = {
                                    selectedShipId = spec.id
                                    draftShips.firstOrNull { it.id == spec.id }?.let {
                                        orientation = it.orientation
                                    }
                                    previewGhostShip = null
                                    invalidHintFa = null
                                    GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                                    onLightTap()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> Color(0xFF0E4F7A)
                                    isPlaced -> Color(0xFF0A2A43)
                                    else -> Color(0xFF1F1622)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 0.9.dp,
                                    color = when {
                                        isSelected -> BattleshipPalette.GoldAccent
                                        isPlaced -> Color(0x447DD3FC)
                                        else -> Color(0x66F87171)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isCompact) 38.dp else 48.dp)
                                    .testTag("battleship_placement_ship_${spec.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = if (isCompact) 3.dp else 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    NavalShipSilhouette(
                                        type = spec.type,
                                        isSunk = !isPlaced,
                                        accentTint = if (isSelected) BattleshipPalette.GoldAccent else BattleshipPalette.TextCyan,
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .height(if (isCompact) 9.dp else 11.dp)
                                    )
                                    Spacer(modifier = Modifier.height(if (isCompact) 1.dp else 3.dp))
                                    Text(
                                        text = spec.type.shortTitleFa,
                                        fontSize = if (isCompact) 7.5.sp else 8.8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) BattleshipPalette.GoldAccent else BattleshipPalette.TextIce,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Tactile Rotate / Auto-Place / Clear controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                    ) {
                        if (isCompact) {
                            CompactNavalButton(
                                text = "چرخش",
                                icon = Icons.AutoMirrored.Filled.RotateRight,
                                containerColor = Color(0xFF0284C7),
                                onClick = handleRotate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_rotate_button")
                            )
                            CompactNavalButton(
                                text = "تصادفی",
                                icon = Icons.Filled.Casino,
                                containerColor = Color(0xFF6D28D9),
                                onClick = handleRandomize,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_randomize_button")
                            )
                            CompactNavalButton(
                                text = "پاک",
                                icon = Icons.Filled.DeleteSweep,
                                containerColor = Color(0xFF475569),
                                onClick = handleClear,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("battleship_clear_button")
                            )
                        } else {
                            BeveledGameButton(
                                text = "چرخاندن",
                                icon = Icons.AutoMirrored.Filled.RotateRight,
                                topColor = Color(0xFF0284C7),
                                bottomLipColor = Color(0xFF0369A1),
                                cornerRadius = 12.dp,
                                lipDepth = 4.dp,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                onClick = handleRotate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_rotate_button")
                            )
                            BeveledGameButton(
                                text = "تصادفی",
                                icon = Icons.Filled.Casino,
                                topColor = Color(0xFF7C3AED),
                                bottomLipColor = Color(0xFF5B21B6),
                                cornerRadius = 12.dp,
                                lipDepth = 4.dp,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                onClick = handleRandomize,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_randomize_button")
                            )
                            BeveledGameButton(
                                text = "پاک‌سازی",
                                icon = Icons.Filled.DeleteSweep,
                                topColor = Color(0xFF475569),
                                bottomLipColor = Color(0xFF1E293B),
                                cornerRadius = 12.dp,
                                lipDepth = 4.dp,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                onClick = handleClear,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("battleship_clear_button")
                            )
                        }
                    }

                    if (isCompact) {
                        CompactNavalButton(
                            text = "آماده نبرد",
                            icon = Icons.Filled.Anchor,
                            containerColor = BattleshipPalette.SonarGreen,
                            enabled = allPlaced,
                            height = 38.dp,
                            onClick = handleReady,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battleship_ready_button")
                        )
                    } else {
                        BeveledGameButton(
                            text = "آماده نبرد",
                            icon = Icons.Filled.Anchor,
                            enabled = allPlaced,
                            topColor = BattleshipPalette.SonarGreen,
                            bottomLipColor = BattleshipPalette.SonarGreenDeep,
                            onClick = handleReady,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battleship_ready_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaitingForOpponentBanner(enemyName: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E3A5C),
        border = BorderStroke(1.dp, BattleshipPalette.GridBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Filled.Radar,
                contentDescription = null,
                tint = BattleshipPalette.SonarEmerald,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "آماده است! در انتظار $enemyName...",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = BattleshipPalette.TextIce,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlacementShipRowCard(
    spec: BattleshipShipSpec,
    isSelected: Boolean,
    isPlaced: Boolean,
    onClick: () -> Unit
) {
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = when {
            isSelected -> Color(0xFF0E4F7A)
            isPlaced -> Color(0xFF0A2942)
            else -> Color(0xFF231620)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.9.dp,
            color = when {
                isSelected -> BattleshipPalette.GoldAccent
                isPlaced -> Color(0x447DD3FC)
                else -> Color(0x66F87171)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battleship_placement_ship_${spec.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = spec.type.titleFa,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                color = if (isSelected) BattleshipPalette.GoldAccent else BattleshipPalette.TextIce,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            NavalShipSilhouette(
                type = spec.type,
                isSunk = !isPlaced,
                accentTint = if (isSelected) BattleshipPalette.GoldAccent else BattleshipPalette.TextCyan,
                modifier = Modifier.size(width = (spec.type.length * 11 + 8).dp, height = 12.dp)
            )
        }
    }
}

@Composable
private fun CompactNavalButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 34.dp
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) containerColor else Color(0xFF475569).copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = modifier.height(height)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BattleshipBattleView(
    state: BattleshipMatchState,
    ownId: PlayerId,
    enemyId: PlayerId,
    ownBoard: BattleshipBoardState,
    enemyBoard: BattleshipBoardState,
    isMyTurn: Boolean,
    isPassAndPlay: Boolean,
    isSoloAi: Boolean,
    isBotThinking: Boolean,
    isFinished: Boolean,
    wavePhase: Float,
    animationsEnabled: Boolean,
    speedScale: Float,
    soundEnabled: Boolean,
    burstTrigger: Any?,
    burstCell: GridCell?,
    ownBurstTrigger: Any?,
    ownBurstCell: GridCell?,
    burstStyle: ImpactBurstStyle,
    ownBoardHitFlash: Boolean,
    bonusPopupTrigger: Any?,
    sunkBannerText: String?,
    sprites: BattleshipSpriteAssets,
    onLightTap: () -> Unit,
    onFireShot: (Int, Int) -> Unit,
    onFireSalvo: (List<GridCell>) -> Unit,
    onUseSonar: (Int, Int) -> Unit,
    onOpenOwnFleetPeek: () -> Unit,
    onRequestResign: () -> Unit,
    onExit: () -> Unit
) {
    val gridSize = state.gridSize
    val fleetTypes = state.config.variant.fleetTypes
    val isSalvo = state.config.variant.isSalvo
    val hasSonar = state.config.variant.sonarCharges > 0
    val requiredSalvo = state.currentSalvoCount(ownId)
    val queuedSalvo = remember(state.sequenceNumber, ownId) { mutableStateListOf<GridCell>() }
    var sonarModeActive by remember(state.sequenceNumber) { mutableStateOf(false) }
    var lockedTarget by remember(state.sequenceNumber) { mutableStateOf<GridCell?>(null) }

    val ownSunkTypes = remember(ownBoard.sunkShips) { ownBoard.sunkShips.map { it.type } }
    val enemySunkTypes = remember(enemyBoard.sunkShips) { enemyBoard.sunkShips.map { it.type } }

    val handleEnemyCellTap: (GridCell) -> Unit = tap@{ cell ->
        if (!isMyTurn || isFinished) return@tap
        if (sonarModeActive) {
            sonarModeActive = false
            onUseSonar(cell.row, cell.col)
            return@tap
        }
        if (enemyBoard.shotStateAt(cell, gridSize) != CellShotState.UNKNOWN) {
            return@tap
        }
        if (isSalvo) {
            if (cell in queuedSalvo) {
                queuedSalvo.remove(cell)
            } else if (queuedSalvo.size < requiredSalvo) {
                queuedSalvo.add(cell)
                GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                onLightTap()
            }
        } else {
            lockedTarget = cell
            onFireShot(cell.row, cell.col)
        }
    }

    val turnText = when {
        isFinished -> "پایان نبرد"
        isBotThinking -> "هدف‌گیری ربات..."
        isMyTurn && sonarModeActive -> "مرکز اسکن رادار ۳×۳"
        isMyTurn && isSalvo -> "رگبار ${battleshipBidiIsolate(PersianDigits.format(requiredSalvo))} شلیک"
        isMyTurn -> "نوبت شلیک شما"
        else -> "نوبت ${state.displayNameOf(state.activePlayerId)}"
    }

    val lastEventText = state.lastEvent?.summaryFa ?: "یک خانه روی دریای دشمن را لمس کنید."

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        val isLandscape = maxWidth >= maxHeight
        val isCompact = maxHeight < 560.dp || maxWidth < 360.dp

        if (isLandscape) {
            // Zero-scroll Landscape Dual-Board Naval Command Console
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("battleship_landscape_console"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Primary Interactive Board: Enemy Attack Radar
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BoardHeaderBadge(
                        title = "رادار حمله دشمن",
                        subtitle = state.displayNameOf(enemyId),
                        accent = if (isMyTurn) BattleshipPalette.SonarEmerald else Color(0xFFF87171)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        BattleshipBoardWithCoords(
                            gridSize = gridSize,
                            ships = enemyBoard.sunkShips,
                            sunkShips = enemyBoard.sunkShips,
                            incomingShots = enemyBoard.incomingShots,
                            sonarPings = enemyBoard.sonarPings,
                            wavePhase = wavePhase,
                            revealShips = false,
                            selectedSalvoTargets = queuedSalvo,
                            aimedCell = lockedTarget,
                            sonarMode = sonarModeActive,
                            showSonarSweep = true,
                            animationsEnabled = animationsEnabled,
                            speedScale = speedScale,
                            burstTrigger = burstTrigger,
                            burstCell = burstCell,
                            burstStyle = burstStyle,
                            sprites = sprites,
                            onCellTap = handleEnemyCellTap,
                            testTag = "battleship_enemy_grid"
                        )
                        BattleOverlayEffects(
                            bonusPopupTrigger = bonusPopupTrigger,
                            sunkBannerText = sunkBannerText
                        )
                    }
                }

                // Secondary Live Board: Own Fleet Sea Chart
                Column(
                    modifier = Modifier
                        .weight(0.88f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BoardHeaderBadge(
                        title = "ناوگان شما",
                        subtitle = state.displayNameOf(ownId),
                        accent = if (ownBoardHitFlash) Color(0xFFF97316) else BattleshipPalette.TextCyan
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        BattleshipBoardWithCoords(
                            gridSize = gridSize,
                            ships = ownBoard.ships,
                            sunkShips = ownBoard.sunkShips,
                            incomingShots = ownBoard.incomingShots,
                            sonarPings = emptyList(),
                            wavePhase = wavePhase,
                            revealShips = true,
                            showSonarSweep = false,
                            animationsEnabled = animationsEnabled,
                            speedScale = speedScale,
                            hitFlashFrame = ownBoardHitFlash,
                            burstTrigger = ownBurstTrigger,
                            burstCell = ownBurstCell,
                            burstStyle = burstStyle,
                            sprites = sprites,
                            testTag = "battleship_own_grid"
                        )
                    }
                }

                // Slim Tactical Command Strip
                Column(
                    modifier = Modifier
                        .width(194.dp)
                        .fillMaxHeight()
                        .navalCommandFrame(cornerRadius = 14.dp)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Top icons: Exit / Mode Badge / Resign
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onExit, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "خروج",
                                tint = BattleshipPalette.TextIce,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = when {
                                isPassAndPlay -> "فرمانده: ${state.displayNameOf(ownId)}"
                                isSoloAi -> "نبرد با هوش مصنوعی"
                                else -> "نبرد دریایی"
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BattleshipPalette.GoldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        if (!isFinished) {
                            IconButton(onClick = onRequestResign, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    Icons.Filled.Flag,
                                    contentDescription = "تسلیم",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(30.dp))
                        }
                    }

                    // Turn Beacon Pill
                    TurnBeaconPill(
                        text = turnText,
                        isMyTurn = isMyTurn,
                        isFinished = isFinished,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Dual Fleet Hull Trackers with mini warship silhouettes
                    BattleshipFleetTracker(
                        labelFa = "دشمن",
                        fleetTypes = fleetTypes,
                        sunkTypes = enemySunkTypes,
                        aliveTint = Color(0xFFF87171),
                        compact = false,
                        testTag = "battleship_fleet_tracker_enemy",
                        modifier = Modifier.fillMaxWidth()
                    )
                    BattleshipFleetTracker(
                        labelFa = "شما",
                        fleetTypes = fleetTypes,
                        sunkTypes = ownSunkTypes,
                        aliveTint = BattleshipPalette.GridBorder,
                        compact = false,
                        testTag = "battleship_fleet_tracker_own",
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Telemetry readout
                    LastEventPill(
                        text = lastEventText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    // Salvo or Sonar tactical trigger
                    when {
                        isSalvo -> {
                            BeveledGameButton(
                                text = "رگبار ${battleshipBidiIsolate("(${PersianDigits.format(queuedSalvo.size)}/${PersianDigits.format(requiredSalvo)})")}",
                                enabled = isMyTurn && queuedSalvo.size == requiredSalvo && requiredSalvo > 0,
                                topColor = Color(0xFFEA580C),
                                bottomLipColor = Color(0xFF9A3412),
                                cornerRadius = 11.dp,
                                lipDepth = 4.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                onClick = {
                                    val targets = queuedSalvo.toList()
                                    queuedSalvo.clear()
                                    onFireSalvo(targets)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("battleship_fire_salvo_button")
                            )
                        }
                        hasSonar -> {
                            SonarActionButton(
                                charges = ownBoard.sonarChargesRemaining,
                                active = sonarModeActive,
                                enabled = isMyTurn && ownBoard.sonarChargesRemaining > 0,
                                onClick = { sonarModeActive = !sonarModeActive },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            // Portrait & Compact Layout (zero nested scrolling, clean auto-sized board)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
            ) {
                // Compact Top Tactical HUD + Mini Own-Fleet Radar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.size(if (isCompact) 30.dp else 36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "خروج",
                            tint = BattleshipPalette.TextIce,
                            modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        TurnBeaconPill(
                            text = turnText,
                            isMyTurn = isMyTurn,
                            isFinished = isFinished
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            BattleshipFleetTracker(
                                labelFa = "دشمن",
                                fleetTypes = fleetTypes,
                                sunkTypes = enemySunkTypes,
                                aliveTint = Color(0xFFF87171),
                                compact = true,
                                testTag = "battleship_fleet_tracker_enemy",
                                modifier = Modifier.weight(1f)
                            )
                            BattleshipFleetTracker(
                                labelFa = "شما",
                                fleetTypes = fleetTypes,
                                sunkTypes = ownSunkTypes,
                                aliveTint = BattleshipPalette.GridBorder,
                                compact = true,
                                testTag = "battleship_fleet_tracker_own",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Tappable Live Mini Own-Fleet Radar Inset
                    Surface(
                        onClick = onOpenOwnFleetPeek,
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF051C2F),
                        border = BorderStroke(
                            width = if (ownBoardHitFlash) 2.2.dp else 1.2.dp,
                            color = if (ownBoardHitFlash) Color(0xFFF97316) else BattleshipPalette.BrassMid
                        ),
                        modifier = Modifier
                            .size(if (isCompact) 48.dp else 58.dp)
                            .testTag("battleship_mini_own_radar")
                    ) {
                        BattleshipBoardCanvas(
                            gridSize = gridSize,
                            ships = ownBoard.ships,
                            sunkShips = ownBoard.sunkShips,
                            incomingShots = ownBoard.incomingShots,
                            sonarPings = emptyList(),
                            wavePhase = wavePhase,
                            revealShips = true,
                            isMini = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Primary large Enemy Ocean Attack Radar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BattleshipBoardWithCoords(
                        gridSize = gridSize,
                        ships = enemyBoard.sunkShips,
                        sunkShips = enemyBoard.sunkShips,
                        incomingShots = enemyBoard.incomingShots,
                        sonarPings = enemyBoard.sonarPings,
                        wavePhase = wavePhase,
                        revealShips = false,
                        selectedSalvoTargets = queuedSalvo,
                        aimedCell = lockedTarget,
                        sonarMode = sonarModeActive,
                        showSonarSweep = true,
                        animationsEnabled = animationsEnabled,
                        speedScale = speedScale,
                        burstTrigger = burstTrigger,
                        burstCell = burstCell,
                        burstStyle = burstStyle,
                        sprites = sprites,
                        onCellTap = handleEnemyCellTap,
                        testTag = "battleship_enemy_grid"
                    )
                    BattleOverlayEffects(
                        bonusPopupTrigger = bonusPopupTrigger,
                        sunkBannerText = sunkBannerText
                    )
                }

                // Bottom Tactical Action Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when {
                        isSalvo -> {
                            BeveledGameButton(
                                text = "شلیک رگبار ${battleshipBidiIsolate("(${PersianDigits.format(queuedSalvo.size)}/${PersianDigits.format(requiredSalvo)})")}",
                                enabled = isMyTurn && queuedSalvo.size == requiredSalvo && requiredSalvo > 0,
                                topColor = Color(0xFFEA580C),
                                bottomLipColor = Color(0xFF9A3412),
                                cornerRadius = 12.dp,
                                lipDepth = 4.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                onClick = {
                                    val targets = queuedSalvo.toList()
                                    queuedSalvo.clear()
                                    onFireSalvo(targets)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("battleship_fire_salvo_button")
                            )
                            IconButton(
                                onClick = { queuedSalvo.clear() },
                                enabled = queuedSalvo.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.Clear, contentDescription = "پاک کردن", tint = BattleshipPalette.TextIce)
                            }
                        }
                        hasSonar -> {
                            SonarActionButton(
                                charges = ownBoard.sonarChargesRemaining,
                                active = sonarModeActive,
                                enabled = isMyTurn && ownBoard.sonarChargesRemaining > 0,
                                onClick = { sonarModeActive = !sonarModeActive }
                            )
                            LastEventPill(
                                text = lastEventText,
                                compact = isCompact,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        else -> {
                            LastEventPill(
                                text = lastEventText,
                                compact = isCompact,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenOwnFleetPeek,
                        modifier = Modifier.size(if (isCompact) 32.dp else 38.dp)
                    ) {
                        Icon(
                            Icons.Filled.Visibility,
                            contentDescription = "دیدن ناوگان خود",
                            tint = BattleshipPalette.TextCyan,
                            modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                        )
                    }

                    if (!isFinished) {
                        IconButton(
                            onClick = onRequestResign,
                            modifier = Modifier.size(if (isCompact) 32.dp else 38.dp)
                        ) {
                            Icon(
                                Icons.Filled.Flag,
                                contentDescription = "تسلیم",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardHeaderBadge(
    title: String,
    subtitle: String,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = "$title • $subtitle",
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = BattleshipPalette.TextIce,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TurnBeaconPill(
    text: String,
    isMyTurn: Boolean,
    isFinished: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = when {
            isFinished -> Color(0xFF334155)
            isMyTurn -> Color(0xFF065F46)
            else -> Color(0xFF7C2D12)
        },
        border = BorderStroke(
            width = 1.1.dp,
            color = when {
                isFinished -> BattleshipPalette.SlateBorder
                isMyTurn -> Color(0xFF34D399)
                else -> Color(0xFFFB923C)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isFinished -> Color(0xFF94A3B8)
                            isMyTurn -> Color(0xFF6EE7B7)
                            else -> Color(0xFFFDBA74)
                        }
                    )
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SonarActionButton(
    charges: Int,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = active,
        enabled = enabled,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) Color(0xFF0E7490) else Color(0xFF092A44),
        border = BorderStroke(
            width = if (active) 1.8.dp else 1.dp,
            color = if (charges > 0) BattleshipPalette.SonarEmerald else Color(0x4464748B)
        ),
        modifier = modifier
            .heightIn(min = 42.dp)
            .testTag("battleship_sonar_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Filled.Radar,
                contentDescription = null,
                tint = if (charges > 0) Color(0xFF67E8F9) else Color(0xFF64748B),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "سونار ${battleshipBidiIsolate("(${PersianDigits.format(charges)})")}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (charges > 0) BattleshipPalette.TextIce else Color(0xFF94A3B8),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BattleOverlayEffects(
    bonusPopupTrigger: Any?,
    sunkBannerText: String?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        FloatingDeltaPopup(
            text = "شلیک دوباره!",
            trigger = bonusPopupTrigger,
            positive = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
        )

        AnimatedVisibility(
            visible = sunkBannerText != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xEE7F1D1D),
                border = BorderStroke(2.dp, BattleshipPalette.GoldAccent),
                modifier = Modifier.testTag("battleship_sunk_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bs_sunk_medal),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = sunkBannerText.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFF7ED)
                    )
                }
            }
        }
    }
}

@Composable
private fun LastEventPill(
    text: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = Color(0xCC061E33),
        border = BorderStroke(0.9.dp, Color(0x387DD3FC)),
        modifier = modifier.heightIn(min = if (compact) 34.dp else 42.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = text,
                fontSize = if (compact) 9.sp else 10.5.sp,
                color = BattleshipPalette.TextIce,
                maxLines = if (compact) 1 else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BattleshipBoardWithCoords(
    gridSize: Int,
    ships: List<PlacedShip>,
    sunkShips: List<PlacedShip>,
    incomingShots: Map<Int, CellShotState>,
    sonarPings: List<SonarPingResult>,
    wavePhase: Float,
    revealShips: Boolean,
    highlightedShipId: Int? = null,
    ghostShip: PlacedShip? = null,
    ghostValid: Boolean = false,
    selectedSalvoTargets: List<GridCell> = emptyList(),
    aimedCell: GridCell? = null,
    sonarMode: Boolean = false,
    showSonarSweep: Boolean = false,
    hitFlashFrame: Boolean = false,
    animationsEnabled: Boolean = true,
    speedScale: Float = 1f,
    burstTrigger: Any? = null,
    burstCell: GridCell? = null,
    burstStyle: ImpactBurstStyle = ImpactBurstStyle.WATER_SPLASH,
    sprites: BattleshipSpriteAssets = BattleshipSpriteAssets(),
    onCellTap: ((GridCell) -> Unit)? = null,
    testTag: String,
    modifier: Modifier = Modifier
) {
    // Strictly LTR coordinate headers (A..J) and rows (1..10) inside the Persian RTL UI
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
        ) {
            val boardSide = minOf(maxWidth, maxHeight)
            val labelSize = (boardSide * 0.068f).coerceIn(14.dp, 20.dp)
            val framePad = 5.dp
            val innerSide = (boardSide - framePad * 2f).coerceAtLeast(80.dp)
            val gridSide = (innerSide - labelSize).coerceAtLeast(60.dp)

            Column(
                modifier = Modifier
                    .size(boardSide)
                    .navalCommandFrame(
                        cornerRadius = 14.dp,
                        accentBorderColor = if (sonarMode) {
                            BattleshipPalette.SonarEmerald
                        } else {
                            BattleshipPalette.BrassMid.copy(alpha = 0.78f)
                        },
                        hitFlash = hitFlashFrame
                    )
                    .padding(framePad)
            ) {
                // Top strictly-LTR column labels A..J
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(labelSize)
                ) {
                    Spacer(modifier = Modifier.width(labelSize))
                    for (c in 0 until gridSize) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("battleship_col_label_$c"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = BattleshipConstants.COLUMN_LABELS.getOrElse(c) { "" },
                                fontSize = if (boardSide < 240.dp) 7.5.sp else 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BattleshipPalette.BrassLight.copy(alpha = 0.92f),
                                maxLines = 1
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Left strictly-LTR row numbers 1..10
                    Column(
                        modifier = Modifier
                            .width(labelSize)
                            .fillMaxHeight()
                    ) {
                        for (r in 0 until gridSize) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("battleship_row_label_$r"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = PersianDigits.format(r + 1),
                                    fontSize = if (boardSide < 240.dp) 7.5.sp else 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BattleshipPalette.BrassLight.copy(alpha = 0.92f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(gridSide)
                            .clip(RoundedCornerShape(6.dp))
                            .testTag(testTag)
                    ) {
                        BattleshipBoardCanvas(
                            gridSize = gridSize,
                            ships = ships,
                            sunkShips = sunkShips,
                            incomingShots = incomingShots,
                            sonarPings = sonarPings,
                            wavePhase = wavePhase,
                            revealShips = revealShips,
                            highlightedShipId = highlightedShipId,
                            ghostShip = ghostShip,
                            ghostValid = ghostValid,
                            selectedSalvoTargets = selectedSalvoTargets,
                            aimedCell = aimedCell,
                            sonarMode = sonarMode,
                            showSonarSweep = showSonarSweep && animationsEnabled,
                            sprites = sprites,
                            onCellTap = onCellTap,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Sonar 3x3 numeric badges
                        val cellDp = gridSide / gridSize
                        sonarPings.forEach { ping ->
                            Box(
                                modifier = Modifier
                                    .padding(
                                        start = cellDp * ping.centerCol,
                                        top = cellDp * ping.centerRow
                                    )
                                    .size(cellDp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xEE0F766E),
                                    border = BorderStroke(1.2.dp, Color(0xFF67E8F9))
                                ) {
                                    Text(
                                        text = PersianDigits.format(ping.detectedShipCells),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        // Expanding water-ripple & impact burst anchored on struck cell
                        if (burstCell != null && burstTrigger != null && animationsEnabled) {
                            val burstSize: Dp = cellDp * 2.3f
                            val offsetX = cellDp * burstCell.col + (cellDp - burstSize) / 2f
                            val offsetY = cellDp * burstCell.row + (cellDp - burstSize) / 2f
                            Box(
                                modifier = Modifier.padding(
                                    start = offsetX.coerceAtLeast(0.dp),
                                    top = offsetY.coerceAtLeast(0.dp)
                                )
                            ) {
                                if (burstStyle == ImpactBurstStyle.WATER_SPLASH) {
                                    WaterRippleEffect(
                                        trigger = burstTrigger,
                                        size = burstSize,
                                        durationMs = (560 * speedScale).toInt().coerceAtLeast(240)
                                    )
                                }
                                ImpactBurstEffect(
                                    trigger = burstTrigger,
                                    style = burstStyle,
                                    size = burstSize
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
private fun WaterRippleEffect(
    trigger: Any?,
    size: Dp,
    durationMs: Int
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
    }
    if (progress.value >= 0.99f) return
    Canvas(modifier = Modifier.size(size)) {
        val t = progress.value
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val maxR = this.size.minDimension / 2f
        val alpha = (1f - t).coerceIn(0f, 1f)
        drawCircle(
            color = BattleshipPalette.MissRipple.copy(alpha = alpha * 0.72f),
            radius = maxR * (0.15f + 0.75f * t),
            center = center,
            style = Stroke(width = (3.5f * (1f - t)).coerceAtLeast(1f))
        )
        drawCircle(
            color = BattleshipPalette.MissRing.copy(alpha = alpha * 0.55f),
            radius = maxR * (0.05f + 0.52f * t),
            center = center,
            style = Stroke(width = (2.4f * (1f - t)).coerceAtLeast(1f))
        )
    }
}

@Composable
private fun BattleshipBoardCanvas(
    gridSize: Int,
    ships: List<PlacedShip>,
    sunkShips: List<PlacedShip>,
    incomingShots: Map<Int, CellShotState>,
    sonarPings: List<SonarPingResult>,
    wavePhase: Float,
    revealShips: Boolean,
    highlightedShipId: Int? = null,
    ghostShip: PlacedShip? = null,
    ghostValid: Boolean = false,
    selectedSalvoTargets: List<GridCell> = emptyList(),
    aimedCell: GridCell? = null,
    sonarMode: Boolean = false,
    showSonarSweep: Boolean = false,
    isMini: Boolean = false,
    sprites: BattleshipSpriteAssets = BattleshipSpriteAssets(),
    onCellTap: ((GridCell) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sunkIds = remember(sunkShips) { sunkShips.mapTo(HashSet()) { it.id } }
    val scratch = remember { BattleshipDrawScratch() }

    Canvas(
        modifier = modifier.let { base ->
            if (onCellTap != null) {
                base.pointerInput(gridSize, onCellTap) {
                    detectTapGestures { offset ->
                        val cellW = size.width.toFloat() / gridSize
                        val cellH = size.height.toFloat() / gridSize
                        val col = floor(offset.x / cellW).toInt().coerceIn(0, gridSize - 1)
                        val row = floor(offset.y / cellH).toInt().coerceIn(0, gridSize - 1)
                        onCellTap(GridCell(row, col))
                    }
                }
            } else base
        }
    ) {
        val cellSize = size.width / gridSize
        drawOceanGridBackdrop(
            gridSize = gridSize,
            wavePhase = wavePhase,
            highlightRadar = sonarMode,
            showSonarSweep = showSonarSweep,
            scratch = scratch,
            isMini = isMini
        )

        // Sonar 3x3 scan overlays
        sonarPings.forEach { ping ->
            val leftCol = (ping.centerCol - 1).coerceAtLeast(0)
            val rightCol = (ping.centerCol + 1).coerceAtMost(gridSize - 1)
            val topRow = (ping.centerRow - 1).coerceAtLeast(0)
            val bottomRow = (ping.centerRow + 1).coerceAtMost(gridSize - 1)
            drawRoundRect(
                color = if (ping.detectedShipCells > 0) Color(0x2A22D3EE) else Color(0x1864748B),
                topLeft = Offset(leftCol * cellSize, topRow * cellSize),
                size = Size((rightCol - leftCol + 1) * cellSize, (bottomRow - topRow + 1) * cellSize),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = if (ping.detectedShipCells > 0) Color(0xCC22D3EE) else Color(0x6694A3B8),
                topLeft = Offset(leftCol * cellSize, topRow * cellSize),
                size = Size((rightCol - leftCol + 1) * cellSize, (bottomRow - topRow + 1) * cellSize),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.8f)
            )
        }

        // Draw vessels (own intact ships or revealed sunk enemy ships)
        val shipsToDraw = if (revealShips) ships else sunkShips
        shipsToDraw.forEach { ship ->
            val sunk = ship.id in sunkIds
            drawWarshipHull(
                ship = ship,
                cellSize = cellSize,
                isSunk = sunk,
                isMini = isMini,
                scratch = scratch
            )
            if (highlightedShipId == ship.id && !isMini) {
                val w = if (ship.orientation == ShipOrientation.HORIZONTAL) ship.type.length * cellSize else cellSize
                val h = if (ship.orientation == ShipOrientation.VERTICAL) ship.type.length * cellSize else cellSize
                drawRoundRect(
                    color = BattleshipPalette.GoldAccent,
                    topLeft = Offset(ship.col * cellSize + 1f, ship.row * cellSize + 1f),
                    size = Size(w - 2f, h - 2f),
                    cornerRadius = CornerRadius(7f, 7f),
                    style = Stroke(width = 2.4f)
                )
            }
        }

        // Placement ghost preview (green valid / crimson invalid)
        if (ghostShip != null && !isMini) {
            drawWarshipHull(
                ship = ghostShip,
                cellSize = cellSize,
                isGhost = true,
                ghostValid = ghostValid,
                scratch = scratch
            )
        }

        // Draw bespoke .webp naval hit/miss markers (or procedural pegs on mini-radar/fallback)
        incomingShots.forEach { (idx, shotState) ->
            val cell = GridCell.fromIndex(idx, gridSize)
            val center = Offset((cell.col + 0.5f) * cellSize, (cell.row + 0.5f) * cellSize)
            when (shotState) {
                CellShotState.MISS -> drawMissMarker(
                    center = center,
                    cellSize = cellSize,
                    isMini = isMini,
                    missSplash = sprites.missSplash
                )
                CellShotState.CLEARED -> if (!isMini) drawClearedWaterDot(center, cellSize)
                CellShotState.HIT -> drawHitMarker(
                    center = center,
                    cellSize = cellSize,
                    isSunkCell = false,
                    isMini = isMini,
                    hitExplosion = sprites.hitExplosion
                )
                CellShotState.SUNK -> drawHitMarker(
                    center = center,
                    cellSize = cellSize,
                    isSunkCell = true,
                    isMini = isMini,
                    hitExplosion = sprites.hitExplosion
                )
                CellShotState.UNKNOWN -> Unit
            }
        }

        // Queued Salvo target reticles
        selectedSalvoTargets.forEach { target ->
            drawAimingReticle(
                topLeft = Offset(target.col * cellSize, target.row * cellSize),
                cellSize = cellSize,
                color = Color(0xFFFB923C),
                radarPing = sprites.radarPing
            )
        }

        // Last crosshair lock reticle
        if (aimedCell != null && selectedSalvoTargets.isEmpty()) {
            drawAimingReticle(
                topLeft = Offset(aimedCell.col * cellSize, aimedCell.row * cellSize),
                cellSize = cellSize,
                color = BattleshipPalette.GoldAccent,
                radarPing = sprites.radarPing
            )
        }
    }
}
