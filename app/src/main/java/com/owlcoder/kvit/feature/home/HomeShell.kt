package com.owlcoder.kvit.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import com.owlcoder.kvit.feature.dashboard.DashboardScreen
import com.owlcoder.kvit.feature.dashboard.DashboardViewModel
import com.owlcoder.kvit.feature.settings.SettingsScreen
import com.owlcoder.kvit.feature.settings.SettingsViewModel
import com.owlcoder.kvit.feature.stats.StatsScreen
import com.owlcoder.kvit.feature.stats.StatsViewModel
import com.owlcoder.kvit.ui.components.FloatingBottomNav
import com.owlcoder.kvit.ui.components.KvitTab
import com.owlcoder.kvit.ui.theme.KvitTheme

/**
 * Main shell: three tabs behind one floating nav pill + FAB. The shared
 * [HazeState] is fed by whichever tab's scroll container is on screen, so the
 * pill's backdrop blur works on every tab. List states are hoisted here so
 * each tab keeps its scroll position across switches.
 */
@Composable
fun HomeShell(
    dashVm: DashboardViewModel,
    statsVm: StatsViewModel,
    settingsVm: SettingsViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableStateOf(KvitTab.HOME) }
    val hazeState = remember { HazeState() }
    val dashList = rememberLazyListState()
    val statsList = rememberLazyListState()
    val settingsList = rememberLazyListState()
    val colors = KvitTheme.colors

    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(300)) { dir * it / 10 } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(200)) { -dir * it / 10 } + fadeOut(tween(150)))
            },
            label = "tab",
        ) { t ->
            when (t) {
                KvitTab.HOME -> DashboardScreen(vm = dashVm, onOpen = onOpen, hazeState = hazeState, listState = dashList)
                KvitTab.STATS -> StatsScreen(vm = statsVm, hazeState = hazeState, listState = statsList)
                KvitTab.SETTINGS -> SettingsScreen(vm = settingsVm, hazeState = hazeState, listState = settingsList)
            }
        }

        // Bottom fade so scrolling content dissolves into the background
        // before it reaches the nav pill (keeps the overlap intentional-looking).
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(170.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.6f to colors.background.copy(alpha = 0.8f),
                        1f to colors.background,
                    ),
                ),
        )

        FloatingBottomNav(
            current = tab,
            onSelect = { tab = it },
            onFab = onAdd,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
