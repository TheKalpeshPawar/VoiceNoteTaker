package com.thekalpeshpawar.recap.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class MigrationTest {

    private val databaseName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), RecapDatabase::class.java)

    private fun insertVoiceNote(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String) {
        db.execSQL(
            "INSERT INTO voice_notes (recordingId, title, titleEditedByUser, createdAt, updatedAt, durationMs, " +
                "audioPath, waveform, processingModel, processingStatus, processingJob, failureReason, waitingReason, " +
                "waitingModel, transientFailures, remoteFileUri, remoteFileExpiresAt, actionItemStatus, " +
                "actionItemTransientFailures, actionItemFailureReason, transcript, summary) VALUES " +
                "(?, 'Sprint sync', 0, 1, 1, 30000, NULL, NULL, NULL, 'READY', NULL, NULL, NULL, NULL, 0, NULL, NULL, " +
                "'NONE', 0, NULL, 'Hello', 'A greeting.')",
            arrayOf(id),
        )
    }

    @Test
    fun migrationOneToTwoKeepsNotesAndAddsActionItems() {
        helper.createDatabase(databaseName, 1).use { db -> insertVoiceNote(db, "note-1") }

        val db = helper.runMigrationsAndValidate(databaseName, 2, true, MIGRATION_1_2)

        db.query("SELECT title, transcript FROM voice_notes WHERE recordingId = 'note-1'").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Sprint sync", cursor.getString(0))
            assertEquals("Hello", cursor.getString(1))
        }
        db.execSQL(
            "INSERT INTO action_items (actionItemId, recordingId, position, task, owner, dueDate, done) " +
                "VALUES ('item-1', 'note-1', 0, 'Book the room', 'Me', '2026-10-16', 0)"
        )
        db.query("SELECT COUNT(*) FROM action_items").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun migratedDatabaseDeletesActionItemsWithTheirNote() {
        helper.createDatabase(databaseName, 1).use { db -> insertVoiceNote(db, "note-1") }
        val db = helper.runMigrationsAndValidate(databaseName, 2, true, MIGRATION_1_2)
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL(
            "INSERT INTO action_items (actionItemId, recordingId, position, task, owner, dueDate, done) " +
                "VALUES ('item-1', 'note-1', 0, 'Book the room', 'Me', NULL, 0)"
        )

        db.execSQL("DELETE FROM voice_notes WHERE recordingId = 'note-1'")

        db.query("SELECT COUNT(*) FROM action_items").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
    }
}
