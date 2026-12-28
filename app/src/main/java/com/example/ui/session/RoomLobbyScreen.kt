package com.example.ui.session

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.bot.BotPlayerCatalog
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesMode
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffRulesConfig
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.football.FootballConstants
import com.example.game.football.FootballRulesConfig
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomParticipant
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.TransportKind
import com.example.transport.relay.RelayProtocolCodec
import com.example.ui.components.AppShellSalonMood
import com.example.ui.components.AppShellSalonPalette
import com.example.ui.components.AppShellSiblingModalOverlay
import com.example.ui.components.AppShellTabletopSurface
import com.example.ui.components.GameQuickGuideSheet
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.RoomInviteQrDialog
import com.example.ui.components.RoomInviteQrPayload
import com.example.ui.components.shellBidiIsolate
import com.example.ui.components.shellBrassBorderBrush
import com.example.ui.components.shellTightTextStyle
import com.example.ui.session.LocalSessionChatAction
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoomLobbyScreen(
    snapshot: LiveSessionUiSnapshot,
    errorFa: String?,
    statusMessageFa: String?,
    onToggleReady: () -> Unit,
    onOpenGameSettings: () -> Unit,
    onStartMatch: () -> Unit,
    onKickPlayer: (PlayerId) -> Unit,
    onTransferHost: (PlayerId) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    availableGames: List<GameMetadata> = DefaultGameRegistry.create().catalogGames(),
    onSelectGame: (String) -> Unit = {},
    onOpenPartyStats: (() -> Unit)? = null,
    onAddBotPlayer: (() -> Unit)? = null,
    onRemoveBotPlayer: ((PlayerId) -> Unit)? = null,
    botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onBotDifficultySelected: (BotDifficulty) -> Unit = {},
    onOpenQuickSettings: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showQuickGuideDialog by remember { mutableStateOf(false) }
    var lobbyCategoryFilter by remember { mutableStateOf("all") }
    val verifiedPeerIds = remember(snapshot.verifiedPeers) {
        snapshot.verifiedPeers.mapTo(HashSet()) { it.peerId.value }
    }

    BackHandler { showLeaveConfirm = true }

    val room = snapshot.roomState
    val participants = room.seatedParticipants
    val activeParticipants = room.activeParticipants
    val localParticipant = room.participants[snapshot.localPlayerId]
    val isLocalReady = localParticipant?.isReady == true
    val isLocalHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val isLocalRaftLeader = snapshot.technicalRaftLeaderId?.value == snapshot.localPeerId.value
    val selectedGameId = room.settings?.selectedGameId ?: EsmFamilConstants.GAME_ID
    val selectedGameMeta = availableGames.firstOrNull { it.id == selectedGameId }
    val esmConfig = remember(room.settings?.customOptions, selectedGameId) {
        EsmFamilConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { EsmFamilConfig() }
    }
    val dotsConfig = remember(room.settings?.customOptions, selectedGameId) {
        DotsAndBoxesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { DotsAndBoxesConfig() }
    }
    val spyConfig = remember(room.settings?.customOptions, selectedGameId) {
        SpyConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { SpyConfig() }
    }
    val codenamesConfig = remember(room.settings?.customOptions, selectedGameId) {
        CodenamesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { CodenamesConfig() }
    }
    val unoConfig = remember(room.settings?.customOptions, selectedGameId) {
        UnoConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { UnoConfig() }
    }
    val hkConfig = remember(room.settings?.customOptions, selectedGameId) {
        HaftKhabisConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { HaftKhabisConfig() }
    }
    val khafashiConfig = remember(room.settings?.customOptions, selectedGameId) {
        KhafashiConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { KhafashiConfig() }
    }
    val cbConfig = remember(room.settings?.customOptions, selectedGameId) {
        ChaharBargConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { ChaharBargConfig() }
    }
    val hokmConfig = remember(room.settings?.customOptions, selectedGameId) {
        HokmConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { HokmConfig() }
    }
    val yogiConfig = remember(room.settings?.customOptions, selectedGameId) {
        YogiConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { YogiConfig() }
    }
    val menschConfig = remember(room.settings?.customOptions, selectedGameId) {
        MenschConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { MenschConfig() }
    }
    val snakesConfig = remember(room.settings?.customOptions, selectedGameId) {
        SnakesAndLaddersRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { SnakesAndLaddersRulesConfig() }
    }
    val sherConfig = remember(room.settings?.customOptions, selectedGameId) {
        SherYadetNareRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { SherYadetNareRulesConfig() }
    }
    val tajerConfig = remember(room.settings?.customOptions, selectedGameId) {
        TajerRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { TajerRulesConfig() }
    }
    val mafiaConfig = remember(room.settings?.customOptions, selectedGameId) {
        MafiaConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
            .getOrElse { MafiaConfig() }
    }
    val effectiveGameMinPlayers = when (selectedGameId) {
        SpyConstants.GAME_ID -> spyConfig.resolvedVariantMode.minPlayers
        CodenamesConstants.GAME_ID ->
            codenamesConfig.resolveModeForPlayerCount(activeParticipants.size).minPlayers
        else -> selectedGameMeta?.playerLimit?.minPlayers ?: 2
    }
    val minPlayers = maxOf(
        room.settings?.minPlayersToStart ?: 2,
        effectiveGameMinPlayers
    )
    val maxPlayers = room.settings?.maxPlayers ?: 12
    val selectedGameMaxPlayers = if (
        selectedGameId == CodenamesConstants.GAME_ID &&
        !codenamesConfig.isAutoMode &&
        codenamesConfig.mode == CodenamesMode.DUET_COOP
    ) {
        CodenamesConstants.DUET_MAX_PLAYERS
    } else {
        selectedGameMeta?.playerLimit?.maxPlayers ?: maxPlayers
    }
    val isOverSelectedGameLimit = activeParticipants.size > selectedGameMaxPlayers
    val isUnderSelectedGameMin = activeParticipants.size < minPlayers
    val allActiveReady = activeParticipants.isNotEmpty() && activeParticipants.all { it.isReady }
    val canEditSettings = room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK || isLocalHumanHost
    val canStartMatch = activeParticipants.size >= minPlayers &&
        !isOverSelectedGameLimit &&
        when (room.mode) {
            RoomGovernanceMode.HOSTLESS_READY_LOCK -> allActiveReady
            RoomGovernanceMode.PLAYER_HOST -> isLocalHumanHost
        }

    val lobbyColorScheme = remember {
        androidx.compose.material3.darkColorScheme(
            primary = AppShellSalonPalette.BrassBright,
            onPrimary = AppShellSalonPalette.WalnutDeep,
            primaryContainer = Color(0xFF283A3B),
            onPrimaryContainer = AppShellSalonPalette.BrassBright,
            secondary = Color(0xFF6EE7B7),
            onSecondary = Color(0xFF062C1E),
            secondaryContainer = Color(0xFF163A30),
            onSecondaryContainer = Color(0xFFA7F3D0),
            tertiary = Color(0xFF7DD3FC),
            onTertiary = Color(0xFF082230),
            tertiaryContainer = Color(0xFF173140),
            onTertiaryContainer = Color(0xFFBAE6FD),
            background = AppShellSalonPalette.WalnutDeep,
            onBackground = AppShellSalonPalette.IvoryText,
            surface = AppShellSalonPalette.WalnutPanel,
            onSurface = AppShellSalonPalette.IvoryText,
            surfaceVariant = Color(0xFF282019),
            onSurfaceVariant = AppShellSalonPalette.MutedCream,
            outline = AppShellSalonPalette.BrassMid.copy(alpha = 0.55f),
            outlineVariant = AppShellSalonPalette.BrassMid.copy(alpha = 0.28f),
            error = AppShellSalonPalette.CrimsonAccent,
            onError = Color(0xFF2B0608),
            errorContainer = Color(0xFF4B1418),
            onErrorContainer = Color(0xFFFECACA),
        )
    }

    MaterialTheme(
        colorScheme = lobbyColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        AppShellTabletopSurface(
            mood = AppShellSalonMood.LAN_LOBBY,
            modifier = modifier.fillMaxSize()
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("room_lobby_screen"),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = AppShellSalonPalette.IvoryText
                        ),
                        title = {
                            Column {
                                Text(
                                    text = "لابی اتاق ${snapshot.roomId?.value ?: ""}",
                                    style = shellTightTextStyle(MaterialTheme.typography.titleLarge),
                                    fontWeight = FontWeight.Black,
                                    color = AppShellSalonPalette.IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("lobby_room_title")
                                )
                                val modeLabel = if (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) {
                                    "بدون میزبان انسانی • قفل آمادگی"
                                } else {
                                    "با میزبان بازیکنی"
                                }
                                Text(
                                    text = modeLabel,
                                    style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                                    color = AppShellSalonPalette.MutedCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            LocalSessionChatAction.current?.invoke()
                            if (onOpenPartyStats != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = AppShellSalonPalette.WalnutPanel,
                                    border = BorderStroke(1.dp, AppShellSalonPalette.BrassMid.copy(alpha = 0.55f)),
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    IconButton(
                                        onClick = onOpenPartyStats,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("lobby_party_stats_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = "جام دورهمی و آمار",
                                            tint = AppShellSalonPalette.BrassBright
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = AppShellSalonPalette.WalnutPanel,
                                border = BorderStroke(1.dp, AppShellSalonPalette.CrimsonAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                IconButton(
                                    onClick = { showLeaveConfirm = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("leave_room_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "خروج امن از اتاق",
                                        tint = AppShellSalonPalette.CrimsonAccent
                                    )
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
                    val filteredLobbyGames = remember(availableGames, lobbyCategoryFilter) {
                        when (lobbyCategoryFilter) {
                            "card" -> availableGames.filter { it.category == com.example.core.gameapi.GameCategory.CARD }
                            "strategy" -> availableGames.filter { it.category == com.example.core.gameapi.GameCategory.STRATEGY }
                            "party" -> availableGames.filter {
                                it.category == com.example.core.gameapi.GameCategory.HIDDEN_ROLE ||
                                    it.category == com.example.core.gameapi.GameCategory.WORD ||
                                    it.category == com.example.core.gameapi.GameCategory.PARTY_ACTION
                            }
                            else -> availableGames
                        }
                    }
                    // ۲ ستون در گوشی‌های جمع‌وجور؛ ۳ ستون در صفحات متوسط؛ ۴ ستون در لنداسکیپ عریض
                    val lobbyGamesPerRow = when {
                        isLandscape && maxWidth >= 740.dp -> 4
                        maxWidth >= 520.dp -> 3
                        else -> 2
                    }
                    val lobbyGameRows = remember(filteredLobbyGames, lobbyGamesPerRow) {
                        filteredLobbyGames.chunked(lobbyGamesPerRow)
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isLandscape) 980.dp else 720.dp)
                            .navigationBarsPadding()
                            .testTag("lobby_list"),
                        contentPadding = PaddingValues(
                            horizontal = if (maxWidth <= 340.dp) 12.dp else 16.dp,
                            vertical = if (isLandscape) 10.dp else 14.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 14.dp)
                    ) {
                // کارت هدر و کد پیوستن اتاق
                item(key = "header_card") {
                    val headerPrimaryTint = MaterialTheme.colorScheme.primaryContainer
                    val headerSecondaryTint = MaterialTheme.colorScheme.secondaryContainer
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.3.dp,
                                brush = shellBrassBorderBrush(0.75f),
                                shape = MaterialTheme.shapes.extraLarge
                            ),
                        shape = MaterialTheme.shapes.extraLarge,
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            headerPrimaryTint.copy(alpha = 0.72f),
                                            headerSecondaryTint.copy(alpha = 0.42f)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isOnlineRelay = snapshot.transportKind == TransportKind.ONLINE_RELAY
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isOnlineRelay) {
                                    LobbyBadgeChip(
                                        icon = Icons.Filled.Public,
                                        label = "اتاق آنلاین اینترنتی • رمزنگاری‌شده",
                                        testTag = "lobby_online_badge"
                                    )
                                } else {
                                    LobbyBadgeChip(
                                        icon = Icons.Filled.Wifi,
                                        label = transportKindLabelFa(snapshot.transportKind),
                                        testTag = "lobby_transport_badge"
                                    )
                                }
                                val healthLabel = when (snapshot.phase) {
                                    LiveSessionPhase.ACTIVE -> "متصل و آماده"
                                    LiveSessionPhase.CONNECTING -> "در حال برقراری اتصال..."
                                    else -> "آماده‌سازی اتاق..."
                                }
                                LobbyBadgeChip(
                                    icon = Icons.Filled.Hub,
                                    label = healthLabel,
                                    testTag = "lobby_connection_health"
                                )
                            }

                            val joinCode = snapshot.compactJoinCode
                            val endpoint = snapshot.listeningEndpoint
                            val endpointLabel = if (!isOnlineRelay && endpoint != null && endpoint.port > 0) {
                                "${endpoint.advertisedHost}:${endpoint.port}"
                            } else {
                                null
                            }
                            val inviteQrPayload = if (!isOnlineRelay) {
                                RoomInviteQrPayload.resolve(
                                    compactJoinCode = joinCode,
                                    host = endpoint?.advertisedHost,
                                    port = endpoint?.port,
                                    roomId = snapshot.roomId?.value
                                )
                            } else {
                                null
                            }
                            if (isOnlineRelay && !joinCode.isNullOrBlank()) {
                                val normalizedOnlineCode = RelayProtocolCodec.normalizeRoomCode(joinCode) ?: joinCode.trim()
                                val formattedOnlineCode = RelayProtocolCodec.formatRoomCode(normalizedOnlineCode)
                                val inviteGameTitle = selectedGameMeta?.titleFa ?: selectedGameId
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_online_code_card"),
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "کد ۶رقمی دعوت به اتاق آنلاین",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            LocalLayoutDirection provides LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = formattedOnlineCode,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                modifier = Modifier.testTag("lobby_online_room_code")
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = {
                                                    copyToClipboard(context, "کد اتاق آنلاین جمع‌بازی", normalizedOnlineCode)
                                                    uiScope.launch {
                                                        snackbarHostState.showSnackbar("کد اتاق آنلاین کپی شد.")
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("lobby_copy_online_code_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = "کپی کد", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    shareOnlineRoomInvite(
                                                        context = context,
                                                        formattedCode = formattedOnlineCode,
                                                        gameTitle = inviteGameTitle
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("lobby_share_online_code_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Share,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = "اشتراک‌گذاری", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            } else if (!joinCode.isNullOrBlank()) {
                                OutlinedCard(
                                    onClick = {
                                        copyToClipboard(context, "کد اتاق جمع‌بازی", joinCode)
                                        uiScope.launch {
                                            snackbarHostState.showSnackbar("کد پیوستن اتاق کپی شد.")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_join_code_chip"),
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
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
                                                text = "کد پیوستن سریع (برای کپی لمس کنید)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            androidx.compose.runtime.CompositionLocalProvider(
                                                LocalLayoutDirection provides LayoutDirection.Ltr
                                            ) {
                                                Text(
                                                    text = joinCode,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (endpointLabel != null) {
                                                    Text(
                                                        text = "IP:Port — $endpointLabel",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = FontFamily.Monospace
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "کپی کد پیوستن",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (inviteQrPayload != null) {
                                FilledTonalButton(
                                    onClick = { showQrDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("lobby_show_qr_button"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "نمایش QR دعوت",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // کارت انتخاب بازی در همین اتاق آفلاین و تنظیمات بازی فعال
                if (availableGames.size > 1) {
                    item(key = "game_card") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lobby_selected_game_card"),
                            shape = MaterialTheme.shapes.large,
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_game_switcher"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "انتخاب بازی در همین اتاق (بدون قطع اتصال)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${PersianDigits.format(availableGames.size)} بازی",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val chips = listOf(
                                            "all" to "همه",
                                            "card" to "کارتی",
                                            "strategy" to "تخته‌ای و فکری",
                                            "party" to "دورهمی"
                                        )
                                        items(chips, key = { it.first }) { (key, label) ->
                                            FilterChip(
                                                selected = lobbyCategoryFilter == key,
                                                onClick = { lobbyCategoryFilter = key },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        style = shellTightTextStyle(MaterialTheme.typography.labelSmall),
                                                        maxLines = 1
                                                    )
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("lobby_category_chip_$key")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ردیف‌های بازی مستقیماً در LazyColumn بیرونی قرار می‌گیرند تا بدون اسکرول تو در تو
                    // روی صفحه‌های کوچک هم تمام بازی‌ها و کارت خلاصه به‌راحتی در دسترس باشند.
                    items(
                        items = lobbyGameRows,
                        key = { rowGames -> "lobby_game_row_${rowGames.first().id}" }
                    ) { rowGames ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowGames.forEach { game ->
                                val isSelected = game.id == selectedGameId
                                OutlinedCard(
                                    onClick = { onSelectGame(game.id) },
                                    enabled = canEditSettings && !isSelected,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("lobby_select_game_${game.id}"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = game.titleFa,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = "${game.category.titleFa} • ${PersianDigits.format(game.playerLimit.minPlayers)}–${PersianDigits.format(game.playerLimit.maxPlayers)} نفر",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            repeat(lobbyGamesPerRow - rowGames.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "game_summary_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isDotsAndBoxes = selectedGameId == DotsAndBoxesConstants.GAME_ID
                            val isSpy = selectedGameId == SpyConstants.GAME_ID
                            val isMafia = selectedGameId == MafiaConstants.GAME_ID
                            val isCodenames = selectedGameId == CodenamesConstants.GAME_ID
                            val isUno = selectedGameId == UnoConstants.GAME_ID
                            val isHaftKhabis = selectedGameId == HaftKhabisConstants.GAME_ID
                            val isChaharBarg = selectedGameId == ChaharBargConstants.GAME_ID
                            val isHokm = selectedGameId == HokmConstants.GAME_ID
                            val isKhafashi = selectedGameId == KhafashiConstants.GAME_ID
                            val isYogi = selectedGameId == YogiConstants.GAME_ID
                            val isMensch = selectedGameId == MenschConstants.GAME_ID
                            val isSnakesAndLadders = selectedGameId == SnakesAndLaddersConstants.GAME_ID
                            val isSherYadetNare = selectedGameId == SherYadetNareConstants.GAME_ID
                            val isTajerShahr = selectedGameId == TajerShahrConstants.GAME_ID
                            val isChess = selectedGameId == ChessConstants.GAME_ID
                            val isBattleship = selectedGameId == BattleshipConstants.GAME_ID
                            val chessConfig = remember(room.settings?.customOptions) {
                                ChessRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { ChessRulesConfig() }
                            }
                            val battleshipConfig = remember(room.settings?.customOptions) {
                                BattleshipRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { BattleshipRulesConfig() }
                            }
                            val isFootball = selectedGameId == FootballConstants.GAME_ID
                            val footballConfig = remember(room.settings?.customOptions) {
                                FootballRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { FootballRulesConfig() }
                            }
                            val isBluff = selectedGameId == BluffConstants.GAME_ID
                            val bluffConfig = remember(room.settings?.customOptions) {
                                BluffRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { BluffRulesConfig() }
                            }
                            val isGolYaPooch = selectedGameId == GolYaPoochConstants.GAME_ID
                            val golYaPoochConfig = remember(room.settings?.customOptions) {
                                GolYaPoochRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { GolYaPoochRulesConfig() }
                            }
                            val isDaberna = selectedGameId == DabernaConstants.GAME_ID
                            val dabernaConfig = remember(room.settings?.customOptions) {
                                DabernaRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { DabernaRulesConfig() }
                            }
                            val isKahroba = selectedGameId == KahrobaConstants.GAME_ID
                            val kahrobaConfig = remember(room.settings?.customOptions) {
                                KahrobaRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { KahrobaRulesConfig() }
                            }
                            val isTrivia = selectedGameId == TriviaConstants.GAME_ID
                            val triviaConfig = remember(room.settings?.customOptions) {
                                TriviaRulesConfig.fromRawConfigMap(room.settings?.customOptions.orEmpty())
                                    .getOrElse { TriviaRulesConfig() }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "بازی انتخاب‌شده: ${selectedGameMeta?.titleFa ?: when {
                                            isTajerShahr -> "مونوپولی"
                                            isChess -> "شطرنج"
                                            isBattleship -> "نبرد دریایی"
                                            isFootball -> "فوتبال انگشتی"
                                            isBluff -> "بلوف"
                                            isGolYaPooch -> "گل یا پوچ"
                                            isDaberna -> "دبرنا"
                                            isKahroba -> "کهربا"
                                            isTrivia -> "اطلاعات عمومی"
                                            isSherYadetNare -> "شعر یادت نره"
                                            isSnakesAndLadders -> "مار و پله"
                                            isMensch -> "منچ"
                                            isYogi -> "یوگی"
                                            isKhafashi -> "خفاشی"
                                            isHokm -> "حکم"
                                            isChaharBarg -> "چهاربرگ / پاسور"
                                            isHaftKhabis -> "هفت خبیث"
                                            isUno -> "اونو"
                                            isCodenames -> "کدنیمز"
                                            isSpy -> "جاسوس"
                                            isMafia -> "مافیا"
                                            isDotsAndBoxes -> "نقطه و خط"
                                            else -> "اسم فامیل"
                                        }}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    when {
                                        isChess -> {
                                            Text(
                                                text = "گونه «${chessConfig.variant.titleFa}» (${chessConfig.variant.subtitleFa}) • ۲ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_chess_summary")
                                            )
                                        }
                                        isBattleship -> {
                                            val adjText = if (battleshipConfig.noAdjacentShips) "بدون چسبیدن کشتی‌ها" else "آزاد"
                                            Text(
                                                text = "گونه «${battleshipConfig.variant.titleFa}» • $adjText • ۲ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_battleship_summary")
                                            )
                                        }
                                        isFootball -> {
                                            Text(
                                                text = "گونه «${footballConfig.variant.titleFa}» • ${footballConfig.playerOneFormation.titleFa} • ۲ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_football_summary")
                                            )
                                        }
                                        isBluff -> {
                                            Text(
                                                text = "گونه «${bluffConfig.variant.titleFa}» • ۲ تا ۶ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_bluff_summary")
                                            )
                                        }
                                        isGolYaPooch -> {
                                            Text(
                                                text = "گونه «${golYaPoochConfig.variant.titleFa}» • ۲، ۴ یا ۶ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_golyapooch_summary")
                                            )
                                        }
                                        isDaberna -> {
                                            Text(
                                                text = "گونه «${dabernaConfig.variant.titleFa}» • ${dabernaConfig.daubMode.titleFa} • ۱ تا ۶ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_daberna_summary")
                                            )
                                        }
                                        isKahroba -> {
                                            Text(
                                                text = "گونه «${kahrobaConfig.variant.titleFa}» • دسته ۹۰ کارتی • ۲ تا ۴ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_kahroba_summary")
                                            )
                                        }
                                        isTrivia -> {
                                            Text(
                                                text = "گونه «${triviaConfig.variant.titleFa}» • ۳۲۰ سوال فارسی • ۲ تا ۶ بازیکن",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_trivia_summary")
                                            )
                                        }
                                        isTajerShahr -> {
                                            val roundsText = if (tajerConfig.maxRounds > 0) {
                                                "${PersianDigits.format(tajerConfig.maxRounds)} دور"
                                            } else {
                                                "نامحدود"
                                            }
                                            Text(
                                                text = "صفحه ۲۴ خانه‌ای • ۱۶ شهر ایران • سرمایه ${PersianDigits.format(tajerConfig.startingCash)} سکه • سقف $roundsText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_tajer_shahr_summary")
                                            )
                                        }
                                        isSherYadetNare -> {
                                            val hintsText = "${PersianDigits.format(sherConfig.hintsPerPlayer)} راهنما"
                                            Text(
                                                text = "حالت «${sherConfig.mode.labelFa}» • ${PersianDigits.format(sherConfig.roundsPerPlayer)} دور • ${PersianDigits.format(sherConfig.turnDurationSec)} ثانیه • $hintsText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_sher_yadet_nare_summary")
                                            )
                                        }
                                        isSnakesAndLadders -> {
                                            val extraSixText = if (snakesConfig.extraTurnOnSix) "تاس جایزه با ۶" else "تک‌تاس"
                                            Text(
                                                text = "حالت «${snakesConfig.mode.titleFa}» • صفحه ۱۰×۱۰ • ${snakesConfig.finishRule.titleFa} • $extraSixText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_snakes_and_ladders_summary")
                                            )
                                        }
                                        isMensch -> {
                                            val threeRollsText = if (menschConfig.threeRollsWhenEmpty) "۳ تاس در زمین خالی" else "تک‌تاس"
                                            val safeText = if (menschConfig.safeStartSquares) "خانه شروع امن" else "زدن در همه خانه‌ها"
                                            val timerText = if (menschConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(menschConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            Text(
                                                text = "صفحه ۴۰ خانه‌ای • $threeRollsText • $safeText • $timerText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_mensch_summary")
                                            )
                                        }
                                        isYogi -> {
                                            val timerText = if (yogiConfig.poseAdoptTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(yogiConfig.poseAdoptTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val physicalText = if (yogiConfig.includePhysicalCardChallenges) {
                                                " • با کارت واقعی"
                                            } else {
                                                " • فقط با گوشی"
                                            }
                                            val customText = if (yogiConfig.customCards.isNotEmpty()) {
                                                " • ${PersianDigits.format(yogiConfig.customCards.size)} کارت سفارشی"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "حالت «${yogiConfig.mode.titleFa}» • ${PersianDigits.format(yogiConfig.livesPerPlayer)} جان • $timerText$physicalText$customText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_yogi_summary")
                                            )
                                        }
                                        isKhafashi -> {
                                            val timerText = if (khafashiConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(khafashiConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val customText = if (khafashiConfig.customMissions.isNotEmpty()) {
                                                " • ${PersianDigits.format(khafashiConfig.customMissions.size)} مأموریت سفارشی"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "سطح «${khafashiConfig.difficulty.titleFa}» (${PersianDigits.format(khafashiConfig.difficulty.missionCount)} مأموریت) • ${khafashiConfig.scoringMode.titleFa} • سقف ${PersianDigits.format(khafashiConfig.mistakeLimit)} خطا • $timerText$customText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_khafashi_summary")
                                            )
                                        }
                                        isHokm -> {
                                            val timerText = if (hokmConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(hokmConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val teamText = when (activeParticipants.size) {
                                                4 -> "شراکتی ۲ به ۲ (۱۳ برگی)"
                                                3 -> "۳ نفره (۱۷ برگی بدون ۲♣)"
                                                else -> "۲ نفره (۱۳ برگی)"
                                            }
                                            Text(
                                                text = "هدف ${PersianDigits.format(hokmConfig.targetMatchPoints)} دست • کُت +${PersianDigits.format(hokmConfig.kotPoints)} / حاکم‌کُت +${PersianDigits.format(hokmConfig.hakemKotPoints)} • $timerText • $teamText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_hokm_summary")
                                            )
                                        }
                                        isChaharBarg -> {
                                            val scoreText = if (cbConfig.targetWinScore == 0) {
                                                "تک‌دستی"
                                            } else {
                                                "هدف ${PersianDigits.format(cbConfig.targetWinScore)} امتیاز"
                                            }
                                            val timerText = if (cbConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(cbConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val teamText = if (activeParticipants.size == 4) {
                                                "تیمی ۲ به ۲"
                                            } else {
                                                "انفرادی ${PersianDigits.format(activeParticipants.size)} نفره"
                                            }
                                            Text(
                                                text = "حالت «${cbConfig.mode.titleFa}» • $scoreText • $timerText • $teamText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_chahar_barg_summary")
                                            )
                                        }
                                        isHaftKhabis -> {
                                            val scoreText = if (hkConfig.penaltyLimit == 0) {
                                                "تک‌دستی"
                                            } else {
                                                "سقف ${PersianDigits.format(hkConfig.penaltyLimit)} امتیاز منفی"
                                            }
                                            val timerText = if (hkConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(hkConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val deckText = if (activeParticipants.size >= HaftKhabisConstants.DOUBLE_DECK_THRESHOLD_PLAYERS) {
                                                "دسته دوبل (۱۰۴ برگ)"
                                            } else {
                                                "دسته ۵۲ برگی"
                                            }
                                            Text(
                                                text = "حالت «${hkConfig.mode.titleFa}» • $scoreText • $timerText • $deckText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_haft_khabis_summary")
                                            )
                                        }
                                        isUno -> {
                                            val scoreText = if (unoConfig.targetWinScore == 0) {
                                                "تک‌دستی"
                                            } else {
                                                "هدف ${PersianDigits.format(unoConfig.targetWinScore)} امتیاز"
                                            }
                                            val timerText = if (unoConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(unoConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val deckText = if (activeParticipants.size >= UnoConstants.DOUBLE_DECK_THRESHOLD_PLAYERS) {
                                                "دسته دوبل (۲۱۶ کارت)"
                                            } else {
                                                "دسته ۱۰۸ کارتی"
                                            }
                                            Text(
                                                text = "حالت «${unoConfig.mode.titleFa}» • $scoreText • $timerText • $deckText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_uno_summary")
                                            )
                                        }
                                        isCodenames -> {
                                            val resolvedMode = codenamesConfig.resolveModeForPlayerCount(activeParticipants.size)
                                            val timerText = if (codenamesConfig.turnTimerSeconds > 0) {
                                                "تایمر ${PersianDigits.format(codenamesConfig.turnTimerSeconds)} ثانیه"
                                            } else {
                                                "بدون تایمر"
                                            }
                                            val customText = if (codenamesConfig.customWords.isNotEmpty()) {
                                                " • ${PersianDigits.format(codenamesConfig.customWords.size)} واژه سفارشی"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "حالت «${resolvedMode.titleFa}» • شبکه ۵×۵ • $timerText$customText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_codenames_summary")
                                            )
                                        }
                                        isSpy -> {
                                            val mins = spyConfig.roundDurationSeconds / 60
                                            val variant = spyConfig.resolvedVariantMode
                                            val contentCountText = if (variant.usesSimilarWordCatalog) {
                                                "${PersianDigits.format(spyConfig.enabledWordPairs().size)} جفت‌کلمه"
                                            } else {
                                                "${PersianDigits.format(spyConfig.enabledLocations().size)} مکان"
                                            }
                                            Text(
                                                text = "حالت «${variant.titleFa}» • ${PersianDigits.format(spyConfig.spyCount)} جاسوس • ${PersianDigits.format(spyConfig.totalRounds)} راند • ${PersianDigits.format(mins)} دقیقه • $contentCountText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_spy_summary")
                                            )
                                        }
                                        isMafia -> {
                                            val defenseText = if (mafiaConfig.enableDefensePhase) "با دفاعیه" else "بدون دفاعیه"
                                            val sniperText = if (mafiaConfig.enableSniper) "تک‌تیرانداز فعال" else "بدون تک‌تیرانداز"
                                            Text(
                                                text = "گفتگو ${PersianDigits.format(mafiaConfig.dayDiscussionSeconds)}ث • رأی ${PersianDigits.format(mafiaConfig.dayVotingSeconds)}ث • شب ${PersianDigits.format(mafiaConfig.nightActionsSeconds)}ث • $defenseText • $sniperText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_mafia_summary")
                                            )
                                        }
                                        isDotsAndBoxes -> {
                                            val timerText = dotsConfig.turnTimeLimitMs?.let {
                                                "تایمر نوبت ${PersianDigits.format((it / 1000L).toInt())} ثانیه"
                                            } ?: "بدون تایمر نوبت"
                                            Text(
                                                text = "صفحه ${PersianDigits.format(dotsConfig.dotsRows)}×${PersianDigits.format(dotsConfig.dotsCols)} (${PersianDigits.format(dotsConfig.totalBoxes)} خانه) • $timerText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_dots_and_boxes_summary")
                                            )
                                        }
                                        else -> {
                                            val timerText = esmConfig.roundTimeLimitMs?.let {
                                                "${PersianDigits.format((it / 1000L).toInt())} ثانیه"
                                            } ?: "بدون تایمر"
                                            Text(
                                                text = "${PersianDigits.format(esmConfig.categories.size)} ستون • ${PersianDigits.format(esmConfig.totalRounds)} راند • استپ ${PersianDigits.format(esmConfig.stopThreshold)} نفر • $timerText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("lobby_esm_famil_summary")
                                            )
                                        }
                                    }
                                }
                                if (!isSnakesAndLadders && !isSherYadetNare && !isTajerShahr) {
                                    FilledTonalButton(
                                        onClick = onOpenGameSettings,
                                        enabled = canEditSettings,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag(
                                                when {
                                                    isMensch -> "open_mensch_settings_button"
                                                    isYogi -> "open_yogi_settings_button"
                                                    isKhafashi -> "open_khafashi_settings_button"
                                                    isHokm -> "open_hokm_settings_button"
                                                    isChaharBarg -> "open_chahar_barg_settings_button"
                                                    isHaftKhabis -> "open_haft_khabis_settings_button"
                                                    isUno -> "open_uno_settings_button"
                                                    isCodenames -> "open_codenames_settings_button"
                                                    isSpy -> "open_spy_settings_button"
                                                    isDotsAndBoxes -> "open_dots_and_boxes_settings_button"
                                                    else -> "open_esm_famil_settings_button"
                                                }
                                            )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تنظیمات بازی")
                                    }
                                }
                            }

                            if (isOverSelectedGameLimit) {
                                ErrorMessageCard(
                                    message = "بازی «${selectedGameMeta?.titleFa ?: selectedGameId}» حداکثر برای ${PersianDigits.format(selectedGameMaxPlayers)} بازیکن است؛ اکنون ${PersianDigits.format(activeParticipants.size)} بازیکن فعال در اتاق حضور دارند. برای شروع، بازی دیگری انتخاب کنید یا تعداد بازیکنان را کاهش دهید.",
                                    testTag = "lobby_player_limit_warning"
                                )
                            } else if (isUnderSelectedGameMin) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_min_players_guidance"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "برای شروع بازی «${selectedGameMeta?.titleFa ?: selectedGameId}» حداقل ${PersianDigits.format(minPlayers)} بازیکن فعال لازم است (اکنون ${PersianDigits.format(activeParticipants.size)} نفر متصل هستند).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (com.example.domain.model.GameQuickGuideCatalog.guideFor(selectedGameId) != null) {
                                OutlinedButton(
                                    onClick = { showQuickGuideDialog = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("lobby_quick_guide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "آموزش سریع",
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // کارت شخصی‌سازی میز و سطح هوش مصنوعی
                item(key = "customization_card") {
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_customization_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SmartToy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "شخصی‌سازی میز و هوش مصنوعی",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (onOpenQuickSettings != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onOpenQuickSettings,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("lobby_quick_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "ظاهر میز و سرعت",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            BotDifficultyPillRow(
                                selected = botDifficulty,
                                onSelected = onBotDifficultySelected,
                                testTagPrefix = "lobby_bot_difficulty_"
                            )
                        }
                    }
                }

                // کارت وضعیت Ready-Lock
                item(key = "ready_lock_card") {
                    val isLocked = room.readyLockState == ReadyLockState.LOCKED || allActiveReady
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_ready_lock_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (isLocked && activeParticipants.size >= minPlayers) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    tint = if (isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) {
                                        "قفل آمادگی (Ready-Lock)"
                                    } else {
                                        "آمادگی بازیکنان اتاق"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            val readyCount = activeParticipants.count { it.isReady }
                            val explanation = if (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK) {
                                "آماده: ${PersianDigits.format(readyCount)} از ${PersianDigits.format(activeParticipants.size)} نفر (حداقل ${PersianDigits.format(minPlayers)} نفر). هر تغییر در تنظیمات، آمادگی همه را بازنشانی می‌کند."
                            } else {
                                "آماده: ${PersianDigits.format(readyCount)} از ${PersianDigits.format(activeParticipants.size)} نفر. میزبان انسانی پس از تکمیل حداقل ${PersianDigits.format(minPlayers)} بازیکن می‌تواند بازی را شروع کند."
                            }
                            Text(
                                text = explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // عنوان فهرست بازیکنان + افزودن ربات برای چهاربرگ
                item(key = "roster_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "بازیکنان اتاق",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${shellBidiIsolate(PersianDigits.format(participants.size))} از ${shellBidiIsolate(PersianDigits.format(maxPlayers))} صندلی",
                                style = shellTightTextStyle(MaterialTheme.typography.labelLarge, tabularNums = true),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("lobby_player_count")
                            )
                        }
                        val botGameMaxPlayers = when (selectedGameId) {
                            MenschConstants.GAME_ID -> MenschConstants.MAX_PLAYERS
                            HokmConstants.GAME_ID -> HokmConstants.MAX_PLAYERS
                            ChaharBargConstants.GAME_ID -> ChaharBargConstants.MAX_PLAYERS
                            HaftKhabisConstants.GAME_ID -> HaftKhabisConstants.MAX_PLAYERS
                            UnoConstants.GAME_ID -> UnoConstants.MAX_PLAYERS
                            DotsAndBoxesConstants.GAME_ID -> DotsAndBoxesConstants.MAX_PLAYERS
                            else -> 0
                        }
                        val botGameTitle = when (selectedGameId) {
                            MenschConstants.GAME_ID -> "منچ"
                            HokmConstants.GAME_ID -> "حکم"
                            ChaharBargConstants.GAME_ID -> "چهاربرگ"
                            HaftKhabisConstants.GAME_ID -> "هفت خبیث"
                            UnoConstants.GAME_ID -> "اونو"
                            DotsAndBoxesConstants.GAME_ID -> "نقطه و خط"
                            else -> ""
                        }
                        val currentBotCount = participants.count { BotPlayerCatalog.isBotPlayerId(it.playerId) }
                        val canAddBot = onAddBotPlayer != null &&
                            botGameMaxPlayers > 0 &&
                            participants.size < minOf(maxPlayers, botGameMaxPlayers) &&
                            currentBotCount < BotPlayerCatalog.catalog.size &&
                            (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK || isLocalHumanHost)
                        if (canAddBot) {
                            OutlinedButton(
                                onClick = { onAddBotPlayer.invoke() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("lobby_add_bot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SmartToy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("افزودن ربات هوشمند به صندلی خالی ($botGameTitle)")
                            }
                        }
                    }
                }

                items(
                    items = participants,
                    key = { it.playerId.value }
                ) { participant ->
                    val isBot = BotPlayerCatalog.isBotPlayerId(participant.playerId)
                    val resolvedAvatarToken = snapshot.participantAvatars[participant.playerId]
                        ?: BotPlayerCatalog.avatarTokenFor(participant.playerId)
                        ?: if (participant.playerId == snapshot.localPlayerId) snapshot.localAvatarToken else null
                    val canRemoveBot = isBot && onRemoveBotPlayer != null &&
                        (room.mode == RoomGovernanceMode.HOSTLESS_READY_LOCK || isLocalHumanHost)
                    val isYou = participant.playerId == snapshot.localPlayerId
                    val isSasVerified = !isBot && !isYou && participant.nodeId.value in verifiedPeerIds
                    ParticipantRosterRow(
                        participant = participant,
                        avatarToken = resolvedAvatarToken,
                        isYou = isYou,
                        isBot = isBot,
                        isSasVerified = isSasVerified,
                        isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
                            room.humanHostPlayerId == participant.playerId,
                        isTechnicalLeader = !isBot && snapshot.technicalRaftLeaderId == participant.nodeId,
                        canManagePlayer = !isBot && isLocalHumanHost && !isYou,
                        canRemoveBot = canRemoveBot,
                        onKick = { onKickPlayer(participant.playerId) },
                        onTransferHost = { onTransferHost(participant.playerId) },
                        onRemoveBot = { onRemoveBotPlayer?.invoke(participant.playerId) }
                    )
                }

                if (!statusMessageFa.isNullOrBlank()) {
                    item(key = "status_msg") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = statusMessageFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    item(key = "error_msg") {
                        ErrorMessageCard(message = errorFa, testTag = "lobby_error_banner")
                    }
                }

                // دکمه‌های اصلی لابی: آماده‌ام + شروع مسابقه + خروج امن
                item(key = "lobby_actions") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onToggleReady,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("ready_toggle_button"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isLocalReady) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = if (isLocalReady) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = if (isLocalReady) "لغو آمادگی" else "آماده‌ام")
                            }

                            Button(
                                onClick = onStartMatch,
                                enabled = canStartMatch,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("start_match_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "شروع مسابقه")
                            }
                        }

                        OutlinedButton(
                            onClick = { showLeaveConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("leave_room_footer_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "خروج امن از اتاق")
                        }
                    }
                }

                item(key = "bottom_space") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
        }
        }

        if (showLeaveConfirm) {
            val handoffNote = when {
                snapshot.isSoloAiSession ->
                    "آیا می‌خواهید بازی تک‌نفره را ببندید و به صفحه اصلی برگردید؟"
                isLocalHumanHost && isLocalRaftLeader ->
                    "شما هم میزبان اتاق و هم هماهنگ‌کننده فنی هستید. با خروج امن، میزبانی و هماهنگ‌سازی به‌صورت خودکار و بدون قطع بازی به بازیکن بعدی تحویل داده می‌شود."
                isLocalHumanHost ->
                    "شما میزبان اتاق هستید. با خروج امن، میزبانی به‌صورت قطعی به بازیکن بعدی منتقل می‌شود."
                isLocalRaftLeader ->
                    "گوشی شما هماهنگ‌کننده فنی نشست است. با خروج امن، هماهنگ‌سازی ابتدا به دستگاه دیگری تحویل داده شده و سپس اتصال بسته می‌شود."
                else ->
                    "آیا می‌خواهید به‌صورت امن از اتاق خارج شوید؟"
            }
            AppShellSiblingModalOverlay(
                onDismiss = { showLeaveConfirm = false },
                testTag = "leave_confirm_dialog"
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "خروج امن از اتاق",
                        style = shellTightTextStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Black,
                        color = AppShellSalonPalette.IvoryText
                    )
                    Text(
                        text = handoffNote,
                        style = shellTightTextStyle(MaterialTheme.typography.bodyMedium, lineHeight = 20.sp),
                        color = AppShellSalonPalette.MutedCream
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = { showLeaveConfirm = false },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = AppShellSalonPalette.MutedCream
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("انصراف", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                showLeaveConfirm = false
                                onRequestLeaveRoom()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("confirm_leave_room_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppShellSalonPalette.CrimsonSealTop,
                                contentColor = AppShellSalonPalette.IvoryText
                            )
                        ) {
                            Text("خروج امن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        val endpoint = snapshot.listeningEndpoint
        val endpointLabel = if (endpoint != null && endpoint.port > 0) {
            "${endpoint.advertisedHost}:${endpoint.port}"
        } else {
            null
        }
        val inviteQrPayload = RoomInviteQrPayload.resolve(
            compactJoinCode = snapshot.compactJoinCode,
            host = endpoint?.advertisedHost,
            port = endpoint?.port,
            roomId = snapshot.roomId?.value
        )
        if (inviteQrPayload != null) {
            RoomInviteQrDialog(
                payload = inviteQrPayload,
                endpointLabel = endpointLabel,
                onCopyPayload = {
                    val clipLabel = if (inviteQrPayload is RoomInviteQrPayload.CompactCode) {
                        "کد اتاق جمع‌بازی"
                    } else {
                        "نشانی مستقیم اتاق جمع‌بازی"
                    }
                    val snackbarMessage = if (inviteQrPayload is RoomInviteQrPayload.CompactCode) {
                        "کد پیوستن اتاق کپی شد"
                    } else {
                        "نشانی مستقیم اتاق کپی شد"
                    }
                    copyToClipboard(context, clipLabel, inviteQrPayload.qrString)
                    uiScope.launch {
                        snackbarHostState.showSnackbar(snackbarMessage)
                    }
                },
                onDismiss = { showQrDialog = false }
            )
        }
    }

    if (showQuickGuideDialog) {
        GameQuickGuideSheet(
            gameId = selectedGameId,
            onDismiss = { showQuickGuideDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParticipantRosterRow(
    participant: RoomParticipant,
    avatarToken: String?,
    isYou: Boolean,
    isBot: Boolean = false,
    isSasVerified: Boolean = false,
    isHumanHost: Boolean,
    isTechnicalLeader: Boolean,
    canManagePlayer: Boolean,
    canRemoveBot: Boolean = false,
    onKick: () -> Unit,
    onTransferHost: () -> Unit,
    onRemoveBot: () -> Unit = {}
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("participant_row_${participant.playerId.value}"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isYou || isHumanHost) 3.dp else 1.5.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isYou) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerAvatarBadge(
                    avatarToken = avatarToken,
                    displayName = participant.displayName,
                    fallbackSeed = participant.playerId.value,
                    size = 44.dp,
                    isTurn = participant.isReady || isHumanHost
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = participant.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isYou || isHumanHost) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val connStatusLabel = when (participant.status) {
                        ParticipantStatus.ACTIVE -> "متصل"
                        ParticipantStatus.DISCONNECTED -> "قطع ارتباط موقت"
                        ParticipantStatus.LEFT -> "خارج شده"
                        ParticipantStatus.KICKED -> "اخراج شده"
                    }
                    Text(
                        text = connStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (participant.status == ParticipantStatus.ACTIVE) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (participant.isReady) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = if (participant.isReady) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (participant.isReady) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (participant.isReady) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = if (participant.isReady) "آماده ✓" else "در انتظار",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (participant.isReady) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (participant.isReady) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isYou) {
                    SmallRoleTag(label = "شما", highlight = true)
                }
                if (isBot) {
                    SmallRoleTag(label = "ربات هوشمند", highlight = false, icon = Icons.Filled.SmartToy)
                }
                if (isHumanHost) {
                    SmallRoleTag(label = "میزبان", highlight = true, icon = Icons.Filled.Star)
                }
                if (isTechnicalLeader) {
                    SmallRoleTag(label = "هماهنگ‌کننده فنی", highlight = false, icon = Icons.Filled.Gavel)
                }
                if (isSasVerified) {
                    SmallRoleTag(label = "تأیید‌شده SAS", highlight = true, icon = Icons.Filled.Shield)
                }
            }

            if (canRemoveBot) {
                OutlinedButton(
                    onClick = onRemoveBot,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lobby_remove_bot_${participant.playerId.value}")
                ) {
                    Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف ربات از میز", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (canManagePlayer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTransferHost,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("transfer_host_${participant.playerId.value}")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("انتقال میزبانی", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onKick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("kick_player_${participant.playerId.value}")
                    ) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اخراج", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallRoleTag(
    label: String,
    highlight: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = CircleShape,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = if (highlight) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun LobbyBadgeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String
) {
    AssistChip(
        onClick = {},
        enabled = false,
        modifier = Modifier.testTag(testTag),
        leadingIcon = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

private fun shareOnlineRoomInvite(
    context: Context,
    formattedCode: String,
    gameTitle: String
) {
    val message = "بیا توی جمع‌بازی «$gameTitle» بازی کنیم!\nکد اتاق آنلاین: $formattedCode"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching {
        val chooser = Intent.createChooser(sendIntent, "اشتراک‌گذاری دعوت‌نامه اتاق آنلاین")
        context.startActivity(chooser)
    }
}
