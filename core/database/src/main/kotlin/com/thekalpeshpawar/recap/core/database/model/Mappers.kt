package com.thekalpeshpawar.recap.core.database.model

import androidx.room.PrimaryKey
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

fun VoiceNoteEntity.asExternalModel(): VoiceNote  = VoiceNote(
    recordingId = this.recordingId,
    title = this.title,
    titleEditedByUser = this.titleEditedByUser,
    createdAt = Instant.fromEpochMilliseconds(this.createdAt),
    updatedAt = Instant.fromEpochMilliseconds(this.updatedAt),
    duration = this.durationMs.milliseconds,
    audioPath = this.audioPath,
    waveform = waveform?.map {
        it.toInt()
    } ?: emptyList(),
    processingModel = this.processingModel,
    processingStatus = this.processingStatus,
    processingJob = this.processingJob,
    failureReason = this.failureReason,
    waitingReason = this.waitingReason,
    waitingModel = this.waitingModel,
    transientFailures = this.transientFailures,
    remoteFileUri = this.remoteFileUri,
    remoteFileExpiresAt = this.remoteFileExpiresAt?.let {
        Instant.fromEpochMilliseconds(it)
    },
    actionItemStatus = this.actionItemStatus,
    actionItemTransientFailures = this.actionItemTransientFailures,
    actionItemFailureReason = this.actionItemFailureReason,
    transcript = this.transcript,
    summary = this.summary,
)

fun VoiceNote.asEntity(): VoiceNoteEntity = VoiceNoteEntity(
    recordingId = this.recordingId,
    title = this.title,
    titleEditedByUser = this.titleEditedByUser,
    createdAt = this.createdAt.toEpochMilliseconds(),
    updatedAt = this.updatedAt.toEpochMilliseconds(),
    durationMs = this.duration.inWholeMilliseconds,
    audioPath = this.audioPath,
    waveform = this.waveform.map {
        it.toByte()
    }.toByteArray(),
    processingModel = this.processingModel,
    processingStatus = this.processingStatus,
    processingJob = this.processingJob,
    failureReason = this.failureReason,
    waitingReason = this.waitingReason,
    waitingModel = this.waitingModel,
    transientFailures = this.transientFailures,
    remoteFileUri = this.remoteFileUri,
    remoteFileExpiresAt = this.remoteFileExpiresAt?.toEpochMilliseconds(),
    actionItemStatus = this.actionItemStatus,
    actionItemTransientFailures = this.actionItemTransientFailures,
    actionItemFailureReason = this.actionItemFailureReason,
    transcript = this.transcript,
    summary = this.summary,
)

fun VoiceNoteCardRow.asExternalModel(): VoiceNoteCard = VoiceNoteCard(
    recordingId = this.recordingId,
    title = this.title,
    createdAt = Instant.fromEpochMilliseconds(this.createdAt),
    duration = this.durationMs.milliseconds,
    waveform = this.waveform?.map {
        it.toInt()
    }?: listOf(),
    audioPath = this.audioPath,
    processingStatus = this.processingStatus,
    waitingReason = this.waitingReason,
)
