package com.thekalpeshpawar.recap.feature.todo.impl

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.TodoItem
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals

class TodoContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun enableAccessibilityChecks() = composeRule.enableAccessibilityChecks()

    private val sentIntents = mutableListOf<TodoIntent>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun todo(id: String, due: String? = null) = TodoItem(
        ActionItem(id, "note-$id", 0, "Task $id", "Me", due?.let(LocalDate::parse), false),
        "Note $id",
    )

    private fun show(state: TodoState) = composeRule.setContent {
        RecapTheme(darkTheme = false) { TodoContent(state = state, onIntent = { sentIntents += it }) }
    }

    private fun tasks(vararg items: TodoItem) =
        TodoState(isLoading = false, groups = groupTodos(items.toList(), LocalDate.parse("2026-10-15")))

    @Test
    fun groupsShowTheirHeadings() {
        show(tasks(todo("a"), todo("b", "2026-10-15"), todo("c", "2026-10-16")))

        composeRule.onNodeWithText(string(R.string.feature_todo_impl_no_due_date)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_todo_impl_today)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_todo_impl_tomorrow)).assertIsDisplayed()
    }

    @Test
    fun aCardTicksEditsDeletesAndOpensItsNote() {
        show(tasks(todo("a")))

        composeRule.onNode(isToggleable()).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.feature_todo_impl_edit)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.feature_todo_impl_delete)).performClick()
        composeRule.onNodeWithText("Note a").performClick()

        assertEquals(
            listOf(
                TodoIntent.Toggle("a", done = true),
                TodoIntent.OpenEdit("a"),
                TodoIntent.Delete("a"),
                TodoIntent.OpenNote("note-a"),
            ),
            sentIntents,
        )
    }

    @Test
    fun theEditSheetRefusesABlankTaskAndSavesAnEdit() {
        val item = todo("a", "2026-10-16")
        show(tasks(item).copy(editing = item))

        val field = composeRule.onNode(hasSetTextAction())
        field.performTextReplacement(" ")
        composeRule.onNodeWithText(string(R.string.feature_todo_impl_task_blank)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_todo_impl_save)).assertIsNotEnabled()
        field.performTextReplacement("Book the room")
        composeRule.onNodeWithText(string(R.string.feature_todo_impl_clear_date)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_todo_impl_save)).performClick()

        assertEquals(listOf<TodoIntent>(TodoIntent.SaveEdit("Book the room", null)), sentIntents)
    }

    @Test
    fun noTasksExplainsWhereTheyComeFrom() {
        show(TodoState(isLoading = false))

        composeRule.onNodeWithText(string(R.string.feature_todo_impl_empty)).assertIsDisplayed()
    }
}
