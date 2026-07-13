package rs.tapizlabs.kvit.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import rs.tapizlabs.kvit.ui.theme.KvitTheme

/**
 * HazeState whose source is the app's gradient background — lets glass elements
 * that scroll *with* the content (chips, bell) still show a real backdrop blur
 * of the glow behind them via [dev.chrisbanes.haze.hazeChild].
 */
val LocalBgHaze = compositionLocalOf<HazeState?> { null }

/**
 * Shared frosted-glass style for all [dev.chrisbanes.haze.hazeChild] panels.
 * The tint is deliberately strong: the nav pill floats over arbitrary content
 * (bright hero card, list rows), and a weak tint lets text read through.
 */
@Composable
fun kvitHazeStyle(): HazeStyle {
    val c = KvitTheme.colors
    return HazeStyle(
        backgroundColor = c.background,
        tint = HazeTint.Color(c.background.copy(alpha = 0.45f)),
        blurRadius = 40.dp,
    )
}

/**
 * A frosted-glass panel: translucent fill + hairline border, and — on API 31+ —
 * a real background blur via [RenderEffect]. Content drawn *inside* the same
 * layer is not blurred; the blur applies to what this panel composites over,
 * so use it as a self-contained surface with its own translucent tint.
 *
 * On API 26–30 (no RenderEffect) it degrades gracefully to translucent + border.
 */
fun Modifier.glass(
    shape: RoundedCornerShape,
    tint: Color,
    border: Color,
    blurRadius: Dp = 24.dp,
): Modifier = this
    .clip(shape)
    .then(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = RenderEffect
                    .createBlurEffect(
                        blurRadius.toPx(),
                        blurRadius.toPx(),
                        Shader.TileMode.CLAMP,
                    )
                    .asComposeRenderEffect()
            }
        } else {
            Modifier
        },
    )

/**
 * Simpler helper for cards that should read as glass without blurring their own
 * content: translucent fill + hairline border + rounded clip. Use this for the
 * hero-adjacent cards, chips and nav where legibility matters most.
 */
@Composable
fun Modifier.glassSurface(shape: RoundedCornerShape): Modifier {
    val c = KvitTheme.colors
    return this
        .clip(shape)
        .background(c.glass, shape)
        .border(1.dp, c.glassBorder, shape)
}

/**
 * Border + faint tint only (no opaque fill) — layered ON TOP of a [hazeChild]
 * so the real backdrop blur shows through while keeping the glass edge + a hint
 * of tint for legibility.
 */
@Composable
fun Modifier.glassBorderOnly(shape: RoundedCornerShape): Modifier {
    val c = KvitTheme.colors
    return this
        .background(c.glass.copy(alpha = 0.10f), shape)
        .border(1.dp, c.glassBorder, shape)
}

/**
 * Full-screen dark background with a warm mesh-like glow near the top,
 * echoing the reference's under-notch gradient. Draw app content on top.
 */
@Composable
fun KvitBackground(content: @Composable () -> Unit) {
    val c = KvitTheme.colors
    val bgHaze = remember { HazeState() }
    Box(Modifier.fillMaxSize().background(c.background)) {
        // Two soft radial glows blended into the top area.
        Box(
            Modifier
                .fillMaxSize()
                .haze(bgHaze)
                .background(
                    Brush.radialGradient(
                        colors = listOf(c.glowA, Color.Transparent),
                        center = Offset(0.5f * 1080f, -120f),
                        radius = 900f,
                    ),
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(c.glowB.copy(alpha = 0.6f), Color.Transparent),
                        center = Offset(0.15f * 1080f, 120f),
                        radius = 700f,
                    ),
                ),
        )
        CompositionLocalProvider(LocalBgHaze provides bgHaze) {
            content()
        }
    }
}
