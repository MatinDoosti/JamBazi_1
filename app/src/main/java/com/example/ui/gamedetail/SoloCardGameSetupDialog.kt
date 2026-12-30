package com.example.ui.gamedetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesGridPreset
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoMode
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellInnerColor
import com.example.ui.components.shellOverlayColor
import com.example.ui.components.shellPrimaryTextColor
import com.example.ui.components.shellSalonColorScheme
import com.example.ui.components.shellSecondaryTextColor
import com.example.ui.components.shellTightTextStyle
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره با هوش مصنوعی برای «هفت خبیث»، «اونو» و «نقطه و خط»
 * (بدون نیاز به وای‌فای، بلوتوث یا هات‌اسپات).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloCardGameSetupDialog(
    gameId: String,
    onStartSoloHaftKhabis: (botCount: Int, config: HaftKhabisConfig) -> Unit = { _, _ -> },
    onStartSoloUno: (botCount: Int, config: UnoConfig) -> Unit = { _, _ -> },
    onStartSoloDotsAndBoxes: (botCount: Int, config: DotsAndBoxesConfig) -> Unit = { _, _ -> },
    onSaveAsTable: ((SavedTablePreset) -> Unit)? = null,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onDismiss: () -> Unit
) {
    val haptics = rememberTabletopHaptics()
    val isUno = gameId == UnoConstants.GAME_ID
    val isDotsAndBoxes = gameId == DotsAndBoxesConstants.GAME_ID
    var botCount by remember(gameId) { mutableIntStateOf(if (isDotsAndBoxes) 1 else 3) }
    var hkMode by remember { mutableStateOf(HaftKhabisMode.STANDARD_IRANIAN) }
    var hkPenaltyLimit by remember { mutableIntStateOf(0) }
    var unoMode by remember { mutableStateOf(UnoMode.PARTY_STACKING) }
    var unoTargetScore by remember { mutableIntStateOf(0) }
    var dbGridPreset by remember { mutableStateOf(DotsAndBoxesGridPreset.STANDARD_5X5) }

    val dialogTag = when {
        isUno -> "solo_uno_dialog"
        isDotsAndBoxes -> "solo_dots_and_boxes_dialog"
        else -> "solo_haft_khabis_dialog"
    }

    val isDark = LocalJamBaziIsDarkTheme.current
    val dialogScheme = remember(isDark) { shellSalonColorScheme(isDark) }
    val overlayColor = shellOverlayColor()
    val innerColor = shellInnerColor()
    val primaryText = shellPrimaryTextColor()
    val secondaryText = shellSecondaryTextColor()

    MaterialTheme(
        colorScheme = dialogScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        val accentColor = MaterialTheme.colorScheme.primary
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 460.dp)
                    .testTag(dialogTag),
                shape = RoundedCornerShape(24.dp),
                color = overlayColor,
                contentColor = primaryText,
                border = BorderStroke(1.4.dp, shellBrassBorderBrush(0.85f)),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = innerColor,
                            border = BorderStroke(1.dp, shellBrassBorderBrush(0.75f))
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SmartToy,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                            }
                        }
                        Text(
                            text = when {
                                isUno -> "بازی تک‌نفره اونو با ربات"
                                isDotsAndBoxes -> "بازی تک‌نفره نقطه و خط با ربات"
                                else -> "بازی تک‌نفره هفت خبیث با ربات"
                            },
                            style = shellTightTextStyle(
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            ),
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "بدون نیاز به وای‌فای، بلوتوث یا هات‌اسپات؛ بلافاصله با هوش مصنوعی بازی کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText
                        )

                        Text(
                            text = "تعداد بازیکنان میز",
                            style = MaterialTheme.typography.titleSmall,
                            color = accentColor
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                1 to "۲ نفره\n(۱ ربات)",
                                2 to "۳ نفره\n(۲ ربات)",
                                3 to "۴ نفره\n(۳ ربات)"
                            ).forEach { (bots, label) ->
                                SoloCardOptionChip(
                                    label = label,
                                    selected = botCount == bots,
                                    onClick = {
                                        haptics.lightTap()
                                        botCount = bots
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("solo_card_${bots + 1}p_chip")
                                )
                            }
                        }

                        if (isDotsAndBoxes) {
                            Text(
                                text = "اندازه تخته نقطه و خط",
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DotsAndBoxesGridPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = dbGridPreset == preset,
                                        onClick = {
                                            haptics.lightTap()
                                            dbGridPreset = preset
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        label = {
                                            Text(
                                                text = "${preset.titleFa} (${shellBidiIsolate("${PersianDigits.format(preset.dotsPerSide)}×${PersianDigits.format(preset.dotsPerSide)}")})",
                                                style = shellTightTextStyle(
                                                    MaterialTheme.typography.labelSmall,
                                                    tabularNums = true
                                                ),
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("solo_db_grid_${preset.dotsPerSide}")
                                    )
                                }
                            }
                        } else if (isUno) {
                            Text(
                                text = "حالت بازی اونو",
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                UnoMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = unoMode == mode,
                                        onClick = {
                                            haptics.lightTap()
                                            unoMode = mode
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        label = {
                                            Text(
                                                text = mode.titleFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("solo_uno_mode_${mode.wireCode}")
                                    )
                                }
                            }

                            Text(
                                text = "امتیاز پایان بازی",
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 100, 250).forEach { target ->
                                    val label = if (target == 0) "تک‌دستی" else PersianDigits.format(target)
                                    SoloCardOptionChip(
                                        label = label,
                                        selected = unoTargetScore == target,
                                        onClick = {
                                            haptics.lightTap()
                                            unoTargetScore = target
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("solo_uno_target_$target")
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "قوانین هفت خبیث",
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    HaftKhabisMode.STANDARD_IRANIAN to "استاندارد ایرانی",
                                    HaftKhabisMode.FAMILY_SIMPLE to "ساده خانوادگی",
                                    HaftKhabisMode.NEGATIVE_POINTS to "چندراندی امتیازی"
                                ).forEach { (mode, title) ->
                                    FilterChip(
                                        selected = hkMode == mode,
                                        onClick = {
                                            haptics.lightTap()
                                            hkMode = mode
                                            hkPenaltyLimit = if (mode == HaftKhabisMode.NEGATIVE_POINTS) 100 else 0
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        label = {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                softWrap = true,
                                                textAlign = TextAlign.Center
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("solo_hk_mode_${mode.wireCode}")
                                    )
                                }
                            }

                            Text(
                                text = "سقف امتیاز باخت",
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 100, 150).forEach { limit ->
                                    val label = if (limit == 0) "تک‌دستی" else PersianDigits.format(limit)
                                    SoloCardOptionChip(
                                        label = label,
                                        selected = hkPenaltyLimit == limit,
                                        onClick = {
                                            haptics.lightTap()
                                            hkPenaltyLimit = limit
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("solo_hk_limit_$limit")
                                    )
                                }
                            }
                        }
                    }

                    if (onSaveAsTable != null) {
                        TextButton(
                            onClick = {
                                haptics.lightTap()
                                val gameTitle = when {
                                    isUno -> "اونو"
                                    isDotsAndBoxes -> "نقطه و خط"
                                    else -> "هفت خبیث"
                                }
                                val entries = when {
                                    isDotsAndBoxes -> DotsAndBoxesConfig(
                                        dotsRows = dbGridPreset.dotsPerSide,
                                        dotsCols = dbGridPreset.dotsPerSide
                                    ).toRawConfigMap()
                                    isUno -> UnoConfig(
                                        mode = unoMode,
                                        targetWinScore = unoTargetScore
                                    ).toRawConfigMap()
                                    else -> HaftKhabisConfig.presetForMode(hkMode)
                                        .copy(penaltyLimit = hkPenaltyLimit)
                                        .toRawConfigMap()
                                }
                                onSaveAsTable(
                                    SavedTablePreset(
                                        gameId = gameId,
                                        tableNameFa = SavedTableSummaryBuilder.defaultTableNameFa(
                                            gameId = gameId,
                                            gameTitleFa = gameTitle,
                                            playMode = SavedTablePlayMode.SOLO_AI,
                                            playerCount = botCount + 1
                                        ),
                                        playMode = SavedTablePlayMode.SOLO_AI,
                                        playerCount = botCount + 1,
                                        botCount = botCount,
                                        botDifficulty = initialDifficulty,
                                        gameConfigEntries = entries
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("solo_card_save_table_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ذخیره این میز در میزهای آماده",
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                haptics.lightTap()
                                onDismiss()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("انصراف", color = secondaryText)
                        }
                        Button(
                            onClick = {
                                haptics.lightTap()
                                when {
                                    isDotsAndBoxes -> onStartSoloDotsAndBoxes(
                                        botCount,
                                        DotsAndBoxesConfig(
                                            dotsRows = dbGridPreset.dotsPerSide,
                                            dotsCols = dbGridPreset.dotsPerSide
                                        )
                                    )
                                    isUno -> onStartSoloUno(
                                        botCount,
                                        UnoConfig(
                                            mode = unoMode,
                                            targetWinScore = unoTargetScore
                                        )
                                    )
                                    else -> {
                                        val preset = HaftKhabisConfig.presetForMode(hkMode)
                                        onStartSoloHaftKhabis(
                                            botCount,
                                            preset.copy(penaltyLimit = hkPenaltyLimit)
                                        )
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("solo_card_start_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("شروع فوری بازی", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoloCardOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            shellInnerColor()
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            shellSecondaryTextColor()
        },
        border = if (selected) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = shellTightTextStyle(
                    MaterialTheme.typography.labelSmall,
                    tabularNums = true
                ),
                maxLines = 2,
                softWrap = true,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
