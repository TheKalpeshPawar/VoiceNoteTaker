package com.thekalpeshpawar.recap.sync.work

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.time.Duration

class WorkManagerProcessingScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: VoiceNoteRepository
) : ProcessingScheduler {

    override suspend fun request(
        id: String,
        job: ProcessingJob,
        requestModel: String?
    ) {
        TODO("Not yet implemented")
    }

    override fun scheduleRetry(
        id: String,
        job: ProcessingJob,
        requestModel: String?,
        delay: Duration
    ) {
        TODO("Not yet implemented")
    }

    override fun cancel(id: String) {
        TODO("Not yet implemented")
    }
}
