package com.example.ui.chess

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import com.example.game.chess.ChessBoardPalette
import com.example.game.chess.ChessColor
import com.example.game.chess.ChessEndReason
import com.example.game.chess.ChessMatchState
import com.example.game.chess.ChessMove
import com.example.game.chess.ChessPhase
import com.example.game.chess.ChessPieceType
import com.example.game.chess.ChessRulesEngine
import com.example.game.chess.ChessSquare
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * صفحه اصلی و کاملاً غیرقابل‌اسکرول (Zero-Scroll) بازی «شطرنج» نسخه تورنمنت چوب گردو و افرا:
 * - چیدمان افقی (Landscape) متعادل: تخته بزرگ مربعی ۸×۸ + ستون تاکتیکی راست
 * - چیدمان عمودی فشرده سازگار با `320×470dp` بدون بریدگی و با اهداف لمسی کامل `48dp`
 * - لایه تخته کش‌شده (`drawWithCache`) جدا از لایه داینامیک هایلایت و مهره‌های برداری استانتون
 * - انیمیشن نرم سر خوردن مهره‌ها با احترام به تنظیمات سرعت، انیمیشن و تست‌ها
 * - پنجره‌های ترفیع سرباز و پایان بازی با پس‌زمینه تیره (scrim) خواهر/برادر مجزا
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
    var lastBurstSeq by remember { mutableIntStateOf(0) }
    var lastBurstSquare by remember { mutableIntStateOf(ChessSquare.NONE) }
    var ceremonialEvent by remember { mutableStateOf<ChessCeremonialEvent?>(null) }
    var ceremonialSeq by remember { mutableIntStateOf(0) }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val haptics = rememberTabletopHaptics()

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

    LaunchedEffect(state.moveSequenceNumber, state.phase) {
        selectedSquare = null
        pendingPromotion = null
    }

    // انیمیشن نرم سر خوردن مهره‌ها با رعایت تنظیمات انیمیشن و سرعت بازی + لرزش لمسی متمایز
    val glideProgress = remember { Animatable(1f) }
    var lastAnimatedSeq by remember { mutableIntStateOf(state.moveSequenceNumber) }
    val animMove: ChessMove? = state.lastMove
    LaunchedEffect(state.moveSequenceNumber) {
        if (state.moveSequenceNumber > lastAnimatedSeq && animMove != null) {
            lastAnimatedSeq = state.moveSequenceNumber
            when {
                state.phase == ChessPhase.MATCH_FINISHED && state.endReason == ChessEndReason.CHECKMATE -> {
                    GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
                    haptics.accentPulse()
                    ceremonialEvent = ChessCeremonialEvent.CHECKMATE
                    ceremonialSeq++
                }
                state.phase == ChessPhase.MATCH_FINISHED && state.endReason == ChessEndReason.STALEMATE -> {
                    haptics.accentPulse()
                    ceremonialEvent = ChessCeremonialEvent.STALEMATE
                    ceremonialSeq++
                }
                animMove.isCheck -> {
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_CHECK, enabled = soundEnabled)
                    haptics.accentPulse()
                    ceremonialEvent = ChessCeremonialEvent.CHECK
                    ceremonialSeq++
                }
                animMove.promotion != null -> {
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_CAPTURE, enabled = soundEnabled)
                    haptics.accentPulse()
                    ceremonialEvent = ChessCeremonialEvent.PROMOTION
                    ceremonialSeq++
                }
                animMove.isCapture -> {
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_CAPTURE, enabled = soundEnabled)
                    haptics.accentPulse()
                }
                else -> {
                    GameSfxSynthesizer.play(GameSfxCue.CHESS_MOVE, enabled = soundEnabled)
                    haptics.lightTap()
                }
            }
            if (animMove.isCapture) {
                lastBurstSquare = animMove.to
                lastBurstSeq++
            }
            val baseMs = when {
                animMove.movedPiece == ChessPieceType.KNIGHT -> 360
                animMove.isCastle -> 380
                else -> 290
            }
            val durationMs = if (!animationsEnabled || GamePacingConfig.instantForTests) {
                0
            } else {
                animationSpeed.scaleDurationMs(baseMs).coerceAtLeast(100)
            }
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
            ceremonialEvent = null
            glideProgress.snapTo(1f)
        }
    }

    val legalMovesForSelected = remember(state.board, selectedSquare, canHumanMoveNow) {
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
    val checkPulseState = if (inCheckKingSq != ChessSquare.NONE && animationsEnabled && !GamePacingConfig.instantForTests) {
        val inf = rememberInfiniteTransition(label = "chess_check_pulse")
        inf.animateFloat(
            initialValue = 0.40f,
            targetValue = 0.94f,
            animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "chess_check_alpha"
        )
    } else {
        null
    }
    val checkPulseProvider: () -> Float = remember(checkPulseState, inCheckKingSq) {
        {
            when {
                inCheckKingSq == ChessSquare.NONE -> 0f
                checkPulseState != null -> checkPulseState.value
                else -> 0.78f
            }
        }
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
                haptics.lightTap()
                return
            }
            val matching = latestLegalTargetsBySquare[square]
                ?: ChessRulesEngine.generateLegalMovesFrom(latestBoard, currentSelected)
                    .filter { it.to == square }
            if (matching.isNotEmpty()) {
                if (matching.any { it.promotion != null }) {
                    haptics.lightTap()
                    pendingPromotion = currentSelected to square
                } else {
                    selectedSquare = null
                    latestOnMove(currentSelected, square, null)
                }
                return
            }
        }
        val nextSelected = if (clickedPiece != null && clickedPiece.color == latestActiveColor) square else null
        if (nextSelected != null) haptics.lightTap()
        selectedSquare = nextSelected
    }

    val isCheckmateWin = state.phase == ChessPhase.MATCH_FINISHED &&
        state.endReason == ChessEndReason.CHECKMATE
    val showPendingDrawBanner = state.phase == ChessPhase.PLAYING &&
        state.pendingDrawOfferBy != null &&
        (isPassAndPlay || state.pendingDrawOfferBy != localPlayerId)

    val statusText = when {
        state.phase == ChessPhase.MATCH_FINISHED -> state.endReason?.titleFa ?: "پایان بازی"
        isBotThinking -> "در حال تفکر..."
        state.inCheckColor != null -> "کیش! نوبت ${state.activeColor.labelFa}"
        state.lastMove != null -> state.lastMove.notationFa.ifBlank { state.lastMove.san }
        else -> "نوبت ${state.activeColor.labelFa}"
    }
    val statusColor = when {
        state.inCheckColor != null -> ChessPalette.CrimsonCheckDeep
        state.phase == ChessPhase.MATCH_FINISHED -> Color(0xFFB4730A)
        else -> Color(0xFF1E3A2C)
    }

    ChessWoodTableShell(
        victoryGlow = isCheckmateWin,
        modifier = modifier
            .fillMaxSize()
            .testTag("chess_gameplay_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val isCompactModal = isLandscape || maxHeight < 560.dp || maxWidth < 360.dp

            if (isLandscape) {
                // ───────────────────────────────────────────────────────────────
                // چیدمان افقی (Landscape) بدون اسکرول:
                // تخته بزرگ مربعی ۸×۸ + ستون تاکتیکی کناری
                // ───────────────────────────────────────────────────────────────
                val panelWidth = (maxWidth * 0.34f).coerceIn(228.dp, 304.dp)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessBoardContainer(
                            state = state,
                            palette = palette,
                            flipped = flipped,
                            selectedSquare = selectedSquare,
                            legalTargets = legalTargetsBySquare.keys,
                            inCheckKingSq = inCheckKingSq,
                            checkPulseProvider = checkPulseProvider,
                            animMove = animMove,
                            glideProgress = glideProgress.value,
                            lastBurstSquare = lastBurstSquare,
                            lastBurstSeq = lastBurstSeq,
                            compactBoard = false,
                            onSquareTap = { sq -> handleSquareTap(sq) },
                            modifier = Modifier.fillMaxHeight()
                        )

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
                    }

                    // ستون تاکتیکی راست (کاملاً بدون اسکرول)
                    Column(
                        modifier = Modifier
                            .widthIn(min = 224.dp, max = panelWidth)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ChessTopBar(
                            variantTitle = state.config.variant.titleFa,
                            statusText = statusText,
                            statusColor = statusColor,
                            showStatusInBar = false,
                            compact = true,
                            onExit = onExit,
                            onOpenSettings = { showSettingsSheet = true }
                        )

                        ChessPlayerCard(
                            playerColor = topColor,
                            playerName = state.participants[state.playerIdFor(topColor)]?.displayName ?: topColor.labelFa,
                            isActive = state.phase == ChessPhase.PLAYING && state.activeColor == topColor,
                            isInCheck = state.phase == ChessPhase.PLAYING && state.inCheckColor == topColor,
                            isBot = isSoloAi && state.playerIdFor(topColor) != localPlayerId,
                            capturedPieces = if (topColor == ChessColor.WHITE) state.board.capturedByWhite else state.board.capturedByBlack,
                            materialDelta = state.board.materialAdvantageFor(topColor),
                            clockMs = if (state.config.variant.hasClock) state.timeRemainingFor(topColor) else null,
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chess_top_player_plate")
                        )

                        ChessTensionPill(
                            text = statusText,
                            accentColor = statusColor,
                            heightCap = 24.dp
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        ChessPlayerCard(
                            playerColor = bottomColor,
                            playerName = state.participants[state.playerIdFor(bottomColor)]?.displayName ?: bottomColor.labelFa,
                            isActive = state.phase == ChessPhase.PLAYING && state.activeColor == bottomColor,
                            isInCheck = state.phase == ChessPhase.PLAYING && state.inCheckColor == bottomColor,
                            isBot = isSoloAi && state.playerIdFor(bottomColor) != localPlayerId,
                            capturedPieces = if (bottomColor == ChessColor.WHITE) state.board.capturedByWhite else state.board.capturedByBlack,
                            materialDelta = state.board.materialAdvantageFor(bottomColor),
                            clockMs = if (state.config.variant.hasClock) state.timeRemainingFor(bottomColor) else null,
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chess_bottom_player_plate")
                        )

                        ChessLandscapeActionGrid(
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
                }
            } else {
                // ───────────────────────────────────────────────────────────────
                // چیدمان عمودی (Portrait & Compact 320×470dp) کاملاً بدون اسکرول
                // ───────────────────────────────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .align(Alignment.TopCenter)
                        .padding(
                            horizontal = if (isCompactPortrait) 7.dp else 10.dp,
                            vertical = if (isCompactPortrait) 4.dp else 6.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 3.dp else 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ChessTopBar(
                        variantTitle = state.config.variant.titleFa,
                        statusText = statusText,
                        statusColor = statusColor,
                        showStatusInBar = true,
                        compact = isCompactPortrait,
                        onExit = onExit,
                        onOpenSettings = { showSettingsSheet = true }
                    )

                    ChessPlayerCard(
                        playerColor = topColor,
                        playerName = state.participants[state.playerIdFor(topColor)]?.displayName ?: topColor.labelFa,
                        isActive = state.phase == ChessPhase.PLAYING && state.activeColor == topColor,
                        isInCheck = state.phase == ChessPhase.PLAYING && state.inCheckColor == topColor,
                        isBot = isSoloAi && state.playerIdFor(topColor) != localPlayerId,
                        capturedPieces = if (topColor == ChessColor.WHITE) state.board.capturedByWhite else state.board.capturedByBlack,
                        materialDelta = state.board.materialAdvantageFor(topColor),
                        clockMs = if (state.config.variant.hasClock) state.timeRemainingFor(topColor) else null,
                        compact = isCompactPortrait,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chess_top_player_plate")
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessBoardContainer(
                            state = state,
                            palette = palette,
                            flipped = flipped,
                            selectedSquare = selectedSquare,
                            legalTargets = legalTargetsBySquare.keys,
                            inCheckKingSq = inCheckKingSq,
                            checkPulseProvider = checkPulseProvider,
                            animMove = animMove,
                            glideProgress = glideProgress.value,
                            lastBurstSquare = lastBurstSquare,
                            lastBurstSeq = lastBurstSeq,
                            compactBoard = isCompactPortrait,
                            onSquareTap = { sq -> handleSquareTap(sq) },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (showPendingDrawBanner) {
                            DrawOfferBanner(
                                offererColor = state.colorOf(state.pendingDrawOfferBy),
                                onAccept = onAcceptDraw,
                                onDecline = onDeclineDraw,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 10.dp)
                            )
                        }
                    }

                    ChessPlayerCard(
                        playerColor = bottomColor,
                        playerName = state.participants[state.playerIdFor(bottomColor)]?.displayName ?: bottomColor.labelFa,
                        isActive = state.phase == ChessPhase.PLAYING && state.activeColor == bottomColor,
                        isInCheck = state.phase == ChessPhase.PLAYING && state.inCheckColor == bottomColor,
                        isBot = isSoloAi && state.playerIdFor(bottomColor) != localPlayerId,
                        capturedPieces = if (bottomColor == ChessColor.WHITE) state.board.capturedByWhite else state.board.capturedByBlack,
                        materialDelta = state.board.materialAdvantageFor(bottomColor),
                        clockMs = if (state.config.variant.hasClock) state.timeRemainingFor(bottomColor) else null,
                        compact = isCompactPortrait,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chess_bottom_player_plate")
                    )

                    if (isCompactPortrait) {
                        ChessCompactActionBar(
                            showUndo = isSoloAi || isPassAndPlay,
                            canUndo = canUndo && state.phase == ChessPhase.PLAYING && !isBotThinking,
                            canOfferDraw = state.phase == ChessPhase.PLAYING && state.pendingDrawOfferBy == null && !isBotThinking,
                            canResign = state.phase == ChessPhase.PLAYING,
                            onUndo = onUndo,
                            onOfferDraw = onOfferDraw,
                            onResign = { showResignDialog = true },
                            onSettings = { showSettingsSheet = true }
                        )
                    } else {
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
                }
            }

            // ───────────────────────────────────────────────────────────────
            // پنجره ترفیع سرباز با scrim خواهر/برادر مجزا
            // ───────────────────────────────────────────────────────────────
            val promoReq = pendingPromotion
            if (promoReq != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(14f)
                        .background(Color(0x990A0502))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { pendingPromotion = null }
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .zIndex(15f),
                    contentAlignment = Alignment.Center
                ) {
                    ChessPromotionDialog(
                        color = state.activeColor,
                        compact = isCompactModal,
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

            // بنر تشریفاتی غیرمسدودکننده برای کیش، ترفیع، مات و پات
            ChessCeremonialBanner(
                event = ceremonialEvent,
                triggerSeq = ceremonialSeq,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(15.5f)
            )

            // جشن کیش و مات
            ConfettiCannonOverlay(
                active = isCheckmateWin && animationsEnabled && !GamePacingConfig.instantForTests,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(16f)
            )

            // ───────────────────────────────────────────────────────────────
            // پنجره پایان مسابقه با scrim خواهر/برادر مجزا (بدون ادغام semantics)
            // ───────────────────────────────────────────────────────────────
            if (state.phase == ChessPhase.MATCH_FINISHED) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(17f)
                        .background(Color(0xA6080402))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = state.phase == ChessPhase.MATCH_FINISHED,
                enter = fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.90f),
                exit = fadeOut(tween(160)) + scaleOut(tween(160)),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(18f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ChessVictoryDrawDialog(
                        state = state,
                        compact = isCompactModal,
                        onRematch = onRematch,
                        onExit = onExit
                    )
                }
            }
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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chess_confirm_resign_button")
                ) {
                    Text("بله، تسلیم")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResignDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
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
                            .heightIn(min = 48.dp)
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
    variantTitle: String,
    statusText: String,
    statusColor: Color,
    showStatusInBar: Boolean,
    compact: Boolean,
    onExit: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp, max = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier.testTag("chess_exit_button")
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 38.dp)
                    .clip(CircleShape)
                    .background(Color(0xA61A100B))
                    .border(1.dp, ChessPalette.BrassMid.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "خروج",
                    tint = Color(0xFFFFF2D6),
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                )
            }
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xDC2E1A10),
                border = BorderStroke(1.dp, SaffronGoldLight.copy(alpha = 0.58f)),
                modifier = Modifier.heightIn(max = 26.dp)
            ) {
                Text(
                    text = variantTitle,
                    style = chessTightTextStyle(
                        base = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 9.sp else 10.sp,
                        lineHeight = 12.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = SaffronGoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 3.dp)
                )
            }
            if (showStatusInBar) {
                ChessTensionPill(
                    text = statusText,
                    accentColor = statusColor,
                    heightCap = 26.dp
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("chess_topbar_settings_button")
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 38.dp)
                    .clip(CircleShape)
                    .background(Color(0xA61A100B))
                    .border(1.dp, ChessPalette.BrassMid.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "تنظیمات تخته",
                    tint = SaffronGoldLight,
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                )
            }
        }
    }
}

