package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteCardRow
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update


class FakeVoiceNoteDao: VoiceNoteDao {

    private val rows =
        MutableStateFlow<Map<String, VoiceNoteEntity>>(emptyMap())

    override suspend fun insertVoiceNote(voiceNote: VoiceNoteEntity) {
        rows.update {
            it + (voiceNote.recordingId to voiceNote)
        }
    }

    override suspend fun finishVoiceNote(
        recordingId: String,
        durationMs: Long,
        waveform: ByteArray,
        updatedAt: Long
    ) {
        rows.update {    notes->
            val note = notes[recordingId]
            when(note?.processingStatus) {
                ProcessingStatus.RECORDING -> {
                    notes + (recordingId to note.copyWith(
                        durationMs = durationMs,
                        waveform = waveform,
                        processingStatus = ProcessingStatus.PENDING,
                        updatedAt = updatedAt
                    ))
                }
                else -> return@update notes
            }
        }
    }

    override suspend fun getInterruptedAudioPaths(startedBefore: Long): List<String> =
        rows.value.values
            .filter { it.processingStatus == ProcessingStatus.RECORDING && it.createdAt < startedBefore }
            .mapNotNull { it.audioPath }

    override suspend fun failInterruptedVoiceNotes(startedBefore: Long, reason: String, updatedAt: Long) {
        rows.update { notes ->
            notes.mapValues { (_, note) ->
                if (note.processingStatus == ProcessingStatus.RECORDING && note.createdAt < startedBefore) {
                    note.copyWith(
                        processingStatus = ProcessingStatus.FAILED,
                        failureReason = reason,
                        updatedAt = updatedAt
                    )
                } else {
                    note
                }
            }
        }
    }

    override fun observeVoiceNoteCardRow(): Flow<List<VoiceNoteCardRow>> =
        rows.map {notes ->
            notes.values.filter { it.processingStatus!= ProcessingStatus.RECORDING }
                .sortedByDescending {it.createdAt}
                .map { it.asCardRow() }
        }


    override fun observeVoiceNote(id: String): Flow<VoiceNoteEntity?>  = rows.map { it[id] }

    override suspend fun getVoiceNote(id: String): VoiceNoteEntity? = rows.value[id]

    override suspend fun renameVoiceNote(
        id: String,
        title: String,
        updatedAt: Long
    ) {
        rows.update { notes->
            val note = notes[id]?:return@update notes
            notes + (id to note.copyWith(title = title, titleEditedByUser = true, updatedAt = updatedAt))
        }
    }

    override suspend fun updateVoiceNoteStatus(
        id: String,
        status: ProcessingStatus,
        updatedAt: Long
    ) {
        rows.update { notes->
            val note = notes[id]?:return@update notes
            notes + (id to note.copyWith(processingStatus = status, updatedAt = updatedAt))
        }
    }

    override suspend fun failVoiceNote(id: String, reason: String, updatedAt: Long) {
        rows.update { notes ->
            val note = notes[id] ?: return@update notes
            notes + (id to note.copyWith(
                processingStatus = ProcessingStatus.FAILED,
                failureReason = reason,
                processingJob = null,
                updatedAt = updatedAt
            ))
        }
    }

    override suspend fun deleteVoiceNote(id: String) {
        rows.update { it - id }
    }

    override suspend fun requestProcessing(id: String, job: ProcessingJob, updatedAt: Long) = updateRow(id) {
        it.copyWith(
            processingStatus = ProcessingStatus.PENDING,
            processingJob = job,
            transientFailures = 0,
            waitingReason = null,
            waitingModel = null,
            failureReason = null,
            updatedAt = updatedAt,
        )
    }

    override suspend fun markProcessing(id: String, updatedAt: Long) = updateRow(id) {
        it.copyWith(
            processingStatus = ProcessingStatus.PROCESSING,
            waitingReason = null,
            waitingModel = null,
            updatedAt = updatedAt,
        )
    }

    override suspend fun setWaiting(id: String, reason: WaitingReason, model: String?, updatedAt: Long) =
        updateRow(id) {
            it.copyWith(
                processingStatus = ProcessingStatus.PENDING,
                waitingReason = reason,
                waitingModel = model,
                updatedAt = updatedAt,
            )
        }

