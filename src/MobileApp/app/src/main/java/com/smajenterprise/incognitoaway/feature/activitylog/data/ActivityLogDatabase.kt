package com.smajenterprise.incognitoaway.feature.activitylog.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activitylog.domain.LogFactory

/**
 * Created by samja on 20-Aug-17.
 */
class ActivityLogDatabase(context: Context?) : SQLiteOpenHelper(context, DATABASE_NAME, null, 1) {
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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS " + DATABASE_NAME)
        onCreate(db)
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

    fun insertLog(log: EventLog?): Boolean {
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
        return db.delete(
            LOG_TABLE_NAME,
            "id = ? ", arrayOf<String>("" + id)
        )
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
    }
}
