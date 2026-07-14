package com.owlcoder.kvit.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.owlcoder.kvit.R
import com.owlcoder.kvit.ui.components.PrimaryButton
import com.owlcoder.kvit.ui.components.TextLink
import com.owlcoder.kvit.ui.components.glassSurface
import com.owlcoder.kvit.ui.theme.KvitTheme
import com.owlcoder.kvit.util.AppLocale
import kotlin.math.absoluteValue

private data class OnbPage(
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
)

// Page 0 = language, page 1 = mandatory Terms gate, pages 2.. = feature intro.
private const val TERMS_INDEX = 1

private val pages = listOf(
    OnbPage(Icons.Rounded.ReceiptLong, R.string.onb_welcome_title, R.string.onb_welcome_body),
    OnbPage(Icons.Rounded.Gavel, R.string.terms_title, R.string.terms_body), // terms gate
    OnbPage(Icons.Rounded.CalendarMonth, R.string.onb_track_title, R.string.onb_track_body),
    OnbPage(Icons.Rounded.Lock, R.string.onb_private_title, R.string.onb_private_body),
    OnbPage(Icons.Rounded.NotificationsActive, R.string.onb_remind_title, R.string.onb_remind_body),
)

/**
 * Swipeable intro: language pick on the first page (switches the whole UI live),
 * feature pages with a pulsing hero + floating glass pills, and a final page that
 * asks for the notification permission before handing off via [onFinished].
 */
