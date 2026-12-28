package com.thekalpeshpawar.recap.feature.note.impl

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Copies the audio at [audioPath] into the cache as "<title>.m4a" and returns a share intent for it alone.
 * Runs file I/O; call it off the main thread.
 */
internal fun audioShareIntent(context: Context, audioPath: String, title: String): Intent {
    val folder = File(context.cacheDir, "shared_audio").apply { mkdirs() }
    folder.listFiles()?.forEach { it.delete() }
    val safeName = title.replace(Regex("[^A-Za-z0-9 _.,()-]"), "_").trim().ifEmpty { "Recording" }
    val copy = File(folder, "$safeName.m4a")
    File(audioPath).copyTo(copy, overwrite = true)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "audio/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, null)
}
