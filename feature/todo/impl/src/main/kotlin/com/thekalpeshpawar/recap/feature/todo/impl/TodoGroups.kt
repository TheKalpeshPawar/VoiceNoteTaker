package com.thekalpeshpawar.recap.feature.todo.impl

import com.thekalpeshpawar.recap.core.model.TodoItem
import java.time.LocalDate

/** Heading of one group of tasks in the To-do tab. */
sealed interface TodoHeader {
    /** Tasks without a due date. */
    data object NoDueDate : TodoHeader

    /** Tasks due today. */
    data object Today : TodoHeader

    /** Tasks due tomorrow. */
    data object Tomorrow : TodoHeader

    /** Tasks due on [date], e.g. 2026-10-16. */
    data class Due(val date: LocalDate) : TodoHeader
}

/**
 * Tasks under one heading.
 *
 * @property header the group's heading.
 * @property items its tasks in the stored order.
 */
data class TodoGroup(
    val header: TodoHeader,
    val items: List<TodoItem>,
)

/**
 * Groups [items] for the To-do tab: undated first, then by due date, earliest first, with [today] and the next day
 * named. Items keep their relative order inside a group.
 */
fun groupTodos(items: List<TodoItem>, today: LocalDate): List<TodoGroup> {
    val undated = items.filter { it.item.dueDate == null }
    val dated = items.filter { it.item.dueDate != null }
        .groupBy { it.item.dueDate!! }
        .toSortedMap()
        .map { (date, group) ->
            val header = when (date) {
                today -> TodoHeader.Today
                today.plusDays(1) -> TodoHeader.Tomorrow
                else -> TodoHeader.Due(date)
            }
            TodoGroup(header, group)
        }
    return if (undated.isEmpty()) dated else listOf(TodoGroup(TodoHeader.NoDueDate, undated)) + dated
}
