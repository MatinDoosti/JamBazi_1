package com.example.ui.daberna

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import com.example.game.daberna.DabernaDaubMode
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaPlayerState
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.PersianNumberWords
import com.example.governance.PlayerId
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.TableThemeOverride
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlinx.coroutines.delay

/**
 * صفحه اصلی و تمام‌صفحه بازی #۲۳: «دبرنا» — نسخه فیزیکی رومیزی ایرانی (Phase 69).
 *
 * - میز چوب گردوی واقعی (`bg_mp_wood_table.webp`) با نورپردازی سقفی و حاشیه برنجی.
 * - چیدمان هوشمند دوحالته:
 *   ۱) افقی (Landscape) بدون اسکرول با ستون مهره‌کشی + کارت کاغذی LTR + دکمه‌های برجسته
 *   ۲) عمودی (Portrait) و نمایشگرهای فشرده (`320×470dp`) بدون برش متن فارسی یا تله اسکرول.
 * - پشتیبانی کامل از Solo-AI، Pass-and-Play، Party Caller و LAN Multiplayer.
 */
@Composable
fun DabernaGameplayScreen(
    state: DabernaMatchState,
    viewerPlayerId: PlayerId?,
    isHotseatMultiPlayer: Boolean = false,
    canControlDraw: Boolean = true,
    onDrawNextTile: () -> Unit,
    onToggleAutoDraw: (Boolean) -> Unit,
    onMarkCell: (actorPlayerId: PlayerId, cardIndex: Int, row: Int, col: Int) -> Unit,
    onClaimPrize: (actorPlayerId: PlayerId, prizeType: DabernaPrizeType) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMasterBoardSheet by remember { mutableStateOf(false) }
    var selectedPlayerId by remember { mutableStateOf(viewerPlayerId ?: state.players.firstOrNull()?.playerId) }
    var selectedCardIndex by remember { mutableIntStateOf(0) }
    var lastPlayedTile by remember { mutableStateOf<Int?>(null) }
    var lastPlayedPrizeSeq by remember { mutableStateOf<Long?>(null) }
    var hasPlayedVictory by remember { mutableStateOf(false) }
    var prizeCeremonyText by remember { mutableStateOf<String?>(null) }
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val tableThemeOverride = LocalJamBaziTableVisualPrefs.current.tableThemeOverride

    val activePlayer = remember(state.players, viewerPlayerId, selectedPlayerId, isHotseatMultiPlayer) {
        when {
            state.config.partyCallerMode -> null
            isHotseatMultiPlayer -> state.playerState(
                selectedPlayerId ?: state.players.firstOrNull()?.playerId ?: return@remember null
            ) ?: state.players.firstOrNull()
            viewerPlayerId != null -> state.playerState(viewerPlayerId) ?: state.players.firstOrNull()
            else -> state.players.firstOrNull()
        }
    }

    val safeCardIndex = activePlayer?.let {
        selectedCardIndex.coerceIn(0, (it.cards.size - 1).coerceAtLeast(0))
    } ?: 0

    // Audio feedback on tile draw
    LaunchedEffect(state.currentTile) {
        val tile = state.currentTile
        if (tile != null && tile != lastPlayedTile) {
            lastPlayedTile = tile
            GameSfxSynthesizer.play(GameSfxCue.DABERNA_TILE_DRAW)
        }
    }

    // Audio feedback & speed-scaled ceremonial stamp on prize claim / victory
    LaunchedEffect(state.lastClaimFeedback?.sequenceNumber, state.phase, animationsEnabled, animSpeed) {
        val fb = state.lastClaimFeedback
        val isNewPrize = fb != null && fb.sequenceNumber != lastPlayedPrizeSeq
        if (isNewPrize) {
            lastPlayedPrizeSeq = fb.sequenceNumber
            if (fb.accepted) {
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
                prizeCeremonyText = when (fb.prizeType) {
                    DabernaPrizeType.SINGLE_LINE -> "تک‌خط ثبت شد!"
                    DabernaPrizeType.DOUBLE_LINE -> "دوخط ثبت شد!"
                    DabernaPrizeType.DABERNA -> "دبرنا! — پایان بازی"
                }
            }
        }
        if (state.phase == DabernaPhase.MATCH_FINISHED && !hasPlayedVictory) {
            hasPlayedVictory = true
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
        if (prizeCeremonyText != null) {
            if (!GamePacingConfig.instantForTests && animationsEnabled) {
                val holdMs = when (animSpeed) {
                    GameAnimationSpeed.SLOW -> 2100L
                    GameAnimationSpeed.NORMAL -> 1600L
                    GameAnimationSpeed.FAST -> 1050L
                }
                delay(holdMs)
            }
            prizeCeremonyText = null
        }
    }

    val drawnSet = remember(state.drawnNumbers) { state.drawnSet }
    val availablePrizes = remember(activePlayer, state.prizes, drawnSet) {
        if (activePlayer == null) emptyList()
        else DabernaPrizeType.entries.filter { prize ->
            !state.isPrizeAwarded(prize) && activePlayer.canClaimPrize(prize, drawnSet)
        }
    }
    val rivals = remember(state.players, activePlayer?.playerId) {
        state.players.filter { it.playerId != activePlayer?.playerId }
    }
    val singleLineAwarded = state.isPrizeAwarded(DabernaPrizeType.SINGLE_LINE)
    val anyRivalUrgent = remember(rivals, singleLineAwarded) {
        rivals.any { rival ->
            rival.closestRemainingToDaberna() in 1..2 ||
                (!singleLineAwarded && rival.closestRemainingToLine() == 1)
        }
    }

    val shouldPulse = animationsEnabled && !GamePacingConfig.instantForTests &&
        (anyRivalUrgent || availablePrizes.isNotEmpty())
    val tensionPulseScaleState: State<Float> = if (shouldPulse) {
        val transition = rememberInfiniteTransition(label = "daberna_pulse")
        val duration = when (animSpeed) {
            GameAnimationSpeed.SLOW -> 760
            GameAnimationSpeed.NORMAL -> 620
            GameAnimationSpeed.FAST -> 440
        }
        transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "daberna_pulse_scale"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }
    val tensionPulseScale = tensionPulseScaleState.value

    // Heritage Persian wooden salon tabletop root (Phase 112)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DabernaPalette.WoodDark)
            .testTag("daberna_screen")
    ) {
        if (tableThemeOverride != TableThemeOverride.AUTO) {
            GameTableBackground(
                theme = GameSurfaceTheme.WOOD_BOARD,
                respectTableThemeOverride = true,
                showInnerTrim = true,
                modifier = Modifier.fillMaxSize()
            ) {}
        } else {
            Image(
                painter = painterResource(R.drawable.bg_daberna_salon_table),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Warm overhead lamp lighting + subtle mahogany vignette + brass inlaid hairline border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val lampBrush = Brush.radialGradient(
                        colors = listOf(Color(0x28FFF2CC), Color(0x0E000000), Color(0x78140802)),
                        center = Offset(w * 0.5f, h * 0.42f),
                        radius = maxOf(w, h) * 0.78f
                    )
                    val trimInset = 6.dp.toPx()
                    val trimCorner = 14.dp.toPx()
                    val trimBrush = Brush.linearGradient(
                        listOf(
                            DabernaPalette.GoldBright.copy(alpha = 0.28f),
                            DabernaPalette.GoldAmber.copy(alpha = 0.14f),
                            DabernaPalette.GoldBright.copy(alpha = 0.28f)
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = lampBrush)
                        drawRoundRect(
                            brush = trimBrush,
                            topLeft = Offset(trimInset, trimInset),
                            size = Size((w - trimInset * 2f).coerceAtLeast(0f), (h - trimInset * 2f).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius(trimCorner, trimCorner),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                val isLandscape = maxWidth >= maxHeight
                val isCompact = maxHeight < 560.dp || maxWidth < 360.dp

                val onValidCellClick: (Int, Int) -> Unit = { r, c ->
                    val player = activePlayer
                    val card = player?.cards?.getOrNull(safeCardIndex)
                    val num = card?.valueAt(r, c)
                    if (player != null && num != null && num in drawnSet) {
                        GameSfxSynthesizer.play(GameSfxCue.DABERNA_CHIP_PLACE)
                        onMarkCell(player.playerId, safeCardIndex, r, c)
                    }
                }

                if (isLandscape) {
                    DabernaLandscapeTabletop(
                        state = state,
                        activePlayer = activePlayer,
                        rivals = rivals,
                        drawnSet = drawnSet,
                        availablePrizes = availablePrizes,
                        singleLineAwarded = singleLineAwarded,
                        tensionPulseScale = tensionPulseScale,
                        safeCardIndex = safeCardIndex,
                        isHotseatMultiPlayer = isHotseatMultiPlayer,
                        canControlDraw = canControlDraw,
                        compact = maxHeight < 420.dp,
                        onSelectPlayer = {
                            selectedPlayerId = it
                            selectedCardIndex = 0
                        },
                        onSelectCard = { selectedCardIndex = it },
                        onOpenMasterBoard = { showMasterBoardSheet = true },
                        onDrawNextTile = onDrawNextTile,
                        onToggleAutoDraw = onToggleAutoDraw,
                        onCellClick = onValidCellClick,
                        onClaimPrize = { prize ->
                            if (activePlayer != null) onClaimPrize(activePlayer.playerId, prize)
                        },
                        onOpenGuide = onOpenGuide,
                        onOpenQuickSettings = onOpenQuickSettings,
                        onExit = onExit
                    )
                } else {
                    DabernaPortraitTabletop(
                        state = state,
                        activePlayer = activePlayer,
                        rivals = rivals,
                        drawnSet = drawnSet,
                        availablePrizes = availablePrizes,
                        singleLineAwarded = singleLineAwarded,
                        tensionPulseScale = tensionPulseScale,
                        safeCardIndex = safeCardIndex,
                        isHotseatMultiPlayer = isHotseatMultiPlayer,
                        canControlDraw = canControlDraw,
                        compact = isCompact,
                        onSelectPlayer = {
                            selectedPlayerId = it
                            selectedCardIndex = 0
                        },
                        onSelectCard = { selectedCardIndex = it },
                        onOpenMasterBoard = { showMasterBoardSheet = true },
                        onDrawNextTile = onDrawNextTile,
                        onToggleAutoDraw = onToggleAutoDraw,
                        onCellClick = onValidCellClick,
                        onClaimPrize = { prize ->
                            if (activePlayer != null) onClaimPrize(activePlayer.playerId, prize)
                        },
                        onOpenGuide = onOpenGuide,
                        onOpenQuickSettings = onOpenQuickSettings,
                        onExit = onExit
                    )
                }
            }
        }

        // Floating Prize/Penalty Popup
        state.lastClaimFeedback?.let { fb ->
            FloatingDeltaPopup(
                text = if (fb.accepted) {
                    "${fb.prizeType.buttonLabelFa} ${dabernaBidiIsolate("+${PersianDigits.format(fb.prizeType.points)}")}"
                } else {
                    "خطا!"
                },
                trigger = fb.sequenceNumber,
                positive = fb.accepted,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 84.dp)
            )
        }

        // Non-blocking ceremonial prize stamp banner
        prizeCeremonyText?.let { ceremonyLabel ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
                    .testTag("daberna_ceremony_banner"),
                shape = RoundedCornerShape(999.dp),
                color = Color(0xEE2B1206),
                border = BorderStroke(1.6.dp, DabernaPalette.GoldBright)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_daberna_prize_ribbon),
                        contentDescription = ceremonyLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = ceremonyLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = DabernaPalette.GoldBright,
                        maxLines = 1
                    )
                }
            }
        }

        // Celebration Confetti
        ConfettiCannonOverlay(
            active = state.phase == DabernaPhase.MATCH_FINISHED ||
                state.lastClaimFeedback?.accepted == true
        )

        // Compact Landscape-safe Victory Dialog
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            DabernaResultOverlay(
                state = state,
                viewerPlayerId = activePlayer?.playerId ?: viewerPlayerId,
                onRematch = onRematch,
                onExit = onExit
            )
        }

        // Compact Landscape-safe Carved Wood 1–90 Master Caller Board Dialog
        if (showMasterBoardSheet) {
            DabernaMasterBoardSheet(
                maxNumber = state.totalTiles,
                drawnNumbers = state.drawnNumbers,
                currentTile = state.currentTile,
                onDismiss = { showMasterBoardSheet = false }
            )
        }
    }
}

