package com.example.game.sheryadetnare.audio

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * فازهای یک مسابقه «حدس آهنگ».
 */
enum class SongQuizPhase {
    PLAYING_CLIP,
    WAITING_GUESS,
    REVEAL,
    FINISHED
}

/**
 * اطلاعات امتیازدهی هر بازیکن در حالت حدس آهنگ.
 */
data class SongQuizPlayerScore(
    val id: String,
    val displayName: String,
    val score: Int = 0,
    val correctCount: Int = 0,
    val streak: Int = 0
)

/**
 * اطلاعات کامل یک دور (راند) از مسابقه حدس آهنگ.
 */
data class SongQuizRound(
    val roundNumber: Int,
    val totalRounds: Int,
    val track: SongTrackItem,
    val challengeMode: SongChallengeMode,
    val playStyle: SongPlayStyle,
    val clipStartMs: Long,
    val cutoffMs: Long,
    val analysis: SongStructureAnalysis,
    val options: List<String>,
    val correctOptionIndex: Int,
    val promptLineFa: String,
    val promptLineEn: String,
    val revealTitleFa: String,
    val revealLyricLine: String?,
    val trimOffsetMs: Long = 0L,
    val selectedOptionIndex: Int? = null,
    val answeredCorrectly: Boolean? = null,
    val awardedPlayerId: String? = null,
    val pointsAwarded: Int = 0
) {
    val clipDurationMs: Long
        get() = max(1_000L, cutoffMs - clipStartMs)
}

/**
 * وضعیت تغییرناپذیر (Immutable) کنترلر حدس آهنگ.
 */
data class SongQuizState(
    val phase: SongQuizPhase,
    val selectedMode: SongChallengeMode,
    val playStyle: SongPlayStyle,
    val players: List<SongQuizPlayerScore>,
    val activePlayerIndex: Int,
    val currentRound: SongQuizRound,
    val completedRounds: List<SongQuizRound> = emptyList(),
    val turnDurationSec: Int = SongGuessGameController.DEFAULT_GUESS_TIMEOUT_SEC
) {
    val activePlayer: SongQuizPlayerScore?
        get() = players.getOrNull(activePlayerIndex)

    val leaderboard: List<SongQuizPlayerScore>
        get() = players.sortedByDescending { it.score }

    val winners: List<SongQuizPlayerScore>
        get() {
            val top = players.maxOfOrNull { it.score } ?: return emptyList()
            return players.filter { it.score == top }
        }
}

/**
 * موتور دورمحور و کاملاً قابل تست بازی «حدس آهنگ» در «شعر یادت نره».
 * Supports 4 challenge modes (plus Mixed), smart intro/pre-chorus cutoffs, host DJ trim nudging,
 * 4-option multiple choice generation, and Party Buzz/Judge scoring.
 */
