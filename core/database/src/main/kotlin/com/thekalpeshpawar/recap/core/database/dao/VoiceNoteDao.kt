package com.thekalpeshpawar.recap.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteCardRow
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceNoteDao {

    @Insert
    suspend fun insertVoiceNote(voiceNote: VoiceNoteEntity)

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'PENDING', updatedAt = :updatedAt, durationMs = :durationMs, " +
                "waveform = :waveform " +
                "WHERE recordingId = :recordingId  AND processingStatus = 'RECORDING' "
    )
    suspend fun finishVoiceNote(
        recordingId: String,
        durationMs: Long,
        waveform: ByteArray,
        updatedAt: Long
    )

    @Query(
        "SELECT audioPath FROM voice_notes " +
                "WHERE processingStatus = 'RECORDING' AND createdAt < :startedBefore AND audioPath IS NOT NULL"
    )
    suspend fun getInterruptedAudioPaths(startedBefore: Long): List<String>

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'FAILED', failureReason = :reason, updatedAt = :updatedAt " +
                "WHERE processingStatus = 'RECORDING' AND createdAt < :startedBefore"
    )
    suspend fun failInterruptedVoiceNotes(startedBefore: Long, reason: String, updatedAt: Long)

    @Query(
        "SELECT recordingId, title, createdAt, durationMs," +
                "waveform, audioPath, processingStatus, waitingReason " +
                "FROM voice_notes " +
                "WHERE processingStatus != 'RECORDING' ORDER BY  createdAt DESC"
    )
    fun observeVoiceNoteCardRow(): Flow<List<VoiceNoteCardRow>>


    @Query("SELECT * FROM voice_notes WHERE recordingId=:id")
    fun observeVoiceNote(id: String): Flow<VoiceNoteEntity?>

    @Query("SELECT * FROM voice_notes WHERE recordingId=:id")
    suspend fun getVoiceNote(id: String): VoiceNoteEntity?

    @Query("UPDATE voice_notes SET title = :title, titleEditedByUser = 1, updatedAt = :updatedAt WHERE recordingId = :id ")
    suspend fun renameVoiceNote(id: String, title: String, updatedAt: Long)

    @Query("UPDATE voice_notes SET processingStatus = :status, updatedAt = :updatedAt WHERE recordingId = :id")
    suspend fun updateVoiceNoteStatus(id: String, status: ProcessingStatus, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'FAILED', failureReason = :reason, processingJob = NULL, " +
                "updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun failVoiceNote(id: String, reason: String, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'PENDING', processingJob = :job, transientFailures = 0, " +
                "waitingReason = NULL, waitingModel = NULL, failureReason = NULL, updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun requestProcessing(
        id: String,
        job: ProcessingJob,
        updatedAt: Long
    )

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'PROCESSING', waitingReason = NULL, waitingModel = NULL, " +
                "updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun markProcessing(id: String, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'PENDING', waitingReason = :reason, waitingModel = :model, " +
                "updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun setWaiting(id: String, reason: WaitingReason, model: String?, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'PENDING', transientFailures = transientFailures + 1, " +
                "updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun incrementTransientFailures(id: String, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET remoteFileUri = :uri, remoteFileExpiresAt = :expiresAt, updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun saveUpload(id: String, uri: String, expiresAt: Long, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET remoteFileUri = NULL, remoteFileExpiresAt = NULL, updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun clearUpload(id: String, updatedAt: Long)

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'READY', transcript = :transcript, summary = :summary, " +
                "title = CASE WHEN titleEditedByUser = 1 THEN title ELSE :title END, " +
                "processingJob = NULL, waitingReason = NULL, waitingModel = NULL, failureReason = NULL, " +
                "transientFailures = 0, updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun saveProcessingResult(
        id: String,
        transcript: String,
        title: String,
        summary: String?,
        updatedAt: Long
    )

    @Query(
        "UPDATE voice_notes " +
                "SET processingStatus = 'READY', summary = :summary, " +
                "title = CASE WHEN titleEditedByUser = 1 THEN title ELSE :title END, " +
                "processingJob = NULL, waitingReason = NULL, waitingModel = NULL, failureReason = NULL, " +
                "transientFailures = 0, updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun saveSummary(id: String, title: String, summary: String, updatedAt: Long)

    @Query("SELECT recordingId FROM voice_notes WHERE waitingReason = 'NO_API_KEY'")
    suspend fun idsWaitingForKey(): List<String>

    @Query("DELETE FROM voice_notes WHERE recordingId = :id")
    suspend fun deleteVoiceNote(id: String)

}