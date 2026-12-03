package com.ascauto.app.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ascauto.app.R
import com.ascauto.app.capture.HomologationCaptureActivity
import com.ascauto.app.diagnostics.DiagnosticsStore
import com.ascauto.app.usb.UsbConnectionInspector
import com.ascauto.app.usb.UsbMonitorStatus
import com.ascauto.app.usb.UsbPermissionResult
import org.json.JSONObject

class CaptureService : Service() {
    companion object {
        const val ACTION_START = "com.ascauto.app.capture.START"
        const val ACTION_PAUSE = "com.ascauto.app.capture.PAUSE"
        const val ACTION_RESUME = "com.ascauto.app.capture.RESUME"
        const val ACTION_FINISH = "com.ascauto.app.capture.FINISH"
        const val ACTION_USB_PERMISSION = "com.ascauto.app.capture.USB_PERMISSION"
        const val CHANNEL_ID = "asc_homologation_capture"
    }

    private lateinit var repository: CaptureRepository
    private var activeSession: CaptureSession? = null
    private var lastUsbFingerprint: String? = null
    private var usbMonitorStatus = UsbMonitorStatus(receiverRegistered = false)
    private var finishing = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val session = activeSession
                ?.takeIf { it.endedAtMs == null && it.state == "RUNNING" } ?: return
            val device = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE,
                    android.hardware.usb.UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<android.hardware.usb.UsbDevice>(UsbManager.EXTRA_DEVICE)
            }
            val accessory = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(UsbManager.EXTRA_ACCESSORY,
                    android.hardware.usb.UsbAccessory::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<android.hardware.usb.UsbAccessory>(
                    UsbManager.EXTRA_ACCESSORY
                )
            }
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                    UsbCaptureCollector.recordAttached(context, repository, session, device)
                UsbManager.ACTION_USB_DEVICE_DETACHED ->
                    UsbCaptureCollector.recordDetached(context, repository, session, device)
                UsbManager.ACTION_USB_ACCESSORY_ATTACHED ->
                    UsbCaptureCollector.recordAccessoryAttached(
                        context, repository, session, accessory
                    )
                UsbManager.ACTION_USB_ACCESSORY_DETACHED ->
                    UsbCaptureCollector.recordAccessoryDetached(
                        context, repository, session, accessory
                    )
                ACTION_USB_PERMISSION ->
                    UsbCaptureCollector.recordPermissionResult(
                        context,
                        repository,
                        session,
                        device,
                        UsbPermissionResult.fromPermissionExtra(
                            intent.hasExtra(UsbManager.EXTRA_PERMISSION_GRANTED),
                            intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                        )
                    )
            }
            if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED ||
                intent.action == UsbManager.ACTION_USB_ACCESSORY_ATTACHED
            ) {
                recordAndroidAutoObservation(context, session)
            }
            recordUsbObservation(session, intent.action ?: "UNKNOWN_BROADCAST")
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = CaptureRepository(this)
        createChannel()
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_ATTACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_DETACHED)
            addAction(ACTION_USB_PERMISSION)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        try {
            ContextCompat.registerReceiver(
                this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
            )
            usbMonitorStatus = UsbMonitorStatus(receiverRegistered = true)
            DiagnosticsStore.add("USB_MONITOR_RECEIVER_REGISTERED")
        } catch (error: SecurityException) {
            usbMonitorStatus = UsbMonitorStatus(
                receiverRegistered = false,
                initializationError = error.javaClass.simpleName
            )
            DiagnosticsStore.add(
                "USB_MONITOR_RECEIVER_INITIALIZATION_FAILED: ${error.javaClass.simpleName}"
            )
        } catch (error: IllegalArgumentException) {
            usbMonitorStatus = UsbMonitorStatus(
                receiverRegistered = false,
                initializationError = error.javaClass.simpleName
            )
            DiagnosticsStore.add(
                "USB_MONITOR_RECEIVER_INITIALIZATION_FAILED: ${error.javaClass.simpleName}"
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeSession = repository.activeSession()
        when (intent?.action) {
            ACTION_START -> {
                finishing = false
                activeSession?.takeIf { it.endedAtMs == null } ?: repository.startSession().also {
                    activeSession = it
                }
                startForeground(3001, notification("Captura em andamento"))
                recordUsbMonitorStatus(activeSession!!)
                recordSystemSnapshot("SESSION_START_REQUESTED")
                recordUsbObservation(activeSession!!, "SESSION_START", force = true)
                recordVisibleUsbObjects(activeSession!!)
            }
            ACTION_PAUSE -> {
                activeSession?.let {
                    repository.pauseSession(it)
                    activeSession = activeSession()?.copy(state = "PAUSED", pausedAtMs = System.currentTimeMillis())
                    startForeground(3001, notification("Captura pausada"))
                    recordSystemSnapshot("SESSION_PAUSED")
                }
            }
            ACTION_RESUME -> {
                activeSession?.let {
                    val refreshed = activeSession() ?: it
                    repository.resumeSession(refreshed)
                    activeSession = activeSession()?.copy(state = "RUNNING")
                    startForeground(3001, notification("Captura retomada"))
                    activeSession?.let(::recordUsbMonitorStatus)
                    recordSystemSnapshot("SESSION_RESUMED")
                    activeSession?.let {
                        recordUsbObservation(it, "SESSION_RESUMED", force = true)
                    }
                }
            }
            ACTION_FINISH -> {
                activeSession?.let {
                    finishing = true
                    recordUsbObservation(it, "SESSION_FINISHED", force = true)
                    repository.finishSession(it)
                    activeSession = null
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        if (intent?.action == null && activeSession != null) {
            startForeground(3001, notification("Captura em andamento"))
            activeSession?.let {
                recordUsbMonitorStatus(it)
                recordSystemSnapshot("SERVICE_RESTORED")
                recordUsbObservation(it, "SERVICE_RESTORED", force = true)
                recordVisibleUsbObjects(it)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (!finishing) {
            activeSession?.let {
                repository.recordEventDeduplicated(CaptureEvent(
                    sessionId = it.id,
                    wallTimeMs = System.currentTimeMillis(),
                    monotonicNs = SystemClock.elapsedRealtimeNanos(),
                    component = "CAPTURE",
                    severity = "WARNING",
                    eventType = "SESSION_SERVICE_INTERRUPTED",
                    detailsJson = JSONObject()
                        .put("reason", "SERVICE_DESTROYED")
                        .put("sessionState", it.state)
                        .toString()
                ))
            }
        }
        if (usbMonitorStatus.receiverRegistered) {
            try {
                unregisterReceiver(usbReceiver)
            } catch (error: IllegalArgumentException) {
                DiagnosticsStore.add(
                    "USB_MONITOR_RECEIVER_UNREGISTER_FAILED: ${error.javaClass.simpleName}"
                )
            }
        }
        repository.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Captura de homologacao",
                NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(text: String): Notification {
        val intent = Intent(this, HomologationCaptureActivity::class.java)
        val pending = PendingIntent.getActivity(this, 3101, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_IMMUTABLE else 0)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("ASC Auto - Homologacao USB")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pending)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun activeSession() = repository.activeSession()

    private fun recordSystemSnapshot(eventType: String) {
        val session = activeSession ?: return
        val usbManager = getSystemService(USB_SERVICE) as UsbManager
        val usbObservation = UsbConnectionInspector.observe(this)
        val androidAuto = AndroidAutoPackageInspector.inspect(this)
        val details = JSONObject()
            .put("usbHostDeviceCount", usbManager.deviceList.size)
            .put("usbAccessoryCount", usbManager.accessoryList.orEmpty().size)
            .put("usbObservation", UsbConnectionInspector.toJson(
                usbObservation, "SYSTEM_SNAPSHOT"
            ))
            .put("androidRelease", Build.VERSION.RELEASE)
            .put("apiLevel", Build.VERSION.SDK_INT)
            .put("androidAutoStatus", androidAuto.status.name)
            .put("androidAutoVisibleToApp", androidAuto.visibleToApp)
            .put("androidAutoDetail", androidAuto.detail)
            .put("androidAutoVersionName", androidAuto.versionName ?: JSONObject.NULL)
            .put("androidAutoVersionCode", androidAuto.versionCode ?: JSONObject.NULL)
            .put("captureService", "FOREGROUND_CONNECTED_DEVICE")
            .put("usbMonitor", usbMonitorStatus.toJson())
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(), component = "ANDROID",
            severity = "INFO", eventType = eventType, detailsJson = details.toString()
        ))
    }

    private fun recordAndroidAutoObservation(context: Context, session: CaptureSession) {
        val androidAuto = AndroidAutoPackageInspector.inspect(context)
        val details = JSONObject()
            .put("androidAutoStatus", androidAuto.status.name)
            .put("androidAutoVisibleToApp", androidAuto.visibleToApp)
            .put("androidAutoDetail", androidAuto.detail)
            .put("androidAutoVersionName", androidAuto.versionName ?: JSONObject.NULL)
            .put("androidAutoVersionCode", androidAuto.versionCode ?: JSONObject.NULL)
            .put("applicationObservedPackageState", "PUBLIC_API_PACKAGE_LOOKUP")
            .put("internalAndroidAutoStateAccessible", false)
            .put("triggeredByUsbAttachment", true)
            .put("androidAutoAttemptObserved", false)
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(), component = "ANDROID_AUTO",
            severity = "INFO", eventType = "ANDROID_AUTO_PUBLIC_STATE_OBSERVED",
            detailsJson = details.toString()
        ))
    }

    private fun recordVisibleUsbObjects(session: CaptureSession) {
        val usbManager = getSystemService(USB_SERVICE) as UsbManager
        usbManager.deviceList.values.forEach { device ->
            UsbCaptureCollector.recordVisibleDeviceSnapshot(this, repository, session, device)
        }
        usbManager.accessoryList.orEmpty().forEach { accessory ->
            UsbCaptureCollector.recordAccessorySnapshot(
                this, repository, session, accessory
            )
        }
    }

    private fun recordUsbObservation(
        session: CaptureSession,
        trigger: String,
        force: Boolean = false
    ) {
        val observation = UsbConnectionInspector.observe(this)
        val fingerprint = observation.fingerprint()
        if (!force && fingerprint == lastUsbFingerprint) return
        lastUsbFingerprint = fingerprint
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id,
            wallTimeMs = observation.observedAtMs,
            monotonicNs = observation.monotonicNanos,
            component = "USB_STATE",
            severity = "INFO",
            eventType = if (force) "USB_STATE_SNAPSHOT" else "USB_STATE_CHANGED",
            detailsJson = UsbConnectionInspector.toJson(observation, trigger)
                .put("monitorStatus", usbMonitorStatus.toJson())
                .toString()
        ))
    }

    private fun recordUsbMonitorStatus(session: CaptureSession) {
        val failed = usbMonitorStatus.state == "INITIALIZATION_FAILED"
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id,
            wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB_MONITOR",
            severity = if (failed) "ERROR" else "INFO",
            eventType = "USB_MONITOR_RECEIVER_${usbMonitorStatus.state}",
            detailsJson = usbMonitorStatus.toJson().toString()
        ))
    }
}
