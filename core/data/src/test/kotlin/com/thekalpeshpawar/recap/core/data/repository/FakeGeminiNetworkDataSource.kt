package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.network.model.ModelListResponse
import com.thekalpeshpawar.recap.core.network.model.file.RemoteFileDto
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import java.io.File

/**
 * [GeminiNetworkDataSource] for JVM tests of the key check; the other calls are not supported.
 *
 * @property checkKeyError error that [checkKey] throws; null makes the check succeed.
 * @property lastCheckedKey key passed to the most recent [checkKey] call; null before the first call.
 */
class FakeGeminiNetworkDataSource : GeminiNetworkDataSource {

    var checkKeyError: NetworkError? = null

    var lastCheckedKey: String? = null
        private set

    override suspend fun checkKey(key: String) {
        lastCheckedKey = key
        checkKeyError?.let { throw it }
    }

    override suspend fun listModels(): ModelListResponse = TODO("Not used in these tests")

    override suspend fun uploadAudio(file: File): RemoteFileDto = TODO("Not used in these tests")

    override suspend fun createInteraction(request: InteractionRequest): InteractionResponse =
        TODO("Not used in these tests")

    override suspend fun deleteFile(fileUri: String) = TODO("Not used in these tests")
}
