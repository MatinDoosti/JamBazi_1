package com.example.ui.kahroba

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.kahroba.KahrobaVariant

/**
 * پنجره شروع مستقیم تک‌نفره با هوش مصنوعی برای بازی «کهربا» (Splendor)
 * بدون نمایش یا پرش به لابی شبکه محلی (LAN).
 */
@Composable
fun SoloKahrobaSetupDialog(
    onDismiss: () -> Unit,
    onStart: (botCount: Int, config: KahrobaRulesConfig, difficulty: BotDifficulty) -> Unit
) {
    var selectedVariant by remember { mutableStateOf(KahrobaVariant.MARKET_EXHAUSTION) }
    var selectedBotCount by remember { mutableIntStateOf(3) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "شروع تک‌نفره «کهربا»",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "گونه بازی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                KahrobaVariant.DISPLAY_ORDER.forEach { variant ->
                    val isSelected = selectedVariant == variant
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedVariant = variant }
                            .testTag("solo_kahroba_variant_${variant.wireCode}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            Color(0xFFFEF3C7)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color(0xFFD97706) else Color.Transparent
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = variant.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = variant.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "تعداد ربات‌های رقیب:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3).forEach { count ->
                        val isSelected = selectedBotCount == count
                        val totalPlayers = count + 1
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedBotCount = count }
                                .testTag("solo_kahroba_bots_$count"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                Color(0xFFD1FAE5)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color(0xFF059669) else Color.Transparent
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${PersianDigits.format(count)} ربات",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${PersianDigits.format(totalPlayers)} نفره",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color(0xFF047857) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BotDifficulty.entries.forEach { diff ->
                        val isSelected = selectedDifficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDifficulty = diff }
                                .testTag("solo_kahroba_diff_${diff.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                        ) {
                            Text(
                                text = diff.titleFa,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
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
                        Triple("سریع ۱۲", "quick", Triple(KahrobaVariant.QUICK_12, 2, BotDifficulty.MEDIUM)),
                        Triple("کلاسیک ۱۵", "classic", Triple(KahrobaVariant.CLASSIC_15, 3, BotDifficulty.MEDIUM)),
                        Triple("شهرها", "cities", Triple(KahrobaVariant.CITIES_OF_KAHROBA, 3, BotDifficulty.HARD))
                    )
                    presets.forEach { (label, key, values) ->
                        val (variant, bots, diff) = values
                        val isPresetActive = selectedVariant == variant && selectedBotCount == bots && selectedDifficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedVariant = variant
                                    selectedBotCount = bots
                                    selectedDifficulty = diff
                                }
                                .testTag("solo_kahroba_preset_$key"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPresetActive) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (isPresetActive) 1.8.dp else 1.dp,
                                color = if (isPresetActive) Color(0xFFD97706) else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            androidx.compose.foundation.layout.Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPresetActive) Color(0xFF78350F) else MaterialTheme.colorScheme.onSurface,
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
            Button(
                onClick = {
                    onStart(
                        selectedBotCount,
                        KahrobaRulesConfig(variant = selectedVariant),
                        selectedDifficulty
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB45309),
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("solo_kahroba_start_btn")
            ) {
                Text("شروع مسابقه", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
