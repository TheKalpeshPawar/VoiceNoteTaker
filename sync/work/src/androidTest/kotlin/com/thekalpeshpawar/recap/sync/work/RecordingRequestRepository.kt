package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * [VoiceNoteRepository] that records [requestProcessing] calls and serves [notes].
 *
 * @property notes rows by recording id; those with `waitingReason = NO_API_KEY` are listed by [idsWaitingForKey].
 */
class RecordingRequestRepository : VoiceNoteRepository {

    val requests = mutableListOf<Pair<String, ProcessingJob>>()
    val notes = mutableMapOf<String, VoiceNote>()

    override suspend fun requestProcessing(id: String, job: ProcessingJob) {
        requests += id to job
    }

    override suspend fun createVoiceNote(recordingId: String, processingModel: String?, audioPath: String) = Unit
    override suspend fun finishVoiceNote(recordingId: String, duration: Duration, waveform: List<Int>) = Unit
    override suspend fun failInterruptedRecordings(startedBefore: Instant): List<String> = emptyList()
    override fun observeCards(): Flow<List<VoiceNoteCard>> = emptyFlow()
    override fun observeVoiceCard(id: String): Flow<VoiceNote?> = emptyFlow()
    override suspend fun renameVoiceNote(id: String, title: String) = Unit
    override suspend fun updateStatus(id: String, status: ProcessingStatus) = Unit
    override suspend fun failVoiceNote(recordingId: String, reason: String) = Unit
    override suspend fun delete(id: String) = Unit
    override suspend fun getVoiceNote(id: String): VoiceNote? = notes[id]
    override suspend fun markProcessing(id: String) = Unit
    override suspend fun setWaiting(id: String, reason: WaitingReason, model: String?) = Unit
    override suspend fun addTransientFailure(id: String): Int = 0
    override suspend fun saveUpload(id: String, uri: String, expiresAt: Instant) = Unit
    override suspend fun clearUpload(id: String) = Unit
    override suspend fun saveProcessingResult(id: String, transcript: String, title: String, summary: String?) = Unit
    override suspend fun saveSummary(id: String, title: String, summary: String) = Unit
    override suspend fun idsWaitingForKey(): List<String> =
        notes.values.filter { it.waitingReason == WaitingReason.NO_API_KEY }.map { it.recordingId }
}

/** A saved recording [id] whose [job] waits for [waitingReason]. */
fun waitingNote(id: String, job: ProcessingJob?, waitingReason: WaitingReason? = WaitingReason.NO_API_KEY) = VoiceNote(
    recordingId = id,
    title = "Recording $id",
    titleEditedByUser = false,
    createdAt = Instant.parse("2026-11-26T09:00:00Z"),
    updatedAt = Instant.parse("2026-11-26T09:00:00Z"),
    duration = 30.seconds,
    audioPath = "/recordings/$id.m4a",
    waveform = emptyList(),
    processingModel = null,
    processingStatus = ProcessingStatus.PENDING,
    processingJob = job,
    failureReason = null,
    waitingReason = waitingReason,
    waitingModel = null,
    transientFailures = 0,
    remoteFileUri = null,
    remoteFileExpiresAt = null,
    actionItemStatus = ActionItemStatus.NONE,
    actionItemTransientFailures = 0,
    actionItemFailureReason = null,
    transcript = "Spoken words",
    summary = null,
)
