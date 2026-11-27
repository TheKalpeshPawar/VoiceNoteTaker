package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/** Deletes a voice note completely: its queued work, its row and its audio file. */
class VoiceNoteDeleter @Inject constructor(
    private val voiceNoteRepository: VoiceNoteRepository,
    private val processingScheduler: ProcessingScheduler,
    @param:Dispatcher(RecapDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    /** Cancels the note's work, deletes its row, then deletes its audio file if there is one. */
    suspend fun delete(recordingId: String) {
        processingScheduler.cancel(recordingId)
        val audioPath = voiceNoteRepository.getVoiceNote(recordingId)?.audioPath
        voiceNoteRepository.delete(recordingId)
        if (audioPath != null) {
            withContext(ioDispatcher) { File(audioPath).delete() }
        }
    }
}
