package com.example.ui.kahroba

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.TableThemeOverride
import com.example.game.kahroba.KahrobaCard
import com.example.game.kahroba.KahrobaCity
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaEventKind
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaMatchState
import com.example.game.kahroba.KahrobaNoble
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaPlayerState
import com.example.game.kahroba.KahrobaRulesEngine
import com.example.game.kahroba.KahrobaSubPhase
import com.example.governance.PlayerId
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalJamBaziTableVisualPrefs
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private tailrec fun Context.findKahrobaActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findKahrobaActivity()
    else -> null
}

private sealed interface KahrobaSelectedCard {
    data class BoardCard(val tier: Int, val slot: Int, val card: KahrobaCard, val artIndex: Int) : KahrobaSelectedCard
    data class ReservedCard(val card: KahrobaCard, val isBlind: Boolean) : KahrobaSelectedCard
}

private sealed interface KahrobaStagedAction {
    data object GoldReserveMode : KahrobaStagedAction
    data class BuyBoard(val tier: Int, val slot: Int, val card: KahrobaCard) : KahrobaStagedAction
    data class BuyReserved(val card: KahrobaCard) : KahrobaStagedAction
    data class ReserveBoard(val tier: Int, val slot: Int, val card: KahrobaCard) : KahrobaStagedAction
}

private data class KahrobaNobleBannerEvent(
    val sequence: Long,
    val text: String
)

private data class KahrobaFlyingChip(
    val id: String,
    val gem: KahrobaGem,
    val startFraction: Offset,
    val endFraction: Offset,
    val delayMs: Long
)

private data class KahrobaFlyingCard(
    val id: String,
    val card: KahrobaCard,
    val startFraction: Offset,
    val endFraction: Offset
)

private val BANK_RAIL_ORDER: List<KahrobaGem> = listOf(
    KahrobaGem.GOLD,
    KahrobaGem.ONYX,
    KahrobaGem.RUBY,
    KahrobaGem.EMERALD,
    KahrobaGem.SAPPHIRE,
    KahrobaGem.DIAMOND
)

/**
 * صفحه افقی (Landscape) بدون اسکرول و منطبق بر نسخه فیزیکی بازی #۲۴: «کهربا» (Kahroba / Splendor).
 *
 * - قفل خودکار به `SENSOR_LANDSCAPE` هنگام اجرا و بازگردانی هنگام خروج.
 * - نوار بالای زمینه‌محور (`~34.dp`) با لاگ زنده فارسی، دکمه‌های `تایید` / `تغییر اقدام`، شمارنده حالت/کارت‌های باقی‌مانده.
 * - چیدمان ۳ ستونه LTR:
 *   - چپ (`45%`): پنل حریفان (بالا) + میز خودت با ۵ ستون آبشاری مرتب‌شده بر اساس امتیاز و ژتون‌های چیده‌شده روی کارت‌ها + کارت‌های رزرو رو به بالا.
 *   - مرکز (`47%`): ردیف اشراف‌زادگان/شهرها + بازار ۳×۵ کارت‌های توسعه بدون نقاشی تکراری در هر ردیف.
 *   - راست (`58.dp`): ستون عمودی ۶ ژتون پوکری بانک با روشنایی کامل.
 */