@Composable
private fun DabernaLandscapeTabletop(
    state: DabernaMatchState,
    activePlayer: DabernaPlayerState?,
    rivals: List<DabernaPlayerState>,
    drawnSet: Set<Int>,
    availablePrizes: List<DabernaPrizeType>,
    singleLineAwarded: Boolean,
    tensionPulseScale: Float,
    safeCardIndex: Int,
    isHotseatMultiPlayer: Boolean,
    canControlDraw: Boolean,
    compact: Boolean,
    onSelectPlayer: (PlayerId) -> Unit,
    onSelectCard: (Int) -> Unit,
    onOpenMasterBoard: () -> Unit,
    onDrawNextTile: () -> Unit,
    onToggleAutoDraw: (Boolean) -> Unit,
    onCellClick: (row: Int, col: Int) -> Unit,
    onClaimPrize: (DabernaPrizeType) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        DabernaTopBar(
            state = state,
            canControlDraw = canControlDraw,
            compact = true,
            onOpenMasterBoard = onOpenMasterBoard,
            onToggleAutoDraw = onToggleAutoDraw,
            onOpenGuide = onOpenGuide,
            onOpenQuickSettings = onOpenQuickSettings,
            onExit = onExit
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Caller & Pouch Column (Right side in RTL = natural starting eye zone)
            Surface(
                modifier = Modifier
                    .weight(0.32f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF281108).copy(alpha = 0.88f),
                border = BorderStroke(1.4.dp, DabernaPalette.GoldAmber.copy(alpha = 0.58f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    VelvetDrawPouchBadge(
                        remainingCount = state.remainingTilesCount,
                        totalCount = state.totalTiles,
                        compact = true,
                        onClick = if (canControlDraw) onDrawNextTile else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Center turned-wood barrel token + Persian spoken word
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        WoodenBarrelTile(
                            number = state.currentTile,
                            size = if (compact) 62.dp else 78.dp,
                            modifier = Modifier.testTag("daberna_current_tile")
                        )
                        Text(
                            text = state.currentTile?.let { PersianNumberWords.toWords(it) } ?: "آماده مهره‌کشی",
                            fontSize = if (compact) 11.sp else 12.5.sp,
                            fontWeight = FontWeight.Black,
                            color = DabernaPalette.GoldBright,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.autoDrawEnabled) "مهره‌کشی خودکار فعال" else "مهره‌کشی دستی",
                            fontSize = 9.sp,
                            color = Color(0xFFFDE68A).copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }

                    // Carved wooden Recent Calls Rail
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "مهره‌های اخیر",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A).copy(alpha = 0.75f)
                        )
                        RecentTilesStrip(
                            recentTiles = state.recentSixTiles,
                            maxVisible = 5
                        )
                    }

                    // Controls anchored at bottom of caller column
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (state.config.partyCallerMode) {
                            DabernaCompactActionButton(
                                text = if (state.autoDrawEnabled) "توقف خودکار" else "شروع خودکار",
                                onClick = { onToggleAutoDraw(!state.autoDrawEnabled) },
                                topColor = if (state.autoDrawEnabled) Color(0xFFB45309) else DabernaPalette.TealInk,
                                bottomColor = if (state.autoDrawEnabled) Color(0xFF78350F) else Color(0xFF115E59),
                                height = 36.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daberna_toggle_autodraw_button")
                            )
                        }
                        if (canControlDraw && state.phase != DabernaPhase.MATCH_FINISHED) {
                            DabernaCompactActionButton(
                                text = if (state.drawnNumbers.isEmpty()) "کشیدن اولین مهره" else "مهره بعدی",
                                onClick = onDrawNextTile,
                                enabled = state.remainingTilesCount > 0,
                                topColor = DabernaPalette.GoldAmber,
                                bottomColor = DabernaPalette.GoldDeep,
                                contentColor = Color(0xFF2B1206),
                                height = if (compact) 36.dp else 42.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daberna_draw_tile_button")
                            )
                        }
                    }
                }
            }

            // Main Playfield Column (Master 1–90 Board OR Tickets + Claims)
            Column(
                modifier = Modifier
                    .weight(0.68f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
            ) {
                if (state.config.partyCallerMode) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        DabernaMasterBoardGrid(
                            maxNumber = state.totalTiles,
                            drawnSet = drawnSet,
                            currentTile = state.currentTile,
                            compact = true,
                            fillAvailableHeight = true
                        )
                    }
                } else {
                    // Prize tracker row + Rival tension / Hotseat player tabs on a slim row
                    DabernaPrizeTrackerRow(
                        prizes = state.prizes,
                        availableToMe = availablePrizes,
                        compact = true
                    )

                    DabernaPlayersOrRivalsStrip(
                        state = state,
                        activePlayer = activePlayer,
                        rivals = rivals,
                        drawnSet = drawnSet,
                        singleLineAwarded = singleLineAwarded,
                        tensionPulseScale = tensionPulseScale,
                        isHotseatMultiPlayer = isHotseatMultiPlayer,
                        onSelectPlayer = onSelectPlayer
                    )

                    if (activePlayer != null && activePlayer.cards.size > 1) {
                        DabernaCardSwitcherRow(
                            player = activePlayer,
                            selectedCardIndex = safeCardIndex,
                            drawnSet = drawnSet,
                            isManualMode = state.config.daubMode == DabernaDaubMode.MANUAL,
                            compact = true,
                            onSelectCard = onSelectCard
                        )
                    }

                    // Physical Cardstock Ticket Centerpiece (auto-sized to zero-scroll fit)
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val card = activePlayer?.cards?.getOrNull(safeCardIndex)
                        if (activePlayer != null && card != null) {
                            val showGuide = !compact && maxHeight >= 180.dp
                            val headerAllowance = if (showGuide) 58.dp else 44.dp
                            val computedCellH = ((maxHeight - headerAllowance) / card.rows)
                                .coerceIn(28.dp, 58.dp)
                            DabernaParchmentCardView(
                                card = card,
                                variant = state.variant,
                                markedNumbers = activePlayer.markedSetFor(safeCardIndex),
                                drawnSet = drawnSet,
                                currentTile = state.currentTile,
                                isManualMode = state.config.daubMode == DabernaDaubMode.MANUAL,
                                isInteractive = state.phase != DabernaPhase.MATCH_FINISHED &&
                                    state.config.daubMode == DabernaDaubMode.MANUAL,
                                compact = compact || maxHeight < 170.dp,
                                showColumnGuide = showGuide,
                                maxCellHeight = computedCellH,
                                onCellClick = onCellClick
                            )
                        }
                    }

                    if (state.lastActionEventFa.isNotBlank()) {
                        Text(
                            text = state.lastActionEventFa,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    DabernaClaimActionsRow(
                        state = state,
                        activePlayer = activePlayer,
                        availablePrizes = availablePrizes,
                        pulseScale = tensionPulseScale,
                        compact = true,
                        onClaimPrize = onClaimPrize
                    )
                }
            }
        }
    }
}

