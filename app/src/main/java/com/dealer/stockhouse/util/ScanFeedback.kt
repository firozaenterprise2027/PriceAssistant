package com.dealer.stockhouse.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Scan Feedback — সাউন্ড + ভাইব্রেশন
 * - সফল: ছোট বিপ (880Hz, 120ms) + হালকা ভাইব্রেশন 80ms — সবুজ
 * - ব্যর্থ: নিচু এরর টোন (220Hz, 250ms × 2) + লম্বা ভাইব্রেশন প্যাটার্ন — লাল
 * - ToneGenerator ব্যবহার করা হয়েছে — কোনো mp3 ফাইল লাগে না, সাইলেন্ট মোডে টোন বাজে না (STREAM_MUSIC নয়, STREAM_NOTIFICATION)
 */
object ScanFeedback {

    fun success(context: Context) {
        beep(ToneGenerator.TONE_PROP_BEEP, 120)
        vibrate(context, longArrayOf(0, 80))
    }

    fun error(context: Context) {
        beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250)
        vibrate(context, longArrayOf(0, 120, 80, 200))
    }

    fun duplicate(context: Context) {
        // ডুপ্লিকেট IMEI — সফলও নয়, পুরো ভুলও নয়: দুটো ছোট বিপ
        beep(ToneGenerator.TONE_PROP_BEEP, 80)
        vibrate(context, longArrayOf(0, 60, 60, 60))
    }

    private fun beep(tone: Int, durationMs: Int) {
        try {
            val gen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            gen.startTone(tone, durationMs)
            // ToneGenerator রিসোর্স ছেড়ে দেওয়া — 300ms পর
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ gen.release() }, 400)
        } catch (_: Exception) { }
    }

    private fun vibrate(context: Context, pattern: LongArray) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) { }
    }
}
