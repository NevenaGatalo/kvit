package com.owlcoder.kvit.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "kvit_prefs")

/** Onboarding + locale/currency choices. Fully local, no account. */
class AppPrefs(private val context: Context) {
    private object Keys {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LANGUAGE = stringPreferencesKey("language") // BCP47 tag; null => system
        val CURRENCY = stringPreferencesKey("currency")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val CONVERT_TOTALS = booleanPreferencesKey("convert_totals")
        val RATES_JSON = stringPreferencesKey("rates_json")
    }

    val onboarded: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.ONBOARDED] ?: false }

    /** Explicit app language ("sr-Latn"/"en"/"fr") or null to follow the system. */
    val language: Flow<String?> =
        context.dataStore.data.map { it[Keys.LANGUAGE] }

    val currency: Flow<String> =
        context.dataStore.data.map { it[Keys.CURRENCY] ?: "EUR" }

    val notificationsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFICATIONS] ?: true }

    /** When on, dashboard/stats totals convert every subscription into the main [currency]. */
    val convertTotals: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.CONVERT_TOTALS] ?: false }

    val rates: Flow<ExchangeRates> =
        context.dataStore.data.map { decodeRates(it[Keys.RATES_JSON]) }

    suspend fun setOnboarded(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = value }
    }

    suspend fun setLanguage(tag: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = tag }
    }

    suspend fun setCurrency(code: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = code }
    }

    suspend fun setNotificationsEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = value }
    }

    suspend fun setConvertTotals(value: Boolean) {
        context.dataStore.edit { it[Keys.CONVERT_TOTALS] = value }
    }

    suspend fun setRates(rates: ExchangeRates) {
        context.dataStore.edit { it[Keys.RATES_JSON] = encodeRates(rates) }
    }

    private fun encodeRates(r: ExchangeRates): String = JSONObject().apply {
        put("base", r.base)
        put("fetchedAt", r.fetchedAt)
        put("auto", JSONObject(r.auto.mapValues { it.value }))
        put("manual", JSONObject(r.manual.mapValues { it.value }))
    }.toString()

    private fun decodeRates(json: String?): ExchangeRates {
        if (json.isNullOrBlank()) return ExchangeRates()
        return runCatching {
            val o = JSONObject(json)
            ExchangeRates(
                base = o.optString("base", "EUR"),
                fetchedAt = o.optLong("fetchedAt", 0L),
                auto = o.optJSONObject("auto").toDoubleMap(),
                manual = o.optJSONObject("manual").toDoubleMap(),
            )
        }.getOrDefault(ExchangeRates())
    }

    private fun JSONObject?.toDoubleMap(): Map<String, Double> {
        if (this == null) return emptyMap()
        val out = LinkedHashMap<String, Double>()
        keys().forEach { k -> out[k] = optDouble(k, 0.0) }
        return out
    }
}
