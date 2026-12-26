package com.example.ui.battleship

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.battleship.BattleshipBoardState
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipMatchState
import com.example.game.battleship.BattleshipPhase
import com.example.game.battleship.BattleshipRulesEngine
import com.example.game.battleship.BattleshipShipType
import com.example.game.battleship.BattleshipShotOutcome
import com.example.game.battleship.CellShotState
import com.example.game.battleship.GridCell
import com.example.game.battleship.PlacedShip
import com.example.game.battleship.ShipOrientation
import com.example.game.battleship.SonarPingResult
import com.example.game.battleship.fleetSpecs
import com.example.governance.PlayerId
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
 * صفحه گیم‌پلی غیرقابل اسکرول (Non-Scrolling) بازی #۱۸: «نبرد دریایی».
 *
 * از هر سه حالت تک‌نفره (Solo-AI)، دو نفره روی یک گوشی (Pass-and-Play با پرده حریم خصوصی)
 * و شبکه محلی (LAN با چیدمان هم‌زمان و محرمانگی کامل ناوگان حریف) پشتیبانی می‌کند.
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

    // Shared ambient ocean shimmer animation
    val infiniteTransition = rememberInfiniteTransition(label = "ocean_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ocean_wave_phase"
    )

    // Combat feedback state (impact bursts, screen shake, sunk banner, SFX)
    val shakeX = remember { Animatable(0f) }
    var burstTrigger by remember { mutableStateOf<Long?>(null) }
    var burstCell by remember { mutableStateOf<GridCell?>(null) }
    var burstStyle by remember { mutableStateOf(ImpactBurstStyle.WATER_SPLASH) }
    var burstOnOwnBoard by remember { mutableStateOf(false) }
    var bonusPopupTrigger by remember { mutableStateOf<Long?>(null) }
    var sunkBannerText by remember { mutableStateOf<String?>(null) }
    var lastHandledEventSeq by remember { mutableStateOf(safeState.lastEvent?.sequenceNumber ?: 0L) }
    var showOwnFleetPeek by remember { mutableStateOf(false) }
    var showResignDialog by remember { mutableStateOf(false) }

    LaunchedEffect(safeState.lastEvent?.sequenceNumber) {
        val ev = safeState.lastEvent ?: return@LaunchedEffect
        if (ev.sequenceNumber <= lastHandledEventSeq) return@LaunchedEffect
        lastHandledEventSeq = ev.sequenceNumber

        if (ev.sonarPing != null) {
            GameSfxSynthesizer.play(GameSfxCue.SONAR_PING, enabled = soundEnabled)
            return@LaunchedEffect
        }
        if (ev.shots.isEmpty()) return@LaunchedEffect

        val anySunk = ev.shots.firstOrNull { it.outcome == BattleshipShotOutcome.SUNK }
        val anyHit = ev.shots.firstOrNull { it.outcome == BattleshipShotOutcome.HIT || it.outcome == BattleshipShotOutcome.SUNK }
        val primaryShot = anySunk ?: anyHit ?: ev.shots.first()

        burstCell = primaryShot.cell
        burstOnOwnBoard = ev.targetPlayerId == ownId
        burstStyle = if (anyHit != null) ImpactBurstStyle.EXPLOSION else ImpactBurstStyle.WATER_SPLASH
        burstTrigger = ev.sequenceNumber

        if (anyHit != null) {
            GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION, enabled = soundEnabled)
            if (ev.bonusTurnGranted && ev.actorPlayerId == ownId) {
                bonusPopupTrigger = ev.sequenceNumber
            }
            if (!GamePacingConfig.instantForTests) {
                for (offset in listOf(-9f, 9f, -6f, 6f, -3f, 0f)) {
                    shakeX.animateTo(offset, tween(durationMillis = 36))
                }
            }
        } else {
            GameSfxSynthesizer.play(GameSfxCue.WATER_SPLASH, enabled = soundEnabled)
        }

        if (anySunk?.sunkShipType != null) {
            val prefix = if (ev.targetPlayerId == ownId) "کشتی شما: " else ""
            sunkBannerText = "$prefix${anySunk.sunkShipType.titleFa} غرق شد!"
            delay(if (GamePacingConfig.instantForTests) 10L else 2200L)
            sunkBannerText = null
        }
    }

    LaunchedEffect(isFinished) {
        if (isFinished && didWin) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        BattleshipPalette.DeepOceanTop,
                        BattleshipPalette.DeepOceanMid,
                        BattleshipPalette.DeepOceanBottom
                    )
                )
            )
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
                    soundEnabled = soundEnabled,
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
                    isBotThinking = isBotThinking,
                    isFinished = isFinished,
                    wavePhase = wavePhase,
                    soundEnabled = soundEnabled,
                    burstTrigger = if (!burstOnOwnBoard) burstTrigger else null,
                    burstCell = if (!burstOnOwnBoard) burstCell else null,
                    burstStyle = burstStyle,
                    ownBoardHitFlash = burstOnOwnBoard && burstTrigger != null && burstStyle == ImpactBurstStyle.EXPLOSION,
                    bonusPopupTrigger = bonusPopupTrigger,
                    sunkBannerText = sunkBannerText,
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
        ConfettiCannonOverlay(active = isFinished && didWin)

        // Post-match result dialog
        if (isFinished) {
            BattleshipFinishedOverlay(
                state = safeState,
                ownId = ownId,
                isPassAndPlay = isPassAndPlay,
                onRematch = onRematch,
                onExit = onExit
            )
        }

        // Enlarged Own-Fleet peek dialog
        if (showOwnFleetPeek) {
            AlertDialog(
                onDismissRequest = { showOwnFleetPeek = false },
                containerColor = Color(0xF7071A2B),
                shape = RoundedCornerShape(22.dp),
                title = {
                    Text(
                        text = "ناوگان شما (${safeState.displayNameOf(ownId)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFE0F2FE)
                    )
                },
                text = {
                    BattleshipBoardCanvas(
                        gridSize = safeState.gridSize,
                        ships = ownBoard.ships,
                        sunkShips = ownBoard.sunkShips,
                        incomingShots = ownBoard.incomingShots,
                        sonarPings = emptyList(),
                        wavePhase = wavePhase,
                        revealShips = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showOwnFleetPeek = false }) {
                        Text("بستن", color = Color(0xFF7DD3FC), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showResignDialog) {
            AlertDialog(
                onDismissRequest = { showResignDialog = false },
                containerColor = Color(0xF7071A2B),
                shape = RoundedCornerShape(22.dp),
                title = {
                    Text(
                        text = "تسلیم در نبرد؟",
                        color = Color(0xFFE0F2FE),
                        fontWeight = FontWeight.Black
                    )
                },
                text = {
                    Text(
                        text = "اگر تسلیم شوید، ناوگان حریف پیروز این نبرد خواهد شد.",
                        color = Color(0xFFBAE6FD)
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
                        Text("ادامه نبرد", color = Color(0xFF7DD3FC))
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
    soundEnabled: Boolean,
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

    val selectedSpec = specs.firstOrNull { it.id == selectedShipId } ?: specs.first()
    val isWaitingForOpponent = ownBoard.isReady

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "خروج", tint = Color(0xFFE0F2FE))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    text = "چیدمان ناوگان • $ownName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFE0F2FE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(state.config.variant.titleFa)
                        if (state.config.noAdjacentShips) append(" • بدون چسبیدن")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF7DD3FC)
                )
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        if (isWaitingForOpponent) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0E3A5C),
                border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Radar, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ناوگان شما آماده است! در انتظار آماده شدن $enemyName...",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE0F2FE),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                text = invalidHintFa ?: "کشتی موردنظر را انتخاب کنید، روی دریا لمس کنید یا بچرخانید.",
                style = MaterialTheme.typography.labelMedium,
                color = if (invalidHintFa != null) Color(0xFFFCA5A5) else Color(0xFFBAE6FD),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Interactive placement board (centered, non-scrolling)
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
                onCellTap = { cell ->
                    if (isWaitingForOpponent) return@BattleshipBoardWithCoords
                    val existingAtCell = draftShips.firstOrNull { it.occupies(cell) }
                    if (existingAtCell != null && existingAtCell.id != selectedShipId) {
                        selectedShipId = existingAtCell.id
                        orientation = existingAtCell.orientation
                        invalidHintFa = null
                        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                        return@BattleshipBoardWithCoords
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
                        invalidHintFa = null
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                    } else {
                        invalidHintFa = if (state.config.noAdjacentShips) {
                            "جای نامجاز! کشتی‌ها نباید روی هم یا چسبیده باشند."
                        } else {
                            "جای نامجاز! کشتی از صفحه خارج می‌شود یا هم‌پوشانی دارد."
                        }
                    }
                },
                testTag = "battleship_placement_grid"
            )
        }

        // Ship dock tray
        if (!isWaitingForOpponent) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                specs.forEach { spec ->
                    val isSelected = spec.id == selectedShipId
                    Surface(
                        selected = isSelected,
                        onClick = {
                            selectedShipId = spec.id
                            draftShips.firstOrNull { it.id == spec.id }?.let {
                                orientation = it.orientation
                            }
                            invalidHintFa = null
                            GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Color(0xFF0E4F7A) else Color(0xFF09243B),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) BattleshipPalette.GoldAccent else Color(0x337DD3FC)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(spec.type.length) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(RoundedCornerShape(1.5.dp))
                                            .background(if (isSelected) BattleshipPalette.GoldAccent else Color(0xFF7DD3FC))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = spec.type.shortTitleFa,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE0F2FE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Glossy Beveled Controls: Rotate, Randomize, Ready
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BeveledGameButton(
                    text = "چرخاندن",
                    icon = Icons.AutoMirrored.Filled.RotateRight,
                    topColor = Color(0xFF0284C7),
                    bottomLipColor = Color(0xFF0369A1),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = {
                        val current = draftShips.firstOrNull { it.id == selectedSpec.id }
                        val nextOrient = orientation.toggled()
                        if (current != null) {
                            val others = draftShips.filterNot { it.id == current.id }
                            val rotated = current.copy(orientation = nextOrient)
                            if (BattleshipRulesEngine.canPlaceShip(gridSize, others, rotated, state.config.noAdjacentShips)) {
                                val idx = draftShips.indexOfFirst { it.id == current.id }
                                if (idx >= 0) draftShips[idx] = rotated
                                orientation = nextOrient
                                invalidHintFa = null
                                GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                            } else {
                                invalidHintFa = "در این موقعیت فضای کافی برای چرخش کشتی نیست."
                            }
                        } else {
                            orientation = nextOrient
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("battleship_rotate_button")
                )
                BeveledGameButton(
                    text = "تصادفی",
                    icon = Icons.Filled.Casino,
                    topColor = Color(0xFF7C3AED),
                    bottomLipColor = Color(0xFF5B21B6),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = {
                        val newFleet = BattleshipRulesEngine.generateRandomFleet(state.config, Random(System.nanoTime()))
                        draftShips.clear()
                        draftShips.addAll(newFleet)
                        invalidHintFa = null
                        GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL, enabled = soundEnabled)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("battleship_randomize_button")
                )
            }

            BeveledGameButton(
                text = "آماده‌ام! شروع نبرد",
                icon = Icons.Filled.Anchor,
                topColor = Color(0xFF10B981),
                bottomLipColor = Color(0xFF047857),
                onClick = {
                    val error = BattleshipRulesEngine.validateFleetPlacement(state.config, draftShips.toList())
                    if (error != null) {
                        invalidHintFa = error
                    } else {
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP, enabled = soundEnabled)
                        onSubmitPlacement(draftShips.toList())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("battleship_ready_button")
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
    isBotThinking: Boolean,
    isFinished: Boolean,
    wavePhase: Float,
    soundEnabled: Boolean,
    burstTrigger: Any?,
    burstCell: GridCell?,
    burstStyle: ImpactBurstStyle,
    ownBoardHitFlash: Boolean,
    bonusPopupTrigger: Any?,
    sunkBannerText: String?,
    onFireShot: (Int, Int) -> Unit,
    onFireSalvo: (List<GridCell>) -> Unit,
    onUseSonar: (Int, Int) -> Unit,
    onOpenOwnFleetPeek: () -> Unit,
    onRequestResign: () -> Unit,
    onExit: () -> Unit
) {
    val gridSize = state.gridSize
    val isSalvo = state.config.variant.isSalvo
    val hasSonar = state.config.variant.sonarCharges > 0
    val requiredSalvo = state.currentSalvoCount(ownId)
    val queuedSalvo = remember(state.sequenceNumber, ownId) { mutableStateListOf<GridCell>() }
    var sonarModeActive by remember(state.sequenceNumber) { mutableStateOf(false) }
    var lockedTarget by remember(state.sequenceNumber) { mutableStateOf<GridCell?>(null) }

    val ownAlive = state.remainingAliveShips(ownId)
    val enemyAlive = state.remainingAliveShips(enemyId)
    val totalShips = state.config.variant.fleetTypes.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact Top Tactical HUD + Mini Own-Fleet Radar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onExit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "خروج", tint = Color(0xFFE0F2FE))
            }

            // Turn ribbon + fleet remaining counts
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isFinished -> Color(0xFF334155)
                        isMyTurn -> Color(0xFF065F46)
                        else -> Color(0xFF7C2D12)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isMyTurn) Color(0xFF34D399) else Color(0xFFFB923C)
                    )
                ) {
                    Text(
                        text = when {
                            isFinished -> "پایان نبرد"
                            isBotThinking -> "هدف‌گیری ربات..."
                            isMyTurn && sonarModeActive -> "مرکز اسکن رادار ۳×۳ را لمس کنید"
                            isMyTurn && isSalvo -> "نوبت شما • رگبار ${PersianDigits.format(requiredSalvo)} شلیک"
                            isMyTurn -> "نوبت شلیک شما"
                            else -> "نوبت ${state.displayNameOf(state.activePlayerId)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                // Fleet silhouette status counters
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FleetStatusCounter(
                        labelFa = "دشمن",
                        alive = enemyAlive,
                        total = totalShips,
                        color = Color(0xFFF87171)
                    )
                    FleetStatusCounter(
                        labelFa = "شما",
                        alive = ownAlive,
                        total = totalShips,
                        color = Color(0xFF38BDF8)
                    )
                }
            }

            // Tappable Mini Own-Fleet Radar Inset
            Surface(
                onClick = onOpenOwnFleetPeek,
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF051C2F),
                border = BorderStroke(
                    width = if (ownBoardHitFlash) 2.2.dp else 1.2.dp,
                    color = if (ownBoardHitFlash) Color(0xFFF97316) else Color(0xFF38BDF8)
                ),
                modifier = Modifier
                    .size(58.dp)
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

        // Main large Enemy Ocean Attack Grid (fills remaining space cleanly without scrolling)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BattleshipBoardWithCoords(
                gridSize = gridSize,
                // Enemy board is strictly redacted — only sunk ships ever appear here
                ships = enemyBoard.sunkShips,
                sunkShips = enemyBoard.sunkShips,
                incomingShots = enemyBoard.incomingShots,
                sonarPings = enemyBoard.sonarPings,
                wavePhase = wavePhase,
                revealShips = false,
                selectedSalvoTargets = queuedSalvo,
                aimedCell = lockedTarget,
                sonarMode = sonarModeActive,
                burstTrigger = burstTrigger,
                burstCell = burstCell,
                burstStyle = burstStyle,
                onCellTap = { cell ->
                    if (!isMyTurn || isFinished) return@BattleshipBoardWithCoords
                    if (sonarModeActive) {
                        sonarModeActive = false
                        onUseSonar(cell.row, cell.col)
                        return@BattleshipBoardWithCoords
                    }
                    if (enemyBoard.shotStateAt(cell, gridSize) != CellShotState.UNKNOWN) {
                        return@BattleshipBoardWithCoords
                    }
                    if (isSalvo) {
                        if (cell in queuedSalvo) {
                            queuedSalvo.remove(cell)
                        } else if (queuedSalvo.size < requiredSalvo) {
                            queuedSalvo.add(cell)
                            GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                        }
                    } else {
                        lockedTarget = cell
                        onFireShot(cell.row, cell.col)
                    }
                },
                testTag = "battleship_enemy_grid"
            )

            // Floating bonus-shot golden popup
            FloatingDeltaPopup(
                text = "شلیک جایزه!",
                trigger = bonusPopupTrigger,
                positive = true,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp)
            )

            // Dramatic Ship-Sunk Reveal Banner
            androidx.compose.animation.AnimatedVisibility(
                visible = sunkBannerText != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xEE991B1B),
                    border = BorderStroke(2.dp, BattleshipPalette.GoldAccent),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("battleship_sunk_banner")
                ) {
                    Text(
                        text = sunkBannerText.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFF7ED),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Bottom Tactical Action Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                isSalvo -> {
                    BeveledGameButton(
                        text = "شلیک رگبار (${PersianDigits.format(queuedSalvo.size)}/${PersianDigits.format(requiredSalvo)})",
                        enabled = isMyTurn && queuedSalvo.size == requiredSalvo && requiredSalvo > 0,
                        topColor = Color(0xFFEA580C),
                        bottomLipColor = Color(0xFF9A3412),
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
                        enabled = queuedSalvo.isNotEmpty()
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = "پاک کردن", tint = Color(0xFFE0F2FE))
                    }
                }
                hasSonar -> {
                    val charges = ownBoard.sonarChargesRemaining
                    Surface(
                        selected = sonarModeActive,
                        enabled = isMyTurn && charges > 0,
                        onClick = { sonarModeActive = !sonarModeActive },
                        shape = RoundedCornerShape(14.dp),
                        color = if (sonarModeActive) Color(0xFF0E7490) else Color(0xFF092A44),
                        border = BorderStroke(
                            width = if (sonarModeActive) 1.8.dp else 1.dp,
                            color = if (charges > 0) Color(0xFF22D3EE) else Color(0x4464748B)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("battleship_sonar_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Radar,
                                contentDescription = null,
                                tint = if (charges > 0) Color(0xFF67E8F9) else Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "سونار (${PersianDigits.format(charges)})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (charges > 0) Color(0xFFE0F2FE) else Color(0xFF94A3B8)
                            )
                        }
                    }
                    LastEventPill(
                        text = state.lastEvent?.summaryFa ?: "برای شلیک، یک خانه دریا را لمس کنید.",
                        modifier = Modifier.weight(1f)
                    )
                }
                else -> {
                    LastEventPill(
                        text = state.lastEvent?.summaryFa ?: "برای شلیک، یک خانه روی دریای دشمن را لمس کنید.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            IconButton(
                onClick = onOpenOwnFleetPeek,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = "دیدن ناوگان خود", tint = Color(0xFF7DD3FC))
            }

            if (!isFinished) {
                IconButton(
                    onClick = onRequestResign,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = "تسلیم", tint = Color(0xFFFCA5A5))
                }
            }
        }
    }
}

