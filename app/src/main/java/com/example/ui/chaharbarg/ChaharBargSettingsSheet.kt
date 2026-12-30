package com.example.ui.chaharbarg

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargMode
import com.example.ui.session.ErrorMessageCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChaharBargSettingsSheet(
    initialConfig: ChaharBargConfig,
    playerCountForValidation: Int,
    onSave: (ChaharBargConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    val effectivePlayers = playerCountForValidation.coerceIn(
        ChaharBargConstants.MIN_PLAYERS,
        ChaharBargConstants.MAX_PLAYERS
    )
    val validation = remember(config, effectivePlayers) {
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی چهاربرگ / پاسور",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chahar_barg_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات چهاربرگ"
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
                    .testTag("chahar_barg_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            ChaharBargConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }
                item(key = "cb_iranian_presets_card") {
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
                                text = "حالت‌های آماده محبوب",
                                style = MaterialTheme.typography.titleMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val presets = listOf(
                                    Triple(
                                        "classic_62",
                                        "کلاسیک ۶۲ (قفل سور ۵۰)",
                                        ChaharBargConfig.presetForMode(ChaharBargMode.CLASSIC_62).copy(targetWinScore = 62)
                                    ),
                                    Triple(
                                        "competitive_104",
                                        "رقابتی ۱۰۴",
                                        ChaharBargConfig.presetForMode(ChaharBargMode.COMPETITIVE_104)
                                    ),
                                    Triple(
                                        "open_face",
                                        "روباز آموزشی",
                                        ChaharBargConfig.presetForMode(ChaharBargMode.OPEN_FACE)
                                    )
                                )
                                presets.forEach { (key, label, presetConfig) ->
                                    val selected = config.mode == presetConfig.mode &&
                                        config.targetWinScore == presetConfig.targetWinScore
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = presetConfig.copy(turnTimerSeconds = config.turnTimerSeconds)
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
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cb_preset_chip_$key")
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "cb_mode_card") {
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
                                    imageVector = Icons.Filled.Style,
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
                                ChaharBargMode.entries.forEach { mode ->
                                    val selected = config.mode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = ChaharBargConfig.presetForMode(mode).copy(
                                                allowJackSurTenPoints = config.allowJackSurTenPoints,
                                                requireSingleJackForJackSur = config.requireSingleJackForJackSur,
                                                cancelOpponentSurOnSur = config.cancelOpponentSurOnSur,
                                                allowSurOnLastCardOfWave = config.allowSurOnLastCardOfWave,
                                                allowSurOnFinalWave = config.allowSurOnFinalWave,
                                                limitMaxThreeCardsPerCapture = config.limitMaxThreeCardsPerCapture,
                                                turnTimerSeconds = config.turnTimerSeconds
                                            )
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
                                            .testTag("cb_mode_chip_${mode.wireCode}")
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

                item(key = "cb_target_score_card") {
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
                                    text = "سقف امتیاز پایان مسابقه",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 62, 63, 64, 65, 100, 104).forEach { score ->
                                    val selected = config.targetWinScore == score
                                    val label = if (score == 0) {
                                        "تک‌دستی"
                                    } else {
                                        "${PersianDigits.format(score)} امتیاز"
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = config.copy(targetWinScore = score) },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cb_target_score_chip_$score")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "cb_timer_card") {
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
                                    text = "تایمر هر نوبت (اختیاری)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 20, 30, 45).forEach { sec ->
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
                                            .testTag("cb_timer_chip_$sec")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "cb_toggle_jack_sur_card") {
                    ChaharBargToggleCard(
                        title = "سور سرباز (+۱۰ امتیاز)",
                        subtitle = "اگر روی زمین دقیقاً یک سرباز باشد، زدن آن با سرباز ۱۰ امتیاز سور حساب شود.",
                        checked = config.allowJackSurTenPoints,
                        onCheckedChange = { enabled ->
                            config = config.copy(
                                allowJackSurTenPoints = enabled,
                                requireSingleJackForJackSur = true
                            )
                        },
                        testTag = "cb_toggle_jack_sur_ten"
                    )
                }

                item(key = "cb_toggle_cancel_opp_sur_card") {
                    ChaharBargToggleCard(
                        title = "حذف سورهای حریف در صورت سور زدن",
                        subtitle = "در صورت زدن سور، یک سور ثبت‌شده حریف در همین دست سوزانده می‌شود.",
                        checked = config.cancelOpponentSurOnSur,
                        onCheckedChange = { config = config.copy(cancelOpponentSurOnSur = it) },
                        testTag = "cb_toggle_cancel_opp_sur"
                    )
                }

                item(key = "cb_toggle_sur_last_card_wave_card") {
                    ChaharBargToggleCard(
                        title = "سور در برگ آخر موج",
                        subtitle = "خالی کردن زمین با آخرین کارت یک موج میانی سور محسوب شود (پیش‌فرض روشن).",
                        checked = config.allowSurOnLastCardOfWave,
                        onCheckedChange = { config = config.copy(allowSurOnLastCardOfWave = it) },
                        testTag = "cb_toggle_sur_last_card_wave"
                    )
                }

                item(key = "cb_toggle_sur_final_wave_card") {
                    ChaharBargToggleCard(
                        title = "سور در دست (موج) آخر",
                        subtitle = "خالی کردن زمین پیش از برگ نهایی در موج ششم/آخر سور محسوب شود (پیش‌فرض خاموش).",
                        checked = config.allowSurOnFinalWave,
                        onCheckedChange = { config = config.copy(allowSurOnFinalWave = it) },
                        testTag = "cb_toggle_sur_final_wave"
                    )
                }

                item(key = "cb_toggle_max_three_card") {
                    ChaharBargToggleCard(
                        title = "سقف ۳ کارت در هر جمع عددی",
                        subtitle = "در جمع ۱۱ عددی حداکثر ۳ کارت از زمین برداشته شود (بر سرباز اعمال نمی‌شود).",
                        checked = config.limitMaxThreeCardsPerCapture,
                        onCheckedChange = { config = config.copy(limitMaxThreeCardsPerCapture = it) },
                        testTag = "cb_toggle_limit_max_three"
                    )
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "cb_validation_err") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "cb_settings_validation_error"
                        )
                    }
                }

                item(key = "cb_save_btn") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("chahar_barg_settings_save_button")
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

@Composable
private fun ChaharBargToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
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
}
