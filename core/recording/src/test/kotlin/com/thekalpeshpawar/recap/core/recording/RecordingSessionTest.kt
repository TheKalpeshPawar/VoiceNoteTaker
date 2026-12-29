package com.thekalpeshpawar.recap.core.recording

import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


class RecordingSessionTest {

    @get:Rule val tempFolder = TemporaryFolder()

    private val recorder = FakeAudioRecorder()
    private val repository = FakeVoiceNoteRepository()
    private val apiKeys = FakeApiKeyRepository()
    private val scheduler = FakeProcessingScheduler()
    private val testOutcomes = mutableListOf<RecordingOutcome>()


    @Test
    fun `start creates a recording row and starts the recorder`() = runTest {

        // GIVEN
        val recordingSession = newSession()

        // WHEN
        recordingSession.start(processingModel = "test-model")

        val entry = repository.rows.entries.single()

        val recordingId = entry.key
        val row = entry.value

        // THEN
        assertEquals(ProcessingStatus.RECORDING, row.status)
        assertEquals("test-model", row.processingModel)
        assertEquals(
            expected = File(tempFolder.root, "recordings/$recordingId.m4a").path,
            actual = row.audioPath
        )
        assertEquals(
            listOf(File(row.audioPath)),
            recorder.startedFiles
        )
        assertEquals(
            RecorderState.Recording(recordingId, Duration.ZERO, 0),
            recordingSession.state.value
        )
    }


    @Test
    fun `a second start does nothing`() = runTest {

        // GIVEN
        val recordingSession = newSession()

        // WHEN
        recordingSession.start("test-model")
        recordingSession.start("test-model2")

        val entries = repository.rows.entries

        // THEN

        assertEquals(1, entries.size)
    }

    @Test
    fun `paused time isn't counted in recording time`() = runTest {

        // GIVEN
        val recordingSession = newSession()

        // WHEN
        recordingSession.start("test-model")
        advanceTimeBy(3.seconds)
        recordingSession.pauseResume()
        advanceTimeBy(2.seconds)
        recordingSession.pauseResume()
        advanceTimeBy(2.seconds)
        recordingSession.stop()

        val (id, row) = repository.rows.entries.single()

        assertEquals(1, recorder.pauseCount)
        assertEquals(RecordingOutcome.SAVED, testOutcomes.last())
        assertEquals(
            expected = File(tempFolder.root, "recordings/$id.m4a").path,
            actual = row.audioPath
        )
        assertEquals(5.seconds, row.duration)
    }

    @Test
    fun `sampling updates the elapsed time and the level`() = runTest {

        recorder.amplitude = 16_384
        val session = newSession()

        session.start(processingModel = null)

        advanceTimeBy(1.seconds)
        runCurrent()

        val id = repository.rows.keys.single()

        assertEquals(
            RecorderState.Recording(id, 1.seconds, 50),
            session.state.value
        )

    }

    @Test
    fun `no samples are taken while paused`() = runTest {
        recorder.amplitude = 32_767
        val session = newSession()

        session.start(processingModel = null)
        advanceTimeBy(3.seconds)
        recorder.amplitude = 0
        session.pauseResume()
        advanceTimeBy(5.seconds)
        recorder.amplitude = 32_767
        session.pauseResume()
        advanceTimeBy(3.seconds)
        session.stop()

        val row = repository.rows.values.single()
        assertEquals(List(64) { 100 }, row.waveform)
    }

    @Test
    fun `recording stops by itself at ten minutes of recorded time`() = runTest {
        val session = newSession()

        session.start(processingModel = null)
        advanceTimeBy(1.minutes)
        session.pauseResume()
        advanceTimeBy(1.minutes)
        session.pauseResume()
        advanceTimeBy(10.minutes)
        runCurrent()

        val row = repository.rows.values.single()
        assertEquals(listOf(RecordingOutcome.SAVED_AT_LIMIT), testOutcomes)
        assertEquals(ProcessingStatus.PENDING, row.status)
        assertEquals(10.minutes, row.duration)
        assertEquals(RecorderState.Idle, session.state.value)
        assertEquals(1, recorder.stopCount)
        assertEquals(1, recorder.releaseCount)
    }

    @Test
    fun `a recorder that cannot start leaves no row or file`() = runTest {
        recorder.startError = IllegalStateException("microphone in use")
        val session = newSession()

        session.start(processingModel = null)

        assertEquals(RecorderState.Failed(RecorderFailure.MICROPHONE_BUSY), session.state.value)
        assertEquals(listOf(RecordingOutcome.FAILED_TO_START), testOutcomes)
        assertTrue(repository.rows.isEmpty())
        assertTrue(recordingFiles().isEmpty())
        assertEquals(1, recorder.releaseCount)
    }

    @Test
    fun `a file error on start is reported as storage full`() = runTest {
        recorder.startError = IOException("no space left")
        val session = newSession()

        session.start(processingModel = null)

        assertEquals(RecorderState.Failed(RecorderFailure.STORAGE_FULL), session.state.value)
        assertEquals(listOf(RecordingOutcome.FAILED_TO_START), testOutcomes)
    }

