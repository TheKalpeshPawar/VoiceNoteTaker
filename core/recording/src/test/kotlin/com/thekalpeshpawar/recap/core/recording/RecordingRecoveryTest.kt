package com.thekalpeshpawar.recap.core.recording

import com.thekalpeshpawar.recap.core.model.FailureReasons
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RecordingRecoveryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val repository = FakeVoiceNoteRepository()

    private val startedBefore = Instant.parse("2026-11-05T10:00:00Z")

    private fun TestScope.recovery() = RecordingRecovery(
        voiceNoteRepository = repository,
        ioDispatcher = StandardTestDispatcher(testScheduler)
    )

    private fun createAudioFile(name: String): File = temporaryFolder.newFile(name)

    private fun addRow(
        id: String,
        file: File,
        createdAt: Instant,
        status: ProcessingStatus = ProcessingStatus.RECORDING
    ) {
        repository.rows[id] = FakeVoiceNoteRepository.Row(
            processingModel = null,
            audioPath = file.path,
            status = status,
            createdAt = createdAt,
        )
    }

    @Test
    fun `interrupted recording is failed and its file is deleted`() = runTest {
        val file = createAudioFile("old.m4a")
        addRow(id = "old", file = file, createdAt = startedBefore - 1.minutes)

        recovery().recovery(startedBefore)

        assertEquals(ProcessingStatus.FAILED, repository.rows["old"]?.status)
        assertEquals(FailureReasons.RECORDING_INTERRUPTED, repository.rows["old"]?.failureReason)
        assertFalse(file.exists())
    }

    @Test
    fun `recording started after the cut-off is left alone`() = runTest {
        val file = createAudioFile("new.m4a")
        addRow(id = "new", file = file, createdAt = startedBefore + 1.seconds)

        recovery().recovery(startedBefore)

        assertEquals(ProcessingStatus.RECORDING, repository.rows["new"]?.status)
        assertNull(repository.rows["new"]?.failureReason)
        assertTrue(file.exists())
    }

    @Test
    fun recordingStartedExactlyAtTheCutOff_isLeftAlone() = runTest {
        val file = createAudioFile("now.m4a")
        addRow(id = "now", file = file, createdAt = startedBefore)

        recovery().recovery(startedBefore)

        assertEquals(ProcessingStatus.RECORDING, repository.rows["now"]?.status)
        assertTrue(file.exists())
    }

    @Test
    fun finishedNote_isLeftAlone() = runTest {
        val file = createAudioFile("ready.m4a")
        addRow(id = "ready", file = file, createdAt = startedBefore - 1.minutes, status = ProcessingStatus.READY)

        recovery().recovery(startedBefore)

        assertEquals(ProcessingStatus.READY, repository.rows["ready"]?.status)
        assertNull(repository.rows["ready"]?.failureReason)
        assertTrue(file.exists())
    }

    @Test
    fun onlyTheInterruptedFileIsDeleted() = runTest {
        val oldFile = createAudioFile("old.m4a")
        val newFile = createAudioFile("new.m4a")
        val readyFile = createAudioFile("ready.m4a")
        addRow(id = "old", file = oldFile, createdAt = startedBefore - 1.minutes)
        addRow(id = "new", file = newFile, createdAt = startedBefore + 1.seconds)
        addRow(id = "ready", file = readyFile, createdAt = startedBefore - 1.minutes, status = ProcessingStatus.READY)

        recovery().recovery(startedBefore)

        assertFalse(oldFile.exists())
        assertTrue(newFile.exists())
        assertTrue(readyFile.exists())
    }

    @Test
    fun missingFile_doesNotStopRecovery() = runTest {
        val missing = File(temporaryFolder.root, "gone.m4a")
        addRow(id = "gone", file = missing, createdAt = startedBefore - 1.minutes)

        recovery().recovery(startedBefore)

        assertEquals(ProcessingStatus.FAILED, repository.rows["gone"]?.status)
        assertFalse(missing.exists())
    }
}
