package com.example.ui.kahroba

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.kahroba.KahrobaCard
import com.example.game.kahroba.KahrobaCity
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaDeckCatalog
import com.example.game.kahroba.KahrobaEventKind
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaMatchState
import com.example.game.kahroba.KahrobaNoble
import com.example.game.kahroba.KahrobaPhase
import com.example.game.kahroba.KahrobaPlayerState
import com.example.game.kahroba.KahrobaRulesEngine
import com.example.game.kahroba.KahrobaSubPhase
import com.example.governance.PlayerId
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

private sealed interface KahrobaSelectedCard {
    data class BoardCard(val tier: Int, val slot: Int, val card: KahrobaCard) : KahrobaSelectedCard
    data class ReservedCard(val card: KahrobaCard, val isBlind: Boolean) : KahrobaSelectedCard
}

/**
 * صفحه اصلی و غیرقابل اسکرول بازی #۲۴: «کهربا» (Kahroba / Splendor).
 *
 * - بدون اسکرول (`statusBarsPadding()` + `navigationBarsPadding()`) روی میز مخمل سلطنتی.
 * - نمایش دقیق:
 *   ۱) نوار بالا + پنل حریفان (امتیاز، تخفیف‌ها، ژتون `/۱۰` و تعداد رزروها)
 *   ۲) نوار کاشی‌های مربعی اشراف‌زادگان (یا شهرهای کهربا) با هاله طلایی در ۱ کارتی
 *   ۳) بازار مرکزی ۳×۵ (سطح ۳ → ۲ → ۱) با دسته کارت سمت راست/چپ قابل رزرو کور
 *   ۴) بانک ژتون‌های پوکری سه‌بعدی با انتخاب ۳ متفاوت یا ۲ هم‌رنگ (`>= ۴`)
 *   ۵) سینی بازیکن محلی با نشان پرستیژ، ۵ کارت تخفیف دائمی، ژتون‌ها و کشوی رزروها
 */
