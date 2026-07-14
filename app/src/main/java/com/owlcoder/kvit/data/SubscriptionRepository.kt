package com.owlcoder.kvit.data

import kotlinx.coroutines.flow.Flow

/** Thin data-access facade so ViewModels never touch Room directly. */
class SubscriptionRepository(private val dao: SubscriptionDao) {
    fun observeAll(): Flow<List<Subscription>> = dao.observeAll()
    suspend fun get(id: Long): Subscription? = dao.getById(id)
    suspend fun activeNotifiable(): List<Subscription> = dao.activeNotifiable()
    suspend fun save(sub: Subscription): Long = dao.upsert(sub)
    suspend fun delete(sub: Subscription) = dao.delete(sub)
    suspend fun deleteAll() = dao.deleteAll()
    suspend fun count(): Int = dao.count()
}
