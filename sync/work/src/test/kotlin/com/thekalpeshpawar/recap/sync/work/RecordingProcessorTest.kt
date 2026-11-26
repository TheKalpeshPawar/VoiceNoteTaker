package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.WaitingReason
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.di.NetworkModule
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RecordingProcessorTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val now = Instant.parse("2026-11-26T10:00:00Z")

    private val apiKeys = FakeApiKeyRepository()
    private val settings = FakeSettingsRepository()
    private val network = FakeProcessingNetwork()
    private val scheduler = FakeProcessingScheduler()
    private val notifier = FakeProcessingNotifier()

    private fun audioPath(): String = folder.newFile("note.m4a").apply { writeBytes(ByteArray(16)) }.path

    private fun processor(repository: FakeProcessingRepository) = RecordingProcessor(
        voiceNoteRepository = repository,
        apiKeyRepository = apiKeys,
        settingsRepository = settings,
        geminiNetworkDataSource = network,
        processingScheduler = scheduler,
        processingNotifier = notifier,
        json = NetworkModule.provideJson(),
        clock = FixedClock(now),
    )

    private fun notRetryable(code: Int?) = NetworkError.NotRetryable(httpCode = code, reason = null, message = "HTTP $code")

    @Test
    fun `success saves the result and deletes and clears the upload`() = runTest {
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        val note = repository.row()
        assertEquals(ProcessingStatus.READY, note.processingStatus)
        assertEquals("Spoken words", note.transcript)
        assertEquals("Sprint review", note.title)
        assertEquals("A short summary.", note.summary)
        assertEquals(listOf("files/upload-1"), network.deleted)
        assertNull(note.remoteFileUri)
        assertNull(note.remoteFileExpiresAt)
    }

    @Test
    fun `a missing row does nothing`() = runTest {
        processor(FakeProcessingRepository()).process("gone", requestModel = null)

        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `no key waits with NO_API_KEY and sends nothing`() = runTest {
        apiKeys.key = null
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(WaitingReason.NO_API_KEY, repository.row().waitingReason)
        assertTrue(network.uploads.isEmpty())
        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `the request model wins, then the recording's model, then the default`() = runTest {
        val path = audioPath()

        processor(FakeProcessingRepository(testNote(audioPath = path, processingModel = "recording-model")))
            .process("note-1", requestModel = "request-model")
        processor(FakeProcessingRepository(testNote(audioPath = path, processingModel = "recording-model")))
            .process("note-1", requestModel = null)
        processor(FakeProcessingRepository(testNote(audioPath = path)))
            .process("note-1", requestModel = null)

        assertEquals(listOf("request-model", "recording-model", "default-model"), network.requests.map { it.model })
    }

    @Test
    fun `missing audio fails with AUDIO_MISSING and uploads nothing`() = runTest {
        val repository = FakeProcessingRepository(testNote(audioPath = folder.root.path + "/missing.m4a"))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
        assertEquals(FailureReasons.AUDIO_MISSING, repository.row().failureReason)
        assertTrue(network.uploads.isEmpty())
    }

    @Test
    fun `an empty transcript is saved with no summary`() = runTest {
        network.answer = """{"transcript": "", "title": "", "summary": ""}"""
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(ProcessingStatus.READY, repository.row().processingStatus)
        assertEquals("", repository.row().transcript)
        assertNull(repository.row().summary)
    }

    @Test
    fun `a renamed title is kept`() = runTest {
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), title = "My title", titleEditedByUser = true)
        )

        processor(repository).process("note-1", requestModel = null)

        assertEquals("My title", repository.row().title)
    }

    @Test
    fun `a rate limit waits with the model and retries after retryDelay without counting`() = runTest {
        network.interactionErrors += NetworkError.RateLimited(model = "default-model", retryDelay = 37.seconds)
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(WaitingReason.RATE_LIMITED, repository.row().waitingReason)
        assertEquals("default-model", repository.row().waitingModel)
        assertEquals(0, repository.row().transientFailures)
        assertEquals(listOf(37.seconds), scheduler.retries.map { it.delay })
    }

    @Test
    fun `a rate limit without retryDelay retries after an hour`() = runTest {
        network.interactionErrors += NetworkError.RateLimited(model = "default-model", retryDelay = null)

        processor(FakeProcessingRepository(testNote(audioPath = audioPath()))).process("note-1", requestModel = null)

        assertEquals(listOf(1.hours), scheduler.retries.map { it.delay })
    }

    @Test
    fun `a transient error counts and retries with the strategy's delay and the request model`() = runTest {
        network.interactionErrors += NetworkError.Retryable(httpCode = null, message = "No connection", cause = IOException())
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath(), transientFailures = 1))

        processor(repository).process("note-1", requestModel = "request-model")

        assertEquals(2, repository.row().transientFailures)
        val retry = scheduler.retries.single()
        assertEquals(1.minutes, retry.delay)
        assertEquals(ProcessingJob.FULL, retry.job)
        assertEquals("request-model", retry.requestModel)
    }

    @Test
    fun `the fifth transient failure fails the note`() = runTest {
        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "Unavailable")
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath(), transientFailures = 4))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
        assertTrue(scheduler.retries.isEmpty())
    }

    @Test
    fun `OFF fails at the first transient error`() = runTest {
        settings.setRetryStrategy(RetryStrategy.OFF)
        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "Unavailable")
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
        assertTrue(scheduler.retries.isEmpty())
    }

    @Test
    fun `a 400 fails with the reason and keeps the old text`() = runTest {
        network.interactionErrors += NetworkError.NotRetryable(httpCode = 400, reason = "INVALID_ARGUMENT", message = "Bad")
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), transcript = "Old transcript", summary = "Old summary")
        )

        processor(repository).process("note-1", requestModel = null)

        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
        assertEquals("INVALID_ARGUMENT", repository.row().failureReason)
        assertEquals("Old transcript", repository.row().transcript)
        assertEquals("Old summary", repository.row().summary)
        assertTrue(scheduler.retries.isEmpty())
    }

    @Test
    fun `an unexpired upload is reused`() = runTest {
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), remoteFileUri = "files/stored", remoteFileExpiresAt = now + 10.hours)
        )

        processor(repository).process("note-1", requestModel = null)

        assertTrue(network.uploads.isEmpty())
        assertTrue("files/stored" in network.requests.single().input.map { it.uri })
    }

    @Test
    fun `an upload close to expiry is uploaded again`() = runTest {
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), remoteFileUri = "files/stored", remoteFileExpiresAt = now + 30.minutes)
        )

        processor(repository).process("note-1", requestModel = null)

        assertEquals(1, network.uploads.size)
        assertTrue("files/upload-1" in network.requests.single().input.map { it.uri })
    }

    @Test
    fun `a reused upload that is gone is uploaded again once without counting`() = runTest {
        network.interactionErrors += notRetryable(403)
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), remoteFileUri = "files/stored", remoteFileExpiresAt = now + 10.hours)
        )

        processor(repository).process("note-1", requestModel = null)

        assertEquals(1, network.uploads.size)
        assertEquals(2, network.requests.size)
        assertEquals(ProcessingStatus.READY, repository.row().processingStatus)
        assertEquals(0, repository.row().transientFailures)
    }

    @Test
    fun `a 403 on a fresh upload fails without another upload`() = runTest {
        network.interactionErrors += notRetryable(403)
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(1, network.uploads.size)
        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
    }

    @Test
    fun `a 404 on a reused upload fails without another upload`() = runTest {
        network.interactionErrors += notRetryable(404)
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), remoteFileUri = "files/stored", remoteFileExpiresAt = now + 10.hours)
        )

        processor(repository).process("note-1", requestModel = null)

        assertTrue(network.uploads.isEmpty())
        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
    }

    @Test
    fun `a second 403 after uploading again fails instead of looping`() = runTest {
        network.interactionErrors += notRetryable(403)
        network.interactionErrors += notRetryable(403)
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), remoteFileUri = "files/stored", remoteFileExpiresAt = now + 10.hours)
        )

        processor(repository).process("note-1", requestModel = null)

        assertEquals(2, network.requests.size)
        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
    }

    @Test
    fun `a failed delete of the upload leaves the note READY`() = runTest {
        network.deleteError = IOException("offline")
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(ProcessingStatus.READY, repository.row().processingStatus)
        assertNull(repository.row().remoteFileUri)
    }

    private val summaryAnswer = """{"title": "New title", "summary": "New summary."}"""

    @Test
    fun `summarize uses the default summary model and sends only the transcript`() = runTest {
        network.answer = summaryAnswer
        val repository = FakeProcessingRepository(
            testNote(audioPath = null, processingModel = "recording-model", transcript = "Spoken words")
        )

        processor(repository).summarize("note-1", requestModel = null)

        val request = network.requests.single()
        assertEquals("summary-model", request.model)
        assertTrue(network.uploads.isEmpty())
        assertTrue(request.input.all { it.type == "text" })
        assertTrue(request.input.single().text!!.endsWith("Spoken words"))
    }

    @Test
    fun `summarize uses the request model when one is given`() = runTest {
        network.answer = summaryAnswer
        val repository = FakeProcessingRepository(testNote(audioPath = null, transcript = "Spoken words"))

        processor(repository).summarize("note-1", requestModel = "request-model")

        assertEquals("request-model", network.requests.single().model)
    }

    @Test
    fun `summarize saves the summary, keeps a renamed title and the transcript`() = runTest {
        network.answer = summaryAnswer
        val repository = FakeProcessingRepository(
            testNote(audioPath = null, title = "My title", titleEditedByUser = true, transcript = "Spoken words")
        )

        processor(repository).summarize("note-1", requestModel = null)

        val note = repository.row()
        assertEquals(ProcessingStatus.READY, note.processingStatus)
        assertEquals("New summary.", note.summary)
        assertEquals("My title", note.title)
        assertEquals("Spoken words", note.transcript)
    }

    @Test
    fun `summarize without a transcript fails and sends nothing`() = runTest {
        val repository = FakeProcessingRepository(testNote(audioPath = null, transcript = ""))

        processor(repository).summarize("note-1", requestModel = null)

        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
        assertEquals(FailureReasons.TRANSCRIPT_MISSING, repository.row().failureReason)
        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `summarize without a key waits with NO_API_KEY`() = runTest {
        apiKeys.key = null
        val repository = FakeProcessingRepository(testNote(audioPath = null, transcript = "Spoken words"))

        processor(repository).summarize("note-1", requestModel = null)

        assertEquals(WaitingReason.NO_API_KEY, repository.row().waitingReason)
        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `a rate-limited summary retries as a summary job`() = runTest {
        network.interactionErrors += NetworkError.RateLimited(model = "summary-model", retryDelay = 37.seconds)
        val repository = FakeProcessingRepository(testNote(audioPath = null, transcript = "Spoken words"))

        processor(repository).summarize("note-1", requestModel = "request-model")

        val retry = scheduler.retries.single()
        assertEquals(ProcessingJob.SUMMARY, retry.job)
        assertEquals("request-model", retry.requestModel)
        assertEquals(37.seconds, retry.delay)
    }

    @Test
    fun `a transient summary failure retries as a summary job`() = runTest {
        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "Unavailable")
        val repository = FakeProcessingRepository(testNote(audioPath = null, transcript = "Spoken words"))

        processor(repository).summarize("note-1", requestModel = null)

        assertEquals(ProcessingJob.SUMMARY, scheduler.retries.single().job)
    }

    @Test
    fun `a failed summary keeps the old summary`() = runTest {
        network.interactionErrors += NetworkError.NotRetryable(httpCode = 400, reason = "INVALID_ARGUMENT", message = "Bad")
        val repository = FakeProcessingRepository(
            testNote(audioPath = null, transcript = "Spoken words", summary = "Old summary")
        )

        processor(repository).summarize("note-1", requestModel = null)

        assertEquals(ProcessingStatus.FAILED, repository.row().processingStatus)
        assertEquals("Old summary", repository.row().summary)
    }

    @Test
    fun `success posts notes ready once with the saved title`() = runTest {
        val repository = FakeProcessingRepository(
            testNote(audioPath = audioPath(), title = "My title", titleEditedByUser = true)
        )

        processor(repository).process("note-1", requestModel = null)

        assertEquals(listOf("note-1" to "My title"), notifier.ready)
        assertTrue(notifier.failed.isEmpty())
    }

    @Test
    fun `a regenerated summary posts nothing`() = runTest {
        network.answer = summaryAnswer
        val repository = FakeProcessingRepository(testNote(audioPath = null, transcript = "Spoken words"))

        processor(repository).summarize("note-1", requestModel = null)

        assertTrue(notifier.ready.isEmpty())
        assertTrue(notifier.failed.isEmpty())
    }

    @Test
    fun `a permanent failure posts processing failed`() = runTest {
        network.interactionErrors += NetworkError.NotRetryable(httpCode = 400, reason = "INVALID_ARGUMENT", message = "Bad")
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(listOf("note-1" to "Recording_2026-11-26_09:00:00"), notifier.failed)
        assertTrue(notifier.ready.isEmpty())
    }

    @Test
    fun `the fifth transient failure posts processing failed`() = runTest {
        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "Unavailable")
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath(), transientFailures = 4))

        processor(repository).process("note-1", requestModel = null)

        assertEquals(1, notifier.failed.size)
    }

    @Test
    fun `a retry, a rate limit, a missing key and missing audio post nothing`() = runTest {
        val path = audioPath()

        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "Unavailable")
        processor(FakeProcessingRepository(testNote(audioPath = path))).process("note-1", requestModel = null)

        network.interactionErrors += NetworkError.RateLimited(model = "default-model", retryDelay = null)
        processor(FakeProcessingRepository(testNote(audioPath = path))).process("note-1", requestModel = null)

        processor(FakeProcessingRepository(testNote(audioPath = folder.root.path + "/missing.m4a")))
            .process("note-1", requestModel = null)

        apiKeys.key = null
        processor(FakeProcessingRepository(testNote(audioPath = path))).process("note-1", requestModel = null)

        assertTrue(notifier.ready.isEmpty())
        assertTrue(notifier.failed.isEmpty())
    }

    @Test
    fun `a recording without speech keeps its placeholder title`() = runTest {
        network.answer = """{"transcript": "", "title": "", "summary": ""}"""
        val repository = FakeProcessingRepository(testNote(audioPath = audioPath()))

        processor(repository).process("note-1", requestModel = null)

        assertEquals("Recording_2026-11-26_09:00:00", repository.row().title)
        assertEquals(listOf("note-1" to "Recording_2026-11-26_09:00:00"), notifier.ready)
    }

    @Test
    fun `a summary without a title keeps the current title`() = runTest {
        network.answer = """{"title": "", "summary": "New summary."}"""
        val repository = FakeProcessingRepository(testNote(audioPath = null, title = "Sprint review", transcript = "Spoken words"))

        processor(repository).summarize("note-1", requestModel = null)

        assertEquals("Sprint review", repository.row().title)
        assertEquals("New summary.", repository.row().summary)
    }
}
