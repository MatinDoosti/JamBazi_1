package com.example.ui.tournament

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.domain.model.LanTournamentEngine
import com.example.domain.model.LanTournamentStandingRow
import com.example.domain.model.LanTournamentState
import com.example.domain.model.TournamentScoringPreset
import com.example.governance.RoomParticipant
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import java.util.UUID

/**
 * تب فعال در صفحه دوجانبه «جام دورهمی».
 * در چیدمان RTL تب راست (`LOCAL`) به‌صورت پیش‌فرض انتخاب شده است.
 */
enum class TournamentModeTab {
    LOCAL,
    LAN
}

@Composable
internal fun rememberTournamentSurfaceColors(): TournamentSurfaceColors {
    val isDark = LocalJamBaziIsDarkTheme.current
    return remember(isDark) {
        if (isDark) {
            TournamentSurfaceColors(
                background = Color(0xFF0B101B),
                card = Color(0xFF141C2E),
                cardInner = Color(0xFF0E1524),
                border = Color(0xFF283552),
                primaryText = Color(0xFFF6F7FB),
                secondaryText = Color(0xFFB5C0D6),
                goldAccent = TournamentPalette.GoldAccent,
                goldRich = TournamentPalette.GoldRich,
                goldTextOnFill = Color(0xFF1A1405),
                emeraldAccent = TournamentPalette.EmeraldAccent,
                emeraldSoft = Color(0xFF12382D),
                silverAccent = TournamentPalette.SilverAccent,
                bronzeAccent = TournamentPalette.BronzeAccent,
                isDark = true
            )
        } else {
            TournamentSurfaceColors(
                background = Color(0xFFF6F1E7),
                card = Color(0xFFFFFDF9),
                cardInner = Color(0xFFF0E9DB),
                border = Color(0xFFD5C8AE),
                primaryText = Color(0xFF1D1A14),
                secondaryText = Color(0xFF5D5342),
                goldAccent = Color(0xFF9A6B00),
                goldRich = Color(0xFFD99714),
                goldTextOnFill = Color(0xFF1D1606),
                emeraldAccent = Color(0xFF0F7659),
                emeraldSoft = Color(0xFFDDF3EB),
                silverAccent = Color(0xFF5A6577),
                bronzeAccent = Color(0xFF9C5E2B),
                isDark = false
            )
        }
    }
}

internal data class TournamentSurfaceColors(
    val background: Color,
    val card: Color,
    val cardInner: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val goldAccent: Color,
    val goldRich: Color,
    val goldTextOnFill: Color,
    val emeraldAccent: Color,
    val emeraldSoft: Color,
    val silverAccent: Color,
    val bronzeAccent: Color,
    val isDark: Boolean
)

/**
 * سوییچر دوحالته و لمسی بالای صفحه جام دورهمی (بدون shadowElevation).
 * در RTL: سمت راست «جام روی یک گوشی» (پیش‌فرض)، سمت چپ «جام شبکه محلی».
 */
