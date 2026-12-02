package com.ascauto.app.capture

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

class CaptureRepository(context: Context) {
    private val database = CaptureDatabase(context)

    fun startSession(nowMs: Long = System.currentTimeMillis(), monotonicNs: Long = SystemClock.elapsedRealtimeNanos()):
        CaptureSession {
        val values = ContentValues().apply {
            put("started_at_ms", nowMs)
            put("state", "RUNNING")
            put("accumulated_paused_ms", 0)
        }
        val id = database.writableDatabase.insertOrThrow("sessions", null, values)
        recordEvent(CaptureEvent(
            sessionId = id,
            wallTimeMs = nowMs,
            monotonicNs = monotonicNs,
            component = "CAPTURE",
            severity = "INFO",
            eventType = "SESSION_STARTED",
            detailsJson = JSONObject().put("offlineCapture", true).toString()
        ))
        return CaptureSession(id, nowMs, null, "RUNNING")
    }

    fun activeSession(): CaptureSession? {
        val cursor = database.readableDatabase.rawQuery(
            "SELECT id,started_at_ms,ended_at_ms,state,paused_at_ms,accumulated_paused_ms FROM sessions ORDER BY id DESC LIMIT 1",
            null
        )
        return cursor.use { if (it.moveToFirst()) readSession(it) else null }
            ?.takeIf { it.endedAtMs == null }
    }

    fun pauseSession(session: CaptureSession, nowMs: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put("state", "PAUSED")
            put("paused_at_ms", nowMs)
        }
        database.writableDatabase.update("sessions", values, "id=?", arrayOf(session.id.toString()))
    }

    fun resumeSession(session: CaptureSession, nowMs: Long = System.currentTimeMillis()) {
        val pausedAt = session.pausedAtMs ?: nowMs
        val elapsed = (nowMs - pausedAt).coerceAtLeast(0)
        val values = ContentValues().apply {
            put("state", "RUNNING")
            putNull("paused_at_ms")
            put("accumulated_paused_ms", session.accumulatedPausedMs + elapsed)
        }
        database.writableDatabase.update("sessions", values, "id=?", arrayOf(session.id.toString()))
    }

    fun finishSession(session: CaptureSession, nowMs: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put("ended_at_ms", nowMs)
            put("state", "FINISHED")
        }
        database.writableDatabase.update("sessions", values, "id=?", arrayOf(session.id.toString()))
        recordEvent(CaptureEvent(
            sessionId = session.id,
            wallTimeMs = nowMs,
            monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "CAPTURE",
            severity = "INFO",
            eventType = "SESSION_FINISHED",
            detailsJson = JSONObject().put("endedByUser", true).toString()
        ))
    }

    fun recordEvent(event: CaptureEvent): Long {
        val values = ContentValues().apply {
            put("session_id", event.sessionId)
            put("wall_time_ms", event.wallTimeMs)
            put("monotonic_ns", event.monotonicNs)
            put("component", event.component)
            put("severity", event.severity)
            put("event_type", event.eventType)
            put("details_json", event.detailsJson)
        }
        return database.writableDatabase.insertOrThrow("events", null, values)
    }

    fun recordEventDeduplicated(event: CaptureEvent, windowMs: Long = 1_000): Long {
        val cursor = database.readableDatabase.rawQuery(
            """
            SELECT wall_time_ms FROM events
            WHERE session_id=? AND component=? AND event_type=? AND details_json=?
            ORDER BY monotonic_ns DESC LIMIT 1
            """.trimIndent(),
            arrayOf(
                event.sessionId.toString(),
                event.component,
                event.eventType,
                event.detailsJson
            )
        )
        val duplicate = cursor.use {
            it.moveToFirst() && kotlin.math.abs(it.getLong(0) - event.wallTimeMs) <= windowMs
        }
        return if (duplicate) -1 else recordEvent(event)
    }

    fun recordDevice(sessionId: Long, observedAtMs: Long, deviceName: String?, vendorId: Int?,
                      productId: Int?, deviceClass: Int?, deviceSubclass: Int?, interfaceCount: Int?,
                      descriptorJson: JSONObject) {
        val values = ContentValues().apply {
            put("session_id", sessionId)
            put("observed_at_ms", observedAtMs)
            put("device_name", deviceName)
            if (vendorId != null) put("vendor_id", vendorId)
            if (productId != null) put("product_id", productId)
            if (deviceClass != null) put("device_class", deviceClass)
            if (deviceSubclass != null) put("device_subclass", deviceSubclass)
            if (interfaceCount != null) put("interface_count", interfaceCount)
            put("descriptor_json", descriptorJson.toString())
        }
        database.writableDatabase.insertOrThrow("devices", null, values)
    }

    fun events(sessionId: Long): List<CaptureEvent> {
        val result = mutableListOf<CaptureEvent>()
        val cursor = database.readableDatabase.rawQuery(
            "SELECT id,session_id,wall_time_ms,monotonic_ns,component,severity,event_type,details_json FROM events WHERE session_id=? ORDER BY monotonic_ns ASC",
            arrayOf(sessionId.toString())
        )
        cursor.use {
            while (it.moveToNext()) result += CaptureEvent(
                it.getLong(0), it.getLong(1), it.getLong(2), it.getLong(3),
                it.getString(4), it.getString(5), it.getString(6), it.getString(7)
            )
        }
        return result
    }

    fun eventCount(sessionId: Long): Int {
        val cursor = database.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM events WHERE session_id=?",
            arrayOf(sessionId.toString())
        )
        return cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun deviceDescriptors(sessionId: Long): String {
        val array = JSONArray()
        val cursor = database.readableDatabase.rawQuery(
            "SELECT observed_at_ms,device_name,vendor_id,product_id,device_class,device_subclass,interface_count,descriptor_json FROM devices WHERE session_id=? ORDER BY observed_at_ms",
            arrayOf(sessionId.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                val row = JSONObject()
                row.put("observedAtMs", it.getLong(0))
                row.put("deviceName", if (it.isNull(1)) JSONObject.NULL else it.getString(1))
                row.put("vendorId", if (it.isNull(2)) JSONObject.NULL else it.getInt(2))
                row.put("productId", if (it.isNull(3)) JSONObject.NULL else it.getInt(3))
                row.put("deviceClass", if (it.isNull(4)) JSONObject.NULL else it.getInt(4))
                row.put("deviceSubclass", if (it.isNull(5)) JSONObject.NULL else it.getInt(5))
                row.put("interfaceCount", if (it.isNull(6)) JSONObject.NULL else it.getInt(6))
                row.put("descriptor", JSONObject(it.getString(7)))
                array.put(row)
            }
        }
        return array.toString(2)
    }

    fun latestFinishedOrActive(): CaptureSession? =
        activeSession() ?: run {
            val cursor = database.readableDatabase.rawQuery(
                "SELECT id,started_at_ms,ended_at_ms,state,paused_at_ms,accumulated_paused_ms FROM sessions ORDER BY id DESC LIMIT 1",
                null
            )
            cursor.use { if (it.moveToFirst()) readSession(it) else null }
        }

    fun close() = database.close()

    private fun readSession(cursor: Cursor): CaptureSession =
        CaptureSession(
            id = cursor.getLong(0),
            startedAtMs = cursor.getLong(1),
            endedAtMs = cursor.takeIf { !it.isNull(2) }?.getLong(2),
            state = cursor.getString(3),
            pausedAtMs = cursor.takeIf { !it.isNull(4) }?.getLong(4),
            accumulatedPausedMs = cursor.getLong(5)
        )
}
