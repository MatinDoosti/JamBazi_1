package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SongGuessGameControllerTest {

    private fun sampleTracks(): List<SongTrackItem> {
        val analysis = SongStructureAnalysis(
            introEndMs = 15_000L,
            chorusStartMs = 42_000L,
            preChorusClipStartMs = 32_000L,
            durationMs = 180_000L,
            waveformPeaks = List(48) { 0.5f },
            usedLrcTiming = true,
            confidence = 0.95f
        )
        return listOf(
            SongTrackItem(
                id = "t1",
                title = "خلیج فارس",
                artist = "ابی",
                durationMs = 180_000L,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = "content://t1",
                parsedLrc = ParsedLrcLyrics(
                    lines = listOf(LrcLyricLine(15_000L, "خلیج فارس همیشه")),
                    firstLyricTimeMs = 15_000L,
                    firstLyricText = "خلیج فارس همیشه",
                    chorusStartTimeMs = 42_000L,
                    chorusLyricText = "می‌خونم از خلیج فارس"
                ),
                analysis = analysis
            ),
            SongTrackItem(
                id = "t2",
                title = "تقدیر",
                artist = "شادمهر عقیلی",
                durationMs = 180_000L,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = "content://t2",
                analysis = analysis
            ),
            SongTrackItem(
                id = "t3",
                title = "بوی گندم",
                artist = "داریوش",
                durationMs = 180_000L,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = "content://t3",
                analysis = analysis
            ),
            SongTrackItem(
                id = "t4",
                title = "ابر می‌بارد",
                artist = "همایون شجریان",
                durationMs = 180_000L,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = "content://t4",
                analysis = analysis
            )
        )
    }

    @Test
    fun guessSinger_multipleChoiceGenerates4UniqueOptionsAndAwardsStreakBonus() {
        val controller = SongGuessGameController(
            trackPool = sampleTracks(),
            selectedMode = SongChallengeMode.GUESS_SINGER,
            playStyle = SongPlayStyle.MULTIPLE_CHOICE,
            playerNames = listOf("علی", "سارا"),
            maxRounds = 4,
            random = Random(42)
        )

        val round1 = controller.state.currentRound
        assertEquals(SongChallengeMode.GUESS_SINGER, round1.challengeMode)
        assertEquals(4, round1.options.size)
        assertEquals(4, round1.options.toSet().size)
        assertEquals(round1.track.artist, round1.options[round1.correctOptionIndex])
        assertEquals(12_000L, round1.clipDurationMs)

        // Player 0 answers right (+100)
        assertTrue(controller.submitMultipleChoice(round1.correctOptionIndex))
        assertEquals(SongQuizPhase.REVEAL, controller.state.phase)
        assertEquals(100, controller.state.players[0].score)

        controller.nextRound()
        // Player 1 answers wrong (+0)
        val round2 = controller.state.currentRound
        val wrongIdx = (0..3).first { it != round2.correctOptionIndex }
        assertFalse(controller.submitMultipleChoice(wrongIdx))
        assertEquals(0, controller.state.players[1].score)

        controller.nextRound()
        // Player 0 answers right again -> streak 2 -> +125 (total 225)
        val round3 = controller.state.currentRound
        assertTrue(controller.submitMultipleChoice(round3.correctOptionIndex))
        assertEquals(225, controller.state.players[0].score)
        assertEquals(125, controller.state.currentRound.pointsAwarded)

        controller.nextRound()
        controller.judgeSkipRound()
        controller.nextRound()
        assertEquals(SongQuizPhase.FINISHED, controller.state.phase)
        assertEquals("علی", controller.state.winners.first().displayName)

        // Restart resets scores and round counter cleanly
        controller.restart()
        assertEquals(SongQuizPhase.PLAYING_CLIP, controller.state.phase)
        assertEquals(1, controller.state.currentRound.roundNumber)
        assertEquals(0, controller.state.players[0].score)
    }

    @Test
    fun guessTitle_withSingleTrackPoolStillBuilds4UniqueOptions() {
        val singleTrack = listOf(sampleTracks().first())
        val controller = SongGuessGameController(
            trackPool = singleTrack,
            selectedMode = SongChallengeMode.GUESS_TITLE,
            playStyle = SongPlayStyle.MULTIPLE_CHOICE,
            playerNames = listOf("مریم"),
            maxRounds = 1,
            random = Random(7)
        )

        val round = controller.state.currentRound
        assertEquals(4, round.options.size)
        assertEquals(4, round.options.toSet().size)
        assertEquals(singleTrack.first().title, round.options[round.correctOptionIndex])
    }

    @Test
    fun introFirstLine_andPreChorusHook_computeExactCutoffsAndSupportHostTrim() {
        val tracks = listOf(sampleTracks().first())

        val introController = SongGuessGameController(
            trackPool = tracks,
            selectedMode = SongChallengeMode.INTRO_FIRST_LINE,
            playStyle = SongPlayStyle.PARTY_JUDGE,
            playerNames = listOf("رضا", "مینا"),
            maxRounds = 1,
            random = Random(1)
        )
        val introRound = introController.state.currentRound
        assertEquals(0L, introRound.clipStartMs)
        assertEquals(15_000L, introRound.cutoffMs)
        assertNotNull(introRound.revealLyricLine)

        introController.onClipCutoffReached()
        assertEquals(SongQuizPhase.WAITING_GUESS, introController.state.phase)

        // Host DJ nudges cutoff +2s then -2s
        introController.nudgeCutoffMs(2_000L)
        assertEquals(17_000L, introController.state.currentRound.cutoffMs)
        assertEquals(2_000L, introController.state.currentRound.trimOffsetMs)

        introController.revealAnswerForVerification()
        assertEquals(SongQuizPhase.REVEAL, introController.state.phase)
        introController.judgeAwardPointTo(1) // award to Mina
        assertEquals(100, introController.state.players[1].score)

        // Pre-chorus hook mode plays 9s before 42_000ms and cuts at 42_000ms
        val hookController = SongGuessGameController(
            trackPool = tracks,
            selectedMode = SongChallengeMode.PRE_CHORUS_HOOK,
            playStyle = SongPlayStyle.PARTY_JUDGE,
            playerNames = listOf("رضا", "مینا"),
            maxRounds = 1,
            random = Random(2)
        )
        val hookRound = hookController.state.currentRound
        assertEquals(33_000L, hookRound.clipStartMs)
        assertEquals(42_000L, hookRound.cutoffMs)
        hookController.nudgeCutoffMs(-2_000L)
        assertEquals(31_000L, hookController.state.currentRound.clipStartMs)
        assertEquals(40_000L, hookController.state.currentRound.cutoffMs)
    }

    @Test
    fun mixedMode_cyclesThroughAllFourChallengeModes() {
        val controller = SongGuessGameController(
            trackPool = sampleTracks(),
            selectedMode = SongChallengeMode.MIXED,
            playStyle = SongPlayStyle.PARTY_JUDGE,
            playerNames = listOf("امید", "نگار"),
            maxRounds = 4,
            random = Random(99)
        )

        val seenModes = mutableListOf<SongChallengeMode>()
        repeat(4) {
            seenModes += controller.state.currentRound.challengeMode
            controller.judgeSkipRound()
            controller.nextRound()
        }
        assertEquals(
            listOf(
                SongChallengeMode.GUESS_SINGER,
                SongChallengeMode.GUESS_TITLE,
                SongChallengeMode.INTRO_FIRST_LINE,
                SongChallengeMode.PRE_CHORUS_HOOK
            ),
            seenModes
        )
        assertEquals(SongQuizPhase.FINISHED, controller.state.phase)
    }

    @Test
    fun lazyAnalysis_peekNextAndApplyCurrentRoundUpdateBoundsWithoutOverwritingManualTrim() {
        val rawTracks = listOf(
            SongTrackItem("t1", "Raw1", "Art1", 180_000L, SongSourceType.LOCAL_DEVICE, "content://t1"),
            SongTrackItem("t2", "Raw2", "Art2", 180_000L, SongSourceType.LOCAL_DEVICE, "content://t2")
        )
        val controller = SongGuessGameController(
            trackPool = rawTracks,
            selectedMode = SongChallengeMode.INTRO_FIRST_LINE,
            playStyle = SongPlayStyle.PARTY_JUDGE,
            playerNames = listOf("علی", "رضا"),
            maxRounds = 2,
            random = Random(11)
        )
        val firstTrack = controller.state.currentRound.track
        val nextTrack = controller.peekNextRoundTrack()
        assertNotNull(nextTrack)

        val realAnalysis = SongStructureAnalysis(
            introEndMs = 19_500L,
            chorusStartMs = 52_000L,
            preChorusClipStartMs = 42_000L,
            durationMs = 200_000L,
            waveformPeaks = List(48) { 0.6f }
        )
        controller.applyCurrentRoundAnalysis(firstTrack.copy(title = "ID3 Title"), realAnalysis)
        assertEquals(19_500L, controller.state.currentRound.cutoffMs)
        assertEquals("ID3 Title", controller.state.currentRound.track.title)

        // Manual trim offset should prevent subsequent updates from resetting cutoff
        controller.nudgeCutoffMs(2_000L)
        assertEquals(21_500L, controller.state.currentRound.cutoffMs)
        controller.applyCurrentRoundAnalysis(firstTrack, realAnalysis.copy(introEndMs = 10_000L))
        assertEquals(21_500L, controller.state.currentRound.cutoffMs)

        // Prefetched next-round deck update is preserved when advancing
        controller.updateDeckTrack(nextTrack!!.copy(title = "Prefetched Title", analysis = realAnalysis))
        controller.judgeSkipRound()
        controller.nextRound()
        assertEquals("Prefetched Title", controller.state.currentRound.track.title)
        assertEquals(19_500L, controller.state.currentRound.cutoffMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyTrackPool_throwsIllegalArgumentInsteadOfDivideByZero() {
        SongGuessGameController(
            trackPool = emptyList(),
            selectedMode = SongChallengeMode.GUESS_SINGER,
            playStyle = SongPlayStyle.MULTIPLE_CHOICE,
            playerNames = listOf("علی")
        )
    }

    @Test
    fun judgeAwardPointTo_resetsOtherPlayersStreaksAndBlocksAfterMultipleChoiceAnswer() {
        val controller = SongGuessGameController(
            trackPool = sampleTracks(),
            selectedMode = SongChallengeMode.GUESS_SINGER,
            playStyle = SongPlayStyle.PARTY_JUDGE,
            playerNames = listOf("علی", "سارا"),
            maxRounds = 4,
            random = Random(3)
        )
        controller.judgeAwardPointTo(0)
        assertEquals(1, controller.state.players[0].streak)
        controller.nextRound()
        controller.judgeAwardPointTo(1)
        assertEquals(0, controller.state.players[0].streak)
        assertEquals(1, controller.state.players[1].streak)

        // Multiple choice round answered -> judgeAwardPointTo cannot double-award
        val mc = SongGuessGameController(
            trackPool = sampleTracks(),
            selectedMode = SongChallengeMode.GUESS_SINGER,
            playStyle = SongPlayStyle.MULTIPLE_CHOICE,
            playerNames = listOf("علی", "سارا"),
            maxRounds = 2,
            random = Random(5)
        )
        val wrong = (0..3).first { it != mc.state.currentRound.correctOptionIndex }
        mc.submitMultipleChoice(wrong)
        mc.judgeAwardPointTo(1)
        assertEquals(0, mc.state.players[1].score)
    }

    @Test
    fun songTrackItemEqualsAndHashCode_andDownloadUrlSchemeGuard() {
        val base = sampleTracks().first().copy(artworkBytes = byteArrayOf(1, 2, 3))
        val sameBytes = base.copy(artworkBytes = byteArrayOf(1, 2, 3))
        val diffBytes = base.copy(artworkBytes = byteArrayOf(1, 2, 4))
        assertEquals(base, sameBytes)
        assertEquals(base.hashCode(), sameBytes.hashCode())
        assertFalse(base == diffBytes)
        assertFalse(base == base.copy(albumArtUriOrUrl = "https://example.com/art.jpg"))

        assertTrue(SongAudioPlaybackManager.isAllowedDownloadUrl("https://cdn.example.com/song.mp3"))
        assertTrue(SongAudioPlaybackManager.isAllowedDownloadUrl("http://cdn.example.com/song.mp3"))
        assertFalse(SongAudioPlaybackManager.isAllowedDownloadUrl("file:///etc/passwd"))
        assertFalse(SongAudioPlaybackManager.isAllowedDownloadUrl("content://media/external/audio/1"))
        assertFalse(SongAudioPlaybackManager.isAllowedDownloadUrl("javascript:alert(1)"))
    }
}
