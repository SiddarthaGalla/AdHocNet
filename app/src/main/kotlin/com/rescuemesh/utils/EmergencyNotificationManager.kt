package com.rescuemesh.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.rescuemesh.MainActivity
import com.rescuemesh.R
import com.rescuemesh.domain.models.NetworkMessage

class EmergencyNotificationManager(private val context: Context) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_EMERGENCY = "rescuemesh_emergency_channel"
        const val CHANNEL_NORMAL = "rescuemesh_normal_channel"
        const val NOTIFICATION_ID_FOREGROUND = 1001
        private var notificationCounter = 2000
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val emergencySound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            // Emergency SOS Channel
            val emergencyChannel = NotificationChannel(
                CHANNEL_EMERGENCY,
                "RescueMesh Emergency Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority emergency alerts and SOS broadcasts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 800)
                setSound(emergencySound, audioAttributes)
                enableLights(true)
            }

            // Normal Messaging Channel
            val normalChannel = NotificationChannel(
                CHANNEL_NORMAL,
                "RescueMesh Messages",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Direct peer messages and network notifications"
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(emergencyChannel)
            notificationManager.createNotificationChannel(normalChannel)
        }
    }

    fun showEmergencyAlert(message: NetworkMessage) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_message_id", message.messageId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            message.messageId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val categoryStr = message.emergencyCategory ?: "GENERAL SOS"
        val gpsLine = if (message.latitude != null && message.longitude != null) {
            val altStr = message.altitude?.let { " · Elev ${it.toInt()}m" } ?: ""
            "\nGPS: ${String.format("%.5f, %.5f", message.latitude, message.longitude)}$altStr"
        } else ""
        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 EMERGENCY SOS: $categoryStr")
            .setContentText("From ${message.senderName}: ${message.content}$gpsLine")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("From: ${message.senderName} (${message.senderId})\nCategory: $categoryStr\nHops: ${message.hopCount}$gpsLine\n\n${message.content}")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 800))
            .build()

        notificationManager.notify(notificationCounter++, notification)
    }

    fun showNormalMessageNotification(message: NetworkMessage) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            message.messageId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val previewText = if (AudioVoiceManager.isVoicePayload(message.content)) {
            "🎙️ Voice Memo (${AudioVoiceManager.parseVoiceDuration(message.content)}s)"
        } else {
            message.content
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_NORMAL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Message from ${message.senderName}")
            .setContentText(previewText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationCounter++, notification)
    }

    fun createForegroundServiceNotification(peerCount: Int): android.app.Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_NORMAL)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("RescueMesh Ad-Hoc Service Active")
            .setContentText("Connected to $peerCount mesh peers · Relaying emergency traffic")
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
