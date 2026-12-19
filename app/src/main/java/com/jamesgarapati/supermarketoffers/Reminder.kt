package com.jamesgarapati.supermarketoffers

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Optional weekly reminder: a notification on Monday morning when the new weekly
 * offers start.
 *
 * Uses a one-shot inexact alarm that re-arms itself for the following Monday each
 * time it fires. Unlike a fixed 7-day repeat, this stays at 08:00 local time across
 * daylight-saving changes. Re-armed after reboot, app update and clock/time-zone
 * changes. No exact-alarm permission is needed.
 */
object Reminder {
    private const val KEY_ENABLED = "reminder_enabled"
    private const val CHANNEL_ID = "weekly_offers"
    private const val NOTIFICATION_ID = 1
    private val REMINDER_TIME: LocalTime = LocalTime.of(8, 0)

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            createChannel(context) // so the user can adjust it in system settings right away
            schedule(context)
        } else {
            cancel(context)
        }
    }

    /** True if Android will actually show our notifications. */
    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }

    private fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    /** Re-arms the alarm if the user turned the reminder on (after app start or reboot). */
    fun ensureScheduled(context: Context) {
        if (isEnabled(context)) schedule(context)
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_REMIND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun schedule(context: Context) {
        val next = ReminderSchedule.next(LocalDateTime.now(), REMINDER_TIME)
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = context.getSystemService(AlarmManager::class.java)
        // Replaces any pending alarm with the same PendingIntent.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, alarmIntent(context))
    }

    private fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
    }

    fun showNotification(context: Context) {
        if (!isEnabled(context) || !canNotify(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        createChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REMIND -> {
                Reminder.showNotification(context)
                Reminder.ensureScheduled(context) // arm next Monday
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> Reminder.ensureScheduled(context)
        }
    }

    companion object {
        const val ACTION_REMIND = "com.jamesgarapati.supermarketoffers.REMIND"
    }
}
