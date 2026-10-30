package com.thekalpeshpawar.recap.core.recording

import java.io.File

class RecordingFiles(private val filesDir: File) {

    fun fileFor(recordingId: String): File {
        val file = File(filesDir, "recordings/$recordingId.m4a")
        file.parentFile?.mkdirs()

        return file
    }

}