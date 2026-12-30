package com.example.ui.sheryadetnare

import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.audio.LocalMusicScanner
import com.example.game.sheryadetnare.audio.LrcLyricsParser
import com.example.game.sheryadetnare.audio.OnlineSearchResult
import com.example.game.sheryadetnare.audio.OnlineSongPreviewClient
import com.example.game.sheryadetnare.audio.SongAnalysisCache
import com.example.game.sheryadetnare.audio.SongAudioPlaybackManager
import com.example.game.sheryadetnare.audio.SongChallengeMode
import com.example.game.sheryadetnare.audio.SongGuessGameController
import com.example.game.sheryadetnare.audio.SongPlayStyle
import com.example.game.sheryadetnare.audio.SongPresetCategory
import com.example.game.sheryadetnare.audio.SongQuizPhase
import com.example.game.sheryadetnare.audio.SongQuizState
import com.example.game.sheryadetnare.audio.SongSourceType
import com.example.game.sheryadetnare.audio.SongStructureAnalyzer
import com.example.game.sheryadetnare.audio.SongTrackItem
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.motion.PulsingUrgentTimerBar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * صحنه مسابقه‌ای تلویزیونی حدس آهنگ «شعر یادت نره»:
 * - بدون مسدودسازی رشته اصلی (Zero ANR) با دانلود ناهمگام کش‌شده و `prepareAsync` + `SEEK_CLOSEST`
 * - اسکن فوری پوشه تا ۲٬۵۰۰ آهنگ + تحلیل تنبل تک‌آهنگ و کش ماندگار JSON
 * - منابع موسیقی آنلاین داخلی فارسی (بدون فیلتر در ایران) + fallback خودکار به iTunes/Deezer
 * - طراحی صحنه کنسرت بنفش-طلایی، وینیل چرخان، اکولایزر نئونی و دکمه‌های سه‌بعدی آرکید
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SongGuessQuizScreen(
    initialSourceType: SongSourceType,
    initialHostPlayerName: String = "شما",
    initialPlayerNames: List<String> = emptyList(),
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val analysisCache = remember(appContext) { SongAnalysisCache.getInstance(appContext) }
    val scope = rememberCoroutineScope()
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests

    val sanitizedInitialRoster = remember(initialPlayerNames, initialHostPlayerName) {
        val cleaned = initialPlayerNames.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
        if (cleaned.isNotEmpty()) {
            cleaned
        } else {
            listOf(initialHostPlayerName.ifBlank { "بازیکن ۱" }, "بازیکن ۲")
        }
    }

    var sourceType by remember(initialSourceType) { mutableStateOf(initialSourceType) }
    var selectedMode by remember { mutableStateOf(SongChallengeMode.MIXED) }
    var playStyle by remember { mutableStateOf(SongPlayStyle.MULTIPLE_CHOICE) }
    var playerCount by remember(sanitizedInitialRoster) {
        mutableIntStateOf(sanitizedInitialRoster.size.coerceIn(1, 10))
    }
    val playerNames = remember(sanitizedInitialRoster) {
        mutableStateListOf<String>().apply {
            for (i in 0 until 10) {
                add(sanitizedInitialRoster.getOrNull(i) ?: "بازیکن ${PersianDigits.format(i + 1)}")
            }
        }
    }

    var localTracks by remember { mutableStateOf<List<SongTrackItem>>(emptyList()) }
    var onlineTracks by remember { mutableStateOf<List<SongTrackItem>>(emptyList()) }
    var onlineProviderLabel by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activePreset by remember { mutableStateOf<SongPresetCategory?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isBufferingAudio by remember { mutableStateOf(false) }
    var bufferingMessageFa by remember { mutableStateOf("") }
    var statusErrorFa by remember { mutableStateOf<String?>(null) }
    var statusErrorEn by remember { mutableStateOf<String?>(null) }

    var activeController by remember { mutableStateOf<SongGuessGameController?>(null) }
    var quizState by remember { mutableStateOf<SongQuizState?>(null) }

    var playbackPosMs by remember { mutableLongStateOf(0L) }
    var playbackIsPlaying by remember { mutableStateOf(false) }
    var guessRemainingSec by remember { mutableIntStateOf(SongGuessGameController.DEFAULT_GUESS_TIMEOUT_SEC) }
    var isPlayingContinuation by remember { mutableStateOf(false) }
    var isTrimDrawerExpanded by remember { mutableStateOf(false) }

    var scorePopupText by remember { mutableStateOf("") }
    var scorePopupTrigger by remember { mutableStateOf<Int?>(null) }
    var celebrationTrigger by remember { mutableStateOf<Int?>(null) }
    var songCeremonyBanner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var eventCounter by remember { mutableIntStateOf(0) }
    val animationSpeed = LocalGameAnimationSpeed.current

    var prepareRoundJob by remember { mutableStateOf<Job?>(null) }
    var prefetchNextJob by remember { mutableStateOf<Job?>(null) }

    val playbackManager = remember(appContext) {
        SongAudioPlaybackManager(
            context = appContext,
            onProgress = { pos, _, playing ->
                playbackPosMs = pos
                playbackIsPlaying = playing
            },
            onCutoffReached = {
                playbackIsPlaying = false
                activeController?.onClipCutoffReached()
                quizState = activeController?.state
            },
            onError = { msg ->
                playbackIsPlaying = false
                isBufferingAudio = false
                bufferingMessageFa = ""
                statusErrorFa = msg
            },
            onBufferingChanged = { buffering, msg ->
                isBufferingAudio = buffering
                bufferingMessageFa = msg
            }
        )
    }

    DisposableEffect(playbackManager) {
        onDispose {
            prepareRoundJob?.cancel()
            prefetchNextJob?.cancel()
            playbackManager.release()
        }
    }

    // Countdown timer while waiting for guess
    LaunchedEffect(quizState?.phase, quizState?.currentRound?.roundNumber) {
        val st = quizState ?: return@LaunchedEffect
        if (st.phase == SongQuizPhase.WAITING_GUESS) {
            guessRemainingSec = st.turnDurationSec
            while (guessRemainingSec > 0 && quizState?.phase == SongQuizPhase.WAITING_GUESS) {
                delay(1_000L)
                if (quizState?.phase == SongQuizPhase.WAITING_GUESS) {
                    guessRemainingSec--
                }
            }
            if (guessRemainingSec == 0 && quizState?.phase == SongQuizPhase.WAITING_GUESS) {
                activeController?.onGuessTimeout()
                quizState = activeController?.state
            }
        } else if (st.phase == SongQuizPhase.FINISHED) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    fun triggerScoreCelebration(points: Int) {
        eventCounter++
        scorePopupText = "+${PersianDigits.format(points)} امتیاز!"
        scorePopupTrigger = eventCounter
        celebrationTrigger = eventCounter
        if (!GamePacingConfig.instantForTests && animationsEnabled) {
            songCeremonyBanner = eventCounter to "حدس درست آهنگ!"
        }
    }

    LaunchedEffect(songCeremonyBanner?.first, animationSpeed) {
        val id = songCeremonyBanner?.first ?: return@LaunchedEffect
        if (GamePacingConfig.instantForTests || !animationsEnabled) {
            songCeremonyBanner = null
            return@LaunchedEffect
        }
        delay(animationSpeed.scaleDurationMs(1400).toLong().coerceAtLeast(400L))
        if (songCeremonyBanner?.first == id) {
            songCeremonyBanner = null
        }
    }

    fun launchSilentPrefetch(controller: SongGuessGameController) {
        prefetchNextJob?.cancel()
        val nextTrack = controller.peekNextRoundTrack() ?: return
        prefetchNextJob = scope.launch {
            try {
                if (nextTrack.sourceType == SongSourceType.ONLINE_PREVIEW) {
                    val cachedFile = SongAudioPlaybackManager.downloadToCacheIfNeeded(appContext, nextTrack)
                        ?: return@launch
                    val cachedHit = withContext(Dispatchers.IO) { analysisCache.getForTrack(nextTrack) }
                    val analysis = if (cachedHit != null) {
                        cachedHit.toAnalysis()
                    } else {
                        val analyzed = withContext(Dispatchers.Default) {
                            SongStructureAnalyzer.analyzeFile(
                                file = cachedFile,
                                knownDurationMs = nextTrack.durationMs,
                                lrc = nextTrack.parsedLrc
                            )
                        }
                        withContext(Dispatchers.IO) {
                            analysisCache.putForTrack(nextTrack.copy(durationMs = analyzed.durationMs), analyzed)
                            analysisCache.flush()
                        }
                        analyzed
                    }
                    controller.updateDeckTrack(nextTrack.copy(durationMs = analysis.durationMs, analysis = analysis))
                } else {
                    val cachedHit = withContext(Dispatchers.IO) { analysisCache.getForTrack(nextTrack) }
                    val enriched = if (nextTrack.artworkBytes != null && nextTrack.analysis != null) {
                        nextTrack
                    } else {
                        withContext(Dispatchers.IO) {
                            LocalMusicScanner.enrichTrackMetadata(appContext, nextTrack)
                        }
                    }
                    val analysis = when {
                        nextTrack.analysis != null -> nextTrack.analysis
                        cachedHit != null -> cachedHit.toAnalysis()
                        else -> {
                            val analyzed = withContext(Dispatchers.Default) {
                                SongStructureAnalyzer.analyzeUri(
                                    context = appContext,
                                    uri = enriched.audioUriOrUrl.toUri(),
                                    knownDurationMs = enriched.durationMs,
                                    lrc = enriched.parsedLrc
                                )
                            }
                            withContext(Dispatchers.IO) {
                                analysisCache.putForTrack(enriched.copy(durationMs = analyzed.durationMs), analyzed)
                                analysisCache.flush()
                            }
                            analyzed
                        }
                    }
                    val finalTrack = enriched.copy(durationMs = analysis.durationMs, analysis = analysis)
                    controller.updateDeckTrack(finalTrack)
                    localTracks = localTracks.map { if (it.audioUriOrUrl == finalTrack.audioUriOrUrl) finalTrack else it }
                }
            } catch (_: CancellationException) {
            } catch (_: Throwable) {
                // Silent prefetch failure is harmless; next round handles gracefully when opened
            }
        }
    }

    /**
     * تحلیل و آماده‌سازی تنبل فقط برای ۱ آهنگ دور جاری (و سپس پیش‌بارگذاری بی‌صدای دور بعد).
     */
    fun startRoundPlayback(controller: SongGuessGameController, roundState: SongQuizState) {
        prepareRoundJob?.cancel()
        prefetchNextJob?.cancel()

        val roundNumber = roundState.currentRound.roundNumber
        val track = roundState.currentRound.track
        statusErrorFa = null
        statusErrorEn = null
        isPlayingContinuation = false
        playbackPosMs = roundState.currentRound.clipStartMs

        prepareRoundJob = scope.launch {
            try {
                if (track.sourceType == SongSourceType.ONLINE_PREVIEW) {
                    isBufferingAudio = true
                    bufferingMessageFa = "در حال آماده‌سازی آهنگ..."
                    val cachedFile = SongAudioPlaybackManager.downloadToCacheIfNeeded(appContext, track)
                    if (activeController !== controller || activeController?.state?.currentRound?.roundNumber != roundNumber) {
                        return@launch
                    }
                    if (cachedFile == null) {
                        isBufferingAudio = false
                        bufferingMessageFa = ""
                        statusErrorFa = "دریافت آهنگ آنلاین انجام نشد. اتصال اینترنت را بررسی کنید."
                        return@launch
                    }

                    val existingAnalysis = track.analysis
                    val resolvedAnalysis = if (existingAnalysis != null) {
                        existingAnalysis
                    } else {
                        val hit = withContext(Dispatchers.IO) { analysisCache.getForTrack(track) }
                        if (hit != null) {
                            hit.toAnalysis()
                        } else {
                            val analyzed = withContext(Dispatchers.Default) {
                                SongStructureAnalyzer.analyzeFile(
                                    file = cachedFile,
                                    knownDurationMs = track.durationMs,
                                    lrc = track.parsedLrc
                                )
                            }
                            withContext(Dispatchers.IO) {
                                analysisCache.putForTrack(track.copy(durationMs = analyzed.durationMs), analyzed)
                                analysisCache.flush()
                            }
                            analyzed
                        }
                    }

                    if (activeController !== controller || activeController?.state?.currentRound?.roundNumber != roundNumber) {
                        return@launch
                    }
                    controller.applyCurrentRoundAnalysis(
                        updatedTrack = track.copy(durationMs = resolvedAnalysis.durationMs),
                        analysis = resolvedAnalysis
                    )
                    val refreshed = controller.state
                    quizState = refreshed
                    val r = refreshed.currentRound
                    playbackPosMs = r.clipStartMs
                    playbackManager.playClip(
                        track = r.track,
                        startMs = r.clipStartMs,
                        cutoffMs = r.cutoffMs,
                        stopAtCutoff = true
                    )
                    launchSilentPrefetch(controller)
                } else {
                    // Local device track: hit cache in 0ms or analyze ONLY this 1 track lazily
                    val hit = withContext(Dispatchers.IO) { analysisCache.getForTrack(track) }
                    val needsFullAnalysis = track.analysis == null && hit == null
                    if (needsFullAnalysis) {
                        isBufferingAudio = true
                        bufferingMessageFa = "در حال آماده‌سازی آهنگ..."
                    }

                    val enriched = if (track.artworkBytes != null && (track.parsedLrc != null || track.lrcUriString == null)) {
                        track
                    } else {
                        withContext(Dispatchers.IO) {
                            LocalMusicScanner.enrichTrackMetadata(appContext, track)
                        }
                    }
                    val resolvedAnalysis = when {
                        track.analysis != null -> track.analysis
                        hit != null -> hit.toAnalysis()
                        else -> {
                            val analyzed = withContext(Dispatchers.Default) {
                                SongStructureAnalyzer.analyzeUri(
                                    context = appContext,
                                    uri = enriched.audioUriOrUrl.toUri(),
                                    knownDurationMs = enriched.durationMs,
                                    lrc = enriched.parsedLrc
                                )
                            }
                            withContext(Dispatchers.IO) {
                                analysisCache.putForTrack(
                                    enriched.copy(durationMs = analyzed.durationMs),
                                    analyzed
                                )
                                analysisCache.flush()
                            }
                            analyzed
                        }
                    }

                    if (activeController !== controller || activeController?.state?.currentRound?.roundNumber != roundNumber) {
                        return@launch
                    }
                    val updatedTrack = enriched.copy(
                        durationMs = resolvedAnalysis.durationMs,
                        analysis = resolvedAnalysis
                    )
                    localTracks = localTracks.map {
                        if (it.audioUriOrUrl == updatedTrack.audioUriOrUrl) updatedTrack else it
                    }
                    controller.applyCurrentRoundAnalysis(updatedTrack, resolvedAnalysis)
                    val refreshed = controller.state
                    quizState = refreshed
                    val r = refreshed.currentRound
                    playbackPosMs = r.clipStartMs
                    playbackManager.playClip(
                        track = r.track,
                        startMs = r.clipStartMs,
                        cutoffMs = r.cutoffMs,
                        stopAtCutoff = true
                    )
                    launchSilentPrefetch(controller)
                }
            } catch (_: CancellationException) {
            } catch (_: Throwable) {
                if (activeController === controller) {
                    isBufferingAudio = false
                    bufferingMessageFa = ""
                    statusErrorFa = "خطا در آماده‌سازی آهنگ دور جاری."
                }
            }
        }
    }

    fun applyScannedLocalTracks(rawTracks: List<SongTrackItem>) {
        if (rawTracks.isEmpty()) {
            statusErrorFa = "هیچ فایل صوتی معتبری در این انتخاب پیدا نشد."
            statusErrorEn = "No valid audio files found in this selection."
            return
        }
        statusErrorFa = null
        statusErrorEn = null
        scope.launch {
            val hydrated = withContext(Dispatchers.IO) {
                analysisCache.applyCachedToTracks(rawTracks)
            }
            localTracks = hydrated
        }
    }

    fun performOnlineSearch(query: String, preset: SongPresetCategory? = null) {
        activePreset = preset
        statusErrorFa = null
        statusErrorEn = null
        isLoading = true
        scope.launch {
            val res = if (preset != null) {
                OnlineSongPreviewClient.searchPreset(preset)
            } else {
                OnlineSongPreviewClient.search(query)
            }
            when (res) {
                is OnlineSearchResult.Success -> {
                    onlineTracks = withContext(Dispatchers.IO) {
                        analysisCache.applyCachedToTracks(res.tracks)
                    }
                    onlineProviderLabel = res.providerName
                }
                is OnlineSearchResult.OfflineOrError -> {
                    onlineTracks = emptyList()
                    onlineProviderLabel = null
                    statusErrorFa = res.messageFa
                    statusErrorEn = res.messageEn
                }
            }
            isLoading = false
        }
    }

    val pickAudioFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {
                }
            }
            isLoading = true
            scope.launch {
                val scanned = withContext(Dispatchers.IO) {
                    LocalMusicScanner.scanPickedAudioUris(appContext, uris)
                }
                isLoading = false
                applyScannedLocalTracks(scanned)
            }
        }
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {
            }
            isLoading = true
            scope.launch {
                val scanned = withContext(Dispatchers.IO) {
                    LocalMusicScanner.scanFolderTree(appContext, treeUri)
                }
                isLoading = false
                applyScannedLocalTracks(scanned)
            }
        }
    }

    val pickManualLrcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { lrcUri ->
        if (lrcUri != null && localTracks.isNotEmpty()) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    LocalMusicScanner.readLrcText(appContext, lrcUri)
                }
                val parsed = text?.let { LrcLyricsParser.parse(it) }
                if (parsed == null) {
                    statusErrorFa = "فایل متن انتخاب‌شده معتبر نبود یا زمان‌بندی نداشت."
                    statusErrorEn = "The selected lyrics file is empty or has no LRC timestamps."
                } else {
                    val targetIdx = localTracks.indexOfFirst { it.parsedLrc == null }.takeIf { it >= 0 } ?: 0
                    val target = localTracks[targetIdx]
                    val updatedAnalysis = withContext(Dispatchers.Default) {
                        SongStructureAnalyzer.analyzeUri(
                            context = appContext,
                            uri = target.audioUriOrUrl.toUri(),
                            knownDurationMs = target.durationMs,
                            lrc = parsed
                        )
                    }
                    withContext(Dispatchers.IO) {
                        analysisCache.putForTrack(target, updatedAnalysis)
                        analysisCache.flush()
                    }
                    localTracks = localTracks.toMutableList().also {
                        it[targetIdx] = target.copy(
                            lrcUriString = lrcUri.toString(),
                            parsedLrc = parsed,
                            analysis = updatedAnalysis
                        )
                    }
                    statusErrorFa = null
                    statusErrorEn = null
                }
            }
        }
    }

    val handleBack: () -> Unit = {
        prepareRoundJob?.cancel()
        prefetchNextJob?.cancel()
        if (quizState != null) {
            playbackManager.pause()
            isBufferingAudio = false
            bufferingMessageFa = ""
            activeController = null
            quizState = null
            isTrimDrawerExpanded = false
        } else {
            playbackManager.release()
            onExit()
        }
    }
    BackHandler(onBack = handleBack)

    val activeTrackList = if (sourceType == SongSourceType.LOCAL_DEVICE) localTracks else onlineTracks

    StageSpotlightBackdrop(
        isPlaying = playbackIsPlaying,
        modifier = modifier
            .fillMaxSize()
            .testTag("song_guess_screen")
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = StageTextPrimary,
                        navigationIconContentColor = StageTextPrimary
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (quizState == null) "🎤 استیج حدس آهنگ — شعر یادت نره" else quizState!!.currentRound.challengeMode.labelFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = VinylGoldLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sourceType.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = StageTextSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = handleBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("song_guess_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = StageTextPrimary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            val currentQuiz = quizState
            if (currentQuiz == null) {
                // ── Setup & Music Picker Stage ─────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Glowing Source Switcher Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StageTogglePill(
                            text = "حافظه گوشی (آفلاین)",
                            icon = Icons.Filled.LibraryMusic,
                            selected = sourceType == SongSourceType.LOCAL_DEVICE,
                            accentColor = VinylTurquoise,
                            onClick = {
                                sourceType = SongSourceType.LOCAL_DEVICE
                                statusErrorFa = null
                                statusErrorEn = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("song_source_local_chip")
                        )
                        StageTogglePill(
                            text = "آنلاین ایرانی",
                            icon = Icons.Filled.Public,
                            selected = sourceType == SongSourceType.ONLINE_PREVIEW,
                            accentColor = VinylGold,
                            onClick = {
                                sourceType = SongSourceType.ONLINE_PREVIEW
                                statusErrorFa = null
                                statusErrorEn = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("song_source_online_chip")
                        )
                    }

                    // Source-specific Glass Stage Card
                    if (sourceType == SongSourceType.LOCAL_DEVICE) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = StageGlassCard.copy(alpha = 0.9f),
                            border = BorderStroke(1.5.dp, VinylTurquoise.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "انتخاب موسیقی از حافظه گوشی (فوق‌سریع و آفلاین)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StageTextPrimary
                                )
                                Text(
                                    text = "پشتیبانی بازگشتی از پوشه‌های بزرگ تا ۲٬۵۰۰ آهنگ با تمام فرمت‌ها. فقط آهنگ هر دور هنگام بازی تحلیل می‌شود!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StageTextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BeveledGameButton(
                                        text = "انتخاب آهنگ‌ها",
                                        icon = Icons.Filled.AudioFile,
                                        topColor = VinylTurquoise,
                                        bottomLipColor = Color(0xFF0E7490),
                                        contentColor = StageVoid,
                                        onClick = { pickAudioFilesLauncher.launch(arrayOf("audio/*")) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("song_pick_files_button")
                                    )
                                    BeveledGameButton(
                                        text = "انتخاب پوشه",
                                        icon = Icons.Filled.FolderOpen,
                                        topColor = StageViolet,
                                        bottomLipColor = Color(0xFF5B21B6),
                                        contentColor = Color.White,
                                        onClick = { pickFolderLauncher.launch(null) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("song_pick_folder_button")
                                    )
                                }
                                if (localTracks.isNotEmpty()) {
                                    Surface(
                                        onClick = { pickManualLrcLauncher.launch(arrayOf("*/*")) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = StageGlassCardAlt,
                                        border = BorderStroke(1.dp, VinylEmerald.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lyrics,
                                                contentDescription = null,
                                                tint = VinylEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "افزودن فایل متن همگام (.lrc / .txt) دستی",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = StageTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = StageGlassCard.copy(alpha = 0.9f),
                            border = BorderStroke(1.5.dp, VinylGold.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "آرشیو آنلاین آهنگ‌های کامل ایرانی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VinylGoldLight
                                )
                                Text(
                                    text = "یک سبک محبوب را انتخاب کنید یا نام خواننده را جستجو نمایید (بدون فیلتر از آرشیوهای ایرانی + fallback خودکار iTunes).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StageTextSecondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SongPresetCategory.entries.forEach { preset ->
                                        StageSelectChip(
                                            text = preset.labelFa,
                                            selected = activePreset == preset,
                                            accentColor = StageMagenta,
                                            onClick = {
                                                searchQuery = preset.labelFa
                                                performOnlineSearch(preset.query, preset)
                                            },
                                            modifier = Modifier.testTag("song_online_preset_${preset.id}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        label = { Text("نام خواننده یا آهنگ", color = StageTextSecondary) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = StageTextPrimary,
                                            unfocusedTextColor = StageTextPrimary,
                                            focusedBorderColor = VinylGold,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                            cursorColor = VinylGoldLight
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("song_online_search_input")
                                    )
                                    Surface(
                                        onClick = { performOnlineSearch(searchQuery) },
                                        enabled = !isLoading && searchQuery.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (!isLoading && searchQuery.isNotBlank()) VinylGold else Color(0xFF4B4466),
                                        contentColor = StageVoid,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .testTag("song_online_search_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Search, contentDescription = "جستجو")
                                        }
                                    }
                                }
                                if (onlineProviderLabel != null) {
                                    Text(
                                        text = "منبع: $onlineProviderLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VinylTurquoise
                                    )
                                }
                            }
                        }
                    }

                    // Scanning / Searching progress
                    if (isLoading) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StageGlassCardAlt.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, VinylTurquoise.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = VinylGold,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                    Text(
                                        text = if (sourceType == SongSourceType.LOCAL_DEVICE) {
                                            "در حال اسکن سریع پوشه موسیقی..."
                                        } else {
                                            "در حال دریافت فهرست آهنگ‌های ایرانی..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StageTextPrimary
                                    )
                                }
                                LinearProgressIndicator(
                                    color = VinylGold,
                                    trackColor = StageVoid,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Graceful bilingual error banner
                    if (!statusErrorFa.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF4C1227).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, VinylCrimson)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = Color(0xFFFDA4AF)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = statusErrorFa.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (!statusErrorEn.isNullOrBlank()) {
                                        Text(
                                            text = statusErrorEn.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Track Pool Summary Card
                    if (activeTrackList.isNotEmpty()) {
                        val cachedCount = activeTrackList.count { it.analysis != null }
                        val lrcCount = activeTrackList.count { it.lrcUriString != null || it.parsedLrc != null }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StageGlassCard.copy(alpha = 0.9f),
                            border = BorderStroke(1.5.dp, VinylEmerald.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🎵 ${PersianDigits.format(activeTrackList.size)} آهنگ آماده برای مسابقه!",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VinylEmerald
                                    )
                                    if (cachedCount > 0 || lrcCount > 0) {
                                        Text(
                                            text = buildString {
                                                if (cachedCount > 0) append("${PersianDigits.format(cachedCount)} کش‌شده")
                                                if (cachedCount > 0 && lrcCount > 0) append(" • ")
                                                if (lrcCount > 0) append("${PersianDigits.format(lrcCount)} LRC")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VinylGoldLight
                                        )
                                    }
                                }
                                activeTrackList.take(4).forEach { track ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = StageTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = track.artist,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StageTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (track.lrcUriString != null || track.parsedLrc != null) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = VinylEmerald.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "LRC",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = VinylEmerald,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (activeTrackList.size > 4) {
                                    Text(
                                        text = "و ${PersianDigits.format(activeTrackList.size - 4)} آهنگ دیگر آماده قرعه‌کشی...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StageTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Challenge Mode & Play Style Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = StageGlassCard.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نوع چالش مسابقه",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = VinylGoldLight
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SongChallengeMode.entries.forEach { mode ->
                                    StageSelectChip(
                                        text = mode.labelFa,
                                        selected = selectedMode == mode,
                                        accentColor = VinylGold,
                                        onClick = { selectedMode = mode },
                                        modifier = Modifier.testTag("song_challenge_${mode.wireCode}_chip")
                                    )
                                }
                            }
                            Text(
                                text = selectedMode.shortDescriptionFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = StageTextSecondary
                            )

                            Text(
                                text = "شیوه امتیازدهی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = VinylTurquoise
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SongPlayStyle.entries.forEach { style ->
                                    StageSelectChip(
                                        text = style.labelFa,
                                        selected = playStyle == style,
                                        accentColor = VinylTurquoise,
                                        onClick = { playStyle = style },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("song_play_style_${style.name.lowercase()}_chip")
                                    )
                                }
                            }

                            // Player Count + Carried-Over Pass-and-Play Roster Preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = VinylGoldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "بازیکنان",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StageTextPrimary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (playerCount > 1) {
                                                haptics.lightTap()
                                                playerCount--
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "کم کردن بازیکن", tint = StageTextPrimary)
                                    }
                                    Text(
                                        text = synBidiIsolate("${PersianDigits.format(playerCount)} نفر"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VinylGoldLight,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (playerCount < 10) {
                                                haptics.lightTap()
                                                playerCount++
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "افزودن بازیکن", tint = StageTextPrimary)
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                playerNames.take(playerCount).forEach { pName ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = StageGlassCardAlt,
                                        border = BorderStroke(1.dp, StageViolet.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = pName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = StageTextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Glossy 3D Golden Start Button
                    BeveledGameButton(
                        text = if (activeTrackList.isEmpty()) {
                            "ابتدا آهنگ انتخاب یا جستجو کنید"
                        } else {
                            "شروع مسابقه حدس آهنگ!"
                        },
                        icon = Icons.Filled.PlayArrow,
                        topColor = VinylGold,
                        bottomLipColor = VinylGoldDeep,
                        contentColor = StageVoid,
                        enabled = activeTrackList.isNotEmpty() && !isLoading,
                        onClick = {
                            val controller = SongGuessGameController(
                                trackPool = activeTrackList,
                                selectedMode = selectedMode,
                                playStyle = playStyle,
                                playerNames = playerNames.take(playerCount),
                                maxRounds = minOf(8, activeTrackList.size.coerceAtLeast(1))
                            )
                            activeController = controller
                            isTrimDrawerExpanded = false
                            val st = controller.state
                            quizState = st
                            startRoundPlayback(controller, st)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("song_start_quiz_button")
                    )
                }
            } else {
                // ── Live TV Music Game Show Stage ──────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (currentQuiz.phase == SongQuizPhase.FINISHED) {
                        SongQuizFinishedView(
                            state = currentQuiz,
                            onPlayAgain = {
                                val c = activeController ?: return@SongQuizFinishedView
                                c.restart()
                                isTrimDrawerExpanded = false
                                val st = c.state
                                quizState = st
                                startRoundPlayback(c, st)
                            },
                            onExit = {
                                prepareRoundJob?.cancel()
                                prefetchNextJob?.cancel()
                                playbackManager.release()
                                activeController = null
                                quizState = null
                                isTrimDrawerExpanded = false
                            }
                        )
                        if (animationsEnabled) {
                            ConfettiCannonOverlay(
                                active = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(5f)
                            )
                        }
                    } else {
                        val round = currentQuiz.currentRound
                        val isRevealed = currentQuiz.phase == SongQuizPhase.REVEAL
                        val isCutoffMode = round.challengeMode == SongChallengeMode.INTRO_FIRST_LINE ||
                            round.challengeMode == SongChallengeMode.PRE_CHORUS_HOOK
                        val remainingToCutoffMs = (round.cutoffMs - playbackPosMs).coerceAtLeast(0L)
                        val topScore = currentQuiz.players.maxOfOrNull { it.score } ?: 0

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .navigationBarsPadding(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top Scoreboard Ribbons with Leader Crown
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                currentQuiz.players.forEachIndexed { idx, p ->
                                    GameShowScoreRibbon(
                                        displayName = p.displayName,
                                        score = p.score,
                                        streak = p.streak,
                                        isActive = idx == currentQuiz.activePlayerIndex,
                                        isLeader = topScore > 0 && p.score == topScore
                                    )
                                }
                            }

                            // Golden TV Marquee Round Header
                            GameShowMarqueeHeader(
                                roundNumber = round.roundNumber,
                                totalRounds = round.totalRounds,
                                challengeTitleFa = round.challengeMode.labelFa,
                                isPlaying = playbackIsPlaying
                            )

                            if (currentQuiz.phase == SongQuizPhase.WAITING_GUESS) {
                                PulsingUrgentTimerBar(
                                    remainingSeconds = guessRemainingSec,
                                    totalSeconds = currentQuiz.turnDurationSec
                                )
                            }

                            // Centerpiece Vinyl Stage + Countdown Ring + Arcade Controls
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SpinningVinylDiscCard(
                                        track = round.track,
                                        isPlaying = playbackIsPlaying,
                                        revealAlbumArt = isRevealed,
                                        isBuffering = isBufferingAudio
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CutoffCountdownRing(
                                            remainingToCutoffMs = if (isPlayingContinuation) 0L else remainingToCutoffMs,
                                            clipDurationMs = round.clipDurationMs,
                                            isPlaying = playbackIsPlaying,
                                            isPausedAtCutoff = currentQuiz.phase == SongQuizPhase.WAITING_GUESS
                                        )
                                        PlaybackControlChipRow(
                                            isPlaying = playbackIsPlaying,
                                            isBuffering = isBufferingAudio,
                                            onPlayPause = {
                                                haptics.lightTap()
                                                if (playbackIsPlaying) {
                                                    playbackManager.pause()
                                                } else if (isPlayingContinuation || isRevealed) {
                                                    playbackManager.continueFromPosition(playbackPosMs, round.track)
                                                } else {
                                                    val c = activeController
                                                    if (c != null && round.track.analysis == null) {
                                                        startRoundPlayback(c, currentQuiz)
                                                    } else {
                                                        playbackManager.playClip(
                                                            track = round.track,
                                                            startMs = round.clipStartMs,
                                                            cutoffMs = round.cutoffMs,
                                                            stopAtCutoff = true
                                                        )
                                                    }
                                                }
                                            },
                                            onReplayClip = {
                                                haptics.lightTap()
                                                isPlayingContinuation = false
                                                val c = activeController
                                                c?.replayClip()
                                                val updated = c?.state
                                                quizState = updated
                                                if (c != null && updated != null && updated.currentRound.track.analysis == null) {
                                                    startRoundPlayback(c, updated)
                                                } else {
                                                    playbackManager.playClip(
                                                        track = round.track,
                                                        startMs = round.clipStartMs,
                                                        cutoffMs = round.cutoffMs,
                                                        stopAtCutoff = true
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }

                                ImpactBurstEffect(
                                    trigger = celebrationTrigger,
                                    style = ImpactBurstStyle.STARBURST,
                                    size = 128.dp
                                )
                            }

                            // Dancing Neon Equalizer Bar Strip
                            NeonEqualizerVisualizer(
                                isPlaying = playbackIsPlaying,
                                waveformPeaks = round.analysis.waveformPeaks
                            )

                            // Clear animated buffering label when downloading/preparing
                            if (isBufferingAudio && bufferingMessageFa.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = StageGlassCardAlt.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, VinylTurquoise.copy(alpha = 0.65f)),
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = VinylGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = bufferingMessageFa,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = VinylGoldLight
                                        )
                                    }
                                }
                            }

                            // Mystery / Reveal 3D Flip Card
                            SongAnswerRevealFlipCard(
                                isRevealed = isRevealed,
                                track = round.track,
                                promptLineFa = round.promptLineFa,
                                revealLyricLine = round.revealLyricLine
                            )

                            // Phase-specific Game Show Interactions
                            if (isCutoffMode && !isRevealed) {
                                BeveledGameButton(
                                    text = if (round.challengeMode == SongChallengeMode.INTRO_FIRST_LINE) {
                                        "پخش ادامه و بررسی جواب"
                                    } else {
                                        "ادامه آهنگ (پخش اوج!)"
                                    },
                                    icon = Icons.Filled.PlayArrow,
                                    topColor = VinylGold,
                                    bottomLipColor = VinylGoldDeep,
                                    contentColor = StageVoid,
                                    onClick = {
                                        isPlayingContinuation = true
                                        activeController?.revealAnswerForVerification()
                                        quizState = activeController?.state
                                        playbackManager.continueFromPosition(round.cutoffMs, round.track)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("song_continue_and_reveal_button")
                                )
                            } else if (!isCutoffMode && round.playStyle == SongPlayStyle.MULTIPLE_CHOICE) {
                                // Show chunky Kahoot-style 3D arcade answer tiles (and keep green/red reveal!)
                                ArcadeAnswerOptionList(
                                    options = round.options,
                                    correctOptionIndex = round.correctOptionIndex,
                                    selectedOptionIndex = round.selectedOptionIndex,
                                    isRevealed = isRevealed,
                                    onSelectOption = { idx ->
                                        val ok = activeController?.submitMultipleChoice(idx) ?: false
                                        val updated = activeController?.state
                                        quizState = updated
                                        playbackManager.pause()
                                        haptics.accentPulse()
                                        GameSfxSynthesizer.play(
                                            if (ok) GameSfxCue.COIN_GAIN else GameSfxCue.COIN_PAY
                                        )
                                        if (ok) {
                                            triggerScoreCelebration(updated?.currentRound?.pointsAwarded ?: 100)
                                        }
                                    }
                                )
                            } else if (!isRevealed) {
                                BeveledGameButton(
                                    text = "نمایش جواب و داوری میزبان",
                                    icon = Icons.Filled.CheckCircle,
                                    topColor = StageMagenta,
                                    bottomLipColor = StageMagentaDeep,
                                    contentColor = Color.White,
                                    onClick = {
                                        isPlayingContinuation = true
                                        activeController?.revealAnswerForVerification()
                                        quizState = activeController?.state
                                        playbackManager.continueFromPosition(round.cutoffMs, round.track)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("song_reveal_answer_button")
                                )
                            }

                            if (isRevealed) {
                                if (round.awardedPlayerId == null && round.answeredCorrectly == null) {
                                    Text(
                                        text = "امتیاز این دور را به چه کسی می‌دهید؟",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VinylGoldLight
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        currentQuiz.players.forEachIndexed { idx, p ->
                                            Surface(
                                                onClick = {
                                                    haptics.accentPulse()
                                                    activeController?.judgeAwardPointTo(idx)
                                                    val updated = activeController?.state
                                                    quizState = updated
                                                    GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                                                    triggerScoreCelebration(updated?.currentRound?.pointsAwarded ?: 100)
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = VinylEmerald,
                                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("song_award_player_$idx")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = "✓ ${p.displayName}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                haptics.lightTap()
                                                activeController?.judgeSkipRound()
                                                quizState = activeController?.state
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = StageGlassCardAlt,
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = "هیچ‌کس ندانست",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StageTextSecondary
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val wasCorrect = round.answeredCorrectly == true
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = (if (wasCorrect) VinylEmerald else VinylCrimson).copy(alpha = 0.2f),
                                        border = BorderStroke(1.5.dp, if (wasCorrect) VinylEmerald else VinylCrimson)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (wasCorrect) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                                contentDescription = null,
                                                tint = if (wasCorrect) VinylEmerald else Color(0xFFFDA4AF)
                                            )
                                            Text(
                                                text = if (wasCorrect) {
                                                    "آفرین! +${PersianDigits.format(round.pointsAwarded)} امتیاز ثبت شد 🎉"
                                                } else {
                                                    "اشکالی ندارد! در دور بعدی جبران کنید."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = StageTextPrimary
                                            )
                                        }
                                    }
                                }

                                BeveledGameButton(
                                    text = if (round.roundNumber >= round.totalRounds) {
                                        "مشاهده جدول پایانی"
                                    } else {
                                        "آهنگ بعدی"
                                    },
                                    icon = Icons.Filled.SkipNext,
                                    topColor = VinylTurquoise,
                                    bottomLipColor = Color(0xFF0E7490),
                                    contentColor = StageVoid,
                                    onClick = {
                                        val c = activeController ?: return@BeveledGameButton
                                        c.nextRound()
                                        isTrimDrawerExpanded = false
                                        val next = c.state
                                        quizState = next
                                        if (next.phase == SongQuizPhase.FINISHED) {
                                            prepareRoundJob?.cancel()
                                            prefetchNextJob?.cancel()
                                            playbackManager.pause()
                                        } else {
                                            startRoundPlayback(c, next)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("song_next_round_button")
                                )
                            }

                            // Collapsible Host Trim Drawer (collapsed by default!)
                            CollapsibleHostTrimDrawer(
                                expanded = isTrimDrawerExpanded,
                                onToggle = { isTrimDrawerExpanded = !isTrimDrawerExpanded },
                                analysis = round.analysis,
                                currentPositionMs = playbackPosMs,
                                clipStartMs = round.clipStartMs,
                                cutoffMs = round.cutoffMs,
                                isPlaying = playbackIsPlaying,
                                onNudgeCutoffMs = { delta ->
                                    haptics.lightTap()
                                    activeController?.nudgeCutoffMs(delta)
                                    quizState = activeController?.state
                                },
                                onSetCutoffFraction = { frac ->
                                    activeController?.setCutoffFraction(frac)
                                    quizState = activeController?.state
                                }
                            )

                            if (!statusErrorFa.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF4C1227).copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, VinylCrimson)
                                ) {
                                    Text(
                                        text = statusErrorFa.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    )
                                }
                            }
                        }

                        // Non-blocking ceremony banner for correct song guess
                        AnimatedVisibility(
                            visible = songCeremonyBanner != null,
                            enter = fadeIn() + slideInVertically { -it / 2 },
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                                .zIndex(7f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = VinylEmerald.copy(alpha = 0.96f),
                                border = BorderStroke(1.5.dp, VinylGoldLight),
                                modifier = Modifier.testTag("song_ceremony_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_song_vinyl_note),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = songCeremonyBanner?.second.orEmpty(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Rising +100 / +125 score celebration popup
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 64.dp)
                                .zIndex(6f),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            FloatingDeltaPopup(
                                text = scorePopupText,
                                trigger = scorePopupTrigger,
                                positive = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageTogglePill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor.copy(alpha = 0.24f) else StageGlassCard.copy(alpha = 0.78f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else Color.White.copy(alpha = 0.2f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else StageTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) StageTextPrimary else StageTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StageSelectChip(
    text: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor else StageGlassCardAlt.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else Color.White.copy(alpha = 0.22f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected && accentColor != StageMagenta) StageVoid else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SongQuizFinishedView(
    state: SongQuizState,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = SherSalonPalette.WalnutCard,
            border = BorderStroke(2.dp, synBrassBorderBrush())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    SherSalonPalette.BrassBright.copy(alpha = 0.42f),
                                    SherSalonPalette.BrassMid.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = SherSalonPalette.BrassBright,
                        modifier = Modifier.size(46.dp)
                    )
                }
                Text(
                    text = "پایان مسابقه حدس آهنگ!",
                    style = synTightTextStyle(MaterialTheme.typography.headlineSmall, 22.sp, 28.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = SherSalonPalette.BrassBright,
                    textAlign = TextAlign.Center
                )
                val winnersLabel = state.winners.joinToString("، ") { it.displayName }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SherSalonPalette.BrassMid.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, SherSalonPalette.BrassBright)
                ) {
                    Text(
                        text = "قهرمان: $winnersLabel",
                        style = synTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 20.sp),
                        color = SherSalonPalette.IvoryCream,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.leaderboard.forEachIndexed { idx, p ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (idx == 0) {
                                SherSalonPalette.VictoryMid
                            } else {
                                SherSalonPalette.WalnutCardInner
                            },
                            border = BorderStroke(
                                width = if (idx == 0) 2.dp else 1.dp,
                                color = if (idx == 0) {
                                    SherSalonPalette.BrassBright
                                } else {
                                    SherSalonPalette.BrassMid.copy(alpha = 0.35f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (idx == 0) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = SherSalonPalette.BrassBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            tint = VinylTurquoise,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "${synBidiIsolate(PersianDigits.format(idx + 1))}. ${p.displayName}",
                                        style = synTightTextStyle(MaterialTheme.typography.titleSmall, 14.sp, 18.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SherSalonPalette.IvoryCream
                                    )
                                }
                                Text(
                                    text = "${synBidiIsolate(PersianDigits.format(p.score))} امتیاز (${synBidiIsolate(PersianDigits.format(p.correctCount))} درست)",
                                    style = synTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 16.sp, tabularNums = true),
                                    color = if (idx == 0) SherSalonPalette.BrassBright else VinylTurquoise,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BeveledGameButton(
                        text = "دست دوباره",
                        icon = Icons.Filled.Replay,
                        topColor = SherSalonPalette.BrassBright,
                        bottomLipColor = SherSalonPalette.BrassDeep,
                        contentColor = SherSalonPalette.WalnutDeep,
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("song_play_again_button")
                    )
                    Surface(
                        onClick = onExit,
                        shape = RoundedCornerShape(14.dp),
                        color = SherSalonPalette.WalnutCardInner,
                        border = BorderStroke(1.5.dp, SherSalonPalette.BrassMid.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("song_exit_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "خروج",
                                style = synTightTextStyle(MaterialTheme.typography.labelLarge, 14.sp, 18.sp),
                                color = SherSalonPalette.IvoryCream,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
