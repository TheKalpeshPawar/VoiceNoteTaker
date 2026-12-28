package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.model.TasksDue
import com.thekalpeshpawar.recap.core.model.TodoItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Action items of the notes, and the action item state stored on each note. */
interface ActionItemRepository {

    /** Items of note [recordingId] in the model's order. */
    fun observeActionItems(recordingId: String): Flow<List<ActionItem>>

    /** Every item with its note title: undated first, then by due date. */
    fun observeAllActionItems(): Flow<List<TodoItem>>

    /** Replaces every item of [recordingId] with [items] and marks its action items ready, in one transaction. */
    suspend fun replaceActionItems(recordingId: String, items: List<NewActionItem>)

    suspend fun setDone(id: String, done: Boolean)

    suspend fun updateActionItem(id: String, task: String, dueDate: LocalDate?)

    suspend fun deleteActionItem(id: String)

    /** Undone tasks due on [date]. */
    suspend fun tasksDueOn(date: LocalDate): TasksDue

    /** Marks the action items of [recordingId] as requested and resets their failure count. */
    suspend fun markRequested(recordingId: String)

    suspend fun setStatus(recordingId: String, status: ActionItemStatus)

    /** Counts one more transient failure of the action items request and returns the new count. */
    suspend fun addTransientFailure(recordingId: String): Int

    suspend fun fail(recordingId: String, reason: String)
}
