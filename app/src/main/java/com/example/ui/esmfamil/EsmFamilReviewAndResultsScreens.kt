package com.example.ui.esmfamil

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.session.LocalSessionChatAction

private val ALLOWED_SCORE_OPTIONS = listOf(
    EsmFamilConstants.SCORE_INVALID,
    EsmFamilConstants.SCORE_DUPLICATE,
    EsmFamilConstants.SCORE_UNIQUE,
    EsmFamilConstants.SCORE_SOLO_UNIQUE,
)

/**
 * صفحه بررسی و امتیازدهی `{0, 5, 10, 20}` (`REVIEW_AND_SCORING`)
 * با چیدمان دفتر کل برنجی-گردویی، نشان‌های سازگار با کوررنگی و نمای دوزونه در افقی.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EsmFamilReviewAndScoringScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onSetWordScore: (targetPlayerId: PlayerId, category: String, score: Int) -> Unit,
    onApproveScores: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val round = esmState.currentRound ?: return
    val categories = esmState.config.categories
    var selectedCategoryIndex by rememberSaveable(round.roundIndex) { mutableIntStateOf(0) }
    val safeCategoryIndex = selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    val activeCategory = categories.getOrElse(safeCategoryIndex) { "" }

    val room = snapshot.roomState
    val isHostMode = room.mode == RoomGovernanceMode.PLAYER_HOST
    val isLocalHumanHost = isHostMode && room.humanHostPlayerId == snapshot.localPlayerId
    val canEditScores = !isHostMode || isLocalHumanHost
    val hasLocalApproved = snapshot.localPlayerId in round.scoreApprovals
    val activeCount = esmState.activePlayerIds.size.coerceAtLeast(1)
    val requiredApprovals = (activeCount / 2) + 1
    var showMenu by remember { mutableStateOf(false) }
    var showRulesModal by remember { mutableStateOf(false) }

    val haptics = rememberTabletopHaptics()
    val animEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests

    val orderedPlayers = remember(esmState.participants) {
        esmState.participants.values.sortedWith(
            compareBy({ it.joinOrder }, { it.playerId.value })
        )
    }

    val canApprove = if (isHostMode) isLocalHumanHost else !hasLocalApproved
    val approveLabel = when {
        isHostMode && !isLocalHumanHost -> "منتظر تأیید میزبان..."
        hasLocalApproved && !isHostMode -> "تأیید ثبت شد"
        else -> "تأیید امتیازهای این راند"
    }
    val approvalStatusText = if (isHostMode) {
        if (isLocalHumanHost) "امتیازدهی توسط شما (میزبان)" else "منتظر تأیید میزبان اتاق"
    } else {
        "تأیید جمعی: ${efBidiIsolate("${PersianDigits.format(round.scoreApprovals.size)} / ${PersianDigits.format(requiredApprovals)}")}"
    }

    EsmFamilWritingDeskShell(
        mood = EsmFamilDeskMood.REVIEW_SCORING,
        modifier = modifier.testTag("esm_famil_review_screen"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompact = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val hPad = if (isCompact) 10.dp else 14.dp
            val vPad = if (isCompact) 6.dp else 10.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
            ) {
                // Top HUD Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        EsmFamilDeskPill(
                            text = "داوری ${efBidiIsolate(PersianDigits.format(round.roundIndex))} • «${round.letter}»",
                            accentColor = EsmFamilDeskPalette.BrassBright,
                            compact = isCompact,
                        )
                        EsmFamilDeskPill(
                            text = approvalStatusText,
                            accentColor = EsmFamilDeskPalette.IvoryCream,
                            compact = isCompact,
                            tabularNums = true,
                            modifier = Modifier.testTag("scoring_approval_status"),
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LocalSessionChatAction.current?.invoke()
                        IconButton(
                            onClick = {
                                haptics.lightTap()
                                showRulesModal = true
                            },
                            modifier = Modifier.testTag("esmfamil_rules_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "راهنمای امتیازدهی",
                                tint = EsmFamilDeskPalette.BrassBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box {
                            IconButton(
                                onClick = {
                                    haptics.lightTap()
                                    showMenu = true
                                },
                                modifier = Modifier.testTag("review_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "گزینه‌های مسابقه",
                                    tint = EsmFamilDeskPalette.IvoryCream,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("درخواست پایان زودهنگام بازی") },
                                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onProposeEarlyTermination()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("خروج امن از اتاق") },
                                    onClick = {
                                        showMenu = false
                                        onRequestLeaveRoom()
                                    },
                                )
                            }
                        }
                    }
                }

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                )

                val categoryTabsRow: @Composable () -> Unit = {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_category_tabs"),
                    ) {
                        itemsIndexed(categories) { idx, cat ->
                            val isSelected = idx == safeCategoryIndex
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptics.lightTap()
                                    selectedCategoryIndex = idx
                                },
                                label = {
                                    Text(
                                        text = cat,
                                        style = efTightTextStyle(
                                            MaterialTheme.typography.labelLarge,
                                            if (isCompact) 11.5.sp else 12.5.sp,
                                            16.sp,
                                        ),
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = EsmFamilDeskPalette.WalnutHud,
                                    labelColor = EsmFamilDeskPalette.TextMutedWarm,
                                    selectedContainerColor = EsmFamilDeskPalette.BrassMid,
                                    selectedLabelColor = Color(0xFF1A1006),
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = EsmFamilDeskPalette.BrassMid.copy(alpha = 0.42f),
                                    selectedBorderColor = EsmFamilDeskPalette.BrassBright,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("review_category_tab_$idx"),
                            )
                        }
                    }
                }

                val approveButton: @Composable () -> Unit = {
                    BeveledGameButton(
                        text = approveLabel,
                        onClick = {
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                            onApproveScores()
                        },
                        enabled = canApprove,
                        icon = Icons.Filled.CheckCircle,
                        topColor = EsmFamilDeskPalette.EmeraldTop,
                        bottomLipColor = EsmFamilDeskPalette.EmeraldLip,
                        contentColor = Color.White,
                        cornerRadius = 16.dp,
                        lipDepth = if (isCompact) 4.dp else 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("approve_scores_button"),
                    )
                }

                val reviewListContent: @Composable (Modifier) -> Unit = { listMod ->
                    LazyColumn(
                        modifier = listMod.testTag("review_player_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
                    ) {
                        items(
                            items = orderedPlayers,
                            key = { it.playerId.value },
                        ) { player ->
                            val word = round.answersByPlayer[player.playerId]?.get(activeCategory).orEmpty().trim()
                            val suggested = round.suggestedScores[player.playerId]?.get(activeCategory) ?: 0
                            val assigned = round.assignedScores[player.playerId]?.get(activeCategory) ?: suggested

                            EsmFamilNotebookSheetSurface(
                                showSpiralBinding = false,
                                showMarginLine = true,
                                lineSpacingDp = 22.dp,
                                cornerRadius = 15.dp,
                                contentPaddingTop = if (isCompact) 8.dp else 10.dp,
                                contentPaddingBottom = if (isCompact) 8.dp else 10.dp,
                                contentPaddingStart = if (isCompact) 18.dp else 22.dp,
                                contentPaddingEnd = 10.dp,
                                modifier = Modifier.testTag("review_word_card_${player.playerId.value}"),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = player.displayName,
                                            style = efTightTextStyle(
                                                MaterialTheme.typography.titleSmall,
                                                if (isCompact) 12.5.sp else 14.sp,
                                                18.sp,
                                            ),
                                            fontWeight = FontWeight.Black,
                                            color = EsmFamilNotebookPalette.SealCrimson,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            val stampPop = remember(player.playerId.value, safeCategoryIndex) {
                                                Animatable(1f)
                                            }
                                            LaunchedEffect(assigned, animEnabled) {
                                                if (animEnabled) {
                                                    stampPop.snapTo(1.26f)
                                                    stampPop.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium,
                                                        ),
                                                    )
                                                } else {
                                                    stampPop.snapTo(1f)
                                                }
                                            }
                                            val isFullScore = assigned == EsmFamilConstants.SCORE_UNIQUE ||
                                                assigned == EsmFamilConstants.SCORE_SOLO_UNIQUE
                                            if (isFullScore) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.ic_ef_score_stamp),
                                                    contentDescription = "تأیید امتیاز کامل",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(if (isCompact) 20.dp else 24.dp)
                                                        .graphicsLayer {
                                                            scaleX = stampPop.value
                                                            scaleY = stampPop.value
                                                        },
                                                )
                                            }
                                            EsmFamilScoreInkBadge(
                                                score = suggested,
                                                labelPrefix = if (isCompact) "پیشنهاد:" else "پیشنهاد خودکار:",
                                            )
                                            EsmFamilScoreInkBadge(
                                                score = assigned,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = stampPop.value
                                                    scaleY = stampPop.value
                                                    rotationZ = -5f
                                                },
                                            )
                                        }
                                    }

                                    Text(
                                        text = word.ifEmpty { "— (بدون پاسخ)" },
                                        style = efTightTextStyle(
                                            MaterialTheme.typography.titleMedium.copy(
                                                textDirection = TextDirection.Rtl,
                                            ),
                                            if (isCompact) 14.sp else 16.sp,
                                            if (isCompact) 18.sp else 21.sp,
                                        ),
                                        fontWeight = if (word.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                                        color = if (word.isEmpty()) {
                                            EsmFamilNotebookPalette.InkPlaceholder
                                        } else {
                                            EsmFamilNotebookPalette.InkPrimary
                                        },
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        ALLOWED_SCORE_OPTIONS.forEach { scoreOption ->
                                            val isSelected = assigned == scoreOption
                                            val inkColor = esmFamilScoreInkColor(scoreOption)
                                            val glyph = esmFamilScoreGlyph(scoreOption)
                                            val stampBounce = remember(player.playerId.value, safeCategoryIndex, scoreOption) {
                                                Animatable(1f)
                                            }
                                            LaunchedEffect(isSelected, animEnabled) {
                                                if (isSelected && animEnabled) {
                                                    stampBounce.snapTo(1.18f)
                                                    stampBounce.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium,
                                                        ),
                                                    )
                                                } else {
                                                    stampBounce.snapTo(1f)
                                                }
                                            }
                                            val selectedScale by animateFloatAsState(
                                                targetValue = if (isSelected && animEnabled) 1.03f else 1f,
                                                label = "scoreStampScale",
                                            )
                                            FilterChip(
                                                selected = isSelected,
                                                enabled = canEditScores,
                                                onClick = {
                                                    haptics.lightTap()
                                                    onSetWordScore(player.playerId, activeCategory, scoreOption)
                                                },
                                                label = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Text(
                                                            text = glyph,
                                                            style = efTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 14.sp),
                                                            fontWeight = FontWeight.Black,
                                                        )
                                                        Text(
                                                            text = efBidiIsolate(PersianDigits.format(scoreOption)),
                                                            style = efTightTextStyle(
                                                                MaterialTheme.typography.titleSmall,
                                                                13.sp,
                                                                16.sp,
                                                                tabularNums = true,
                                                            ),
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = Color.Transparent,
                                                    labelColor = EsmFamilNotebookPalette.InkSecondary,
                                                    selectedContainerColor = inkColor,
                                                    selectedLabelColor = Color.White,
                                                    disabledContainerColor = Color.Transparent,
                                                    disabledLabelColor = EsmFamilNotebookPalette.InkSecondary.copy(alpha = 0.6f),
                                                    disabledSelectedContainerColor = inkColor.copy(alpha = 0.85f),
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = canEditScores,
                                                    selected = isSelected,
                                                    borderColor = EsmFamilNotebookPalette.PaperEdge,
                                                    selectedBorderColor = inkColor,
                                                    borderWidth = 1.dp,
                                                    selectedBorderWidth = 1.5.dp,
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .graphicsLayer {
                                                        val s = selectedScale * stampBounce.value
                                                        scaleX = s
                                                        scaleY = s
                                                    }
                                                    .testTag("score_chip_${player.playerId.value}_${safeCategoryIndex}_$scoreOption"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item(key = "bottom_pad") {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.66f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            categoryTabsRow()
                            reviewListContent(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .weight(0.34f)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(18.dp),
                            color = EsmFamilDeskPalette.WalnutCard,
                            border = BorderStroke(1.5.dp, efBrassBorderBrush()),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "ستون: $activeCategory",
                                        style = efTightTextStyle(MaterialTheme.typography.titleMedium, 14.sp, 18.sp),
                                        fontWeight = FontWeight.Black,
                                        color = EsmFamilDeskPalette.BrassBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = EsmFamilNotebookPalette.PaperMid,
                                        border = BorderStroke(1.2.dp, efBrassBorderBrush()),
                                    ) {
                                        Box(modifier = Modifier.padding(4.dp)) {
                                            EsmFamilStampedLetterSeal(
                                                letter = round.letter,
                                                sealSize = 54.dp,
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_SOLO_UNIQUE, labelPrefix = "تک")
                                        EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_UNIQUE, labelPrefix = "یکتا")
                                        EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_DUPLICATE, labelPrefix = "تکراری")
                                        EsmFamilScoreInkBadge(score = EsmFamilConstants.SCORE_INVALID, labelPrefix = "رد")
                                    }
                                }
                                approveButton()
                            }
                        }
                    }
                } else {
                    categoryTabsRow()
                    reviewListContent(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally),
                    ) {
                        approveButton()
                    }
                }
            }

            if (showRulesModal) {
                EsmFamilRulesModal(onDismiss = { showRulesModal = false })
            }
        }
    }
}

/**
 * صفحه نتایج راند (`ROUND_RESULTS`) و جدول نهایی پایان مسابقه (`MATCH_FINISHED`).
 * در هر دو حالت افقی (`844×390dp`) و پرتره فشرده (`320×470dp`) دکمه‌های «دست دوباره» / «راند بعدی» و «خروج»
 * بدون نیاز به اسکرول به‌صورت کنارهم نمایش داده می‌شوند.
 */
