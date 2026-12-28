package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Runs [TaskReminder] once a day. */
@HiltWorker
class TaskReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val taskReminder: TaskReminder,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        taskReminder.run()
        return Result.success()
    }
}
