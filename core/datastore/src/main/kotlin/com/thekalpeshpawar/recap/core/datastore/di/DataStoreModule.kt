package com.thekalpeshpawar.recap.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.dataStoreFile
import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.common.dispatchers.di.ApplicationScope
import com.thekalpeshpawar.recap.core.datastore.DataStoreFiles
import com.thekalpeshpawar.recap.core.datastore.RecapPreferences
import com.thekalpeshpawar.recap.core.datastore.RecapPreferencesSerializer
import com.thekalpeshpawar.recap.core.datastore.StoredApiKey
import com.thekalpeshpawar.recap.core.datastore.StoredApiKeySerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun provideRecapPreferencesDataStore(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        serializer: RecapPreferencesSerializer,
        @Dispatcher(RecapDispatchers.IO) dispatcher: CoroutineDispatcher,
    ): DataStore<RecapPreferences> = DataStoreFactory.create(
            serializer = serializer,
            scope = CoroutineScope(scope.coroutineContext + dispatcher),
        ) {
            context.dataStoreFile(DataStoreFiles.PREFERENCES)
        }

    @Provides
    @Singleton
    fun provideStoredApiKeyDataStore(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        serializer: StoredApiKeySerializer,
        @Dispatcher(RecapDispatchers.IO) dispatcher: CoroutineDispatcher,
    ): DataStore<StoredApiKey> = DataStoreFactory.create(
        serializer = serializer,
        scope = CoroutineScope(scope.coroutineContext + dispatcher),
    ) {
        context.dataStoreFile(DataStoreFiles.API_KEY)
    }
}
