package com.thekalpeshpawar.recap.feature.voicenotes.impl

import androidx.lifecycle.ViewModel
import com.thekalpeshpawar.recap.core.recording.RecorderState
import com.thekalpeshpawar.recap.core.recording.RecordingController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class VoiceNotesViewModel @Inject constructor(
    private val controller: RecordingController
) : ViewModel() {

    val recorderState: StateFlow<RecorderState> = controller.state

    fun startRecording() = controller.start(null)

    fun stopRecording() = controller.stop()
}
