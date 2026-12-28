package com.thekalpeshpawar.recap.feature.voicenotes.impl

import com.thekalpeshpawar.recap.core.data.utils.VoiceNoteDeleter
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.playback.PlaybackController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceNotesViewModelTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()
    private val recordingController = FakeRecordingController()
    private val scheduler = FakeProcessingScheduler()
    private val audioPlayer = FakeAudioPlayer()
    private val network = FakeNetworkMonitor()
    private lateinit var repository: FakeVoiceNoteRepository
    private lateinit var playbackController: PlaybackController

    private val now = Instant.parse("2026-11-28T06:00:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        playbackController = PlaybackController(audioPlayer, StandardTestDispatcher(TestCoroutineScheduler()))
    }

    @After
    fun tearDown() {
        playbackController.stop()
        Dispatchers.resetMain()
    }

    private fun card(
        id: String,
        audioPath: String? = null,
        createdAt: Instant = now,
        status: ProcessingStatus = ProcessingStatus.READY,
    ) = VoiceNoteCard(
        recordingId = id,
        title = id,
        createdAt = createdAt,
        duration = 12.seconds,
        waveform = emptyList(),
        audioPath = audioPath,
        processingStatus = status,
        waitingReason = null,
    )

    private fun TestScope.newViewModel(
        vararg cards: VoiceNoteCard,
        cardsFlow: Flow<List<VoiceNoteCard>>? = null,
    ): VoiceNotesViewModel {
        repository = FakeVoiceNoteRepository(cards.toList(), cardsFlow)
        val viewModel = VoiceNotesViewModel(
            savedStateHandle = androidx.lifecycle.SavedStateHandle(),
            recordingController = recordingController,
            playbackController = playbackController,
            voiceNoteDeleter = VoiceNoteDeleter(repository, scheduler, dispatcher),
            voiceNoteRepository = repository,
            networkMonitor = network,
            settingsRepository = FakeSettingsRepository(),
            clock = clock,
            ioDispatcher = dispatcher,
        )
        backgroundScope.launch { viewModel.state.collect {} }
        return viewModel
    }

    private fun VoiceNotesViewModel.cardIds(): List<String> =
        state.value.groups.flatMap { group -> group.items.map { it.card.recordingId } }

    @Test
    fun `the screen shows loading until the recordings have been read`() = runTest(dispatcher) {
        val viewModel = newViewModel(cardsFlow = MutableSharedFlow())

        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `the state lists the recordings with the default model`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("a"))

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(listOf("a"), viewModel.cardIds())
        assertEquals("gemini-3.5-flash-lite", state.recordModel)
    }

    @Test
    fun `the waiting for network chip follows the connection`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("a", status = ProcessingStatus.PENDING))

        network.isOnline.value = false
        assertEquals(CardChip.WaitingForNetwork, viewModel.state.value.groups.single().items.single().chip)
        network.isOnline.value = true
        assertEquals(CardChip.None, viewModel.state.value.groups.single().items.single().chip)
    }

    @Test
    fun `a picked model is used for the next recording only`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(VoiceNotesIntent.PickModel("gemini-3.8-flash"))
        assertEquals("gemini-3.8-flash", viewModel.state.value.recordModel)
        viewModel.onIntent(VoiceNotesIntent.StartRecording)
        viewModel.onIntent(VoiceNotesIntent.StartRecording)

        assertEquals(listOf("gemini-3.8-flash", null), recordingController.startedModels)
        assertEquals("gemini-3.5-flash-lite", viewModel.state.value.recordModel)
    }

    @Test
    fun `pause or resume and stop go to the recorder`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(VoiceNotesIntent.PauseResumeRecording)
        viewModel.onIntent(VoiceNotesIntent.StopRecording)

        assertEquals(1, recordingController.pauseResumeCount)
        assertEquals(1, recordingController.stopCount)
    }

    @Test
    fun `toggle play plays a card and pauses it on the second tap`() = runTest(dispatcher) {
        val file = folder.newFile("a.m4a")
        val viewModel = newViewModel(card("a", file.path))

        viewModel.onIntent(VoiceNotesIntent.TogglePlay("a"))
        assertTrue(viewModel.state.value.playback.isPlaying)
        viewModel.onIntent(VoiceNotesIntent.TogglePlay("a"))

        assertFalse(viewModel.state.value.playback.isPlaying)
        assertEquals(listOf(file), audioPlayer.playedFiles)
    }

    @Test
    fun `playing a card without a file or without a path reports that it could not play`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("gone", folder.root.resolve("gone.m4a").path), card("no-path"))

        viewModel.onIntent(VoiceNotesIntent.TogglePlay("gone"))
        assertEquals(VoiceNotesEffect.ShowPlayFailed, viewModel.effects.first())
        viewModel.onIntent(VoiceNotesIntent.TogglePlay("no-path"))
        assertEquals(VoiceNotesEffect.ShowPlayFailed, viewModel.effects.first())

        assertTrue(audioPlayer.playedFiles.isEmpty())
    }

    @Test
    fun `swipe hides the card at once and Undo brings it back without deleting anything`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("a"), card("b"))

        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("a"))
        assertEquals(listOf("b"), viewModel.cardIds())
        assertEquals(VoiceNotesEffect.ShowNoteDeleted("a"), viewModel.effects.first())

        viewModel.onIntent(VoiceNotesIntent.UndoDelete)
        viewModel.onIntent(VoiceNotesIntent.ConfirmDelete("a"))

        assertEquals(listOf("a", "b"), viewModel.cardIds())
        assertTrue(scheduler.cancelled.isEmpty())
        assertTrue(repository.deletedIds.isEmpty())
    }

    @Test
    fun `a confirmed delete cancels the work and removes the row and the audio file`() = runTest(dispatcher) {
        val file = folder.newFile("a.m4a")
        val viewModel = newViewModel(card("a", file.path))

        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("a"))
        viewModel.onIntent(VoiceNotesIntent.ConfirmDelete("a"))

        assertEquals(listOf("a"), scheduler.cancelled)
        assertEquals(listOf("a"), repository.deletedIds)
        assertFalse(file.exists())
        assertTrue(viewModel.state.value.groups.isEmpty())
    }

    @Test
    fun `a second swipe deletes the first card once, and Undo restores only the second`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("a"), card("b"), card("c"))

        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("a"))
        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("b"))
        viewModel.onIntent(VoiceNotesIntent.ConfirmDelete("a"))
        viewModel.onIntent(VoiceNotesIntent.UndoDelete)

        assertEquals(listOf("a"), repository.deletedIds)
        assertEquals(listOf("b", "c"), viewModel.cardIds())
    }

    @Test
    fun `a repeated swipe of the same card neither deletes it nor blocks its Undo`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("a"), card("b"))

        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("a"))
        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("a"))
        viewModel.onIntent(VoiceNotesIntent.UndoDelete)

        assertTrue(repository.deletedIds.isEmpty())
        assertEquals(listOf("a", "b"), viewModel.cardIds())
    }

    @Test
    fun `hiding the last card of a day removes that day's header`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("today"), card("yesterday", createdAt = now - 1.days))

        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("today"))

        assertEquals(listOf(DateHeader.Yesterday), viewModel.state.value.groups.map { it.header })
    }

    @Test
    fun `deleting the playing card stops playback`() = runTest(dispatcher) {
        val file = folder.newFile("a.m4a")
        val viewModel = newViewModel(card("a", file.path))
        viewModel.onIntent(VoiceNotesIntent.TogglePlay("a"))

        viewModel.onIntent(VoiceNotesIntent.SwipeDelete("a"))

        assertNull(viewModel.state.value.playback.recordingId)
    }

    @Test
    fun `open note and settings become navigation effects`() = runTest(dispatcher) {
        val viewModel = newViewModel(card("a"))

        viewModel.onIntent(VoiceNotesIntent.OpenNote("a"))
        assertEquals(VoiceNotesEffect.NavigateToNote("a"), viewModel.effects.first())
        viewModel.onIntent(VoiceNotesIntent.OpenSettings)
        assertEquals(VoiceNotesEffect.NavigateToSettings, viewModel.effects.first())
    }
}
