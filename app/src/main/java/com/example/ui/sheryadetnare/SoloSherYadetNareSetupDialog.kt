package com.example.ui.sheryadetnare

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
import com.example.game.sheryadetnare.PoetryCollection
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.session.BotDifficultyPillRow
import com.example.ui.theme.LocalJamBaziIsDarkTheme

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «شعر یادت نره» با هوش مصنوعی
 * (۱ تا ۳ ربات، سطح سختی، تعداد دور و انتخاب مجموعه‌های شعر — همیشه در حالت ۴گزینه‌ای خودکار).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloSherYadetNareSetupDialog(
    onStartSoloMatch: (botCount: Int, config: SherYadetNareRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onOpenAudioLocal: (() -> Unit)? = null,
    onOpenAudioOnline: (() -> Unit)? = null
) {
    var botCount by remember { mutableIntStateOf(1) }
    var roundsPerPlayer by remember { mutableIntStateOf(SherYadetNareConstants.DEFAULT_ROUNDS_PER_PLAYER) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var selectedCollections by remember { mutableStateOf(PoetryCollection.entries.toSet()) }

    val isDark = LocalJamBaziIsDarkTheme.current
    val dialogBg = if (isDark) SherSalonPalette.WalnutCard else SherSalonPalette.LightCard
    val headingColor = if (isDark) SherSalonPalette.BrassBright else androidx.compose.ui.graphics.Color(0xFF7A5319)
    val bodyColor = if (isDark) SherSalonPalette.IvoryCream else SherSalonPalette.LightInk
    val mutedColor = if (isDark) SherSalonPalette.TextMutedWarm else SherSalonPalette.LightMuted

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        titleContentColor = bodyColor,
        textContentColor = mutedColor,
        modifier = Modifier.testTag("solo_sher_dialog"),
        icon = {
            Image(
                painter = painterResource(id = R.drawable.ic_poetry_divan_feather),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(38.dp)
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره شعر یادت نره با ربات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = headingColor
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
                    color = headingColor,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solo_sher_presets_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SherSetupChipSurface(
                        label = "سریع ۲ دور",
                        selected = roundsPerPlayer == 2 && selectedCollections.size == PoetryCollection.entries.size,
                        onClick = {
                            roundsPerPlayer = 2
                            botCount = 1
                            selectedCollections = PoetryCollection.entries.toSet()
                        },
                        testTag = "solo_sher_preset_quick"
                    )
                    SherSetupChipSurface(
                        label = "کلاسیک حافظ و سعدی",
                        selected = selectedCollections == setOf(PoetryCollection.HAFEZ, PoetryCollection.SAADI),
                        onClick = {
                            roundsPerPlayer = 3
                            selectedCollections = setOf(PoetryCollection.HAFEZ, PoetryCollection.SAADI)
                        },
                        testTag = "solo_sher_preset_classic"
                    )
                    SherSetupChipSurface(
                        label = "دورهمی ۴ نفره",
                        selected = botCount == 3 && roundsPerPlayer == 4,
                        onClick = {
                            botCount = 3
                            roundsPerPlayer = 4
                            selectedCollections = PoetryCollection.entries.toSet()
                        },
                        testTag = "solo_sher_preset_party"
                    )
                }
                if (onOpenAudioLocal != null || onOpenAudioOnline != null) {
                    Text(
                        text = "یا حالت‌های حدس آهنگ را امتحان کنید",
                        style = MaterialTheme.typography.titleSmall,
                        color = SherSalonPalette.TurquoiseAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onOpenAudioLocal != null) {
                            SherSetupChipSurface(
                                label = "حالت ۲: حدس آهنگ از حافظه گوشی (آفلاین + هوش صوتی)",
                                selected = false,
                                onClick = {
                                    onDismiss()
                                    onOpenAudioLocal()
                                },
                                testTag = "solo_sher_open_audio_local",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (onOpenAudioOnline != null) {
                            SherSetupChipSurface(
                                label = "حالت ۳: حدس آهنگ آنلاین (پخش ۳۰ ثانیه‌ای)",
                                selected = false,
                                onClick = {
                                    onDismiss()
                                    onOpenAudioOnline()
                                },
                                testTag = "solo_sher_open_audio_online",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(2.dp))
                }
                Text(
                    text = "تعداد بازیکنان",
                    style = MaterialTheme.typography.titleSmall,
                    color = SherSalonPalette.BrassBright,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3).forEach { bots ->
                        val totalPlayers = bots + 1
                        SherSetupChipSurface(
                            label = "${synBidiIsolate(PersianDigits.format(totalPlayers))} نفره",
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            testTag = "solo_sher_${totalPlayers}p_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "تعداد دور هر بازیکن",
                    style = MaterialTheme.typography.titleSmall,
                    color = SherSalonPalette.BrassBright,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (SherYadetNareConstants.MIN_ROUNDS_PER_PLAYER..SherYadetNareConstants.MAX_ROUNDS_PER_PLAYER).forEach { rounds ->
                        SherSetupChipSurface(
                            label = "${synBidiIsolate(PersianDigits.format(rounds))} دور",
                            selected = roundsPerPlayer == rounds,
                            onClick = { roundsPerPlayer = rounds },
                            testTag = "solo_sher_rounds_${rounds}_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی",
                    style = MaterialTheme.typography.titleSmall,
                    color = SherSalonPalette.BrassBright,
                    fontWeight = FontWeight.Bold
                )
                BotDifficultyPillRow(
                    selected = difficulty,
                    onSelected = { difficulty = it },
                    testTagPrefix = "solo_sher_difficulty_"
                )

                Text(
                    text = "مجموعه‌های شعر",
                    style = MaterialTheme.typography.titleSmall,
                    color = SherSalonPalette.BrassBright,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PoetryCollection.entries.forEach { collection ->
                        val isSelected = collection in selectedCollections
                        SherSetupChipSurface(
                            label = collection.labelFa,
                            selected = isSelected,
                            onClick = {
                                selectedCollections = if (isSelected && selectedCollections.size > 1) {
                                    selectedCollections - collection
                                } else {
                                    selectedCollections + collection
                                }
                            },
                            testTag = "solo_sher_col_${collection.wireCode}"
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        SherYadetNareRulesConfig(
                            mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                            roundsPerPlayer = roundsPerPlayer,
                            enabledCollections = selectedCollections.ifEmpty { PoetryCollection.entries.toSet() }
                        ),
                        difficulty
                    )
                },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = SherSalonPalette.EmeraldAccent,
                    contentColor = SherSalonPalette.WalnutDeep
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_sher_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع فوری بازی", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = SherSalonPalette.BrassBright, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SherSetupChipSurface(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalJamBaziIsDarkTheme.current
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = when {
            selected && isDark -> SherSalonPalette.PlumCenter
            selected -> androidx.compose.ui.graphics.Color(0xFFE7EEF9)
            isDark -> SherSalonPalette.WalnutCardInner
            else -> SherSalonPalette.LightCardInner
        },
        contentColor = when {
            selected && isDark -> SherSalonPalette.IvoryCream
            selected -> androidx.compose.ui.graphics.Color(0xFF1A2540)
            isDark -> SherSalonPalette.TextMutedWarm
            else -> SherSalonPalette.LightInk
        },
        border = if (selected) {
            BorderStroke(1.5.dp, if (isDark) SherSalonPalette.BrassBright else androidx.compose.ui.graphics.Color(0xFF7A5319))
        } else {
            BorderStroke(1.dp, if (isDark) SherSalonPalette.BrassMid.copy(alpha = 0.32f) else SherSalonPalette.LightBorder)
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
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
