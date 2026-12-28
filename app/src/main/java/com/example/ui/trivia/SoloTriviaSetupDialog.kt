package com.example.ui.trivia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaVariant
import com.example.ui.motion.BeveledGameButton

/**
 * پنجره راه‌اندازی مسابقه تک‌نفره «اطلاعات عمومی» با استایل چوب گردو و برنج استودیویی.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloTriviaSetupDialog(
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onStartSoloMatch: (botCount: Int, config: TriviaRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedVariant by remember { mutableStateOf(TriviaVariant.CLASSIC_10) }
    var selectedCategories by remember { mutableStateOf<Set<TriviaCategory>>(emptySet()) }
    var botCount by remember { mutableIntStateOf(2) }
    var difficulty by remember { mutableStateOf(initialDifficulty) }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = TriviaTablePalette.ObsidianPlaque,
        labelColor = TriviaTablePalette.IvoryCream,
        selectedContainerColor = TriviaTablePalette.BrassMid.copy(alpha = 0.30f),
        selectedLabelColor = TriviaTablePalette.BrassBright
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
        selectedBorderColor = TriviaTablePalette.BrassBright
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TriviaTablePalette.WalnutCard,
        iconContentColor = TriviaTablePalette.BrassBright,
        titleContentColor = TriviaTablePalette.BrassBright,
        textContentColor = TriviaTablePalette.IvoryCream,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Quiz,
                contentDescription = null,
                tint = TriviaTablePalette.BrassBright
            )
        },
        title = {
            Text(
                text = "اطلاعات عمومی تک‌نفره",
                fontWeight = FontWeight.ExtraBold,
                color = TriviaTablePalette.BrassBright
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
                    text = "گونه مسابقه:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TriviaVariant.entries.forEach { variant ->
                        val isSelected = variant == selectedVariant
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                TriviaTablePalette.StageCenter
                            } else {
                                TriviaTablePalette.ObsidianPlaque
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                brush = if (isSelected) {
                                    tvBrassBorderBrush()
                                } else {
                                    androidx.compose.ui.graphics.SolidColor(
                                        TriviaTablePalette.BrassMid.copy(alpha = 0.28f)
                                    )
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { selectedVariant = variant }
                                .testTag("solo_trivia_variant_${variant.wireCode}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = variant.titleFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) TriviaTablePalette.BrassBright else TriviaTablePalette.IvoryCream
                                )
                                Text(
                                    text = variant.subtitleFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TriviaTablePalette.TextMutedWarm
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "تمرکز موضوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategories.isEmpty(),
                        onClick = { selectedCategories = emptySet() },
                        label = { Text("همه موضوعات") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategories.isEmpty(),
                            borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                            selectedBorderColor = TriviaTablePalette.BrassBright
                        ),
                        modifier = Modifier.testTag("solo_trivia_cat_all")
                    )
                    TriviaCategory.entries.forEach { cat ->
                        val checked = cat in selectedCategories
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selectedCategories = if (checked) {
                                    selectedCategories - cat
                                } else {
                                    selectedCategories + cat
                                }
                            },
                            label = { Text("${cat.emoji} ${cat.shortTitleFa}") },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = checked,
                                borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                                selectedBorderColor = TriviaTablePalette.BrassBright
                            ),
                            modifier = Modifier.testTag("solo_trivia_cat_${cat.wireCode}")
                        )
                    }
                }

                Text(
                    text = "تعداد حریفان (ربات): ${tvBidiIsolate(PersianDigits.format(botCount))} ربات",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..3).forEach { count ->
                        FilterChip(
                            selected = botCount == count,
                            onClick = { botCount = count },
                            label = { Text("${tvBidiIsolate(PersianDigits.format(count))} ربات") },
                            colors = chipColors,
                            border = if (botCount == count) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                                    selectedBorderColor = TriviaTablePalette.BrassBright
                                )
                            } else {
                                chipBorder
                            },
                            modifier = Modifier.testTag("solo_trivia_bots_$count")
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BotDifficulty.entries.forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level.titleFa) },
                            colors = chipColors,
                            border = if (difficulty == level) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                                    selectedBorderColor = TriviaTablePalette.BrassBright
                                )
                            } else {
                                chipBorder
                            },
                            modifier = Modifier.testTag("solo_trivia_diff_${level.name}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            BeveledGameButton(
                text = "شروع مسابقه",
                icon = Icons.Filled.PlayArrow,
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        TriviaRulesConfig(
                            variant = selectedVariant,
                            playMode = TriviaPlayMode.SIMULTANEOUS,
                            focusCategories = selectedCategories
                        ),
                        difficulty
                    )
                },
                topColor = Color(0xFFF59E0B),
                bottomLipColor = Color(0xFFB45309),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_trivia_start_btn")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = TriviaTablePalette.TextMutedWarm)
            }
        }
    )
}
