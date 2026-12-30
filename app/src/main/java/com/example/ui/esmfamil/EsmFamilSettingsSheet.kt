package com.example.ui.esmfamil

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.ui.session.ErrorMessageCard

/**
 * صفحه/برگه تنظیمات کامل «اسم فامیل» پیش از شروع مسابقه:
 * - انتخاب از ۱۱ ستون پیش‌فرض فارسی، افزودن ستون دلخواه، تغییر نام، حذف و جابه‌جایی (`۱..۱۵` ستون)
 * - تنظیم تعداد راند (`۱..۲۰`)
 * - تنظیم حد نصاب «استپ» (`۱..تعداد بازیکنان`)
 * - تایمر اختیاری راند (`۶۰ / ۹۰ / ۱۲۰ / ۱۸۰` ثانیه)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EsmFamilSettingsSheet(
    initialConfig: EsmFamilConfig,
    playerCountForValidation: Int,
    onSave: (EsmFamilConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    val effectiveMaxStop = playerCountForValidation.coerceIn(
        EsmFamilConstants.MIN_PLAYERS,
        EsmFamilConstants.MAX_PLAYERS
    )
    var config by remember(initialConfig) {
        mutableStateOf(
            initialConfig.copy(
                stopThreshold = initialConfig.stopThreshold.coerceIn(1, effectiveMaxStop)
            )
        )
    }
    var newCategoryInput by remember { mutableStateOf("") }
    var renameTargetIndex by remember { mutableStateOf<Int?>(null) }
    var renameText by remember { mutableStateOf("") }

    val validation = remember(config, effectiveMaxStop) {
        config.validate(effectiveMaxStop)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("esm_famil_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی اسم فامیل",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_esm_famil_settings_button")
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
                    .testTag("esm_famil_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            EsmFamilConfig.fromRawConfigMap(entries).onSuccess { loaded ->
                                config = loaded.copy(stopThreshold = loaded.stopThreshold.coerceIn(1, effectiveMaxStop))
                            }
                        }
                    }
                }
                // تعداد راندها
                item(key = "rounds_stepper") {
                    StepperSettingCard(
                        title = "تعداد راندها",
                        subtitle = "از ۱ تا ۲۰ راند با حروف استاندارد فارسی",
                        valueText = "${PersianDigits.format(config.totalRounds)} راند",
                        canDecrement = config.totalRounds > EsmFamilConstants.MIN_ROUNDS,
                        canIncrement = config.totalRounds < EsmFamilConstants.MAX_ROUNDS,
                        minusTag = "rounds_minus_button",
                        plusTag = "rounds_plus_button",
                        valueTag = "rounds_value_text",
                        onDecrement = { config = config.copy(totalRounds = config.totalRounds - 1) },
                        onIncrement = { config = config.copy(totalRounds = config.totalRounds + 1) }
                    )
                }

                // حد نصاب استپ
                item(key = "stop_threshold_stepper") {
                    StepperSettingCard(
                        title = "تعداد استپ برای قفل شدن",
                        subtitle = "از ۱ تا ${PersianDigits.format(effectiveMaxStop)} نفر (حداکثر به تعداد بازیکنان)",
                        valueText = "${PersianDigits.format(config.stopThreshold)} نفر",
                        canDecrement = config.stopThreshold > 1,
                        canIncrement = config.stopThreshold < effectiveMaxStop,
                        minusTag = "stop_threshold_minus_button",
                        plusTag = "stop_threshold_plus_button",
                        valueTag = "stop_threshold_value_text",
                        onDecrement = { config = config.copy(stopThreshold = config.stopThreshold - 1) },
                        onIncrement = { config = config.copy(stopThreshold = config.stopThreshold + 1) }
                    )
                }

                // تایمر اختیاری راند
                item(key = "round_timer") {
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
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("تایمر اختیاری هر راند", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (config.roundTimeLimitMs != null) {
                                            "قفل خودکار با پایان زمان راند"
                                        } else {
                                            "غیرفعال (فقط با زدن استپ قفل می‌شود)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.roundTimeLimitMs != null,
                                    onCheckedChange = { enabled ->
                                        config = config.copy(
                                            roundTimeLimitMs = if (enabled) 90_000L else null
                                        )
                                    },
                                    modifier = Modifier.testTag("timer_toggle_switch")
                                )
                            }

                            val currentSec = (config.roundTimeLimitMs ?: 0L) / 1_000L
                            if (config.roundTimeLimitMs != null) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(60L, 90L, 120L, 180L).forEach { sec ->
                                        FilterChip(
                                            selected = currentSec == sec,
                                            onClick = { config = config.copy(roundTimeLimitMs = sec * 1_000L) },
                                            label = { Text("${PersianDigits.format(sec.toInt())} ثانیه") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("timer_option_$sec")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // چیدمان‌های محبوب ایرانی
                item(key = "popular_presets_card") {
                    val classicCategories = EsmFamilConstants.DEFAULT_CATEGORIES
                    val quickCategories = listOf("اسم", "فامیل", "شهر", "کشور", "میوه", "غذا", "رنگ")
                    val proCategories = EsmFamilConstants.DEFAULT_CATEGORIES + listOf("گل", "فیلم")

                    val classicSelected = config.categories == classicCategories &&
                        config.totalRounds == 5 &&
                        config.roundTimeLimitMs == null &&
                        config.stopThreshold == 1
                    val quickSelected = config.categories == quickCategories &&
                        config.totalRounds == 3 &&
                        config.roundTimeLimitMs == 60_000L &&
                        config.stopThreshold == 1
                    val proSelected = config.categories == proCategories &&
                        config.totalRounds == 7 &&
                        config.roundTimeLimitMs == 90_000L &&
                        config.stopThreshold == 2.coerceAtMost(effectiveMaxStop)

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("esmfamil_popular_presets_card"),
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
                                            categories = classicCategories,
                                            totalRounds = 5,
                                            roundTimeLimitMs = null,
                                            stopThreshold = 1
                                        )
                                    },
                                    label = { Text("کلاسیک ایرانی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ef_preset_classic")
                                )
                                FilterChip(
                                    selected = quickSelected,
                                    onClick = {
                                        config = config.copy(
                                            categories = quickCategories,
                                            totalRounds = 3,
                                            roundTimeLimitMs = 60_000L,
                                            stopThreshold = 1
                                        )
                                    },
                                    label = { Text("دورهمی سریع") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ef_preset_quick")
                                )
                                FilterChip(
                                    selected = proSelected,
                                    onClick = {
                                        config = config.copy(
                                            categories = proCategories,
                                            totalRounds = 7,
                                            roundTimeLimitMs = 90_000L,
                                            stopThreshold = 2.coerceAtMost(effectiveMaxStop)
                                        )
                                    },
                                    label = { Text("حرفه‌ای پرتنوع") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ef_preset_pro")
                                )
                            }
                        }
                    }
                }

                // انتخاب سریع از ۱۱ ستون پیش‌فرض فارسی
                item(key = "default_categories_toggles") {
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
                                text = "ستون‌های پیش‌فرض فارسی (${PersianDigits.format(config.categories.size)} از ۱۵ ستون)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EsmFamilConstants.DEFAULT_CATEGORIES.forEach { preset ->
                                    val normalizedPreset = PersianWordNormalizer.normalize(preset)
                                    val existingIdx = config.categories.indexOfFirst {
                                        PersianWordNormalizer.normalize(it) == normalizedPreset
                                    }
                                    val selected = existingIdx >= 0
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = if (selected && config.categories.size > 1) {
                                                config.withRemovedCategory(existingIdx)
                                            } else if (!selected && config.categories.size < EsmFamilConstants.MAX_CATEGORIES) {
                                                config.withAddedCategory(preset)
                                            } else {
                                                config
                                            }
                                        },
                                        label = { Text(preset) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("preset_category_$preset")
                                    )
                                }
                            }
                        }
                    }
                }

                // افزودن ستون دلخواه
                item(key = "add_custom_category") {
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
                            Text("افزودن ستون سفارشی", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newCategoryInput,
                                    onValueChange = { newCategoryInput = it.take(24) },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                    label = { Text("نام ستون (مثلاً فیلم یا گل)") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_category_input")
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val clean = newCategoryInput.trim()
                                        if (clean.isNotEmpty() && config.categories.size < EsmFamilConstants.MAX_CATEGORIES) {
                                            config = config.withAddedCategory(clean)
                                            newCategoryInput = ""
                                        }
                                    },
                                    enabled = newCategoryInput.isNotBlank() &&
                                        config.categories.size < EsmFamilConstants.MAX_CATEGORIES,
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("add_category_button")
                                ) {
                                    Text("افزودن")
                                }
                            }
                        }
                    }
                }

                // فهرست ستون‌های فعال با امکان جابه‌جایی، ویرایش و حذف
                item(key = "active_categories_header") {
                    Text(
                        text = "ترتیب ستون‌های فعال (${PersianDigits.format(config.categories.size)} مورد)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                itemsIndexed(
                    items = config.categories,
                    key = { idx, item -> "$idx-$item" }
                ) { index, category ->
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_category_row_$index"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${PersianDigits.format(index + 1)}. $category",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { config = config.withReorderedCategory(index, index - 1) },
                                enabled = index > 0,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "بالا بردن ستون")
                            }
                            IconButton(
                                onClick = { config = config.withReorderedCategory(index, index + 1) },
                                enabled = index < config.categories.lastIndex,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "پایین بردن ستون")
                            }
                            IconButton(
                                onClick = {
                                    renameTargetIndex = index
                                    renameText = category
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "تغییر نام ستون")
                            }
                            IconButton(
                                onClick = { config = config.withRemovedCategory(index) },
                                enabled = config.categories.size > EsmFamilConstants.MIN_CATEGORIES,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("remove_category_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "حذف ستون",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "validation_errors") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "esm_famil_settings_error"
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
                            .testTag("save_esm_famil_settings_button")
                    ) {
                        Text(
                            text = "ثبت تنظیمات در اتاق",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    val idx = renameTargetIndex
    if (idx != null) {
        AlertDialog(
            onDismissRequest = { renameTargetIndex = null },
            title = { Text("ویرایش نام ستون") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(24) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    label = { Text("نام جدید ستون") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank() && idx in config.categories.indices) {
                            config = config.withEditedCategory(idx, renameText)
                        }
                        renameTargetIndex = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameTargetIndex = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun StepperSettingCard(
    title: String,
    subtitle: String,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    minusTag: String,
    plusTag: String,
    valueTag: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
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
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(minusTag)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "کاهش")
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag(valueTag)
                )
                FilledTonalIconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(plusTag)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "افزایش")
                }
            }
        }
    }
}
