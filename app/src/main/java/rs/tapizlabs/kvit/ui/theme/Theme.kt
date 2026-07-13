package rs.tapizlabs.kvit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/** Access Kvit's semantic colors: `KvitTheme.colors.accent`. */
val LocalKvitColors = staticCompositionLocalOf { DarkKvitColors }

object KvitTheme {
    val colors: KvitColors
        @Composable get() = LocalKvitColors.current
    val radius get() = KvitRadius
}

@Composable
fun KvitTheme(
    // Kvit is dark-first: default to dark regardless of the system setting.
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkKvitColors else LightKvitColors

    // Material scheme kept minimal — Kvit components read KvitTheme.colors directly,
    // but Material3 primitives (ripples, text selection) still need a scheme.
    val material = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            surface = colors.surface,
            onBackground = colors.textHi,
            onSurface = colors.textHi,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            surface = colors.surface,
            onBackground = colors.textHi,
            onSurface = colors.textHi,
        )
    }

    CompositionLocalProvider(LocalKvitColors provides colors) {
        MaterialTheme(
            colorScheme = material,
            typography = KvitTypography,
            content = content,
        )
    }
}
