package com.thekalpeshpawar.recap.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity


@Database(
    entities = [
        VoiceNoteEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class RecapDatabase: RoomDatabase() {

    abstract fun voiceNoteDao(): VoiceNoteDao

}