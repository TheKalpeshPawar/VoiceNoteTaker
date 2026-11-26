package com.thekalpeshpawar.recap.core.recording

import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * [VoiceNoteRepository] holding the rows the recording session writes, in memory.
 *
 * @property rows rows by recording id.
 * @property finishError exception [finishVoiceNote] throws instead of saving; null to save normally.
 */
class FakeVoiceNoteRepository : VoiceNoteRepository {

    /**
     * What the session stored for one recording.
     *
     * @property processingModel model chosen for the recording; null for the default.
     * @property audioPath path of its `.m4a` file.
     * @property status processing status, e.g. `RECORDING` while recording.
     * @property duration recorded time saved on Stop; zero until then.
     * @property waveform levels saved on Stop; empty until then.
     * @property failureReason reason saved with `FAILED`, e.g. `RECORDING_NOT_SAVED`; null otherwise.
     * @property waitingReason why the recording waits, e.g. `NO_API_KEY`; null when it does not.
     * @property createdAt when the recording started, e.g. `2026-11-05T09:59:00Z`.
     */
    data class Row(
        val processingModel: String?,
        val audioPath: String,
        val status: ProcessingStatus = ProcessingStatus.RECORDING,
        val duration: Duration = Duration.ZERO,
        val waveform: List<Int> = emptyList(),
        val failureReason: String? = null,
        val waitingReason: WaitingReason? = null,
        val createdAt: Instant = Instant.fromEpochMilliseconds(0),
    )

    val rows = mutableMapOf<String, Row>()
    var finishError: Exception? = null

    override suspend fun createVoiceNote(recordingId: String, processingModel: String?, audioPath: String) {
        rows[recordingId] = Row(processingModel = processingModel, audioPath = audioPath)
    }

    /** Throws [finishError] if set; otherwise saves like the real repository, only for a `RECORDING` row. */
    override suspend fun finishVoiceNote(recordingId: String, duration: Duration, waveform: List<Int>) {
        finishError?.let { throw it }
        val row = rows[recordingId] ?: return
        if (row.status != ProcessingStatus.RECORDING) return
        rows[recordingId] = row.copy(status = ProcessingStatus.PENDING, duration = duration, waveform = waveform)
    }

    override suspend fun failVoiceNote(recordingId: String, reason: String) {
        val row = rows[recordingId] ?: return
        rows[recordingId] = row.copy(status = ProcessingStatus.FAILED, failureReason = reason)
    }

    override suspend fun delete(id: String) {
        rows.remove(id)
    }

    /** Fails every `RECORDING` row created before [startedBefore], like the real repository, and returns their paths. */
    override suspend fun failInterruptedRecordings(startedBefore: Instant): List<String> {
        val interrupted = rows.filterValues { row ->
            row.status == ProcessingStatus.RECORDING && row.createdAt < startedBefore
        }
        interrupted.forEach { (id, row) ->
            rows[id] = row.copy(
                status = ProcessingStatus.FAILED,
                failureReason = FailureReasons.RECORDING_INTERRUPTED,
            )
        }
        return interrupted.values.map { it.audioPath }
    }

    override fun observeCards(): Flow<List<VoiceNoteCard>> = emptyFlow()

    override fun observeVoiceCard(id: String): Flow<VoiceNote?> = emptyFlow()

    override suspend fun renameVoiceNote(id: String, title: String) = Unit

    override suspend fun updateStatus(id: String, status: ProcessingStatus) = Unit

    override suspend fun getVoiceNote(id: String): VoiceNote? = null

    override suspend fun requestProcessing(id: String, job: ProcessingJob) = Unit

    override suspend fun markProcessing(id: String) = Unit

    override suspend fun setWaiting(id: String, reason: WaitingReason, model: String?) {
        rows[id]?.let { rows[id] = it.copy(waitingReason = reason) }
    }

    override suspend fun addTransientFailure(id: String): Int = 0

    override suspend fun saveUpload(id: String, uri: String, expiresAt: Instant) = Unit

    override suspend fun clearUpload(id: String) = Unit

    override suspend fun saveProcessingResult(id: String, transcript: String, title: String, summary: String?) = Unit

    override suspend fun saveSummary(id: String, title: String, summary: String) = Unit

    override suspend fun idsWaitingForKey(): List<String> = emptyList()
}
