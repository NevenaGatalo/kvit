package com.owlcoder.kvit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Characterization tests for [ExchangeRates] (rates = base units per 1 unit of X). */
class ExchangeRatesTest {

    private val delta = 1e-9

    private val rates = ExchangeRates(
        base = "EUR",
        auto = mapOf("USD" to 0.92, "RSD" to 0.0085),
    )

    // --- rateOf / hasRate ---

    @Test
    fun rateOf_base_isOne_caseInsensitive() {
        assertEquals(1.0, rates.rateOf("EUR")!!, delta)
        assertEquals(1.0, rates.rateOf("eur")!!, delta)
    }

    @Test
    fun rateOf_auto() {
        assertEquals(0.92, rates.rateOf("USD")!!, delta)
        assertEquals(0.92, rates.rateOf("usd")!!, delta)
    }

    @Test
    fun rateOf_manualOverridesAuto() {
        val r = rates.withManual("USD", 0.95)
        assertEquals(0.95, r.rateOf("USD")!!, delta)
    }

    @Test
    fun rateOf_unknown_isNull() {
        assertNull(rates.rateOf("GBP"))
        assertFalse(rates.hasRate("GBP"))
        assertTrue(rates.hasRate("USD"))
    }

    // --- convert ---

    @Test
    fun convert_sameCurrency_returnsAmountEvenIfUnknown() {
        assertEquals(10.0, rates.convert(10.0, "XYZ", "xyz")!!, delta)
    }

    @Test
    fun convert_toBase() {
        assertEquals(9.2, rates.convert(10.0, "USD", "EUR")!!, delta)
    }

    @Test
    fun convert_fromBase() {
        assertEquals(10.0, rates.convert(9.2, "EUR", "USD")!!, delta)
    }

    @Test
    fun convert_crossRateGoesThroughBase() {
        // 10 USD = 9.2 EUR = 9.2 / 0.0085 RSD
        assertEquals(10 * 0.92 / 0.0085, rates.convert(10.0, "USD", "RSD")!!, 1e-6)
    }

    @Test
    fun convert_unknownLeg_isNull() {
        assertNull(rates.convert(10.0, "GBP", "EUR"))
        assertNull(rates.convert(10.0, "EUR", "GBP"))
    }

    @Test
    fun convert_zeroTargetRate_isNull() {
        val r = ExchangeRates(base = "EUR", auto = mapOf("ABC" to 0.0))
        assertNull(r.convert(10.0, "EUR", "ABC"))
    }

    @Test
    fun convert_emptyRates_onlySameCurrencyWorks() {
        val empty = ExchangeRates()
        assertNull(empty.convert(5.0, "USD", "EUR"))
        assertEquals(5.0, empty.convert(5.0, "EUR", "EUR")!!, delta)
    }

    // --- withManual ---

    @Test
    fun withManual_storesUppercaseKey() {
        val r = rates.withManual("gbp", 1.17)
        assertEquals(1.17, r.manual["GBP"]!!, delta)
        assertEquals(1.17, r.rateOf("GBP")!!, delta)
    }

    @Test
    fun withManual_nullOrNonPositive_removesOverride() {
        val withGbp = rates.withManual("GBP", 1.17)
        assertNull(withGbp.withManual("GBP", null).rateOf("GBP"))
        assertNull(withGbp.withManual("GBP", 0.0).rateOf("GBP"))
        assertNull(withGbp.withManual("GBP", -1.0).rateOf("GBP"))
    }

    @Test
    fun withManual_doesNotMutateOriginal() {
        rates.withManual("GBP", 1.17)
        assertNull(rates.rateOf("GBP"))
    }
}
