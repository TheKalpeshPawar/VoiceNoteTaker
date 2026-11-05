package com.thekalpeshpawar.recap.core.network.gemini

import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import com.thekalpeshpawar.recap.core.network.model.interaction.outputText
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Decodes the model's JSON answer as [T]; an answer that does not match throws [NetworkError.NotRetryable].
 */
inline fun <reified T> InteractionResponse.decodeOutput(json: Json): T =
    try {
        json.decodeFromString<T>(outputText())
    } catch (exception: SerializationException) {
        throw NetworkError.NotRetryable(
            httpCode = null,
            reason = null,
            message = "Model output could not be read: ${exception.message}",
            cause = exception,
        )
    }
