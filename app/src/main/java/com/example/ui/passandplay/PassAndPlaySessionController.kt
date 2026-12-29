package com.example.ui.passandplay

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.GridCell
import com.example.game.battleship.PlacedShip
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffRulesConfig
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaConstants
import com.example.game.golyapooch.GolYaPoochConstants
import com.example.game.golyapooch.GolYaPoochPhase
import com.example.game.golyapooch.GolYaPoochRulesConfig
import com.example.game.daberna.DabernaConstants
import com.example.game.daberna.DabernaPrizeType
import com.example.game.daberna.DabernaRulesConfig
import com.example.game.kahroba.KahrobaConstants
import com.example.game.kahroba.KahrobaGem
import com.example.game.kahroba.KahrobaRulesConfig
import com.example.game.trivia.TriviaLifeline
import com.example.game.trivia.TriviaPlayMode
import com.example.game.trivia.TriviaRulesConfig
import com.example.game.carddeck.PlayingRank
import com.example.game.football.FootballConstants
import com.example.game.football.FootballRulesConfig
import com.example.game.chess.ChessConstants
import com.example.game.chess.ChessMove
import com.example.game.chess.ChessPieceType
import com.example.game.chess.ChessRulesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.DotsAndBoxesStateMachine
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiStateMachine
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionPayload
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mafia.MafiaStateMachine
import com.example.game.mafia.narrator.MafiaNarratorConfig
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.MenschStateMachine
import com.example.domain.model.BotDifficulty
import com.example.game.bot.BotPlayerCatalog
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyStateMachine
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiPhase
import com.example.game.yogi.YogiStateMachine
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.ActionId
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import java.nio.ByteBuffer
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure-Kotlin offline single-device Pass-and-Play controller driving the real
 * game state machines across all 10 supported Pass-and-Play games: Mensch,
 * Dots & Boxes, Mafia, Spy, Khafashi, Yogi, Codenames, Uno, Haft Khabis, and ChaharBarg,
 * using real in-memory HPKE dealers for hidden-information titles.
 *
 * Introduces zero threads, zero Android dependencies, and zero impact on networked sessions.
 */
class PassAndPlaySessionController {
    private val _uiState = MutableStateFlow<PassAndPlayUiState?>(null)
    val uiState: StateFlow<PassAndPlayUiState?> = _uiState.asStateFlow()

    private var activeGameId: String? = null
    private var orderedPlayerIds: List<PlayerId> = emptyList()
    private var playerNamesById: Map<PlayerId, String> = emptyMap()
    private var participantSnapshots: Map<PlayerId, GameParticipantSnapshot> = emptyMap()
    private var roomId: RoomId = RoomId("pnp-local")
    private var logicalClockMs: Long = 10_000L
    private var commandSeq: Long = 1L
    private var lastErrorFa: String? = null

    private var selectedActivePlayerOverride: PlayerId? = null
    private var unlockedSecretContextKey: String? = null
    private var currentSeed: Long = 0L
    private val firedTimeoutActionIds = HashSet<ActionId>()

    private var menschSm: MenschStateMachine? = null
    private var dotsSm: DotsAndBoxesStateMachine? = null
    private var mafiaSm: MafiaStateMachine? = null
    private var spySm: SpyStateMachine? = null
    private var khafashiSm: KhafashiStateMachine? = null
    private var yogiSm: YogiStateMachine? = null

    private var mafiaDealer: PassAndPlayMafiaDealer? = null
    private var spyDealer: PassAndPlaySpyDealer? = null
    private var codenamesRunner: PassAndPlayCodenamesRunner? = null
    private var unoRunner: PassAndPlayUnoRunner? = null
    private var haftKhabisRunner: PassAndPlayHaftKhabisRunner? = null
    private var chaharBargRunner: PassAndPlayChaharBargRunner? = null
    private var pantomimeRunner: PassAndPlayPantomimeRunner? = null
    private var snakesAndLaddersRunner: PassAndPlaySnakesAndLaddersRunner? = null
    private var sherYadetNareRunner: PassAndPlaySherYadetNareRunner? = null
    private var tajerShahrRunner: PassAndPlayTajerShahrRunner? = null
    private var chessRunner: PassAndPlayChessRunner? = null
    private var battleshipRunner: PassAndPlayBattleshipRunner? = null
    private var footballRunner: PassAndPlayFootballRunner? = null
    private var bluffRunner: PassAndPlayBluffRunner? = null
    private var triviaRunner: PassAndPlayTriviaRunner? = null
    private var golYaPoochRunner: PassAndPlayGolYaPoochRunner? = null
    private var dabernaRunner: PassAndPlayDabernaRunner? = null
    private var kahrobaRunner: PassAndPlayKahrobaRunner? = null
    private var mafiaNarratorRunner: PassAndPlayMafiaNarratorRunner? = null
    private var isSoloAiMode: Boolean = false
    private var activeBotPlayerIds: Set<PlayerId> = emptySet()
    private var activeBotDifficulty: BotDifficulty? = null
    private var lastSnakesRulesConfig: SnakesAndLaddersRulesConfig = SnakesAndLaddersRulesConfig()
    private var lastSherRulesConfig: SherYadetNareRulesConfig = SherYadetNareRulesConfig()
    private var lastTajerRulesConfig: TajerRulesConfig = TajerRulesConfig()
    private var lastChessRulesConfig: ChessRulesConfig = ChessRulesConfig()
    private var lastBattleshipRulesConfig: BattleshipRulesConfig = BattleshipRulesConfig()
    private var lastFootballRulesConfig: FootballRulesConfig = FootballRulesConfig()
    private var lastBluffRulesConfig: BluffRulesConfig = BluffRulesConfig()
    private var lastTriviaRulesConfig: TriviaRulesConfig = TriviaRulesConfig()
    private var lastGolYaPoochRulesConfig: GolYaPoochRulesConfig = GolYaPoochRulesConfig()
    private var lastDabernaRulesConfig: DabernaRulesConfig = DabernaRulesConfig()
    private var lastKahrobaRulesConfig: KahrobaRulesConfig = KahrobaRulesConfig()
    private var lastNarratorName: String = "راوی"
    private var lastNarratorConfig: MafiaNarratorConfig = MafiaNarratorConfig()

    fun startMatch(
        gameId: String,
        playerNames: List<String>,
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames)
        require(cleanNames.size >= 2) { "Pass-and-Play requires at least 2 players" }