@Composable
fun TournamentModeSwitcher(
    selectedTab: TournamentModeTab,
    onSelectTab: (TournamentModeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberTournamentSurfaceColors()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tournament_mode_switcher"),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardInner,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TournamentModeTabPill(
                label = "جام روی یک گوشی",
                icon = Icons.Filled.PhoneAndroid,
                selected = selectedTab == TournamentModeTab.LOCAL,
                colors = colors,
                onClick = { onSelectTab(TournamentModeTab.LOCAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tournament_mode_tab_local")
            )
            TournamentModeTabPill(
                label = "جام شبکه محلی",
                icon = Icons.Filled.Wifi,
                selected = selectedTab == TournamentModeTab.LAN,
                colors = colors,
                onClick = { onSelectTab(TournamentModeTab.LAN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tournament_mode_tab_lan")
            )
        }
    }
}

@Composable
private fun TournamentModeTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    colors: TournamentSurfaceColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.goldRich else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.55f)) else null,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.goldTextOnFill else colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.goldTextOnFill else colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * پنل کامل پیکربندی و شروع «جام شبکه محلی» با همان گزینه‌های جام تک‌گوشی
 * روی تمامی ۲۴ بازی قابل اجرا در شبکه محلی + دکمه‌های «ساخت اتاق جام» و «پیوستن به اتاق جام».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanTournamentSetupContent(
    onCreateLanTournamentRoom: (LanTournamentState) -> Unit,
    onJoinLanTournamentRoom: () -> Unit,
    modifier: Modifier = Modifier,
    availableGames: List<GameMetadata> = remember { DefaultGameRegistry.create().catalogGames() },
    errorMessageFa: String? = null,
    isBusy: Boolean = false,
    initialLineupSeed: Long? = null
) {
    val colors = rememberTournamentSurfaceColors()
    var title by remember { mutableStateOf(LanTournamentState.DEFAULT_TITLE_FA) }
    var legCount by remember { mutableIntStateOf(3) }
    var scoringPreset by remember { mutableStateOf(TournamentScoringPreset.CLASSIC_PODIUM) }
    val lineup = remember(availableGames) {
        mutableStateListOf<String>().apply {
            if (availableGames.isNotEmpty()) {
                addAll(
                    LanTournamentEngine.generateRecommendedLineup(
                        availableGames = availableGames,
                        legCount = legCount,
                        seed = initialLineupSeed
                    )
                )
            }
        }
    }
    var editingLegIndex by remember { mutableStateOf<Int?>(null) }
    var localErrorFa by remember { mutableStateOf<String?>(null) }

    val gamesById = remember(availableGames) { availableGames.associateBy { it.id } }

    fun adjustLegCount(target: Int) {
        legCount = target
        while (lineup.size > target) {
            lineup.removeAt(lineup.lastIndex)
        }
        while (lineup.size < target && availableGames.isNotEmpty()) {
            val prev = lineup.lastOrNull()
            val next = availableGames.firstOrNull { it.id != prev && it.id !in lineup }?.id
                ?: availableGames.firstOrNull { it.id != prev }?.id
                ?: availableGames.first().id
            lineup.add(next)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lan_tournament_setup_content"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // عنوان جام
        LanSectionCard(title = "عنوان جام شبکه محلی", colors = colors) {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= LanTournamentEngine.MAX_TITLE_LENGTH) title = it },
                singleLine = true,
                placeholder = { Text(LanTournamentState.DEFAULT_TITLE_FA) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                    focusedBorderColor = colors.goldAccent,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.goldAccent,
                    unfocusedLabelColor = colors.secondaryText,
                    cursorColor = colors.goldAccent,
                    focusedContainerColor = colors.cardInner,
                    unfocusedContainerColor = colors.cardInner
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lan_tournament_title_input")
            )
            Text(
                text = "این جام روی شبکه محلی (وای‌فای / هات‌اسپات / بلوتوث) با حضور دوستان روی گوشی‌های مختلف برگزار می‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
        }

        // قالب و امتیازدهی
        LanSectionCard(title = "قالب و امتیازدهی", colors = colors) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "تعداد مراحل جام:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (LanTournamentEngine.MIN_LEGS..LanTournamentEngine.MAX_LEGS).forEach { count ->
                        val selected = count == legCount
                        Surface(
                            onClick = { adjustLegCount(count) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.goldRich.copy(alpha = 0.24f) else colors.cardInner,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.goldAccent else colors.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("lan_tournament_leg_count_$count")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${PersianDigits.format(count)} بازی",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.goldAccent else colors.primaryText
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "روش امتیازدهی:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText
                )
                TournamentScoringPreset.entries.forEach { preset ->
                    val selected = preset == scoringPreset
                    Surface(
                        onClick = { scoringPreset = preset },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.emeraldSoft else colors.cardInner,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.emeraldAccent else colors.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("lan_tournament_preset_${preset.wireCode}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.emeraldAccent else colors.border),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (colors.isDark) Color(0xFF071310) else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.titleFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = preset.descriptionFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // چیدمان مراحل جام across ALL LAN games
        LanSectionCard(
            title = "چیدمان مراحل جام",
            subtitle = "${PersianDigits.format(availableGames.size)} بازی شبکه محلی",
            colors = colors
        ) {
            OutlinedButton(
                onClick = {
                    if (availableGames.isNotEmpty()) {
                        val next = LanTournamentEngine.generateRecommendedLineup(
                            availableGames = availableGames,
                            legCount = legCount
                        )
                        lineup.clear()
                        lineup.addAll(next)
                    }
                },
                border = BorderStroke(1.dp, colors.emeraldAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("lan_tournament_shuffle_lineup_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = colors.emeraldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "چیدمان تصادفی هوشمند",
                    color = colors.emeraldAccent,
                    fontWeight = FontWeight.Bold
                )
            }

            lineup.forEachIndexed { idx, gameId ->
                val meta = gamesById[gameId]
                val titleFa = meta?.titleFa ?: tournamentGameTitleFa(gameId)
                val rangeLabel = meta?.let {
                    PersianDigits.formatPlayerRange(it.playerLimit.minPlayers, it.playerLimit.maxPlayers)
                } ?: tournamentGameCategoryLabelFa(gameId)
                Surface(
                    onClick = { editingLegIndex = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardInner,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("lan_tournament_leg_slot_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.goldRich.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PersianDigits.format(idx + 1),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent
                            )
                        }
                        Icon(
                            imageVector = tournamentGameIcon(gameId),
                            contentDescription = null,
                            tint = colors.emeraldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleFa,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lanCategoryLabelFa(meta?.category)} • $rangeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "تغییر بازی مرحله",
                            tint = colors.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        val effectiveErr = localErrorFa ?: errorMessageFa
        if (!effectiveErr.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lan_tournament_error_banner")
            ) {
                Text(
                    text = effectiveErr,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        // دکمه‌های دوگانه اتصال شبکه محلی (دقیقاً بالای هم، بدون سایه)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val chosen = lineup.toList()
                    if (chosen.size < LanTournamentEngine.MIN_LEGS) {
                        localErrorFa = "حداقل ۲ بازی برای شروع جام شبکه محلی انتخاب کنید."
                        return@Button
                    }
                    localErrorFa = null
                    val state = LanTournamentEngine.createTournament(
                        titleFa = title,
                        gameIds = chosen,
                        scoringPreset = scoringPreset,
                        tournamentId = "lantour_${UUID.randomUUID().toString().take(8)}"
                    )
                    onCreateLanTournamentRoom(state)
                },
                enabled = !isBusy && availableGames.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.goldRich,
                    contentColor = colors.goldTextOnFill
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("lan_tournament_create_room_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBusy) "در حال ساخت اتاق جام..." else "ساخت اتاق جام",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onJoinLanTournamentRoom,
                enabled = !isBusy,
                border = BorderStroke(1.5.dp, colors.emeraldAccent.copy(alpha = 0.72f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("lan_tournament_join_room_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Login,
                    contentDescription = null,
                    tint = colors.emeraldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "پیوستن به اتاق جام",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.emeraldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val swapIdx = editingLegIndex
    if (swapIdx != null && swapIdx in lineup.indices) {
        val currentGameId = lineup[swapIdx]
        AlertDialog(
            onDismissRequest = { editingLegIndex = null },
            modifier = Modifier.testTag("lan_tournament_game_picker_dialog"),
            containerColor = colors.card,
            titleContentColor = colors.primaryText,
            textContentColor = colors.primaryText,
            title = {
                Text(
                    text = "انتخاب بازی مرحله ${PersianDigits.format(swapIdx + 1)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "همه ${PersianDigits.format(availableGames.size)} بازی قابل اجرا در شبکه محلی به همراه محدوده نفرات:",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    availableGames.forEach { meta ->
                        val isCurrent = meta.id == currentGameId
                        val rangeLabel = PersianDigits.formatPlayerRange(
                            meta.playerLimit.minPlayers,
                            meta.playerLimit.maxPlayers
                        )
                        Surface(
                            onClick = {
                                lineup[swapIdx] = meta.id
                                editingLegIndex = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) colors.emeraldSoft else colors.cardInner,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) colors.emeraldAccent else colors.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("lan_tournament_pick_game_${meta.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = tournamentGameIcon(meta.id),
                                    contentDescription = null,
                                    tint = if (isCurrent) colors.emeraldAccent else colors.goldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meta.titleFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "${lanCategoryLabelFa(meta.category)} • $rangeLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = colors.emeraldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { editingLegIndex = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بستن", color = colors.secondaryText)
                }
            }
        )
    }
}

/**
 * بنر زنده «جام شبکه محلی» در بالای `RoomLobbyScreen` (بدون shadowElevation، سازگار با روشن و تیره).
 */
@Composable
fun LanTournamentLobbyBanner(
    tournament: LanTournamentState,
    roomParticipants: Collection<RoomParticipant>,
    availableGames: List<GameMetadata>,
    canManageTournament: Boolean,
    onAdvanceNextGame: () -> Unit,
    onStartNewTournamentInRoom: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberTournamentSurfaceColors()
    val gamesById = remember(availableGames) { availableGames.associateBy { it.id } }
    val standings = remember(tournament, roomParticipants) {
        LanTournamentEngine.computeStandings(tournament, roomParticipants)
    }
    var standingsExpanded by remember { mutableStateOf(false) }

    val currentGameId = tournament.currentGameId.orEmpty()
    val currentGameTitle = gamesById[currentGameId]?.titleFa ?: tournamentGameTitleFa(currentGameId)

    if (tournament.isFinished) {
        GrandLanTournamentPodiumCard(
            tournament = tournament,
            standings = standings,
            gamesById = gamesById,
            canManageTournament = canManageTournament,
            onStartNewTournamentInRoom = onStartNewTournamentInRoom,
            onNavigateHome = onNavigateHome,
            modifier = modifier.testTag("lan_tournament_lobby_podium")
        )
        return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lan_tournament_lobby_banner"),
        shape = RoundedCornerShape(20.dp),
        color = colors.card,
        border = BorderStroke(1.5.dp, colors.goldAccent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            colors.emeraldSoft.copy(alpha = if (colors.isDark) 0.72f else 0.45f),
                            colors.card,
                            colors.goldRich.copy(alpha = if (colors.isDark) 0.14f else 0.12f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.goldRich.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = colors.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tournament.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("lan_tournament_lobby_title")
                        )
                        Text(
                            text = "بازی ${PersianDigits.format(tournament.currentGameIndex + 1)} از ${PersianDigits.format(tournament.gameIds.size)} • $currentGameTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colors.emeraldSoft,
                    border = BorderStroke(1.dp, colors.emeraldAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = tournament.scoringPreset.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.emeraldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // پیل‌های افقی مراحل جام (انجام‌شده / فعلی / پیش‌رو)
            val completedSet = tournament.completedLegIndices
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tournament.gameIds.forEachIndexed { idx, gId ->
                    val isDone = idx in completedSet
                    val isCurrent = idx == tournament.currentGameIndex && !isDone
                    val gTitle = gamesById[gId]?.titleFa ?: tournamentGameTitleFa(gId)
                    val prefix = when {
                        isDone -> "✓ "
                        isCurrent -> "▶ "
                        else -> "${PersianDigits.format(idx + 1)}. "
                    }
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isDone -> colors.emeraldSoft
                            isCurrent -> colors.goldRich.copy(alpha = 0.24f)
                            else -> colors.cardInner
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = when {
                                isDone -> colors.emeraldAccent.copy(alpha = 0.65f)
                                isCurrent -> colors.goldAccent
                                else -> colors.border
                            }
                        ),
                        modifier = Modifier.testTag("lan_tournament_lineup_pill_$idx")
                    ) {
                        Text(
                            text = "$prefix$gTitle",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent || isDone) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isDone -> colors.emeraldAccent
                                isCurrent -> colors.goldAccent
                                else -> colors.secondaryText
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // اگر مرحله فعلی تمام شده و مرحله بعدی آماده است
            if (tournament.isCurrentLegCompleted && tournament.hasNextGame) {
                val nextTitle = tournament.nextGameId?.let { gamesById[it]?.titleFa ?: tournamentGameTitleFa(it) }.orEmpty()
                if (canManageTournament) {
                    Button(
                        onClick = onAdvanceNextGame,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.goldRich,
                            contentColor = colors.goldTextOnFill
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lan_tournament_next_game_lobby_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "بازی بعدی جام: $nextTitle",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "در انتظار میزبان برای رفتن به بازی بعدی ($nextTitle)...",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            // کشوی بازشونده جدول امتیازات لحظه‌ای جام
            Surface(
                onClick = { standingsExpanded = !standingsExpanded },
                shape = RoundedCornerShape(12.dp),
                color = colors.cardInner,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("lan_tournament_standings_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "جدول امتیازات لحظه‌ای جام (${PersianDigits.format(standings.size)} نفر)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Icon(
                        imageVector = if (standingsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = colors.goldAccent
                    )
                }
            }

            AnimatedVisibility(
                visible = standingsExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                LanStandingsMiniTable(
                    standings = standings,
                    colors = colors,
                    modifier = Modifier.testTag("lan_tournament_standings_list")
                )
            }
        }
    }
}

/**
 * کارت جمع‌وجور پس از پایان یک مسابقه در حالت جام شبکه محلی (روی مودال سکوی قهرمانی).
 */
@Composable
fun LanTournamentPostMatchCard(
    tournament: LanTournamentState,
    roomParticipants: Collection<RoomParticipant>,
    availableGames: List<GameMetadata>,
    canManageTournament: Boolean,
    onAdvanceNextGame: () -> Unit,
    onStartNewTournamentInRoom: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberTournamentSurfaceColors()
    val gamesById = remember(availableGames) { availableGames.associateBy { it.id } }
    val standings = remember(tournament, roomParticipants) {
        LanTournamentEngine.computeStandings(tournament, roomParticipants)
    }

    if (tournament.isFinished) {
        GrandLanTournamentPodiumCard(
            tournament = tournament,
            standings = standings,
            gamesById = gamesById,
            canManageTournament = canManageTournament,
            onStartNewTournamentInRoom = onStartNewTournamentInRoom,
            onNavigateHome = onNavigateHome,
            modifier = modifier
        )
        return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lan_tournament_post_match_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.5.dp, colors.goldAccent.copy(alpha = 0.7f))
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
                    text = "${tournament.titleFa} • امتیازات کل",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.goldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${PersianDigits.format(tournament.completedMatchResults.size)} از ${PersianDigits.format(tournament.gameIds.size)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }

            LanStandingsMiniTable(standings = standings, colors = colors)

            if (tournament.hasNextGame) {
                val nextTitle = tournament.nextGameId?.let { gamesById[it]?.titleFa ?: tournamentGameTitleFa(it) }.orEmpty()
                if (canManageTournament) {
                    Button(
                        onClick = onAdvanceNextGame,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.goldRich,
                            contentColor = colors.goldTextOnFill
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("lan_tournament_next_game_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "بازی بعدی جام: $nextTitle",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "در انتظار میزبان برای شروع بازی بعدی جام ($nextTitle)...",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * سکوی قهرمانی نهایی «جام شبکه محلی» پس از اتمام تمام مراحل جام.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrandLanTournamentPodiumCard(
    tournament: LanTournamentState,
    standings: List<LanTournamentStandingRow>,
    gamesById: Map<String, GameMetadata>,
    canManageTournament: Boolean,
    onStartNewTournamentInRoom: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberTournamentSurfaceColors()
    val first = standings.filter { it.rank == 1 }
    val second = standings.filter { it.rank == 2 }
    val third = standings.filter { it.rank == 3 }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lan_tournament_grand_podium"),
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(1.5.dp, colors.goldAccent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.goldRich.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                            colors.card,
                            colors.emeraldSoft.copy(alpha = if (colors.isDark) 0.55f else 0.40f)
                        )
                    )
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.goldRich.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "جام قهرمانی شبکه محلی",
                    tint = colors.goldAccent,
                    modifier = Modifier.size(32.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "سکوی قهرمانی جام شبکه محلی",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.goldAccent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = tournament.titleFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center
                )
            }

            if (first.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.goldRich.copy(alpha = 0.20f),
                    border = BorderStroke(1.5.dp, colors.goldAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "مقام ۱ • ${PersianDigits.format(first.first().totalPoints)} امتیاز",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.goldAccent
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            first.forEach { row ->
                                Text(
                                    text = row.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                }
            }

            if (second.isNotEmpty() || third.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (second.isNotEmpty()) {
                        LanPodiumSubCard(
                            rankLabel = "مقام ۲",
                            names = second.joinToString(" و ") { it.displayName },
                            points = second.first().totalPoints,
                            accent = colors.silverAccent,
                            colors = colors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (third.isNotEmpty()) {
                        LanPodiumSubCard(
                            rankLabel = "مقام ۳",
                            names = third.joinToString(" و ") { it.displayName },
                            points = third.first().totalPoints,
                            accent = colors.bronzeAccent,
                            colors = colors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // خلاصه مراحل انجام‌شده
            if (tournament.completedMatchResults.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "نتیجه هر مرحله:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondaryText
                    )
                    tournament.completedMatchResults.sortedBy { it.legIndex }.forEach { res ->
                        val gTitle = gamesById[res.gameId]?.titleFa ?: tournamentGameTitleFa(res.gameId)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.cardInner,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.emeraldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${PersianDigits.format(res.legIndex + 1)}. $gTitle",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = res.summaryNoteFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.emeraldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canManageTournament) {
                    Button(
                        onClick = onStartNewTournamentInRoom,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.goldRich,
                            contentColor = colors.goldTextOnFill
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("lan_tournament_new_in_room_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "جام جدید در همین اتاق",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onNavigateHome,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lan_tournament_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "بازگشت به خانه",
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun LanStandingsMiniTable(
    standings: List<LanTournamentStandingRow>,
    colors: TournamentSurfaceColors,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        standings.forEach { row ->
            val rankColor = when (row.rank) {
                1 -> colors.goldAccent
                2 -> colors.silverAccent
                3 -> colors.bronzeAccent
                else -> colors.secondaryText
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (row.rank == 1) colors.goldRich.copy(alpha = 0.14f) else colors.cardInner,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (row.rank == 1) colors.goldAccent.copy(alpha = 0.5f) else colors.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lan_tournament_standing_row_${row.playerId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(rankColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianDigits.format(row.rank),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = rankColor
                        )
                    }
                    Text(
                        text = row.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${PersianDigits.format(row.totalPoints)} امتیاز",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.emeraldAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun LanPodiumSubCard(
    rankLabel: String,
    names: String,
    points: Int,
    accent: Color,
    colors: TournamentSurfaceColors,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.cardInner,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(rankLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
            Text(
                text = names,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${PersianDigits.format(points)} امتیاز",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
        }
    }
}

@Composable
private fun LanSectionCard(
    title: String,
    colors: TournamentSurfaceColors,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border)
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
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.goldAccent
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            content()
        }
    }
}

private fun lanCategoryLabelFa(category: GameCategory?): String = when (category) {
    GameCategory.CARD -> "کارتی"
    GameCategory.STRATEGY -> "فکری و صفحه‌ای"
    GameCategory.WORD -> "کلمه و تیمی"
    GameCategory.HIDDEN_ROLE -> "استنتاج و نقش"
    GameCategory.PARTY_ACTION -> "هیجانی دورهمی"
    null -> "بازی شبکه محلی"
}
