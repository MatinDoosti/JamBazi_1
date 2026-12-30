package com.example.ui.battleship

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotDifficulty
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipVariant
import com.example.ui.session.BotDifficultyPillRow

/**
 * پنجره راه‌اندازی مستقیم بازی تک‌نفره «نبرد دریایی» در برابر هوش مصنوعی سه‌سطحی.
 * کاملاً آفلاین و بدون عبور از لابی LAN (مطابق قوانین فاز ۵۴ و الگوی فاز ۵۶).
 */
@Composable
fun SoloBattleshipSetupDialog(
    onStartSoloMatch: (config: BattleshipRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM
) {
    var selectedVariant by remember { mutableStateOf(BattleshipVariant.CLASSIC_10X10) }
    var noAdjacentShips by remember { mutableStateOf(true) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF7071A2B),
        titleContentColor = Color(0xFFE0F2FE),
        textContentColor = Color(0xFFCCE7F5),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("solo_battleship_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0EA5E9).copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Anchor,
                    contentDescription = null,
                    tint = Color(0xFF7DD3FC),
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "نبرد دریایی تک‌نفره با هوش مصنوعی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFFE0F2FE)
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
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7DD3FC)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BattleshipSetupChoiceChip(
                        title = "کلاسیک",
                        subtitle = "",
                        selected = selectedVariant == BattleshipVariant.CLASSIC_10X10 &&
                            noAdjacentShips &&
                            difficulty == BotDifficulty.MEDIUM,
                        onClick = {
                            selectedVariant = BattleshipVariant.CLASSIC_10X10
                            noAdjacentShips = true
                            difficulty = BotDifficulty.MEDIUM
                        },
                        testTag = "solo_battleship_preset_classic",
                        modifier = Modifier.weight(1f)
                    )
                    BattleshipSetupChoiceChip(
                        title = "سریع ۸×۸",
                        subtitle = "",
                        selected = selectedVariant == BattleshipVariant.QUICK_8X8 &&
                            noAdjacentShips &&
                            difficulty == BotDifficulty.EASY,
                        onClick = {
                            selectedVariant = BattleshipVariant.QUICK_8X8
                            noAdjacentShips = true
                            difficulty = BotDifficulty.EASY
                        },
                        testTag = "solo_battleship_preset_quick",
                        modifier = Modifier.weight(1f)
                    )
                    BattleshipSetupChoiceChip(
                        title = "رادار سونار",
                        subtitle = "",
                        selected = selectedVariant == BattleshipVariant.RADAR_SONAR &&
                            noAdjacentShips &&
                            difficulty == BotDifficulty.HARD,
                        onClick = {
                            selectedVariant = BattleshipVariant.RADAR_SONAR
                            noAdjacentShips = true
                            difficulty = BotDifficulty.HARD
                        },
                        testTag = "solo_battleship_preset_radar",
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "گونه بازی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7DD3FC)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BattleshipVariant.entries.chunked(2).forEach { rowVariants ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowVariants.forEach { variant ->
                                BattleshipSetupChoiceChip(
                                    title = variant.titleFa,
                                    subtitle = variant.subtitleFa,
                                    selected = selectedVariant == variant,
                                    onClick = { selectedVariant = variant },
                                    testTag = "solo_battleship_variant_${variant.wireCode.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0C2B44),
                    border = BorderStroke(1.dp, Color(0x337DD3FC)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "بدون چسبیدن کشتی‌ها",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE0F2FE)
                            )
                            Text(
                                text = "پاک‌سازی خودکار اطراف کشتی‌های غرق‌شده",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD)
                            )
                        }
                        Switch(
                            checked = noAdjacentShips,
                            onCheckedChange = { noAdjacentShips = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0EA5E9)
                            ),
                            modifier = Modifier.testTag("solo_battleship_no_adjacent_switch")
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7DD3FC)
                )
                BotDifficultyPillRow(
                    selected = difficulty,
                    onSelected = { difficulty = it },
                    testTagPrefix = "solo_battleship_difficulty_"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        BattleshipRulesConfig(
                            variant = selectedVariant,
                            noAdjacentShips = noAdjacentShips
                        ),
                        difficulty
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0EA5E9),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_battleship_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع نبرد", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = Color(0xFFBAE6FD))
            }
        }
    )
}

@Composable
private fun BattleshipSetupChoiceChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = if (subtitle.isEmpty()) 48.dp else 56.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color(0xFF0E476E) else Color(0xFF0B2236),
        contentColor = if (selected) Color(0xFFE0F2FE) else Color(0xFF9AC0D8),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) Color(0xFF38BDF8) else Color(0x337DD3FC)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color(0xFF7DD3FC) else Color(0xFF6B93AE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