@Composable
fun EsmFamilScoreboardScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMatchFinished = esmState.phase == EsmFamilRoundPhase.MATCH_FINISHED
    val round = esmState.currentRound
    val latestCompleted = esmState.completedRounds.lastOrNull()
    val roundTotals = round?.roundTotals?.takeIf { it.isNotEmpty() }
        ?: latestCompleted?.roundTotals.orEmpty()
    val room = snapshot.roomState
    val isHostMode = room.mode == RoomGovernanceMode.PLAYER_HOST
    val isLocalHumanHost = isHostMode && room.humanHostPlayerId == snapshot.localPlayerId
    val canAdvance = !isHostMode || isLocalHumanHost

    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests

    LaunchedEffect(isMatchFinished, animationsEnabled) {
        if (animationsEnabled) {
            haptics.accentPulse()
            if (isMatchFinished) {
                GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            } else {
                GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
            }
        }
    }

    val winners = remember(esmState.standings, esmState.participants) {
        esmState.standings.filter { it.rank == 1 }
    }
    val winnerNames = winners
        .mapNotNull { esmState.participants[it.playerId]?.displayName }
        .joinToString(" و ")
    val titleText = if (isMatchFinished) {
        "نتیجه نهایی مسابقه اسم فامیل"
    } else {
        "نتیجه راند ${efBidiIsolate("${PersianDigits.format(round?.roundIndex ?: esmState.completedRounds.size)} / ${PersianDigits.format(esmState.config.totalRounds)}")}"
    }

    EsmFamilWritingDeskShell(
        mood = resolveEsmFamilDeskMood(esmState.phase),
        modifier = modifier.testTag("esm_famil_scoreboard_screen"),
    ) {
        ConfettiCannonOverlay(
            active = isMatchFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompact = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val hPad = if (isCompact) 10.dp else 14.dp
            val vPad = if (isCompact) 6.dp else 10.dp

            val actionButtonsRow: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isMatchFinished) {
                        BeveledGameButton(
                            text = "دست دوباره",
                            onClick = {
                                haptics.accentPulse()
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                onReturnToLobby()
                            },
                            icon = Icons.Filled.Replay,
                            topColor = EsmFamilDeskPalette.EmeraldTop,
                            bottomLipColor = EsmFamilDeskPalette.EmeraldLip,
                            contentColor = Color.White,
                            cornerRadius = 14.dp,
                            lipDepth = if (isCompact) 4.dp else 5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("return_to_lobby_button"),
                        )
                    } else {
                        BeveledGameButton(
                            text = if (canAdvance) "راند بعدی" else "منتظر میزبان...",
                            onClick = {
                                haptics.accentPulse()
                                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                onNextRound()
                            },
                            enabled = canAdvance,
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            topColor = EsmFamilDeskPalette.BrassActionTop,
                            bottomLipColor = EsmFamilDeskPalette.BrassActionLip,
                            contentColor = Color(0xFF1A1107),
                            cornerRadius = 14.dp,
                            lipDepth = if (isCompact) 4.dp else 5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("next_round_button"),
                        )
                    }

                    BeveledGameButton(
                        text = "خروج",
                        onClick = {
                            haptics.lightTap()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onRequestLeaveRoom()
                        },
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        topColor = EsmFamilDeskPalette.SlateActionTop,
                        bottomLipColor = EsmFamilDeskPalette.SlateActionLip,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        lipDepth = if (isCompact) 4.dp else 5.dp,
                        modifier = Modifier
                            .weight(if (isLandscape) 0.55f else 0.52f)
                            .heightIn(min = 48.dp)
                            .testTag("scoreboard_leave_button"),
                    )
                }
            }

            val victoryCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("match_winner_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = EsmFamilDeskPalette.WalnutCard,
                    border = BorderStroke(2.dp, efBrassBorderBrush()),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isCompact) 12.dp else 16.dp,
                                vertical = if (isCompact) 10.dp else 14.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EsmFamilDeskPalette.MedalGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, EsmFamilDeskPalette.BrassBright),
                            modifier = Modifier.size(if (isCompact) 42.dp else 54.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "جام قهرمانی",
                                    tint = EsmFamilDeskPalette.MedalGold,
                                    modifier = Modifier.size(if (isCompact) 24.dp else 32.dp),
                                )
                            }
                        }
                        Text(
                            text = if (winners.size > 1) "برندگان مشترک میز تحریر" else "قهرمان میز تحریر",
                            style = efTightTextStyle(
                                MaterialTheme.typography.labelLarge,
                                if (isCompact) 11.5.sp else 13.sp,
                                16.sp,
                            ),
                            fontWeight = FontWeight.Bold,
                            color = EsmFamilDeskPalette.BrassBright,
                        )
                        Text(
                            text = winnerNames.ifBlank { "پایان مسابقه" },
                            style = efTightTextStyle(
                                MaterialTheme.typography.headlineSmall,
                                if (isCompact) 18.sp else 22.sp,
                                if (isCompact) 22.sp else 27.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = EsmFamilDeskPalette.IvoryCream,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        winners.firstOrNull()?.let { top ->
                            EsmFamilDeskPill(
                                text = "امتیاز برتر: ${efBidiIsolate(PersianDigits.format(top.totalScore))}",
                                accentColor = EsmFamilDeskPalette.MedalGold,
                                compact = isCompact,
                                tabularNums = true,
                            )
                        }
                    }
                }
            }

            val standingsList: @Composable (Modifier) -> Unit = { listMod ->
                LazyColumn(
                    modifier = listMod.testTag("scoreboard_list"),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                ) {
                    items(
                        items = esmState.standings,
                        key = { it.playerId.value },
                    ) { standing ->
                        val name = esmState.participants[standing.playerId]?.displayName ?: standing.playerId.value
                        val roundPts = roundTotals[standing.playerId] ?: 0
                        val isWinner = standing.rank == 1

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("standing_row_${standing.playerId.value}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isWinner) {
                                Color(0xF0302412)
                            } else {
                                EsmFamilDeskPalette.WalnutCard
                            },
                            border = BorderStroke(
                                width = if (isWinner) 1.6.dp else 1.dp,
                                brush = if (isWinner) {
                                    efBrassBorderBrush()
                                } else {
                                    androidx.compose.ui.graphics.SolidColor(
                                        EsmFamilDeskPalette.BrassMid.copy(alpha = 0.35f)
                                    )
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (isCompact) 10.dp else 14.dp,
                                        vertical = if (isCompact) 8.dp else 11.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    EsmFamilRankCrest(
                                        rank = standing.rank,
                                        size = if (isCompact) 32.dp else 38.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = name,
                                            style = efTightTextStyle(
                                                MaterialTheme.typography.titleMedium,
                                                if (isCompact) 13.5.sp else 15.sp,
                                                18.sp,
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = EsmFamilDeskPalette.IvoryCream,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "این راند: ${efBidiIsolate("+${PersianDigits.format(roundPts)}")}",
                                            style = efTightTextStyle(
                                                MaterialTheme.typography.bodySmall,
                                                if (isCompact) 11.sp else 12.sp,
                                                15.sp,
                                                tabularNums = true,
                                            ),
                                            color = EsmFamilDeskPalette.TextMutedWarm,
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (isWinner) {
                                        EsmFamilDeskPalette.MedalGold.copy(alpha = 0.22f)
                                    } else {
                                        EsmFamilDeskPalette.WalnutInner
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isWinner) EsmFamilDeskPalette.BrassBright else EsmFamilDeskPalette.BrassMid.copy(alpha = 0.4f),
                                    ),
                                ) {
                                    Text(
                                        text = "${efBidiIsolate(PersianDigits.format(standing.totalScore))} امتیاز",
                                        style = efTightTextStyle(
                                            MaterialTheme.typography.titleSmall,
                                            if (isCompact) 12.sp else 13.5.sp,
                                            17.sp,
                                            tabularNums = true,
                                        ),
                                        fontWeight = FontWeight.Black,
                                        color = if (isWinner) EsmFamilDeskPalette.BrassBright else EsmFamilDeskPalette.IvoryCream,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                            .testTag("standing_total_${standing.playerId.value}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
            ) {
                // Title Plaque
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = EsmFamilDeskPalette.WalnutHud,
                    border = BorderStroke(1.dp, EsmFamilDeskPalette.BrassMid.copy(alpha = 0.50f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isCompact) 7.dp else 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ef_fountain_pen),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (isCompact) 18.dp else 22.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = titleText,
                            style = efTightTextStyle(
                                MaterialTheme.typography.titleMedium,
                                if (isCompact) 14.sp else 17.sp,
                                if (isCompact) 18.sp else 22.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = EsmFamilDeskPalette.BrassBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("scoreboard_title"),
                        )
                    }
                }

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = snapshot.localPlayerId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                )

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (isMatchFinished) {
                                victoryCard()
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = EsmFamilDeskPalette.WalnutCard,
                                    border = BorderStroke(1.5.dp, efBrassBorderBrush()),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = EsmFamilNotebookPalette.PaperMid,
                                            border = BorderStroke(1.2.dp, efBrassBorderBrush()),
                                        ) {
                                            Box(modifier = Modifier.padding(4.dp)) {
                                                EsmFamilStampedLetterSeal(
                                                    letter = round?.letter ?: latestCompleted?.letter.orEmpty(),
                                                    sealSize = 54.dp,
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = "جمع‌بندی راند تمام شد",
                                                style = efTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 19.sp),
                                                fontWeight = FontWeight.Black,
                                                color = EsmFamilDeskPalette.BrassBright,
                                            )
                                            Text(
                                                text = "آماده‌ی حرکت به راند بعدی روی میز تحریر",
                                                style = efTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 16.sp),
                                                color = EsmFamilDeskPalette.TextMutedWarm,
                                            )
                                        }
                                    }
                                }
                            }
                            actionButtonsRow()
                        }

                        standingsList(
                            Modifier
                                .weight(0.48f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    if (isMatchFinished) {
                        victoryCard()
                    }
                    standingsList(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .widthIn(max = 720.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally),
                    ) {
                        actionButtonsRow()
                    }
                }
            }
        }
    }
}