@Composable
private fun ChessBoardContainer(
    state: ChessMatchState,
    palette: ChessBoardPalette,
    flipped: Boolean,
    selectedSquare: Int?,
    legalTargets: Set<Int>,
    inCheckKingSq: Int,
    checkPulseProvider: () -> Float,
    animMove: ChessMove?,
    glideProgress: Float,
    lastBurstSquare: Int,
    lastBurstSeq: Int,
    compactBoard: Boolean,
    onSquareTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSquareTap by rememberUpdatedState(onSquareTap)
    val framePad = if (compactBoard) 12.dp else 14.dp

    // قفل کامل فضای مختصات LTR برای تخته شطرنج (`a–h` از چپ به راست برای سفید)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val cornerDp = if (compactBoard) 12.dp else 15.dp
        val lipDp = if (compactBoard) 4.dp else 5.dp
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .padding(bottom = lipDp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .drawWithCache {
                        val corner = androidx.compose.ui.geometry.CornerRadius(cornerDp.toPx())
                        val lipPx = lipDp.toPx()
                        val slabColor = Color(0xFF1E0F07)
                        val ambientShadow = Color(0x66000000)
                        onDrawBehind {
                            drawRoundRect(
                                color = ambientShadow,
                                topLeft = Offset(0f, lipPx + 1.5f),
                                size = androidx.compose.ui.geometry.Size(size.width, size.height),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = slabColor,
                                topLeft = Offset(0f, lipPx * 0.72f),
                                size = androidx.compose.ui.geometry.Size(size.width, size.height),
                                cornerRadius = corner
                            )
                        }
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(cornerDp),
                    color = Color(palette.frameOuterHex),
                    border = BorderStroke(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            listOf(ChessPalette.BrassBright, ChessPalette.BrassMid, ChessPalette.BrassDeep, ChessPalette.BrassMid)
                        )
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("chess_board_frame")
                ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val frameBrush = Brush.linearGradient(
                            colors = listOf(
                                Color(palette.frameInnerHex),
                                Color(palette.frameOuterHex),
                                Color(palette.frameInnerHex)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        )
                        val rivetR = 2.1.dp.toPx()
                        val rivetOff = 5.5.dp.toPx()
                        val rivets = listOf(
                            Offset(rivetOff, rivetOff),
                            Offset(w - rivetOff, rivetOff),
                            Offset(rivetOff, h - rivetOff),
                            Offset(w - rivetOff, h - rivetOff)
                        )
                        val rivetBrush = Brush.radialGradient(
                            colors = listOf(ChessPalette.BrassBright, ChessPalette.BrassMid, ChessPalette.BrassDeep)
                        )
                        onDrawBehind {
                            drawRect(brush = frameBrush)
                            rivets.forEach { pt ->
                                drawCircle(
                                    color = Color(0x66000000),
                                    radius = rivetR * 1.2f,
                                    center = Offset(pt.x + 0.5f, pt.y + 0.8f)
                                )
                                drawCircle(brush = rivetBrush, radius = rivetR, center = pt)
                            }
                        }
                    }
                    .padding(framePad)
            ) {
                val coordTint = Color(palette.coordTintHex)
                val gridSize = minOf(maxWidth, maxHeight)
                val squareSize = gridSize / 8f
                val density = LocalDensity.current
                val squarePx = with(density) { squareSize.toPx() }

                val filesOrder = remember(flipped) { if (flipped) (7 downTo 0).toList() else (0..7).toList() }
                val ranksOrder = remember(flipped) { if (flipped) (0..7).toList() else (7 downTo 0).toList() }

                // برچسب ستون‌ها (a–h) پایین قاب
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = framePad - 1.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    filesOrder.forEach { f ->
                        Text(
                            text = ChessSquare.fileChar(f).toString(),
                            style = chessTightTextStyle(MaterialTheme.typography.labelSmall, 8.5.sp, 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = coordTint
                        )
                    }
                }

                // برچسب ردیف‌ها (۱–۸) سمت چپ قاب
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = -(framePad - 3.dp))
                        .height(gridSize),
                    verticalArrangement = Arrangement.SpaceAround
                ) {
                    ranksOrder.forEach { r ->
                        Text(
                            text = ChessSquare.rankFa(r),
                            style = chessTightTextStyle(MaterialTheme.typography.labelSmall, 8.5.sp, 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = coordTint
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.4.dp, SaffronGold.copy(alpha = 0.80f))
                        .testTag("chess_board_grid")
                ) {
                    // لایه ۱: صفحه ایستا با رگه‌های چوب/سنگ (کاملاً کش‌شده با drawWithCache)
                    ChessStaticBoardCanvas(
                        palette = palette,
                        filesOrder = filesOrder,
                        ranksOrder = ranksOrder,
                        modifier = Modifier.fillMaxSize()
                    )

                    // لایه ۲: هایلایت‌های تاکتیکی (آخرین حرکت، انتخاب، حرکت مجاز، حلقه زدن، کیش)
                    ChessDynamicHighlightsCanvas(
                        state = state,
                        filesOrder = filesOrder,
                        ranksOrder = ranksOrder,
                        selectedSquare = selectedSquare,
                        legalTargets = legalTargets,
                        inCheckKingSq = inCheckKingSq,
                        checkPulseProvider = checkPulseProvider,
                        modifier = Modifier.fillMaxSize()
                    )

                    // لایه ۳: ۶۴ خانه کلیک‌پذیر و دسترس‌پذیر با تگ‌های ثابت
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

                    // لایه ۴: مهره‌های مجسمه‌ای استانتون با سر خوردن نرم، پرش کمانی اسب و حرکت همزمان قلعه
                    val isGliding = animMove != null && glideProgress < 0.999f
                    val arcSin = if (isGliding) sin(glideProgress * PI).toFloat() else 0f
                    for (sq in 0..63) {
                        val piece = state.board.pieceAt(sq) ?: continue
                        val row = ranksOrder.indexOf(ChessSquare.rank(sq))
                        val col = filesOrder.indexOf(ChessSquare.file(sq))
                        if (row !in 0..7 || col !in 0..7) continue

                        val isMovedPiece = isGliding && sq == animMove.to
                        val isCastledRook = isGliding && animMove.isCastle && sq == animMove.castleRookTo

                        val (drawX, drawY) = if (isMovedPiece) {
                            val fromRow = ranksOrder.indexOf(ChessSquare.rank(animMove.from))
                            val fromCol = filesOrder.indexOf(ChessSquare.file(animMove.from))
                            val ix = fromCol + (col - fromCol) * glideProgress
                            val iy = fromRow + (row - fromRow) * glideProgress
                            (ix * squarePx) to (iy * squarePx)
                        } else if (isCastledRook) {
                            val fromRow = ranksOrder.indexOf(ChessSquare.rank(animMove.castleRookFrom))
                            val fromCol = filesOrder.indexOf(ChessSquare.file(animMove.castleRookFrom))
                            val ix = fromCol + (col - fromCol) * glideProgress
                            val iy = fromRow + (row - fromRow) * glideProgress
                            (ix * squarePx) to (iy * squarePx)
                        } else {
                            (col * squarePx) to (row * squarePx)
                        }

                        val hopLift = when {
                            isMovedPiece && animMove.movedPiece == ChessPieceType.KNIGHT -> arcSin
                            isCastledRook -> arcSin * 0.22f
                            else -> 0f
                        }
                        val captureScale = if (isMovedPiece && animMove.isCapture) {
                            1f + arcSin * 0.10f
                        } else {
                            1f
                        }
                        val pieceZ = if (isMovedPiece) 2f else if (isCastledRook) 1.5f else 0f

                        ChessPieceVector(
                            piece = piece,
                            showShadow = true,
                            hopLiftFraction = hopLift,
                            scaleMultiplier = captureScale,
                            modifier = Modifier
                                .size(squareSize)
                                .zIndex(pieceZ)
                                .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) }
                        )
                    }

                    // افکت ضربه روی خانه زدن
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
            .padding(top = 2.dp),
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
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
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
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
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
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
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
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("chess_settings_button")
        )
    }
}

