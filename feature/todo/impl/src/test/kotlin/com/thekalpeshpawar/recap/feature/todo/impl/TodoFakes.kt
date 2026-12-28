package com.thekalpeshpawar.recap.feature.todo.impl

import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.model.TasksDue
import com.thekalpeshpawar.recap.core.model.TodoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** A task of note [recordingId] titled [noteTitle], due on [due] ("2026-10-16") or undated. */
fun todo(
    id: String,
    due: String? = null,
    done: Boolean = false,
    recordingId: String = "note-1",
    noteTitle: String = "Sprint planning sync",
) = TodoItem(
    item = ActionItem(id, recordingId, 0, "Task $id", "Me", due?.let(LocalDate::parse), done),
    noteTitle = noteTitle,
)

/**
 * [ActionItemRepository] over a list of To-do items that the edits change, like the real queries.
 *
 * @property items every item, in the order the To-do query returns them.
 * @property deleted ids passed to [deleteActionItem], in order.
 */
class FakeTodoRepository(vararg initial: TodoItem) : ActionItemRepository {
    val items = MutableStateFlow(initial.toList())
    val deleted = mutableListOf<String>()

    override fun observeActionItems(recordingId: String): Flow<List<ActionItem>> = flowOf(emptyList())
    override fun observeAllActionItems(): Flow<List<TodoItem>> = items
    override suspend fun replaceActionItems(recordingId: String, items: List<NewActionItem>) = Unit

    override suspend fun setDone(id: String, done: Boolean) = change(id) { it.copy(done = done) }

    override suspend fun updateActionItem(id: String, task: String, dueDate: LocalDate?) =
        change(id) { it.copy(task = task, dueDate = dueDate) }

    override suspend fun deleteActionItem(id: String) {
        deleted += id
        items.update { list -> list.filterNot { it.item.actionItemId == id } }
    }

    override suspend fun tasksDueOn(date: LocalDate) = TasksDue(0, null)
    override suspend fun markRequested(recordingId: String) = Unit
    override suspend fun setStatus(recordingId: String, status: ActionItemStatus) = Unit
    override suspend fun addTransientFailure(recordingId: String) = 0
    override suspend fun fail(recordingId: String, reason: String) = Unit

    private fun change(id: String, transform: (ActionItem) -> ActionItem) = items.update { list ->
        list.map { if (it.item.actionItemId == id) it.copy(item = transform(it.item)) else it }
    }
}
