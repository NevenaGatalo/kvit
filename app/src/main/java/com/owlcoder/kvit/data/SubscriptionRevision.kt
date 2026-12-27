package com.owlcoder.kvit.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One entry in the append-only history of a subscription's cost-relevant fields.
 *
 * [Subscription] only holds the current state: an edit overwrites the row and a
 * delete removes it. A revision is a snapshot that says "from [validFrom] on,
 * the subscription looked like this", so past monthly spend can be rebuilt.
 * Rows are only ever inserted, never updated.
 *
 * There is deliberately no foreign key to `subscriptions`: the history of a
 * deleted subscription must survive the delete, which is why the name and
 * category are copied into every revision.
 */
@Entity(
    tableName = "subscription_revisions",
    indices = [Index(value = ["subscriptionId", "validFrom"])],
)
data class SubscriptionRevision(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** [Subscription.id] this revision belongs to; may point to a deleted row. */
    val subscriptionId: Long,
    /** First day this state applies. For equal dates the higher [id] is the later one. */
    val validFrom: LocalDate,
    val name: String,
    val category: String,
    val amountCents: Long,
    val currency: String,
    val cycle: BillingCycle,
    val status: SubStatus,
    /** True when the subscription was deleted on [validFrom]; it costs nothing from then on. */
    val deleted: Boolean = false,
    /**
     * True when the start date is a guess rather than a recorded change, e.g. the
     * revisions created for existing subscriptions by the 1 → 2 migration.
     */
    val estimated: Boolean = false,
)
