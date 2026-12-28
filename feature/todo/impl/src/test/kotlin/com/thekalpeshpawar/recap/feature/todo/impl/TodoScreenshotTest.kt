package com.thekalpeshpawar.recap.feature.todo.impl

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h914dp-xxhdpi")
class TodoScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(name: String, state: TodoState) {
        composeRule.setContent {
            RecapTheme(darkTheme = false) {
                TodoContent(state = state, onIntent = {})
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun tasks() = capture(
        "todo",
        TodoState(
            isLoading = false,
            groups = groupTodos(
                listOf(
                    todo("a"),
                    todo("b", done = true, noteTitle = "Grocery run and errands"),
                    todo("c", "2026-10-16"),
                    todo("d", "2026-10-18", noteTitle = "Grocery run and errands"),
                ),
                today = LocalDate.parse("2026-10-15"),
            ),
        ),
    )

    @Test
    fun empty() = capture("todo_empty", TodoState(isLoading = false))
}
