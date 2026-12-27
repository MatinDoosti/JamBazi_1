package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.PASS_AND_PLAY_GAME_SPECS
import com.example.domain.model.PartyShuffleEngine
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.resolvePartyRandomSeed
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipVariant
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffRulesConfig
import com.example.game.bluff.BluffVariant
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.trivia.TriviaVariant
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.golyapooch.GolYaPoochVariant
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaDaubMode
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.daberna.DabernaVariant
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.kahroba.KahrobaVariant
import com.example.game.football.FootballConstants
import com.example.game.football.FootballFormation
import com.example.game.football.FootballRulesConfig
import com.example.game.football.FootballTeamColor
import com.example.game.football.FootballVariant
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessRulesConfig
import com.example.game.chess.ChessVariant
import com.example.game.codenames.CodenamesConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.narrator.MafiaNarratorConfig
import com.example.game.mafia.narrator.MafiaNarratorConstants
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.sheryadetnare.audio.SongSourceType
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConstants
import com.example.ui.components.GameQuickGuideSheet
import com.example.ui.components.SavePartyRosterDialog
import com.example.ui.motion.BeveledGameButton
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * نحوه اجرا و نمایش صفحه روی یک گوشی مشترک در حالت آفلاین.
 */
enum class PassAndPlayMode(
    val labelFa: String,
    val hintFa: String
) {
    TABLETOP_TURN_BASED(
        labelFa = "نوبتی روی میز",
        hintFa = "گوشی روی میز می‌ماند و همه بازیکنان به نوبت بازی می‌کنند."
    ),
    PASS_WITH_ROLE_SHIELD(
        labelFa = "چرخشی با محافظ نقش",
        hintFa = "بین هر نوبت پرده حفظ حریم خصوصی نمایش داده می‌شود تا نقش مخفی لو نرود."
    )
}

/**
 * مشخصات یک بازی قابل اجرا روی یک گوشی بدون نیاز به شبکه.
 */
data class PassAndPlayGameOption(
    val gameId: String,
    val titleFa: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val defaultPlayers: Int,
    val mode: PassAndPlayMode,
    val descriptionFa: String,
    val icon: ImageVector,
    val allowedPlayerCounts: List<Int>? = null
) {
    val playerCountFa: String
        get() = if (!allowedPlayerCounts.isNullOrEmpty()) {
            when (allowedPlayerCounts.size) {
                1 -> "${PersianDigits.format(allowedPlayerCounts.first())} نفر"
                2 -> "${PersianDigits.format(allowedPlayerCounts[0])} یا ${PersianDigits.format(allowedPlayerCounts[1])} نفر"
                else -> allowedCountsLabel(allowedPlayerCounts)
            }
        } else {
            "${PersianDigits.format(minPlayers)} تا ${PersianDigits.format(maxPlayers)} نفر"
        }

    private fun allowedCountsLabel(counts: List<Int>): String =
        counts.joinToString("، ") { PersianDigits.format(it) } + " نفر"
}

private fun buildPassAndPlayOption(
    gameId: String,
    mode: PassAndPlayMode,
    descriptionFa: String,
    icon: ImageVector
): PassAndPlayGameOption {
    val spec = PASS_AND_PLAY_GAME_SPECS.first { it.gameId == gameId }
    return PassAndPlayGameOption(
        gameId = spec.gameId,
        titleFa = spec.titleFa,
        minPlayers = spec.minPlayers,
        maxPlayers = spec.maxPlayers,
        defaultPlayers = spec.defaultPlayers,
        mode = mode,
        descriptionFa = descriptionFa,
        icon = icon,
        allowedPlayerCounts = spec.allowedPlayerCounts
    )
}

