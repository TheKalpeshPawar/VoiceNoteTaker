package com.thekalpeshpawar.recap.core.recording.di

import android.content.Context
import com.thekalpeshpawar.recap.core.recording.AudioRecorder
import com.thekalpeshpawar.recap.core.recording.RecordingFiles
import com.thekalpeshpawar.recap.core.recording.impl.AudioRecorderImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent


@Module
@InstallIn(SingletonComponent::class)
abstract class RecordingModule {

    companion object {
        @Provides
        fun providesFileDir(
            @ApplicationContext context: Context
        ): RecordingFiles = RecordingFiles(context.filesDir)
    }

    @Binds
    abstract fun bindAudioRecorder(
        impl: AudioRecorderImpl
    ): AudioRecorder
}