package com.thekalpeshpawar.recap.core.database.di

import android.content.Context
import androidx.room.Room
import com.thekalpeshpawar.recap.core.database.MIGRATION_1_2
import com.thekalpeshpawar.recap.core.database.RecapDatabase
import com.thekalpeshpawar.recap.core.database.dao.ActionItemDao
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


private const val RECAP_DATABASE_NAME = "recap-database"

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRecapDatabase(
        @ApplicationContext context: Context
    ): RecapDatabase = Room.databaseBuilder(
        context,
        RecapDatabase::class.java,
        RECAP_DATABASE_NAME
    ).addMigrations(MIGRATION_1_2).build()

    @Provides
    @Singleton
    fun provideVoiceNoteDao(
        database: RecapDatabase
    ): VoiceNoteDao = database.voiceNoteDao()

    @Provides
    @Singleton
    fun provideActionItemDao(
        database: RecapDatabase
    ): ActionItemDao = database.actionItemDao()

}