package com.smajenterprise.incognitoaway.feature.activitylog.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityLogDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun deleteDatabase() {
        context.deleteDatabase(NAME)
    }

    @Test
    fun readsBackWhatWasSavedNewestFirst() {
        val closedTab = EventLog(EventLog.Type.INCOGNITO_TAB, "Chrome", "Close all \"incognito\" tabs", recordedAt = 3, wasBlocked = true)
        val video = EventLog(EventLog.Type.MULTIMEDIA, "It's a video", "www.youtube.com", recordedAt = 1)
        ActivityLogDatabase(context, NAME).use { database ->
            database.insert(closedTab)
            database.insert(video)
            database.insert(download("file.pdf", 2))

            assertEquals(listOf(3L, 2L, 1L), database.logs().map { it.recordedAt })
            assertEquals(closedTab, database.logs().first().copy(id = 0))
            assertEquals(listOf(video), database.logs(EventLog.Type.MULTIMEDIA).map { it.copy(id = 0) })
        }
    }

    @Test
    fun tracksWhatToUploadAndDelete() {
        ActivityLogDatabase(context, NAME).use { database ->
            database.insert(download("local.pdf", 200))
            database.insert(download("old.pdf", 100), "id-old")
            database.insert(download("new.pdf", 200), "id-new")
            assertEquals(mapOf("id-old" to "old.pdf", "id-new" to "new.pdf"), database.logsToUpload(100).mapValues { it.value.title })
            assertEquals(1, database.logsToUpload(1).size)

            database.markSynced(listOf("id-old", "id-new"), emptyList())
            assertTrue(database.logsToUpload(100).isEmpty())
            database.uploadAgain(since = 150)
            assertEquals(setOf("id-new"), database.logsToUpload(100).keys)

            database.delete(database.logs().filter { it.title != "new.pdf" })
            assertEquals(listOf("new.pdf"), database.logs().map { it.title })
            assertEquals(listOf("id-old"), database.webDeletions(100))
            database.markSynced(emptyList(), listOf("id-old"))
            assertTrue(database.webDeletions(100).isEmpty())

            database.forgetWebIds()
            assertTrue(database.logsToUpload(100).isEmpty())
            assertEquals(1, database.logs().size)
        }
    }

    private fun download(title: String, recordedAt: Long) = EventLog(EventLog.Type.DOWNLOAD, title, "", recordedAt)

    private companion object {
        const val NAME = "ActivityLogDatabaseTest.db"
    }
}
