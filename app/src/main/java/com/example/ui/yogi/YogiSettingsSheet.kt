package com.example.ui.yogi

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Style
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
import com.example.game.yogi.YogiCardCatalog
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiCustomCardSpec
import com.example.game.yogi.YogiMode
import com.example.ui.session.ErrorMessageCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun YogiSettingsSheet(
    initialConfig: YogiConfig,
    playerCountForValidation: Int,
    onSave: (YogiConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var customCardTitleDraft by remember { mutableStateOf("") }
    var customCardColorDraft by remember { mutableStateOf(YogiCardColor.GREEN) }
    var customCardPhysicalDraft by remember { mutableStateOf(false) }

    val effectivePlayers = playerCountForValidation.coerceIn(
        YogiConstants.MIN_PLAYERS,
        YogiConstants.MAX_PLAYERS
    )
    val validation = remember(config, effectivePlayers) {
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("yogi_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی یوگی",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("yogi_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات یوگی"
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
                    .testTag("yogi_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            YogiConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }
                item(key = "yg_quick_presets_card") {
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
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                    .testTag("yogi_presets_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = config.mode == YogiMode.PARTY_LIVES && config.livesPerPlayer == 2 && config.poseAdoptTimerSeconds == 15,
                                    onClick = {
                                        config = config.copy(
                                            mode = YogiMode.PARTY_LIVES,
                                            livesPerPlayer = 2,
                                            poseAdoptTimerSeconds = 15,
                                            includePhysicalCardChallenges = true
                                        )
                                    },
                                    label = { Text("جمع خانوادگی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("yg_preset_family")
                                )
                                FilterChip(
                                    selected = !config.includePhysicalCardChallenges && config.mode == YogiMode.CLASSIC_ELIMINATION && config.poseAdoptTimerSeconds == 15,
                                    onClick = {
                                        config = config.copy(
                                            mode = YogiMode.CLASSIC_ELIMINATION,
                                            livesPerPlayer = 1,
                                            poseAdoptTimerSeconds = 15,
                                            includePhysicalCardChallenges = false
                                        )
                                    },
                                    label = { Text("فقط با گوشی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("yg_preset_no_props")
                                )
                                FilterChip(
                                    selected = config.mode == YogiMode.GURU_DOUBLE && config.livesPerPlayer == 1 && config.poseAdoptTimerSeconds == 10,
                                    onClick = {
                                        config = config.copy(
                                            mode = YogiMode.GURU_DOUBLE,
                                            livesPerPlayer = 1,
                                            poseAdoptTimerSeconds = 10,
                                            includePhysicalCardChallenges = false
                                        )
                                    },
                                    label = { Text("چالش سرعتی") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("yg_preset_speed")
                                )
                            }
                        }
                    }
                }
                item(key = "yg_mode_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "حالت بازی یوگی",
                                style = MaterialTheme.typography.titleMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                YogiMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = config.mode == mode,
                                        onClick = {
                                            config = config.copy(
                                                mode = mode,
                                                livesPerPlayer = mode.defaultLives
                                            )
                                        },
                                        label = { Text(mode.titleFa) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("yg_mode_chip_${mode.wireCode}")
                                    )
                                }
                            }
                            Text(
                                text = config.mode.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "yg_lives_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "تعداد جان هر بازیکن",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 2, 3).forEach { lives ->
                                    FilterChip(
                                        selected = config.livesPerPlayer == lives,
                                        onClick = { config = config.copy(livesPerPlayer = lives) },
                                        label = { Text("${PersianDigits.format(lives)} جان") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("yg_lives_chip_$lives")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "yg_timer_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "مهلت اجرای حرکت جدید",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 10, 15, 20).forEach { sec ->
                                    val label = if (sec == 0) "بدون تایمر" else "${PersianDigits.format(sec)} ثانیه"
                                    FilterChip(
                                        selected = config.poseAdoptTimerSeconds == sec,
                                        onClick = { config = config.copy(poseAdoptTimerSeconds = sec) },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("yg_timer_chip_$sec")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "yg_physical_cards_toggle") {
                    val deckCount = remember(config.includePhysicalCardChallenges, config.customCards) {
                        YogiCardCatalog.resolveDeck(
                            includePhysicalCardChallenges = config.includePhysicalCardChallenges,
                            customCards = config.sanitizedCustomCards()
                        ).size
                    }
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
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "کارت‌های نیازمند کارت/کاغذ واقعی \uD83C\uDCCF",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = if (config.includePhysicalCardChallenges) {
                                        "فعال (${PersianDigits.format(deckCount)} کارت شامل چالش‌های تعادلی با کارت/کاغذ واقعی)"
                                    } else {
                                        "خاموش (${PersianDigits.format(deckCount)} کارت — ۱۰۰٪ فقط با گوشی بدون وسیله اضافی)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.includePhysicalCardChallenges,
                                onCheckedChange = { checked ->
                                    config = config.copy(includePhysicalCardChallenges = checked)
                                },
                                modifier = Modifier.testTag("yg_physical_cards_switch")
                            )
                        }
                    }
                }

                item(key = "yg_custom_cards_editor") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "کارت‌های حرکتی سفارشی (${PersianDigits.format(config.customCards.size)}/${PersianDigits.format(YogiConstants.MAX_CUSTOM_CARDS)})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = customCardTitleDraft,
                                onValueChange = {
                                    customCardTitleDraft = it.take(YogiConstants.MAX_CUSTOM_CARD_CHARS)
                                },
                                label = { Text("عنوان حرکت سفارشی (مثلاً: چشم چپ را ببند)") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("yg_custom_card_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                YogiCardColor.entries.forEach { color ->
                                    FilterChip(
                                        selected = customCardColorDraft == color,
                                        onClick = { customCardColorDraft = color },
                                        label = { Text(color.subtitleFa) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("yg_custom_color_${color.wireCode}")
                                    )
                                }
                                FilterChip(
                                    selected = customCardPhysicalDraft,
                                    onClick = { customCardPhysicalDraft = !customCardPhysicalDraft },
                                    label = { Text("کارت واقعی \uD83C\uDCCF") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("yg_custom_physical_chip")
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val cleaned = customCardTitleDraft.trim()
                                    if (cleaned.isNotEmpty() && config.customCards.size < YogiConstants.MAX_CUSTOM_CARDS) {
                                        config = config.copy(
                                            customCards = config.customCards + YogiCustomCardSpec(
                                                titleFa = cleaned,
                                                color = customCardColorDraft,
                                                requiresPhysicalCard = customCardPhysicalDraft
                                            )
                                        )
                                        customCardTitleDraft = ""
                                    }
                                },
                                enabled = customCardTitleDraft.isNotBlank() && config.customCards.size < YogiConstants.MAX_CUSTOM_CARDS,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("yg_add_custom_card_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("افزودن کارت سفارشی")
                            }

                            config.customCards.forEachIndexed { idx, spec ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("yg_custom_card_item_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${PersianDigits.format(idx + 1)}. ${spec.titleFa}",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = "${spec.color.subtitleFa}${if (spec.requiresPhysicalCard) " • کارت واقعی \uD83C\uDCCF" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                config = config.copy(
                                                    customCards = config.customCards.filterIndexed { i, _ -> i != idx }
                                                )
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("yg_remove_custom_card_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "حذف کارت سفارشی"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val validationResult = validation
                if (validationResult is ConfigValidationResult.Invalid) {
                    item(key = "yg_validation_error") {
                        ErrorMessageCard(
                            message = validationResult.errorsFa.joinToString("\n"),
                            testTag = "yg_validation_error_card"
                        )
                    }
                }

                item(key = "yg_save_button") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("yogi_settings_save_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره تنظیمات یوگی")
                    }
                }
            }
        }
    }
}
