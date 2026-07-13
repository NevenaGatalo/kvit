package rs.tapizlabs.kvit.feature.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import rs.tapizlabs.kvit.R
import rs.tapizlabs.kvit.data.BillingCycle
import rs.tapizlabs.kvit.data.Categories
import rs.tapizlabs.kvit.data.Currencies
import rs.tapizlabs.kvit.data.SubStatus
import rs.tapizlabs.kvit.ui.components.KvitPickerSheet
import rs.tapizlabs.kvit.ui.components.KvitSheet
import rs.tapizlabs.kvit.ui.components.PrimaryButton
import rs.tapizlabs.kvit.ui.components.TextLink
import rs.tapizlabs.kvit.ui.components.glassSurface
import rs.tapizlabs.kvit.ui.theme.KvitTheme
import rs.tapizlabs.kvit.util.ReapplyAppLanguage
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Editor as a modal bottom sheet: slides up over the (blurred) dashboard
 * instead of being a separate nav destination.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSheet(
    vm: EditorViewModel,
    subId: Long?,
    defaultCurrency: String,
    onClose: () -> Unit,
) {
    val colors = KvitTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textHi,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        scrimColor = Color(0x66000000),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.glassBorder) },
    ) {
        // The sheet window resets LocalContext to the Activity — re-localize.
        ReapplyAppLanguage {
            EditorContent(vm = vm, subId = subId, defaultCurrency = defaultCurrency, onClose = onClose)
        }
    }
}

@Composable
private fun EditorContent(
    vm: EditorViewModel,
    subId: Long?,
    defaultCurrency: String,
    onClose: () -> Unit,
) {
    val colors = KvitTheme.colors
    var form by remember { mutableStateOf(EditorForm(currency = defaultCurrency)) }
    var showCycle by remember { mutableStateOf(false) }
    var showCategory by remember { mutableStateOf(false) }
    var showCurrency by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val locale = LocalConfiguration.current.locales[0]
    val dateFmt = remember(locale) { DateTimeFormatter.ofPattern("d. MMM yyyy.", locale) }

    LaunchedEffect(subId) {
        if (subId != null && subId > 0) vm.load(subId)?.let { form = it }
    }

    Column(Modifier.fillMaxWidth().imePadding()) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIcon(Icons.Rounded.Close, stringResource(R.string.action_close), onClose)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(if (form.id > 0) R.string.editor_edit else R.string.editor_new),
                    color = colors.textHi,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(stringResource(R.string.editor_subtitle), color = colors.textLo, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.weight(1f))
            CircleIcon(
                Icons.Rounded.Check,
                stringResource(R.string.action_save),
                onClick = { if (form.isValid) vm.save(form, onClose) },
                tint = if (form.isValid) colors.onAccent else colors.textLo,
                bg = if (form.isValid) colors.accent else colors.glass,
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Card 1 — name + amount
            Column(
                Modifier.fillMaxWidth().glassSurface(KvitTheme.radius.lg).padding(4.dp),
            ) {
                FieldRow(
                    stringResource(R.string.editor_name),
                    stringResource(R.string.editor_name_hint),
                    form.name,
                ) { form = form.copy(name = it) }
                HairlineDivider()
                FieldRow(
                    stringResource(R.string.editor_amount),
                    "0.00",
                    form.amountText,
                    KeyboardType.Decimal,
                ) { form = form.copy(amountText = it) }
            }

            // Card 2 — settings-list rows
            Column(
                Modifier.fillMaxWidth().glassSurface(KvitTheme.radius.lg).padding(vertical = 4.dp),
            ) {
                NavRow(Icons.Rounded.Payments, stringResource(R.string.editor_currency), Currencies.of(form.currency).label) { showCurrency = true }
                HairlineDivider()
                NavRow(Icons.Rounded.Repeat, stringResource(R.string.editor_cycle), stringResource(form.cycle.labelRes)) { showCycle = true }
                HairlineDivider()
                NavRow(
                    Icons.Rounded.Category,
                    stringResource(R.string.editor_category),
                    stringResource(Categories.labelRes(form.category)),
                ) { showCategory = true }
                HairlineDivider()
                NavRow(Icons.Rounded.CalendarMonth, stringResource(R.string.editor_date), form.anchorDate.format(dateFmt)) { showDate = true }
                HairlineDivider()
                ToggleRow(
                    stringResource(R.string.editor_reminder),
                    form.notify,
                ) { form = form.copy(notify = it) }
                // Lead-time stepper, only relevant while the reminder is on
                AnimatedVisibility(visible = form.notify) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StepCircle(Icons.Rounded.Remove, enabled = form.remindDaysBefore > 1) {
                            form = form.copy(remindDaysBefore = form.remindDaysBefore - 1)
                        }
                        Text(
                            stringResource(R.string.editor_reminder_sub, form.remindDaysBefore),
                            color = colors.textLo,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        StepCircle(Icons.Rounded.Add, enabled = form.remindDaysBefore < 14) {
                            form = form.copy(remindDaysBefore = form.remindDaysBefore + 1)
                        }
                    }
                }
                HairlineDivider()
                ToggleRow(
                    stringResource(R.string.editor_paused),
                    form.status == SubStatus.PAUSED,
                    subtitle = stringResource(R.string.editor_paused_sub),
                ) { paused ->
                    form = form.copy(status = if (paused) SubStatus.PAUSED else SubStatus.ACTIVE)
                }
            }

            // Card 3 — note
            Column(
                Modifier.fillMaxWidth().glassSurface(KvitTheme.radius.lg).padding(4.dp),
            ) {
                FieldRow(
                    stringResource(R.string.editor_note),
                    stringResource(R.string.editor_note_hint),
                    form.notes,
                ) { form = form.copy(notes = it) }
            }

            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { if (form.isValid) vm.save(form, onClose) },
                enabled = form.isValid,
                modifier = Modifier.fillMaxWidth(),
            )

            if (form.id > 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { confirmDelete = true }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.editor_delete), color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCurrency) {
        // Nested sheets stack above the editor sheet (each is its own window).
        KvitPickerSheet(
            title = stringResource(R.string.editor_currency),
            options = Currencies.PICKER_OPTIONS,
            selected = form.currency,
            onPick = { form = form.copy(currency = it); showCurrency = false },
            onDismiss = { showCurrency = false },
        )
    }
    if (showCycle) {
        KvitPickerSheet(
            title = stringResource(R.string.editor_cycle_title),
            options = BillingCycle.entries.map { it to stringResource(it.labelRes) },
            selected = form.cycle,
            onPick = { form = form.copy(cycle = it); showCycle = false },
            onDismiss = { showCycle = false },
        )
    }
    if (showCategory) {
        KvitPickerSheet(
            title = stringResource(R.string.editor_category),
            options = Categories.KEYS.map { it to stringResource(Categories.labelRes(it)) },
            selected = Categories.normalize(form.category),
            onPick = { form = form.copy(category = it); showCategory = false },
            onDismiss = { showCategory = false },
        )
    }
    if (showDate) {
        DateSheet(
            initial = form.anchorDate,
            dateFmt = dateFmt,
            onPick = { form = form.copy(anchorDate = it); showDate = false },
            onDismiss = { showDate = false },
        )
    }
    if (confirmDelete) {
        KvitSheet(onDismiss = { confirmDelete = false }) {
            Text(
                stringResource(R.string.editor_delete_confirm_title),
                color = colors.textHi,
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.editor_delete_confirm_body, form.name),
                color = colors.textLo,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { confirmDelete = false; vm.delete(form.id, onClose) },
                shape = KvitTheme.radius.pill,
                contentPadding = PaddingValues(vertical = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = colors.textHi,
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.editor_delete), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            TextLink(
                stringResource(R.string.action_cancel),
                onClick = { confirmDelete = false },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/* ---- Rows ---- */

@Composable
private fun FieldRow(
    label: String,
    placeholder: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    val colors = KvitTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, color = colors.textLo, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = keyboard != KeyboardType.Text,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.textHi),
            cursorBrush = SolidColor(colors.accent),
            // fillMaxWidth so the whole row is tappable, not just typed glyphs
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = colors.textLo, style = MaterialTheme.typography.titleMedium)
                }
                inner()
            },
        )
    }
}

