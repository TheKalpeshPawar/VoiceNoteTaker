package com.thekalpeshpawar.recap.core.recording

import kotlinx.coroutines.flow.StateFlow

/** Starts, pauses, resumes and stops recordings; screens talk to the recorder only through this. */
interface RecordingController {
    /** Current recorder state, e.g. `RecorderState.Recording(recordingId, 12.seconds, 37)`. */
    val state: StateFlow<RecorderState>

    /** Starts a recording processed with [processingModel], or the default model when null. */
    fun start(processingModel: String?)

    /** Pauses a running recording or resumes a paused one. */
    fun pauseResume()

    /** Stops and saves the current recording. */
    fun stop()
}
