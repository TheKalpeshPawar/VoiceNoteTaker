package com.thekalpeshpawar.recap.core.recording.di

import com.thekalpeshpawar.recap.core.recording.AudioRecorder
import com.thekalpeshpawar.recap.core.recording.impl.AudioRecorderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent


@Module
@InstallIn(SingletonComponent::class)
abstract class RecordingModule {

    @Binds
    abstract fun bindAudioRecorder(
        impl: AudioRecorderImpl
    ): AudioRecorder

}