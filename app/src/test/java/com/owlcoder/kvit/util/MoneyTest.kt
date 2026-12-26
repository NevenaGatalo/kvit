package com.owlcoder.kvit.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Characterization tests for [Money.format]. */
class MoneyTest {

    @Test
    fun leadingSymbol() {
        assertEquals("€12.99", Money.format(12.99, "EUR"))
        assertEquals("$5.00", Money.format(5.0, "USD"))
    }

    @Test
    fun trailingSymbol() {
        assertEquals("12.99 din", Money.format(12.99, "RSD"))
        assertEquals("100.00 KM", Money.format(100.0, "BAM"))
    }

    @Test
    fun zero() {
        assertEquals("€0.00", Money.format(0.0, "EUR"))
    }

    @Test
    fun thousandsSeparator_isUsLocale() {
        // Locale.US is hardcoded: comma for thousands, dot for decimals, in every app language.
        assertEquals("€1,234.50", Money.format(1234.5, "EUR"))
        assertEquals("1,234,567.89 din", Money.format(1234567.89, "RSD"))
    }

    @Test
    fun jpy_hasNoDecimals() {
        assertEquals("¥1,500", Money.format(1500.4, "JPY"))
        assertEquals("¥1,501", Money.format(1500.5, "JPY"))
    }

    @Test
    fun lowercaseCode_isResolved() {
        assertEquals("¥1,500", Money.format(1500.0, "jpy"))
        assertEquals("€1.00", Money.format(1.0, "eur"))
    }

    @Test
    fun roundsHalfUp() {
        // 0.125 is exact in binary, so HALF_UP gives 0.13.
        assertEquals("€0.13", Money.format(0.125, "EUR"))
    }

    @Test
    fun roundsBinaryValueOfDouble() {
        // BigDecimal(Double) uses the exact binary value: 2.675 is really 2.67499999...,
        // so it rounds down. This pins the current behaviour.
        assertEquals("€2.67", Money.format(2.675, "EUR"))
    }

    @Test
    fun removesFloatingPointTails() {
        assertEquals("€0.30", Money.format(0.1 + 0.2, "EUR"))
    }

    @Test
    fun unknownCurrency_usesCodeAsLeadingSymbol() {
        assertEquals("XYZ5.00", Money.format(5.0, "XYZ"))
    }
}
