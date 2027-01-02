package com.smajenterprise.incognitoaway.feature.activitylog.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.content.contentValuesOf
import androidx.core.database.sqlite.transaction
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog

/** The activity recorded on this phone, and what the website still has to be told about it. */
class ActivityLogDatabase(context: Context, name: String = "activity.db") : SQLiteOpenHelper(context, name, null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $LOGS (
                $ID INTEGER PRIMARY KEY,
                $TYPE TEXT NOT NULL,
                $TITLE TEXT NOT NULL,
                $BODY TEXT NOT NULL,
                $RECORDED_AT INTEGER NOT NULL,
                $WAS_BLOCKED INTEGER NOT NULL,
                $WEB_ID TEXT,
                $UPLOADED INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE TABLE $WEB_DELETIONS ($WEB_ID TEXT PRIMARY KEY)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** @param webId identifies the log on the website, or null if it isn't to be uploaded. */
    fun insert(log: EventLog, webId: String? = null) {
        writableDatabase.insertOrThrow(
            LOGS, null, contentValuesOf(
                TYPE to log.type.id,
                TITLE to log.title,
                BODY to log.body,
                RECORDED_AT to log.recordedAt,
                WAS_BLOCKED to log.wasBlocked,
                WEB_ID to webId
            )
        )
    }

    /** Newest first. [type] is null for every type. */
    fun logs(type: EventLog.Type? = null): List<EventLog> =
        readableDatabase.query(LOGS, null, type?.let { "$TYPE = ?" }, type?.let { arrayOf(it.id) }, null, null, "$RECORDED_AT DESC, $ID DESC")
            .use { cursor -> cursor.map { it.toLog() } }

    fun delete(logs: Collection<EventLog>) = writableDatabase.transaction {
        logs.forEach { log ->
            execSQL("INSERT OR IGNORE INTO $WEB_DELETIONS SELECT $WEB_ID FROM $LOGS WHERE $ID = ? AND $WEB_ID IS NOT NULL", arrayOf(log.id))
            delete(LOGS, "$ID = ?", arrayOf(log.id.toString()))
        }
    }

    /** Logs to upload, by their web ID. */
    fun logsToUpload(limit: Int): Map<String, EventLog> =
        readableDatabase.query(LOGS, null, "$WEB_ID IS NOT NULL AND $UPLOADED = 0", null, null, null, ID, limit.toString())
            .use { cursor -> cursor.map { it.getString(it.getColumnIndexOrThrow(WEB_ID)) to it.toLog() } }
            .toMap()

    /** Web IDs of deleted logs that the website may still have. */
    fun webDeletions(limit: Int): List<String> =
        readableDatabase.query(WEB_DELETIONS, arrayOf(WEB_ID), null, null, null, null, null, limit.toString())
            .use { cursor -> cursor.map { it.getString(0) } }

    /** Records that the website has saved [uploadedIds] and deleted [deletedIds]. */
    fun markSynced(uploadedIds: Collection<String>, deletedIds: Collection<String>) = writableDatabase.transaction {
        uploadedIds.forEach { update(LOGS, contentValuesOf(UPLOADED to true), "$WEB_ID = ?", arrayOf(it)) }
        deletedIds.forEach { delete(WEB_DELETIONS, "$WEB_ID = ?", arrayOf(it)) }
    }

    /** Uploads logs again that were recorded since [since], because the website has lost them. */
    fun uploadAgain(since: Long) {
        writableDatabase.update(LOGS, contentValuesOf(UPLOADED to false), "$WEB_ID IS NOT NULL AND $RECORDED_AT >= ?", arrayOf(since.toString()))
    }

    /** Stops existing logs from being uploaded. */
    fun forgetWebIds() = writableDatabase.transaction {
        update(LOGS, ContentValues().apply { putNull(WEB_ID); put(UPLOADED, false) }, null, null)
        delete(WEB_DELETIONS, null, null)
    }

    private fun Cursor.toLog() = EventLog(
        type = EventLog.Type.fromId(getString(getColumnIndexOrThrow(TYPE))),
        title = getString(getColumnIndexOrThrow(TITLE)),
        body = getString(getColumnIndexOrThrow(BODY)),
        recordedAt = getLong(getColumnIndexOrThrow(RECORDED_AT)),
        wasBlocked = getInt(getColumnIndexOrThrow(WAS_BLOCKED)) != 0,
        id = getLong(getColumnIndexOrThrow(ID))
    )

    private fun <T> Cursor.map(read: (Cursor) -> T): List<T> = buildList { while (moveToNext()) add(read(this@map)) }

    private companion object {
        const val LOGS = "logs"
        const val ID = "id"
        const val TYPE = "type"
        const val TITLE = "title"
        const val BODY = "body"
        const val RECORDED_AT = "recorded_at"
        const val WAS_BLOCKED = "was_blocked"
        /** Null for logs that aren't uploaded. */
        const val WEB_ID = "web_id"
        const val UPLOADED = "uploaded"
        const val WEB_DELETIONS = "web_deletions"
    }
}
