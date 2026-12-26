package com.example.ui.bluff

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffMatchState
import com.example.game.bluff.BluffPhase
import com.example.game.bluff.BluffRulesEngine
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.PlayingRank
import com.example.governance.PlayerId
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.partitionPeripheralOpponents
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.feedback.LocalJamBaziFeedback
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.PlayerSeatPlate
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * صفحه اصلی و بدون اسکرول بازی #۲۰: «بلوف» (Bluff / Cheat / I Doubt It)
 * با میز مخملی اصیل، هماهنگی زنده با تم میز و پشت کارت تنظیمات سریع،
 * حباب‌های ادعا، نمایش سه‌بعدی رو شدن کارت‌ها و دکمه‌های سه‌بعدی برجسته.
 */
@Composable
fun BluffGameplayScreen(
    state: BluffMatchState,
    viewerPlayerId: PlayerId,
    onPlayClaim: (cardIds: List<String>, claimedRank: PlayingRank) -> Unit,
    onCallBluff: () -> Unit,
    onPassTurn: () -> Unit,
    onAcknowledgeReveal: () -> Unit,
    onOpenGuide: (() -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null,
    onRematch: (() -> Unit)? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soundEnabled = LocalJamBaziFeedback.current?.soundEnabled != false
    val safeState = remember(state, viewerPlayerId) {
        if (state.isRedacted) state else state.redactedForViewer(viewerPlayerId)
    }
    val myHand = safeState.handOf(viewerPlayerId)
    val isMyTurn = safeState.activePlayerId == viewerPlayerId &&
        (safeState.phase == BluffPhase.PLAYING || safeState.phase == BluffPhase.FINAL_CHALLENGE)
    val canChooseRank = safeState.canChooseRankFreely() && isMyTurn
    val canCallBluff = safeState.canCallBluff(viewerPlayerId)
    val canPass = safeState.canPass(viewerPlayerId)

    val availableRanks = remember(safeState.config.variant) {
        val sorted = PlayingRank.entries.sortedBy { BluffRulesEngine.rankOrderForDisplay(it) }
        if (safeState.config.variant.usesFast32Deck) {
            sorted.filter {
                it in setOf(
                    PlayingRank.SEVEN, PlayingRank.EIGHT, PlayingRank.NINE,
                    PlayingRank.TEN, PlayingRank.JACK, PlayingRank.QUEEN,
                    PlayingRank.KING, PlayingRank.ACE
                )
            }
        } else sorted
    }

    val selectedCardIds = remember(safeState.sequenceNumber, viewerPlayerId) {
        mutableStateListOf<String>()
    }
    var chosenRank by remember(safeState.roundNumber, safeState.config.variant, myHand.firstOrNull()?.rank) {
        mutableStateOf(
            safeState.activeClaimRankForPlay()
                ?: myHand.firstOrNull()?.rank
                ?: availableRanks.first()
        )
    }

    // SFX triggers
    LaunchedEffect(safeState.sequenceNumber) {
        if (safeState.sequenceNumber <= 0L) return@LaunchedEffect
        when (safeState.phase) {
            BluffPhase.MATCH_FINISHED -> GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, enabled = soundEnabled)
            BluffPhase.CHALLENGE_REVEAL -> GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = soundEnabled)
            else -> GameSfxSynthesizer.play(GameSfxCue.CARD_DEAL_SOFT, enabled = soundEnabled)
        }
    }

    val opponents = remember(safeState.seatOrder, viewerPlayerId) {
        rotateOpponentsFromLocal(safeState.seatOrder, viewerPlayerId)
    }
    val seatPartition = remember(opponents) { partitionPeripheralOpponents(opponents) }

    val effectiveClaimRank = safeState.activeClaimRankForPlay() ?: chosenRank
    val canSubmitClaim = isMyTurn &&
        safeState.phase == BluffPhase.PLAYING &&
        selectedCardIds.size in BluffConstants.MIN_BATCH_SIZE..BluffConstants.MAX_BATCH_SIZE

    GameTableBackground(
        theme = GameSurfaceTheme.CASINO_FELT_GREEN,
        respectTableThemeOverride = true,
        showInnerTrim = true,
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val isCompact = maxHeight < 700.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار بالای میز (عنوان، گونه، دکمه‌های راهنما و تنظیمات)
                BluffTopBar(
                    state = safeState,
                    onOpenGuide = onOpenGuide,
                    onOpenQuickSettings = onOpenQuickSettings,
                    onExit = onExit
                )

                // ۲. صندلی حریفان در قوس بالای میز
                if (seatPartition.topArcSeats.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Top
                    ) {
                        seatPartition.topArcSeats.forEach { pid ->
                            BluffOpponentSeatWithBubble(
                                state = safeState,
                                playerId = pid,
                                compact = isCompact || seatPartition.topArcSeats.size >= 3,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }

                // ۳. فضای مرکزی: حریف راست/چپ + پشته وسط + بنر وضعیت
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (seatPartition.leftSeat != null) {
                        BluffOpponentSeatWithBubble(
                            state = safeState,
                            playerId = seatPartition.leftSeat,
                            compact = true,
                            modifier = Modifier.widthIn(max = 92.dp)
                        )
                    } else {
                        Spacer(Modifier.size(4.dp))
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BluffCenterPileArena(state = safeState)
                        Spacer(Modifier.height(6.dp))
                        // پیام کوتاه آخرین اتفاق روی میز
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xB8091A15),
                            border = BorderStroke(0.8.dp, Color(0x55F5D076))
                        ) {
                            Text(
                                text = safeState.lastEventTextFa,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Color(0xFFF3EFE2),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        // پیام نوبت یا هشدار دست آخر
                        if (safeState.phase == BluffPhase.FINAL_CHALLENGE && isMyTurn) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xE8B91C1C),
                                border = BorderStroke(1.dp, Color(0xFFFECACA))
                            ) {
                                Text(
                                    text = "آخرین کارت حریف! «بلوف!» بزنید یا بپذیرید",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (seatPartition.rightSeat != null) {
                        BluffOpponentSeatWithBubble(
                            state = safeState,
                            playerId = seatPartition.rightSeat,
                            compact = true,
                            modifier = Modifier.widthIn(max = 92.dp)
                        )
                    } else {
                        Spacer(Modifier.size(4.dp))
                    }
                }

                // ۴. ناحیه پایین: انتخاب رتبه (در صورت شروع دور) + دکمه‌های ۳ بعدی + بادبزن دست بازیکن
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                ) {
                    if (canChooseRank) {
                        BluffRankSelectorStrip(
                            availableRanks = availableRanks,
                            selectedRank = chosenRank,
                            onSelectRank = { chosenRank = it }
                        )
                    }

                    // نوار اکشن‌های ۳ بعدی
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ثبت ادعا (زمردی)
                        BeveledGameButton(
                            text = if (selectedCardIds.isNotEmpty()) {
                                "ثبت (${PersianDigits.format(selectedCardIds.size)})"
                            } else {
                                "ثبت ادعا"
                            },
                            icon = Icons.Filled.Check,
                            enabled = canSubmitClaim,
                            topColor = Color(0xFF10B981),
                            bottomLipColor = Color(0xFF047857),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            onClick = {
                                if (canSubmitClaim) {
                                    onPlayClaim(selectedCardIds.toList(), effectiveClaimRank)
                                    selectedCardIds.clear()
                                }
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("bluff_submit_claim_btn")
                        )

                        // بلوف! (قرمز درخشان تپنده)
                        BluffAlertPulseWrapper(isPulsing = canCallBluff) { pulseMod ->
                            BeveledGameButton(
                                text = "بلوف! 🚨",
                                icon = Icons.Filled.Warning,
                                enabled = canCallBluff,
                                topColor = Color(0xFFEF4444),
                                bottomLipColor = Color(0xFF991B1B),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                onClick = {
                                    selectedCardIds.clear()
                                    onCallBluff()
                                },
                                modifier = pulseMod
                                    .weight(1.1f)
                                    .testTag("bluff_call_btn")
                            )
                        }

                        // پاس / پذیرش (در دست آخر)
                        BeveledGameButton(
                            text = if (safeState.phase == BluffPhase.FINAL_CHALLENGE) "قبول" else "پاس",
                            enabled = canPass,
                            topColor = Color(0xFF64748B),
                            bottomLipColor = Color(0xFF334155),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            onClick = {
                                selectedCardIds.clear()
                                onPassTurn()
                            },
                            modifier = Modifier
                                .weight(0.78f)
                                .testTag("bluff_pass_btn")
                        )
                    }

                    // برچسب نام بازیکن محلی + تعداد برگ + وضعیت نوبت
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${safeState.displayNameOf(viewerPlayerId)} • ${PersianDigits.format(myHand.size)} برگ",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isMyTurn) SaffronGoldLight else Color(0xFFDDEEE6)
                        )
                        Text(
                            text = if (isMyTurn) "نوبت شماست (حداکثر ۴ کارت)" else "نوبت ${safeState.displayNameOf(safeState.activePlayerId)}...",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isMyTurn) Color(0xFF6EE7B7) else Color(0xFFC8DCD3)
                        )
                    }

                    // بادبزن کارت‌های دست بازیکن
                    val cardW = if (isCompact) 58.dp else 66.dp
                    val cardH = if (isCompact) 84.dp else 96.dp
                    FannedCardsRow(
                        items = myHand,
                        cardWidth = cardW,
                        cardHeight = cardH,
                        liftHeadroom = 18.dp,
                        maxFanAngleDeg = 5.5f,
                        minStep = if (myHand.size > 12) 14.dp else 20.dp,
                        forceLtrFan = true,
                        isSelected = { it.toCode() in selectedCardIds },
                        isPlayable = { isMyTurn && safeState.phase == BluffPhase.PLAYING },
                        itemKey = { it.toCode() },
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .testTag("bluff_hand_fan")
                    ) { _, card ->
                        val code = card.toCode()
                        val isSelected = code in selectedCardIds
                        StandardPlayingCardFace(
                            card = card,
                            cardWidth = cardW,
                            cardHeight = cardH,
                            isSelected = isSelected,
                            isPlayable = isMyTurn && safeState.phase == BluffPhase.PLAYING,
                            onClick = if (isMyTurn && safeState.phase == BluffPhase.PLAYING) {
                                {
                                    if (isSelected) {
                                        selectedCardIds.remove(code)
                                    } else if (selectedCardIds.size < BluffConstants.MAX_BATCH_SIZE) {
                                        selectedCardIds.add(code)
                                        GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP, enabled = soundEnabled)
                                    }
                                }
                            } else null,
                            modifier = Modifier.testTag("bluff_card_$code")
                        )
                    }
                }
            }
        }

        // نمایش دراماتیک رو شدن کارت‌ها هنگام «بلوف!»
        AnimatedVisibility(
            visible = safeState.phase == BluffPhase.CHALLENGE_REVEAL && safeState.revealOutcome != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.zIndex(50f)
        ) {
            safeState.revealOutcome?.let { outcome ->
                BluffRevealOverlay(
                    outcome = outcome,
                    challengerName = safeState.displayNameOf(outcome.challengerId),
                    accusedName = safeState.displayNameOf(outcome.accusedId),
                    onContinueClick = onAcknowledgeReveal
                )
            }
        }

        // پوشش پایان بازی + باران کاغذرنگی
        if (safeState.phase == BluffPhase.MATCH_FINISHED) {
            BluffMatchFinishedOverlay(
                state = safeState,
                viewerPlayerId = viewerPlayerId,
                onRematch = onRematch,
                onExit = onExit,
                modifier = Modifier.zIndex(60f)
            )
            ConfettiCannonOverlay(
                active = !GamePacingConfig.instantForTests && safeState.winnerPlayerId == viewerPlayerId,
                modifier = Modifier.zIndex(65f)
            )
        }
    }
}

