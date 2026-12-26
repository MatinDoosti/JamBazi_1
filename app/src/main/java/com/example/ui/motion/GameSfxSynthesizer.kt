package com.example.ui.motion

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural SFX cues shared across all JamBazi games.
 */
enum class GameSfxCue {
    DICE_ROLL,
    PAWN_HOP,
    CARD_FLIP,
    CARD_DEAL_SOFT,
    UI_SOFT_TAP,
    COIN_GAIN,
    COIN_PAY,
    BUTTON_TAP,
    HIT_EXPLOSION,
    WATER_SPLASH,
    LADDER_CLIMB,
    SNAKE_SLIDE,
    VICTORY_FANFARE,
    CHESS_MOVE,
    CHESS_CAPTURE,
    CHESS_CHECK,
    SONAR_PING,
    BALL_KICK,
    CAP_COLLIDE,
    GOAL_POST_CLANG,
    WHISTLE_BLOW,
    GOAL_CHEER,
    DABERNA_TILE_DRAW,
    DABERNA_CHIP_PLACE,
    GEM_CHIP_CLINK,
    CARD_PURCHASE_CHIME,
    NOBLE_VISIT_FANFARE
}

/**
 * Pure-Android `AudioTrack` procedural PCM sound-effect synthesizer.
 * - Zero external audio assets required.
 * - Runs asynchronously off the main thread.
 * - Per-cue rate limiter prevents harsh overlapping staccato bursts.
 * - Safely no-ops under Robolectric / JVM unit tests where `AudioTrack` is unavailable.
 */
object GameSfxSynthesizer {

