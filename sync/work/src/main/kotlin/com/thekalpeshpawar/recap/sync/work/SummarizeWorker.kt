package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SummarizeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processor: RecordingProcessor,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_RECORDING_ID) ?: return Result.failure()

        val model = inputData.getString(KEY_REQUEST_MODEL)

        try {
            processor.summarize(id, requestModel = model)
            return Result.success()
        } catch (e: Exception) {
            return Result.failure()
        }
    }
}
