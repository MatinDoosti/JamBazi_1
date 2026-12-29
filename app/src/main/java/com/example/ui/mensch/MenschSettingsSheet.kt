package com.example.ui.mensch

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.ui.session.ErrorMessageCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenschSettingsSheet(
    initialConfig: MenschConfig,
    playerCountForValidation: Int,
    onSave: (MenschConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    val effectivePlayers = playerCountForValidation.coerceIn(
        MenschConstants.MIN_PLAYERS,
        MenschConstants.MAX_PLAYERS
    )
    val validation = remember(config, effectivePlayers) {
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("mensch_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی منچ",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mensch_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات منچ"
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
                    .testTag("mensch_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "mensch_iranian_presets_card") {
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
                                    text = "حالت‌های آماده منچ ایرانی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val isClassic = config.threeRollsWhenEmpty &&
                                    config.tripleSixForfeitsTurn &&
                                    !config.safeStartSquares &&
                                    !config.fastStartOnePawnOut &&
                                    !config.bonusRollOnCapture
                                val isFastParty = config.threeRollsWhenEmpty &&
                                    config.tripleSixForfeitsTurn &&
                                    config.safeStartSquares &&
                                    config.fastStartOnePawnOut &&
                                    config.bonusRollOnCapture
                                FilterChip(
                                    selected = isClassic,
                                    onClick = {
                                        config = MenschConfig.CLASSIC_IRANIAN.copy(
                                            turnTimerSeconds = config.turnTimerSeconds
                                        )
                                    },
                                    leadingIcon = if (isClassic) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text("منچ کلاسیک ایرانی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("mensch_preset_classic")
                                )
                                FilterChip(
                                    selected = isFastParty,
                                    onClick = {
                                        config = MenschConfig.FAST_PARTY.copy(
                                            turnTimerSeconds = config.turnTimerSeconds
                                        )
                                    },
                                    leadingIcon = if (isFastParty) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text("منچ سریع دورهمی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("mensch_preset_fast")
                                )
                            }
                        }
                    }
                }

                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            MenschConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }

                item(key = "mensch_dice_rules_card") {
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "قوانین تاس منچ ایرانی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            MenschSwitchRow(
                                title = "۳ بار تاس در زمین خالی",
                                subtitle = "اگر هیچ مهره‌ای روی مسیر و خانه پایان ندارید، تا ۳ بار برای آوردن ۶ تاس بریزید.",
                                checked = config.threeRollsWhenEmpty,
                                onCheckedChange = { config = config.copy(threeRollsWhenEmpty = it) },
                                testTag = "mensch_three_rolls_switch"
                            )
                            MenschSwitchRow(
                                title = "محدودیت ۳ تا ۶ پیاپی",
                                subtitle = "پس از سومین ۶ پیاپی و حرکت مهره، جایزه تاس اضافه متوقف و نوبت واگذار می‌شود.",
                                checked = config.tripleSixForfeitsTurn,
                                onCheckedChange = { config = config.copy(tripleSixForfeitsTurn = it) },
                                testTag = "mensch_triple_six_switch"
                            )
                        }
                    }
                }

                item(key = "mensch_capture_card") {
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
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "قانون خانه شروع",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            MenschSwitchRow(
                                title = "امن بودن خانه ورود رنگی حریف",
                                subtitle = "در صورت فعال بودن، مهره ایستاده روی خانه شروع خودش زده نمی‌شود (در منچ کلاسیک خاموش است).",
                                checked = config.safeStartSquares,
                                onCheckedChange = { config = config.copy(safeStartSquares = it) },
                                testTag = "mensch_safe_start_switch"
                            )
                            MenschSwitchRow(
                                title = "شروع سریع با یک مهره بیرون",
                                subtitle = "هر بازیکن از ابتدای بازی یک مهره روی خانه شروع خود دارد تا هیجان از دور اول آغاز شود.",
                                checked = config.fastStartOnePawnOut,
                                onCheckedChange = { config = config.copy(fastStartOnePawnOut = it) },
                                testTag = "mensch_fast_start_switch"
                            )
                            MenschSwitchRow(
                                title = "تاس جایزه پس از زدن حریف",
                                subtitle = "زدن مهره حریف یک تاس جایزه فوری می‌دهد و در شمارش ۳ تا ۶ پیاپی حساب نمی‌شود.",
                                checked = config.bonusRollOnCapture,
                                onCheckedChange = { config = config.copy(bonusRollOnCapture = it) },
                                testTag = "mensch_bonus_capture_switch"
                            )
                        }
                    }
                }

                item(key = "mensch_timer_card") {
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
                                    text = "تایمر هر نوبت",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MenschConstants.ALLOWED_TURN_TIMERS_SEC.forEach { sec ->
                                    val selected = config.turnTimerSeconds == sec
                                    val label = if (sec == 0) "بدون محدودیت" else "${PersianDigits.format(sec)} ثانیه"
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(turnTimerSeconds = sec) },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("mensch_timer_chip_$sec")
                                    )
                                }
                            }
                        }
                    }
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "validation_error") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "mensch_settings_error"
                        )
                    }
                }

                item(key = "save_button") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("mensch_settings_save_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ذخیره تنظیمات منچ")
                    }
                }
            }
        }
    }
}

@Composable
private fun MenschSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
