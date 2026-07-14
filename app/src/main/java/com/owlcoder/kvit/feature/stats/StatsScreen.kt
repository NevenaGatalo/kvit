package com.owlcoder.kvit.feature.stats

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import com.owlcoder.kvit.R
import com.owlcoder.kvit.data.Categories
import com.owlcoder.kvit.ui.components.Pill
import com.owlcoder.kvit.ui.components.ProviderAvatar
import com.owlcoder.kvit.ui.components.glassSurface
import com.owlcoder.kvit.ui.theme.KvitTheme
import com.owlcoder.kvit.util.Money
import java.time.format.DateTimeFormatter

/** Statistics tab: category breakdown, top spenders, cycles, next-30-days outlook. */
@Composable
fun StatsScreen(
    vm: StatsViewModel,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = KvitTheme.colors

    LazyColumn(
        modifier
            .fillMaxSize()
            .haze(hazeState),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            com.owlcoder.kvit.ui.components.PageHeader(
                eyebrow = stringResource(R.string.stats_subtitle),
                title = stringResource(R.string.stats_title),
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        if (state.subs.isEmpty()) {
            item { EmptyStats() }
            return@LazyColumn
        }

        item { TotalsCard(state) }
        item { SectionCard(stringResource(R.string.stats_by_category)) { CategoryBars(state) } }
        item { SectionCard(stringResource(R.string.stats_top)) { TopSubs(state) } }
        item { SectionCard(stringResource(R.string.stats_by_cycle)) { CycleChips(state) } }
        item { SectionCard(stringResource(R.string.stats_next30)) { Upcoming(state) } }
    }
}

@Composable
private fun TotalsCard(state: StatsState) {
    val colors = KvitTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .glassSurface(KvitTheme.radius.xl)
            .padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.stats_monthly), color = colors.textLo, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(2.dp))
            AnimatedContent(
                targetState = Money.format(state.monthlyTotal, state.currency),
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut(tween(150)))
                },
                label = "statsTotal",
            ) { total ->
                Text(total, color = colors.textHi, style = MaterialTheme.typography.displayLarge)
            }
            Text(
                stringResource(R.string.dash_yearly_fmt, Money.format(state.yearlyTotal, state.currency)),
                color = colors.textLo,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    stringResource(R.string.stats_active_fmt, state.activeCount),
                    bg = colors.accent.copy(alpha = 0.18f),
                    fg = colors.accent,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${stringResource(R.string.stats_avg)}: ${Money.format(state.avgPerSub, state.currency)}",
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val colors = KvitTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .glassSurface(KvitTheme.radius.lg)
            .padding(18.dp),
    ) {
        Text(title, color = colors.textLo, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun CategoryBars(state: StatsState) {
    val colors = KvitTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        state.byCategory.forEach { cat ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(Categories.colorFor(cat.key), CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(Categories.labelRes(cat.key)),
                        color = colors.textHi,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        Money.format(cat.monthly, state.currency),
                        color = colors.textHi,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${(cat.share * 100).toInt()}%",
                        color = colors.textLo,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.height(8.dp))
                AnimatedBar(share = cat.share, color = Categories.colorFor(cat.key))
            }
        }
    }
}

/** Horizontal bar that grows from zero when it first appears / the share changes. */
@Composable
private fun AnimatedBar(share: Float, color: androidx.compose.ui.graphics.Color) {
    val colors = KvitTheme.colors
    val anim = remember { Animatable(0f) }
    LaunchedEffect(share) {
        anim.animateTo(share, tween(700, easing = FastOutSlowInEasing))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(colors.surfaceMuted, KvitTheme.radius.pill),
    ) {
        Box(
            Modifier
                .fillMaxWidth(anim.value.coerceIn(0f, 1f))
                .height(8.dp)
                .background(color, KvitTheme.radius.pill),
        )
    }
}

@Composable
private fun TopSubs(state: StatsState) {
    val colors = KvitTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.topSubs.forEach { sub ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderAvatar(sub.name, sub.iconKey, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(sub.name, color = colors.textHi, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(sub.cycle.labelRes),
                        color = colors.textLo,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(
                    stringResource(R.string.stats_monthly_fmt, Money.format(sub.monthlyCost, sub.currency)),
                    color = colors.textHi,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun CycleChips(state: StatsState) {
    val colors = KvitTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.cycleCounts.forEach { (cycle, count) ->
            Column(
                Modifier
                    .weight(1f)
                    .glassSurface(KvitTheme.radius.md)
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "$count",
                    color = if (count > 0) colors.accent else colors.textLo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(cycle.labelRes),
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun Upcoming(state: StatsState) {
    val colors = KvitTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val fmt = remember(locale) { DateTimeFormatter.ofPattern("d. MMM", locale) }
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                Money.format(state.next30Total, state.currency),
                color = colors.textHi,
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.stats_next30_fmt, state.upcoming.size),
                color = colors.textLo,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.upcoming.take(5).forEach { charge ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProviderAvatar(charge.sub.name, charge.sub.iconKey, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        charge.sub.name,
                        color = colors.textHi,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (charge.days <= 0) stringResource(R.string.status_today) else charge.date.format(fmt),
                        color = if (charge.days <= 3) colors.danger else colors.textLo,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        Money.format(charge.sub.amount, charge.sub.currency),
                        color = colors.textHi,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStats() {
    val colors = KvitTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .glassSurface(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Insights, contentDescription = null, tint = colors.textLo, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.stats_empty), color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
    }
}
