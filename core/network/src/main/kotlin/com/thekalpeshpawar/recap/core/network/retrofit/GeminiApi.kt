package com.thekalpeshpawar.recap.core.network.retrofit

import com.thekalpeshpawar.recap.core.network.model.ModelListResponse
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import com.thekalpeshpawar.recap.core.network.utils.GeminiHeaders
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface GeminiApi {

    @GET("v1beta/models")
    suspend fun listModels(
        @Query("pageSize") pageSize: Int,
        @Header(GeminiHeaders.API_KEY) key: String?
    ): ModelListResponse

    @POST("v1beta/interactions")
    suspend fun createInteraction(
        @Body request: InteractionRequest
    ): InteractionResponse
}
