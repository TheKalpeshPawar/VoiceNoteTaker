package com.thekalpeshpawar.recap.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thekalpeshpawar.recap.core.database.dao.ActionItemDao
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.ActionItemEntity
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActionItemDaoTest {

    private lateinit var database: RecapDatabase
    private lateinit var voiceNotes: VoiceNoteDao
    private lateinit var dao: ActionItemDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RecapDatabase::class.java,
        ).build()
        voiceNotes = database.voiceNoteDao()
        dao = database.actionItemDao()
    }

    @After
    fun tearDown() = database.close()

    private fun item(id: String, note: String, position: Int, due: String? = null, done: Boolean = false) =
        ActionItemEntity(id, note, position, "Task $id", "Me", due, done)

    private suspend fun twoNotes() {
        voiceNotes.insertVoiceNote(testVoiceNoteEntity("older", title = "Older note", createdAt = OCT_16_0930))
        voiceNotes.insertVoiceNote(testVoiceNoteEntity("newer", title = "Newer note", createdAt = OCT_17_1405))
    }

    @Test
    fun todoOrderPutsUndatedFirstThenEarliestDate() = runTest {
        twoNotes()
        dao.insertAll(
            listOf(
                item("a", "older", 0, due = "2026-10-20"),
                item("b", "older", 1),
                item("c", "newer", 0, due = "2026-10-18"),
                item("d", "newer", 1),
            )
        )

        val rows = dao.observeAllWithNote().first()

        assertEquals(listOf("d", "b", "c", "a"), rows.map { it.actionItemId })
        assertEquals("Newer note", rows.first().noteTitle)
    }

    @Test
    fun replaceSwapsOnlyThatNotesItemsAndMarksThemReady() = runTest {
        twoNotes()
        dao.insertAll(listOf(item("a", "older", 0, done = true), item("b", "newer", 0)))
        dao.requestActionItems("older", updatedAt = 5)
        dao.incrementTransientFailures("older")

        dao.replace("older", listOf(item("x", "older", 0), item("y", "older", 1)), updatedAt = 9)

        assertEquals(listOf("x", "y"), dao.observeForRecording("older").first().map { it.actionItemId })
        assertEquals(listOf("b"), dao.observeForRecording("newer").first().map { it.actionItemId })
        val note = voiceNotes.getVoiceNote("older")!!
        assertEquals(ActionItemStatus.READY, note.actionItemStatus)
        assertEquals(0, note.actionItemTransientFailures)
    }

    @Test
    fun deletingANoteDeletesItsItems() = runTest {
        twoNotes()
        dao.insertAll(listOf(item("a", "older", 0), item("b", "newer", 0)))

        voiceNotes.deleteVoiceNote("older")

        assertEquals(listOf("b"), dao.observeAllWithNote().first().map { it.actionItemId })
    }

    @Test
    fun tickEditAndDeleteChangeOneItem() = runTest {
        twoNotes()
        dao.insertAll(listOf(item("a", "older", 0), item("b", "older", 1)))

        dao.setDone("a", true)
        dao.update("b", "New text", "2026-10-30")
        val afterEdit = dao.observeForRecording("older").first()
        dao.delete("a")

        assertTrue(afterEdit.first { it.actionItemId == "a" }.done)
        assertEquals("New text", afterEdit.first { it.actionItemId == "b" }.task)
        assertEquals("2026-10-30", afterEdit.first { it.actionItemId == "b" }.dueDate)
        assertEquals(listOf("b"), dao.observeForRecording("older").first().map { it.actionItemId })
    }

    @Test
    fun dueCountSkipsDoneAndOtherDays() = runTest {
        twoNotes()
        dao.insertAll(
            listOf(
                item("a", "older", 0, due = "2026-10-18"),
                item("b", "newer", 0, due = "2026-10-18"),
                item("c", "newer", 1, due = "2026-10-18", done = true),
                item("d", "newer", 2, due = "2026-10-19"),
            )
        )

        assertEquals(2, dao.countUndoneDueOn("2026-10-18"))
        assertEquals("Task b", dao.firstUndoneDueOn("2026-10-18"))
        assertEquals(0, dao.countUndoneDueOn("2026-10-21"))
        assertNull(dao.firstUndoneDueOn("2026-10-21"))
    }

    @Test
    fun requestFailAndCountTrackTheRun() = runTest {
        twoNotes()

        dao.requestActionItems("older", updatedAt = 1)
        dao.incrementTransientFailures("older")
        dao.incrementTransientFailures("older")
        assertEquals(2, dao.transientFailures("older"))
        dao.fail("older", "busy", updatedAt = 2)
        val failed = voiceNotes.getVoiceNote("older")!!
        dao.requestActionItems("older", updatedAt = 3)
        val again = voiceNotes.getVoiceNote("older")!!

        assertEquals(ActionItemStatus.FAILED, failed.actionItemStatus)
        assertEquals("busy", failed.actionItemFailureReason)
        assertEquals(ActionItemStatus.PENDING, again.actionItemStatus)
        assertEquals(0, again.actionItemTransientFailures)
        assertNull(again.actionItemFailureReason)
    }
}
