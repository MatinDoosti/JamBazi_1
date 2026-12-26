package com.example.ui.chess

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.chess.ChessBoardPalette
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessEndReason
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessMove
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessPiece
import com.example.game.chess.ChessPieceType
import com.example.game.chess.ChessRulesEngine
import com.example.game.chess.ChessSquare
import com.example.governance.PlayerId
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import kotlin.math.roundToInt

/**
 * صفحه اصلی و غیرقابل‌اسکرول (Non-Scrolling) بازی «شطرنج» با:
 * - پس‌زمینه چوبی میز بازی (`WOOD_BOARD`) و قاب منبت‌کاری‌شده ماهاگونی با مختصات `a–h` و `۱–۸`
 * - ۳ پالت تخته قابل انتخاب در تنظیمات سریع داخل بازی
 * - مهره‌های سه‌بعدی برداری استانتون روی `Canvas`
 * - انیمیشن نرم سر خوردن مهره‌ها (`~320ms`)، افکت ضربه روی زدن، هایلایت طلایی آخرین حرکت،
 *   نقاط حرکت مجاز، هاله ضربان‌دار کیش، پنجره ترفیع سرباز، ساعت زنده و جشن کیش و مات
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChessGameplayScreen(
    state: ChessMatchState,
    localPlayerId: PlayerId?,
    isPassAndPlay: Boolean,
    isSoloAi: Boolean,
    isBotThinking: Boolean = false,
    canUndo: Boolean = false,
    autoRotateBoard: Boolean = false,
    initialPalette: ChessBoardPalette = ChessBoardPalette.WALNUT_CLASSIC,
    soundEnabled: Boolean = true,
    onMove: (from: Int, to: Int, promotion: ChessPieceType?) -> Unit,
    onUndo: () -> Unit = {},
    onResign: () -> Unit,
    onOfferDraw: () -> Unit,
    onAcceptDraw: () -> Unit = {},
    onDeclineDraw: () -> Unit = {},
    onToggleAutoRotate: (Boolean) -> Unit = {},
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var palette by remember(initialPalette) { mutableStateOf(initialPalette) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showResignDialog by remember { mutableStateOf(false) }
    var selectedSquare by remember { mutableStateOf<Int?>(null) }
    var pendingPromotion by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastBurstSeq by remember { mutableStateOf(0) }
    var lastBurstSquare by remember { mutableStateOf(ChessSquare.NONE) }

    val localColor = remember(state.whitePlayerId, state.blackPlayerId, localPlayerId, isPassAndPlay) {
        when {
            isPassAndPlay -> ChessColor.WHITE
            localPlayerId != null -> state.colorOf(localPlayerId) ?: ChessColor.WHITE
            else -> ChessColor.WHITE
        }
    }
    val flipped = remember(isPassAndPlay, autoRotateBoard, state.activeColor, localColor) {
        if (isPassAndPlay) {
            autoRotateBoard && state.activeColor == ChessColor.BLACK
        } else {
            localColor == ChessColor.BLACK
        }
    }

    val canHumanMoveNow = state.phase == ChessPhase.PLAYING &&
        !isBotThinking &&
        (isPassAndPlay || state.activePlayerId == localPlayerId)

    // Clear selection when turn/move advances
    LaunchedEffect(state.moveSequenceNumber, state.phase) {
        selectedSquare = null
        pendingPromotion = null
    }

    // Smooth piece glide animation (~320ms) + SFX cues + capture burst
    val glideProgress = remember { Animatable(1f) }
    var lastAnimatedSeq by remember { mutableStateOf(state.moveSequenceNumber) }
    val animMove: ChessMove? = state.lastMove
    LaunchedEffect(state.moveSequenceNumber) {
        if (state.moveSequenceNumber > lastAnimatedSeq && animMove != null) {
            lastAnimatedSeq = state.moveSequenceNumber
            when {
                state.phase == ChessPhase.MATCH_FINISHED && state.endReason == ChessEndReason.CHECKMATE ->
                    GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
                animMove.isCheck ->
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_CHECK, enabled = soundEnabled)
                animMove.isCapture ->
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_CAPTURE, enabled = soundEnabled)
                else ->
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_MOVE, enabled = soundEnabled)
            }
            if (animMove.isCapture) {
                lastBurstSquare = animMove.to
                lastBurstSeq++
            }
            val durationMs = if (GamePacingConfig.instantForTests) 0 else 320
            if (durationMs > 0) {
                glideProgress.snapTo(0f)
                glideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
                )
            } else {
                glideProgress.snapTo(1f)
            }
        } else if (state.moveSequenceNumber < lastAnimatedSeq) {
            lastAnimatedSeq = state.moveSequenceNumber
            glideProgress.snapTo(1f)
        }
    }

    val legalMovesForSelected = remember(state.board, selectedSquare) {
        val sq = selectedSquare ?: return@remember emptyList()
        if (!canHumanMoveNow) return@remember emptyList()
        ChessRulesEngine.generateLegalMovesFrom(state.board, sq)
    }
    val legalTargetsBySquare = remember(legalMovesForSelected) {
        legalMovesForSelected.groupBy { it.to }
    }

    val bottomColor = if (flipped) ChessColor.BLACK else ChessColor.WHITE
    val topColor = bottomColor.opposite()
    val inCheckKingSq = remember(state.board, state.inCheckColor) {
        state.inCheckColor?.let { state.board.kingSquare(it) } ?: ChessSquare.NONE
    }
    val checkPulseAlpha = if (inCheckKingSq != ChessSquare.NONE && !GamePacingConfig.instantForTests) {
        val inf = rememberInfiniteTransition(label = "chess_check_pulse")
        val a by inf.animateFloat(
            initialValue = 0.42f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "chess_check_alpha"
        )
        a
    } else if (inCheckKingSq != ChessSquare.NONE) {
        0.78f
    } else {
        0f
    }

    val latestBoard by rememberUpdatedState(state.board)
    val latestActiveColor by rememberUpdatedState(state.activeColor)
    val latestCanMove by rememberUpdatedState(canHumanMoveNow)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestLegalTargetsBySquare by rememberUpdatedState(legalTargetsBySquare)

    fun handleSquareTap(square: Int) {
        if (!latestCanMove) return
        val currentSelected = selectedSquare
        val clickedPiece = latestBoard.pieceAt(square)

        if (currentSelected != null) {
            if (square == currentSelected) {
                selectedSquare = null
                return
            }
            val matching = latestLegalTargetsBySquare[square]
                ?: ChessRulesEngine.generateLegalMovesFrom(latestBoard, currentSelected)
                    .filter { it.to == square }
            if (matching.isNotEmpty()) {
                if (matching.any { it.promotion != null }) {
                    pendingPromotion = currentSelected to square
                } else {
                    selectedSquare = null
                    latestOnMove(currentSelected, square, null)
                }
                return
            }
        }
        selectedSquare = if (clickedPiece != null && clickedPiece.color == latestActiveColor) {
            square
        } else {
            null
        }
    }

    val isCheckmateWin = state.phase == ChessPhase.MATCH_FINISHED &&
        state.endReason == ChessEndReason.CHECKMATE
    val showPendingDrawBanner = state.phase == ChessPhase.PLAYING &&
        state.pendingDrawOfferBy != null &&
        (isPassAndPlay || state.pendingDrawOfferBy != localPlayerId)

    GameTableBackground(
        theme = GameSurfaceTheme.WOOD_BOARD,
        modifier = modifier
            .fillMaxSize()
            .testTag("chess_gameplay_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Compact Header Bar
            ChessTopBar(
                state = state,
                isBotThinking = isBotThinking,
                onExit = onExit,
                onOpenSettings = { showSettingsSheet = true }
            )

            // 2. Opponent Plate (top player relative to board orientation)
            ChessPlayerPlate(
                playerColor = topColor,
                playerName = state.participants[state.playerIdFor(topColor)]?.displayName
                    ?: topColor.labelFa,
                isActive = state.phase == ChessPhase.PLAYING && state.activeColor == topColor,
                isBot = isSoloAi && state.playerIdFor(topColor) != localPlayerId,
                capturedPieces = if (topColor == ChessColor.WHITE) state.board.capturedByWhite else state.board.capturedByBlack,
                materialDelta = state.board.materialAdvantageFor(topColor),
                clockMs = if (state.config.variant.hasClock) state.timeRemainingFor(topColor) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chess_top_player_plate")
            )

            // 3. Full-width square 8x8 board centered inside available vertical space
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                ChessBoardContainer(
                    state = state,
                    palette = palette,
                    flipped = flipped,
                    selectedSquare = selectedSquare,
                    legalTargets = legalTargetsBySquare.keys,
                    inCheckKingSq = inCheckKingSq,
                    checkPulseAlpha = checkPulseAlpha,
                    animMove = animMove,
                    glideProgress = glideProgress.value,
                    lastBurstSquare = lastBurstSquare,
                    lastBurstSeq = lastBurstSeq,
                    onSquareTap = { sq -> handleSquareTap(sq) }
                )

                // Pending draw offer banner hovering crisply over board center edge
                if (showPendingDrawBanner) {
                    DrawOfferBanner(
                        offererColor = state.colorOf(state.pendingDrawOfferBy),
                        onAccept = onAcceptDraw,
                        onDecline = onDeclineDraw,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                }

                // Promotion Picker Overlay (4 sculptural vector Staunton pieces)
                val promoReq = pendingPromotion
                if (promoReq != null) {
                    PromotionPickerOverlay(
                        color = state.activeColor,
                        onPick = { chosen ->
                            val (from, to) = promoReq
                            pendingPromotion = null
                            selectedSquare = null
                            onMove(from, to, chosen)
                        },
                        onCancel = { pendingPromotion = null }
                    )
                }
            }

            // 4. Local Player Plate (bottom player relative to board orientation)
            ChessPlayerPlate(
                playerColor = bottomColor,
                playerName = state.participants[state.playerIdFor(bottomColor)]?.displayName
                    ?: bottomColor.labelFa,
                isActive = state.phase == ChessPhase.PLAYING && state.activeColor == bottomColor,
                isBot = isSoloAi && state.playerIdFor(bottomColor) != localPlayerId,
                capturedPieces = if (bottomColor == ChessColor.WHITE) state.board.capturedByWhite else state.board.capturedByBlack,
                materialDelta = state.board.materialAdvantageFor(bottomColor),
                clockMs = if (state.config.variant.hasClock) state.timeRemainingFor(bottomColor) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chess_bottom_player_plate")
            )

            // 5. Compact glossy BeveledGameButton action bar
            ChessActionBar(
                showUndo = isSoloAi || isPassAndPlay,
                canUndo = canUndo && state.phase == ChessPhase.PLAYING && !isBotThinking,
                canOfferDraw = state.phase == ChessPhase.PLAYING && state.pendingDrawOfferBy == null && !isBotThinking,
                canResign = state.phase == ChessPhase.PLAYING,
                onUndo = onUndo,
                onOfferDraw = onOfferDraw,
                onResign = { showResignDialog = true },
                onSettings = { showSettingsSheet = true }
            )
        }

        // Confetti Celebration on Checkmate
        ConfettiCannonOverlay(
            active = isCheckmateWin && !GamePacingConfig.instantForTests,
            modifier = Modifier.fillMaxSize()
        )

        // Checkmate / Stalemate / Game Over Overlay
        AnimatedVisibility(
            visible = state.phase == ChessPhase.MATCH_FINISHED,
            enter = fadeIn(tween(240)) + scaleIn(tween(280), initialScale = 0.88f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180))
        ) {
            ChessResultOverlay(
                state = state,
                onRematch = onRematch,
                onExit = onExit
            )
        }
    }

    if (showResignDialog) {
        AlertDialog(
            onDismissRequest = { showResignDialog = false },
            containerColor = Color(0xF71E1510),
            titleContentColor = Color(0xFFFFEFC8),
            textContentColor = Color(0xFFF3E7D4),
            title = { Text("تسلیم شدن در بازی", fontWeight = FontWeight.Bold) },
            text = { Text("آیا مطمئن هستید که می‌خواهید این مسابقه شطرنج را واگذار کنید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showResignDialog = false
                        onResign()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("chess_confirm_resign_button")
                ) {
                    Text("بله، تسلیم")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignDialog = false }) {
                    Text("انصراف", color = Color(0xFFE5D2B5))
                }
            }
        )
    }

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1E1713),
            contentColor = Color(0xFFFFF4DE)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "تنظیمات تخته شطرنج",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SaffronGoldLight
                )
                Text(
                    text = "پالت رنگ صفحه",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFE5D3BA)
                )
                ChessBoardPalette.entries.forEach { opt ->
                    val selected = opt == palette
                    Surface(
                        onClick = { palette = opt },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Color(0xFF3E2918) else Color(0xFF28201B),
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) SaffronGoldLight else Color(0x33FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chess_palette_${opt.wireCode.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, SaffronGoldLight.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                ) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(opt.lightSquareHex)))
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(opt.darkSquareHex)))
                                }
                                Column {
                                    Text(opt.titleFa, fontWeight = FontWeight.Bold, color = Color(0xFFFFF5E2))
                                    Text(opt.titleEn, style = MaterialTheme.typography.labelSmall, color = Color(0xFFBBA892))
                                }
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = SaffronGoldLight)
                            }
                        }
                    }
                }

                if (isPassAndPlay) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF28201B),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ScreenRotation, contentDescription = null, tint = SaffronGoldLight)
                                Text(
                                    text = "چرخش خودکار تخته پس از هر حرکت",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFF5E2)
                                )
                            }
                            Switch(
                                checked = autoRotateBoard,
                                onCheckedChange = onToggleAutoRotate
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ChessTopBar(
    state: ChessMatchState,
    isBotThinking: Boolean,
    onExit: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val statusText = when {
        state.phase == ChessPhase.MATCH_FINISHED -> state.endReason?.titleFa ?: "پایان بازی"
        isBotThinking -> "در حال تفکر..."
        state.inCheckColor != null -> "کیش! نوبت ${state.activeColor.labelFa}"
        state.lastMove != null -> state.lastMove.notationFa.ifBlank { state.lastMove.san }
        else -> "نوبت ${state.activeColor.labelFa}"
    }
    val statusColor = when {
        state.inCheckColor != null -> Color(0xFFEF4444)
        state.phase == ChessPhase.MATCH_FINISHED -> SaffronGold
        else -> Color(0xFF1F382B)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x881A100B))
                .testTag("chess_exit_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "خروج",
                tint = Color(0xFFFFF2D6)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xCC2E1A10),
                border = BorderStroke(1.dp, SaffronGoldLight.copy(alpha = 0.55f))
            ) {
                Text(
                    text = state.config.variant.titleFa,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaffronGoldLight,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color(0x66FFFFFF))
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("chess_status_badge")
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x881A100B))
                .testTag("chess_topbar_settings_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "تنظیمات تخته",
                tint = SaffronGoldLight
            )
        }
    }
}

@Composable
private fun ChessPlayerPlate(
    playerColor: ChessColor,
    playerName: String,
    isActive: Boolean,
    isBot: Boolean,
    capturedPieces: List<ChessPieceType>,
    materialDelta: Int,
    clockMs: Long?,
    modifier: Modifier = Modifier
) {
    val isLowTime = clockMs != null && clockMs in 1L..20_000L
    val borderColor = when {
        isActive -> SaffronGoldLight
        else -> Color(0x44FFFFFF)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) Color(0xE82A180F) else Color(0xC81C120C),
        border = BorderStroke(if (isActive) 1.6.dp else 1.dp, borderColor),
        shadowElevation = if (isActive) 6.dp else 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Color medallion badge
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (playerColor == ChessColor.WHITE) {
                            Brush.radialGradient(listOf(Color(0xFFFFFCF3), Color(0xFFD6BA8A)))
                        } else {
                            Brush.radialGradient(listOf(Color(0xFF4F5D6E), Color(0xFF15191F)))
                        }
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (playerColor == ChessColor.WHITE) Color(0xFF7B572E) else SaffronGoldLight,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isBot) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = null,
                        tint = if (playerColor == ChessColor.WHITE) Color(0xFF3E2410) else SaffronGoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    ChessPieceIcon(
                        type = ChessPieceType.KING,
                        color = playerColor,
                        size = 24.dp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = playerName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFF5E2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "(${playerColor.labelFa})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBB69B)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val sortedCaptured = remember(capturedPieces) {
                        capturedPieces.sortedByDescending { it.materialValue }.take(10)
                    }
                    sortedCaptured.forEach { capType ->
                        ChessPieceIcon(
                            type = capType,
                            color = playerColor.opposite(),
                            size = 15.dp
                        )
                    }
                    if (materialDelta > 0) {
                        Surface(
                            shape = CircleShape,
                            color = SaffronGold.copy(alpha = 0.28f),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(
                                text = "+${PersianDigits.format(materialDelta)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SaffronGoldLight,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            if (clockMs != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isLowTime -> Color(0xFF991B1B)
                        isActive -> Color(0xFFF3E2BA)
                        else -> Color(0xFF2B231E)
                    },
                    border = BorderStroke(1.dp, if (isActive) SaffronGold else Color(0x33FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = when {
                                isLowTime -> Color.White
                                isActive -> Color(0xFF3E220E)
                                else -> Color(0xFFBBA892)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatClockFa(clockMs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontFeatureSettings = "tnum"
                            ),
                            color = when {
                                isLowTime -> Color.White
                                isActive -> Color(0xFF2A1608)
                                else -> Color(0xFFD5C4B0)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun formatClockFa(ms: Long): String {
    val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val raw = "%02d:%02d".format(mins, secs)
    return PersianDigits.toPersianDigits(raw)
}

@Composable
private fun ChessBoardContainer(
    state: ChessMatchState,
    palette: ChessBoardPalette,
    flipped: Boolean,
    selectedSquare: Int?,
    legalTargets: Set<Int>,
    inCheckKingSq: Int,
    checkPulseAlpha: Float,
    animMove: ChessMove?,
    glideProgress: Float,
    lastBurstSquare: Int,
    lastBurstSeq: Int,
    onSquareTap: (Int) -> Unit
) {
    val currentOnSquareTap by rememberUpdatedState(onSquareTap)
    // Enforce LTR layout strictly for chess board coordinates (a->h left to right for White)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val frameShape = RoundedCornerShape(14.dp)
        Surface(
            shape = frameShape,
            color = Color(palette.frameOuterHex),
            border = BorderStroke(2.dp, SaffronGoldLight.copy(alpha = 0.72f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .testTag("chess_board_frame")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(palette.frameInnerHex),
                                Color(palette.frameOuterHex),
                                Color(palette.frameInnerHex)
                            )
                        )
                    )
                    .padding(14.dp)
            ) {
                val coordTint = Color(palette.coordTintHex)
                val gridSize = minOf(maxWidth, maxHeight)
                val squareSize = gridSize / 8f
                val density = LocalDensity.current
                val squarePx = with(density) { squareSize.toPx() }

                val filesOrder = if (flipped) (7 downTo 0).toList() else (0..7).toList()
                val ranksOrder = if (flipped) (0..7).toList() else (7 downTo 0).toList()

                // File labels (a-h) along bottom border margin
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 13.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    filesOrder.forEach { f ->
                        Text(
                            text = ChessSquare.fileChar(f).toString(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = coordTint
                        )
                    }
                }

                // Rank labels (۱-۸) along left border margin
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-12).dp)
                        .height(gridSize),
                    verticalArrangement = Arrangement.SpaceAround
                ) {
                    ranksOrder.forEach { r ->
                        Text(
                            text = ChessSquare.rankFa(r),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = coordTint
                        )
                    }
                }

                // Inner gold bevel around 64 squares
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.4.dp, SaffronGold.copy(alpha = 0.78f))
                        .testTag("chess_board_grid")
                ) {
                    // Base 8x8 board painting + highlights + legal indicators
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sqW = size.width / 8f
                        val sqH = size.height / 8f
                        val lastFrom = state.lastMove?.from ?: ChessSquare.NONE
                        val lastTo = state.lastMove?.to ?: ChessSquare.NONE

                        for (row in 0..7) {
                            val rank = ranksOrder[row]
                            for (col in 0..7) {
                                val file = filesOrder[col]
                                val sq = ChessSquare.of(file, rank)
                                val topLeft = Offset(col * sqW, row * sqH)
                                val isLight = ChessSquare.isLightSquare(sq)
                                val baseColor = if (isLight) Color(palette.lightSquareHex) else Color(palette.darkSquareHex)

                                drawRect(color = baseColor, topLeft = topLeft, size = Size(sqW, sqH))

                                // Soft golden last-move highlight
                                if (sq == lastFrom || sq == lastTo) {
                                    drawRect(
                                        color = Color(0x66F5C84B),
                                        topLeft = topLeft,
                                        size = Size(sqW, sqH)
                                    )
                                }

                                // Selected piece square highlight
                                if (sq == selectedSquare) {
                                    drawRect(
                                        color = Color(0x7026B88D),
                                        topLeft = topLeft,
                                        size = Size(sqW, sqH)
                                    )
                                    drawRect(
                                        color = Color(0xFF10B981),
                                        topLeft = topLeft,
                                        size = Size(sqW, sqH),
                                        style = Stroke(width = sqW * 0.08f)
                                    )
                                }

                                // Pulsing crimson aura on King in Check
                                if (sq == inCheckKingSq && checkPulseAlpha > 0f) {
                                    val center = Offset(topLeft.x + sqW / 2f, topLeft.y + sqH / 2f)
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFEF4444).copy(alpha = checkPulseAlpha),
                                                Color(0xFFB91C1C).copy(alpha = checkPulseAlpha * 0.55f),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = sqW * 0.72f
                                        ),
                                        topLeft = topLeft,
                                        size = Size(sqW, sqH)
                                    )
                                }
                            }
                        }

                        // Legal move indicators (drawn cleanly over squares)
                        legalTargets.forEach { targetSq ->
                            val row = ranksOrder.indexOf(ChessSquare.rank(targetSq))
                            val col = filesOrder.indexOf(ChessSquare.file(targetSq))
                            if (row in 0..7 && col in 0..7) {
                                val topLeft = Offset(col * sqW, row * sqH)
                                val center = Offset(topLeft.x + sqW / 2f, topLeft.y + sqH / 2f)
                                val isOccupied = state.board.pieceAt(targetSq) != null ||
                                    (targetSq == state.board.enPassantSquare &&
                                        selectedSquare?.let { state.board.pieceAt(it)?.type } == ChessPieceType.PAWN)

                                if (isOccupied) {
                                    drawCircle(
                                        color = Color(0xCC0D9488),
                                        radius = sqW * 0.44f,
                                        center = center,
                                        style = Stroke(width = sqW * 0.10f)
                                    )
                                } else {
                                    drawCircle(
                                        color = Color(0x8814211D),
                                        radius = sqW * 0.16f,
                                        center = center
                                    )
                                    drawCircle(
                                        color = Color(0xCCF5D06B),
                                        radius = sqW * 0.10f,
                                        center = center
                                    )
                                }
                            }
                        }
                    }

                    // Transparent accessible click grid (64 crisp squares with test tags)
                    Column(modifier = Modifier.fillMaxSize()) {
                        ranksOrder.forEach { rank ->
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                filesOrder.forEach { file ->
                                    val sq = ChessSquare.of(file, rank)
                                    val alg = ChessSquare.toAlgebraic(sq)
                                    val piece = state.board.pieceAt(sq)
                                    val desc = buildString {
                                        append(alg)
                                        if (piece != null) {
                                            append(' ')
                                            append(piece.color.labelFa)
                                            append(' ')
                                            append(piece.type.titleFa)
                                        }
                                        if (sq in legalTargets) append(" حرکت مجاز")
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .semantics { contentDescription = desc }
                                            .clickable(
                                                role = Role.Button,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { currentOnSquareTap(sq) }
                                            )
                                            .testTag("chess_sq_$alg")
                                    )
                                }
                            }
                        }
                    }

                    // Piece vector layer with smooth glide animation (~320ms)
                    val isGliding = animMove != null && glideProgress < 0.999f
                    for (sq in 0..63) {
                        val piece = state.board.pieceAt(sq) ?: continue
                        val row = ranksOrder.indexOf(ChessSquare.rank(sq))
                        val col = filesOrder.indexOf(ChessSquare.file(sq))
                        if (row !in 0..7 || col !in 0..7) continue

                        val (drawX, drawY) = if (isGliding && sq == animMove.to) {
                            val fromRow = ranksOrder.indexOf(ChessSquare.rank(animMove.from))
                            val fromCol = filesOrder.indexOf(ChessSquare.file(animMove.from))
                            val ix = fromCol + (col - fromCol) * glideProgress
                            val iy = fromRow + (row - fromRow) * glideProgress
                            (ix * squarePx) to (iy * squarePx)
                        } else if (isGliding && animMove.isCastle && sq == animMove.castleRookTo) {
                            val fromRow = ranksOrder.indexOf(ChessSquare.rank(animMove.castleRookFrom))
                            val fromCol = filesOrder.indexOf(ChessSquare.file(animMove.castleRookFrom))
                            val ix = fromCol + (col - fromCol) * glideProgress
                            val iy = fromRow + (row - fromRow) * glideProgress
                            (ix * squarePx) to (iy * squarePx)
                        } else {
                            (col * squarePx) to (row * squarePx)
                        }

                        ChessPieceVector(
                            piece = piece,
                            showShadow = true,
                            modifier = Modifier
                                .size(squareSize)
                                .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) }
                        )
                    }

                    // Subtle capture burst overlay at captured square
                    if (lastBurstSeq > 0 && lastBurstSquare != ChessSquare.NONE) {
                        val row = ranksOrder.indexOf(ChessSquare.rank(lastBurstSquare))
                        val col = filesOrder.indexOf(ChessSquare.file(lastBurstSquare))
                        if (row in 0..7 && col in 0..7) {
                            Box(
                                modifier = Modifier
                                    .size(squareSize * 1.4f)
                                    .offset {
                                        IntOffset(
                                            ((col - 0.2f) * squarePx).roundToInt(),
                                            ((row - 0.2f) * squarePx).roundToInt()
                                        )
                                    }
                            ) {
                                ImpactBurstEffect(
                                    trigger = lastBurstSeq,
                                    style = ImpactBurstStyle.STARBURST,
                                    size = squareSize * 1.4f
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
private fun ChessActionBar(
    showUndo: Boolean,
    canUndo: Boolean,
    canOfferDraw: Boolean,
    canResign: Boolean,
    onUndo: () -> Unit,
    onOfferDraw: () -> Unit,
    onResign: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showUndo) {
            BeveledGameButton(
                text = "برگشت",
                icon = Icons.AutoMirrored.Filled.Undo,
                onClick = onUndo,
                enabled = canUndo,
                topColor = Color(0xFF3B82F6),
                bottomLipColor = Color(0xFF1D4ED8),
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chess_undo_button")
            )
        }
        BeveledGameButton(
            text = "تساوی",
            icon = Icons.Filled.Handshake,
            onClick = onOfferDraw,
            enabled = canOfferDraw,
            topColor = Color(0xFFD99A2B),
            bottomLipColor = Color(0xFF9A6812),
            lipDepth = 4.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("chess_offer_draw_button")
        )
        BeveledGameButton(
            text = "تسلیم",
            icon = Icons.Filled.Flag,
            onClick = onResign,
            enabled = canResign,
            topColor = Color(0xFFDC4545),
            bottomLipColor = Color(0xFF991B1B),
            lipDepth = 4.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("chess_resign_button")
        )
        BeveledGameButton(
            text = "تنظیمات",
            icon = Icons.Filled.Settings,
            onClick = onSettings,
            enabled = true,
            topColor = Color(0xFF475569),
            bottomLipColor = Color(0xFF1E293B),
            lipDepth = 4.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("chess_settings_button")
        )
    }
}

@Composable
private fun PromotionPickerOverlay(
    color: ChessColor,
    onPick: (ChessPieceType) -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xF5211610),
        border = BorderStroke(2.dp, SaffronGoldLight),
        shadowElevation = 18.dp,
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .testTag("chess_promotion_picker")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ترفیع سرباز — مهره را انتخاب کنید",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = SaffronGoldLight
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChessPieceType.PROMOTION_CHOICES.forEach { pieceType ->
                    Surface(
                        onClick = { onPick(pieceType) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF3A2518),
                        border = BorderStroke(1.4.dp, SaffronGoldLight.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("chess_promo_${pieceType.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ChessPieceIcon(type = pieceType, color = color, size = 40.dp)
                            Text(
                                text = pieceType.titleFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFF4DC),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
            TextButton(onClick = onCancel) {
                Text("انصراف", color = Color(0xFFD9C7B0))
            }
        }
    }
}

@Composable
private fun DrawOfferBanner(
    offererColor: ChessColor?,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xF2241710),
        border = BorderStroke(1.5.dp, SaffronGoldLight),
        shadowElevation = 10.dp,
        modifier = modifier.testTag("chess_draw_offer_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "پیشنهاد تساوی از ${offererColor?.labelFa ?: "حریف"}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF3D4)
            )
            Surface(
                onClick = onAccept,
                shape = CircleShape,
                color = Color(0xFF059669),
                modifier = Modifier.testTag("chess_accept_draw_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = "قبول", tint = Color.White, modifier = Modifier.padding(6.dp).size(18.dp))
            }
            Surface(
                onClick = onDecline,
                shape = CircleShape,
                color = Color(0xFFDC2626),
                modifier = Modifier.testTag("chess_decline_draw_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "رد", tint = Color.White, modifier = Modifier.padding(6.dp).size(18.dp))
            }
        }
    }
}

@Composable
private fun ChessResultOverlay(
    state: ChessMatchState,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA60E0906))
            .testTag("chess_result_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFA22160F),
            border = BorderStroke(2.dp, SaffronGoldLight),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val winner = state.winnerColor
                if (winner != null) {
                    ChessPieceIcon(type = ChessPieceType.KING, color = winner, size = 64.dp)
                    Text(
                        text = "پیروزی ${winner.labelFa}!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = SaffronGoldLight
                    )
                } else {
                    Text(
                        text = "تساوی!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = SaffronGoldLight
                    )
                }
                Text(
                    text = state.lastEventSummaryFa.ifBlank { state.endReason?.titleFa.orEmpty() },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFF3E7D4),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "تعداد حرکات: ${PersianDigits.format(state.moveSequenceNumber)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFCBB69B)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BeveledGameButton(
                        text = "بازی دوباره",
                        icon = Icons.Filled.Refresh,
                        onClick = onRematch,
                        topColor = Color(0xFF10B981),
                        bottomLipColor = Color(0xFF047857),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chess_rematch_button")
                    )
                    BeveledGameButton(
                        text = "خروج",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onExit,
                        topColor = Color(0xFF475569),
                        bottomLipColor = Color(0xFF1E293B),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chess_result_exit_button")
                    )
                }
            }
        }
    }
}
