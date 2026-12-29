package com.thekalpeshpawar.recap.feature.voicenotes.impl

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
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.playback.AudioPlayer
import com.thekalpeshpawar.recap.core.recording.RecorderState
import com.thekalpeshpawar.recap.core.recording.RecordingController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import java.io.File
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * [RecordingController] that records the commands it receives.
 *
 * @property startedModels the model passed to each `start`, in order; null means the default.
 */
class FakeRecordingController : RecordingController {
    override val state = MutableStateFlow<RecorderState>(RecorderState.Idle)
    val startedModels = mutableListOf<String?>()
    var pauseResumeCount = 0
        private set
    var stopCount = 0
        private set

    override fun start(processingModel: String?) {
        startedModels += processingModel
    }

    override fun pauseResume() {
        pauseResumeCount++
    }

    override fun stop() {
        stopCount++
    }
}

/**
 * [VoiceNoteRepository] over an in-memory list of cards; only the calls the main screen makes are implemented.
 *
 * @property cards the stored cards, newest first; `observeCards` emits every change.
 * @property deletedIds every id passed to `delete`, in order.
 */
class FakeVoiceNoteRepository(
    cards: List<VoiceNoteCard>,
    private val cardsFlow: Flow<List<VoiceNoteCard>>? = null,
) : VoiceNoteRepository {
    val cards = MutableStateFlow(cards)
    val deletedIds = mutableListOf<String>()

    override fun observeCards(): Flow<List<VoiceNoteCard>> = cardsFlow ?: cards

    override suspend fun getVoiceNote(id: String): VoiceNote? =
        cards.value.firstOrNull { it.recordingId == id }?.let { card ->
            VoiceNote(
                recordingId = card.recordingId,
                title = card.title,
                titleEditedByUser = false,
                createdAt = card.createdAt,
                updatedAt = card.createdAt,
                duration = card.duration,
                audioPath = card.audioPath,
                waveform = card.waveform,
                processingModel = null,
                processingStatus = card.processingStatus,
                processingJob = null,
                failureReason = null,
                waitingReason = card.waitingReason,
                waitingModel = null,
                transientFailures = 0,
                remoteFileUri = null,
                remoteFileExpiresAt = null,
                actionItemStatus = ActionItemStatus.NONE,
                actionItemTransientFailures = 0,
                actionItemFailureReason = null,
                transcript = null,
                summary = null,
            )
        }

    override suspend fun delete(id: String) {
        deletedIds += id
        cards.update { list -> list.filterNot { it.recordingId == id } }
    }

    override suspend fun createVoiceNote(recordingId: String, processingModel: String?, audioPath: String) = TODO()
    override suspend fun finishVoiceNote(recordingId: String, duration: Duration, waveform: List<Int>) = TODO()
    override suspend fun failInterruptedRecordings(startedBefore: Instant): List<String> = TODO()
    override fun observeVoiceCard(id: String): Flow<VoiceNote?> = TODO()
    override suspend fun renameVoiceNote(id: String, title: String) = TODO()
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

/** [ProcessingScheduler] that records the ids it cancels. */
class FakeProcessingScheduler : ProcessingScheduler {
    val cancelled = mutableListOf<String>()

    override suspend fun request(id: String, job: ProcessingJob, requestModel: String?) = Unit
    override fun scheduleRetry(id: String, job: ProcessingJob, requestModel: String?, delay: Duration) = Unit
    override suspend fun requestActionItems(id: String) = Unit
    override fun scheduleActionItemsRetry(id: String, delay: kotlin.time.Duration) = Unit
    override suspend fun resumeWaitingForKey() = Unit
    override fun cancel(id: String) {
        cancelled += id
    }
}

/** [NetworkMonitor] whose connection the test switches. */
class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    override val isOnline = MutableStateFlow(online)
}

/** [SettingsRepository] with fixed settings. */
class FakeSettingsRepository : SettingsRepository {
    override val settings: Flow<AppSettings> =
        flowOf(AppSettings("gemini-3.5-flash-lite", "gemini-3.8-flash", RetryStrategy.EXPONENTIAL))

    override suspend fun setTranscriptionModel(model: String) = Unit
    override suspend fun setSummaryModel(model: String) = Unit
    override suspend fun setRetryStrategy(strategy: RetryStrategy) = Unit
    override val onboardingCompleted = kotlinx.coroutines.flow.flowOf(true)
    override suspend fun setOnboardingCompleted() = Unit
    override suspend fun setTaskRemindersEnabled(enabled: Boolean) = Unit
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
}

/**
 * [AudioPlayer] that reports playing and paused at once, as ExoPlayer reports them later.
 *
 * @property playedFiles every file passed to `play`, in order.
 */
class FakeAudioPlayer : AudioPlayer {
    override var listener: AudioPlayer.Listener? = null
    val playedFiles = mutableListOf<File>()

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

    override fun seekTo(positionMs: Long) = Unit
    override fun positionMs(): Long = 0
    override fun durationMs(): Long? = null
    override fun release() = Unit
}
