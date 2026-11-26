package com.thekalpeshpawar.recap.core.playback.di

import com.thekalpeshpawar.recap.core.playback.AudioPlayer
import com.thekalpeshpawar.recap.core.playback.ExoAudioPlayer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackModule {
    @Binds
    abstract fun bindAudioPlayer(impl: ExoAudioPlayer): AudioPlayer
}
