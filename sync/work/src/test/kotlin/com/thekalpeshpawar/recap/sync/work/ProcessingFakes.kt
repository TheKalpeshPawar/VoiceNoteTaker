package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.network.model.ModelListResponse
import com.thekalpeshpawar.recap.core.network.model.file.UploadedFile
import com.thekalpeshpawar.recap.core.network.model.interaction.Content
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import com.thekalpeshpawar.recap.core.network.model.interaction.Step
import com.thekalpeshpawar.recap.core.notifications.ProcessingNotifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** A recording row as the processor reads it, with [audioPath] pointing at a real file when one is given. */
fun testNote(
    id: String = "note-1",
    audioPath: String?,
    title: String = "Recording_2026-11-26_09:00:00",
    titleEditedByUser: Boolean = false,
    processingModel: String? = null,
    remoteFileUri: String? = null,
    remoteFileExpiresAt: Instant? = null,
    transientFailures: Int = 0,
    transcript: String? = null,
    summary: String? = null,
) = VoiceNote(
    recordingId = id,
    title = title,
    titleEditedByUser = titleEditedByUser,
    createdAt = Instant.parse("2026-11-26T09:00:00Z"),
    updatedAt = Instant.parse("2026-11-26T09:00:00Z"),
    duration = 30.seconds,
    audioPath = audioPath,
    waveform = List(64) { 0 },
    processingModel = processingModel,
    processingStatus = ProcessingStatus.PENDING,
    processingJob = ProcessingJob.FULL,
    failureReason = null,
    waitingReason = null,
    waitingModel = null,
    transientFailures = transientFailures,
    remoteFileUri = remoteFileUri,
    remoteFileExpiresAt = remoteFileExpiresAt,
    actionItemStatus = ActionItemStatus.NONE,
    actionItemTransientFailures = 0,
    actionItemFailureReason = null,
    transcript = transcript,
    summary = summary,
)

/** [VoiceNoteRepository] over one map of rows, following the rules of the real queries. */
class FakeProcessingRepository(vararg notes: VoiceNote) : VoiceNoteRepository {

    val rows = notes.associateBy { it.recordingId }.toMutableMap()

    fun row(id: String = "note-1"): VoiceNote = rows.getValue(id)

    private fun update(id: String, change: (VoiceNote) -> VoiceNote) {
        rows[id]?.let { rows[id] = change(it) }
    }

    override suspend fun getVoiceNote(id: String): VoiceNote? = rows[id]

    override suspend fun markProcessing(id: String) = update(id) {
        it.copy(processingStatus = ProcessingStatus.PROCESSING, waitingReason = null, waitingModel = null)
    }

    override suspend fun setWaiting(id: String, reason: WaitingReason, model: String?) = update(id) {
        it.copy(processingStatus = ProcessingStatus.PENDING, waitingReason = reason, waitingModel = model)
    }

    override suspend fun addTransientFailure(id: String): Int {
        update(id) { it.copy(processingStatus = ProcessingStatus.PENDING, transientFailures = it.transientFailures + 1) }
        return rows[id]?.transientFailures ?: 0
    }

    override suspend fun saveUpload(id: String, uri: String, expiresAt: Instant) = update(id) {
        it.copy(remoteFileUri = uri, remoteFileExpiresAt = expiresAt)
    }

    override suspend fun clearUpload(id: String) = update(id) {
        it.copy(remoteFileUri = null, remoteFileExpiresAt = null)
    }

    override suspend fun saveProcessingResult(id: String, transcript: String, title: String, summary: String?) =
        update(id) {
            it.copy(
                processingStatus = ProcessingStatus.READY,
                transcript = transcript,
                summary = summary,
                title = if (it.titleEditedByUser) it.title else title,
                processingJob = null,
                waitingReason = null,
                waitingModel = null,
                failureReason = null,
                transientFailures = 0,
            )
        }

    override suspend fun saveSummary(id: String, title: String, summary: String) = update(id) {
        it.copy(
            processingStatus = ProcessingStatus.READY,
            summary = summary,
            title = if (it.titleEditedByUser) it.title else title,
            processingJob = null,
            waitingReason = null,
            waitingModel = null,
            failureReason = null,
            transientFailures = 0,
        )
    }

    override suspend fun failVoiceNote(recordingId: String, reason: String) = update(recordingId) {
        it.copy(processingStatus = ProcessingStatus.FAILED, failureReason = reason, processingJob = null)
    }