@Composable
private fun FleetStatusCounter(
    labelFa: String,
    alive: Int,
    total: Int,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = labelFa,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFBAE6FD)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(total) { idx ->
                Box(
                    modifier = Modifier
                        .size(width = 10.dp, height = 5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (idx < alive) color else Color(0x44334155))
                )
            }
        }
    }
}

@Composable
private fun LastEventPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xCC061E33),
        border = BorderStroke(1.dp, Color(0x337DD3FC)),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE0F2FE),
                maxLines = 2,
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
    selectedSalvoTargets: List<GridCell> = emptyList(),
    aimedCell: GridCell? = null,
    sonarMode: Boolean = false,
    burstTrigger: Any? = null,
    burstCell: GridCell? = null,
    burstStyle: ImpactBurstStyle = ImpactBurstStyle.WATER_SPLASH,
    onCellTap: (GridCell) -> Unit = {},
    testTag: String
) {
    val labelSize = 18.dp
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
    ) {
        val boardSide = minOf(maxWidth, maxHeight)
        val gridSide = (boardSide - labelSize).coerceAtLeast(160.dp)
        Column(
            modifier = Modifier
                .size(boardSide)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF041A2C))
                .border(
                    width = 2.dp,
                    color = if (sonarMode) BattleshipPalette.SonarEmerald else Color(0xFF2E6F9E),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(2.dp)
        ) {
            // Top column labels A..J
            Row(modifier = Modifier.fillMaxWidth().height(labelSize)) {
                Spacer(modifier = Modifier.width(labelSize))
                for (c in 0 until gridSize) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = BattleshipConstants.COLUMN_LABELS.getOrElse(c) { "" },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7DD3FC)
                        )
                    }
                }
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Left row numbers 1..10
                Column(modifier = Modifier.width(labelSize)) {
                    for (r in 0 until gridSize) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PersianDigits.format(r + 1),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7DD3FC)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(gridSide - 4.dp)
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
                        selectedSalvoTargets = selectedSalvoTargets,
                        aimedCell = aimedCell,
                        sonarMode = sonarMode,
                        onCellTap = onCellTap,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Sonar ping numeric badges overlaid cleanly on center cells
                    val cellDp = (gridSide - 4.dp) / gridSize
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
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    // Impact burst animation anchored right over the struck cell
                    if (burstCell != null && burstTrigger != null) {
                        val burstSize: Dp = cellDp * 2.2f
                        val offsetX = cellDp * burstCell.col + (cellDp - burstSize) / 2f
                        val offsetY = cellDp * burstCell.row + (cellDp - burstSize) / 2f
                        Box(
                            modifier = Modifier
                                .padding(
                                    start = offsetX.coerceAtLeast(0.dp),
                                    top = offsetY.coerceAtLeast(0.dp)
                                )
                        ) {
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
    selectedSalvoTargets: List<GridCell> = emptyList(),
    aimedCell: GridCell? = null,
    sonarMode: Boolean = false,
    isMini: Boolean = false,
    onCellTap: ((GridCell) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sunkIds = remember(sunkShips) { sunkShips.mapTo(HashSet()) { it.id } }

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
            wavePhase = wavePhase,
            gridSize = gridSize,
            highlightRadar = sonarMode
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
                style = Stroke(width = 2f)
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
                isMini = isMini
            )
            if (highlightedShipId == ship.id && !isMini) {
                val w = if (ship.orientation == ShipOrientation.HORIZONTAL) ship.type.length * cellSize else cellSize
                val h = if (ship.orientation == ShipOrientation.VERTICAL) ship.type.length * cellSize else cellSize
                drawRoundRect(
                    color = BattleshipPalette.GoldAccent,
                    topLeft = Offset(ship.col * cellSize + 1f, ship.row * cellSize + 1f),
                    size = Size(w - 2f, h - 2f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 2.6f)
                )
            }
        }

        // Draw shots (misses, cleared ocean, hits, sunk markers)
        incomingShots.forEach { (idx, shotState) ->
            val cell = GridCell.fromIndex(idx, gridSize)
            val center = Offset((cell.col + 0.5f) * cellSize, (cell.row + 0.5f) * cellSize)
            when (shotState) {
                CellShotState.MISS -> drawMissMarker(center, cellSize)
                CellShotState.CLEARED -> if (!isMini) drawClearedWaterDot(center, cellSize)
                CellShotState.HIT -> drawHitMarker(center, cellSize, isSunkCell = false)
                CellShotState.SUNK -> drawHitMarker(center, cellSize, isSunkCell = true)
                CellShotState.UNKNOWN -> Unit
            }
        }

        // Queued Salvo targets
        selectedSalvoTargets.forEach { target ->
            drawAimingReticle(
                topLeft = Offset(target.col * cellSize, target.row * cellSize),
                cellSize = cellSize,
                color = Color(0xFFFB923C)
            )
        }

        // Last crosshair lock
        if (aimedCell != null && selectedSalvoTargets.isEmpty()) {
            drawAimingReticle(
                topLeft = Offset(aimedCell.col * cellSize, aimedCell.row * cellSize),
                cellSize = cellSize,
                color = BattleshipPalette.GoldAccent
            )
        }
    }
}

