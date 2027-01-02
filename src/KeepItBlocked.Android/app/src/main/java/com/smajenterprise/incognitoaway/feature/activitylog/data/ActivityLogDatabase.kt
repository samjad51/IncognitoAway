package com.smajenterprise.incognitoaway.feature.activitylog.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activitylog.domain.LogFactory
import java.sql.Timestamp

/**
 * Created by samja on 20-Aug-17.
 */
class ActivityLogDatabase(context: Context?, name: String = DATABASE_NAME) : SQLiteOpenHelper(context, name, null, 2) {
    private val hp: HashMap<*, *>? = null

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE " + LOG_TABLE_NAME +
                    "(" +
                    LOG_COLUMN_ID + " INTEGER PRIMARY KEY," +
                    LOG_COLUMN_TITLE + " TEXT," +
                    LOG_COLUMN_BODY + " TEXT," +
                    LOG_COLUMN_EXTRAS + " TEXT," +
                    LOG_COLUMN_TYPE + " TEXT," +
                    LOG_COLUMN_LOG_TIME + " DATETIME" +
                    ")"
        )
        addWebColumns(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) addWebColumns(db)
    }

    private fun addWebColumns(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE $LOG_TABLE_NAME ADD COLUMN $LOG_COLUMN_WEB_ID TEXT")
        db.execSQL("ALTER TABLE $LOG_TABLE_NAME ADD COLUMN $LOG_COLUMN_UPLOADED INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE $WEB_DELETION_TABLE_NAME ($LOG_COLUMN_WEB_ID TEXT PRIMARY KEY)")
    }

    fun insertLog(
        title: String?,
        body: String?,
        extras: String?,
        type: String?,
        datetime: String?
    ): Boolean {
        val db = this.getWritableDatabase()
        val contentValues = ContentValues()
        contentValues.put(LOG_COLUMN_TITLE, title)
        contentValues.put(LOG_COLUMN_BODY, body)
        contentValues.put(LOG_COLUMN_EXTRAS, extras)
        contentValues.put(LOG_COLUMN_TYPE, type)
        contentValues.put(LOG_COLUMN_LOG_TIME, datetime)
        db.insert(LOG_TABLE_NAME, null, contentValues)
        return true
    }

    /** @param webId identifies the log on the website, or null if it isn't to be uploaded. */
    fun insertLog(log: EventLog?, webId: String? = null): Boolean {
        if (log == null) {
            return false
        }

        val db = this.getWritableDatabase()
        val contentValues = ContentValues()
        contentValues.put(LOG_COLUMN_TITLE, log.title)
        contentValues.put(LOG_COLUMN_BODY, log.body)
        contentValues.put(LOG_COLUMN_EXTRAS, log.extras)
        contentValues.put(LOG_COLUMN_TYPE, log.type)
        contentValues.put(LOG_COLUMN_LOG_TIME, log.timeStamp.toString())
        contentValues.put(LOG_COLUMN_WEB_ID, webId)
        db.insert(LOG_TABLE_NAME, null, contentValues)
        return true
    }

    fun insertCollectionOfLogs(logs: MutableCollection<EventLog?>): Boolean {
        for (log in logs) {
            insertLog(log)
        }
        return true
    }

    fun findByID(id: Int): Cursor {
        val db = this.getReadableDatabase()
        val res = db.rawQuery(
            "SELECT * " +
                    "FROM " + LOG_TABLE_NAME +
                    "WHERE " + LOG_COLUMN_ID + "=" + id,
            null
        )
        return res
    }

    fun numberOfRows(): Int {
        val db = this.getReadableDatabase()
        val numRows = DatabaseUtils.queryNumEntries(db, LOG_TABLE_NAME).toInt()
        return numRows
    }

    fun updateLog(
        id: Int,
        title: String?,
        body: String?,
        extras: String?,
        type: String?,
        datetime: String?
    ): Boolean {
        val db = this.getWritableDatabase()
        val contentValues = ContentValues()
        contentValues.put(LOG_COLUMN_TITLE, title)
        contentValues.put(LOG_COLUMN_BODY, body)
        contentValues.put(LOG_COLUMN_EXTRAS, extras)
        contentValues.put(LOG_COLUMN_TYPE, type)
        contentValues.put(LOG_COLUMN_LOG_TIME, datetime)

        val idAsString = "" + id
        val collectionIds: Array<String> = arrayOf(idAsString)

        db.update(
            LOG_TABLE_NAME,
            contentValues, "id = ? ", collectionIds
        )
        return true
    }

    fun destroyLog(id: Int): Int {
        val db = this.getWritableDatabase()
        val idArgs = arrayOf("" + id)
        db.beginTransaction()
        try {
            db.execSQL(
                "INSERT OR IGNORE INTO $WEB_DELETION_TABLE_NAME " +
                        "SELECT $LOG_COLUMN_WEB_ID FROM $LOG_TABLE_NAME WHERE $LOG_COLUMN_ID = ? AND $LOG_COLUMN_WEB_ID IS NOT NULL",
                idArgs
            )
            val deleted = db.delete(LOG_TABLE_NAME, "$LOG_COLUMN_ID = ?", idArgs)
            db.setTransactionSuccessful()
            return deleted
        } finally {
            db.endTransaction()
        }
    }

    /** Logs to upload, by their web ID. */
    fun logsToUpload(limit: Int): Map<String, EventLog> {
        val logs = LinkedHashMap<String, EventLog>()
        readableDatabase.rawQuery(
            "SELECT * FROM $LOG_TABLE_NAME WHERE $LOG_COLUMN_WEB_ID IS NOT NULL AND $LOG_COLUMN_UPLOADED = 0 ORDER BY $LOG_COLUMN_ID LIMIT $limit", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                createLogFromCursor(cursor)?.let { logs[cursor.getString(cursor.getColumnIndexOrThrow(LOG_COLUMN_WEB_ID))] = it }
            }
        }
        return logs
    }

    /** Web IDs of deleted logs that the website may still have. */
    fun webDeletions(limit: Int): List<String> =
        readableDatabase.rawQuery("SELECT $LOG_COLUMN_WEB_ID FROM $WEB_DELETION_TABLE_NAME LIMIT $limit", null).use { cursor ->
            generateSequence { if (cursor.moveToNext()) cursor.getString(0) else null }.toList()
        }

    /** Records that the website has saved [uploadedIds] and deleted [deletedIds]. */
    fun markSynced(uploadedIds: Collection<String>, deletedIds: Collection<String>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            uploadedIds.forEach { db.execSQL("UPDATE $LOG_TABLE_NAME SET $LOG_COLUMN_UPLOADED = 1 WHERE $LOG_COLUMN_WEB_ID = ?", arrayOf(it)) }
            deletedIds.forEach { db.delete(WEB_DELETION_TABLE_NAME, "$LOG_COLUMN_WEB_ID = ?", arrayOf(it)) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Uploads logs again that were recorded since [since], because the website has lost them. */
    fun uploadAgain(since: Timestamp) {
        writableDatabase.execSQL(
            "UPDATE $LOG_TABLE_NAME SET $LOG_COLUMN_UPLOADED = 0 WHERE $LOG_COLUMN_WEB_ID IS NOT NULL AND $LOG_COLUMN_LOG_TIME >= ?",
            arrayOf(since.toString())
        )
    }

    /** Stops existing logs from being uploaded. */
    fun forgetWebIds() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE $LOG_TABLE_NAME SET $LOG_COLUMN_WEB_ID = NULL, $LOG_COLUMN_UPLOADED = 0")
            db.delete(WEB_DELETION_TABLE_NAME, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun destroyLogs(logs: MutableList<EventLog>): Boolean {
        for (l in logs) {
            destroyLog(l.id)
        }

        return true
    }

    val allLogs: MutableList<EventLog>
        get() {
            val allLogs: MutableList<EventLog> =
                ArrayList<EventLog>()

            val db = this.getReadableDatabase()
            val res = db.rawQuery(
                "SELECT * " +
                        "FROM " + LOG_TABLE_NAME + " " +
                        "ORDER BY " + LOG_COLUMN_LOG_TIME + " DESC",
                null
            )
            res.moveToFirst()

            while (!res.isAfterLast()) {
                val log = createLogFromCursor(res)
                log?.let { allLogs.add(it) }
                res.moveToNext()
            }
            return allLogs
        }

    fun getAllLogs(whereTypeIs: String?): MutableList<EventLog> {
        val allLogs: MutableList<EventLog> = ArrayList<EventLog>()

        val db = this.getReadableDatabase()
        val res = db.rawQuery(
            "SELECT * " +
                    "FROM " + LOG_TABLE_NAME + " " +
                    "WHERE " + LOG_COLUMN_TYPE + "=" + "\"" + whereTypeIs + "\"" +
                    "ORDER BY " + LOG_COLUMN_LOG_TIME + " DESC",
            null
        )
        res.moveToFirst()

        while (!res.isAfterLast()) {
            val log = createLogFromCursor(res)
            log?.let { allLogs.add(it) }
            res.moveToNext()
        }
        return allLogs
    }

    fun getAllLogs(types: Array<String>): MutableList<EventLog> {
        val allLogs: MutableList<EventLog> = ArrayList<EventLog>()

        var typesCSV = ""
        for (s in types) {
            typesCSV += "," + "\"" + s + "\""
        }
        typesCSV = typesCSV.replaceFirst(",".toRegex(), "") //remove the first comma

        val db = this.getReadableDatabase()
        val res = db.rawQuery(
            "SELECT * " +
                    "FROM " + LOG_TABLE_NAME + " " +
                    "WHERE " + LOG_COLUMN_TYPE + " IN (" + typesCSV + ")" +
                    "ORDER BY " + LOG_COLUMN_LOG_TIME + " DESC",
            null
        )
        res.moveToFirst()

        while (!res.isAfterLast()) {
            val log = createLogFromCursor(res)

            log?.let { allLogs.add(it) }
            res.moveToNext()
        }
        return allLogs
    }

    private fun createLogFromCursor(res: Cursor): EventLog? {
        val log = LogFactory.createLog(
            res.getString(res.getColumnIndex(LOG_COLUMN_TITLE)),
            res.getString(res.getColumnIndex(LOG_COLUMN_BODY)),
            res.getString(res.getColumnIndex(LOG_COLUMN_EXTRAS)),
            res.getString(res.getColumnIndex(LOG_COLUMN_TYPE)),
            res.getString(res.getColumnIndex(LOG_COLUMN_LOG_TIME))
        )
        log?.id = res.getInt(res.getColumnIndex(LOG_COLUMN_ID))
        return log
    }

    companion object {
        const val DATABASE_NAME: String = "IncognitoAwayDB.db"
        const val LOG_TABLE_NAME: String = "EventLog"
        const val LOG_COLUMN_ID: String = "ID"
        const val LOG_COLUMN_TITLE: String = "TITLE"
        const val LOG_COLUMN_BODY: String = "BODY"
        const val LOG_COLUMN_TYPE: String = "TYPE"
        const val LOG_COLUMN_EXTRAS: String = "EXTRAS"
        const val LOG_COLUMN_LOG_TIME: String = "LOG_TIME"
        /** Null for logs that aren't uploaded. */
        private const val LOG_COLUMN_WEB_ID = "WEB_ID"
        private const val LOG_COLUMN_UPLOADED = "UPLOADED"
        private const val WEB_DELETION_TABLE_NAME = "WebDeletion"
    }
}
