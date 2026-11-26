package com.thekalpeshpawar.recap.core.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

class ExoAudioPlayer @Inject constructor(
    @param:ApplicationContext private val context: Context
) : AudioPlayer {

    override var listener: AudioPlayer.Listener? = null

    private var player: ExoPlayer? = null

    private val playerListener = object : Player.Listener {
        // ExoPlayer calls it whenever the player starts or stops actually producing sound.
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            super.onIsPlayingChanged(isPlaying)
            listener?.onPlayingChanged(isPlaying)
        }

        // ExoPlayer calls it when the playback state changes.
        override fun onPlaybackStateChanged(playbackState: Int) {
            super.onPlaybackStateChanged(playbackState)
            when (playbackState) {
                Player.STATE_ENDED -> {
                    listener?.onEnded()
                }
                else -> {}
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            super.onPlayerError(error)
            listener?.onError()
        }
    }

    override fun play(file: File) {
        val player = obtainPlayer()

        player.setMediaItem(
            MediaItem.fromUri(Uri.fromFile(file))
        )

        player.prepare()
        player.play()
    }

    override fun pause() {
        player?.pause()
    }

    override fun resume() {
        player?.play()
    }

    override fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    override fun positionMs(): Long {
        return player?.currentPosition ?: 0L
    }

    override fun durationMs(): Long? {
        player?.duration?.let {
            if (it == C.TIME_UNSET) return null
            return it
        }
        return null
    }

    override fun release() {
        player?.release()
        player = null
    }

    private fun obtainPlayer(): ExoPlayer {
        player?.let { return it }

        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        return ExoPlayer.Builder(context)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also {
                it.addListener(playerListener)
                player = it
            }
    }
}
