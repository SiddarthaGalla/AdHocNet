package com.rescuemesh.services

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import com.rescuemesh.RescueMeshApp
import com.rescuemesh.utils.EmergencyNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MeshService : Service() {
    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var wakeLock: PowerManager.WakeLock? = null
    private var peerCollectorJob: Job? = null

    inner class LocalBinder : Binder() {
        fun getService(): MeshService = this@MeshService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        runCatching {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RescueMesh::MeshRadioLock")?.apply {
                acquire(12 * 60 * 60 * 1000L) // 12-hour max safety duration
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as? RescueMeshApp
        val notificationManager = app?.notificationManager
        if (notificationManager != null) {
            val initialPeerCount = app.transportManager.connectedPeers.value.size
            val notification = notificationManager.createForegroundServiceNotification(initialPeerCount)
            startForeground(EmergencyNotificationManager.NOTIFICATION_ID_FOREGROUND, notification)

            // Listen to connectedPeers in real time and update notification
            peerCollectorJob?.cancel()
            peerCollectorJob = serviceScope.launch {
                val sysNotifManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                app.transportManager.connectedPeers.collect { peers ->
                    val updated = notificationManager.createForegroundServiceNotification(peers.size)
                    sysNotifManager?.notify(EmergencyNotificationManager.NOTIFICATION_ID_FOREGROUND, updated)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        peerCollectorJob?.cancel()
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        super.onDestroy()
    }
}
