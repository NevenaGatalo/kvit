package rs.tapizlabs.kvit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import rs.tapizlabs.kvit.data.BillingCycle
import rs.tapizlabs.kvit.data.Categories
import rs.tapizlabs.kvit.data.SubStatus
import rs.tapizlabs.kvit.data.Subscription
import rs.tapizlabs.kvit.data.SubscriptionRepository
import java.time.LocalDate

data class CategorySpend(
    val key: String,
    val monthly: Double,
    /** Share of the total monthly spend, 0..1. */
    val share: Float,
)

data class UpcomingCharge(
    val sub: Subscription,
    val date: LocalDate,
    val days: Long,
)

data class StatsState(val subs: List<Subscription> = emptyList()) {
    private val active: List<Subscription> get() = subs.filter { it.status == SubStatus.ACTIVE }

    val activeCount: Int get() = active.size
    val monthlyTotal: Double get() = active.sumOf { it.monthlyCost }
    val yearlyTotal: Double get() = monthlyTotal * 12
    val avgPerSub: Double get() = if (active.isEmpty()) 0.0 else monthlyTotal / active.size
    val currency: String get() = subs.firstOrNull()?.currency ?: "EUR"

    val byCategory: List<CategorySpend>
        get() {
            val total = monthlyTotal
            if (total <= 0) return emptyList()
            return active
                .groupBy { Categories.normalize(it.category) }
                .map { (key, list) ->
                    val monthly = list.sumOf { it.monthlyCost }
                    CategorySpend(key, monthly, (monthly / total).toFloat())
                }
                .sortedByDescending { it.monthly }
        }

    val topSubs: List<Subscription>
        get() = active.sortedByDescending { it.monthlyCost }.take(3)

    val cycleCounts: List<Pair<BillingCycle, Int>>
        get() = BillingCycle.entries.map { c -> c to active.count { it.cycle == c } }

    val upcoming: List<UpcomingCharge>
        get() {
            val today = LocalDate.now()
            return active
                .map { UpcomingCharge(it, it.nextCharge(today), it.daysUntilCharge(today)) }
                .filter { it.days <= 30 }
                .sortedBy { it.days }
        }

    val next30Total: Double get() = upcoming.sumOf { it.sub.amount }
}

class StatsViewModel(repo: SubscriptionRepository) : ViewModel() {
    val state: StateFlow<StatsState> =
        repo.observeAll()
            .map { StatsState(subs = it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsState())
}
