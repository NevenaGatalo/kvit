package rs.tapizlabs.kvit.feature.dashboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import rs.tapizlabs.kvit.R
import rs.tapizlabs.kvit.data.BillingCycle
import rs.tapizlabs.kvit.data.SubStatus
import rs.tapizlabs.kvit.data.Subscription
import rs.tapizlabs.kvit.ui.components.Pill
import rs.tapizlabs.kvit.ui.components.ProviderAvatar
import rs.tapizlabs.kvit.ui.components.ProviderIcons
import rs.tapizlabs.kvit.ui.components.glassSurface
import rs.tapizlabs.kvit.ui.theme.KvitTheme
import rs.tapizlabs.kvit.util.Money

/** List card with the colored left-edge accent seen in the reference. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubscriptionRow(
    sub: Subscription,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    val edge = ProviderIcons.colorFor(sub.name, sub.iconKey)
    val days = sub.daysUntilCharge()
    val dueSoon = sub.status == SubStatus.ACTIVE && days <= 3

    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(KvitTheme.radius.md)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(44.dp)
                .background(edge, androidx.compose.foundation.shape.RoundedCornerShape(999.dp)),
        )
        Spacer(Modifier.width(12.dp))
        ProviderAvatar(sub.name, sub.iconKey, Modifier.padding(vertical = 14.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(sub.name, color = colors.textHi, fontWeight = FontWeight.SemiBold)
            val sub2 = when (sub.status) {
                SubStatus.PAUSED -> stringResource(R.string.status_paused)
                SubStatus.CANCELED -> stringResource(R.string.status_canceled)
                else -> if (days <= 0) stringResource(R.string.status_today) else stringResource(R.string.status_in_days, days)
            }
            Text(
                "${stringResource(sub.cycle.labelRes)} • $sub2",
                color = if (dueSoon) colors.danger else colors.textLo,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                Money.format(sub.amount, sub.currency),
                color = colors.textHi,
                fontWeight = FontWeight.Bold,
            )
            if (dueSoon) {
                Spacer(Modifier.height(4.dp))
                Pill(stringResource(R.string.pill_due_soon), colors.dangerBg, colors.danger)
            }
        }
    }
}
