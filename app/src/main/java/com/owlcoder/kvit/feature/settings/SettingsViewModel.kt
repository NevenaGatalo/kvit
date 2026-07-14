package com.owlcoder.kvit.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.owlcoder.kvit.data.AppPrefs
import com.owlcoder.kvit.data.BackupManager
import com.owlcoder.kvit.data.ExchangeRates
import com.owlcoder.kvit.data.RatesRepository
import com.owlcoder.kvit.data.SubscriptionRepository

class SettingsViewModel(
    private val repo: SubscriptionRepository,
    private val prefs: AppPrefs,
    private val ratesRepo: RatesRepository,
    private val backup: BackupManager,
) : ViewModel() {

    val language: Flow<String?> = prefs.language
    val currency: Flow<String> = prefs.currency
    val notificationsEnabled: Flow<Boolean> = prefs.notificationsEnabled
    val convertTotals: Flow<Boolean> = prefs.convertTotals
    val rates: Flow<ExchangeRates> = prefs.rates

    /** null = idle, true = fetching. */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _refreshResult = MutableStateFlow<RatesRepository.Result?>(null)
    val refreshResult: StateFlow<RatesRepository.Result?> = _refreshResult

    fun setLanguage(tag: String) {
        viewModelScope.launch { prefs.setLanguage(tag) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch {
            prefs.setCurrency(code)
            // Keep stored rates' base aligned with the main currency.
            ratesRepo.rebase(prefs.rates.first(), code)
        }
    }

    fun setNotificationsEnabled(value: Boolean) {
        viewModelScope.launch { prefs.setNotificationsEnabled(value) }
    }

    fun setConvertTotals(value: Boolean) {
        viewModelScope.launch { prefs.setConvertTotals(value) }
    }

    fun refreshRates() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            _refreshResult.value = null
            val base = prefs.currency.first()
            val current = prefs.rates.first()
            _refreshResult.value = ratesRepo.refresh(base, current)
            _refreshing.value = false
        }
    }

    fun setManualRate(code: String, rate: Double?) {
        viewModelScope.launch {
            ratesRepo.setManualRate(prefs.rates.first(), code, rate)
        }
    }

    fun clearRefreshResult() { _refreshResult.value = null }

    // --- Backup / restore (local file via SAF) -----------------------------

    /** UI-facing outcome of the last export/import, one-shot for a snackbar. */
    sealed interface BackupEvent {
        data class Exported(val count: Int) : BackupEvent
        data class Imported(val count: Int) : BackupEvent
        data object InvalidFile : BackupEvent
        data object Error : BackupEvent
    }

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy

    private val _backupEvent = MutableStateFlow<BackupEvent?>(null)
    val backupEvent: StateFlow<BackupEvent?> = _backupEvent

    fun clearBackupEvent() { _backupEvent.value = null }

    /** Suggested filename for the create-document picker, e.g. kvit-backup-2026-07-11.kvit. */
    fun defaultBackupName(): String =
        "kvit-backup-${java.time.LocalDate.now()}.kvit"

    fun exportBackup(context: Context, uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            _backupEvent.value = when (val r = backup.export(context, uri)) {
                is BackupManager.Result.Success -> BackupEvent.Exported(r.count)
                else -> BackupEvent.Error
            }
            _backupBusy.value = false
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            _backupEvent.value = when (val r = backup.import(context, uri)) {
                is BackupManager.Result.Success -> BackupEvent.Imported(r.count)
                is BackupManager.Result.NotABackup -> BackupEvent.InvalidFile
                else -> BackupEvent.Error
            }
            _backupBusy.value = false
        }
    }

    fun deleteAllData() {
        viewModelScope.launch { repo.deleteAll() }
    }
}
