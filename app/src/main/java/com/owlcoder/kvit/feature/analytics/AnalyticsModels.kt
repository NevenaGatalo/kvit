package com.owlcoder.kvit.feature.analytics

import com.owlcoder.kvit.data.BillingCycle
import com.owlcoder.kvit.data.SubStatus
import java.time.YearMonth

/*
 * Plain value types shared by the analytics calculations and, later, the screen.
 * No Android dependencies, so everything here is unit tested on the JVM.
 * All amounts are monthly-normalized and already converted to the main currency.
 */

/** How many months, ending with the current one, the analytics look at. */
enum class AnalyticsPeriod(val months: Int) {
    ONE_MONTH(1),
    THREE_MONTHS(3),
    SIX_MONTHS(6),
    TWELVE_MONTHS(12),
}

/** Which subscription statuses count towards the spend. */
enum class StatusFilter {
    /** Only what is actually being paid. Default, and the same rule as the dashboard. */
    ACTIVE,

    /** Only paused subscriptions: what they would cost if resumed. */
    PAUSED,

    /** Every status. */
    ALL,
}

/**
 * The user's filter choices. One filter feeds every section of the screen, so
 * totals, categories, trend, ranking and insights always describe the same set.
 *
 * Empty [categories] or [cycles] means "no restriction".
 */
data class AnalyticsFilter(
    val period: AnalyticsPeriod = AnalyticsPeriod.SIX_MONTHS,
    /** Normalized category keys (see Categories.KEYS). */
    val categories: Set<String> = emptySet(),
    val status: StatusFilter = StatusFilter.ACTIVE,
    val cycles: Set<BillingCycle> = emptySet(),
    val topN: Int = DEFAULT_TOP_N,
) {
    init {
        require(topN in TOP_N_OPTIONS) { "topN must be one of $TOP_N_OPTIONS, was $topN" }
    }

    companion object {
        val TOP_N_OPTIONS = listOf(3, 5, 10)
        const val DEFAULT_TOP_N = 5
    }
}

/** Total monthly spend in one calendar month of the trend. */
data class MonthPoint(
    val month: YearMonth,
    val total: Double,
    /** True if any part of [total] comes from an estimated revision. */
    val estimated: Boolean,
)

/** One category's part of the spend. [share] is 0..1 of the filtered total. */
data class CategoryShare(
    val key: String,
    val amount: Double,
    val share: Double,
)

/** One row of the "most expensive" ranking. */
data class RankedSub(
    val subscriptionId: Long,
    val name: String,
    val iconKey: String?,
    val monthly: Double,
    val yearly: Double,
    /** 0..1 of the filtered total. */
    val share: Double,
)

/** Spend of the selected period against the period of the same length before it. */
data class PeriodComparison(
    val current: Double,
    val previous: Double,
    val deltaAbs: Double,
    /** Percentage change, or null when [previous] is zero (no meaningful percentage). */
    val deltaPct: Double?,
)

/** Monthly total plus how many subscriptions had to be left out of it. */
data class ConvertedTotal(
    val monthly: Double,
    /** Subscriptions skipped because no exchange rate to the main currency is known. */
    val unconvertedCount: Int,
)

/** Helper so the status rule is written once. */
fun StatusFilter.matches(status: SubStatus): Boolean = when (this) {
    StatusFilter.ACTIVE -> status == SubStatus.ACTIVE
    StatusFilter.PAUSED -> status == SubStatus.PAUSED
    StatusFilter.ALL -> true
}
