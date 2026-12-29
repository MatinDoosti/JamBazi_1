package com.example.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import com.example.ui.motion.GameSfxSynthesizer
import java.util.EnumMap

/**
 * افکت‌های صوتی کوتاه و سبک گیم‌پلی «جمع‌بازی».
 */
enum class JamBaziSoundEffect {
    CARD_DEAL_FLICK,
    CARD_PLAY_DROP,
    CARD_CAPTURE_SWEEP,
    SUR_CELEBRATION,
    UNO_SHOUT,
    LINE_DRAW_TICK,
    BOX_CLAIM_POP,
    DICE_ROLL,
    TURN_CHIME,
    MATCH_VICTORY,
    PENALTY;

    companion object {
        val CARD_PLAY: JamBaziSoundEffect get() = CARD_PLAY_DROP
        val CARD_FLICK: JamBaziSoundEffect get() = CARD_DEAL_FLICK
        val TURN_ALERT: JamBaziSoundEffect get() = TURN_CHIME
        val WIN: JamBaziSoundEffect get() = MATCH_VICTORY
    }
}

/**
 * کنترلر سبک صدا (`SoundPool`) و بازخورد لمسی (`Haptics`) که مستقیماً به ترجیحات
 * `soundEffectsEnabled` و `hapticsEnabled` در DataStore متصل است.
 */
class JamBaziFeedbackController(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    var soundEnabled: Boolean = true
        set(value) {
            field = value
            GameSfxSynthesizer.isEnabled = value
        }

    @Volatile
    var hapticsEnabled: Boolean = true

    init {
        GameSfxSynthesizer.init(appContext)
    }

    private var soundPool: SoundPool? = null
    private val soundIds = EnumMap<JamBaziSoundEffect, Int>(JamBaziSoundEffect::class.java)
    private val lastPlayedMs = EnumMap<JamBaziSoundEffect, Long>(JamBaziSoundEffect::class.java)
    private var initialized: Boolean = false

    @Synchronized
    private fun ensureSoundPoolInitialized() {
        if (initialized) return
        initialized = true
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            soundPool = pool
            soundIds[JamBaziSoundEffect.CARD_DEAL_FLICK] = pool.load(appContext, R.raw.sfx_card_flick, 1)
            soundIds[JamBaziSoundEffect.CARD_PLAY_DROP] = pool.load(appContext, R.raw.sfx_card_play, 1)
            soundIds[JamBaziSoundEffect.CARD_CAPTURE_SWEEP] = pool.load(appContext, R.raw.sfx_card_capture, 1)
            soundIds[JamBaziSoundEffect.SUR_CELEBRATION] = pool.load(appContext, R.raw.sfx_sur_celebration, 1)
            soundIds[JamBaziSoundEffect.UNO_SHOUT] = pool.load(appContext, R.raw.sfx_uno_shout, 1)
            soundIds[JamBaziSoundEffect.LINE_DRAW_TICK] = pool.load(appContext, R.raw.sfx_line_draw_tick, 1)
            soundIds[JamBaziSoundEffect.BOX_CLAIM_POP] = pool.load(appContext, R.raw.sfx_box_claim_pop, 1)
            soundIds[JamBaziSoundEffect.DICE_ROLL] = pool.load(appContext, R.raw.sfx_dice_roll, 1)
            soundIds[JamBaziSoundEffect.TURN_CHIME] = pool.load(appContext, R.raw.sfx_turn_alert, 1)
            soundIds[JamBaziSoundEffect.MATCH_VICTORY] = pool.load(appContext, R.raw.sfx_win, 1)
            soundIds[JamBaziSoundEffect.PENALTY] = pool.load(appContext, R.raw.sfx_penalty, 1)
        }
    }

    fun playCue(
        effect: JamBaziSoundEffect,
        view: View? = null,
        strongHaptic: Boolean = false
    ) {
        if (soundEnabled) {
            val nowMs = System.currentTimeMillis()
            val prevMs = lastPlayedMs[effect] ?: 0L
            val cooldownMs = when (effect) {
                JamBaziSoundEffect.CARD_DEAL_FLICK -> 110L
                JamBaziSoundEffect.CARD_PLAY_DROP -> 75L
                else -> 60L
            }
            if (nowMs - prevMs >= cooldownMs) {
                lastPlayedMs[effect] = nowMs
                ensureSoundPoolInitialized()
                val id = soundIds[effect]
                if (id != null && id > 0) {
                    val vol = when (effect) {
                        JamBaziSoundEffect.CARD_DEAL_FLICK -> 0.28f
                        JamBaziSoundEffect.TURN_CHIME -> 0.50f
                        else -> 0.62f
                    }
                    runCatching {
                        soundPool?.play(id, vol, vol, 1, 0, 1.0f)
                    }
                }
            }
        }
        if (hapticsEnabled && view != null) {
            runCatching {
                val flag = if (strongHaptic) {
                    HapticFeedbackConstants.LONG_PRESS
                } else {
                    HapticFeedbackConstants.KEYBOARD_TAP
                }
                view.performHapticFeedback(flag)
            }
        }
    }

    fun triggerHapticOnly(view: View?, strong: Boolean = false) {
        if (!hapticsEnabled || view == null) return
        runCatching {
            val flag = if (strong) {
                HapticFeedbackConstants.LONG_PRESS
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(flag)
        }
    }

    @Synchronized
    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
        initialized = false
        GameSfxSynthesizer.release()
    }
}

val LocalJamBaziFeedback = staticCompositionLocalOf<JamBaziFeedbackController?> { null }
