package com.example.ui.tajershahr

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
import androidx.compose.material.icons.filled.BookmarkAdd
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
import com.example.domain.model.SavedTablePlayMode
import com.example.domain.model.SavedTablePreset
import com.example.domain.model.SavedTableSummaryBuilder
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.ui.session.BotDifficultyPillRow

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «مونوپولی» با ۱ تا ۳ ربات هوشمند.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloTajerShahrSetupDialog(
    onStartSoloMatch: (botCount: Int, config: TajerRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onSaveAsTable: ((SavedTablePreset) -> Unit)? = null
) {
    var botCount by remember { mutableIntStateOf(1) }
    var maxRounds by remember { mutableIntStateOf(TajerShahrConstants.DEFAULT_MAX_ROUNDS) }
    var startingCash by remember { mutableIntStateOf(TajerShahrConstants.DEFAULT_STARTING_CASH) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("solo_tajer_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره مونوپولی با ربات",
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
                        TajerSetupChip(
                            label = "${PersianDigits.format(totalPlayers)} نفره",
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            testTag = "solo_tajer_${totalPlayers}p_chip",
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
                    testTagPrefix = "solo_tajer_difficulty_"
                )

                Text(
                    text = "سقف دورهای بازی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10 to "۱۰ دور", 15 to "۱۵ دور", 25 to "۲۵ دور", 0 to "نامحدود").forEach { (value, label) ->
                        TajerSetupChip(
                            label = label,
                            selected = maxRounds == value,
                            onClick = { maxRounds = value },
                            testTag = "solo_tajer_rounds_${value}_chip"
                        )
                    }
                }

                Text(
                    text = "سرمایه اولیه",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1200, 1500, 2000).forEach { cash ->
                        TajerSetupChip(
                            label = formatDollarFa(cash),
                            selected = startingCash == cash,
                            onClick = { startingCash = cash },
                            testTag = "solo_tajer_cash_${cash}_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (onSaveAsTable != null) {
                    TextButton(
                        onClick = {
                            onSaveAsTable(
                                SavedTablePreset(
                                    gameId = TajerShahrConstants.GAME_ID,
                                    tableNameFa = SavedTableSummaryBuilder.defaultTableNameFa(
                                        gameId = TajerShahrConstants.GAME_ID,
                                        gameTitleFa = "مونوپولی",
                                        playMode = SavedTablePlayMode.SOLO_AI,
                                        playerCount = botCount + 1
                                    ),
                                    playMode = SavedTablePlayMode.SOLO_AI,
                                    playerCount = botCount + 1,
                                    botCount = botCount,
                                    botDifficulty = difficulty,
                                    gameConfigEntries = TajerRulesConfig(
                                        startingCash = startingCash,
                                        maxRounds = maxRounds,
                                        goSalary = TajerShahrConstants.GO_SALARY
                                    ).toRawConfigMap()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("solo_tajer_save_table_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره این میز در میزهای آماده")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        TajerRulesConfig(
                            startingCash = startingCash,
                            maxRounds = maxRounds,
                            goSalary = TajerShahrConstants.GO_SALARY
                        ),
                        difficulty
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_tajer_start_button")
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
private fun TajerSetupChip(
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
