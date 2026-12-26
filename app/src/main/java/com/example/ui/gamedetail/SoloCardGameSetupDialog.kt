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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.SaffronGoldLight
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
import com.example.core.util.PersianDigits
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesGridPreset
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoMode

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره با هوش مصنوعی برای «هفت خبیث» و «اونو»
 * (بدون نیاز به وای‌فای، بلوتوث یا هات‌اسپات).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloCardGameSetupDialog(
    gameId: String,
    onStartSoloHaftKhabis: (botCount: Int, config: HaftKhabisConfig) -> Unit = { _, _ -> },
    onStartSoloUno: (botCount: Int, config: UnoConfig) -> Unit = { _, _ -> },
    onStartSoloDotsAndBoxes: (botCount: Int, config: DotsAndBoxesConfig) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val isUno = gameId == UnoConstants.GAME_ID
    val isDotsAndBoxes = gameId == DotsAndBoxesConstants.GAME_ID
    var botCount by remember(gameId) { mutableIntStateOf(if (isDotsAndBoxes) 1 else 3) }
    var hkMode by remember { mutableStateOf(HaftKhabisMode.STANDARD_IRANIAN) }
    var hkPenaltyLimit by remember { mutableIntStateOf(0) }
    var unoMode by remember { mutableStateOf(UnoMode.PARTY_STACKING) }
    var unoTargetScore by remember { mutableIntStateOf(0) }
    var dbGridPreset by remember { mutableStateOf(DotsAndBoxesGridPreset.STANDARD_5X5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10242B),
        titleContentColor = SaffronGoldLight,
        textContentColor = Color(0xFFFFF8E8),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag(
            when {
                isUno -> "solo_uno_dialog"
                isDotsAndBoxes -> "solo_dots_and_boxes_dialog"
                else -> "solo_haft_khabis_dialog"
            }
        ),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = when {
                    isUno -> "بازی تک‌نفره اونو با ربات"
                    isDotsAndBoxes -> "بازی تک‌نفره نقطه و خط با ربات"
                    else -> "بازی تک‌نفره هفت خبیث با ربات"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "بدون نیاز به وای‌فای، بلوتوث یا هات‌اسپات؛ بلافاصله با هوش مصنوعی بازی کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "تعداد بازیکنان میز",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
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
                            onClick = { botCount = bots },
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
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DotsAndBoxesGridPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = dbGridPreset == preset,
                                onClick = { dbGridPreset = preset },
                                label = {
                                    Text(
                                        text = "${preset.titleFa} (${PersianDigits.format(preset.dotsPerSide)}×${PersianDigits.format(preset.dotsPerSide)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        softWrap = true,
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.testTag("solo_db_grid_${preset.dotsPerSide}")
                            )
                        }
                    }
                } else if (isUno) {
                    Text(
                        text = "حالت بازی اونو",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        UnoMode.entries.forEach { mode ->
                            FilterChip(
                                selected = unoMode == mode,
                                onClick = { unoMode = mode },
                                label = {
                                    Text(
                                        text = mode.titleFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        softWrap = true,
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.testTag("solo_uno_mode_${mode.wireCode}")
                            )
                        }
                    }

                    Text(
                        text = "امتیاز پایان بازی",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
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
                                onClick = { unoTargetScore = target },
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
                        color = MaterialTheme.colorScheme.primary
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
                                    hkMode = mode
                                    hkPenaltyLimit = if (mode == HaftKhabisMode.NEGATIVE_POINTS) 100 else 0
                                },
                                label = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        softWrap = true,
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.testTag("solo_hk_mode_${mode.wireCode}")
                            )
                        }
                    }

                    Text(
                        text = "سقف امتیاز باخت",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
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
                                onClick = { hkPenaltyLimit = limit },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("solo_hk_limit_$limit")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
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
                modifier = Modifier.testTag("solo_card_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع فوری بازی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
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
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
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
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                softWrap = true,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
