package com.example.ui.daberna

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.daberna.DabernaDaubMode
import com.example.game.daberna.DabernaMatchState
import com.example.game.daberna.DabernaPhase
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.PersianNumberWords
import com.example.governance.PlayerId
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

/**
 * صفحه اصلی و تمام‌صفحه بازی #۲۳: «دبرنا» (Daberna — Authentic Iranian 90-Ball Lotto).
 *
 * - بدون اسکرول (`statusBarsPadding()` + `navigationBarsPadding()`) روی میز چوب گردو.
 * - پشتیبانی کامل از:
 *   ۱) تک‌نفره با ربات‌ها (Solo-AI)
 *   ۲) چندنفره روی یک گوشی (۲ تا ۴ بازیکن بدون پرده حریم خصوصی با تب بازیکن)
 *   ۳) «حالت کیسه مهره‌کشی دورهمی» (مهره‌کشی ۱ تا ۹۰ + جدول مرجع برای کارت‌های کاغذی)
 *   ۴) شبکه محلی (LAN) با کارت‌های یکتای هر گوشی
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

    val activePlayer = remember(state.players, viewerPlayerId, selectedPlayerId, isHotseatMultiPlayer) {
        when {
            state.config.partyCallerMode -> null
            isHotseatMultiPlayer -> state.playerState(selectedPlayerId ?: state.players.firstOrNull()?.playerId ?: return@remember null)
                ?: state.players.firstOrNull()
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

    // Audio feedback on prize claim & victory
    LaunchedEffect(state.lastClaimFeedback?.sequenceNumber, state.phase) {
        val fb = state.lastClaimFeedback
        if (fb != null && fb.sequenceNumber != lastPlayedPrizeSeq) {
            lastPlayedPrizeSeq = fb.sequenceNumber
            if (fb.accepted) {
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            }
        }
        if (state.phase == DabernaPhase.MATCH_FINISHED && !hasPlayedVictory) {
            hasPlayedVictory = true
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val drawnSet = remember(state.drawnNumbers) { state.drawnSet }
    val availablePrizes = remember(activePlayer, state.prizes, drawnSet) {
        if (activePlayer == null) emptyList()
        else DabernaPrizeType.entries.filter { prize ->
            !state.isPrizeAwarded(prize) && activePlayer.canClaimPrize(prize, drawnSet)
        }
    }

    GameTableBackground(
        theme = GameSurfaceTheme.WOOD_BOARD,
        modifier = modifier
            .fillMaxSize()
            .testTag("daberna_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1) Compact Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = Color(0xFFFFF8E7)
                        )
                    }
                    Column {
                        Text(
                            text = if (state.config.partyCallerMode) "کیسه دبرنا دورهمی" else "دبرنا",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = DabernaPalette.GoldBright,
                            maxLines = 1
                        )
                        Text(
                            text = if (state.config.partyCallerMode) {
                                "۱ تا ${PersianDigits.format(state.totalTiles)} • کارت‌های کاغذی"
                            } else {
                                "${state.variant.titleFa} • ${state.config.daubMode.titleFa}"
                            },
                            fontSize = 10.sp,
                            color = Color(0xFFFDE68A).copy(alpha = 0.82f),
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!state.config.partyCallerMode) {
                        Surface(
                            modifier = Modifier
                                .clickable { showMasterBoardSheet = true }
                                .testTag("daberna_master_board_button"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF421C0D),
                            border = BorderStroke(1.dp, DabernaPalette.GoldAmber.copy(alpha = 0.72f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridOn,
                                    contentDescription = null,
                                    tint = DabernaPalette.GoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "جدول ۱ تا ${PersianDigits.format(state.totalTiles)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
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
                                .size(34.dp)
                                .testTag("daberna_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.autoDrawEnabled) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.autoDrawEnabled) "توقف" else "ادامه",
                                tint = DabernaPalette.GoldBright
                            )
                        }
                    }
                    IconButton(onClick = onOpenGuide, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "راهنما",
                            tint = Color(0xFFFFF8E7)
                        )
                    }
                    IconButton(onClick = onOpenQuickSettings, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "تنظیمات",
                            tint = Color(0xFFFFF8E7)
                        )
                    }
                }
            }

            // 2) Top Showcase: Velvet Pouch + 3D Wooden Tile + Persian Word + Recent 6
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF2E1409).copy(alpha = 0.86f),
                border = BorderStroke(1.5.dp, DabernaPalette.GoldAmber.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        VelvetDrawPouchBadge(
                            remainingCount = state.remainingTilesCount,
                            totalCount = state.totalTiles,
                            onClick = if (canControlDraw) onDrawNextTile else null
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = state.currentTile?.let { PersianNumberWords.toWords(it) } ?: "آماده مهره‌کشی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = DabernaPalette.GoldBright,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.autoDrawEnabled) "خودکار فعال" else "مهره‌کشی دستی",
                                fontSize = 10.sp,
                                color = Color(0xFFFDE68A).copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }

                        WoodenBarrelTile(
                            number = state.currentTile,
                            size = if (state.config.partyCallerMode) 76.dp else 58.dp,
                            modifier = Modifier.testTag("daberna_current_tile")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "۶ مهره اخیر:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A).copy(alpha = 0.8f)
                        )
                        RecentTilesStrip(recentTiles = state.recentSixTiles)
                    }
                }
            }

            // 3) Mode Content: Party Caller Master Board OR Digital Cards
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
                        currentTile = state.currentTile
                    )
                }

                // Party Caller Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BeveledGameButton(
                        text = if (state.autoDrawEnabled) "توقف خودکار" else "شروع خودکار",
                        onClick = { onToggleAutoDraw(!state.autoDrawEnabled) },
                        topColor = if (state.autoDrawEnabled) Color(0xFFB45309) else Color(0xFF0F766E),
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
            } else {
                // Prize tracker pills
                DabernaPrizeTrackerRow(
                    prizes = state.prizes,
                    availableToMe = availablePrizes
                )

                // Hotseat player tabs OR Rival closeness pills
                if (isHotseatMultiPlayer && state.players.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.players.forEach { p ->
                            val isSelected = p.playerId == activePlayer?.playerId
                            val hasUnmarked = p.unmarkedDrawnCount(drawnSet) > 0
                            Surface(
                                modifier = Modifier
                                    .clickable {
                                        selectedPlayerId = p.playerId
                                        selectedCardIndex = 0
                                    }
                                    .testTag("daberna_player_tab_${p.seatIndex}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) DabernaPalette.GoldAmber else Color(0xFF3E1C0E),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isSelected) Color.White else Color(0x44FDE68A)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) Color(0xFF2B1206) else Color(0xFFFFF8E7),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val rivals = state.players.filter { it.playerId != activePlayer?.playerId }
                    if (rivals.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rivals.forEach { rival ->
                                val rem = rival.closestRemainingToDaberna()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF2B1208).copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (rem <= 3) DabernaPalette.CrimsonInk else Color(0x33FDE68A)
                                    )
                                ) {
                                    Text(
                                        text = "${rival.displayName}: ${PersianDigits.format(rem)} تا دبرنا",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rem <= 3) Color(0xFFFDA4AF) else Color(0xFFFDE68A),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-card switcher tabs (2 or 3 cards)
                if (activePlayer != null && activePlayer.cards.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activePlayer.cards.forEachIndexed { idx, card ->
                            val isSelected = idx == safeCardIndex
                            val marked = activePlayer.markedSetFor(idx)
                            val unmarkedHere = card.allNumbers.count { it in drawnSet && it !in marked }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedCardIndex = idx }
                                    .testTag("daberna_card_tab_$idx"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) DabernaPalette.TealInk else Color(0xFF3E1C0E),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isSelected) DabernaPalette.GoldBright else Color(0x33FDE68A)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "کارت ${PersianDigits.format(idx + 1)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    if (unmarkedHere > 0 && state.config.daubMode == DabernaDaubMode.MANUAL) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(DabernaPalette.GoldBright)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Authentic Parchment Card centerpiece
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (activePlayer != null) {
                        val card = activePlayer.cards.getOrNull(safeCardIndex)
                        if (card != null) {
                            DabernaParchmentCardView(
                                card = card,
                                markedNumbers = activePlayer.markedSetFor(safeCardIndex),
                                drawnSet = drawnSet,
                                currentTile = state.currentTile,
                                isManualMode = state.config.daubMode == DabernaDaubMode.MANUAL,
                                isInteractive = state.phase != DabernaPhase.MATCH_FINISHED &&
                                    state.config.daubMode == DabernaDaubMode.MANUAL,
                                onCellClick = { r, c ->
                                    val num = card.valueAt(r, c)
                                    if (num != null && num in drawnSet) {
                                        GameSfxSynthesizer.play(GameSfxCue.DABERNA_CHIP_PLACE)
                                        onMarkCell(activePlayer.playerId, safeCardIndex, r, c)
                                    }
                                }
                            )
                        }
                    }
                }

                // Event status strip
                if (state.lastActionEventFa.isNotBlank()) {
                    Text(
                        text = state.lastActionEventFa,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Prize Claim Buttons (تک‌خط! / دوخط! / دبرنا!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val claimButtons = listOf(
                        Triple(DabernaPrizeType.SINGLE_LINE, "daberna_claim_single_line", Color(0xFF0F766E) to Color(0xFF115E59)),
                        Triple(DabernaPrizeType.DOUBLE_LINE, "daberna_claim_double_line", Color(0xFFD97706) to Color(0xFF92400E)),
                        Triple(DabernaPrizeType.DABERNA, "daberna_claim_daberna", DabernaPalette.VelvetTop to DabernaPalette.VelvetDeep)
                    )
                    claimButtons.forEach { (prize, tag, colors) ->
                        val awarded = state.isPrizeAwarded(prize)
                        val ready = !awarded && prize in availablePrizes
                        BeveledGameButton(
                            text = if (awarded) "✓ ${prize.titleFa}" else prize.buttonLabelFa,
                            onClick = {
                                if (activePlayer != null) {
                                    onClaimPrize(activePlayer.playerId, prize)
                                }
                            },
                            enabled = !awarded && activePlayer != null && state.phase != DabernaPhase.MATCH_FINISHED,
                            topColor = if (ready) Color(0xFF16A34A) else colors.first,
                            bottomLipColor = if (ready) Color(0xFF14532D) else colors.second,
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tag)
                        )
                    }
                }

                // Caller Manual Next-Tile Button
                if (canControlDraw && state.phase != DabernaPhase.MATCH_FINISHED) {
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

        // Floating Prize/Penalty Popup
        state.lastClaimFeedback?.let { fb ->
            FloatingDeltaPopup(
                text = if (fb.accepted) "${fb.prizeType.buttonLabelFa} +${PersianDigits.format(fb.prizeType.points)}" else "خطا!",
                trigger = fb.sequenceNumber,
                positive = fb.accepted,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp)
            )
        }

        // Celebration Confetti
        ConfettiCannonOverlay(
            active = state.phase == DabernaPhase.MATCH_FINISHED ||
                state.lastClaimFeedback?.accepted == true
        )

        // Match Result Overlay
        if (state.phase == DabernaPhase.MATCH_FINISHED) {
            DabernaResultOverlay(
                state = state,
                viewerPlayerId = activePlayer?.playerId ?: viewerPlayerId,
                onRematch = onRematch,
                onExit = onExit
            )
        }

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