val PASS_AND_PLAY_GAME_OPTIONS: List<PassAndPlayGameOption> = listOf(
    buildPassAndPlayOption(
        gameId = MenschConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "تاس‌ریختن و حرکت مهره‌ها به نوبت روی یک تخته مشترک",
        icon = Icons.Filled.Casino
    ),
    buildPassAndPlayOption(
        gameId = DotsAndBoxesConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "کشیدن خط‌ها به نوبت و تصاحب بیشترین مربع‌ها",
        icon = Icons.Filled.GridOn
    ),
    buildPassAndPlayOption(
        gameId = MafiaConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "چرخاندن گوشی با محافظ نقش برای شهروندان و مافیا بدون راوی",
        icon = Icons.Filled.DarkMode
    ),
    buildPassAndPlayOption(
        gameId = SpyConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "نمایش محرمانه مکان یا کارت جاسوس به هر بازیکن",
        icon = Icons.Filled.VisibilityOff
    ),
    buildPassAndPlayOption(
        gameId = KhafashiConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "دورهمی سریع و پرخنده با چرخش نوبت و قوانین پنهان",
        icon = Icons.Filled.NotificationsActive
    ),
    buildPassAndPlayOption(
        gameId = YogiConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "کشیدن کارت حرکتی و چالش تعادل با نمایش محرمانه",
        icon = Icons.Filled.SelfImprovement
    ),
    buildPassAndPlayOption(
        gameId = CodenamesConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "نمایش محرمانه نقشه برای سرگروه و تابلوی مشترک حدس برای تیم‌ها",
        icon = Icons.Filled.GridView
    ),
    buildPassAndPlayOption(
        gameId = UnoConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "چرخش گوشی با پرده حریم خصوصی برای نمایش دست هر بازیکن",
        icon = Icons.Filled.Style
    ),
    buildPassAndPlayOption(
        gameId = HaftKhabisConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "بازی کارتی سریع با نمایش محرمانه دست در هر نوبت",
        icon = Icons.Filled.Layers
    ),
    buildPassAndPlayOption(
        gameId = ChaharBargConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "پاسور کلاسیک ایرانی با محافظت از دست هر بازیکن (۲ یا ۴ نفر)",
        icon = Icons.Filled.ViewCarousel
    ),
    buildPassAndPlayOption(
        gameId = PantomimeConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "نبرد پرخنده تیمی اجرای بی‌کلام واژگان فارسی با تایمر و پرده حریم خصوصی",
        icon = Icons.Filled.TheaterComedy
    ),
    buildPassAndPlayOption(
        gameId = SnakesAndLaddersConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "صفحه ۱۰×۱۰ کلاسیک و چالشی با پله‌های طلایی، مارها و تاس نوبتی",
        icon = Icons.Filled.Route
    ),
    buildPassAndPlayOption(
        gameId = SherYadetNareConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "تکمیل شعر فارسی یا حدس آهنگ از حافظه گوشی و آرشیو آنلاین ایرانی",
        icon = Icons.Filled.AutoStories
    ),
    buildPassAndPlayOption(
        gameId = TajerShahrConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "خرید شهرهای ایران، ساخت کاروانسرا، رهن و تجارت دورهمی (۲ تا ۶ نفر)",
        icon = Icons.Filled.LocationCity
    ),
    buildPassAndPlayOption(
        gameId = ChessConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "شطرنج دو نفره با ۴ گونه (کلاسیک، بلیتس، رپید، ۹۶۰) و چرخش خودکار تخته",
        icon = Icons.Filled.Extension
    ),
    buildPassAndPlayOption(
        gameId = BattleshipConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "نبرد دریایی دو نفره با پرده حریم خصوصی و ۴ گونه (کلاسیک، سریع، Salvo، رادار سونار)",
        icon = Icons.Filled.Anchor
    ),
    buildPassAndPlayOption(
        gameId = FootballConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "فوتبال انگشتی دو نفره بدون پرده حریم خصوصی با فیزیک دوبعدی قطعی و ۴ گونه بازی",
        icon = Icons.Filled.SportsSoccer
    ),
    buildPassAndPlayOption(
        gameId = BluffConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "بازی کارتی بلوف ۲ تا ۶ نفره با پرده حریم خصوصی و ۳ گونه (کلاسیک ایرانی، صعودی و سریع ۳۲ کارتی)",
        icon = Icons.Filled.Style
    ),
    buildPassAndPlayOption(
        gameId = TriviaConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "مسابقه نوبتی اطلاعات عمومی ۲ تا ۶ نفره بدون پرده حریم خصوصی با ۳۲۰ سوال فارسی و ۴ گونه",
        icon = Icons.Filled.Quiz
    ),
    buildPassAndPlayOption(
        gameId = GolYaPoochConstants.GAME_ID,
        mode = PassAndPlayMode.PASS_WITH_ROLE_SHIELD,
        descriptionFa = "گل یا پوچ با پرده حریم خصوصی فقط هنگام پنهان کردن گُل؛ دوئل کلاسیک ۴، حرفه‌ای ۷ و تیمی اصیل ایرانی",
        icon = Icons.Filled.PanTool
    ),
    buildPassAndPlayOption(
        gameId = DabernaConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "دبرنای اصیل ایرانی: کارت‌های ۳×۹ روی یک گوشی (۲ تا ۴ نفر) یا «حالت کیسه مهره‌کشی دورهمی» برای کارت‌های کاغذی!",
        icon = Icons.Filled.GridOn
    ),
    buildPassAndPlayOption(
        gameId = KahrobaConstants.GAME_ID,
        mode = PassAndPlayMode.TABLETOP_TURN_BASED,
        descriptionFa = "کهربا (Splendor) روی یک گوشی: دسته دقیق ۹۰ کارتی، ۱۰ اشراف‌زاده، ۴ گونه و ژتون‌های سه‌بعدی (کارت رزرو کور فقط برای مالک نمایش داده می‌شود)!",
        icon = Icons.Filled.GridOn
    )
)

private enum class SherPassAndPlayEntryMode {
    TEXT_POETRY,
    AUDIO_LOCAL,
    AUDIO_ONLINE
}

/**
 * پنجره انتخاب بازی برای حالت «بازی روی یک گوشی» (بدون اتصال شبکه).
 */