@Composable
fun KahrobaGameplayScreen(
    state: KahrobaMatchState,
    viewerPlayerId: PlayerId?,
    isHotseatMultiPlayer: Boolean = false,
    soundEffectsEnabled: Boolean = true,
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

    // Staged token selection for normal turn
    var stagedGems by remember(state.sequenceNumber, state.activePlayerId) {
        mutableStateOf<Map<KahrobaGem, Int>>(emptyMap())
    }
    var inspectedCard by remember { mutableStateOf<KahrobaSelectedCard?>(null) }
    var reserveDeckConfirmTier by remember { mutableStateOf<Int?>(null) }
    var showReservesDrawer by remember { mutableStateOf(false) }
    var inspectedOpponentId by remember { mutableStateOf<PlayerId?>(null) }
    var inspectedNoble by remember { mutableStateOf<KahrobaNoble?>(null) }
    var inspectedCity by remember { mutableStateOf<KahrobaCity?>(null) }
    var revealedBlindCardIds by remember(state.activePlayerId) { mutableStateOf<Set<Int>>(emptySet()) }

    // Discard excess tokens modal state
    val discardSelection = remember(state.sequenceNumber, state.subPhase) {
        mutableStateMapOf<KahrobaGem, Int>()
    }

    // Animation & SFX triggers
    var lastHandledSeq by remember { mutableStateOf(-1L) }
    var flyingGems by remember { mutableStateOf<List<KahrobaGem>>(emptyList()) }
    var flyingIsGain by remember { mutableStateOf(true) }
    var nobleBannerText by remember { mutableStateOf<String?>(null) }
    var burstTrigger by remember { mutableStateOf<Long?>(null) }
    var popupText by remember { mutableStateOf("") }
    var popupTrigger by remember { mutableStateOf<Long?>(null) }
    var hasPlayedVictory by remember { mutableStateOf(false) }
    val flyProgress = remember { Animatable(1f) }

    LaunchedEffect(state.lastEvent.sequence, state.phase) {
        val ev = state.lastEvent
        if (ev.sequence > lastHandledSeq && ev.sequence > 0L) {
            lastHandledSeq = ev.sequence
            when (ev.kind) {
                KahrobaEventKind.TOKENS_TAKEN -> {
                    GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)
                    val gems = ev.gemsDelta.entries.flatMap { (g, c) -> List(c.coerceAtLeast(0)) { g } }
                    if (gems.isNotEmpty() && !GamePacingConfig.instantForTests) {
                        flyingGems = gems
                        flyingIsGain = true
                        flyProgress.snapTo(0f)
                        flyProgress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                    }
                }
                KahrobaEventKind.CARD_RESERVED -> {
                    GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, soundEffectsEnabled)
                    if (ev.gemsDelta.isNotEmpty()) {
                        GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)
                    }
                }
                KahrobaEventKind.CARD_PURCHASED -> {
                    GameSfxSynthesizer.play(GameSfxCue.CARD_PURCHASE_CHIME, soundEffectsEnabled)
                    if (ev.pointsGained > 0) {
                        popupText = "+${PersianDigits.format(ev.pointsGained)} امتیاز"
                        popupTrigger = ev.sequence
                    }
                    val spent = ev.gemsDelta.entries.flatMap { (g, c) -> List((-c).coerceAtLeast(0)) { g } }
                    if (spent.isNotEmpty() && !GamePacingConfig.instantForTests) {
                        flyingGems = spent
                        flyingIsGain = false
                        flyProgress.snapTo(0f)
                        flyProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                    }
                }
                KahrobaEventKind.NOBLE_VISITED -> {
                    GameSfxSynthesizer.play(GameSfxCue.NOBLE_VISIT_FANFARE, soundEffectsEnabled)
                    nobleBannerText = "اشراف‌زاده آمد! +۳"
                    burstTrigger = ev.sequence
                    popupText = "+۳ اشراف‌زاده"
                    popupTrigger = ev.sequence
                    delay(2000L)
                    nobleBannerText = null
                }
                KahrobaEventKind.CITY_CLAIMED -> {
                    GameSfxSynthesizer.play(GameSfxCue.NOBLE_VISIT_FANFARE, soundEffectsEnabled)
                    nobleBannerText = "شهر باستانی فتح شد!"
                    burstTrigger = ev.sequence
                    delay(2200L)
                    nobleBannerText = null
                }
                else -> Unit
            }
        }
        if (state.phase == KahrobaPhase.MATCH_FINISHED && !hasPlayedVictory) {
            hasPlayedVictory = true
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE, soundEffectsEnabled)
        }
    }

    val availableColorCount = state.availableNonGoldGems().size
    val requiredDiffCount = minOf(3, availableColorCount)
    val stagedTotal = stagedGems.values.sum()
    val stagedIsDouble = stagedGems.size == 1 && stagedGems.values.first() == 2
    val stagedIsDiffValid = !stagedIsDouble &&
        stagedGems.values.all { it == 1 } &&
        stagedGems.size == requiredDiffCount &&
        requiredDiffCount > 0
    val canConfirmTokens = isMyTurn &&
        state.subPhase == KahrobaSubPhase.NORMAL_TURN &&
        (stagedIsDouble || stagedIsDiffValid)

    fun onBankGemTap(gem: KahrobaGem) {
        if (!isMyTurn || state.subPhase != KahrobaSubPhase.NORMAL_TURN) return
        if (gem == KahrobaGem.GOLD) return
        val bankQty = state.bankCount(gem)
        if (bankQty <= 0) return
        GameSfxSynthesizer.play(GameSfxCue.GEM_CHIP_CLINK, soundEffectsEnabled)

        val current = stagedGems.toMutableMap()
        val existing = current[gem] ?: 0
        if (existing == 1 && current.size == 1 && bankQty >= KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK) {
            // Double-tap / re-tap single selected gem with >= 4 in bank -> Take 2 Same!
            current[gem] = 2
        } else if (existing >= 1) {
            current.remove(gem)
        } else {
            if (stagedIsDouble) {
                current.clear()
            }
            if (current.size < 3) {
                current[gem] = 1
            }
        }
        stagedGems = current
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF14181D))
    ) {
        // Authentic carved dark stone tabletop texture with soft atmospheric vignette
        Image(
            painter = painterResource(id = R.drawable.bg_table_stone),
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
                            0.65f to Color.Black.copy(alpha = 0.28f),
                            1.0f to Color.Black.copy(alpha = 0.62f)
                        )
                    )
                )
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("kahroba_gameplay_screen")
        ) {
            val isShortViewport = maxHeight < 560.dp
            val mainColumnModifier = if (isShortViewport) {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            }
            Column(
                modifier = mainColumnModifier,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // 1) Compact Top Bar
                KahrobaTopBar(
                    state = state,
                    isMyTurn = isMyTurn,
                    activePlayerName = activePlayer?.displayName ?: "—",
                    onOpenGuide = onOpenGuide,
                    onOpenQuickSettings = onOpenQuickSettings,
                    onExit = onExit
                )

                // Final Round Alert Ribbon
                if (state.isFinalRound && state.phase == KahrobaPhase.PLAYING) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kahroba_final_round_banner"),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFB91C1C),
                        border = BorderStroke(1.dp, Color(0xFFFDE047))
                    ) {
                        Text(
                            text = "دور آخر! فرصت جبران برای بقیه تا پایان دور",
                            color = Color(0xFFFFFBEB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }

                // 2) Opponent Plate Row (weighted to always fit up to 3 opponents with zero edge clipping)
                if (opponents.isNotEmpty()) {
                    Row(
                        modifier = if (opponents.size <= 3) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        },
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        opponents.forEach { opp ->
                            KahrobaOpponentPlate(
                                player = opp,
                                isActiveTurn = state.activePlayerId == opp.playerId,
                                onClick = { inspectedOpponentId = opp.playerId },
                                modifier = if (opponents.size <= 3) Modifier.weight(1f) else Modifier
                            )
                        }
                    }
                }

                // 3) Nobles / Cities Showcase Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val myBonuses = localPlayer?.cardBonuses.orEmpty()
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
                            KahrobaNobleTileView(
                                noble = noble,
                                playerBonuses = myBonuses,
                                isHighlighted = noble.id in state.eligibleNobleIds,
                                onClick = { inspectedNoble = noble },
                                modifier = Modifier.size(62.dp)
                            )
                        }
                    }
                }

                // 4) 3×5 Center Gem Market (Tier 3 -> Tier 2 -> Tier 1)
                Column(
                    modifier = if (isShortViewport) {
                        Modifier
                            .fillMaxWidth()
                            .height(390.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    },
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (tier in 3 downTo 1) {
                        val rowCards = state.boardByTier[tier].orEmpty()
                        val remaining = state.deckCount(tier)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Deck Back (tap to blind-reserve)
                            KahrobaDeckBackView(
                                tier = tier,
                                remainingCount = remaining,
                                onClick = if (
                                    isMyTurn &&
                                    state.subPhase == KahrobaSubPhase.NORMAL_TURN &&
                                    remaining > 0 &&
                                    localPlayer.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS
                                ) {
                                    { reserveDeckConfirmTier = tier }
                                } else null,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .fillMaxHeight()
                                    .testTag("kahroba_deck_tier_$tier")
                            )

                            // 4 face-up cards
                            for (slot in 0 until KahrobaConstants.BOARD_SLOTS_PER_TIER) {
                                val card = rowCards.getOrNull(slot)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    if (card != null) {
                                        val affordable = isMyTurn &&
                                            localPlayer.canAfford(card)
                                        Card3DFlip(
                                            isFaceUp = true,
                                            flipDurationMs = if (GamePacingConfig.instantForTests) 0 else 360,
                                            frontContent = {
                                                KahrobaDevelopmentCardView(
                                                    card = card,
                                                    isAffordable = affordable,
                                                    isCompact = true,
                                                    onClick = {
                                                        inspectedCard = KahrobaSelectedCard.BoardCard(tier, slot, card)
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
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5) Inline Token Confirmation Pill (visible when gems are staged)
                AnimatedVisibility(visible = stagedTotal > 0 && isMyTurn) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kahroba_staged_tokens_bar"),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xE80F172A),
                        border = BorderStroke(1.2.dp, Color(0xFFFBBF24))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val hintText = when {
                                stagedIsDouble -> "۲ ${stagedGems.keys.first().shortTitleFa}"
                                stagedIsDiffValid -> stagedGems.keys.joinToString(" + ") { it.shortTitleFa }
                                else -> "انتخاب کنید (${PersianDigits.format(stagedTotal)}/${PersianDigits.format(requiredDiffCount)})"
                            }
                            Text(
                                text = hintText,
                                style = kahrobaTightTextStyle(
                                    fontSize = 12.sp,
                                    color = Color(0xFFFEF3C7),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Start,
                                    lineHeightMultiplier = 1.25f
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = Color(0xFF334155),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { stagedGems = emptyMap() }
                                    .testTag("kahroba_cancel_tokens_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "لغو",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (canConfirmTokens) Color(0xFF10B981) else Color(0xFF475569),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (canConfirmTokens) Color(0xFF6EE7B7) else Color(0xFF64748B)
                                ),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = canConfirmTokens) {
                                        if (stagedIsDouble) {
                                            onTakeTwoSameGem(stagedGems.keys.first())
                                        } else if (stagedIsDiffValid) {
                                            onTakeDifferentGems(stagedGems.keys)
                                        }
                                        stagedGems = emptyMap()
                                    }
                                    .testTag("kahroba_confirm_tokens_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (canConfirmTokens) Color.White else Color(0xFFCBD5E1),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "برداشت",
                                        style = kahrobaTightTextStyle(
                                            fontSize = 12.5.sp,
                                            color = if (canConfirmTokens) Color.White else Color(0xFFCBD5E1),
                                            fontWeight = FontWeight.Black
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 6) 3D Token Bank Strip (6 stacked poker-chip piles)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x660B1220),
                    border = BorderStroke(1.dp, Color(0x44FBBF24))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KahrobaGem.ALL_GEMS.forEach { gem ->
                            val qty = state.bankCount(gem)
                            val canDouble = !gem.isWild && qty >= KahrobaConstants.MIN_BANK_FOR_DOUBLE_PICK
                            KahrobaTokenStack3D(
                                gem = gem,
                                count = qty,
                                stagedCount = stagedGems[gem] ?: 0,
                                isDoubleEligible = canDouble,
                                enabled = isMyTurn && !gem.isWild && state.subPhase == KahrobaSubPhase.NORMAL_TURN,
                                onClick = { onBankGemTap(gem) },
                                chipSize = 40.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kahroba_bank_${gem.wireCode}")
                            )
                        }
                    }
                }

                // 7) Local Player Tray
                if (localPlayer != null) {
                    KahrobaLocalPlayerTray(
                        player = localPlayer,
                        targetPoints = if (state.variant.usesCities) 15 else state.variant.targetPoints,
                        usesCities = state.variant.usesCities,
                        isMyTurn = isMyTurn,
                        onOpenReserves = { showReservesDrawer = true }
                    )
                }
            }

            // 3D Parabolic Flying Chip Overlay
            if (flyProgress.value < 0.99f && flyingGems.isNotEmpty()) {
                val t = flyProgress.value
                val startY = if (flyingIsGain) 520f else 820f
                val endY = if (flyingIsGain) 820f else 520f
                flyingGems.forEachIndexed { idx, gem ->
                    val xOffset = (idx - flyingGems.size / 2f) * 34f
                    val arcY = startY + (endY - startY) * t - sin(Math.PI * t).toFloat() * 140f
                    KahrobaTokenChip3D(
                        gem = gem,
                        size = 34.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset { IntOffset(xOffset.roundToInt(), arcY.roundToInt()) }
                            .graphicsLayer {
                                alpha = (1f - t * 0.25f).coerceIn(0f, 1f)
                                rotationZ = t * 360f
                            }
                    )
                }
            }

            // Golden Noble Visit Banner + Starburst + Floating Score Delta
            ImpactBurstEffect(
                trigger = burstTrigger,
                style = ImpactBurstStyle.STARBURST,
                size = 140.dp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp)
            )
            AnimatedVisibility(
                visible = nobleBannerText != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFB45309),
                    border = BorderStroke(2.dp, Color(0xFFFEF08A)),
                    shadowElevation = 10.dp
                ) {
                    Text(
                        text = nobleBannerText.orEmpty(),
                        color = Color(0xFFFFFBEB),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
            FloatingDeltaPopup(
                text = popupText,
                trigger = popupTrigger,
                positive = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp)
            )

            // Victory Confetti
            ConfettiCannonOverlay(active = state.phase == KahrobaPhase.MATCH_FINISHED)
        }
    }

    // --- Modals & Sheets ---

    // A) Enlarged 3D Card Inspection & Action Sheet
    val sel = inspectedCard
    if (sel != null && localPlayer != null) {
        val card = when (sel) {
            is KahrobaSelectedCard.BoardCard -> sel.card
            is KahrobaSelectedCard.ReservedCard -> sel.card
        }
        val payment = KahrobaRulesEngine.computePayment(localPlayer, card)
        val canBuy = isMyTurn &&
            state.subPhase == KahrobaSubPhase.NORMAL_TURN &&
            !card.isRedacted &&
            payment.canAfford
        val canReserve = sel is KahrobaSelectedCard.BoardCard &&
            isMyTurn &&
            state.subPhase == KahrobaSubPhase.NORMAL_TURN &&
            localPlayer.reservedCards.size < KahrobaConstants.MAX_RESERVED_CARDS

        AlertDialog(
            onDismissRequest = { inspectedCard = null },
            title = {
                Text(
                    text = "کارت سطح ${PersianDigits.format(card.tier)} — ${card.bonusGem.titleFa}",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KahrobaDevelopmentCardView(
                        card = card,
                        isAffordable = payment.canAfford,
                        isCompact = false,
                        modifier = Modifier.size(width = 148.dp, height = 200.dp)
                    )
                    // Payment breakdown summary
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "محاسبه پرداخت با تخفیف‌های دائمی:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val netText = if (payment.netCostAfterBonuses.isEmpty()) {
                                "رایگان! (تمام هزینه با تخفیف دائمی پوشش داده شد)"
                            } else {
                                payment.netCostAfterBonuses.entries.joinToString(" • ") { (g, q) ->
                                    "${PersianDigits.format(q)} ${g.shortTitleFa}"
                                }
                            }
                            Text(text = netText, style = MaterialTheme.typography.bodySmall)
                            if (payment.goldPaid > 0) {
                                val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                                Text(
                                    text = "کمک خودکار طلا/کهربا: ${PersianDigits.format(payment.goldPaid)} عدد",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkSurface) Color(0xFFFCD34D) else Color(0xFFB45309)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sel is KahrobaSelectedCard.BoardCard) {
                            BeveledGameButton(
                                text = if (state.bankCount(KahrobaGem.GOLD) > 0) "رزرو + ۱ طلا" else "رزرو کارت",
                                enabled = canReserve,
                                icon = Icons.Filled.Bookmark,
                                topColor = Color(0xFFF59E0B),
                                bottomLipColor = Color(0xFFB45309),
                                contentColor = Color(0xFF451A03),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kahroba_reserve_card_btn"),
                                onClick = {
                                    onReserveBoardCard(sel.tier, sel.slot)
                                    inspectedCard = null
                                }
                            )
                        }
                        BeveledGameButton(
                            text = "خرید کارت",
                            enabled = canBuy,
                            icon = Icons.Filled.ShoppingBag,
                            topColor = Color(0xFF10B981),
                            bottomLipColor = Color(0xFF047857),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kahroba_buy_card_btn"),
                            onClick = {
                                when (sel) {
                                    is KahrobaSelectedCard.BoardCard -> onPurchaseBoardCard(sel.tier, sel.slot)
                                    is KahrobaSelectedCard.ReservedCard -> onPurchaseReservedCard(sel.card.id)
                                }
                                inspectedCard = null
                                showReservesDrawer = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedCard = null }) {
                    Text("بستن")
                }
            }
        )
    }

    // B) Blind Reserve Deck Confirmation
    val deckTier = reserveDeckConfirmTier
    if (deckTier != null) {
        val hasGold = state.bankCount(KahrobaGem.GOLD) > 0
        AlertDialog(
            onDismissRequest = { reserveDeckConfirmTier = null },
            title = { Text("رزرو مخفیانه از دسته سطح ${PersianDigits.format(deckTier)}", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    if (hasGold) {
                        "بالاترین کارت دسته سطح ${PersianDigits.format(deckTier)} محرمانه برای شما رزرو می‌شود و ۱ ژتون طلا/کهربا می‌گیرید. رقبا فقط پشت کارت را می‌بینند!"
                    } else {
                        "بالاترین کارت دسته سطح ${PersianDigits.format(deckTier)} محرمانه رزرو می‌شود (ژتون طلا در بانک باقی نمانده است)."
                    }
                )
            },
            confirmButton = {
                BeveledGameButton(
                    text = if (hasGold) "رزرو کور + ۱ طلا" else "رزرو کور",
                    topColor = Color(0xFFF59E0B),
                    bottomLipColor = Color(0xFFB45309),
                    contentColor = Color(0xFF451A03),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("kahroba_confirm_blind_reserve_btn"),
                    onClick = {
                        onReserveDeckTop(deckTier)
                        reserveDeckConfirmTier = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { reserveDeckConfirmTier = null }) {
                    Text("انصراف")
                }
            }
        )
    }

    // C) Local Player Reserves Drawer (blind cards tap-to-reveal in hotseat!)
    if (showReservesDrawer && localPlayer != null) {
        AlertDialog(
            onDismissRequest = { showReservesDrawer = false },
            title = {
                Text(
                    text = "کارت‌های رزروشده (${PersianDigits.format(localPlayer.reservedCards.size)}/۳)",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                if (localPlayer.reservedCards.isEmpty()) {
                    Text("هنوز کارتی رزرو نکرده‌اید.")
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        localPlayer.reservedCards.forEach { entry ->
                            val isHiddenHotseat = isHotseatMultiPlayer &&
                                entry.isBlindReserved &&
                                entry.card.id !in revealedBlindCardIds
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Card3DFlip(
                                    isFaceUp = !isHiddenHotseat && !entry.card.isRedacted,
                                    frontContent = {
                                        KahrobaDevelopmentCardView(
                                            card = entry.card,
                                            isAffordable = isMyTurn && localPlayer.canAfford(entry.card),
                                            isCompact = false,
                                            onClick = {
                                                inspectedCard = KahrobaSelectedCard.ReservedCard(entry.card, entry.isBlindReserved)
                                            },
                                            modifier = Modifier.size(width = 96.dp, height = 132.dp)
                                        )
                                    },
                                    backContent = {
                                        KahrobaDeckBackView(
                                            tier = entry.tier,
                                            remainingCount = null,
                                            labelOverride = if (isHiddenHotseat) "لمس برای نمایش" else "محرمانه",
                                            onClick = if (isHiddenHotseat) {
                                                { revealedBlindCardIds = revealedBlindCardIds + entry.card.id }
                                            } else null,
                                            modifier = Modifier.size(width = 96.dp, height = 132.dp)
                                        )
                                    },
                                    modifier = Modifier.size(width = 96.dp, height = 132.dp)
                                )
                                Text(
                                    text = if (entry.isBlindReserved) "رزرو کور" else "رزرو علنی",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (entry.isBlindReserved) Color(0xFFB45309) else Color(0xFF047857)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReservesDrawer = false }) {
                    Text("بستن")
                }
            }
        )
    }

    // D) Opponent Inspector Sheet (Strictly redacts blind-reserved cards!)
    val oppToInspect = inspectedOpponentId?.let { state.playerState(it) }
    if (oppToInspect != null) {
        AlertDialog(
            onDismissRequest = { inspectedOpponentId = null },
            title = {
                Text(
                    text = "${oppToInspect.displayName} — ${PersianDigits.format(oppToInspect.prestigePoints)} امتیاز",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "کارت‌های خریداری‌شده: ${PersianDigits.format(oppToInspect.purchasedCount)}  |  ژتون‌ها: ${PersianDigits.format(oppToInspect.totalTokens)}/۱۰",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            text = "رزروها (${PersianDigits.format(oppToInspect.reservedCards.size)}/۳):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            oppToInspect.reservedCards.forEach { entry ->
                                if (entry.card.isRedacted || entry.isBlindReserved && oppToInspect.playerId != viewerPlayerId && state.phase != KahrobaPhase.MATCH_FINISHED) {
                                    KahrobaDeckBackView(
                                        tier = entry.tier,
                                        remainingCount = null,
                                        labelOverride = "محرمانه",
                                        modifier = Modifier.size(width = 74.dp, height = 102.dp)
                                    )
                                } else {
                                    KahrobaDevelopmentCardView(
                                        card = entry.card,
                                        isCompact = true,
                                        modifier = Modifier.size(width = 74.dp, height = 102.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedOpponentId = null }) { Text("بستن") }
            }
        )
    }

    // E) Mandatory Discard Excess Tokens Modal (DISCARD_TOKENS)
    if (isMyTurn && state.subPhase == KahrobaSubPhase.DISCARD_TOKENS) {
        val excess = state.excessTokensToDiscard(localPlayer)
        val pickedCount = discardSelection.values.sum()
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "بازگشت ژتون اضافی (سقف ۱۰)",
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF991B1B)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "شما ${PersianDigits.format(localPlayer.totalTokens)} ژتون دارید. باید دقیقاً ${PersianDigits.format(excess)} ژتون برگردانید (${PersianDigits.format(pickedCount)}/${PersianDigits.format(excess)}).",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        KahrobaGem.ALL_GEMS.forEach { gem ->
                            val owned = localPlayer.tokenCount(gem)
                            if (owned <= 0) return@forEach
                            val selQty = discardSelection[gem] ?: 0
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selQty > 0) Color(0x33DC2626) else Color.Transparent)
                                    .clickable {
                                        if (selQty < owned && pickedCount < excess) {
                                            discardSelection[gem] = selQty + 1
                                        } else if (selQty > 0) {
                                            discardSelection[gem] = 0
                                        }
                                    }
                                    .padding(4.dp)
                            ) {
                                KahrobaTokenChip3D(gem = gem, size = 38.dp)
                                Text(
                                    text = "${PersianDigits.format(selQty)}/${PersianDigits.format(owned)}",
                                    style = kahrobaTightTextStyle(
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BeveledGameButton(
                    text = "بازگشت به بانک",
                    enabled = pickedCount == excess,
                    topColor = Color(0xFFDC2626),
                    bottomLipColor = Color(0xFF7F1D1D),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("kahroba_confirm_discard_btn"),
                    onClick = {
                        onDiscardTokens(discardSelection.filterValues { it > 0 }.toMap())
                        discardSelection.clear()
                    }
                )
            }
        )
    }

    // F) Choose 1 Noble Modal (CHOOSE_NOBLE when 2+ qualify simultaneously)
    if (isMyTurn && state.subPhase == KahrobaSubPhase.CHOOSE_NOBLE) {
        val eligibleNobles = state.eligibleNobleIds.mapNotNull { KahrobaDeckCatalog.noblesById[it] }
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "انتخاب اشراف‌زاده مهمان (+۳ امتیاز)",
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF78350F)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("در این نوبت فقط می‌توانید ۱ اشراف‌زاده را بپذیرید:")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        eligibleNobles.forEach { noble ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                KahrobaNobleTileView(
                                    noble = noble,
                                    playerBonuses = localPlayer.cardBonuses,
                                    isHighlighted = true,
                                    onClick = { onSelectNoble(noble.id) },
                                    modifier = Modifier
                                        .size(74.dp)
                                        .testTag("kahroba_choose_noble_${noble.id}")
                                )
                                Text(noble.titleFa, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // G) Noble / City Info Sheet
    inspectedNoble?.let { noble ->
        AlertDialog(
            onDismissRequest = { inspectedNoble = null },
            title = { Text("${noble.titleFa} (+۳ امتیاز)", fontWeight = FontWeight.Black) },
            text = {
                val reqText = noble.requiredBonuses.entries.joinToString(" • ") { (g, c) ->
                    "${PersianDigits.format(c)} کارت ${g.titleFa}"
                }
                Text("نیاز دائمی (بدون ژتون): $reqText")
            },
            confirmButton = { TextButton(onClick = { inspectedNoble = null }) { Text("بستن") } }
        )
    }
    inspectedCity?.let { city ->
        AlertDialog(
            onDismissRequest = { inspectedCity = null },
            title = { Text("شهر ${city.titleFa} — ${city.subtitleFa}", fontWeight = FontWeight.Black) },
            text = {
                val reqText = city.requiredBonuses.entries.joinToString(" • ") { (g, c) ->
                    "${PersianDigits.format(c)} کارت ${g.titleFa}"
                }
                Text("امتیاز لازم: ${PersianDigits.format(city.requiredPrestige)} • ترکیب کارت: $reqText")
            },
            confirmButton = { TextButton(onClick = { inspectedCity = null }) { Text("بستن") } }
        )
    }

    // H) Victory Podium Dialog
    if (state.phase == KahrobaPhase.MATCH_FINISHED) {
        val winnerId = state.winnerPlayerId
        val winnerName = winnerId?.let { state.playerState(it)?.displayName } ?: "برنده"
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "پایان مسابقه کهربا!",
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(1.5.dp, Color(0xFFD97706))
                    ) {
                        Text(
                            text = "قهرمان: $winnerName",
                            color = Color(0xFF78350F),
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    state.standings.forEach { st ->
                        val p = state.playerState(st.playerId)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${PersianDigits.format(st.rank)}. ${p?.displayName ?: st.playerId.value}",
                                fontWeight = if (st.rank == 1) FontWeight.Black else FontWeight.Medium
                            )
                            Text(
                                text = "${PersianDigits.format(st.totalScore)} امتیاز • ${PersianDigits.format(p?.purchasedCount ?: 0)} کارت",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                BeveledGameButton(
                    text = "دست دوباره",
                    topColor = Color(0xFF10B981),
                    bottomLipColor = Color(0xFF047857),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    onClick = onRematch
                )
            },
            dismissButton = {
                TextButton(onClick = onExit) { Text("خروج") }
            }
        )
    }
}

@Composable
private fun KahrobaTopBar(
    state: KahrobaMatchState,
    isMyTurn: Boolean,
    activePlayerName: String,
    onOpenGuide: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0x880B1220),
        border = BorderStroke(1.dp, Color(0x44FBBF24))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "خروج", tint = Color(0xFFFFFBEB))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "کهربا",
                        style = kahrobaTightTextStyle(
                            fontSize = 15.sp,
                            color = Color(0xFFFEF08A),
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Start,
                            lineHeightMultiplier = 1.2f
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x33F59E0B),
                        border = BorderStroke(0.8.dp, Color(0x88FDE68A))
                    ) {
                        Text(
                            text = state.variant.titleFa,
                            style = kahrobaTightTextStyle(
                                fontSize = 10.sp,
                                color = Color(0xFFFEF3C7),
                                fontWeight = FontWeight.Bold,
                                lineHeightMultiplier = 1.25f
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = if (isMyTurn) "نوبت شماست!" else "نوبت $activePlayerName",
                    style = kahrobaTightTextStyle(
                        fontSize = 11.sp,
                        color = if (isMyTurn) Color(0xFF6EE7B7) else Color(0xFFCBD5E1),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start,
                        lineHeightMultiplier = 1.2f
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpenGuide, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "راهنما", tint = Color(0xFFFDE68A))
            }
            IconButton(onClick = onOpenQuickSettings, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = Color(0xFFE2E8F0))
            }
        }
    }
}

@Composable
private fun KahrobaOpponentPlate(
    player: KahrobaPlayerState,
    isActiveTurn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("kahroba_opponent_${player.playerId.value}"),
        shape = RoundedCornerShape(10.dp),
        color = if (isActiveTurn) Color(0xCC1E3A8A) else Color(0x880F172A),
        border = BorderStroke(
            width = if (isActiveTurn) 1.8.dp else 1.dp,
            color = if (isActiveTurn) Color(0xFFFDE047) else Color(0x44CBD5E1)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = player.displayName,
                    style = kahrobaTightTextStyle(
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start,
                        lineHeightMultiplier = 1.2f
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.format(player.prestigePoints),
                        style = kahrobaTightTextStyle(
                            fontSize = 10.5.sp,
                            color = Color(0xFF451A03),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
                Text(
                    text = "${PersianDigits.format(player.totalTokens)}/۱۰",
                    style = kahrobaTightTextStyle(
                        fontSize = 9.sp,
                        color = Color(0xFFE2E8F0),
                        fontWeight = FontWeight.Bold
                    )
                )
                if (player.reservedCards.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = PersianDigits.format(player.reservedCards.size),
                            style = kahrobaTightTextStyle(
                                fontSize = 9.sp,
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                KahrobaGem.STANDARD_GEMS.forEach { gem ->
                    KahrobaMiniBonusCard(
                        gem = gem,
                        bonusCount = player.bonusCount(gem),
                        tokenCount = player.tokenCount(gem),
                        compact = true
                    )
                }
            }
        }
    }
}

@Composable
private fun KahrobaLocalPlayerTray(
    player: KahrobaPlayerState,
    targetPoints: Int,
    usesCities: Boolean,
    isMyTurn: Boolean,
    onOpenReserves: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kahroba_local_player_tray"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xBB0B1220),
        border = BorderStroke(
            width = if (isMyTurn) 2.dp else 1.2.dp,
            color = if (isMyTurn) Color(0xFF34D399) else Color(0x66FBBF24)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Prestige Crest
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))))
                    .border(1.5.dp, Color(0xFFFFFBEB), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = PersianDigits.format(player.prestigePoints),
                        style = kahrobaTightTextStyle(
                            fontSize = 20.sp,
                            color = Color(0xFF451A03),
                            fontWeight = FontWeight.Black
                        )
                    )
                    Text(
                        text = if (usesCities) "شهر" else "/${PersianDigits.format(targetPoints)}",
                        style = kahrobaTightTextStyle(
                            fontSize = 10.sp,
                            color = Color(0xFF78350F),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Permanent bonuses + owned tokens
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${player.displayName}  |  ژتون ${PersianDigits.format(player.totalTokens)}/۱۰",
                        style = kahrobaTightTextStyle(
                            fontSize = 11.sp,
                            color = if (player.totalTokens > 10) Color(0xFFF87171) else Color(0xFFFFFBEB),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Start,
                            lineHeightMultiplier = 1.2f
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (player.tokenCount(KahrobaGem.GOLD) > 0) {
                        Text(
                            text = "طلا: ${PersianDigits.format(player.tokenCount(KahrobaGem.GOLD))}",
                            style = kahrobaTightTextStyle(
                                fontSize = 10.5.sp,
                                color = Color(0xFFFDE047),
                                fontWeight = FontWeight.Black,
                                lineHeightMultiplier = 1.2f
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KahrobaGem.STANDARD_GEMS.forEach { gem ->
                        KahrobaMiniBonusCard(
                            gem = gem,
                            bonusCount = player.bonusCount(gem),
                            tokenCount = player.tokenCount(gem),
                            compact = false
                        )
                    }
                }
            }

            // Reserves Drawer Button
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenReserves)
                    .testTag("kahroba_open_reserves_btn"),
                shape = RoundedCornerShape(10.dp),
                color = if (player.reservedCards.isNotEmpty()) Color(0xFF78350F) else Color(0xFF1E293B),
                border = BorderStroke(1.2.dp, Color(0xFFFBBF24))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "رزروها",
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${PersianDigits.format(player.reservedCards.size)}/۳",
                        style = kahrobaTightTextStyle(
                            fontSize = 11.sp,
                            color = Color(0xFFFFFBEB),
                            fontWeight = FontWeight.Black
                        )
                    )
                }
            }
        }
    }
}
