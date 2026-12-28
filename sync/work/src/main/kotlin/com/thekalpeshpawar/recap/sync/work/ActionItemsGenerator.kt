package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.network.gemini.ActionItemsResult
import com.thekalpeshpawar.recap.core.network.gemini.GeminiRequests
import com.thekalpeshpawar.recap.core.network.gemini.decodeOutput
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.toJavaInstant

/** Generates the action items of one note from its transcript, and decides what happens when Gemini fails. */
class ActionItemsGenerator @Inject constructor(
    private val voiceNoteRepository: VoiceNoteRepository,
    private val actionItemRepository: ActionItemRepository,
    private val apiKeyRepository: ApiKeyRepository,
    private val settingsRepository: SettingsRepository,
    private val geminiNetworkDataSource: GeminiNetworkDataSource,
    private val processingScheduler: ProcessingScheduler,
    private val json: Json,
    private val zone: ZoneId,
) {

    /** Asks the default summary model for the action items of note [id] and replaces the note's items with them. */
    suspend fun generate(id: String) {
        val note = voiceNoteRepository.getVoiceNote(id) ?: return
        val transcript = note.transcript
        if (transcript.isNullOrBlank()) {
            actionItemRepository.fail(id, FailureReasons.TRANSCRIPT_MISSING)
            return
        }
        if (apiKeyRepository.currentKey() == null) {
            actionItemRepository.fail(id, FailureReasons.NO_API_KEY)
            return
        }
        val settings = settingsRepository.settings.first()
        val recordedOn = note.createdAt.toJavaInstant().atZone(zone).toLocalDate()

        try {
            actionItemRepository.setStatus(id, ActionItemStatus.PROCESSING)
            val result = geminiNetworkDataSource.createInteraction(
                GeminiRequests.actionItems(settings.summaryModel, transcript, recordedOn)
            ).decodeOutput<ActionItemsResult>(json)
            actionItemRepository.replaceActionItems(id, result.actionItems.mapNotNull { it.toNewActionItem() })
        } catch (exception: CancellationException) {
            throw exception
        } catch (error: NetworkError.RateLimited) {
            actionItemRepository.setStatus(id, ActionItemStatus.PENDING)
            processingScheduler.scheduleActionItemsRetry(id, RetryPolicy.rateLimitDelay(error.retryDelay))
        } catch (error: NetworkError.Retryable) {
            val failures = actionItemRepository.addTransientFailure(id)
            val delay = RetryPolicy.transientDelay(settings.retryStrategy, failures)
            if (delay != null) {
                actionItemRepository.setStatus(id, ActionItemStatus.PENDING)
                processingScheduler.scheduleActionItemsRetry(id, delay)
            } else {
                actionItemRepository.fail(id, error.message ?: NETWORK_ERROR)
            }
        } catch (error: NetworkError.NotRetryable) {
            actionItemRepository.fail(id, error.reason ?: error.message ?: API_ERROR)
        }
    }

    private fun com.thekalpeshpawar.recap.core.network.gemini.ActionItemDto.toNewActionItem(): NewActionItem? {
        val text = task.trim()
        if (text.isEmpty()) return null
        val due = dueDate?.let {
            try {
                LocalDate.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
        return NewActionItem(task = text, owner = owner?.trim()?.ifEmpty { null }, dueDate = due)
    }

    private companion object {
        const val NETWORK_ERROR = "NETWORK_ERROR"
        const val API_ERROR = "API_ERROR"
    }
}
