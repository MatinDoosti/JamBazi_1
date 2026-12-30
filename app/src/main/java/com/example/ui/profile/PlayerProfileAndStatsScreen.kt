package com.example.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PlayerAvatarCatalog
import com.example.core.profile.PlayerAvatarSpec
import com.example.core.util.PersianDigits
import com.example.domain.model.AchievementProgress
import com.example.domain.model.JamBaziAchievementId
import com.example.domain.model.MatchPlayMode
import com.example.domain.model.PerGameStat
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.PlayerProfileStats
import com.example.domain.model.PlayerStatsArchive
import com.example.domain.model.PlayerStatsEngine
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellSiblingModalOverlay
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayerAvatarPickerCard
import com.example.ui.components.shellAccentColor
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellBrassBorderColor
import com.example.ui.components.shellCardColor
import com.example.ui.components.shellInnerColor
import com.example.ui.components.shellOverlayColor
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
 * صفحه پروفایل بازیکن، آمار تجمیعی، ۸ دستاورد آفلاین و تاریخچه یکپارچه بازی‌ها
 * (شامل تک‌نفره با هوش مصنوعی، شبکه محلی و بازی روی یک گوشی).
 *
 * کاملاً سازگار با عرض‌های باریک (360dp)، راست‌به‌چپ (RTL) و بدون `rememberInfiniteTransition`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfileAndStatsScreen(
    displayName: String,
    avatarToken: String,
    archive: PlayerStatsArchive,
    onUpdateProfile: (displayNameFa: String, avatarToken: String) -> Unit,
    onClearStats: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    gameTitleResolver: (String) -> String = PlayerStatsEngine::gameTitleFa
) {
    BackHandler(onBack = onNavigateBack)

    val stats = remember(archive) { archive.computeStats() }
    val achievements = remember(archive, stats) { archive.computeAchievements(stats) }
    val unlockedCount = remember(achievements) { achievements.count { it.isUnlocked } }
    val rankTitleFa = remember(unlockedCount) { PlayerStatsEngine.rankTitleForUnlockedCount(unlockedCount) }
    val perGameSorted = remember(stats) {
        stats.perGameStats.values.sortedWith(
            compareByDescending<PerGameStat> { it.played }
                .thenByDescending { it.wins }
                .thenBy { it.gameId }
        )
    }

    val effectiveName = displayName.trim().ifEmpty { "بازیکن میزبان" }
    val effectiveToken = avatarToken.trim().ifEmpty {
        PlayerAvatarSpec(
            avatarId = PlayerAvatarCatalog.DEFAULT_AVATAR_ID,
            frameId = PlayerAvatarCatalog.DEFAULT_FRAME_ID
        ).toAvatarToken()
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val hasAnyData = stats.totalMatches > 0 || archive.records.isNotEmpty()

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
                    .testTag("player_profile_screen"),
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
                                    text = "پروفایل و دستاوردها",
                                    style = shellTightTextStyle(
                                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    ),
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("profile_screen_title")
                                )
                                Text(
                                    text = "${PersianDigits.format(unlockedCount)} از ${PersianDigits.format(achievements.size)} دستاورد باز شده",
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
                                        .testTag("profile_stats_back_button")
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
                            if (hasAnyData) {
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
                                            .testTag("profile_clear_stats_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "پاک کردن آمار و تاریخچه",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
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
                            .testTag("profile_stats_list"),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "hero_profile") {
                            ProfileHeroCard(
                                displayName = effectiveName,
                                avatarToken = effectiveToken,
                                rankTitleFa = rankTitleFa,
                                unlockedCount = unlockedCount,
                                totalAchievements = achievements.size,
                                onEditClick = {
                                    haptics.lightTap()
                                    showEditDialog = true
                                }
                            )
                        }

                        item(key = "kpi_grid") {
                            OverviewKpiGrid(
                                stats = stats,
                                gameTitleResolver = gameTitleResolver
                            )
                        }

                        item(key = "achievements_section") {
                            ProfileSectionHeader(
                                icon = Icons.Filled.WorkspacePremium,
                                title = "دستاوردهای جمع‌بازی",
                                badgeText = shellBidiIsolate("${PersianDigits.format(unlockedCount)} / ${PersianDigits.format(achievements.size)}"),
                                modifier = Modifier.testTag("profile_achievements_section")
                            )
                        }

                        items(
                            items = achievements,
                            key = { "ach_${it.id.name}" }
                        ) { progress ->
                            AchievementProgressCard(progress = progress)
                        }

                        if (perGameSorted.isNotEmpty()) {
                            item(key = "per_game_header") {
                                ProfileSectionHeader(
                                    icon = Icons.Filled.SportsEsports,
                                    title = "عملکرد به تفکیک بازی",
                                    badgeText = "${PersianDigits.format(perGameSorted.size)} بازی"
                                )
                            }
                            items(
                                items = perGameSorted,
                                key = { "pg_${it.gameId}" }
                            ) { stat ->
                                PerGameBreakdownRow(
                                    stat = stat,
                                    gameTitleFa = gameTitleResolver(stat.gameId)
                                )
                            }
                        }

                        item(key = "recent_history_section") {
                            ProfileSectionHeader(
                                icon = Icons.Filled.History,
                                title = "تاریخچه مسابقات اخیر",
                                badgeText = if (archive.records.isNotEmpty()) {
                                    "${PersianDigits.format(archive.records.size)} دست"
                                } else null,
                                modifier = Modifier.testTag("profile_recent_history_section")
                            )
                        }

                        if (archive.records.isEmpty()) {
                            item(key = "empty_history") {
                                ProfileEmptyHistoryCard()
                            }
                        } else {
                            items(
                                items = archive.records.take(30),
                                key = { "hist_${it.matchId}" }
                            ) { record ->
                                UnifiedMatchHistoryRow(
                                    record = record,
                                    gameTitleFa = gameTitleResolver(record.gameId)
                                )
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }

            if (showClearConfirm) {
                AppShellSiblingModalOverlay(
                    onDismiss = { showClearConfirm = false },
                    testTag = "profile_clear_stats_dialog"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "پاک کردن آمار و تاریخچه",
                            style = shellTightTextStyle(
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            ),
                            color = accentColor
                        )
                        Text(
                            text = "تمام آمار، نوار پیروزی، دستاوردها و تاریخچه مسابقات ذخیره‌شده روی این گوشی پاک می‌شود. نام و آواتار شما حفظ خواهد شد.",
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
                                    .testTag("confirm_clear_profile_stats_button")
                            ) {
                                Text("پاک کردن آمار")
                            }
                        }
                    }
                }
            }
        }

        if (showEditDialog) {
            EditLocalProfileDialog(
                initialName = effectiveName,
                initialAvatarToken = effectiveToken,
                onSave = { newName, newToken ->
                    haptics.lightTap()
                    showEditDialog = false
                    onUpdateProfile(newName, newToken)
                },
                onDismiss = { showEditDialog = false }
            )
        }
    }
}

