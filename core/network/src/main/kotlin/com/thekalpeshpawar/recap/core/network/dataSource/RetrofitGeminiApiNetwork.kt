package com.thekalpeshpawar.recap.core.network.dataSource

import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.mapHttpError
import com.thekalpeshpawar.recap.core.network.model.FileChunkRequestBody
import com.thekalpeshpawar.recap.core.network.model.ModelListResponse
import com.thekalpeshpawar.recap.core.network.model.file.UploadFileMetadata
import com.thekalpeshpawar.recap.core.network.model.file.UploadStartRequest
import com.thekalpeshpawar.recap.core.network.model.file.UploadedFile
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import com.thekalpeshpawar.recap.core.network.networkCall
import com.thekalpeshpawar.recap.core.network.retrofit.GeminiApi
import com.thekalpeshpawar.recap.core.network.retrofit.GeminiFileApi
import retrofit2.Response
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Instant

class RetrofitGeminiApiNetwork @Inject constructor(
    private val geminiApi: GeminiApi,
    private val geminiFileApi: GeminiFileApi
) : GeminiNetworkDataSource {

    override suspend fun checkKey(key: String) {
        networkCall {
            geminiApi.listModels(1, key)
        }
    }

    override suspend fun listModels(): ModelListResponse = networkCall {
        geminiApi.listModels(1, null)
    }

    override suspend fun uploadAudio(file: File): UploadedFile = networkCall {

        val fileSize = file.length()

        val fileName = file.name

        val uploadRequestBody = UploadStartRequest(
            file = UploadFileMetadata(fileName)
        )

        val uploadStartResponse = geminiFileApi.startUpload(
            contentLength = fileSize,
            contentType = AUDIO_MIME_TYPE,
            body = uploadRequestBody,
        )

        if (!uploadStartResponse.isSuccessful) {
            throwOnUnsuccessfulResponse(uploadStartResponse)
        }

        val code = uploadStartResponse.code()
        val headers = uploadStartResponse.headers()
        val chunkSize = headers["x-goog-upload-chunk-granularity"]
            ?.toLongOrNull()?.takeIf {
                it>0L
            } ?: DEFAULT_CHUNK_SIZE
        val uploadUrl = headers["x-goog-upload-url"]
            ?: throw NetworkError.NotRetryable(
                httpCode = code,
                reason = null,
                message = "Upload start response had no upload URL",
            )

        var currOffSet = 0L

        while (fileSize - currOffSet > chunkSize) {

            val uploadResponse = geminiFileApi.uploadChunk(
                uploadUrl = uploadUrl,
                offset = currOffSet,
                chunk = FileChunkRequestBody(
                    file = file,
                    offset = currOffSet,
                    byteCount = chunkSize
                )
            )

            if (!uploadResponse.isSuccessful) {
                throwOnUnsuccessfulResponse(uploadResponse)
            }

            currOffSet += chunkSize
        }

        val remoteFile = geminiFileApi.finishUpload(
            uploadUrl = uploadUrl,
            offset = currOffSet,
            bytes = FileChunkRequestBody(
                file = file,
                offset = currOffSet,
                byteCount = fileSize - currOffSet
            ),
        ).file

        val expiresAt = try {
            Instant.parse(remoteFile.expirationTime)
        } catch (exception: IllegalArgumentException) {
            throw NetworkError.NotRetryable(
                httpCode = null,
                reason = null,
                message = "Upload response had an unreadable expiration time: ${remoteFile.expirationTime}",
                cause = exception,
            )
        }

        UploadedFile(uri = remoteFile.uri, expiresAt = expiresAt)
    }

    override suspend fun createInteraction(request: InteractionRequest): InteractionResponse =
        networkCall(model = request.model) {
            val response = geminiApi.createInteraction(request)
            val failed = response.status != STATUS_COMPLETED ||
                    response.errors != null ||
                    response.steps.any { it.error != null }
            if (failed) {
                throw NetworkError.NotRetryable(
                    httpCode = 200,
                    reason = response.status,
                    message = "Interaction did not complete: status ${response.status}" +
                            (response.errors?.let { ", errors $it" } ?: ""),
                )
            }
            response
        }

    override suspend fun deleteFile(fileUri: String) {
        try {
            networkCall { geminiFileApi.deleteFile(fileUri) }
        } catch (error: NetworkError.NotRetryable) {
            if (error.httpCode != 403) throw error
        }
    }

    private fun throwOnUnsuccessfulResponse(response: Response<*>): Nothing {
        val errorBody = try {
            response.errorBody()?.string()
        } catch (_: IOException) {
            null
        }
        throw mapHttpError(
            code = response.code(),
            errorBody = errorBody,
            model = null
        )
    }

    private companion object {
        const val AUDIO_MIME_TYPE = "audio/mp4"
        const val DEFAULT_CHUNK_SIZE = 8L * 1024 * 1024
        const val STATUS_COMPLETED = "completed"
    }
}