class SongGuessGameController(
    private val trackPool: List<SongTrackItem>,
    private val selectedMode: SongChallengeMode,
    private val playStyle: SongPlayStyle,
    playerNames: List<String>,
    private val maxRounds: Int = min(DEFAULT_ROUNDS, max(1, trackPool.size)),
    private val turnDurationSec: Int = DEFAULT_GUESS_TIMEOUT_SEC,
    private val random: Random = Random(System.currentTimeMillis())
) {
    companion object {
        const val DEFAULT_ROUNDS = 8
        const val DEFAULT_GUESS_TIMEOUT_SEC = 20
        const val HIGHLIGHT_CLIP_DURATION_MS = 12_000L
        const val PRE_CHORUS_LEAD_MS = 9_000L
        const val BASE_POINTS = 100
        const val STREAK_BONUS = 25
        const val MIN_CUTOFF_MS = 2_000L
        const val TRIM_STEP_MS = 2_000L

        private val CONCRETE_MODES = listOf(
            SongChallengeMode.GUESS_SINGER,
            SongChallengeMode.GUESS_TITLE,
            SongChallengeMode.INTRO_FIRST_LINE,
            SongChallengeMode.PRE_CHORUS_HOOK
        )

        private val FALLBACK_ARTISTS = listOf(
            "همایون شجریان",
            "ابی",
            "محسن چاوشی",
            "سیروان خسروی",
            "فرهاد مهراد",
            "گوگوش",
            "شادمهر عقیلی",
            "رضا صادقی"
        )

        private val FALLBACK_TITLES = listOf(
            "خلیج فارس",
            "بوی گندم",
            "پریزاد",
            "شب کوک",
            "باران",
            "گل پونه",
            "تصویر رؤیا",
            "سفر به دیار عشق"
        )
    }

    private val players: MutableList<SongQuizPlayerScore> =
        playerNames.map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("بازیکن ۱") }
            .mapIndexed { idx, name -> SongQuizPlayerScore(id = "p_$idx", displayName = name) }
            .toMutableList()

    private val orderedDeck: MutableList<SongTrackItem>
    private val plannedTotalRounds: Int
    private val completedRounds = mutableListOf<SongQuizRound>()

    private var roundIndex = 0
    private var activePlayerIndex = 0
    private var phase: SongQuizPhase = SongQuizPhase.PLAYING_CLIP
    private var currentRound: SongQuizRound

    init {
        require(trackPool.isNotEmpty()) { "trackPool must not be empty" }
        orderedDeck = buildDeck().toMutableList()
        plannedTotalRounds = maxRounds.coerceIn(1, max(1, orderedDeck.size))
        currentRound = buildRound(0)
    }

    val state: SongQuizState
        get() = SongQuizState(
            phase = phase,
            selectedMode = selectedMode,
            playStyle = playStyle,
            players = players.toList(),
            activePlayerIndex = activePlayerIndex,
            currentRound = currentRound,
            completedRounds = completedRounds.toList(),
            turnDurationSec = turnDurationSec
        )

    /**
     * نگاهی به آهنگ دور بعدی برای پیش‌بارگذاری و تحلیل تنبل در پس‌زمینه.
     */
    fun peekNextRoundTrack(): SongTrackItem? {
        if (roundIndex + 1 >= plannedTotalRounds) return null
        return orderedDeck.getOrNull((roundIndex + 1) % orderedDeck.size)
    }

    /**
     * به‌روزرسانی فراداده‌ها و تحلیل ساختار صوتی یک آهنگ داخل عرشه (مثلاً پس از prefetch).
     */
    fun updateDeckTrack(updated: SongTrackItem) {
        for (i in orderedDeck.indices) {
            if (orderedDeck[i].id == updated.id || orderedDeck[i].audioUriOrUrl == updated.audioUriOrUrl) {
                orderedDeck[i] = updated
            }
        }
    }

    /**
     * اعمال تحلیل صوتی و فراداده‌های جدید روی دور جاری (بدون از بین بردن تنظیم دستی میزبان).
     */
    fun applyCurrentRoundAnalysis(updatedTrack: SongTrackItem, analysis: SongStructureAnalysis) {
        if (phase == SongQuizPhase.FINISHED) return
        val deckTrack = updatedTrack.copy(analysis = analysis)
        updateDeckTrack(deckTrack)
        if (currentRound.track.id != updatedTrack.id && currentRound.track.audioUriOrUrl != updatedTrack.audioUriOrUrl) {
            return
        }
        val safeDuration = max(analysis.durationMs, 10_000L)
        val (newStart, newCutoff) = if (currentRound.trimOffsetMs == 0L) {
            computeClipBounds(currentRound.challengeMode, analysis, safeDuration)
        } else {
            val clampedCutoff = currentRound.cutoffMs.coerceIn(MIN_CUTOFF_MS, max(MIN_CUTOFF_MS, safeDuration - 1_000L))
            currentRound.clipStartMs.coerceAtMost(clampedCutoff - 1_000L).coerceAtLeast(0L) to clampedCutoff
        }
        val metadataChanged = updatedTrack.title != currentRound.track.title ||
            updatedTrack.artist != currentRound.track.artist
        val (options, correctIdx) = if (
            metadataChanged &&
            phase == SongQuizPhase.PLAYING_CLIP &&
            currentRound.selectedOptionIndex == null
        ) {
            buildOptions(currentRound.challengeMode, deckTrack)
        } else {
            currentRound.options to currentRound.correctOptionIndex
        }
        val revealTitle = when (currentRound.challengeMode) {
            SongChallengeMode.GUESS_SINGER -> "خواننده: ${deckTrack.artist}"
            SongChallengeMode.GUESS_TITLE -> "نام آهنگ: ${deckTrack.title}"
            SongChallengeMode.INTRO_FIRST_LINE -> currentRound.revealTitleFa
            SongChallengeMode.PRE_CHORUS_HOOK -> currentRound.revealTitleFa
            SongChallengeMode.MIXED -> currentRound.revealTitleFa
        }
        val lyricReveal = when (currentRound.challengeMode) {
            SongChallengeMode.PRE_CHORUS_HOOK -> deckTrack.parsedLrc?.chorusLyricText ?: deckTrack.parsedLrc?.firstLyricText
            else -> deckTrack.parsedLrc?.firstLyricText
        } ?: currentRound.revealLyricLine

        currentRound = currentRound.copy(
            track = deckTrack,
            analysis = analysis,
            clipStartMs = newStart,
            cutoffMs = newCutoff,
            options = options,
            correctOptionIndex = correctIdx,
            revealTitleFa = revealTitle,
            revealLyricLine = lyricReveal
        )
    }

    /**
     * زمانی که کلیپ به نقطه توقف هوشمند می‌رسد فراخوانی می‌شود.
     */
    fun onClipCutoffReached() {
        if (phase == SongQuizPhase.PLAYING_CLIP) {
            phase = SongQuizPhase.WAITING_GUESS
        }
    }

    /**
     * بازپخش مجدد کلیپ دور جاری از ابتدای برش.
     */
    fun replayClip() {
        if (phase == SongQuizPhase.WAITING_GUESS || phase == SongQuizPhase.PLAYING_CLIP) {
            phase = SongQuizPhase.PLAYING_CLIP
        }
    }

    /**
     * کنترل هوشمند دی‌جی/میزبان: جابه‌جایی نقطه توقف با گام `-۲ ثانیه` / `+۲ ثانیه`.
     */
    fun nudgeCutoffMs(deltaMs: Long) {
        if (phase == SongQuizPhase.FINISHED) return
        val maxCutoff = max(MIN_CUTOFF_MS, currentRound.analysis.durationMs - 1_000L)
        val newCutoff = (currentRound.cutoffMs + deltaMs).coerceIn(MIN_CUTOFF_MS, maxCutoff)
        val newStart = when (currentRound.challengeMode) {
            SongChallengeMode.INTRO_FIRST_LINE -> 0L
            SongChallengeMode.PRE_CHORUS_HOOK -> max(0L, newCutoff - PRE_CHORUS_LEAD_MS)
            SongChallengeMode.GUESS_SINGER,
            SongChallengeMode.GUESS_TITLE,
            SongChallengeMode.MIXED -> {
                val desiredStart = max(0L, newCutoff - HIGHLIGHT_CLIP_DURATION_MS)
                min(desiredStart, max(0L, newCutoff - 1_000L))
            }
        }
        val actualDelta = newCutoff - currentRound.cutoffMs
        currentRound = currentRound.copy(
            clipStartMs = newStart,
            cutoffMs = newCutoff,
            trimOffsetMs = currentRound.trimOffsetMs + actualDelta
        )
    }

    /**
     * تنظیم مستقیم نقطه توقف بر اساس موقعیت لمس روی نمودار موج ۴۸ میله‌ای (`0f..1f`).
     */
    fun setCutoffFraction(fraction: Float) {
        if (phase == SongQuizPhase.FINISHED) return
        val clamped = fraction.coerceIn(0.05f, 0.96f)
        val targetMs = (currentRound.analysis.durationMs * clamped).toLong()
        nudgeCutoffMs(targetMs - currentRound.cutoffMs)
    }

    /**
     * ثبت پاسخ در حالت ۴گزینه‌ای.
     */
    fun submitMultipleChoice(optionIndex: Int): Boolean {
        if (phase != SongQuizPhase.PLAYING_CLIP && phase != SongQuizPhase.WAITING_GUESS) return false
        if (optionIndex !in currentRound.options.indices) return false

        val isCorrect = optionIndex == currentRound.correctOptionIndex
        val active = players[activePlayerIndex]
        val newStreak = if (isCorrect) active.streak + 1 else 0
        val bonus = if (isCorrect && newStreak >= 2) STREAK_BONUS else 0
        val awarded = if (isCorrect) BASE_POINTS + bonus else 0

        players[activePlayerIndex] = active.copy(
            score = active.score + awarded,
            correctCount = active.correctCount + if (isCorrect) 1 else 0,
            streak = newStreak
        )
        currentRound = currentRound.copy(
            selectedOptionIndex = optionIndex,
            answeredCorrectly = isCorrect,
            awardedPlayerId = if (isCorrect) active.id else null,
            pointsAwarded = awarded
        )
        phase = SongQuizPhase.REVEAL
        return isCorrect
    }

    /**
     * آشکارسازی جواب (برای حالت‌های مقدمه بی‌کلام و قبل از قسمت معروف جهت پخش ادامه و بررسی).
     */
    fun revealAnswerForVerification() {
        if (phase == SongQuizPhase.PLAYING_CLIP || phase == SongQuizPhase.WAITING_GUESS) {
            phase = SongQuizPhase.REVEAL
        }
    }

    /**
     * داوری دورهمی: اهدای امتیاز دور جاری به بازیکن برنده (با امکان انتخاب هر بازیکن در جمع!).
     */
    fun judgeAwardPointTo(playerIndex: Int) {
        if (phase == SongQuizPhase.FINISHED) return
        if (playerIndex !in players.indices) return
        if (currentRound.awardedPlayerId != null || currentRound.selectedOptionIndex != null) return

        val winner = players[playerIndex]
        val newStreak = winner.streak + 1
        val bonus = if (newStreak >= 2) STREAK_BONUS else 0
        val awarded = BASE_POINTS + bonus

        for (i in players.indices) {
            if (i == playerIndex) {
                players[i] = winner.copy(
                    score = winner.score + awarded,
                    correctCount = winner.correctCount + 1,
                    streak = newStreak
                )
            } else if (players[i].streak != 0) {
                players[i] = players[i].copy(streak = 0)
            }
        }
        currentRound = currentRound.copy(
            answeredCorrectly = true,
            awardedPlayerId = winner.id,
            pointsAwarded = awarded
        )
        phase = SongQuizPhase.REVEAL
    }

    /**
     * داوری دورهمی: هیچ‌کس درست حدس نزد / رد کردن دور.
     */
    fun judgeSkipRound() {
        if (phase == SongQuizPhase.FINISHED) return
        val active = players[activePlayerIndex]
        players[activePlayerIndex] = active.copy(streak = 0)
        currentRound = currentRound.copy(
            answeredCorrectly = false,
            awardedPlayerId = null,
            pointsAwarded = 0
        )
        phase = SongQuizPhase.REVEAL
    }

    /**
     * پایان زمان پاسخ‌دهی دور جاری.
     */
    fun onGuessTimeout() {
        if (phase != SongQuizPhase.PLAYING_CLIP && phase != SongQuizPhase.WAITING_GUESS) return
        judgeSkipRound()
    }

    /**
     * رفتن به دور بعدی یا اعلام پایان مسابقه.
     */
    fun nextRound() {
        if (phase == SongQuizPhase.FINISHED) return
        completedRounds += currentRound
        if (roundIndex + 1 >= plannedTotalRounds) {
            phase = SongQuizPhase.FINISHED
            return
        }
        roundIndex++
        activePlayerIndex = (activePlayerIndex + 1) % players.size
        currentRound = buildRound(roundIndex)
        phase = SongQuizPhase.PLAYING_CLIP
    }

    /**
     * شروع مجدد با همان مجموعه آهنگ‌ها و بازیکنان.
     */
    fun restart() {
        completedRounds.clear()
        for (i in players.indices) {
            players[i] = players[i].copy(score = 0, correctCount = 0, streak = 0)
        }
        roundIndex = 0
        activePlayerIndex = 0
        currentRound = buildRound(0)
        phase = SongQuizPhase.PLAYING_CLIP
    }

    private fun buildDeck(): List<SongTrackItem> {
        if (trackPool.isEmpty()) return emptyList()
        val shuffled = trackPool.shuffled(random)
        if (shuffled.size >= maxRounds) return shuffled.take(maxRounds)
        // If user picked fewer songs than maxRounds, cycle them cleanly
        return List(maxRounds) { idx -> shuffled[idx % shuffled.size] }
    }

    private fun buildRound(index: Int): SongQuizRound {
        val track = orderedDeck[index % orderedDeck.size]
        val analysis = track.analysis ?: SongStructureAnalysis.fallback(track.durationMs, track.parsedLrc)
        val concreteMode = if (selectedMode == SongChallengeMode.MIXED) {
            CONCRETE_MODES[index % CONCRETE_MODES.size]
        } else {
            selectedMode
        }

        val safeDuration = max(analysis.durationMs, 10_000L)
        val (clipStartMs, cutoffMs) = computeClipBounds(concreteMode, analysis, safeDuration)
        val (options, correctIndex) = buildOptions(concreteMode, track)

        val (promptFa, promptEn, revealFa, lyricReveal) = when (concreteMode) {
            SongChallengeMode.GUESS_SINGER -> Quadruple(
                "این قطعه را کدام خواننده اجرا کرده است؟",
                "Who performs this song?",
                "خواننده: ${track.artist}",
                track.parsedLrc?.firstLyricText
            )
            SongChallengeMode.GUESS_TITLE -> Quadruple(
                "نام این آهنگ چیست؟",
                "What is the title of this song?",
                "نام آهنگ: ${track.title}",
                track.parsedLrc?.firstLyricText
            )
            SongChallengeMode.INTRO_FIRST_LINE -> Quadruple(
                "مقدمه بی‌کلام تمام شد! اولین جمله شعر آهنگ را بخوانید یا حدس بزنید:",
                "Intro paused right before vocals! Sing or guess the opening line:",
                "پخش ادامه برای بررسی ورود خواننده",
                track.parsedLrc?.firstLyricText
            )
            SongChallengeMode.PRE_CHORUS_HOOK -> Quadruple(
                "درست قبل از قسمت معروف قطع شد! ادامه (ترجیع‌بند) را بخوانید:",
                "Paused right before the famous chorus! Sing the hook:",
                "ادامه آهنگ (قسمت معروف)",
                track.parsedLrc?.chorusLyricText ?: track.parsedLrc?.firstLyricText
            )
            SongChallengeMode.MIXED -> Quadruple("", "", "", null)
        }

        return SongQuizRound(
            roundNumber = index + 1,
            totalRounds = plannedTotalRounds,
            track = track,
            challengeMode = concreteMode,
            playStyle = playStyle,
            clipStartMs = clipStartMs,
            cutoffMs = cutoffMs,
            analysis = analysis,
            options = options,
            correctOptionIndex = correctIndex,
            promptLineFa = promptFa,
            promptLineEn = promptEn,
            revealTitleFa = revealFa,
            revealLyricLine = lyricReveal
        )
    }

    private fun computeClipBounds(
        mode: SongChallengeMode,
        analysis: SongStructureAnalysis,
        safeDuration: Long
    ): Pair<Long, Long> {
        return when (mode) {
            SongChallengeMode.INTRO_FIRST_LINE -> {
                val cutoff = analysis.introEndMs.coerceIn(
                    min(MIN_CUTOFF_MS, safeDuration / 2),
                    max(MIN_CUTOFF_MS, safeDuration - 1_500L)
                )
                0L to cutoff
            }
            SongChallengeMode.PRE_CHORUS_HOOK -> {
                val chorus = analysis.chorusStartMs.coerceIn(
                    min(4_000L, safeDuration / 2),
                    max(4_000L, safeDuration - 1_500L)
                )
                val start = max(0L, chorus - PRE_CHORUS_LEAD_MS)
                start to chorus
            }
            SongChallengeMode.GUESS_SINGER,
            SongChallengeMode.GUESS_TITLE,
            SongChallengeMode.MIXED -> {
                val preferredStart = max(
                    0L,
                    min(
                        analysis.introEndMs + 1_000L,
                        safeDuration - min(HIGHLIGHT_CLIP_DURATION_MS, safeDuration)
                    )
                )
                val start = if (safeDuration <= 35_000L) {
                    min(analysis.preChorusClipStartMs, max(0L, safeDuration - HIGHLIGHT_CLIP_DURATION_MS))
                } else {
                    preferredStart
                }
                val cutoff = min(safeDuration, start + HIGHLIGHT_CLIP_DURATION_MS)
                start to max(start + 2_000L, cutoff)
            }
        }
    }

    private fun buildOptions(
        mode: SongChallengeMode,
        track: SongTrackItem
    ): Pair<List<String>, Int> {
        return when (mode) {
            SongChallengeMode.GUESS_SINGER -> buildFourOptions(
                correct = track.artist,
                poolCandidates = trackPool.map { it.artist },
                fallbacks = FALLBACK_ARTISTS
            )
            SongChallengeMode.GUESS_TITLE -> buildFourOptions(
                correct = track.title,
                poolCandidates = trackPool.map { it.title },
                fallbacks = FALLBACK_TITLES
            )
            SongChallengeMode.INTRO_FIRST_LINE,
            SongChallengeMode.PRE_CHORUS_HOOK,
            SongChallengeMode.MIXED -> {
                // Party-singing rounds primarily use audio continuation + reveal & judge,
                // while still keeping valid options if the player enables multiple choice.
                val correctLabel = "${track.artist} — ${track.title}"
                buildFourOptions(
                    correct = correctLabel,
                    poolCandidates = trackPool.map { "${it.artist} — ${it.title}" },
                    fallbacks = FALLBACK_ARTISTS.zip(FALLBACK_TITLES) { a, t -> "$a — $t" }
                )
            }
        }
    }

    private fun buildFourOptions(
        correct: String,
        poolCandidates: List<String>,
        fallbacks: List<String>
    ): Pair<List<String>, Int> {
        val correctClean = correct.trim()
        val seen = linkedSetOf(correctClean.lowercase())
        val distractors = mutableListOf<String>()

        poolCandidates.shuffled(random).forEach { candidate ->
            val trimmed = candidate.trim()
            if (distractors.size < 3 && trimmed.isNotEmpty() && seen.add(trimmed.lowercase())) {
                distractors += trimmed
            }
        }
        fallbacks.shuffled(random).forEach { candidate ->
            val trimmed = candidate.trim()
            if (distractors.size < 3 && trimmed.isNotEmpty() && seen.add(trimmed.lowercase())) {
                distractors += trimmed
            }
        }

        val combined = (distractors + correctClean).shuffled(random)
        val correctIndex = combined.indexOfFirst { it == correctClean }.coerceAtLeast(0)
        return combined to correctIndex
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
