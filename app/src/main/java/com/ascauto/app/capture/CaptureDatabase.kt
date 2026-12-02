package com.ascauto.app.capture

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class CaptureDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "asc_homologation_capture.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                started_at_ms INTEGER NOT NULL,
                ended_at_ms INTEGER,
                state TEXT NOT NULL,
                paused_at_ms INTEGER,
                accumulated_paused_ms INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL,
                wall_time_ms INTEGER NOT NULL,
                monotonic_ns INTEGER NOT NULL,
                component TEXT NOT NULL,
                severity TEXT NOT NULL,
                event_type TEXT NOT NULL,
                details_json TEXT NOT NULL,
                FOREIGN KEY(session_id) REFERENCES sessions(id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE devices (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                session_id INTEGER NOT NULL,
                observed_at_ms INTEGER NOT NULL,
                device_name TEXT,
                vendor_id INTEGER,
                product_id INTEGER,
                device_class INTEGER,
                device_subclass INTEGER,
                interface_count INTEGER,
                descriptor_json TEXT NOT NULL,
                FOREIGN KEY(session_id) REFERENCES sessions(id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_events_session_time ON events(session_id, monotonic_ns)")
        db.execSQL("CREATE INDEX idx_devices_session ON devices(session_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS devices")
        db.execSQL("DROP TABLE IF EXISTS events")
        db.execSQL("DROP TABLE IF EXISTS sessions")
        onCreate(db)
    }
}
