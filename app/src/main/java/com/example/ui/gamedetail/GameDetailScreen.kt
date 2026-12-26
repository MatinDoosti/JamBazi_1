package com.example.ui.gamedetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameSettingSpec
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
import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameQuickGuideCatalog
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffRulesConfig
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.football.FootballConstants
import com.example.game.football.FootballRulesConfig
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessRulesConfig
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.ui.chaharbarg.SoloChaharBargSetupDialog
import com.example.ui.components.GameQuickGuideSheet
import com.example.ui.components.SafeGameArtworkImage
import com.example.ui.hokm.SoloHokmSetupDialog
import com.example.ui.home.PASS_AND_PLAY_GAME_OPTIONS
import com.example.ui.mensch.SoloMenschSetupDialog
import com.example.ui.motion.BeveledGameButton
import com.example.ui.sheryadetnare.SoloSherYadetNareSetupDialog
import com.example.ui.battleship.SoloBattleshipSetupDialog
import com.example.ui.bluff.SoloBluffSetupDialog
import com.example.ui.trivia.SoloTriviaSetupDialog
import com.example.ui.golyapooch.SoloGolYaPoochSetupDialog
import com.example.ui.daberna.SoloDabernaSetupDialog
import com.example.ui.kahroba.SoloKahrobaSetupDialog
import com.example.ui.football.SoloFootballSetupDialog
import com.example.ui.chess.SoloChessSetupDialog
import com.example.ui.tajershahr.SoloTajerShahrSetupDialog
import com.example.ui.snakesandladders.SoloSnakesAndLaddersSetupDialog
import com.example.ui.theme.GameCategoryRibbonBadge
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

