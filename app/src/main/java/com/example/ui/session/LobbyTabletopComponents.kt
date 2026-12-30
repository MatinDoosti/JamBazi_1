package com.example.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.governance.ParticipantStatus
import com.example.governance.RoomParticipant
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.SafeGameArtworkImage
import com.example.ui.components.shellAccentColor
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellBrassBorderColor
import com.example.ui.components.shellInnerColor
import com.example.ui.components.shellOverlayColor
import com.example.ui.components.shellPanelColor
import com.example.ui.components.shellPrimaryTextColor
import com.example.ui.components.shellSalonColorScheme
import com.example.ui.components.shellSecondaryTextColor
import com.example.ui.components.shellTightTextStyle
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * کارت ویژه بازی فعال در لابی (طراحی میز گردو و برنج):
 * کاور بازی، دسته‌بندی، ظرفیت صندلی‌ها، برچسب‌های زنده قوانین و دکمه‌های اقدام میزبان.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyActiveGameSpotlightCard(
    gameMeta: GameMetadata?,
    fallbackTitleFa: String,
    seatedCount: Int,
    maxPlayers: Int,
    ruleChips: List<String>,
    canEditSettings: Boolean,
    showRulesButton: Boolean,
    rulesButtonTestTag: String,
    onOpenGameSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onChangeGameClick: (() -> Unit)? = null,
    onSaveCurrentAsTable: ((tableNameFa: String) -> Unit)? = null,
    summaryContent: (@Composable () -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    val titleFa = gameMeta?.titleFa ?: fallbackTitleFa
    val defaultName = remember(gameMeta?.id, titleFa, seatedCount) {
        SavedTableSummaryBuilder.defaultTableNameFa(
            gameId = gameMeta?.id ?: fallbackTitleFa,
            gameTitleFa = titleFa,
            playMode = SavedTablePlayMode.LAN_HOST,
            playerCount = seatedCount.coerceAtLeast(1)
        )
    }

    val isDark = LocalJamBaziIsDarkTheme.current
    val panelColor = shellPanelColor()
    val innerColor = shellInnerColor()
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
    val accentColor = shellAccentColor()

    MaterialTheme(
        colorScheme = remember(isDark) { shellSalonColorScheme(isDark) },
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
    val badgeBg = if (isDark) Color(0xFF140D09).copy(alpha = 0.72f) else innerColor
    val pillBg = if (isDark) Color(0xFF140D09).copy(alpha = 0.65f) else innerColor
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_active_game_spotlight"),
        shape = RoundedCornerShape(22.dp),
        color = panelColor,
        contentColor = primaryText,
        border = BorderStroke(1.3.dp, shellBrassBorderBrush(0.86f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(panelColor, innerColor)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (gameMeta != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = innerColor,
                        border = BorderStroke(1.2.dp, shellBrassBorderBrush(0.75f)),
                        modifier = Modifier.size(66.dp)
                    ) {
                        SafeGameArtworkImage(
                            cardImageRes = gameMeta.cardImageRes,
                            contentDescription = titleFa,
                            modifier = Modifier.size(66.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = innerColor,
                        border = BorderStroke(1.2.dp, shellBrassBorderBrush(0.75f)),
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (gameMeta != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accentColor.copy(alpha = if (isDark) 0.18f else 0.14f),
                                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = gameMeta.category.titleFa,
                                    style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg,
                            border = BorderStroke(0.8.dp, secondaryText.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "${shellBidiIsolate(PersianDigits.format(seatedCount))}/${shellBidiIsolate(PersianDigits.format(maxPlayers))} نفر",
                                style = shellTightTextStyle(MaterialTheme.typography.labelSmall, tabularNums = true),
                                color = primaryText,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = titleFa,
                        style = shellTightTextStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Black,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summaryContent != null) {
                        summaryContent()
                    }
                }
            }

            if (ruleChips.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ruleChips.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pillBg,
                            border = BorderStroke(0.8.dp, shellBrassBorderColor(0.42f))
                        ) {
                            Text(
                                text = chip,
                                style = shellTightTextStyle(MaterialTheme.typography.labelSmall, tabularNums = true),
                                color = secondaryText,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showRulesButton) {
                    FilledTonalButton(
                        onClick = onOpenGameSettings,
                        enabled = canEditSettings,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            disabledContentColor = secondaryText.copy(alpha = 0.6f)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(rulesButtonTestTag)
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تنظیمات قوانین اتاق",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (onChangeGameClick != null) {
                    OutlinedButton(
                        onClick = onChangeGameClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = primaryText
                        ),
                        border = BorderStroke(1.dp, shellBrassBorderColor(0.6f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lobby_spotlight_change_game_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تغییر بازی",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                if (onSaveCurrentAsTable != null) {
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = accentColor
                        ),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lobby_save_as_table_button")
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ذخیره به‌عنوان میز",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (footerContent != null) {
                footerContent()
            }
        }
    }
    }

    if (showSaveDialog && onSaveCurrentAsTable != null) {
        SaveRoomAsTableDialog(
            defaultNameFa = defaultName,
            onConfirm = { chosenName ->
                onSaveCurrentAsTable(chosenName)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }
}

@Composable
private fun SaveRoomAsTableDialog(
    defaultNameFa: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(defaultNameFa) { mutableStateOf(defaultNameFa) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val overlayColor = shellOverlayColor()
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()
    val accentColor = shellAccentColor()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = overlayColor,
        titleContentColor = accentColor,
        textContentColor = primaryText,
        modifier = Modifier.testTag("lobby_save_table_dialog"),
        title = { Text("ذخیره به‌عنوان میز آماده", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "این تنظیمات در بخش «میزهای آماده من» صفحه اصلی برای شروع تک‌لمسی ذخیره می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryText
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it.take(40)
                        nameError = null
                    },
                    singleLine = true,
                    label = { Text("نام میز") },
                    isError = nameError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_save_table_name_input")
                )
                if (nameError != null) {
                    Text(
                        text = nameError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isEmpty()) {
                        nameError = "لطفاً یک نام فارسی برای میز بنویسید."
                    } else {
                        onConfirm(trimmed)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lobby_save_table_confirm_button")
            ) {
                Text("ذخیره میز", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = secondaryText)
            }
        }
    )
}

/**
 * نوار جمع‌شونده بارگذاری میزهای ذخیره‌شده در لابی برای میزبان.
 */
@Composable
fun LobbySavedTablesStrip(
    savedTables: List<SavedTablePreset>,
    availableGames: List<GameMetadata>,
    enabled: Boolean,
    onApplyTable: (SavedTablePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    if (savedTables.isEmpty() || !enabled) return
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_saved_tables_strip"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("lobby_saved_tables_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmarks,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "بارگذاری میز ذخیره (${PersianDigits.format(savedTables.size)})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "بستن" else "باز کردن"
                )
            }
            AnimatedVisibility(visible = expanded) {
                LazyRow(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savedTables, key = { it.id }) { table ->
                        val gameTitle = availableGames.firstOrNull { it.id == table.gameId }?.titleFa ?: table.gameId
                        Surface(
                            onClick = { onApplyTable(table) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lobby_load_saved_table_${table.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = table.tableNameFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$gameTitle • ${table.playMode.labelFa}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                    maxLines = 1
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
 * مدل یک جایگاه صندلی در شبکه ۲ ستونه میز لابی.
 */
sealed interface LobbySeatSlot {
    val stableKey: String

    data class Occupied(
        val participant: RoomParticipant,
        val avatarToken: String?,
        val isYou: Boolean,
        val isBot: Boolean,
        val isSasVerified: Boolean,
        val isHumanHost: Boolean,
        val isTechnicalLeader: Boolean,
        val canManagePlayer: Boolean,
        val canRemoveBot: Boolean
    ) : LobbySeatSlot {
        override val stableKey: String get() = "seat_${participant.playerId.value}"
    }

    data class EmptyInvite(val seatNumber: Int) : LobbySeatSlot {
        override val stableKey: String get() = "empty_seat_$seatNumber"
    }

    data class OverflowCount(val hiddenSeatsCount: Int) : LobbySeatSlot {
        override val stableKey: String get() = "overflow_seats_$hiddenSeatsCount"
    }
}

fun buildLobbySeatSlots(
    occupied: List<LobbySeatSlot.Occupied>,
    maxPlayers: Int,
    maxVisibleSlots: Int = 8
): List<LobbySeatSlot> {
    val clampedMax = maxPlayers.coerceAtLeast(occupied.size)
    val slots = mutableListOf<LobbySeatSlot>()
    slots.addAll(occupied)
    val remaining = (clampedMax - occupied.size).coerceAtLeast(0)
    val emptyBudget = (maxVisibleSlots - occupied.size).coerceAtLeast(0)
    if (remaining <= emptyBudget) {
        for (i in 1..remaining) {
            slots += LobbySeatSlot.EmptyInvite(occupied.size + i)
        }
    } else if (emptyBudget > 0) {
        val inviteSlots = (emptyBudget - 1).coerceAtLeast(0)
        for (i in 1..inviteSlots) {
            slots += LobbySeatSlot.EmptyInvite(occupied.size + i)
        }
        slots += LobbySeatSlot.OverflowCount(remaining - inviteSlots)
    } else if (remaining > 0) {
        slots += LobbySeatSlot.OverflowCount(remaining)
    }
    return slots
}

/**
 * کارت صندلی پر در شبکه ۲ ستونه میز لابی.
 * تگ `participant_row_<playerId>` و نشان `تأیید‌شده SAS` دقیقاً یک بار نمایش داده می‌شوند.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyOccupiedSeatCard(
    seat: LobbySeatSlot.Occupied,
    botDifficulty: BotDifficulty,
    onKick: () -> Unit,
    onTransferHost: () -> Unit,
    onRemoveBot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val participant = seat.participant
    val accentBorder = when {
        seat.isHumanHost -> shellAccentColor().copy(alpha = 0.85f)
        seat.isYou -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        participant.isReady -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("participant_row_${participant.playerId.value}"),
        shape = RoundedCornerShape(16.dp),
        color = if (seat.isYou) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(if (seat.isYou || seat.isHumanHost) 1.5.dp else 1.dp, accentBorder),
        shadowElevation = if (seat.isYou || seat.isHumanHost) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerAvatarBadge(
                    avatarToken = seat.avatarToken,
                    displayName = participant.displayName,
                    fallbackSeed = participant.playerId.value,
                    size = 40.dp,
                    isTurn = participant.isReady || seat.isHumanHost
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = participant.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (seat.isYou || seat.isHumanHost) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val connLabel = when (participant.status) {
                        ParticipantStatus.ACTIVE -> "متصل"
                        ParticipantStatus.DISCONNECTED -> "قطع ارتباط موقت"
                        ParticipantStatus.LEFT -> "خارج شده"
                        ParticipantStatus.KICKED -> "اخراج شده"
                    }
                    Text(
                        text = connLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (participant.status == ParticipantStatus.ACTIVE) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // وضعیت آمادگی
            Surface(
                shape = CircleShape,
                color = if (participant.isReady) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (participant.isReady) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = if (participant.isReady) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = if (participant.isReady) "آماده ✓" else "در انتظار",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (participant.isReady) FontWeight.Bold else FontWeight.Normal,
                        color = if (participant.isReady) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }

            // نشان‌های نقش و امنیت
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (seat.isYou) {
                    SeatMiniTag(label = "شما", highlight = true)
                }
                if (seat.isBot) {
                    SeatMiniTag(
                        label = "ربات • ${SavedTableSummaryBuilder.botDifficultyLabelFa(botDifficulty)}",
                        highlight = false,
                        icon = Icons.Filled.SmartToy
                    )
                }
                if (seat.isHumanHost) {
                    SeatMiniTag(label = "میزبان", highlight = true, icon = Icons.Filled.Star)
                }
                if (seat.isTechnicalLeader) {
                    SeatMiniTag(label = "هماهنگ‌کننده فنی", highlight = false, icon = Icons.Filled.Gavel)
                }
                if (seat.isSasVerified) {
                    SeatMiniTag(label = "تأیید‌شده SAS", highlight = true, icon = Icons.Filled.Shield)
                }
            }

            if (seat.canRemoveBot) {
                OutlinedButton(
                    onClick = onRemoveBot,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lobby_remove_bot_${participant.playerId.value}")
                ) {
                    Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("حذف ربات", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }

            if (seat.canManagePlayer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onTransferHost,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("transfer_host_${participant.playerId.value}")
                    ) {
                        Icon(
                            Icons.Filled.SwapHoriz,
                            contentDescription = "انتقال میزبانی",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = onKick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kick_player_${participant.playerId.value}")
                    ) {
                        Icon(
                            Icons.Filled.PersonRemove,
                            contentDescription = "اخراج",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * کارت صندلی خالی خط‌چین با دعوت مستقیم از طریق QR.
 */
@Composable
fun LobbyEmptySeatCard(
    seatNumber: Int,
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dashColor = shellBrassBorderColor(0.55f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                )
            }
            .clickable(onClick = onInviteClick)
            .padding(10.dp)
            .testTag("lobby_empty_seat_$seatNumber"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(shellAccentColor().copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = "دعوت با QR",
                    tint = shellAccentColor(),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "صندلی خالی",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "دعوت با QR",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LobbyOverflowSeatCard(
    hiddenSeatsCount: Int,
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onInviteClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, shellBrassBorderColor(0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .testTag("lobby_overflow_seats_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "+${PersianDigits.format(hiddenSeatsCount)}",
                style = shellTightTextStyle(MaterialTheme.typography.titleLarge, tabularNums = true),
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "صندلی خالی دیگر",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SeatMiniTag(
    label: String,
    highlight: Boolean,
    icon: ImageVector? = null
) {
    Surface(
        shape = CircleShape,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(11.dp),
                    tint = if (highlight) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
