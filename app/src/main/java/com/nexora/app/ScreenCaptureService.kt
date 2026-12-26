package com.nexora.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

class ScreenCaptureService : Service() {
    private var session: WebRtcScreenSession? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_AUDIO_ENABLED) { session?.setAudioEnabled(intent.getBooleanExtra(EXTRA_AUDIO_ENABLED, true)); return START_NOT_STICKY }
        if (intent?.action == ACTION_AUDIO_VOLUME) { session?.setAudioVolume(intent.getFloatExtra(EXTRA_AUDIO_VOLUME, 0.8f)); return START_NOT_STICKY }
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            return START_NOT_STICKY
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val resultData = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultData == null || resultCode == 0) {
            stopSelf()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }

        try {
            session = WebRtcScreenSession.broadcaster(this, resultData).also { active ->
                active.onError = { stopCapture() }
                active.onStatus = { status ->
                    val message = when {
                        status.contains("CONNECTED") || status.contains("COMPLETED") -> "Conexión establecida. Compartiendo pantalla en directo."
                        status.contains("FAILED") -> "No se pudo establecer el vídeo. Comprueba la Wi-Fi."
                        else -> "Preparando transmisión: " + status
                    }
                    getSystemService(NotificationManager::class.java)
                        .notify(NOTIFICATION_ID, buildNotification(message))
                }
                active.start()
            }
        } catch (_: Exception) {
            stopCapture()
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(statusText: String = "Esperando conexión de vídeo…"): Notification {
        val stopIntent = Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("NEXORA está compartiendo")
            .setContentText(statusText)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Detener", stopPending).build())
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Compartir pantalla", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun stopCapture() {
        session?.close()
        session = null
        SessionSocket.close()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        session?.close()
        session = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val ACTION_STOP = "com.nexora.app.STOP_CAPTURE"
        const val ACTION_AUDIO_ENABLED = "com.nexora.app.AUDIO_ENABLED"
        const val ACTION_AUDIO_VOLUME = "com.nexora.app.AUDIO_VOLUME"
        const val EXTRA_AUDIO_ENABLED = "audio_enabled"
        const val EXTRA_AUDIO_VOLUME = "audio_volume"
        private const val CHANNEL_ID = "nexora_screen_share"
        private const val NOTIFICATION_ID = 4201
    }
}
