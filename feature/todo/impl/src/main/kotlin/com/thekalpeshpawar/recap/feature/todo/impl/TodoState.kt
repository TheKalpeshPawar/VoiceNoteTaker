package com.thekalpeshpawar.recap.feature.todo.impl

import com.thekalpeshpawar.recap.core.model.TodoItem
import java.time.LocalDate

/**
 * UI state of the To-do tab.
 *
 * @property isLoading true until the tasks have been read once.
 * @property groups the visible tasks, grouped by due date.
 * @property editing the task open in the edit sheet; null when the sheet is closed.
 */
data class TodoState(
    val isLoading: Boolean = true,
    val groups: List<TodoGroup> = emptyList(),
    val editing: TodoItem? = null,
)

/** Actions the To-do tab sends to [TodoViewModel]. */
sealed interface TodoIntent {
    /** Task [id] was ticked ([done] true) or unticked. */
    data class Toggle(val id: String, val done: Boolean) : TodoIntent

    /** Edit was tapped on task [id]. */
    data class OpenEdit(val id: String) : TodoIntent

    /** Save was tapped in the edit sheet with [task] and [dueDate]. */
    data class SaveEdit(val task: String, val dueDate: LocalDate?) : TodoIntent

    /** The edit sheet was closed without saving. */
    data object CloseEdit : TodoIntent

    /** Delete was tapped on task [id]; it is hidden until the snackbar closes. */
    data class Delete(val id: String) : TodoIntent

    /** Undo was tapped on the snackbar for task [id]. */
    data class Undo(val id: String) : TodoIntent

    /** The snackbar for task [id] closed without Undo. */
    data class ConfirmDelete(val id: String) : TodoIntent

    /** The note title of a task was tapped. */
    data class OpenNote(val recordingId: String) : TodoIntent
}

/** One-off events from [TodoViewModel]. */
sealed interface TodoEffect {
    /** Show the "Task deleted" snackbar with Undo for task [id]. */
    data class ShowDeleted(val id: String) : TodoEffect

    /** Open note [recordingId]. */
    data class NavigateToNote(val recordingId: String) : TodoEffect
}
