package com.thekalpeshpawar.recap.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.thekalpeshpawar.recap.core.database.dao.ActionItemDao
import com.thekalpeshpawar.recap.core.database.dao.VoiceNoteDao
import com.thekalpeshpawar.recap.core.database.model.ActionItemEntity
import com.thekalpeshpawar.recap.core.database.model.VoiceNoteEntity

/** The app's Room database: voice notes and their action items. */
@Database(
    entities = [
        VoiceNoteEntity::class,
        ActionItemEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class RecapDatabase : RoomDatabase() {

    abstract fun voiceNoteDao(): VoiceNoteDao

    abstract fun actionItemDao(): ActionItemDao
}

/** Adds the `action_items` table. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `action_items` (`actionItemId` TEXT NOT NULL, `recordingId` TEXT NOT NULL, " +
                "`position` INTEGER NOT NULL, `task` TEXT NOT NULL, `owner` TEXT, `dueDate` TEXT, " +
                "`done` INTEGER NOT NULL, PRIMARY KEY(`actionItemId`), FOREIGN KEY(`recordingId`) " +
                "REFERENCES `voice_notes`(`recordingId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_action_items_recordingId` ON `action_items` (`recordingId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_action_items_dueDate` ON `action_items` (`dueDate`)")
    }
}
