package com.thekalpeshpawar.recap.core.notifications

interface ProcessingNotifier {

    fun notesReady(
        recordingId: String,
        title: String
    )

    fun processingFailed(
        recordingId: String,
        title: String
    )
}