@Composable
fun OnboardingScreen(
    languageTag: String,
    onPickLanguage: (String) -> Unit,
    /** [notificationsGranted] = whether reminders should be on (permission granted / already had it). */
    onFinished: (notificationsGranted: Boolean) -> Unit,
) {
    val colors = KvitTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState { pages.size }
    val onLast = pagerState.currentPage == pages.lastIndex
    val onTerms = pagerState.currentPage == TERMS_INDEX
    var termsAccepted by remember { mutableStateOf(false) }

    fun alreadyGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> onFinished(granted) }

    // "Skip"/"Maybe later" → reminders off (unless the permission was already granted).
    fun skip() = onFinished(alreadyGranted())

    fun finishWithPermission() {
        if (alreadyGranted()) onFinished(true)
        else notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        AnimatedVisibility(
            // No skipping on the mandatory terms gate.
            visible = !onLast && !onTerms,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            TextLink(stringResource(R.string.action_skip), onClick = { skip() })
        }

        HorizontalPager(
            state = pagerState,
            // Block swiping past the terms gate until it's accepted.
            userScrollEnabled = termsAccepted || pagerState.currentPage < TERMS_INDEX,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 150.dp),
        ) { pageIndex ->
            val page = pages[pageIndex]
            // Parallax: fade + shrink as the page scrolls away
            val offset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val d = offset.absoluteValue.coerceIn(0f, 1f)
                        alpha = 1f - d * 0.7f
                        val scale = 1f - d * 0.1f
                        scaleX = scale
                        scaleY = scale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (pageIndex == TERMS_INDEX) Arrangement.Top else Arrangement.Center,
            ) {
                if (pageIndex == TERMS_INDEX) {
                    TermsContent(
                        languageTag = languageTag,
                        accepted = termsAccepted,
                        onToggle = { termsAccepted = it },
                    )
                } else {
                    Hero(icon = page.icon, pageIndex = pageIndex)
                    Spacer(Modifier.height(32.dp))
                    Text(
                        stringResource(page.titleRes),
                        color = colors.textHi,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(page.bodyRes),
                        color = colors.textLo,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    if (pageIndex == 0) {
                        Spacer(Modifier.height(24.dp))
                        LanguagePicker(current = languageTag, onPick = onPickLanguage)
                    }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WormIndicator(count = pages.size, current = pagerState.currentPage)
            Spacer(Modifier.height(24.dp))
            AnimatedContent(
                targetState = when {
                    onLast -> 2
                    onTerms -> 1
                    else -> 0
                },
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "onbCta",
            ) { ctaKind ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (ctaKind) {
                        2 -> {
                            PrimaryButton(
                                text = stringResource(R.string.onb_enable_notifications),
                                onClick = ::finishWithPermission,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextLink(stringResource(R.string.action_later), onClick = { skip() })
                        }
                        1 -> {
                            // Mandatory terms gate — disabled until accepted.
                            PrimaryButton(
                                text = stringResource(R.string.terms_agree),
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage(TERMS_INDEX + 1) }
                                },
                                enabled = termsAccepted,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(40.dp))
                        }
                        else -> {
                            PrimaryButton(
                                text = stringResource(R.string.action_next),
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // Keeps the CTA block the same height on every page
                            Spacer(Modifier.height(40.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Mandatory terms gate content: full structured document + an accept checkbox. */
@Composable
private fun TermsContent(languageTag: String, accepted: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = KvitTheme.colors
    val doc = remember(languageTag) { termsFor(languageTag) }
    Spacer(Modifier.height(4.dp))
    Box(
        Modifier
            .size(60.dp)
            .background(colors.accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Gavel, null, tint = colors.onAccent, modifier = Modifier.size(28.dp))
    }
    Spacer(Modifier.height(12.dp))
    Text(
        doc.title,
        color = colors.textHi,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(2.dp))
    Text(doc.lastUpdated, color = colors.textLo, style = MaterialTheme.typography.labelMedium)
    Spacer(Modifier.height(12.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp)
            .glassSurface(KvitTheme.radius.lg)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(doc.intro, color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        doc.sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    section.title,
                    color = colors.textHi,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(section.text, color = colors.textLo, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .glassSurface(KvitTheme.radius.md)
            .clickable { onToggle(!accepted) }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(if (accepted) colors.accent else colors.surface, KvitTheme.radius.sm)
                .border(1.dp, if (accepted) colors.accent else colors.border, KvitTheme.radius.sm),
            contentAlignment = Alignment.Center,
        ) {
            if (accepted) Icon(Icons.Rounded.Check, null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.terms_checkbox),
            color = colors.textHi,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Accent hero icon with pulsing halo rings and page-specific floating pills. */
@Composable
private fun Hero(icon: ImageVector, pageIndex: Int) {
    val colors = KvitTheme.colors
    val infinite = rememberInfiniteTransition(label = "onbHero")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "pulse",
    )
    val bob by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "bob",
    )
    val breathe by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "breathe",
    )

    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        HaloRing(progress = pulse)
        HaloRing(progress = (pulse + 0.5f) % 1f)
        Box(
            Modifier
                .size(112.dp)
                .graphicsLayer { scaleX = breathe; scaleY = breathe }
                .background(colors.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(52.dp))
        }
        when (pageIndex) {
            1 -> {
                FloatingPill(
                    text = "Netflix · €9.99",
                    dot = androidx.compose.ui.graphics.Color(0xFFE50914),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (bob * 6).dp),
                )
                FloatingPill(
                    text = "Spotify · €5.99",
                    dot = androidx.compose.ui.graphics.Color(0xFF1DB954),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-10).dp, y = (-bob * 6).dp),
                )
            }
            3 -> {
                FloatingPill(
                    text = stringResource(R.string.status_in_days, 3),
                    dot = colors.accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (bob * 6).dp),
                )
            }
        }
    }
}

@Composable
private fun HaloRing(progress: Float) {
    val colors = KvitTheme.colors
    Box(
        Modifier
            .size(112.dp)
            .graphicsLayer {
                val scale = 1f + progress * 0.55f
                scaleX = scale
                scaleY = scale
                alpha = (1f - progress) * 0.30f
            }
            .border(2.dp, colors.accent, CircleShape),
    )
}

@Composable
private fun FloatingPill(
    text: String,
    dot: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = KvitTheme.colors
    Row(
        modifier
            .glassSurface(KvitTheme.radius.pill)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            color = colors.textHi,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun LanguagePicker(current: String, onPick: (String) -> Unit) {
    val colors = KvitTheme.colors
    val options = listOf(
        AppLocale.SERBIAN to stringResource(R.string.lang_sr),
        AppLocale.ENGLISH to stringResource(R.string.lang_en),
        AppLocale.FRENCH to stringResource(R.string.lang_fr),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (tag, label) ->
            val selected = tag == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .glassSurface(KvitTheme.radius.md)
                    .then(
                        if (selected) Modifier.border(1.dp, colors.accent, KvitTheme.radius.md) else Modifier,
                    )
                    .clickable { onPick(tag) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    color = colors.textHi,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                AnimatedVisibility(visible = selected, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
                    Icon(Icons.Rounded.Check, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun WormIndicator(count: Int, current: Int) {
    val colors = KvitTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val active = i == current
            val width by animateDpAsState(
                targetValue = if (active) 24.dp else 8.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "worm$i",
            )
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .background(if (active) colors.accent else colors.border, CircleShape),
            )
        }
    }
}
