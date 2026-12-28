package com.thekalpeshpawar.recap.core.common.time.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
object ClockModule {

    @Provides
    fun provideClock(): Clock = Clock.System

    @Provides
    fun provideTimeSource(): TimeSource.WithComparableMarks = TimeSource.Monotonic

    /** The phone's current time zone, read on every injection. */
    @Provides
    fun provideZoneId(): ZoneId = ZoneId.systemDefault()
}