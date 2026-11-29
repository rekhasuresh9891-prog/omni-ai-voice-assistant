package com.example.core

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class TranslationHapticCue {
    STARTED,
    FINISHED
}

/**
 * Provides subtle, low-amplitude tactile confirmation when a translation starts
 * or finishes so users in noisy environments can feel translation state changes.
 */
class TranslationHapticFeedback(
    appContext: Context,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val context = appContext.applicationContext
    private val _events = MutableSharedFlow<TranslationHapticCue>(extraBufferCapacity = 16)
    val events: SharedFlow<TranslationHapticCue> = _events.asSharedFlow()

    @Volatile
    private var lastCueAtMs: Long = 0L

    @Volatile
    private var lastCue: TranslationHapticCue? = null

    private fun resolveVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun onTranslationStarted() {
        triggerCue(TranslationHapticCue.STARTED)
    }

    fun onTranslationFinished() {
        triggerCue(TranslationHapticCue.FINISHED)
    }

    private fun triggerCue(cue: TranslationHapticCue) {
        val now = clockMs()
        if (lastCue == cue && (now - lastCueAtMs) < 120L) {
            return
        }
        lastCue = cue
        lastCueAtMs = now
        _events.tryEmit(cue)

        val vibrator = resolveVibrator() ?: return
        if (runCatching { !vibrator.hasVibrator() }.getOrDefault(true)) {
            return
        }

        runCatching {
            when (cue) {
                TranslationHapticCue.STARTED -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val amp = if (vibrator.hasAmplitudeControl()) 65 else VibrationEffect.DEFAULT_AMPLITUDE
                        vibrator.vibrate(VibrationEffect.createOneShot(14L, amp))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(14L)
                    }
                }

                TranslationHapticCue.FINISHED -> {
                    val timings = longArrayOf(0L, 12L, 45L, 18L)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        if (vibrator.hasAmplitudeControl()) {
                            val amplitudes = intArrayOf(0, 60, 0, 95)
                            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                        } else {
                            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(timings, -1)
                    }
                }
            }
        }
    }
}
