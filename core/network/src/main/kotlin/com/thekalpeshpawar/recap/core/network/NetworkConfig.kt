package com.thekalpeshpawar.recap.core.network

import okhttp3.HttpUrl
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class NetworkConfig (
    val baseUrl: HttpUrl,
    val connectionTimeout: Duration = 60.seconds,
    val readTimeout: Duration = 60.seconds,
    val writeTimeout: Duration = 60.seconds,
    val loggingEnabled: Boolean = false
)