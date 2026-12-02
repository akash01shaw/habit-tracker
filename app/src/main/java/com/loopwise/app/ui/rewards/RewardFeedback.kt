package com.loopwise.app.ui.rewards

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * The sound and feel of a completion. The chime is synthesized (a couple of short sine
 * notes with a soft decay) so there's no audio asset to ship, and it stays quiet whenever
 * the phone is on silent or vibrate.
 */
object RewardFeedback {
    private const val SAMPLE_RATE = 44_100

    enum class Chime(val notes: List<Pair<Double, Int>>) {
        /** Ordinary completion: two rising notes. */
        SMALL(listOf(1046.5 to 90, 1568.0 to 170)),
        /** Bonus XP drop: a quick three-note arpeggio. */
        BONUS(listOf(1046.5 to 70, 1318.5 to 70, 1568.0 to 70, 2093.0 to 200)),
        /** Perfect day, milestone, level up. */
        FANFARE(listOf(784.0 to 110, 1046.5 to 110, 1318.5 to 110, 1568.0 to 140, 2093.0 to 380)),
    }

    fun haptic(view: View, strong: Boolean = false) {
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
            else -> HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
        if (strong) view.postDelayed({ view.performHapticFeedback(constant) }, 140)
    }

    fun play(context: Context, chime: Chime) {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

        Thread {
            runCatching {
                val samples = synthesize(chime)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(samples.size * 1000L / SAMPLE_RATE + 100)
                track.release()
            }
        }.start()
    }

    private fun synthesize(chime: Chime): ShortArray {
        val out = ArrayList<Short>()
        chime.notes.forEach { (freq, ms) ->
            val n = SAMPLE_RATE * ms / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (i / (SAMPLE_RATE * 0.005)).coerceAtMost(1.0)
                val envelope = attack * exp(-t * 9.0)
                // Fundamental plus a quiet octave for a bell-like tone.
                val v = sin(2 * PI * freq * t) * 0.8 + sin(4 * PI * freq * t) * 0.2
                out.add((v * envelope * 0.22 * Short.MAX_VALUE).toInt().toShort())
            }
        }
        return out.toShortArray()
    }
}