@Composable
fun KahrobaGameplayScreen(
    state: KahrobaMatchState,
    viewerPlayerId: PlayerId?,
    isHotseatMultiPlayer: Boolean = false,
    soundEffectsEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null,
    onTakeDifferentGems: (Set<KahrobaGem>) -> Unit,
    onTakeTwoSameGem: (KahrobaGem) -> Unit,
    onReserveBoardCard: (tier: Int, slot: Int) -> Unit,
    onReserveDeckTop: (tier: Int) -> Unit,
    onPurchaseBoardCard: (tier: Int, slot: Int) -> Unit,
    onPurchaseReservedCard: (cardId: Int) -> Unit,
    onDiscardTokens: (Map<KahrobaGem, Int>) -> Unit,
    onSelectNoble: (nobleId: Int) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Auto-lock Landscape cleanly (safely null-guarded for Robolectric)
    val context = LocalContext.current
    val activity = remember(context) { context.findKahrobaActivity() }
    DisposableEffect(activity) {
        val currentActivity = activity ?: return@DisposableEffect onDispose {}
        val previousOrientation = currentActivity.requestedOrientation
        val shouldChangeOrientation =
            previousOrientation != ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        if (shouldChangeOrientation) {
            currentActivity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            if (shouldChangeOrientation) {
                currentActivity.requestedOrientation = previousOrientation
            }
        }
    }

    val activePlayer = state.activePlayer
    val localPlayer = remember(state.players, viewerPlayerId, isHotseatMultiPlayer, state.activeSeatIndex) {
        when {
            isHotseatMultiPlayer -> activePlayer
            viewerPlayerId != null -> state.playerState(viewerPlayerId) ?: activePlayer
            else -> activePlayer
        }
    }
    val isMyTurn = localPlayer != null &&
        state.phase == KahrobaPhase.PLAYING &&
        state.activePlayerId == localPlayer.playerId

    val opponents = remember(state.players, localPlayer?.playerId) {
        state.players.filter { it.playerId != localPlayer?.playerId }
    }

    // Staged selections cleared cleanly whenever turn/state sequence advances
    var stagedGems by remember(state.sequenceNumber, state.activePlayerId) {
        mutableStateOf<Map<KahrobaGem, Int>>(emptyMap())
    }
    var stagedAction by remember(state.sequenceNumber, state.activePlayerId) {
        mutableStateOf<KahrobaStagedAction?>(null)
    }
    var inspectedCard by remember { mutableStateOf<KahrobaSelectedCard?>(null) }
    var inspectedOpponentId by remember { mutableStateOf<PlayerId?>(null) }
    var inspectedNoble by remember { mutableStateOf<KahrobaNoble?>(null) }
    var inspectedCity by remember { mutableStateOf<KahrobaCity?>(null) }
    var revealedBlindCardIds by remember(state.activePlayerId) { mutableStateOf<Set<Int>>(emptySet()) }

    val discardSelection = remember(state.sequenceNumber, state.subPhase) {
        mutableStateMapOf<KahrobaGem, Int>()
    }

    // Animation & event states
    var lastHandledSeq by remember { mutableStateOf(-1L) }
    var flyingChips by remember { mutableStateOf<List<KahrobaFlyingChip>>(emptyList()) }
    var flyingCard by remember { mutableStateOf<KahrobaFlyingCard?>(null) }
    var nobleBanner by remember { mutableStateOf<KahrobaNobleBannerEvent?>(null) }
    var burstTrigger by remember { mutableStateOf<Long?>(null) }
    var popupText by remember { mutableStateOf("") }
    var popupTrigger by remember { mutableStateOf<Long?>(null) }
    var hasPlayedVictory by remember { mutableStateOf(false) }

    val cardGlideProgress = remember { Animatable(1f) }
    val chipProgressMap = remember { mutableStateMapOf<String, Float>() }
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val animSpeed = LocalGameAnimationSpeed.current
    val bannerDurationMs = when (animSpeed) {
        GameAnimationSpeed.SLOW -> 2100L
        GameAnimationSpeed.NORMAL -> 1600L
        GameAnimationSpeed.FAST -> 1050L
    }
    var hasAnnouncedFinalRound by remember { mutableStateOf(false) }

    // Dedicated monotonic-sequence auto-dismiss timer so Noble / Final-Round Banner NEVER lingers across turns!
    LaunchedEffect(nobleBanner?.sequence) {
        val currentSeq = nobleBanner?.sequence ?: return@LaunchedEffect
        delay(if (GamePacingConfig.instantForTests || !animationsEnabled) 0L else bannerDurationMs)
        if (nobleBanner?.sequence == currentSeq) {
            nobleBanner = null
        }
    }

    LaunchedEffect(state.isFinalRound, state.phase) {
        if (state.isFinalRound && state.phase == KahrobaPhase.PLAYING && !hasAnnouncedFinalRound) {
            hasAnnouncedFinalRound = true
            if (nobleBanner == null) {
                nobleBanner = KahrobaNobleBannerEvent(
                    sequence = state.sequenceNumber + 100_000L,
                    text = "دور آخر!"
                )
            }
        }
    }

    // Normalized spatial anchors for crisp parabolic flights (LTR coordinates 0..1)
    fun bankGemAnchor(gem: KahrobaGem): Offset {
        val idx = BANK_RAIL_ORDER.indexOf(gem).coerceAtLeast(0)
        return Offset(0.955f, 0.22f + idx * 0.128f)
    }

    fun playerGemColumnAnchor(actorId: PlayerId?, gem: KahrobaGem): Offset {
        if (localPlayer != null && actorId == localPlayer.playerId) {
            val stdIdx = KahrobaGem.STANDARD_GEMS.indexOf(gem)
            return if (stdIdx >= 0) {
                Offset(0.06f + stdIdx * 0.075f, 0.68f)
            } else {
                Offset(0.32f, 0.41f) // Gold chip header on mat
            }
        }
        val oppIdx = opponents.indexOfFirst { it.playerId == actorId }.coerceAtLeast(0)
        val oppCount = opponents.size.coerceAtLeast(1)
        return Offset(0.08f + (oppIdx + 0.5f) * (0.35f / oppCount), 0.22f)
    }

    fun boardCardAnchor(tier: Int, slot: Int): Offset {
        val rowIdx = (3 - tier).coerceIn(0, 2)
        val colX = 0.56f + slot * 0.088f
        val rowY = 0.36f + rowIdx * 0.24f
        return Offset(colX, rowY)
    }

    LaunchedEffect(state.lastEvent.sequence, state.phase) {
        val ev = state.lastEvent
        if (ev.sequence > lastHandledSeq && ev.sequence > 0L) {
            lastHandledSeq = ev.sequence
            when (ev.kind) {
                KahrobaEventKind.TOKENS_TAKEN -> {
                    GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)
                    if (!GamePacingConfig.instantForTests) {
                        val list = ArrayList<KahrobaFlyingChip>()
                        var idx = 0
                        ev.gemsDelta.forEach { (gem, qty) ->
                            repeat(qty.coerceAtLeast(0)) {
                                val chipId = "${ev.sequence}_$idx"
                                list += KahrobaFlyingChip(
                                    id = chipId,
                                    gem = gem,
                                    startFraction = bankGemAnchor(gem),
                                    endFraction = playerGemColumnAnchor(ev.actorPlayerId, gem),
                                    delayMs = idx * 60L
                                )
                                idx++
                            }
                        }
                        if (list.isNotEmpty()) {
                            flyingChips = list
                            list.forEach { chipProgressMap[it.id] = 0f }
                            list.forEach { chip ->
                                launch {
                                    delay(chip.delayMs)
                                    val anim = Animatable(0f)
                                    anim.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) {
                                        chipProgressMap[chip.id] = value
                                    }
                                    chipProgressMap.remove(chip.id)
                                    if (chipProgressMap.isEmpty()) flyingChips = emptyList()
                                }
                            }
                        }
                    }
                }
                KahrobaEventKind.CARD_RESERVED -> {
                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, soundEffectsEnabled)
                    if (ev.gemsDelta.isNotEmpty()) {
                        GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)
                        if (!GamePacingConfig.instantForTests) {
                            val chipId = "${ev.sequence}_gold"
                            val chip = KahrobaFlyingChip(
                                id = chipId,
                                gem = KahrobaGem.GOLD,
                                startFraction = bankGemAnchor(KahrobaGem.GOLD),
                                endFraction = playerGemColumnAnchor(ev.actorPlayerId, KahrobaGem.GOLD),
                                delayMs = 0L
                            )
                            flyingChips = listOf(chip)
                            chipProgressMap[chipId] = 0f
                            launch {
                                val anim = Animatable(0f)
                                anim.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) {
                                    chipProgressMap[chipId] = value
                                }
                                chipProgressMap.remove(chipId)
                                if (chipProgressMap.isEmpty()) flyingChips = emptyList()
                            }
                        }
                    }
                }
                KahrobaEventKind.CARD_PURCHASED -> {
                    GameSfxSynthesizer.play(GameSfxCue.CARD_PURCHASE_CHIME, soundEffectsEnabled)
                    if (ev.pointsGained > 0) {
                        popupText = "\u2066+${ev.pointsGained}\u2069 امتیاز"
                        popupTrigger = ev.sequence
                    }
                    if (!GamePacingConfig.instantForTests) {
                        // Fly spent chips back to bank rail
                        val spentList = ArrayList<KahrobaFlyingChip>()
                        var idx = 0
                        ev.gemsDelta.forEach { (gem, delta) ->
                            val qty = (-delta).coerceAtLeast(0)
                            repeat(qty) {
                                val chipId = "${ev.sequence}_pay_$idx"
                                spentList += KahrobaFlyingChip(
                                    id = chipId,
                                    gem = gem,
                                    startFraction = playerGemColumnAnchor(ev.actorPlayerId, gem),
                                    endFraction = bankGemAnchor(gem),
                                    delayMs = idx * 55L
                                )
                                idx++
                            }
                        }
                        if (spentList.isNotEmpty()) {
                            flyingChips = spentList
                            spentList.forEach { chipProgressMap[it.id] = 0f }
                            spentList.forEach { chip ->
                                launch {
                                    delay(chip.delayMs)
                                    val anim = Animatable(0f)
                                    anim.animateTo(1f, tween(390, easing = FastOutSlowInEasing)) {
                                        chipProgressMap[chip.id] = value
                                    }
                                    chipProgressMap.remove(chip.id)
                                    if (chipProgressMap.isEmpty()) flyingChips = emptyList()
                                }
                            }
                        }
                        // Smooth card glide into matching color column
                        val boughtCard = ev.actorPlayerId
                            ?.let { state.playerState(it)?.purchasedCards?.lastOrNull { c -> c.id == ev.cardId } }
                        if (boughtCard != null && ev.boardTier != null) {
                            val start = if (ev.boardSlot != null) {
                                boardCardAnchor(ev.boardTier, ev.boardSlot)
                            } else {
                                Offset(0.22f, 0.90f)
                            }
                            flyingCard = KahrobaFlyingCard(
                                id = "c_${ev.sequence}",
                                card = boughtCard,
                                startFraction = start,
                                endFraction = playerGemColumnAnchor(ev.actorPlayerId, boughtCard.bonusGem)
                            )
                            launch {
                                cardGlideProgress.snapTo(0f)
                                cardGlideProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
                                flyingCard = null
                            }
                        }
                    }
                }
                KahrobaEventKind.NOBLE_VISITED -> {
                    GameSfxSynthesizer.play(GameSfxCue.NOBLE_VISIT_FANFARE, soundEffectsEnabled)
                    nobleBanner = KahrobaNobleBannerEvent(ev.sequence, "اشراف‌زاده وارد شد! \u2066+۳\u2069 اعتبار")
                    burstTrigger = ev.sequence
                    popupText = "\u2066+۳\u2069 اشراف‌زاده"
                    popupTrigger = ev.sequence
                }
                KahrobaEventKind.CITY_CLAIMED -> {
                    GameSfxSynthesizer.play(GameSfxCue.NOBLE_VISIT_FANFARE, soundEffectsEnabled)
                    nobleBanner = KahrobaNobleBannerEvent(ev.sequence, "شهر باستانی فتح شد!")
                    burstTrigger = ev.sequence
                }
                else -> Unit
            }
        }
        if (state.phase == KahrobaPhase.MATCH_FINISHED && !hasPlayedVictory) {
            hasPlayedVictory = true
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, soundEffectsEnabled)
        }
    }

    // Derived validation flags
    val availableColorCount = state.availableNonGoldGems().size
    val requiredDiffCount = minOf(3, availableColorCount)
    val stagedTotal = stagedGems.values.sum()
    val stagedIsDouble = stagedGems.size == 1 && stagedGems.values.first() == 2
    val stagedIsDiffValid = !stagedIsDouble &&
        stagedGems.values.all { it == 1 } &&
        stagedGems.size == requiredDiffCount &&
        requiredDiffCount > 0
    val isReserveModeActive = stagedAction is KahrobaStagedAction.GoldReserveMode ||
        stagedAction is KahrobaStagedAction.ReserveBoard
    val isDiscardMode = isMyTurn && state.subPhase == KahrobaSubPhase.DISCARD_TOKENS
    val isChooseNobleMode = localPlayer != null &&
        !state.variant.usesCities &&
        state.phase == KahrobaPhase.PLAYING &&
        localPlayer.visitedNobles.isEmpty() &&
        state.availableNobles.any { localPlayer.meetsNoble(it) }
    val excessToReturn = if (localPlayer != null) state.excessTokensToDiscard(localPlayer) else 0
    val discardPickedTotal = discardSelection.values.sum()

    fun clearStaged() {
        stagedGems = emptyMap()
        stagedAction = null
        if (isDiscardMode) discardSelection.clear()
    }

    fun onBankGemTap(gem: KahrobaGem) {
        if (!isMyTurn || state.subPhase != KahrobaSubPhase.NORMAL_TURN) return
        val player = localPlayer
        GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)

        if (gem == KahrobaGem.GOLD) {
            if (player.reservedCards.size >= KahrobaConstants.MAX_RESERVED_CARDS) return
            stagedGems = emptyMap()
            stagedAction = if (isReserveModeActive) null else KahrobaStagedAction.GoldReserveMode
            return
        }

        val bankQty = state.bankCount(gem)
        if (bankQty <= 0) return
        stagedAction = null
        val current = stagedGems.toMutableMap()
        val existing = current[gem] ?: 0
        if (existing == 1 && current.size == 1 && bankQty >= KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK) {
            current[gem] = 2
        } else if (existing >= 1) {
            current.remove(gem)
        } else {
            if (stagedIsDouble) current.clear()
            if (current.size < 3) current[gem] = 1
        }
        stagedGems = current
    }

    fun onMarketCardTap(tier: Int, slot: Int, card: KahrobaCard, artIndex: Int) {
        if (localPlayer == null) return
        if (isMyTurn && state.subPhase == KahrobaSubPhase.NORMAL_TURN) {
            if (isReserveModeActive) {
                if (localPlayer.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS) {
                    stagedGems = emptyMap()
                    stagedAction = KahrobaStagedAction.ReserveBoard(tier, slot, card)
                }
                return
            }
            if (localPlayer.canAfford(card)) {
                stagedGems = emptyMap()
                stagedAction = if ((stagedAction as? KahrobaStagedAction.BuyBoard)?.card?.id == card.id) {
                    null
                } else {
                    KahrobaStagedAction.BuyBoard(tier, slot, card)
                }
                return
            }
        }
        // Unaffordable card or not my turn -> compact inspection popover
        inspectedCard = KahrobaSelectedCard.BoardCard(tier, slot, card, artIndex)
    }

    fun onReservedCardTap(card: KahrobaCard, isBlind: Boolean) {
        if (localPlayer == null) return
        val isHiddenHotseat = isHotseatMultiPlayer && isBlind && card.id !in revealedBlindCardIds
        if (isHiddenHotseat) {
            revealedBlindCardIds = revealedBlindCardIds + card.id
            return
        }
        if (card.isRedacted) return
        // Always exit Gold Reserve mode and stage direct purchase when affordable with tokens only!
        if (isMyTurn && state.subPhase == KahrobaSubPhase.NORMAL_TURN && localPlayer.canAffordReserved(card)) {
            stagedGems = emptyMap()
            stagedAction = if ((stagedAction as? KahrobaStagedAction.BuyReserved)?.card?.id == card.id) {
                null
            } else {
                KahrobaStagedAction.BuyReserved(card)
            }
        } else {
            inspectedCard = KahrobaSelectedCard.ReservedCard(card, isBlind)
        }
    }

    fun onTapOwnedChipToDiscard(gem: KahrobaGem) {
        if (!isDiscardMode) return
        val player = localPlayer
        val owned = player.tokenCount(gem)
        if (owned <= 0) return
        val cur = discardSelection[gem] ?: 0
        if (cur < owned && discardPickedTotal < excessToReturn) {
            discardSelection[gem] = cur + 1
        } else if (cur > 0) {
            discardSelection[gem] = 0
        }
        GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)
    }

    // Build top contextual bar summary & confirmability
    val hasPendingBar = isDiscardMode || stagedTotal > 0 || stagedAction != null
    val pendingTextFa: String
    val canConfirmPending: Boolean
    val executePendingAction: () -> Unit

    when {
        isDiscardMode -> {
            val parts = KahrobaGem.ALL_GEMS.mapNotNull { g ->
                val c = discardSelection[g] ?: 0
                if (c > 0) "$c ${g.shortTitleFa}" else null
            }.joinToString("، ")
            pendingTextFa = if (parts.isEmpty()) {
                "برگرداندن ژتون اضافی ($discardPickedTotal/$excessToReturn): روی ژتون‌های میز خودت بزن"
            } else {
                "برگرداندن ($discardPickedTotal/$excessToReturn): $parts"
            }
            canConfirmPending = discardPickedTotal == excessToReturn
            executePendingAction = {
                onDiscardTokens(discardSelection.filterValues { it > 0 }.toMap())
                discardSelection.clear()
            }
        }
        stagedAction is KahrobaStagedAction.BuyBoard && localPlayer != null -> {
            val buy = stagedAction as KahrobaStagedAction.BuyBoard
            val pay = KahrobaRulesEngine.computePayment(localPlayer, buy.card)
            pendingTextFa = "خرید این کارت — پرداخت: ${formatKahrobaPaymentFa(pay)}"
            canConfirmPending = isMyTurn && pay.canAfford
            executePendingAction = {
                onPurchaseBoardCard(buy.tier, buy.slot)
                stagedAction = null
            }
        }
        stagedAction is KahrobaStagedAction.BuyReserved && localPlayer != null -> {
            val buy = stagedAction as KahrobaStagedAction.BuyReserved
            val pay = KahrobaRulesEngine.computeReservedPayment(localPlayer, buy.card)
            pendingTextFa = "خرید کارت رزروشده — پرداخت: ${formatKahrobaPaymentFa(pay)}"
            canConfirmPending = isMyTurn && pay.canAfford
            executePendingAction = {
                onPurchaseReservedCard(buy.card.id)
                stagedAction = null
            }
        }
        stagedAction is KahrobaStagedAction.ReserveBoard -> {
            val res = stagedAction as KahrobaStagedAction.ReserveBoard
            val goldNote = if (state.bankCount(KahrobaGem.GOLD) > 0) " (\u2066+1\u2069 طلا)" else ""
            pendingTextFa = "رزرو این کارت از روی میز$goldNote"
            canConfirmPending = isMyTurn
            executePendingAction = {
                onReserveBoardCard(res.tier, res.slot)
                stagedAction = null
            }
        }
        stagedAction is KahrobaStagedAction.GoldReserveMode -> {
            val goldNote = if (state.bankCount(KahrobaGem.GOLD) > 0) " (\u2066+1\u2069 طلا)" else ""
            pendingTextFa = "حالت رزرو$goldNote: یکی از کارت‌های روباز بازار را لمس کنید"
            canConfirmPending = false
            executePendingAction = {}
        }
        stagedTotal > 0 -> {
            pendingTextFa = when {
                stagedIsDouble -> "برداشتن 2 ${stagedGems.keys.first().shortTitleFa}"
                stagedIsDiffValid -> "برداشتن $stagedTotal جواهر: ${stagedGems.keys.joinToString("، ") { it.shortTitleFa }}"
                else -> "انتخاب جواهر ($stagedTotal/$requiredDiffCount): ${stagedGems.keys.joinToString("، ") { it.shortTitleFa }}"
            }
            canConfirmPending = isMyTurn && (stagedIsDouble || stagedIsDiffValid)
            executePendingAction = {
                if (stagedIsDouble) {
                    onTakeTwoSameGem(stagedGems.keys.first())
                } else if (stagedIsDiffValid) {
                    onTakeDifferentGems(stagedGems.keys)
                }
                stagedGems = emptyMap()
            }
        }
        else -> {
            pendingTextFa = ""
            canConfirmPending = false
            executePendingAction = {}
        }
    }

    // Deterministic unique artwork mapping per tier row (ZERO duplicate paintings side-by-side!)
    val artIndicesByTier = remember(state.boardByTier) {
        mapOf(
            1 to resolveTierRowArtIndices(state.boardByTier[1].orEmpty()),
            2 to resolveTierRowArtIndices(state.boardByTier[2].orEmpty()),
            3 to resolveTierRowArtIndices(state.boardByTier[3].orEmpty())
        )
    }

    val tableThemeOverride = LocalJamBaziTableVisualPrefs.current.tableThemeOverride
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B1420))
    ) {
        if (tableThemeOverride != TableThemeOverride.AUTO) {
            GameTableBackground(
                theme = GameSurfaceTheme.PERSIAN_TERMEH_NAVY,
                respectTableThemeOverride = true,
                showInnerTrim = true,
                modifier = Modifier.fillMaxSize()
            ) {}
        } else {
            Image(
                painter = painterResource(id = R.drawable.bg_kahroba_gem_atelier),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.08f),
                                0.65f to Color(0xFF090E1A).copy(alpha = 0.30f),
                                1.0f to Color(0xFF050811).copy(alpha = 0.60f)
                            )
                        )
                    )
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 5.dp, vertical = 3.dp)
                .testTag("kahroba_gameplay_screen")
        ) {
            val containerW = maxWidth
            val containerH = maxHeight
            val density = LocalDensity.current

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 1) Top Contextual Action & Confirmation Bar (~34.dp)
                KahrobaLandscapeTopBar(
                    state = state,
                    isMyTurn = isMyTurn,
                    isChooseNobleMode = isChooseNobleMode,
                    activePlayerName = activePlayer?.displayName ?: "—",
                    hasPendingBar = hasPendingBar,
                    pendingTextFa = pendingTextFa,
                    canConfirmPending = canConfirmPending,
                    showCancelOnly = stagedAction is KahrobaStagedAction.GoldReserveMode,
                    soundEffectsEnabled = soundEffectsEnabled,
                    onConfirmPending = executePendingAction,
                    onCancelPending = ::clearStaged,
                    onToggleSound = onToggleSound,
                    onOpenGuide = onOpenGuide,
                    onOpenQuickSettings = onOpenQuickSettings,
                    onExit = onExit
                )

                // 2) 3-Column Zero-Scroll Landscape Tabletop (LTR outer alignment)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // --- LEFT AREA (~45%): Opponents Strip (Top) + Your Physical Mat (Bottom) ---
                        Column(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Top: 1–3 Opponent Slate Cards side-by-side
                            if (opponents.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.225f),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    opponents.forEach { opp ->
                                        KahrobaCompactOpponentCard(
                                            player = opp,
                                            isActiveTurn = state.activePlayerId == opp.playerId,
                                            onClick = { inspectedOpponentId = opp.playerId },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }

                            // Bottom: Your Physical Player Mat (میز خودت)
                            if (localPlayer != null) {
                                KahrobaPhysicalPlayerMat(
                                    player = localPlayer,
                                    isMyTurn = isMyTurn,
                                    isDiscardMode = isDiscardMode,
                                    discardSelection = discardSelection,
                                    selectedReservedCardId = (stagedAction as? KahrobaStagedAction.BuyReserved)?.card?.id,
                                    isHotseatMultiPlayer = isHotseatMultiPlayer,
                                    revealedBlindCardIds = revealedBlindCardIds,
                                    onTapOwnedChipToDiscard = ::onTapOwnedChipToDiscard,
                                    onReservedCardTap = ::onReservedCardTap,
                                    onInspectReservedLong = { card, isBlind ->
                                        if (!card.isRedacted) inspectedCard = KahrobaSelectedCard.ReservedCard(card, isBlind)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(if (opponents.isNotEmpty()) 0.775f else 1f)
                                )
                            }
                        }

                        // --- CENTER STAGE (~47%): Nobles Row (Top) + 3×5 Market Grid ---
                        Column(
                            modifier = Modifier
                                .weight(0.47f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Nobles / Cities strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val myBonuses = localPlayer?.cardBonuses.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xB80E1726),
                                    border = BorderStroke(1.dp, Color(0x88FDE047)),
                                    modifier = Modifier.size(width = 28.dp, height = 42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_kahroba_crown_noble),
                                            contentDescription = "تاج اشراف‌زادگان",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                if (state.variant.usesCities) {
                                    state.availableCities.forEach { city ->
                                        KahrobaCityTileView(
                                            city = city,
                                            playerPrestige = localPlayer?.prestigePoints ?: 0,
                                            playerBonuses = myBonuses,
                                            onClick = { inspectedCity = city },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                } else {
                                    state.availableNobles.forEach { noble ->
                                        val isEligible = localPlayer != null &&
                                            state.phase == KahrobaPhase.PLAYING &&
                                            localPlayer.visitedNobles.isEmpty() &&
                                            localPlayer.meetsNoble(noble)
                                        KahrobaNobleTileView(
                                            noble = noble,
                                            playerBonuses = myBonuses,
                                            isHighlighted = isEligible,
                                            onClick = {
                                                if (isEligible) {
                                                    onSelectNoble(noble.id)
                                                } else {
                                                    inspectedNoble = noble
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .aspectRatio(1f)
                                                .testTag(if (isEligible) "kahroba_choose_noble_${noble.id}" else "kahroba_noble_${noble.id}")
                                        )
                                    }
                                }
                            }

                            // 3×5 Center Development Card Market (Tier 3 top -> Tier 1 bottom)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (tier in 3 downTo 1) {
                                    val rowCards = state.boardByTier[tier].orEmpty()
                                    val rowArtMap = artIndicesByTier[tier].orEmpty()
                                    val remaining = state.deckCount(tier)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Deck stack (strictly display-only — NO blind deck reserve!)
                                        KahrobaDeckBackView(
                                            tier = tier,
                                            remainingCount = remaining,
                                            isReserveTarget = false,
                                            onClick = null,
                                            modifier = Modifier
                                                .weight(0.84f)
                                                .fillMaxHeight()
                                                .testTag("kahroba_deck_tier_$tier")
                                        )

                                        // 4 unique-art face-up market cards
                                        for (slot in 0 until KahrobaConstants.BOARD_SLOTS_PER_TIER) {
                                            val card = rowCards.getOrNull(slot)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            ) {
                                                if (card != null) {
                                                    val artIdx = rowArtMap[card.id] ?: ((card.id % 6) + 1)
                                                    val affordable = isMyTurn && localPlayer.canAfford(card)
                                                    val isSel = (stagedAction as? KahrobaStagedAction.BuyBoard)?.card?.id == card.id ||
                                                        (stagedAction as? KahrobaStagedAction.ReserveBoard)?.card?.id == card.id
                                                    key(card.id) {
                                                        Card3DFlip(
                                                            isFaceUp = true,
                                                            flipDurationMs = if (GamePacingConfig.instantForTests) 0 else 360,
                                                            frontContent = {
                                                                KahrobaDevelopmentCardView(
                                                                    card = card,
                                                                    isAffordable = affordable,
                                                                    isSelected = isSel,
                                                                    isReserveTarget = isReserveModeActive &&
                                                                        (localPlayer?.reservedCards?.size ?: 99) < KahrobaConstants.MAX_RESERVED_CARDS,
                                                                    artIndexOverride = artIdx,
                                                                    isCompact = true,
                                                                    onClick = { onMarketCardTap(tier, slot, card, artIdx) },
                                                                    onLongClick = {
                                                                        inspectedCard = KahrobaSelectedCard.BoardCard(tier, slot, card, artIdx)
                                                                    },
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .testTag("kahroba_card_t${tier}_s$slot")
                                                                )
                                                            },
                                                            backContent = {
                                                                KahrobaDeckBackView(
                                                                    tier = tier,
                                                                    remainingCount = null,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            },
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                } else {
                                                    // Empty market slot (dashed recessed box)
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(Color(0x200F172A))
                                                    ) {
                                                        Canvas(modifier = Modifier.fillMaxSize().padding(1.dp)) {
                                                            drawRoundRect(
                                                                color = Color.White.copy(alpha = 0.22f),
                                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                                                style = Stroke(
                                                                    width = 1.dp.toPx(),
                                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                                                )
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

                        // --- RIGHT RAIL (64.dp): Vertical 6-Chip Bank ---
                        Surface(
                            modifier = Modifier
                                .width(64.dp)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x660B1220),
                            border = BorderStroke(1.dp, Color(0x55FBBF24))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 3.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_kahroba_gem_cluster),
                                    contentDescription = "بانک جواهرات",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(20.dp)
                                )
                                BANK_RAIL_ORDER.forEach { gem ->
                                    val qty = state.bankCount(gem)
                                    val canDouble = !gem.isWild && qty >= KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK
                                    val chipEnabled = isMyTurn &&
                                        state.subPhase == KahrobaSubPhase.NORMAL_TURN &&
                                        if (gem.isWild) {
                                            localPlayer.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS
                                        } else qty > 0
                                    KahrobaBankChipSlot(
                                        gem = gem,
                                        count = qty,
                                        stagedCount = stagedGems[gem] ?: 0,
                                        isDoubleEligible = canDouble,
                                        isReserveModeActive = gem.isWild && isReserveModeActive,
                                        enabled = chipEnabled,
                                        onClick = { onBankGemTap(gem) },
                                        chipSize = 37.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .testTag("kahroba_bank_${gem.wireCode}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Staggered Parabolic 3D Flying Chip Overlay ---
            if (flyingChips.isNotEmpty()) {
                val wPx = with(density) { containerW.toPx() }
                val hPx = with(density) { containerH.toPx() }
                flyingChips.forEach { chip ->
                    val t = chipProgressMap[chip.id] ?: return@forEach
                    if (t > 0f && t < 1f) {
                        val sx = chip.startFraction.x * wPx
                        val sy = chip.startFraction.y * hPx
                        val ex = chip.endFraction.x * wPx
                        val ey = chip.endFraction.y * hPx
                        val x = sx + (ex - sx) * t
                        val y = sy + (ey - sy) * t - sin(Math.PI * t).toFloat() * 72f
                        KahrobaTokenChip3D(
                            gem = chip.gem,
                            size = 28.dp,
                            modifier = Modifier
                                .offset { IntOffset((x - 14f).roundToInt(), (y - 14f).roundToInt()) }
                                .graphicsLayer {
                                    rotationZ = t * 240f
                                    scaleX = 0.85f + 0.30f * sin(Math.PI * t).toFloat()
                                    scaleY = 0.85f + 0.30f * sin(Math.PI * t).toFloat()
                                }
                        )
                    }
                }
            }

            // --- Smooth Purchased Card Glide Overlay ---
            val fCard = flyingCard
            if (fCard != null && cardGlideProgress.value < 0.99f) {
                val t = cardGlideProgress.value
                val wPx = with(density) { containerW.toPx() }
                val hPx = with(density) { containerH.toPx() }
                val x = (fCard.startFraction.x + (fCard.endFraction.x - fCard.startFraction.x) * t) * wPx
                val y = (fCard.startFraction.y + (fCard.endFraction.y - fCard.startFraction.y) * t) * hPx - sin(Math.PI * t).toFloat() * 42f
                KahrobaDevelopmentCardView(
                    card = fCard.card,
                    isCompact = true,
                    modifier = Modifier
                        .size(width = 48.dp, height = 64.dp)
                        .offset { IntOffset((x - 24f).roundToInt(), (y - 32f).roundToInt()) }
                        .graphicsLayer {
                            alpha = (1f - t * 0.35f).coerceIn(0f, 1f)
                            val sc = 1f - t * 0.32f
                            scaleX = sc
                            scaleY = sc
                        }
                )
            }

            // --- Non-Blocking 1.6s Noble Arrival Golden Ribbon (strictly below top bar!) ---
            ImpactBurstEffect(
                trigger = burstTrigger,
                style = ImpactBurstStyle.STARBURST,
                size = 96.dp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp)
            )
            AnimatedVisibility(
                visible = nobleBanner != null,
                enter = fadeIn(tween(180)) + slideInVertically { -it },
                exit = fadeOut(tween(220)) + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 38.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xF078350F),
                    border = BorderStroke(1.6.dp, Color(0xFFFEF08A)),
                    modifier = Modifier.testTag("kahroba_ceremonial_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kahroba_crown_noble),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = nobleBanner?.text.orEmpty(),
                            color = Color(0xFFFFFBEB),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            FloatingDeltaPopup(
                text = popupText,
                trigger = popupTrigger,
                positive = true,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 88.dp, bottom = 78.dp)
            )

            ConfettiCannonOverlay(active = state.phase == KahrobaPhase.MATCH_FINISHED)
        }
    }

    // --- Compact Dark-Slate Modals ---

    // A) Card Inspection Popover (strictly non-zero missing gems + 1-tap Reserve!)
    val sel = inspectedCard
    if (sel != null && localPlayer != null) {
        val card = when (sel) {
            is KahrobaSelectedCard.BoardCard -> sel.card
            is KahrobaSelectedCard.ReservedCard -> sel.card
        }
        val artIdx = (sel as? KahrobaSelectedCard.BoardCard)?.artIndex
        val isReservedInspect = sel is KahrobaSelectedCard.ReservedCard
        val payment = if (isReservedInspect) {
            KahrobaRulesEngine.computeReservedPayment(localPlayer, card)
        } else {
            KahrobaRulesEngine.computePayment(localPlayer, card)
        }
        val missingMap = KahrobaGem.STANDARD_GEMS.associateWith { g ->
            val net = payment.netCostAfterBonuses[g] ?: 0
            (net - localPlayer.tokenCount(g)).coerceAtLeast(0)
        }.filterValues { it > 0 }
        val canBuy = isMyTurn && state.subPhase == KahrobaSubPhase.NORMAL_TURN && !card.isRedacted && payment.canAfford
        val canReserve = sel is KahrobaSelectedCard.BoardCard &&
            isMyTurn &&
            state.subPhase == KahrobaSubPhase.NORMAL_TURN &&
            localPlayer.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS

        AlertDialog(
            onDismissRequest = { inspectedCard = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color(0xFFFEF3C7),
            textContentColor = Color(0xFFE2E8F0),
            title = {
                Text(
                    text = if (isReservedInspect) {
                        "کارت رزروشده سطح ${card.tier} — ${card.bonusGem.titleFa}"
                    } else {
                        "کارت سطح ${card.tier} — ${card.bonusGem.titleFa}"
                    },
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )
            },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KahrobaDevelopmentCardView(
                        card = card,
                        isAffordable = payment.canAfford,
                        artIndexOverride = artIdx,
                        isCompact = false,
                        modifier = Modifier.size(width = 112.dp, height = 152.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isReservedInspect) {
                            Text(
                                text = "خرید کارت رزروشده فقط با ژتون (بدون تخفیف کارت دائمی)",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (payment.canAfford) {
                                "پرداخت: ${formatKahrobaPaymentFa(payment)}"
                            } else {
                                "کسری فعلی: ${formatKahrobaMissingGemsFa(missingMap)}"
                            },
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (payment.canAfford) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                        )
                        if (sel is KahrobaSelectedCard.BoardCard) {
                            BeveledGameButton(
                                text = if (state.bankCount(KahrobaGem.GOLD) > 0) "رزرو (\u2066+1\u2069 طلا)" else "رزرو کارت",
                                enabled = canReserve,
                                icon = Icons.Filled.Bookmark,
                                topColor = Color(0xFFF59E0B),
                                bottomLipColor = Color(0xFFB45309),
                                contentColor = Color(0xFF451A03),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kahroba_reserve_card_btn"),
                                onClick = {
                                    onReserveBoardCard(sel.tier, sel.slot)
                                    inspectedCard = null
                                }
                            )
                        }
                        if (canBuy) {
                            BeveledGameButton(
                                text = "خرید کارت",
                                topColor = Color(0xFF10B981),
                                bottomLipColor = Color(0xFF047857),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kahroba_buy_card_btn"),
                                onClick = {
                                    when (sel) {
                                        is KahrobaSelectedCard.BoardCard -> onPurchaseBoardCard(sel.tier, sel.slot)
                                        is KahrobaSelectedCard.ReservedCard -> onPurchaseReservedCard(sel.card.id)
                                    }
                                    inspectedCard = null
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedCard = null }) {
                    Text("بستن", color = Color(0xFFFDE68A))
                }
            }
        )
    }

    // B) Dark-Slate Opponent Inspector Modal (strictly redacts blind-reserved cards!)
    val oppToInspect = inspectedOpponentId?.let { state.playerState(it) }
    if (oppToInspect != null) {
        AlertDialog(
            onDismissRequest = { inspectedOpponentId = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color(0xFFFEF3C7),
            textContentColor = Color(0xFFE2E8F0),
            title = {
                Text(
                    text = "${oppToInspect.displayName} — ${oppToInspect.prestigePoints} امتیاز",
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "کارت خریداری‌شده: ${oppToInspect.purchasedCount}  |  ژتون: ${oppToInspect.totalTokens}/10  |  اشراف‌زاده: ${oppToInspect.visitedNobles.size}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        KahrobaGem.STANDARD_GEMS.forEach { gem ->
                            KahrobaMiniBonusCard(
                                gem = gem,
                                bonusCount = oppToInspect.bonusCount(gem),
                                tokenCount = oppToInspect.tokenCount(gem),
                                compact = false
                            )
                        }
                        KahrobaMiniBonusCard(
                            gem = KahrobaGem.GOLD,
                            bonusCount = oppToInspect.tokenCount(KahrobaGem.GOLD),
                            compact = false
                        )
                    }
                    if (oppToInspect.reservedCards.isNotEmpty()) {
                        Text(
                            text = "رزروها (${oppToInspect.reservedCards.size}/3):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            oppToInspect.reservedCards.forEach { entry ->
                                val redact = entry.card.isRedacted ||
                                    (entry.isBlindReserved && oppToInspect.playerId != viewerPlayerId && state.phase != KahrobaPhase.MATCH_FINISHED)
                                if (redact) {
                                    KahrobaDeckBackView(
                                        tier = entry.tier,
                                        remainingCount = null,
                                        labelOverride = "محرمانه",
                                        modifier = Modifier.size(width = 62.dp, height = 84.dp)
                                    )
                                } else {
                                    KahrobaDevelopmentCardView(
                                        card = entry.card,
                                        isCompact = true,
                                        modifier = Modifier.size(width = 62.dp, height = 84.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedOpponentId = null }) {
                    Text("بستن", color = Color(0xFFFDE68A))
                }
            }
        )
    }

    // C) Noble / City Info Sheet
    inspectedNoble?.let { noble ->
        AlertDialog(
            onDismissRequest = { inspectedNoble = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color(0xFFFEF3C7),
            textContentColor = Color(0xFFE2E8F0),
            title = { Text("${noble.titleFa} (+${noble.prestigePoints} امتیاز)", fontWeight = FontWeight.Black, fontSize = 15.sp) },
            text = {
                val reqText = noble.requiredBonuses.entries
                    .filter { it.value > 0 }
                    .joinToString(" • ") { (g, c) -> "$c کارت ${g.titleFa}" }
                Text("نیاز دائمی (بدون ژتون): $reqText", fontSize = 12.sp)
            },
            confirmButton = { TextButton(onClick = { inspectedNoble = null }) { Text("بستن", color = Color(0xFFFDE68A)) } }
        )
    }
    inspectedCity?.let { city ->
        AlertDialog(
            onDismissRequest = { inspectedCity = null },
            containerColor = Color(0xFF111827),
            titleContentColor = Color(0xFFFEF3C7),
            textContentColor = Color(0xFFE2E8F0),
            title = { Text("شهر ${city.titleFa} — ${city.subtitleFa}", fontWeight = FontWeight.Black, fontSize = 15.sp) },
            text = {
                val reqText = city.requiredBonuses.entries
                    .filter { it.value > 0 }
                    .joinToString(" • ") { (g, c) -> "$c کارت ${g.titleFa}" }
                Text("امتیاز لازم: ${city.requiredPrestige} • ترکیب کارت: $reqText", fontSize = 12.sp)
            },
            confirmButton = { TextButton(onClick = { inspectedCity = null }) { Text("بستن", color = Color(0xFFFDE68A)) } }
        )
    }

    // D) Compact Landscape Victory Podium Dialog — guarantees ALL 2..4 players render with ZERO clipping!
    if (state.phase == KahrobaPhase.MATCH_FINISHED) {
        val rankedStandings = if (state.standings.size >= state.players.size && state.standings.isNotEmpty()) {
            state.standings
        } else {
            KahrobaRulesEngine.buildStandings(state.players, state.variant.usesCities)
        }
        val winnerId = state.winnerPlayerId ?: rankedStandings.firstOrNull()?.playerId
        val winnerName = winnerId?.let { state.playerState(it)?.displayName } ?: "برنده"
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .fillMaxWidth(0.92f)
                        .widthIn(min = 288.dp, max = 480.dp)
                        .testTag("kahroba_victory_dialog"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF111827),
                    border = BorderStroke(1.8.dp, Color(0xFFFDE047))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "پایان مسابقه کهربا!",
                            color = Color(0xFFFEF3C7),
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF78350F),
                            border = BorderStroke(1.2.dp, Color(0xFFFDE047))
                        ) {
                            Text(
                                text = "قهرمان: $winnerName",
                                color = Color(0xFFFFFBEB),
                                fontWeight = FontWeight.Black,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 5.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rankedStandings.forEach { st ->
                                val p = state.playerState(st.playerId)
                                val isLocal = localPlayer?.playerId == st.playerId
                                val penalty = p?.reservedPenaltyPoints ?: 0
                                val rankMedal = when (st.rank) {
                                    1 -> "🥇"
                                    2 -> "🥈"
                                    3 -> "🥉"
                                    else -> "${st.rank}."
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("kahroba_victory_row_${st.playerId.value}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        st.rank == 1 -> Color(0x33F59E0B)
                                        isLocal -> Color(0x2810B981)
                                        else -> Color(0x18FFFFFF)
                                    },
                                    border = BorderStroke(
                                        width = if (isLocal || st.rank == 1) 1.dp else 0.6.dp,
                                        color = when {
                                            st.rank == 1 -> Color(0xAAFDE047)
                                            isLocal -> Color(0xAA34D399)
                                            else -> Color(0x28FFFFFF)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$rankMedal ${st.rank}. ${p?.displayName ?: st.playerId.value}",
                                                color = if (st.rank == 1) Color(0xFFFEF08A) else Color(0xFFF8FAFC),
                                                fontWeight = if (st.rank == 1 || isLocal) FontWeight.Black else FontWeight.SemiBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (penalty > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(Color(0x55B91C1C))
                                                        .border(0.8.dp, Color(0xFFFCA5A5), RoundedCornerShape(999.dp))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "\u2066-$penalty\u2069 رزرو",
                                                        color = Color(0xFFFECACA),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${st.totalScore} امتیاز • ${p?.purchasedCount ?: 0} کارت • ${p?.visitedNobles?.size ?: 0} اشراف",
                                                fontSize = 10.5.sp,
                                                color = Color(0xFFFDE68A),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BeveledGameButton(
                                text = "دست دوباره",
                                topColor = Color(0xFF10B981),
                                bottomLipColor = Color(0xFF047857),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("kahroba_victory_rematch_btn"),
                                onClick = onRematch
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.2.dp, Color(0xFF64748B)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onExit)
                                    .testTag("kahroba_victory_exit_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "خروج",
                                        color = Color(0xFFE2E8F0),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp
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

@Composable
private fun KahrobaLandscapeTopBar(
    state: KahrobaMatchState,
    isMyTurn: Boolean,
    isChooseNobleMode: Boolean,
    activePlayerName: String,
    hasPendingBar: Boolean,
    pendingTextFa: String,
    canConfirmPending: Boolean,
    showCancelOnly: Boolean,
    soundEffectsEnabled: Boolean,
    onConfirmPending: () -> Unit,
    onCancelPending: () -> Unit,
    onToggleSound: (() -> Unit)?,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExit: () -> Unit
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    val pulseAlphaState = if (animationsEnabled) {
        rememberInfiniteTransition(label = "turn_dot").animateFloat(
            initialValue = 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "turn_dot_alpha"
        )
    } else null
    val bgColor = if (hasPendingBar) Color(0xF0111827) else Color(0xC80B1220)
    val borderCol = if (hasPendingBar) Color(0xFFFDE047) else Color(0x55FBBF24)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(if (hasPendingBar) "kahroba_staged_tokens_bar" else "kahroba_top_bar"),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (hasPendingBar) 1.5.dp else 1.dp, borderCol)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (hasPendingBar) {
                    // Pending Action Confirmation Bar: Persian description + تایید + تغییر اقدام
                    Text(
                        text = pendingTextFa,
                        style = kahrobaTightTextStyle(
                            fontSize = 11.5.sp,
                            color = Color(0xFFFEF3C7),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Start,
                            lineHeightMultiplier = 1.15f
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 6.dp)
                    )
                    if (!showCancelOnly) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (canConfirmPending) Color(0xFF059669) else Color(0xFF475569),
                            border = BorderStroke(
                                1.dp,
                                if (canConfirmPending) Color(0xFF6EE7B7) else Color(0xFF64748B)
                            ),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(enabled = canConfirmPending, onClick = onConfirmPending)
                                .testTag("kahroba_confirm_tokens_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "تایید",
                                    style = kahrobaTightTextStyle(
                                        fontSize = 11.sp,
                                        color = if (canConfirmPending) Color.White else Color(0xFFCBD5E1),
                                        fontWeight = FontWeight.Black
                                    )
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF991B1B),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(onClick = onCancelPending)
                            .testTag("kahroba_cancel_tokens_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "تغییر اقدام",
                                style = kahrobaTightTextStyle(
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                    }
                } else {
                    // Idle / Bot Turn Live Bar
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("kahroba_exit_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "خروج",
                            tint = Color(0xFFFFFBEB),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    // Turn indicator pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isMyTurn) Color(0x3310B981) else Color(0x33F59E0B))
                            .border(
                                0.8.dp,
                                if (isMyTurn) Color(0xFF34D399) else Color(0xFFFBBF24),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .graphicsLayer { alpha = pulseAlphaState?.value ?: 1f }
                                .clip(CircleShape)
                                .background(if (isMyTurn) Color(0xFF34D399) else Color(0xFFFDE047))
                        )
                        Text(
                            text = when {
                                isChooseNobleMode -> "انتخاب اشراف‌زاده"
                                isMyTurn -> "نوبت شما"
                                else -> "نوبت $activePlayerName"
                            },
                            style = kahrobaTightTextStyle(
                                fontSize = 10.sp,
                                color = if (isMyTurn) Color(0xFF6EE7B7) else Color(0xFFFEF3C7),
                                fontWeight = FontWeight.Black
                            ),
                            maxLines = 1
                        )
                    }
                    // Live Persian bot / last action log
                    Text(
                        text = if (isChooseNobleMode) {
                            "یک اشراف‌زاده درخشان را لمس کنید (+3)"
                        } else if (state.isFinalRound && state.phase == KahrobaPhase.PLAYING) {
                            "دور آخر! ${state.lastActionEventFa}"
                        } else {
                            state.lastActionEventFa
                        },
                        style = kahrobaTightTextStyle(
                            fontSize = 10.sp,
                            color = if (state.isFinalRound) Color(0xFFFDE047) else Color(0xFFE2E8F0),
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Start,
                            lineHeightMultiplier = 1.15f
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // Mode / remaining center cards counter badge
                    val badgeLabel = when {
                        state.variant.isMarketExhaustion -> "باقی‌مانده: ${state.remainingCenterCardsCount}"
                        state.variant.usesCities -> "شهرها"
                        else -> "هدف: ${state.variant.targetPoints}"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.variant.isMarketExhaustion) Color(0x440D9488) else Color(0x33F59E0B),
                        border = BorderStroke(
                            0.8.dp,
                            if (state.variant.isMarketExhaustion) Color(0xFF5EEAD4) else Color(0x88FDE68A)
                        )
                    ) {
                        Text(
                            text = badgeLabel,
                            style = kahrobaTightTextStyle(
                                fontSize = 9.5.sp,
                                color = Color(0xFFFFFBEB),
                                fontWeight = FontWeight.Black
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (onToggleSound != null) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("kahroba_sound_btn")
                        ) {
                            Icon(
                                imageVector = if (soundEffectsEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "صدا",
                                tint = if (soundEffectsEnabled) Color(0xFFFDE68A) else Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("kahroba_guide_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "راهنما",
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenQuickSettings,
                        modifier = Modifier.testTag("kahroba_settings_btn")
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "تنظیمات",
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KahrobaCompactOpponentCard(
    player: KahrobaPlayerState,
    isActiveTurn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("kahroba_opponent_${player.playerId.value}"),
        shape = RoundedCornerShape(8.dp),
        color = if (isActiveTurn) Color(0xDD172554) else Color(0xC00F172A),
        border = BorderStroke(
            width = if (isActiveTurn) 1.7.dp else 0.9.dp,
            color = if (isActiveTurn) Color(0xFFFDE047) else Color(0x44CBD5E1)
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Colored active header strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isActiveTurn) Color(0xFFD97706) else Color(0xFF1E293B))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = player.displayName,
                        style = kahrobaTightTextStyle(
                            fontSize = 9.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Start
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // English prestige badge
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFDE047)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = player.prestigePoints.toString(),
                            style = kahrobaTightTextStyle(
                                fontSize = 9.5.sp,
                                color = Color(0xFF451A03),
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
                }
            }
            // Bonuses + 6 token circles (5 standard gems + 6th Gold token circle)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    KahrobaGem.STANDARD_GEMS.forEach { gem ->
                        KahrobaMiniBonusCard(
                            gem = gem,
                            bonusCount = player.bonusCount(gem),
                            tokenCount = player.tokenCount(gem),
                            compact = true
                        )
                    }
                    // 6th Gold wild token circle beside the 5 standard gems
                    val goldCount = player.tokenCount(KahrobaGem.GOLD)
                    val goldColors = kahrobaGemColors(KahrobaGem.GOLD)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 13.dp, height = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                style = kahrobaTightTextStyle(
                                    fontSize = 8.sp,
                                    color = Color(0xFFFDE047),
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (goldCount > 0) goldColors.primary else Color(0x331E293B))
                                .border(
                                    0.7.dp,
                                    if (goldCount > 0) Color(0xFFFEF08A) else Color.White.copy(alpha = 0.25f),
                                    CircleShape
                                )
                                .testTag("kahroba_opp_gold_${player.playerId.value}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = goldCount.toString(),
                                style = kahrobaTightTextStyle(
                                    fontSize = 7.5.sp,
                                    color = if (goldCount > 0) goldColors.badgeText else Color(0xFF94A3B8),
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${player.totalTokens}/10",
                        style = kahrobaTightTextStyle(
                            fontSize = 8.sp,
                            color = Color(0xFFCBD5E1),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (player.visitedNobles.isNotEmpty()) {
                            Text(
                                text = "★${player.noblePrestigePoints}",
                                style = kahrobaTightTextStyle(
                                    fontSize = 8.sp,
                                    color = Color(0xFFFDE68A),
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                        if (player.reservedCards.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0x33F59E0B))
                                    .border(0.6.dp, Color(0x88FDE047), RoundedCornerShape(3.dp))
                                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
                                    .testTag("kahroba_opp_reserved_${player.playerId.value}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "رزرو",
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(7.5.dp)
                                )
                                Text(
                                    text = player.reservedCards.size.toString(),
                                    style = kahrobaTightTextStyle(
                                        fontSize = 7.5.sp,
                                        color = Color(0xFFFEF08A),
                                        fontWeight = FontWeight.Black
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * میز فیزیکی بازیکن محلی (`میز خودت`):
 * - نوار بالایی فشرده (`25.dp`): سپر امتیاز انگلیسی، قرص `ژتون: X/10`، پشته ژتون طلا، نشان‌های اشراف‌زاده
 * - ۵ ستون مجزا (الماس، کبود، زمرد، سرخ، عقیق) با کارت‌های آبشاری مرتب‌شده بر اساس امتیاز + ژتون‌های سه‌بعدی چیده‌شده روی کارت‌ها
 * - ردیف پایینی (`56.dp`): تا ۳ کارت رزرو رو به بالا قابل انتخاب مستقیم برای خرید!
 */
@Composable
private fun KahrobaPhysicalPlayerMat(
    player: KahrobaPlayerState,
    isMyTurn: Boolean,
    isDiscardMode: Boolean,
    discardSelection: Map<KahrobaGem, Int>,
    selectedReservedCardId: Int?,
    isHotseatMultiPlayer: Boolean,
    revealedBlindCardIds: Set<Int>,
    onTapOwnedChipToDiscard: (KahrobaGem) -> Unit,
    onReservedCardTap: (KahrobaCard, Boolean) -> Unit,
    onInspectReservedLong: (KahrobaCard, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val goldOwned = player.tokenCount(KahrobaGem.GOLD)
    val goldReturn = discardSelection[KahrobaGem.GOLD] ?: 0
    val tokenBadgeColor = when {
        player.totalTokens > 10 -> Color(0xFFB91C1C)
        player.totalTokens >= 9 -> Color(0xFFD97706)
        else -> Color(0xFF1E293B)
    }

    Surface(
        modifier = modifier.testTag("kahroba_local_player_tray"),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xD81A1410), // Warm dark wood / felt mat
        border = BorderStroke(
            width = if (isMyTurn) 2.dp else 1.2.dp,
            color = if (isMyTurn) Color(0xFF34D399) else Color(0x88D97706)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 1) Compact Header Strip (~25.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // English Prestige Shield
                Row(
                    modifier = Modifier
                        .height(23.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))))
                        .border(1.dp, Color(0xFFFFFBEB), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFF451A03),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = player.prestigePoints.toString(),
                        style = kahrobaTightTextStyle(
                            fontSize = 13.sp,
                            color = Color(0xFF451A03),
                            fontWeight = FontWeight.Black
                        )
                    )
                }

                // Persian Mat Label + Token Count Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokenBadgeColor,
                    border = BorderStroke(
                        0.9.dp,
                        if (player.totalTokens > 10) Color(0xFFFCA5A5) else Color(0x66FDE68A)
                    )
                ) {
                    Text(
                        text = "ژتون: ${player.totalTokens}/10",
                        style = kahrobaTightTextStyle(
                            fontSize = 9.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                // Gold wild chip stack (tappable in DISCARD_TOKENS mode!)
                Row(
                    modifier = Modifier
                        .height(22.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (goldReturn > 0) Color(0x66DC2626) else Color(0x33F59E0B))
                        .border(
                            width = if (isDiscardMode && goldOwned > 0) 1.3.dp else 0.8.dp,
                            color = if (goldReturn > 0) Color(0xFFEF4444) else Color(0xCCFDE047),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(enabled = isDiscardMode && goldOwned > 0) {
                            onTapOwnedChipToDiscard(KahrobaGem.GOLD)
                        }
                        .padding(start = 2.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kh_chip_gold),
                        contentDescription = "طلا",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .alpha(if (goldOwned > 0) 1f else 0.42f)
                    )
                    Text(
                        text = if (goldReturn > 0) "$goldOwned (-$goldReturn)" else goldOwned.toString(),
                        style = kahrobaTightTextStyle(
                            fontSize = 10.sp,
                            color = Color(0xFFFEF08A),
                            fontWeight = FontWeight.Black
                        )
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Acquired Noble mini-portraits
                if (player.visitedNobles.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        player.visitedNobles.forEach { noble ->
                            Image(
                                painter = painterResource(id = kahrobaNobleDrawableRes(noble)),
                                contentDescription = noble.titleFa,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(21.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(1.dp, Color(0xFFFDE047), RoundedCornerShape(4.dp))
                            )
                        }
                    }
                } else {
                    Text(
                        text = "میز خودت",
                        style = kahrobaTightTextStyle(
                            fontSize = 9.5.sp,
                            color = Color(0xCCFDE68A),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // 2) 5 Separate Color Columns: Cascading Purchased Cards + Owned Chips RIGHT ON TOP!
            val cardsByColor = remember(player.purchasedCards) {
                player.purchasedCards.groupBy { it.bonusGem }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                KahrobaGem.STANDARD_GEMS.forEach { gem ->
                    KahrobaPlayerColorColumn(
                        gem = gem,
                        cards = cardsByColor[gem].orEmpty(),
                        tokenCount = player.tokenCount(gem),
                        stagedReturnCount = discardSelection[gem] ?: 0,
                        isDiscardMode = isDiscardMode,
                        onTapChipsToReturn = { onTapOwnedChipToDiscard(gem) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("kahroba_mat_col_${gem.wireCode}")
                    )
                }
            }

            // 3) Face-Up Reserved Cards Strip (clean compact portrait card aspect ratio!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until KahrobaConstants.MAX_RESERVED_CARDS) {
                    val entry = player.reservedCards.getOrNull(i)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(0.76f)
                    ) {
                        if (entry != null) {
                            val isHiddenHotseat = isHotseatMultiPlayer &&
                                entry.isBlindReserved &&
                                entry.card.id !in revealedBlindCardIds
                            if (isHiddenHotseat || entry.card.isRedacted) {
                                KahrobaDeckBackView(
                                    tier = entry.tier,
                                    remainingCount = null,
                                    labelOverride = if (isHiddenHotseat) "لمس" else "محرمانه",
                                    onClick = { onReservedCardTap(entry.card, entry.isBlindReserved) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                KahrobaDevelopmentCardView(
                                    card = entry.card,
                                    isAffordable = isMyTurn && player.canAffordReserved(entry.card),
                                    isSelected = selectedReservedCardId == entry.card.id,
                                    isCompact = true,
                                    onClick = { onReservedCardTap(entry.card, entry.isBlindReserved) },
                                    onLongClick = { onInspectReservedLong(entry.card, entry.isBlindReserved) },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("kahroba_reserved_slot_$i")
                                )
                            }
                        } else {
                            // Subtle dashed reserve placeholder
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x1E0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(1.dp)) {
                                    drawRoundRect(
                                        color = Color(0x44FDE68A),
                                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                        style = Stroke(
                                            width = 0.9.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                                        )
                                    )
                                }
                                if (i == 0 && player.reservedCards.isEmpty()) {
                                    Text(
                                        text = "0/3",
                                        style = kahrobaTightTextStyle(
                                            fontSize = 8.5.sp,
                                            color = Color(0x88FDE68A),
                                            fontWeight = FontWeight.Bold
                                        )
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
