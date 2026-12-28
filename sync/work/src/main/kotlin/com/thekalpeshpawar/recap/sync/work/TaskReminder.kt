package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.notifications.TaskReminderNotifier
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.toJavaInstant

/** Time of day of the daily task reminder. */
val REMINDER_TIME: LocalTime = LocalTime.of(9, 0)

/** Time from [now] until the next [at] on the clock: later today, or tomorrow when [at] has passed or is now. */
fun delayUntilNextReminder(now: ZonedDateTime, at: LocalTime = REMINDER_TIME): Duration {
    val today = now.with(at).withSecond(0).withNano(0)
    val next = if (today.isAfter(now)) today else today.plusDays(1)
    return Duration.between(now, next)
}

/** Posts the daily reminder when it is switched on and undone tasks are due today. */
class TaskReminder @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val actionItemRepository: ActionItemRepository,
    private val notifier: TaskReminderNotifier,
    private val clock: Clock,
    private val zone: ZoneId,
) {

    /** Checks today's tasks and posts the reminder if there are any. */
    suspend fun run() {
        if (!settingsRepository.settings.first().taskRemindersEnabled) return
        val today = clock.now().toJavaInstant().atZone(zone).toLocalDate()
        val due = actionItemRepository.tasksDueOn(today)
        if (due.count > 0) notifier.tasksDue(due.count, due.firstTask)
    }
}
