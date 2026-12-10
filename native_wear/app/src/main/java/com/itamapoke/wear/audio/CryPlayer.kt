// The creatures' own cries, played straight from the player's mons/ files.
package com.itamapoke.wear.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

class CryPlayer {
    private var player: MediaPlayer? = null
    private var dex = 0

    /** Starts [file], or stops it if that species is already crying. */
    fun toggle(species: Int, file: File) {
        val same = player != null && dex == species
        stop()
        if (same) return
        // An unreadable file or no free output is no reason to crash.
        val starting = MediaPlayer()
        player = runCatching {
            starting.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(file.path)
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
        }.onFailure { starting.release() }.getOrNull()
        dex = species
    }

    /** How far through [species]'s cry we are, or null if it is not playing. */
    fun progress(species: Int): Float? = player?.takeIf { dex == species }?.let {
        val length = it.duration
        if (length > 0) (it.currentPosition.toFloat() / length).coerceIn(0f, 1f) else 0f
    }

    fun stop() {
        player?.release()
        player = null
    }
}
