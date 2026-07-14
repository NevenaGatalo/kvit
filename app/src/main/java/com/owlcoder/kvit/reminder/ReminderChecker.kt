package com.owlcoder.kvit.reminder

import android.content.Context
import kotlinx.coroutines.flow.first
import com.owlcoder.kvit.KvitApp
import com.owlcoder.kvit.R
import com.owlcoder.kvit.util.AppLocale
import com.owlcoder.kvit.util.Money
import java.time.LocalDate

/**
 * The actual "which subscriptions are due for a reminder today" logic, shared
 * by the alarm receiver. For every active, notifiable subscription whose next
 * charge is exactly `remindDaysBefore` days away, posts a localized reminder.
 */
object ReminderChecker {
    suspend fun run(context: Context) {
        val app = context.applicationContext as? KvitApp ?: return
        if (!app.prefs.notificationsEnabled.first()) return

        val tag = app.prefs.language.first() ?: AppLocale.systemDefault()
        val ctx = AppLocale.localize(context.applicationContext, tag)

        val today = LocalDate.now()
        app.repository.activeNotifiable().forEach { sub ->
            if (sub.daysUntilCharge(today).toInt() == sub.remindDaysBefore) {
                Notifications.show(
                    context.applicationContext,
                    id = sub.id.toInt(),
                    title = ctx.getString(R.string.notif_title, sub.name),
                    body = ctx.getString(
                        R.string.notif_body,
                        Money.format(sub.amount, sub.currency),
                        sub.remindDaysBefore,
                    ),
                )
            }
        }
    }
}
