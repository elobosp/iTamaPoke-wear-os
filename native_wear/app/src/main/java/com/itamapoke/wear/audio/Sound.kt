// Plays the synth's effects and the short buzz that goes with each.
package com.itamapoke.wear.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.VibrationEffect
import android.os.Vibrator

private const val VOICES = 4  // effects that may overlap
private const val BUZZ_MS = 15L

class Sound(context: Context) {
    private val vibrator = context.applicationContext.getSystemService(Vibrator::class.java)
    private val cache = HashMap<Int, ShortArray>()
    private val playing = ArrayDeque<AudioTrack>()
    private val prefs = context.applicationContext.getSharedPreferences("settings", 0)

    var mode = SoundMode.of(prefs.getInt("sound", SoundMode.Full.ordinal))
        set(value) {
            field = value
            prefs.edit().putInt("sound", value.ordinal).apply()
        }

    /** A dimmed screen keeps quiet. */
    var muted = false

    fun play(id: Int) {
        if (muted || !mode.buzzes) return
        val samples = cache[id] ?: Synth.render(id)?.also { cache[id] = it } ?: return
        vibrator?.vibrate(VibrationEffect.createOneShot(BUZZ_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        if (!mode.sounds) return
        // A watch with no free audio output is no reason to crash the game.
        runCatching { start(samples) }
    }

    private fun start(samples: ShortArray) {
        while (playing.size >= VOICES) playing.removeFirst().release()
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(Synth.RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        runCatching {
            track.write(samples, 0, samples.size)
            track.play()
        }.onSuccess { playing.addLast(track) }.onFailure { track.release() }
    }

    fun release() {
        while (playing.isNotEmpty()) playing.removeFirst().release()
    }
}
