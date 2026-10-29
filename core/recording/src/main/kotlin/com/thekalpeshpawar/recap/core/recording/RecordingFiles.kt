package com.thekalpeshpawar.recap.core.recording

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject


class RecordingFiles @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    fun fileFor(recordingId: String): File {
        val file = File(context.filesDir, "recordings/$recordingId.m4a")
        file.parentFile?.mkdirs()

        return file
    }

}