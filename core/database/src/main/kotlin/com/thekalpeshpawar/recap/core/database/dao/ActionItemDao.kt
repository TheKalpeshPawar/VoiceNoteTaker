package com.thekalpeshpawar.recap.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.thekalpeshpawar.recap.core.database.model.ActionItemEntity
import com.thekalpeshpawar.recap.core.database.model.TodoRow
import kotlinx.coroutines.flow.Flow

/** Queries on `action_items`, and the action item fields of `voice_notes`. */
@Dao
interface ActionItemDao {

    @Query("SELECT * FROM action_items WHERE recordingId = :recordingId ORDER BY position")
    fun observeForRecording(recordingId: String): Flow<List<ActionItemEntity>>

    /** Every item with its note title: undated first, then by due date, then by note and position. */
    @Query(
        "SELECT a.actionItemId, a.recordingId, a.position, a.task, a.owner, a.dueDate, a.done, " +
            "v.title AS noteTitle " +
            "FROM action_items a JOIN voice_notes v ON v.recordingId = a.recordingId " +
            "ORDER BY a.dueDate IS NOT NULL, a.dueDate, v.createdAt DESC, a.position"
    )
    fun observeAllWithNote(): Flow<List<TodoRow>>

    @Insert
    suspend fun insertAll(items: List<ActionItemEntity>)

    @Query("DELETE FROM action_items WHERE recordingId = :recordingId")
    suspend fun deleteForRecording(recordingId: String)

    @Query(
        "UPDATE voice_notes SET actionItemStatus = 'READY', actionItemTransientFailures = 0, " +
            "actionItemFailureReason = NULL, updatedAt = :updatedAt WHERE recordingId = :recordingId"
    )
    suspend fun markReady(recordingId: String, updatedAt: Long)

    /** Replaces every item of [recordingId] with [items] and marks the note's action items ready. */
    @Transaction
    suspend fun replace(recordingId: String, items: List<ActionItemEntity>, updatedAt: Long) {
        deleteForRecording(recordingId)
        insertAll(items)
        markReady(recordingId, updatedAt)
    }

    @Query("UPDATE action_items SET done = :done WHERE actionItemId = :id")
    suspend fun setDone(id: String, done: Boolean)

    @Query("UPDATE action_items SET task = :task, dueDate = :dueDate WHERE actionItemId = :id")
    suspend fun update(id: String, task: String, dueDate: String?)

    @Query("DELETE FROM action_items WHERE actionItemId = :id")
    suspend fun delete(id: String)

    @Query("SELECT COUNT(*) FROM action_items WHERE done = 0 AND dueDate = :date")
    suspend fun countUndoneDueOn(date: String): Int

    @Query(
        "SELECT a.task FROM action_items a JOIN voice_notes v ON v.recordingId = a.recordingId " +
            "WHERE a.done = 0 AND a.dueDate = :date ORDER BY v.createdAt DESC, a.position LIMIT 1"
    )
    suspend fun firstUndoneDueOn(date: String): String?

    @Query(
        "UPDATE voice_notes SET actionItemStatus = 'PENDING', actionItemTransientFailures = 0, " +
            "actionItemFailureReason = NULL, updatedAt = :updatedAt WHERE recordingId = :recordingId"
    )
    suspend fun requestActionItems(recordingId: String, updatedAt: Long)

    @Query(
        "UPDATE voice_notes SET actionItemStatus = :status, updatedAt = :updatedAt WHERE recordingId = :recordingId"
    )
    suspend fun setStatus(recordingId: String, status: String, updatedAt: Long)

    @Query(
        "UPDATE voice_notes SET actionItemTransientFailures = actionItemTransientFailures + 1 " +
            "WHERE recordingId = :recordingId"
    )
    suspend fun incrementTransientFailures(recordingId: String)

    @Query("SELECT actionItemTransientFailures FROM voice_notes WHERE recordingId = :recordingId")
    suspend fun transientFailures(recordingId: String): Int?

    @Query(
        "UPDATE voice_notes SET actionItemStatus = 'FAILED', actionItemFailureReason = :reason, " +
            "updatedAt = :updatedAt WHERE recordingId = :recordingId"
    )
    suspend fun fail(recordingId: String, reason: String, updatedAt: Long)
}