/**
 * بنر زنده رأی‌گیری پایان زودهنگام بازی (مهلت ۲۰ ثانیه، اکثریت قاطع و دوره انتظار ۳۰ ثانیه).
 */
@Composable
fun EarlyTerminationVoteBanner(
    roomState: RoomState,
    localPlayerId: PlayerId,
    nowMonotonicMs: Long,
    onCastVote: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    syncedVoteRemainingMs: Long? = null,
    syncedCooldownRemainingMs: Long? = null,
) {
    val activeVote = roomState.activeVote
    if (activeVote != null && activeVote.isOpen) {
        val rawVoteRemainMs = syncedVoteRemainingMs
            ?: (activeVote.expiresAtLogicalMs - nowMonotonicMs).coerceAtLeast(0L)
        val liveVoteRemainMs = rememberSyncedCountdownRemainingMs(
            phaseInstanceKey = "early_vote:${activeVote.voteId}:${activeVote.startedAtLogicalMs}",
            baseRemainingMs = rawVoteRemainMs,
            isActive = true,
        ) ?: rawVoteRemainMs
        val myVote = activeVote.votes[localPlayerId]
        val proposerName = roomState.participants[activeVote.proposedBy]?.displayName ?: "بازیکن"

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("early_termination_vote_banner"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "رأی‌گیری پایان زودهنگام بازی",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    SyncedCountdownPill(
                        remainingMs = liveVoteRemainMs,
                        urgentThresholdSec = 3,
                        normalContainerColor = MaterialTheme.colorScheme.errorContainer,
                        normalContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        unitSuffix = " ثانیه",
                        textStyle = MaterialTheme.typography.labelLarge,
                        testTag = "early_term_countdown",
                    )
                }
                Text(
                    text = "پیشنهاد $proposerName • موافق: ${PersianDigits.format(activeVote.yesVotesCount)} از ${PersianDigits.format(activeVote.requiredYesVotes)} رأی لازم (مخالف: ${PersianDigits.format(activeVote.noVotesCount)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                if (myVote == null && localPlayerId in activeVote.eligibleVoters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onCastVote(true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("early_term_yes_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                        ) {
                            Text("موافقم (پایان بازی)")
                        }
                        OutlinedButton(
                            onClick = { onCastVote(false) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("early_term_no_button"),
                        ) {
                            Text("مخالفم (ادامه)")
                        }
                    }
                } else {
                    Text(
                        text = if (myVote == true) "رأی شما: موافق پایان بازی" else "رأی شما: مخالف (ادامه بازی)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
        return
    }

    // نمایش بازخورد دوره انتظار ۳۰ ثانیه‌ای پس از رد یا انقضای رأی‌گیری قبلی
    val lastVote = roomState.lastCompletedVote
    val rawCooldownRemainingMs = syncedCooldownRemainingMs
        ?: (roomState.nextEarlyTerminationAllowedAtMs - nowMonotonicMs)
    val isCooldownActive = lastVote != null &&
        rawCooldownRemainingMs > 0L &&
        (lastVote.resolution == VoteResolution.FAILED_REJECTED || lastVote.resolution == VoteResolution.EXPIRED_TIMEOUT)
    val liveCooldownMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "early_cooldown:${lastVote?.voteId}:${roomState.nextEarlyTerminationAllowedAtMs}",
        baseRemainingMs = rawCooldownRemainingMs.coerceAtLeast(0L),
        isActive = isCooldownActive,
    )
    if (isCooldownActive && liveCooldownMs != null && liveCooldownMs > 0L) {
        val cooldownSec = ((liveCooldownMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("early_termination_cooldown_banner"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام تصویب نشد. درخواست بعدی تا ${PersianDigits.format(cooldownSec)} ثانیه دیگر ممکن است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}