@Composable
private fun ProfileHeroCard(
    displayName: String,
    avatarToken: String,
    rankTitleFa: String,
    unlockedCount: Int,
    totalAchievements: Int,
    onEditClick: () -> Unit
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
    val innerColor = shellInnerColor()
    val accentColor = shellAccentColor()
    val heroColors = if (isDark) {
        listOf(AppShellSalonPalette.ParlorCenter.copy(alpha = 0.94f), AppShellSalonPalette.WalnutCard)
    } else {
        listOf(Color(0xFFFAF3E6), Color(0xFFF2E6D2))
    }
    val rankBg = if (unlockedCount >= 4) {
        if (isDark) Color(0xFF3A2910) else Color(0xFFF6E0A6)
    } else {
        innerColor
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_hero_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, shellBrassBorderBrush(0.75f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = heroColors))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerAvatarBadge(
                        avatarToken = avatarToken,
                        displayName = displayName,
                        size = 58.dp,
                        isTurn = unlockedCount >= 4
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = shellTightTextStyle(
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            ),
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_display_name")
                        )
                        Surface(
                            shape = CircleShape,
                            color = rankBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (unlockedCount >= 4) {
                                    accentColor.copy(alpha = 0.85f)
                                } else {
                                    shellBrassBorderColor(0.45f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MilitaryTech,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = rankTitleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlockedCount >= 4) accentColor else primaryText,
                                    modifier = Modifier.testTag("profile_rank_badge")
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = innerColor,
                        border = BorderStroke(1.dp, shellBrassBorderBrush(0.6f))
                    ) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "ویرایش نام و آواتار",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "پیشرفت دستاوردها",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryText
                        )
                        Text(
                            text = "${PersianDigits.format(unlockedCount)} از ${PersianDigits.format(totalAchievements)} دستاورد",
                            style = shellTightTextStyle(
                                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                tabularNums = true
                            ),
                            color = accentColor,
                            modifier = Modifier.testTag("profile_achievement_counter")
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (totalAchievements <= 0) 0f
                            else (unlockedCount.toFloat() / totalAchievements.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = SaffronGold,
                        trackColor = innerColor,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewKpiGrid(
    stats: PlayerProfileStats,
    gameTitleResolver: (String) -> String
) {
    val favoriteLabel = stats.favoriteGameId?.let(gameTitleResolver) ?: "—"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_kpi_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatTile(
                label = "کل بازی‌ها",
                value = PersianDigits.format(stats.totalMatches),
                subValue = if (stats.groupMatchesCount > 0) {
                    "${PersianDigits.format(stats.totalWins)} برد شخصی • ${PersianDigits.format(stats.groupMatchesCount)} دورهمی"
                } else {
                    "${PersianDigits.format(stats.totalWins)} برد"
                },
                icon = Icons.Filled.SportsEsports,
                accentColor = MaterialTheme.colorScheme.primary,
                testTag = "profile_kpi_total_matches",
                modifier = Modifier.weight(1f)
            )
            KpiStatTile(
                label = "درصد برد",
                value = "${PersianDigits.format(stats.winRatePercent)}٪",
                subValue = "نوار فعلی: ${PersianDigits.format(stats.currentWinStreak)}",
                icon = Icons.Filled.EmojiEvents,
                accentColor = SaffronGold,
                testTag = "profile_kpi_win_rate",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatTile(
                label = "بهترین نوار پیروزی",
                value = PersianDigits.format(stats.bestWinStreak),
                subValue = "برد پیاپی",
                icon = Icons.Filled.LocalFireDepartment,
                accentColor = MaterialTheme.colorScheme.tertiary,
                testTag = "profile_kpi_best_streak",
                modifier = Modifier.weight(1f)
            )
            KpiStatTile(
                label = "بازی محبوب",
                value = favoriteLabel,
                subValue = "${PersianDigits.format(stats.uniqueGamesPlayedCount)} بازی مختلف",
                icon = Icons.Filled.AutoAwesome,
                accentColor = MaterialTheme.colorScheme.secondary,
                testTag = "profile_kpi_favorite_game",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiStatTile(
    label: String,
    value: String,
    subValue: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = shellTightTextStyle(
                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    tabularNums = true
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AchievementProgressCard(progress: AchievementProgress) {
    val unlocked = progress.isUnlocked
    val icon = remember(progress.id) { iconForAchievement(progress.id) }
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_card_${progress.id.name.lowercase(Locale.US)}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (unlocked) {
                if (LocalJamBaziIsDarkTheme.current) Color(0xFF2D210E) else Color(0xFFFFF4D6)
            } else {
                shellCardColor()
            }
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (unlocked) 3.dp else 1.dp)
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(18.dp),
            border = if (unlocked) {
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (unlocked) SaffronGold else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (unlocked) AppShellSalonPalette.WalnutDeep else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = progress.id.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (unlocked) shellAccentColor() else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (unlocked) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "باز شده",
                                tint = shellAccentColor(),
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "قفل",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = progress.id.descriptionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unlocked) {
                            shellPrimaryTextColor().copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress.progressFraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (unlocked) SaffronGold else MaterialTheme.colorScheme.primary,
                            trackColor = shellInnerColor(),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = shellBidiIsolate("${PersianDigits.format(progress.current)}/${PersianDigits.format(progress.target)}"),
                            style = shellTightTextStyle(
                                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                tabularNums = true
                            ),
                            color = if (unlocked) shellAccentColor() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerGameBreakdownRow(
    stat: PerGameStat,
    gameTitleFa: String
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_game_stat_${stat.gameId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = gameTitleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detailLine = when {
                    stat.personalPlayed == 0 && stat.groupPlayed > 0 ->
                        "${PersianDigits.format(stat.groupPlayed)} دست دورهمی"
                    stat.groupPlayed > 0 ->
                        "${PersianDigits.format(stat.personalPlayed)} شخصی • ${PersianDigits.format(stat.groupPlayed)} دورهمی • ${PersianDigits.format(stat.wins)} برد"
                    else ->
                        "${PersianDigits.format(stat.played)} دست بازی • ${PersianDigits.format(stat.wins)} برد"
                }
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val isGroupOnly = stat.personalPlayed == 0 && stat.groupPlayed > 0
            Surface(
                shape = CircleShape,
                color = if (isGroupOnly) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Text(
                    text = if (isGroupOnly) "دورهمی" else "${PersianDigits.format(stat.winRatePercent)}٪ برد",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isGroupOnly) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedMatchHistoryRow(
    record: PlayerMatchRecord,
    gameTitleFa: String
) {
    val timeLabel = remember(record.completedAtEpochMs) {
        if (record.completedAtEpochMs <= 0L) "—"
        else PersianDigits.toPersianDigits(
            SimpleDateFormat("HH:mm", Locale.US).format(Date(record.completedAtEpochMs))
        )
    }
    val modeColor = when (record.mode) {
        MatchPlayMode.SOLO_AI -> MaterialTheme.colorScheme.tertiaryContainer
        MatchPlayMode.LOCAL_NETWORK -> MaterialTheme.colorScheme.secondaryContainer
        MatchPlayMode.PASS_AND_PLAY -> MaterialTheme.colorScheme.primaryContainer
    }
    val modeTextColor = when (record.mode) {
        MatchPlayMode.SOLO_AI -> MaterialTheme.colorScheme.onTertiaryContainer
        MatchPlayMode.LOCAL_NETWORK -> MaterialTheme.colorScheme.onSecondaryContainer
        MatchPlayMode.PASS_AND_PLAY -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_history_item_${record.matchId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gameTitleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val isSharedGroup = record.isSharedGroupMatch
                val isPersonalWin = record.isPersonalWin
                val isDarkBadge = LocalJamBaziIsDarkTheme.current
                val accentBadge = shellAccentColor()
                val badgeBg = when {
                    isPersonalWin -> if (isDarkBadge) Color(0xFF3A2910) else Color(0xFFF6E0A6)
                    isSharedGroup -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeBorder = when {
                    isPersonalWin -> BorderStroke(1.dp, accentBadge.copy(alpha = 0.85f))
                    isSharedGroup -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    else -> null
                }
                val badgeFg = when {
                    isPersonalWin -> accentBadge
                    isSharedGroup -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val badgeLabel = when {
                    isPersonalWin -> "برد"
                    isSharedGroup -> "برنده: ${record.winnerDisplayName}"
                    else -> "باخت"
                }
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    border = badgeBorder,
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("profile_history_badge_${record.matchId}")
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = modeColor
                ) {
                    Text(
                        text = record.mode.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = modeTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (record.mode == MatchPlayMode.SOLO_AI && record.botDifficulty != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "سطح ${record.botDifficulty.titleFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                val summaryLine = if (record.isSharedGroupMatch) {
                    val participantsSuffix = if (record.participantNames.isNotEmpty()) {
                        " • ${record.participantNames.joinToString("، ")}"
                    } else {
                        ""
                    }
                    "دورهمی روی یک گوشی • برنده: ${record.winnerDisplayName} • ${PersianDigits.format(record.playerCount)} نفر$participantsSuffix • $timeLabel"
                } else {
                    "برنده: ${record.winnerDisplayName} • ${PersianDigits.format(record.playerCount)} نفر • $timeLabel"
                }
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileEmptyHistoryCard() {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_empty_state_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = SaffronGold,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "هنوز مسابقه‌ای ثبت نشده است",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "با اتمام هر دست در بازی تک‌نفره، شبکه محلی یا بازی روی یک گوشی، آمار بردها و دستاوردهای شما به‌صورت خودکار اینجا نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileSectionHeader(
    icon: ImageVector,
    title: String,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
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
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (badgeText != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun EditLocalProfileDialog(
    initialName: String,
    initialAvatarToken: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialSpec = remember(initialAvatarToken, initialName) {
        PlayerAvatarSpec.fromAvatarToken(initialAvatarToken, fallbackSeed = initialName)
    }
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var selectedAvatarId by remember(initialSpec) { mutableStateOf(initialSpec.avatarId) }
    var selectedFrameId by remember(initialSpec) { mutableStateOf(initialSpec.frameId) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("profile_edit_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = shellOverlayColor(),
            contentColor = shellPrimaryTextColor(),
            border = BorderStroke(1.4.dp, shellBrassBorderBrush(0.88f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ویرایش پروفایل بازیکن",
                    style = shellTightTextStyle(
                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    ),
                    color = shellAccentColor()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "edit_name") {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(28) },
                            label = { Text("نام نمایشی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_name_input")
                        )
                    }
                    item(key = "edit_avatar") {
                        PlayerAvatarPickerCard(
                            selectedAvatarId = selectedAvatarId,
                            selectedFrameId = selectedFrameId,
                            displayName = nameInput,
                            onSelectAvatar = { selectedAvatarId = it },
                            onSelectFrame = { selectedFrameId = it }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = {
                            val cleanName = nameInput.trim().ifEmpty { "بازیکن میزبان" }
                            val token = PlayerAvatarSpec(selectedAvatarId, selectedFrameId).toAvatarToken()
                            onSave(cleanName, token)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_edit_save_button")
                    ) {
                        Text("ذخیره")
                    }
                }
            }
        }
    }
}

private fun iconForAchievement(id: JamBaziAchievementId): ImageVector = when (id) {
    JamBaziAchievementId.FIRST_VICTORY -> Icons.Filled.EmojiEvents
    JamBaziAchievementId.WIN_STREAK_3 -> Icons.Filled.LocalFireDepartment
    JamBaziAchievementId.ALL_ROUNDER -> Icons.Filled.Explore
    JamBaziAchievementId.PARTY_HOST -> Icons.Filled.Groups
    JamBaziAchievementId.HARD_AI_SLAYER -> Icons.Filled.SmartToy
    JamBaziAchievementId.CARD_MASTER -> Icons.Filled.Style
    JamBaziAchievementId.SOCIAL_DETECTIVE -> Icons.Filled.Psychology
    JamBaziAchievementId.VETERAN_PLAYER -> Icons.Filled.Verified
}
