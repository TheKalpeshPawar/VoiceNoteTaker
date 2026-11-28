package com.thekalpeshpawar.recap.feature.voicenotes.impl

/** One-off events from [VoiceNotesViewModel] that the screen handles once. */
sealed interface VoiceNotesEffect {

    /** Open the note of [recordingId]. */
    data class NavigateToNote(val recordingId: String) : VoiceNotesEffect

    /** Open settings. */
    data object NavigateToSettings : VoiceNotesEffect

    /** Show the Note deleted snackbar with Undo for [recordingId]. */
    data class ShowNoteDeleted(val recordingId: String) : VoiceNotesEffect

    /** Show that the recording could not be played. */
    data object ShowPlayFailed : VoiceNotesEffect
}