@Composable
private fun DabernaPortraitTabletop(
    state: DabernaMatchState,
    activePlayer: DabernaPlayerState?,
    rivals: List<DabernaPlayerState>,
    drawnSet: Set<Int>,
    availablePrizes: List<DabernaPrizeType>,
    singleLineAwarded: Boolean,
    tensionPulseScale: Float,
    safeCardIndex: Int,
    isHotseatMultiPlayer: Boolean,
    canControlDraw: Boolean,
    compact: Boolean,
    onSelectPlayer: (PlayerId) -> Unit,
    onSelectCard: (Int) -> Unit,
    onOpenMasterBoard: () -> Unit,
    onDrawNextTile: () -> Unit,
    onToggleAutoDraw: (Boolean) -> Unit,
    onCellClick: (row: Int, col: Int) -> Unit,
    onClaimPrize: (DabernaPrizeType) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        // 1) Compact Top Bar
        DabernaTopBar(
            state = state,
            canControlDraw = canControlDraw,
            compact = compact,
            onOpenMasterBoard = onOpenMasterBoard,
            onToggleAutoDraw = onToggleAutoDraw,
            onOpenGuide = onOpenGuide,
            onOpenQuickSettings = onOpenQuickSettings,
            onExit = onExit
        )

        // 2) Tactile Caller Showcase: Velvet Pouch + Persian Word + 3D Wooden Barrel Tile + Recent Calls Rail
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
            color = Color(0xFF281108).copy(alpha = 0.88f),
            border = BorderStroke(1.3.dp, DabernaPalette.GoldAmber.copy(alpha = 0.58f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 7.dp else 10.dp,
                        vertical = if (compact) 5.dp else 8.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    VelvetDrawPouchBadge(
                        remainingCount = state.remainingTilesCount,
                        totalCount = state.totalTiles,
                        compact = compact,
                        onClick = if (canControlDraw) onDrawNextTile else null
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = state.currentTile?.let { PersianNumberWords.toWords(it) } ?: "آماده مهره‌کشی",
                            fontSize = if (compact) 12.sp else 14.sp,
                            fontWeight = FontWeight.Black,
                            color = DabernaPalette.GoldBright,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.autoDrawEnabled) "خودکار فعال" else "مهره‌کشی دستی",
                            fontSize = if (compact) 8.5.sp else 9.5.sp,
                            color = Color(0xFFFDE68A).copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }

                    WoodenBarrelTile(
                        number = state.currentTile,
                        size = when {
                            state.config.partyCallerMode && !compact -> 76.dp
                            compact -> 46.dp
                            else -> 60.dp
                        },
                        modifier = Modifier.testTag("daberna_current_tile")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (compact) "اخیر:" else "۶ مهره اخیر:",
                        fontSize = if (compact) 8.5.sp else 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A).copy(alpha = 0.80f),
                        maxLines = 1
                    )
                    RecentTilesStrip(
                        recentTiles = state.recentSixTiles,
                        maxVisible = if (compact) 5 else 6
                    )
                }
            }
        }

        // 3) Mode Content
        if (state.config.partyCallerMode) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                DabernaMasterBoardGrid(
                    maxNumber = state.totalTiles,
                    drawnSet = drawnSet,
                    currentTile = state.currentTile,
                    compact = compact,
                    fillAvailableHeight = compact
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (compact) {
                    DabernaCompactActionButton(
                        text = if (state.autoDrawEnabled) "توقف خودکار" else "شروع خودکار",
                        onClick = { onToggleAutoDraw(!state.autoDrawEnabled) },
                        topColor = if (state.autoDrawEnabled) Color(0xFFB45309) else DabernaPalette.TealInk,
                        bottomColor = if (state.autoDrawEnabled) Color(0xFF78350F) else Color(0xFF115E59),
                        height = 38.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daberna_toggle_autodraw_button")
                    )
                    DabernaCompactActionButton(
                        text = "مهره بعدی",
                        onClick = onDrawNextTile,
                        enabled = state.remainingTilesCount > 0 && state.phase != DabernaPhase.MATCH_FINISHED,
                        topColor = DabernaPalette.VelvetTop,
                        bottomColor = DabernaPalette.VelvetDeep,
                        height = 38.dp,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("daberna_draw_tile_button")
                    )
                } else {
                    BeveledGameButton(
                        text = if (state.autoDrawEnabled) "توقف خودکار" else "شروع خودکار",
                        onClick = { onToggleAutoDraw(!state.autoDrawEnabled) },
                        topColor = if (state.autoDrawEnabled) Color(0xFFB45309) else DabernaPalette.TealInk,
                        bottomLipColor = if (state.autoDrawEnabled) Color(0xFF78350F) else Color(0xFF115E59),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daberna_toggle_autodraw_button")
                    )
                    BeveledGameButton(
                        text = "مهره بعدی",
                        onClick = onDrawNextTile,
                        enabled = state.remainingTilesCount > 0 && state.phase != DabernaPhase.MATCH_FINISHED,
                        topColor = DabernaPalette.VelvetTop,
                        bottomLipColor = DabernaPalette.VelvetDeep,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("daberna_draw_tile_button")
                    )
                }
            }
        } else {
            DabernaPrizeTrackerRow(
                prizes = state.prizes,
                availableToMe = availablePrizes,
                compact = compact
            )

            DabernaPlayersOrRivalsStrip(
                state = state,
                activePlayer = activePlayer,
                rivals = rivals,
                drawnSet = drawnSet,
                singleLineAwarded = singleLineAwarded,
                tensionPulseScale = tensionPulseScale,
                isHotseatMultiPlayer = isHotseatMultiPlayer,
                onSelectPlayer = onSelectPlayer
            )

            if (activePlayer != null && activePlayer.cards.size > 1) {
                DabernaCardSwitcherRow(
                    player = activePlayer,
                    selectedCardIndex = safeCardIndex,
                    drawnSet = drawnSet,
                    isManualMode = state.config.daubMode == DabernaDaubMode.MANUAL,
                    compact = compact,
                    onSelectCard = onSelectCard
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val card = activePlayer?.cards?.getOrNull(safeCardIndex)
                if (activePlayer != null && card != null) {
                    val showGuide = !compact && maxHeight >= 185.dp
                    val headerAllowance = if (showGuide) 60.dp else 44.dp
                    val computedCellH = ((maxHeight - headerAllowance) / card.rows)
                        .coerceIn(30.dp, 60.dp)
                    DabernaParchmentCardView(
                        card = card,
                        variant = state.variant,
                        markedNumbers = activePlayer.markedSetFor(safeCardIndex),
                        drawnSet = drawnSet,
                        currentTile = state.currentTile,
                        isManualMode = state.config.daubMode == DabernaDaubMode.MANUAL,
                        isInteractive = state.phase != DabernaPhase.MATCH_FINISHED &&
                            state.config.daubMode == DabernaDaubMode.MANUAL,
                        compact = compact,
                        showColumnGuide = showGuide,
                        maxCellHeight = computedCellH,
                        onCellClick = onCellClick
                    )
                }
            }

            if (state.lastActionEventFa.isNotBlank() && !compact) {
                Text(
                    text = state.lastActionEventFa,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFDE68A),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            DabernaClaimActionsRow(
                state = state,
                activePlayer = activePlayer,
                availablePrizes = availablePrizes,
                pulseScale = tensionPulseScale,
                compact = compact,
                onClaimPrize = onClaimPrize
            )

            if (canControlDraw && state.phase != DabernaPhase.MATCH_FINISHED) {
                if (compact) {
                    DabernaCompactActionButton(
                        text = if (state.drawnNumbers.isEmpty()) "کشیدن اولین مهره" else "مهره بعدی",
                        onClick = onDrawNextTile,
                        enabled = state.remainingTilesCount > 0,
                        topColor = DabernaPalette.GoldAmber,
                        bottomColor = DabernaPalette.GoldDeep,
                        contentColor = Color(0xFF2B1206),
                        height = 36.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daberna_draw_tile_button")
                    )
                } else {
                    BeveledGameButton(
                        text = if (state.drawnNumbers.isEmpty()) "کشیدن اولین مهره" else "مهره بعدی",
                        onClick = onDrawNextTile,
                        enabled = state.remainingTilesCount > 0,
                        topColor = DabernaPalette.GoldAmber,
                        bottomLipColor = DabernaPalette.GoldDeep,
                        contentColor = Color(0xFF2B1206),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daberna_draw_tile_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun DabernaTopBar(
    state: DabernaMatchState,
    canControlDraw: Boolean,
    compact: Boolean,
    onOpenMasterBoard: () -> Unit,
    onToggleAutoDraw: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF261007).copy(alpha = 0.72f))
            .border(0.9.dp, DabernaPalette.GoldAmber.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
            .padding(horizontal = 4.dp, vertical = if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.size(if (compact) 30.dp else 34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = Color(0xFFFFF8E7),
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                )
            }
            Column {
                Text(
                    text = if (state.config.partyCallerMode) "کیسه دبرنا دورهمی" else "دبرنا",
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.Black,
                    color = DabernaPalette.GoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.config.partyCallerMode) {
                        "۱ تا ${PersianDigits.format(state.totalTiles)} • کارت کاغذی"
                    } else {
                        "${state.variant.titleFa} • ${state.config.daubMode.titleFa}"
                    },
                    fontSize = if (compact) 8.5.sp else 9.5.sp,
                    color = Color(0xFFFDE68A).copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!state.config.partyCallerMode) {
                Surface(
                    modifier = Modifier
                        .clickable(onClick = onOpenMasterBoard)
                        .testTag("daberna_master_board_button"),
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF471F0E),
                    border = BorderStroke(1.dp, DabernaPalette.GoldAmber.copy(alpha = 0.78f))
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 6.dp else 8.dp,
                            vertical = if (compact) 4.dp else 5.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridOn,
                            contentDescription = null,
                            tint = DabernaPalette.GoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (compact) {
                                dabernaBidiIsolate("۱-${PersianDigits.format(state.totalTiles)}")
                            } else {
                                "تخته ۱ تا ${PersianDigits.format(state.totalTiles)}"
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFF8E7),
                            maxLines = 1
                        )
                    }
                }
            }
            if (canControlDraw && state.phase != DabernaPhase.MATCH_FINISHED) {
                IconButton(
                    onClick = { onToggleAutoDraw(!state.autoDrawEnabled) },
                    modifier = Modifier
                        .size(if (compact) 30.dp else 32.dp)
                        .testTag("daberna_pause_button")
                ) {
                    Icon(
                        imageVector = if (state.autoDrawEnabled) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.autoDrawEnabled) "توقف" else "ادامه",
                        tint = DabernaPalette.GoldBright,
                        modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                    )
                }
            }
            IconButton(
                onClick = onOpenGuide,
                modifier = Modifier.size(if (compact) 28.dp else 32.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = "راهنما",
                    tint = Color(0xFFFFF8E7),
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                )
            }
            IconButton(
                onClick = onOpenQuickSettings,
                modifier = Modifier.size(if (compact) 28.dp else 32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "تنظیمات",
                    tint = Color(0xFFFFF8E7),
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                )
            }
        }
    }
}

