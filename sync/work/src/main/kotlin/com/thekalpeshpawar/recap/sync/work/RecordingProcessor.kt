package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.data.utils.isUploadReusable
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.WaitingReason
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.network.gemini.GeminiRequests
import com.thekalpeshpawar.recap.core.network.gemini.ProcessingResult
import com.thekalpeshpawar.recap.core.network.gemini.SummaryResult
import com.thekalpeshpawar.recap.core.network.gemini.decodeOutput
import com.thekalpeshpawar.recap.core.notifications.ProcessingNotifier
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

/**
 * Turns one recording into its transcript, title and summary, and decides what happens when Gemini fails.
 */
class RecordingProcessor @Inject constructor(
    private val voiceNoteRepository: VoiceNoteRepository,
    private val apiKeyRepository: ApiKeyRepository,
    private val settingsRepository: SettingsRepository,
    private val geminiNetworkDataSource: GeminiNetworkDataSource,
    private val processingScheduler: ProcessingScheduler,
    private val processingNotifier: ProcessingNotifier,
    private val json: Json,
    private val clock: Clock,
) {

    /** Processes recording [id] with [requestModel], or with the recording's or the default model when null. */
    suspend fun process(
        id: String,
        requestModel: String?
    ) {
        val note = voiceNoteRepository.getVoiceNote(id) ?: return

        val key = apiKeyRepository.currentKey()

        if (key == null) {
            voiceNoteRepository.setWaiting(
                id,
                WaitingReason.NO_API_KEY,
                null
            )
            return
        }

        val settings = settingsRepository.settings.first()

        val model = requestModel
            ?: note.processingModel
            ?: settings.transcriptionModel

        val audioPath = note.audioPath

        if (audioPath == null || !File(audioPath).exists()) {
            voiceNoteRepository.failVoiceNote(
                id,
                FailureReasons.AUDIO_MISSING
            )
            return
        }

        val audioFile = File(audioPath)
        val reusableUri = note.remoteFileUri.takeIf {
            isUploadReusable(expiresAt = note.remoteFileExpiresAt, now = clock.now())
        }

        try {
            runRequest(id, model, audioFile, reusableUri)
        } catch (exception: CancellationException) {
            throw exception
        } catch (error: NetworkError.NotRetryable) {
            if (reusableUri != null && error.httpCode == UPLOAD_GONE_CODE) {
                voiceNoteRepository.clearUpload(id)
                retryWithNewUpload(id, requestModel, model, settings, audioFile)
            } else {
                handleFailure(id, requestModel, model, settings, ProcessingJob.FULL, error)
            }
        } catch (error: NetworkError) {
            handleFailure(id, requestModel, model, settings, ProcessingJob.FULL, error)
        }
    }

    suspend fun summarize(
        id: String,
        requestModel: String?
    ) {
        val note = voiceNoteRepository.getVoiceNote(id) ?: return

        val key = apiKeyRepository.currentKey()
        if (key == null) {
            voiceNoteRepository.setWaiting(id, WaitingReason.NO_API_KEY, null)
            return
        }

        val model = requestModel ?: settingsRepository.settings.first().summaryModel

        val transcript = note.transcript
        if (transcript.isNullOrBlank()) {
            voiceNoteRepository.failVoiceNote(id, FailureReasons.TRANSCRIPT_MISSING)
            return
        }

        try {
            voiceNoteRepository.markProcessing(id)

            val processingResult = geminiNetworkDataSource.createInteraction(
                GeminiRequests.summary(model, transcript)
            ).decodeOutput<SummaryResult>(json)

            voiceNoteRepository.saveSummary(id, titleOrCurrent(id, processingResult.title), processingResult.summary)
        } catch (e: CancellationException) {
            throw e
        } catch (error: NetworkError) {
            handleFailure(
                id,
                requestModel = requestModel,
                model = model,
                settings = settingsRepository.settings.first(),
                job = ProcessingJob.SUMMARY,
                error = error,
            )
        }
    }

    /** Uploads the audio again and sends the request once more, after a reused upload turned out to be gone (HTTP 403). */
    private suspend fun retryWithNewUpload(
        id: String,
        requestModel: String?,
        model: String,
        settings: AppSettings,
        audioFile: File
    ) {
        try {
            runRequest(id, model, audioFile, reusableUri = null)
        } catch (exception: CancellationException) {
            throw exception
        } catch (error: NetworkError) {
            handleFailure(id, requestModel, model, settings, ProcessingJob.FULL, error)
        }
    }

    /**
     * Uses [reusableUri] or uploads [audioFile], asks Gemini, saves the result, then deletes and clears the upload.
     */
    private suspend fun runRequest(
        id: String,
        model: String,
        audioFile: File,
        reusableUri: String?
    ) {
        voiceNoteRepository.markProcessing(id)

        val uploadedAudioUri = if (reusableUri != null) {
            reusableUri
        } else {
            val uploaded = geminiNetworkDataSource.uploadAudio(audioFile)
            voiceNoteRepository.saveUpload(
                id,
                uploaded.uri,
                uploaded.expiresAt
            )
            uploaded.uri
        }

        val processingResult = geminiNetworkDataSource.createInteraction(
            request = GeminiRequests.processing(model, uploadedAudioUri)
        ).decodeOutput<ProcessingResult>(json)

        voiceNoteRepository.saveProcessingResult(
            id,
            processingResult.transcript,
            titleOrCurrent(id, processingResult.title),
            processingResult.summary.ifBlank { null }
        )

        val savedTitle = voiceNoteRepository.getVoiceNote(id)?.title ?: processingResult.title
        processingNotifier.notesReady(id, savedTitle)

        try {
            geminiNetworkDataSource.deleteFile(uploadedAudioUri)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
        }
        voiceNoteRepository.clearUpload(id)
    }

    private suspend fun handleFailure(
        id: String,
        requestModel: String?,
        model: String,
        settings: AppSettings,
        job: ProcessingJob,
        error: NetworkError
    ) {
        when (error) {
            is NetworkError.RateLimited -> {
                voiceNoteRepository.setWaiting(id, WaitingReason.RATE_LIMITED, model)
                processingScheduler.scheduleRetry(
                    id,
                    job,
                    requestModel,
                    RetryPolicy.rateLimitDelay(error.retryDelay)
                )
            }

            is NetworkError.Retryable -> {
                val failures = voiceNoteRepository.addTransientFailure(id)
                val delay = RetryPolicy.transientDelay(settings.retryStrategy, failures)
                if (delay != null) {
                    processingScheduler.scheduleRetry(id, job, requestModel, delay)
                } else {
                    voiceNoteRepository.failVoiceNote(id, error.message ?: NETWORK_ERROR)
                    notifyFailed(id)
                }
            }

            is NetworkError.NotRetryable -> {
                voiceNoteRepository.failVoiceNote(id, error.reason ?: error.message ?: API_ERROR)
                notifyFailed(id)
            }
        }
    }

    /** [title], or the note's current title when Gemini gave none (a recording without speech). */
    private suspend fun titleOrCurrent(id: String, title: String): String =
        title.ifBlank { voiceNoteRepository.getVoiceNote(id)?.title.orEmpty() }

    private suspend fun notifyFailed(id: String) {
        val title = voiceNoteRepository.getVoiceNote(id)?.title ?: return
        processingNotifier.processingFailed(id, title)
    }

    private companion object {
        const val UPLOAD_GONE_CODE = 403
        const val NETWORK_ERROR = "NETWORK_ERROR"
        const val API_ERROR = "API_ERROR"
    }
}
