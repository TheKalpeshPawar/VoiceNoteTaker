package com.thekalpeshpawar.recap.feature.note.impl

/** Actions the note screen sends to [NoteViewModel]. */
sealed interface NoteIntent {

    /** A tab was tapped. */
    data class SelectTab(val tab: NoteTab) : NoteIntent

    /** Play or pause was tapped on the audio card. */
    data object TogglePlay : NoteIntent

    /** The waveform was tapped or dragged to [fraction] of its width, from 0 to 1. */
    data class Seek(val fraction: Float) : NoteIntent

    /** Copy was tapped on the Transcription tab. */
    data object CopyTranscript : NoteIntent

    /** A regenerate action or Change model was chosen; the picker opens for [purpose]. */
    data class OpenPicker(val purpose: PickerFor) : NoteIntent

    /** A model was picked; the request runs with it once. */
    data class PickModel(val model: String) : NoteIntent

    /** The picker was closed without a choice. */
    data object ClosePicker : NoteIntent

    /** Try again was tapped on the failed card. */
    data object TryAgain : NoteIntent

    /** Add API key was tapped on the no-key card. */
    data object AddApiKey : NoteIntent

    /** A dialog was opened from the menu. */
    data class OpenDialog(val dialog: NoteDialog) : NoteIntent

    /** The open dialog was dismissed. */
    data object DismissDialog : NoteIntent

    /** Save was tapped in the rename dialog with [title]. */
    data class Rename(val title: String) : NoteIntent

    /** Delete was confirmed. */
    data object Delete : NoteIntent

    /** Share audio was chosen from the menu. */
    data object ShareAudio : NoteIntent

    /** Generate action items, or Try again on their failure, was tapped. */
    data object GenerateActionItems : NoteIntent

    /** Replacing the action items was confirmed in its dialog. */
    data object ConfirmReplaceActionItems : NoteIntent

    /** Action item [id] was ticked ([done] true) or unticked. */
    data class ToggleActionItem(val id: String, val done: Boolean) : NoteIntent
}
