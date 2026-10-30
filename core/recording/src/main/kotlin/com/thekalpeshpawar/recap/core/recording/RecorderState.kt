package com.thekalpeshpawar.recap.core.recording

import kotlin.time.Duration


sealed interface RecorderState {

    data object Idle: RecorderState

    data class Recording(
        val recordingId: String,
        val elapsed: Duration,
        val level: Int
    ): RecorderState

    data class Paused(
        val recordingId: String,
        val elapsed: Duration
    ): RecorderState

    data class Saving(val recordingId: String): RecorderState

    data class Failed(val reason: RecorderFailure): RecorderState

}

enum class RecorderFailure {
    MICROPHONE_BUSY,
    STORAGE_FULL,
    TOO_SHORT
}