/**
 * صفحه جزئیات و قوانین بازی که به‌صورت کاملاً خودتوصیف از [GameMetadata] ساخته می‌شود
 * تا هر پلاگین آینده بدون تغییر در پوسته اصلی، راهنما و توضیحات تنظیمات فارسی خود را نمایش دهد.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    game: GameMetadata,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateRoomWithGame: (() -> Unit)? = null,
    onStartSoloChaharBarg: ((botCount: Int, config: ChaharBargConfig) -> Unit)? = null,
    onStartSoloHaftKhabis: ((botCount: Int, config: HaftKhabisConfig) -> Unit)? = null,
    onStartSoloUno: ((botCount: Int, config: UnoConfig) -> Unit)? = null,
    onStartSoloDotsAndBoxes: ((botCount: Int, config: DotsAndBoxesConfig) -> Unit)? = null,
    onStartSoloHokm: ((botCount: Int, config: HokmConfig) -> Unit)? = null,
    onStartSoloMensch: ((botCount: Int, config: MenschConfig) -> Unit)? = null,
    onStartSoloSnakesAndLadders: ((botCount: Int, config: SnakesAndLaddersRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloSherYadetNare: ((botCount: Int, config: SherYadetNareRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onOpenSherAudioLocal: (() -> Unit)? = null,
    onOpenSherAudioOnline: (() -> Unit)? = null,
    onStartSoloTajerShahr: ((botCount: Int, config: TajerRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloChess: ((config: ChessRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloBattleship: ((config: BattleshipRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloFootball: ((config: FootballRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloBluff: ((botCount: Int, config: BluffRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloTrivia: ((botCount: Int, config: TriviaRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloGolYaPooch: ((config: GolYaPoochRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloDaberna: ((botCount: Int, config: DabernaRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartSoloKahroba: ((botCount: Int, config: KahrobaRulesConfig, difficulty: BotDifficulty) -> Unit)? = null,
    onStartPassAndPlay: (() -> Unit)? = null
) {
    var showSoloDialog by remember { mutableStateOf(false) }
    var showQuickGuideDialog by remember { mutableStateOf(false) }
    val hasQuickGuide = remember(game.id) { GameQuickGuideCatalog.guideFor(game.id) != null }
    val supportsPassAndPlay = remember(game.id) {
        PASS_AND_PLAY_GAME_OPTIONS.any { it.gameId == game.id }
    }
    BackHandler(onBack = onNavigateBack)

    GameTableBackground(
        theme = GameSurfaceTheme.ROYAL_PARLOR,
        modifier = modifier.fillMaxSize()
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color(0xFFFFEFC8),
                    navigationIconContentColor = Color(0xFFFFF8E8)
                ),
                title = {
                    Text(
                        text = game.titleFa,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFEFC8),
                        modifier = Modifier.testTag("game_detail_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.game_detail_back_cd)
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
                    .testTag("game_detail_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "banner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.4.dp, SaffronGoldLight.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
                    ) {
                        SafeGameArtworkImage(
                            cardImageRes = game.cardImageRes,
                            contentDescription = game.titleFa,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color(0x990A1424))
                                    )
                                )
                        )
                        GameCategoryRibbonBadge(
                            label = game.category.titleFa,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        )
                    }
                }

                if (game.id == SherYadetNareConstants.GAME_ID && (onOpenSherAudioLocal != null || onOpenSherAudioOnline != null)) {
                    item(key = "sher_mode_hub") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sher_mode_hub_card"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "انتخاب حالت بازی «شعر یادت نره»",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "حالت ۱: تکمیل شعر متنی (آفلاین) — از دکمه‌های اتاق، تک‌گوشی یا ربات در پایین استفاده کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (onOpenSherAudioLocal != null) {
                                    Button(
                                        onClick = onOpenSherAudioLocal,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("sher_audio_local_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LibraryMusic,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "حالت ۲: حدس آهنگ از حافظه گوشی (آفلاین + هوش صوتی)",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                if (onOpenSherAudioOnline != null) {
                                    FilledTonalButton(
                                        onClick = onOpenSherAudioOnline,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("sher_audio_online_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "حالت ۳: حدس آهنگ آنلاین (پخش ۳۰ ثانیه‌ای — نیازمند اینترنت)",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (onCreateRoomWithGame != null) {
                    item(key = "start_room_cta") {
                        BeveledGameButton(
                            text = "ساخت اتاق با «${game.titleFa}»",
                            onClick = onCreateRoomWithGame,
                            icon = Icons.Filled.PlayArrow,
                            topColor = Color(0xFF0E9F7D),
                            bottomLipColor = Color(0xFF065F46),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("game_detail_create_room_button")
                        )
                    }
                }

                if (supportsPassAndPlay && onStartPassAndPlay != null) {
                    item(key = "start_pass_and_play_cta") {
                        BeveledGameButton(
                            text = "بازی روی یک گوشی («${game.titleFa}»)",
                            onClick = onStartPassAndPlay,
                            icon = Icons.Filled.Groups,
                            topColor = Color(0xFF7C3AED),
                            bottomLipColor = Color(0xFF4C1D95),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("game_detail_pass_and_play_button")
                        )
                    }
                }

                val supportsSolo = when (game.id) {
                    ChaharBargConstants.GAME_ID -> onStartSoloChaharBarg != null
                    HaftKhabisConstants.GAME_ID -> onStartSoloHaftKhabis != null
                    UnoConstants.GAME_ID -> onStartSoloUno != null
                    DotsAndBoxesConstants.GAME_ID -> onStartSoloDotsAndBoxes != null
                    HokmConstants.GAME_ID -> onStartSoloHokm != null
                    MenschConstants.GAME_ID -> onStartSoloMensch != null
                    SnakesAndLaddersConstants.GAME_ID -> onStartSoloSnakesAndLadders != null
                    SherYadetNareConstants.GAME_ID -> onStartSoloSherYadetNare != null
                    TajerShahrConstants.GAME_ID -> onStartSoloTajerShahr != null
                    ChessConstants.GAME_ID -> onStartSoloChess != null
                    BattleshipConstants.GAME_ID -> onStartSoloBattleship != null
                    FootballConstants.GAME_ID -> onStartSoloFootball != null
                    BluffConstants.GAME_ID -> onStartSoloBluff != null
                    TriviaConstants.GAME_ID -> onStartSoloTrivia != null
                    GolYaPoochConstants.GAME_ID -> onStartSoloGolYaPooch != null
                    DabernaConstants.GAME_ID -> onStartSoloDaberna != null
                    KahrobaConstants.GAME_ID -> onStartSoloKahroba != null
                    else -> false
                }
                if (supportsSolo) {
                    val soloLabel = when (game.id) {
                        ChaharBargConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (چهاربرگ)"
                        HaftKhabisConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (هفت خبیث)"
                        UnoConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (اونو)"
                        DotsAndBoxesConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (نقطه و خط)"
                        HokmConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (حکم)"
                        MenschConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (منچ)"
                        SnakesAndLaddersConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (مار و پله)"
                        SherYadetNareConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (شعر یادت نره)"
                        TajerShahrConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (مونوپولی)"
                    ChessConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (شطرنج)"
                    BattleshipConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (نبرد دریایی)"
                    FootballConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (فوتبال انگشتی)"
                    BluffConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (بلوف)"
                    TriviaConstants.GAME_ID -> "مسابقه تک‌نفره با هوش مصنوعی (اطلاعات عمومی)"
                    GolYaPoochConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (گل یا پوچ)"
                    DabernaConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (دبرنا)"
                    KahrobaConstants.GAME_ID -> "بازی تک‌نفره با هوش مصنوعی (کهربا)"
                        else -> "بازی تک‌نفره با هوش مصنوعی"
                    }
                    item(key = "start_solo_bot_cta") {
                        BeveledGameButton(
                            text = soloLabel,
                            onClick = { showSoloDialog = true },
                            icon = Icons.Filled.SmartToy,
                            topColor = SaffronGold,
                            bottomLipColor = Color(0xFF8F5206),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("game_detail_solo_bot_button")
                        )
                    }
                }

                if (hasQuickGuide) {
                    item(key = "quick_guide_cta") {
                        OutlinedButton(
                            onClick = { showQuickGuideDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("game_detail_quick_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "آموزش سریع",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                item(key = "rules_header") {
                    Text(
                        text = stringResource(R.string.game_detail_rules_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFEFC8)
                    )
                }

                item(key = "guide_card") {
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
                            Text(
                                text = game.guide.summaryFa,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_objective_label),
                                body = game.guide.objectiveFa
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_basic_rules_label),
                                body = game.guide.basicRulesFa
                                    .mapIndexed { index, rule ->
                                        "${PersianDigits.format(index + 1)}. $rule"
                                    }
                                    .joinToString("\n")
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_participation_label),
                                body = game.guide.howPlayersParticipateFa
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_win_condition_label),
                                body = game.guide.winConditionFa
                            )
                            GuideItem(
                                label = stringResource(R.string.game_detail_players_label),
                                body = "${game.playerLimit.badgeTextFa} — ${game.guide.playerCountExplanationFa}"
                            )
                        }
                    }
                }

                if (game.settingSpecs.isNotEmpty()) {
                    item(key = "settings_header") {
                        Text(
                            text = stringResource(R.string.game_detail_settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFEFC8)
                        )
                    }

                    items(
                        items = game.settingSpecs,
                        key = { it.key }
                    ) { spec ->
                        ExplainedSettingCard(spec = spec)
                    }
                }
            }
        }
    }
    }

    if (showSoloDialog) {
        when (game.id) {
            ChaharBargConstants.GAME_ID -> if (onStartSoloChaharBarg != null) {
                SoloChaharBargSetupDialog(
                    onStartSoloMatch = { botCount, config ->
                        showSoloDialog = false
                        onStartSoloChaharBarg(botCount, config)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            HaftKhabisConstants.GAME_ID -> if (onStartSoloHaftKhabis != null) {
                SoloCardGameSetupDialog(
                    gameId = HaftKhabisConstants.GAME_ID,
                    onStartSoloHaftKhabis = { botCount, config ->
                        showSoloDialog = false
                        onStartSoloHaftKhabis(botCount, config)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            UnoConstants.GAME_ID -> if (onStartSoloUno != null) {
                SoloCardGameSetupDialog(
                    gameId = UnoConstants.GAME_ID,
                    onStartSoloUno = { botCount, config ->
                        showSoloDialog = false
                        onStartSoloUno(botCount, config)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            DotsAndBoxesConstants.GAME_ID -> if (onStartSoloDotsAndBoxes != null) {
                SoloCardGameSetupDialog(
                    gameId = DotsAndBoxesConstants.GAME_ID,
                    onStartSoloDotsAndBoxes = { botCount, config ->
                        showSoloDialog = false
                        onStartSoloDotsAndBoxes(botCount, config)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            HokmConstants.GAME_ID -> if (onStartSoloHokm != null) {
                SoloHokmSetupDialog(
                    onStartSoloMatch = { botCount, config ->
                        showSoloDialog = false
                        onStartSoloHokm(botCount, config)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            MenschConstants.GAME_ID -> if (onStartSoloMensch != null) {
                SoloMenschSetupDialog(
                    onStartSoloMatch = { botCount, config ->
                        showSoloDialog = false
                        onStartSoloMensch(botCount, config)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            SnakesAndLaddersConstants.GAME_ID -> if (onStartSoloSnakesAndLadders != null) {
                SoloSnakesAndLaddersSetupDialog(
                    onStartSoloMatch = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloSnakesAndLadders(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            SherYadetNareConstants.GAME_ID -> if (onStartSoloSherYadetNare != null) {
                SoloSherYadetNareSetupDialog(
                    onStartSoloMatch = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloSherYadetNare(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false },
                    onOpenAudioLocal = onOpenSherAudioLocal,
                    onOpenAudioOnline = onOpenSherAudioOnline
                )
            }
            TajerShahrConstants.GAME_ID -> if (onStartSoloTajerShahr != null) {
                SoloTajerShahrSetupDialog(
                    onStartSoloMatch = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloTajerShahr(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            ChessConstants.GAME_ID -> if (onStartSoloChess != null) {
                SoloChessSetupDialog(
                    onStartSoloMatch = { config, difficulty ->
                        showSoloDialog = false
                        onStartSoloChess(config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            BattleshipConstants.GAME_ID -> if (onStartSoloBattleship != null) {
                SoloBattleshipSetupDialog(
                    onStartSoloMatch = { config, difficulty ->
                        showSoloDialog = false
                        onStartSoloBattleship(config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            FootballConstants.GAME_ID -> if (onStartSoloFootball != null) {
                SoloFootballSetupDialog(
                    onStartSoloMatch = { config, difficulty ->
                        showSoloDialog = false
                        onStartSoloFootball(config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            BluffConstants.GAME_ID -> if (onStartSoloBluff != null) {
                SoloBluffSetupDialog(
                    onStartSoloMatch = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloBluff(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            TriviaConstants.GAME_ID -> if (onStartSoloTrivia != null) {
                SoloTriviaSetupDialog(
                    onStartSoloMatch = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloTrivia(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            GolYaPoochConstants.GAME_ID -> if (onStartSoloGolYaPooch != null) {
                SoloGolYaPoochSetupDialog(
                    onStart = { config, difficulty ->
                        showSoloDialog = false
                        onStartSoloGolYaPooch(config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            DabernaConstants.GAME_ID -> if (onStartSoloDaberna != null) {
                SoloDabernaSetupDialog(
                    onStart = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloDaberna(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
            KahrobaConstants.GAME_ID -> if (onStartSoloKahroba != null) {
                SoloKahrobaSetupDialog(
                    onStart = { botCount, config, difficulty ->
                        showSoloDialog = false
                        onStartSoloKahroba(botCount, config, difficulty)
                    },
                    onDismiss = { showSoloDialog = false }
                )
            }
        }
    }

    if (showQuickGuideDialog) {
        GameQuickGuideSheet(
            gameId = game.id,
            onDismiss = { showQuickGuideDialog = false }
        )
    }
}

@Composable
private fun GuideItem(
    label: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExplainedSettingCard(spec: GameSettingSpec) {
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = spec.titleFa,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = spec.whatItDoesFa,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    R.string.game_detail_setting_impact_prefix,
                    spec.gameplayEffectFa
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    R.string.game_detail_setting_default_prefix,
                    spec.recommendedValueFa
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            if (!spec.constraintsFa.isNullOrBlank()) {
                Text(
                    text = stringResource(
                        R.string.game_detail_setting_constraint_prefix,
                        spec.constraintsFa
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
