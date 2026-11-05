package com.thekalpeshpawar.recap.core.recording

import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.time.Instant

class RecordingRecovery @Inject constructor(
    private val voiceNoteRepository: VoiceNoteRepository,
    @param:Dispatcher(RecapDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {

    suspend fun recovery(startedBefore: Instant) {
        val paths = voiceNoteRepository.failInterruptedRecordings(startedBefore)

        withContext(ioDispatcher) {
            paths.forEach { path ->
                File(path).delete()
            }
        }
    }
}
