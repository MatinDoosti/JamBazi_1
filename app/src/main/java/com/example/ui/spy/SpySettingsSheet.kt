package com.example.ui.spy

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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyLocationCatalog
import com.example.game.spy.SpySimilarWordCatalog
import com.example.game.spy.SpyVariantMode
import com.example.ui.session.ErrorMessageCard

/**
 * صفحه تنظیمات بازی «جاسوس» پیش از شروع مسابقه با پشتیبانی کامل از ۵ حالت:
 * - ساده، کلاسیک (بانقش)، جاسوس سیاه (کلانتر/جوکر/راهنما)، جاسوس کور (کلمات مشابه/خبرچین) و مستر وایت
 * - تعداد جاسوس/نفوذی، تعداد راندها (۱ تا ۱۰) و مدت گفتگو (۳، ۵، ۷، ۱۰ دقیقه)
 * - مکان‌های فارسی + سفارشی (برای حالت‌های مکان‌محور) و جفت‌کلمات مشابه + سفارشی (برای جاسوس کور و مستر وایت)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpySettingsSheet(
    initialConfig: SpyConfig,
    playerCountForValidation: Int,
    onSave: (SpyConfig) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presetsSection: (@Composable (Map<String, String>, (Map<String, String>) -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var newCustomLocationInput by remember { mutableStateOf("") }
    var customInputError by remember { mutableStateOf<String?>(null) }
    var newCitizenWordInput by remember { mutableStateOf("") }
    var newSpyWordInput by remember { mutableStateOf("") }
    var customPairError by remember { mutableStateOf<String?>(null) }

    val effectivePlayers = playerCountForValidation.coerceAtLeast(SpyConstants.MIN_PLAYERS)
    val resolvedMode = config.resolvedVariantMode
    val maxSpiesAllowed = SpyConfig.maxSpiesForPlayerCount(effectivePlayers)
    val validation = remember(config, effectivePlayers) {
        config.validate(effectivePlayers)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("spy_settings_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "تنظیمات بازی جاسوس",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("spy_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن تنظیمات جاسوس"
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
                    .testTag("spy_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (presetsSection != null) {
                    item(key = "presets_section") {
                        presetsSection(config.toRawConfigMap()) { entries ->
                            SpyConfig.fromRawConfigMap(entries).onSuccess { config = it }
                        }
                    }
                }
                // بخش ۰: انتخاب یکی از ۵ حالت محبوب بازی جاسوس
                item(key = "variant_mode_card") {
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
                                    text = "حالت بازی (۵ سبک محبوب)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SpyVariantMode.entries.forEach { mode ->
                                    val selected = resolvedMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = when (mode) {
                                                SpyVariantMode.SIMPLE_LOCATION -> config.copy(
                                                    variantMode = mode,
                                                    showLocationRoles = false
                                                )
                                                SpyVariantMode.CLASSIC_ROLES -> config.copy(
                                                    variantMode = mode,
                                                    showLocationRoles = true
                                                )
                                                SpyVariantMode.BLACK_SPY -> config.copy(
                                                    variantMode = mode,
                                                    showLocationRoles = false,
                                                    enableSheriff = true,
                                                    enableJoker = effectivePlayers >= 5,
                                                    enableSpyHint = true
                                                )
                                                SpyVariantMode.BLIND_SPY -> config.copy(
                                                    variantMode = mode,
                                                    showLocationRoles = false,
                                                    enableInformant = effectivePlayers >= 5
                                                )
                                                SpyVariantMode.MR_WHITE -> config.copy(
                                                    variantMode = mode,
                                                    showLocationRoles = false,
                                                    enableUndercoverInMrWhite = effectivePlayers >= 5
                                                )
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
                                            .testTag("spy_mode_chip_${mode.wireCode}")
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("spy_mode_summary_box"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${resolvedMode.titleFa} (حداقل ${PersianDigits.format(resolvedMode.minPlayers)} بازیکن)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = resolvedMode.shortSummaryFa,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "iranian_presets_card") {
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
                                    text = "چیدمان‌های محبوب ایرانی",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            val presets = listOf(
                                Triple("classic", "جاسوس کلاسیک", config.copy(
                                    variantMode = SpyVariantMode.CLASSIC_ROLES,
                                    showLocationRoles = true,
                                    roundDurationSeconds = 5 * 60,
                                    enableSpyHint = false,
                                )),
                                Triple("black", "جاسوس سیاه (کلانتر و جوکر)", config.copy(
                                    variantMode = SpyVariantMode.BLACK_SPY,
                                    showLocationRoles = false,
                                    enableSheriff = true,
                                    enableJoker = effectivePlayers >= 5,
                                    enableSpyHint = true,
                                    roundDurationSeconds = 5 * 60,
                                )),
                                Triple("mr_white", "آقای سفید (Mr. White)", config.copy(
                                    variantMode = SpyVariantMode.MR_WHITE,
                                    showLocationRoles = false,
                                    enableUndercoverInMrWhite = effectivePlayers >= 5,
                                    roundDurationSeconds = 5 * 60,
                                )),
                                Triple("blind", "جاسوس کور (کلمات مشابه)", config.copy(
                                    variantMode = SpyVariantMode.BLIND_SPY,
                                    showLocationRoles = false,
                                    enableInformant = effectivePlayers >= 5,
                                    roundDurationSeconds = 5 * 60,
                                )),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { (id, labelFa, targetConfig) ->
                                    val selected = resolvedMode == targetConfig.variantMode &&
                                        config.showLocationRoles == targetConfig.showLocationRoles
                                    FilterChip(
                                        selected = selected,
                                        onClick = { config = targetConfig },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(labelFa) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("spy_preset_$id")
                                    )
                                }
                            }
                        }
                    }
                }

                // بخش ۱: تعداد جاسوس‌ها و تعداد راندها
                item(key = "counts_card") {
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
                            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                    text = "ساختار مسابقه",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            val spyCountTitle = when (resolvedMode) {
                                SpyVariantMode.BLIND_SPY -> "تعداد جاسوس‌های کور"
                                SpyVariantMode.MR_WHITE -> "تعداد نفوذی‌ها (کنار مستر وایت)"
                                else -> "تعداد جاسوس‌ها"
                            }
                            StepperSettingRow(
                                title = spyCountTitle,
                                subtitle = "حداکثر مجاز برای ${PersianDigits.format(effectivePlayers)} بازیکن: ${PersianDigits.format(maxSpiesAllowed)} نفر",
                                value = config.spyCount,
                                minValue = SpyConstants.MIN_SPIES,
                                maxValue = SpyConstants.MAX_SPIES,
                                onDecrement = {
                                    config = config.copy(
                                        spyCount = (config.spyCount - 1).coerceAtLeast(SpyConstants.MIN_SPIES)
                                    )
                                },
                                onIncrement = {
                                    config = config.copy(
                                        spyCount = (config.spyCount + 1).coerceAtMost(SpyConstants.MAX_SPIES)
                                    )
                                },
                                valueTestTag = "spy_count_value",
                                decrementTestTag = "spy_count_decrement",
                                incrementTestTag = "spy_count_increment"
                            )

                            StepperSettingRow(
                                title = "تعداد راندهای مسابقه",
                                subtitle = "هر راند با قرعه‌کشی جدید (۱ تا ۱۰)",
                                value = config.totalRounds,
                                minValue = SpyConstants.MIN_ROUNDS,
                                maxValue = SpyConstants.MAX_ROUNDS,
                                onDecrement = {
                                    config = config.copy(
                                        totalRounds = (config.totalRounds - 1).coerceAtLeast(SpyConstants.MIN_ROUNDS)
                                    )
                                },
                                onIncrement = {
                                    config = config.copy(
                                        totalRounds = (config.totalRounds + 1).coerceAtMost(SpyConstants.MAX_ROUNDS)
                                    )
                                },
                                valueTestTag = "spy_rounds_value",
                                decrementTestTag = "spy_rounds_decrement",
                                incrementTestTag = "spy_rounds_increment"
                            )
                        }
                    }
                }

                // بخش ۲: مدت زمان هر راند
                item(key = "duration_card") {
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
                                    text = "مدت گفت‌وگو در هر راند",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SpyConstants.ALLOWED_ROUND_DURATIONS_SEC.forEach { seconds ->
                                    val minutes = seconds / 60
                                    val selected = config.roundDurationSeconds == seconds
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            config = config.copy(roundDurationSeconds = seconds)
                                        },
                                        label = {
                                            Text("${PersianDigits.format(minutes)} دقیقه")
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("spy_duration_chip_$seconds")
                                    )
                                }
                            }
                        }
                    }
                }

                // بخش ۳: قوانین تکمیلی و نقش‌های ویژه هر حالت
                item(key = "rules_toggles_card") {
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
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "قوانین ویژه و نقش‌های این حالت",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            if (!resolvedMode.usesSimilarWordCatalog) {
                                ToggleSettingRow(
                                    title = "نمایش نقش‌های تخصصی مکان (حالت کلاسیک)",
                                    subtitle = "در صورت فعال بودن، هر شهروند علاوه بر نام مکان، نقش موضوعی مشخص (مانند پزشک یا مهماندار) دریافت می‌کند.",
                                    checked = config.effectiveShowLocationRoles,
                                    onCheckedChange = { checked ->
                                        config = when (resolvedMode) {
                                            SpyVariantMode.SIMPLE_LOCATION,
                                            SpyVariantMode.CLASSIC_ROLES -> config.copy(
                                                variantMode = if (checked) SpyVariantMode.CLASSIC_ROLES else SpyVariantMode.SIMPLE_LOCATION,
                                                showLocationRoles = checked
                                            )
                                            else -> config.copy(showLocationRoles = checked)
                                        }
                                    },
                                    testTag = "spy_toggle_show_roles"
                                )

                                ToggleSettingRow(
                                    title = "جاسوس‌ها یکدیگر را بشناسند",
                                    subtitle = "در بازی‌های دارای ۲ یا ۳ جاسوس، نام هم‌تیمی‌های جاسوس روی کارت خصوصی نمایش داده شود.",
                                    checked = config.spiesKnowEachOther,
                                    onCheckedChange = { config = config.copy(spiesKnowEachOther = it) },
                                    testTag = "spy_toggle_spies_know_each_other"
                                )

                                ToggleSettingRow(
                                    title = "شانس آخر حدس مکان برای جاسوس لو رفته",
                                    subtitle = "اگر جاسوس با رأی‌گیری شناسایی شود، یک فرصت نهایی برای حدس مکان مخفی و برگرداندن برد دارد.",
                                    checked = config.allowSpyLastChanceGuess,
                                    onCheckedChange = { config = config.copy(allowSpyLastChanceGuess = it) },
                                    testTag = "spy_toggle_allow_last_chance"
                                )
                            }

                            if (resolvedMode == SpyVariantMode.BLACK_SPY) {
                                ToggleSettingRow(
                                    title = "نقش کلانتر (شلیک مستقیم)",
                                    subtitle = "یک شهروند نقش کلانتر دارد و می‌تواند در میانه گفت‌وگو یک بار مستقیماً شلیک کند؛ تیر درست جاسوس را حذف می‌کند و تیر خطا بازی را به نفع جاسوس تمام می‌کند.",
                                    checked = config.enableSheriff,
                                    onCheckedChange = { config = config.copy(enableSheriff = it) },
                                    testTag = "spy_toggle_enable_sheriff"
                                )

                                ToggleSettingRow(
                                    title = "نقش جوکر (تیم جاسوس)",
                                    subtitle = "مکان را می‌بیند و با تیم جاسوس است؛ اگر با رأی‌گیری یا تیر کلانتر حذف شود، تیم جاسوس فوراً برنده می‌شود!",
                                    checked = config.enableJoker,
                                    onCheckedChange = { config = config.copy(enableJoker = it) },
                                    testTag = "spy_toggle_enable_joker"
                                )

                                ToggleSettingRow(
                                    title = "راهنمای موضوعی برای جاسوس",
                                    subtitle = "نام دسته کلی مکان (مثلاً «پزشکی» یا «سفر») فقط روی کارت جاسوس نمایش داده می‌شود.",
                                    checked = config.enableSpyHint,
                                    onCheckedChange = { config = config.copy(enableSpyHint = it) },
                                    testTag = "spy_toggle_enable_spy_hint"
                                )
                            }

                            if (resolvedMode == SpyVariantMode.BLIND_SPY) {
                                ToggleSettingRow(
                                    title = "نقش خبرچین (پیشنهادی برای ۵+ نفر)",
                                    subtitle = "یک شهروند با کلمه اصلی که هویت جاسوس‌های کور را هم روی کارت محرمانه خود می‌بیند و باید بدون لو رفتن بقیه را هدایت کند.",
                                    checked = config.enableInformant,
                                    onCheckedChange = { config = config.copy(enableInformant = it) },
                                    testTag = "spy_toggle_enable_informant"
                                )
                            }

                            if (resolvedMode == SpyVariantMode.MR_WHITE) {
                                ToggleSettingRow(
                                    title = "نفوذی (جاسوس کور) کنار مستر وایت",
                                    subtitle = "علاوه بر مستر وایت (بدون کلمه)، یک بازیکن با کلمه مشابه هم وارد بازی می‌شود. برای ۴ نفر باید خاموش باشد.",
                                    checked = config.enableUndercoverInMrWhite,
                                    onCheckedChange = { config = config.copy(enableUndercoverInMrWhite = it) },
                                    testTag = "spy_toggle_enable_undercover"
                                )
                            }
                        }
                    }
                }

                // بخش ۴ و ۵: مکان‌ها یا جفت‌کلمات مشابه بسته به حالت انتخابی
                if (!resolvedMode.usesSimilarWordCatalog) {
                    item(key = "custom_locations_card") {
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "مکان‌های سفارشی شما",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Text(
                                        text = "${PersianDigits.format(config.customLocations.size)} از ${PersianDigits.format(SpyConstants.MAX_CUSTOM_LOCATIONS)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newCustomLocationInput,
                                        onValueChange = {
                                            newCustomLocationInput = it
                                            customInputError = null
                                        },
                                        label = { Text("نام مکان جدید (مثلاً: کافه کتاب)") },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("spy_custom_location_input")
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            val trimmed = newCustomLocationInput.trim()
                                            when {
                                                trimmed.isEmpty() -> {
                                                    customInputError = "نام مکان نمی‌تواند خالی باشد."
                                                }
                                                config.customLocations.size >= SpyConstants.MAX_CUSTOM_LOCATIONS -> {
                                                    customInputError = "حداکثر ۳۰ مکان سفارشی قابل افزودن است."
                                                }
                                                config.customLocations.any { it.equals(trimmed, ignoreCase = true) } -> {
                                                    customInputError = "این مکان قبلاً اضافه شده است."
                                                }
                                                else -> {
                                                    config = config.copy(
                                                        customLocations = config.customLocations + trimmed
                                                    )
                                                    newCustomLocationInput = ""
                                                    customInputError = null
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 52.dp)
                                            .testTag("spy_add_custom_location_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "افزودن مکان سفارشی",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("افزودن")
                                    }
                                }

                                if (customInputError != null) {
                                    Text(
                                        text = customInputError!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                if (config.customLocations.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        config.customLocations.forEachIndexed { index, name ->
                                            InputChip(
                                                selected = true,
                                                onClick = {
                                                    config = config.copy(
                                                        customLocations = config.customLocations.filterIndexed { i, _ -> i != index }
                                                    )
                                                },
                                                label = { Text(name) },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "حذف $name",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("spy_custom_location_chip_$index")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "builtin_locations_card") {
                        val enabledCount = config.enabledLocations().size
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "مکان‌های پیش‌فرض بازی",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${PersianDigits.format(enabledCount)} مکان فعال",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("spy_enabled_locations_count")
                                    )
                                }

                                Text(
                                    text = "برای غیرفعال کردن هر مکان روی آن ضربه بزنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SpyLocationCatalog.BUILT_IN_LOCATIONS.forEach { loc ->
                                        val isEnabled = loc.id !in config.disabledBuiltInLocationIds
                                        FilterChip(
                                            selected = isEnabled,
                                            onClick = {
                                                val nextDisabled = if (isEnabled) {
                                                    config.disabledBuiltInLocationIds + loc.id
                                                } else {
                                                    config.disabledBuiltInLocationIds - loc.id
                                                }
                                                config = config.copy(disabledBuiltInLocationIds = nextDisabled)
                                            },
                                            leadingIcon = if (isEnabled) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            label = { Text(loc.nameFa) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("spy_builtin_location_${loc.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "custom_word_pairs_card") {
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "جفت‌کلمات سفارشی",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${PersianDigits.format(config.customWordPairs.size)} از ${PersianDigits.format(SpyConstants.MAX_CUSTOM_WORD_PAIRS)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newCitizenWordInput,
                                        onValueChange = {
                                            newCitizenWordInput = it
                                            customPairError = null
                                        },
                                        label = { Text("کلمه شهروند") },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("spy_custom_citizen_word_input")
                                    )
                                    OutlinedTextField(
                                        value = newSpyWordInput,
                                        onValueChange = {
                                            newSpyWordInput = it
                                            customPairError = null
                                        },
                                        label = { Text("کلمه مشابه") },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("spy_custom_spy_word_input")
                                    )
                                }

                                FilledTonalButton(
                                    onClick = {
                                        val cTrim = newCitizenWordInput.trim()
                                        val sTrim = newSpyWordInput.trim()
                                        when {
                                            cTrim.isEmpty() || sTrim.isEmpty() -> {
                                                customPairError = "هر دو کلمه را وارد کنید."
                                            }
                                            cTrim == sTrim -> {
                                                customPairError = "دو کلمه نباید یکسان باشند."
                                            }
                                            config.customWordPairs.size >= SpyConstants.MAX_CUSTOM_WORD_PAIRS -> {
                                                customPairError = "حداکثر ۳۰ جفت‌کلمه سفارشی مجاز است."
                                            }
                                            config.customWordPairs.any { it.first == cTrim && it.second == sTrim } -> {
                                                customPairError = "این جفت‌کلمه قبلاً اضافه شده است."
                                            }
                                            else -> {
                                                config = config.copy(
                                                    customWordPairs = config.customWordPairs + (cTrim to sTrim)
                                                )
                                                newCitizenWordInput = ""
                                                newSpyWordInput = ""
                                                customPairError = null
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("spy_add_custom_word_pair_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("افزودن جفت‌کلمه")
                                }

                                if (customPairError != null) {
                                    Text(
                                        text = customPairError!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                if (config.customWordPairs.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        config.customWordPairs.forEachIndexed { index, pair ->
                                            InputChip(
                                                selected = true,
                                                onClick = {
                                                    config = config.copy(
                                                        customWordPairs = config.customWordPairs.filterIndexed { i, _ -> i != index }
                                                    )
                                                },
                                                label = { Text("${pair.first} / ${pair.second}") },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "حذف ${pair.first}",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("spy_custom_word_pair_chip_$index")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "builtin_word_pairs_card") {
                        val enabledPairsCount = config.enabledWordPairs().size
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "جفت‌کلمات مشابه پیش‌فرض",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${PersianDigits.format(enabledPairsCount)} جفت فعال",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("spy_enabled_word_pairs_count")
                                    )
                                }

                                Text(
                                    text = "برای غیرفعال کردن هر جفت‌کلمه روی آن ضربه بزنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SpySimilarWordCatalog.BUILT_IN_PAIRS.forEach { pair ->
                                        val isEnabled = pair.id !in config.disabledBuiltInWordPairIds
                                        FilterChip(
                                            selected = isEnabled,
                                            onClick = {
                                                val nextDisabled = if (isEnabled) {
                                                    config.disabledBuiltInWordPairIds + pair.id
                                                } else {
                                                    config.disabledBuiltInWordPairIds - pair.id
                                                }
                                                config = config.copy(disabledBuiltInWordPairIds = nextDisabled)
                                            },
                                            leadingIcon = if (isEnabled) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            label = { Text("${pair.citizenWordFa} / ${pair.spyWordFa}") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("spy_builtin_word_pair_${pair.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // نمایش خطای اعتبارسنجی
                if (validation is ConfigValidationResult.Invalid) {
                    item(key = "validation_errors") {
                        ErrorMessageCard(
                            message = validation.errorsFa.joinToString("\n• ", prefix = "• "),
                            testTag = "spy_settings_validation_error"
                        )
                    }
                }

                // دکمه ذخیره نهایی
                item(key = "save_button") {
                    Button(
                        onClick = { onSave(config) },
                        enabled = validation is ConfigValidationResult.Valid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("spy_settings_save_button")
                    ) {
                        Text(
                            text = "ذخیره تنظیمات جاسوس در اتاق",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun StepperSettingRow(
    title: String,
    subtitle: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    valueTestTag: String,
    decrementTestTag: String,
    incrementTestTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = value > minValue,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(decrementTestTag)
            ) {
                Icon(imageVector = Icons.Filled.Remove, contentDescription = "کاهش $title")
            }
            Text(
                text = PersianDigits.format(value),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag(valueTestTag)
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = value < maxValue,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(incrementTestTag)
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "افزایش $title")
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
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
