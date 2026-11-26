package com.thekalpeshpawar.recap.core.playback

import java.io.File

/**
 * In-memory [AudioPlayer] for tests; reports playing and stopped to its listener the way ExoPlayer does.
 *
 * @property playedFiles every file passed to [play], in order.
 * @property position the position [positionMs] returns, in milliseconds; tests set it to move playback.
 * @property duration the length [durationMs] returns, in milliseconds; null while unknown.
 * @property seeks every position passed to [seekTo], in milliseconds.
 * @property resumeCount how many times [resume] was called.
 * @property pauseCount how many times [pause] was called.
 * @property releaseCount how many times [release] was called.
 */
class FakeAudioPlayer : AudioPlayer {

    override var listener: AudioPlayer.Listener? = null

    val playedFiles = mutableListOf<File>()
    val seeks = mutableListOf<Long>()

    var position: Long = 0L
    var duration: Long? = null

    var resumeCount = 0
        private set
    var pauseCount = 0
        private set
    var releaseCount = 0
        private set

    override fun play(file: File) {
        playedFiles.add(file)
        position = 0L
        listener?.onPlayingChanged(true)
    }

    override fun pause() {
        pauseCount++
        listener?.onPlayingChanged(false)
    }

    override fun resume() {
        resumeCount++
        listener?.onPlayingChanged(true)
    }

    override fun seekTo(positionMs: Long) {
        seeks.add(positionMs)
        position = positionMs
    }

    override fun positionMs(): Long = position

    override fun durationMs(): Long? = duration

    override fun release() {
        releaseCount++
    }

    /** Ends playback as if the file finished: reports not playing, then ended. */
    fun finish() {
        listener?.onPlayingChanged(false)
        listener?.onEnded()
    }

    /** Fails playback as if the file could not be played: reports not playing, then the error. */
    fun fail() {
        listener?.onPlayingChanged(false)
        listener?.onError()
    }
}
