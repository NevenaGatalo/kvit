package com.owlcoder.kvit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Characterization tests: they pin down how [Subscription] and [BillingCycle]
 * behave today, so later refactors (analytics, history) cannot change it silently.
 */
class SubscriptionTest {

    private val delta = 1e-9

    private fun sub(
        amountCents: Long = 1000,
        cycle: BillingCycle = BillingCycle.MONTHLY,
        anchorDate: LocalDate = LocalDate.of(2026, 1, 15),
    ) = Subscription(name = "Test", amountCents = amountCents, cycle = cycle, anchorDate = anchorDate)

    // --- amount / monthlyCost ---

    @Test
    fun amount_convertsCentsToUnits() {
        assertEquals(19.99, sub(amountCents = 1999).amount, delta)
        assertEquals(0.0, sub(amountCents = 0).amount, delta)
    }

    @Test
    fun monthlyCost_weekly_isAmountTimesFour() {
        // WEEKLY.monthsPerCharge = 0.25, i.e. exactly 4 weeks per month (not 52/12).
        assertEquals(8.0, sub(amountCents = 200, cycle = BillingCycle.WEEKLY).monthlyCost, delta)
    }

    @Test
    fun monthlyCost_monthly_isAmount() {
        assertEquals(15.99, sub(amountCents = 1599, cycle = BillingCycle.MONTHLY).monthlyCost, delta)
    }

    @Test
    fun monthlyCost_quarterly_isAmountDividedByThree() {
        assertEquals(15.0, sub(amountCents = 4500, cycle = BillingCycle.QUARTERLY).monthlyCost, delta)
    }

    @Test
    fun monthlyCost_yearly_isAmountDividedByTwelve() {
        assertEquals(10.0, sub(amountCents = 12000, cycle = BillingCycle.YEARLY).monthlyCost, delta)
        assertEquals(19.99, sub(amountCents = 23988, cycle = BillingCycle.YEARLY).monthlyCost, delta)
    }

    @Test
    fun monthsPerCharge_values() {
        assertEquals(0.25, BillingCycle.WEEKLY.monthsPerCharge, delta)
        assertEquals(1.0, BillingCycle.MONTHLY.monthsPerCharge, delta)
        assertEquals(3.0, BillingCycle.QUARTERLY.monthsPerCharge, delta)
        assertEquals(12.0, BillingCycle.YEARLY.monthsPerCharge, delta)
    }

    // --- BillingCycle.advance ---

    @Test
    fun advance_futureAnchor_isUnchanged() {
        val anchor = LocalDate.of(2026, 5, 1)
        assertEquals(anchor, BillingCycle.MONTHLY.advance(anchor, today = LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun advance_anchorToday_returnsToday() {
        val today = LocalDate.of(2026, 3, 10)
        assertEquals(today, BillingCycle.MONTHLY.advance(today, today))
    }

    @Test
    fun advance_monthly_rollsForwardToFirstDateNotBeforeToday() {
        val next = BillingCycle.MONTHLY.advance(LocalDate.of(2026, 1, 15), LocalDate.of(2026, 3, 10))
        assertEquals(LocalDate.of(2026, 3, 15), next)
    }

    @Test
    fun advance_weekly() {
        // 12-01 -> 12-08 -> 12-15 -> 12-22 (first date not before 12-16)
        val next = BillingCycle.WEEKLY.advance(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 16))
        assertEquals(LocalDate.of(2026, 12, 22), next)
    }

    @Test
    fun advance_quarterly_chainedMonthsDriftAfterShortMonth() {
        // Current behaviour: each step is plusMonths on the previous result, so the
        // day clamps at a short month and stays there: 01-31 -> 04-30 -> 07-30.
        val next = BillingCycle.QUARTERLY.advance(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 6, 1))
        assertEquals(LocalDate.of(2026, 7, 30), next)
    }

    @Test
    fun advance_monthly_endOfMonthDrift() {
        // 01-31 -> 02-28 -> 03-28 (day does not return to 31).
        val next = BillingCycle.MONTHLY.advance(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 3, 1))
        assertEquals(LocalDate.of(2026, 3, 28), next)
    }

    @Test
    fun advance_yearly_fromLeapDay() {
        // 2024-02-29 -> 2025-02-28 -> 2026-02-28
        val next = BillingCycle.YEARLY.advance(LocalDate.of(2024, 2, 29), LocalDate.of(2026, 1, 1))
        assertEquals(LocalDate.of(2026, 2, 28), next)
    }

    @Test
    fun advance_neverReturnsDateBeforeToday() {
        val today = LocalDate.of(2026, 12, 16)
        BillingCycle.entries.forEach { cycle ->
            val next = cycle.advance(LocalDate.of(2020, 6, 3), today)
            assertTrue("$cycle returned $next", !next.isBefore(today))
        }
    }

    // --- nextCharge / daysUntilCharge ---

    @Test
    fun nextCharge_usesCycleAdvance() {
        val s = sub(cycle = BillingCycle.MONTHLY, anchorDate = LocalDate.of(2026, 1, 15))
        assertEquals(LocalDate.of(2026, 3, 15), s.nextCharge(LocalDate.of(2026, 3, 10)))
    }

    @Test
    fun daysUntilCharge_countsDaysToNextCharge() {
        val s = sub(cycle = BillingCycle.MONTHLY, anchorDate = LocalDate.of(2026, 1, 15))
        assertEquals(5L, s.daysUntilCharge(LocalDate.of(2026, 3, 10)))
    }

    @Test
    fun daysUntilCharge_chargeToday_isZero() {
        val s = sub(anchorDate = LocalDate.of(2026, 3, 10))
        assertEquals(0L, s.daysUntilCharge(LocalDate.of(2026, 3, 10)))
    }

    // --- defaults ---

    @Test
    fun defaults() {
        val s = Subscription(name = "X", amountCents = 100, anchorDate = LocalDate.of(2026, 1, 1))
        assertEquals(0L, s.id)
        assertEquals("EUR", s.currency)
        assertEquals(BillingCycle.MONTHLY, s.cycle)
        assertEquals(Categories.OTHER, s.category)
        assertEquals(SubStatus.ACTIVE, s.status)
        assertEquals(3, s.remindDaysBefore)
        assertTrue(s.notify)
    }
}
