package com.owlcoder.kvit.data

/**
 * Exchange rates expressed as "how many [base] units per 1 unit of currency X".
 * i.e. rate[X] = value of 1 X in [base]. base itself is always 1.0.
 *
 * Example (base = EUR): rate["USD"] = 0.92 means 1 USD = 0.92 EUR.
 *
 * [auto] holds fetched values; [manual] holds user overrides that win over auto.
 * Everything is plain data so it serializes trivially to DataStore.
 */
data class ExchangeRates(
    val base: String = "EUR",
    val auto: Map<String, Double> = emptyMap(),
    val manual: Map<String, Double> = emptyMap(),
    /** epoch millis of the last successful auto fetch, or 0 if never. */
    val fetchedAt: Long = 0L,
) {
    /** Effective rate for [code] in [base] units: manual override wins, else auto, else null. */
    fun rateOf(code: String): Double? {
        val c = code.uppercase()
        if (c == base.uppercase()) return 1.0
        return manual[c] ?: auto[c]
    }

    fun hasRate(code: String): Boolean = rateOf(code) != null

    /**
     * Convert [amount] from [from] to [to]. Returns null if either leg is unknown.
     * Cross-rate goes through [base]: amount_in_base = amount * rate(from);
     * result = amount_in_base / rate(to).
     */
    fun convert(amount: Double, from: String, to: String): Double? {
        if (from.equals(to, ignoreCase = true)) return amount
        val rFrom = rateOf(from) ?: return null
        val rTo = rateOf(to) ?: return null
        if (rTo == 0.0) return null
        return amount * rFrom / rTo
    }

    fun withManual(code: String, rate: Double?): ExchangeRates {
        val c = code.uppercase()
        val next = manual.toMutableMap()
        if (rate == null || rate <= 0.0) next.remove(c) else next[c] = rate
        return copy(manual = next)
    }
}
