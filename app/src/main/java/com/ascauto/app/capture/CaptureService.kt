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

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val session = activeSession ?: return
            val device = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE,
                    android.hardware.usb.UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<android.hardware.usb.UsbDevice>(UsbManager.EXTRA_DEVICE)
            }
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                    UsbCaptureCollector.recordAttached(context, repository, session, device)
                UsbManager.ACTION_USB_DEVICE_DETACHED ->
                    UsbCaptureCollector.recordDetached(context, repository, session, device)
                ACTION_USB_PERMISSION ->
                    UsbCaptureCollector.recordPermission(context, repository, session, device,
                        intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false))
            }
            recordAndroidAutoObservation(context, session)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = CaptureRepository(this)
        createChannel()
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeSession = repository.activeSession()
        when (intent?.action) {
            ACTION_START -> {
                activeSession?.takeIf { it.endedAtMs == null } ?: repository.startSession().also {
                    activeSession = it
                }
                startForeground(3001, notification("Captura em andamento"))
                recordSystemSnapshot("SESSION_START_REQUESTED")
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
                    recordSystemSnapshot("SESSION_RESUMED")
                }
            }
            ACTION_FINISH -> {
                activeSession?.let {
                    repository.finishSession(it)
                    activeSession = null
                    recordSystemSnapshot("SESSION_FINISHED")
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        if (intent?.action == null && activeSession != null) {
            startForeground(3001, notification("Captura em andamento"))
        }
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(usbReceiver)
        } catch (_: IllegalArgumentException) {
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
        val details = JSONObject()
            .put("usbDeviceCount", usbManager.deviceList.size)
            .put("androidRelease", Build.VERSION.RELEASE)
            .put("apiLevel", Build.VERSION.SDK_INT)
            .put("androidAutoInstalled", isPackageInstalled("com.google.android.projection.gearhead"))
            .put("captureService", "FOREGROUND_CONNECTED_DEVICE")
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(), component = "ANDROID",
            severity = "INFO", eventType = eventType, detailsJson = details.toString()
        ))
    }

    private fun recordAndroidAutoObservation(context: Context, session: CaptureSession) {
        val details = JSONObject()
            .put("androidAutoPackagePresent", isPackageInstalled("com.google.android.projection.gearhead"))
            .put("applicationObservedPackageState", "PUBLIC_API_PACKAGE_LOOKUP")
            .put("internalAndroidAutoStateAccessible", false)
            .put("usbEventNearAttempt", true)
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(), component = "ANDROID_AUTO",
            severity = "INFO", eventType = "ANDROID_AUTO_PUBLIC_STATE_OBSERVED",
            detailsJson = details.toString()
        ))
    }

    private fun isPackageInstalled(packageName: String): Boolean = try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: Exception) {
        false
    }
}