@Composable
private fun BattleshipFinishedOverlay(
    state: BattleshipMatchState,
    ownId: PlayerId,
    isPassAndPlay: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val winnerId = state.winnerPlayerId
    val winnerName = winnerId?.let { state.displayNameOf(it) } ?: "—"
    val didWin = winnerId == ownId

    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xF7071A2B),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("battleship_finished_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.Anchor,
                contentDescription = null,
                tint = if (didWin || isPassAndPlay) BattleshipPalette.GoldAccent else Color(0xFFF87171),
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = when {
                    isPassAndPlay -> "پیروزی $winnerName!"
                    didWin -> "پیروزی در نبرد دریایی!"
                    else -> "شکست ناوگان"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = Color(0xFFE0F2FE),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = state.finishReasonFa ?: "نبرد به پایان رسید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBAE6FD),
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val p1 = state.playerOneId
                    val p2 = state.playerTwoId
                    FinishStatBadge(
                        name = state.displayNameOf(p1),
                        sunkByThem = state.boardOf(p2).sunkShips.size,
                        total = state.config.variant.fleetTypes.size
                    )
                    FinishStatBadge(
                        name = state.displayNameOf(p2),
                        sunkByThem = state.boardOf(p1).sunkShips.size,
                        total = state.config.variant.fleetTypes.size
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRematch,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("نبرد دوباره", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onExit,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج", color = Color(0xFFBAE6FD))
            }
        }
    )
}

@Composable
private fun FinishStatBadge(name: String, sunkByThem: Int, total: Int) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0B2942),
        border = BorderStroke(1.dp, Color(0x337DD3FC))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE0F2FE),
                maxLines = 1
            )
            Text(
                text = "${PersianDigits.format(sunkByThem)}/${PersianDigits.format(total)} غرق‌شده",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7DD3FC)
            )
        }
    }
}
