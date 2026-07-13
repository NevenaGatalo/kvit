package rs.tapizlabs.kvit.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Daily reminder trigger built on [AlarmManager] exact alarms, not WorkManager.
 *
 * Why: aggressive OEM skins (MIUI/HyperOS, etc.) throttle WorkManager periodic
 * jobs so they only run when the app is opened. An exact `AllowWhileIdle` alarm
 * fires through Doze and survives those restrictions far better. The alarm is
 * self-rescheduling: each fire re-arms the next day (see [ReminderReceiver]).
 */
object ReminderScheduler {
    private const val REQUEST_CODE = 4711
    private const val HOUR = 9 // local time the daily check runs

    fun scheduleDaily(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = nextTriggerMillis()
        val pi = pendingIntent(context)

        // setExactAndAllowWhileIdle punches through Doze. On Android 12+ that
        // needs the (user-grantable) exact-alarm capability; fall back to an
        // inexact window if it isn't available so reminders still fire.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pendingIntent(context))
    }

    private fun nextTriggerMillis(): Long {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(LocalTime.of(HOUR, 0))
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_DAILY_CHECK
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }
}
