package com.thekalpeshpawar.recap.core.model

import kotlin.time.Duration
import kotlin.time.Instant

data class VoiceNote(
    val recordingId: String,
    val title: String,
    val titleEditedByUser: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val duration: Duration,
    val audioPath: String?,
    val waveform: List<Int>,
    val processingModel: String?,
    val processingStatus: ProcessingStatus,
    val processingJob: ProcessingJob?,
    val failureReason: String?,
    val waitingReason: WaitingReason?,
    val waitingModel: String?,
    val transientFailures: Int,
    val remoteFileUri: String?,
    val remoteFileExpiresAt: Instant?,
    val actionItemStatus: ActionItemStatus,
    val actionItemTransientFailures: Int,
    val actionItemFailureReason: String?,
    val transcript: String?,
    val summary: String?,
)