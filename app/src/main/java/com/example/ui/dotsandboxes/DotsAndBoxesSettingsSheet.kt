package com.example.ui.dotsandboxes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesGridPreset
import com.example.ui.session.ErrorMessageCard

/**
 * صفحه تنظیمات بازی «نقطه و خط» پیش از شروع مسابقه:
 * - انتخاب اندازه صفحه (`۴×۴` تا `۸×۸` نقطه)
 * - تنظیم تایمر اختیاری هر نوبت (غیرفعال یا `۱۵ / ۳۰ / ۴۵ / ۶۰` ثانیه با عبور خودکار قطعی)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DotsAndBoxesSettingsSheet(
    initialConfig: DotsAndBoxesConfig,
    playerCountForValidation: Int,
    onSave: (DotsAndBoxesConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    val clampedCount = playerCountForValidation.coerceAtLeast(DotsAndBoxesConstants.MIN_PLAYERS)
    val validation = remember(config, clampedCount) {
        config.validate(clampedCount)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("dots_and_boxes_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی نقطه و خط",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_dots_and_boxes_settings_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن تنظیمات")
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
                    .testTag("dots_and_boxes_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            DotsAndBoxesConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }
                item(key = "quick_presets") {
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
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val quickPresets = listOf(
                                    Triple("سریع ۴×۴", "db_quick_preset_fast4") { 4 to 15_000L },
                                    Triple("استاندارد ۵×۵", "db_quick_preset_std5") { 5 to 0L },
                                    Triple("تورنمنت ۷×۷", "db_quick_preset_tourney7") { 7 to 30_000L }
                                )
                                quickPresets.forEach { (label, tag, specProvider) ->
                                    val (side, timerMs) = specProvider()
                                    val expectedTimer = if (timerMs == 0L) null else timerMs
                                    val selected = config.dotsRows == side &&
                                        config.dotsCols == side &&
                                        config.turnTimeLimitMs == expectedTimer
                                    Surface(
                                        selected = selected,
                                        onClick = {
                                            config = config.copy(
                                                dotsRows = side,
                                                dotsCols = side,
                                                turnTimeLimitMs = expectedTimer
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag(tag),
                                        shape = MaterialTheme.shapes.small,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "grid_presets") {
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
                                    imageVector = Icons.Filled.Grid4x4,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "اندازه صفحه بازی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "صفحه‌های کوچک برای بازی سریع دونفره و صفحه‌های ۷×۷ و ۸×۸ برای گروه‌های ۴ تا ۶ نفره عالی هستند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            DotsAndBoxesGridPreset.entries.forEach { preset ->
                                val selected = config.dotsRows == preset.dotsPerSide
                                OutlinedCard(
                                    onClick = {
                                        config = config.copy(
                                            dotsRows = preset.dotsPerSide,
                                            dotsCols = preset.dotsPerSide
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag("db_grid_preset_${preset.dotsPerSide}"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${preset.titleFa} — ${preset.summaryFa}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            val edgeCount = 2 * preset.dotsPerSide * (preset.dotsPerSide - 1)
                                            Text(
                                                text = "${dbBidiIsolate(PersianDigits.format(edgeCount))} خط قابل انتخاب",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "انتخاب‌شده",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "turn_timer") {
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
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "تایمر اختیاری هر نوبت",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "در صورت اتمام زمان نوبت، نوبت به‌صورت قطعی و بدون کشیدن خط به بازیکن بعدی منتقل می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val currentSec = ((config.turnTimeLimitMs ?: 0L) / 1_000L).toInt()
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DotsAndBoxesConstants.ALLOWED_TURN_TIMERS_SEC.forEach { sec ->
                                    val label = if (sec == 0) {
                                        "بدون تایمر"
                                    } else {
                                        "${dbBidiIsolate(PersianDigits.format(sec))} ثانیه"
                                    }
                                    FilterChip(
                                        selected = currentSec == sec,
                                        onClick = {
                                            config = config.copy(
                                                turnTimeLimitMs = if (sec == 0) null else sec * 1_000L
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("db_timer_$sec")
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
                            testTag = "dots_and_boxes_settings_error"
                        )
                    }
                }

                item(key = "save_button") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("save_dots_and_boxes_settings_button")
                    ) {
                        Text(
                            text = "ثبت تنظیمات در اتاق",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
