package com.example.ui.golyapooch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotDifficulty
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.golyapooch.GolYaPoochVariant

/**
 * پنجره شروع مستقیم تک‌نفره با هوش مصنوعی برای «گل یا پوچ»
 * بدون هیچ پرش یا نمایش لابی LAN!
 */
@Composable
fun SoloGolYaPoochSetupDialog(
    onDismiss: () -> Unit,
    onStart: (config: GolYaPoochRulesConfig, difficulty: BotDifficulty) -> Unit
) {
    var selectedVariant by remember { mutableStateOf(GolYaPoochVariant.CLASSIC_DUEL_4) }
    var selectedTeamSize by remember { mutableIntStateOf(2) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GolYaPoochTablePalette.WalnutCard,
        titleContentColor = GolYaPoochTablePalette.BrassBright,
        textContentColor = GolYaPoochTablePalette.IvoryCream,
        title = {
            Text(
                text = "شروع تک‌نفره «گل یا پوچ»",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = GolYaPoochTablePalette.BrassBright
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "گونه بازی را انتخاب کنید:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                GolYaPoochVariant.entries.forEach { variant ->
                    val isSelected = selectedVariant == variant
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedVariant = variant }
                            .testTag("solo_golyapooch_variant_${variant.wireCode}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            GolYaPoochTablePalette.HidingCenter
                        } else {
                            GolYaPoochTablePalette.ObsidianPlaque
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.8.dp else 1.dp,
                            color = if (isSelected) GolYaPoochTablePalette.BrassBright else GolYaPoochTablePalette.BrassMid.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(
                                text = variant.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) GolYaPoochTablePalette.BrassBright else GolYaPoochTablePalette.IvoryCream
                            )
                            Text(
                                text = variant.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = GolYaPoochTablePalette.TextMutedWarm
                            )
                        }
                    }
                }

                if (selectedVariant.isTeamMode) {
                    Text(
                        text = "اندازه تیم‌ها:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2 to "۲ به ۲ (۴ دست)", 3 to "۳ به ۳ (۶ دست)").forEach { (size, label) ->
                            val selected = selectedTeamSize == size
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTeamSize = size },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    GolYaPoochTablePalette.BrassMid
                                } else {
                                    GolYaPoochTablePalette.ObsidianPlaque
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) GolYaPoochTablePalette.IvoryCream else GolYaPoochTablePalette.BrassMid.copy(alpha = 0.35f)
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) GolYaPoochTablePalette.WalnutDeep else GolYaPoochTablePalette.IvoryCream,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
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
                        BotDifficulty.HARD to "ذهن‌خوان"
                    ).forEach { (diff, label) ->
                        val selected = selectedDifficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDifficulty = diff }
                                .testTag("solo_golyapooch_diff_${diff.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                GolYaPoochTablePalette.BrassMid
                            } else {
                                GolYaPoochTablePalette.ObsidianPlaque
                            },
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 0.9.dp,
                                color = if (selected) GolYaPoochTablePalette.IvoryCream else GolYaPoochTablePalette.BrassMid.copy(alpha = 0.3f)
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) GolYaPoochTablePalette.WalnutDeep else GolYaPoochTablePalette.IvoryCream,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
                        Triple("دوئل ۴", "classic4", Triple(GolYaPoochVariant.CLASSIC_DUEL_4, 2, BotDifficulty.MEDIUM)),
                        Triple("حرفه‌ای ۷", "pro7", Triple(GolYaPoochVariant.PRO_DUEL_7, 2, BotDifficulty.HARD)),
                        Triple("تیمی ۲×۲", "team2x2", Triple(GolYaPoochVariant.IRANIAN_TEAM_PARTY, 2, BotDifficulty.MEDIUM))
                    )
                    presets.forEach { (label, key, values) ->
                        val (variant, teamSize, diff) = values
                        val active = selectedVariant == variant && selectedTeamSize == teamSize && selectedDifficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedVariant = variant
                                    selectedTeamSize = teamSize
                                    selectedDifficulty = diff
                                }
                                .testTag("solo_golyapooch_preset_$key"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) GolYaPoochTablePalette.BrassMid else GolYaPoochTablePalette.ObsidianPlaque,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 0.9.dp,
                                color = if (active) GolYaPoochTablePalette.IvoryCream else GolYaPoochTablePalette.BrassMid.copy(alpha = 0.35f)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) GolYaPoochTablePalette.WalnutDeep else GolYaPoochTablePalette.IvoryCream,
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
                    val cfg = GolYaPoochRulesConfig(
                        variant = selectedVariant,
                        teamSize = if (selectedVariant.isTeamMode) selectedTeamSize else 1
                    )
                    onStart(cfg, selectedDifficulty)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF59E0B),
                    contentColor = Color(0xFF2B0A14)
                ),
                modifier = Modifier.testTag("solo_golyapooch_start_button")
            ) {
                Text("شروع بازی", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = GolYaPoochTablePalette.BrassBright)
            }
        }
    )
}
