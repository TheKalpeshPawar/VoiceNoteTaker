package com.thekalpeshpawar.recap.feature.note.impl

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineActionItemRepositoryImpl
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineVoiceNoteRepositoryImpl
import com.thekalpeshpawar.recap.core.data.utils.NetworkMonitor
import com.thekalpeshpawar.recap.core.data.utils.VoiceNoteDeleter
import com.thekalpeshpawar.recap.core.database.RecapDatabase
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.playback.AudioPlayer
import com.thekalpeshpawar.recap.core.playback.PlaybackController
import com.thekalpeshpawar.recap.feature.note.api.navigation.NoteRoute
import com.thekalpeshpawar.recap.sync.work.WorkManagerProcessingScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * [NoteViewModel] on a real in-memory Room database, the real repository, the real deleter and the real WorkManager
 * scheduler on a test WorkManager.
 */
class NoteViewModelIntegrationTest {

    private val id = "note-1"

    private lateinit var context: Context
    private lateinit var database: RecapDatabase
    private lateinit var repository: OfflineVoiceNoteRepositoryImpl
    private lateinit var scheduler: WorkManagerProcessingScheduler
    private lateinit var workManager: WorkManager
    private lateinit var audioFile: File
    private val online = MutableStateFlow(true)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(context)
        database = Room.inMemoryDatabaseBuilder(context, RecapDatabase::class.java).build()
        repository = OfflineVoiceNoteRepositoryImpl(Clock.System, database.voiceNoteDao())
        scheduler = WorkManagerProcessingScheduler(
            context,
            repository,
            OfflineActionItemRepositoryImpl(Clock.System, database.actionItemDao()),
        )
        audioFile = File(context.cacheDir, "$id.m4a").apply { writeBytes(ByteArray(16)) }
    }

    @After
    fun tearDown() {
        database.close()
        audioFile.delete()
    }

    private fun viewModel() = NoteViewModel(
        savedStateHandle = SavedStateHandle(mapOf(NoteRoute::recordingId.name to id)),
        networkMonitor = object : NetworkMonitor {
            override val isOnline: Flow<Boolean> = online
        },
        settingsRepository = FixedSettings,
        voiceNoteRepository = repository,
        processingScheduler = scheduler,
        playbackController = PlaybackController(SilentAudioPlayer(), Dispatchers.Main),
        voiceNoteDeleter = VoiceNoteDeleter(repository, scheduler, Dispatchers.IO),
        ioDispatcher = Dispatchers.IO,
    )

    private suspend fun readyNote() {
        repository.createVoiceNote(id, processingModel = null, audioPath = audioFile.path)
        repository.finishVoiceNote(id, 30.seconds, List(64) { 10 })
        repository.saveProcessingResult(id, transcript = "Hello there", title = "Sprint planning sync", summary = "A greeting.")
    }

    private suspend fun NoteViewModel.awaitState(predicate: (NoteState) -> Boolean): NoteState =
        withTimeout(5_000) { state.first(predicate) }

    private fun work(): List<WorkInfo> = workManager.getWorkInfosForUniqueWork("process-$id").get()

    @Test
    fun opensTheStoredNoteWithItsAudio() = runBlocking {
        readyNote()

        val state = viewModel().awaitState { !it.isLoading }

        assertEquals("Sprint planning sync", state.note?.title)
        assertEquals("A greeting.", state.note?.summary)
        assertEquals(NoteStatus.Ready, state.status)
        assertEquals(AudioState.Available, state.audioState)
    }

    @Test
    fun renameIsSavedAndKeptAsTheUsersTitle() = runBlocking {
        readyNote()
        val viewModel = viewModel()
        viewModel.awaitState { !it.isLoading }

        viewModel.onIntent(NoteIntent.Rename("  Weekly review  "))

        assertEquals("Weekly review", viewModel.awaitState { it.note?.title == "Weekly review" }.note?.title)
        val stored = repository.getVoiceNote(id)
        assertEquals("Weekly review", stored?.title)
        assertTrue(stored?.titleEditedByUser == true)
    }

    @Test
    fun summaryRegeneratedOfflineQueuesWorkAndShowsWaitingForNetwork() = runBlocking {
        readyNote()
        online.value = false
        val viewModel = viewModel()
        viewModel.awaitState { !it.isLoading }

        viewModel.onIntent(NoteIntent.OpenPicker(PickerFor.RegenerateSummary))
        viewModel.onIntent(NoteIntent.PickModel("gemini-3.5-flash"))

        val state = viewModel.awaitState { it.regenerating == Regenerating.Summary }
        assertEquals(NoteStatus.WaitingForNetwork, state.status)
        assertEquals("A greeting.", state.note?.summary)
        assertEquals(ProcessingStatus.PENDING, repository.getVoiceNote(id)?.processingStatus)
        assertEquals(ProcessingJob.SUMMARY, repository.getVoiceNote(id)?.processingJob)
        assertEquals(WorkInfo.State.ENQUEUED, work().single().state)
    }

    @Test
    fun tryAgainOnAFailedNoteQueuesAFullRequest() = runBlocking {
        readyNote()
        repository.failVoiceNote(id, "the model returned an error")
        val viewModel = viewModel()
        viewModel.awaitState { it.status is NoteStatus.Failed }

        viewModel.onIntent(NoteIntent.TryAgain)

        viewModel.awaitState { it.note?.processingStatus == ProcessingStatus.PENDING }
        assertEquals(ProcessingJob.FULL, repository.getVoiceNote(id)?.processingJob)
        assertEquals(WorkInfo.State.ENQUEUED, work().single().state)
    }

    @Test
    fun tryAgainWithoutAudioRepeatsOnlyTheSummary() = runBlocking {
        readyNote()
        repository.failVoiceNote(id, "the model returned an error")
        audioFile.delete()
        val viewModel = viewModel()
        viewModel.awaitState { it.audioState == AudioState.Missing && it.status is NoteStatus.Failed }

        viewModel.onIntent(NoteIntent.TryAgain)

        viewModel.awaitState { it.note?.processingStatus == ProcessingStatus.PENDING }
        assertEquals(ProcessingJob.SUMMARY, repository.getVoiceNote(id)?.processingJob)
    }

    @Test
    fun deleteRemovesTheRowTheFileAndTheWorkThenNavigatesBack() = runBlocking {
        readyNote()
        val viewModel = viewModel()
        viewModel.awaitState { !it.isLoading }
        viewModel.onIntent(NoteIntent.TryAgain)
        viewModel.awaitState { it.note?.processingStatus == ProcessingStatus.PENDING }

        viewModel.onIntent(NoteIntent.Delete)

        assertEquals(NoteEffect.NavigateBack, withTimeout(5_000) { viewModel.effects.first() })
        assertNull(repository.getVoiceNote(id))
        assertFalse(audioFile.exists())
        assertEquals(WorkInfo.State.CANCELLED, work().single().state)
    }

    /** Settings with the default models. */
    private object FixedSettings : SettingsRepository {
        override val settings: Flow<AppSettings> = MutableStateFlow(
            AppSettings(
                transcriptionModel = "gemini-3.5-flash-lite",
                summaryModel = "gemini-3.8-flash",
                retryStrategy = RetryStrategy.EXPONENTIAL,
            ),
        )
        override suspend fun setTranscriptionModel(model: String) = Unit
        override suspend fun setSummaryModel(model: String) = Unit
        override suspend fun setRetryStrategy(strategy: RetryStrategy) = Unit
    }

    /** Player that plays nothing; these tests do not play audio. */
    private class SilentAudioPlayer : AudioPlayer {
        override var listener: AudioPlayer.Listener? = null
        override fun play(file: File) = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun positionMs(): Long = 0L
        override fun durationMs(): Long? = null
        override fun release() = Unit
    }
}
