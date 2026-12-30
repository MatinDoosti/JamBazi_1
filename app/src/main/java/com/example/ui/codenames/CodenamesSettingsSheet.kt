package com.example.ui.codenames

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
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesWordCatalog
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.ui.session.ErrorMessageCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CodenamesSettingsSheet(
    initialConfig: CodenamesConfig,
    playerCountForValidation: Int,
    onSave: (CodenamesConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    val initialPlayers = playerCountForValidation.coerceAtLeast(CodenamesConstants.MIN_PLAYERS)
    var config by remember(initialConfig, initialPlayers) {
        mutableStateOf(
            initialConfig.copy(
                mode = initialConfig.resolveModeForPlayerCount(initialPlayers),
                isAutoMode = false
            )
        )
    }
    var customWordInput by remember { mutableStateOf("") }
    var customWordError by remember { mutableStateOf<String?>(null) }

    val validation = remember(config, playerCountForValidation) {
        val effectivePlayers = playerCountForValidation.coerceAtLeast(config.mode.minPlayers)
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("codenames_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی کدنیمز",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("codenames_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات کدنیمز"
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
                    .testTag("codenames_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            CodenamesConfig.fromRawConfigMap(entries).onSuccess { loaded ->
                                config = loaded.copy(
                                    mode = loaded.resolveModeForPlayerCount(initialPlayers),
                                    isAutoMode = false
                                )
                            }
                        }
                    }
                }
                // ۱. انتخاب حالت بازی (کلاسیک تیمی یا دوئت همکاری)
                item(key = "mode_card") {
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
                                    imageVector = Icons.Filled.Extension,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "حالت بازی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CodenamesMode.entries.forEach { mode ->
                                    val selected = config.mode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = config.copy(mode = mode, isAutoMode = false)
                                        },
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
                                            .testTag("codenames_mode_chip_${mode.wireCode}")
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = config.mode.shortSummaryFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // ۲. تایمر نوبت اختیاری
                item(key = "timer_card") {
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
                                    text = "تایمر نوبت (اختیاری)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 60, 90, 120).forEach { seconds ->
                                    val selected = config.turnTimerSeconds == seconds
                                    val label = if (seconds == 0) {
                                        "بدون تایمر"
                                    } else {
                                        "${PersianDigits.format(seconds)} ثانیه"
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(turnTimerSeconds = seconds) },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("codenames_timer_chip_$seconds")
                                    )
                                }
                            }
                        }
                    }
                }

                // چیدمان‌های محبوب تک‌ضربه
                item(key = "popular_presets_card") {
                    val classicSelected = config.mode == CodenamesMode.CLASSIC_TEAMS &&
                        config.turnTimerSeconds == 0 &&
                        config.enforceBoardWordClueCheck
                    val duetSelected = config.mode == CodenamesMode.DUET_COOP &&
                        config.turnTimerSeconds == 0 &&
                        config.duetTimerTokens == 9 &&
                        config.enforceBoardWordClueCheck
                    val timedSelected = config.turnTimerSeconds == 60 &&
                        config.enforceBoardWordClueCheck

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("codenames_popular_presets_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(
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
                                    text = "چیدمان‌های محبوب",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = classicSelected,
                                    onClick = {
                                        config = config.copy(
                                            mode = CodenamesMode.CLASSIC_TEAMS,
                                            isAutoMode = false,
                                            turnTimerSeconds = 0,
                                            enforceBoardWordClueCheck = true
                                        )
                                    },
                                    label = { Text("کلاسیک تیمی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cn_preset_classic")
                                )
                                FilterChip(
                                    selected = duetSelected,
                                    onClick = {
                                        config = config.copy(
                                            mode = CodenamesMode.DUET_COOP,
                                            isAutoMode = false,
                                            turnTimerSeconds = 0,
                                            duetTimerTokens = 9,
                                            enforceBoardWordClueCheck = true
                                        )
                                    },
                                    label = { Text("دونفره مشارکتی (Duet)") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cn_preset_duet")
                                )
                                FilterChip(
                                    selected = timedSelected,
                                    onClick = {
                                        config = config.copy(
                                            turnTimerSeconds = 60,
                                            duetTimerTokens = if (config.mode == CodenamesMode.DUET_COOP) {
                                                7
                                            } else {
                                                config.duetTimerTokens
                                            },
                                            enforceBoardWordClueCheck = true
                                        )
                                    },
                                    label = { Text("سرعتی تایمردار") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cn_preset_timed")
                                )
                            }
                        }
                    }
                }

                // ۳. ژتون‌های نوبت دوئت (در حالت دوتایی همکاری)
                if (config.mode == CodenamesMode.DUET_COOP) {
                    item(key = "duet_tokens_card") {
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
                                Text(
                                    text = "تعداد ژتون‌های نوبت دوئت",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(7, 9, 11).forEach { tokens ->
                                        val selected = config.duetTimerTokens == tokens
                                        val desc = when (tokens) {
                                            7 -> "۷ ژتون (سخت)"
                                            11 -> "۱۱ ژتون (آسان)"
                                            else -> "۹ ژتون (استاندارد)"
                                        }
                                        FilterChip(
                                            selected = selected,
                                            onClick = { config = config.copy(duetTimerTokens = tokens) },
                                            label = { Text(desc) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("codenames_duet_tokens_chip_$tokens")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ۴. کنترل سخت‌گیرانه سرنخ روی صفحه
                item(key = "clue_check_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "بررسی سرنخ هم‌نام با کارت‌های صفحه",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "جلوگیری خودکار از ثبت سرنخی که شامل کلمات کشف‌نشده صفحه باشد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.enforceBoardWordClueCheck,
                                onCheckedChange = {
                                    config = config.copy(enforceBoardWordClueCheck = it)
                                },
                                modifier = Modifier.testTag("codenames_toggle_clue_check")
                            )
                        }
                    }
                }

                // ۵. واژگان سفارشی فارسی
                item(key = "custom_words_card") {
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
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "افزودن واژه سفارشی فارسی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "مجموع واژگان فعال: ${PersianDigits.format(CodenamesWordCatalog.buildWordPool(config.customWords).size)} واژه (${PersianDigits.format(config.customWords.size)} سفارشی)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customWordInput,
                                    onValueChange = {
                                        customWordInput = it.take(24)
                                        customWordError = null
                                    },
                                    label = { Text("واژه تک‌کلمه‌ای جدید") },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("codenames_custom_word_input")
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val trimmed = customWordInput.trim()
                                        val err = CodenamesWordCatalog.validateSingleWord(trimmed)
                                        if (err != null) {
                                            customWordError = err
                                        } else {
                                            val norm = PersianWordNormalizer.normalize(trimmed)
                                            val exists = config.customWords.any {
                                                PersianWordNormalizer.normalize(it) == norm
                                            }
                                            if (exists) {
                                                customWordError = "این واژه قبلاً اضافه شده است."
                                            } else {
                                                config = config.copy(customWords = config.customWords + trimmed)
                                                customWordInput = ""
                                                customWordError = null
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("codenames_add_custom_word_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("افزودن")
                                }
                            }
                            if (customWordError != null) {
                                Text(
                                    text = customWordError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (config.customWords.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    config.customWords.forEachIndexed { idx, word ->
                                        InputChip(
                                            selected = false,
                                            onClick = {
                                                config = config.copy(
                                                    customWords = config.customWords.filterIndexed { i, _ -> i != idx }
                                                )
                                            },
                                            label = { Text(word) },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "حذف $word",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("codenames_custom_word_chip_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "validation_err") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "codenames_settings_validation_error"
                        )
                    }
                }

                item(key = "save_btn") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("codenames_settings_save_button")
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
