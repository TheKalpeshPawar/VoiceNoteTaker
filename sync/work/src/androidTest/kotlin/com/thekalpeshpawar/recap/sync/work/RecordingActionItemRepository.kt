package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.model.TasksDue
import com.thekalpeshpawar.recap.core.model.TodoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/**
 * [ActionItemRepository] that only records which notes had their action items requested.
 *
 * @property requested ids passed to [markRequested], in order.
 */
class RecordingActionItemRepository : ActionItemRepository {
    val requested = mutableListOf<String>()

    override fun observeActionItems(recordingId: String): Flow<List<ActionItem>> = flowOf(emptyList())
    override fun observeAllActionItems(): Flow<List<TodoItem>> = flowOf(emptyList())
    override suspend fun replaceActionItems(recordingId: String, items: List<NewActionItem>) = Unit
    override suspend fun setDone(id: String, done: Boolean) = Unit
    override suspend fun updateActionItem(id: String, task: String, dueDate: LocalDate?) = Unit
    override suspend fun deleteActionItem(id: String) = Unit
    override suspend fun tasksDueOn(date: LocalDate) = TasksDue(0, null)
    override suspend fun markRequested(recordingId: String) {
        requested += recordingId
    }
    override suspend fun setStatus(recordingId: String, status: ActionItemStatus) = Unit
    override suspend fun addTransientFailure(recordingId: String) = 0
    override suspend fun fail(recordingId: String, reason: String) = Unit
}
