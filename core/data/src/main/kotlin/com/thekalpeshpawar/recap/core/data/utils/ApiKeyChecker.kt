package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.model.KeyCheck

/**
 * Checks a Gemini API key online without saving it.
 */
interface ApiKeyChecker {

    /** Asks Gemini whether [key] works. */
    suspend fun check(key: String): KeyCheck
}