@Composable
private fun NavRow(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    val colors = KvitTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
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
private fun ToggleRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onChange: (Boolean) -> Unit,
) {
    val colors = KvitTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = colors.textHi, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, color = colors.textLo, style = MaterialTheme.typography.labelMedium)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedTrackColor = colors.surfaceMuted,
            ),
        )
    }
}

@Composable
private fun StepCircle(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val colors = KvitTheme.colors
    Box(
        Modifier
            .size(36.dp)
            .glassSurface(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) colors.textHi else colors.textLo.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun HairlineDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp)
            .height(1.dp)
            .background(KvitTheme.colors.glassBorder),
    )
}

/* ---- Date stepper sheet ---- */

@Composable
private fun DateSheet(
    initial: LocalDate,
    dateFmt: DateTimeFormatter,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    // Simple day-offset stepper (avoids pulling the full M3 DatePicker for MVP).
    var date by remember { mutableStateOf(initial) }
    val colors = KvitTheme.colors
    KvitSheet(onDismiss) {
        Text(stringResource(R.string.editor_date), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepBtn(stringResource(R.string.date_minus_day)) { date = date.minusDays(1) }
            Spacer(Modifier.weight(1f))
            Text(date.format(dateFmt), color = colors.textHi, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            StepBtn(stringResource(R.string.date_plus_day)) { date = date.plusDays(1) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepBtn(stringResource(R.string.date_minus_month), Modifier.weight(1f)) { date = date.minusMonths(1) }
            StepBtn(stringResource(R.string.date_plus_month), Modifier.weight(1f)) { date = date.plusMonths(1) }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(stringResource(R.string.action_confirm), { onPick(date) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun StepBtn(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text,
        color = KvitTheme.colors.textHi,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .glassSurface(KvitTheme.radius.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun CircleIcon(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = KvitTheme.colors.textHi,
    bg: Color = KvitTheme.colors.glass,
) {
    Box(
        Modifier.size(44.dp).background(bg, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint)
    }
}
