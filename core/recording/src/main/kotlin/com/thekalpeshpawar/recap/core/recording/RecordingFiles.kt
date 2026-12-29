package com.thekalpeshpawar.recap.core.recording

import java.io.File

/**
 * Where recordings are stored: `recordings/<id>.m4a` inside [filesDir].
 *
 * @property usableSpace bytes the app may still write on the storage of a folder; the file system's own count by default.
 */
class RecordingFiles(
    private val filesDir: File,
    private val usableSpace: (File) -> Long = File::getUsableSpace,
) {

    /** The audio file of the recording [recordingId], with its folder created. */
    fun fileFor(recordingId: String): File {
        val file = File(filesDir, "recordings/$recordingId.m4a")
        file.parentFile?.mkdirs()

        return file
    }

    /** Whether at least [bytes] can still be written to the recordings' storage. */
    fun hasRoomFor(bytes: Long): Boolean = usableSpace(filesDir) >= bytes
}
