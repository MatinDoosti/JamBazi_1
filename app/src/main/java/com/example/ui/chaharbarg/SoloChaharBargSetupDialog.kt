package com.example.ui.chaharbarg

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
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargMode

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره چهاربرگ / پاسور با هوش مصنوعی (بدون نیاز به وای‌فای یا هات‌اسپات).
 */
@Composable
fun SoloChaharBargSetupDialog(
    onStartSoloMatch: (botCount: Int, config: ChaharBargConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var botCount by remember { mutableIntStateOf(1) }
    var targetScore by remember { mutableIntStateOf(64) }
    var selectedMode by remember { mutableStateOf(ChaharBargMode.CLASSIC_62) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10242B),
        titleContentColor = SaffronGoldLight,
        textContentColor = Color(0xFFFFF8E8),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("solo_chahar_barg_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره چهاربرگ با ربات",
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoloChaharBargOptionChip(
                        label = "۲ نفره\n(۱ ربات)",
                        selected = botCount == 1,
                        onClick = { botCount = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_cb_2p_chip")
                    )
                    SoloChaharBargOptionChip(
                        label = "۴ نفره شراکتی\n(۳ ربات)",
                        selected = botCount == 3,
                        onClick = { botCount = 3 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_cb_4p_chip")
                    )
                }

                Text(
                    text = "امتیاز پایان بازی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(64, 100, 0).forEach { value ->
                        val label = when (value) {
                            0 -> "تک‌دستی"
                            64 -> "۶۴ (اصلی)"
                            else -> PersianDigits.format(value)
                        }
                        SoloChaharBargOptionChip(
                            label = label,
                            selected = targetScore == value,
                            onClick = { targetScore = value },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_cb_target_$value")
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
                    SoloChaharBargOptionChip(
                        label = "کلاسیک ۶۲\n(قفل سور ۵۰)",
                        selected = selectedMode == ChaharBargMode.CLASSIC_62 && targetScore == 62,
                        onClick = {
                            selectedMode = ChaharBargMode.CLASSIC_62
                            targetScore = 62
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_cb_preset_classic_62")
                    )
                    SoloChaharBargOptionChip(
                        label = "رقابتی\n۱۰۴",
                        selected = selectedMode == ChaharBargMode.COMPETITIVE_104 && targetScore == 104,
                        onClick = {
                            selectedMode = ChaharBargMode.COMPETITIVE_104
                            targetScore = 104
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_cb_preset_competitive_104")
                    )
                    SoloChaharBargOptionChip(
                        label = "روباز\nآموزشی",
                        selected = selectedMode == ChaharBargMode.OPEN_FACE,
                        onClick = {
                            selectedMode = ChaharBargMode.OPEN_FACE
                            targetScore = 64
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_cb_preset_open_face")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        ChaharBargConfig.presetForMode(selectedMode).copy(targetWinScore = targetScore)
                    )
                },
                modifier = Modifier.testTag("solo_cb_start_button")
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
private fun SoloChaharBargOptionChip(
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
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                softWrap = true,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