@Composable
fun PassAndPlayGamePickerDialog(
    onGameSelected: (gameId: String) -> Unit,
    onDismiss: () -> Unit,
    options: List<PassAndPlayGameOption> = PASS_AND_PLAY_GAME_OPTIONS
) {
    val tabletopOptions = options.filter { it.mode == PassAndPlayMode.TABLETOP_TURN_BASED }
    val passShieldOptions = options.filter { it.mode == PassAndPlayMode.PASS_WITH_ROLE_SHIELD }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF7122530),
        titleContentColor = Color(0xFFFFEFC8),
        textContentColor = Color(0xFFE7EFF2),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("pass_and_play_picker_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0x387C3AED)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PhoneAndroid,
                    contentDescription = null,
                    tint = Color(0xFFC4B5FD),
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "بازی روی یک گوشی",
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
                    .testTag("pass_and_play_picker_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "بدون نیاز به وای‌فای یا هات‌اسپات، با دوستان دور یک گوشی بازی کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCDE0D8)
                )

                if (tabletopOptions.isNotEmpty()) {
                    PassAndPlaySectionHeader(
                        title = "${PassAndPlayMode.TABLETOP_TURN_BASED.labelFa} (${PersianDigits.format(tabletopOptions.size)})",
                        icon = Icons.Filled.Groups
                    )
                    tabletopOptions.forEach { option ->
                        PassAndPlayGamePickerItem(
                            option = option,
                            onClick = { onGameSelected(option.gameId) }
                        )
                    }
                }

                if (passShieldOptions.isNotEmpty()) {
                    PassAndPlaySectionHeader(
                        title = "${PassAndPlayMode.PASS_WITH_ROLE_SHIELD.labelFa} (${PersianDigits.format(passShieldOptions.size)})",
                        icon = Icons.Filled.Shield
                    )
                    passShieldOptions.forEach { option ->
                        PassAndPlayGamePickerItem(
                            option = option,
                            onClick = { onGameSelected(option.gameId) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pass_and_play_picker_dismiss_button")
            ) {
                Text("بستن")
            }
        }
    )
}

@Composable
private fun PassAndPlaySectionHeader(
    title: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SaffronGoldLight,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = SaffronGoldLight
        )
    }
}

