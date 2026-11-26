package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ProcessRecordingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processor: RecordingProcessor,
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_RECORDING_ID = "recordingId"
        const val KEY_REQUEST_MODEL = "requestModel"
    }

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_RECORDING_ID) ?: return Result.failure()

        val model = inputData.getString(KEY_REQUEST_MODEL)

        try {
            processor.process(id, model)
            return Result.success()
        } catch (e: Exception) {
            return Result.failure()
        }
    }
}
