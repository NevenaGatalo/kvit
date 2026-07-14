package com.owlcoder.kvit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.owlcoder.kvit.data.AppPrefs
import com.owlcoder.kvit.data.BackupManager
import com.owlcoder.kvit.data.RatesRepository
import com.owlcoder.kvit.data.SubscriptionRepository
import com.owlcoder.kvit.feature.dashboard.DashboardViewModel
import com.owlcoder.kvit.feature.editor.EditorViewModel
import com.owlcoder.kvit.feature.settings.SettingsViewModel
import com.owlcoder.kvit.feature.stats.StatsViewModel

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
