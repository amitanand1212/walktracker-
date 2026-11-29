package com.lushapp.walktracker.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject

/**
 * One-time import of data saved by the previous React Native build (v1.0.x).
 *
 * That build kept goal, history and the tracking toggle in AsyncStorage, which
 * on Android is the SQLite database "RKStorage". Users updating from Play would
 * otherwise lose their history. If the database isn't there (fresh install),
 * this does nothing. Any failure is swallowed: losing old history is better
 * than crashing on launch.
 */
object LegacyMigration {
    private const val PREFS = "walk_tracker_migration"
    private const val KEY_DONE = "rn_import_done"
    private const val DB_NAME = "RKStorage"
    private const val KEY_V2 = "walk-tracker:data:v2"
    private const val KEY_V1 = "walk-tracker:data:v1"

    fun run(ctx: Context) {
        val flags = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (flags.getBoolean(KEY_DONE, false)) return

        runCatching { import(ctx) }
        flags.edit().putBoolean(KEY_DONE, true).apply()
    }

    private fun import(ctx: Context) {
        val dbFile = ctx.getDatabasePath(DB_NAME)
        if (!dbFile.exists()) return

        val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        val (v2, v1) = db.use { readValue(it, KEY_V2) to readValue(it, KEY_V1) }

        if (v2 != null) {
            val o = JSONObject(v2)
            WalkRepository.importLegacy(
                goal = o.optInt("goal", 0).takeIf { it > 0 },
                tracking = if (o.has("tracking")) o.optBoolean("tracking", true) else null,
                manual = jsonDays(o.optJSONObject("manual")),
            )
            StepStore.importHistory(jsonDays(o.optJSONObject("sensor")))
            return
        }

        if (v1 != null) {
            val o = JSONObject(v1)
            // v1 kept one number per day. Today's entry was last written by the
            // sensor service, which is still counting, so skip it to avoid
            // counting today twice.
            val logs = jsonDays(o.optJSONObject("logs")) - StepStore.today()
            WalkRepository.importLegacy(
                goal = o.optInt("goal", 0).takeIf { it > 0 },
                tracking = if (o.has("tracking")) o.optBoolean("tracking", true) else null,
                manual = emptyMap(),
            )
            StepStore.importHistory(logs)
        }
    }

    private fun readValue(db: SQLiteDatabase, key: String): String? =
        db.rawQuery(
            "SELECT value FROM catalystLocalStorage WHERE key = ?", arrayOf(key)
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    private fun jsonDays(o: JSONObject?): Map<String, Int> {
        if (o == null) return emptyMap()
        return o.keys().asSequence()
            .associateWith { o.optInt(it, 0) }
            .filterValues { it > 0 }
    }
}
