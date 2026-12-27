package com.owlcoder.kvit.feature.analytics

import com.owlcoder.kvit.data.BillingCycle
import com.owlcoder.kvit.data.ExchangeRates
import com.owlcoder.kvit.data.Subscription
import com.owlcoder.kvit.data.SubscriptionRevision

/**
 * The one place that turns a price into "monthly cost in the main currency".
 *
 * - Normalization uses [BillingCycle.monthsPerCharge], exactly like
 *   [Subscription.monthlyCost], so analytics numbers match the dashboard.
 * - Conversion uses [ExchangeRates.convert]. Unlike the dashboard, which counts
 *   an unknown rate as 0, a missing rate gives null here: the caller must leave
 *   the subscription out and report it, so a total is never silently too low.
 */
object SpendCalculator {

    const val MONTHS_PER_YEAR = 12

    /** Monthly cost of [amountCents] charged once per [cycle], in the original currency. */
    fun monthly(amountCents: Long, cycle: BillingCycle): Double =
        amountCents / 100.0 / cycle.monthsPerCharge

    /** Monthly cost of [sub] in [mainCurrency], or null if it can't be converted. */
    fun monthlyIn(sub: Subscription, mainCurrency: String, rates: ExchangeRates): Double? =
        rates.convert(sub.monthlyCost, sub.currency, mainCurrency)

    /** Monthly cost described by [revision] in [mainCurrency], or null if it can't be converted. */
    fun monthlyIn(revision: SubscriptionRevision, mainCurrency: String, rates: ExchangeRates): Double? =
        rates.convert(monthly(revision.amountCents, revision.cycle), revision.currency, mainCurrency)

    /** Yearly equivalent of [sub] in [mainCurrency] (monthly × 12, as on the dashboard). */
    fun yearlyIn(sub: Subscription, mainCurrency: String, rates: ExchangeRates): Double? =
        monthlyIn(sub, mainCurrency, rates)?.times(MONTHS_PER_YEAR)

    /** How many of [subs] have no known rate to [mainCurrency]. */
    fun unconvertedCount(subs: List<Subscription>, mainCurrency: String, rates: ExchangeRates): Int =
        subs.count { monthlyIn(it, mainCurrency, rates) == null }

    /** Sum of the monthly costs of [subs] that can be converted, plus how many could not. */
    fun totalMonthlyIn(subs: List<Subscription>, mainCurrency: String, rates: ExchangeRates): ConvertedTotal {
        var total = 0.0
        var skipped = 0
        subs.forEach { sub ->
            val monthly = monthlyIn(sub, mainCurrency, rates)
            if (monthly == null) skipped++ else total += monthly
        }
        return ConvertedTotal(monthly = total, unconvertedCount = skipped)
    }
}
