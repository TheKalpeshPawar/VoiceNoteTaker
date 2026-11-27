package com.thekalpeshpawar.recap.feature.voicenotes.impl

import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.playback.PlaybackState
import com.thekalpeshpawar.recap.core.recording.RecorderState

/**
 * UI state of the voice notes screen.
 *
 * @property recorder state of the recorder, e.g. `RecorderState.Recording(recordingId, 12.seconds, 37)`.
 */
data class VoiceNotesState(
    val recorder: RecorderState = RecorderState.Idle,
    val latestRecording: VoiceNoteCard? = null,
    val playbackState: PlaybackState = PlaybackState()
)
