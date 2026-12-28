package com.thekalpeshpawar.recap.feature.note.impl

import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.WaitingReason

/** What the note screen shows about processing; one message card per variant. */
sealed interface NoteStatus {
    /** Transcript and summary are shown with no message card. */
    data object Ready : NoteStatus

    /** The first request is queued or running. */
    data object Processing : NoteStatus

    /** The request waits for the phone to be online. */
    data object WaitingForNetwork : NoteStatus

    /** The request waits for an API key. */
    data object WaitingForApiKey : NoteStatus

    /** The request waits out Gemini's quota for [model], e.g. "gemini-3.5-flash-lite". */
    data class WaitingForQuota(val model: String?) : NoteStatus

    /** Processing failed with [reason], e.g. "AUDIO_MISSING" or the API's message. */
    data class Failed(val reason: String?) : NoteStatus

    /** The recording had no speech; the transcript is empty. */
    data object NoSpeech : NoteStatus
}

/** Which tab shows a regeneration in progress over its previous text. */
enum class Regenerating { None, Transcription, Summary }

/** The status card for [note], with [isOnline] telling a queued request apart from one waiting for the network. */
fun noteStatus(note: VoiceNote, isOnline: Boolean): NoteStatus = when {
    note.processingStatus == ProcessingStatus.FAILED -> NoteStatus.Failed(note.failureReason)
    note.waitingReason == WaitingReason.NO_API_KEY -> NoteStatus.WaitingForApiKey
    note.waitingReason == WaitingReason.RATE_LIMITED -> NoteStatus.WaitingForQuota(note.waitingModel)
    note.processingStatus == ProcessingStatus.PENDING && !isOnline -> NoteStatus.WaitingForNetwork
    note.isRunning() && note.transcript != null -> NoteStatus.Ready
    note.isRunning() -> NoteStatus.Processing
    note.transcript.isNullOrBlank() -> NoteStatus.NoSpeech
    else -> NoteStatus.Ready
}

/** Which tab regenerates: a queued or running job on a note that already has a transcript. */
fun regenerating(note: VoiceNote): Regenerating = when {
    !note.isRunning() || note.transcript == null -> Regenerating.None
    note.processingJob == ProcessingJob.SUMMARY -> Regenerating.Summary
    else -> Regenerating.Transcription
}

private fun VoiceNote.isRunning(): Boolean =
    processingStatus == ProcessingStatus.PENDING || processingStatus == ProcessingStatus.PROCESSING ||
        processingStatus == ProcessingStatus.RECORDING
