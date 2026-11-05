package com.thekalpeshpawar.recap.core.network.dataSource

import com.thekalpeshpawar.recap.core.network.model.ModelListResponse
import com.thekalpeshpawar.recap.core.network.model.file.RemoteFileDto
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import java.io.File


interface GeminiNetworkDataSource {

    suspend fun checkKey(key: String)
    suspend fun listModels(): ModelListResponse
    suspend fun uploadAudio(file: File): RemoteFileDto
    suspend fun createInteraction(request: InteractionRequest): InteractionResponse
    suspend fun deleteFile(fileUri: String)
}