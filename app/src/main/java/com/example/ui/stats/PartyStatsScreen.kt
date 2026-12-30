package com.example.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.PartyLeaderboardEntry
import com.example.domain.model.PartyMatchRecord
import com.example.domain.model.PerGameWinSummary
import com.example.domain.repository.PartyStatsAggregator
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellSiblingModalOverlay
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.shellAccentColor
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellCardColor
import com.example.ui.components.shellPanelColor
import com.example.ui.components.shellPrimaryTextColor
import com.example.ui.components.shellSalonColorScheme
import com.example.ui.components.shellSecondaryTextColor
import com.example.ui.components.shellTightTextStyle
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import com.example.ui.theme.SaffronGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * صفحه «جام دورهمی و آمار» (برترین‌های امشب، آمار کلی به تفکیک بازی و تاریخچه مسابقات اخیر).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyStatsScreen(
    matches: List<PartyMatchRecord>,
    onClearStats: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    nowEpochMs: Long = System.currentTimeMillis()
) {
    BackHandler(onBack = onNavigateBack)
    var showClearConfirm by remember { mutableStateOf(false) }

    val haptics = rememberTabletopHaptics()
    val isDark = LocalJamBaziIsDarkTheme.current
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
    val panelColor = shellPanelColor()
    val accentColor = shellAccentColor()

    MaterialTheme(
        colorScheme = remember(isDark) { shellSalonColorScheme(isDark) },
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        AppShellTabletopSurface(
            mood = AppShellSalonMood.ROYAL_PARLOR,
            respectTableThemeOverride = false,
            modifier = modifier.fillMaxSize()
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("party_stats_screen"),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = primaryText,
                            navigationIconContentColor = primaryText,
                            actionIconContentColor = primaryText
                        ),
                        title = {
                            Column {
                                Text(
                                    text = "جام دورهمی و آمار",
                                    style = shellTightTextStyle(
                                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    ),
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("party_stats_title")
                                )
                                Text(
                                    text = shellBidiIsolate("${PersianDigits.format(matches.size)} مسابقه ثبت‌شده"),
                                    style = shellTightTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        tabularNums = true
                                    ),
                                    color = secondaryText
                                )
                            }
                        },
                        navigationIcon = {
                            Surface(
                                shape = CircleShape,
                                color = panelColor,
                                border = BorderStroke(1.dp, shellBrassBorderBrush(0.65f)),
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.lightTap()
                                        onNavigateBack()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("party_stats_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "بازگشت",
                                        tint = accentColor
                                    )
                                }
                            }
                        },
                        actions = {
                            if (matches.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptics.lightTap()
                                            showClearConfirm = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("party_stats_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "پاک کردن آمار محلی",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                PartyStatsBody(
                    matches = matches,
                    nowEpochMs = nowEpochMs,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }

            if (showClearConfirm) {
                AppShellSiblingModalOverlay(
                    onDismiss = { showClearConfirm = false },
                    testTag = "party_stats_clear_dialog"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "پاک کردن آمار دورهمی",
                            style = shellTightTextStyle(
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            ),
                            color = accentColor
                        )
                        Text(
                            text = "تمام امتیازات جدول برترین‌ها و تاریخچه مسابقات ذخیره‌شده روی این گوشی حذف می‌شود. ادامه می‌دهید؟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    haptics.lightTap()
                                    showClearConfirm = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("انصراف", color = secondaryText)
                            }
                            Button(
                                onClick = {
                                    haptics.lightTap()
                                    showClearConfirm = false
                                    onClearStats()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppShellSalonPalette.CrimsonSealTop,
                                    contentColor = AppShellSalonPalette.IvoryText
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_clear_party_stats_button")
                            ) {
                                Text("پاک کردن")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyStatsBody(
    matches: List<PartyMatchRecord>,
    modifier: Modifier = Modifier,
    nowEpochMs: Long = System.currentTimeMillis()
) {
    val tonightBoard = remember(matches, nowEpochMs) {
        PartyStatsAggregator.buildTonightLeaderboard(matches, nowEpochMs)
    }
    val allTimeBoard = remember(matches) {
        PartyStatsAggregator.buildAllTimeLeaderboard(matches)
    }
    val perGameSummary = remember(matches) {
        PartyStatsAggregator.buildPerGameSummary(matches)
    }
    val activeLeaderboard = tonightBoard.ifEmpty { allTimeBoard }
    val leaderboardTitle = if (tonightBoard.isNotEmpty()) {
        "برترین‌های امشب (۱۲ ساعت اخیر)"
    } else {
        "برترین‌های کل دورهمی‌ها"
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp
        val isCompactPortrait = maxWidth < 360.dp
        val horizontalPad = if (isCompactPortrait) 12.dp else 16.dp
        val maxContentWidth = if (isLandscape) 940.dp else 720.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .navigationBarsPadding()
                .testTag("party_stats_list"),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (matches.isEmpty()) {
                item(key = "empty_stats") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("party_stats_empty_card"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = SaffronGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "هنوز هیچ مسابقه‌ای به پایان نرسیده است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "به محض پایان هر دست در بازی‌های جمع‌بازی، جدول «برترین‌های امشب» و آمار بردها به‌صورت خودکار و آفلاین اینجا ثبت می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                return@LazyColumn
            }

            item(key = "leaderboard_header") {
                SectionHeading(icon = Icons.Filled.EmojiEvents, title = leaderboardTitle)
            }

            itemsIndexed(
                items = activeLeaderboard.take(10),
                key = { _, e -> "lb_${e.playerId}" }
            ) { idx, entry ->
                LeaderboardRowCard(rank = idx + 1, entry = entry)
            }

            if (perGameSummary.isNotEmpty()) {
                item(key = "per_game_header") {
                    SectionHeading(icon = Icons.Filled.SportsEsports, title = "آمار بردها به تفکیک بازی")
                }

                items(
                    items = perGameSummary,
                    key = { "game_${it.gameId}" }
                ) { summary ->
                    PerGameSummaryCard(summary = summary)
                }
            }

            item(key = "history_header") {
                SectionHeading(icon = Icons.Filled.History, title = "تاریخچه مسابقات اخیر")
            }

            items(
                items = matches.take(20),
                key = { "match_${it.matchKey}" }
            ) { match ->
                MatchHistoryCard(match = match)
            }

            item(key = "bottom_pad") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SectionHeading(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: PartyLeaderboardEntry
) {
    val isFirst = rank == 1
    val isDark = LocalJamBaziIsDarkTheme.current
    val firstBg = if (isDark) Color(0xFF2D210E) else Color(0xFFFFF4D6)
    val firstChipBg = if (isDark) Color(0xFF3A2910) else Color(0xFFF6E0A6)
    val accentColor = shellAccentColor()
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${entry.playerId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isFirst) firstBg else shellCardColor()
        )
    ) {
        Surface(
            color = Color.Transparent,
            shape = MaterialTheme.shapes.large,
            border = if (isFirst) {
                BorderStroke(1.2.dp, shellBrassBorderBrush(0.9f))
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (rank) {
                        1 -> SaffronGold
                        2 -> Color(0xFF90A4AE)
                        3 -> Color(0xFFA16B47)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = PersianDigits.format(rank),
                            style = shellTightTextStyle(
                                MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                tabularNums = true
                            ),
                            color = if (rank == 1) AppShellSalonPalette.WalnutDeep else if (rank <= 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PlayerAvatarBadge(
                    avatarToken = entry.avatarToken,
                    displayName = entry.displayNameFa,
                    fallbackSeed = entry.playerId,
                    size = 38.dp,
                    isTurn = isFirst
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.displayNameFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isFirst) accentColor else shellPrimaryTextColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = shellBidiIsolate("${PersianDigits.format(entry.matchesPlayed)} بازی • مجموع ${PersianDigits.format(entry.totalScore)} امتیاز"),
                        style = shellTightTextStyle(
                            MaterialTheme.typography.bodySmall,
                            tabularNums = true
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isFirst) firstChipBg else MaterialTheme.colorScheme.secondaryContainer,
                    border = if (isFirst) BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)) else null
                ) {
                    Text(
                        text = "${PersianDigits.format(entry.wins)} برد",
                        style = shellTightTextStyle(
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            tabularNums = true
                        ),
                        color = if (isFirst) accentColor else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PerGameSummaryCard(summary: PerGameWinSummary) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("per_game_summary_${summary.gameId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = summary.gameTitleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "بیشترین برد: ${summary.topWinnerNameFa} (${PersianDigits.format(summary.topWinnerWins)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${PersianDigits.format(summary.matchesPlayed)} دست",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchHistoryCard(match: PartyMatchRecord) {
    val timeLabel = remember(match.finishedAtEpochMs) {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        PersianDigits.toPersianDigits(fmt.format(Date(match.finishedAtEpochMs)))
    }
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_history_card_${match.matchKey}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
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
                    text = match.gameTitleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ساعت $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                match.players.forEach { p ->
                    val isDarkChip = LocalJamBaziIsDarkTheme.current
                    val winnerBg = if (isDarkChip) Color(0xFF3A2910) else Color(0xFFF6E0A6)
                    val winnerAccent = shellAccentColor()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (p.isWinner) winnerBg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (p.isWinner) BorderStroke(1.dp, winnerAccent.copy(alpha = 0.8f)) else null
                    ) {
                        Text(
                            text = if (p.isWinner) {
                                "🏆 ${p.displayNameFa}: ${PersianDigits.format(p.totalScore)}"
                            } else {
                                "${p.displayNameFa}: ${PersianDigits.format(p.totalScore)}"
                            },
                            style = shellTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                tabularNums = true
                            ),
                            color = if (p.isWinner) winnerAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
