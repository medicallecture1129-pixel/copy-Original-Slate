package com.example.recording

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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Foreground service that keeps a class recording alive when the app goes to
 * the background / screen turns off. It does not record anything itself —
 * [CanvasClassRecorder] owns the encoders; this service only provides the
 * foreground-service status (microphone/camera type as applicable) and the
 * persistent notification Android requires.
 *
 * Started/stopped by [CanvasClassRecorder] around a recording session.
 * Starting is best-effort: if the platform refuses (e.g. started from
 * background on Android 12+), recording continues without it, as before.
 */
class RecordingForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val withMic = intent?.getBooleanExtra(EXTRA_WITH_MIC, false) == true
        val withCamera = intent?.getBooleanExtra(EXTRA_WITH_CAMERA, false) == true
        val docName = intent?.getStringExtra(EXTRA_DOC_NAME).orEmpty()
        val notification = buildNotification(docName)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                var type = 0
                if (withMic) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                if (withCamera) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                if (type == 0) type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                startForeground(NOTIFICATION_ID, notification, type)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            // Missing permission / background-start restriction: do not crash
            // the recording; just give up foreground status.
            stopSelf()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(docName: String): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Class recording",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shown while a class recording is running"
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("SLATE recording")
            .setContentText(
                if (docName.isBlank()) "Class recording in progress"
                else "Recording: $docName"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "slate_recording"
        private const val NOTIFICATION_ID = 47470
        private const val ACTION_STOP = "com.example.recording.STOP_RECORDING_FGS"
        private const val EXTRA_WITH_MIC = "with_mic"
        private const val EXTRA_WITH_CAMERA = "with_camera"
        private const val EXTRA_DOC_NAME = "doc_name"

        fun start(context: Context, withMic: Boolean, withCamera: Boolean, docName: String) {
            runCatching {
                val intent = Intent(context, RecordingForegroundService::class.java).apply {
                    putExtra(EXTRA_WITH_MIC, withMic)
                    putExtra(EXTRA_WITH_CAMERA, withCamera)
                    putExtra(EXTRA_DOC_NAME, docName)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, RecordingForegroundService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
            runCatching {
                context.stopService(Intent(context, RecordingForegroundService::class.java))
            }
        }
    }
}
