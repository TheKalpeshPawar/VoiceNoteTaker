package com.thekalpeshpawar.recap.core.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineActionItemRepositoryImpl
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineVoiceNoteRepositoryImpl
import com.thekalpeshpawar.recap.core.database.RecapDatabase
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.model.TasksDue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.time.Clock

/** [OfflineActionItemRepositoryImpl] on an in-memory Room database. */
class OfflineActionItemRepositoryTest {

    private lateinit var database: RecapDatabase
    private lateinit var notes: OfflineVoiceNoteRepositoryImpl
    private lateinit var repository: OfflineActionItemRepositoryImpl

    private val may2 = LocalDate.parse("2026-05-02")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RecapDatabase::class.java,
        ).build()
        notes = OfflineVoiceNoteRepositoryImpl(Clock.System, database.voiceNoteDao())
        repository = OfflineActionItemRepositoryImpl(Clock.System, database.actionItemDao())
    }

    @After
    fun tearDown() = database.close()

    private suspend fun note(id: String) {
        notes.createVoiceNote(id, processingModel = null, audioPath = "/$id.m4a")
        notes.saveProcessingResult(id, transcript = "Hello", title = "Note $id", summary = null)
    }

    @Test
    fun replaceStoresItemsInOrderWithDatesAndNoteTitles() = runTest {
        note("a")

        repository.replaceActionItems(
            "a",
            listOf(NewActionItem("First", "Me", may2), NewActionItem("Second", null, null)),
        )

        val items = repository.observeActionItems("a").first()
        assertEquals(listOf("First", "Second"), items.map { it.task })
        assertEquals(listOf(0, 1), items.map { it.position })
        assertEquals(may2, items[0].dueDate)
        assertNull(items[1].dueDate)
        assertNotEquals(items[0].actionItemId, items[1].actionItemId)
        assertEquals(ActionItemStatus.READY, notes.getVoiceNote("a")?.actionItemStatus)
        assertEquals(listOf("Second", "First"), repository.observeAllActionItems().first().map { it.item.task })
        assertEquals("Note a", repository.observeAllActionItems().first().first().noteTitle)
    }

    @Test
    fun editsTicksAndDueCountsGoThroughTheDatabase() = runTest {
        note("a")
        repository.replaceActionItems("a", listOf(NewActionItem("One", "Me", may2), NewActionItem("Two", "Me", may2)))
        val (one, two) = repository.observeActionItems("a").first()

        repository.setDone(one.actionItemId, true)
        repository.updateActionItem(two.actionItemId, "Two, edited", may2)

        assertEquals(TasksDue(1, "Two, edited"), repository.tasksDueOn(may2))
        assertEquals(TasksDue(0, null), repository.tasksDueOn(may2.plusDays(1)))
        repository.deleteActionItem(two.actionItemId)
        assertEquals(listOf(one.actionItemId), repository.observeActionItems("a").first().map { it.actionItemId })
    }

    @Test
    fun failuresAreCountedUntilTheNextRequest() = runTest {
        note("a")
        repository.markRequested("a")

        assertEquals(1, repository.addTransientFailure("a"))
        assertEquals(2, repository.addTransientFailure("a"))
        repository.fail("a", "busy")
        assertEquals(ActionItemStatus.FAILED, notes.getVoiceNote("a")?.actionItemStatus)
        repository.markRequested("a")
        assertEquals(0, notes.getVoiceNote("a")?.actionItemTransientFailures)
        assertEquals(ActionItemStatus.PENDING, notes.getVoiceNote("a")?.actionItemStatus)
    }
}
