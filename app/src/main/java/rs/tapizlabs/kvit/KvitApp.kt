package rs.tapizlabs.kvit

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import rs.tapizlabs.kvit.data.AppPrefs
import rs.tapizlabs.kvit.data.BackupManager
import rs.tapizlabs.kvit.data.DemoData
import rs.tapizlabs.kvit.data.KvitDatabase
import rs.tapizlabs.kvit.data.RatesRepository
import rs.tapizlabs.kvit.data.SubscriptionRepository
import rs.tapizlabs.kvit.reminder.ReminderScheduler
import rs.tapizlabs.kvit.reminder.Notifications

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
