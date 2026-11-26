package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.isUploadReusable
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.WaitingReason
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.network.gemini.GeminiRequests
import com.thekalpeshpawar.recap.core.network.gemini.ProcessingResult
import com.thekalpeshpawar.recap.core.network.gemini.decodeOutput
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

class RecordingProcessor @Inject constructor(
    private val voiceNoteRepository: VoiceNoteRepository,
    private val apiKeyRepository: ApiKeyRepository,
    private val settingsRepository: SettingsRepository,
    private val geminiNetworkDataSource: GeminiNetworkDataSource,
    private val json: Json,
    private val clock: Clock,
) {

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

        val model = requestModel
            ?: note.processingModel
            ?: settingsRepository.settings.first().transcriptionModel

        val audioPath = note.audioPath

        if (audioPath == null || !File(audioPath).exists()) {
            voiceNoteRepository.failVoiceNote(
                id,
                FailureReasons.AUDIO_MISSING
            )
            return
        }

        voiceNoteRepository.markProcessing(id)

        val isUriReusable = isUploadReusable(
            expiresAt = note.remoteFileExpiresAt,
            now = clock.now()
        )
        val storedUri = note.remoteFileUri

        val uploadedAudioUri = if (isUriReusable && storedUri != null) {
            storedUri
        } else {
            val uploaded = geminiNetworkDataSource.uploadAudio(
                File(audioPath)
            )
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
            processingResult.title,
            processingResult.summary.ifBlank { null }
        )

        try {
            geminiNetworkDataSource.deleteFile(uploadedAudioUri)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
        }
        voiceNoteRepository.clearUpload(id)
    }
}
