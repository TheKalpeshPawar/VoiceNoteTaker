package com.thekalpeshpawar.recap.core.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackControllerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val player = FakeAudioPlayer()

    /** Runs [block] with a controller on the test scheduler and always stops it, so no ticker outlives the test. */
    private fun controllerTest(block: suspend TestScope.(PlaybackController) -> Unit) = runTest {
        val controller = PlaybackController(player, StandardTestDispatcher(testScheduler))
        try {
            block(controller)
        } finally {
            controller.stop()
        }
    }

    private fun audioFile(name: String): File = folder.newFile("$name.m4a")

    @Test
    fun `play starts the file and shows the recording as playing`() = controllerTest { controller ->
        val file = audioFile("first")

        val started = controller.playResume("first", file.path)

        assertTrue(started)
        assertEquals(listOf(file), player.playedFiles)
        assertEquals(PlaybackState(recordingId = "first", isPlaying = true), controller.state.value)
    }

    @Test
    fun `play on a missing file plays nothing`() = controllerTest { controller ->

        val started = controller.playResume("gone", File(folder.root, "gone.m4a").path)

        assertFalse(started)
        assertTrue(player.playedFiles.isEmpty())
        assertEquals(PlaybackState(), controller.state.value)
    }

    @Test
    fun `playing a second recording replaces the first`() = controllerTest { controller ->
        val first = audioFile("first")
        val second = audioFile("second")

        controller.playResume("first", first.path)
        controller.playResume("second", second.path)

        assertEquals(listOf(first, second), player.playedFiles)
        assertEquals("second", controller.state.value.recordingId)
        assertTrue(controller.state.value.isPlaying)
    }

    @Test
    fun `play on the paused recording resumes it`() = controllerTest { controller ->
        val file = audioFile("first")
        controller.playResume("first", file.path)
        controller.pause()

        val started = controller.playResume("first", file.path)

        assertTrue(started)
        assertEquals(1, player.resumeCount)
        assertEquals(listOf(file), player.playedFiles)
        assertTrue(controller.state.value.isPlaying)
    }

    @Test
    fun `play on the playing recording changes nothing`() = controllerTest { controller ->
        val file = audioFile("first")
        controller.playResume("first", file.path)

        val started = controller.playResume("first", file.path)

        assertTrue(started)
        assertEquals(0, player.resumeCount)
        assertEquals(listOf(file), player.playedFiles)
    }

    @Test
    fun `the ticker shows the position and duration while playing`() = controllerTest { controller ->
        controller.playResume("first", audioFile("first").path)
        player.duration = 10_000
        player.position = 1_500

        advanceTimeBy(250)
        runCurrent()

        assertEquals(1_500.milliseconds, controller.state.value.position)
        assertEquals(10.seconds, controller.state.value.duration)

        player.position = 1_700
        advanceTimeBy(200)
        runCurrent()

        assertEquals(1_700.milliseconds, controller.state.value.position)
    }

    @Test
    fun `the ticker stops after pause`() = controllerTest { controller ->
        controller.playResume("first", audioFile("first").path)
        player.position = 1_000
        controller.pause()

        player.position = 4_000
        advanceTimeBy(1_000)
        runCurrent()

        assertEquals(1_000.milliseconds, controller.state.value.position)
        assertFalse(controller.state.value.isPlaying)
    }

    @Test
    fun `pause keeps the exact position at once`() = controllerTest { controller ->
        controller.playResume("first", audioFile("first").path)
        player.position = 2_340

        controller.pause()

        assertEquals(2_340.milliseconds, controller.state.value.position)
        assertEquals(1, player.pauseCount)
    }

    @Test
    fun `the end resets the state and the next play starts the file again`() = controllerTest { controller ->
        val file = audioFile("first")
        controller.playResume("first", file.path)

        player.finish()

        assertEquals(PlaybackState(), controller.state.value)
        controller.playResume("first", file.path)
        assertEquals(listOf(file, file), player.playedFiles)
        assertEquals(0, player.resumeCount)
    }

    @Test
    fun `seekTo passes milliseconds and shows the position at once`() = controllerTest { controller ->
        controller.playResume("first", audioFile("first").path)

        controller.seekTo(3.seconds)

        assertEquals(listOf(3_000L), player.seeks)
        assertEquals(3.seconds, controller.state.value.position)
    }

    @Test
    fun `seekTo with nothing loaded does nothing`() = controllerTest { controller ->

        controller.seekTo(3.seconds)

        assertTrue(player.seeks.isEmpty())
        assertEquals(PlaybackState(), controller.state.value)
    }

    @Test
    fun `stop releases the player once and resets the state`() = controllerTest { controller ->
        controller.playResume("first", audioFile("first").path)

        controller.stop()

        assertEquals(1, player.releaseCount)
        assertEquals(PlaybackState(), controller.state.value)
    }

    @Test
    fun `an error releases the player and resets the state`() = controllerTest { controller ->
        controller.playResume("first", audioFile("first").path)

        player.fail()

        assertEquals(1, player.releaseCount)
        assertEquals(PlaybackState(), controller.state.value)
    }
}
