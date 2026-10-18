package com.thekalpeshpawar.recap.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason


@Entity(tableName = "voice_notes")
class VoiceNoteEntity(
    @PrimaryKey val recordingId: String,
    val title: String,
    val titleEditedByUser: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val durationMs: Long,
    val audioPath: String?,
    val waveform: ByteArray?,
    val processingModel: String?,
    val processingStatus: ProcessingStatus,
    val processingJob: ProcessingJob?,
    val failureReason: String?,
    val waitingReason: WaitingReason?,
    val waitingModel: String?,
    val transientFailures: Int,
    val remoteFileUri: String?,
    val remoteFileExpiresAt: Long?,
    val actionItemStatus: ActionItemStatus,
    val actionItemTransientFailures: Int,
    val actionItemFailureReason: String?,
    val transcript: String?,
    val summary: String?
)