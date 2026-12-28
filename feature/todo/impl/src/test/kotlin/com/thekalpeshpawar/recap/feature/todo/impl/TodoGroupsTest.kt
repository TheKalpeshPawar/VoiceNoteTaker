package com.thekalpeshpawar.recap.feature.todo.impl

import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals

class TodoGroupsTest {

    private val today = LocalDate.parse("2026-10-16")

    private fun List<TodoGroup>.shape() = map { group -> group.header to group.items.map { it.item.actionItemId } }

    @Test
    fun `undated tasks come first, then dates earliest first`() {
        val groups = groupTodos(
            listOf(todo("a", "2026-10-20"), todo("b"), todo("c", "2026-10-18"), todo("d")),
            today,
        )

        assertEquals(
            listOf(
                TodoHeader.NoDueDate to listOf("b", "d"),
                TodoHeader.Due(LocalDate.parse("2026-10-18")) to listOf("c"),
                TodoHeader.Due(LocalDate.parse("2026-10-20")) to listOf("a"),
            ),
            groups.shape(),
        )
    }

    @Test
    fun `today and tomorrow are named and past dates stay dated`() {
        val groups = groupTodos(
            listOf(todo("a", "2026-10-17"), todo("b", "2026-10-16"), todo("c", "2026-10-15")),
            today,
        )

        assertEquals(
            listOf(TodoHeader.Due(LocalDate.parse("2026-10-15")), TodoHeader.Today, TodoHeader.Tomorrow),
            groups.map { it.header },
        )
    }

    @Test
    fun `tasks keep their order within a group and ticked tasks stay in place`() {
        val groups = groupTodos(listOf(todo("a", "2026-10-18"), todo("b", "2026-10-18", done = true), todo("c", "2026-10-18")), today)

        assertEquals(listOf("a", "b", "c"), groups.single().items.map { it.item.actionItemId })
    }

    @Test
    fun `no tasks gives no groups`() {
        assertEquals(emptyList(), groupTodos(emptyList(), today))
    }
}
