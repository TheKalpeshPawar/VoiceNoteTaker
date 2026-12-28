package com.thekalpeshpawar.recap.feature.note.impl

import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteStatusTest {

    @Test
    fun `a first request shows processing, or waiting for network while offline`() {
        val pending = testNote(status = ProcessingStatus.PENDING, job = ProcessingJob.FULL, transcript = null, summary = null)

        assertEquals(NoteStatus.Processing, noteStatus(pending, isOnline = true))
        assertEquals(NoteStatus.WaitingForNetwork, noteStatus(pending, isOnline = false))
        assertEquals(NoteStatus.Processing, noteStatus(pending.copy(processingStatus = ProcessingStatus.PROCESSING), false))
    }

    @Test
    fun `waiting reasons win over the network`() {
        val noKey = testNote(status = ProcessingStatus.PENDING, waitingReason = WaitingReason.NO_API_KEY, transcript = null)
        val quota = testNote(
            status = ProcessingStatus.PENDING,
            waitingReason = WaitingReason.RATE_LIMITED,
            waitingModel = "gemini-3.8-flash",
        )

        assertEquals(NoteStatus.WaitingForApiKey, noteStatus(noKey, isOnline = false))
        assertEquals(NoteStatus.WaitingForQuota("gemini-3.8-flash"), noteStatus(quota, isOnline = false))
    }

    @Test
    fun `a failed note shows its reason, even when it keeps older text`() {
        val failed = testNote(status = ProcessingStatus.FAILED, failureReason = "AUDIO_MISSING")

        assertEquals(NoteStatus.Failed("AUDIO_MISSING"), noteStatus(failed, isOnline = true))
    }

    @Test
    fun `a ready note with an empty transcript shows no speech`() {
        assertEquals(NoteStatus.NoSpeech, noteStatus(testNote(transcript = "", summary = null), isOnline = true))
        assertEquals(NoteStatus.Ready, noteStatus(testNote(), isOnline = true))
    }

    @Test
    fun `a regeneration keeps the note ready and marks the tab it changes`() {
        val summary = testNote(status = ProcessingStatus.PROCESSING, job = ProcessingJob.SUMMARY)
        val transcription = testNote(status = ProcessingStatus.PENDING, job = ProcessingJob.FULL)

        assertEquals(NoteStatus.Ready, noteStatus(summary, isOnline = true))
        assertEquals(Regenerating.Summary, regenerating(summary))
        assertEquals(Regenerating.Transcription, regenerating(transcription))
        assertEquals(Regenerating.None, regenerating(testNote()))
        assertEquals(Regenerating.None, regenerating(transcription.copy(transcript = null)))
    }

    @Test
    fun `a regeneration queued offline shows waiting for network`() {
        val queued = testNote(status = ProcessingStatus.PENDING, job = ProcessingJob.SUMMARY)

        assertEquals(NoteStatus.WaitingForNetwork, noteStatus(queued, isOnline = false))
    }
}
