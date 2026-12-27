package com.owlcoder.kvit.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Access to [SubscriptionRevision]. Insert-only by design: there is no update. */
@Dao
interface RevisionDao {
    /** Whole history in the order it happened. */
    @Query("SELECT * FROM subscription_revisions ORDER BY validFrom ASC, id ASC")
    fun observeAll(): Flow<List<SubscriptionRevision>>

    /** Most recent revision of one subscription, or null if it has none. */
    @Query(
        "SELECT * FROM subscription_revisions WHERE subscriptionId = :subscriptionId " +
            "ORDER BY validFrom DESC, id DESC LIMIT 1",
    )
    suspend fun latestFor(subscriptionId: Long): SubscriptionRevision?

    @Insert
    suspend fun insert(revision: SubscriptionRevision): Long

    @Query("DELETE FROM subscription_revisions")
    suspend fun deleteAll()
}