    override suspend fun incrementTransientFailures(id: String, updatedAt: Long) = updateRow(id) {
        it.copyWith(
            processingStatus = ProcessingStatus.PENDING,
            transientFailures = it.transientFailures + 1,
            updatedAt = updatedAt,
        )
    }

    override suspend fun saveUpload(id: String, uri: String, expiresAt: Long, updatedAt: Long) = updateRow(id) {
        it.copyWith(remoteFileUri = uri, remoteFileExpiresAt = expiresAt, updatedAt = updatedAt)
    }

    override suspend fun clearUpload(id: String, updatedAt: Long) = updateRow(id) {
        it.copyWith(remoteFileUri = null, remoteFileExpiresAt = null, updatedAt = updatedAt)
    }

    override suspend fun saveProcessingResult(
        id: String,
        transcript: String,
        title: String,
        summary: String?,
        updatedAt: Long
    ) = updateRow(id) {
        it.asResult(title = title, summary = summary, updatedAt = updatedAt).copyWith(transcript = transcript)
    }

    override suspend fun saveSummary(id: String, title: String, summary: String, updatedAt: Long) =
        updateRow(id) { it.asResult(title = title, summary = summary, updatedAt = updatedAt) }

    override suspend fun idsWaitingForKey(): List<String> =
        rows.value.values.filter { it.waitingReason == WaitingReason.NO_API_KEY }.map { it.recordingId }

    private fun updateRow(id: String, change: (VoiceNoteEntity) -> VoiceNoteEntity) {
        rows.update { notes ->
            val note = notes[id] ?: return@update notes
            notes + (id to change(note))
        }
    }

    private fun VoiceNoteEntity.asResult(title: String, summary: String?, updatedAt: Long) = copyWith(
        title = if (titleEditedByUser) this.title else title,
        summary = summary,
        processingStatus = ProcessingStatus.READY,
        processingJob = null,
        waitingReason = null,
        waitingModel = null,
        failureReason = null,
        transientFailures = 0,
        updatedAt = updatedAt,
    )

    private fun VoiceNoteEntity.asCardRow() = VoiceNoteCardRow(
        recordingId = recordingId,
        title = title,
        createdAt = createdAt,
        durationMs = durationMs,
        waveform = waveform,
        audioPath = audioPath,
        processingStatus = processingStatus,
        waitingReason = waitingReason,
    )

    private fun VoiceNoteEntity.copyWith(
        title: String = this.title,
        titleEditedByUser: Boolean = this.titleEditedByUser,
        durationMs: Long = this.durationMs,
        waveform: ByteArray? = this.waveform,
        processingStatus: ProcessingStatus = this.processingStatus,
        processingJob: ProcessingJob? = this.processingJob,
        failureReason: String? = this.failureReason,
        waitingReason: WaitingReason? = this.waitingReason,
        waitingModel: String? = this.waitingModel,
        transientFailures: Int = this.transientFailures,
        remoteFileUri: String? = this.remoteFileUri,
        remoteFileExpiresAt: Long? = this.remoteFileExpiresAt,
        transcript: String? = this.transcript,
        summary: String? = this.summary,
        updatedAt: Long = this.updatedAt,
    ) = VoiceNoteEntity(
        recordingId = recordingId,
        title = title,
        titleEditedByUser = titleEditedByUser,
        createdAt = createdAt,
        updatedAt = updatedAt,
        durationMs = durationMs,
        audioPath = audioPath,
        waveform = waveform,
        processingModel = processingModel,
        processingStatus = processingStatus,
        processingJob = processingJob,
        failureReason = failureReason,
        waitingReason = waitingReason,
        waitingModel = waitingModel,
        transientFailures = transientFailures,
        remoteFileUri = remoteFileUri,
        remoteFileExpiresAt = remoteFileExpiresAt,
        actionItemStatus = actionItemStatus,
        actionItemTransientFailures = actionItemTransientFailures,
        actionItemFailureReason = actionItemFailureReason,
        transcript = transcript,
        summary = summary,
    )

}