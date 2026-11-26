package com.thekalpeshpawar.recap.core.data.repository.impl

import com.thekalpeshpawar.recap.core.common.time.utils.getTimeStamp
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.database.model.asExternalModel
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant


class OfflineVoiceNoteRepositoryImpl @Inject constructor(
    private val clock: Clock,
    private val voiceNoteDao: VoiceNoteDao
): VoiceNoteRepository {

    override suspend fun createVoiceNote(
        recordingId: String,
        processingModel: String?,
        audioPath: String,
    ) {
        val currEpocMilliSec = clock.now().toEpochMilliseconds()
        val timestamp = currEpocMilliSec.getTimeStamp()
        val title = "Recording_$timestamp"

        val entity = VoiceNoteEntity(
            recordingId = recordingId,
            title = title,
            titleEditedByUser = false,
            createdAt = currEpocMilliSec,
            updatedAt = currEpocMilliSec,
            durationMs = 0L,
            processingStatus = ProcessingStatus.RECORDING,
            transientFailures = 0,
            actionItemStatus = ActionItemStatus.NONE,
            actionItemTransientFailures = 0,
            audioPath = audioPath,
            waveform = null,
            processingModel = processingModel,
            processingJob = null,
            failureReason = null,
            waitingReason = null,
            waitingModel = null,
            remoteFileUri = null,
            remoteFileExpiresAt = null,
            actionItemFailureReason = null,
            transcript = null,
            summary = null,
        )

        voiceNoteDao.insertVoiceNote(entity)
    }

    override suspend fun finishVoiceNote(
        recordingId: String,
        duration: Duration,
        waveform: List<Int>,
    ) {
        val currEpocMilliSec = clock.now().toEpochMilliseconds()

        voiceNoteDao.finishVoiceNote(
            recordingId = recordingId,
            durationMs = duration.inWholeMilliseconds,
            waveform = waveform.map {
                it.toByte()
            }.toByteArray(),
            updatedAt = currEpocMilliSec
        )
    }

    override suspend fun failInterruptedRecordings(startedBefore: Instant): List<String> {
        val cutOff = startedBefore.toEpochMilliseconds()

        val audioPaths = voiceNoteDao.getInterruptedAudioPaths(cutOff)

        voiceNoteDao.failInterruptedVoiceNotes(
            startedBefore = cutOff,
            reason = FailureReasons.RECORDING_INTERRUPTED,
            updatedAt = clock.now().toEpochMilliseconds()
        )

        return audioPaths
    }

    override fun observeVoiceCard(id: String): Flow<VoiceNote?> = voiceNoteDao.observeVoiceNote(id)
        .map { it?.asExternalModel() }

    override fun observeCards(): Flow<List<VoiceNoteCard>> = voiceNoteDao.observeVoiceNoteCardRow()
        .map { rows ->
            rows.map { row ->
                row.asExternalModel()
            }
        }

    override suspend fun renameVoiceNote(id: String, title: String) {
        voiceNoteDao.renameVoiceNote(id, title, clock.now().toEpochMilliseconds())
    }

    override suspend fun updateStatus(
        id: String,
        status: ProcessingStatus
    ) {
        voiceNoteDao.updateVoiceNoteStatus(
            id,
            status,
            clock.now().toEpochMilliseconds()
        )
    }

    override suspend fun failVoiceNote(recordingId: String, reason: String) {
        voiceNoteDao.failVoiceNote(
            id = recordingId,
            reason = reason,
            updatedAt = clock.now().toEpochMilliseconds()
        )
    }

    override suspend fun delete(id: String) {
        voiceNoteDao.deleteVoiceNote(id)
    }

    override suspend fun getVoiceNote(id: String): VoiceNote? =
        voiceNoteDao.getVoiceNote(id)?.asExternalModel()

    override suspend fun requestProcessing(id: String, job: ProcessingJob) {
        voiceNoteDao.requestProcessing(id, job, now())
    }

    override suspend fun markProcessing(id: String) {
        voiceNoteDao.markProcessing(id, now())
    }

    override suspend fun setWaiting(id: String, reason: WaitingReason, model: String?) {
        voiceNoteDao.setWaiting(id, reason, model, now())
    }

    override suspend fun addTransientFailure(id: String): Int {
        voiceNoteDao.incrementTransientFailures(id, now())
        return voiceNoteDao.getVoiceNote(id)?.transientFailures ?: 0
    }

    override suspend fun saveUpload(id: String, uri: String, expiresAt: Instant) {
        voiceNoteDao.saveUpload(id, uri, expiresAt.toEpochMilliseconds(), now())
    }

    override suspend fun clearUpload(id: String) {
        voiceNoteDao.clearUpload(id, now())
    }

    override suspend fun saveProcessingResult(id: String, transcript: String, title: String, summary: String?) {
        voiceNoteDao.saveProcessingResult(id, transcript, title, summary, now())
    }

    override suspend fun saveSummary(id: String, title: String, summary: String) {
        voiceNoteDao.saveSummary(id, title, summary, now())
    }

    override suspend fun idsWaitingForKey(): List<String> = voiceNoteDao.idsWaitingForKey()

    private fun now(): Long = clock.now().toEpochMilliseconds()
}