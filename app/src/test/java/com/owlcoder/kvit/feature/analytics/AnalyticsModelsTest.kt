package com.owlcoder.kvit.feature.analytics

import com.owlcoder.kvit.data.SubStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsModelsTest {

    @Test
    fun periods_coverOneThreeSixTwelveMonths() {
        assertEquals(listOf(1, 3, 6, 12), AnalyticsPeriod.entries.map { it.months })
    }

    @Test
    fun defaultFilter_showsActiveSpendOfAllCategoriesAndCycles() {
        val f = AnalyticsFilter()
        assertEquals(AnalyticsPeriod.SIX_MONTHS, f.period)
        assertEquals(StatusFilter.ACTIVE, f.status)
        assertTrue(f.categories.isEmpty())
        assertTrue(f.cycles.isEmpty())
        assertEquals(5, f.topN)
    }

    @Test
    fun topN_acceptsOnlyOfferedValues() {
        AnalyticsFilter.TOP_N_OPTIONS.forEach { AnalyticsFilter(topN = it) }
        listOf(0, 4, 11, -1).forEach { n ->
            val failed = runCatching { AnalyticsFilter(topN = n) }.isFailure
            assertTrue("topN=$n should be rejected", failed)
        }
    }

    @Test
    fun statusFilter_matches() {
        assertTrue(StatusFilter.ACTIVE.matches(SubStatus.ACTIVE))
        assertFalse(StatusFilter.ACTIVE.matches(SubStatus.PAUSED))
        assertFalse(StatusFilter.ACTIVE.matches(SubStatus.CANCELED))

        assertTrue(StatusFilter.PAUSED.matches(SubStatus.PAUSED))
        assertFalse(StatusFilter.PAUSED.matches(SubStatus.ACTIVE))

        SubStatus.entries.forEach { assertTrue(StatusFilter.ALL.matches(it)) }
    }
}
