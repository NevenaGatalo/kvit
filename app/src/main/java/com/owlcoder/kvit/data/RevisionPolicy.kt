package com.owlcoder.kvit.data

import java.time.LocalDate

/**
 * Decides when a change to a [Subscription] is recorded in its history.
 *
 * Only fields that change what the subscription costs, or how it is grouped in
 * analytics, start a new revision: name, category, amount, currency, cycle and
 * status. Notes, reminders and the anchor date do not, so saving an untouched
 * form or editing a note adds nothing to the history.
 *
 * Pure and Android-free, so it is unit tested on the JVM.
 */
object RevisionPolicy {

    /**
     * Revision to record when [new] is saved, or null if none is needed.
     *
     * @param old the stored row before this save, or null for a new subscription.
     * @param new the row as saved; its [Subscription.id] must already be assigned.
     */
    fun revisionFor(old: Subscription?, new: Subscription, today: LocalDate): SubscriptionRevision? {
        if (old == null) return firstRevision(new, today)
        if (!costFieldsChanged(old, new)) return null
        return snapshot(new, validFrom = today, deleted = false, estimated = false)
    }

    /** Revision recording that [sub] was deleted on [today]; its cost stops from then on. */
    fun deletionOf(sub: Subscription, today: LocalDate): SubscriptionRevision =
        snapshot(sub, validFrom = today, deleted = true, estimated = false)

    /**
     * A new subscription may have been running for a while: a past anchor date is
     * a charge that already happened. Its history then starts on that date, marked
     * estimated (we don't know the price back then), the same rule as the 1 → 2
     * migration. A future or current anchor starts the history today.
     */
    private fun firstRevision(sub: Subscription, today: LocalDate): SubscriptionRevision {
        val startedEarlier = sub.anchorDate.isBefore(today)
        return snapshot(
            sub,
            validFrom = if (startedEarlier) sub.anchorDate else today,
            deleted = false,
            estimated = startedEarlier,
        )
    }

    private fun costFieldsChanged(old: Subscription, new: Subscription): Boolean =
        old.name != new.name ||
            Categories.normalize(old.category) != Categories.normalize(new.category) ||
            old.amountCents != new.amountCents ||
            !old.currency.equals(new.currency, ignoreCase = true) ||
            old.cycle != new.cycle ||
            old.status != new.status

    private fun snapshot(
        sub: Subscription,
        validFrom: LocalDate,
        deleted: Boolean,
        estimated: Boolean,
    ) = SubscriptionRevision(
        subscriptionId = sub.id,
        validFrom = validFrom,
        name = sub.name,
        category = sub.category,
        amountCents = sub.amountCents,
        currency = sub.currency,
        cycle = sub.cycle,
        status = sub.status,
        deleted = deleted,
        estimated = estimated,
    )
}
