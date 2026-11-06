package com.thekalpeshpawar.recap.core.data.repository.impl

import com.thekalpeshpawar.recap.core.data.repository.FakeVoiceNoteDao
import com.thekalpeshpawar.recap.core.data.repository.OCT_17_1405
import com.thekalpeshpawar.recap.core.data.repository.OCT_18_0815
import com.thekalpeshpawar.recap.core.data.repository.newerPendingNote
import com.thekalpeshpawar.recap.core.data.repository.olderReadyNote
import com.thekalpeshpawar.recap.core.data.repository.recordingInProgress
import com.thekalpeshpawar.recap.core.data.repository.testVoiceNoteEntity
import com.thekalpeshpawar.recap.core.data.repository.testWaveform
import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant


class OfflineVoiceNoteRepositoryImplTest {

    val testRecordingId = "test-id"
    val testModel = "test-model"
    val testRecordingPath = "/recordings/test-id.m4a"

    val testDuration = 95.seconds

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
        voiceNoteRepository.createVoiceNote(
            recordingId = testRecordingId,
            processingModel = testModel,
            audioPath = testRecordingPath
        )

        val fetchedNote = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

        // THEN
        assertNotNull(fetchedNote)

        assertEquals(testRecordingId, fetchedNote.recordingId)
        assertEquals(testRecordingPath, fetchedNote.audioPath)
        assertEquals(ProcessingStatus.RECORDING, fetchedNote.processingStatus)
        assertEquals(clock.now().toEpochMilliseconds(), fetchedNote.createdAt.toEpochMilliseconds())

    }
    @Test
    fun `OfflineVoiceNoteRepository saves a recording voice note`() = runTest {

        // Given
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        // WHEN
        voiceNoteRepository.createVoiceNote(
            recordingId = testRecordingId,
            processingModel = testModel,
            audioPath = testRecordingPath
        )

        val preSaveFetchedNote = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

        assertNotNull(preSaveFetchedNote)
        assertEquals(ProcessingStatus.RECORDING, preSaveFetchedNote.processingStatus)
        assertEquals(testRecordingPath, preSaveFetchedNote.audioPath)

        voiceNoteRepository.finishVoiceNote(
            recordingId = testRecordingId,
            duration = testDuration,
            waveform = testWaveform.map {
                it.toInt()
            }
        )

        val fetchedNote = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

        // THEN
        assertNotNull(fetchedNote)
        assertEquals(ProcessingStatus.PENDING, fetchedNote.processingStatus)
        assertEquals(testDuration, fetchedNote.duration)
        assertEquals(testRecordingPath, fetchedNote.audioPath)
        assertEquals(testWaveform.map { it.toInt() }, fetchedNote.waveform)
    }

    @Test
    fun `OfflineVoiceNoteRepository does not finish a voice note that is no longer recording`() = runTest {

        // GIVEN
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        voiceNoteRepository.createVoiceNote(
            recordingId = testRecordingId,
            processingModel = testModel,
            audioPath = testRecordingPath
        )
        voiceNoteRepository.updateStatus(testRecordingId, ProcessingStatus.PENDING)

        // WHEN
        voiceNoteRepository.finishVoiceNote(
            recordingId = testRecordingId,
            duration = testDuration,
            waveform = testWaveform.map { it.toInt() }
        )

        val fetchedNote = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

        // THEN
        assertNotNull(fetchedNote)
        assertEquals(ProcessingStatus.PENDING, fetchedNote.processingStatus)
        assertEquals(Duration.ZERO, fetchedNote.duration)
        assertTrue(fetchedNote.waveform.isEmpty())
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
        voiceNoteRepository.createVoiceNote(
            recordingId = testRecordingId,
            processingModel = testModel,
            audioPath = testRecordingPath
        )
        val note = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

        voiceNoteRepository.renameVoiceNote(
            testRecordingId,
            testName
        )

        val renamedNote = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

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

        voiceNoteRepository.createVoiceNote(
            recordingId = testRecordingId,
            processingModel = testModel,
            audioPath = testRecordingPath
        )
        val cardsWhileRecording = voiceNoteRepository.observeCards().first()

        // WHEN
        movingClock.current = Instant.parse("2026-10-18T09:15:00Z")
        voiceNoteRepository.updateStatus(testRecordingId, ProcessingStatus.PENDING)

        val cardsAfterStop = voiceNoteRepository.observeCards().first()
        val updatedNote = voiceNoteRepository.observeVoiceCard(testRecordingId).first()

        // THEN
        assertTrue(cardsWhileRecording.isEmpty())

        assertEquals(1, cardsAfterStop.size)
        assertEquals(testRecordingId, cardsAfterStop[0].recordingId)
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

    @Test
    fun `OfflineVoiceNoteRepositoryImpl fails only recordings interrupted before the cut-off`() = runTest {

        // GIVEN
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        val interrupted = testVoiceNoteEntity(
            recordingId = "interrupted",
            createdAt = OCT_17_1405,
            durationMs = 0L,
            waveform = null,
            processingStatus = ProcessingStatus.RECORDING,
        )
        val interruptedWithoutAudio = testVoiceNoteEntity(
            recordingId = "interrupted-no-audio",
            createdAt = OCT_17_1405,
            audioPath = null,
            processingStatus = ProcessingStatus.RECORDING,
        )

        dao.insertVoiceNote(interrupted)
        dao.insertVoiceNote(interruptedWithoutAudio)
        dao.insertVoiceNote(recordingInProgress)
        dao.insertVoiceNote(olderReadyNote)

        // WHEN
        val audioPaths = voiceNoteRepository.failInterruptedRecordings(
            startedBefore = Instant.fromEpochMilliseconds(OCT_18_0815)
        )

        // THEN
        assertEquals(listOf("recordings/interrupted.m4a"), audioPaths)

        val failed = voiceNoteRepository.observeVoiceCard(interrupted.recordingId).first()
        assertNotNull(failed)
        assertEquals(ProcessingStatus.FAILED, failed.processingStatus)
        assertEquals(FailureReasons.RECORDING_INTERRUPTED, failed.failureReason)
        assertEquals(clock.now(), failed.updatedAt)

        val failedWithoutAudio = voiceNoteRepository.observeVoiceCard(interruptedWithoutAudio.recordingId).first()
        assertEquals(ProcessingStatus.FAILED, failedWithoutAudio?.processingStatus)

        val current = voiceNoteRepository.observeVoiceCard(recordingInProgress.recordingId).first()
        assertEquals(ProcessingStatus.RECORDING, current?.processingStatus)
        assertNull(current?.failureReason)

        val ready = voiceNoteRepository.observeVoiceCard(olderReadyNote.recordingId).first()
        assertEquals(ProcessingStatus.READY, ready?.processingStatus)
        assertNull(ready?.failureReason)
    }

    @Test
    fun `OfflineVoiceNoteRepositoryImpl fails only the given voice note with its reason`() = runTest {

        // GIVEN
        val dao = FakeVoiceNoteDao()

        val voiceNoteRepository = OfflineVoiceNoteRepositoryImpl(
            clock = clock,
            voiceNoteDao = dao
        )

        dao.insertVoiceNote(recordingInProgress)
        dao.insertVoiceNote(olderReadyNote)

        // WHEN
        voiceNoteRepository.failVoiceNote(
            recordingId = recordingInProgress.recordingId,
            reason = FailureReasons.RECORDING_NOT_SAVED
        )
        voiceNoteRepository.failVoiceNote(
            recordingId = "id-that-does-not-exist",
            reason = FailureReasons.RECORDING_NOT_SAVED
        )

        // THEN
        val failed = voiceNoteRepository.observeVoiceCard(recordingInProgress.recordingId).first()
        assertNotNull(failed)
        assertEquals(ProcessingStatus.FAILED, failed.processingStatus)
        assertEquals(FailureReasons.RECORDING_NOT_SAVED, failed.failureReason)
        assertEquals(clock.now(), failed.updatedAt)
        assertEquals("recordings/${recordingInProgress.recordingId}.m4a", failed.audioPath)

        val other = voiceNoteRepository.observeVoiceCard(olderReadyNote.recordingId).first()
        assertEquals(ProcessingStatus.READY, other?.processingStatus)
        assertNull(other?.failureReason)
    }

    @Test
    fun `processing result keeps a renamed title and stamps the update time`() = runTest {
        // GIVEN
        val dao = FakeVoiceNoteDao()
        val repository = OfflineVoiceNoteRepositoryImpl(clock = clock, voiceNoteDao = dao)
        dao.insertVoiceNote(
            testVoiceNoteEntity(
                recordingId = testRecordingId,
                title = "My title",
                titleEditedByUser = true,
                processingStatus = ProcessingStatus.PROCESSING,
                processingJob = ProcessingJob.FULL,
            )
        )

        // WHEN
        repository.saveProcessingResult(testRecordingId, "Spoken words", "Gemini title", "A summary.")

        // THEN
        val note = repository.getVoiceNote(testRecordingId)
        assertNotNull(note)
        assertEquals("My title", note.title)
        assertEquals("Spoken words", note.transcript)
        assertEquals(ProcessingStatus.READY, note.processingStatus)
        assertNull(note.processingJob)
        assertEquals(clock.now(), note.updatedAt)
    }

    @Test
    fun `addTransientFailure returns the new count`() = runTest {
        // GIVEN
        val dao = FakeVoiceNoteDao()
        val repository = OfflineVoiceNoteRepositoryImpl(clock = clock, voiceNoteDao = dao)
        dao.insertVoiceNote(testVoiceNoteEntity(recordingId = testRecordingId))

        // WHEN / THEN
        assertEquals(1, repository.addTransientFailure(testRecordingId))
        assertEquals(2, repository.addTransientFailure(testRecordingId))
    }

    @Test
    fun `addTransientFailure returns zero for a note that is gone`() = runTest {
        val repository = OfflineVoiceNoteRepositoryImpl(clock = clock, voiceNoteDao = FakeVoiceNoteDao())

        assertEquals(0, repository.addTransientFailure("missing"))
    }

    @Test
    fun `saved upload expiry comes back as the same instant`() = runTest {
        // GIVEN
        val dao = FakeVoiceNoteDao()
        val repository = OfflineVoiceNoteRepositoryImpl(clock = clock, voiceNoteDao = dao)
        dao.insertVoiceNote(testVoiceNoteEntity(recordingId = testRecordingId))
        val expiresAt = Instant.parse("2026-10-20T09:05:00Z")

        // WHEN
        repository.saveUpload(testRecordingId, "files/test-uri", expiresAt)

        // THEN
        val note = repository.getVoiceNote(testRecordingId)
        assertEquals("files/test-uri", note?.remoteFileUri)
        assertEquals(expiresAt, note?.remoteFileExpiresAt)

        // WHEN
        repository.clearUpload(testRecordingId)

        // THEN
        assertNull(repository.getVoiceNote(testRecordingId)?.remoteFileUri)
        assertNull(repository.getVoiceNote(testRecordingId)?.remoteFileExpiresAt)
    }

    @Test
    fun `requesting processing after a failure starts a fresh pending run`() = runTest {
        // GIVEN
        val dao = FakeVoiceNoteDao()
        val repository = OfflineVoiceNoteRepositoryImpl(clock = clock, voiceNoteDao = dao)
        dao.insertVoiceNote(
            testVoiceNoteEntity(
                recordingId = testRecordingId,
                processingStatus = ProcessingStatus.FAILED,
                failureReason = "API_ERROR",
                transientFailures = 5,
            )
        )

        // WHEN
        repository.requestProcessing(testRecordingId, ProcessingJob.FULL)

        // THEN
        val note = repository.getVoiceNote(testRecordingId)
        assertEquals(ProcessingStatus.PENDING, note?.processingStatus)
        assertEquals(ProcessingJob.FULL, note?.processingJob)
        assertNull(note?.failureReason)
        assertEquals(0, note?.transientFailures)
    }

    @Test
    fun `waiting for a key is listed and processing clears it`() = runTest {
        // GIVEN
        val dao = FakeVoiceNoteDao()
        val repository = OfflineVoiceNoteRepositoryImpl(clock = clock, voiceNoteDao = dao)
        dao.insertVoiceNote(testVoiceNoteEntity(recordingId = "no-key", processingStatus = ProcessingStatus.PENDING))
        dao.insertVoiceNote(testVoiceNoteEntity(recordingId = "limited", processingStatus = ProcessingStatus.PENDING))

        // WHEN
        repository.setWaiting("no-key", WaitingReason.NO_API_KEY, null)
        repository.setWaiting("limited", WaitingReason.RATE_LIMITED, "gemini-3.8-flash")

        // THEN
        assertEquals(listOf("no-key"), repository.idsWaitingForKey())

        // WHEN
        repository.markProcessing("no-key")

        // THEN
        assertEquals(emptyList(), repository.idsWaitingForKey())
        assertEquals(ProcessingStatus.PROCESSING, repository.getVoiceNote("no-key")?.processingStatus)
    }

    private class MovingClock(var current: Instant) : Clock {
        override fun now(): Instant = current
    }

}