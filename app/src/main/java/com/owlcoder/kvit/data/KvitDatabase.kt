package com.owlcoder.kvit.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Schema JSON for every version is exported to `app/schemas/` (see `ksp` in
 * app/build.gradle.kts) and committed, so migrations can be tested against it.
 */
@Database(entities = [Subscription::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class KvitDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        @Volatile private var instance: KvitDatabase? = null

        fun get(context: Context): KvitDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KvitDatabase::class.java,
                    "kvit.db",
                ).build().also { instance = it }
            }
    }
}
