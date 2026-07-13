package rs.tapizlabs.kvit.data

import java.time.LocalDate

/**
 * One-time demo seed so a fresh install shows a realistic, multi-currency
 * dashboard (totals, upcoming charges, category mix, conversion). Only seeds
 * when the DB is empty; safe to call on every launch.
 */
object DemoData {
    suspend fun seedIfEmpty(repo: SubscriptionRepository) {
        if (repo.count() > 0) return
        val today = LocalDate.now()
        demoSubscriptions(today).forEach { repo.save(it) }
    }

    private fun demoSubscriptions(today: LocalDate): List<Subscription> = listOf(
        Subscription(
            name = "Netflix",
            amountCents = 1199,
            currency = "EUR",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(2),
            category = "entertainment",
        ),
        Subscription(
            name = "Spotify",
            amountCents = 599,
            currency = "EUR",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(9),
            category = "music",
        ),
        Subscription(
            name = "YouTube Premium",
            amountCents = 1299,
            currency = "USD",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(14),
            category = "entertainment",
        ),
        Subscription(
            name = "GitHub Copilot",
            amountCents = 1000,
            currency = "USD",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(21),
            category = "software",
        ),
        Subscription(
            name = "Adobe Creative Cloud",
            amountCents = 5999,
            currency = "EUR",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(5),
            category = "software",
        ),
        Subscription(
            name = "iCloud+",
            amountCents = 299,
            currency = "EUR",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(1),
            category = "software",
        ),
        Subscription(
            name = "Teretana",
            amountCents = 350000,
            currency = "RSD",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(4),
            category = "health",
        ),
        Subscription(
            name = "Amazon Prime",
            amountCents = 8999,
            currency = "EUR",
            cycle = BillingCycle.YEARLY,
            anchorDate = today.plusDays(40),
            category = "entertainment",
        ),
        Subscription(
            name = "Disney+",
            amountCents = 899,
            currency = "GBP",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(11),
            category = "entertainment",
            status = SubStatus.PAUSED,
        ),
        Subscription(
            name = "Notion",
            amountCents = 800,
            currency = "USD",
            cycle = BillingCycle.MONTHLY,
            anchorDate = today.plusDays(18),
            category = "work",
        ),
        Subscription(
            name = "Domen (.dev)",
            amountCents = 1200,
            currency = "USD",
            cycle = BillingCycle.YEARLY,
            anchorDate = today.plusDays(60),
            category = "software",
            notify = false,
        ),
    )
}
