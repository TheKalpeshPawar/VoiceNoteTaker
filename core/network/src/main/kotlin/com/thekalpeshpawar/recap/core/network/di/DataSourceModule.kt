package com.thekalpeshpawar.recap.core.network.di

import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.network.dataSource.RetrofitGeminiApiNetwork
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class DataSourceModule {

    @Binds
    abstract fun bindsRetrofitGeminiApiNetwork(
        geminiApiNetwork: RetrofitGeminiApiNetwork
    ): GeminiNetworkDataSource
}