    override suspend fun createVoiceNote(recordingId: String, processingModel: String?, audioPath: String) = Unit
    override suspend fun finishVoiceNote(recordingId: String, duration: Duration, waveform: List<Int>) = Unit
    override suspend fun failInterruptedRecordings(startedBefore: Instant): List<String> = emptyList()
    override fun observeCards(): Flow<List<VoiceNoteCard>> = emptyFlow()
    override fun observeVoiceCard(id: String): Flow<VoiceNote?> = emptyFlow()
    override suspend fun renameVoiceNote(id: String, title: String) = Unit
    override suspend fun updateStatus(id: String, status: ProcessingStatus) = Unit
    override suspend fun delete(id: String) = Unit
    override suspend fun requestProcessing(id: String, job: ProcessingJob) = Unit
    override suspend fun idsWaitingForKey(): List<String> = emptyList()
}

/** [ApiKeyRepository] holding [key] in memory. */
class FakeApiKeyRepository(var key: String? = "test-key") : ApiKeyRepository {
    override val keyState: Flow<ApiKeyState> = emptyFlow()
    override suspend fun currentKey(): String? = key
    override suspend fun saveKey(key: String) { this.key = key }
    override suspend fun removeKey() { key = null }
}

/** [SettingsRepository] holding [current] in memory. */
class FakeSettingsRepository(
    var current: AppSettings = AppSettings(
        transcriptionModel = "default-model",
        summaryModel = "summary-model",
        retryStrategy = RetryStrategy.EXPONENTIAL,
    ),
) : SettingsRepository {
    override val settings: Flow<AppSettings> get() = flowOf(current)
    override suspend fun setTranscriptionModel(model: String) = Unit
    override suspend fun setSummaryModel(model: String) = Unit
    override suspend fun setRetryStrategy(strategy: RetryStrategy) { current = current.copy(retryStrategy = strategy) }
    override val onboardingCompleted = kotlinx.coroutines.flow.flowOf(true)
    override suspend fun setOnboardingCompleted() = Unit
    override suspend fun setTaskRemindersEnabled(enabled: Boolean) = Unit
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
}

/**
 * [GeminiNetworkDataSource] that records calls and answers with [answer], or throws [interactionErrors] in order
 * (one per call, then succeeds).
 */
class FakeProcessingNetwork : GeminiNetworkDataSource {

    var answer = """{"transcript": "Spoken words", "title": "Sprint review", "summary": "A short summary."}"""
    val interactionErrors = ArrayDeque<NetworkError>()
    var uploadError: NetworkError? = null
    var deleteError: Exception? = null
    var uploadExpiresAt: Instant = Instant.parse("2026-11-28T09:00:00Z")

    val uploads = mutableListOf<File>()
    val requests = mutableListOf<InteractionRequest>()
    val deleted = mutableListOf<String>()

    override suspend fun uploadAudio(file: File): UploadedFile {
        uploadError?.let { throw it }
        uploads += file
        return UploadedFile(uri = "files/upload-${uploads.size}", expiresAt = uploadExpiresAt)
    }

    override suspend fun createInteraction(request: InteractionRequest): InteractionResponse {
        requests += request
        interactionErrors.removeFirstOrNull()?.let { throw it }
        return InteractionResponse(
            status = "completed",
            steps = listOf(Step(type = "model_output", content = listOf(Content(type = "text", text = answer)))),
        )
    }

    override suspend fun deleteFile(fileUri: String) {
        deleteError?.let { throw it }
        deleted += fileUri
    }

    override suspend fun checkKey(key: String) = Unit
    override suspend fun listModels(): ModelListResponse = TODO("Not used in these tests")
}

/** [ProcessingScheduler] that records the retries it is asked for. */
class FakeProcessingScheduler : ProcessingScheduler {

    data class Retry(val id: String, val job: ProcessingJob, val requestModel: String?, val delay: Duration)

    val retries = mutableListOf<Retry>()

    override suspend fun request(id: String, job: ProcessingJob, requestModel: String?) = Unit

    override fun scheduleRetry(id: String, job: ProcessingJob, requestModel: String?, delay: Duration) {
        retries += Retry(id, job, requestModel, delay)
    }

    /** Ids whose action items were requested, in order. */
    val actionItemRequests = mutableListOf<String>()

    /** Action items retries as (id, delay), in order. */
    val actionItemRetries = mutableListOf<Pair<String, Duration>>()

    override suspend fun requestActionItems(id: String) {
        actionItemRequests += id
    }

    override fun scheduleActionItemsRetry(id: String, delay: Duration) {
        actionItemRetries += id to delay
    }

    override suspend fun resumeWaitingForKey() = Unit

    override fun cancel(id: String) = Unit
}

/** Clock that always returns [now]. */
class FixedClock(private val now: Instant) : kotlin.time.Clock {
    override fun now(): Instant = now
}

/** [ProcessingNotifier] that records the notifications it is asked to post. */
class FakeProcessingNotifier : ProcessingNotifier {

    val ready = mutableListOf<Pair<String, String>>()
    val failed = mutableListOf<Pair<String, String>>()

    override fun notesReady(recordingId: String, title: String) {
        ready += recordingId to title
    }

    override fun processingFailed(recordingId: String, title: String) {
        failed += recordingId to title
    }
}
