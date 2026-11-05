package com.thekalpeshpawar.recap.feature.voicenotes.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.recording.RecordingController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** ViewModel of the voice notes screen: one [state], one entry point [onIntent]. */
@HiltViewModel
class VoiceNotesViewModel @Inject constructor(
    private val controller: RecordingController,
) : ViewModel() {

    /** Current screen state, built from the recorder's state. */
    val state: StateFlow<VoiceNotesState> = controller.state
        .map { recorderState -> VoiceNotesState(recorder = recorderState) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VoiceNotesState(recorder = controller.state.value),
        )

    /** Handles one action from the screen. */
    fun onIntent(intent: VoiceNotesIntent) {
        when (intent) {
            VoiceNotesIntent.StartRecording -> controller.start(null)
            VoiceNotesIntent.StopRecording -> controller.stop()
        }
    }
}
