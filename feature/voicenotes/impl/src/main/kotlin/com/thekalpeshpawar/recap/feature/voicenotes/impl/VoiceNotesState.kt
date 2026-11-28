package com.thekalpeshpawar.recap.feature.voicenotes.impl

import com.thekalpeshpawar.recap.core.playback.PlaybackState
import com.thekalpeshpawar.recap.core.recording.RecorderState

/** The two tabs of the main screen. */
enum class VoiceNotesTab { VoiceNotes, Todo }

/**
 * UI state of the main screen.
 *
 * @property tab the selected tab.
 * @property isLoading true until the recordings have been read once.
 * @property groups the cards grouped by day, newest first.
 * @property recorder the recorder's state, e.g. `RecorderState.Recording(recordingId, 12.seconds, 37)`.
 * @property recordModel the model the next recording uses, e.g. "gemini-3.5-flash-lite".
 * @property defaultModel the default transcription model from settings.
 * @property playback what the shared player is playing.
 * @property isModelPickerOpen true while the record card's model picker is shown.
 */
data class VoiceNotesState(
    val tab: VoiceNotesTab = VoiceNotesTab.VoiceNotes,
    val isLoading: Boolean = true,
    val groups: List<VoiceNoteGroup> = emptyList(),
    val recorder: RecorderState = RecorderState.Idle,
    val recordModel: String = "",
    val defaultModel: String = "",
    val playback: PlaybackState = PlaybackState(),
    val isModelPickerOpen: Boolean = false,
)