@Composable
private fun ChessLandscapeActionGrid(
    showUndo: Boolean,
    canUndo: Boolean,
    canOfferDraw: Boolean,
    canResign: Boolean,
    onUndo: () -> Unit,
    onOfferDraw: () -> Unit,
    onResign: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showUndo) {
                BeveledGameButton(
                    text = "برگشت",
                    icon = Icons.AutoMirrored.Filled.Undo,
                    onClick = onUndo,
                    enabled = canUndo,
                    topColor = Color(0xFF3B82F6),
                    bottomLipColor = Color(0xFF1D4ED8),
                    lipDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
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
                lipDepth = 3.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chess_offer_draw_button")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BeveledGameButton(
                text = "تسلیم",
                icon = Icons.Filled.Flag,
                onClick = onResign,
                enabled = canResign,
                topColor = Color(0xFFDC4545),
                bottomLipColor = Color(0xFF991B1B),
                lipDepth = 3.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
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
                lipDepth = 3.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chess_settings_button")
            )
        }
    }
}

/**
 * نوار کنترلی فشرده مخصوص صفحه‌های باریک `320×470dp`:
 * هر دکمه هدف لمسی دقیق `48dp` دارد و با آیکون بالا + برچسب کوتاه فارسی هیچ‌گاه بریده نمی‌شود.
 */
