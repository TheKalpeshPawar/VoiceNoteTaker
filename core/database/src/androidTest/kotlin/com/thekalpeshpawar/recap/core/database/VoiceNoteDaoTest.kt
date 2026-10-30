package com.thekalpeshpawar.recap.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


class VoiceNoteDaoTest {

    lateinit var mockDB: RecapDatabase
    lateinit var dao: VoiceNoteDao

    @Before
    fun setUp() {
        mockDB = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            RecapDatabase::class.java
        ).build()

        dao = mockDB.voiceNoteDao()
    }

    @After
    fun tearDown() {
        mockDB.close()
    }

    @Test
    fun voiceNoteDaoInsertsAndRetrievesVoiceNote() = runTest {
        // GIVEN
        val notes = listOf(
            olderReadyNote,
            newerPendingNote,
            recordingInProgress,
        )

        // WHEN
        dao.insertVoiceNote(notes[0])
        dao.insertVoiceNote(notes[1])
        dao.insertVoiceNote(notes[2])

        val savedRecordings = dao.observeVoiceNoteCardRow()
            .first()
        val pendingNote = dao.getVoiceNote(newerPendingNote.recordingId)

        // THEN
        assertEquals(2, savedRecordings.size)
        assertEquals(notes[0].recordingId, savedRecordings[1].recordingId)
        assertEquals(notes[1].recordingId, savedRecordings[0].recordingId)
        assertEquals(notes[1].recordingId, pendingNote?.recordingId)
    }

    @Test
    fun voiceNoteDaoFinishesAndUpdatesStatusOfRecording() = runTest {

        // GIVEN
        val note = recordingInProgress
        val updateTime = note.createdAt + 60.minutes.inWholeMilliseconds
        val waveForm = testWaveform
        val testDuration = 100.seconds

        // WHEN
        dao.insertVoiceNote(note)
        val inserted = dao.getVoiceNote(note.recordingId)

        // THEN
        assertEquals(ProcessingStatus.RECORDING, inserted?.processingStatus)

        //WHEN
        dao.finishVoiceNote(
            recordingId = note.recordingId,
            waveform = waveForm,
            updatedAt = updateTime,
            durationMs = testDuration.inWholeMilliseconds
        )
        val finished = dao.getVoiceNote(note.recordingId)

        // THEN
        assertEquals(ProcessingStatus.PENDING, finished?.processingStatus)
        assertEquals(testDuration.inWholeMilliseconds, finished?.durationMs)
        assertEquals(updateTime, finished?.updatedAt)
        assertContentEquals(testWaveform, finished?.waveform)
    }

    @Test
    fun voiceNoteDaoDoesNotFinishANoteThatIsNotRecording() = runTest {

        // GIVEN
        val note = olderReadyNote
        dao.insertVoiceNote(note)

        // WHEN
        dao.finishVoiceNote(
            recordingId = note.recordingId,
            durationMs = 5.seconds.inWholeMilliseconds,
            waveform = ByteArray(64),
            updatedAt = note.updatedAt + 60.minutes.inWholeMilliseconds
        )
        val unchanged = dao.getVoiceNote(note.recordingId)

        // THEN
        assertEquals(ProcessingStatus.READY, unchanged?.processingStatus)
        assertEquals(note.durationMs, unchanged?.durationMs)
        assertEquals(note.updatedAt, unchanged?.updatedAt)
        assertContentEquals(note.waveform, unchanged?.waveform)
    }

    @Test
    fun voiceNoteDaoRenamesCorrectly() = runTest {
        // GIVEN
        val note = olderReadyNote

        val updateTime = note.createdAt + 60.minutes.inWholeMilliseconds
        val newName = "renamed_old_note";

        // WHEN
        dao.insertVoiceNote(note)
        dao.renameVoiceNote(note.recordingId, newName, updateTime)

        // THEN
        val renamedNote = dao.getVoiceNote(note.recordingId)

        assertEquals(newName, renamedNote?.title)
        assertTrue(renamedNote?.titleEditedByUser?:false)
        assertEquals(updateTime, renamedNote.updatedAt)
    }

    @Test
    fun updatingStatusChangesNoteStatus() = runTest {
        // GIVEN
        val notes = listOf(
            newerPendingNote,
            recordingInProgress
        )

        // WHEN
        dao.insertVoiceNote(notes[0])
        dao.insertVoiceNote(notes[1])


        dao.updateVoiceNoteStatus(
            notes[0].recordingId,
            ProcessingStatus.PROCESSING,
            notes[0].createdAt + 10.seconds.inWholeMilliseconds
        )
        // THEN
        val processingPendingNote = dao.getVoiceNote(notes[0].recordingId)

        assertEquals(ProcessingStatus.PROCESSING, processingPendingNote?.processingStatus)

        // WHEN
        dao.updateVoiceNoteStatus(
            notes[0].recordingId,
            ProcessingStatus.READY,
            notes[0].createdAt + 30.seconds.inWholeMilliseconds
        )
        // THEN
        val readPendingNote = dao.getVoiceNote(notes[0].recordingId)

        assertEquals(ProcessingStatus.READY, readPendingNote?.processingStatus)

        // WHEN
        dao.updateVoiceNoteStatus(
            notes[1].recordingId,
            ProcessingStatus.PROCESSING,
            notes[1].createdAt + 10.seconds.inWholeMilliseconds
        )
        // THEN
        val processingRecordingNote = dao.getVoiceNote(notes[1].recordingId)

        assertEquals(ProcessingStatus.PROCESSING, processingRecordingNote?.processingStatus)
    }

    @Test
    fun interruptedAudioPathsCoverOnlyRecordingsBeforeTheCutOffWithAPath() = runTest {

        // GIVEN
        insertInterruptionScenario()

        // WHEN
        val audioPaths = dao.getInterruptedAudioPaths(startedBefore = OCT_18_0815)

        // THEN
        assertEquals(listOf("recordings/interrupted.m4a"), audioPaths)
    }

    @Test
    fun failingInterruptedVoiceNotesChangesOnlyRecordingsBeforeTheCutOff() = runTest {

        // GIVEN
        insertInterruptionScenario()
        val updateTime = OCT_18_0815 + 1.minutes.inWholeMilliseconds

        // WHEN
        dao.failInterruptedVoiceNotes(
            startedBefore = OCT_18_0815,
            reason = FailureReasons.RECORDING_INTERRUPTED,
            updatedAt = updateTime
        )

        // THEN
        val failed = dao.getVoiceNote("interrupted")
        assertEquals(ProcessingStatus.FAILED, failed?.processingStatus)
        assertEquals(FailureReasons.RECORDING_INTERRUPTED, failed?.failureReason)
        assertEquals(updateTime, failed?.updatedAt)

        assertEquals(ProcessingStatus.FAILED, dao.getVoiceNote("interrupted-no-audio")?.processingStatus)

        val current = dao.getVoiceNote(recordingInProgress.recordingId)
        assertEquals(ProcessingStatus.RECORDING, current?.processingStatus)
        assertNull(current?.failureReason)

        val ready = dao.getVoiceNote(olderReadyNote.recordingId)
        assertEquals(ProcessingStatus.READY, ready?.processingStatus)
        assertNull(ready?.failureReason)
    }

    @Test
    fun failingAVoiceNoteSetsFailedWithItsReasonAndKeepsOtherNotes() = runTest {

        // GIVEN
        dao.insertVoiceNote(recordingInProgress)
        dao.insertVoiceNote(olderReadyNote)
        val updateTime = OCT_18_0815 + 1.minutes.inWholeMilliseconds

        // WHEN
        dao.failVoiceNote(
            id = recordingInProgress.recordingId,
            reason = FailureReasons.RECORDING_NOT_SAVED,
            updatedAt = updateTime
        )

        // THEN
        val failed = dao.getVoiceNote(recordingInProgress.recordingId)
        assertEquals(ProcessingStatus.FAILED, failed?.processingStatus)
        assertEquals(FailureReasons.RECORDING_NOT_SAVED, failed?.failureReason)
        assertEquals(updateTime, failed?.updatedAt)
        assertEquals(recordingInProgress.audioPath, failed?.audioPath)

        val other = dao.getVoiceNote(olderReadyNote.recordingId)
        assertEquals(ProcessingStatus.READY, other?.processingStatus)
        assertNull(other?.failureReason)
        assertEquals(olderReadyNote.updatedAt, other?.updatedAt)
    }

    @Test
    fun deletingAVoiceNoteRemovesIt() = runTest {
        // GIVEN
        val note = olderReadyNote

        // WHEN
        dao.insertVoiceNote(note)

        //THEN
        assertEquals(note.recordingId,dao.getVoiceNote(note.recordingId)?.recordingId)

        // WHEN
        dao.deleteVoiceNote(note.recordingId)

        // THEN
        assertNull(dao.getVoiceNote(note.recordingId))
    }

    private suspend fun insertInterruptionScenario() {
        dao.insertVoiceNote(
            testVoiceNoteEntity(
                recordingId = "interrupted",
                createdAt = OCT_17_1405,
                durationMs = 0L,
                waveform = null,
                processingStatus = ProcessingStatus.RECORDING,
            )
        )
        dao.insertVoiceNote(
            testVoiceNoteEntity(
                recordingId = "interrupted-no-audio",
                createdAt = OCT_17_1405,
                audioPath = null,
                processingStatus = ProcessingStatus.RECORDING,
            )
        )
        dao.insertVoiceNote(recordingInProgress)
        dao.insertVoiceNote(olderReadyNote)
    }

}
