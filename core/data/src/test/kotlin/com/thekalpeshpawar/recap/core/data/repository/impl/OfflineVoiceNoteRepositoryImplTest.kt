package com.thekalpeshpawar.recap.core.data.repository.impl

import com.thekalpeshpawar.recap.core.data.repository.FakeVoiceNoteDao
import com.thekalpeshpawar.recap.core.data.repository.newerPendingNote
import com.thekalpeshpawar.recap.core.data.repository.olderReadyNote
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class OfflineVoiceNoteRepositoryImplTest {

    val model = "test-model"
    val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-10-18T09:05:00Z")
    }

    @Test
    fun `OfflineVoiceNoteRepository creates a voice note`() = runTest {

        // Given
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        // WHEN
        val newId = voiceNoteRepository.createVoiceNote(model)
        val fetchedNote = voiceNoteRepository.observeVoiceCard(newId).first()

        // THEN
        assertNotNull(fetchedNote)

        assertEquals(newId, fetchedNote.recordingId)
        assertEquals(ProcessingStatus.RECORDING, fetchedNote.processingStatus)
        assertEquals(clock.now().toEpochMilliseconds(), fetchedNote.createdAt.toEpochMilliseconds())

    }

    @Test
    fun `OfflineVoiceRepositoryImpl renames a voice note correctly`() = runTest {

        // Given
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        val testName = "test-name"

        // WHEN
        val newId = voiceNoteRepository.createVoiceNote(model)
        val note = voiceNoteRepository.observeVoiceCard(newId).first()

        voiceNoteRepository.renameVoiceNote(
            newId,
            testName
        )

        val renamedNote = voiceNoteRepository.observeVoiceCard(newId).first()

        // THEN
        assertNotNull(note)
        assertNotNull(renamedNote)
        assertEquals(note.recordingId, renamedNote.recordingId)
        assertNotEquals(note.title, renamedNote.title)
        assertTrue(renamedNote.titleEditedByUser)
    }

    @Test
    fun `OfflineVoiceNoteRepositoryImpl updates the status and shows the card once recording ends`() = runTest {

        // GIVEN
        val dao = FakeVoiceNoteDao()
        val movingClock = MovingClock(Instant.parse("2026-10-18T09:05:00Z"))

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = movingClock,
            voiceNoteDao = dao
        )

        val newId = voiceNoteRepository.createVoiceNote(model)
        val cardsWhileRecording = voiceNoteRepository.observeCards().first()

        // WHEN
        movingClock.current = Instant.parse("2026-10-18T09:15:00Z")
        voiceNoteRepository.updateStatus(newId, ProcessingStatus.PENDING)

        val cardsAfterStop = voiceNoteRepository.observeCards().first()
        val updatedNote = voiceNoteRepository.observeVoiceCard(newId).first()

        // THEN
        assertTrue(cardsWhileRecording.isEmpty())

        assertEquals(1, cardsAfterStop.size)
        assertEquals(newId, cardsAfterStop[0].recordingId)
        assertEquals(ProcessingStatus.PENDING, cardsAfterStop[0].processingStatus)

        assertEquals(ProcessingStatus.PENDING, updatedNote?.processingStatus)
        assertEquals(movingClock.current, updatedNote?.updatedAt)
        assertEquals(Instant.parse("2026-10-18T09:05:00Z"), updatedNote?.createdAt)
    }

    @Test
    fun `OfflineVoiceNoteRepositoryImpl deletes only the given voice note`() = runTest {

        // GIVEN
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        dao.insertVoiceNote(olderReadyNote)
        dao.insertVoiceNote(newerPendingNote)

        // WHEN
        voiceNoteRepository.delete(olderReadyNote.recordingId)
        voiceNoteRepository.delete("id-that-does-not-exist")

        val cards = voiceNoteRepository.observeCards().first()
        val deletedNote = voiceNoteRepository.observeVoiceCard(olderReadyNote.recordingId).first()

        // THEN
        assertNull(deletedNote)
        assertEquals(1, cards.size)
        assertEquals(newerPendingNote.recordingId, cards[0].recordingId)
    }

    private class MovingClock(var current: Instant) : Clock {
        override fun now(): Instant = current
    }

}