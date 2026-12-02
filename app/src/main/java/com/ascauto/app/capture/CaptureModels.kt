package com.ascauto.app.capture

data class CaptureSession(
    val id: Long = 0,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val state: String,
    val pausedAtMs: Long? = null,
    val accumulatedPausedMs: Long = 0
)

data class CaptureEvent(
    val id: Long = 0,
    val sessionId: Long,
    val wallTimeMs: Long,
    val monotonicNs: Long,
    val component: String,
    val severity: String,
    val eventType: String,
    val detailsJson: String
) : Comparable<CaptureEvent> {
    override fun compareTo(other: CaptureEvent): Int =
        monotonicNs.compareTo(other.monotonicNs)
}
