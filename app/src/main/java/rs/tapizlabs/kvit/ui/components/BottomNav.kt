package rs.tapizlabs.kvit.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
import rs.tapizlabs.kvit.R
import rs.tapizlabs.kvit.ui.theme.KvitTheme

enum class KvitTab(val icon: ImageVector, @StringRes val labelRes: Int) {
    HOME(Icons.Rounded.Home, R.string.tab_home),
    STATS(Icons.Rounded.BarChart, R.string.tab_stats),
    SETTINGS(Icons.Rounded.Settings, R.string.tab_settings),
}

/**
 * Floating glass nav pill + accent FAB, matching the reference's bottom bar.
 * The pill uses a real backdrop blur ([hazeChild]) over [hazeState] captured
 * from the scrolling content behind it.
 */
@Composable
fun FloatingBottomNav(
    current: KvitTab,
    onSelect: (KvitTab) -> Unit,
    onFab: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    Row(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Nav pill — real backdrop blur + hairline border tint
        Row(
            Modifier
                .weight(1f)
                .hazeChild(hazeState, KvitTheme.radius.pill, kvitHazeStyle())
                .glassBorderOnly(KvitTheme.radius.pill)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KvitTab.entries.forEach { tab ->
                NavItem(tab = tab, selected = tab == current, onClick = { onSelect(tab) })
            }
        }

        // FAB with a small press-scale so the tap feels alive
        val fabInteraction = remember { MutableInteractionSource() }
        val pressed by fabInteraction.collectIsPressedAsState()
        val fabScale by animateFloatAsState(
            targetValue = if (pressed) 0.88f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "fabScale",
        )
        Box(
            Modifier
                .size(60.dp)
                .graphicsLayer { scaleX = fabScale; scaleY = fabScale }
                .background(colors.accent, CircleShape)
                .clickable(interactionSource = fabInteraction, indication = null, onClick = onFab),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.fab_add), tint = colors.onAccent)
        }
    }
}

@Composable
private fun NavItem(tab: KvitTab, selected: Boolean, onClick: () -> Unit) {
    val colors = KvitTheme.colors
    val interaction = remember { MutableInteractionSource() }
    // Lime bubble pops in behind the selected icon
    val bubble by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "navBubble",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textLo,
        animationSpec = tween(200),
        label = "navTint",
    )
    Box(
        Modifier
            .size(48.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = bubble
                    scaleY = bubble
                    alpha = bubble.coerceIn(0f, 1f)
                }
                .background(colors.accent, CircleShape),
        )
        Icon(
            tab.icon,
            contentDescription = stringResource(tab.labelRes),
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}
