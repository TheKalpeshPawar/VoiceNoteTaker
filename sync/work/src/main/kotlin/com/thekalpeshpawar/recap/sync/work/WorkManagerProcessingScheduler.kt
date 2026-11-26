package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.toJavaDuration

class WorkManagerProcessingScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: VoiceNoteRepository
) : ProcessingScheduler {

    private val workManager
        get() = WorkManager.getInstance(context)

    companion object {
        const val KEY_RECORDING_ID = "recordingId"
        const val KEY_REQUEST_MODEL = "requestModel"
    }

    override suspend fun request(
        id: String,
        job: ProcessingJob,
        requestModel: String?
    ) {
        repository.requestProcessing(id, job)
        workManager.enqueueUniqueWork(
            uniqueWorkName = processId(id),
            existingWorkPolicy = ExistingWorkPolicy.REPLACE,
            request = workRequestBuilder(id, job, requestModel).build(),
        )
    }

    override fun scheduleRetry(
        id: String,
        job: ProcessingJob,
        requestModel: String?,
        delay: Duration
    ) {
        val workRequest = workRequestBuilder(id, job, requestModel)
            .setInitialDelay(delay.toJavaDuration())
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName = processId(id),
            existingWorkPolicy = ExistingWorkPolicy.APPEND_OR_REPLACE,
            request = workRequest
        )
    }

    override fun cancel(id: String) {
        workManager.cancelUniqueWork(
            uniqueWorkName = processId(id)
        )
    }

    private val processId: (String) -> String = { id -> "process-$id" }

    private fun workRequestBuilder(
        id: String,
        processingJob: ProcessingJob,
        requestModel: String?
    ): OneTimeWorkRequest.Builder {

        val worker = when(processingJob) {
            ProcessingJob.FULL -> {
                OneTimeWorkRequestBuilder<ProcessRecordingWorker>()
            }
            ProcessingJob.SUMMARY -> {
                OneTimeWorkRequestBuilder<SummarizeWorker>()
            }
        }

        worker.setConstraints(
            constraints = Constraints(requiredNetworkType = NetworkType.CONNECTED)
        ).setInputData(
            workDataOf(KEY_RECORDING_ID to id, KEY_REQUEST_MODEL to requestModel)
        )

        return worker
    }
}
