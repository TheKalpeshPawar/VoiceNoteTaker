package com.thekalpeshpawar.recap.core.network

import kotlinx.serialization.SerializationException
import okio.IOException
import retrofit2.HttpException
import kotlin.coroutines.cancellation.CancellationException


/**
 * Runs one Gemini call and rethrows what it throws as a [NetworkError]; [model] is the model the call asks for, used
 * by [NetworkError.RateLimited]. A [NetworkError] thrown inside [block] passes through unchanged, and so does a
 * [CancellationException], so cancelling the caller still cancels the call.
 */
internal suspend fun <T> networkCall(model: String? = null, block: suspend () -> T): T =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: NetworkError) {
        throw exception
    } catch (exception: HttpException) {
        val body = try {
            exception.response()?.errorBody()?.string()
        } catch (_: IOException) {
            null
        }
        throw mapHttpError(exception.code(), body, model)
    } catch (exception: IOException) {
        throw NetworkError.Retryable(httpCode = null, message = exception.message ?: "Network failure", cause = exception)
    } catch (exception: SerializationException) {
        throw NetworkError.NotRetryable(
            httpCode = null,
            reason = null,
            message = "Response could not be read: ${exception.message}",
            cause = exception,
        )
    }

