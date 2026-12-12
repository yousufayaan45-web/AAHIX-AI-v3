package com.mohammedyousuf.aahix.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mohammedyousuf.aahix.AahixApplication
import com.mohammedyousuf.aahix.MainActivity
import com.mohammedyousuf.aahix.R
import com.mohammedyousuf.aahix.permissions.PermissionManager
import com.mohammedyousuf.aahix.wakeword.WakeWordManager

class BackgroundAudioService : Service() {

    private var wakeWordManager: WakeWordManager? = null
    private lateinit var permissionManager: PermissionManager

    override fun onCreate() {
        super.onCreate()
        permissionManager = PermissionManager(this)
        wakeWordManager = WakeWordManager(this) {
            // Wake word "Hey Aahix" detected: launch MainActivity in live voice mode
            val launchIntent = Intent(this, MainActivity::class.java).apply {
                action = ACTION_WAKE_WORD_TRIGGERED
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(launchIntent)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                wakeWordManager?.stopListening()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_WAKE_WORD -> {
                wakeWordManager?.pauseForLiveSession()
                return START_STICKY
            }
            ACTION_RESUME_WAKE_WORD -> {
                if (permissionManager.hasMicrophonePermission()) {
                    wakeWordManager?.resumeAfterLiveSession()
                }
                return START_STICKY
            }
            else -> {
                if (!permissionManager.hasMicrophonePermission()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundWithMicType(buildNotification())
                wakeWordManager?.startListening()
                return START_STICKY
            }
        }
    }

    private fun startForegroundWithMicType(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BackgroundAudioService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, AahixApplication.CHANNEL_ID_WAKE_WORD)
            .setSmallIcon(R.drawable.ic_aahix_notification)
            .setContentTitle("AAHIX AI is listening")
            .setContentText("Say \"Hey Aahix\" to start a conversation")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "Stop Listening", stopIntent)
            .build()
    }

    override fun onDestroy() {
        wakeWordManager?.stopListening()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 4201
        const val ACTION_START_SERVICE = "com.mohammedyousuf.aahix.START_BG_SERVICE"
        const val ACTION_STOP_SERVICE = "com.mohammedyousuf.aahix.STOP_BG_SERVICE"
        const val ACTION_PAUSE_WAKE_WORD = "com.mohammedyousuf.aahix.PAUSE_WAKE_WORD"
        const val ACTION_RESUME_WAKE_WORD = "com.mohammedyousuf.aahix.RESUME_WAKE_WORD"
        const val ACTION_WAKE_WORD_TRIGGERED = "com.mohammedyousuf.aahix.WAKE_WORD_TRIGGERED"

        fun start(context: Context) {
            val intent = Intent(context, BackgroundAudioService::class.java).apply {
                action = ACTION_START_SERVICE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BackgroundAudioService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }

        fun pauseWakeWord(context: Context) {
            val intent = Intent(context, BackgroundAudioService::class.java).apply {
                action = ACTION_PAUSE_WAKE_WORD
            }
            context.startService(intent)
        }

        fun resumeWakeWord(context: Context) {
            val intent = Intent(context, BackgroundAudioService::class.java).apply {
                action = ACTION_RESUME_WAKE_WORD
            }
            context.startService(intent)
        }
    }
}
