package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.model.ProcessingJob
import kotlin.time.Duration

interface ProcessingScheduler {

    suspend fun request(
        id: String,
        job: ProcessingJob,
        requestModel: String? = null
    )

    fun scheduleRetry(
        id: String,
        job: ProcessingJob,
        requestModel: String?,
        delay: Duration
    )

    suspend fun resumeWaitingForKey()

    fun cancel(id: String)
}
