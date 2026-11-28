package com.thekalpeshpawar.recap.feature.voicenotes.impl

/** Actions the main screen sends to [VoiceNotesViewModel]. */
sealed interface VoiceNotesIntent {

    /** A tab was tapped. */
    data class SelectTab(val tab: VoiceNotesTab) : VoiceNotesIntent

    /** Record was pressed and the microphone is allowed. */
    data object StartRecording : VoiceNotesIntent

    /** Pause or Resume was pressed on the record card. */
    data object PauseResumeRecording : VoiceNotesIntent

    /** Stop was pressed on the record card. */
    data object StopRecording : VoiceNotesIntent

    /** The model chip on the record card was tapped. */
    data object OpenModelPicker : VoiceNotesIntent

    /** The model picker was closed without a choice. */
    data object CloseModelPicker : VoiceNotesIntent

    /** A model was picked for the next recording only. */
    data class PickModel(val model: String) : VoiceNotesIntent

    /** Play or pause was tapped on a card. */
    data class TogglePlay(val recordingId: String) : VoiceNotesIntent

    /** Read transcription & summary was tapped on a card. */
    data class OpenNote(val recordingId: String) : VoiceNotesIntent

    /** The Settings icon was tapped. */
    data object OpenSettings : VoiceNotesIntent

    /** A card was swiped away. */
    data class SwipeDelete(val recordingId: String) : VoiceNotesIntent

    /** Undo was tapped on the Note deleted snackbar. */
    data object UndoDelete : VoiceNotesIntent

    /** The Note deleted snackbar closed without Undo. */
    data class ConfirmDelete(val recordingId: String) : VoiceNotesIntent
}
