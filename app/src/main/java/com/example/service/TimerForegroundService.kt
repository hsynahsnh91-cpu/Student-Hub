package com.example.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.util.NotificationHelper

class TimerForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.ensureChannel(this)
        when (intent?.action) {
            ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Student Hub"
                val text = intent.getStringExtra(EXTRA_TEXT) ?: "00:00"
                val isRunning = intent.getBooleanExtra(EXTRA_RUNNING, false)
                val progress = intent.getIntExtra(EXTRA_PROGRESS, -1)
                val showSkip = intent.getBooleanExtra(EXTRA_SHOW_SKIP, true)
                val notification = buildNotification(title, text, isRunning, progress, showSkip)
                runCatching {
                    val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    } else {
                        0
                    }
                    ServiceCompat.startForeground(
                        this,
                        NotificationHelper.NOTIFICATION_ID_ONGOING,
                        notification,
                        fgsType,
                    )
                }
            }
            ACTION_TOGGLE_PAUSE -> {
                TimerCommandBus.dispatch(TimerExternalCommand.TOGGLE_PAUSE_RESUME)
            }
            ACTION_SKIP -> {
                TimerCommandBus.dispatch(TimerExternalCommand.SKIP_PHASE)
            }
            ACTION_STOP -> {
                TimerCommandBus.dispatch(TimerExternalCommand.STOP_RESET)
                stopForegroundCompat()
                stopSelf()
            }
            ACTION_STOP_SERVICE_ONLY -> {
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(
        title: String,
        timeText: String,
        isRunning: Boolean,
        progress: Int,
        showSkip: Boolean,
    ): android.app.Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            10,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePi = PendingIntent.getService(
            this,
            11,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val skipIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_SKIP
        }
        val skipPi = PendingIntent.getService(
            this,
            12,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            13,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ONGOING_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(timeText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .addAction(
                if (isRunning) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isRunning) "إيقاف مؤقت" else "استئناف",
                togglePi,
            )

        if (showSkip) {
            builder.addAction(
                android.R.drawable.ic_media_next,
                "تخطي",
                skipPi,
            )
        }

        builder.addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            "إنهاء",
            stopPi,
        )

        if (progress in 0..100) {
            builder.setProgress(100, progress, false)
        }

        return builder.build()
    }

    private fun stopForegroundCompat() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    companion object {
        const val ACTION_UPDATE = "com.example.action.TIMER_UPDATE"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TIMER_TOGGLE_PAUSE"
        const val ACTION_SKIP = "com.example.action.TIMER_SKIP"
        const val ACTION_STOP = "com.example.action.TIMER_STOP"
        const val ACTION_STOP_SERVICE_ONLY = "com.example.action.TIMER_STOP_SERVICE_ONLY"

        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_TEXT = "extra_text"
        private const val EXTRA_RUNNING = "extra_running"
        private const val EXTRA_PROGRESS = "extra_progress"
        private const val EXTRA_SHOW_SKIP = "extra_show_skip"

        fun startOrUpdate(
            context: Context,
            title: String,
            text: String,
            isRunning: Boolean,
            progress: Int,
            showSkip: Boolean,
        ) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_TEXT, text)
                putExtra(EXTRA_RUNNING, isRunning)
                putExtra(EXTRA_PROGRESS, progress)
                putExtra(EXTRA_SHOW_SKIP, showSkip)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_STOP_SERVICE_ONLY
            }
            runCatching { context.stopService(intent) }
        }
    }
}