        activeGameId = gameId
        currentSeed = seed
        roomId = RoomId("pnp-${gameId.replace('_', '-')}")
        logicalClockMs = 10_000L
        commandSeq = 1L

        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }

        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        val rng = SeededSecurityRandom(seed)

        when (gameId) {
            MenschConstants.GAME_ID -> {
                menschSm = MenschStateMachine(
                    config = MenschConfig(turnTimerSeconds = 0),
                    initialParticipants = snapshotsList,
                    matchSeed = matchSeed
                )
            }
            DotsAndBoxesConstants.GAME_ID -> {
                dotsSm = DotsAndBoxesStateMachine(
                    config = DotsAndBoxesConfig(turnTimeLimitMs = null),
                    initialParticipants = snapshotsList,
                    matchSeed = matchSeed
                )
            }
            MafiaConstants.GAME_ID -> {
                val (keyPairs, pubKeys) = generateEphemeralPassAndPlayKeys(ids)
                val sm = MafiaStateMachine(
                    config = defaultMafiaPassAndPlayConfig(),
                    initialParticipants = snapshotsList,
                    matchSeed = matchSeed
                )
                val dealer = PassAndPlayMafiaDealer(
                    roomId = roomId,
                    dealerPlayerId = ids.first(),
                    keyPairsByPlayer = keyPairs,
                    publicKeysByPlayer = pubKeys,
                    random = rng
                )
                mafiaSm = sm
                mafiaDealer = dealer
                dealer.createInitialDealCommand(sm.state, nextLogicalMs())
                    .onSuccess { cmd -> applyMafia(cmd) }
                    .onFailure { lastErrorFa = "خطا در توزیع نقش‌های مافیا: ${it.message}" }
            }
            SpyConstants.GAME_ID -> {
                val (keyPairs, pubKeys) = generateEphemeralPassAndPlayKeys(ids)
                val sm = SpyStateMachine(
                    config = defaultSpyPassAndPlayConfig(),
                    initialParticipants = snapshotsList,
                    matchSeed = matchSeed
                )
                val dealer = PassAndPlaySpyDealer(
                    roomId = roomId,
                    dealerPlayerId = ids.first(),
                    keyPairsByPlayer = keyPairs,
                    publicKeysByPlayer = pubKeys,
                    random = rng
                )
                spySm = sm
                spyDealer = dealer
                runSpyDealerSteps()
            }
            KhafashiConstants.GAME_ID -> {
                khafashiSm = KhafashiStateMachine(
                    config = KhafashiConfig(turnTimerSeconds = 0),
                    initialParticipants = snapshotsList,
                    matchSeed = matchSeed
                )
            }
            YogiConstants.GAME_ID -> {
                yogiSm = YogiStateMachine(
                    config = YogiConfig(poseAdoptTimerSeconds = 0),
                    initialParticipants = snapshotsList,
                    matchSeed = matchSeed
                )
            }
            CodenamesConstants.GAME_ID -> {
                val (keyPairs, pubKeys) = generateEphemeralPassAndPlayKeys(ids)
                codenamesRunner = PassAndPlayCodenamesRunner(
                    roomId = roomId,
                    orderedPlayerIds = ids,
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    keyPairsByPlayer = keyPairs,
                    publicKeysByPlayer = pubKeys,
                    random = rng,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    nextLogicalMs = ::nextLogicalMs,
                    onOutcome = ::applyOutcome,
                    onErrorFa = { lastErrorFa = it }
                )
            }
            UnoConstants.GAME_ID -> {
                val (keyPairs, pubKeys) = generateEphemeralPassAndPlayKeys(ids)
                unoRunner = PassAndPlayUnoRunner(
                    roomId = roomId,
                    orderedPlayerIds = ids,
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    keyPairsByPlayer = keyPairs,
                    publicKeysByPlayer = pubKeys,
                    random = rng,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    nextLogicalMs = ::nextLogicalMs,
                    onOutcome = ::applyOutcome,
                    onErrorFa = { lastErrorFa = it }
                )
            }
            HaftKhabisConstants.GAME_ID -> {
                val (keyPairs, pubKeys) = generateEphemeralPassAndPlayKeys(ids)
                haftKhabisRunner = PassAndPlayHaftKhabisRunner(
                    roomId = roomId,
                    orderedPlayerIds = ids,
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    keyPairsByPlayer = keyPairs,
                    publicKeysByPlayer = pubKeys,
                    random = rng,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    nextLogicalMs = ::nextLogicalMs,
                    onOutcome = ::applyOutcome,
                    onErrorFa = { lastErrorFa = it }
                )
            }
            ChaharBargConstants.GAME_ID -> {
                require(cleanNames.size == 2 || cleanNames.size == 4) {
                    "چهاربرگ تک‌گوشی فقط برای ۲ یا ۴ بازیکن مجاز است."
                }
                val (keyPairs, pubKeys) = generateEphemeralPassAndPlayKeys(ids)
                chaharBargRunner = PassAndPlayChaharBargRunner(
                    roomId = roomId,
                    orderedPlayerIds = ids,
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    keyPairsByPlayer = keyPairs,
                    publicKeysByPlayer = pubKeys,
                    random = rng,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    nextLogicalMs = ::nextLogicalMs,
                    onOutcome = ::applyOutcome,
                    onErrorFa = { lastErrorFa = it }
                )
            }
            PantomimeConstants.GAME_ID -> {
                require(cleanNames.size in PantomimeConstants.MIN_PLAYERS..PantomimeConstants.MAX_PLAYERS) {
                    "بازی «پانتومیم» برای ۴ تا ۱۲ بازیکن مجاز است."
                }
                pantomimeRunner = PassAndPlayPantomimeRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    nextLogicalMs = ::nextLogicalMs,
                    onOutcome = ::applyOutcome,
                    onErrorFa = { lastErrorFa = it }
                )
            }
            SnakesAndLaddersConstants.GAME_ID -> {
                require(cleanNames.size in SnakesAndLaddersConstants.MIN_PLAYERS..SnakesAndLaddersConstants.MAX_PLAYERS) {
                    "بازی «مار و پله» برای ۲ تا ۴ بازیکن مجاز است."
                }
                val rulesConfig = lastSnakesRulesConfig
                snakesAndLaddersRunner = PassAndPlaySnakesAndLaddersRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = rulesConfig,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    onOutcome = ::applyOutcome
                )
            }
            SherYadetNareConstants.GAME_ID -> {
                require(cleanNames.size in SherYadetNareConstants.MIN_PLAYERS..SherYadetNareConstants.MAX_PLAYERS) {
                    "بازی «شعر یادت نره» برای ۲ تا ۱۰ بازیکن مجاز است."
                }
                sherYadetNareRunner = PassAndPlaySherYadetNareRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastSherRulesConfig,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    onOutcome = ::applyOutcome
                )
            }
            TajerShahrConstants.GAME_ID -> {
                require(cleanNames.size in TajerShahrConstants.MIN_PLAYERS..TajerShahrConstants.MAX_PLAYERS) {
                    "بازی «مونوپولی» برای ۲ تا ۶ بازیکن مجاز است."
                }
                tajerShahrRunner = PassAndPlayTajerShahrRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastTajerRulesConfig,
                    nextContext = ::nextContext,
                    nextActionId = ::nextActionId,
                    onOutcome = ::applyOutcome
                )
            }
            ChessConstants.GAME_ID -> {
                require(cleanNames.size == ChessConstants.MIN_PLAYERS) {
                    "بازی «شطرنج» دقیقاً برای ۲ بازیکن مجاز است."
                }
                chessRunner = PassAndPlayChessRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastChessRulesConfig,
                    onOutcome = ::applyOutcome
                )
            }
            BattleshipConstants.GAME_ID -> {
                require(cleanNames.size == BattleshipConstants.MIN_PLAYERS) {
                    "بازی «نبرد دریایی» دقیقاً برای ۲ بازیکن مجاز است."
                }
                battleshipRunner = PassAndPlayBattleshipRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastBattleshipRulesConfig,
                    onOutcome = ::applyOutcome
                )
            }
            FootballConstants.GAME_ID -> {
                require(cleanNames.size == FootballConstants.MIN_PLAYERS) {
                    "بازی «فوتبال انگشتی» دقیقاً برای ۲ بازیکن مجاز است."
                }
                footballRunner = PassAndPlayFootballRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastFootballRulesConfig,
                    onOutcome = ::applyOutcome
                )
            }
            BluffConstants.GAME_ID -> {
                require(cleanNames.size in BluffConstants.MIN_PLAYERS..BluffConstants.MAX_PLAYERS) {
                    "بازی «بلوف» برای ۲ تا ۶ بازیکن مجاز است."
                }
                bluffRunner = PassAndPlayBluffRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastBluffRulesConfig,
                    onOutcome = ::applyOutcome
                )
            }
            TriviaConstants.GAME_ID -> {
                require(cleanNames.size in 2..TriviaConstants.MAX_PLAYERS) {
                    "مسابقه «اطلاعات عمومی» برای ۲ تا ۶ بازیکن مجاز است."
                }
                triviaRunner = PassAndPlayTriviaRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastTriviaRulesConfig.copy(playMode = TriviaPlayMode.HOTSEAT_TURN_BASED),
                    onOutcome = ::applyOutcome
                )
            }
            GolYaPoochConstants.GAME_ID -> {
                require(cleanNames.size in listOf(2, 4, 6)) {
                    "بازی «گل یا پوچ» برای ۲، ۴ یا ۶ بازیکن مجاز است."
                }
                golYaPoochRunner = PassAndPlayGolYaPoochRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = lastGolYaPoochRulesConfig,
                    onOutcome = ::applyOutcome
                )
            }
            DabernaConstants.GAME_ID -> {
                val cfg = lastDabernaRulesConfig
                dabernaRunner = PassAndPlayDabernaRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = cfg,
                    onOutcome = ::applyOutcome
                )
            }
            KahrobaConstants.GAME_ID -> {
                val cfg = lastKahrobaRulesConfig
                kahrobaRunner = PassAndPlayKahrobaRunner(
                    participantsList = snapshotsList,
                    matchSeed = matchSeed,
                    orderedPlayerIds = ids,
                    rulesConfig = cfg,
                    onOutcome = ::applyOutcome
                )
            }
            else -> throw IllegalArgumentException("Unsupported Pass-and-Play gameId: $gameId")
        }

        publishSnapshot()
    }

    /**
     * شروع بازی تک‌نفره «مار و پله» با ۱ تا ۳ ربات هوشمند بدون نیاز به تغییر `LiveSessionRuntimeController`.
     */
    fun startSoloSnakesAndLaddersMatch(
        botCount: Int,
        rulesConfig: SnakesAndLaddersRulesConfig = SnakesAndLaddersRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        val safeBotCount = botCount.coerceIn(1, SnakesAndLaddersConstants.MAX_PLAYERS - 1)
        clearState()
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(safeBotCount)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap<PlayerId, String> {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

        activeGameId = SnakesAndLaddersConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-snakes-and-ladders")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastSnakesRulesConfig = rulesConfig

        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        snakesAndLaddersRunner = PassAndPlaySnakesAndLaddersRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            nextContext = ::nextContext,
            nextActionId = ::nextActionId,
            onOutcome = ::applyOutcome
        )

        publishSnapshot()
    }

    /**
     * شروع بازی «شعر یادت نره» با انتخاب حالت (۴گزینه‌ای یا خواندن شفاهی) و تعداد دور روی یک گوشی.
     */
    fun startSherYadetNareMatch(
        playerNames: List<String>,
        rulesConfig: SherYadetNareRulesConfig = SherYadetNareRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames)
        require(cleanNames.size in SherYadetNareConstants.MIN_PLAYERS..SherYadetNareConstants.MAX_PLAYERS) {
            "بازی «شعر یادت نره» برای ۲ تا ۱۰ بازیکن مجاز است."
        }
        activeGameId = SherYadetNareConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-sher-yadet-nare")
        logicalClockMs = 10_000L
        commandSeq = 1L

        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastSherRulesConfig = rulesConfig

        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        sherYadetNareRunner = PassAndPlaySherYadetNareRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            nextContext = ::nextContext,
            nextActionId = ::nextActionId,
            onOutcome = ::applyOutcome
        )

        publishSnapshot()
    }

    /**
     * شروع بازی تک‌نفره «شعر یادت نره» با ۱ تا ۳ ربات هوشمند بدون نیاز به تغییر `LiveSessionRuntimeController`.
     */
    fun startSoloSherYadetNareMatch(
        botCount: Int,
        rulesConfig: SherYadetNareRulesConfig = SherYadetNareRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        val safeBotCount = botCount.coerceIn(1, 3)
        clearState()
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(safeBotCount)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap<PlayerId, String> {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

        activeGameId = SherYadetNareConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-sher-yadet-nare")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastSherRulesConfig = rulesConfig

        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        sherYadetNareRunner = PassAndPlaySherYadetNareRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            nextContext = ::nextContext,
            nextActionId = ::nextActionId,
            onOutcome = ::applyOutcome
        )

        publishSnapshot()
    }

    fun startTajerShahrMatch(
        playerNames: List<String>,
        rulesConfig: TajerRulesConfig = TajerRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames)
        require(cleanNames.size in TajerShahrConstants.MIN_PLAYERS..TajerShahrConstants.MAX_PLAYERS) {
            "بازی «مونوپولی» برای ۲ تا ۶ بازیکن مجاز است."
        }
        activeGameId = TajerShahrConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-tajer-shahr")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastTajerRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        tajerShahrRunner = PassAndPlayTajerShahrRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            nextContext = ::nextContext,
            nextActionId = ::nextActionId,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloTajerShahrMatch(
        botCount: Int,
        rulesConfig: TajerRulesConfig = TajerRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        val safeBotCount = botCount.coerceIn(1, 3)
        clearState()
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(safeBotCount)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap<PlayerId, String> {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = TajerShahrConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-tajer-shahr")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastTajerRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        tajerShahrRunner = PassAndPlayTajerShahrRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            nextContext = ::nextContext,
            nextActionId = ::nextActionId,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startChessMatch(
        playerNames: List<String>,
        rulesConfig: ChessRulesConfig = ChessRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames).take(2)
        require(cleanNames.size == ChessConstants.MIN_PLAYERS) {
            "بازی «شطرنج» دقیقاً برای ۲ بازیکن مجاز است."
        }
        activeGameId = ChessConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-chess")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastChessRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        chessRunner = PassAndPlayChessRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloChessMatch(
        rulesConfig: ChessRulesConfig = ChessRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bot = BotPlayerCatalog.catalog.first()
        val ids = listOf(humanId, bot.playerId)
        val namesMap = mapOf(
            humanId to cleanHumanName,
            bot.playerId to bot.displayNameFa
        )
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = ChessConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-chess")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = setOf(bot.playerId)
        activeBotDifficulty = botDifficulty
        lastChessRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        chessRunner = PassAndPlayChessRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startBattleshipMatch(
        playerNames: List<String>,
        rulesConfig: BattleshipRulesConfig = BattleshipRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames).take(2)
        require(cleanNames.size == BattleshipConstants.MIN_PLAYERS) {
            "بازی «نبرد دریایی» دقیقاً برای ۲ بازیکن مجاز است."
        }
        activeGameId = BattleshipConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-battleship")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastBattleshipRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        battleshipRunner = PassAndPlayBattleshipRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloBattleshipMatch(
        rulesConfig: BattleshipRulesConfig = BattleshipRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bot = BotPlayerCatalog.catalog.first()
        val ids = listOf(humanId, bot.playerId)
        val namesMap = mapOf(
            humanId to cleanHumanName,
            bot.playerId to bot.displayNameFa
        )
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = BattleshipConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-battleship")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = setOf(bot.playerId)
        activeBotDifficulty = botDifficulty
        lastBattleshipRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        battleshipRunner = PassAndPlayBattleshipRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startFootballMatch(
        playerNames: List<String>,
        rulesConfig: FootballRulesConfig = FootballRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames).take(2)
        require(cleanNames.size == FootballConstants.MIN_PLAYERS) {
            "بازی «فوتبال انگشتی» دقیقاً برای ۲ بازیکن مجاز است."
        }
        activeGameId = FootballConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-football")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastFootballRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        footballRunner = PassAndPlayFootballRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloFootballMatch(
        rulesConfig: FootballRulesConfig = FootballRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bot = BotPlayerCatalog.catalog.first()
        val ids = listOf(humanId, bot.playerId)
        val namesMap = mapOf(
            humanId to cleanHumanName,
            bot.playerId to bot.displayNameFa
        )
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = FootballConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-football")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = setOf(bot.playerId)
        activeBotDifficulty = botDifficulty
        lastFootballRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        footballRunner = PassAndPlayFootballRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startBluffMatch(
        playerNames: List<String>,
        rulesConfig: BluffRulesConfig = BluffRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames).take(BluffConstants.MAX_PLAYERS)
        require(cleanNames.size in BluffConstants.MIN_PLAYERS..BluffConstants.MAX_PLAYERS) {
            "بازی «بلوف» برای ۲ تا ۶ بازیکن مجاز است."
        }
        activeGameId = BluffConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-bluff")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastBluffRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        bluffRunner = PassAndPlayBluffRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startGolYaPoochMatch(
        playerNames: List<String>,
        rulesConfig: GolYaPoochRulesConfig = GolYaPoochRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames).take(GolYaPoochConstants.MAX_PLAYERS)
        require(cleanNames.size in listOf(2, 4, 6)) {
            "بازی «گل یا پوچ» برای ۲، ۴ یا ۶ بازیکن مجاز است."
        }
        activeGameId = GolYaPoochConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-gol-ya-pooch")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastGolYaPoochRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        golYaPoochRunner = PassAndPlayGolYaPoochRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloGolYaPoochMatch(
        rulesConfig: GolYaPoochRulesConfig = GolYaPoochRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val totalPlayers = if (rulesConfig.variant.isTeamMode) (rulesConfig.sanitizedTeamSize * 2) else 2
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(totalPlayers - 1)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = GolYaPoochConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-gol-ya-pooch")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastGolYaPoochRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        golYaPoochRunner = PassAndPlayGolYaPoochRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startDabernaMatch(
        playerNames: List<String>,
        rulesConfig: DabernaRulesConfig = DabernaRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val rawNames = sanitizePassAndPlayPlayerNames(playerNames).take(4)
        val cleanNames = if (rulesConfig.partyCallerMode) {
            listOf(rawNames.firstOrNull() ?: "میزبان")
        } else {
            rawNames.ifEmpty { listOf("بازیکن ۱", "بازیکن ۲") }
        }
        activeGameId = DabernaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId(if (rulesConfig.partyCallerMode) "party-caller-daberna" else "pnp-daberna")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastDabernaRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        dabernaRunner = PassAndPlayDabernaRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloDabernaMatch(
        botCount: Int = 3,
        rulesConfig: DabernaRulesConfig = DabernaRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val safeBots = botCount.coerceIn(2, 5)
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(safeBots)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = DabernaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-daberna")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastDabernaRulesConfig = rulesConfig.copy(partyCallerMode = false)
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        dabernaRunner = PassAndPlayDabernaRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = lastDabernaRulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startKahrobaMatch(
        playerNames: List<String>,
        rulesConfig: KahrobaRulesConfig = KahrobaRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val rawNames = sanitizePassAndPlayPlayerNames(playerNames).take(4)
        val cleanNames = if (rawNames.size >= 2) rawNames else listOf("بازیکن ۱", "بازیکن ۲")
        activeGameId = KahrobaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-kahroba")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastKahrobaRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        kahrobaRunner = PassAndPlayKahrobaRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloKahrobaMatch(
        botCount: Int = 3,
        rulesConfig: KahrobaRulesConfig = KahrobaRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val safeBots = botCount.coerceIn(1, 3)
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(safeBots)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = KahrobaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-kahroba")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastKahrobaRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        kahrobaRunner = PassAndPlayKahrobaRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloBluffMatch(
        botCount: Int = 3,
        rulesConfig: BluffRulesConfig = BluffRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val clampedBots = botCount.coerceIn(1, BluffConstants.MAX_PLAYERS - 1)
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(clampedBots)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = BluffConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-bluff")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        lastBluffRulesConfig = rulesConfig
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        bluffRunner = PassAndPlayBluffRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = rulesConfig,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startTriviaMatch(
        playerNames: List<String>,
        rulesConfig: TriviaRulesConfig = TriviaRulesConfig(playMode = TriviaPlayMode.HOTSEAT_TURN_BASED),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames).take(TriviaConstants.MAX_PLAYERS)
        require(cleanNames.size in 2..TriviaConstants.MAX_PLAYERS) {
            "مسابقه «اطلاعات عمومی» برای ۲ تا ۶ بازیکن مجاز است."
        }
        activeGameId = TriviaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-trivia")
        logicalClockMs = 10_000L
        commandSeq = 1L
        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        val effectiveCfg = rulesConfig.copy(playMode = TriviaPlayMode.HOTSEAT_TURN_BASED)
        lastTriviaRulesConfig = effectiveCfg
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        triviaRunner = PassAndPlayTriviaRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = effectiveCfg,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    fun startSoloTriviaMatch(
        botCount: Int = 2,
        rulesConfig: TriviaRulesConfig = TriviaRulesConfig(playMode = TriviaPlayMode.SIMULTANEOUS),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val clampedBots = botCount.coerceIn(1, 3)
        val cleanHumanName = humanDisplayName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "شما" }
            .take(24)
        val humanId = PlayerId("pnp_human")
        val bots = BotPlayerCatalog.catalog.take(clampedBots)
        val ids = listOf(humanId) + bots.map { it.playerId }
        val namesMap = buildMap {
            put(humanId, cleanHumanName)
            bots.forEach { put(it.playerId, it.displayNameFa) }
        }
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = namesMap[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        activeGameId = TriviaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("solo-trivia")
        logicalClockMs = 10_000L
        commandSeq = 1L
        orderedPlayerIds = ids
        playerNamesById = namesMap
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        isSoloAiMode = true
        activeBotPlayerIds = bots.map { it.playerId }.toSet()
        activeBotDifficulty = botDifficulty
        val effectiveCfg = rulesConfig.copy(playMode = TriviaPlayMode.SIMULTANEOUS)
        lastTriviaRulesConfig = effectiveCfg
        val matchSeed = ByteBuffer.allocate(8).putLong(seed).array()
        triviaRunner = PassAndPlayTriviaRunner(
            participantsList = snapshotsList,
            matchSeed = matchSeed,
            orderedPlayerIds = ids,
            rulesConfig = effectiveCfg,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = botDifficulty,
            onOutcome = ::applyOutcome
        )
        publishSnapshot()
    }

    /**
     * شروع بازی «مافیا با راوی (دستیار گاد)» روی یک گوشی بدون نیاز به HPKE یا تغییر حالت پیش‌فرض بدون راوی.
     */
    fun startMafiaNarratorMatch(
        playerNames: List<String>,
        narratorName: String = "راوی",
        config: MafiaNarratorConfig = MafiaNarratorConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        clearState()
        val cleanNames = sanitizePassAndPlayPlayerNames(playerNames)
        require(cleanNames.size >= 5) { "حالت با راوی مافیا حداقل به ۵ بازیکن نیاز دارد." }
        val cleanNarratorName = narratorName.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "راوی" }
            .take(24)

        activeGameId = MafiaConstants.GAME_ID
        currentSeed = seed
        roomId = RoomId("pnp-mafia-narrator")
        logicalClockMs = 10_000L
        commandSeq = 1L

        val ids = cleanNames.indices.map { PlayerId("pnp_$it") }
        orderedPlayerIds = ids
        playerNamesById = ids.zip(cleanNames).toMap()
        val snapshotsList = ids.mapIndexed { idx, pid ->
            GameParticipantSnapshot(
                playerId = pid,
                displayName = cleanNames[idx],
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }
        participantSnapshots = snapshotsList.associateBy { it.playerId }
        lastNarratorName = cleanNarratorName
        lastNarratorConfig = config

        mafiaNarratorRunner = PassAndPlayMafiaNarratorRunner(
            orderedPlayerIds = ids,
            playerNames = cleanNames,
            narratorName = cleanNarratorName,
            config = config,
            seed = seed,
            onErrorFa = { lastErrorFa = it }
        )

        publishSnapshot()
    }

    fun rematch() {
        val gameId = activeGameId ?: return
        val nextSeed = currentSeed + 0x9E3779B97F4A7C15UL.toLong()
        if (isSoloAiMode && gameId == SnakesAndLaddersConstants.GAME_ID) {
            val botCount = activeBotPlayerIds.size.coerceIn(1, SnakesAndLaddersConstants.MAX_PLAYERS - 1)
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloSnakesAndLaddersMatch(
                botCount = botCount,
                rulesConfig = lastSnakesRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == SherYadetNareConstants.GAME_ID) {
            val botCount = activeBotPlayerIds.size.coerceIn(1, 3)
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloSherYadetNareMatch(
                botCount = botCount,
                rulesConfig = lastSherRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == SherYadetNareConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startSherYadetNareMatch(
                playerNames = names,
                rulesConfig = lastSherRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == TajerShahrConstants.GAME_ID) {
            val botCount = activeBotPlayerIds.size.coerceIn(1, 3)
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloTajerShahrMatch(
                botCount = botCount,
                rulesConfig = lastTajerRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == TajerShahrConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startTajerShahrMatch(
                playerNames = names,
                rulesConfig = lastTajerRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == ChessConstants.GAME_ID) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloChessMatch(
                rulesConfig = lastChessRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == ChessConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startChessMatch(
                playerNames = names,
                rulesConfig = lastChessRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == BattleshipConstants.GAME_ID) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloBattleshipMatch(
                rulesConfig = lastBattleshipRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == BattleshipConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startBattleshipMatch(
                playerNames = names,
                rulesConfig = lastBattleshipRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == GolYaPoochConstants.GAME_ID) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloGolYaPoochMatch(
                rulesConfig = lastGolYaPoochRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == GolYaPoochConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startGolYaPoochMatch(
                playerNames = names,
                rulesConfig = lastGolYaPoochRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == DabernaConstants.GAME_ID) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloDabernaMatch(
                botCount = activeBotPlayerIds.size.coerceIn(2, 5),
                rulesConfig = lastDabernaRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == DabernaConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startDabernaMatch(
                playerNames = names,
                rulesConfig = lastDabernaRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == KahrobaConstants.GAME_ID) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloKahrobaMatch(
                botCount = activeBotPlayerIds.size.coerceIn(1, 3),
                rulesConfig = lastKahrobaRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == KahrobaConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startKahrobaMatch(
                playerNames = names,
                rulesConfig = lastKahrobaRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (isSoloAiMode && gameId == FootballConstants.GAME_ID) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloFootballMatch(
                rulesConfig = lastFootballRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == FootballConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startFootballMatch(
                playerNames = names,
                rulesConfig = lastFootballRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (gameId == BluffConstants.GAME_ID && isSoloAiMode) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloBluffMatch(
                botCount = activeBotPlayerIds.size.coerceIn(1, BluffConstants.MAX_PLAYERS - 1),
                rulesConfig = lastBluffRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == BluffConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startBluffMatch(
                playerNames = names,
                rulesConfig = lastBluffRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (gameId == TriviaConstants.GAME_ID && isSoloAiMode) {
            val humanName = orderedPlayerIds.firstOrNull()?.let { playerNamesById[it] } ?: "شما"
            startSoloTriviaMatch(
                botCount = activeBotPlayerIds.size.coerceIn(1, 3),
                rulesConfig = lastTriviaRulesConfig,
                botDifficulty = activeBotDifficulty ?: BotDifficulty.MEDIUM,
                humanDisplayName = humanName,
                seed = nextSeed
            )
            return
        }
        if (gameId == TriviaConstants.GAME_ID) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startTriviaMatch(
                playerNames = names,
                rulesConfig = lastTriviaRulesConfig,
                seed = nextSeed
            )
            return
        }
        if (gameId == MafiaConstants.GAME_ID && mafiaNarratorRunner != null) {
            val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
            startMafiaNarratorMatch(
                playerNames = names,
                narratorName = lastNarratorName,
                config = lastNarratorConfig,
                seed = nextSeed
            )
            return
        }
        val names = orderedPlayerIds.map { playerNamesById[it] ?: it.value }
        startMatch(gameId = gameId, playerNames = names, seed = nextSeed)
    }

    fun exitSession() {
        clearState()
        _uiState.value = null
    }

    fun clearSession() {
        exitSession()
    }

    fun tickLogicalClock(deltaMs: Long) {
        if (deltaMs <= 0L) return
        val gameId = activeGameId ?: return
        val initialRouting = computeRouting()
        if (initialRouting.isMatchFinished || initialRouting.pendingPrivacyPlayerId != null) return

        logicalClockMs += deltaMs

        val narrator = if (gameId == MafiaConstants.GAME_ID) mafiaNarratorRunner else null
        if (narrator != null) {
            if (narrator.tickTimer(deltaMs)) {
                publishSnapshot()
            }
            return
        }

        // Process at most MAX_TIMEOUT_STEPS transitions per tick to prevent runaway loops,
        // and stop immediately if a transition locks the screen behind a privacy handoff curtain.
        repeat(MAX_TIMEOUT_STEPS) {
            val routing = computeRouting()
            if (routing.isMatchFinished || routing.pendingPrivacyPlayerId != null) return@repeat
            val transitioned = when (gameId) {
                MafiaConstants.GAME_ID -> expireMafiaTimersIfDue()
                SpyConstants.GAME_ID -> expireSpyTimersIfDue()
                PantomimeConstants.GAME_ID -> pantomimeRunner?.expireTimerIfDue(logicalClockMs) ?: false
                SherYadetNareConstants.GAME_ID -> sherYadetNareRunner?.expireTimerIfDue(logicalClockMs) ?: false
                ChessConstants.GAME_ID -> {
                    val changed = chessRunner?.tickClock(deltaMs) ?: false
                    if (changed) {
                        publishSnapshot()
                        return
                    }
                    false
                }
                FootballConstants.GAME_ID -> {
                    val changed = footballRunner?.tickClock(deltaMs) ?: false
                    if (changed) {
                        publishSnapshot()
                        return
                    }
                    false
                }
                else -> false
            }
            if (!transitioned) return@repeat
        }

        publishSnapshot()
    }

    fun clearError() {
        lastErrorFa = null
        publishSnapshot()
    }

    fun confirmPrivacyHandoff() {
        val pendingContext = computeRouting().secretContextKey ?: return
        unlockedSecretContextKey = pendingContext
        lastErrorFa = null
        publishSnapshot()
    }

    // ---- Mafia Narrator (God-Mode) Actions ----

    fun confirmNarratorCurrentPlayerSawRole() {
        val runner = mafiaNarratorRunner ?: return
        runner.confirmCurrentPlayerSawRole()
        publishSnapshot()
    }

    fun recordNarratorMafiaTarget(targetPlayerId: String?) {
        val runner = mafiaNarratorRunner ?: return
        runner.recordMafiaTarget(targetPlayerId)
        publishSnapshot()
    }

    fun recordNarratorDoctorSave(targetPlayerId: String?) {
        val runner = mafiaNarratorRunner ?: return
        runner.recordDoctorSave(targetPlayerId)
        publishSnapshot()
    }

    fun recordNarratorDetectiveQuery(targetPlayerId: String?) {
        val runner = mafiaNarratorRunner ?: return
        runner.recordDetectiveQuery(targetPlayerId)
        publishSnapshot()
    }

    fun advanceNarratorAfterDetective() {
        val runner = mafiaNarratorRunner ?: return
        runner.advanceAfterDetective()
        publishSnapshot()
    }

    fun recordNarratorSniperAction(targetPlayerId: String?) {
        val runner = mafiaNarratorRunner ?: return
        runner.recordSniperAction(targetPlayerId)
        publishSnapshot()
    }

    fun proceedNarratorFromMorningToDay() {
        val runner = mafiaNarratorRunner ?: return
        runner.proceedFromMorningToDay()
        publishSnapshot()
    }

    fun toggleNarratorDiscussionTimer() {
        val runner = mafiaNarratorRunner ?: return
        runner.toggleDiscussionTimer()
        publishSnapshot()
    }

    fun startNarratorDefenseTimerPreset() {
        val runner = mafiaNarratorRunner ?: return
        runner.startDefenseTimerPreset()
        publishSnapshot()
    }

    fun resetNarratorDiscussionTimer() {
        val runner = mafiaNarratorRunner ?: return
        runner.resetDiscussionTimer()
        publishSnapshot()
    }

    fun startNarratorDayVoting() {
        val runner = mafiaNarratorRunner ?: return
        runner.startDayVoting()
        publishSnapshot()
    }

    fun adjustNarratorDayVote(targetPlayerId: String, delta: Int) {
        val runner = mafiaNarratorRunner ?: return
        runner.adjustDayVote(targetPlayerId, delta)
        publishSnapshot()
    }

    fun resolveNarratorDayElimination(eliminatedPlayerId: String?) {
        val runner = mafiaNarratorRunner ?: return
        runner.resolveDayElimination(eliminatedPlayerId)
        publishSnapshot()
    }

    fun selectActivePlayer(playerId: PlayerId) {
        if (playerId !in orderedPlayerIds) return
        val routing = computeRouting()
        if (!routing.showsQuickPlayerSwitcher) return
        selectedActivePlayerOverride = playerId
        lastErrorFa = null
        publishSnapshot()
    }

    // ---- Mensch ----

    fun rollMenschDice() {
        val sm = menschSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("m-roll"), MenschCommand.RollDice(actor, nextLogicalMs())))
        publishSnapshot()
    }

    fun moveMenschPawn(pawnIndex: Int) {
        val sm = menschSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("m-move"), MenschCommand.MovePawn(actor, pawnIndex, nextLogicalMs())))
        publishSnapshot()
    }

    // ---- Dots & Boxes ----

    fun claimDotsAndBoxesEdge(edge: BoardEdge) {
        val sm = dotsSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("db-edge"), DotsAndBoxesCommand.ClaimEdge(actor, edge, nextLogicalMs())))
        publishSnapshot()
    }

    // ---- Mafia ----

    fun acknowledgeMafiaRoleSeen() {
        val sm = mafiaSm ?: return
        val actor = currentEffectiveActor() ?: return
        applyMafia(MafiaCommand.AcknowledgeRoleSeen(actor, nextLogicalMs()))
        unlockedSecretContextKey = null
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun advanceMafiaDiscussion() {
        val sm = mafiaSm ?: return
        if (sm.state.phase != MafiaPhase.DAY_DISCUSSION) return
        val eligible = orderedPlayerIds.filter { it in sm.state.eligibleAliveActivePlayerIds() }
        for (pid in eligible) {
            if (sm.state.phase != MafiaPhase.DAY_DISCUSSION) break
            if (pid !in sm.state.discussionSkipVotes) {
                applyMafia(MafiaCommand.AdvanceDiscussion(pid, sm.state.dayRound, nextLogicalMs()))
            }
        }
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun castMafiaDayVote(targetPlayerId: PlayerId?) {
        val sm = mafiaSm ?: return
        val actor = currentEffectiveActor() ?: return
        applyMafia(MafiaCommand.CastDayVote(actor, sm.state.dayRound, targetPlayerId, nextLogicalMs()))
        runMafiaDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun finishMafiaDefense() {
        val sm = mafiaSm ?: return
        val actor = sm.state.defenseSpeakerPlayerId ?: currentEffectiveActor() ?: return
        applyMafia(MafiaCommand.FinishDefense(actor, sm.state.dayRound, nextLogicalMs()))
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun castMafiaEliminationVote(approveElimination: Boolean) {
        val sm = mafiaSm ?: return
        val actor = currentEffectiveActor() ?: return
        applyMafia(MafiaCommand.CastEliminationVote(actor, sm.state.dayRound, approveElimination, nextLogicalMs()))
        runMafiaDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun submitMafiaNightAction(actionType: MafiaNightActionType, targetPlayerId: PlayerId?) {
        val sm = mafiaSm ?: return
        val dealer = mafiaDealer ?: return
        val actor = currentEffectiveActor() ?: return
        val payload = MafiaNightActionPayload(
            nightRound = sm.state.dayRound,
            actorPlayerId = actor,
            actionType = actionType,
            targetPlayerId = targetPlayerId
        )
        val sealed = dealer.sealNightAction(sm.state, actor, payload).getOrElse { err ->
            lastErrorFa = "خطا در ثبت اقدام مخفی شب: ${err.message}"
            publishSnapshot()
            return
        }
        applyMafia(MafiaCommand.SubmitSealedNightAction(actor, sm.state.dayRound, sealed, nextLogicalMs()))
        unlockedSecretContextKey = null
        runMafiaDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun advanceMafiaMorningReport() {
        val sm = mafiaSm ?: return
        val round = sm.state.dayRound
        val eligible = sm.state.eligibleAliveActivePlayerIds().toList()
        if (eligible.isEmpty()) return
        val requiredAcks = if (eligible.size <= 2) 1 else (eligible.size / 2) + 1
        for (pid in eligible.take(requiredAcks)) {
            if (sm.state.phase != MafiaPhase.MORNING_REPORT || sm.state.dayRound != round) break
            applyMafia(MafiaCommand.AdvanceAfterMorningReport(pid, round, nextLogicalMs()))
        }
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    // ---- Spy ----

    fun acknowledgeSpyRoleSeen() {
        val sm = spySm ?: return
        val actor = currentEffectiveActor() ?: return
        applySpy(SpyCommand.AcknowledgeRoleSeen(actor, sm.state.currentRoundIndex, nextLogicalMs()))
        unlockedSecretContextKey = null
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun startSpyAccusationVote(accusedPlayerId: PlayerId) {
        val sm = spySm ?: return
        val round = sm.state.currentRound ?: return
        val remaining = round.remainingActivePlayerIds(sm.state.activePlayerIds)
        val preferred = currentEffectiveActor()?.takeIf { it in remaining && it != accusedPlayerId }
        val accuser = preferred ?: orderedPlayerIds.firstOrNull { it in remaining && it != accusedPlayerId } ?: return
        applySpy(SpyCommand.StartAccusationVote(accuser, accusedPlayerId, round.roundIndex, nextLogicalMs()))
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun castSpyVote(suspectPlayerId: PlayerId?) {
        val sm = spySm ?: return
        val round = sm.state.currentRound ?: return
        val vote = round.activeVote ?: return
        val actor = currentEffectiveActor() ?: return
        applySpy(SpyCommand.CastVote(actor, round.roundIndex, vote.voteSeq, suspectPlayerId, nextLogicalMs()))
        runSpyDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun submitSpyLocationGuess(locationId: String) {
        val sm = spySm ?: return
        val round = sm.state.currentRound ?: return
        val actor = round.caughtSpyPlayerId ?: currentEffectiveActor() ?: return
        applySpy(SpyCommand.SubmitSpyLocationGuess(actor, round.roundIndex, locationId, nextLogicalMs()))
        runSpyDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun submitMrWhiteWordGuess(wordFa: String) {
        val sm = spySm ?: return
        val round = sm.state.currentRound ?: return
        val actor = round.caughtSpyPlayerId ?: currentEffectiveActor() ?: return
        applySpy(SpyCommand.SubmitMrWhiteWordGuess(actor, round.roundIndex, wordFa, nextLogicalMs()))
        runSpyDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun sheriffShootSpy(targetPlayerId: PlayerId) {
        val sm = spySm ?: return
        val round = sm.state.currentRound ?: return
        val actor = currentEffectiveActor() ?: return
        applySpy(SpyCommand.SheriffShoot(actor, targetPlayerId, round.roundIndex, nextLogicalMs()))
        runSpyDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    fun advanceSpyAfterRoundReveal() {
        val sm = spySm ?: return
        val actor = currentEffectiveActor() ?: orderedPlayerIds.firstOrNull() ?: return
        applySpy(SpyCommand.AdvanceAfterRoundReveal(actor, sm.state.currentRoundIndex, nextLogicalMs()))
        unlockedSecretContextKey = null
        runSpyDealerSteps()
        selectedActivePlayerOverride = null
        publishSnapshot()
    }

    // ---- Khafashi ----

    fun startKhafashiCountingRound() {
        val sm = khafashiSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("kh-start"), KhafashiCommand.StartCountingRound(actor, nextLogicalMs())))
        publishSnapshot()
    }

    fun completeKhafashiCountStep(expectedStep: Int) {
        val sm = khafashiSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("kh-step"), KhafashiCommand.CompleteCountStep(actor, expectedStep, nextLogicalMs())))
        publishSnapshot()
    }

    fun reportKhafashiMistake(accusedPlayerId: PlayerId?) {
        val sm = khafashiSm ?: return
        val reporter = currentEffectiveActor() ?: orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(
            sm.applyCommand(
                nextContext(),
                nextActionId("kh-report"),
                KhafashiCommand.ReportMistake(
                    reporterPlayerId = reporter,
                    accusedPlayerId = accusedPlayerId,
                    stepIndex = sm.state.currentStep,
                    reason = KhafashiMistakeReason.PLAYER_ERROR,
                    nowLogicalMs = nextLogicalMs()
                )
            )
        )
        publishSnapshot()
    }

    fun confirmKhafashiMistake() {
        val sm = khafashiSm ?: return
        val actor = orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("kh-confirm"), KhafashiCommand.ConfirmMistake(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun dismissKhafashiMistake() {
        val sm = khafashiSm ?: return
        val actor = orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("kh-dismiss"), KhafashiCommand.DismissMistake(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun acknowledgeKhafashiNewRule() {
        val sm = khafashiSm ?: return
        val actor = orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("kh-ack"), KhafashiCommand.AcknowledgeNewRule(actor, sm.state.completedRunsCount, nextLogicalMs())))
        publishSnapshot()
    }

    // ---- Yogi ----

    fun drawYogiCard() {
        val sm = yogiSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-draw"), YogiCommand.DrawConstraintCard(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun confirmYogiPoseAdopted() {
        val sm = yogiSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-adopt"), YogiCommand.ConfirmPoseAdopted(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun forfeitYogiPose() {
        val sm = yogiSm ?: return
        val actor = sm.state.currentTurnPlayerId ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-forfeit"), YogiCommand.ForfeitPose(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun reportYogiViolation(targetPlayerId: PlayerId) {
        val sm = yogiSm ?: return
        val reporter = orderedPlayerIds.firstOrNull { it != targetPlayerId } ?: targetPlayerId
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-report"), YogiCommand.ReportViolation(reporter, targetPlayerId, nextLogicalMs())))
        publishSnapshot()
    }

    fun confirmYogiViolation() {
        val sm = yogiSm ?: return
        val actor = orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-confirm"), YogiCommand.ConfirmViolation(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun dismissYogiViolation() {
        val sm = yogiSm ?: return
        val actor = orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-dismiss"), YogiCommand.DismissViolation(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    fun declareYogiSharedVictory() {
        val sm = yogiSm ?: return
        val actor = orderedPlayerIds.firstOrNull() ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("yg-tie"), YogiCommand.DeclareSharedTieVictory(actor, sm.state.turnSequenceNumber, nextLogicalMs())))
        publishSnapshot()
    }

    // ---- Codenames ----

    fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole) {
        codenamesRunner?.assignRole(targetPlayerId, role) ?: return
        publishSnapshot()
    }

    fun autoAssignCodenamesTeams() {
        codenamesRunner?.autoAssignTeams() ?: return
        publishSnapshot()
    }

    fun lockCodenamesTeamsAndDeal() {
        codenamesRunner?.lockTeamsAndDeal() ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    fun submitCodenamesClue(clueWordFa: String, count: Int) {
        val runner = codenamesRunner ?: return
        val submitted = runner.submitClue(clueWordFa, count, unlockedSecretContextKey)
        if (submitted) {
            unlockedSecretContextKey = null
        }
        publishSnapshot()
    }

    fun toggleCodenamesSuggestion(cardIndex: Int) {
        codenamesRunner?.toggleSuggestion(cardIndex) ?: return
        publishSnapshot()
    }

    fun confirmCodenamesGuess(cardIndex: Int) {
        codenamesRunner?.confirmGuess(cardIndex) ?: return
        publishSnapshot()
    }

    fun endCodenamesGuessTurn() {
        codenamesRunner?.endGuessTurn() ?: return
        publishSnapshot()
    }

    // ---- Uno ----

    fun chooseUnoOpeningWildColor(chosenColor: UnoCardColor) {
        unoRunner?.chooseOpeningWildColor(chosenColor) ?: return
        publishSnapshot()
    }

    fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor) {
        unoRunner?.chooseColorRouletteColor(chosenColor) ?: return
        publishSnapshot()
    }

    fun playUnoCard(slotRef: DeckSlotRef, chosenWildColor: UnoCardColor? = null, swapTargetPlayerId: PlayerId? = null) {
        unoRunner?.playCard(slotRef, chosenWildColor, swapTargetPlayerId) ?: return
        publishSnapshot()
    }

    fun playUnoDrawnCard(chosenWildColor: UnoCardColor? = null, swapTargetPlayerId: PlayerId? = null) {
        unoRunner?.playDrawnCard(chosenWildColor, swapTargetPlayerId) ?: return
        publishSnapshot()
    }

    fun playUnoDiscardAll(slotRef: DeckSlotRef) {
        unoRunner?.playDiscardAll(slotRef) ?: return
        publishSnapshot()
    }

    fun drawUnoCard() {
        unoRunner?.drawCard() ?: return
        publishSnapshot()
    }

    fun passUnoAfterDraw() {
        unoRunner?.passAfterDraw() ?: return
        publishSnapshot()
    }

    fun acceptUnoPenalty() {
        unoRunner?.acceptPenalty() ?: return
        publishSnapshot()
    }

    fun callUno() {
        unoRunner?.callUno() ?: return
        publishSnapshot()
    }

    fun catchUnoForgot(targetPlayerId: PlayerId) {
        unoRunner?.catchForgotUno(targetPlayerId) ?: return
        publishSnapshot()
    }

    fun challengeUnoWildDrawFour() {
        unoRunner?.challengeWildDrawFour() ?: return
        publishSnapshot()
    }

    fun declineUnoWildDrawFourChallenge() {
        unoRunner?.declineWildDrawFourChallenge() ?: return
        publishSnapshot()
    }

    fun advanceUnoNextRound() {
        unoRunner?.advanceNextRound() ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    // ---- Haft Khabis ----

    fun chooseHaftKhabisOpeningSuit(suit: PlayingSuit) {
        haftKhabisRunner?.chooseOpeningSuit(suit) ?: return
        publishSnapshot()
    }

    fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ) {
        haftKhabisRunner?.playCard(slotRef, chosenWildSuit, penaltyTargetPlayerId) ?: return
        publishSnapshot()
    }

    fun playHaftKhabisDrawnCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ) {
        haftKhabisRunner?.playDrawnCard(chosenWildSuit, penaltyTargetPlayerId) ?: return
        publishSnapshot()
    }

    fun drawHaftKhabisCard() {
        haftKhabisRunner?.drawCard() ?: return
        publishSnapshot()
    }

    fun passHaftKhabisAfterDraw() {
        haftKhabisRunner?.passAfterDraw() ?: return
        publishSnapshot()
    }

    fun acceptHaftKhabisPenalty() {
        haftKhabisRunner?.acceptPenalty() ?: return
        publishSnapshot()
    }

    fun callHaftKhabisSingleCard() {
        haftKhabisRunner?.callSingleCard() ?: return
        publishSnapshot()
    }

    fun catchHaftKhabisForgotSingleCard(targetPlayerId: PlayerId) {
        haftKhabisRunner?.catchForgotSingleCard(targetPlayerId) ?: return
        publishSnapshot()
    }

    fun advanceHaftKhabisNextRound() {
        haftKhabisRunner?.advanceNextRound() ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    // ---- ChaharBarg ----

    fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef) {
        chaharBargRunner?.exposeRoubazCard(slotRef) ?: return
        publishSnapshot()
    }

    fun playChaharBargCard(slotRef: DeckSlotRef, capturedTableSlotRefs: List<DeckSlotRef>) {
        chaharBargRunner?.playCard(slotRef, capturedTableSlotRefs) ?: return
        publishSnapshot()
    }

    fun advanceChaharBargNextHand() {
        chaharBargRunner?.advanceNextHand() ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    // ---- Pantomime ----

    fun assignPantomimePlayerToTeam(playerId: PlayerId, targetTeamId: String) {
        pantomimeRunner?.assignPlayerToTeam(playerId, targetTeamId) ?: return
        publishSnapshot()
    }

    fun changePantomimeTeamCount(teamCount: Int) {
        pantomimeRunner?.changeTeamCount(teamCount) ?: return
        publishSnapshot()
    }

    fun startPantomimeMatch() {
        pantomimeRunner?.startMatch() ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    fun selectPantomimeCategoryAndDifficulty(category: PantomimeCategory, difficulty: PantomimeDifficulty) {
        pantomimeRunner?.selectCategoryAndDifficulty(category, difficulty) ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    fun swapPantomimeWord() {
        pantomimeRunner?.swapWord() ?: return
        publishSnapshot()
    }

    fun startPantomimeActingTimer() {
        pantomimeRunner?.startActingTimer(logicalClockMs) ?: return
        publishSnapshot()
    }

    fun markPantomimeWordGuessed() {
        pantomimeRunner?.markWordGuessed(logicalClockMs) ?: return
        publishSnapshot()
    }

    fun recordPantomimeFoul(reasonFa: String = "خطای اجرا") {
        pantomimeRunner?.recordFoul(reasonFa) ?: return
        publishSnapshot()
    }

    fun skipPantomimeTurn() {
        pantomimeRunner?.skipTurn() ?: return
        publishSnapshot()
    }

    fun advancePantomimeNextTurn() {
        pantomimeRunner?.advanceNextTurn() ?: return
        unlockedSecretContextKey = null
        publishSnapshot()
    }

    // ---- Snakes & Ladders ----

    fun rollSnakesAndLaddersDice() {
        snakesAndLaddersRunner?.rollDice() ?: return
        publishSnapshot()
    }

    fun chooseSnakesAndLaddersSwapTarget(targetPlayerId: String?) {
        snakesAndLaddersRunner?.chooseSwapTarget(targetPlayerId) ?: return
        publishSnapshot()
    }

    fun stepSnakesAndLaddersBotTurn(): Boolean {
        val applied = snakesAndLaddersRunner?.stepBotTurn() ?: return false
        if (applied) {
            publishSnapshot()
        }
        return applied
    }

    // ---- Sher Yadet Nare ----

    fun useSherYadetNareHint() {
        sherYadetNareRunner?.useHint(logicalClockMs) ?: return
        publishSnapshot()
    }

    fun submitSherYadetNareChoice(optionIndex: Int) {
        sherYadetNareRunner?.submitChoice(optionIndex, logicalClockMs) ?: return
        publishSnapshot()
    }

    fun judgeSherYadetNareRecite(outcome: ReciteJudgeOutcome) {
        sherYadetNareRunner?.judgeRecite(outcome, logicalClockMs) ?: return
        publishSnapshot()
    }

    fun advanceSherYadetNareNextTurn() {
        sherYadetNareRunner?.advanceNextTurn(logicalClockMs) ?: return
        publishSnapshot()
    }

    fun stepSherYadetNareBotTurn(): Boolean {
        val applied = sherYadetNareRunner?.stepBotTurn(logicalClockMs) ?: return false
        if (applied) {
            publishSnapshot()
        }
        return applied
    }

    fun rollTajerShahrDice() { tajerShahrRunner?.rollDice() ?: return; publishSnapshot() }
    fun buyTajerShahrProperty() { tajerShahrRunner?.buyProperty() ?: return; publishSnapshot() }
    fun skipBuyTajerShahrProperty() { tajerShahrRunner?.skipBuyProperty() ?: return; publishSnapshot() }
    fun startTajerShahrAuction() { tajerShahrRunner?.startAuction() ?: return; publishSnapshot() }
    fun placeTajerShahrAuctionBid(amount: Int) { tajerShahrRunner?.placeAuctionBid(amount) ?: return; publishSnapshot() }
    fun passTajerShahrAuction() { tajerShahrRunner?.passAuction() ?: return; publishSnapshot() }
    fun proposeTajerShahrTrade(
        targetPlayerId: String,
        offeredTileIds: List<Int>,
        requestedTileIds: List<Int>,
        offeredCash: Int,
        requestedCash: Int
    ) {
        tajerShahrRunner?.proposeTrade(targetPlayerId, offeredTileIds, requestedTileIds, offeredCash, requestedCash) ?: return
        publishSnapshot()
    }
    fun acceptTajerShahrTrade() { tajerShahrRunner?.acceptTrade() ?: return; publishSnapshot() }
    fun rejectTajerShahrTrade() { tajerShahrRunner?.rejectTrade() ?: return; publishSnapshot() }
    fun cancelTajerShahrTrade() { tajerShahrRunner?.cancelTrade() ?: return; publishSnapshot() }
    fun buildTajerShahrHouse(tileIndex: Int) { tajerShahrRunner?.buildHouse(tileIndex) ?: return; publishSnapshot() }
    fun sellTajerShahrHouse(tileIndex: Int) { tajerShahrRunner?.sellHouse(tileIndex) ?: return; publishSnapshot() }
    fun mortgageTajerShahrProperty(tileIndex: Int) { tajerShahrRunner?.mortgageProperty(tileIndex) ?: return; publishSnapshot() }
    fun unmortgageTajerShahrProperty(tileIndex: Int) { tajerShahrRunner?.unmortgageProperty(tileIndex) ?: return; publishSnapshot() }
    fun payTajerShahrJailFine() { tajerShahrRunner?.payJailFine() ?: return; publishSnapshot() }
    fun useTajerShahrJailFreeCard() { tajerShahrRunner?.useJailFreeCard() ?: return; publishSnapshot() }
    fun payTajerShahrDebt() { tajerShahrRunner?.payDebt() ?: return; publishSnapshot() }
    fun declareTajerShahrBankruptcy() { tajerShahrRunner?.declareBankruptcy() ?: return; publishSnapshot() }
    fun endTajerShahrTurn() { tajerShahrRunner?.endTurn() ?: return; publishSnapshot() }

    // -------------------------------------------------------------------------
    // Chess actions (Solo-AI & Pass-and-Play)
    // -------------------------------------------------------------------------

    fun canUndoChessMove(): Boolean = chessRunner?.canUndo == true

    fun makeChessMove(from: Int, to: Int, promotion: ChessPieceType? = null): Boolean {
        val ok = chessRunner?.makeMove(from, to, promotion) ?: return false
        publishSnapshot()
        return ok
    }

    fun computeChessBotMove(maxTimeMs: Long = 1_050L): ChessMove? =
        chessRunner?.computeBotMove(maxTimeMs)

    fun applyChessBotMove(move: ChessMove, elapsedMs: Long = 0L): Boolean {
        val ok = chessRunner?.applyPrecomputedBotMove(move, elapsedMs) ?: return false
        publishSnapshot()
        return ok
    }

    fun undoChessMove() {
        chessRunner?.undoMove() ?: return
        publishSnapshot()
    }

    fun resignChess() {
        chessRunner?.resign() ?: return
        publishSnapshot()
    }

    fun offerChessDraw() {
        chessRunner?.offerDraw() ?: return
        publishSnapshot()
    }

    fun acceptChessDraw() {
        chessRunner?.acceptDraw() ?: return
        publishSnapshot()
    }

    fun declineChessDraw() {
        chessRunner?.declineDraw() ?: return
        publishSnapshot()
    }

    fun toggleChessAutoRotate(enabled: Boolean) {
        lastChessRulesConfig = lastChessRulesConfig.copy(autoRotatePassAndPlay = enabled)
        publishSnapshot()
    }

    val isChessAutoRotateEnabled: Boolean
        get() = lastChessRulesConfig.autoRotatePassAndPlay

    // -------------------------------------------------------------------------
    // Battleship actions (Solo-AI & Pass-and-Play with strict redaction)
    // -------------------------------------------------------------------------

    fun submitBattleshipPlacement(ships: List<PlacedShip>): Boolean {
        val runner = battleshipRunner ?: return false
        val routing = runner.computeRouting()
        val ok = runner.submitPlacement(routing.activePlayerId, ships)
        if (ok) unlockedSecretContextKey = null
        publishSnapshot()
        return ok
    }

    fun fireBattleshipShot(row: Int, col: Int): Boolean {
        val ok = battleshipRunner?.fireShot(row, col) ?: return false
        if (ok) {
            val nextRouting = battleshipRunner?.computeRouting()
            if (nextRouting?.secretContextKey != unlockedSecretContextKey) {
                // Only drop privacy curtain when turn actually switches to the other human!
                val prevPlayer = _uiState.value?.activePlayerId
                if (nextRouting?.activePlayerId != prevPlayer) {
                    unlockedSecretContextKey = null
                } else {
                    unlockedSecretContextKey = nextRouting?.secretContextKey
                }
            }
        }
        publishSnapshot()
        return ok
    }

    fun fireBattleshipSalvo(targets: List<GridCell>): Boolean {
        val ok = battleshipRunner?.fireSalvo(targets) ?: return false
        if (ok) unlockedSecretContextKey = null
        publishSnapshot()
        return ok
    }

    fun useBattleshipSonar(centerRow: Int, centerCol: Int): Boolean {
        val ok = battleshipRunner?.useSonar(centerRow, centerCol) ?: return false
        publishSnapshot()
        return ok
    }

    fun resignBattleship() {
        battleshipRunner?.resign() ?: return
        publishSnapshot()
    }

    fun stepBattleshipBotTurn(): Boolean {
        val ok = battleshipRunner?.stepBotTurn() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    // -------------------------------------------------------------------------
    // Flick Football actions (Solo-AI & Pass-and-Play — ZERO privacy curtain)
    // -------------------------------------------------------------------------

    fun flickFootballShot(capIndex: Int, quantizedVx: Int, quantizedVy: Int): Boolean {
        val ok = footballRunner?.flickShot(capIndex, quantizedVx, quantizedVy) ?: return false
        publishSnapshot()
        return ok
    }

    fun resignFootball() {
        footballRunner?.resign() ?: return
        publishSnapshot()
    }

    fun stepFootballBotTurn(): Boolean {
        val ok = footballRunner?.stepBotTurn() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    // -------------------------------------------------------------------------
    // Bluff actions (Solo-AI & Pass-and-Play with PASS_WITH_ROLE_SHIELD)
    // -------------------------------------------------------------------------

    fun playBluffClaim(cardIds: List<String>, claimedRank: PlayingRank): Boolean {
        val ok = bluffRunner?.playClaim(cardIds, claimedRank) ?: return false
        publishSnapshot()
        return ok
    }

    fun callBluff(): Boolean {
        val ok = bluffRunner?.callBluff() ?: return false
        publishSnapshot()
        return ok
    }

    fun passBluffTurn(): Boolean {
        val ok = bluffRunner?.passTurn() ?: return false
        publishSnapshot()
        return ok
    }

    fun acknowledgeBluffReveal(): Boolean {
        val ok = bluffRunner?.acknowledgeReveal() ?: return false
        publishSnapshot()
        return ok
    }

    fun stepBluffBotTurn(): Boolean {
        val ok = bluffRunner?.stepBotTurn() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    fun hideGolYaPooch(handIndex: Int): Boolean {
        val ok = golYaPoochRunner?.hideGol(handIndex) ?: return false
        publishSnapshot()
        return ok
    }

    fun guessGolYaPooch(handIndex: Int, useTakZarb: Boolean = false): Boolean {
        val ok = golYaPoochRunner?.guessGol(handIndex, useTakZarb) ?: return false
        publishSnapshot()
        return ok
    }

    fun eliminatePoochGolYaPooch(handIndex: Int): Boolean {
        val ok = golYaPoochRunner?.eliminatePooch(handIndex) ?: return false
        publishSnapshot()
        return ok
    }

    fun nextRoundGolYaPooch(): Boolean {
        val ok = golYaPoochRunner?.nextRound() ?: return false
        publishSnapshot()
        return ok
    }

    fun stepGolYaPoochBotTurn(): Boolean {
        val ok = golYaPoochRunner?.stepBotTurn() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    fun drawDabernaTile(): Boolean {
        val ok = dabernaRunner?.drawNextTile() ?: return false
        publishSnapshot()
        return ok
    }

    fun toggleDabernaAutoDraw(enabled: Boolean): Boolean {
        val ok = dabernaRunner?.toggleAutoDraw(enabled) ?: return false
        publishSnapshot()
        return ok
    }

    fun markDabernaCell(actorPlayerId: PlayerId, cardIndex: Int, row: Int, col: Int): Boolean {
        val ok = dabernaRunner?.markCell(actorPlayerId, cardIndex, row, col) ?: return false
        publishSnapshot()
        return ok
    }

    fun claimDabernaPrize(actorPlayerId: PlayerId, prizeType: DabernaPrizeType): Boolean {
        val ok = dabernaRunner?.claimPrize(actorPlayerId, prizeType) ?: return false
        publishSnapshot()
        return ok
    }

    fun stepDabernaBotActions(): Boolean {
        val ok = dabernaRunner?.stepBotActions() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    fun takeKahrobaDifferentGems(gems: Set<KahrobaGem>): Boolean {
        val ok = kahrobaRunner?.takeDifferentGems(gems) ?: return false
        publishSnapshot()
        return ok
    }

    fun takeKahrobaTwoSameGem(gem: KahrobaGem): Boolean {
        val ok = kahrobaRunner?.takeTwoSameGem(gem) ?: return false
        publishSnapshot()
        return ok
    }

    fun reserveKahrobaBoardCard(tier: Int, slot: Int): Boolean {
        val ok = kahrobaRunner?.reserveBoardCard(tier, slot) ?: return false
        publishSnapshot()
        return ok
    }

    fun reserveKahrobaDeckTop(tier: Int): Boolean {
        val ok = kahrobaRunner?.reserveDeckTop(tier) ?: return false
        publishSnapshot()
        return ok
    }

    fun purchaseKahrobaBoardCard(tier: Int, slot: Int): Boolean {
        val ok = kahrobaRunner?.purchaseBoardCard(tier, slot) ?: return false
        publishSnapshot()
        return ok
    }

    fun purchaseKahrobaReservedCard(cardId: Int): Boolean {
        val ok = kahrobaRunner?.purchaseReservedCard(cardId) ?: return false
        publishSnapshot()
        return ok
    }

    fun discardKahrobaTokens(tokens: Map<KahrobaGem, Int>): Boolean {
        val ok = kahrobaRunner?.discardTokens(tokens) ?: return false
        publishSnapshot()
        return ok
    }

    fun selectKahrobaNoble(nobleId: Int): Boolean {
        val ok = kahrobaRunner?.selectNoble(nobleId) ?: return false
        publishSnapshot()
        return ok
    }

    fun stepKahrobaBotTurn(): Boolean {
        val ok = kahrobaRunner?.stepBotTurnIfReady() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    fun submitTriviaAnswer(questionIndex: Int, optionIndex: Int, elapsedMs: Long): Boolean {
        val ok = triviaRunner?.submitAnswer(questionIndex, optionIndex, elapsedMs) ?: return false
        publishSnapshot()
        return ok
    }

    fun useTriviaLifeline(lifeline: TriviaLifeline): Boolean {
        val ok = triviaRunner?.useLifeline(lifeline) ?: return false
        publishSnapshot()
        return ok
    }

    fun pickTriviaCategory(category: TriviaCategory): Boolean {
        val ok = triviaRunner?.pickCategory(category) ?: return false
        publishSnapshot()
        return ok
    }

    fun advanceTriviaRound(): Boolean {
        val ok = triviaRunner?.advanceRound() ?: return false
        publishSnapshot()
        return ok
    }

    fun timeoutTriviaQuestion(questionIndex: Int): Boolean {
        val ok = triviaRunner?.timeoutCurrentQuestion(questionIndex) ?: return false
        publishSnapshot()
        return ok
    }

    fun stepTriviaBotCategoryIfNeeded(): Boolean {
        val ok = triviaRunner?.stepBotCategoryIfNeeded() ?: return false
        if (ok) publishSnapshot()
        return ok
    }

    fun stepTajerShahrBotTurn(): Boolean {
        val applied = tajerShahrRunner?.stepBotIfNeeded() ?: return false
        if (applied) {
            publishSnapshot()
        }
        return applied
    }

    // ---- Internal Helpers ----

    private data class RoutingDecision(
        val activePlayerId: PlayerId,
        val pendingPrivacyPlayerId: PlayerId? = null,
        val secretContextKey: String? = null,
        val modeLabelFa: String = "نوبت",
        val showsQuickPlayerSwitcher: Boolean = false,
        val switchablePlayerIds: List<PlayerId> = emptyList(),
        val isMatchFinished: Boolean = false
    )

    private fun computeRouting(): RoutingDecision {
        val defaultPid = orderedPlayerIds.first()
        val gameId = activeGameId ?: return RoutingDecision(defaultPid)
        return when (gameId) {
            MenschConstants.GAME_ID -> {
                val st = menschSm?.state
                RoutingDecision(
                    activePlayerId = st?.currentTurnPlayerId ?: defaultPid,
                    modeLabelFa = "نوبت",
                    isMatchFinished = st?.phase == MenschPhase.MATCH_OVER
                )
            }
            DotsAndBoxesConstants.GAME_ID -> {
                val st = dotsSm?.state
                RoutingDecision(
                    activePlayerId = st?.currentTurnPlayerId ?: defaultPid,
                    modeLabelFa = "نوبت",
                    isMatchFinished = st?.phase == DotsAndBoxesPhase.MATCH_FINISHED
                )
            }
            KhafashiConstants.GAME_ID -> {
                val st = khafashiSm?.state
                RoutingDecision(
                    activePlayerId = st?.currentTurnPlayerId ?: defaultPid,
                    modeLabelFa = "نوبت",
                    isMatchFinished = st?.phase == KhafashiPhase.MATCH_FINISHED
                )
            }
            YogiConstants.GAME_ID -> {
                val st = yogiSm?.state
                RoutingDecision(
                    activePlayerId = st?.currentTurnPlayerId ?: defaultPid,
                    modeLabelFa = "نوبت",
                    isMatchFinished = st?.phase == YogiPhase.MATCH_FINISHED
                )
            }
            MafiaConstants.GAME_ID -> mafiaNarratorRunner?.computeRouting(unlockedSecretContextKey)?.toDecision()
                ?: computeMafiaRouting(defaultPid)
            SpyConstants.GAME_ID -> computeSpyRouting(defaultPid)
            CodenamesConstants.GAME_ID -> codenamesRunner?.computeRouting(unlockedSecretContextKey)?.toDecision()
                ?: RoutingDecision(defaultPid)
            UnoConstants.GAME_ID -> unoRunner?.computeRouting(unlockedSecretContextKey)?.toDecision()
                ?: RoutingDecision(defaultPid)
            HaftKhabisConstants.GAME_ID -> haftKhabisRunner?.computeRouting(unlockedSecretContextKey)?.toDecision()
                ?: RoutingDecision(defaultPid)
            ChaharBargConstants.GAME_ID -> chaharBargRunner?.computeRouting(unlockedSecretContextKey)?.toDecision()
                ?: RoutingDecision(defaultPid)
            PantomimeConstants.GAME_ID -> pantomimeRunner?.computeRouting(unlockedSecretContextKey)?.toDecision()
                ?: RoutingDecision(defaultPid)
            SnakesAndLaddersConstants.GAME_ID -> snakesAndLaddersRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            SherYadetNareConstants.GAME_ID -> sherYadetNareRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            TajerShahrConstants.GAME_ID -> tajerShahrRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            ChessConstants.GAME_ID -> chessRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            BattleshipConstants.GAME_ID -> battleshipRunner?.computeRouting()?.let { r ->
                val needsCurtain = r.secretContextKey != null && r.secretContextKey != unlockedSecretContextKey
                r.copy(
                    pendingPrivacyPlayerId = if (needsCurtain) r.pendingPrivacyPlayerId else null
                ).toDecision()
            } ?: RoutingDecision(defaultPid)
            FootballConstants.GAME_ID -> footballRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            BluffConstants.GAME_ID -> bluffRunner?.computeRouting()?.let { r ->
                val needsCurtain = r.pendingPrivacyPlayerId != null && r.secretContextKey != null
                r.copy(
                    pendingPrivacyPlayerId = if (needsCurtain) r.pendingPrivacyPlayerId else null
                ).toDecision()
            } ?: RoutingDecision(defaultPid)
            GolYaPoochConstants.GAME_ID -> golYaPoochRunner?.computeRouting()?.let { r ->
                val needsCurtain = r.pendingPrivacyPlayerId != null && r.secretContextKey != null
                r.copy(
                    pendingPrivacyPlayerId = if (needsCurtain) r.pendingPrivacyPlayerId else null
                ).toDecision()
            } ?: RoutingDecision(defaultPid)
            TriviaConstants.GAME_ID -> triviaRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            DabernaConstants.GAME_ID -> dabernaRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            KahrobaConstants.GAME_ID -> kahrobaRunner?.computeRouting()?.toDecision()
                ?: RoutingDecision(defaultPid)
            else -> RoutingDecision(defaultPid)
        }
    }

    private fun PassAndPlayRunnerRouting.toDecision(): RoutingDecision = RoutingDecision(
        activePlayerId = activePlayerId,
        pendingPrivacyPlayerId = pendingPrivacyPlayerId,
        secretContextKey = secretContextKey,
        modeLabelFa = modeLabelFa,
        isMatchFinished = isMatchFinished
    )

    private fun computeMafiaRouting(defaultPid: PlayerId): RoutingDecision {
        val st = mafiaSm?.state ?: return RoutingDecision(defaultPid)
        val aliveOrdered = orderedPlayerIds.filter { it in st.eligibleAliveActivePlayerIds() }
        return when (st.phase) {
            MafiaPhase.ROLE_REVEAL -> {
                val nextPid = orderedPlayerIds.firstOrNull { it !in st.acknowledgedPlayers } ?: defaultPid
                val ctxKey = "mafia:reveal:${st.matchId}:${nextPid.value}"
                val locked = unlockedSecretContextKey != ctxKey
                RoutingDecision(
                    activePlayerId = nextPid,
                    pendingPrivacyPlayerId = if (locked) nextPid else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = "مشاهده محرمانه نقش"
                )
            }
            MafiaPhase.DAY_VOTING -> {
                val unvoted = aliveOrdered.filter { it !in st.dayVotesByVoter }
                val chosen = selectedActivePlayerOverride?.takeIf { it in unvoted }
                    ?: unvoted.firstOrNull() ?: aliveOrdered.firstOrNull() ?: defaultPid
                RoutingDecision(
                    activePlayerId = chosen,
                    modeLabelFa = "رأی روز",
                    showsQuickPlayerSwitcher = unvoted.size > 1,
                    switchablePlayerIds = unvoted
                )
            }
            MafiaPhase.ELIMINATION_VOTE -> {
                val eligible = aliveOrdered.filter { it != st.nominatedPlayerId }
                val unvoted = eligible.filter { it !in st.eliminationVotesByVoter }
                val chosen = selectedActivePlayerOverride?.takeIf { it in unvoted }
                    ?: unvoted.firstOrNull() ?: eligible.firstOrNull() ?: defaultPid
                RoutingDecision(
                    activePlayerId = chosen,
                    modeLabelFa = "رأی خروج",
                    showsQuickPlayerSwitcher = unvoted.size > 1,
                    switchablePlayerIds = unvoted
                )
            }
            MafiaPhase.NIGHT_ACTIONS -> {
                val nextPid = aliveOrdered.firstOrNull { it !in st.sealedNightActionsByPlayer }
                    ?: aliveOrdered.firstOrNull() ?: defaultPid
                val ctxKey = "mafia:night:${st.matchId}:n${st.dayRound}:${nextPid.value}"
                val locked = unlockedSecretContextKey != ctxKey
                RoutingDecision(
                    activePlayerId = nextPid,
                    pendingPrivacyPlayerId = if (locked) nextPid else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = "اقدام مخفی شب"
                )
            }
            MafiaPhase.DEFENSE -> RoutingDecision(
                activePlayerId = st.defenseSpeakerPlayerId ?: aliveOrdered.firstOrNull() ?: defaultPid,
                modeLabelFa = "دفاعیه"
            )
            MafiaPhase.FINISHED -> RoutingDecision(
                activePlayerId = defaultPid,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
            else -> RoutingDecision(
                activePlayerId = aliveOrdered.firstOrNull() ?: defaultPid,
                modeLabelFa = "میز مشترک"
            )
        }
    }

    private fun computeSpyRouting(defaultPid: PlayerId): RoutingDecision {
        val st = spySm?.state ?: return RoutingDecision(defaultPid)
        val round = st.currentRound
        val remaining = round?.remainingActivePlayerIds(st.activePlayerIds).orEmpty()
        val remainingOrdered = orderedPlayerIds.filter { it in remaining }
        return when (st.phase) {
            SpyRoundPhase.ROLE_REVEAL -> {
                val acked = round?.acknowledgedPlayers.orEmpty()
                val nextPid = orderedPlayerIds.firstOrNull { it !in acked } ?: defaultPid
                val ctxKey = "spy:reveal:${st.matchId}:r${st.currentRoundIndex}:${nextPid.value}"
                val locked = unlockedSecretContextKey != ctxKey
                RoutingDecision(
                    activePlayerId = nextPid,
                    pendingPrivacyPlayerId = if (locked) nextPid else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = "مشاهده محرمانه کارت"
                )
            }
            SpyRoundPhase.VOTING, SpyRoundPhase.FINAL_VOTING -> {
                val votes = round?.activeVote?.votesByVoter.orEmpty()
                val unvoted = remainingOrdered.filter { it !in votes }
                val chosen = selectedActivePlayerOverride?.takeIf { it in unvoted }
                    ?: unvoted.firstOrNull() ?: remainingOrdered.firstOrNull() ?: defaultPid
                RoutingDecision(
                    activePlayerId = chosen,
                    modeLabelFa = "رأی فعلی",
                    showsQuickPlayerSwitcher = unvoted.size > 1,
                    switchablePlayerIds = unvoted
                )
            }
            SpyRoundPhase.SPY_GUESS -> {
                val guesser = round?.caughtSpyPlayerId ?: remainingOrdered.firstOrNull() ?: defaultPid
                RoutingDecision(
                    activePlayerId = guesser,
                    modeLabelFa = "حدس آخر"
                )
            }
            SpyRoundPhase.MATCH_FINISHED -> RoutingDecision(
                activePlayerId = defaultPid,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
            else -> RoutingDecision(
                activePlayerId = remainingOrdered.firstOrNull() ?: defaultPid,
                modeLabelFa = "میز مشترک"
            )
        }
    }

    private fun publishSnapshot() {
        val gameId = activeGameId ?: return
        val routing = computeRouting()
        val activeId = routing.activePlayerId
        val revealSecrets = routing.pendingPrivacyPlayerId == null

        val localMafiaCard: MafiaPrivateRoleCard? =
            if (revealSecrets && gameId == MafiaConstants.GAME_ID) {
                val st = mafiaSm?.state
                if (st != null && (st.phase == MafiaPhase.ROLE_REVEAL || st.phase == MafiaPhase.NIGHT_ACTIONS)) {
                    mafiaDealer?.openRoleCardFor(st, activeId)
                } else null
            } else null

        val localMafiaReports: List<MafiaPrivateDetectiveReport> =
            if (revealSecrets && gameId == MafiaConstants.GAME_ID) {
                val st = mafiaSm?.state
                if (st != null && st.phase == MafiaPhase.NIGHT_ACTIONS) {
                    mafiaDealer?.openDetectiveReportsFor(st, activeId).orEmpty()
                } else emptyList()
            } else emptyList()

        val localSpyCard: SpyPrivateRoleCard? =
            if (revealSecrets && gameId == SpyConstants.GAME_ID) {
                val st = spySm?.state
                if (st != null && st.phase == SpyRoundPhase.ROLE_REVEAL) {
                    spyDealer?.openRoleCardFor(st, activeId)
                } else null
            } else null

        val runnerRouting = PassAndPlayRunnerRouting(
            activePlayerId = activeId,
            pendingPrivacyPlayerId = routing.pendingPrivacyPlayerId,
            secretContextKey = routing.secretContextKey,
            modeLabelFa = routing.modeLabelFa,
            isMatchFinished = routing.isMatchFinished
        )
        val localCodenamesKeycard = if (gameId == CodenamesConstants.GAME_ID) {
            codenamesRunner?.openKeycardIfAllowed(runnerRouting)
        } else null
        val localUnoHand = if (gameId == UnoConstants.GAME_ID) {
            unoRunner?.openHandIfAllowed(runnerRouting).orEmpty()
        } else emptyList()
        val localHaftKhabisHand = if (gameId == HaftKhabisConstants.GAME_ID) {
            haftKhabisRunner?.openHandIfAllowed(runnerRouting).orEmpty()
        } else emptyList()
        val localChaharBargHand = if (gameId == ChaharBargConstants.GAME_ID) {
            chaharBargRunner?.openHandIfAllowed(runnerRouting).orEmpty()
        } else emptyList()

        val participantsMap = LinkedHashMap<PlayerId, RoomParticipant>(orderedPlayerIds.size)
        orderedPlayerIds.forEachIndexed { idx, pid ->
            participantsMap[pid] = RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId(pid.value),
                displayName = playerNamesById[pid] ?: pid.value,
                joinOrder = (idx + 1).toLong(),
                status = ParticipantStatus.ACTIVE,
                isReady = true
            )
        }
        val roomState = RoomState(
            roomId = roomId,
            mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            phase = RoomPhase.IN_MATCH,
            settings = LobbySettings(
                selectedGameId = gameId,
                maxPlayers = maxOf(orderedPlayerIds.size, 2),
                minPlayersToStart = 2
            ),
            participants = participantsMap
        )

        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = PeerId(activeId.value),
            localPlayerId = activeId,
            localDisplayName = playerNamesById[activeId] ?: activeId.value,
            roomState = roomState,
            activeGameId = gameId,
            activeMenschState = menschSm?.state,
            activeDotsAndBoxesState = dotsSm?.state,
            activeMafiaState = mafiaSm?.state,
            localMafiaRoleCard = localMafiaCard,
            localMafiaDetectiveReports = localMafiaReports,
            activeSpyState = spySm?.state,
            localSpyRoleCard = localSpyCard,
            activeKhafashiState = khafashiSm?.state,
            activeYogiState = yogiSm?.state,
            activeCodenamesState = codenamesRunner?.state,
            localCodenamesKeycard = localCodenamesKeycard,
            activeUnoState = unoRunner?.state,
            localUnoHand = localUnoHand,
            activeHaftKhabisState = haftKhabisRunner?.state,
            localHaftKhabisHand = localHaftKhabisHand,
            activeChaharBargState = chaharBargRunner?.state,
            localChaharBargHand = localChaharBargHand,
            activePantomimeState = pantomimeRunner?.state?.let { st ->
                if (routing.pendingPrivacyPlayerId != null) st.redactedForViewer(null) else st
            },
            activeSnakesAndLaddersState = snakesAndLaddersRunner?.state,
            activeSherYadetNareState = sherYadetNareRunner?.state,
            activeTajerShahrState = tajerShahrRunner?.state,
            activeChessState = chessRunner?.state,
            activeBattleshipState = battleshipRunner?.let { runner ->
                val viewer = if (runner.isSoloMode) {
                    runner.humanPlayerId
                } else {
                    runner.computeRouting().activePlayerId
                }
                runner.redactedStateFor(viewer)
            },
            activeFootballState = footballRunner?.state,
            activeBluffState = bluffRunner?.let { runner ->
                val viewer = when {
                    runner.isSoloMode -> runner.humanPlayerId
                    runner.state.phase == com.example.game.bluff.BluffPhase.CHALLENGE_REVEAL -> runner.state.activePlayerId
                    else -> runner.state.activePlayerId
                }
                runner.redactedStateFor(viewer)
            },
            activeGolYaPoochState = golYaPoochRunner?.let { runner ->
                val viewer = when {
                    runner.isSoloMode -> runner.humanPlayerId
                    runner.state.phase == GolYaPoochPhase.HIDING -> runner.state.hiderPlayerId
                    runner.state.phase == GolYaPoochPhase.GUESSING -> runner.state.guesserPlayerId
                    else -> runner.state.guesserPlayerId
                }
                runner.redactedStateFor(viewer)
            },
            activeDabernaState = dabernaRunner?.state,
            activeKahrobaState = kahrobaRunner?.let { runner ->
                val viewer = if (runner.isSoloMode) runner.humanPlayerId else runner.state.activePlayerId
                runner.redactedStateFor(viewer)
            },
            activeTriviaState = triviaRunner?.let { runner ->
                if (runner.isSoloMode) {
                    runner.state.redactedForViewer(runner.humanPlayerId)
                } else {
                    runner.state
                }
            },
            currentMonotonicMs = logicalClockMs,
            syncedTimerRemainingMsByKey = computeSyncedTimerRemainingMs(gameId)
        )

        _uiState.value = PassAndPlayUiState(
            gameId = gameId,
            playerIds = orderedPlayerIds,
            playerNames = playerNamesById,
            activePlayerId = activeId,
            pendingPrivacyHandoffForPlayerId = routing.pendingPrivacyPlayerId,
            modeLabelFa = routing.modeLabelFa,
            showsQuickPlayerSwitcher = routing.showsQuickPlayerSwitcher,
            switchablePlayerIds = routing.switchablePlayerIds,
            snapshot = snapshot,
            errorFa = lastErrorFa,
            isMatchFinished = routing.isMatchFinished,
            isSoloAiMode = isSoloAiMode,
            botPlayerIds = activeBotPlayerIds,
            botDifficulty = activeBotDifficulty,
            activeMafiaNarratorState = mafiaNarratorRunner?.state,
            narratorTimerRemainingSec = mafiaNarratorRunner?.timerRemainingSec,
            narratorTimerRunning = mafiaNarratorRunner?.isTimerRunning == true
        )
    }

    private fun runMafiaDealerSteps() {
        val sm = mafiaSm ?: return
        val dealer = mafiaDealer ?: return
        repeat(4) {
            val dayElim = dealer.buildDayEliminationCommand(sm.state, nextLogicalMs())
            if (dayElim != null) {
                applyMafia(dayElim)
                return@repeat
            }
            val nightRes = dealer.buildNightResolutionCommand(sm.state, nextLogicalMs())
            if (nightRes != null) {
                applyMafia(nightRes)
                return@repeat
            }
            return
        }
    }

    private fun runSpyDealerSteps() {
        val sm = spySm ?: return
        val dealer = spyDealer ?: return
        repeat(6) {
            val cmd = dealer.nextDealerCommand(sm.state, nextLogicalMs()) ?: return
            applySpy(cmd)
        }
    }

    private fun applyMafia(cmd: MafiaCommand) {
        val sm = mafiaSm ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("mafia"), cmd))
    }

    private fun applySpy(cmd: SpyCommand) {
        val sm = spySm ?: return
        applyOutcome(sm.applyCommand(nextContext(), nextActionId("spy"), cmd))
    }

    private fun applyOutcome(outcome: GameTransitionOutcome) {
        lastErrorFa = when (outcome) {
            is GameTransitionOutcome.Applied -> null
            is GameTransitionOutcome.Rejected -> outcome.reason
        }
    }

    private fun currentEffectiveActor(): PlayerId? = computeRouting().activePlayerId

    private fun nextLogicalMs(): Long {
        logicalClockMs += 500L
        return logicalClockMs
    }

    private fun nextActionId(prefix: String): ActionId = ActionId("pnp-$prefix-${commandSeq++}")

    private fun nextContext(): GameSessionContext = GameSessionContext(
        roomId = roomId,
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = null,
        participants = participantSnapshots,
        logIndex = commandSeq,
        logTerm = 1L
    )

    private fun clearState() {
        mafiaDealer?.clearSecrets()
        spyDealer?.clearSecrets()
        codenamesRunner?.clearSecrets()
        unoRunner?.clearSecrets()
        haftKhabisRunner?.clearSecrets()
        chaharBargRunner?.clearSecrets()
        menschSm = null
        dotsSm = null
        mafiaSm = null
        spySm = null
        khafashiSm = null
        yogiSm = null
        mafiaDealer = null
        spyDealer = null
        codenamesRunner = null
        unoRunner = null
        haftKhabisRunner = null
        chaharBargRunner = null
        pantomimeRunner = null
        snakesAndLaddersRunner = null
        sherYadetNareRunner = null
        tajerShahrRunner = null
        chessRunner = null
        battleshipRunner = null
        footballRunner = null
        bluffRunner = null
        triviaRunner = null
        golYaPoochRunner = null
        dabernaRunner = null
        kahrobaRunner = null
        mafiaNarratorRunner = null
        isSoloAiMode = false
        activeBotPlayerIds = emptySet()
        activeBotDifficulty = null
        unlockedSecretContextKey = null
        selectedActivePlayerOverride = null
        lastErrorFa = null
        firedTimeoutActionIds.clear()
    }

    private fun expireMafiaTimersIfDue(): Boolean {
        val sm = mafiaSm ?: return false
        val m = sm.state
        val deadlineMs = mafiaPhaseDeadlineMs(m) ?: return false
        if (logicalClockMs < deadlineMs) return false
        val effectiveNow = maxOf(logicalClockMs, deadlineMs)

        val (actionId, cmd) = when (m.phase) {
            MafiaPhase.ROLE_REVEAL ->
                ActionId("pnp-mafia-timeout-reveal-${m.matchId}") to
                    MafiaCommand.ExpireRoleRevealGrace(effectiveNow)
            MafiaPhase.DAY_DISCUSSION ->
                ActionId("pnp-mafia-timeout-disc-${m.matchId}-d${m.dayRound}-${m.phaseStartedAtLogicalMs}") to
                    MafiaCommand.ExpireDiscussionTimer(m.dayRound, effectiveNow)
            MafiaPhase.DAY_VOTING ->
                ActionId("pnp-mafia-timeout-vote-${m.matchId}-d${m.dayRound}-${m.phaseStartedAtLogicalMs}") to
                    MafiaCommand.FinalizeDayVoting(
                        dayRound = m.dayRound,
                        forceOnTimeout = true,
                        nowLogicalMs = effectiveNow
                    )
            MafiaPhase.DEFENSE -> {
                val eligible = m.eligibleAliveActivePlayerIds()
                val actor = m.defenseSpeakerPlayerId?.takeIf { it in eligible } ?: eligible.firstOrNull()
                    ?: return false
                ActionId("pnp-mafia-timeout-defense-${m.matchId}-d${m.dayRound}-${m.phaseStartedAtLogicalMs}") to
                    MafiaCommand.FinishDefense(
                        actorPlayerId = actor,
                        dayRound = m.dayRound,
                        nowLogicalMs = effectiveNow
                    )
            }
            MafiaPhase.ELIMINATION_VOTE ->
                ActionId("pnp-mafia-timeout-elimvote-${m.matchId}-d${m.dayRound}-${m.phaseStartedAtLogicalMs}") to
                    MafiaCommand.FinalizeEliminationVote(
                        dayRound = m.dayRound,
                        forceOnTimeout = true,
                        nowLogicalMs = effectiveNow
                    )
            MafiaPhase.NIGHT_ACTIONS ->
                ActionId("pnp-mafia-timeout-night-${m.matchId}-n${m.dayRound}-${m.phaseStartedAtLogicalMs}") to
                    MafiaCommand.ExpireNightActionsTimer(m.dayRound, effectiveNow)
            MafiaPhase.MORNING_REPORT ->
                ActionId("pnp-mafia-timeout-morning-${m.matchId}-r${m.dayRound}-${m.phaseStartedAtLogicalMs}") to
                    MafiaCommand.ExpireMorningReportTimer(m.dayRound, effectiveNow)
            else -> return false
        }

        if (!firedTimeoutActionIds.add(actionId)) return false
        val before = sm.state
        val outcome = sm.applyCommand(nextContext(), actionId, cmd)
        applyOutcome(outcome)
        if (outcome is GameTransitionOutcome.Applied) {
            runMafiaDealerSteps()
            return sm.state != before
        }
        return false
    }

    private fun expireSpyTimersIfDue(): Boolean {
        val sm = spySm ?: return false
        val s = sm.state
        val round = s.currentRound ?: return false

        val (actionId, cmd, deadlineMs) = when (s.phase) {
            SpyRoundPhase.ROLE_REVEAL -> {
                val deadline = round.roleRevealGraceDeadlineLogicalMs
                if (deadline <= 0L || logicalClockMs < deadline) return false
                val effectiveNow = maxOf(logicalClockMs, deadline)
                Triple(
                    ActionId("pnp-spy-timeout-reveal-${s.matchId}-r${round.roundIndex}"),
                    SpyCommand.ExpireRoleRevealGrace(round.roundIndex, effectiveNow),
                    deadline
                )
            }
            SpyRoundPhase.DISCUSSION -> {
                if (round.awaitingReveal || round.awaitingIndictmentResolution || round.pendingSheriffShot != null) {
                    return false
                }
                val resumedAt = round.discussionResumedAtLogicalMs
                val deadline = if (resumedAt != null) {
                    resumedAt + round.discussionRemainingMs
                } else if (round.discussionRemainingMs <= 0L) {
                    logicalClockMs
                } else {
                    return false
                }
                if (logicalClockMs < deadline) return false
                val effectiveNow = maxOf(logicalClockMs, deadline)
                Triple(
                    ActionId("pnp-spy-timeout-disc-${s.matchId}-r${round.roundIndex}-${resumedAt ?: 0L}"),
                    SpyCommand.ExpireDiscussionTimer(round.roundIndex, effectiveNow),
                    deadline
                )
            }
            SpyRoundPhase.VOTING,
            SpyRoundPhase.FINAL_VOTING -> {
                val activeVote = round.activeVote ?: return false
                if (round.awaitingIndictmentResolution || round.awaitingReveal) return false
                val deadline = activeVote.expiresAtLogicalMs
                if (logicalClockMs < deadline) return false
                val effectiveNow = maxOf(logicalClockMs, deadline)
                Triple(
                    ActionId("pnp-spy-timeout-vote-${s.matchId}-r${round.roundIndex}-v${activeVote.voteSeq}"),
                    SpyCommand.ExpireVoteTimer(round.roundIndex, activeVote.voteSeq, effectiveNow),
                    deadline
                )
            }
            SpyRoundPhase.SPY_GUESS -> {
                if (round.awaitingReveal) return false
                val deadline = round.spyGuessDeadlineLogicalMs ?: return false
                if (logicalClockMs < deadline) return false
                val effectiveNow = maxOf(logicalClockMs, deadline)
                Triple(
                    ActionId("pnp-spy-timeout-guess-${s.matchId}-r${round.roundIndex}-$deadline"),
                    SpyCommand.ExpireSpyGuessTimer(round.roundIndex, effectiveNow),
                    deadline
                )
            }
            else -> return false
        }

        if (logicalClockMs < deadlineMs || !firedTimeoutActionIds.add(actionId)) return false
        val before = sm.state
        val outcome = sm.applyCommand(nextContext(), actionId, cmd)
        applyOutcome(outcome)
        if (outcome is GameTransitionOutcome.Applied) {
            runSpyDealerSteps()
            return sm.state != before
        }
        return false
    }

    private fun mafiaPhaseDeadlineMs(m: MafiaMatchState): Long? = when (m.phase) {
        MafiaPhase.ROLE_REVEAL -> m.roleRevealGraceDeadlineLogicalMs.takeIf { it > 0L }
        MafiaPhase.DAY_DISCUSSION,
        MafiaPhase.DEFENSE,
        MafiaPhase.NIGHT_ACTIONS,
        MafiaPhase.MORNING_REPORT -> m.phaseDeadlineLogicalMs.takeIf { it > 0L }
        MafiaPhase.DAY_VOTING,
        MafiaPhase.ELIMINATION_VOTE ->
            m.phaseDeadlineLogicalMs.takeIf { m.pendingDayEliminationPlayerId == null && it > 0L }
        else -> null
    }

    private fun computeSyncedTimerRemainingMs(gameId: String): Map<String, Long> = when (gameId) {
        MafiaConstants.GAME_ID -> {
            val m = mafiaSm?.state
            val deadline = m?.let(::mafiaPhaseDeadlineMs)
            if (deadline != null) {
                mapOf(SyncedTimerKeys.MAFIA_PHASE to (deadline - logicalClockMs).coerceAtLeast(0L))
            } else emptyMap()
        }
        SpyConstants.GAME_ID -> {
            val s = spySm?.state
            val round = s?.currentRound
            if (s != null && round != null) {
                when (s.phase) {
                    SpyRoundPhase.DISCUSSION -> if (!round.awaitingReveal) {
                        mapOf(
                            SyncedTimerKeys.SPY_DISCUSSION to round.currentDiscussionRemainingMs(logicalClockMs)
                        )
                    } else emptyMap()
                    SpyRoundPhase.VOTING,
                    SpyRoundPhase.FINAL_VOTING -> {
                        val vote = round.activeVote
                        if (vote != null && !round.awaitingIndictmentResolution && !round.awaitingReveal) {
                            mapOf(
                                SyncedTimerKeys.SPY_VOTE to (vote.expiresAtLogicalMs - logicalClockMs).coerceAtLeast(0L)
                            )
                        } else emptyMap()
                    }
                    else -> emptyMap()
                }
            } else emptyMap()
        }
        PantomimeConstants.GAME_ID -> {
            val remaining = pantomimeRunner?.state?.remainingTurnMs(logicalClockMs)
            if (remaining != null) {
                mapOf(SyncedTimerKeys.PANTOMIME_TURN to remaining)
            } else emptyMap()
        }
        SherYadetNareConstants.GAME_ID -> {
            val remaining = sherYadetNareRunner?.state?.remainingTurnMs(logicalClockMs)
            if (remaining != null) {
                mapOf(SyncedTimerKeys.SHER_YADET_NARE_TURN to remaining)
            } else emptyMap()
        }
        else -> emptyMap()
    }

    private companion object {
        const val MAX_TIMEOUT_STEPS = 16
    }
}
