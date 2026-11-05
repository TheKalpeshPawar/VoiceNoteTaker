package com.thekalpeshpawar.recap.core.network.di

import com.thekalpeshpawar.recap.core.network.ApiKeyInterceptor
import com.thekalpeshpawar.recap.core.network.BuildConfig
import com.thekalpeshpawar.recap.core.network.NetworkConfig
import com.thekalpeshpawar.recap.core.network.retrofit.GeminiApi
import com.thekalpeshpawar.recap.core.network.retrofit.GeminiFileApi
import com.thekalpeshpawar.recap.core.network.utils.GeminiHeaders
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideNetworkConfig(): NetworkConfig = NetworkConfig(
        baseUrl = BuildConfig.GEMINI_BASE_URL.toHttpUrl(),
        loggingEnabled = BuildConfig.DEBUG
    )

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        networkConfig: NetworkConfig,
        apiKeyInterceptor: ApiKeyInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(apiKeyInterceptor)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (networkConfig.loggingEnabled) {
                    HttpLoggingInterceptor.Level.BODY
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
                redactHeader(GeminiHeaders.API_KEY)
            }
        )
        .connectTimeout(networkConfig.connectionTimeout)
        .readTimeout(networkConfig.readTimeout)
        .writeTimeout(networkConfig.writeTimeout)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(
        networkConfig: NetworkConfig,
        okHttpClient: OkHttpClient,
        json: Json
    ): Retrofit {
        val retrofit = Retrofit.Builder()
            .baseUrl(networkConfig.baseUrl)
            .client(okHttpClient)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType())
            ).build()

        return retrofit
    }

    @Provides
    @Singleton
    fun provideGeminiApi(retrofit: Retrofit): GeminiApi =
        retrofit.create(GeminiApi::class.java)

    @Provides
    @Singleton
    fun provideGeminiFilesApi(retrofit: Retrofit): GeminiFileApi =
        retrofit.create(GeminiFileApi::class.java)
}
