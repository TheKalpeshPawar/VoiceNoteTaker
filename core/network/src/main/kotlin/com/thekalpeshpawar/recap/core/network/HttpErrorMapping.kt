package com.thekalpeshpawar.recap.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Duration


internal fun mapHttpError(
    code: Int,
    errorBody: String?,
    model: String?,
): NetworkError {

    val error = errorBody?.let(::errorObject)
    val message = (error?.get("message") as? JsonPrimitive)?.content ?: "HTTP $code"
    val details = error?.get("details") as? JsonArray

    return when(code) {
        429 -> NetworkError.RateLimited(model = model, retryDelay = details?.retryDelay())
        408, in 500..599 -> NetworkError.Retryable(httpCode = code, message = message)
        else -> NetworkError.NotRetryable(httpCode = code, reason = details?.errorReason(), message = message)
    }
}

private fun errorObject(body: String): JsonObject? {

    val root: JsonElement = try {
        Json.parseToJsonElement(body)
    } catch (_: SerializationException) {
        return null
    }

    val container = if(root is JsonArray) root.firstOrNull() else root
    return (container as? JsonObject)?.get("error") as? JsonObject
}

/** The `reason` of the `google.rpc.ErrorInfo` entry in `details`, e.g. `"API_KEY_INVALID"`. */
private fun JsonArray.errorReason(): String? = detailOfType("google.rpc.ErrorInfo")
    ?.get("reason")?.let {
        (it as? JsonPrimitive)?.content
    }

/** The `retryDelay` of the `google.rpc.RetryInfo` entry in `details`, e.g. `"37s"` as 37 seconds. */
private fun JsonArray.retryDelay(): Duration? = detailOfType("google.rpc.RetryInfo")
    ?.get("retryDelay")?.let {
        (it as? JsonPrimitive)?.content
    }?.let {
        Duration.parseOrNull(it)
    }

/** The first entry of `details` whose `@type` value ends with [type], e.g. `"google.rpc.ErrorInfo"`. */
private fun JsonArray.detailOfType(type: String): JsonObject? = filterIsInstance<JsonObject>().firstOrNull {
    (it["@type"] as? JsonPrimitive)?.content?.endsWith(type) == true
}