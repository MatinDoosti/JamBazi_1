package com.example.ui.trivia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaVariant
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.motion.BeveledGameButton
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * پنجره راه‌اندازی مسابقه تک‌نفره «اطلاعات عمومی» با استایل چوب گردو و برنج استودیویی.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloTriviaSetupDialog(
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onStartSoloMatch: (botCount: Int, config: TriviaRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedVariant by remember { mutableStateOf(TriviaVariant.CLASSIC_10) }
    var selectedCategories by remember { mutableStateOf<Set<TriviaCategory>>(emptySet()) }
    var botCount by remember { mutableIntStateOf(2) }
    var difficulty by remember { mutableStateOf(initialDifficulty) }

    val isDark = LocalJamBaziIsDarkTheme.current
    val dialogBg = if (isDark) TriviaTablePalette.WalnutCard else TriviaTablePalette.LightCard
    val headingColor = if (isDark) TriviaTablePalette.BrassBright else Color(0xFF7A5319)
    val bodyColor = if (isDark) TriviaTablePalette.IvoryCream else TriviaTablePalette.LightInk
    val mutedColor = if (isDark) TriviaTablePalette.TextMutedWarm else TriviaTablePalette.LightMuted
    val chipBg = if (isDark) TriviaTablePalette.ObsidianPlaque else TriviaTablePalette.LightCardInner
    val chipSelectedBg = if (isDark) TriviaTablePalette.BrassMid.copy(alpha = 0.30f) else Color(0xFFD4A24C).copy(alpha = 0.25f)
    val chipBorderBase = if (isDark) TriviaTablePalette.BrassMid.copy(alpha = 0.34f) else TriviaTablePalette.LightBorder

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = chipBg,
        labelColor = bodyColor,
        selectedContainerColor = chipSelectedBg,
        selectedLabelColor = headingColor
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = chipBorderBase,
        selectedBorderColor = headingColor
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        iconContentColor = headingColor,
        titleContentColor = headingColor,
        textContentColor = bodyColor,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Image(
                painter = painterResource(id = R.drawable.ic_trivia_spotlight_trophy),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(38.dp)
            )
        },
        title = {
            Text(
                text = "اطلاعات عمومی تک‌نفره",
                fontWeight = FontWeight.ExtraBold,
                color = headingColor
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "چیدمان‌های محبوب:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("solo_trivia_presets_row")
                ) {
                    FilterChip(
                        selected = selectedVariant == TriviaVariant.CLASSIC_10 && selectedCategories.isEmpty(),
                        onClick = {
                            selectedVariant = TriviaVariant.CLASSIC_10
                            selectedCategories = emptySet()
                            botCount = 2
                        },
                        label = { Text("کلاسیک ۱۰ سؤالی") },
                        colors = chipColors,
                        border = chipBorder,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("solo_trivia_preset_classic")
                    )
                    FilterChip(
                        selected = selectedVariant == TriviaVariant.SPEED_BLITZ,
                        onClick = {
                            selectedVariant = TriviaVariant.SPEED_BLITZ
                            selectedCategories = emptySet()
                            botCount = 2
                            difficulty = BotDifficulty.HARD
                        },
                        label = { Text("رعدآسا") },
                        colors = chipColors,
                        border = chipBorder,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("solo_trivia_preset_blitz")
                    )
                    FilterChip(
                        selected = selectedVariant == TriviaVariant.SURVIVAL_3_LIVES,
                        onClick = {
                            selectedVariant = TriviaVariant.SURVIVAL_3_LIVES
                            selectedCategories = emptySet()
                            botCount = 3
                        },
                        label = { Text("بقا ۳ جانه") },
                        colors = chipColors,
                        border = chipBorder,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("solo_trivia_preset_survival")
                    )
                }
                Text(
                    text = "گونه مسابقه:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TriviaVariant.entries.forEach { variant ->
                        val isSelected = variant == selectedVariant
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected && isDark -> TriviaTablePalette.StageCenter
                                isSelected -> Color(0xFFE7EEF9)
                                else -> chipBg
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                brush = if (isSelected) {
                                    tvBrassBorderBrush()
                                } else {
                                    androidx.compose.ui.graphics.SolidColor(chipBorderBase)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { selectedVariant = variant }
                                .testTag("solo_trivia_variant_${variant.wireCode}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = variant.titleFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) headingColor else bodyColor
                                )
                                Text(
                                    text = variant.subtitleFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mutedColor
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "تمرکز موضوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategories.isEmpty(),
                        onClick = { selectedCategories = emptySet() },
                        label = { Text("همه موضوعات") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategories.isEmpty(),
                            borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                            selectedBorderColor = TriviaTablePalette.BrassBright
                        ),
                        modifier = Modifier.testTag("solo_trivia_cat_all")
                    )
                    TriviaCategory.entries.forEach { cat ->
                        val checked = cat in selectedCategories
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selectedCategories = if (checked) {
                                    selectedCategories - cat
                                } else {
                                    selectedCategories + cat
                                }
                            },
                            label = { Text("${cat.emoji} ${cat.shortTitleFa}") },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = checked,
                                borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                                selectedBorderColor = TriviaTablePalette.BrassBright
                            ),
                            modifier = Modifier.testTag("solo_trivia_cat_${cat.wireCode}")
                        )
                    }
                }

                Text(
                    text = "تعداد حریفان (ربات): ${tvBidiIsolate(PersianDigits.format(botCount))} ربات",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..3).forEach { count ->
                        FilterChip(
                            selected = botCount == count,
                            onClick = { botCount = count },
                            label = { Text("${tvBidiIsolate(PersianDigits.format(count))} ربات") },
                            colors = chipColors,
                            border = if (botCount == count) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                                    selectedBorderColor = TriviaTablePalette.BrassBright
                                )
                            } else {
                                chipBorder
                            },
                            modifier = Modifier.testTag("solo_trivia_bots_$count")
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TriviaTablePalette.BrassBright
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BotDifficulty.entries.forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level.titleFa) },
                            colors = chipColors,
                            border = if (difficulty == level) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = TriviaTablePalette.BrassMid.copy(alpha = 0.34f),
                                    selectedBorderColor = TriviaTablePalette.BrassBright
                                )
                            } else {
                                chipBorder
                            },
                            modifier = Modifier.testTag("solo_trivia_diff_${level.name}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            BeveledGameButton(
                text = "شروع مسابقه",
                icon = Icons.Filled.PlayArrow,
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        TriviaRulesConfig(
                            variant = selectedVariant,
                            playMode = TriviaPlayMode.SIMULTANEOUS,
                            focusCategories = selectedCategories
                        ),
                        difficulty
                    )
                },
                topColor = Color(0xFFF59E0B),
                bottomLipColor = Color(0xFFB45309),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_trivia_start_btn")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = mutedColor)
            }
        }
    )
}
