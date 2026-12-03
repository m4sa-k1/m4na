package me.m4sak1.m4na

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class StudyDatabase(context: Context) : SQLiteOpenHelper(context, "m4na_study.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE subjects (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                color_argb INTEGER NOT NULL,
                sort_order INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE study_sessions (
                id TEXT PRIMARY KEY,
                subject_id TEXT NOT NULL,
                mode TEXT NOT NULL,
                started_at INTEGER NOT NULL,
                ended_at INTEGER NOT NULL,
                duration_sec INTEGER NOT NULL,
                pomodoro_sets INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_sessions_started ON study_sessions(started_at)")
        db.execSQL("CREATE INDEX idx_sessions_subject ON study_sessions(subject_id)")

        seedDefaultSubjects(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    private fun seedDefaultSubjects(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            Triple("英語", 0xFF1A73E8L, 0),
            Triple("数学", 0xFFFF1744L, 1),
            Triple("プログラミング", 0xFF00C853L, 2),
            Triple("読書・資格", 0xFFFF9800L, 3)
        )
        for ((name, color, order) in defaults) {
            val cv = ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("name", name)
                put("color_argb", color)
                put("sort_order", order)
                put("created_at", now)
            }
            db.insert("subjects", null, cv)
        }
    }

    fun getSubjects(): List<Subject> {
        val list = mutableListOf<Subject>()
        readableDatabase.rawQuery(
            "SELECT id, name, color_argb, sort_order, created_at FROM subjects ORDER BY sort_order ASC, created_at ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += Subject(
                    id = c.getString(0),
                    name = c.getString(1),
                    colorArgb = c.getLong(2),
                    sortOrder = c.getInt(3),
                    createdAt = c.getLong(4)
                )
            }
        }
        return list
    }

    fun upsertSubject(subject: Subject) {
        val cv = ContentValues().apply {
            put("id", subject.id)
            put("name", subject.name)
            put("color_argb", subject.colorArgb)
            put("sort_order", subject.sortOrder)
            put("created_at", subject.createdAt)
        }
        writableDatabase.insertWithOnConflict("subjects", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun updateSubjectOrders(orderedIds: List<String>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            orderedIds.forEachIndexed { index, id ->
                val cv = ContentValues().apply { put("sort_order", index) }
                db.update("subjects", cv, "id = ?", arrayOf(id))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteSubject(subjectId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("subjects", "id = ?", arrayOf(subjectId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllSessions(): List<StudySession> {
        val list = mutableListOf<StudySession>()
        readableDatabase.rawQuery(
            "SELECT id, subject_id, mode, started_at, ended_at, duration_sec, pomodoro_sets FROM study_sessions ORDER BY started_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list += StudySession(
                    id = c.getString(0),
                    subjectId = c.getString(1),
                    mode = StudyMode.fromId(c.getString(2)),
                    startedAt = c.getLong(3),
                    endedAt = c.getLong(4),
                    durationSec = c.getLong(5),
                    pomodoroSets = c.getInt(6)
                )
            }
        }
        return list
    }

    fun insertSession(session: StudySession) {
        if (session.durationSec <= 0) return
        val cv = ContentValues().apply {
            put("id", session.id)
            put("subject_id", session.subjectId)
            put("mode", session.mode.id)
            put("started_at", session.startedAt)
            put("ended_at", session.endedAt)
            put("duration_sec", session.durationSec)
            put("pomodoro_sets", session.pomodoroSets)
        }
        writableDatabase.insertWithOnConflict("study_sessions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteSession(sessionId: String) {
        writableDatabase.delete("study_sessions", "id = ?", arrayOf(sessionId))
    }

    fun exportBackupJson(prefs: StudyPreferences): String {
        val root = JSONObject()
        root.put("app", "m4na")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val subjectsArr = JSONArray()
        for (s in getSubjects()) {
            subjectsArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("colorArgb", s.colorArgb)
                    put("sortOrder", s.sortOrder)
                    put("createdAt", s.createdAt)
                }
            )
        }
        root.put("subjects", subjectsArr)

        val sessionsArr = JSONArray()
        for (sess in getAllSessions()) {
            sessionsArr.put(
                JSONObject().apply {
                    put("id", sess.id)
                    put("subjectId", sess.subjectId)
                    put("mode", sess.mode.id)
                    put("startedAt", sess.startedAt)
                    put("endedAt", sess.endedAt)
                    put("durationSec", sess.durationSec)
                    put("pomodoroSets", sess.pomodoroSets)
                }
            )
        }
        root.put("sessions", sessionsArr)
        root.put("settings", prefs.exportJson())
        return root.toString(2)
    }

    fun importBackupJson(jsonText: String, replaceAll: Boolean, prefs: StudyPreferences): Pair<Int, Int> {
        val root = JSONObject(jsonText)
        if (root.optString("app") != "m4na") {
            throw IllegalArgumentException("m4na のバックアップファイルではありません")
        }
        val subjectsArr = root.optJSONArray("subjects") ?: JSONArray()
        val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()

        val db = writableDatabase
        db.beginTransaction()
        try {
            if (replaceAll) {
                db.delete("study_sessions", null, null)
                db.delete("subjects", null, null)
            }
            for (i in 0 until subjectsArr.length()) {
                val o = subjectsArr.getJSONObject(i)
                val cv = ContentValues().apply {
                    put("id", o.getString("id"))
                    put("name", o.getString("name"))
                    put("color_argb", o.getLong("colorArgb"))
                    put("sort_order", o.optInt("sortOrder", i))
                    put("created_at", o.optLong("createdAt", System.currentTimeMillis()))
                }
                db.insertWithOnConflict("subjects", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            for (i in 0 until sessionsArr.length()) {
                val o = sessionsArr.getJSONObject(i)
                val cv = ContentValues().apply {
                    put("id", o.getString("id"))
                    put("subject_id", o.getString("subjectId"))
                    put("mode", o.optString("mode", StudyMode.Stopwatch.id))
                    put("started_at", o.getLong("startedAt"))
                    put("ended_at", o.getLong("endedAt"))
                    put("duration_sec", o.getLong("durationSec"))
                    put("pomodoro_sets", o.optInt("pomodoroSets", 0))
                }
                db.insertWithOnConflict("study_sessions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        root.optJSONObject("settings")?.let { prefs.importJson(it) }
        return subjectsArr.length() to sessionsArr.length()
    }
}
