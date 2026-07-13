package rs.tapizlabs.kvit.util

import rs.tapizlabs.kvit.data.Currencies
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Compact money formatting for the dashboard totals and list rows. */
object Money {
    fun format(amount: Double, currency: String): String {
        val c = Currencies.of(currency)
        // JPY-style zero-decimal currencies read better without cents.
        val decimals = if (currency.uppercase() == "JPY") 0 else 2
        // Always round to the target scale (HALF_UP) so totals never show
        // long floating-point tails after currency conversion.
        val rounded = BigDecimal(amount).setScale(decimals, RoundingMode.HALF_UP)
        val n = String.format(Locale.US, "%,.${decimals}f", rounded)
        return if (c.symbolLeads) "${c.symbol}$n" else "$n ${c.symbol}"
    }
}
