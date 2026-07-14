package com.owlcoder.kvit.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import com.owlcoder.kvit.R
import com.owlcoder.kvit.data.Currencies
import com.owlcoder.kvit.reminder.BatteryOptimization
import com.owlcoder.kvit.reminder.ReminderScheduler
import com.owlcoder.kvit.ui.components.KvitPickerSheet
import com.owlcoder.kvit.ui.components.KvitSheet
import com.owlcoder.kvit.ui.components.Pill
import com.owlcoder.kvit.ui.components.PrimaryButton
import com.owlcoder.kvit.ui.components.TextLink
import com.owlcoder.kvit.ui.components.glassSurface
import com.owlcoder.kvit.ui.theme.KvitTheme
import com.owlcoder.kvit.util.AppLocale

/** Settings tab: language, currency, notifications, data wipe, about. */
@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val colors = KvitTheme.colors
    val context = LocalContext.current

    val language by vm.language.collectAsStateWithLifecycle(initialValue = null)
    val currency by vm.currency.collectAsStateWithLifecycle(initialValue = "EUR")
    val notifications by vm.notificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val convertTotals by vm.convertTotals.collectAsStateWithLifecycle(initialValue = false)
    val rates by vm.rates.collectAsStateWithLifecycle(initialValue = com.owlcoder.kvit.data.ExchangeRates())
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()

    var showCurrency by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRates by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var editRateFor by remember { mutableStateOf<String?>(null) }

    val backupBusy by vm.backupBusy.collectAsStateWithLifecycle()
    val backupEvent by vm.backupEvent.collectAsStateWithLifecycle()

    // SAF: create a new .kvit document (user can target a Google Drive folder).
    // Generic MIME so the picker keeps our exact ".kvit" filename (application/json
    // makes it append ".json"). Content is still JSON inside.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri -> uri?.let { vm.exportBackup(context, it) } }

    // SAF: open an existing document to restore from.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { vm.importBackup(context, it) } }

    // One-shot toast + close the backup sheet on any outcome.
    backupEvent?.let { event ->
        val msg = when (event) {
            is SettingsViewModel.BackupEvent.Exported ->
                stringResource(R.string.backup_exported, event.count)
            is SettingsViewModel.BackupEvent.Imported ->
                stringResource(R.string.backup_imported, event.count)
            SettingsViewModel.BackupEvent.InvalidFile -> stringResource(R.string.backup_invalid)
            SettingsViewModel.BackupEvent.Error -> stringResource(R.string.backup_error)
        }
        androidx.compose.runtime.LaunchedEffect(event) {
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            showBackup = false
            vm.clearBackupEvent()
        }
    }

    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "—"
    }

    // Re-checked whenever the screen resumes (e.g. returning from the OS dialog).
    var batteryExempt by remember { mutableStateOf(BatteryOptimization.isIgnoringOptimizations(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                batteryExempt = BatteryOptimization.isIgnoringOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        vm.setNotificationsEnabled(granted)
        if (granted) ReminderScheduler.scheduleDaily(context)
    }

    fun toggleNotifications(enable: Boolean) {
        if (!enable) {
            vm.setNotificationsEnabled(false)
            ReminderScheduler.cancel(context)
            return
        }
        val needsPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPrompt) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setNotificationsEnabled(true)
            ReminderScheduler.scheduleDaily(context)
        }
    }

    LazyColumn(
        modifier
            .fillMaxSize()
            .haze(hazeState),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            com.owlcoder.kvit.ui.components.PageHeader(
                eyebrow = stringResource(R.string.settings_subtitle),
                title = stringResource(R.string.settings_title),
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        // Language
        item {
            SettingsCard(title = stringResource(R.string.settings_language)) {
                val current = language ?: AppLocale.systemDefault()
                val options = listOf(
                    AppLocale.SERBIAN to stringResource(R.string.lang_sr),
                    AppLocale.ENGLISH to stringResource(R.string.lang_en),
                    AppLocale.FRENCH to stringResource(R.string.lang_fr),
                )
                options.forEachIndexed { i, (tag, label) ->
                    if (i > 0) HairlineDivider()
                    val selected = tag == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.setLanguage(tag) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Language,
                            null,
                            tint = if (selected) colors.accent else colors.textLo,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(label, color = colors.textHi, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        if (selected) Icon(Icons.Rounded.Check, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Preferences: currency, exchange rates, notifications
        item {
            SettingsCard(title = stringResource(R.string.settings_preferences)) {
                SettingsNavRow(
                    icon = Icons.Rounded.Payments,
                    label = stringResource(R.string.settings_currency),
                    value = currency,
                    onClick = { showCurrency = true },
                )
                HairlineDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.CurrencyExchange,
                    label = stringResource(R.string.settings_rates),
                    value = if (convertTotals) stringResource(R.string.settings_rates_on) else stringResource(R.string.settings_rates_off),
                    onClick = { showRates = true },
                )
                HairlineDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Notifications, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_notifications), color = colors.textHi, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.settings_notifications_sub),
                            color = colors.textLo,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Switch(
                        checked = notifications,
                        onCheckedChange = ::toggleNotifications,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.accent,
                            uncheckedTrackColor = colors.surfaceMuted,
                        ),
                    )
                }
                // Battery-optimization nudge — only when reminders are on and the
                // OS is still allowed to throttle us (the MIUI/HyperOS problem).
                if (notifications && !batteryExempt) {
                    HairlineDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                BatteryOptimization.requestExemption(context)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.BatteryAlert, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_battery), color = colors.textHi, fontWeight = FontWeight.Medium)
                            Text(
                                stringResource(R.string.settings_battery_sub),
                                color = colors.textLo,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Data
        item {
            SettingsCard(title = stringResource(R.string.settings_data)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showBackup = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CloudUpload, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_backup), color = colors.textHi, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.settings_backup_sub),
                            color = colors.textLo,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
                }
                HairlineDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showDeleteConfirm = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PersonRemove, null, tint = colors.danger, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_delete_all), color = colors.danger, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.settings_delete_all_sub),
                            color = colors.textLo,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
                }
            }
        }

        // About — opens a dedicated overlay
        item {
            SettingsCard(title = stringResource(R.string.settings_about)) {
                SettingsNavRow(
                    icon = Icons.Rounded.Info,
                    label = stringResource(R.string.settings_about_app),
                    value = versionName,
                    onClick = { showAbout = true },
                )
            }
        }
    }

    if (showRates) {
        RatesOverlay(
            currency = currency,
            convertTotals = convertTotals,
            rates = rates,
            refreshing = refreshing,
            onToggleConvert = { vm.setConvertTotals(it) },
            onRefresh = { vm.refreshRates() },
            onEditRate = { editRateFor = it },
            onDismiss = { showRates = false },
        )
    }

    if (showAbout) {
        AboutOverlay(version = versionName, onDismiss = { showAbout = false })
    }

    if (showBackup) {
        BackupOverlay(
            busy = backupBusy,
            onExport = { exportLauncher.launch(vm.defaultBackupName()) },
            onImport = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) },
            onDismiss = { showBackup = false },
        )
    }

    if (showCurrency) {
        KvitPickerSheet(
            title = stringResource(R.string.settings_currency),
            options = Currencies.PICKER_OPTIONS,
            selected = currency,
            onPick = { vm.setCurrency(it); showCurrency = false },
            onDismiss = { showCurrency = false },
        )
    }

    if (showDeleteConfirm) {
        KvitSheet(onDismiss = { showDeleteConfirm = false }) {
            Text(stringResource(R.string.settings_delete_confirm_title), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.settings_delete_confirm_body), color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.deleteAllData(); showDeleteConfirm = false },
                shape = KvitTheme.radius.pill,
                contentPadding = PaddingValues(vertical = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = colors.textHi,
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.settings_delete_all), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            TextLink(
                stringResource(R.string.action_cancel),
                onClick = { showDeleteConfirm = false },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }

    editRateFor?.let { code ->
        ManualRateSheet(
            code = code,
            mainCurrency = currency,
            current = rates.rateOf(code),
            onSave = { r -> vm.setManualRate(code, r); editRateFor = null },
            onDismiss = { editRateFor = null },
        )
    }
}

