package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.model.AudioState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AudioStatesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val audioStates = AudioStates()

    @Test
    fun `an existing file is available`() {
        val file = folder.newFile("a.m4a")

        assertEquals(AudioState.Available, audioStates.audioStateOf(file.path))
    }

    @Test
    fun `a path with no file is missing`() {
        val path = File(folder.root, "gone.m4a").path

        assertEquals(AudioState.Missing, audioStates.audioStateOf(path))
    }

    @Test
    fun `no path is missing`() {
        assertEquals(AudioState.Missing, audioStates.audioStateOf(null))
    }

    @Test
    fun `an empty path is missing`() {
        assertEquals(AudioState.Missing, audioStates.audioStateOf(""))
    }

    @Test
    fun `a path of only spaces is missing`() {
        assertEquals(AudioState.Missing, audioStates.audioStateOf("   "))
    }

    @Test
    fun `a folder is missing`() {
        val directory = folder.newFolder("recordings")

        assertEquals(AudioState.Missing, audioStates.audioStateOf(directory.path))
    }
}
