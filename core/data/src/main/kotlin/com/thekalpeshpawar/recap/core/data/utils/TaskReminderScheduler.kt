package com.thekalpeshpawar.recap.core.data.utils

/** Starts and stops the daily reminder for tasks due today. */
interface TaskReminderScheduler {

    /** Queues the daily reminder; a reminder already queued is kept as it is. */
    fun schedule()

    /** Removes the queued daily reminder. */
    fun cancel()
}
