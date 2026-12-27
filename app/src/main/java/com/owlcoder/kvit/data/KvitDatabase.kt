package com.owlcoder.kvit.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

/**
 * Schema JSON for every version is exported to `app/schemas/` (see `ksp` in
 * app/build.gradle.kts) and committed, so migrations can be tested against it.
 *
 * Versions:
 * - 1: `subscriptions`
 * - 2: adds `subscription_revisions` (see [Migration1To2])
 */
@Database(
    entities = [Subscription::class, SubscriptionRevision::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class KvitDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun revisionDao(): RevisionDao

    companion object {
        @Volatile private var instance: KvitDatabase? = null

        val MIGRATION_1_2: Migration = Migration1To2()

        fun get(context: Context): KvitDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KvitDatabase::class.java,
                    "kvit.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}

/**
 * 1 → 2: creates the revision history table and gives every existing
 * subscription one starting revision, so its cost shows up in the history.
 *
 * Nothing is known about the past, so that revision is marked `estimated` and
 * starts on the subscription's anchor date, or today if the anchor is in the
 * future (history must not start after the present). Existing rows in
 * `subscriptions` are not touched.
 *
 * The SQL must match what Room generates for [SubscriptionRevision]
 * (`schemas/.../2.json`); MigrationTest checks this.
 *
 * @param today injectable so tests can use a fixed date.
 */
class Migration1To2(
    private val today: () -> LocalDate = { LocalDate.now() },
) : Migration(1, 2) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `subscription_revisions` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`subscriptionId` INTEGER NOT NULL, " +
                "`validFrom` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`amountCents` INTEGER NOT NULL, " +
                "`currency` TEXT NOT NULL, " +
                "`cycle` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`deleted` INTEGER NOT NULL, " +
                "`estimated` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_subscription_revisions_subscriptionId_validFrom` " +
                "ON `subscription_revisions` (`subscriptionId`, `validFrom`)",
        )
        // Dates are stored as epoch days (see Converters), so MIN() picks the earlier date.
        db.execSQL(
            "INSERT INTO `subscription_revisions` " +
                "(`subscriptionId`, `validFrom`, `name`, `category`, `amountCents`, " +
                "`currency`, `cycle`, `status`, `deleted`, `estimated`) " +
                "SELECT `id`, MIN(`anchorDate`, ?), `name`, `category`, `amountCents`, " +
                "`currency`, `cycle`, `status`, 0, 1 " +
                "FROM `subscriptions`",
            arrayOf<Any>(today().toEpochDay()),
        )
    }
}
