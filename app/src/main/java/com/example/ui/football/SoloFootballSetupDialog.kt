package com.example.ui.football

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.game.football.FootballFormation
import com.example.game.football.FootballRulesConfig
import com.example.game.football.FootballTeamColor
import com.example.game.football.FootballVariant
import com.example.ui.session.BotDifficultyPillRow

/**
 * پنجره راه‌اندازی مستقیم بازی تک‌نفره «فوتبال انگشتی» در برابر هوش مصنوعی فیزیک‌محور.
 * بدون عبور از لابی LAN (مطابق الگوی فاز ۵۶ و ۵۷).
 */
@Composable
fun SoloFootballSetupDialog(
    onStartSoloMatch: (config: FootballRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM
) {
    var selectedVariant by remember { mutableStateOf(FootballVariant.CLASSIC_2_GOALS) }
    var selectedFormation by remember { mutableStateOf(FootballFormation.BALANCED) }
    var selectedColor by remember { mutableStateOf(FootballTeamColor.BLUE) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FootballTablePalette.WalnutCard,
        titleContentColor = FootballTablePalette.IvoryCream,
        textContentColor = FootballTablePalette.TextMutedWarm,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("solo_football_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(FootballTablePalette.BrassMid.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsSoccer,
                    contentDescription = null,
                    tint = FootballTablePalette.BrassBright,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "فوتبال انگشتی تک‌نفره",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = FootballTablePalette.BrassBright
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
                    color = FootballTablePalette.BrassBright
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FootballSetupChoiceChip(
                        title = "کلاسیک سریع",
                        subtitle = "",
                        selected = selectedVariant == FootballVariant.CLASSIC_2_GOALS &&
                            selectedFormation == FootballFormation.BALANCED &&
                            difficulty == BotDifficulty.MEDIUM,
                        onClick = {
                            selectedVariant = FootballVariant.CLASSIC_2_GOALS
                            selectedFormation = FootballFormation.BALANCED
                            selectedColor = FootballTeamColor.BLUE
                            difficulty = BotDifficulty.MEDIUM
                        },
                        testTag = "solo_football_preset_classic",
                        modifier = Modifier.weight(1f)
                    )
                    FootballSetupChoiceChip(
                        title = "دربی ۲ دقیقه",
                        subtitle = "",
                        selected = selectedVariant == FootballVariant.TIMED_2_MIN &&
                            selectedFormation == FootballFormation.ATTACK &&
                            difficulty == BotDifficulty.HARD,
                        onClick = {
                            selectedVariant = FootballVariant.TIMED_2_MIN
                            selectedFormation = FootballFormation.ATTACK
                            selectedColor = FootballTeamColor.RED
                            difficulty = BotDifficulty.HARD
                        },
                        testTag = "solo_football_preset_derby",
                        modifier = Modifier.weight(1f)
                    )
                    FootballSetupChoiceChip(
                        title = "یخ‌بندان",
                        subtitle = "",
                        selected = selectedVariant == FootballVariant.ICE_PITCH &&
                            selectedFormation == FootballFormation.DEFENSE &&
                            difficulty == BotDifficulty.MEDIUM,
                        onClick = {
                            selectedVariant = FootballVariant.ICE_PITCH
                            selectedFormation = FootballFormation.DEFENSE
                            selectedColor = FootballTeamColor.GOLD
                            difficulty = BotDifficulty.MEDIUM
                        },
                        testTag = "solo_football_preset_ice",
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "گونه مسابقه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FootballTablePalette.BrassBright
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FootballVariant.entries.chunked(2).forEach { rowVariants ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowVariants.forEach { variant ->
                                FootballSetupChoiceChip(
                                    title = variant.titleFa,
                                    subtitle = variant.subtitleFa,
                                    selected = selectedVariant == variant,
                                    onClick = { selectedVariant = variant },
                                    testTag = "solo_football_variant_${variant.wireCode.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "آرایش تیم شما",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FootballTablePalette.BrassBright
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FootballFormation.entries.forEach { formation ->
                        FootballSetupChoiceChip(
                            title = formation.titleFa,
                            subtitle = "",
                            selected = selectedFormation == formation,
                            onClick = { selectedFormation = formation },
                            testTag = "solo_football_formation_${formation.wireCode.lowercase()}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "رنگ مهره‌های شما",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FootballTablePalette.BrassBright
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FootballTeamColor.entries.forEach { teamColor ->
                        val isSelected = selectedColor == teamColor
                        Surface(
                            selected = isSelected,
                            onClick = { selectedColor = teamColor },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(teamColor.primaryArgb).copy(alpha = if (isSelected) 0.95f else 0.45f),
                            border = BorderStroke(
                                width = if (isSelected) 2.2.dp else 1.dp,
                                color = if (isSelected) FootballTablePalette.BrassBright else Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("solo_football_color_${teamColor.wireCode.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                }
                                Text(
                                    text = teamColor.titleFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FootballTablePalette.BrassBright
                )
                BotDifficultyPillRow(
                    selected = difficulty,
                    onSelected = { difficulty = it },
                    testTagPrefix = "solo_football_difficulty_"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val oppColor = FootballTeamColor.pickDistinctOpponent(selectedColor)
                    onStartSoloMatch(
                        FootballRulesConfig(
                            variant = selectedVariant,
                            playerOneFormation = selectedFormation,
                            playerTwoFormation = FootballFormation.BALANCED,
                            playerOneColor = selectedColor,
                            playerTwoColor = oppColor
                        ),
                        difficulty
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = FootballTablePalette.EmeraldAccent,
                    contentColor = Color(0xFF042F1F)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_football_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع مسابقه", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = FootballTablePalette.BrassBright)
            }
        }
    )
}

@Composable
private fun FootballSetupChoiceChip(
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
        color = if (selected) Color(0xFF103F29) else FootballTablePalette.WalnutCardInner,
        contentColor = if (selected) FootballTablePalette.IvoryCream else FootballTablePalette.TextMutedWarm,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) FootballTablePalette.BrassBright else FootballTablePalette.BrassMid.copy(alpha = 0.32f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color(0xFF6EE7B7) else Color(0xFF6B9E88),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
