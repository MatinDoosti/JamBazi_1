package com.example.ui.bluff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.bluff.BluffRulesConfig
import com.example.game.bluff.BluffVariant
import com.example.ui.motion.BeveledGameButton

/**
 * پنجره راه‌اندازی بازی تک‌نفره «بلوف» با هوش مصنوعی (بدون هیچ فلش لابی شبکه محلی).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloBluffSetupDialog(
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onStartSoloMatch: (botCount: Int, config: BluffRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedVariant by remember { mutableStateOf(BluffVariant.CLASSIC_IRANIAN) }
    var botCount by remember { mutableIntStateOf(3) } // پیش‌فرض: ۳ ربات (میز ۴ نفره)
    var difficulty by remember { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Style,
                contentDescription = null,
                tint = Color(0xFF10B981)
            )
        },
        title = {
            Text(
                text = "بلوف تک‌نفره (با ربات)",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "گونه بازی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BluffVariant.entries.forEach { variant ->
                        val isSelected = variant == selectedVariant
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedVariant = variant }
                                .testTag("solo_bluff_variant_${variant.wireCode}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = variant.titleFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = variant.subtitleFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "تعداد حریفان (ربات): ${PersianDigits.format(botCount)} ربات (جمعاً ${PersianDigits.format(botCount + 1)} نفر)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { count ->
                        FilterChip(
                            selected = botCount == count,
                            onClick = { botCount = count },
                            label = { Text("${PersianDigits.format(count)} ربات") },
                            modifier = Modifier.testTag("solo_bluff_bots_$count")
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BotDifficulty.entries.forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level.titleFa) },
                            modifier = Modifier.testTag("solo_bluff_diff_${level.name}")
                        )
                    }
                }
                Text(
                    text = "چیدمان‌های محبوب:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(
                        Triple("کلاسیک", "classic", Triple(BluffVariant.CLASSIC_IRANIAN, 3, BotDifficulty.MEDIUM)),
                        Triple("صعودی", "ascending", Triple(BluffVariant.ASCENDING_SEQUENCE, 3, BotDifficulty.HARD)),
                        Triple("سریع ۳۲", "fast32", Triple(BluffVariant.FAST_32_DECK, 2, BotDifficulty.MEDIUM))
                    )
                    presets.forEach { (label, key, values) ->
                        val (variant, bots, diff) = values
                        val active = selectedVariant == variant && botCount == bots && difficulty == diff
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (active) 1.6.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedVariant = variant
                                    botCount = bots
                                    difficulty = diff
                                }
                                .testTag("solo_bluff_preset_$key")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            BeveledGameButton(
                text = "شروع بازی",
                icon = Icons.Filled.PlayArrow,
                onClick = {
                    onStartSoloMatch(botCount, BluffRulesConfig(variant = selectedVariant), difficulty)
                },
                topColor = Color(0xFF10B981),
                bottomLipColor = Color(0xFF047857),
                modifier = Modifier.testTag("solo_bluff_start_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
