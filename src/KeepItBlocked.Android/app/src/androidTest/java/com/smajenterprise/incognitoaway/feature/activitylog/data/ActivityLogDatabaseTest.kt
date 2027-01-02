package com.smajenterprise.incognitoaway.feature.activitylog.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smajenterprise.incognitoaway.feature.activitylog.domain.DownloadLog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.sql.Timestamp

@RunWith(AndroidJUnit4::class)
class ActivityLogDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun deleteDatabase() {
        context.deleteDatabase(NAME)
    }

    @Test
    fun upgradeKeepsExistingHistoryOnThePhoneOnly() {
        context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null).use {
            it.execSQL("CREATE TABLE EventLog(ID INTEGER PRIMARY KEY,TITLE TEXT,BODY TEXT,EXTRAS TEXT,TYPE TEXT,LOG_TIME DATETIME)")
            it.execSQL("INSERT INTO EventLog (TITLE, TYPE, LOG_TIME) VALUES ('old.pdf', 'Download', '2026-12-31 10:00:00.0')")
            it.version = 1
        }

        ActivityLogDatabase(context, NAME).use { database ->
            assertEquals(listOf("old.pdf"), database.allLogs.map { it.title })
            assertTrue(database.logsToUpload(100).isEmpty())
            database.destroyLogs(database.allLogs)
            assertTrue(database.webDeletions(100).isEmpty())
        }
    }

    @Test
    fun tracksWhatToUploadAndDelete() {
        ActivityLogDatabase(context, NAME).use { database ->
            database.insertLog(log("local.pdf", "2027-01-01 10:00:00"))
            database.insertLog(log("old.pdf", "2026-11-01 10:00:00"), "id-old")
            database.insertLog(log("new.pdf", "2027-01-01 10:00:00"), "id-new")
            assertEquals(mapOf("id-old" to "old.pdf", "id-new" to "new.pdf"), database.logsToUpload(100).mapValues { it.value.title })
            assertEquals(1, database.logsToUpload(1).size)

            database.markSynced(listOf("id-old", "id-new"), emptyList())
            assertTrue(database.logsToUpload(100).isEmpty())
            database.uploadAgain(Timestamp.valueOf("2026-12-02 00:00:00"))
            assertEquals(setOf("id-new"), database.logsToUpload(100).keys)

            database.destroyLog(database.allLogs.single { it.title == "old.pdf" }.id)
            assertEquals(listOf("id-old"), database.webDeletions(100))
            database.markSynced(emptyList(), listOf("id-old"))
            assertTrue(database.webDeletions(100).isEmpty())

            database.forgetWebIds()
            assertTrue(database.logsToUpload(100).isEmpty())
            assertEquals(2, database.allLogs.size)
        }
    }

    private fun log(title: String, time: String) = DownloadLog(title, "", "", time)

    private companion object {
        const val NAME = "ActivityLogDatabaseTest.db"
    }
}
