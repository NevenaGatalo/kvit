package rs.tapizlabs.kvit.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives the daily exact alarm (and re-arms on device boot / app update).
 * Runs the reminder check, then always reschedules the next day's alarm so the
 * chain keeps going even on OEMs that would otherwise drop background work.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Re-arm first so a crash in the check can't break the daily chain.
        ReminderScheduler.scheduleDaily(context)

        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return // boot/update just needs the alarm re-armed, no check now
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderChecker.run(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DAILY_CHECK = "rs.tapizlabs.kvit.DAILY_CHECK"
    }
}
