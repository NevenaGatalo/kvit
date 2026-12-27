package com.owlcoder.kvit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RevisionPolicyTest {

    private val today = LocalDate.of(2026, 6, 15)

    private val netflix = Subscription(
        id = 7,
        name = "Netflix",
        amountCents = 1199,
        currency = "EUR",
        cycle = BillingCycle.MONTHLY,
        anchorDate = LocalDate.of(2026, 6, 20),
        category = "entertainment",
        status = SubStatus.ACTIVE,
        notes = "family plan",
    )

    private fun changed(new: Subscription): SubscriptionRevision? =
        RevisionPolicy.revisionFor(netflix, new, today)

    // --- new subscription ---

    @Test
    fun newSubscription_futureAnchor_startsToday() {
        val r = RevisionPolicy.revisionFor(null, netflix, today)!!
        assertEquals(7L, r.subscriptionId)
        assertEquals(today, r.validFrom)
        assertEquals("Netflix", r.name)
        assertEquals("entertainment", r.category)
        assertEquals(1199L, r.amountCents)
        assertEquals("EUR", r.currency)
        assertEquals(BillingCycle.MONTHLY, r.cycle)
        assertEquals(SubStatus.ACTIVE, r.status)
        assertFalse(r.deleted)
        assertFalse(r.estimated)
        assertEquals(0L, r.id)
    }

    @Test
    fun newSubscription_anchorToday_startsTodayNotEstimated() {
        val r = RevisionPolicy.revisionFor(null, netflix.copy(anchorDate = today), today)!!
        assertEquals(today, r.validFrom)
        assertFalse(r.estimated)
    }

    @Test
    fun newSubscription_pastAnchor_startsOnAnchorAndIsEstimated() {
        val anchor = LocalDate.of(2026, 2, 3)
        val r = RevisionPolicy.revisionFor(null, netflix.copy(anchorDate = anchor), today)!!
        assertEquals(anchor, r.validFrom)
        assertTrue(r.estimated)
    }

    @Test
    fun newSubscription_pausedIsRecordedWithItsStatus() {
        val r = RevisionPolicy.revisionFor(null, netflix.copy(status = SubStatus.PAUSED), today)!!
        assertEquals(SubStatus.PAUSED, r.status)
    }

    // --- edits that change the cost ---

    @Test
    fun priceChange_startsNewRevisionToday() {
        val r = changed(netflix.copy(amountCents = 1399))!!
        assertEquals(1399L, r.amountCents)
        assertEquals(today, r.validFrom)
        assertFalse(r.deleted)
        assertFalse(r.estimated)
    }

    @Test
    fun everyCostField_startsNewRevision() {
        listOf(
            netflix.copy(name = "Netflix Premium"),
            netflix.copy(category = "work"),
            netflix.copy(amountCents = 1200),
            netflix.copy(currency = "USD"),
            netflix.copy(cycle = BillingCycle.YEARLY),
            netflix.copy(status = SubStatus.PAUSED),
            netflix.copy(status = SubStatus.CANCELED),
        ).forEach { new ->
            assertNotNull("expected a revision for $new", changed(new))
        }
    }

    @Test
    fun cycleChange_recordsTheNewCycle() {
        val r = changed(netflix.copy(cycle = BillingCycle.YEARLY, amountCents = 11999))!!
        assertEquals(BillingCycle.YEARLY, r.cycle)
        assertEquals(11999L, r.amountCents)
    }

    // --- edits that don't ---

    @Test
    fun unchangedSave_addsNothing() {
        assertNull(changed(netflix))
    }

    @Test
    fun nonCostFields_addNothing() {
        listOf(
            netflix.copy(notes = "shared with Ana"),
            netflix.copy(notes = null),
            netflix.copy(notify = false),
            netflix.copy(remindDaysBefore = 7),
            netflix.copy(anchorDate = LocalDate.of(2026, 7, 1)),
            netflix.copy(iconKey = "netflix"),
        ).forEach { new ->
            assertNull("expected no revision for $new", changed(new))
        }
    }

    @Test
    fun legacyCategoryLabel_sameCategory_addsNothing() {
        // The editor normalizes "zabava" to "entertainment" on save; that is not a real change.
        val legacy = netflix.copy(category = "zabava")
        assertNull(RevisionPolicy.revisionFor(legacy, netflix, today))
    }

    @Test
    fun currencyCaseOnly_addsNothing() {
        assertNull(changed(netflix.copy(currency = "eur")))
    }

    // --- delete ---

    @Test
    fun deletion_snapshotsTheLastStateAndIsMarkedDeleted() {
        val r = RevisionPolicy.deletionOf(netflix, today)
        assertEquals(7L, r.subscriptionId)
        assertEquals(today, r.validFrom)
        assertEquals("Netflix", r.name)
        assertEquals(1199L, r.amountCents)
        assertTrue(r.deleted)
        assertFalse(r.estimated)
    }
}