@Composable
private fun ChessCompactActionBar(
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showUndo) {
            CompactTactileActionButton(
                text = "برگشت",
                icon = Icons.AutoMirrored.Filled.Undo,
                enabled = canUndo,
                accentColor = Color(0xFF3B82F6),
                onClick = onUndo,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chess_undo_button")
            )
        }
        CompactTactileActionButton(
            text = "تساوی",
            icon = Icons.Filled.Handshake,
            enabled = canOfferDraw,
            accentColor = Color(0xFFD99A2B),
            onClick = onOfferDraw,
            modifier = Modifier
                .weight(1f)
                .testTag("chess_offer_draw_button")
        )
        CompactTactileActionButton(
            text = "تسلیم",
            icon = Icons.Filled.Flag,
            enabled = canResign,
            accentColor = Color(0xFFDC4545),
            onClick = onResign,
            modifier = Modifier
                .weight(1f)
                .testTag("chess_resign_button")
        )
        CompactTactileActionButton(
            text = "تنظیمات",
            icon = Icons.Filled.Settings,
            enabled = true,
            accentColor = Color(0xFF475569),
            onClick = onSettings,
            modifier = Modifier
                .weight(1f)
                .testTag("chess_settings_button")
        )
    }
}

@Composable
private fun CompactTactileActionButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (enabled) accentColor else Color(0xFF334155)
    val content = if (enabled) Color.White else Color(0xFF94A3B8)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        color = bg,
        border = BorderStroke(1.dp, if (enabled) Color(0x55FFF8E1) else Color(0x28FFFFFF)),
        modifier = modifier.heightIn(min = 48.dp, max = 48.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = chessTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 11.sp),
                fontWeight = FontWeight.ExtraBold,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        color = Color(0xF5241710),
        border = BorderStroke(1.5.dp, SaffronGoldLight),
        modifier = modifier.testTag("chess_draw_offer_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "پیشنهاد تساوی از ${offererColor?.labelFa ?: "حریف"}",
                style = chessTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF3D4),
                maxLines = 1
            )
            IconButton(
                onClick = onAccept,
                modifier = Modifier.testTag("chess_accept_draw_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF059669)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "قبول", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = onDecline,
                modifier = Modifier.testTag("chess_decline_draw_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "رد", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
