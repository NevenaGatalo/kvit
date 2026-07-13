package rs.tapizlabs.kvit.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import rs.tapizlabs.kvit.R

/**
 * Categories are stored as stable keys so the UI can localize them.
 * [normalize] also maps legacy rows that stored a raw Serbian label.
 */
object Categories {
    const val OTHER = "other"

    val KEYS = listOf("entertainment", "music", "work", "health", "software", OTHER)

    @StringRes
    fun labelRes(key: String): Int = when (normalize(key)) {
        "entertainment" -> R.string.cat_entertainment
        "music" -> R.string.cat_music
        "work" -> R.string.cat_work
        "health" -> R.string.cat_health
        "software" -> R.string.cat_software
        else -> R.string.cat_other
    }

    /** Fixed chart color per category (index-stable with [KEYS]). */
    fun colorFor(key: String): Color = when (normalize(key)) {
        "entertainment" -> Color(0xFFE24378)
        "music" -> Color(0xFF57C77A)
        "work" -> Color(0xFF5B8DEF)
        "health" -> Color(0xFFFC6D26)
        "software" -> Color(0xFF9B7DE8)
        else -> Color(0xFFCBA135)
    }

    fun normalize(raw: String): String {
        val key = raw.trim().lowercase()
        return when (key) {
            in KEYS -> key
            "zabava" -> "entertainment"
            "muzika" -> "music"
            "posao" -> "work"
            "zdravlje" -> "health"
            "softver" -> "software"
            else -> OTHER
        }
    }
}
