package com.thekalpeshpawar.recap.feature.note.impl

import androidx.lifecycle.SavedStateHandle
import com.thekalpeshpawar.recap.core.data.utils.VoiceNoteDeleter
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.WaitingReason
import com.thekalpeshpawar.recap.core.playback.PlaybackController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class NoteViewModelTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()
    private val scheduler = FakeNoteScheduler()
    private val player = FakeNotePlayer()
    private val network = FakeNoteNetwork()
    private val actionItems = FakeNoteActionItems()
    private lateinit var repository: FakeNoteRepository
    private lateinit var playbackController: PlaybackController

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        playbackController = PlaybackController(player, StandardTestDispatcher(TestCoroutineScheduler()))
    }

    @After
    fun tearDown() {
        playbackController.stop()
        Dispatchers.resetMain()
    }

    private fun TestScope.newViewModel(note: VoiceNote?): NoteViewModel {
        repository = FakeNoteRepository(note)
        val viewModel = NoteViewModel(
            savedStateHandle = SavedStateHandle(mapOf("recordingId" to "a")),
            networkMonitor = network,
            settingsRepository = FakeNoteSettings(),
            voiceNoteRepository = repository,
            processingScheduler = scheduler,
            playbackController = playbackController,
            voiceNoteDeleter = VoiceNoteDeleter(repository, scheduler, dispatcher),
            actionItemRepository = actionItems,
            ioDispatcher = dispatcher,
        )
        backgroundScope.launch { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun `the note is read for the route's recording id`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote())

        assertEquals("a", viewModel.state.value.note?.recordingId)
        assertEquals(NoteStatus.Ready, viewModel.state.value.status)
    }

    @Test
    fun `the status card follows the connection`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote(status = ProcessingStatus.PENDING, transcript = null, summary = null))

        network.isOnline.value = false
        assertEquals(NoteStatus.WaitingForNetwork, viewModel.state.value.status)
        network.isOnline.value = true
        assertEquals(NoteStatus.Processing, viewModel.state.value.status)
    }

    @Test
    fun `a regeneration uses the picked model once with its own job`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote())

        viewModel.onIntent(NoteIntent.OpenPicker(PickerFor.RegenerateSummary))
        assertEquals("gemini-3.8-flash", viewModel.state.value.pickerDefault)
        viewModel.onIntent(NoteIntent.PickModel("gemini-3.5-flash"))
        viewModel.onIntent(NoteIntent.OpenPicker(PickerFor.RegenerateTranscription))
        assertEquals("gemini-3.5-flash-lite", viewModel.state.value.pickerDefault)
        viewModel.onIntent(NoteIntent.PickModel("gemini-3.5-flash-lite"))

        assertEquals(
            listOf(ProcessingJob.SUMMARY to "gemini-3.5-flash", ProcessingJob.FULL to "gemini-3.5-flash-lite"),
            scheduler.requests,
        )
        assertNull(viewModel.state.value.picker)
    }

    @Test
    fun `change model on a quota wait retries the waiting job`() = runTest(dispatcher) {
        val viewModel = newViewModel(
            testNote(
                status = ProcessingStatus.PENDING,
                job = ProcessingJob.SUMMARY,
                waitingReason = WaitingReason.RATE_LIMITED,
                waitingModel = "gemini-3.8-flash",
            ),
        )

        viewModel.onIntent(NoteIntent.OpenPicker(PickerFor.RetryWithModel))
        viewModel.onIntent(NoteIntent.PickModel("gemini-3.5-flash"))

        assertEquals(listOf(ProcessingJob.SUMMARY to "gemini-3.5-flash"), scheduler.requests)
    }

    @Test
    fun `try again repeats the full request, or the summary when the audio is gone`() = runTest(dispatcher) {
        val file = folder.newFile("a.m4a")
        val viewModel = newViewModel(testNote(status = ProcessingStatus.FAILED, audioPath = file.path))
        viewModel.onIntent(NoteIntent.TryAgain)

        repository.note.value = testNote(status = ProcessingStatus.FAILED, audioPath = folder.root.resolve("gone.m4a").path)
        assertEquals(AudioState.Missing, viewModel.state.value.audioState)
        viewModel.onIntent(NoteIntent.TryAgain)

        assertEquals(listOf(ProcessingJob.FULL to null, ProcessingJob.SUMMARY to null), scheduler.requests)
    }

    @Test
    fun `seeking plays the note if needed and moves to the share of its length`() = runTest(dispatcher) {
        val file = folder.newFile("a.m4a")
        val viewModel = newViewModel(testNote(audioPath = file.path))

        viewModel.onIntent(NoteIntent.Seek(0.25f))

        assertEquals(listOf(file), player.playedFiles)
        assertEquals(listOf(25_000L), player.seeks)
    }

    @Test
    fun `playing a note whose file is gone reports that it could not play`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote(audioPath = folder.root.resolve("gone.m4a").path))

        viewModel.onIntent(NoteIntent.TogglePlay)

        assertEquals(NoteEffect.ShowPlayFailed, viewModel.effects.first())
    }

    @Test
    fun `rename trims the title and a blank title is not saved`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote())

        viewModel.onIntent(NoteIntent.Rename("   "))
        viewModel.onIntent(NoteIntent.Rename("  Standup  "))

        assertEquals(listOf("Standup"), repository.renamed)
        assertEquals("Standup", viewModel.state.value.note?.title)
    }

    @Test
    fun `delete cancels the work, removes the note and leaves the screen`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote())

        viewModel.onIntent(NoteIntent.OpenDialog(NoteDialog.Delete))
        viewModel.onIntent(NoteIntent.Delete)

        assertEquals(listOf("a"), scheduler.cancelled)
        assertNull(repository.note.value)
        assertEquals(NoteEffect.NavigateBack, viewModel.effects.first())
    }

    @Test
    fun `copy sends the whole transcript, and nothing when there is none`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote(transcript = ""))
        viewModel.onIntent(NoteIntent.CopyTranscript)
        repository.note.value = testNote(transcript = "Hello there")
        viewModel.onIntent(NoteIntent.CopyTranscript)

        assertEquals(NoteEffect.CopyToClipboard("Hello there"), viewModel.effects.first())
    }

    @Test
    fun `share is offered only while the audio exists`() = runTest(dispatcher) {
        val file = folder.newFile("a.m4a")
        val viewModel = newViewModel(testNote(audioPath = folder.root.resolve("gone.m4a").path))
        viewModel.onIntent(NoteIntent.ShareAudio)
        repository.note.value = testNote(audioPath = file.path)
        viewModel.onIntent(NoteIntent.ShareAudio)

        assertEquals(NoteEffect.ShareAudio(file.path, "Sprint planning sync"), viewModel.effects.first())
        assertTrue(scheduler.requests.isEmpty())
    }

    @Test
    fun `generate requests the note's action items`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote())

        viewModel.onIntent(NoteIntent.GenerateActionItems)

        assertEquals(listOf("a"), scheduler.actionItemRequests)
    }

    @Test
    fun `no action items are requested without a transcript`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote(transcript = " "))

        viewModel.onIntent(NoteIntent.GenerateActionItems)

        assertEquals(emptyList<String>(), scheduler.actionItemRequests)
    }

    @Test
    fun `replacing asks first and requests only after confirming`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote().copy(actionItemStatus = ActionItemStatus.READY))

        viewModel.onIntent(NoteIntent.OpenDialog(NoteDialog.ReplaceActionItems))
        assertEquals(NoteDialog.ReplaceActionItems, viewModel.state.value.dialog)
        assertEquals(emptyList<String>(), scheduler.actionItemRequests)
        viewModel.onIntent(NoteIntent.ConfirmReplaceActionItems)

        assertNull(viewModel.state.value.dialog)
        assertEquals(listOf("a"), scheduler.actionItemRequests)
    }

    @Test
    fun `items and the section follow the stored status and the connection`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote().copy(actionItemStatus = ActionItemStatus.PENDING))
        assertEquals(ActionItemsSection.InProgress, viewModel.state.value.actionItemsSection)
        network.isOnline.value = false
        assertEquals(ActionItemsSection.WaitingForNetwork, viewModel.state.value.actionItemsSection)

        actionItems.items.value = listOf(testActionItem("x"), testActionItem("y"))

        assertEquals(listOf("x", "y"), viewModel.state.value.actionItems.map { it.actionItemId })
    }

    @Test
    fun `ticking an item stores it`() = runTest(dispatcher) {
        val viewModel = newViewModel(testNote())

        viewModel.onIntent(NoteIntent.ToggleActionItem("x", done = true))

        assertEquals(listOf("x" to true), actionItems.ticks)
    }
}
