package com.example.ui.khafashi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiDifficulty
import com.example.game.khafashi.KhafashiScoringMode
import com.example.ui.session.ErrorMessageCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KhafashiSettingsSheet(
    initialConfig: KhafashiConfig,
    playerCountForValidation: Int,
    onSave: (KhafashiConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var customMissionDraft by remember { mutableStateOf("") }
    val effectivePlayers = playerCountForValidation.coerceIn(
        KhafashiConstants.MIN_PLAYERS,
        KhafashiConstants.MAX_PLAYERS
    )
    val validation = remember(config, effectivePlayers) {
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("khafashi_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی خفاشی",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("khafashi_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات خفاشی"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("khafashi_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            KhafashiConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }
                item(key = "kh_quick_presets_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "چیدمان‌های محبوب",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("khafashi_presets_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = config.difficulty == KhafashiDifficulty.NAGHI_MAMOOLI && config.turnTimerSeconds == 5 && config.mistakeLimit == 3,
                                    onClick = {
                                        config = config.copy(
                                            difficulty = KhafashiDifficulty.NAGHI_MAMOOLI,
                                            mistakeLimit = 3,
                                            turnTimerSeconds = 5,
                                            scoringMode = KhafashiScoringMode.FRIENDLY
                                        )
                                    },
                                    label = { Text("دوستانه متعادل") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("kh_preset_classic")
                                )
                                FilterChip(
                                    selected = config.difficulty == KhafashiDifficulty.BACHE_SHODI && config.turnTimerSeconds == 3,
                                    onClick = {
                                        config = config.copy(
                                            difficulty = KhafashiDifficulty.BACHE_SHODI,
                                            mistakeLimit = 4,
                                            turnTimerSeconds = 3,
                                            scoringMode = KhafashiScoringMode.FRIENDLY
                                        )
                                    },
                                    label = { Text("سریع و پرهیجان") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("kh_preset_blitz")
                                )
                                FilterChip(
                                    selected = config.difficulty == KhafashiDifficulty.MARD_AFKAN && config.mistakeLimit == 3 && config.turnTimerSeconds == 3,
                                    onClick = {
                                        config = config.copy(
                                            difficulty = KhafashiDifficulty.MARD_AFKAN,
                                            mistakeLimit = 3,
                                            turnTimerSeconds = 3,
                                            scoringMode = KhafashiScoringMode.COMPETITIVE
                                        )
                                    },
                                    label = { Text("حرفه‌ای رقابتی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("kh_preset_hardcore")
                                )
                            }
                        }
                    }
                }
                item(key = "kh_difficulty_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "سطح دشواری (تعداد مأموریت‌ها)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KhafashiDifficulty.entries.forEach { diff ->
                                    val selected = config.difficulty == diff
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(difficulty = diff) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(diff.titleFa) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("kh_difficulty_chip_${diff.wireCode}")
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "${config.difficulty.titleFa}: ${config.difficulty.subtitleFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                item(key = "kh_scoring_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "حالت برد و باخت",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KhafashiScoringMode.entries.forEach { mode ->
                                    val selected = config.scoringMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(scoringMode = mode) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(mode.titleFa) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("kh_scoring_chip_${mode.wireCode}")
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = config.scoringMode.summaryFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                item(key = "kh_mistake_limit_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "سقف خطای مجاز هر بازیکن",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(3, 4, 5).forEach { limit ->
                                    val selected = config.mistakeLimit == limit
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(mistakeLimit = limit) },
                                        label = { Text("${PersianDigits.format(limit)} خطا") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("kh_mistake_limit_chip_$limit")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "kh_timer_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "مهلت زمانی هر شماره",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(3, 5, 0).forEach { sec ->
                                    val selected = config.turnTimerSeconds == sec
                                    val label = if (sec == 0) {
                                        "بدون تایمر"
                                    } else {
                                        "${PersianDigits.format(sec)} ثانیه"
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(turnTimerSeconds = sec) },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("kh_timer_chip_$sec")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "kh_custom_missions_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "جنگولک‌های سفارشی (${PersianDigits.format(config.customMissions.size)} از ${PersianDigits.format(KhafashiConstants.MAX_CUSTOM_MISSIONS)})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customMissionDraft,
                                    onValueChange = {
                                        customMissionDraft = it.take(KhafashiConstants.MAX_CUSTOM_MISSION_CHARS)
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                    label = { Text("جنگولک دلخواه بنویسید") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("kh_custom_mission_input")
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val trimmed = customMissionDraft.replace('\n', ' ').trim()
                                        if (trimmed.isNotEmpty() && config.customMissions.size < KhafashiConstants.MAX_CUSTOM_MISSIONS) {
                                            config = config.copy(customMissions = config.customMissions + trimmed)
                                            customMissionDraft = ""
                                        }
                                    },
                                    enabled = customMissionDraft.trim().isNotEmpty() &&
                                        config.customMissions.size < KhafashiConstants.MAX_CUSTOM_MISSIONS,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("kh_add_custom_mission_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("افزودن")
                                }
                            }
                            config.customMissions.forEachIndexed { idx, mission ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("kh_custom_mission_item_$idx"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${PersianDigits.format(idx + 1)}. $mission",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                config = config.copy(
                                                    customMissions = config.customMissions.filterIndexed { i, _ -> i != idx }
                                                )
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("kh_remove_custom_mission_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "حذف مأموریت سفارشی"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "kh_validation_err") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "kh_settings_validation_error"
                        )
                    }
                }

                item(key = "kh_save_btn") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("khafashi_settings_save_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ذخیره تنظیمات در اتاق")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
