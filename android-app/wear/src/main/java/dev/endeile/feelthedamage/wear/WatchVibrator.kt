package dev.endeile.feelthedamage.wear

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

object WatchVibrator {
    private const val TAG = "WatchVibrator"
    private const val MIN_VIBRATION_MS = 50
    private const val MAX_VIBRATION_MS = 2000

    @Volatile
    private var cachedVibrator: Vibrator? = null

    fun prepare(context: Context) {
        cachedVibrator = vibrator(context.applicationContext)
    }

    fun vibrate(context: Context, durationMs: Int, amplitude: Int = 128) {
        val clampedDuration = durationMs.coerceIn(MIN_VIBRATION_MS, MAX_VIBRATION_MS)
        val clampedAmplitude = amplitude.coerceIn(1, 255)
        val vibrator = cachedVibrator ?: vibrator(context.applicationContext)?.also { cachedVibrator = it }
        if (vibrator == null || !vibrator.hasVibrator()) {
            Log.w(TAG, "No vibrator available on this device")
            return
        }

        Log.d(TAG, "Vibrating for ${clampedDuration}ms at amplitude $clampedAmplitude")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(
                    clampedDuration.toLong(),
                    clampedAmplitude,
                ),
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(clampedDuration.toLong())
        }
    }

    fun vibrateTest(context: Context) {
        vibrate(context, 200, 180)
    }

    private fun vibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
}
