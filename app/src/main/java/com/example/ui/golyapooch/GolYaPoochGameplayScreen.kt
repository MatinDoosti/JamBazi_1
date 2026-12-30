package com.example.ui.golyapooch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.domain.model.GameAnimationSpeed
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRoundOutcomeKind
import com.example.game.golyapooch.GolYaPoochTeam
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import kotlinx.coroutines.delay

/**
 * صفحه اصلی و کاملاً غیر‌اسکرول بازی #۲۲: «گل یا پوچ» — نسخه تالار چوب گردو و برنج ایرانی.
 * - دو چیدمان تطبیقی کاملاً بدون اسکرول:
 *   ۱) افقی (`844×390dp`): میز دو‌بخشی (صحنه دست‌ها `0.62f` + ستون فرمان و وضعیت `0.38f`)
 *   ۲) عمودی و فشرده (`320×470dp`): چیدمان متراکم با اندازه هوشمند دست‌ها بدون بریدگی
 * - محرمانگی اکید: وضعیت از `state.redactedForViewer(viewerPlayerId)` عبور می‌کند و هیچ‌گاه مکان
 *   «گُل» را برای تیم/بازیکن حدس‌زننده پیش از فاز `REVEAL` افشا نمی‌کند.
 */
@Composable
fun GolYaPoochGameplayScreen(
    state: GolYaPoochMatchState,
    viewerPlayerId: PlayerId?,
    onHideGol: (handIndex: Int) -> Unit,
    onGuessGol: (handIndex: Int, useTakZarb: Boolean) -> Unit,
    onEliminatePooch: (handIndex: Int) -> Unit,
    onNextRound: () -> Unit,
    onOpenGuide: (() -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null,
    onRematch: (() -> Unit)? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    // محافظت مضاعف ضد-نشت در لایه UI
    val safeState = remember(state, viewerPlayerId) {
        state.redactedForViewer(viewerPlayerId)
    }

    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animSpeed = LocalGameAnimationSpeed.current
    val noMotion = GamePacingConfig.instantForTests || !animationsEnabled

    val isViewerHider = viewerPlayerId != null && safeState.isOnHidingSide(viewerPlayerId)
    val isViewerGuesser = viewerPlayerId != null && safeState.isOnGuessingSide(viewerPlayerId)
    val isTeamMode = safeState.config.variant.isTeamMode
    val canTakZarb = viewerPlayerId != null && safeState.canPlayerUseTakZarb(viewerPlayerId)

    var useTakZarb by remember(safeState.roundNumber, safeState.phase) { mutableStateOf(false) }
    var teamPoochMode by remember(safeState.roundNumber, safeState.phase) { mutableStateOf(false) }
    var pendingHandAction by remember(safeState.roundNumber, safeState.phase) { mutableStateOf<PendingHandAction?>(null) }
    var showShahGolInfoSheet by remember { mutableStateOf(false) }
    var revealBurstTrigger by remember { mutableIntStateOf(0) }
    var popupTrigger by remember { mutableIntStateOf(0) }
    var popupText by remember { mutableStateOf("") }
    var popupPositive by remember { mutableStateOf(true) }
    var revealCeremonyBanner by remember { mutableStateOf<Pair<Long, String>?>(null) }

    LaunchedEffect(revealCeremonyBanner?.first) {
        val seq = revealCeremonyBanner?.first ?: return@LaunchedEffect
        val bannerMs = when {
            noMotion -> 0L
            animSpeed == GameAnimationSpeed.SLOW -> 1900L
            animSpeed == GameAnimationSpeed.NORMAL -> 1400L
            else -> 900L
        }
        delay(bannerMs)
        if (revealCeremonyBanner?.first == seq) {
            revealCeremonyBanner = null
        }
    }

    val latestOnGuessGol by rememberUpdatedState(onGuessGol)
    val latestOnEliminatePooch by rememberUpdatedState(onEliminatePooch)
    val remainingActiveHandsCount = safeState.remainingActiveHandIndices().size
    LaunchedEffect(remainingActiveHandsCount) {
        if (remainingActiveHandsCount <= 1 && teamPoochMode) {
            teamPoochMode = false
        }
    }

    // واکنش لمسی، صوتی و تصویری هنگام رو شدن دست، پوچ‌کنی، شاه‌گل یا قهرمانی
    LaunchedEffect(safeState.sequenceNumber, safeState.phase, safeState.lastReveal?.outcomeKind) {
        val reveal = safeState.lastReveal
        when (safeState.phase) {
            GolYaPoochPhase.REVEAL -> {
                if (reveal != null) {
                    when (reveal.outcomeKind) {
                        GolYaPoochRoundOutcomeKind.GUESSER_FOUND_GOL -> {
                            revealBurstTrigger++
                            popupText = "+${gypBidiIsolate(PersianDigits.format(reveal.pointsAwarded))} امتیاز! گُل!"
                            popupPositive = true
                            popupTrigger++
                            revealCeremonyBanner = safeState.sequenceNumber to (if (safeState.isShahGolSituation) "شاه‌گل!" else "گل پیدا شد!")
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                        }
                        GolYaPoochRoundOutcomeKind.SHAH_GOL_BLOCKED -> {
                            popupText = "شاه‌گُل!"
                            popupPositive = false
                            popupTrigger++
                            revealCeremonyBanner = safeState.sequenceNumber to "شاه‌گل!"
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.COIN_PAY)
                        }
                        else -> {
                            popupText = if (reveal.pointsAwarded > 0) {
                                "پوچ! +${gypBidiIsolate(PersianDigits.format(reveal.pointsAwarded))} برای پنهان‌کننده"
                            } else {
                                "پوچ!"
                            }
                            popupPositive = false
                            popupTrigger++
                            revealCeremonyBanner = safeState.sequenceNumber to "پوچ شد!"
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.CHESS_MOVE)
                        }
                    }
                }
            }
            GolYaPoochPhase.GUESSING -> {
                if (reveal?.outcomeKind == GolYaPoochRoundOutcomeKind.POOCH_ELIMINATED) {
                    popupText = "پوچ! حذف شد"
                    popupPositive = false
                    popupTrigger++
                    haptics.accentPulse()
                    GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                }
            }
            GolYaPoochPhase.MATCH_FINISHED -> {
                revealBurstTrigger++
                haptics.accentPulse()
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            }
            GolYaPoochPhase.HIDING -> Unit
        }
    }

    // مکث دراماتیک متناسب با سرعت انیمیشن پیش از باز شدن مشت (اکشن در لحظه لمس قفل می‌شود)
    LaunchedEffect(pendingHandAction) {
        val action = pendingHandAction ?: return@LaunchedEffect
        if (!noMotion) {
            GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL)
            val suspenseMs = when (animSpeed) {
                GameAnimationSpeed.SLOW -> 520L
                GameAnimationSpeed.NORMAL -> 380L
                GameAnimationSpeed.FAST -> 220L
            }
            delay(suspenseMs)
        }
        if (action.isPoochElimination) {
            latestOnEliminatePooch(action.handIndex)
        } else {
            latestOnGuessGol(action.handIndex, action.useTakZarb)
        }
        pendingHandAction = null
    }

    val isRevealPhase = safeState.phase == GolYaPoochPhase.REVEAL || safeState.phase == GolYaPoochPhase.MATCH_FINISHED
    val isSuspensing = pendingHandAction != null
    val pendingSuspenseHand = pendingHandAction?.handIndex
    val tableMood = resolveGolYaPoochTableMood(safeState)

    val roleBadgeText = when (safeState.phase) {
        GolYaPoochPhase.HIDING -> if (isViewerHider) {
            "نوبت شما (پنهان‌کننده) • یک دست را برای گُل انتخاب کنید"
        } else {
            "${safeState.displayNameOf(safeState.hiderPlayerId)} در حال پنهان کردن گُل است..."
        }
        GolYaPoochPhase.GUESSING -> when {
            isSuspensing -> "لحظه سرنوشت..."
            isViewerGuesser && isTeamMode && teamPoochMode ->
                "حالت پوچ‌کنی • یک دست خالی را برای حذف لمس کنید"
            isViewerGuesser ->
                "نوبت شما (حدس‌زننده) • گُل کدام دست است؟"
            else ->
                "${safeState.displayNameOf(safeState.guesserPlayerId)} در حال حدس زدن است..."
        }
        GolYaPoochPhase.REVEAL -> safeState.lastReveal?.messageFa ?: "نتیجه راند مشخص شد!"
        GolYaPoochPhase.MATCH_FINISHED -> {
            val wTeam = safeState.winnerTeam
            val wName = wTeam?.let { safeState.teamLabelFa(it) } ?: "برنده"
            "قهرمانی $wName!"
        }
    }

    GolYaPoochTableShell(
        mood = tableMood,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val isLandscape = maxWidth >= maxHeight
                val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
                val isCompactLandscape = isLandscape && maxHeight < 430.dp

                val hands = safeState.hidingHands
                val canTapHandForHide = safeState.phase == GolYaPoochPhase.HIDING && isViewerHider && !isSuspensing
                val canTapHandForGuess = safeState.phase == GolYaPoochPhase.GUESSING && isViewerGuesser && !isSuspensing

                val onHandClick: (Int) -> Unit = { idx ->
                    if (canTapHandForHide) {
                        haptics.lightTap()
                        GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                        onHideGol(idx)
                    } else if (canTapHandForGuess) {
                        haptics.lightTap()
                        pendingHandAction = PendingHandAction(
                            handIndex = idx,
                            isPoochElimination = isTeamMode && teamPoochMode,
                            useTakZarb = useTakZarb && canTakZarb
                        )
                    }
                }

                if (isLandscape) {
                    // ═══ چیدمان افقی دو‌بخشی بدون اسکرول (۸۴۴×۳۹۰dp) ═══
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GolYaPoochCompactHudBar(
                            variantTitleFa = safeState.config.variant.titleFa,
                            roundNumber = safeState.roundNumber,
                            targetScore = safeState.targetScore,
                            compact = isCompactLandscape,
                            onExit = onExit,
                            onOpenGuide = onOpenGuide,
                            onOpenQuickSettings = onOpenQuickSettings
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // ناحیه اصلی: صحنه دست‌ها (۰.۶۲)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0x38080504))
                                    .border(
                                        1.dp,
                                        GolYaPoochTablePalette.BrassMid.copy(alpha = 0.28f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val ownerCount = if (isTeamMode && hands.size > 2) {
                                    hands.groupBy { it.ownerPlayerId }.size
                                } else {
                                    1
                                }
                                val computedHandSize = if (!isTeamMode || hands.size <= 2) {
                                    minOf((maxWidth - 44.dp) / 2f, maxHeight - 36.dp).coerceIn(90.dp, 152.dp)
                                } else if (ownerCount >= 3) {
                                    minOf((maxWidth - 48.dp) / 6f, maxHeight - 66.dp, 92.dp).coerceAtLeast(56.dp)
                                } else {
                                    minOf((maxWidth - 52.dp) / 4f, maxHeight - 62.dp, 108.dp).coerceAtLeast(64.dp)
                                }

                                GolYaPoochHandsArena(
                                    safeState = safeState,
                                    isTeamMode = isTeamMode,
                                    isRevealPhase = isRevealPhase,
                                    isViewerHider = isViewerHider,
                                    canTapHandForHide = canTapHandForHide,
                                    canTapHandForGuess = canTapHandForGuess,
                                    pendingSuspenseHand = pendingSuspenseHand,
                                    teamPoochMode = teamPoochMode,
                                    handSize = computedHandSize,
                                    compact = isCompactLandscape || ownerCount >= 3,
                                    horizontalTeamGroups = ownerCount in 2..3 && maxWidth >= 340.dp,
                                    revealBurstTrigger = revealBurstTrigger,
                                    onHandClick = onHandClick
                                )

                                FloatingDeltaPopup(
                                    text = popupText,
                                    trigger = popupTrigger.takeIf { it > 0 },
                                    positive = popupPositive,
                                    modifier = Modifier.align(Alignment.TopCenter)
                                )
                            }

                            // ستون فرمان تاکتیکی و گزارش پیروزی (۰.۳۸)
                            Column(
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxHeight(),
                                verticalArrangement = if (safeState.phase == GolYaPoochPhase.MATCH_FINISHED) {
                                    Arrangement.Center
                                } else {
                                    Arrangement.SpaceBetween
                                },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (safeState.phase == GolYaPoochPhase.MATCH_FINISHED) {
                                    GolYaPoochVictoryDebriefCard(
                                        state = safeState,
                                        compact = isCompactLandscape,
                                        onRematch = onRematch,
                                        onExit = onExit
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        GolYaPoochDualScoreRow(
                                            state = safeState,
                                            compact = true
                                        )
                                        if (safeState.isShahGolSituation) {
                                            ShahGolPill(
                                                compact = true,
                                                onClick = {
                                                    haptics.lightTap()
                                                    showShahGolInfoSheet = true
                                                }
                                            )
                                        }
                                        GolYaPoochStatusBanner(
                                            text = roleBadgeText,
                                            compact = true
                                        )
                                    }

                                    GolYaPoochActionDock(
                                        safeState = safeState,
                                        isViewerHider = isViewerHider,
                                        isViewerGuesser = isViewerGuesser,
                                        isTeamMode = isTeamMode,
                                        canTakZarb = canTakZarb,
                                        useTakZarb = useTakZarb,
                                        teamPoochMode = teamPoochMode,
                                        compact = true,
                                        onSetTeamPoochMode = { pooch ->
                                            haptics.lightTap()
                                            teamPoochMode = pooch
                                        },
                                        onToggleTakZarb = {
                                            haptics.lightTap()
                                            GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                                            useTakZarb = !useTakZarb
                                        },
                                        onNextRound = {
                                            haptics.lightTap()
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                            onNextRound()
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // ═══ چیدمان عمودی و فشرده بدون اسکرول (شامل ۳۲۰×۴۷۰dp) ═══
                    val outerSpacing = if (isCompactPortrait) 5.dp else 8.dp
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(outerSpacing),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GolYaPoochCompactHudBar(
                            variantTitleFa = safeState.config.variant.titleFa,
                            roundNumber = safeState.roundNumber,
                            targetScore = safeState.targetScore,
                            compact = isCompactPortrait,
                            onExit = onExit,
                            onOpenGuide = onOpenGuide,
                            onOpenQuickSettings = onOpenQuickSettings
                        )

                        if (safeState.phase == GolYaPoochPhase.MATCH_FINISHED) {
                            // در پایان بازی: نمایش مستقیم و بدون اسکرول کارت پیروزی + دکمه‌های هم‌راستا
                            GolYaPoochVictoryDebriefCard(
                                state = safeState,
                                compact = isCompactPortrait,
                                onRematch = onRematch,
                                onExit = onExit
                            )

                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                val ownerCount = if (isTeamMode && hands.size > 2) {
                                    hands.groupBy { it.ownerPlayerId }.size
                                } else {
                                    1
                                }
                                val victoryHandSize = if (!isTeamMode || hands.size <= 2) {
                                    minOf((maxWidth - 40.dp) / 2f, maxHeight - 28.dp, 128.dp).coerceAtLeast(64.dp)
                                } else {
                                    minOf((maxWidth - 42.dp) / 2.2f, (maxHeight - 28.dp) / ownerCount.coerceAtLeast(2), 78.dp)
                                        .coerceAtLeast(48.dp)
                                }
                                GolYaPoochHandsArena(
                                    safeState = safeState,
                                    isTeamMode = isTeamMode,
                                    isRevealPhase = true,
                                    isViewerHider = isViewerHider,
                                    canTapHandForHide = false,
                                    canTapHandForGuess = false,
                                    pendingSuspenseHand = null,
                                    teamPoochMode = false,
                                    handSize = victoryHandSize,
                                    compact = true,
                                    horizontalTeamGroups = false,
                                    revealBurstTrigger = revealBurstTrigger,
                                    onHandClick = {}
                                )
                            }
                        } else {
                            GolYaPoochDualScoreRow(
                                state = safeState,
                                compact = isCompactPortrait
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 3.dp else 4.dp)
                            ) {
                                if (safeState.isShahGolSituation) {
                                    ShahGolPill(
                                        compact = isCompactPortrait,
                                        onClick = {
                                            haptics.lightTap()
                                            showShahGolInfoSheet = true
                                        }
                                    )
                                }
                                GolYaPoochStatusBanner(
                                    text = roleBadgeText,
                                    compact = isCompactPortrait
                                )
                            }

                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                val ownerCount = if (isTeamMode && hands.size > 2) {
                                    hands.groupBy { it.ownerPlayerId }.size
                                } else {
                                    1
                                }
                                val portraitHandSize = if (!isTeamMode || hands.size <= 2) {
                                    minOf((maxWidth - 36.dp) / 2f, maxHeight - 36.dp, 152.dp).coerceAtLeast(88.dp)
                                } else if (ownerCount >= 3) {
                                    // چیدمان دو‌ستونه (۲ گروه بالا + ۱ گروه وسط پایین) برای جا شدن تمیز هر ۶ دست روی ۳۲۰×۴۷۰dp
                                    val perRowBudget = (maxHeight - 86.dp) / 2f
                                    val perColBudget = (maxWidth - 52.dp) / 4f
                                    minOf(perColBudget, perRowBudget, 78.dp)
                                        .coerceAtLeast(48.dp)
                                } else {
                                    val perRowBudget = (maxHeight - 92.dp) / 2f
                                    minOf((maxWidth - 50.dp) / 2.4f, perRowBudget, 108.dp)
                                        .coerceAtLeast(54.dp)
                                }

                                GolYaPoochHandsArena(
                                    safeState = safeState,
                                    isTeamMode = isTeamMode,
                                    isRevealPhase = isRevealPhase,
                                    isViewerHider = isViewerHider,
                                    canTapHandForHide = canTapHandForHide,
                                    canTapHandForGuess = canTapHandForGuess,
                                    pendingSuspenseHand = pendingSuspenseHand,
                                    teamPoochMode = teamPoochMode,
                                    handSize = portraitHandSize,
                                    compact = isCompactPortrait || ownerCount >= 3,
                                    horizontalTeamGroups = false,
                                    revealBurstTrigger = revealBurstTrigger,
                                    onHandClick = onHandClick
                                )

                                FloatingDeltaPopup(
                                    text = popupText,
                                    trigger = popupTrigger.takeIf { it > 0 },
                                    positive = popupPositive,
                                    modifier = Modifier.align(Alignment.TopCenter)
                                )
                            }

                            GolYaPoochActionDock(
                                safeState = safeState,
                                isViewerHider = isViewerHider,
                                isViewerGuesser = isViewerGuesser,
                                isTeamMode = isTeamMode,
                                canTakZarb = canTakZarb,
                                useTakZarb = useTakZarb,
                                teamPoochMode = teamPoochMode,
                                compact = isCompactPortrait,
                                onSetTeamPoochMode = { pooch ->
                                    haptics.lightTap()
                                    teamPoochMode = pooch
                                },
                                onToggleTakZarb = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                                    useTakZarb = !useTakZarb
                                },
                                onNextRound = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                    onNextRound()
                                }
                            )
                        }
                    }
                }
            }

            // بنر غیرمسدودکننده مراسم باز شدن دست (گل پیدا شد / پوچ شد / شاه‌گل)
            AnimatedVisibility(
                visible = revealCeremonyBanner != null && !isSuspensing,
                enter = fadeIn(tween(if (noMotion) 0 else 160)),
                exit = fadeOut(tween(if (noMotion) 0 else 200)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GolYaPoochTablePalette.WalnutCard.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, GolYaPoochTablePalette.BrassBright),
                    modifier = Modifier.testTag("golyapooch_ceremony_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_gyp_point_burst),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = revealCeremonyBanner?.second.orEmpty(),
                            style = gypTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp),
                            fontWeight = FontWeight.Black,
                            color = GolYaPoochTablePalette.BrassBright
                        )
                    }
                }
            }

            // باران کاغذرنگی هنگام قهرمانی (بدون اجرا در تست/انیمیشن خاموش)
            ConfettiCannonOverlay(
                active = safeState.phase == GolYaPoochPhase.MATCH_FINISHED && !noMotion
            )

            // برگه اطلاعات قانون شاه‌گل با اسکریم مستقل (بدون ادغام Semantics)
            if (showShahGolInfoSheet) {
                GolYaPoochSiblingModalOverlay(
                    onDismiss = { showShahGolInfoSheet = false },
                    maxWidth = 380.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("golyapooch_shahgol_info_sheet"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "قانون امتیاز شاه‌گُل",
                                style = gypTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 19.sp),
                                fontWeight = FontWeight.Black,
                                color = GolYaPoochTablePalette.BrassBright
                            )
                            IconButton(onClick = { showShahGolInfoSheet = false }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "بستن",
                                    tint = GolYaPoochTablePalette.IvoryCream,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "وقتی یکی از تیم‌ها به امتیاز پایانی نزدیک است (${gypBidiIsolate(PersianDigits.format(safeState.targetScore - 1))} امتیاز)، امتیاز آخر تنها با حدس مستقیم گُل یا دفاع موفق از گُل ثبت می‌شود.",
                            style = gypTightTextStyle(MaterialTheme.typography.bodySmall, 12.5.sp, 18.sp),
                            color = GolYaPoochTablePalette.IvoryCream
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GolYaPoochDualScoreRow(
    state: GolYaPoochMatchState,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        GolYaPoochScoreCard(
            labelFa = state.teamLabelFa(GolYaPoochTeam.TEAM_A),
            score = state.scoreForTeam(GolYaPoochTeam.TEAM_A),
            targetScore = state.targetScore,
            isHiding = state.hidingTeam == GolYaPoochTeam.TEAM_A,
            isRuby = true,
            takZarbAvailable = state.canUseTakZarb(GolYaPoochTeam.TEAM_A),
            isActiveRoleHighlight = (state.phase == GolYaPoochPhase.HIDING && state.hidingTeam == GolYaPoochTeam.TEAM_A) ||
                (state.phase == GolYaPoochPhase.GUESSING && state.guessingTeam == GolYaPoochTeam.TEAM_A),
            compact = compact,
            modifier = Modifier
                .weight(1f)
                .testTag("golyapooch_score_team_a")
        )
        GolYaPoochScoreCard(
            labelFa = state.teamLabelFa(GolYaPoochTeam.TEAM_B),
            score = state.scoreForTeam(GolYaPoochTeam.TEAM_B),
            targetScore = state.targetScore,
            isHiding = state.hidingTeam == GolYaPoochTeam.TEAM_B,
            isRuby = false,
            takZarbAvailable = state.canUseTakZarb(GolYaPoochTeam.TEAM_B),
            isActiveRoleHighlight = (state.phase == GolYaPoochPhase.HIDING && state.hidingTeam == GolYaPoochTeam.TEAM_B) ||
                (state.phase == GolYaPoochPhase.GUESSING && state.guessingTeam == GolYaPoochTeam.TEAM_B),
            compact = compact,
            modifier = Modifier
                .weight(1f)
                .testTag("golyapooch_score_team_b")
        )
    }
}

@Composable
private fun ShahGolPill(
    compact: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = GolYaPoochTablePalette.BrassMid,
        border = BorderStroke(1.dp, GolYaPoochTablePalette.IvoryCream),
        modifier = Modifier.testTag("golyapooch_shahgol_badge")
    ) {
        Text(
            text = "امتیاز شاه‌گُل! برد فقط با حدس یا دفاع مستقیم",
            style = gypTightTextStyle(
                MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 9.5.sp else 11.sp,
                lineHeight = if (compact) 12.sp else 13.5.sp
            ),
            fontWeight = FontWeight.Black,
            color = GolYaPoochTablePalette.WalnutDeep,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = if (compact) 9.dp else 12.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun GolYaPoochStatusBanner(
    text: String,
    compact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GolYaPoochTablePalette.WalnutCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, GolYaPoochTablePalette.BrassMid.copy(alpha = 0.56f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = if (compact) 46.dp else 58.dp)
            .testTag("golyapooch_status_banner")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 5.dp else 7.dp)
        ) {
            Text(
                text = text,
                style = gypTightTextStyle(
                    MaterialTheme.typography.bodyMedium,
                    fontSize = if (compact) 11.sp else 13.sp,
                    lineHeight = if (compact) 14.sp else 17.sp
                ),
                fontWeight = FontWeight.Bold,
                color = GolYaPoochTablePalette.IvoryCream,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GolYaPoochHandsArena(
    safeState: GolYaPoochMatchState,
    isTeamMode: Boolean,
    isRevealPhase: Boolean,
    isViewerHider: Boolean,
    canTapHandForHide: Boolean,
    canTapHandForGuess: Boolean,
    pendingSuspenseHand: Int?,
    teamPoochMode: Boolean,
    handSize: Dp,
    compact: Boolean,
    horizontalTeamGroups: Boolean,
    revealBurstTrigger: Int,
    onHandClick: (Int) -> Unit
) {
    val hands = safeState.hidingHands
    val hidingTeam = safeState.hidingTeam

    if (!isTeamMode || hands.size <= 2) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            hands.forEach { hand ->
                val isOpen = isRevealPhase || hand.isEliminated
                val showsGol = isRevealPhase && (safeState.hiddenGolHandIndex == hand.handIndex || hand.revealedContainsGol)
                val showSecretMarker = !isRevealPhase && isViewerHider && safeState.hiddenGolHandIndex == hand.handIndex
                val isInteractive = (canTapHandForHide || (canTapHandForGuess && !hand.isEliminated))
                val isSelected = pendingSuspenseHand == hand.handIndex
                SculptedGolYaPoochHandCard(
                    hand = hand,
                    team = hidingTeam,
                    isOpen = isOpen,
                    showsGol = showsGol,
                    showsSecretHiderMarker = showSecretMarker,
                    isSelected = isSelected,
                    isShaking = isSelected,
                    isAmbientSway = safeState.phase == GolYaPoochPhase.HIDING || safeState.phase == GolYaPoochPhase.GUESSING,
                    isInteractive = isInteractive,
                    isPoochTargetMode = false,
                    handSize = handSize,
                    revealBurstTrigger = if (showsGol && isOpen) revealBurstTrigger else null,
                    compact = compact,
                    isShahGolContext = safeState.isShahGolSituation,
                    onClick = { onHandClick(hand.handIndex) }
                )
            }
        }
    } else {
        val byOwner = hands.groupBy { it.ownerPlayerId }
        val renderGroup: @Composable (List<com.example.game.golyapooch.GolYaPoochHandInfo>) -> Unit = { ownerHands ->
            val ownerName = ownerHands.firstOrNull()?.ownerDisplayName.orEmpty()
            Surface(
                shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
                color = GolYaPoochTablePalette.ObsidianPlaque.copy(alpha = 0.72f),
                border = BorderStroke(0.9.dp, GolYaPoochTablePalette.BrassMid.copy(alpha = 0.36f))
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 7.dp else 11.dp,
                        vertical = if (compact) 2.dp else 6.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ownerName,
                        style = gypTightTextStyle(
                            MaterialTheme.typography.labelMedium,
                            fontSize = if (compact) 9.sp else 11.sp,
                            lineHeight = if (compact) 11.sp else 13.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = GolYaPoochTablePalette.BrassBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(if (compact) 1.dp else 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
                        ownerHands.forEach { hand ->
                            val isOpen = isRevealPhase || hand.isEliminated
                            val showsGol = isRevealPhase && (safeState.hiddenGolHandIndex == hand.handIndex || hand.revealedContainsGol)
                            val showSecretMarker = !isRevealPhase && isViewerHider && safeState.hiddenGolHandIndex == hand.handIndex
                            val isInteractive = (canTapHandForHide || (canTapHandForGuess && !hand.isEliminated))
                            val isSelected = pendingSuspenseHand == hand.handIndex
                            SculptedGolYaPoochHandCard(
                                hand = hand,
                                team = hidingTeam,
                                isOpen = isOpen,
                                showsGol = showsGol,
                                showsSecretHiderMarker = showSecretMarker,
                                isSelected = isSelected,
                                isShaking = isSelected,
                                isAmbientSway = !isOpen,
                                isInteractive = isInteractive,
                                isPoochTargetMode = teamPoochMode,
                                handSize = handSize,
                                revealBurstTrigger = if (showsGol && isOpen) revealBurstTrigger else null,
                                compact = compact,
                                isShahGolContext = safeState.isShahGolSituation,
                                onClick = { onHandClick(hand.handIndex) }
                            )
                        }
                    }
                }
            }
        }

        if (horizontalTeamGroups) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                byOwner.entries.forEach { (_, ownerHands) ->
                    renderGroup(ownerHands)
                }
            }
        } else if (byOwner.size == 3) {
            val groups = byOwner.values.toList()
            Column(
                verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    renderGroup(groups[0])
                    renderGroup(groups[1])
                }
                renderGroup(groups[2])
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                byOwner.entries.forEach { (_, ownerHands) ->
                    renderGroup(ownerHands)
                }
            }
        }
    }
}

