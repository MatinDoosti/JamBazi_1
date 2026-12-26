package com.example.ui.daberna

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.example.game.daberna.DabernaDaubMode
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.daberna.DabernaVariant

/**
 * پنجره شروع مستقیم تک‌نفره با هوش مصنوعی برای بازی «دبرنا»
 * بدون هیچ نمایش یا پرش به لابی شبکه محلی (LAN).
 */
@Composable
fun SoloDabernaSetupDialog(
    onDismiss: () -> Unit,
    onStart: (botCount: Int, config: DabernaRulesConfig, difficulty: BotDifficulty) -> Unit
) {
    var selectedVariant by remember { mutableStateOf(DabernaVariant.CLASSIC_90) }
    var selectedCardsCount by remember { mutableIntStateOf(2) }
    var selectedDaubMode by remember { mutableStateOf(DabernaDaubMode.MANUAL) }
    var selectedBotCount by remember { mutableIntStateOf(3) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "شروع تک‌نفره «دبرنا»",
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
                DabernaVariant.entries.forEach { variant ->
                    val isSelected = selectedVariant == variant
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedVariant = variant }
                            .testTag("solo_daberna_variant_${variant.wireCode}"),
                        shape = RoundedCornerShape(12.dp),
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
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text = variant.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = variant.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (selectedVariant == DabernaVariant.MULTI_CARD_90) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2 to "۲ کارت", 3 to "۳ کارت").forEach { (count, label) ->
                            val selected = selectedCardsCount == count
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedCardsCount = count },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "مهره‌گذاری روی کارت:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DabernaDaubMode.entries.forEach { mode ->
                        val selected = selectedDaubMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDaubMode = mode }
                                .testTag("solo_daberna_daub_${mode.wireCode}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF0F766E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = if (mode == DabernaDaubMode.MANUAL) "دستی" else "خودکار",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "تعداد ربات‌ها:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (2..5).forEach { count ->
                        val selected = selectedBotCount == count
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedBotCount = count }
                                .testTag("solo_daberna_bots_$count"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Text(
                                text = PersianDigits.format(count),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            )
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        BotDifficulty.EASY to "آسان",
                        BotDifficulty.MEDIUM to "متوسط",
                        BotDifficulty.HARD to "حرفه‌ای"
                    ).forEach { (diff, label) ->
                        val selected = selectedDifficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDifficulty = diff }
                                .testTag("solo_daberna_diff_${diff.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) DabernaPalette.GoldAmber else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFF2B1206) else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cfg = DabernaRulesConfig(
                        variant = selectedVariant,
                        cardsPerPlayer = if (selectedVariant == DabernaVariant.MULTI_CARD_90) selectedCardsCount else 1,
                        daubMode = selectedDaubMode,
                        partyCallerMode = false,
                        autoDrawEnabled = true
                    )
                    onStart(selectedBotCount, cfg, selectedDifficulty)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DabernaPalette.GoldAmber,
                    contentColor = Color(0xFF2B1206)
                ),
                modifier = Modifier.testTag("solo_daberna_start_button")
            ) {
                Text("شروع بازی", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
