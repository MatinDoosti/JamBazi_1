package com.example.ui.esmfamil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.session.LiveSessionUiSnapshot

private val ALLOWED_SCORE_OPTIONS = listOf(
    EsmFamilConstants.SCORE_INVALID,
    EsmFamilConstants.SCORE_DUPLICATE,
    EsmFamilConstants.SCORE_UNIQUE,
    EsmFamilConstants.SCORE_SOLO_UNIQUE
)

/**
 * صفحه بررسی و امتیازدهی `{0, 5, 10, 20}` (`REVIEW_AND_SCORING`).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EsmFamilReviewAndScoringScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onSetWordScore: (targetPlayerId: PlayerId, category: String, score: Int) -> Unit,
    onApproveScores: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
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

    val orderedPlayers = remember(esmState.participants) {
        esmState.participants.values.sortedWith(
            compareBy({ it.joinOrder }, { it.playerId.value })
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("esm_famil_review_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "داوری راند ${PersianDigits.format(round.roundIndex)} • حرف «${round.letter}»",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isHostMode) {
                                if (isLocalHumanHost) "امتیازدهی توسط شما (میزبان)" else "منتظر تأیید میزبان اتاق"
                            } else {
                                "تأیید جمعی: ${PersianDigits.format(round.scoreApprovals.size)} از ${PersianDigits.format(requiredApprovals)} رأی لازم"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("scoring_approval_status")
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("review_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("درخواست پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                onClick = {
                                    showMenu = false
                                    onRequestLeaveRoom()
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val canApprove = if (isHostMode) isLocalHumanHost else !hasLocalApproved
                    Button(
                        onClick = onApproveScores,
                        enabled = canApprove,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .heightIn(min = 54.dp)
                            .testTag("approve_scores_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val label = when {
                            isHostMode && !isLocalHumanHost -> "منتظر نهایی‌سازی توسط میزبان..."
                            hasLocalApproved && !isHostMode -> "تأیید شما ثبت شد — منتظر اکثریت"
                            else -> "تأیید امتیازهای این راند"
                        }
                        Text(text = label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("review_player_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "early_term_banner") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote
                    )
                }

                // تب‌های انتخاب ستون
                item(key = "category_tabs") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_category_tabs")
                    ) {
                        itemsIndexed(categories) { idx, cat ->
                            FilterChip(
                                selected = idx == safeCategoryIndex,
                                onClick = { selectedCategoryIndex = idx },
                                label = { Text(cat) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("review_category_tab_$idx")
                            )
                        }
                    }
                }

                // کارت پاسخ و چیپ‌های امتیاز {0, 5, 10, 20} برای هر بازیکن در ستون فعال
                items(
                    items = orderedPlayers,
                    key = { it.playerId.value }
                ) { player ->
                    val word = round.answersByPlayer[player.playerId]?.get(activeCategory).orEmpty().trim()
                    val suggested = round.suggestedScores[player.playerId]?.get(activeCategory) ?: 0
                    val assigned = round.assignedScores[player.playerId]?.get(activeCategory) ?: suggested

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_word_card_${player.playerId.value}"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = player.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "پیشنهاد خودکار: ${PersianDigits.format(suggested)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = word.ifEmpty { "— (بدون پاسخ)" },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (word.isEmpty()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ALLOWED_SCORE_OPTIONS.forEach { scoreOption ->
                                    val isSelected = assigned == scoreOption
                                    FilterChip(
                                        selected = isSelected,
                                        enabled = canEditScores,
                                        onClick = {
                                            onSetWordScore(player.playerId, activeCategory, scoreOption)
                                        },
                                        label = {
                                            Text(
                                                text = PersianDigits.format(scoreOption),
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("score_chip_${player.playerId.value}_${safeCategoryIndex}_$scoreOption")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/**
 * صفحه نتایج راند (`ROUND_RESULTS`) و جدول نهایی پایان مسابقه (`MATCH_FINISHED`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsmFamilScoreboardScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("esm_famil_scoreboard_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isMatchFinished) {
                            "نتیجه نهایی مسابقه اسم فامیل"
                        } else {
                            "نتیجه راند ${PersianDigits.format(round?.roundIndex ?: esmState.completedRounds.size)} از ${PersianDigits.format(esmState.config.totalRounds)}"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("scoreboard_title")
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isMatchFinished) {
                        Button(
                            onClick = onReturnToLobby,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("return_to_lobby_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("بازگشت به لابی / بازی مجدد")
                        }
                    } else {
                        Button(
                            onClick = onNextRound,
                            enabled = canAdvance,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("next_round_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (canAdvance) "راند بعدی" else "منتظر میزبان برای راند بعدی...")
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestLeaveRoom,
                        modifier = Modifier
                            .heightIn(min = 54.dp)
                            .testTag("scoreboard_leave_button")
                    ) {
                        Text("خروج")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("scoreboard_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "early_term_banner") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote
                    )
                }

                if (isMatchFinished) {
                    item(key = "winner_banner") {
                        val winners = esmState.standings.filter { it.rank == 1 }
                        val winnerNames = winners.mapNotNull { esmState.participants[it.playerId]?.displayName }
                            .joinToString(" و ")
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("match_winner_card"),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(38.dp)
                                )
                                Column {
                                    Text(
                                        text = if (winners.size > 1) "برندگان مشترک مسابقه" else "برنده مسابقه",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = winnerNames.ifBlank { "پایان مسابقه" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                items(
                    items = esmState.standings,
                    key = { it.playerId.value }
                ) { standing ->
                    val name = esmState.participants[standing.playerId]?.displayName ?: standing.playerId.value
                    val roundPts = roundTotals[standing.playerId] ?: 0
                    val isWinner = standing.rank == 1

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("standing_row_${standing.playerId.value}"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isWinner) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isWinner) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = PersianDigits.format(standing.rank),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isWinner) {
                                                MaterialTheme.colorScheme.onTertiary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Column {
                                    Text(text = name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "امتیاز این راند: +${PersianDigits.format(roundPts)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            Text(
                                text = "${PersianDigits.format(standing.totalScore)} امتیاز",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("standing_total_${standing.playerId.value}")
                            )
                        }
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
    modifier: Modifier = Modifier
) {
    val activeVote = roomState.activeVote
    if (activeVote != null && activeVote.isOpen) {
        val remainingSec = ((activeVote.expiresAtLogicalMs - nowMonotonicMs).coerceAtLeast(0L) / 1_000L).toInt()
        val myVote = activeVote.votes[localPlayerId]
        val proposerName = roomState.participants[activeVote.proposedBy]?.displayName ?: "بازیکن"

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("early_termination_vote_banner"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "رأی‌گیری پایان زودهنگام بازی",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "${PersianDigits.format(remainingSec)} ثانیه",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("early_term_countdown")
                    )
                }
                Text(
                    text = "پیشنهاد $proposerName • موافق: ${PersianDigits.format(activeVote.yesVotesCount)} از ${PersianDigits.format(activeVote.requiredYesVotes)} رأی لازم (مخالف: ${PersianDigits.format(activeVote.noVotesCount)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                if (myVote == null && localPlayerId in activeVote.eligibleVoters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onCastVote(true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("early_term_yes_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("موافقم (پایان بازی)")
                        }
                        OutlinedButton(
                            onClick = { onCastVote(false) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("early_term_no_button")
                        ) {
                            Text("مخالفم (ادامه)")
                        }
                    }
                } else {
                    Text(
                        text = if (myVote == true) "رأی شما: موافق پایان بازی" else "رأی شما: مخالف (ادامه بازی)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        return
    }

    // نمایش بازخورد دوره انتظار ۳۰ ثانیه‌ای پس از رد یا انقضای رأی‌گیری قبلی
    val lastVote = roomState.lastCompletedVote
    val cooldownRemainingMs = roomState.nextEarlyTerminationAllowedAtMs - nowMonotonicMs
    if (lastVote != null &&
        cooldownRemainingMs > 0L &&
        (lastVote.resolution == VoteResolution.FAILED_REJECTED || lastVote.resolution == VoteResolution.EXPIRED_TIMEOUT)
    ) {
        val cooldownSec = (cooldownRemainingMs / 1_000L).toInt().coerceAtLeast(1)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("early_termination_cooldown_banner"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام تصویب نشد. درخواست بعدی تا ${PersianDigits.format(cooldownSec)} ثانیه دیگر ممکن است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
