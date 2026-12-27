package com.owlcoder.kvit.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for how [EditorForm] turns the typed amount into cents. */
class EditorFormTest {

    private fun cents(text: String): Long? = EditorForm(amountText = text).amountCents

    // --- exact amounts ---

    @Test
    fun amountCents_isNotTruncatedByFloatingPointError() {
        // 19.99 * 100 is 1998.9999999999998 as a Double; truncating it lost a cent.
        assertEquals(1999L, cents("19.99"))
        assertEquals(435L, cents("4.35"))
        assertEquals(10L, cents("0.1"))
    }

    @Test
    fun amountCents_wholeNumbers() {
        assertEquals(1200L, cents("12"))
        assertEquals(350000L, cents("3500"))
    }

    @Test
    fun amountCents_acceptsCommaAsDecimalSeparator() {
        assertEquals(1999L, cents("19,99"))
    }

    @Test
    fun amountCents_roundsExtraDecimalsHalfUp() {
        assertEquals(1000L, cents("9.999"))
        assertEquals(101L, cents("1.005"))
        assertEquals(100L, cents("1.004"))
    }

    @Test
    fun amountCents_survivesLoadAndSaveUnchanged() {
        // EditorViewModel.load fills the field with (cents / 100.0).toString(), so
        // saving an untouched form must give back exactly the same number of cents.
        for (original in 1L..100_000L) {
            assertEquals(original, cents((original / 100.0).toString()))
        }
        // Large amounts are printed in scientific notation ("1.0E7").
        assertEquals(1_000_000_000L, cents((1_000_000_000L / 100.0).toString()))
    }

    // --- invalid input ---

    @Test
    fun amountCents_emptyOrNotANumber_isNull() {
        assertNull(cents(""))
        assertNull(cents("   "))
        assertNull(cents("abc"))
        assertNull(cents("1.234,56"))
        assertNull(cents("NaN"))
    }

    @Test
    fun amountCents_tooLargeForLong_isNull() {
        assertNull(cents("1e30"))
        assertNull(cents("1e999"))
    }

    // --- isValid ---

    @Test
    fun isValid_requiresNameAndPositiveAmount() {
        assertTrue(EditorForm(name = "Netflix", amountText = "0.01").isValid)
        assertFalse(EditorForm(name = " ", amountText = "19.99").isValid)
        assertFalse(EditorForm(name = "Netflix", amountText = "").isValid)
        assertFalse(EditorForm(name = "Netflix", amountText = "0").isValid)
        assertFalse(EditorForm(name = "Netflix", amountText = "-5").isValid)
    }
}
