package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import javax.inject.Inject

/**
 * [ApiKeyChecker] that lists models with the key; 400, 401 and 403 reject it, retryable errors mean offline.
 */
class GeminiApiKeyChecker @Inject constructor(
    private val geminiNetworkDataSource: GeminiNetworkDataSource,
) : ApiKeyChecker {

    override suspend fun check(key: String): KeyCheck {
        try {
            geminiNetworkDataSource.checkKey(key)
            return KeyCheck.VALID
        } catch (e: NetworkError.NotRetryable) {
            when (e.httpCode) {
                400, 401, 403 -> return KeyCheck.REJECTED
                else -> throw e
            }
        } catch (_: NetworkError.Retryable) {
            return KeyCheck.OFFLINE
        } catch (_: NetworkError.RateLimited) {
            return KeyCheck.VALID
        }
    }
}
