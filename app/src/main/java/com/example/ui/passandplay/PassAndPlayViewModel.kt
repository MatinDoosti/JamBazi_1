package com.example.ui.passandplay

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.domain.model.BotDifficulty
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.battleship.BattleshipConstants
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.bluff.BluffConstants
import com.example.game.bluff.BluffRulesConfig
import com.example.game.trivia.TriviaConstants
import com.example.game.trivia.TriviaPlayMode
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
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.narrator.MafiaNarratorConfig
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.tajershahr.TajerRulesConfig
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.session.CompletedMatchRecordExtractor
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * ViewModel owning [PassAndPlaySessionController] so single-device Pass-and-Play
 * matches survive configuration changes (rotation, theme changes, font scaling).
 *
 * Security invariant: [SavedStateHandle] stores ONLY non-sensitive recovery flags
 * ([KEY_HAD_ACTIVE_MATCH], [KEY_LAST_GAME_ID]). Secret roles, private cards, and
 * ephemeral HPKE keys are strictly kept in memory and wiped in [onCleared].
 */
class PassAndPlayViewModel(
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appPreferencesRepository: AppPreferencesRepository? = null,
    private val clockEpochMs: () -> Long = { System.currentTimeMillis() },
    private val persistenceScope: CoroutineScope? = null
) : ViewModel() {

    val controller: PassAndPlaySessionController = PassAndPlaySessionController()
    val uiState: StateFlow<PassAndPlayUiState?> = controller.uiState

    private val _processDeathNoticeGameId = MutableStateFlow<String?>(null)
    val processDeathNoticeGameId: StateFlow<String?> = _processDeathNoticeGameId.asStateFlow()

    private val _lastFinishedMatchRecord = MutableStateFlow<PlayerMatchRecord?>(null)
    val lastFinishedMatchRecord: StateFlow<PlayerMatchRecord?> = _lastFinishedMatchRecord.asStateFlow()

    private val persistenceMutex = Mutex()
    private val recordedMatchIds = mutableSetOf<String>()
    private var activeMatchRunId: String? = null
    private val effectivePersistenceScope: CoroutineScope
        get() = persistenceScope ?: viewModelScope

    init {
        val hadActiveMatch = savedStateHandle.get<Boolean>(KEY_HAD_ACTIVE_MATCH) == true
        if (hadActiveMatch && controller.uiState.value == null) {
            _processDeathNoticeGameId.value = savedStateHandle.get<String>(KEY_LAST_GAME_ID).orEmpty()
            clearRecoveryFlags()
        }
        if (appPreferencesRepository != null) {
            effectivePersistenceScope.launch {
                controller.uiState.collect { state ->
                    if (state != null && state.isMatchFinished) {
                        recordFinishedPassAndPlayMatchIfNeeded(state, activeMatchRunId)
                    }
                }
            }
        }
    }

    fun startMatch(
        gameId: String,
        playerNames: List<String>,
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startMatch(
            gameId = gameId,
            playerNames = playerNames,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = gameId
    }

    fun startSoloSnakesAndLaddersMatch(
        botCount: Int,
        rulesConfig: SnakesAndLaddersRulesConfig = SnakesAndLaddersRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloSnakesAndLaddersMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = SnakesAndLaddersConstants.GAME_ID
    }

    fun startSherYadetNareMatch(
        playerNames: List<String>,
        rulesConfig: SherYadetNareRulesConfig = SherYadetNareRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSherYadetNareMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = SherYadetNareConstants.GAME_ID
    }

    fun startSoloSherYadetNareMatch(
        botCount: Int,
        rulesConfig: SherYadetNareRulesConfig = SherYadetNareRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloSherYadetNareMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = SherYadetNareConstants.GAME_ID
    }

    fun startTajerShahrMatch(
        playerNames: List<String>,
        rulesConfig: TajerRulesConfig = TajerRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startTajerShahrMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = TajerShahrConstants.GAME_ID
    }

    fun startSoloTajerShahrMatch(
        botCount: Int,
        rulesConfig: TajerRulesConfig = TajerRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloTajerShahrMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = TajerShahrConstants.GAME_ID
    }

    fun startChessMatch(
        playerNames: List<String>,
        rulesConfig: ChessRulesConfig = ChessRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startChessMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = ChessConstants.GAME_ID
    }

    fun startSoloChessMatch(
        rulesConfig: ChessRulesConfig = ChessRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloChessMatch(
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = ChessConstants.GAME_ID
    }

    fun startBattleshipMatch(
        playerNames: List<String>,
        rulesConfig: BattleshipRulesConfig = BattleshipRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startBattleshipMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = BattleshipConstants.GAME_ID
    }

    fun startSoloBattleshipMatch(
        rulesConfig: BattleshipRulesConfig = BattleshipRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloBattleshipMatch(
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = BattleshipConstants.GAME_ID
    }

    fun startFootballMatch(
        playerNames: List<String>,
        rulesConfig: FootballRulesConfig = FootballRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startFootballMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = FootballConstants.GAME_ID
    }

    fun startSoloFootballMatch(
        rulesConfig: FootballRulesConfig = FootballRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloFootballMatch(
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = FootballConstants.GAME_ID
    }

    fun startBluffMatch(
        playerNames: List<String>,
        rulesConfig: BluffRulesConfig = BluffRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startBluffMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = BluffConstants.GAME_ID
    }

    fun startGolYaPoochMatch(
        playerNames: List<String>,
        rulesConfig: GolYaPoochRulesConfig = GolYaPoochRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startGolYaPoochMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = GolYaPoochConstants.GAME_ID
    }

    fun startSoloGolYaPoochMatch(
        rulesConfig: GolYaPoochRulesConfig = GolYaPoochRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloGolYaPoochMatch(
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = GolYaPoochConstants.GAME_ID
    }

    fun startDabernaMatch(
        playerNames: List<String>,
        rulesConfig: DabernaRulesConfig = DabernaRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startDabernaMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = DabernaConstants.GAME_ID
    }

    fun startSoloDabernaMatch(
        botCount: Int = 3,
        rulesConfig: DabernaRulesConfig = DabernaRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloDabernaMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = DabernaConstants.GAME_ID
    }

    fun startKahrobaMatch(
        playerNames: List<String>,
        rulesConfig: KahrobaRulesConfig = KahrobaRulesConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startKahrobaMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = KahrobaConstants.GAME_ID
    }

    fun startSoloKahrobaMatch(
        botCount: Int = 3,
        rulesConfig: KahrobaRulesConfig = KahrobaRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloKahrobaMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = KahrobaConstants.GAME_ID
    }

    fun startSoloBluffMatch(
        botCount: Int = 3,
        rulesConfig: BluffRulesConfig = BluffRulesConfig(),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloBluffMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = BluffConstants.GAME_ID
    }

    fun startTriviaMatch(
        playerNames: List<String>,
        rulesConfig: TriviaRulesConfig = TriviaRulesConfig(playMode = TriviaPlayMode.HOTSEAT_TURN_BASED),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startTriviaMatch(
            playerNames = playerNames,
            rulesConfig = rulesConfig,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = TriviaConstants.GAME_ID
    }

    fun startSoloTriviaMatch(
        botCount: Int = 2,
        rulesConfig: TriviaRulesConfig = TriviaRulesConfig(playMode = TriviaPlayMode.SIMULTANEOUS),
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        humanDisplayName: String = "شما",
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startSoloTriviaMatch(
            botCount = botCount,
            rulesConfig = rulesConfig,
            botDifficulty = botDifficulty,
            humanDisplayName = humanDisplayName,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = TriviaConstants.GAME_ID
    }

    fun startMafiaNarratorMatch(
        playerNames: List<String>,
        narratorName: String = "راوی",
        config: MafiaNarratorConfig = MafiaNarratorConfig(),
        seed: Long = SecureRandom().nextLong()
    ) {
        enqueuePendingFinishedMatchSnapshot()
        _processDeathNoticeGameId.value = null
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startMafiaNarratorMatch(
            playerNames = playerNames,
            narratorName = narratorName,
            config = config,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = MafiaConstants.GAME_ID
    }

    fun rematch() {
        enqueuePendingFinishedMatchSnapshot()
        _lastFinishedMatchRecord.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.rematch()
        val activeGameId = controller.uiState.value?.gameId
        if (activeGameId != null) {
            _processDeathNoticeGameId.value = null
            savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
            savedStateHandle[KEY_LAST_GAME_ID] = activeGameId
        }
    }

    /**
     * استخراج همزمان نتیجه مسابقه فعلی در صورت پایان‌یافتن، تا بازگشت از مرحله «جام دورهمی»
     * بدون وابستگی به زمان‌بندی collector انجام شود.
     */
    fun captureCurrentFinishedMatchRecord(): PlayerMatchRecord? {
        val currentState = controller.uiState.value
        if (currentState != null && currentState.isMatchFinished) {
            val runId = activeMatchRunId ?: "finished"
            val matchId = "pnp:${currentState.gameId}:$runId"
            val record = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
                matchId = matchId,
                gameId = currentState.gameId,
                snapshot = currentState.snapshot,
                playerNames = currentState.playerNames,
                orderedPlayerIds = currentState.playerIds,
                completedAtEpochMs = clockEpochMs(),
                isSoloAi = currentState.isSoloAiMode,
                botDifficulty = currentState.botDifficulty,
                humanPlayerId = currentState.playerIds.firstOrNull(),
                mafiaNarratorState = currentState.activeMafiaNarratorState
            )
            if (record != null) {
                _lastFinishedMatchRecord.value = record
                return record
            }
        }
        return _lastFinishedMatchRecord.value
    }

    fun exitSession() {
        enqueuePendingFinishedMatchSnapshot()
        activeMatchRunId = null
        controller.exitSession()
        clearRecoveryFlags()
    }

    fun dismissProcessDeathNotice() {
        _processDeathNoticeGameId.value = null
        clearRecoveryFlags()
    }

    override fun onCleared() {
        activeMatchRunId = null
        _lastFinishedMatchRecord.value = null
        controller.clearSession()
        super.onCleared()
    }

    private fun enqueuePendingFinishedMatchSnapshot() {
        if (appPreferencesRepository == null) return
        val currentState = controller.uiState.value ?: return
        val runId = activeMatchRunId ?: return
        if (!currentState.isMatchFinished) return
        effectivePersistenceScope.launch {
            recordFinishedPassAndPlayMatchIfNeeded(currentState, runId)
        }
    }

    private suspend fun recordFinishedPassAndPlayMatchIfNeeded(
        state: PassAndPlayUiState,
        runId: String?
    ) {
        val repo = appPreferencesRepository ?: return
        val effectiveRunId = runId ?: return
        val matchId = "pnp:${state.gameId}:$effectiveRunId"
        val record = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
            matchId = matchId,
            gameId = state.gameId,
            snapshot = state.snapshot,
            playerNames = state.playerNames,
            orderedPlayerIds = state.playerIds,
            completedAtEpochMs = clockEpochMs(),
            isSoloAi = state.isSoloAiMode,
            botDifficulty = state.botDifficulty,
            humanPlayerId = state.playerIds.firstOrNull(),
            mafiaNarratorState = state.activeMafiaNarratorState
        ) ?: return
        _lastFinishedMatchRecord.value = record
        persistenceMutex.withLock {
            if (matchId in recordedMatchIds) return
            try {
                withContext(NonCancellable) {
                    repo.recordPlayerMatch(record)
                }
                recordedMatchIds.add(matchId)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Leave matchId unmarked so a subsequent emission/retry can persist cleanly.
            }
        }
    }

    private fun clearRecoveryFlags() {
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = false
        savedStateHandle.remove<String>(KEY_LAST_GAME_ID)
    }

    companion object {
        const val KEY_HAD_ACTIVE_MATCH = "pnp_had_active_match"
        const val KEY_LAST_GAME_ID = "pnp_last_game_id"

        val Factory: ViewModelProvider.Factory = factory()

        fun factory(
            appPreferencesRepository: AppPreferencesRepository? = null,
            clockEpochMs: () -> Long = { System.currentTimeMillis() }
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PassAndPlayViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    appPreferencesRepository = appPreferencesRepository,
                    clockEpochMs = clockEpochMs
                )
            }
        }
    }
}
