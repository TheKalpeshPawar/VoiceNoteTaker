package com.thekalpeshpawar.recap.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class ApiKeyInterceptor @Inject constructor(
    private val apiKeyProvider: ApiKeyProvider
) : Interceptor {

    companion object {
        const val API_KEY_HEADER = "x-goog-api-key"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val currReq = chain.request()

        return currReq.header(API_KEY_HEADER)?.let {
            chain.proceed(currReq)
        } ?: apiKeyProvider.keyForRequest()?.let { key ->
            val newReq = currReq.newBuilder().header(API_KEY_HEADER, key).build()
            chain.proceed(newReq)
        } ?: chain.proceed(currReq)
    }
}
