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

const val KEY_RECORDING_ID = "recordingId"
const val KEY_REQUEST_MODEL = "requestModel"

class WorkManagerProcessingScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val voiceNoteRepository: VoiceNoteRepository
) : ProcessingScheduler {

    private val workManager
        get() = WorkManager.getInstance(context)

    override suspend fun request(
        id: String,
        job: ProcessingJob,
        requestModel: String?
    ) {
        voiceNoteRepository.requestProcessing(id, job)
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

    override suspend fun resumeWaitingForKey() {
        val waitingIds = voiceNoteRepository.idsWaitingForKey()

        waitingIds.forEach { id ->
            val note = voiceNoteRepository.getVoiceNote(id) ?: return@forEach
            request(id, note.processingJob ?: ProcessingJob.FULL)
        }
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
