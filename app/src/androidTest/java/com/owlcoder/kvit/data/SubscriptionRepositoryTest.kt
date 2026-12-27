package com.owlcoder.kvit.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Repository against a real Room database kept in memory, so the app's
 * `kvit.db` is never touched and every test starts empty.
 */
@RunWith(AndroidJUnit4::class)
class SubscriptionRepositoryTest {

    private lateinit var db: KvitDatabase
    private lateinit var repo: SubscriptionRepository
    private var today = LocalDate.of(2026, 6, 15)

    private val netflix = Subscription(
        name = "Netflix",
        amountCents = 1199,
        anchorDate = LocalDate.of(2026, 6, 20),
        category = "entertainment",
    )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            KvitDatabase::class.java,
        ).build()
        repo = SubscriptionRepository(db) { today }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun history() = repo.observeRevisions().first()

    @Test
    fun saveNew_recordsFirstRevisionWithTheGeneratedId() = runBlocking {
        val id = repo.save(netflix)

        assertTrue(id > 0)
        val h = history()
        assertEquals(1, h.size)
        assertEquals(id, h[0].subscriptionId)
        assertEquals(today, h[0].validFrom)
        assertEquals(1199L, h[0].amountCents)
    }

    @Test
    fun editPrice_addsRevision_andKeepsTheOldOne() = runBlocking {
        val id = repo.save(netflix)
        today = LocalDate.of(2026, 8, 1)

        repo.save(netflix.copy(id = id, amountCents = 1399))

        assertEquals(1399L, repo.get(id)!!.amountCents)
        val h = history()
        assertEquals(listOf(1199L, 1399L), h.map { it.amountCents })
        assertEquals(listOf(LocalDate.of(2026, 6, 15), LocalDate.of(2026, 8, 1)), h.map { it.validFrom })
    }

    @Test
    fun editNotesOnly_orSaveUnchanged_addsNothing() = runBlocking {
        val id = repo.save(netflix)

        repo.save(netflix.copy(id = id))
        repo.save(netflix.copy(id = id, notes = "family plan", notify = false))

        assertEquals("family plan", repo.get(id)!!.notes)
        assertEquals(1, history().size)
    }

    @Test
    fun pause_isRecordedAsStatusChange() = runBlocking {
        val id = repo.save(netflix)

        repo.save(netflix.copy(id = id, status = SubStatus.PAUSED))

        assertEquals(listOf(SubStatus.ACTIVE, SubStatus.PAUSED), history().map { it.status })
    }

    @Test
    fun delete_removesSubscriptionButKeepsHistory() = runBlocking {
        val id = repo.save(netflix)
        today = LocalDate.of(2026, 9, 1)

        repo.delete(repo.get(id)!!)

        assertNull(repo.get(id))
        val h = history()
        assertEquals(2, h.size)
        assertEquals(id, h[1].subscriptionId)
        assertTrue(h[1].deleted)
        assertEquals(LocalDate.of(2026, 9, 1), h[1].validFrom)
        assertEquals("Netflix", h[1].name)
    }

    @Test
    fun delete_snapshotsStoredRow_notTheCallersCopy() = runBlocking {
        val id = repo.save(netflix)
        repo.save(netflix.copy(id = id, amountCents = 1399))

        // A stale copy (old price) must not end up in the deletion revision.
        repo.delete(netflix.copy(id = id))

        assertEquals(1399L, history().last().amountCents)
    }

    @Test
    fun delete_unknownId_doesNothing() = runBlocking {
        repo.save(netflix)

        repo.delete(netflix.copy(id = 999))

        assertEquals(1, history().size)
        assertEquals(1, repo.count())
    }

    @Test
    fun deleteAll_wipesSubscriptionsAndHistory() = runBlocking {
        val id = repo.save(netflix)
        repo.save(netflix.copy(id = id, amountCents = 1399))
        repo.save(netflix.copy(name = "Spotify", amountCents = 599))

        repo.deleteAll()

        assertEquals(0, repo.count())
        assertEquals(emptyList<SubscriptionRevision>(), history())
    }

    @Test
    fun deleteThenAddAgain_getsNewIdAndSeparateHistory() = runBlocking {
        val first = repo.save(netflix)
        repo.delete(repo.get(first)!!)

        val second = repo.save(netflix)

        assertTrue(second != first)
        val h = history()
        assertEquals(listOf(first, first, second), h.map { it.subscriptionId })
        assertEquals(listOf(false, true, false), h.map { it.deleted })
    }
}
