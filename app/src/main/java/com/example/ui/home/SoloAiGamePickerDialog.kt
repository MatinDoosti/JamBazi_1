package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.domain.model.BotDifficulty
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.battleship.BattleshipConstants
import com.example.game.bluff.BluffConstants
import com.example.game.trivia.TriviaConstants
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.daberna.DabernaConstants
import com.example.game.kahroba.KahrobaConstants
import com.example.game.football.FootballConstants
import com.example.game.chess.ChessConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.mensch.MenschConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.uno.UnoConstants
import com.example.ui.session.BotDifficultyPillRow
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * مشخصات یک بازی دارای هوش مصنوعی در پنجره انتخاب بازی تک‌نفره.
 */
data class SoloAiGameOption(
    val gameId: String,
    val titleFa: String,
    val playerCountFa: String,
    val descriptionFa: String,
    val icon: ImageVector,
    val allowedPlayerCounts: Set<Int> = setOf(2, 3, 4)
)

val SOLO_AI_GAME_OPTIONS: List<SoloAiGameOption> = listOf(
    SoloAiGameOption(
        gameId = HokmConstants.GAME_ID,
        titleFa = "حکم",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "حکم‌کردن و رقابت تیمی یا تک‌نفره با ربات",
        icon = Icons.Filled.Style
    ),
    SoloAiGameOption(
        gameId = MenschConstants.GAME_ID,
        titleFa = "منچ",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "تاس‌ریختن و حرکت مهره‌ها روی تخته با ربات",
        icon = Icons.Filled.Casino
    ),
    SoloAiGameOption(
        gameId = ChaharBargConstants.GAME_ID,
        titleFa = "چهاربرگ",
        playerCountFa = "۲ یا ۴ نفره",
        descriptionFa = "پاسور کلاسیک ایرانی با سور و امتیاز ۶۴",
        icon = Icons.Filled.ViewCarousel,
        allowedPlayerCounts = setOf(2, 4)
    ),
    SoloAiGameOption(
        gameId = HaftKhabisConstants.GAME_ID,
        titleFa = "هفت خبیث",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "کارت‌بازی سریع با جریمه و تغییر خال",
        icon = Icons.Filled.Layers
    ),
    SoloAiGameOption(
        gameId = UnoConstants.GAME_ID,
        titleFa = "اونو",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "بازی کارتی رنگارنگ با قوانین دورهمی",
        icon = Icons.Filled.Bolt
    ),
    SoloAiGameOption(
        gameId = DotsAndBoxesConstants.GAME_ID,
        titleFa = "نقطه و خط",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "وصل‌کردن نقطه‌ها و تصاحب مربع‌های بیشتر",
        icon = Icons.Filled.GridOn
    ),
    SoloAiGameOption(
        gameId = SnakesAndLaddersConstants.GAME_ID,
        titleFa = "مار و پله",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "مسابقه کلاسیک یا چالشی روی صفحه ۱۰×۱۰ با ربات",
        icon = Icons.Filled.Route
    ),
    SoloAiGameOption(
        gameId = SherYadetNareConstants.GAME_ID,
        titleFa = "شعر یادت نره",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "یادآوری ابیات کلاسیک فارسی با ۱۵۰ بیت اصیل و ربات ۳ سطحی",
        icon = Icons.Filled.AutoStories
    ),
    SoloAiGameOption(
        gameId = TajerShahrConstants.GAME_ID,
        titleFa = "مونوپولی",
        playerCountFa = "۲ تا ۴ نفره",
        descriptionFa = "خرید شهرهای ایران، ساخت کاروانسرا و رقابت اقتصادی با ربات",
        icon = Icons.Filled.LocationCity
    ),
    SoloAiGameOption(
        gameId = ChessConstants.GAME_ID,
        titleFa = "شطرنج",
        playerCountFa = "۲ نفره",
        descriptionFa = "کلاسیک، بلیتس ۳+۲، رپید ۱۰ دقیقه و شطرنج ۹۶۰ با هوش مصنوعی",
        icon = Icons.Filled.Extension,
        allowedPlayerCounts = setOf(2)
    ),
    SoloAiGameOption(
        gameId = BattleshipConstants.GAME_ID,
        titleFa = "نبرد دریایی",
        playerCountFa = "۲ نفره",
        descriptionFa = "کلاسیک ۱۰×۱۰، سریع ۸×۸، رگباری (Salvo) و رادار سونار با هوش مصنوعی هوشمند",
        icon = Icons.Filled.Anchor,
        allowedPlayerCounts = setOf(2)
    ),
    SoloAiGameOption(
        gameId = FootballConstants.GAME_ID,
        titleFa = "فوتبال انگشتی",
        playerCountFa = "۲ نفره",
        descriptionFa = "کلاسیک، حرفه‌ای ۵مهره‌ای، مسابقه ۲ دقیقه‌ای با گل طلایی و زمین یخی با هوش مصنوعی فیزیک‌محور",
        icon = Icons.Filled.SportsSoccer,
        allowedPlayerCounts = setOf(2)
    ),
    SoloAiGameOption(
        gameId = BluffConstants.GAME_ID,
        titleFa = "بلوف",
        playerCountFa = "۲ تا ۶ نفره",
        descriptionFa = "کلاسیک ایرانی، صعودی پشت‌سرهم و سریع ۳۲ کارتی با هوش مصنوعی شمارش کارت و نمایش سه‌بعدی",
        icon = Icons.Filled.Style,
        allowedPlayerCounts = setOf(2, 3, 4, 5, 6)
    ),
    SoloAiGameOption(
        gameId = TriviaConstants.GAME_ID,
        titleFa = "اطلاعات عمومی",
        playerCountFa = "۱ تا ۴ نفره (ربات)",
        descriptionFa = "۳۲۰ سوال فارسی در ۸ دسته، ۴ گونه مسابقه، ۳ راهنمای کلاسیک و ربات‌های تخصصی",
        icon = Icons.Filled.Quiz,
        allowedPlayerCounts = setOf(2, 3, 4)
    ),
    SoloAiGameOption(
        gameId = GolYaPoochConstants.GAME_ID,
        titleFa = "گل یا پوچ",
        playerCountFa = "۲، ۴ یا ۶ نفره (ربات)",
        descriptionFa = "دوئل کلاسیک ۴ امتیازی، دوئل حرفه‌ای ۷ با تک‌ضرب ×۲ و تیمی اصیل ایرانی با هوش مصنوعی ذهن‌خوان",
        icon = Icons.Filled.PanTool,
        allowedPlayerCounts = setOf(2, 4, 6)
    ),
    SoloAiGameOption(
        gameId = DabernaConstants.GAME_ID,
        titleFa = "دبرنا",
        playerCountFa = "۳ تا ۶ نفره (ربات)",
        descriptionFa = "دبرنای اصیل ایرانی با مهره‌های چوبی ۱ تا ۹۰، کارت‌های ۳×۹ و ۳ گونه کلاسیک، چندکارته و سریع ۶۰",
        icon = Icons.Filled.GridOn,
        allowedPlayerCounts = setOf(3, 4, 5, 6)
    ),
    SoloAiGameOption(
        gameId = KahrobaConstants.GAME_ID,
        titleFa = "کهربا",
        playerCountFa = "۲ تا ۴ نفره (ربات)",
        descriptionFa = "موتورسازی استراتژیک گوهرها با دسته دقیق ۹۰ کارتی، ۱۰ اشراف‌زاده، ۵ گونه (پیش‌فرض تخلیه کامل میز) و ژتون‌های سه‌بعدی",
        icon = Icons.Filled.GridOn,
        allowedPlayerCounts = setOf(2, 3, 4)
    )
)

