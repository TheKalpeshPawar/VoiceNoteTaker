package com.thekalpeshpawar.recap.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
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


private const val UPDATED_AT = 1_792_400_000_000L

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

    @Test
    fun processingResultReplacesAnUnrenamedTitleAndKeepsARenamedOne() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("placeholder"))
        dao.insertVoiceNote(processingNote("renamed", title = "My title", titleEditedByUser = true))

        // WHEN
        listOf("placeholder", "renamed").forEach { id ->
            dao.saveProcessingResult(id, "Spoken words", "Gemini title", "A short summary.", UPDATED_AT)
        }

        // THEN
        val placeholder = dao.getVoiceNote("placeholder")
        val renamed = dao.getVoiceNote("renamed")
        assertEquals("Gemini title", placeholder?.title)
        assertEquals("My title", renamed?.title)
        listOf(placeholder, renamed).forEach { note ->
            assertEquals(ProcessingStatus.READY, note?.processingStatus)
            assertEquals("Spoken words", note?.transcript)
            assertEquals("A short summary.", note?.summary)
            assertEquals(UPDATED_AT, note?.updatedAt)
        }
    }

    @Test
    fun processingResultClearsJobWaitingAndFailureAndResetsTheCounter() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("busy"))

        // WHEN
        dao.saveProcessingResult("busy", "Spoken words", "Title", null, UPDATED_AT)

        // THEN
        val note = dao.getVoiceNote("busy")
        assertNull(note?.processingJob)
        assertNull(note?.waitingReason)
        assertNull(note?.waitingModel)
        assertNull(note?.failureReason)
        assertEquals(0, note?.transientFailures)
        assertNull(note?.summary)
    }

    @Test
    fun summaryResultKeepsTheTranscriptAndARenamedTitle() = runTest {
        // GIVEN
        dao.insertVoiceNote(
            processingNote("summary", title = "My title", titleEditedByUser = true, transcript = "Old transcript")
        )

        // WHEN
        dao.saveSummary("summary", "Gemini title", "New summary.", UPDATED_AT)

        // THEN
        val note = dao.getVoiceNote("summary")
        assertEquals("Old transcript", note?.transcript)
        assertEquals("My title", note?.title)
        assertEquals("New summary.", note?.summary)
        assertEquals(ProcessingStatus.READY, note?.processingStatus)
        assertNull(note?.processingJob)
    }

    @Test
    fun requestingProcessingStartsAFreshPendingRun() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("retry", processingStatus = ProcessingStatus.FAILED))

        // WHEN
        dao.requestProcessing("retry", ProcessingJob.SUMMARY, UPDATED_AT)

        // THEN
        val note = dao.getVoiceNote("retry")
        assertEquals(ProcessingStatus.PENDING, note?.processingStatus)
        assertEquals(ProcessingJob.SUMMARY, note?.processingJob)
        assertEquals(0, note?.transientFailures)
        assertNull(note?.waitingReason)
        assertNull(note?.waitingModel)
        assertNull(note?.failureReason)
        assertEquals(UPDATED_AT, note?.updatedAt)
    }

    @Test
    fun transientFailuresCountUp() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("count", transientFailures = 0))

        // WHEN
        dao.incrementTransientFailures("count", UPDATED_AT)
        dao.incrementTransientFailures("count", UPDATED_AT)

        // THEN
        val note = dao.getVoiceNote("count")
        assertEquals(2, note?.transientFailures)
        assertEquals(ProcessingStatus.PENDING, note?.processingStatus)
    }

    @Test
    fun waitingIsStoredAndMarkingProcessingClearsIt() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("wait"))

        // WHEN
        dao.setWaiting("wait", WaitingReason.RATE_LIMITED, "gemini-3.8-flash", UPDATED_AT)

        // THEN
        val waiting = dao.getVoiceNote("wait")
        assertEquals(ProcessingStatus.PENDING, waiting?.processingStatus)
        assertEquals(WaitingReason.RATE_LIMITED, waiting?.waitingReason)
        assertEquals("gemini-3.8-flash", waiting?.waitingModel)

        // WHEN
        dao.markProcessing("wait", UPDATED_AT)

        // THEN
        val processing = dao.getVoiceNote("wait")
        assertEquals(ProcessingStatus.PROCESSING, processing?.processingStatus)
        assertNull(processing?.waitingReason)
        assertNull(processing?.waitingModel)
    }

    @Test
    fun uploadIsSavedAndCleared() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("upload"))

        // WHEN
        dao.saveUpload("upload", "files/test-uri", OCT_18_0815, UPDATED_AT)

        // THEN
        val saved = dao.getVoiceNote("upload")
        assertEquals("files/test-uri", saved?.remoteFileUri)
        assertEquals(OCT_18_0815, saved?.remoteFileExpiresAt)

        // WHEN
        dao.clearUpload("upload", UPDATED_AT)

        // THEN
        val cleared = dao.getVoiceNote("upload")
        assertNull(cleared?.remoteFileUri)
        assertNull(cleared?.remoteFileExpiresAt)
    }

    @Test
    fun idsWaitingForKeyAreOnlyTheNotesWaitingForAKey() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("no-key-1", waitingReason = WaitingReason.NO_API_KEY))
        dao.insertVoiceNote(processingNote("no-key-2", waitingReason = WaitingReason.NO_API_KEY))
        dao.insertVoiceNote(processingNote("rate-limited", waitingReason = WaitingReason.RATE_LIMITED))
        dao.insertVoiceNote(olderReadyNote)

        // WHEN
        val ids = dao.idsWaitingForKey()

        // THEN
        assertEquals(setOf("no-key-1", "no-key-2"), ids.toSet())
    }

    @Test
    fun failingAVoiceNoteClearsItsJob() = runTest {
        // GIVEN
        dao.insertVoiceNote(processingNote("fail", processingJob = ProcessingJob.SUMMARY))

        // WHEN
        dao.failVoiceNote("fail", "API_ERROR", UPDATED_AT)

        // THEN
        val note = dao.getVoiceNote("fail")
        assertEquals(ProcessingStatus.FAILED, note?.processingStatus)
        assertNull(note?.processingJob)
    }

    private fun processingNote(
        id: String,
        title: String = "Recording_2026-10-18_08:15:00",
        titleEditedByUser: Boolean = false,
        processingStatus: ProcessingStatus = ProcessingStatus.PROCESSING,
        processingJob: ProcessingJob? = ProcessingJob.FULL,
        waitingReason: WaitingReason? = WaitingReason.RATE_LIMITED,
        transientFailures: Int = 3,
        transcript: String? = null,
    ) = testVoiceNoteEntity(
        recordingId = id,
        title = title,
        titleEditedByUser = titleEditedByUser,
        processingStatus = processingStatus,
        processingJob = processingJob,
        failureReason = "OLD_FAILURE",
        waitingReason = waitingReason,
        waitingModel = "gemini-3.5-flash-lite",
        transientFailures = transientFailures,
        transcript = transcript,
        summary = null,
    )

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
