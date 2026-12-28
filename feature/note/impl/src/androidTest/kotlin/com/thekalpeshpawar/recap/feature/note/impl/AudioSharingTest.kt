package com.thekalpeshpawar.recap.feature.note.impl

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** [audioShareIntent] against the real `FileProvider` declared by this module. */
class AudioSharingTest {

    private lateinit var context: Context
    private lateinit var audioFile: File
    private val bytes = ByteArray(64) { it.toByte() }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        audioFile = File(context.filesDir, "note-1.m4a").apply { writeBytes(bytes) }
    }

    @After
    fun tearDown() {
        audioFile.delete()
        File(context.cacheDir, "shared_audio").deleteRecursively()
    }

    private fun sharedUri(chooser: Intent): Uri {
        val send = assertNotNull(IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java))
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("audio/mp4", send.type)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        return assertNotNull(IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    @Test
    fun sharesAReadableCopyNamedAfterTheTitle() {
        val uri = sharedUri(audioShareIntent(context, audioFile.path, "Sprint planning sync"))

        assertEquals("content", uri.scheme)
        assertEquals("Sprint planning sync.m4a", displayName(uri))
        assertContentEquals(bytes, context.contentResolver.openInputStream(uri)?.use { it.readBytes() })
    }

    @Test
    fun replacesCharactersAFileNameCannotHold() {
        val uri = sharedUri(audioShareIntent(context, audioFile.path, "Q3/Q4: plan?"))

        assertEquals("Q3_Q4_ plan_.m4a", displayName(uri))
    }

    @Test
    fun keepsOnlyTheLatestSharedCopy() {
        audioShareIntent(context, audioFile.path, "First")
        audioShareIntent(context, audioFile.path, "Second")

        assertEquals(listOf("Second.m4a"), File(context.cacheDir, "shared_audio").list()?.toList())
    }
}
