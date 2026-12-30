package com.miaoulink.ai.audio

import android.media.MediaPlayer
import java.io.File

class LocalAudioPlayer {
    private var player: MediaPlayer? = null

    fun play(file: File, onError: (() -> Unit)? = null) {
        stop()
        if (!file.exists()) {
            onError?.invoke()
            return
        }

        val newPlayer = MediaPlayer()
        player = newPlayer
        try {
            newPlayer.setDataSource(file.absolutePath)
            newPlayer.setVolume(0.18f, 0.18f)
            newPlayer.setOnPreparedListener { it.start() }
            newPlayer.setOnCompletionListener { releasePlayer(it) }
            newPlayer.setOnErrorListener { mp, _, _ ->
                releasePlayer(mp)
                onError?.invoke()
                true
            }
            newPlayer.prepareAsync()
        } catch (_: Exception) {
            releasePlayer(newPlayer)
            onError?.invoke()
        }
    }

    fun stop() {
        val current = player ?: return
        try {
            if (current.isPlaying) current.stop()
        } catch (_: IllegalStateException) {
        } finally {
            releasePlayer(current)
        }
    }

    fun release() = stop()

    private fun releasePlayer(value: MediaPlayer) {
        if (player === value) player = null
        try { value.reset() } catch (_: IllegalStateException) { }
        try { value.release() } catch (_: IllegalStateException) { }
    }
}