@Composable
private fun PassAndPlayGamePickerItem(
    option: PassAndPlayGameOption,
    onClick: () -> Unit
) {
    val isShieldMode = option.mode == PassAndPlayMode.PASS_WITH_ROLE_SHIELD
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .testTag("pass_and_play_picker_item_${option.gameId}"),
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
                    .background(
                        if (isShieldMode) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (isShieldMode) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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

/**
 * برگه آماده‌سازی بازیکنان برای حالت «بازی روی یک گوشی».
 * این کامپوننت برای اتصال مستقیم به موتور آفلاین تک‌گوشی در فاز بعدی آماده است.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PassAndPlaySetupSheet(
    gameId: String,
    onBackToPicker: () -> Unit,
    onDismiss: () -> Unit,
    onStartPassAndPlayMatch: ((gameId: String, playerNames: List<String>) -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null,
    savedRosters: List<SavedPartyRoster> = emptyList(),
    onSaveRoster: ((name: String, playerNames: List<String>) -> Unit)? = null,
    initialSeed: Long? = null,
    onStartMafiaNarratorMatch: ((playerNames: List<String>, narratorName: String, config: MafiaNarratorConfig) -> Unit)? = null,
    onStartSherYadetNareMatch: ((playerNames: List<String>, config: SherYadetNareRulesConfig) -> Unit)? = null,
    onStartSherAudioQuiz: ((sourceType: SongSourceType, playerNames: List<String>) -> Unit)? = null,
    onStartTajerShahrMatch: ((playerNames: List<String>, config: TajerRulesConfig) -> Unit)? = null,
    onStartChessMatch: ((playerNames: List<String>, config: ChessRulesConfig) -> Unit)? = null,
    onStartBattleshipMatch: ((playerNames: List<String>, config: BattleshipRulesConfig) -> Unit)? = null,
    onStartFootballMatch: ((playerNames: List<String>, config: FootballRulesConfig) -> Unit)? = null,
    onStartBluffMatch: ((playerNames: List<String>, config: BluffRulesConfig) -> Unit)? = null,
    onStartTriviaMatch: ((playerNames: List<String>, config: TriviaRulesConfig) -> Unit)? = null,
    onStartGolYaPoochMatch: ((playerNames: List<String>, config: GolYaPoochRulesConfig) -> Unit)? = null,
    onStartDabernaMatch: ((playerNames: List<String>, config: DabernaRulesConfig) -> Unit)? = null,
    onStartKahrobaMatch: ((playerNames: List<String>, config: KahrobaRulesConfig) -> Unit)? = null
) {
    val option = remember(gameId) {
        PASS_AND_PLAY_GAME_OPTIONS.firstOrNull { it.gameId == gameId }
            ?: PASS_AND_PLAY_GAME_OPTIONS.first()
    }
    var playerCount by remember(option.gameId) { mutableIntStateOf(option.defaultPlayers) }
    val playerNames = remember(option.gameId) {
        mutableStateListOf<String>().apply {
            for (i in 1..option.maxPlayers) {
                add("بازیکن ${PersianDigits.format(i)}")
            }
        }
    }
    var useMafiaNarratorMode by remember(option.gameId) { mutableStateOf(false) }
    var narratorName by remember(option.gameId) { mutableStateOf("راوی") }
    var includeGodfather by remember(option.gameId) { mutableStateOf(true) }
    var includeSniper by remember(option.gameId) {
        mutableStateOf(option.defaultPlayers >= MafiaNarratorConstants.RECOMMENDED_SNIPER_PLAYERS)
    }
    var revealEliminatedRole by remember(option.gameId) { mutableStateOf(false) }
    var selectedSherEntryMode by remember(option.gameId) { mutableStateOf(SherPassAndPlayEntryMode.TEXT_POETRY) }
    var selectedSherMode by remember(option.gameId) { mutableStateOf(SherYadetNareMode.MISSING_WORD_CHOICE) }
    var sherRoundsPerPlayer by remember(option.gameId) { mutableIntStateOf(SherYadetNareConstants.DEFAULT_ROUNDS_PER_PLAYER) }
    var tajerMaxRounds by remember(option.gameId) { mutableIntStateOf(TajerShahrConstants.DEFAULT_MAX_ROUNDS) }
    var tajerStartingCash by remember(option.gameId) { mutableIntStateOf(TajerShahrConstants.DEFAULT_STARTING_CASH) }
    var chessVariant by remember(option.gameId) { mutableStateOf(ChessVariant.CLASSIC) }
    var chessAutoRotate by remember(option.gameId) { mutableStateOf(true) }
    var battleshipVariant by remember(option.gameId) { mutableStateOf(BattleshipVariant.CLASSIC_10X10) }
    var battleshipNoAdjacent by remember(option.gameId) { mutableStateOf(true) }
    var footballVariant by remember(option.gameId) { mutableStateOf(FootballVariant.CLASSIC_2_GOALS) }
    var footballFormation by remember(option.gameId) { mutableStateOf(FootballFormation.BALANCED) }
    var footballP1Color by remember(option.gameId) { mutableStateOf(FootballTeamColor.BLUE) }
    var bluffVariant by remember(option.gameId) { mutableStateOf(BluffVariant.CLASSIC_IRANIAN) }
    var triviaVariant by remember(option.gameId) { mutableStateOf(TriviaVariant.CLASSIC_10) }
    var golYaPoochVariant by remember(option.gameId) { mutableStateOf(GolYaPoochVariant.CLASSIC_DUEL_4) }
    var dabernaVariant by remember(option.gameId) { mutableStateOf(DabernaVariant.CLASSIC_90) }
    var dabernaDaubMode by remember(option.gameId) { mutableStateOf(DabernaDaubMode.MANUAL) }
    var dabernaPartyCallerMode by remember(option.gameId) { mutableStateOf(false) }
    var kahrobaVariant by remember(option.gameId) { mutableStateOf(KahrobaVariant.MARKET_EXHAUSTION) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showQuickGuide by remember(option.gameId) { mutableStateOf(false) }
    var showSaveRosterDialog by remember(option.gameId) { mutableStateOf(false) }
    var shuffleCounter by remember(option.gameId, initialSeed) {
        mutableLongStateOf(resolvePartyRandomSeed(initialSeed))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("pass_and_play_setup_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "آماده‌سازی ${option.titleFa} تک‌گوشی",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${option.mode.labelFa} • ${option.playerCountFa}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (option.mode == PassAndPlayMode.PASS_WITH_ROLE_SHIELD) {
                            Icons.Filled.Shield
                        } else {
                            Icons.Filled.Groups
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = option.mode.hintFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (option.gameId == TajerShahrConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "سقف دورهای مونوپولی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10 to "۱۰ دور", 15 to "۱۵ دور", 25 to "۲۵ دور", 0 to "نامحدود").forEach { (value, label) ->
                            FilterChip(
                                selected = tajerMaxRounds == value,
                                onClick = { tajerMaxRounds = value },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tajer_rounds_${value}_chip")
                            )
                        }
                    }
                    Text(
                        text = "سرمایه اولیه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1200, 1500, 2000).forEach { cash ->
                            FilterChip(
                                selected = tajerStartingCash == cash,
                                onClick = { tajerStartingCash = cash },
                                label = { Text("${PersianDigits.format(cash)} سکه", maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tajer_cash_${cash}_chip")
                            )
                        }
                    }
                }
            }

            if (option.gameId == ChessConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه بازی شطرنج",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChessVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = chessVariant == variant,
                                onClick = { chessVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chess_pnp_variant_${variant.wireCode.lowercase()}")
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "چرخش خودکار تخته پس از هر حرکت",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = chessAutoRotate,
                                onCheckedChange = { chessAutoRotate = it },
                                modifier = Modifier.testTag("chess_pnp_auto_rotate_switch")
                            )
                        }
                    }
                }
            }

            if (option.gameId == BattleshipConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه بازی نبرد دریایی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BattleshipVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = battleshipVariant == variant,
                                onClick = { battleshipVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("battleship_pnp_variant_${variant.wireCode.lowercase()}")
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "بدون چسبیدن کشتی‌ها (پاک‌سازی اطراف غرق‌شده)",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = battleshipNoAdjacent,
                                onCheckedChange = { battleshipNoAdjacent = it },
                                modifier = Modifier.testTag("battleship_pnp_no_adjacent_switch")
                            )
                        }
                    }
                }
            }

            if (option.gameId == BluffConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه بازی بلوف",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BluffVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = bluffVariant == variant,
                                onClick = { bluffVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("bluff_pnp_variant_${variant.wireCode}")
                            )
                        }
                    }
                }
            }

            if (option.gameId == DabernaConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "حالت و گونه دبرنا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !dabernaPartyCallerMode,
                            onClick = { dabernaPartyCallerMode = false },
                            label = { Text("کارت روی گوشی (۲ تا ۴ نفر)", maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("daberna_pnp_mode_cards")
                        )
                        FilterChip(
                            selected = dabernaPartyCallerMode,
                            onClick = { dabernaPartyCallerMode = true },
                            label = { Text("حالت کیسه مهره‌کشی دورهمی", maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("daberna_pnp_mode_party_caller")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DabernaVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = dabernaVariant == variant,
                                onClick = { dabernaVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("daberna_pnp_variant_${variant.wireCode}")
                            )
                        }
                    }
                    if (!dabernaPartyCallerMode) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DabernaDaubMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = dabernaDaubMode == mode,
                                    onClick = { dabernaDaubMode = mode },
                                    label = { Text(mode.titleFa, maxLines = 1) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("daberna_pnp_daub_${mode.wireCode}")
                                )
                            }
                        }
                    }
                }
            }

            if (option.gameId == KahrobaConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه بازی کهربا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KahrobaVariant.DISPLAY_ORDER.forEach { variant ->
                            FilterChip(
                                selected = kahrobaVariant == variant,
                                onClick = { kahrobaVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("kahroba_pnp_variant_${variant.wireCode}")
                            )
                        }
                    }
                }
            }

            if (option.gameId == GolYaPoochConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه بازی گل یا پوچ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GolYaPoochVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = golYaPoochVariant == variant,
                                onClick = { golYaPoochVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("golyapooch_pnp_variant_${variant.wireCode}")
                            )
                        }
                    }
                }
            }

            if (option.gameId == TriviaConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه مسابقه اطلاعات عمومی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TriviaVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = triviaVariant == variant,
                                onClick = { triviaVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("trivia_pnp_variant_${variant.wireCode}")
                            )
                        }
                    }
                }
            }

            if (option.gameId == FootballConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "گونه مسابقه فوتبال انگشتی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FootballVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = footballVariant == variant,
                                onClick = { footballVariant = variant },
                                label = { Text(variant.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("football_pnp_variant_${variant.wireCode.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = "آرایش تیمی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FootballFormation.entries.forEach { formation ->
                            FilterChip(
                                selected = footballFormation == formation,
                                onClick = { footballFormation = formation },
                                label = { Text(formation.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("football_pnp_formation_${formation.wireCode.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = "رنگ مهره تیم اول",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FootballTeamColor.entries.forEach { color ->
                            FilterChip(
                                selected = footballP1Color == color,
                                onClick = { footballP1Color = color },
                                label = { Text(color.titleFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("football_pnp_color_${color.wireCode.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (option.gameId == SherYadetNareConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "نوع بازی شعر یادت نره",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedSherEntryMode == SherPassAndPlayEntryMode.TEXT_POETRY,
                            onClick = { selectedSherEntryMode = SherPassAndPlayEntryMode.TEXT_POETRY },
                            label = { Text("تکمیل شعر متنی", maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sher_pnp_mode_text_chip")
                        )
                        if (onStartSherAudioQuiz != null) {
                            FilterChip(
                                selected = selectedSherEntryMode == SherPassAndPlayEntryMode.AUDIO_LOCAL,
                                onClick = { selectedSherEntryMode = SherPassAndPlayEntryMode.AUDIO_LOCAL },
                                label = { Text("حدس آهنگ از حافظه گوشی", maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sher_pnp_mode_audio_local_chip")
                            )
                            FilterChip(
                                selected = selectedSherEntryMode == SherPassAndPlayEntryMode.AUDIO_ONLINE,
                                onClick = { selectedSherEntryMode = SherPassAndPlayEntryMode.AUDIO_ONLINE },
                                label = { Text("حدس آهنگ آنلاین (ایرانی)", maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sher_pnp_mode_audio_online_chip")
                            )
                        }
                    }

                    if (selectedSherEntryMode == SherPassAndPlayEntryMode.TEXT_POETRY) {
                        Text(
                            text = "حالت اجرای تکمیل شعر",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedSherMode == SherYadetNareMode.MISSING_WORD_CHOICE,
                                onClick = { selectedSherMode = SherYadetNareMode.MISSING_WORD_CHOICE },
                                label = { Text(SherYadetNareMode.MISSING_WORD_CHOICE.labelFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sher_mode_choice_chip")
                            )
                            FilterChip(
                                selected = selectedSherMode == SherYadetNareMode.PARTY_RECITE,
                                onClick = { selectedSherMode = SherYadetNareMode.PARTY_RECITE },
                                label = { Text(SherYadetNareMode.PARTY_RECITE.labelFa, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sher_mode_recite_chip")
                            )
                        }
                        Text(
                            text = "تعداد دور برای هر بازیکن",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (rounds in SherYadetNareConstants.MIN_ROUNDS_PER_PLAYER..SherYadetNareConstants.MAX_ROUNDS_PER_PLAYER) {
                                FilterChip(
                                    selected = sherRoundsPerPlayer == rounds,
                                    onClick = { sherRoundsPerPlayer = rounds },
                                    label = { Text("${PersianDigits.format(rounds)} دور", maxLines = 1) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sher_rounds_${rounds}_chip")
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = if (selectedSherEntryMode == SherPassAndPlayEntryMode.AUDIO_LOCAL) {
                                    "صحنه مسابقه حدس آهنگ با همین نام‌های بازیکنان باز می‌شود تا پوشه موسیقی گوشی را انتخاب و بازی را شروع کنید!"
                                } else {
                                    "صحنه مسابقه حدس آهنگ آنلاین با همین نام‌های بازیکنان باز می‌شود تا از آرشیو آهنگ‌های ایرانی انتخاب و بازی کنید!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }

            if (option.gameId == MafiaConstants.GAME_ID) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "حالت اجرای مافیا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !useMafiaNarratorMode,
                            onClick = { useMafiaNarratorMode = false },
                            label = { Text("بدون راوی (خودکار)", maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mafia_mode_narratorless_chip")
                        )
                        FilterChip(
                            selected = useMafiaNarratorMode,
                            onClick = { useMafiaNarratorMode = true },
                            label = { Text("با راوی (دستیار گاد)", maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mafia_mode_narrator_chip")
                        )
                    }

                    if (useMafiaNarratorMode) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "تنظیمات راوی",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = narratorName,
                                    onValueChange = { if (it.length <= 24) narratorName = it },
                                    singleLine = true,
                                    label = { Text("نام راوی (اختیاری)") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mafia_narrator_name_input")
                                )
                                val godfatherAllowed = playerCount >= MafiaNarratorConstants.MIN_GODFATHER_PLAYERS
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (godfatherAllowed) "پدرخوانده" else "پدرخوانده (از ۶ نفر)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (godfatherAllowed) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Switch(
                                        checked = godfatherAllowed && includeGodfather,
                                        onCheckedChange = { includeGodfather = it },
                                        enabled = godfatherAllowed,
                                        modifier = Modifier.testTag("mafia_narrator_toggle_godfather")
                                    )
                                }
                                val sniperAllowed = playerCount >= MafiaNarratorConstants.MIN_SNIPER_PLAYERS
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (sniperAllowed) "تک‌تیرانداز" else "تک‌تیرانداز (از ۷ نفر)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (sniperAllowed) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Switch(
                                        checked = sniperAllowed && includeSniper,
                                        onCheckedChange = { includeSniper = it },
                                        enabled = sniperAllowed,
                                        modifier = Modifier.testTag("mafia_narrator_toggle_sniper")
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "افشای نقش پس از خروج",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Switch(
                                        checked = revealEliminatedRole,
                                        onCheckedChange = { revealEliminatedRole = it },
                                        modifier = Modifier.testTag("mafia_narrator_toggle_reveal_role")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // انتخاب تعداد بازیکنان
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "تعداد بازیکنان",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مجاز: ${option.playerCountFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val allowedCounts = option.allowedPlayerCounts?.sorted()
                        val prevCount = if (allowedCounts != null) {
                            allowedCounts.lastOrNull { it < playerCount }
                        } else {
                            (playerCount - 1).takeIf { it >= option.minPlayers }
                        }
                        val nextCount = if (allowedCounts != null) {
                            allowedCounts.firstOrNull { it > playerCount }
                        } else {
                            (playerCount + 1).takeIf { it <= option.maxPlayers }
                        }
                        IconButton(
                            onClick = { if (prevCount != null) playerCount = prevCount },
                            enabled = prevCount != null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pass_and_play_count_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "کاهش تعداد بازیکنان"
                            )
                        }
                        Text(
                            text = PersianDigits.format(playerCount),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("pass_and_play_count_value")
                        )
                        IconButton(
                            onClick = { if (nextCount != null) playerCount = nextCount },
                            enabled = nextCount != null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pass_and_play_count_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "افزایش تعداد بازیکنان"
                            )
                        }
                    }
                }
            }

            // جمع‌های ذخیره‌شده
            if (savedRosters.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "بارگذاری سریع جمع‌های ذخیره‌شده",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("pnp_saved_rosters_row")
                    ) {
                        savedRosters.forEach { roster ->
                            Surface(
                                onClick = {
                                    val allowedCounts = option.allowedPlayerCounts?.sorted()
                                    val targetCount = if (allowedCounts != null) {
                                        allowedCounts.lastOrNull { it <= roster.playerNames.size }
                                            ?: allowedCounts.first()
                                    } else {
                                        roster.playerNames.size.coerceIn(option.minPlayers, option.maxPlayers)
                                    }
                                    playerCount = targetCount
                                    for (idx in 0 until targetCount) {
                                        playerNames[idx] = roster.playerNames.getOrNull(idx)
                                            ?: "بازیکن ${PersianDigits.format(idx + 1)}"
                                    }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pnp_saved_roster_chip_${roster.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${roster.name} (${PersianDigits.format(roster.playerNames.size)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // نام بازیکنان
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نام بازیکنان حاضر کنار شما",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                for (index in 0 until playerCount) {
                    OutlinedTextField(
                        value = playerNames[index],
                        onValueChange = { updated ->
                            if (updated.length <= 24) {
                                playerNames[index] = updated
                            }
                        },
                        singleLine = true,
                        label = { Text("بازیکن ${PersianDigits.format(index + 1)}") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pass_and_play_player_name_$index")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            shuffleCounter += 7919L
                            val current = (0 until playerCount).map { idx ->
                                playerNames[idx].trim().ifEmpty { "بازیکن ${PersianDigits.format(idx + 1)}" }
                            }
                            val shuffled = PartyShuffleEngine.shuffleOrder(current, shuffleCounter)
                            shuffled.forEachIndexed { idx, name ->
                                playerNames[idx] = name
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pnp_shuffle_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بُر زدن ترتیب", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (onSaveRoster != null) {
                        OutlinedButton(
                            onClick = { showSaveRosterDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pnp_save_roster_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ذخیره این جمع", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (showSaveRosterDialog && onSaveRoster != null) {
                    SavePartyRosterDialog(
                        playerCount = playerCount,
                        onSave = { name ->
                            val sanitized = (0 until playerCount).map { idx ->
                                playerNames[idx].trim().ifEmpty { "بازیکن ${PersianDigits.format(idx + 1)}" }
                            }
                            onSaveRoster(name, sanitized)
                            showSaveRosterDialog = false
                        },
                        onDismiss = { showSaveRosterDialog = false }
                    )
                }
            }

            if (onStartPassAndPlayMatch == null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "پیش‌نمایش آماده‌سازی دورهمی تک‌گوشی آماده است؛ اجرای کامل آفلاین روی یک گوشی در به‌روزرسانی بعدی فعال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showQuickGuide = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pnp_setup_quick_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "آموزش بازی",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onOpenQuickSettings != null) {
                    OutlinedButton(
                        onClick = onOpenQuickSettings,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pass_and_play_quick_settings_button")
                    ) {
                        Text(
                            text = "ظاهر میز و صدا",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToPicker,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pass_and_play_setup_change_game")
                ) {
                    Text("تغییر بازی")
                }
                if (onStartPassAndPlayMatch != null) {
                    BeveledGameButton(
                        text = "شروع بازی!",
                        icon = Icons.Filled.PlayArrow,
                        topColor = Color(0xFF10B981),
                        bottomLipColor = Color(0xFF047857),
                        onClick = {
                            val sanitizedNames = (0 until playerCount).map { idx ->
                                playerNames[idx].trim().ifEmpty {
                                    "بازیکن ${PersianDigits.format(idx + 1)}"
                                }
                            }
                            if (option.gameId == MafiaConstants.GAME_ID &&
                                useMafiaNarratorMode &&
                                onStartMafiaNarratorMatch != null
                            ) {
                                val resolvedConfig = MafiaNarratorConfig(
                                    includeGodfather = includeGodfather && playerCount >= MafiaNarratorConstants.MIN_GODFATHER_PLAYERS,
                                    includeSniper = includeSniper && playerCount >= MafiaNarratorConstants.MIN_SNIPER_PLAYERS,
                                    revealEliminatedRoleOnExit = revealEliminatedRole
                                )
                                onStartMafiaNarratorMatch(
                                    sanitizedNames,
                                    narratorName.trim().ifEmpty { "راوی" },
                                    resolvedConfig
                                )
                            } else if (option.gameId == SherYadetNareConstants.GAME_ID &&
                                selectedSherEntryMode == SherPassAndPlayEntryMode.AUDIO_LOCAL &&
                                onStartSherAudioQuiz != null
                            ) {
                                onStartSherAudioQuiz(SongSourceType.LOCAL_DEVICE, sanitizedNames)
                            } else if (option.gameId == SherYadetNareConstants.GAME_ID &&
                                selectedSherEntryMode == SherPassAndPlayEntryMode.AUDIO_ONLINE &&
                                onStartSherAudioQuiz != null
                            ) {
                                onStartSherAudioQuiz(SongSourceType.ONLINE_PREVIEW, sanitizedNames)
                            } else if (option.gameId == SherYadetNareConstants.GAME_ID &&
                                onStartSherYadetNareMatch != null
                            ) {
                                onStartSherYadetNareMatch(
                                    sanitizedNames,
                                    SherYadetNareRulesConfig(
                                        mode = selectedSherMode,
                                        roundsPerPlayer = sherRoundsPerPlayer,
                                        turnDurationSec = selectedSherMode.defaultTurnDurationSec
                                    )
                                )
                            } else if (option.gameId == TajerShahrConstants.GAME_ID &&
                                onStartTajerShahrMatch != null
                            ) {
                                onStartTajerShahrMatch(
                                    sanitizedNames,
                                    TajerRulesConfig(
                                        startingCash = tajerStartingCash,
                                        maxRounds = tajerMaxRounds,
                                        goSalary = TajerShahrConstants.GO_SALARY
                                    )
                                )
                            } else if (option.gameId == ChessConstants.GAME_ID &&
                                onStartChessMatch != null
                            ) {
                                onStartChessMatch(
                                    sanitizedNames,
                                    ChessRulesConfig(
                                        variant = chessVariant,
                                        autoRotatePassAndPlay = chessAutoRotate
                                    )
                                )
                            } else if (option.gameId == BattleshipConstants.GAME_ID &&
                                onStartBattleshipMatch != null
                            ) {
                                onStartBattleshipMatch(
                                    sanitizedNames,
                                    BattleshipRulesConfig(
                                        variant = battleshipVariant,
                                        noAdjacentShips = battleshipNoAdjacent
                                    )
                                )
                            } else if (option.gameId == FootballConstants.GAME_ID &&
                                onStartFootballMatch != null
                            ) {
                                onStartFootballMatch(
                                    sanitizedNames,
                                    FootballRulesConfig(
                                        variant = footballVariant,
                                        playerOneFormation = footballFormation,
                                        playerTwoFormation = FootballFormation.BALANCED,
                                        playerOneColor = footballP1Color,
                                        playerTwoColor = FootballTeamColor.pickDistinctOpponent(footballP1Color)
                                    )
                                )
                            } else if (option.gameId == BluffConstants.GAME_ID &&
                                onStartBluffMatch != null
                            ) {
                                onStartBluffMatch(
                                    sanitizedNames,
                                    BluffRulesConfig(variant = bluffVariant)
                                )
                            } else if (option.gameId == GolYaPoochConstants.GAME_ID &&
                                onStartGolYaPoochMatch != null
                            ) {
                                val effectiveVariant = when {
                                    sanitizedNames.size >= 4 -> GolYaPoochVariant.IRANIAN_TEAM_PARTY
                                    golYaPoochVariant.isTeamMode -> GolYaPoochVariant.PRO_DUEL_7
                                    else -> golYaPoochVariant
                                }
                                onStartGolYaPoochMatch(
                                    sanitizedNames,
                                    GolYaPoochRulesConfig(
                                        variant = effectiveVariant,
                                        teamSize = if (effectiveVariant.isTeamMode) (sanitizedNames.size / 2).coerceIn(2, 3) else 1
                                    )
                                )
                            } else if (option.gameId == DabernaConstants.GAME_ID &&
                                onStartDabernaMatch != null
                            ) {
                                onStartDabernaMatch(
                                    sanitizedNames,
                                    DabernaRulesConfig(
                                        variant = dabernaVariant,
                                        cardsPerPlayer = if (dabernaVariant == DabernaVariant.MULTI_CARD_90) 2 else 1,
                                        daubMode = dabernaDaubMode,
                                        partyCallerMode = dabernaPartyCallerMode,
                                        autoDrawEnabled = !dabernaPartyCallerMode
                                    )
                                )
                            } else if (option.gameId == KahrobaConstants.GAME_ID &&
                                onStartKahrobaMatch != null
                            ) {
                                onStartKahrobaMatch(
                                    sanitizedNames,
                                    KahrobaRulesConfig(variant = kahrobaVariant)
                                )
                            } else if (option.gameId == TriviaConstants.GAME_ID &&
                                onStartTriviaMatch != null
                            ) {
                                onStartTriviaMatch(
                                    sanitizedNames,
                                    TriviaRulesConfig(
                                        variant = triviaVariant,
                                        playMode = TriviaPlayMode.HOTSEAT_TURN_BASED
                                    )
                                )
                            } else {
                                onStartPassAndPlayMatch(option.gameId, sanitizedNames)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pass_and_play_setup_start_button")
                    )
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pass_and_play_setup_close_button")
                    ) {
                        Text("بستن")
                    }
                }
            }
        }
    }

    if (showQuickGuide) {
        GameQuickGuideSheet(
            gameId = option.gameId,
            onDismiss = { showQuickGuide = false }
        )
    }
}
