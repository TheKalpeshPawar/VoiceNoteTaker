package com.thekalpeshpawar.recap.core.network

import com.thekalpeshpawar.recap.core.network.utils.GeminiHeaders
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class ApiKeyInterceptor @Inject constructor(
    private val apiKeyProvider: ApiKeyProvider
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val currReq = chain.request()

        return currReq.header(GeminiHeaders.API_KEY)?.let {
            chain.proceed(currReq)
        } ?: apiKeyProvider.keyForRequest()?.let { key ->
            val newReq = currReq.newBuilder().header(GeminiHeaders.API_KEY, key).build()
            chain.proceed(newReq)
        } ?: chain.proceed(currReq)
    }
}
