package com.example.ui.uno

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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoMode
import com.example.ui.session.ErrorMessageCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnoSettingsSheet(
    initialConfig: UnoConfig,
    playerCountForValidation: Int,
    onSave: (UnoConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    val effectivePlayers = playerCountForValidation.coerceIn(
        UnoConstants.MIN_PLAYERS,
        UnoConstants.MAX_PLAYERS
    )
    val validation = remember(config, effectivePlayers) {
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("uno_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی اونو",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("uno_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات اونو"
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
                    .testTag("uno_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            UnoConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }
                // ۱. انتخاب حالت بازی (دورهمی / کلاسیک)
                item(key = "uno_mode_card") {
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
                                UnoMode.entries.forEach { mode ->
                                    val selected = config.mode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = when (mode) {
                                                UnoMode.CLASSIC -> config.copy(
                                                    mode = mode,
                                                    allowStackPlus2 = false,
                                                    allowStackPlus4OnPlus4 = false,
                                                    allowStackPlus4OnPlus2 = false,
                                                    allowStackSkip = false,
                                                    enableSevenZeroRule = false
                                                )
                                                UnoMode.PARTY_STACKING -> config.copy(
                                                    mode = mode,
                                                    allowStackPlus2 = true,
                                                    allowStackPlus4OnPlus4 = true
                                                )
                                                UnoMode.NO_MERCY -> config.copy(
                                                    mode = mode,
                                                    allowStackPlus2 = true,
                                                    allowStackPlus4OnPlus4 = true,
                                                    allowStackPlus4OnPlus2 = true,
                                                    enableSevenZeroRule = true
                                                )
                                                UnoMode.FLIP, UnoMode.ALL_WILD -> config.copy(mode = mode)
                                            }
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
                                            .testTag("uno_mode_chip_${mode.wireCode}")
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

                // ۲. امتیاز هدف مسابقه
                item(key = "uno_target_score_card") {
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
                                    text = "امتیاز هدف مسابقه",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 100, 250, 500).forEach { score ->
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
                                            .testTag("uno_target_score_chip_$score")
                                    )
                                }
                            }
                        }
                    }
                }

                // ۳. تایمر نوبت
                item(key = "uno_timer_card") {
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
                                listOf(0, 15, 20, 30).forEach { sec ->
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
                                            .testTag("uno_timer_chip_$sec")
                                    )
                                }
                            }
                        }
                    }
                }

                // ۳ب. سقف کارت حذف (فقط در حالت بی‌رحم / No Mercy)
                if (config.mode == UnoMode.NO_MERCY) {
                    item(key = "uno_mercy_limit_card") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("uno_mercy_limit_card"),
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
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "حد حذف بی‌رحمی (Mercy Rule)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "اگر تعداد کارت‌های دست بازیکن به این سقف برسد، بلافاصله از راند حذف می‌شود (قانون ۷-۰ و انباشتن صعودی +۲/+۴/+۶/+۱۰ نیز فعال است).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(20, 25, 30).forEach { limit ->
                                        val selected = config.mercyHandLimit == limit
                                        FilterChip(
                                            selected = selected,
                                            onClick = { config = config.copy(mercyHandLimit = limit) },
                                            label = { Text("${PersianDigits.format(limit)} کارت") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("uno_mercy_chip_$limit")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ۴. قوانین انباشتن و ۷-۰ (حالت دورهمی / کلاسیک)
                if (config.mode == UnoMode.PARTY_STACKING || config.mode == UnoMode.CLASSIC) {
                    item(key = "uno_party_rules_card") {
                        val isParty = config.mode == UnoMode.PARTY_STACKING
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "قوانین انباشتن و کارت‌های ویژه",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }

                                UnoToggleRow(
                                    title = "انباشتن +۲ روی +۲",
                                    subtitle = "انتقال و تجمیع جریمه +۲ به بازیکن بعدی",
                                    checked = isParty && config.allowStackPlus2,
                                    enabled = isParty,
                                    onCheckedChange = { config = config.copy(allowStackPlus2 = it) },
                                    testTag = "uno_toggle_stack_plus2"
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                UnoToggleRow(
                                    title = "انباشتن +۴ روی +۴",
                                    subtitle = "پاسخ به +۴ وحشی با یک +۴ دیگر",
                                    checked = isParty && config.allowStackPlus4OnPlus4,
                                    enabled = isParty,
                                    onCheckedChange = { config = config.copy(allowStackPlus4OnPlus4 = it) },
                                    testTag = "uno_toggle_stack_plus4_on_plus4"
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                UnoToggleRow(
                                    title = "انباشتن +۴ روی +۲",
                                    subtitle = "تشدید جریمه +۲ با کارت +۴ وحشی",
                                    checked = isParty && config.allowStackPlus4OnPlus2,
                                    enabled = isParty,
                                    onCheckedChange = { config = config.copy(allowStackPlus4OnPlus2 = it) },
                                    testTag = "uno_toggle_stack_plus4_on_plus2"
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                UnoToggleRow(
                                    title = "رد کردن پرش (Skip Pass-Along)",
                                    subtitle = "دفع اثر کارت پرش با انداختن یک پرش دیگر",
                                    checked = isParty && config.allowStackSkip,
                                    enabled = isParty,
                                    onCheckedChange = { config = config.copy(allowStackSkip = it) },
                                    testTag = "uno_toggle_stack_skip"
                                )
                            }
                        }
                    }

                    // ۴ب. قانون ۷-۰ در کارت مستقل برای دسترسی سریع
                    item(key = "uno_seven_zero_card") {
                        val isParty = config.mode == UnoMode.PARTY_STACKING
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
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                UnoToggleRow(
                                    title = "قانون ۷-۰ (تعویض و چرخش دست)",
                                    subtitle = "کارت ۷ تعویض دست با یک بازیکن؛ کارت ۰ چرخش تمام دست‌ها در جهت بازی",
                                    checked = isParty && config.enableSevenZeroRule,
                                    enabled = isParty,
                                    onCheckedChange = { config = config.copy(enableSevenZeroRule = it) },
                                    testTag = "uno_toggle_seven_zero"
                                )
                            }
                        }
                    }
                }

                // ۵. قوانین «تک کارت!» و چالش +۴
                item(key = "uno_security_rules_card") {
                    val supportsWd4Challenge = config.mode == UnoMode.CLASSIC || config.mode == UnoMode.PARTY_STACKING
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (supportsWd4Challenge) "تک کارت و چالش بلوف +۴" else "قانون «تک کارت!»",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            UnoToggleRow(
                                title = "الزام دکمه «تک کارت!» (UNO!)",
                                subtitle = "اگر بازیکن با ۱ کارت اعلام نکند، حریفان می‌توانند او را با +۲ کارت جریمه مچ‌گیری کنند.",
                                checked = config.enforceUnoCallout,
                                enabled = true,
                                onCheckedChange = { config = config.copy(enforceUnoCallout = it) },
                                testTag = "uno_toggle_enforce_uno"
                            )

                            if (supportsWd4Challenge) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                UnoToggleRow(
                                    title = "چالش بلوف +۴ وحشی",
                                    subtitle = "بررسی قانونی بودن بازی +۴؛ در صورت بلوف +۴/+۶ جریمه می‌گیرد وگرنه چالش‌گر +۶ می‌کشد.",
                                    checked = config.allowWildDrawFourChallenge,
                                    enabled = true,
                                    onCheckedChange = { config = config.copy(allowWildDrawFourChallenge = it) },
                                    testTag = "uno_toggle_wd4_challenge"
                                )
                            }
                        }
                    }
                }

                // ۵ب. چیدمان‌های محبوب ایرانی
                item(key = "uno_iranian_presets_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("uno_iranian_presets_card"),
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
                                    text = "چیدمان‌های محبوب ایرانی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val partyHotConfig = UnoConfig(
                                    mode = UnoMode.PARTY_STACKING,
                                    targetWinScore = 100,
                                    turnTimerSeconds = config.turnTimerSeconds,
                                    allowStackPlus2 = true,
                                    allowStackPlus4OnPlus4 = true,
                                    allowStackPlus4OnPlus2 = true,
                                    allowStackSkip = true,
                                    enableSevenZeroRule = true,
                                    enforceUnoCallout = true,
                                    allowWildDrawFourChallenge = true
                                )
                                val classicOfficialConfig = UnoConfig(
                                    mode = UnoMode.CLASSIC,
                                    targetWinScore = 250,
                                    turnTimerSeconds = config.turnTimerSeconds,
                                    allowStackPlus2 = false,
                                    allowStackPlus4OnPlus4 = false,
                                    allowStackPlus4OnPlus2 = false,
                                    allowStackSkip = false,
                                    enableSevenZeroRule = false,
                                    enforceUnoCallout = true,
                                    allowWildDrawFourChallenge = true
                                )
                                val noMercyConfig = UnoConfig(
                                    mode = UnoMode.NO_MERCY,
                                    targetWinScore = 0,
                                    turnTimerSeconds = config.turnTimerSeconds,
                                    allowStackPlus2 = true,
                                    allowStackPlus4OnPlus4 = true,
                                    allowStackPlus4OnPlus2 = true,
                                    enableSevenZeroRule = true,
                                    mercyHandLimit = 25,
                                    enforceUnoCallout = true
                                )
                                val flipConfig = UnoConfig(
                                    mode = UnoMode.FLIP,
                                    targetWinScore = 250,
                                    turnTimerSeconds = config.turnTimerSeconds,
                                    enforceUnoCallout = true
                                )
                                listOf(
                                    Triple("uno_preset_party_hot", "دورهمی پرهیجان (انباشت +۲/+۴ و ۷-۰)", partyHotConfig),
                                    Triple("uno_preset_classic_official", "کلاسیک رسمی", classicOfficialConfig),
                                    Triple("uno_preset_no_mercy", "بی‌رحم (No Mercy)", noMercyConfig),
                                    Triple("uno_preset_flip", "اونو فلیپ (دورو)", flipConfig)
                                ).forEach { (tag, label, preset) ->
                                    val selected = config == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = preset },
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
                                            .testTag(tag)
                                    )
                                }
                            }
                        }
                    }
                }

                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "uno_validation_err") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n"),
                            testTag = "uno_settings_validation_error"
                        )
                    }
                }

                item(key = "uno_save_btn") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("uno_settings_save_button")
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
private fun UnoToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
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
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = if (enabled) 1f else 0.6f
                )
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
