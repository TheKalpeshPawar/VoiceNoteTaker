package com.thekalpeshpawar.recap.core.recording

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Duration

/** [ApiKeyRepository] holding [key] in memory. */
class FakeApiKeyRepository(var key: String? = "test-key") : ApiKeyRepository {
    override val keyState: Flow<ApiKeyState> = emptyFlow()
    override suspend fun currentKey(): String? = key
    override suspend fun saveKey(key: String) { this.key = key }
    override suspend fun removeKey() { key = null }
}

/** [ProcessingScheduler] that records the requests it gets. */
class FakeProcessingScheduler : ProcessingScheduler {

    val requests = mutableListOf<Pair<String, ProcessingJob>>()

    override suspend fun request(id: String, job: ProcessingJob, requestModel: String?) {
        requests += id to job
    }

    override fun scheduleRetry(id: String, job: ProcessingJob, requestModel: String?, delay: Duration) = Unit

    override suspend fun requestActionItems(id: String) = Unit

    override fun scheduleActionItemsRetry(id: String, delay: kotlin.time.Duration) = Unit

    override suspend fun resumeWaitingForKey() = Unit

    override fun cancel(id: String) = Unit
}
