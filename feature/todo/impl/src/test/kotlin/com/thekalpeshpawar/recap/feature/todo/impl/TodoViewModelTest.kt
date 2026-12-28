package com.thekalpeshpawar.recap.feature.todo.impl

import com.thekalpeshpawar.recap.core.model.TodoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeTodoRepository

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(vararg items: TodoItem): TodoViewModel {
        repository = FakeTodoRepository(*items)
        val clock = object : Clock {
            override fun now() = Instant.parse("2026-10-16T20:00:00Z")
        }
        val viewModel = TodoViewModel(repository, clock, ZoneId.of("Asia/Kolkata"))
        backgroundScope.launch { viewModel.state.collect {} }
        return viewModel
    }

    private fun ids(viewModel: TodoViewModel) =
        viewModel.state.value.groups.flatMap { group -> group.items.map { it.item.actionItemId } }

    @Test
    fun `today is the phone's local date`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a", "2026-10-17"))

        assertEquals(TodoHeader.Today, viewModel.state.value.groups.single().header)
    }

    @Test
    fun `ticking a task stores it and it stays in place`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a"), todo("b"))

        viewModel.onIntent(TodoIntent.Toggle("a", done = true))

        assertEquals(listOf("a", "b"), ids(viewModel))
        assertTrue(viewModel.state.value.groups.single().items.first().item.done)
    }

    @Test
    fun `an edit saves trimmed text and the new date and closes the sheet`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a"))

        viewModel.onIntent(TodoIntent.OpenEdit("a"))
        assertEquals("a", viewModel.state.value.editing?.item?.actionItemId)
        viewModel.onIntent(TodoIntent.SaveEdit("  New text  ", LocalDate.parse("2026-10-20")))

        val item = viewModel.state.value.groups.single().items.single().item
        assertEquals("New text", item.task)
        assertEquals(LocalDate.parse("2026-10-20"), item.dueDate)
        assertNull(viewModel.state.value.editing)
    }

    @Test
    fun `a blank edit is not saved`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a"))

        viewModel.onIntent(TodoIntent.OpenEdit("a"))
        viewModel.onIntent(TodoIntent.SaveEdit("   ", null))

        assertEquals("Task a", viewModel.state.value.groups.single().items.single().item.task)
        assertEquals("a", viewModel.state.value.editing?.item?.actionItemId)
    }

    @Test
    fun `delete hides the task and offers undo before deleting`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a"), todo("b"))

        viewModel.onIntent(TodoIntent.Delete("a"))

        assertEquals(listOf("b"), ids(viewModel))
        assertEquals(TodoEffect.ShowDeleted("a"), viewModel.effects.first())
        assertTrue(repository.deleted.isEmpty())
        viewModel.onIntent(TodoIntent.ConfirmDelete("a"))
        assertEquals(listOf("a"), repository.deleted)
        assertEquals(listOf("b"), ids(viewModel))
    }

    @Test
    fun `undo brings the task back and a late confirm does not delete it`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a"))

        viewModel.onIntent(TodoIntent.Delete("a"))
        viewModel.onIntent(TodoIntent.Undo("a"))
        viewModel.onIntent(TodoIntent.ConfirmDelete("a"))

        assertEquals(listOf("a"), ids(viewModel))
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `tapping the note title opens the note`() = runTest(dispatcher) {
        val viewModel = newViewModel(todo("a", recordingId = "note-7"))

        viewModel.onIntent(TodoIntent.OpenNote("note-7"))

        assertEquals(TodoEffect.NavigateToNote("note-7"), viewModel.effects.first())
    }
}
