package com.thekalpeshpawar.recap.core.network.retrofit

import com.thekalpeshpawar.recap.core.network.model.file.UploadResponse
import com.thekalpeshpawar.recap.core.network.model.file.UploadStartRequest
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Url


interface GeminiFileApi {


    @POST("upload/v1beta/files")
    @Headers(
        "X-Goog-Upload-Protocol: resumable",
        "X-Goog-Upload-Command: start",
    )
    suspend fun startUpload(
        @Header("X-Goog-Upload-Header-Content-Length")
        contentLength: Long,
        @Header("X-Goog-Upload-Header-Content-Type")
        contentType: String,
        @Body body: UploadStartRequest
    ): Response<Unit>


    @POST
    @Headers(
        "X-Goog-Upload-Protocol: resumable",
        "X-Goog-Upload-Command: upload"
    )
    suspend fun uploadChunk(
        @Url uploadUrl: String,
        @Header("X-Goog-Upload-Offset")
        offset: Long,
        @Body chunk: RequestBody
    ): Response<Unit>

    @POST
    @Headers(
        "X-Goog-Upload-Command: upload, finalize",
    )
    suspend fun finishUpload(
        @Url uploadUrl: String,
        @Header("X-Goog-Upload-Offset") offset: Long,
        @Body bytes: RequestBody,
    ) : UploadResponse

    @DELETE
    suspend fun deleteFile(
        @Url fileUri: String
    ): Unit
}