@Composable
private fun ManualRateSheet(
    code: String,
    mainCurrency: String,
    current: Double?,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KvitTheme.colors
    var text by remember { mutableStateOf(current?.let { "%.4f".format(it) } ?: "") }
    KvitSheet(onDismiss = onDismiss) {
        Text(stringResource(R.string.settings_rate_edit_title, code), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_rate_edit_body, code, mainCurrency),
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .glassSurface(KvitTheme.radius.md)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("1 $code =", color = colors.textLo, fontWeight = FontWeight.Medium)
            Spacer(Modifier.size(10.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                ),
                textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.textHi),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                decorationBox = { inner ->
                    if (text.isEmpty()) Text("0.0000", color = colors.textLo, style = MaterialTheme.typography.titleMedium)
                    inner()
                },
            )
            Text(mainCurrency, color = colors.textLo, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = { onSave(text.replace(',', '.').toDoubleOrNull()) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        TextLink(
            stringResource(R.string.settings_rate_reset),
            onClick = { onSave(null) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun RatesOverlay(
    currency: String,
    convertTotals: Boolean,
    rates: com.owlcoder.kvit.data.ExchangeRates,
    refreshing: Boolean,
    onToggleConvert: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onEditRate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KvitTheme.colors
    KvitSheet(onDismiss = onDismiss) {
        Text(stringResource(R.string.settings_rates), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.settings_rates_desc), color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))

        // Convert toggle
        Row(
            Modifier.fillMaxWidth().glassSurface(KvitTheme.radius.md).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_convert_totals), color = colors.textHi, fontWeight = FontWeight.Medium)
                Text(
                    stringResource(R.string.settings_convert_totals_sub, currency),
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Switch(
                checked = convertTotals,
                onCheckedChange = onToggleConvert,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onAccent,
                    checkedTrackColor = colors.accent,
                    uncheckedTrackColor = colors.surfaceMuted,
                ),
            )
        }
        Spacer(Modifier.height(10.dp))

        // Refresh row
        Row(
            Modifier
                .fillMaxWidth()
                .glassSurface(KvitTheme.radius.md)
                .clickable(enabled = !refreshing, onClick = onRefresh)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Refresh, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_refresh_rates), color = colors.textHi, fontWeight = FontWeight.Medium)
                Text(
                    if (rates.fetchedAt > 0L) {
                        stringResource(
                            R.string.settings_rates_updated,
                            android.text.format.DateUtils.getRelativeTimeSpanString(rates.fetchedAt).toString(),
                        )
                    } else {
                        stringResource(R.string.settings_rates_never)
                    },
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            if (refreshing) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.settings_rates_per_currency), color = colors.textLo, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))

        // Per-currency rows in a scrollable glass card
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .glassSurface(KvitTheme.radius.lg)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
        ) {
            Currencies.CODES.filter { it != currency }.forEachIndexed { i, code ->
                if (i > 0) HairlineDivider()
                val rate = rates.rateOf(code)
                val manual = rate != null && rates.manual.containsKey(code)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEditRate(code) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("1 $code", color = colors.textHi, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text(
                        if (rate != null) "= ${"%.4f".format(rate)} $currency" else stringResource(R.string.settings_rate_missing),
                        color = if (rate != null) colors.textLo else colors.danger,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (manual) {
                        Spacer(Modifier.size(8.dp))
                        Pill(stringResource(R.string.settings_rate_manual), colors.accent.copy(alpha = 0.18f), colors.accent)
                    }
                    Spacer(Modifier.size(6.dp))
                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutOverlay(version: String, onDismiss: () -> Unit) {
    val colors = KvitTheme.colors
    KvitSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).background(colors.accent, KvitTheme.radius.md),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ReceiptLong, null, tint = colors.onAccent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.size(14.dp))
            Column {
                Text(stringResource(R.string.app_name), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.settings_version) + " " + version, color = colors.textLo, style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.about_body), color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().glassSurface(KvitTheme.radius.md).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Lock, null, tint = colors.textLo, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(10.dp))
            Text(stringResource(R.string.settings_privacy_note), color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BackupOverlay(
    busy: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KvitTheme.colors
    // Two-step: restore asks for confirmation first (it wipes current data).
    var confirmRestore by remember { mutableStateOf(false) }
    KvitSheet(onDismiss = onDismiss) {
        Text(stringResource(R.string.settings_backup), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.settings_backup_note), color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(20.dp))

        if (busy) {
            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = colors.accent)
            }
            return@KvitSheet
        }

        if (confirmRestore) {
            Text(
                stringResource(R.string.settings_backup_restore_confirm_body),
                color = colors.textLo,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onImport,
                shape = KvitTheme.radius.pill,
                contentPadding = PaddingValues(vertical = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = colors.textHi),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.settings_backup_import), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            TextLink(
                stringResource(R.string.action_cancel),
                onClick = { confirmRestore = false },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            return@KvitSheet
        }

        BackupActionRow(
            icon = Icons.Rounded.Save,
            label = stringResource(R.string.settings_backup_export),
            sub = stringResource(R.string.settings_backup_export_sub),
            onClick = onExport,
        )
        Spacer(Modifier.height(10.dp))
        BackupActionRow(
            icon = Icons.Rounded.Restore,
            label = stringResource(R.string.settings_backup_import),
            sub = stringResource(R.string.settings_backup_import_sub),
            onClick = { confirmRestore = true },
        )
    }
}

@Composable
private fun BackupActionRow(icon: ImageVector, label: String, sub: String, onClick: () -> Unit) {
    val colors = KvitTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .glassSurface(KvitTheme.radius.md)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(colors.accent.copy(alpha = 0.16f), KvitTheme.radius.sm),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = colors.textHi, fontWeight = FontWeight.SemiBold)
            Text(sub, color = colors.textLo, style = MaterialTheme.typography.labelMedium)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = colors.textLo, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsCard(title: String?, content: @Composable () -> Unit) {
    val colors = KvitTheme.colors
    Column(Modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title,
                color = colors.textLo,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .glassSurface(KvitTheme.radius.lg)
                .padding(vertical = 4.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsNavRow(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    val colors = KvitTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textLo, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(12.dp))
        Text(label, color = colors.textHi, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(value, color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.size(6.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textLo, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun HairlineDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(1.dp)
            .background(KvitTheme.colors.glassBorder),
    )
}