    private const val SAMPLE_RATE = 22_050
    internal const val MIN_CUE_COOLDOWN_MS = 75L
    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "jambazi-sfx-synth").apply { isDaemon = true }
    }
    private val lastPlayedMsByCue = java.util.concurrent.ConcurrentHashMap<GameSfxCue, Long>()

    @Volatile
    var isEnabled: Boolean = true

    /**
     * Synthesizes and plays [cue] asynchronously if [enabled] and global [isEnabled] are true
     * and the per-cue cooldown (`>= 75ms`) has elapsed.
     */
    fun play(cue: GameSfxCue, enabled: Boolean = true) {
        if (!isEnabled || !enabled) return
        val nowMs = System.currentTimeMillis()
        val prevMs = lastPlayedMsByCue[cue] ?: 0L
        val cooldown = if (cue == GameSfxCue.CARD_DEAL_SOFT) 110L else MIN_CUE_COOLDOWN_MS
        if (nowMs - prevMs < cooldown) return
        lastPlayedMsByCue[cue] = nowMs
        audioExecutor.execute {
            runCatching {
                val pcm = generatePcm(cue)
                playPcm(pcm)
            }
        }
    }

    internal fun generatePcm(cue: GameSfxCue): ShortArray = when (cue) {
        GameSfxCue.BUTTON_TAP -> tone(freqStart = 420.0, freqEnd = 540.0, durationMs = 45, gain = 0.14)
        GameSfxCue.UI_SOFT_TAP -> softTap(durationMs = 28, gain = 0.08)
        GameSfxCue.PAWN_HOP -> tone(freqStart = 280.0, freqEnd = 560.0, durationMs = 95, gain = 0.28)
        GameSfxCue.CARD_FLIP -> warmCardFlip(durationMs = 82, gain = 0.18)
        GameSfxCue.CARD_DEAL_SOFT -> softCardSlide(durationMs = 95, gain = 0.12)
        GameSfxCue.DICE_ROLL -> multiClack(clacks = 4, totalMs = 280, gain = 0.28)
        GameSfxCue.COIN_GAIN -> arpeggio(freqs = listOf(880.0, 1174.66, 1567.98), stepMs = 55, gain = 0.28)
        GameSfxCue.COIN_PAY -> arpeggio(freqs = listOf(523.25, 392.0), stepMs = 75, gain = 0.26)
        GameSfxCue.HIT_EXPLOSION -> explosion(durationMs = 260, gain = 0.42)
        GameSfxCue.WATER_SPLASH -> waterSplash(durationMs = 210, gain = 0.30)
        GameSfxCue.LADDER_CLIMB -> arpeggio(
            freqs = listOf(440.0, 523.25, 659.25, 783.99, 1046.50),
            stepMs = 70,
            gain = 0.28
        )
        GameSfxCue.SNAKE_SLIDE -> tone(freqStart = 760.0, freqEnd = 165.0, durationMs = 420, gain = 0.30)
        GameSfxCue.VICTORY_FANFARE -> arpeggio(
            freqs = listOf(523.25, 659.25, 783.99, 1046.50),
            stepMs = 95,
            gain = 0.34
        )
        GameSfxCue.CHESS_MOVE -> woodenChessTap(durationMs = 78, gain = 0.30, heavy = false)
        GameSfxCue.CHESS_CAPTURE -> woodenChessTap(durationMs = 115, gain = 0.38, heavy = true)
        GameSfxCue.CHESS_CHECK -> arpeggio(freqs = listOf(698.46, 523.25), stepMs = 70, gain = 0.32)
        GameSfxCue.SONAR_PING -> sonarPing(durationMs = 360, gain = 0.26)
        GameSfxCue.BALL_KICK -> ballKick(durationMs = 110, gain = 0.42)
        GameSfxCue.CAP_COLLIDE -> acrylicClack(durationMs = 58, gain = 0.26)
        GameSfxCue.GOAL_POST_CLANG -> metalClang(durationMs = 240, gain = 0.34)
        GameSfxCue.WHISTLE_BLOW -> refereeWhistle(durationMs = 320, gain = 0.28)
        GameSfxCue.GOAL_CHEER -> goalCheer(durationMs = 560, gain = 0.34)
        GameSfxCue.DABERNA_TILE_DRAW -> woodenBarrelTileDraw(durationMs = 155, gain = 0.34)
        GameSfxCue.DABERNA_CHIP_PLACE -> rubyChipPlace(durationMs = 72, gain = 0.28)
        GameSfxCue.GEM_CHIP_CLINK -> gemChipClink(durationMs = 68, gain = 0.26)
        GameSfxCue.CARD_PURCHASE_CHIME -> cardPurchaseChime(durationMs = 290, gain = 0.30)
        GameSfxCue.NOBLE_VISIT_FANFARE -> nobleVisitFanfare(durationMs = 460, gain = 0.34)
    }

    private fun tone(freqStart: Double, freqEnd: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1.0 - t) * exp(-2.5 * t)
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun arpeggio(freqs: List<Double>, stepMs: Int, gain: Double): ShortArray {
        val stepSamples = (SAMPLE_RATE * stepMs) / 1000
        val out = ShortArray(stepSamples * freqs.size)
        var idx = 0
        freqs.forEach { freq ->
            var phase = 0.0
            for (i in 0 until stepSamples) {
                val t = i.toDouble() / stepSamples.coerceAtLeast(1)
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = (1.0 - t * 0.75) * (if (t < 0.06) t / 0.06 else 1.0)
                val sample = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                out[idx++] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    /**
     * Pleasant crisp paper-flick blended with a soft warm felt thud.
     */
    private fun warmCardFlip(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(1234)
        var lp = 0.0
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val raw = rng.nextDouble(-1.0, 1.0)
            // Band-pass paper texture (removes harsh ultrasonic crackle)
            val hp = raw - 0.55 * prev
            prev = raw
            lp = lp * 0.52 + hp * 0.48
            val paperEnv = sin(PI * t).let { it * it } * exp(-1.8 * t)
            // Warm low felt thud at landing
            val thud = sin(2.0 * PI * (135.0 - 45.0 * t) * i / SAMPLE_RATE) * exp(-10.0 * t) * 0.48
            val sample = (lp * paperEnv + thud) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Gentle low-pass filtered paper-slide whoosh for card dealing.
     */
    private fun softCardSlide(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(2468)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val raw = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.72 + raw * 0.28
            val env = sin(PI * t)
            val sample = lp * env * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Ultra-quiet, warm low-frequency UI tick for settings chips and switches.
     */
    private fun softTap(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val env = (1.0 - t) * exp(-7.5 * t)
            val wave = sin(2.0 * PI * 260.0 * i / SAMPLE_RATE)
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun multiClack(clacks: Int, totalMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * totalMs) / 1000
        val out = ShortArray(count)
        val rng = Random(5678)
        val spacing = count / clacks.coerceAtLeast(1)
        for (c in 0 until clacks) {
            val start = c * spacing
            val len = (spacing * 0.45).toInt().coerceAtLeast(1)
            val baseFreq = 260.0 + c * 75.0
            for (i in 0 until len) {
                val pos = start + i
                if (pos >= count) break
                val t = i.toDouble() / len
                val env = exp(-8.0 * t)
                val body = sin(2.0 * PI * baseFreq * i / SAMPLE_RATE) * 0.6 + rng.nextDouble(-0.4, 0.4)
                out[pos] = (body * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun explosion(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(9911)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.82 + noise * 0.18
            val boom = sin(2.0 * PI * (120.0 - 75.0 * t) * i / SAMPLE_RATE) * 0.55
            val env = exp(-4.0 * t)
            out[i] = ((lp * 0.75 + boom) * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun waterSplash(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(4422)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.55 + noise * 0.45
            val bubble = sin(2.0 * PI * (420.0 + 380.0 * t) * i / SAMPLE_RATE) * 0.25
            val env = (1.0 - t) * (if (t < 0.08) t / 0.08 else 1.0)
            out[i] = ((lp * 0.8 + bubble) * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Crisp resonant wooden Staunton piece placement / capture thud.
     */
    private fun woodenChessTap(durationMs: Int, gain: Double, heavy: Boolean): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(if (heavy) 7733 else 7711)
        val bodyFreq = if (heavy) 168.0 else 215.0
        val clickFreq = if (heavy) 680.0 else 860.0
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.65 + noise * 0.35
            val woodyBody = sin(2.0 * PI * (bodyFreq - 48.0 * t) * i / SAMPLE_RATE) * exp(-12.0 * t) * 0.72
            val rimClick = sin(2.0 * PI * clickFreq * i / SAMPLE_RATE) * exp(-34.0 * t) * (if (heavy) 0.55 else 0.38)
            val scrape = lp * exp(-22.0 * t) * (if (heavy) 0.42 else 0.22)
            val sample = (woodyBody + rimClick + scrape) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Authentic resonant naval sonar ping with gentle harmonic shimmer.
     */
    private fun sonarPing(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val fundamental = sin(2.0 * PI * 1320.0 * i / SAMPLE_RATE) * exp(-5.2 * t)
            val shimmer = sin(2.0 * PI * 2640.0 * i / SAMPLE_RATE) * exp(-9.0 * t) * 0.25
            val sample = (fundamental + shimmer) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun ballKick(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val freq = 185.0 * (1.0 - 0.62 * t)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val thump = sin(phase) * exp(-16.0 * t)
            val leather = (Random.nextDouble(-1.0, 1.0)) * exp(-42.0 * t) * 0.35
            val sample = (thump + leather) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun acrylicClack(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val body = sin(2.0 * PI * 980.0 * i / SAMPLE_RATE) * exp(-36.0 * t) * 0.65
            val harmonic = sin(2.0 * PI * 1840.0 * i / SAMPLE_RATE) * exp(-48.0 * t) * 0.35
            val sample = (body + harmonic) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun metalClang(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val ring1 = sin(2.0 * PI * 740.0 * i / SAMPLE_RATE) * exp(-8.5 * t) * 0.55
            val ring2 = sin(2.0 * PI * 1495.0 * i / SAMPLE_RATE) * exp(-11.0 * t) * 0.35
            val ring3 = sin(2.0 * PI * 2280.0 * i / SAMPLE_RATE) * exp(-16.0 * t) * 0.20
            val sample = (ring1 + ring2 + ring3) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun refereeWhistle(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val env = when {
                t < 0.06 -> t / 0.06
                t > 0.85 -> ((1.0 - t) / 0.15).coerceIn(0.0, 1.0)
                else -> 1.0
            }
            val trill = 0.72 + 0.28 * sin(2.0 * PI * 29.0 * t * (durationMs / 1000.0))
            val toneA = sin(2.0 * PI * 2820.0 * i / SAMPLE_RATE)
            val toneB = sin(2.0 * PI * 3040.0 * i / SAMPLE_RATE) * 0.45
            val sample = (toneA + toneB) * 0.68 * trill * env * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun goalCheer(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var crowdLp = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val env = when {
                t < 0.08 -> t / 0.08
                t > 0.62 -> ((1.0 - t) / 0.38).coerceIn(0.0, 1.0)
                else -> 1.0
            }
            val chord = (
                sin(2.0 * PI * 523.25 * i / SAMPLE_RATE) +
                    sin(2.0 * PI * 659.25 * i / SAMPLE_RATE) +
                    sin(2.0 * PI * 783.99 * i / SAMPLE_RATE) +
                    sin(2.0 * PI * 1046.50 * i / SAMPLE_RATE)
                ) * 0.22 * exp(-2.2 * t)
            crowdLp = crowdLp * 0.78 + rng.nextDouble(-1.0, 1.0) * 0.22
            val roar = crowdLp * 0.55 * env
            val sample = (chord + roar) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Warm hollow wooden barrel tile clack with a subtle bounce as it lands from the velvet pouch.
     */
    private fun woodenBarrelTileDraw(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(8847)
        val bounceStart = (count * 0.44).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val mainBody = sin(2.0 * PI * (310.0 - 75.0 * t) * i / SAMPLE_RATE) * exp(-14.0 * t) * 0.62
            val mainOver = sin(2.0 * PI * 645.0 * i / SAMPLE_RATE) * exp(-26.0 * t) * 0.30
            val grain = rng.nextDouble(-1.0, 1.0) * exp(-30.0 * t) * 0.16
            var bounce = 0.0
            if (i >= bounceStart) {
                val bt = (i - bounceStart).toDouble() / (count - bounceStart).coerceAtLeast(1)
                bounce = sin(2.0 * PI * 380.0 * (i - bounceStart) / SAMPLE_RATE) * exp(-18.0 * bt) * 0.36
            }
            val sample = (mainBody + mainOver + grain + bounce) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Crisp glossy ruby/acrylic daub chip tap on thick cardstock.
     */
    private fun rubyChipPlace(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val body = sin(2.0 * PI * (560.0 + 190.0 * t) * i / SAMPLE_RATE) * exp(-28.0 * t) * 0.62
            val sparkle = sin(2.0 * PI * 1420.0 * i / SAMPLE_RATE) * exp(-42.0 * t) * 0.28
            val sample = (body + sparkle) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Crisp ceramic poker-chip click for Kahroba gem token pickups.
     */
    private fun gemChipClink(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val ceramic = sin(2.0 * PI * 1980.0 * i / SAMPLE_RATE) * exp(-36.0 * t) * 0.45
            val body = sin(2.0 * PI * (820.0 + 180.0 * t) * i / SAMPLE_RATE) * exp(-24.0 * t) * 0.40
            val tick = sin(2.0 * PI * 3240.0 * i / SAMPLE_RATE) * exp(-60.0 * t) * 0.22
            val sample = (ceramic + body + tick) * gain * Short.MAX_VALUE
            out[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Shimmering jewel chord when purchasing a development card in Kahroba.
     */
    private fun cardPurchaseChime(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val freqs = listOf(587.33, 880.0, 1174.66, 1760.0)
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            var sum = 0.0
            freqs.forEachIndexed { idx, freq ->
                val delay = idx * 0.09
                if (t >= delay) {
                    val lt = (t - delay) / (1.0 - delay).coerceAtLeast(0.01)
                    val env = (if (lt < 0.04) lt / 0.04 else 1.0) * exp(-4.8 * lt)
                    sum += sin(2.0 * PI * freq * i / SAMPLE_RATE) * env * 0.28
                }
            }
            out[i] = (sum * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Regal golden brass/harp flourish for Noble visits and City claims.
     */
    private fun nobleVisitFanfare(durationMs: Int, gain: Double): ShortArray =
        arpeggio(
            freqs = listOf(440.0, 554.37, 659.25, 880.0, 1108.73),
            stepMs = durationMs / 5,
            gain = gain
        )

    private fun playPcm(samples: ShortArray) {
        val bufferBytes = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
        } finally {
            runCatching {
                Thread.sleep((samples.size * 1000L / SAMPLE_RATE) + 40L)
                track.stop()
                track.release()
            }
        }
    }
}
