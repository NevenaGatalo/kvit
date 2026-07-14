package com.owlcoder.kvit.feature.dashboard

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.owlcoder.kvit.R
import com.owlcoder.kvit.data.AppPrefs
import com.owlcoder.kvit.data.ExchangeRates
import com.owlcoder.kvit.data.SubStatus
import com.owlcoder.kvit.data.Subscription
import com.owlcoder.kvit.data.SubscriptionRepository
import java.time.LocalDate

enum class DashFilter(@StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    DUE_SOON(R.string.filter_due_soon),
    ACTIVE(R.string.filter_active),
    PAUSED(R.string.filter_paused),
}

data class DashboardState(
    val subs: List<Subscription> = emptyList(),
    val filter: DashFilter = DashFilter.ALL,
    /** User's main currency; converted totals are expressed in this. */
    val mainCurrency: String = "EUR",
    /** When true, totals convert every subscription into [mainCurrency]. */
    val convertTotals: Boolean = false,
    val rates: ExchangeRates = ExchangeRates(),
) {
    private val active get() = subs.filter { it.status == SubStatus.ACTIVE }

    /**
     * Monthly cost grouped by currency (no FX conversion — offline app).
     * Sorted by amount desc so the dominant currency leads.
     */
    val monthlyByCurrency: List<Pair<String, Double>>
        get() = active.groupBy { it.currency }
            .map { (code, subs) -> code to subs.sumOf { it.monthlyCost } }
            .sortedByDescending { it.second }

    /** More than one distinct currency across active subs. */
    val isMultiCurrency: Boolean get() = monthlyByCurrency.size > 1

    /** True only when a converted single-number total can actually be shown. */
    val showingConverted: Boolean get() = convertTotals && isMultiCurrency

    /** Active subs whose currency has no known rate (skipped in the converted total). */
    val unconvertedCount: Int
        get() = if (!showingConverted) 0
        else active.count { it.currency != mainCurrency && !rates.hasRate(it.currency) }

    // --- Grouped (default) view ---
    private val groupedPrimary: String get() = monthlyByCurrency.firstOrNull()?.first ?: mainCurrency
    private val groupedMonthly: Double get() = monthlyByCurrency.firstOrNull()?.second ?: 0.0

    // --- Converted view ---
    private val convertedMonthly: Double
        get() = active.sumOf { sub ->
            rates.convert(sub.monthlyCost, sub.currency, mainCurrency) ?: 0.0
        }

    /** Currency the hero total is expressed in. */
    val displayCurrency: String get() = if (showingConverted) mainCurrency else groupedPrimary

    /** Hero monthly total (converted-sum when enabled, else the dominant group). */
    val monthlyTotal: Double get() = if (showingConverted) convertedMonthly else groupedMonthly

    val yearlyTotal: Double get() = monthlyTotal * 12

    /** Number of *additional* currencies beyond the primary (for a subtle hint). */
    val otherCurrencyCount: Int get() = (monthlyByCurrency.size - 1).coerceAtLeast(0)

    /** The "convert to X" affordance only makes sense with mixed currencies. */
    val canOfferConvert: Boolean get() = isMultiCurrency

    /** Days until the soonest active charge, or null if none. */
    val soonestDays: Long?
        get() = subs.filter { it.status == SubStatus.ACTIVE }
            .minOfOrNull { it.daysUntilCharge() }

    /** Progress of the ring: how close the soonest charge is (inverse of days away). */
    val nextChargeRing: Float
        get() {
            val soonest = soonestDays ?: return 0f
            val d = soonest.coerceIn(0, 30)
            return 1f - (d / 30f)
        }

    val visible: List<Subscription>
        get() = when (filter) {
            DashFilter.ALL -> subs
            DashFilter.DUE_SOON -> subs.filter {
                it.status == SubStatus.ACTIVE && it.daysUntilCharge() <= 7
            }
            DashFilter.ACTIVE -> subs.filter { it.status == SubStatus.ACTIVE }
            DashFilter.PAUSED -> subs.filter { it.status == SubStatus.PAUSED }
        }.sortedBy { it.daysUntilCharge() }

    fun count(filter: DashFilter): Int = when (filter) {
        DashFilter.ALL -> subs.size
        DashFilter.DUE_SOON -> subs.count { it.status == SubStatus.ACTIVE && it.daysUntilCharge() <= 7 }
        DashFilter.ACTIVE -> subs.count { it.status == SubStatus.ACTIVE }
        DashFilter.PAUSED -> subs.count { it.status == SubStatus.PAUSED }
    }
}

class DashboardViewModel(
    private val repo: SubscriptionRepository,
    private val prefs: AppPrefs,
) : ViewModel() {
    private val filterFlow = kotlinx.coroutines.flow.MutableStateFlow(DashFilter.ALL)

    val state: StateFlow<DashboardState> =
        kotlinx.coroutines.flow.combine(
            repo.observeAll(),
            filterFlow,
            prefs.currency,
            prefs.convertTotals,
            prefs.rates,
        ) { subs, filter, mainCurrency, convert, rates ->
            DashboardState(
                subs = subs,
                filter = filter,
                mainCurrency = mainCurrency,
                convertTotals = convert,
                rates = rates,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    fun setFilter(f: DashFilter) { filterFlow.value = f }

    fun setConvertTotals(value: Boolean) {
        viewModelScope.launch { prefs.setConvertTotals(value) }
    }

    /** Quick pause/resume from the dashboard, without opening the editor. */
    fun setPaused(id: Long, paused: Boolean) {
        viewModelScope.launch {
            val sub = repo.get(id) ?: return@launch
            val next = if (paused) SubStatus.PAUSED else SubStatus.ACTIVE
            if (sub.status != next) repo.save(sub.copy(status = next))
        }
    }
}
