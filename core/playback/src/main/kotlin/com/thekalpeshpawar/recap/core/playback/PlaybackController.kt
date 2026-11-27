package com.thekalpeshpawar.recap.core.playback

import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Singleton
class PlaybackController @Inject constructor(
    private val player: AudioPlayer,
    @param:Dispatcher(RecapDispatchers.Main)
    private val mainDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)

    private val _state = MutableStateFlow(PlaybackState())

    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var ticker: Job? = null

    companion object {
        val TICK_INTERVAL = 200.milliseconds
    }

    init {
        player.listener = object : AudioPlayer.Listener {
            override fun onPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startTicker()
                else stopTicker()
            }

            override fun onEnded() {
                stopTicker()
                _state.value = PlaybackState()
            }

            override fun onError() {
                stop()
            }
        }
    }

    fun playResume(recordingId: String, audioPath: String): Boolean {
        val file = File(audioPath)

        if (!file.isFile) return false
        if (_state.value.recordingId == recordingId) {
            when (_state.value.isPlaying) {
                true -> return true
                false -> {
                    player.resume()
                    return true
                }
            }
        } else {
            stopTicker()
            _state.value = PlaybackState(recordingId = recordingId)
            player.play(file)
            return true
        }
    }

    fun pause() {
        _state.update {
            it.copy(
                position = player.positionMs().milliseconds
            )
        }
        player.pause()
    }

    fun seekTo(position: Duration) {
        if (_state.value.recordingId == null) return

        player.seekTo(position.inWholeMilliseconds)

        _state.update {
            it.copy(
                position = position
            )
        }
    }

    fun stop() {
        stopTicker()

        player.release()
        _state.value = PlaybackState()
    }

    private fun startTicker() {
        ticker?.cancel()

        ticker = scope.launch {
            while (isActive) {
                _state.update {
                    it.copy(
                        position = player.positionMs().milliseconds,
                        duration = player.durationMs()?.milliseconds
                    )
                }
                delay(TICK_INTERVAL)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }
}
