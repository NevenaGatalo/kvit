package com.owlcoder.kvit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import com.owlcoder.kvit.feature.dashboard.DashboardViewModel
import com.owlcoder.kvit.feature.editor.EditorSheet
import com.owlcoder.kvit.feature.editor.EditorViewModel
import com.owlcoder.kvit.feature.home.HomeShell
import com.owlcoder.kvit.feature.onboarding.OnboardingScreen
import com.owlcoder.kvit.feature.settings.SettingsViewModel
import com.owlcoder.kvit.feature.stats.StatsViewModel
import com.owlcoder.kvit.reminder.Notifications
import com.owlcoder.kvit.ui.components.KvitBackground
import com.owlcoder.kvit.ui.theme.KvitTheme
import com.owlcoder.kvit.util.AppLocale
import com.owlcoder.kvit.util.ProvideAppLanguage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KvitTheme {
                KvitBackground {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .systemBarsPadding(),
                    ) {
                        KvitRoot()
                    }
                }
            }
        }
    }
}

private object Routes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
}

@Composable
private fun KvitRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as KvitApp
    val factory = KvitViewModelFactory(app.repository, app.prefs, app.ratesRepository, app.backupManager)
    val scope = rememberCoroutineScope()

    // Gate on the first DataStore emission so both start destination and
    // language render correctly from the first frame (no flash).
    val boot by remember {
        combine(app.prefs.onboarded, app.prefs.language) { onboarded, language ->
            onboarded to language
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    val current = boot
    if (current == null) {
        LoadingScreen()
        return
    }
    val (onboarded, storedLang) = current
    val languageTag = storedLang ?: AppLocale.systemDefault()

    ProvideAppLanguage(languageTag) {
        // Channel name/description follow the app language.
        val localizedCtx = LocalContext.current
        LaunchedEffect(languageTag) { Notifications.ensureChannel(localizedCtx) }

        val navController = rememberNavController()
        val start = if (onboarded) Routes.DASHBOARD else Routes.ONBOARDING

        fun finishOnboarding() {
            scope.launch { app.prefs.setOnboarded(true) }
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(0) { inclusive = true }
            }
        }

        NavHost(
            navController = navController,
            startDestination = start,
            enterTransition = { slideInHorizontally(tween(350)) { it / 4 } + fadeIn(tween(350)) },
            exitTransition = { slideOutHorizontally(tween(250)) { -it / 4 } + fadeOut(tween(250)) },
            popEnterTransition = { slideInHorizontally(tween(350)) { -it / 4 } + fadeIn(tween(350)) },
            popExitTransition = { slideOutHorizontally(tween(250)) { it / 4 } + fadeOut(tween(250)) },
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    languageTag = languageTag,
                    onPickLanguage = { tag -> scope.launch { app.prefs.setLanguage(tag) } },
                    onFinished = { notificationsGranted ->
                        // Persist the real reminder state chosen during onboarding
                        // (skip / "maybe later" → off; allow → on), then schedule/cancel.
                        scope.launch { app.prefs.setNotificationsEnabled(notificationsGranted) }
                        if (notificationsGranted) {
                            com.owlcoder.kvit.reminder.ReminderScheduler.scheduleDaily(app)
                        } else {
                            com.owlcoder.kvit.reminder.ReminderScheduler.cancel(app)
                        }
                        finishOnboarding()
                    },
                )
            }
            composable(Routes.DASHBOARD) {
                val dashVm: DashboardViewModel = viewModel(factory = factory)
                val statsVm: StatsViewModel = viewModel(factory = factory)
                val settingsVm: SettingsViewModel = viewModel(factory = factory)
                val editorVm: EditorViewModel = viewModel(factory = factory)
                val defaultCurrency by app.prefs.currency.collectAsStateWithLifecycle(initialValue = "EUR")
                // null = closed, 0 = new subscription, >0 = edit that id.
                var editorTarget by remember { mutableStateOf<Long?>(null) }
                val dashBlur by animateDpAsState(
                    targetValue = if (editorTarget != null) 20.dp else 0.dp,
                    animationSpec = tween(250),
                    label = "dashBlur",
                )
                HomeShell(
                    dashVm = dashVm,
                    statsVm = statsVm,
                    settingsVm = settingsVm,
                    onAdd = { editorTarget = 0L },
                    onOpen = { id -> editorTarget = id },
                    modifier = Modifier.blur(dashBlur),
                )
                editorTarget?.let { target ->
                    EditorSheet(
                        vm = editorVm,
                        subId = target.takeIf { it > 0 },
                        defaultCurrency = defaultCurrency,
                        onClose = { editorTarget = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KvitTheme.colors.accent)
    }
}
