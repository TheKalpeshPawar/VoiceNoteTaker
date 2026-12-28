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
 * [ActionItemRepository] for one note, following the rules of the real queries.
 *
 * @property status the note's action item status.
 * @property items the note's current items; null until they are first replaced.
 * @property transientFailures counted transient failures of the current run.
 * @property failureReason reason stored by [fail].
 */
class FakeActionItemRepository : ActionItemRepository {
    var status = ActionItemStatus.PENDING
    var items: List<NewActionItem>? = null
    var transientFailures = 0
    var failureReason: String? = null

    override fun observeActionItems(recordingId: String): Flow<List<ActionItem>> = flowOf(emptyList())
    override fun observeAllActionItems(): Flow<List<TodoItem>> = flowOf(emptyList())

    override suspend fun replaceActionItems(recordingId: String, items: List<NewActionItem>) {
        this.items = items
        status = ActionItemStatus.READY
        transientFailures = 0
        failureReason = null
    }

    override suspend fun setDone(id: String, done: Boolean) = Unit
    override suspend fun updateActionItem(id: String, task: String, dueDate: LocalDate?) = Unit
    override suspend fun deleteActionItem(id: String) = Unit
    /** What [tasksDueOn] answers. */
    var due = TasksDue(0, null)

    /** Dates passed to [tasksDueOn], in order. */
    val dueQueries = mutableListOf<LocalDate>()

    override suspend fun tasksDueOn(date: LocalDate): TasksDue {
        dueQueries += date
        return due
    }

    override suspend fun markRequested(recordingId: String) {
        status = ActionItemStatus.PENDING
        transientFailures = 0
        failureReason = null
    }

    override suspend fun setStatus(recordingId: String, status: ActionItemStatus) {
        this.status = status
    }

    override suspend fun addTransientFailure(recordingId: String): Int = ++transientFailures

    override suspend fun fail(recordingId: String, reason: String) {
        status = ActionItemStatus.FAILED
        failureReason = reason
    }
}
