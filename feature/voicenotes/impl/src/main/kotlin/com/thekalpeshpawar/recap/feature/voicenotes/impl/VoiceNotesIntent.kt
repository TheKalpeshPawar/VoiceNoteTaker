package com.thekalpeshpawar.recap.feature.voicenotes.impl

/** Actions the voice notes screen sends to [VoiceNotesViewModel]. */
sealed interface VoiceNotesIntent {
    /** Record was pressed. */
    data object StartRecording : VoiceNotesIntent

    /** Stop was pressed. */
    data object StopRecording : VoiceNotesIntent

    data object PlayLatest : VoiceNotesIntent

    data object PausePlayback : VoiceNotesIntent
}
