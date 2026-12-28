package com.thekalpeshpawar.recap.feature.note.impl

import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.NetworkMonitor
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import com.thekalpeshpawar.recap.core.playback.AudioPlayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** A note with sensible defaults for tests. */
fun testNote(
    id: String = "a",
    status: ProcessingStatus = ProcessingStatus.READY,
    job: ProcessingJob? = null,
    waitingReason: WaitingReason? = null,
    waitingModel: String? = null,
    failureReason: String? = null,
    transcript: String? = "Hello there",
    summary: String? = "A greeting.",
    audioPath: String? = null,
    processingModel: String? = null,
) = VoiceNote(
    recordingId = id,
    title = "Sprint planning sync",
    titleEditedByUser = false,
    createdAt = Instant.parse("2026-11-28T05:12:00Z"),
    updatedAt = Instant.parse("2026-11-28T05:12:00Z"),
    duration = 100.seconds,
    audioPath = audioPath,
    waveform = emptyList(),
    processingModel = processingModel,
    processingStatus = status,
    processingJob = job,
    failureReason = failureReason,
    waitingReason = waitingReason,
    waitingModel = waitingModel,
    transientFailures = 0,
    remoteFileUri = null,
    remoteFileExpiresAt = null,
    actionItemStatus = ActionItemStatus.NONE,
    actionItemTransientFailures = 0,
    actionItemFailureReason = null,
    transcript = transcript,
    summary = summary,
)

/**
 * [VoiceNoteRepository] over one stored note; only the calls the note screen makes are implemented.
 *
 * @property renamed every title passed to `renameVoiceNote`, in order.
 */
class FakeNoteRepository(note: VoiceNote?) : VoiceNoteRepository {
    val note = MutableStateFlow(note)
    val renamed = mutableListOf<String>()

    override fun observeVoiceCard(id: String): Flow<VoiceNote?> = note.map { it?.takeIf { n -> n.recordingId == id } }
    override suspend fun getVoiceNote(id: String): VoiceNote? = note.value?.takeIf { it.recordingId == id }
    override suspend fun renameVoiceNote(id: String, title: String) {
        renamed += title
        note.update { it?.copy(title = title, titleEditedByUser = true) }
    }
    override suspend fun delete(id: String) {
        note.value = null
    }

    override suspend fun createVoiceNote(recordingId: String, processingModel: String?, audioPath: String) = TODO()
    override suspend fun finishVoiceNote(recordingId: String, duration: Duration, waveform: List<Int>) = TODO()
    override suspend fun failInterruptedRecordings(startedBefore: Instant): List<String> = TODO()
    override fun observeCards(): Flow<List<VoiceNoteCard>> = TODO()
    override suspend fun updateStatus(id: String, status: ProcessingStatus) = TODO()
    override suspend fun failVoiceNote(recordingId: String, reason: String) = TODO()
    override suspend fun requestProcessing(id: String, job: ProcessingJob) = TODO()
    override suspend fun markProcessing(id: String) = TODO()
    override suspend fun setWaiting(id: String, reason: WaitingReason, model: String?) = TODO()
    override suspend fun addTransientFailure(id: String): Int = TODO()
    override suspend fun saveUpload(id: String, uri: String, expiresAt: Instant) = TODO()
    override suspend fun clearUpload(id: String) = TODO()
    override suspend fun saveProcessingResult(id: String, transcript: String, title: String, summary: String?) = TODO()
    override suspend fun saveSummary(id: String, title: String, summary: String) = TODO()
    override suspend fun idsWaitingForKey(): List<String> = TODO()
}

/**
 * [ProcessingScheduler] that records requests and cancellations.
 *
 * @property requests every request as (job, request model), in order.
 */
class FakeNoteScheduler : ProcessingScheduler {
    val requests = mutableListOf<Pair<ProcessingJob, String?>>()
    val cancelled = mutableListOf<String>()

    override suspend fun request(id: String, job: ProcessingJob, requestModel: String?) {
        requests += job to requestModel
    }
    override fun scheduleRetry(id: String, job: ProcessingJob, requestModel: String?, delay: Duration) = Unit
    override suspend fun requestActionItems(id: String) = Unit
    override fun scheduleActionItemsRetry(id: String, delay: kotlin.time.Duration) = Unit
    override suspend fun resumeWaitingForKey() = Unit
    override fun cancel(id: String) {
        cancelled += id
    }
}

/** [NetworkMonitor] whose connection the test switches. */
class FakeNoteNetwork(online: Boolean = true) : NetworkMonitor {
    override val isOnline = MutableStateFlow(online)
}

/** [SettingsRepository] with the default models. */
class FakeNoteSettings : SettingsRepository {
    override val settings: Flow<AppSettings> =
        flowOf(AppSettings("gemini-3.5-flash-lite", "gemini-3.8-flash", RetryStrategy.EXPONENTIAL))
    override suspend fun setTranscriptionModel(model: String) = Unit
    override suspend fun setSummaryModel(model: String) = Unit
    override suspend fun setRetryStrategy(strategy: RetryStrategy) = Unit
}

/**
 * [AudioPlayer] that reports playing at once and records seeks.
 *
 * @property seeks every position passed to `seekTo`, in milliseconds.
 */
class FakeNotePlayer : AudioPlayer {
    override var listener: AudioPlayer.Listener? = null
    val playedFiles = mutableListOf<File>()
    val seeks = mutableListOf<Long>()
    var duration: Long? = null

    override fun play(file: File) {
        playedFiles += file
        listener?.onPlayingChanged(true)
    }
    override fun pause() {
        listener?.onPlayingChanged(false)
    }
    override fun resume() {
        listener?.onPlayingChanged(true)
    }
    override fun seekTo(positionMs: Long) {
        seeks += positionMs
    }
    override fun positionMs(): Long = 0
    override fun durationMs(): Long? = duration
    override fun release() = Unit
}
