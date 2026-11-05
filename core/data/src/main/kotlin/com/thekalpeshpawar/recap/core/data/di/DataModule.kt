package com.thekalpeshpawar.recap.core.data.di

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.DataStoreSettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.KeystoreApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineVoiceNoteRepositoryImpl
import com.thekalpeshpawar.recap.core.data.util.ConnectivityManagerNetworkMonitor
import com.thekalpeshpawar.recap.core.data.util.NetworkMonitor
import com.thekalpeshpawar.recap.core.network.ApiKeyProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindVoiceNoteRepository(
        impl: OfflineVoiceNoteRepositoryImpl
    ): VoiceNoteRepository

    @Binds
    abstract fun bindNetworkMonitor(
        impl: ConnectivityManagerNetworkMonitor
    ): NetworkMonitor

    @Binds
    abstract fun bindSettingsRepository(
        impl: DataStoreSettingsRepository
    ): SettingsRepository

    @Binds
    abstract fun bindApiKeyProvider(
        impl: KeystoreApiKeyRepository
    ): ApiKeyProvider

    @Binds
    abstract fun bindApiKeyRepository(
        impl: KeystoreApiKeyRepository
    ): ApiKeyRepository
}