    @Test
    fun `no samples are taken after a failed start`() = runTest {
        recorder.startError = IllegalStateException("microphone in use")
        val session = newSession()

        session.start(processingModel = null)
        advanceTimeBy(1.seconds)

        assertEquals(0, recorder.amplitudeReads)
    }

    @Test
    fun `a stop with no audio discards the recording`() = runTest {
        recorder.stopError = RuntimeException("stop failed")
        val session = newSession()

        session.start(processingModel = null)
        session.stop()

        assertEquals(RecorderState.Failed(RecorderFailure.TOO_SHORT), session.state.value)
        assertEquals(listOf(RecordingOutcome.DISCARDED), testOutcomes)
        assertTrue(repository.rows.isEmpty())
        assertTrue(recordingFiles().isEmpty())
        assertEquals(1, recorder.releaseCount)
    }

    @Test
    fun `a failed save marks the recording failed and keeps its audio`() = runTest {
        repository.finishError = IllegalStateException("database unavailable")
        val session = newSession()

        session.start(processingModel = null)
        advanceTimeBy(2.seconds)
        session.stop()

        val row = repository.rows.values.single()
        assertEquals(ProcessingStatus.FAILED, row.status)
        assertEquals(FailureReasons.RECORDING_NOT_SAVED, row.failureReason)
        assertTrue(File(row.audioPath).exists())
        assertEquals(RecorderState.Failed(RecorderFailure.STORAGE_FULL), session.state.value)
        assertEquals(listOf(RecordingOutcome.DISCARDED), testOutcomes)
        assertEquals(1, recorder.releaseCount)
    }

    @Test
    fun `a new recording can start after a failed one`() = runTest {
        repository.finishError = IllegalStateException("database unavailable")
        val session = newSession()
        session.start(processingModel = null)
        session.stop()
        repository.finishError = null

        session.start(processingModel = null)

        assertEquals(2, repository.rows.size)
        assertEquals(1, repository.rows.values.count { it.status == ProcessingStatus.RECORDING })
        assertTrue(session.state.value is RecorderState.Recording)
    }

    /** Files left in the recordings folder. */
    @Test
    fun `a saved recording is queued for processing`() = runTest {
        val session = newSession()

        session.start(processingModel = null)
        advanceTimeBy(2.seconds)
        session.stop()

        val id = repository.rows.keys.single()
        assertEquals(listOf(id to ProcessingJob.FULL), scheduler.requests)
        assertEquals(ProcessingStatus.PENDING, repository.rows.getValue(id).status)
        assertEquals(listOf(RecordingOutcome.SAVED), testOutcomes)
    }

    @Test
    fun `without a key a saved recording waits for one and nothing is queued`() = runTest {
        apiKeys.key = null
        val session = newSession()

        session.start(processingModel = null)
        advanceTimeBy(2.seconds)
        session.stop()

        assertEquals(WaitingReason.NO_API_KEY, repository.rows.values.single().waitingReason)
        assertTrue(scheduler.requests.isEmpty())
        assertEquals(listOf(RecordingOutcome.SAVED), testOutcomes)
    }

    @Test
    fun `a discarded or failed recording is not queued`() = runTest {
        recorder.stopError = RuntimeException("stop failed")
        val tooShort = newSession()
        tooShort.start(processingModel = null)
        tooShort.stop()

        recorder.stopError = null
        repository.finishError = IllegalStateException("database unavailable")
        val notSaved = newSession()
        notSaved.start(processingModel = null)
        advanceTimeBy(2.seconds)
        notSaved.stop()

        assertTrue(scheduler.requests.isEmpty())
    }

    private fun recordingFiles(): List<File> =
        File(tempFolder.root, "recordings").listFiles()?.toList().orEmpty()

    @OptIn(ExperimentalCoroutinesApi::class)
    private var freeBytes = Long.MAX_VALUE

    private fun TestScope.newSession(): RecordingSession {
        val session = RecordingSession(
            audioRecorder = recorder,
            recordingFiles = RecordingFiles(tempFolder.root, usableSpace = { freeBytes }),
            voiceNoteRepository = repository,
            apiKeyRepository = apiKeys,
            processingScheduler = scheduler,
            timeSource = testScheduler.timeSource,
            scope = backgroundScope,
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            session.outcomes.collect {
                testOutcomes += it
            }
        }

        return session
    }

    @Test
    fun `too little free storage fails as storage full before any row, file or recorder is made`() = runTest {
        freeBytes = RecordingSession.MIN_FREE_BYTES - 1
        val session = newSession()

        session.start(null)

        assertEquals(RecorderState.Failed(RecorderFailure.STORAGE_FULL), session.state.value)
        assertEquals(0, recorder.startedFiles.size)
        assertTrue(repository.rows.isEmpty())
        assertTrue(recordingFiles().isEmpty())
    }

    @Test
    fun `exactly the needed free storage is enough to record`() = runTest {
        freeBytes = RecordingSession.MIN_FREE_BYTES
        val session = newSession()

        session.start(null)

        assertEquals(1, recorder.startedFiles.size)
        session.stop()
    }
}
