package com.thekalpeshpawar.recap.core.playback

import java.io.File

interface AudioPlayer {
    var listener: Listener?

    interface Listener {
        fun onPlayingChanged(isPlaying: Boolean)
        fun onEnded()
        fun onError()
    }

    fun play(file: File)

    fun pause()

    fun resume()

    fun seekTo(positionMs: Long)

    fun positionMs(): Long

    fun durationMs(): Long?

    fun release()
}
