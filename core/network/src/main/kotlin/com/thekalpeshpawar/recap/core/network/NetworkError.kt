package com.thekalpeshpawar.recap.core.network

import kotlin.time.Duration


/** A failed Gemini call, classified by what the caller should do next. */
sealed class NetworkError(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /**
     * Gemini refused the call because a rate limit or the daily quota was reached (HTTP 429).
     *
     * @property model ID of the model the call asked for, e.g. `"gemini-3.8-flash"`; null when the call names none.
     * @property retryDelay how long Gemini asks to wait, e.g. `37.seconds`; null when it gives no delay.
     */
    class RateLimited(val model: String?, val retryDelay: Duration?) :
        NetworkError("Rate limited${model?.let { " on $it" } ?: ""}")

    /**
     * A failure that may succeed on retry: no connection, a timeout, HTTP 408 or a 5xx.
     *
     * @property httpCode HTTP status, e.g. `503`; null when no response arrived.
     */
    class Retryable(val httpCode: Int?, message: String, cause: Throwable? = null) :
        NetworkError(message, cause)

    /**
     * A failure that will not succeed on retry: any other 4xx, or a response that cannot be read.
     *
     * @property httpCode HTTP status, e.g. `400`; null when the response arrived but could not be decoded.
     * @property reason machine-readable reason from the error body, e.g. `"API_KEY_INVALID"`; null when none was given.
     */
    class NotRetryable(val httpCode: Int?, val reason: String?, message: String, cause: Throwable? = null) :
        NetworkError(message, cause)
}
