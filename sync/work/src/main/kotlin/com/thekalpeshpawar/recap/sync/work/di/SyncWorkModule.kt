package com.thekalpeshpawar.recap.sync.work.di

import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.sync.work.WorkManagerProcessingScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncWorkModule {

    @Binds
    abstract fun bindProcessingScheduler(impl: WorkManagerProcessingScheduler): ProcessingScheduler
}
