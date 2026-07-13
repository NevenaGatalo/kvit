package rs.tapizlabs.kvit.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Kvit palette — high-contrast rounded UI with a single lime accent.
 * Values are shared across dark/light; [KvitColors] picks per-theme roles.
 */
object KvitPalette {
    val Lime = Color(0xFFDFFF3E)
    val LimeDim = Color(0xFFC5E635)
    val Ink = Color(0xFF0E0E10) // app background (deep near-black)
    val InkSurface = Color(0xFF1C1C1F) // dark cards / nav / chips
    val InkSurfaceHi = Color(0xFF2A2A2E)
    val White = Color(0xFFFFFFFF)
    val OffWhite = Color(0xFFF4F4F5) // light background
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceMuted = Color(0xFFEDEDEF)

    val TextOnDarkHi = Color(0xFFFFFFFF)
    val TextOnDarkLo = Color(0xFF9A9A9E)
    val TextOnLightHi = Color(0xFF111114)
    val TextOnLightLo = Color(0xFF6E6E73)

    val Danger = Color(0xFFFF6B6B)
    val DangerBg = Color(0xFFFFE1E1)
    val Success = Color(0xFF57C77A)
    val BorderDark = Color(0xFF2E2E32)
    val BorderLight = Color(0xFFE1E1E4)
}

/** Semantic color roles resolved per theme (see [LocalKvitColors]). */
data class KvitColors(
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    /** Translucent fill for glass panels (used over the gradient/blur). */
    val glass: Color,
    /** Hairline border on glass panels. */
    val glassBorder: Color,
    /** Warm glow colors for the top mesh gradient (start → mid → transparent). */
    val glowA: Color,
    val glowB: Color,
    val accent: Color,
    val onAccent: Color,
    val textHi: Color,
    val textLo: Color,
    val border: Color,
    val danger: Color,
    val dangerBg: Color,
    val success: Color,
    val isDark: Boolean,
)

val DarkKvitColors = KvitColors(
    background = KvitPalette.Ink,
    surface = KvitPalette.InkSurface,
    surfaceMuted = KvitPalette.InkSurfaceHi,
    // Darker, less milky frosted panel — reads as tinted glass, not gray.
    glass = Color(0x1FFFFFFF),        // ~12% white over deep ink
    glassBorder = Color(0x1AFFFFFF),
    glowA = Color(0xFF33330F),        // warm olive glow near the notch
    glowB = Color(0xFF16290F),        // subtle green-tint blend
    accent = KvitPalette.Lime,
    onAccent = KvitPalette.Ink,
    textHi = KvitPalette.TextOnDarkHi,
    textLo = KvitPalette.TextOnDarkLo,
    border = KvitPalette.BorderDark,
    danger = KvitPalette.Danger,
    dangerBg = Color(0x33FF6B6B),
    success = KvitPalette.Success,
    isDark = true,
)

val LightKvitColors = KvitColors(
    background = KvitPalette.OffWhite,
    surface = KvitPalette.LightSurface,
    surfaceMuted = KvitPalette.LightSurfaceMuted,
    glass = Color(0xCCFFFFFF),
    glassBorder = Color(0x14000000),
    glowA = Color(0xFFEAF3B0),
    glowB = Color(0xFFF4E4C8),
    accent = KvitPalette.Lime,
    onAccent = KvitPalette.Ink,
    textHi = KvitPalette.TextOnLightHi,
    textLo = KvitPalette.TextOnLightLo,
    border = KvitPalette.BorderLight,
    danger = KvitPalette.Danger,
    dangerBg = KvitPalette.DangerBg,
    success = KvitPalette.Success,
    isDark = false,
)
