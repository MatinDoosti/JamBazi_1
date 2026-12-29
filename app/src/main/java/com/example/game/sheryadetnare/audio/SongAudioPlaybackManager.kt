package com.example.game.sheryadetnare.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import androidx.core.net.toUri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * مدیر پخش صوتی کاملاً غیرمسدودکننده (Zero Main-Thread I/O / Zero Blocking MediaPlayer) با:
 * - اجرای تمام عملیات `MediaPlayer` (`setDataSource`, `reset`, `stop`, `release`, `seekTo`, `start`)
 *   روی دیسپچر سریالی تک‌رشته‌ای `Dispatchers.IO.limitedParallelism(1)`.
 * - دانلود ناهمگام آهنگ‌های آنلاین در `context.cacheDir/song_quiz_cache/` با پشتیبانی از لغو
 *   و نمایش وضعیت آماده‌سازی (`در حال آماده‌سازی آهنگ...`).
 * - استفاده انحصاری از `prepareAsync()` + `OnPreparedListener` + `seekTo(SEEK_CLOSEST)` +
 *   `OnSeekCompleteListener` تا اولین لمس پخش همیشه دقیقاً از `startMs` آغاز شود.
 * - شمارنده نسل (`generation`) برای جلوگیری از تداخل لمس‌های سریع Play / Replay / Next.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SongAudioPlaybackManager(
    private val context: Context,
    private val onProgress: (positionMs: Long, durationMs: Long, isPlaying: Boolean) -> Unit,
    private val onCutoffReached: () -> Unit,
    private val onError: (messageFa: String) -> Unit,
    private val onBufferingChanged: (isBuffering: Boolean, messageFa: String) -> Unit = { _, _ -> }
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mediaDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val mediaScope = CoroutineScope(SupervisorJob() + mediaDispatcher)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val generation = AtomicLong(0L)
    private val isReleased = AtomicBoolean(false)

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var preparedSourceKey: String? = null

    @Volatile
    private var isPrepared: Boolean = false

    @Volatile
    private var activeCutoffMs: Long? = null

    @Volatile
    private var notifyCutoffEnabled: Boolean = false

    private var activePrepJob: Job? = null
    private var cutoffWatcherJob: Job? = null
    private var seekFallbackJob: Job? = null

    fun playClip(
        track: SongTrackItem,
        startMs: Long,
        cutoffMs: Long?,
        stopAtCutoff: Boolean = true
    ) {
        if (isReleased.get()) return
        val gen = generation.incrementAndGet()
        activePrepJob?.cancel()
        cutoffWatcherJob?.cancel()
        seekFallbackJob?.cancel()

        val clampedStartMs = startMs.coerceAtLeast(0L)
        activeCutoffMs = cutoffMs
        notifyCutoffEnabled = stopAtCutoff && cutoffMs != null

        val sourceKey = track.audioUriOrUrl

        // Fast path: if already prepared on the serialized media thread, seek & start immediately
        if (mediaPlayer != null && preparedSourceKey == sourceKey && isPrepared) {
            activePrepJob = mediaScope.launch {
                if (gen != generation.get()) return@launch
                val player = mediaPlayer
                if (player != null && preparedSourceKey == sourceKey && isPrepared) {
                    seekAndStartLocked(
                        player = player,
                        gen = gen,
                        targetMs = clampedStartMs,
                        freshlyPrepared = false
                    )
                    return@launch
                }
                prepareAndPlayLocked(track, sourceKey, gen, clampedStartMs)
            }
            return
        }

        // For online tracks, download to local cache asynchronously first (never blocks main thread)
        if (track.sourceType == SongSourceType.ONLINE_PREVIEW) {
            notifyBuffering(true, "در حال آماده‌سازی آهنگ...")
            activePrepJob = ioScope.launch {
                try {
                    val cachedFile = downloadToCacheIfNeeded(context, track)
                    ensureActive()
                    if (gen != generation.get()) return@launch
                    if (cachedFile == null || !cachedFile.isFile || cachedFile.length() < MIN_VALID_AUDIO_BYTES) {
                        notifyBuffering(false, "")
                        notifyError("دریافت فایل صوتی آنلاین انجام نشد. اتصال اینترنت را بررسی کنید.")
                        return@launch
                    }
                    withContext(mediaDispatcher) {
                        if (gen != generation.get()) return@withContext
                        prepareAndPlayLocalFileLocked(
                            track = track,
                            sourceKey = sourceKey,
                            localFile = cachedFile,
                            gen = gen,
                            targetStartMs = clampedStartMs
                        )
                    }
                } catch (_: kotlinx.coroutines.CancellationException) {
                    // Normal cancellation on rapid skip / screen exit
                } catch (_: Throwable) {
                    if (gen == generation.get()) {
                        notifyBuffering(false, "")
                        notifyError("دریافت آهنگ آنلاین با خطا مواجه شد.")
                    }
                }
            }
        } else {
            notifyBuffering(true, "در حال آماده‌سازی آهنگ...")
            activePrepJob = mediaScope.launch {
                if (gen != generation.get()) return@launch
                prepareAndPlayLocked(track, sourceKey, gen, clampedStartMs)
            }
        }
    }

    /**
     * ادامه پخش از لحظه توقف هوشمند (برای بررسی پاسخ در حالت مقدمه بی‌کلام و قبل از اوج).
     */
    fun continueFromPosition(positionMs: Long, track: SongTrackItem) {
        playClip(
            track = track,
            startMs = positionMs.coerceAtLeast(0L),
            cutoffMs = null,
            stopAtCutoff = false
        )
    }

    fun pause() {
        if (isReleased.get()) return
        val gen = generation.incrementAndGet()
        activePrepJob?.cancel()
        cutoffWatcherJob?.cancel()
        seekFallbackJob?.cancel()
        notifyBuffering(false, "")

        mediaScope.launch {
            val mp = mediaPlayer ?: return@launch
            if (!isPrepared) {
                // If cancelled mid-prepare, release cleanly so it won't auto-start later
                if (gen == generation.get()) {
                    releaseCurrentLocked()
                }
                return@launch
            }
            try {
                if (mp.isPlaying) {
                    mp.pause()
                }
                val pos = safePositionMs(mp)
                val dur = safeDurationMs(mp)
                notifyProgress(pos, dur, false)
            } catch (_: Throwable) {
                notifyProgress(0L, 1L, false)
            }
        }
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        generation.incrementAndGet()
        activePrepJob?.cancel()
        cutoffWatcherJob?.cancel()
        seekFallbackJob?.cancel()
        activePrepJob = null
        cutoffWatcherJob = null
        seekFallbackJob = null
        activeCutoffMs = null
        notifyCutoffEnabled = false
        mainHandler.removeCallbacksAndMessages(null)
        ioScope.cancel()

        mediaScope.launch {
            releaseCurrentLocked()
        }.invokeOnCompletion {
            mediaScope.cancel()
        }
    }

    private suspend fun prepareAndPlayLocked(
        track: SongTrackItem,
        sourceKey: String,
        gen: Long,
        targetStartMs: Long
    ) {
        if (gen != generation.get()) return
        if (track.sourceType == SongSourceType.ONLINE_PREVIEW) {
            val cached = withContext(Dispatchers.IO) {
                downloadToCacheIfNeeded(context, track)
            }
            if (gen != generation.get()) return
            if (cached == null) {
                notifyBuffering(false, "")
                notifyError("دسترسی به فایل آنلاین ممکن نیست.")
                return
            }
            prepareAndPlayLocalFileLocked(track, sourceKey, cached, gen, targetStartMs)
            return
        }

        releaseCurrentLocked()
        if (gen != generation.get()) return

        val mp = createConfiguredPlayer(track, sourceKey, gen, targetStartMs, cachedFileOnError = null)
        mediaPlayer = mp
        preparedSourceKey = sourceKey
        isPrepared = false

        try {
            mp.setDataSource(context, sourceKey.toUri())
            mp.prepareAsync()
        } catch (_: Throwable) {
            if (gen == generation.get()) {
                releaseCurrentLocked()
                notifyBuffering(false, "")
                notifyError("فایل صوتی قابل خواندن نیست.")
            }
        }
    }

    private fun prepareAndPlayLocalFileLocked(
        track: SongTrackItem,
        sourceKey: String,
        localFile: File,
        gen: Long,
        targetStartMs: Long
    ) {
        if (gen != generation.get()) return
        releaseCurrentLocked()
        if (gen != generation.get()) return

        val mp = createConfiguredPlayer(track, sourceKey, gen, targetStartMs, cachedFileOnError = localFile)
        mediaPlayer = mp
        preparedSourceKey = sourceKey
        isPrepared = false

        try {
            FileInputStream(localFile).use { fis ->
                mp.setDataSource(fis.fd)
            }
            mp.prepareAsync()
        } catch (_: Throwable) {
            if (gen == generation.get()) {
                releaseCurrentLocked()
                try {
                    localFile.delete()
                } catch (_: Throwable) {
                }
                notifyBuffering(false, "")
                notifyError("فایل صوتی دانلودشده قابل پخش نبود.")
            }
        }
    }

    private fun createConfiguredPlayer(
        track: SongTrackItem,
        sourceKey: String,
        gen: Long,
        targetStartMs: Long,
        cachedFileOnError: File?
    ): MediaPlayer {
        return MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { player ->
                mediaScope.launch {
                    if (gen != generation.get() || player !== mediaPlayer || preparedSourceKey != sourceKey) {
                        return@launch
                    }
                    isPrepared = true
                    seekAndStartLocked(
                        player = player,
                        gen = gen,
                        targetMs = targetStartMs,
                        freshlyPrepared = true
                    )
                }
            }
            setOnCompletionListener { player ->
                mediaScope.launch {
                    if (gen != generation.get() || player !== mediaPlayer) return@launch
                    cutoffWatcherJob?.cancel()
                    val dur = safeDurationMs(player)
                    notifyBuffering(false, "")
                    notifyProgress(dur, dur, false)
                    if (notifyCutoffEnabled) {
                        notifyCutoffEnabled = false
                        notifyCutoffReached()
                    }
                }
            }
            setOnErrorListener { player, _, _ ->
                mediaScope.launch {
                    if (gen != generation.get() || player !== mediaPlayer) return@launch
                    cutoffWatcherJob?.cancel()
                    seekFallbackJob?.cancel()
                    releaseCurrentLocked()
                    // Remove corrupt cached file so retry downloads cleanly
                    if (cachedFileOnError != null && track.sourceType == SongSourceType.ONLINE_PREVIEW) {
                        try {
                            cachedFileOnError.delete()
                        } catch (_: Throwable) {
                        }
                    }
                    notifyBuffering(false, "")
                    notifyError(
                        if (track.sourceType == SongSourceType.ONLINE_PREVIEW) {
                            "پخش آنلاین انجام نشد. اتصال اینترنت را بررسی کنید."
                        } else {
                            "پخش این فایل صوتی با خطا مواجه شد."
                        }
                    )
                }
                true
            }
        }
    }

    private fun seekAndStartLocked(
        player: MediaPlayer,
        gen: Long,
        targetMs: Long,
        freshlyPrepared: Boolean
    ) {
        if (gen != generation.get() || player !== mediaPlayer) return
        val dur = safeDurationMs(player)
        val safePos = targetMs.coerceIn(0L, (dur - 250L).coerceAtLeast(0L))
        val startInvoked = AtomicBoolean(false)

        val invokeStartOnce: () -> Unit = {
            mediaScope.launch {
                if (gen != generation.get() || player !== mediaPlayer) return@launch
                if (!startInvoked.compareAndSet(false, true)) return@launch
                seekFallbackJob?.cancel()
                try {
                    player.start()
                    val startWallMs = SystemClock.elapsedRealtime()
                    notifyBuffering(false, "")
                    notifyProgress(safePos, dur, true)
                    startCutoffWatcher(
                        player = player,
                        gen = gen,
                        expectedStartMs = safePos,
                        durationMs = dur,
                        startWallMs = startWallMs
                    )
                } catch (_: Throwable) {
                    notifyBuffering(false, "")
                    notifyError("خطا در شروع پخش صدا.")
                }
            }
        }

        if (freshlyPrepared && safePos <= 50L) {
            invokeStartOnce()
            return
        }

        player.setOnSeekCompleteListener { seekPlayer ->
            if (gen == generation.get() && seekPlayer === player) {
                invokeStartOnce()
            }
        }

        try {
            seekCompat(player, safePos)
            // OEM safety net: if a buggy decoder drops OnSeekComplete, trigger start after 650ms
            seekFallbackJob?.cancel()
            seekFallbackJob = mediaScope.launch {
                delay(SEEK_COMPLETE_FALLBACK_MS)
                if (gen == generation.get() && player === mediaPlayer && !startInvoked.get()) {
                    invokeStartOnce()
                }
            }
        } catch (_: Throwable) {
            invokeStartOnce()
        }
    }

    private fun startCutoffWatcher(
        player: MediaPlayer,
        gen: Long,
        expectedStartMs: Long,
        durationMs: Long,
        startWallMs: Long
    ) {
        cutoffWatcherJob?.cancel()
        cutoffWatcherJob = mediaScope.launch {
            var settledNearStart = expectedStartMs <= 500L
            while (isActive && gen == generation.get() && player === mediaPlayer && isPrepared) {
                val playing = try {
                    player.isPlaying
                } catch (_: Throwable) {
                    false
                }
                val pos = safePositionMs(player)
                val dur = safeDurationMs(player).coerceAtLeast(durationMs)
                val elapsedWall = SystemClock.elapsedRealtime() - startWallMs

                if (!settledNearStart && (pos >= expectedStartMs - 1_500L || elapsedWall >= 250L)) {
                    settledNearStart = true
                }

                notifyProgress(pos, dur, playing)

                val cutoff = activeCutoffMs
                if (playing && notifyCutoffEnabled && cutoff != null && settledNearStart && pos >= cutoff) {
                    try {
                        player.pause()
                    } catch (_: Throwable) {
                    }
                    notifyCutoffEnabled = false
                    notifyProgress(cutoff, dur, false)
                    notifyCutoffReached()
                    return@launch
                }

                if (!playing && elapsedWall >= 350L) {
                    return@launch
                }
                delay(PROGRESS_POLL_INTERVAL_MS)
            }
        }
    }

    private fun releaseCurrentLocked() {
        isPrepared = false
        preparedSourceKey = null
        val old = mediaPlayer
        mediaPlayer = null
        if (old != null) {
            try {
                old.setOnPreparedListener(null)
                old.setOnSeekCompleteListener(null)
                old.setOnCompletionListener(null)
                old.setOnErrorListener(null)
            } catch (_: Throwable) {
            }
            try {
                old.stop()
            } catch (_: Throwable) {
            }
            try {
                old.reset()
            } catch (_: Throwable) {
            }
            try {
                old.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun seekCompat(player: MediaPlayer, targetMs: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            player.seekTo(targetMs, MediaPlayer.SEEK_CLOSEST)
        } else {
            player.seekTo(targetMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        }
    }

    private fun safePositionMs(player: MediaPlayer): Long = try {
        player.currentPosition.toLong().coerceAtLeast(0L)
    } catch (_: Throwable) {
        0L
    }

    private fun safeDurationMs(player: MediaPlayer): Long = try {
        player.duration.toLong().coerceAtLeast(1L)
    } catch (_: Throwable) {
        1L
    }

    private fun notifyProgress(positionMs: Long, durationMs: Long, isPlaying: Boolean) {
        if (isReleased.get()) return
        mainHandler.post { if (!isReleased.get()) onProgress(positionMs, durationMs, isPlaying) }
    }

    private fun notifyCutoffReached() {
        if (isReleased.get()) return
        mainHandler.post { if (!isReleased.get()) onCutoffReached() }
    }

    private fun notifyError(messageFa: String) {
        if (isReleased.get()) return
        mainHandler.post { if (!isReleased.get()) onError(messageFa) }
    }

    private fun notifyBuffering(isBuffering: Boolean, messageFa: String) {
        if (isReleased.get()) return
        mainHandler.post { if (!isReleased.get()) onBufferingChanged(isBuffering, messageFa) }
    }

    companion object {
        const val CACHE_DIR_NAME = "song_quiz_cache"
        private const val PROGRESS_POLL_INTERVAL_MS = 55L
        private const val SEEK_COMPLETE_FALLBACK_MS = 650L
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 12_000
        private const val MAX_REDIRECTS = 4
        private const val MIN_VALID_AUDIO_BYTES = 16L * 1024L
        private const val MAX_DOWNLOAD_BYTES = 10L * 1024L * 1024L
        private const val MAX_CACHE_TOTAL_BYTES = 75L * 1024L * 1024L
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        fun getCacheDir(context: Context): File =
            File(context.applicationContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }

        internal fun isAllowedDownloadUrl(url: String): Boolean {
            return try {
                val parsed = URL(url.trim())
                val protocol = parsed.protocol.lowercase(Locale.US)
                (protocol == "http" || protocol == "https") && !parsed.host.isNullOrBlank()
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * دانلود ناهمگام فایل صوتی آنلاین به `context.cacheDir/song_quiz_cache/` با پشتیبانی از لغو،
         * جلوگیری از فایل ناقص و پاک‌سازی خودکار کش قدیمی.
         */
        suspend fun downloadToCacheIfNeeded(context: Context, track: SongTrackItem): File? {
            if (track.sourceType != SongSourceType.ONLINE_PREVIEW) return null
            val urlStr = track.audioUriOrUrl.trim()
            if (!isAllowedDownloadUrl(urlStr)) return null
            return withContext(Dispatchers.IO) {
                val cacheDir = getCacheDir(context)
                val targetFile = File(cacheDir, buildCacheFileName(urlStr))
                if (targetFile.isFile && targetFile.length() >= MIN_VALID_AUDIO_BYTES) {
                    targetFile.setLastModified(System.currentTimeMillis())
                    return@withContext targetFile
                }

                val candidateUrls = buildList {
                    add(urlStr)
                    if (urlStr.startsWith("http://", ignoreCase = true)) {
                        add("https://" + urlStr.removePrefix("http://"))
                    }
                }

                for (candidate in candidateUrls) {
                    currentCoroutineContext().ensureActive()
                    val downloaded = downloadSingleUrl(candidate, cacheDir, targetFile)
                    if (downloaded != null) {
                        pruneCacheIfNeeded(cacheDir)
                        return@withContext downloaded
                    }
                }
                null
            }
        }

        private suspend fun downloadSingleUrl(
            initialUrl: String,
            cacheDir: File,
            targetFile: File
        ): File? {
            if (!isAllowedDownloadUrl(initialUrl)) return null
            var currentUrl = initialUrl
            var connection: HttpURLConnection? = null
            val tmpFile = File(cacheDir, "${targetFile.name}.${System.nanoTime()}.tmp")
            return try {
                repeat(MAX_REDIRECTS) {
                    currentCoroutineContext().ensureActive()
                    if (!isAllowedDownloadUrl(currentUrl)) return null
                    val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", BROWSER_USER_AGENT)
                        setRequestProperty("Accept", "audio/*,*/*;q=0.8")
                    }
                    connection = conn
                    val code = conn.responseCode
                    currentCoroutineContext().ensureActive()
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")?.trim()
                        conn.disconnect()
                        connection = null
                        if (location.isNullOrEmpty()) return null
                        val resolved = URL(URL(currentUrl), location).toString()
                        if (!isAllowedDownloadUrl(resolved)) return null
                        currentUrl = resolved
                    } else if (code in 200..299) {
                        val contentType = conn.contentType.orEmpty().lowercase(Locale.US)
                        if (contentType.contains("text/html")) {
                            return null
                        }
                        var totalRead = 0L
                        val buf = ByteArray(16 * 1024)
                        var firstChunkChecked = false
                        conn.inputStream.use { input ->
                            FileOutputStream(tmpFile).use { output ->
                                while (totalRead < MAX_DOWNLOAD_BYTES) {
                                    currentCoroutineContext().ensureActive()
                                    val toRead = minOf(buf.size.toLong(), MAX_DOWNLOAD_BYTES - totalRead).toInt()
                                    val read = input.read(buf, 0, toRead)
                                    if (read <= 0) break
                                    if (!firstChunkChecked && read >= 12) {
                                        firstChunkChecked = true
                                        val head = String(buf, 0, minOf(read, 64), Charsets.ISO_8859_1)
                                            .trimStart()
                                            .lowercase(Locale.US)
                                        if (head.startsWith("<!doc") || head.startsWith("<html")) {
                                            return null
                                        }
                                    }
                                    output.write(buf, 0, read)
                                    totalRead += read
                                }
                                output.flush()
                            }
                        }
                        if (totalRead < MIN_VALID_AUDIO_BYTES) {
                            tmpFile.delete()
                            return null
                        }
                        if (targetFile.exists()) targetFile.delete()
                        if (!tmpFile.renameTo(targetFile)) {
                            tmpFile.copyTo(targetFile, overwrite = true)
                            tmpFile.delete()
                        }
                        return targetFile
                    } else {
                        return null
                    }
                }
                null
            } catch (ce: kotlinx.coroutines.CancellationException) {
                tmpFile.delete()
                throw ce
            } catch (_: Throwable) {
                tmpFile.delete()
                null
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Throwable) {
                }
                if (tmpFile.exists() && tmpFile != targetFile) {
                    try {
                        tmpFile.delete()
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        private fun buildCacheFileName(url: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(url.toByteArray(Charsets.UTF_8))
            val hex = digest.take(10).joinToString("") { "%02x".format(it) }
            val ext = url.substringBefore('?').substringAfterLast('.', "mp3")
                .lowercase(Locale.US)
                .takeIf { it in setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac") }
                ?: "mp3"
            return "song_$hex.$ext"
        }

        private fun pruneCacheIfNeeded(cacheDir: File) {
            try {
                val files = cacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
                var totalSize = files.sumOf { it.length() }
                if (totalSize <= MAX_CACHE_TOTAL_BYTES) return
                files.sortedBy { it.lastModified() }.forEach { f ->
                    if (totalSize <= MAX_CACHE_TOTAL_BYTES * 0.75) return
                    val len = f.length()
                    if (f.delete()) totalSize -= len
                }
            } catch (_: Throwable) {
            }
        }
    }
}