@Composable
private fun DabernaPlayersOrRivalsStrip(
    state: DabernaMatchState,
    activePlayer: DabernaPlayerState?,
    rivals: List<DabernaPlayerState>,
    drawnSet: Set<Int>,
    singleLineAwarded: Boolean,
    tensionPulseScale: Float,
    isHotseatMultiPlayer: Boolean,
    onSelectPlayer: (PlayerId) -> Unit
) {
    if (isHotseatMultiPlayer && state.players.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("daberna_opponent_strip"),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            state.players.forEach { p ->
                val isSelected = p.playerId == activePlayer?.playerId
                val hasUnmarked = p.unmarkedDrawnCount(drawnSet) > 0
                Surface(
                    modifier = Modifier
                        .clickable { onSelectPlayer(p.playerId) }
                        .testTag("daberna_player_tab_${p.seatIndex}"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) DabernaPalette.GoldAmber else Color(0xFF3E1C0E),
                    border = BorderStroke(
                        1.1.dp,
                        if (isSelected) Color.White else Color(0x44FDE68A)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasUnmarked && state.config.daubMode == DabernaDaubMode.MANUAL) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(DabernaPalette.CrimsonInk)
                            )
                        }
                        Text(
                            text = "${p.displayName} (${PersianDigits.format(p.score)})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isSelected) Color(0xFF2B1206) else Color(0xFFFFF8E7),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    } else if (rivals.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("daberna_opponent_strip"),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            rivals.forEach { rival ->
                DabernaOpponentTensionBadge(
                    rival = rival,
                    singleLineAwarded = singleLineAwarded,
                    pulseScale = tensionPulseScale
                )
            }
        }
    }
}

