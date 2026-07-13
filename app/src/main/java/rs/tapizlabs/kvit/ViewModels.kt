package rs.tapizlabs.kvit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import rs.tapizlabs.kvit.data.AppPrefs
import rs.tapizlabs.kvit.data.BackupManager
import rs.tapizlabs.kvit.data.RatesRepository
import rs.tapizlabs.kvit.data.SubscriptionRepository
import rs.tapizlabs.kvit.feature.dashboard.DashboardViewModel
import rs.tapizlabs.kvit.feature.editor.EditorViewModel
import rs.tapizlabs.kvit.feature.settings.SettingsViewModel
import rs.tapizlabs.kvit.feature.stats.StatsViewModel

/** Single factory that hands the shared singletons to feature ViewModels. */
class KvitViewModelFactory(
    private val repo: SubscriptionRepository,
    private val prefs: AppPrefs,
    private val ratesRepo: RatesRepository,
    private val backupManager: BackupManager,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(repo, prefs) as T
        modelClass.isAssignableFrom(EditorViewModel::class.java) -> EditorViewModel(repo) as T
        modelClass.isAssignableFrom(StatsViewModel::class.java) -> StatsViewModel(repo) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(repo, prefs, ratesRepo, backupManager) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
