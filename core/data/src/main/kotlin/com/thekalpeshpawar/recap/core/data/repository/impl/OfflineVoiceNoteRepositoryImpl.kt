package com.thekalpeshpawar.recap.core.data.repository.impl

import com.thekalpeshpawar.recap.core.common.time.utils.getTimeStamp
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.database.model.asExternalModel
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Clock


class OfflineVoiceNoteRepositoryImpl @Inject constructor(
    private val clock: Clock,
    private val voiceNoteDao: VoiceNoteDao
): VoiceNoteRepository {

    override suspend fun createVoiceNote(processingModel: String?): String {

        val recordingId = UUID.randomUUID().toString()

        val currEpocSec = clock.now().toEpochMilliseconds()
        val timestamp = currEpocSec.getTimeStamp()
        val title = "Recording_$timestamp"

        val entity = VoiceNoteEntity(
            recordingId = recordingId,
            title = title,
            titleEditedByUser = false,
            createdAt = currEpocSec,
            updatedAt = currEpocSec,
            durationMs = 0L,
            processingStatus = ProcessingStatus.RECORDING,
            transientFailures = 0,
            actionItemStatus = ActionItemStatus.NONE,
            actionItemTransientFailures = 0,
            audioPath = null,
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
        return recordingId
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

    override suspend fun delete(id: String) {
        voiceNoteDao.deleteVoiceNote(id)
    }
}