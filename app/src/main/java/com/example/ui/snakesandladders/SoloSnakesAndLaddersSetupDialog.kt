package com.example.ui.snakesandladders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.example.domain.model.BotDifficulty
import com.example.game.snakesandladders.SnakesAndLaddersFinishRule
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.ui.session.BotDifficultyPillRow

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «مار و پله» با هوش مصنوعی (۱ تا ۳ ربات، کلاسیک یا چالشی دورهمی).
 */
@Composable
fun SoloSnakesAndLaddersSetupDialog(
    onStartSoloMatch: (botCount: Int, config: SnakesAndLaddersRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM
) {
    var botCount by remember { mutableIntStateOf(1) }
    var selectedMode by remember { mutableStateOf(SnakesAndLaddersMode.PARTY_CHALLENGE) }
    var selectedFinishRule by remember { mutableStateOf(SnakesAndLaddersFinishRule.BOUNCE_BACK) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("solo_snakes_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره مار و پله با ربات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "چیدمان‌های محبوب",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectionChipSurface(
                        label = "کلاسیک",
                        selected = botCount == 1 &&
                            selectedMode == SnakesAndLaddersMode.CLASSIC &&
                            selectedFinishRule == SnakesAndLaddersFinishRule.EXACT_STAY &&
                            difficulty == BotDifficulty.EASY,
                        onClick = {
                            botCount = 1
                            selectedMode = SnakesAndLaddersMode.CLASSIC
                            selectedFinishRule = SnakesAndLaddersFinishRule.EXACT_STAY
                            difficulty = BotDifficulty.EASY
                        },
                        testTag = "solo_snakes_preset_classic",
                        modifier = Modifier.weight(1f)
                    )
                    SelectionChipSurface(
                        label = "دورهمی چالشی",
                        selected = botCount == 2 &&
                            selectedMode == SnakesAndLaddersMode.PARTY_CHALLENGE &&
                            selectedFinishRule == SnakesAndLaddersFinishRule.BOUNCE_BACK &&
                            difficulty == BotDifficulty.MEDIUM,
                        onClick = {
                            botCount = 2
                            selectedMode = SnakesAndLaddersMode.PARTY_CHALLENGE
                            selectedFinishRule = SnakesAndLaddersFinishRule.BOUNCE_BACK
                            difficulty = BotDifficulty.MEDIUM
                        },
                        testTag = "solo_snakes_preset_party",
                        modifier = Modifier.weight(1f)
                    )
                    SelectionChipSurface(
                        label = "دوئل حرفه‌ای",
                        selected = botCount == 1 &&
                            selectedMode == SnakesAndLaddersMode.PARTY_CHALLENGE &&
                            selectedFinishRule == SnakesAndLaddersFinishRule.EXACT_STAY &&
                            difficulty == BotDifficulty.HARD,
                        onClick = {
                            botCount = 1
                            selectedMode = SnakesAndLaddersMode.PARTY_CHALLENGE
                            selectedFinishRule = SnakesAndLaddersFinishRule.EXACT_STAY
                            difficulty = BotDifficulty.HARD
                        },
                        testTag = "solo_snakes_preset_duel_pro",
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "تعداد بازیکنان",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3).forEach { bots ->
                        val totalPlayers = bots + 1
                        SelectionChipSurface(
                            label = "${PersianDigits.format(totalPlayers)} نفره",
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            testTag = "solo_snakes_${totalPlayers}p_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "حالت بازی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SnakesAndLaddersMode.entries.forEach { mode ->
                        SelectionChipSurface(
                            label = mode.titleFa,
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            testTag = "solo_snakes_mode_${mode.wireCode}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "قانون رسیدن به خانه ۱۰۰",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SnakesAndLaddersFinishRule.entries.forEach { rule ->
                        SelectionChipSurface(
                            label = rule.titleFa,
                            selected = selectedFinishRule == rule,
                            onClick = { selectedFinishRule = rule },
                            testTag = "solo_snakes_finish_${rule.wireCode}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                BotDifficultyPillRow(
                    selected = difficulty,
                    onSelected = { difficulty = it },
                    testTagPrefix = "solo_snakes_difficulty_"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        SnakesAndLaddersRulesConfig(
                            mode = selectedMode,
                            finishRule = selectedFinishRule
                        ),
                        difficulty
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_snakes_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع فوری بازی")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun SelectionChipSurface(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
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
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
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
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
