package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.thekalpeshpawar.recap.core.data.utils.TaskReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.toJavaInstant

/** Name of the unique periodic work that posts the task reminder. */
const val TASK_REMINDER_WORK = "task-reminder"

/** [TaskReminderScheduler] on WorkManager: unique periodic work every 24 hours, first at the next reminder time. */
class WorkManagerTaskReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
    private val zone: ZoneId,
) : TaskReminderScheduler {

    override fun schedule() {
        val now = ZonedDateTime.ofInstant(clock.now().toJavaInstant(), zone)
        val request = PeriodicWorkRequestBuilder<TaskReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayUntilNextReminder(now))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(TASK_REMINDER_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(TASK_REMINDER_WORK)
    }
}
