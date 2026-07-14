package com.owlcoder.kvit.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * In-app language switching without activity recreation: wraps the composition
 * in a [Context] whose configuration carries the chosen locale, so every
 * `stringResource` call below resolves against it and flips live on change.
 */
object AppLocale {
    /** Serbian uses the Latin-script tag so dates/resources render in latinica. */
    const val SERBIAN = "sr-Latn"
    const val ENGLISH = "en"
    const val FRENCH = "fr"

    val SUPPORTED = listOf(SERBIAN, ENGLISH, FRENCH)

    /** Best supported match for the device's system locale. */
    fun systemDefault(): String {
        val sys = Resources.getSystem().configuration.locales[0]
        return when (sys.language) {
            "sr" -> SERBIAN
            "fr" -> FRENCH
            else -> ENGLISH
        }
    }

    /**
     * Wraps [base] (keeps it findable as the Activity for e.g. activity-result
     * APIs) while serving [Resources] resolved for the requested locale.
     */
    fun localize(base: Context, tag: String): Context {
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        val localized = base.createConfigurationContext(config)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localized.resources
            override fun getAssets(): AssetManager = localized.assets
        }
    }
}

/**
 * Survives window boundaries (dialogs/sheets re-root [LocalContext] to the
 * Activity), so their content can re-apply the language via [ReapplyAppLanguage].
 */
val LocalAppLanguageTag = staticCompositionLocalOf<String?> { null }

@Composable
fun ProvideAppLanguage(tag: String, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val localized = remember(tag) { AppLocale.localize(base, tag) }
    CompositionLocalProvider(
        LocalAppLanguageTag provides tag,
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        content = content,
    )
}

/** Wrap the content of any ModalBottomSheet/Dialog so strings stay localized. */
@Composable
fun ReapplyAppLanguage(content: @Composable () -> Unit) {
    val tag = LocalAppLanguageTag.current
    if (tag == null) content() else ProvideAppLanguage(tag, content)
}
