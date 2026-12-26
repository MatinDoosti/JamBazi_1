package com.example.ui.trivia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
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
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaVariant
import com.example.ui.motion.BeveledGameButton

/**
 * پنجره راه‌اندازی مسابقه تک‌نفره «اطلاعات عمومی» با ربات‌های تخصصی (بدون هیچ فلش لابی شبکه محلی).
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
    var botCount by remember { mutableIntStateOf(2) } // پیش‌فرض: ۲ ربات (۳ نفره)
    var difficulty by remember { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Quiz,
                contentDescription = null,
                tint = Color(0xFFF59E0B)
            )
        },
        title = {
            Text(
                text = "اطلاعات عمومی تک‌نفره",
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
                    text = "گونه مسابقه:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TriviaVariant.entries.forEach { variant ->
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
                                .testTag("solo_trivia_variant_${variant.wireCode}")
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
                    text = "تمرکز موضوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategories.isEmpty(),
                        onClick = { selectedCategories = emptySet() },
                        label = { Text("همه موضوعات") },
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
                            modifier = Modifier.testTag("solo_trivia_cat_${cat.wireCode}")
                        )
                    }
                }

                Text(
                    text = "تعداد حریفان (ربات): ${PersianDigits.format(botCount)} ربات",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..3).forEach { count ->
                        FilterChip(
                            selected = botCount == count,
                            onClick = { botCount = count },
                            label = { Text("${PersianDigits.format(count)} ربات") },
                            modifier = Modifier.testTag("solo_trivia_bots_$count")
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
                modifier = Modifier.testTag("solo_trivia_start_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
