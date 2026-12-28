package com.thekalpeshpawar.recap.core.data.di

import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.DataStoreSettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineActionItemRepositoryImpl
import com.thekalpeshpawar.recap.core.data.repository.impl.KeystoreApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.impl.OfflineVoiceNoteRepositoryImpl
import com.thekalpeshpawar.recap.core.data.utils.ApiKeyChecker
import com.thekalpeshpawar.recap.core.data.utils.ConnectivityManagerNetworkMonitor
import com.thekalpeshpawar.recap.core.data.utils.GeminiApiKeyChecker
import com.thekalpeshpawar.recap.core.data.utils.NetworkMonitor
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
    abstract fun bindActionItemRepository(
        impl: OfflineActionItemRepositoryImpl
    ): ActionItemRepository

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

    @Binds
    abstract fun bindApiKeyChecker(
        impl: GeminiApiKeyChecker
    ): ApiKeyChecker
}
