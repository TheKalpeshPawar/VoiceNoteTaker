package com.thekalpeshpawar.recap.core.data.repository.impl

import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteCardRow
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant


class OfflineVoiceNoteRepositoryImplMockTest {

    private val now = Instant.parse("2026-10-19T08:15:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val recordingId = "test-id"
    private val model = "test-model"
    private val recordingPath = "/recordings/test-id.m4a"

    private val dao: VoiceNoteDao = mock()
    private val repository = OfflineVoiceNoteRepositoryImpl(
        clock,
        dao
    )

    @Test
    fun `createVoiceNote inserts a recording row`() = runTest {

        // WHEN

        repository.createVoiceNote(
            recordingId = recordingId,
            processingModel = model,
            audioPath = recordingPath
        )

        //THEN
        val captor = argumentCaptor<VoiceNoteEntity>()
        verify(dao).insertVoiceNote(captor.capture())
        val inserted = captor.firstValue

        assertEquals(recordingId, inserted.recordingId)
        assertEquals(recordingPath, inserted.audioPath)
        assertEquals(ProcessingStatus.RECORDING, inserted.processingStatus)
        assertEquals(ActionItemStatus.NONE, inserted.actionItemStatus)
        assertEquals(model, inserted.processingModel)
        assertEquals(now.toEpochMilliseconds(), inserted.createdAt)
    }

    @Test
    fun `observeCards maps dao rows to cards`() = runTest {
        // GIVEN

        val row = VoiceNoteCardRow(
            recordingId = recordingId,
            title = "Sprint review",
            createdAt = now.toEpochMilliseconds(),
            durationMs = 95_000L,
            waveform = byteArrayOf(10, 50, 100),
            audioPath = recordingPath,
            processingStatus = ProcessingStatus.READY,
            waitingReason = null,
        )

        whenever(dao.observeVoiceNoteCardRow()).thenReturn(flowOf(listOf(row)))

        // WHEN
        val card = repository.observeCards().first().single()

        //THEN
        assertEquals(recordingId, card.recordingId)
        assertEquals(recordingPath, card.audioPath)
        assertEquals(now, card.createdAt)
        assertEquals(95_000.milliseconds, card.duration)
        assertEquals(listOf(10, 50, 100), card.waveform)
    }


    @Test
    fun `delete calls the dao once with the same id`() = runTest {

        repository.delete("note-1")

        verify(dao).deleteVoiceNote("note-1")
        verifyNoMoreInteractions(dao)
    }
}