package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason

const val OCT_16_0930 = 1_792_143_000_000L
const val OCT_17_1405 = 1_792_245_900_000L
const val OCT_18_0815 = 1_792_311_300_000L

val testWaveform: ByteArray = ByteArray(64) { index -> (index * 100 / 63).toByte() }

fun testVoiceNoteEntity(
    recordingId: String,
    title: String = "Recording · $recordingId",
    titleEditedByUser: Boolean = false,
    createdAt: Long = OCT_18_0815,
    updatedAt: Long = createdAt,
    durationMs: Long = 95_000L,
    audioPath: String? = "recordings/$recordingId.m4a",
    waveform: ByteArray? = testWaveform,
    processingModel: String? = null,
    processingStatus: ProcessingStatus = ProcessingStatus.READY,
    processingJob: ProcessingJob? = null,
    failureReason: String? = null,
    waitingReason: WaitingReason? = null,
    waitingModel: String? = null,
    transientFailures: Int = 0,
    remoteFileUri: String? = null,
    remoteFileExpiresAt: Long? = null,
    actionItemStatus: ActionItemStatus = ActionItemStatus.NONE,
    actionItemFailureReason: String? = null,
    transcript: String? = "Okay so sprint review. Login screen almost done hai.",
    summary: String? = "The team reviewed the sprint and the login screen is nearly done.",
): VoiceNoteEntity = VoiceNoteEntity(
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
    actionItemTransientFailures = 0,
    actionItemFailureReason = actionItemFailureReason,
    transcript = transcript,
    summary = summary,
)

val olderReadyNote = testVoiceNoteEntity(
    recordingId = "note-older",
    title = "Sprint review",
    createdAt = OCT_16_0930,
    processingModel = "gemini-3.5-flash-lite",
)

val newerPendingNote = testVoiceNoteEntity(
    recordingId = "note-newer",
    title = "Recording · 17 Oct, 14:05",
    createdAt = OCT_17_1405,
    durationMs = 42_000L,
    processingStatus = ProcessingStatus.PENDING,
    processingJob = ProcessingJob.FULL,
    waitingReason = WaitingReason.NO_API_KEY,
    transcript = null,
    summary = null,
)

val recordingInProgress = testVoiceNoteEntity(
    recordingId = "note-recording",
    title = "Recording · 18 Oct, 08:15",
    createdAt = OCT_18_0815,
    durationMs = 0L,
    waveform = null,
    processingStatus = ProcessingStatus.RECORDING,
    transcript = null,
    summary = null,
)
