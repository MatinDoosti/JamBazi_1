package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.SafeGameArtworkImage
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellTightTextStyle

/**
 * بخش «میزهای آماده من» در صفحه اصلی:
 * وقتی کاربر میزی ذخیره کرده باشد کارت‌های افقی تک‌لمسی نمایش می‌دهد،
 * و در حالت خالی ۳ قالب آماده پیشنهادی برای شروع و ذخیره فوری ارائه می‌کند.
 */
@Composable
fun SavedTablesHomeSection(
    savedTables: List<SavedTablePreset>,
    catalogGames: List<GameMetadata>,
    onLaunchTable: (SavedTablePreset) -> Unit,
    onDeleteTable: (Long) -> Unit,
    onSaveStarterTemplate: (SavedTablePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val gameLookup = remember(catalogGames) { catalogGames.associateBy { it.id } }
    val showStarters = savedTables.isEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_saved_tables_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AppShellSalonPalette.BrassMid.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmarks,
                        contentDescription = null,
                        tint = AppShellSalonPalette.BrassBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column {
                    Text(
                        text = "میزهای آماده من",
                        style = shellTightTextStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.Black,
                        color = AppShellSalonPalette.IvoryText
                    )
                    Text(
                        text = if (showStarters) {
                            "قالب‌های پیشنهادی برای شروع فوری با یک لمس"
                        } else {
                            "${PersianDigits.format(savedTables.size)} میز ذخیره‌شده آماده اجرا"
                        },
                        style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                        color = AppShellSalonPalette.MutedCream
                    )
                }
            }
        }

        val itemsToDisplay = if (showStarters) SavedTableSummaryBuilder.STARTER_TEMPLATES else savedTables
        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(if (showStarters) 8.dp else 10.dp),
            modifier = Modifier.testTag(
                if (showStarters) "home_starter_templates_row" else "home_saved_tables_row"
            )
        ) {
            items(itemsToDisplay, key = { "${it.isStarterTemplate}_${it.id}_${it.gameId}" }) { table ->
                if (showStarters) {
                    CompactStarterTemplateCard(
                        table = table,
                        gameMeta = gameLookup[table.gameId],
                        onLaunch = { onLaunchTable(table) },
                        onSaveStarter = { onSaveStarterTemplate(table) }
                    )
                } else {
                    SavedTableCard(
                        table = table,
                        gameMeta = gameLookup[table.gameId],
                        onLaunch = { onLaunchTable(table) },
                        onDelete = if (table.id > 0L) {
                            { onDeleteTable(table.id) }
                        } else null,
                        onSaveStarter = null
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStarterTemplateCard(
    table: SavedTablePreset,
    gameMeta: GameMetadata?,
    onLaunch: () -> Unit,
    onSaveStarter: () -> Unit
) {
    val gameTitle = gameMeta?.titleFa ?: table.gameId
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AppShellSalonPalette.WalnutPanel,
        contentColor = AppShellSalonPalette.IvoryText,
        border = BorderStroke(1.dp, shellBrassBorderBrush(0.62f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .heightIn(min = 56.dp)
            .testTag("starter_table_card_${table.gameId}")
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            AppShellSalonPalette.WalnutPanel,
                            AppShellSalonPalette.WalnutInner
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (gameMeta != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AppShellSalonPalette.WalnutDeep,
                    modifier = Modifier.size(36.dp)
                ) {
                    SafeGameArtworkImage(
                        cardImageRes = gameMeta.cardImageRes,
                        contentDescription = gameTitle,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = table.tableNameFa,
                    style = shellTightTextStyle(MaterialTheme.typography.labelMedium),
                    fontWeight = FontWeight.Bold,
                    color = AppShellSalonPalette.IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${table.playMode.labelFa} • ${shellBidiIsolate(PersianDigits.format(table.playerCount))} نفر",
                    style = shellTightTextStyle(MaterialTheme.typography.labelSmall, tabularNums = true),
                    color = AppShellSalonPalette.MutedCream,
                    maxLines = 1
                )
            }
            Button(
                onClick = onLaunch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppShellSalonPalette.BrassBright,
                    contentColor = AppShellSalonPalette.WalnutDeep
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("launch_starter_table_${table.gameId}")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("شروع", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            IconButton(
                onClick = onSaveStarter,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("save_starter_table_${table.gameId}")
            ) {
                Icon(
                    imageVector = Icons.Filled.BookmarkAdd,
                    contentDescription = "ذخیره در میزهای آماده",
                    tint = AppShellSalonPalette.BrassBright,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedTableCard(
    table: SavedTablePreset,
    gameMeta: GameMetadata?,
    onLaunch: () -> Unit,
    onDelete: (() -> Unit)?,
    onSaveStarter: (() -> Unit)?
) {
    val gameTitle = gameMeta?.titleFa ?: table.gameId
    val chips = remember(table) {
        SavedTableSummaryBuilder.ruleSummaryChips(
            gameId = table.gameId,
            rawEntries = table.gameConfigEntries,
            botDifficulty = table.botDifficulty,
            botCount = table.botCount,
            activePlayerCount = table.playerCount
        ).take(2)
    }
    val modeIcon = when (table.playMode) {
        SavedTablePlayMode.SOLO_AI -> Icons.Filled.SmartToy
        SavedTablePlayMode.PASS_AND_PLAY -> Icons.Filled.PhoneAndroid
        SavedTablePlayMode.LAN_HOST -> Icons.Filled.Wifi
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AppShellSalonPalette.WalnutPanel,
        contentColor = AppShellSalonPalette.IvoryText,
        border = BorderStroke(
            width = if (table.isStarterTemplate) 1.dp else 1.25.dp,
            brush = shellBrassBorderBrush(if (table.isStarterTemplate) 0.55f else 0.82f)
        ),
        shadowElevation = 4.dp,
        modifier = Modifier
            .width(244.dp)
            .testTag(
                if (table.isStarterTemplate) "starter_table_card_${table.gameId}"
                else "saved_table_card_${table.id}"
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AppShellSalonPalette.WalnutPanel,
                            AppShellSalonPalette.WalnutInner
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (gameMeta != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AppShellSalonPalette.WalnutDeep,
                        border = BorderStroke(1.dp, shellBrassBorderBrush(0.65f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        SafeGameArtworkImage(
                            cardImageRes = gameMeta.cardImageRes,
                            contentDescription = gameTitle,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AppShellSalonPalette.WalnutDeep,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = AppShellSalonPalette.BrassBright
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = table.tableNameFa,
                        style = shellTightTextStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.Bold,
                        color = AppShellSalonPalette.IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = null,
                            tint = AppShellSalonPalette.BrassBright,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${table.playMode.labelFa} • ${shellBidiIsolate(PersianDigits.format(table.playerCount))} نفر",
                            style = shellTightTextStyle(MaterialTheme.typography.labelSmall, tabularNums = true),
                            color = AppShellSalonPalette.MutedCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_saved_table_${table.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف ${table.tableNameFa}",
                            tint = AppShellSalonPalette.MutedCream.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (chips.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    chips.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AppShellSalonPalette.WalnutDeep.copy(alpha = 0.7f),
                            border = BorderStroke(0.7.dp, AppShellSalonPalette.BrassMid.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = chip,
                                style = shellTightTextStyle(MaterialTheme.typography.labelSmall, tabularNums = true),
                                color = AppShellSalonPalette.MutedCream,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLaunch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppShellSalonPalette.BrassBright,
                        contentColor = AppShellSalonPalette.WalnutDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(
                            if (table.isStarterTemplate) "launch_starter_table_${table.gameId}"
                            else "launch_saved_table_${table.id}"
                        )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("شروع", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                if (onSaveStarter != null) {
                    OutlinedButton(
                        onClick = onSaveStarter,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AppShellSalonPalette.BrassBright
                        ),
                        border = BorderStroke(1.dp, AppShellSalonPalette.BrassBright.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("save_starter_table_${table.gameId}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = "ذخیره در میزهای آماده",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
