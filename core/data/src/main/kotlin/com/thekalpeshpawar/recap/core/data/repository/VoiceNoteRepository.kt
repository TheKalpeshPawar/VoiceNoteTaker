package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import kotlinx.coroutines.flow.Flow


interface VoiceNoteRepository {

    suspend fun createVoiceNote(
        recordingId: String,
        processingModel: String?,
        audioPath: String
    )

    fun observeCards(): Flow<List<VoiceNoteCard>>

    fun observeVoiceCard(id: String): Flow<VoiceNote?>


    suspend fun renameVoiceNote(id: String, title: String)

    suspend fun updateStatus(id: String, status: ProcessingStatus)

    suspend fun delete(id: String)

}