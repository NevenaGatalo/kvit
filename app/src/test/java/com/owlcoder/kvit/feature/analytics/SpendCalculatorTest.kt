package com.owlcoder.kvit.feature.analytics

import com.owlcoder.kvit.data.BillingCycle
import com.owlcoder.kvit.data.ExchangeRates
import com.owlcoder.kvit.data.SubStatus
import com.owlcoder.kvit.data.Subscription
import com.owlcoder.kvit.data.SubscriptionRevision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SpendCalculatorTest {

    private val delta = 1e-9

    /** base EUR: 1 USD = 0.92 EUR, 1 RSD = 0.0085 EUR, 1 JPY = 0.0062 EUR. */
    private val rates = ExchangeRates(
        base = "EUR",
        auto = mapOf("USD" to 0.92, "RSD" to 0.0085, "JPY" to 0.0062),
    )

    private fun sub(
        amountCents: Long,
        cycle: BillingCycle = BillingCycle.MONTHLY,
        currency: String = "EUR",
    ) = Subscription(
        name = "S",
        amountCents = amountCents,
        currency = currency,
        cycle = cycle,
        anchorDate = LocalDate.of(2026, 1, 1),
    )

    // --- normalization (same examples as the plan) ---

    @Test
    fun monthly_allCycles() {
        assertEquals(15.99, SpendCalculator.monthly(1599, BillingCycle.MONTHLY), delta)
        assertEquals(19.99, SpendCalculator.monthly(23988, BillingCycle.YEARLY), delta)
        assertEquals(15.0, SpendCalculator.monthly(4500, BillingCycle.QUARTERLY), delta)
        assertEquals(8.0, SpendCalculator.monthly(200, BillingCycle.WEEKLY), delta)
    }

    @Test
    fun monthlyIn_matchesSubscriptionMonthlyCostInSameCurrency() {
        // Must stay identical to the dashboard's number.
        BillingCycle.entries.forEach { cycle ->
            val s = sub(amountCents = 4799, cycle = cycle)
            assertEquals(s.monthlyCost, SpendCalculator.monthlyIn(s, "EUR", rates)!!, delta)
        }
    }

    @Test
    fun monthlyIn_sameCurrency_needsNoRate() {
        val s = sub(amountCents = 1000, currency = "GBP")
        assertEquals(10.0, SpendCalculator.monthlyIn(s, "GBP", ExchangeRates())!!, delta)
    }

    // --- conversion ---

    @Test
    fun monthlyIn_convertsToMainCurrency() {
        assertEquals(9.2, SpendCalculator.monthlyIn(sub(1000, currency = "USD"), "EUR", rates)!!, delta)
        assertEquals(10.0, SpendCalculator.monthlyIn(sub(920, currency = "EUR"), "USD", rates)!!, delta)
    }

    @Test
    fun monthlyIn_normalizesBeforeConverting() {
        // 120 USD yearly = 10 USD/month = 9.20 EUR/month
        val s = sub(12000, cycle = BillingCycle.YEARLY, currency = "USD")
        assertEquals(9.2, SpendCalculator.monthlyIn(s, "EUR", rates)!!, delta)
    }

    @Test
    fun monthlyIn_crossRate() {
        // 3500 RSD = 29.75 EUR = 29.75 / 0.92 USD
        val s = sub(350000, currency = "RSD")
        assertEquals(3500 * 0.0085 / 0.92, SpendCalculator.monthlyIn(s, "USD", rates)!!, 1e-6)
    }

    @Test
    fun monthlyIn_jpy() {
        // Amounts are stored in hundredths for every currency, JPY included.
        val s = sub(150000, currency = "JPY")
        assertEquals(1500 * 0.0062, SpendCalculator.monthlyIn(s, "EUR", rates)!!, 1e-9)
    }

    @Test
    fun monthlyIn_unknownRate_isNullNotZero() {
        assertNull(SpendCalculator.monthlyIn(sub(1000, currency = "GBP"), "EUR", rates))
        assertNull(SpendCalculator.monthlyIn(sub(1000, currency = "EUR"), "GBP", rates))
        assertNull(SpendCalculator.yearlyIn(sub(1000, currency = "GBP"), "EUR", rates))
    }

    // --- yearly ---

    @Test
    fun yearlyIn_isMonthlyTimesTwelve() {
        assertEquals(143.88, SpendCalculator.yearlyIn(sub(1199), "EUR", rates)!!, 1e-9)
        assertEquals(239.88, SpendCalculator.yearlyIn(sub(23988, BillingCycle.YEARLY), "EUR", rates)!!, 1e-9)
    }

    // --- revisions ---

    @Test
    fun monthlyIn_revision_usesItsOwnPriceCycleAndCurrency() {
        val rev = SubscriptionRevision(
            subscriptionId = 1,
            validFrom = LocalDate.of(2026, 1, 1),
            name = "Adobe",
            category = "software",
            amountCents = 12000,
            currency = "USD",
            cycle = BillingCycle.YEARLY,
            status = SubStatus.ACTIVE,
        )
        assertEquals(9.2, SpendCalculator.monthlyIn(rev, "EUR", rates)!!, delta)
        assertNull(SpendCalculator.monthlyIn(rev.copy(currency = "GBP"), "EUR", rates))
    }

    // --- totals ---

    @Test
    fun totalMonthlyIn_sumsConvertibleAndCountsTheRest() {
        val subs = listOf(
            sub(1199), // 11.99
            sub(1000, currency = "USD"), // 9.20
            sub(899, currency = "GBP"), // no rate
            sub(500, currency = "CHF"), // no rate
        )
        val total = SpendCalculator.totalMonthlyIn(subs, "EUR", rates)
        assertEquals(21.19, total.monthly, 1e-9)
        assertEquals(2, total.unconvertedCount)
        assertEquals(2, SpendCalculator.unconvertedCount(subs, "EUR", rates))
    }

    @Test
    fun totalMonthlyIn_emptyList() {
        val total = SpendCalculator.totalMonthlyIn(emptyList(), "EUR", rates)
        assertEquals(0.0, total.monthly, delta)
        assertEquals(0, total.unconvertedCount)
    }

    @Test
    fun totalMonthlyIn_noRatesAtAll_onlyMainCurrencyCounts() {
        val subs = listOf(sub(1000), sub(1000, currency = "USD"))
        val total = SpendCalculator.totalMonthlyIn(subs, "EUR", ExchangeRates())
        assertEquals(10.0, total.monthly, delta)
        assertEquals(1, total.unconvertedCount)
    }
}
