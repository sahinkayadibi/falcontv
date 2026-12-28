package com.example.falcontv.ui.player

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi

/**
 * Manages Android [Equalizer] and [LoudnessEnhancer] effects bound to ExoPlayer's `audioSessionId`
 * to emphasize human dialogue frequencies (300 Hz - 3400 Hz) while gently taming low bass/rumble.
 *
 * Every audio effect operation is wrapped in [runCatching] so devices without hardware/software
 * AudioEffect support (e.g., certain Fire TV Sticks or budget Android boxes) never crash.
 */
@OptIn(UnstableApi::class)
internal class DialogueBoostController {
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var isCurrentlyEnabled: Boolean = false

    fun apply(audioSessionId: Int, enabled: Boolean) {
        if (!enabled || audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId < 0) {
            release()
            return
        }

        if (isCurrentlyEnabled && attachedSessionId == audioSessionId &&
            (equalizer != null || loudnessEnhancer != null)
        ) {
            return
        }

        release()
        attachedSessionId = audioSessionId
        isCurrentlyEnabled = true

        var eqAttached = false
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val numBands = eq.numberOfBands.toInt()
            val levelRange = eq.bandLevelRange
            val minLevelMb = levelRange.getOrElse(0) { -1500 }.toInt()
            val maxLevelMb = levelRange.getOrElse(1) { 1500 }.toInt()

            for (bandIndex in 0 until numBands) {
                val band = bandIndex.toShort()
                val centerFreqHz = (eq.getCenterFreq(band) / 1000).coerceAtLeast(0)
                val targetLevel = computeDialogueBoostLevelMb(
                    centerFreqHz = centerFreqHz,
                    minLevelMb = minLevelMb,
                    maxLevelMb = maxLevelMb
                )
                eq.setBandLevel(band, targetLevel)
            }
            eq.enabled = true
            equalizer = eq
            eqAttached = true
            Log.d("FalconTV", "DialogueBoost Equalizer attached (session=$audioSessionId, bands=$numBands)")
        }.onFailure { err ->
            Log.w("FalconTV", "DialogueBoost Equalizer unsupported on device: ${err.message}")
            runCatching { equalizer?.release() }
            equalizer = null
        }

        runCatching {
            val enhancer = LoudnessEnhancer(audioSessionId)
            // Moderate gain alongside EQ to avoid clipping; stronger fallback if EQ is unavailable
            val targetGainMb = if (eqAttached) 250 else 500
            enhancer.setTargetGain(targetGainMb)
            enhancer.enabled = true
            loudnessEnhancer = enhancer
            Log.d("FalconTV", "DialogueBoost LoudnessEnhancer attached (session=$audioSessionId, gain=${targetGainMb}mB)")
        }.onFailure { err ->
            Log.w("FalconTV", "DialogueBoost LoudnessEnhancer unsupported on device: ${err.message}")
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
        }
    }

    fun release() {
        runCatching {
            equalizer?.enabled = false
            equalizer?.release()
        }
        equalizer = null

        runCatching {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        }
        loudnessEnhancer = null

        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
        isCurrentlyEnabled = false
    }

    companion object {
        /**
         * Computes target equalizer band gain in millibels (mB):
         * - Sub-bass / explosion rumble (< 250 Hz): gently attenuated (-350 mB)
         * - Mid-bass transition (250 - 299 Hz): slight cut (-150 mB)
         * - Core speech clarity band (800 - 2800 Hz): strong boost (+650 mB)
         * - Outer vocal band (300 - 799 Hz, 2801 - 3400 Hz): clear boost (+450 mB)
         * - Upper presence (3401 - 5000 Hz): light lift (+150 mB)
         * - High treble (> 5000 Hz): neutral / slight tame (-50 mB)
         */
        internal fun computeDialogueBoostLevelMb(
            centerFreqHz: Int,
            minLevelMb: Int,
            maxLevelMb: Int
        ): Short {
            val desired = when {
                centerFreqHz < 250 -> -350
                centerFreqHz < 300 -> -150
                centerFreqHz in 800..2800 -> 650
                centerFreqHz in 300..3400 -> 450
                centerFreqHz in 3401..5000 -> 150
                else -> -50
            }
            return desired.coerceIn(minLevelMb, maxLevelMb).toShort()
        }
    }
}
