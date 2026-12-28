package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.model.KeyCheck
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Outcome of saving an API key. */
enum class KeySaveResult {
    /** Gemini accepted the key and it is saved. */
    SAVED,

    /** The key could not be checked (offline or Gemini unreachable) and is saved unchecked. */
    SAVED_UNCHECKED,

    /** Gemini rejected the key; nothing is saved. */
    REJECTED,
}

/** Checks a pasted API key online, saves it unless it is rejected, and restarts notes waiting for a key. */
class ApiKeySaver @Inject constructor(
    private val apiKeyChecker: ApiKeyChecker,
    private val apiKeyRepository: ApiKeyRepository,
    private val processingScheduler: ProcessingScheduler,
) {

    /** Saves [key] with surrounding spaces removed, as [KeySaveResult] describes. */
    suspend fun save(key: String): KeySaveResult {
        val trimmed = key.trim()
        val check = try {
            apiKeyChecker.check(trimmed)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            KeyCheck.OFFLINE
        }
        if (check == KeyCheck.REJECTED) return KeySaveResult.REJECTED
        apiKeyRepository.saveKey(trimmed)
        processingScheduler.resumeWaitingForKey()
        return if (check == KeyCheck.VALID) KeySaveResult.SAVED else KeySaveResult.SAVED_UNCHECKED
    }
}
