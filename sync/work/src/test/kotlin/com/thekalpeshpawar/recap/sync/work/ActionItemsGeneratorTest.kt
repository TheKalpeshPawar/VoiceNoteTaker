package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.di.NetworkModule
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ActionItemsGeneratorTest {

    private val apiKeys = FakeApiKeyRepository()
    private val settings = FakeSettingsRepository()
    private val network = FakeProcessingNetwork()
    private val scheduler = FakeProcessingScheduler()
    private val actionItems = FakeActionItemRepository()
    private val json = NetworkModule.provideJson()

    private fun generator(
        transcript: String? = "Book the demo room by Friday.",
        createdAt: Instant = Instant.parse("2026-11-26T09:00:00Z"),
        zone: ZoneId = ZoneId.of("Asia/Kolkata"),
    ) = ActionItemsGenerator(
        voiceNoteRepository = FakeProcessingRepository(
            testNote(audioPath = null, transcript = transcript).copy(createdAt = createdAt)
        ),
        actionItemRepository = actionItems,
        apiKeyRepository = apiKeys,
        settingsRepository = settings,
        geminiNetworkDataSource = network,
        processingScheduler = scheduler,
        json = json,
        zone = zone,
    )

    private fun sentText(): String = json.encodeToString(network.requests.single())

    @Test
    fun `items replace the note's items with parsed owners and due dates`() = runTest {
        network.answer = """{"actionItems": [
            {"task": "Book the demo room", "owner": "Me", "dueDate": "2026-11-27"},
            {"task": " Send the slides ", "owner": "Priya", "dueDate": null},
            {"task": "Call the vendor", "owner": "", "dueDate": "next week"},
            {"task": "   ", "owner": "Me", "dueDate": null}
        ]}"""

        generator().generate("note-1")

        assertEquals(
            listOf(
                NewActionItem("Book the demo room", "Me", LocalDate.parse("2026-11-27")),
                NewActionItem("Send the slides", "Priya", null),
                NewActionItem("Call the vendor", null, null),
            ),
            actionItems.items,
        )
        assertEquals(ActionItemStatus.READY, actionItems.status)
    }

    @Test
    fun `request uses the summary model and the recording date in the phone's zone`() = runTest {
        network.answer = """{"actionItems": []}"""

        generator(createdAt = Instant.parse("2026-11-26T20:00:00Z")).generate("note-1")

        val sent = sentText()
        assertTrue("\"model\":\"summary-model\"" in sent, sent)
        assertTrue("Recorded on: 2026-11-27" in sent, sent)
        assertTrue("Book the demo room by Friday." in sent, sent)
    }

    @Test
    fun `no tasks leaves an empty list and no invented items`() = runTest {
        network.answer = """{"actionItems": []}"""

        generator().generate("note-1")

        assertEquals(emptyList(), actionItems.items)
        assertEquals(ActionItemStatus.READY, actionItems.status)
    }

    @Test
    fun `a note without a transcript fails without a request`() = runTest {
        generator(transcript = " ").generate("note-1")

        assertEquals(ActionItemStatus.FAILED, actionItems.status)
        assertEquals(FailureReasons.TRANSCRIPT_MISSING, actionItems.failureReason)
        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `no key fails without a request`() = runTest {
        apiKeys.key = null

        generator().generate("note-1")

        assertEquals(FailureReasons.NO_API_KEY, actionItems.failureReason)
        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `a missing note changes nothing`() = runTest {
        generator().generate("other-note")

        assertEquals(ActionItemStatus.PENDING, actionItems.status)
        assertTrue(network.requests.isEmpty())
    }

    @Test
    fun `a rate limit waits for Gemini's delay without counting a failure`() = runTest {
        network.interactionErrors += NetworkError.RateLimited(model = "summary-model", retryDelay = 37.seconds)

        generator().generate("note-1")

        assertEquals(ActionItemStatus.PENDING, actionItems.status)
        assertEquals(0, actionItems.transientFailures)
        assertEquals(listOf("note-1" to 37.seconds), scheduler.actionItemRetries)
    }

    @Test
    fun `a transient failure is counted and retried with the user's strategy`() = runTest {
        settings.current = settings.current.copy(retryStrategy = RetryStrategy.FIXED)
        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "busy")

        generator().generate("note-1")

        assertEquals(1, actionItems.transientFailures)
        assertEquals(ActionItemStatus.PENDING, actionItems.status)
        assertEquals(listOf("note-1" to 1.minutes), scheduler.actionItemRetries)
    }

    @Test
    fun `the fifth transient failure fails the action items`() = runTest {
        actionItems.transientFailures = 4
        network.interactionErrors += NetworkError.Retryable(httpCode = 503, message = "busy")

        generator().generate("note-1")

        assertEquals(ActionItemStatus.FAILED, actionItems.status)
        assertEquals("busy", actionItems.failureReason)
        assertTrue(scheduler.actionItemRetries.isEmpty())
    }

    @Test
    fun `a rejected request fails with its reason`() = runTest {
        network.interactionErrors += NetworkError.NotRetryable(httpCode = 400, reason = "INVALID_ARGUMENT", message = "bad")

        generator().generate("note-1")

        assertEquals(ActionItemStatus.FAILED, actionItems.status)
        assertEquals("INVALID_ARGUMENT", actionItems.failureReason)
        assertNull(actionItems.items)
    }
}