@Composable
private fun BluffTopBar(
    state: BluffMatchState,
    onOpenGuide: (() -> Unit)?,
    onOpenQuickSettings: (() -> Unit)?,
    onExit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .size(38.dp)
                .background(Color(0xAA071611), RoundedCornerShape(10.dp))
                .testTag("bluff_exit_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "خروج",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xCC091D16),
            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.55f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "بلوف • ${state.config.variant.titleFa}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SaffronGoldLight,
                    maxLines = 1
                )
                Text(
                    text = "دور ${PersianDigits.format(state.roundNumber)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD5E9DF)
                )
                if (state.burnedCardCount > 0) {
                    Text(
                        text = "🔥 ${PersianDigits.format(state.burnedCardCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFCD34D)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (onOpenGuide != null) {
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xAA071611), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "راهنما",
                        tint = SaffronGoldLight,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (onOpenQuickSettings != null) {
                IconButton(
                    onClick = onOpenQuickSettings,
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xAA071611), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "تنظیمات سریع",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BluffOpponentSeatWithBubble(
    state: BluffMatchState,
    playerId: PlayerId,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val rawName = state.displayNameOf(playerId)
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val participant = state.participantById(playerId)
    val isTurn = state.activePlayerId == playerId &&
        (state.phase == BluffPhase.PLAYING || state.phase == BluffPhase.FINAL_CHALLENGE)
    val bubble = state.lastSpeechBubbles[playerId]

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        PlayerSeatPlate(
            name = shortName,
            cardCount = state.handCountOf(playerId),
            isTurn = isTurn,
            isBot = isBot || BotPlayerCatalog.isBotPlayerId(playerId),
            avatarToken = null,
            fallbackSeed = playerId.value,
            statusBadgeText = if (playerId in state.passedPlayerIds) "پاس" else null,
            statusBadgeColor = Color(0xFF475569),
            compact = compact,
            accentColor = SaffronGoldLight
        )
        if (bubble != null) {
            BluffSpeechBubbleChip(bubble = bubble)
        }
    }
}

@Composable
private fun BluffMatchFinishedOverlay(
    state: BluffMatchState,
    viewerPlayerId: PlayerId,
    onRematch: (() -> Unit)?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWinner = state.winnerPlayerId == viewerPlayerId
    val winnerName = state.winnerPlayerId?.let { state.displayNameOf(it) } ?: "برنده"
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD6040D0A)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF510241D),
            border = BorderStroke(2.dp, SaffronGold),
            shadowElevation = 20.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 360.dp)
                .testTag("bluff_results_overlay")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isWinner) "پیروزی درخشان! 🏆" else "پایان بازی بلوف",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = SaffronGoldLight,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "قهرمان: $winnerName",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.standings.forEach { st ->
                        val isWinnerRow = st.playerId == state.winnerPlayerId
                        val cardsLeft = state.handCountOf(st.playerId)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isWinnerRow) Color(0x44F59E0B) else Color(0x28FFFFFF),
                            border = BorderStroke(1.dp, if (isWinnerRow) SaffronGold else Color(0x33FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${PersianDigits.format(st.rank)}. ${state.displayNameOf(st.playerId)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isWinnerRow) "قهرمان بلوف! 🏆" else "${PersianDigits.format(cardsLeft)} برگ مانده",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isWinnerRow) SaffronGoldLight else Color(0xFFCDE2D8)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onRematch != null) {
                        BeveledGameButton(
                            text = "بازی دوباره",
                            icon = Icons.Filled.Refresh,
                            onClick = onRematch,
                            topColor = Color(0xFF10B981),
                            bottomLipColor = Color(0xFF047857),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    BeveledGameButton(
                        text = "بازگشت",
                        onClick = onExit,
                        topColor = Color(0xFF64748B),
                        bottomLipColor = Color(0xFF334155),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
