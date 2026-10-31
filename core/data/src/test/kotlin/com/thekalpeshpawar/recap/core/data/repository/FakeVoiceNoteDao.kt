package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteCardRow
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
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
                updatedAt = updatedAt
            ))
        }
    }

    override suspend fun deleteVoiceNote(id: String) {
        rows.update { it - id }
    }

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
        failureReason: String? = this.failureReason,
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