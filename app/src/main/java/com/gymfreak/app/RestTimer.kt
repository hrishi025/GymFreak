package com.gymfreak.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import fitness.gymfreak.app.R
import com.gymfreak.app.data.repo.SessionRepository
import com.gymfreak.app.data.repo.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Rest timer that survives process death: the end time lives on the session row, an ongoing notification shows the
 * countdown and an alarm alerts when rest is over (exact when the OS allows it, otherwise as soon as possible).
 */
class RestTimerController(
    private val context: Context,
    private val sessions: SessionRepository,
    private val settings: SettingsRepository,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(context)

    init { createChannels() }

    suspend fun start(sessionId: Long, seconds: Int, label: String) {
        val duration = seconds.coerceAtLeast(1)
        val endsAt = System.currentTimeMillis() + duration * 1000L
        sessions.setRest(sessionId, endsAt, duration, null)
        schedule(sessionId, endsAt, label)
    }

    suspend fun adjust(sessionId: Long, endsAt: Long, totalSeconds: Int, deltaSeconds: Int, label: String) {
        val newEnd = (endsAt + deltaSeconds * 1000L).coerceAtLeast(System.currentTimeMillis() + 1000)
        val total = (totalSeconds + deltaSeconds).coerceAtLeast(1)
        sessions.setRest(sessionId, newEnd, total, null)
        schedule(sessionId, newEnd, label)
    }

    suspend fun pause(sessionId: Long, endsAt: Long, totalSeconds: Int) {
        sessions.setRest(sessionId, null, totalSeconds, (endsAt - System.currentTimeMillis()).coerceAtLeast(1000))
        cancelAlerts()
    }

    suspend fun resume(sessionId: Long, remainingMs: Long, totalSeconds: Int, label: String) {
        val endsAt = System.currentTimeMillis() + remainingMs
        sessions.setRest(sessionId, endsAt, totalSeconds, null)
        schedule(sessionId, endsAt, label)
    }

    suspend fun stop(sessionId: Long) {
        sessions.setRest(sessionId, null, null, null)
        cancelAlerts()
    }

    /** Applies the preference immediately and restores the alert for a rest interval already in progress. */
    suspend fun setAlertsEnabled(enabled: Boolean) {
        settings.setRestAlerts(enabled)
        if (!enabled) {
            cancelAlerts()
            return
        }
        val active = sessions.observeActive().first()
        val endsAt = active?.restEndsAt
        if (active == null || endsAt == null) {
            cancelAlerts()
            return
        }
        if (endsAt <= System.currentTimeMillis()) {
            sessions.setRest(active.id, null, null, null)
            alarms.cancel(alarmIntent())
            notifications.cancel(ONGOING_ID)
            return
        }
        schedule(active.id, endsAt, "Rest")
    }

    /** Reposts the ongoing countdown when the app process is recreated. */
    suspend fun restoreActive() {
        val active = sessions.observeActive().first()
        val endsAt = active?.restEndsAt
        if (active == null || endsAt == null) {
            cancelAlerts()
            return
        }
        if (endsAt <= System.currentTimeMillis()) {
            stop(active.id)
            return
        }
        schedule(active.id, endsAt, "Rest")
    }

    fun cancelAlerts() {
        alarms.cancel(alarmIntent())
        notifications.cancel(ONGOING_ID)
        notifications.cancel(DONE_ID)
    }

    private suspend fun schedule(sessionId: Long, endsAt: Long, label: String) {
        cancelAlerts()
        if (!settings.settings.first().restAlerts) return
        showOngoing(sessionId, endsAt, label)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (exact) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, alarmIntent())
            } catch (_: SecurityException) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, alarmIntent())
            }
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, alarmIntent())
        }
    }

    private fun showOngoing(sessionId: Long, endsAt: Long, label: String) {
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Resting · $label")
            .setContentText("Next set when the timer ends")
            .setWhen(endsAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setTimeoutAfter((endsAt - System.currentTimeMillis()).coerceAtLeast(1000))
            .setContentIntent(openApp(context))
            .build()
        @Suppress("MissingPermission") notifications.notify(ONGOING_ID, notification)
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, RestAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ONGOING, "Rest timer", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Countdown while you rest between sets"
            setShowBadge(false)
        })
        manager.createNotificationChannel(NotificationChannel(CHANNEL_DONE, "Rest finished", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Alert when it's time for the next set"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 120, 250, 120, 400)
        })
    }

    companion object {
        const val CHANNEL_ONGOING = "rest_ongoing"
        const val CHANNEL_DONE = "rest_done"
        const val ONGOING_ID = 41
        const val DONE_ID = 42

        fun canNotify(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** Fires when rest is over, also with the screen locked. */
class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(RestTimerController.ONGOING_ID)
        if (!RestTimerController.canNotify(context)) {
            (context.applicationContext as GymFreakApp).container.haptics.restFinished()
            return
        }
        val notification = NotificationCompat.Builder(context, RestTimerController.CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Rest over")
            .setContentText("Time for your next set 💪")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setTimeoutAfter(60_000)
            .setContentIntent(RestTimerController.openApp(context))
            .build()
        @Suppress("MissingPermission") manager.notify(RestTimerController.DONE_ID, notification)
    }
}
