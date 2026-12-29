package com.example.ui.mensch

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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «منچ» با هوش مصنوعی (۲، ۳ یا ۴ نفره).
 */
@Composable
fun SoloMenschSetupDialog(
    onStartSoloMatch: (botCount: Int, config: MenschConfig) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onSaveAsTable: ((SavedTablePreset) -> Unit)? = null
) {
    var botCount by remember { mutableIntStateOf(3) }
    var threeRollsWhenEmpty by remember { mutableStateOf(true) }
    var tripleSixForfeitsTurn by remember { mutableStateOf(true) }
    var safeStartSquares by remember { mutableStateOf(false) }
    var fastStartOnePawnOut by remember { mutableStateOf(false) }
    var bonusRollOnCapture by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("solo_mensch_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره منچ با ربات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "قالب آماده",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isClassic = threeRollsWhenEmpty && tripleSixForfeitsTurn && !safeStartSquares && !fastStartOnePawnOut && !bonusRollOnCapture
                    val isFastParty = threeRollsWhenEmpty && tripleSixForfeitsTurn && safeStartSquares && fastStartOnePawnOut && bonusRollOnCapture
                    listOf(
                        Triple("منچ کلاسیک ایرانی", isClassic, "solo_mensch_preset_classic") to MenschConfig.CLASSIC_IRANIAN,
                        Triple("منچ سریع دورهمی", isFastParty, "solo_mensch_preset_fast") to MenschConfig.FAST_PARTY
                    ).forEach { (meta, preset) ->
                        val (label, selected, tag) = meta
                        Surface(
                            selected = selected,
                            onClick = {
                                threeRollsWhenEmpty = preset.threeRollsWhenEmpty
                                tripleSixForfeitsTurn = preset.tripleSixForfeitsTurn
                                safeStartSquares = preset.safeStartSquares
                                fastStartOnePawnOut = preset.fastStartOnePawnOut
                                bonusRollOnCapture = preset.bonusRollOnCapture
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(tag),
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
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
                        Surface(
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("solo_mensch_${totalPlayers}p_chip"),
                            shape = MaterialTheme.shapes.small,
                            color = if (botCount == bots) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            contentColor = if (botCount == bots) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = if (botCount == bots) {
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
                                    text = "${PersianDigits.format(totalPlayers)} نفره",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2,
                                    softWrap = true,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                SoloMenschOptionRow(
                    label = "۳ بار تاس در زمین خالی",
                    checked = threeRollsWhenEmpty,
                    onCheckedChange = { threeRollsWhenEmpty = it },
                    testTag = "solo_mensch_three_rolls_switch"
                )
                SoloMenschOptionRow(
                    label = "سوختن نوبت با ۳ تا ۶ پیاپی",
                    checked = tripleSixForfeitsTurn,
                    onCheckedChange = { tripleSixForfeitsTurn = it },
                    testTag = "solo_mensch_triple_six_switch"
                )
                SoloMenschOptionRow(
                    label = "امن بودن خانه شروع حریف",
                    checked = safeStartSquares,
                    onCheckedChange = { safeStartSquares = it },
                    testTag = "solo_mensch_safe_start_switch"
                )
                SoloMenschOptionRow(
                    label = "شروع سریع با یک مهره بیرون",
                    checked = fastStartOnePawnOut,
                    onCheckedChange = { fastStartOnePawnOut = it },
                    testTag = "solo_mensch_fast_start_switch"
                )
                SoloMenschOptionRow(
                    label = "تاس جایزه پس از زدن حریف",
                    checked = bonusRollOnCapture,
                    onCheckedChange = { bonusRollOnCapture = it },
                    testTag = "solo_mensch_bonus_capture_switch"
                )
                if (onSaveAsTable != null) {
                    TextButton(
                        onClick = {
                            onSaveAsTable(
                                SavedTablePreset(
                                    gameId = MenschConstants.GAME_ID,
                                    tableNameFa = SavedTableSummaryBuilder.defaultTableNameFa(
                                        gameId = MenschConstants.GAME_ID,
                                        gameTitleFa = "منچ",
                                        playMode = SavedTablePlayMode.SOLO_AI,
                                        playerCount = botCount + 1
                                    ),
                                    playMode = SavedTablePlayMode.SOLO_AI,
                                    playerCount = botCount + 1,
                                    botCount = botCount,
                                    botDifficulty = initialDifficulty,
                                    gameConfigEntries = MenschConfig(
                                        threeRollsWhenEmpty = threeRollsWhenEmpty,
                                        tripleSixForfeitsTurn = tripleSixForfeitsTurn,
                                        safeStartSquares = safeStartSquares,
                                        fastStartOnePawnOut = fastStartOnePawnOut,
                                        bonusRollOnCapture = bonusRollOnCapture
                                    ).toRawConfigMap()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("solo_mensch_save_table_button")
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
                        MenschConfig(
                            threeRollsWhenEmpty = threeRollsWhenEmpty,
                            tripleSixForfeitsTurn = tripleSixForfeitsTurn,
                            safeStartSquares = safeStartSquares,
                            fastStartOnePawnOut = fastStartOnePawnOut,
                            bonusRollOnCapture = bonusRollOnCapture
                        )
                    )
                },
                modifier = Modifier.testTag("solo_mensch_start_button")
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
private fun SoloMenschOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
