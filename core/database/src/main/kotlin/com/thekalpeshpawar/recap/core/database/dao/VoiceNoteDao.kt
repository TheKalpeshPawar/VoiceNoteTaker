package com.thekalpeshpawar.recap.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteCardRow
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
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
                "SET processingStatus = 'FAILED', failureReason = :reason, updatedAt = :updatedAt " +
                "WHERE recordingId = :id"
    )
    suspend fun failVoiceNote(id: String, reason: String, updatedAt: Long)

    @Query("DELETE FROM voice_notes WHERE recordingId = :id")
    suspend fun deleteVoiceNote(id: String)

}