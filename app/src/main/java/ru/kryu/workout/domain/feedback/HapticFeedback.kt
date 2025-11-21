package ru.kryu.workout.domain.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface HapticFeedback {
    fun playStart()
    fun playFinish()
}

@Singleton
class HapticFeedbackImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : HapticFeedback {

    private val vibrator: Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val handler = Handler(Looper.getMainLooper())

    override fun playStart() {
        playBeeps(1)
        vibrate(200)
    }

    override fun playFinish() {
        playBeeps(2)
        vibrate(500)
    }

    private fun playBeeps(count: Int) {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 100)
            var played = 0

            fun playNext() {
                if (played < count) {
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
                    played++
                    if (played < count) {
                        handler.postDelayed({ playNext() }, 300)
                    } else {
                        handler.postDelayed({ toneGen.release() }, 300)
                    }
                }
            }

            playNext()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun vibrate(duration: Long) {
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
