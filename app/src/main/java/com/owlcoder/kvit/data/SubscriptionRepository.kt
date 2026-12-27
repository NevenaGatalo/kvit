package com.owlcoder.kvit.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Thin data-access facade so ViewModels never touch Room directly.
 *
 * Every write also keeps the revision history ([SubscriptionRevision]) up to
 * date, inside one transaction: a subscription and its history change together
 * or not at all. What gets recorded is decided by [RevisionPolicy].
 *
 * @param today injectable so tests can use a fixed date.
 */
class SubscriptionRepository(
    private val db: KvitDatabase,
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    private val dao = db.subscriptionDao()
    private val revisions = db.revisionDao()

    fun observeAll(): Flow<List<Subscription>> = dao.observeAll()

    /** Full cost history, including subscriptions that were deleted since. */
    fun observeRevisions(): Flow<List<SubscriptionRevision>> = revisions.observeAll()

    suspend fun get(id: Long): Subscription? = dao.getById(id)
    suspend fun activeNotifiable(): List<Subscription> = dao.activeNotifiable()

    /** Inserts (id = 0) or replaces [sub]; returns its id. */
    suspend fun save(sub: Subscription): Long = db.withTransaction {
        val old = if (sub.id != 0L) dao.getById(sub.id) else null
        val id = dao.upsert(sub)
        RevisionPolicy.revisionFor(old, sub.copy(id = id), today())
            ?.let { revisions.insert(it) }
        id
    }

    /** Deletes [sub] but keeps its history, closed by a `deleted` revision. */
    suspend fun delete(sub: Subscription) {
        db.withTransaction {
            // Snapshot what is stored, not what the caller passed, and skip unknown ids.
            val stored = dao.getById(sub.id) ?: return@withTransaction
            revisions.insert(RevisionPolicy.deletionOf(stored, today()))
            dao.delete(stored)
        }
    }

    /** Wipes every subscription and the whole history ("delete all data", backup restore). */
    suspend fun deleteAll() {
        db.withTransaction {
            dao.deleteAll()
            revisions.deleteAll()
        }
    }

    suspend fun count(): Int = dao.count()
}
