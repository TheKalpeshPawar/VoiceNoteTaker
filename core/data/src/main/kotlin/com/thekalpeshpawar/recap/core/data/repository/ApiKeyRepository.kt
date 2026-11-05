package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.model.ApiKeyState
import kotlinx.coroutines.flow.Flow

interface ApiKeyRepository {

    val keyState: Flow<ApiKeyState>

    suspend fun currentKey(): String?

    suspend fun saveKey(key: String)

    suspend fun removeKey()
}
