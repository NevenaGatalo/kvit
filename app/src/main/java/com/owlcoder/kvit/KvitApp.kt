package com.owlcoder.kvit

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.owlcoder.kvit.data.AppPrefs
import com.owlcoder.kvit.data.BackupManager
import com.owlcoder.kvit.data.DemoData
import com.owlcoder.kvit.data.KvitDatabase
import com.owlcoder.kvit.data.RatesRepository
import com.owlcoder.kvit.data.SubscriptionRepository
import com.owlcoder.kvit.reminder.ReminderScheduler
import com.owlcoder.kvit.reminder.Notifications

/** Poor-man's DI container — one place that owns the app singletons. */
class KvitApp : Application() {
    val prefs by lazy { AppPrefs(this) }
    val repository by lazy { SubscriptionRepository(KvitDatabase.get(this).subscriptionDao()) }
    val ratesRepository by lazy { RatesRepository(prefs) }
    val backupManager by lazy { BackupManager(repository, prefs) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
        ReminderScheduler.scheduleDaily(this)
        // Debug builds start with a realistic multi-currency dataset so the UI
        // can be reviewed in a real-world state. Only seeds an empty DB.
        if (BuildConfig.DEBUG) {
            appScope.launch { DemoData.seedIfEmpty(repository) }
        }
    }
}
