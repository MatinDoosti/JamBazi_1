package com.example.ui.hokm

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
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.SaffronGoldLight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «حکم» با هوش مصنوعی (۲، ۳ یا ۴ نفره شراکتی).
 */
@Composable
fun SoloHokmSetupDialog(
    onStartSoloMatch: (botCount: Int, config: HokmConfig) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onSaveAsTable: ((SavedTablePreset) -> Unit)? = null
) {
    var botCount by remember { mutableIntStateOf(3) }
    var targetMatchPoints by remember { mutableIntStateOf(7) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10242B),
        titleContentColor = SaffronGoldLight,
        textContentColor = Color(0xFFFFF8E8),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("solo_hokm_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره حکم با ربات",
                style = MaterialTheme.typography.titleLarge,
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
                    text = "بدون نیاز به وای‌فای، بلوتوث یا هات‌اسپات؛ بلافاصله با هوش مصنوعی حکم بازی کنید.",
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
                        1 to "۲ نفره",
                        2 to "۳ نفره",
                        3 to "۴ نفره\nشراکتی"
                    ).forEach { (bots, label) ->
                        SoloHokmOptionChip(
                            label = label,
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_hokm_${bots + 1}p_chip")
                        )
                    }
                }

                Text(
                    text = "تعداد دست لازم برای برد کل",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(3, 5, 7).forEach { value ->
                        val label = if (value == 7) "۷ دست\n(اصلی)" else "${PersianDigits.format(value)} دست"
                        SoloHokmOptionChip(
                            label = label,
                            selected = targetMatchPoints == value,
                            onClick = { targetMatchPoints = value },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_hokm_target_$value")
                        )
                    }
                }

                Text(
                    text = "حالت‌های آماده محبوب",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoloHokmOptionChip(
                        label = "حکم کلاسیک ۴ نفره\n(۷ دست)",
                        selected = botCount == 3 && targetMatchPoints == 7,
                        onClick = {
                            botCount = 3
                            targetMatchPoints = 7
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_hokm_preset_classic_7")
                    )
                    SoloHokmOptionChip(
                        label = "حکم سریع\n(۳ دست)",
                        selected = targetMatchPoints == 3,
                        onClick = { targetMatchPoints = 3 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_hokm_preset_quick_3")
                    )
                }
                if (onSaveAsTable != null) {
                    TextButton(
                        onClick = {
                            onSaveAsTable(
                                SavedTablePreset(
                                    gameId = HokmConstants.GAME_ID,
                                    tableNameFa = SavedTableSummaryBuilder.defaultTableNameFa(
                                        gameId = HokmConstants.GAME_ID,
                                        gameTitleFa = "حکم",
                                        playMode = SavedTablePlayMode.SOLO_AI,
                                        playerCount = botCount + 1
                                    ),
                                    playMode = SavedTablePlayMode.SOLO_AI,
                                    playerCount = botCount + 1,
                                    botCount = botCount,
                                    botDifficulty = initialDifficulty,
                                    gameConfigEntries = HokmConfig(targetMatchPoints = targetMatchPoints).toRawConfigMap()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("solo_hokm_save_table_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            tint = SaffronGoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره این میز در میزهای آماده", color = SaffronGoldLight)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        HokmConfig(targetMatchPoints = targetMatchPoints)
                    )
                },
                modifier = Modifier.testTag("solo_hokm_start_button")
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
private fun SoloHokmOptionChip(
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
