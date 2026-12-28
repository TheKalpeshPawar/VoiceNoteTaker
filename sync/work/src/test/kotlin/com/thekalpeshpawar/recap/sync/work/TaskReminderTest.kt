package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.model.TasksDue
import com.thekalpeshpawar.recap.core.notifications.TaskReminderNotifier
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class TaskReminderTest {

    private class Notifier : TaskReminderNotifier {
        val posted = mutableListOf<Pair<Int, String?>>()
        override fun tasksDue(count: Int, firstTask: String?) {
            posted += count to firstTask
        }
    }

    private val settings = FakeSettingsRepository()
    private val actionItems = FakeActionItemRepository()
    private val notifier = Notifier()
    private val kolkata = ZoneId.of("Asia/Kolkata")

    private fun reminder() = TaskReminder(
        settingsRepository = settings,
        actionItemRepository = actionItems,
        notifier = notifier,
        clock = FixedClock(Instant.parse("2026-10-15T20:00:00Z")),
        zone = kolkata,
    )

    @Test
    fun `tasks due today are posted with the first task, for the phone's date`() = runTest {
        actionItems.due = TasksDue(2, "Book the demo room")

        reminder().run()

        assertEquals(listOf(LocalDate.parse("2026-10-16")), actionItems.dueQueries)
        assertEquals(listOf<Pair<Int, String?>>(2 to "Book the demo room"), notifier.posted)
    }

    @Test
    fun `nothing due posts nothing`() = runTest {
        reminder().run()

        assertTrue(notifier.posted.isEmpty())
    }

    @Test
    fun `switched off posts nothing`() = runTest {
        actionItems.due = TasksDue(1, "Book the demo room")
        settings.current = settings.current.copy(taskRemindersEnabled = false)

        reminder().run()

        assertTrue(notifier.posted.isEmpty())
    }

    @Test
    fun `before nine the reminder is later today`() {
        val now = ZonedDateTime.of(2026, 10, 16, 7, 30, 0, 0, kolkata)

        assertEquals(Duration.ofMinutes(90), delayUntilNextReminder(now))
    }

    @Test
    fun `after nine the reminder is tomorrow`() {
        val now = ZonedDateTime.of(2026, 10, 16, 9, 1, 30, 0, kolkata)

        assertEquals(Duration.ofHours(24).minusSeconds(90), delayUntilNextReminder(now))
    }

    @Test
    fun `exactly nine waits a full day`() {
        val now = ZonedDateTime.of(2026, 10, 16, 9, 0, 0, 0, kolkata)

        assertEquals(Duration.ofHours(24), delayUntilNextReminder(now))
    }
}
