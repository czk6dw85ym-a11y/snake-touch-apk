package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticHelper(context: Context) {

    var isHapticsEnabled: Boolean = true

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun tick() {
        if (!isHapticsEnabled) return
        vibrate(milliseconds = 12, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
    }

    fun eat() {
        if (!isHapticsEnabled) return
        vibrate(milliseconds = 28, amplitude = 180)
    }

    fun powerup() {
        if (!isHapticsEnabled) return
        vibrate(milliseconds = 45, amplitude = 230)
    }

    fun crash() {
        if (!isHapticsEnabled) return
        vibrate(milliseconds = 120, amplitude = 255)
    }

    @Suppress("DEPRECATION")
    private fun vibrate(milliseconds: Long, amplitude: Int) {
        try {
            vibrator?.let { v ->
                if (!v.hasVibrator()) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val safeAmp = amplitude.coerceIn(1, 255)
                    v.vibrate(VibrationEffect.createOneShot(milliseconds, safeAmp))
                } else {
                    v.vibrate(milliseconds)
                }
            }
        } catch (_: Exception) {}
    }
}
