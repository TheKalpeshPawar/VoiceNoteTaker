package com.thekalpeshpawar.recap.core.data.utils

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class UploadReuseTest {

    private val now = Instant.parse("2026-11-06T10:00:00Z")

    @Test
    fun `upload with two hours left is reusable`() {
        assertTrue(isUploadReusable(expiresAt = now + 2.hours, now = now))
    }

    @Test
    fun `upload with thirty minutes left is not reusable`() {
        assertFalse(isUploadReusable(expiresAt = now + 30.minutes, now = now))
    }

    @Test
    fun `expired upload is not reusable`() {
        assertFalse(isUploadReusable(expiresAt = now - 1.hours, now = now))
    }

    @Test
    fun `upload with exactly the margin left is not reusable`() {
        assertFalse(isUploadReusable(expiresAt = now + 1.hours, now = now))
    }

    @Test
    fun `no upload is not reusable`() {
        assertFalse(isUploadReusable(expiresAt = null, now = now))
    }
}
