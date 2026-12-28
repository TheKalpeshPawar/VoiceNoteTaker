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

    /** Marks the action items of [id] as requested and queues their generation. */
    suspend fun requestActionItems(id: String)

    /** Queues the action items request of [id] again after [delay], without cancelling the running work. */
    fun scheduleActionItemsRetry(id: String, delay: Duration)

    /** Cancels all queued work of [id]: processing and action items. */
    fun cancel(id: String)
}
