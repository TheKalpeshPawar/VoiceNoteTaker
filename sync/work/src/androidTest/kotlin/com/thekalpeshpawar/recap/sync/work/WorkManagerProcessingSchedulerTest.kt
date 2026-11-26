package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestDriver
import androidx.work.testing.WorkManagerTestInitHelper
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkManagerProcessingSchedulerTest {

    private val id = "note-1"
    private val workName = "process-$id"

    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var testDriver: TestDriver
    private lateinit var repository: RecordingRequestRepository
    private lateinit var scheduler: WorkManagerProcessingScheduler

    private val startedWorkers = mutableListOf<StartedWorker>()

    @Before
    fun setUp() {

        context = ApplicationProvider.getApplicationContext()

        val configuration = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .setWorkerFactory(RecordingWorkerFactory(startedWorkers))
            .build()

        WorkManagerTestInitHelper.initializeTestWorkManager(context, configuration)

        workManager = WorkManager.getInstance(context)
        testDriver = WorkManagerTestInitHelper.getTestDriver(context)!!
        repository = RecordingRequestRepository()
        scheduler = WorkManagerProcessingScheduler(context, repository)
    }

    private fun workInfos(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(workName).get()

    @Test
    fun requestMarksTheRowAndQueuesWorkThatNeedsANetwork() = runTest {
        scheduler.request(id, ProcessingJob.FULL, requestModel = null)

        assertEquals(listOf(id to ProcessingJob.FULL), repository.requests)

        val work = workInfos().single()
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }

    @Test
    fun workDoesNotRunUntilTheNetworkIsThere() = runTest {
        scheduler.request(id, ProcessingJob.FULL, requestModel = "request-model")

        assertTrue(startedWorkers.isEmpty())

        testDriver.setAllConstraintsMet(workInfos().single().id)
        val started = startedWorkers.single()
        assertEquals(ProcessRecordingWorker::class.java.name, started.workerClassName)
        assertEquals(id, started.recordingId)
        assertEquals("request-model", started.requestModel)
    }

    @Test
    fun aSecondRequestWithSameIdReplacesTheFirst() = runTest {
        scheduler.request(id, ProcessingJob.FULL, requestModel = null)
        val first = workInfos().single().id

        scheduler.request(id, ProcessingJob.FULL, requestModel = null)

        val waiting = workInfos().filter { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(1, waiting.size)
        assertTrue(waiting.single().id != first)
        assertNull(workManager.getWorkInfoById(first).get())
    }

    @Test
    fun cancelStopsTheQueueWork() = runTest {
        scheduler.request(id, ProcessingJob.FULL, requestModel = null)
        scheduler.cancel(id)
        assertEquals(WorkInfo.State.CANCELLED, workInfos().single().state)
    }

    /** What the test factory saw when WorkManager started a worker. */
    data class StartedWorker(val workerClassName: String, val recordingId: String?, val requestModel: String?)

    /** Creates a worker that does nothing and records which worker WorkManager asked for, with its input. */
    class RecordingWorkerFactory(private val started: MutableList<StartedWorker>) : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters,
        ): ListenableWorker {
            started += StartedWorker(
                workerClassName = workerClassName,
                recordingId = workerParameters.inputData.getString(ProcessRecordingWorker.KEY_RECORDING_ID),
                requestModel = workerParameters.inputData.getString(ProcessRecordingWorker.KEY_REQUEST_MODEL),
            )
            return NoOpWorker(appContext, workerParameters)
        }
    }

    class NoOpWorker(context: Context, params: WorkerParameters) : androidx.work.Worker(context, params) {
        override fun doWork(): Result = Result.success()
    }
}