@Composable
private fun GolYaPoochActionDock(
    safeState: GolYaPoochMatchState,
    isViewerHider: Boolean,
    isViewerGuesser: Boolean,
    isTeamMode: Boolean,
    canTakZarb: Boolean,
    useTakZarb: Boolean,
    teamPoochMode: Boolean,
    compact: Boolean,
    onSetTeamPoochMode: (Boolean) -> Unit,
    onToggleTakZarb: () -> Unit,
    onNextRound: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        if (safeState.phase == GolYaPoochPhase.GUESSING && isViewerGuesser) {
            if (isTeamMode) {
                val remaining = safeState.remainingActiveHandIndices().size
                val canEliminateMore = remaining > 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeTogglePill(
                        text = "اعلام گُل!",
                        selected = !teamPoochMode,
                        accent = GolYaPoochTablePalette.BrassMid,
                        compact = compact,
                        onClick = { onSetTeamPoochMode(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("golyapooch_mode_gol")
                    )
                    ModeTogglePill(
                        text = "پوچ‌کنی (${gypBidiIsolate(PersianDigits.format(remaining))})",
                        selected = teamPoochMode,
                        enabled = canEliminateMore,
                        accent = GolYaPoochTablePalette.SapphireAction,
                        compact = compact,
                        onClick = { onSetTeamPoochMode(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("golyapooch_mode_pooch")
                    )
                }
            } else if (canTakZarb) {
                ModeTogglePill(
                    text = if (useTakZarb) "⚡ تک‌ضرب طلایی ×${gypBidiIsolate(PersianDigits.format(2))} فعال" else "فعال‌سازی تک‌ضرب ×${gypBidiIsolate(PersianDigits.format(2))}",
                    selected = useTakZarb,
                    accent = GolYaPoochTablePalette.BrassMid,
                    compact = compact,
                    onClick = onToggleTakZarb,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("golyapooch_takzarb_toggle")
                )
            }
        }

        if (safeState.phase == GolYaPoochPhase.REVEAL) {
            val swapped = safeState.lastReveal?.swappedRolesAfterReveal == true
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (swapped) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xDD17304F),
                        border = BorderStroke(1.dp, Color(0xFF93C5FD))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                tint = Color(0xFFBAE6FD),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "نوبت عوض شد!",
                                style = gypTightTextStyle(
                                    MaterialTheme.typography.labelLarge,
                                    fontSize = if (compact) 10.5.sp else 12.sp,
                                    lineHeight = 14.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
                Button(
                    onClick = onNextRound,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GolYaPoochTablePalette.BrassMid,
                        contentColor = GolYaPoochTablePalette.WalnutDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("golyapooch_next_round_button")
                ) {
                    Text(
                        text = "راند بعدی",
                        style = gypTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            fontSize = if (compact) 12.5.sp else 14.sp,
                            lineHeight = 17.sp
                        ),
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }

        if (safeState.phase == GolYaPoochPhase.HIDING && isViewerHider) {
            Text(
                text = "نکته: اگر حریف اشتباه حدس بزند، ${gypBidiIsolate(PersianDigits.format(1))} امتیاز می‌گیری!",
                style = gypTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    lineHeight = 12.5.sp
                ),
                color = GolYaPoochTablePalette.TextMutedWarm,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    text: String,
    selected: Boolean,
    accent: Color,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else GolYaPoochTablePalette.ObsidianPlaque.copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) GolYaPoochTablePalette.IvoryCream else GolYaPoochTablePalette.BrassMid.copy(alpha = 0.45f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                style = gypTightTextStyle(
                    MaterialTheme.typography.labelLarge,
                    fontSize = if (compact) 11.sp else 12.5.sp,
                    lineHeight = 15.sp,
                    tabularNums = true
                ),
                fontWeight = FontWeight.ExtraBold,
                color = if (!enabled) {
                    Color(0x66FFFFFF)
                } else if (selected && accent == GolYaPoochTablePalette.BrassMid) {
                    GolYaPoochTablePalette.WalnutDeep
                } else {
                    Color.White
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class PendingHandAction(
    val handIndex: Int,
    val isPoochElimination: Boolean,
    val useTakZarb: Boolean
)
