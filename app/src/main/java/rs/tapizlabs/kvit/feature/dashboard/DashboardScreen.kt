package rs.tapizlabs.kvit.feature.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import rs.tapizlabs.kvit.R
import rs.tapizlabs.kvit.data.SubStatus
import rs.tapizlabs.kvit.data.Subscription
import rs.tapizlabs.kvit.ui.components.KvitSheet
import rs.tapizlabs.kvit.ui.components.LocalBgHaze
import rs.tapizlabs.kvit.ui.components.PrimaryButton
import rs.tapizlabs.kvit.ui.components.ProgressRing
import rs.tapizlabs.kvit.ui.components.ProviderAvatar
import rs.tapizlabs.kvit.ui.components.SecondaryButton
import rs.tapizlabs.kvit.ui.components.TextLink
import rs.tapizlabs.kvit.ui.components.glassBorderOnly
import rs.tapizlabs.kvit.ui.components.glassSurface
import rs.tapizlabs.kvit.ui.components.kvitHazeStyle
import rs.tapizlabs.kvit.ui.theme.KvitTheme
import rs.tapizlabs.kvit.util.Money
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration

/** Dashboard tab content. Nav pill lives in HomeShell; [hazeState] is its blur source. */
@Composable
fun DashboardScreen(
    vm: DashboardViewModel,
    onOpen: (Long) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = KvitTheme.colors
    var showUpcoming by remember { mutableStateOf(false) }
    var quickAction by remember { mutableStateOf<Subscription?>(null) }

    LazyColumn(
        modifier
            .fillMaxSize()
            .haze(hazeState),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Header(onBell = { showUpcoming = true }) }
        item {
            HeroCard(
                monthly = state.monthlyTotal,
                yearly = state.yearlyTotal,
                ring = state.nextChargeRing,
                soonestDays = state.soonestDays,
                currency = state.displayCurrency,
                otherCurrencies = state.otherCurrencyCount,
                canConvert = state.canOfferConvert,
                converting = state.showingConverted,
                unconverted = state.unconvertedCount,
                onToggleConvert = { vm.setConvertTotals(!state.convertTotals) },
            )
        }
        item { FilterRow(state = state, onSelect = vm::setFilter) }

        if (state.visible.isEmpty()) {
            item { EmptyState() }
        } else {
            item {
                Text(
                    stringResource(R.string.dash_subscriptions),
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }
            items(state.visible, key = { it.id }) { sub ->
                SubscriptionRow(
                    sub = sub,
                    onClick = { onOpen(sub.id) },
                    onLongClick = { quickAction = sub },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    if (showUpcoming) {
        UpcomingSheet(state = state, onDismiss = { showUpcoming = false })
    }

    quickAction?.let { sub ->
        QuickActionSheet(
            sub = sub,
            onEdit = { quickAction = null; onOpen(sub.id) },
            onTogglePause = {
                vm.setPaused(sub.id, sub.status != SubStatus.PAUSED)
                quickAction = null
            },
            onDismiss = { quickAction = null },
        )
    }
}

@Composable
private fun QuickActionSheet(
    sub: Subscription,
    onEdit: () -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KvitTheme.colors
    val paused = sub.status == SubStatus.PAUSED
    KvitSheet(onDismiss = onDismiss) {
        Text(sub.name, color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = stringResource(if (paused) R.string.action_resume else R.string.action_pause),
            onClick = onTogglePause,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton(
            text = stringResource(R.string.editor_edit),
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        TextLink(
            stringResource(R.string.action_cancel),
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun Header(onBell: () -> Unit) {
    val colors = KvitTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        rs.tapizlabs.kvit.ui.components.PageHeader(
            eyebrow = stringResource(R.string.dash_overview),
            title = stringResource(R.string.dash_title),
            modifier = Modifier.weight(1f),
        )
        val bgHaze = LocalBgHaze.current
        Box(
            Modifier
                .size(46.dp)
                .then(
                    if (bgHaze != null) {
                        Modifier
                            .hazeChild(bgHaze, CircleShape, kvitHazeStyle())
                            .glassBorderOnly(CircleShape)
                    } else {
                        Modifier.glassSurface(CircleShape)
                    },
                )
                .clip(CircleShape)
                .clickable(onClick = onBell),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Notifications, contentDescription = stringResource(R.string.bell_desc), tint = colors.textHi)
        }
    }
}

@Composable
private fun HeroCard(
    monthly: Double,
    yearly: Double,
    ring: Float,
    soonestDays: Long?,
    currency: String,
    otherCurrencies: Int,
    canConvert: Boolean,
    converting: Boolean,
    unconverted: Int,
    onToggleConvert: () -> Unit,
) {
    val colors = KvitTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.accent, KvitTheme.radius.xl)
            .padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.dash_this_month), color = colors.onAccent.copy(alpha = 0.65f), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(2.dp))
            // Total slides up when the value changes (add/edit/delete/convert)
            AnimatedContent(
                targetState = Money.format(monthly, currency),
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut(tween(150)))
                },
                label = "monthlyTotal",
            ) { total ->
                Text(total, color = colors.onAccent, style = MaterialTheme.typography.displayLarge)
            }
            Text(
                stringResource(R.string.dash_yearly_fmt, Money.format(yearly, currency)),
                color = colors.onAccent.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodyMedium,
            )
            // Mixed-currency affordance: tap to convert all into the main currency.
            if (canConvert) {
                Spacer(Modifier.height(8.dp))
                val label = when {
                    converting && unconverted > 0 ->
                        stringResource(R.string.dash_converted_missing, currency, unconverted)
                    converting -> stringResource(R.string.dash_showing_converted, currency)
                    else -> stringResource(R.string.dash_convert_to, currency)
                }
                Row(
                    Modifier
                        .background(colors.onAccent.copy(alpha = if (converting) 0.20f else 0.12f), KvitTheme.radius.pill)
                        .clickable(onClick = onToggleConvert)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.CurrencyExchange,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        label,
                        color = colors.onAccent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else if (otherCurrencies > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.dash_other_currencies, otherCurrencies),
                    color = colors.onAccent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(colors.onAccent.copy(alpha = 0.14f), KvitTheme.radius.pill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        // Ring shows days until the soonest charge, number centered.
        val ringLabel = when {
            soonestDays == null -> "—"
            soonestDays <= 0 -> "0d"
            else -> "${soonestDays}d"
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ProgressRing(
                progress = ring,
                size = 72.dp,
                stroke = 7.dp,
                trackColor = colors.onAccent.copy(alpha = 0.18f),
                indicatorColor = colors.onAccent,
                label = ringLabel,
                labelColor = colors.onAccent,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.dash_until_charge),
                color = colors.onAccent.copy(alpha = 0.65f),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun FilterRow(state: DashboardState, onSelect: (DashFilter) -> Unit) {
    // Equal-width chips filling the row — consistent, tidy, no scroll jitter.
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DashFilter.entries.forEach { f ->
            FilterChip(
                label = stringResource(f.labelRes),
                count = state.count(f),
                selected = f == state.filter,
                onClick = { onSelect(f) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    val bgHaze = LocalBgHaze.current
    val shape = KvitTheme.radius.lg
    // Selected = clean white pill with ink text (neutral, not the lime accent).
    val selectedFill = androidx.compose.ui.graphics.Color.White
    val selectedInk = rs.tapizlabs.kvit.ui.theme.KvitPalette.Ink
    val fill by animateColorAsState(
        targetValue = if (selected) selectedFill else colors.glass.copy(alpha = 0.10f),
        animationSpec = tween(250),
        label = "chipFill",
    )
    val border by animateColorAsState(
        targetValue = if (selected) selectedFill else colors.glassBorder,
        animationSpec = tween(250),
        label = "chipBorder",
    )
    val countColor by animateColorAsState(
        targetValue = if (selected) selectedInk else colors.textHi,
        animationSpec = tween(250),
        label = "chipCount",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) selectedInk.copy(alpha = 0.65f) else colors.textLo,
        animationSpec = tween(250),
        label = "chipLabel",
    )
    // Vertical layout: big count on top, label under it — even, centered, tidy.
    Column(
        modifier
            .then(if (bgHaze != null) Modifier.hazeChild(bgHaze, shape, kvitHazeStyle()) else Modifier)
            .background(fill, shape)
            .border(1.dp, border, shape)
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            "$count",
            color = countColor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            label,
            color = labelColor,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun UpcomingSheet(state: DashboardState, onDismiss: () -> Unit) {
    val colors = KvitTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val fmt = remember(locale) { DateTimeFormatter.ofPattern("d. MMM", locale) }
    val upcoming = remember(state.subs) {
        state.subs
            .filter { it.status == rs.tapizlabs.kvit.data.SubStatus.ACTIVE }
            .map { Triple(it, it.nextCharge(), it.daysUntilCharge()) }
            .filter { it.third <= 30 }
            .sortedBy { it.third }
    }
    KvitSheet(onDismiss) {
        Text(stringResource(R.string.bell_upcoming_title), color = colors.textHi, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        if (upcoming.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(72.dp).glassSurface(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = colors.textLo,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.bell_upcoming_empty_title),
                    color = colors.textHi,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.bell_upcoming_empty),
                    color = colors.textLo,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        } else {
            upcoming.take(8).forEach { (sub, date, days) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderAvatar(sub.name, sub.iconKey, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sub.name, color = colors.textHi, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (days <= 0) stringResource(R.string.status_today)
                            else "${date.format(fmt)} • ${stringResource(R.string.status_in_days, days)}",
                            color = if (days <= 3) colors.danger else colors.textLo,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Text(
                        Money.format(sub.amount, sub.currency),
                        color = colors.textHi,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EmptyState() {
    val colors = KvitTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .glassSurface(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.ReceiptLong,
                contentDescription = null,
                tint = colors.textLo,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.dash_empty_title), color = colors.textHi, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.dash_empty_body),
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
