package com.thekalpeshpawar.recap.feature.note.impl

/** One-off events from [NoteViewModel] that the screen handles once. */
sealed interface NoteEffect {

    /** Leave the note, e.g. after it was deleted. */
    data object NavigateBack : NoteEffect

    /** Open settings. */
    data object NavigateToSettings : NoteEffect

    /** Put [text] on the clipboard and confirm it. */
    data class CopyToClipboard(val text: String) : NoteEffect

    /** Share the audio at [audioPath] as a file named after [title]. */
    data class ShareAudio(val audioPath: String, val title: String) : NoteEffect

    /** Show that the recording could not be played. */
    data object ShowPlayFailed : NoteEffect
}
