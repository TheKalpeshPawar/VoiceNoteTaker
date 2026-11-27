package com.thekalpeshpawar.recap.feature.voicenotes.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.playback.PlaybackController
import com.thekalpeshpawar.recap.core.recording.RecordingController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** ViewModel of the voice notes screen: one [state], one entry point [onIntent]. */
@HiltViewModel
class VoiceNotesViewModel @Inject constructor(
    voiceNoteRepository: VoiceNoteRepository,
    private val playbackController: PlaybackController,
    private val controller: RecordingController,
) : ViewModel() {
    val state: StateFlow<VoiceNotesState> = combine(
        flow = controller.state,
        flow2 = playbackController.state,
        flow3 = voiceNoteRepository.observeCards().map { cards -> cards.firstOrNull() },
    ) { recorderState, playbackState, latestVoiceNote ->
        VoiceNotesState(
            recorder = recorderState,
            latestRecording = latestVoiceNote,
            playbackState = playbackState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VoiceNotesState(recorder = controller.state.value)
    )

    /** Handles one action from the screen. */
    fun onIntent(intent: VoiceNotesIntent) {
        when (intent) {
            VoiceNotesIntent.StartRecording -> controller.start(null)
            VoiceNotesIntent.StopRecording -> controller.stop()
            VoiceNotesIntent.PlayLatest -> {
                state.value.latestRecording?.let {
                    val audioPath = it.audioPath ?: return
                    playbackController.playResume(it.recordingId, audioPath)
                }
            }
            VoiceNotesIntent.PausePlayback -> {
                playbackController.pause()
            }
        }
    }

    override fun onCleared() {
        playbackController.stop()
    }
}
