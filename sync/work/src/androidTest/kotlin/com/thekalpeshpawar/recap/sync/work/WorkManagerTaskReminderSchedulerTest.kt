package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class WorkManagerTaskReminderSchedulerTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val now = Instant.parse("2026-12-29T07:30:00+05:30")

    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerTaskReminderScheduler

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(context)
        val clock = object : Clock {
            override fun now() = now
        }
        scheduler = WorkManagerTaskReminderScheduler(context, clock, zone)
    }

    private fun workInfos(): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(TASK_REMINDER_WORK).get()

    @Test
    fun scheduleQueuesDailyWorkStartingAtTheNextNineOClock() {
        scheduler.schedule()

        val work = workInfos().single()
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(TimeUnit.HOURS.toMillis(24), work.periodicityInfo?.repeatIntervalMillis)
        assertEquals(TimeUnit.MINUTES.toMillis(90), work.initialDelayMillis)
    }

    @Test
    fun schedulingAgainKeepsTheQueuedReminder() {
        scheduler.schedule()
        val first = workInfos().single().id

        scheduler.schedule()

        assertEquals(first, workInfos().single().id)
    }

    @Test
    fun cancelRemovesTheReminder() {
        scheduler.schedule()

        scheduler.cancel()

        assertTrue(workInfos().all { it.state == WorkInfo.State.CANCELLED })
    }
}
