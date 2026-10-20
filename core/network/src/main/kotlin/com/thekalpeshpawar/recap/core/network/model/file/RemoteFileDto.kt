package com.thekalpeshpawar.recap.core.network.model.file

import kotlinx.serialization.Serializable

/**
 * Response to a finished upload: the file as stored in the Files API.
 *
 * @property file the uploaded file.
 */
@Serializable
data class UploadResponse(
    val file: RemoteFileDto,
)

/**
 * An audio file stored in the Gemini Files API.
 *
 * @property name resource name, e.g. `"files/1fnchtq4pez2"`.
 * @property uri URI to pass in an audio input part, e.g.
 *   `"https://generativelanguage.googleapis.com/v1beta/files/1fnchtq4pez2"`.
 * @property mimeType MIME type, e.g. `"audio/mp4"`.
 * @property sizeBytes size in bytes, as a string, e.g. `"193273"`.
 * @property expirationTime RFC 3339 time after which the file is deleted, e.g. `"2026-10-19T12:25:07.400781552Z"`.
 * @property state processing state, e.g. `"ACTIVE"`.
 * @property displayName name given to the file at upload, e.g. `"recap-test-recording"`; null when none was given.
 */
@Serializable
data class RemoteFileDto(
    val name: String,
    val uri: String,
    val mimeType: String,
    val sizeBytes: String,
    val expirationTime: String,
    val state: String,
    val displayName: String? = null,
)
