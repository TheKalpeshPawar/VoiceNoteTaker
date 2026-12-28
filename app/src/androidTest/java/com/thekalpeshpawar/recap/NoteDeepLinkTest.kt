package com.thekalpeshpawar.recap

import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** The note deep link resolves to [MainActivity] through the manifest's VIEW intent filter. */
@RunWith(AndroidJUnit4::class)
class NoteDeepLinkTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun resolve(uri: String) = context.packageManager.resolveActivity(
        Intent(Intent.ACTION_VIEW, uri.toUri()).setPackage(context.packageName),
        PackageManager.MATCH_DEFAULT_ONLY,
    )

    @Test
    fun noteLinkOpensMainActivity() {
        val match = resolve("recap://app/notes/note-1")

        assertEquals(MainActivity::class.java.name, match?.activityInfo?.name)
    }

    @Test
    fun otherLinksAreNotHandled() {
        assertNull(resolve("recap://app/settings"))
        assertNull(resolve("https://app/notes/note-1"))
    }
}
