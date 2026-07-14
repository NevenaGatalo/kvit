package com.owlcoder.kvit.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.owlcoder.kvit.R
import com.owlcoder.kvit.ui.theme.KvitTheme

/** A known provider: brand tile color + bundled logo drawable. */
private data class Provider(val brand: Color, @DrawableRes val logo: Int, val keywords: List<String>)

/**
 * Offline provider registry. Matches a subscription name against known brands
 * (logo + color); anything unknown falls back to a colored initial.
 */
object ProviderIcons {
    private val providers = listOf(
        Provider(Color(0xFFE50914), R.drawable.logo_netflix, listOf("netflix")),
        Provider(Color(0xFF1DB954), R.drawable.logo_spotify, listOf("spotify")),
        Provider(Color(0xFFFF0000), R.drawable.logo_youtube, listOf("youtube", "yt premium", "youtube music")),
        Provider(Color(0xFFFF9900), R.drawable.logo_amazon, listOf("amazon", "prime", "aws")),
        Provider(Color(0xFF113CCF), R.drawable.logo_disney, listOf("disney", "disney+", "disney plus")),
        Provider(Color(0xFF111111), R.drawable.logo_apple, listOf("apple", "icloud", "apple music", "apple tv", "app store")),
        Provider(Color(0xFF6E5494), R.drawable.logo_github, listOf("github", "copilot")),
        Provider(Color(0xFF111111), R.drawable.logo_notion, listOf("notion")),
        Provider(Color(0xFF4285F4), R.drawable.logo_google, listOf("google", "gmail", "google one", "workspace", "gdrive")),
        Provider(Color(0xFFFA0F00), R.drawable.logo_adobe, listOf("adobe", "photoshop", "creative cloud", "lightroom")),
        Provider(Color(0xFF9146FF), R.drawable.logo_twitch, listOf("twitch")),
        Provider(Color(0xFF0061FF), R.drawable.logo_dropbox, listOf("dropbox")),
        Provider(Color(0xFF991EEB), R.drawable.logo_hbo, listOf("hbo", "max", "hbo max")),
    )

    private val fallbackPalette = listOf(
        Color(0xFF7759C2), Color(0xFFFC6D26), Color(0xFF2AA5A0),
        Color(0xFFE24378), Color(0xFF5B8DEF), Color(0xFFCBA135),
    )

    private fun match(name: String): Provider? {
        val n = name.trim().lowercase()
        if (n.isEmpty()) return null
        return providers.firstOrNull { p -> p.keywords.any { n == it || n.contains(it) } }
    }

    fun colorFor(name: String, iconKey: String?): Color {
        match(iconKey ?: name)?.let { return it.brand }
        val key = name.ifBlank { "?" }
        return fallbackPalette[(key.hashCode() and 0x7FFFFFFF) % fallbackPalette.size]
    }

    @DrawableRes
    fun logoFor(name: String, iconKey: String?): Int? = match(iconKey ?: name)?.logo
}

@Composable
fun ProviderAvatar(
    name: String,
    iconKey: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val color = ProviderIcons.colorFor(name, iconKey)
    val logo = ProviderIcons.logoFor(name, iconKey)
    Box(
        modifier = modifier
            .size(size)
            .background(color, KvitTheme.radius.md),
        contentAlignment = Alignment.Center,
    ) {
        if (logo != null) {
            Icon(
                painter = painterResource(logo),
                contentDescription = name,
                tint = Color.White,
                modifier = Modifier.padding(size * 0.22f).size(size),
            )
        } else {
            val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}
