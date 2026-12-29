package com.example.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.theme.PlayingCardIvoryFace

private val GuideInkPrimary = Color(0xFF151922)
private val GuideInkSecondary = Color(0xFF434C5C)
private val GuideCrimsonAccent = Color(0xFF9E1C2B)
private val GuideEmeraldAccent = Color(0xFF0E7C5B)
private val GuideGoldBorder = Color(0xFFD6BA80)

/**
 * پنل راهنمای قوانین و جدول امتیازات درون بازی با کارت خوانای سفید/عاجی و کنتراست بالا.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InGameRulesGuideSheet(
    snapshot: LiveSessionUiSnapshot,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gameId = snapshot.activeGameId
        ?: snapshot.roomState.settings?.selectedGameId
        ?: ""

    val sheetTitle = when (gameId) {
        ChaharBargConstants.GAME_ID -> "راهنمای قوانین و امتیازات چهاربرگ"
        HokmConstants.GAME_ID -> "راهنمای قوانین و امتیازات حکم"
        MenschConstants.GAME_ID -> "راهنمای قوانین منچ"
        HaftKhabisConstants.GAME_ID -> "راهنمای قوانین هفت خبیث"
        UnoConstants.GAME_ID -> "راهنمای قوانین اونو"
        DotsAndBoxesConstants.GAME_ID -> "راهنمای قوانین نقطه و خط"
        else -> "راهنمای بازی"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayingCardIvoryFace,
        contentColor = GuideInkPrimary,
        modifier = Modifier.testTag("in_game_rules_guide_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = null,
                    tint = GuideCrimsonAccent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = GuideInkPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("rules_guide_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن راهنما",
                        tint = GuideInkPrimary
                    )
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .testTag("rules_guide_list"),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            when (gameId) {
                ChaharBargConstants.GAME_ID -> {
                    val cfg = snapshot.activeChaharBargState?.config
                        ?: ChaharBargConfig.fromRawConfigMap(snapshot.roomState.settings?.customOptions.orEmpty())
                            .getOrElse { ChaharBargConfig() }
                    item(key = "cb_capture") {
                        GuideRuleCard(title = "جمع کردن ۱۱ و نقش کارت‌های تصویر") {
                            GuideBullet("جمع ۱۱:", "هر کارت عددی (آس=۱ تا ۱۰) با یک یا چند کارت از زمین که مجموعشان دقیقاً ۱۱ شود، تمام آن‌ها را جمع می‌کند.")
                            GuideBullet("سرباز (J):", "همه کارت‌های عددی و آس روی زمین را برمی‌دارد؛ اما بی‌بی (Q) و شاه (K) را جمع نمی‌کند.")
                            GuideBullet("بی‌بی (Q) و شاه (K):", "فقط کارت هم‌جنس خودش (بی‌بی با بی‌بی، شاه با شاه) را از زمین جمع می‌کند.")
                            GuideBullet("خالی شدن زمین (سور):", "اگر کارت شما بدون باقی ماندن کارت تصویر (مگر سور سرباز) تمام کارت‌های زمین را جمع کند، یک سور (+۵ امتیاز) ثبت می‌شود.")
                            if (cfg.allowJackSurTenPoints) {
                                GuideBullet("سور سرباز (+۱۰):", "اگر روی زمین دقیقاً یک تک سرباز (J) باشد و با سرباز آن را جمع کنید، ۱۰ امتیاز سور سرباز می‌گیرید!")
                            }
                        }
                    }
                    item(key = "cb_scoring") {
                        GuideRuleCard(
                            title = "جدول کامل ۲۰ امتیاز هر دست (+ سور)",
                            modifier = Modifier.testTag("guide_card_scoring")
                        ) {
                            GuideScoreRow("اکثریت خاج (۷ یا بیشتر کارت ♣)", "۷ امتیاز")
                            GuideScoreRow("ده خشت (۱۰♦)", "۳ امتیاز")
                            GuideScoreRow("دو خاج (۲♣)", "۲ امتیاز")
                            GuideScoreRow("هر آس (A) — ۴ عدد در دسته", "۱ امتیاز")
                            GuideScoreRow("هر سرباز (J) — ۴ عدد در دسته", "۱ امتیاز")
                            HorizontalDivider(color = GuideGoldBorder.copy(alpha = 0.6f))
                            GuideScoreRow("مجموع امتیاز پایه هر دست", "۲۰ امتیاز", highlight = true)
                            GuideScoreRow("هر سور عادی", "+۵ امتیاز", highlight = true)
                            if (cfg.allowJackSurTenPoints) {
                                GuideScoreRow("سور سرباز", "+۱۰ امتیاز", highlight = true)
                            }
                        }
                    }
                    item(key = "cb_active_rules") {
                        val targetText = if (cfg.targetWinScore == 0) "تک‌دستی (۱ دست)" else "${PersianDigits.format(cfg.targetWinScore)} امتیاز"
                        GuideRuleCard(title = "وضعیت قوانین فعال میز فعلی") {
                            GuideScoreRow("سقف امتیاز پایان بازی", targetText, highlight = true)
                            GuideScoreRow("سور سرباز (۱۰ امتیازی)", if (cfg.allowJackSurTenPoints) "فعال" else "غیرفعال")
                            GuideScoreRow("حذف سور حریف با سور زدن", if (cfg.cancelOpponentSurOnSur) "فعال" else "غیرفعال")
                            GuideScoreRow("سور در برگ آخر موج", if (cfg.allowSurOnLastCardOfWave) "مجاز" else "غیرمجاز")
                            GuideScoreRow("سور در موج ششم (دست آخر)", if (cfg.allowSurOnFinalWave) "مجاز" else "غیرمجاز")
                        }
                    }
                }

                HokmConstants.GAME_ID -> {
                    val cfg = snapshot.activeHokmState?.config
                        ?: HokmConfig.fromRawConfigMap(snapshot.roomState.settings?.customOptions.orEmpty())
                            .getOrElse { HokmConfig() }
                    item(key = "hokm_rules") {
                        GuideRuleCard(title = "قوانین اصلی بازی حکم") {
                            GuideBullet("تعیین حاکم و خال حکم:", "در دست اول کسی که اولین آس را بگیرد حاکم می‌شود. حاکم با دیدن ۵ کارت اول، خال حکم را انتخاب می‌کند و سپس بقیه کارت‌ها پخش می‌شوند.")
                            GuideBullet("ارزش کارت‌ها:", "از بالا به پایین: آس (A) > شاه (K) > بی‌بی (Q) > سرباز (J) > ۱۰ تا ۲.")
                            GuideBullet("الزام خال زمینه:", "اگر خال کارت اول دور را دارید حتماً باید همان خال را بازی کنید؛ در غیر این صورت می‌توانید حکم ببرید یا کارت دیگری بیندازید.")
                            GuideBullet("حالت‌های ۲، ۳ و ۴ نفره:", "۴ نفره به‌صورت شراکتی ۲ به ۲ (یار روبه‌رو) و ۲ نفره ۱ به ۱ تا ۷ دور است. در حالت ۳ نفره کارت ۲ گشنیز حذف می‌شود و هر بازیکن ۱۷ برگ می‌گیرد.")
                        }
                    }
                    item(key = "hokm_scoring") {
                        GuideRuleCard(
                            title = "جدول امتیازدهی کُت و حاکم‌کُت",
                            modifier = Modifier.testTag("guide_card_scoring")
                        ) {
                            GuideScoreRow("برد عادی یک دست (رسیدن به ۷ دور)", "+۱ امتیاز")
                            GuideScoreRow("کُت (برد ۷–۰ توسط حاکم)", "+${PersianDigits.format(cfg.kotPoints)} امتیاز", highlight = true)
                            GuideScoreRow("حاکم‌کُت (برد ۷–۰ علیه حاکم)", "+${PersianDigits.format(cfg.hakemKotPoints)} امتیاز", highlight = true)
                            GuideScoreRow("کُت ۳ نفره (۹+ دور با رقیب ۰)", "+۲ امتیاز")
                            HorizontalDivider(color = GuideGoldBorder.copy(alpha = 0.6f))
                            GuideScoreRow("هدف امتیاز کل این میز", "${PersianDigits.format(cfg.targetMatchPoints)} دست", highlight = true)
                        }
                    }
                }

                HaftKhabisConstants.GAME_ID -> {
                    val cfg = snapshot.activeHaftKhabisState?.config
                        ?: HaftKhabisConfig.fromRawConfigMap(snapshot.roomState.settings?.customOptions.orEmpty())
                            .getOrElse { HaftKhabisConfig() }
                    item(key = "hk_core") {
                        GuideRuleCard(title = "اصول بازی هفت خبیث") {
                            GuideBullet("هدف:", "تمام کارت‌های دستتان را زودتر از بقیه خالی کنید. وقتی ۲ کارت دارید و دومی را بازی می‌کنید، حتماً دکمه «تک کارت!» را بزنید.")
                            GuideBullet("کارت مجاز:", "کارت باید هم‌خال یا هم‌عدد کارت رو شده وسط باشد (به‌جز سرباز که همیشه روی کارت بدون جریمه بازی می‌شود).")
                        }
                    }
                    item(key = "hk_specials") {
                        GuideRuleCard(title = "کارت‌های ویژه") {
                            GuideScoreRow("۷ خبیث", if (cfg.enableStackingSevens) "+۲ جریمه (قابل انباشتن با ۷ بعدی)" else "+۲ جریمه (غیرقابل انباشت)")
                            GuideScoreRow("سرباز (J)", "تغییر خال فعال میز")
                            GuideScoreRow("۸ (هشت)", if (cfg.enableEightExtraTurn) "نوبت اضافه (پخش مجدد برای شما)" else "کارت عادی")
                            GuideScoreRow("۱۰ (ده)", "برعکس شدن جهت چرخش میز (یا پرش در ۲ نفره)")
                            GuideScoreRow("آس (A)", "پرش نوبت نفر بعدی")
                            GuideScoreRow("۲ (دو)", if (cfg.enableTwoTargetPenalty) "ارسال جریمه ۱ کارت به بازیکن دلخواه" else "کارت عادی")
                        }
                    }
                    item(key = "hk_cfg") {
                        val limitText = if (cfg.penaltyLimit == 0) "تک‌دستی" else "${PersianDigits.format(cfg.penaltyLimit)} امتیاز منفی"
                        GuideRuleCard(title = "تنظیمات میز فعلی") {
                            GuideScoreRow("قانون بازی", cfg.mode.titleFa)
                            GuideScoreRow("سقف باخت چندراندی", limitText, highlight = true)
                            GuideScoreRow("جریمه فراموشی تک‌کارت", if (cfg.enforceSingleCardCallout) "فعال" else "غیرفعال")
                        }
                    }
                }

                UnoConstants.GAME_ID -> {
                    val cfg = snapshot.activeUnoState?.config
                        ?: UnoConfig.fromRawConfigMap(snapshot.roomState.settings?.customOptions.orEmpty())
                            .getOrElse { UnoConfig() }
                    item(key = "uno_core") {
                        GuideRuleCard(title = "قوانین اصلی بازی اونو") {
                            GuideBullet("تطابق کارت:", "کارتی بازی کنید که هم‌رنگ یا هم‌عدد/هم‌نماد کارت رو شده وسط باشد، یا از کارت‌های وحشی استفاده کنید.")
                            GuideBullet("اعلام «اونو! / تک کارت!»:", "پیش از آنکه با ۲ کارت وارد ۱ کارت شوید، دکمه «تک کارت!» را بزنید تا دیگران نتوانند مچتان را بگیرند.")
                        }
                    }
                    item(key = "uno_specials") {
                        GuideRuleCard(title = "کارت‌های کنشی و ویژه") {
                            GuideScoreRow("+۲ (Draw Two)", "نفر بعدی ۲ کارت می‌کشد (قابل انباشت در حالت مهمانی/بی‌رحم)")
                            GuideScoreRow("+۴ وحشی", "انتخاب رنگ بعدی + جریمه ۴ کارت (و چالش بلوف در کلاسیک)")
                            GuideScoreRow("پرش (Skip)", "سوزاندن نوبت بازیکن بعدی")
                            GuideScoreRow("برعکس (Reverse)", "تغییر جهت حرکت نوبت (در ۲ نفره مثل پرش عمل می‌کند)")
                            GuideScoreRow("تغییر رنگ (Wild)", "تغییر رنگ فعال میز به رنگ دلخواه")
                        }
                    }
                    item(key = "uno_cfg") {
                        val targetText = if (cfg.targetWinScore == 0) "تک‌دستی" else "${PersianDigits.format(cfg.targetWinScore)} امتیاز"
                        GuideRuleCard(title = "تنظیمات میز فعلی") {
                            GuideScoreRow("حالت بازی", cfg.mode.titleFa, highlight = true)
                            GuideScoreRow("هدف امتیاز", targetText)
                            GuideScoreRow("انباشتن +۲", if (cfg.effectiveStackPlus2) "مجاز" else "غیرمجاز")
                            GuideScoreRow("انباشتن +۴ روی +۴", if (cfg.effectiveStackPlus4OnPlus4) "مجاز" else "غیرمجاز")
                            GuideScoreRow("قانون تعویض ۷-۰", if (cfg.effectiveSevenZeroRule) "فعال" else "غیرفعال")
                        }
                    }
                }

                DotsAndBoxesConstants.GAME_ID -> {
                    val cfg = snapshot.activeDotsAndBoxesState?.config
                        ?: DotsAndBoxesConfig.fromRawConfigMap(snapshot.roomState.settings?.customOptions.orEmpty())
                            .getOrElse { DotsAndBoxesConfig() }
                    item(key = "db_rules") {
                        GuideRuleCard(title = "قوانین نقطه و خط") {
                            GuideBullet("رسم خط:", "در هر نوبت یک خط افقی یا عمودی خالی بین دو نقطه مجاور بکشید.")
                            GuideBullet("بستن مربع و نوبت جایزه:", "بستن ضلع چهارم هر مربع ۱ امتیاز می‌دهد و بلافاصله یک نوبت اضافه برای شما فعال می‌کند (و حتی می‌توانید چند مربع پشت‌سرهم ببندید).")
                            GuideBullet("استراتژی زنجیره:", "تا جای ممکن از کشیدن ضلع سوم یک مربع (دادن مربع مفت به حریف) خودداری کنید، و اگر ناچار شدید، کوتاه‌ترین زنجیره را قربانی کنید.")
                        }
                    }
                    item(key = "db_cfg") {
                        val timerText = cfg.turnTimeLimitMs?.let { "${PersianDigits.format((it / 1_000L).toInt())} ثانیه" } ?: "نامحدود"
                        GuideRuleCard(title = "مشخصات تخته فعلی") {
                            GuideScoreRow("ابعاد تخته", "${PersianDigits.format(cfg.dotsRows)}×${PersianDigits.format(cfg.dotsCols)} نقطه (${PersianDigits.format(cfg.totalBoxes)} خانه)", highlight = true)
                            GuideScoreRow("تایمر هر نوبت", timerText)
                        }
                    }
                }

                MenschConstants.GAME_ID -> {
                    val cfg = snapshot.activeMenschState?.config
                        ?: MenschConfig.fromRawConfigMap(snapshot.roomState.settings?.customOptions.orEmpty())
                            .getOrElse { MenschConfig() }
                    item(key = "mensch_rules") {
                        GuideRuleCard(title = "قوانین کلاسیک منچ ایرانی") {
                            GuideBullet("ورود به زمین با ۶:", "برای بیرون آوردن هر مهره از خانه مبدا و قرار دادن آن در خانه شروع، آوردن تاس ۶ لازم است.")
                            GuideBullet("تاس جایزه و ۳ تا ۶:", "آوردن ۶ و حرکت دادن مهره یک تاس جایزه می‌دهد (مگر قانون سوختن سومین ۶ پیاپی فعال باشد).")
                            GuideBullet("زدن مهره حریف:", "اگر روی خانه مهره حریف فرود بیایید، مهره او زده می‌شود و به خانه مبدا بازمی‌گردد.")
                            GuideBullet("ورود به خانه پایان:", "هر مهره پس از طی ۴۰ خانه مسیر اصلی، با عدد دقیق وارد یکی از ۴ خانه پایان رنگ خود می‌شود. دو مهره هم‌رنگ روی یک خانه قرار نمی‌گیرند.")
                        }
                    }
                    item(key = "mensch_cfg") {
                        val timerText = if (cfg.turnTimerSeconds > 0) "${PersianDigits.format(cfg.turnTimerSeconds)} ثانیه" else "نامحدود"
                        GuideRuleCard(title = "قوانین فعال میز فعلی") {
                            GuideScoreRow("۳ بار تاس در زمین خالی", if (cfg.threeRollsWhenEmpty) "فعال" else "غیرفعال", highlight = cfg.threeRollsWhenEmpty)
                            GuideScoreRow("محدودیت ۳ تا ۶ پیاپی", if (cfg.tripleSixForfeitsTurn) "فعال" else "غیرفعال")
                            GuideScoreRow("امن بودن خانه شروع حریف", if (cfg.safeStartSquares) "امن" else "قابل زدن (کلاسیک)")
                            GuideScoreRow("شروع سریع (یک مهره بیرون)", if (cfg.fastStartOnePawnOut) "فعال" else "غیرفعال", highlight = cfg.fastStartOnePawnOut)
                            GuideScoreRow("تاس جایزه پس از زدن حریف", if (cfg.bonusRollOnCapture) "فعال" else "غیرفعال", highlight = cfg.bonusRollOnCapture)
                            GuideScoreRow("تایمر هر نوبت", timerText)
                        }
                    }
                }

                else -> {
                    item(key = "generic_rules") {
                        GuideRuleCard(title = "راهنمای سریع میز") {
                            GuideBullet("نوبت و چت:", "نوار بالای صفحه نوبت فعلی و وضعیت اتصال را نشان می‌دهد و از دکمه‌های بالا می‌توانید با بازیکنان گفتگو یا تنظیمات سریع را باز کنید.")
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun GuideRuleCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, GuideGoldBorder),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GuideCrimsonAccent
            )
            content()
        }
    }
}

@Composable
private fun GuideBullet(
    lead: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "• $lead",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = GuideInkPrimary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = GuideInkSecondary,
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}

@Composable
private fun GuideScoreRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = GuideInkPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (highlight) GuideEmeraldAccent.copy(alpha = 0.14f) else Color(0xFFF3EFE6),
            border = BorderStroke(0.7.dp, if (highlight) GuideEmeraldAccent else GuideGoldBorder)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) GuideEmeraldAccent else GuideInkPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
