package com.owlcoder.kvit.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY anchorDate ASC")
    fun observeAll(): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): Subscription?

    @Query("SELECT * FROM subscriptions WHERE status = 'ACTIVE' AND notify = 1")
    suspend fun activeNotifiable(): List<Subscription>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sub: Subscription): Long

    @Update
    suspend fun update(sub: Subscription)

    @Delete
    suspend fun delete(sub: Subscription)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM subscriptions")
    suspend fun count(): Int
}