@Composable
private fun DabernaCardSwitcherRow(
    player: DabernaPlayerState,
    selectedCardIndex: Int,
    drawnSet: Set<Int>,
    isManualMode: Boolean,
    compact: Boolean,
    onSelectCard: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        player.cards.forEachIndexed { idx, card ->
            val isSelected = idx == selectedCardIndex
            val theme = ticketThemeFor(idx)
            val marked = player.markedSetFor(idx)
            val unmarkedHere = card.allNumbers.count { it in drawnSet && it !in marked }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectCard(idx) }
                    .testTag("daberna_card_tab_$idx"),
                shape = RoundedCornerShape(9.dp),
                color = if (isSelected) theme.headerTop else Color(0xFF33180C),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.9.dp,
                    color = if (isSelected) DabernaPalette.GoldBright else theme.accentColor.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(
                        vertical = if (compact) 3.dp else 4.dp,
                        horizontal = 6.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(theme.accentColor)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "کارت ${PersianDigits.format(idx + 1)}",
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1
                    )
                    if (unmarkedHere > 0 && isManualMode) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DabernaPalette.GoldBright
                        ) {
                            Text(
                                text = PersianDigits.format(unmarkedHere),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF2B1206),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DabernaClaimActionsRow(
    state: DabernaMatchState,
    activePlayer: DabernaPlayerState?,
    availablePrizes: List<DabernaPrizeType>,
    pulseScale: Float,
    compact: Boolean,
    onClaimPrize: (DabernaPrizeType) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val claimSpecs = listOf(
            Triple(DabernaPrizeType.SINGLE_LINE, "daberna_claim_single_line", DabernaPalette.TealInk to Color(0xFF0C4A43)),
            Triple(DabernaPrizeType.DOUBLE_LINE, "daberna_claim_double_line", Color(0xFFD97706) to Color(0xFF78350F)),
            Triple(DabernaPrizeType.DABERNA, "daberna_claim_daberna", DabernaPalette.VelvetTop to DabernaPalette.VelvetDeep)
        )
        claimSpecs.forEach { (prize, tag, colors) ->
            val awarded = state.isPrizeAwarded(prize)
            val ready = !awarded && prize in availablePrizes
            val btnModifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    if (ready) {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                }
                .drawWithContent {
                    drawContent()
                    if (ready) {
                        val pulseAlpha = ((pulseScale - 1.0f) / 0.045f).coerceIn(0f, 1f) * 0.55f + 0.45f
                        val strokeW = 2.dp.toPx()
                        drawRoundRect(
                            color = DabernaPalette.GoldBright.copy(alpha = pulseAlpha),
                            topLeft = Offset(strokeW / 2f, strokeW / 2f),
                            size = Size((size.width - strokeW).coerceAtLeast(0f), (size.height - strokeW).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                            style = Stroke(width = strokeW)
                        )
                    }
                }
                .testTag(tag)

            if (compact) {
                DabernaCompactActionButton(
                    text = if (awarded) "✓ ${prize.titleFa}" else prize.buttonLabelFa,
                    onClick = { onClaimPrize(prize) },
                    enabled = !awarded && activePlayer != null && state.phase != DabernaPhase.MATCH_FINISHED,
                    topColor = if (ready) Color(0xFF16A34A) else colors.first,
                    bottomColor = if (ready) Color(0xFF14532D) else colors.second,
                    height = 36.dp,
                    modifier = btnModifier
                )
            } else {
                BeveledGameButton(
                    text = if (awarded) "✓ ${prize.titleFa}" else prize.buttonLabelFa,
                    onClick = { onClaimPrize(prize) },
                    enabled = !awarded && activePlayer != null && state.phase != DabernaPhase.MATCH_FINISHED,
                    topColor = if (ready) Color(0xFF16A34A) else colors.first,
                    bottomLipColor = if (ready) Color(0xFF14532D) else colors.second,
                    cornerRadius = 12.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = btnModifier
                )
            }
        }
    }
}

/**
 * دکمه فشرده سه‌بعدی با لبه برنجی/چوبی برای چیدمان‌های Landscape و صفحه‌های کوچک `320×470dp`.
 */
@Composable
private fun DabernaCompactActionButton(
    text: String,
    onClick: () -> Unit,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = Color.White,
    height: Dp = 36.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lip = 3.dp
    val shape = RoundedCornerShape(10.dp)
    val effectiveTop = if (enabled) topColor else Color(0xFF6B7280)
    val effectiveBottom = if (enabled) bottomColor else Color(0xFF4B5563)
    val effectiveText = if (enabled) contentColor else Color.White.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .height(height + lip)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .background(effectiveBottom, shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = if (isPressed && enabled) lip - 1.dp else 0.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            effectiveTop.copy(alpha = 0.92f),
                            effectiveTop
                        )
                    ),
                    shape
                )
                .border(0.8.dp, Color.White.copy(alpha = if (enabled) 0.28f else 0.1f), shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                color = effectiveText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}
