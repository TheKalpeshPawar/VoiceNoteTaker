package com.thekalpeshpawar.recap.core.network.model.file

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


/**
 * Request body that starts a resumable audio upload to the Files API.
 *
 * @property file metadata of the file about to be uploaded.
 */
@Serializable
data class UploadStartRequest(
    val file: UploadFileMetadata,
)

/**
 * Metadata of a file about to be uploaded.
 *
 * @property displayName name shown for the file, e.g. `"recap-test-recording"`.
 */
@Serializable
data class UploadFileMetadata(
    @SerialName("display_name") val displayName: String,
)
