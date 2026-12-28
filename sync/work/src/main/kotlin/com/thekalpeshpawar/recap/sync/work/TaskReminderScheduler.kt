package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.toJavaInstant

/** Name of the unique periodic work that posts the task reminder. */
const val TASK_REMINDER_WORK = "task-reminder"

/** Queues the daily task reminder once; later calls keep the queued work. */
class TaskReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
    private val zone: ZoneId,
) {

    /** Queues [TaskReminderWorker] every 24 hours, first at the next reminder time. */
    fun schedule() {
        val now = ZonedDateTime.ofInstant(clock.now().toJavaInstant(), zone)
        val request = PeriodicWorkRequestBuilder<TaskReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayUntilNextReminder(now))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(TASK_REMINDER_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
