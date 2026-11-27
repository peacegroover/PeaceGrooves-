package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class BubbleHapticEngine(context: Context) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun triggerBubblePop() {
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    if (vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
                        val effect = VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.38f)
                            .compose()
                        vib.vibrate(effect)
                    } else if (vib.hasAmplitudeControl()) {
                        vib.vibrate(VibrationEffect.createOneShot(14L, 48))
                    } else {
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    }
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    if (vib.hasAmplitudeControl()) {
                        vib.vibrate(VibrationEffect.createOneShot(14L, 48))
                    } else {
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    }
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val amplitude = if (vib.hasAmplitudeControl()) 48 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(14L, amplitude))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(12L)
                }
            }
        }
    }
}
