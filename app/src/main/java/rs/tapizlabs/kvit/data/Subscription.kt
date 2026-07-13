package rs.tapizlabs.kvit.data

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import rs.tapizlabs.kvit.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class BillingCycle(val monthsPerCharge: Double, @StringRes val labelRes: Int) {
    WEEKLY(0.25, R.string.cycle_weekly),
    MONTHLY(1.0, R.string.cycle_monthly),
    QUARTERLY(3.0, R.string.cycle_quarterly),
    YEARLY(12.0, R.string.cycle_yearly);

    /** Next charge date after [from], never in the past relative to today. */
    fun advance(from: LocalDate, today: LocalDate = LocalDate.now()): LocalDate {
        var next = from
        while (next.isBefore(today)) {
            next = when (this) {
                WEEKLY -> next.plusWeeks(1)
                MONTHLY -> next.plusMonths(1)
                QUARTERLY -> next.plusMonths(3)
                YEARLY -> next.plusYears(1)
            }
        }
        return next
    }
}

enum class SubStatus { ACTIVE, PAUSED, CANCELED }

@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** iconKey resolves to a bundled provider glyph/color; falls back to initial. */
    val iconKey: String? = null,
    val amountCents: Long,
    val currency: String = "EUR",
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    /** Anchor date of a known charge; next charge is derived via [BillingCycle.advance]. */
    val anchorDate: LocalDate,
    /** Stable category key (see [Categories.KEYS]); legacy rows may hold raw labels. */
    val category: String = Categories.OTHER,
    val status: SubStatus = SubStatus.ACTIVE,
    val notes: String? = null,
    val remindDaysBefore: Int = 3,
    val notify: Boolean = true,
) {
    val amount: Double get() = amountCents / 100.0

    fun nextCharge(today: LocalDate = LocalDate.now()): LocalDate = cycle.advance(anchorDate, today)

    fun daysUntilCharge(today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, nextCharge(today))

    /** Normalized monthly cost for totals. */
    val monthlyCost: Double get() = amount / cycle.monthsPerCharge
}
