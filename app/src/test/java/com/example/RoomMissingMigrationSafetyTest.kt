package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unknown historical Room versions must never be silently recreated.
 * A migration error is safer than deleting production records.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomMissingMigrationSafetyTest {
    @Test
    fun missingMigrationDoesNotDropExistingTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "missing_migration_safety.db"
        context.deleteDatabase(databaseName)

        context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null).use { sqlite ->
            sqlite.execSQL("CREATE TABLE keep_me (id INTEGER PRIMARY KEY, note TEXT)")
            sqlite.execSQL("INSERT INTO keep_me (id, note) VALUES (1, 'must survive')")
            sqlite.version = 5
        }

        val room = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(AppDatabase.MIGRATION_6_7)
            .allowMainThreadQueries()
            .build()
        var missingMigrationWasRejected = false
        try {
            room.openHelper.writableDatabase
        } catch (_: IllegalStateException) {
            missingMigrationWasRejected = true
        } finally {
            room.close()
        }

        assertTrue("Room must reject an unknown migration path", missingMigrationWasRejected)
        context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null).use { sqlite ->
            sqlite.rawQuery("SELECT note FROM keep_me WHERE id = 1", null).use { cursor ->
                assertTrue("The original record must still exist", cursor.moveToFirst())
                assertEquals("must survive", cursor.getString(0))
            }
        }
        context.deleteDatabase(databaseName)
    }
}
