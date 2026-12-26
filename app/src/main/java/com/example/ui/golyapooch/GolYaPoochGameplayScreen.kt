package com.example.ui.golyapooch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.golyapooch.GolYaPoochHandInfo
import com.example.game.golyapooch.GolYaPoochMatchState
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRoundOutcomeKind
import com.example.game.golyapooch.GolYaPoochTeam
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.governance.PlayerId
import kotlinx.coroutines.delay

/**
 * صفحه اصلی و کاملاً غیر‌اسکرول بازی #۲۲: «گل یا پوچ»
 * با فضای گرم کرسی و فرش سنتی ایرانی، دست‌های انیمیشنی دست‌ساز `Canvas`،
 * لرزش دراماتیک ۴۰۰ میلی‌ثانیه‌ای پیش از باز شدن دست، `ImpactBurstEffect`،
 * `FloatingDeltaPopup` و `ConfettiCannonOverlay`!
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

    val isViewerHider = viewerPlayerId != null && safeState.isOnHidingSide(viewerPlayerId)
    val isViewerGuesser = viewerPlayerId != null && safeState.isOnGuessingSide(viewerPlayerId)
    val isTeamMode = safeState.config.variant.isTeamMode
    val canTakZarb = viewerPlayerId != null && safeState.canPlayerUseTakZarb(viewerPlayerId)

    // حالت‌های تعاملی محلی
    var useTakZarb by remember(safeState.roundNumber, safeState.phase) { mutableStateOf(false) }
    var teamPoochMode by remember(safeState.roundNumber, safeState.phase) { mutableStateOf(false) }
    var pendingSuspenseHand by remember(safeState.roundNumber, safeState.phase) { mutableStateOf<Int?>(null) }
    var revealBurstTrigger by remember { mutableIntStateOf(0) }
    var popupTrigger by remember { mutableIntStateOf(0) }
    var popupText by remember { mutableStateOf("") }
    var popupPositive by remember { mutableStateOf(true) }

    // واکنش صوتی و تصویری هنگام رو شدن دست یا پوچ‌کنی یا قهرمانی
    LaunchedEffect(safeState.sequenceNumber, safeState.phase, safeState.lastReveal?.outcomeKind) {
        val reveal = safeState.lastReveal
        when (safeState.phase) {
            GolYaPoochPhase.REVEAL -> {
                if (reveal != null) {
                    if (reveal.outcomeKind == GolYaPoochRoundOutcomeKind.GUESSER_FOUND_GOL) {
                        revealBurstTrigger++
                        popupText = "+${PersianDigits.format(reveal.pointsAwarded)} امتیاز! گُل!"
                        popupPositive = true
                        popupTrigger++
                        GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                    } else if (reveal.outcomeKind == GolYaPoochRoundOutcomeKind.SHAH_GOL_BLOCKED) {
                        popupText = "شاه‌گُل!"
                        popupPositive = false
                        popupTrigger++
                        GameSfxSynthesizer.play(GameSfxCue.COIN_PAY)
                    } else {
                        popupText = if (reveal.pointsAwarded > 0) {
                            "پوچ! +${PersianDigits.format(reveal.pointsAwarded)} برای پنهان‌کننده"
                        } else {
                            "پوچ!"
                        }
                        popupPositive = false
                        popupTrigger++
                        GameSfxSynthesizer.play(GameSfxCue.CHESS_MOVE)
                    }
                }
            }
            GolYaPoochPhase.GUESSING -> {
                if (reveal?.outcomeKind == GolYaPoochRoundOutcomeKind.POOCH_ELIMINATED) {
                    popupText = "پوچ! حذف شد"
                    popupPositive = false
                    popupTrigger++
                    GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                }
            }
            GolYaPoochPhase.MATCH_FINISHED -> {
                revealBurstTrigger++
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            }
            GolYaPoochPhase.HIDING -> Unit
        }
    }

    // اگر بازیکن روی یک دست در فاز حدس‌زدن ضربه زد، مکث دراماتیک ۴۰۰ms قبل از باز شدن
    LaunchedEffect(pendingSuspenseHand) {
        val handIdx = pendingSuspenseHand ?: return@LaunchedEffect
        if (!GamePacingConfig.instantForTests) {
            GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL)
            delay(400L)
        }
        if (isTeamMode && teamPoochMode) {
            onEliminatePooch(handIdx)
        } else {
            onGuessGol(handIdx, useTakZarb && canTakZarb)
        }
        pendingSuspenseHand = null
    }

    val isRevealPhase = safeState.phase == GolYaPoochPhase.REVEAL || safeState.phase == GolYaPoochPhase.MATCH_FINISHED
    val isSuspensing = pendingSuspenseHand != null

    GameTableBackground(
        theme = GameSurfaceTheme.PERSIAN_CARPET_CRIMSON,
        showInnerTrim = true,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱) نوار بالای صفحه (بازگشت، عنوان، راهنما و تنظیمات)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("golyapooch_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "خروج",
                            tint = GolYaPoochPalette.IvoryText
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "گل یا پوچ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = GolYaPoochPalette.GoldBright
                        )
                        Text(
                            text = "${safeState.config.variant.titleFa} • راند ${PersianDigits.format(safeState.roundNumber)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GolYaPoochPalette.MutedCream
                        )
                    }
                    Row {
                        if (onOpenGuide != null) {
                            IconButton(onClick = onOpenGuide) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "راهنما",
                                    tint = GolYaPoochPalette.GoldBright
                                )
                            }
                        }
                        if (onOpenQuickSettings != null) {
                            IconButton(onClick = onOpenQuickSettings) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "تنظیمات",
                                    tint = GolYaPoochPalette.IvoryText
                                )
                            }
                        }
                    }
                }

                // ۲) تابلوی امتیاز سنتی دو طرف (تیم یاقوت / فیروزه یا نام بازیکنان)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GolYaPoochScoreCard(
                        labelFa = safeState.teamLabelFa(GolYaPoochTeam.TEAM_A),
                        score = safeState.scoreForTeam(GolYaPoochTeam.TEAM_A),
                        targetScore = safeState.targetScore,
                        isHiding = safeState.hidingTeam == GolYaPoochTeam.TEAM_A,
                        isRuby = true,
                        takZarbAvailable = safeState.canUseTakZarb(GolYaPoochTeam.TEAM_A),
                        isActiveRoleHighlight = (safeState.phase == GolYaPoochPhase.HIDING && safeState.hidingTeam == GolYaPoochTeam.TEAM_A) ||
                            (safeState.phase == GolYaPoochPhase.GUESSING && safeState.guessingTeam == GolYaPoochTeam.TEAM_A),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("golyapooch_score_team_a")
                    )
                    GolYaPoochScoreCard(
                        labelFa = safeState.teamLabelFa(GolYaPoochTeam.TEAM_B),
                        score = safeState.scoreForTeam(GolYaPoochTeam.TEAM_B),
                        targetScore = safeState.targetScore,
                        isHiding = safeState.hidingTeam == GolYaPoochTeam.TEAM_B,
                        isRuby = false,
                        takZarbAvailable = safeState.canUseTakZarb(GolYaPoochTeam.TEAM_B),
                        isActiveRoleHighlight = (safeState.phase == GolYaPoochPhase.HIDING && safeState.hidingTeam == GolYaPoochTeam.TEAM_B) ||
                            (safeState.phase == GolYaPoochPhase.GUESSING && safeState.guessingTeam == GolYaPoochTeam.TEAM_B),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("golyapooch_score_team_b")
                    )
                }

                // ۳) بنر نقش و وضعیت فعلی + نشان شاه‌گُل
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (safeState.isShahGolSituation && safeState.phase != GolYaPoochPhase.MATCH_FINISHED) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = GolYaPoochPalette.GoldRich,
                            border = BorderStroke(1.dp, GolYaPoochPalette.IvoryText)
                        ) {
                            Text(
                                text = "👑 امتیاز شاه‌گُل! برد فقط با حدس یا دفاع مستقیم گُل",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = GolYaPoochPalette.ParlorDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                    }

                    val roleBadgeText = when (safeState.phase) {
                        GolYaPoochPhase.HIDING -> if (isViewerHider) {
                            "نوبت شما (پنهان‌کننده) • یکی از دست‌ها را برای گُل انتخاب کنید"
                        } else {
                            "${safeState.displayNameOf(safeState.hiderPlayerId)} در حال پنهان کردن گُل است..."
                        }
                        GolYaPoochPhase.GUESSING -> when {
                            isSuspensing -> "🥁 لحظه سرنوشت..."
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
                            "🏆 قهرمانی $wName!"
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xCC240710),
                        border = BorderStroke(1.dp, GolYaPoochPalette.GoldRich.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("golyapooch_status_banner")
                    ) {
                        Text(
                            text = roleBadgeText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = GolYaPoochPalette.IvoryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                // ۴) صحنه مرکزی دست‌های انیمیشنی
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val hands = safeState.hidingHands
                    val hidingTeam = safeState.hidingTeam
                    val canTapHandForHide = safeState.phase == GolYaPoochPhase.HIDING && isViewerHider && !isSuspensing
                    val canTapHandForGuess = safeState.phase == GolYaPoochPhase.GUESSING && isViewerGuesser && !isSuspensing

                    if (!isTeamMode || hands.size <= 2) {
                        // دوئل کلاسیک / حرفه‌ای: ۲ دست بزرگ و پرشکوه
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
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
                                    isShaking = isSelected || (isRevealPhase && showsGol && false),
                                    isAmbientSway = safeState.phase == GolYaPoochPhase.HIDING || safeState.phase == GolYaPoochPhase.GUESSING,
                                    isInteractive = isInteractive,
                                    isPoochTargetMode = false,
                                    handSize = 148.dp,
                                    revealBurstTrigger = if (showsGol && isOpen) revealBurstTrigger else null,
                                    onClick = {
                                        if (canTapHandForHide) {
                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                            onHideGol(hand.handIndex)
                                        } else if (canTapHandForGuess) {
                                            pendingSuspenseHand = hand.handIndex
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        // تیمی اصیل ایرانی (۲×۲ یا ۳×۳): گروه‌بندی‌شده به نام هر هم‌تیمی
                        val byOwner = hands.groupBy { it.ownerPlayerId }
                        val handSizeDp = if (byOwner.size >= 3) 88.dp else 112.dp
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            byOwner.entries.forEach { (_, ownerHands) ->
                                val ownerName = ownerHands.firstOrNull()?.ownerDisplayName.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0x66220810),
                                    border = BorderStroke(1.dp, Color(0x33FDE68A))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = ownerName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = GolYaPoochPalette.GoldBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                                    handSize = handSizeDp,
                                                    revealBurstTrigger = if (showsGol && isOpen) revealBurstTrigger else null,
                                                    onClick = {
                                                        if (canTapHandForHide) {
                                                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                                            onHideGol(hand.handIndex)
                                                        } else if (canTapHandForGuess) {
                                                            pendingSuspenseHand = hand.handIndex
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // پاپ‌آپ شناور امتیاز روی صحنه مرکزی
                    FloatingDeltaPopup(
                        text = popupText,
                        trigger = popupTrigger.takeIf { it > 0 },
                        positive = popupPositive,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }

                // ۵) کنترل‌های پایین صفحه (بدون اسکرول)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // کلیدهای حالت در فاز حدس زدن
                    if (safeState.phase == GolYaPoochPhase.GUESSING && isViewerGuesser) {
                        if (isTeamMode) {
                            val canEliminateMore = safeState.remainingActiveHandIndices().size > 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModeTogglePill(
                                    text = "اعلام گُل!",
                                    selected = !teamPoochMode,
                                    accent = GolYaPoochPalette.GoldRich,
                                    onClick = { teamPoochMode = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("golyapooch_mode_gol")
                                )
                                ModeTogglePill(
                                    text = "پوچ‌کنی (${PersianDigits.format(safeState.remainingActiveHandIndices().size)})",
                                    selected = teamPoochMode,
                                    enabled = canEliminateMore,
                                    accent = Color(0xFF3B82F6),
                                    onClick = { teamPoochMode = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("golyapooch_mode_pooch")
                                )
                            }
                        } else if (canTakZarb) {
                            ModeTogglePill(
                                text = if (useTakZarb) "⚡ تک‌ضرب طلایی ×۲ فعال است!" else "فعال‌سازی تک‌ضرب طلایی ×۲",
                                selected = useTakZarb,
                                accent = GolYaPoochPalette.GoldRich,
                                onClick = {
                                    GameSfxSynthesizer.play(GameSfxCue.UI_SOFT_TAP)
                                    useTakZarb = !useTakZarb
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("golyapooch_takzarb_toggle")
                            )
                        }
                    }

                    // بنر تعویض نوبت + دکمه ادامه در فاز REVEAL
                    if (safeState.phase == GolYaPoochPhase.REVEAL) {
                        val swapped = safeState.lastReveal?.swappedRolesAfterReveal == true
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (swapped) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xCC1E3A5F),
                                    border = BorderStroke(1.dp, Color(0xFF93C5FD))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            tint = Color(0xFFBAE6FD),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "نوبت عوض شد!",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                    onNextRound()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GolYaPoochPalette.GoldRich,
                                    contentColor = GolYaPoochPalette.ParlorDark
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("golyapooch_next_round_button")
                            ) {
                                Text(
                                    text = "راند بعدی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // پایان مسابقه
                    if (safeState.phase == GolYaPoochPhase.MATCH_FINISHED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExit,
                                border = BorderStroke(1.5.dp, GolYaPoochPalette.GoldBright),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "بازگشت",
                                    color = GolYaPoochPalette.IvoryText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (onRematch != null) {
                                Button(
                                    onClick = onRematch,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GolYaPoochPalette.GoldRich,
                                        contentColor = GolYaPoochPalette.ParlorDark
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("golyapooch_rematch_button")
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "بازی مجدد",
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    // نکته ظریف در پایین در فاز HIDING
                    if (safeState.phase == GolYaPoochPhase.HIDING && isViewerHider) {
                        Text(
                            text = "نکته: اگر گُل دست تو باشد و حریف اشتباه حدس بزند، تو ۱ امتیاز می‌گیری!",
                            style = MaterialTheme.typography.labelSmall,
                            color = GolYaPoochPalette.MutedCream.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // باران کاغذرنگی هنگام قهرمانی
            ConfettiCannonOverlay(
                active = safeState.phase == GolYaPoochPhase.MATCH_FINISHED && !GamePacingConfig.instantForTests
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else Color(0xAA2D0B16),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) GolYaPoochPalette.IvoryText else Color(0x55FFFFFF)
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (!enabled) Color(0x77FFFFFF) else if (selected && accent == GolYaPoochPalette.GoldRich) {
                    GolYaPoochPalette.ParlorDark
                } else {
                    Color.White
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
    }
}
