package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import kotlin.time.Instant


interface VoiceNoteRepository {

    suspend fun createVoiceNote(
        recordingId: String,
        processingModel: String?,
        audioPath: String
    )

    suspend fun finishVoiceNote(
        recordingId: String,
        duration: Duration,
        waveform: List<Int>,
    )

    suspend fun failInterruptedRecordings(startedBefore: Instant): List<String>

    fun observeCards(): Flow<List<VoiceNoteCard>>

    fun observeVoiceCard(id: String): Flow<VoiceNote?>


    suspend fun renameVoiceNote(id: String, title: String)

    suspend fun updateStatus(id: String, status: ProcessingStatus)

    suspend fun failVoiceNote(recordingId: String, reason: String)

    suspend fun delete(id: String)

    suspend fun getVoiceNote(id: String): VoiceNote?

    suspend fun requestProcessing(id: String, job: ProcessingJob)

    suspend fun markProcessing(id: String)

    suspend fun setWaiting(id: String, reason: WaitingReason, model: String?)

    suspend fun addTransientFailure(id: String): Int

    suspend fun saveUpload(id: String, uri: String, expiresAt: Instant)

    suspend fun clearUpload(id: String)

    suspend fun saveProcessingResult(id: String, transcript: String, title: String, summary: String?)

    suspend fun saveSummary(id: String, title: String, summary: String)

    suspend fun idsWaitingForKey(): List<String>

}