/**
 * پنجره انتخاب یکی از ۷ بازی دارای ربات آفلاین برای شروع فوری بازی تک‌نفره.
 */
@Composable
fun SoloAiGamePickerDialog(
    onGameSelected: (gameId: String) -> Unit,
    onDismiss: () -> Unit,
    options: List<SoloAiGameOption> = SOLO_AI_GAME_OPTIONS,
    botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onBotDifficultySelected: (BotDifficulty) -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF7122530),
        titleContentColor = Color(0xFFFFEFC8),
        textContentColor = Color(0xFFE7EFF2),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("solo_ai_picker_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(SaffronGold.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SmartToy,
                    contentDescription = null,
                    tint = SaffronGoldLight,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "انتخاب بازی با هوش مصنوعی",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFFEFC8)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("solo_ai_picker_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "یکی از بازی‌های آفلاین زیر را برای رقابت با ربات انتخاب کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCDE0D8)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xD81B323C),
                    border = BorderStroke(1.dp, SaffronGoldLight.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solo_bot_difficulty_selector")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "سطح هوش مصنوعی",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SaffronGoldLight
                        )
                        BotDifficultyPillRow(
                            selected = botDifficulty,
                            onSelected = onBotDifficultySelected,
                            testTagPrefix = "solo_bot_difficulty_"
                        )
                    }
                }

                options.forEach { option ->
                    SoloAiGamePickerItem(
                        option = option,
                        onClick = { onGameSelected(option.gameId) }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("solo_ai_picker_dismiss_button")
            ) {
                Text("بستن")
            }
        }
    )
}

@Composable
private fun SoloAiGamePickerItem(
    option: SoloAiGameOption,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("solo_ai_picker_item_${option.gameId}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xE01A313D),
        contentColor = Color(0xFFFFF8EE),
        border = BorderStroke(1.dp, SaffronGoldLight.copy(alpha = 0.36f)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option.titleFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = option.playerCountFa,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = option.descriptionFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCDE0D8),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = SaffronGoldLight,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
