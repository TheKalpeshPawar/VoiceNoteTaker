package com.thekalpeshpawar.recap.core.network.model.file

import kotlin.time.Instant

/**
 * An audio file uploaded to the Gemini Files API.
 *
 * @property uri URI to pass in an audio input part, e.g.
 *   `"https://generativelanguage.googleapis.com/v1beta/files/1fnchtq4pez2"`.
 * @property expiresAt time after which Gemini deletes the file, 48 hours after the upload.
 */
data class UploadedFile(
    val uri: String,
    val expiresAt: Instant,
)
