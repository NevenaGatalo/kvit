package com.owlcoder.kvit.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Runs the real [Migration1To2] on an on-device database built from
 * `schemas/.../1.json`, then validates the result against `2.json`.
 * The test database has its own name, so the app's `kvit.db` is never touched.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val dbName = "migration-test.db"
    private val today = LocalDate.of(2026, 6, 15)
    private val migration = Migration1To2 { today }

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        KvitDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migrate1To2_keepsSubscriptionsAndAddsOneEstimatedRevisionEach() {
        helper.createDatabase(dbName, 1).use { db ->
            db.insertV1Subscription(
                id = 1, name = "Netflix", amountCents = 1199, cycle = "MONTHLY",
                anchorDate = LocalDate.of(2026, 3, 10), category = "entertainment", status = "ACTIVE",
            )
            db.insertV1Subscription(
                id = 2, name = "Adobe", amountCents = 23988, cycle = "YEARLY",
                anchorDate = LocalDate.of(2026, 9, 1), category = "software", status = "PAUSED",
                currency = "USD",
            )
            db.insertV1Subscription(
                id = 5, name = "Teretana", amountCents = 350000, cycle = "MONTHLY",
                anchorDate = LocalDate.of(2026, 1, 1), category = "zdravlje", status = "CANCELED",
                currency = "RSD", notes = "godisnja clanarina",
            )
        }

        // Fails if the migrated schema differs from what Room expects in 2.json.
        val db = helper.runMigrationsAndValidate(dbName, 2, true, migration)

        val subs = db.query("SELECT id, name, amountCents, notes FROM subscriptions ORDER BY id").use { c ->
            buildList { while (c.moveToNext()) add(listOf(c.getLong(0), c.getString(1), c.getLong(2), c.getString(3))) }
        }
        assertEquals(
            listOf(
                listOf(1L, "Netflix", 1199L, null),
                listOf(2L, "Adobe", 23988L, null),
                listOf(5L, "Teretana", 350000L, "godisnja clanarina"),
            ),
            subs,
        )

        val revisions = db.query(
            "SELECT subscriptionId, validFrom, name, category, amountCents, currency, cycle, status, " +
                "deleted, estimated FROM subscription_revisions ORDER BY subscriptionId",
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        listOf(
                            c.getLong(0), LocalDate.ofEpochDay(c.getLong(1)), c.getString(2), c.getString(3),
                            c.getLong(4), c.getString(5), c.getString(6), c.getString(7), c.getInt(8), c.getInt(9),
                        ),
                    )
                }
            }
        }
        assertEquals(
            listOf(
                // Anchor in the past: history starts on the anchor date.
                listOf(1L, LocalDate.of(2026, 3, 10), "Netflix", "entertainment", 1199L, "EUR", "MONTHLY", "ACTIVE", 0, 1),
                // Anchor in the future: history starts today, never after it.
                listOf(2L, today, "Adobe", "software", 23988L, "USD", "YEARLY", "PAUSED", 0, 1),
                // Category is copied as stored (legacy label); status is kept even when not active.
                listOf(5L, LocalDate.of(2026, 1, 1), "Teretana", "zdravlje", 350000L, "RSD", "MONTHLY", "CANCELED", 0, 1),
            ),
            revisions,
        )
    }

    @Test
    fun migrate1To2_emptyDatabase_createsEmptyHistory() {
        helper.createDatabase(dbName, 1).close()

        val db = helper.runMigrationsAndValidate(dbName, 2, true, migration)

        db.query("SELECT COUNT(*) FROM subscription_revisions").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
    }

    @Test
    fun migratedDatabase_opensWithRoomAndReadsThroughDaos() {
        helper.createDatabase(dbName, 1).use { db ->
            db.insertV1Subscription(
                id = 1, name = "Spotify", amountCents = 599, cycle = "MONTHLY",
                anchorDate = LocalDate.of(2026, 5, 2), category = "music", status = "ACTIVE",
            )
        }

        // Same builder setup as the app (KvitDatabase.get), on the test file.
        val room = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            KvitDatabase::class.java,
            dbName,
        ).addMigrations(migration).build()
        helper.closeWhenFinished(room)

        runBlocking {
            val sub = room.subscriptionDao().getById(1)!!
            assertEquals("Spotify", sub.name)
            assertEquals(BillingCycle.MONTHLY, sub.cycle)

            val revision = room.revisionDao().latestFor(1)!!
            assertEquals(LocalDate.of(2026, 5, 2), revision.validFrom)
            assertEquals(599L, revision.amountCents)
            assertEquals(SubStatus.ACTIVE, revision.status)
            assertEquals(false, revision.deleted)
            assertTrue(revision.estimated)

            assertEquals(listOf(revision), room.revisionDao().observeAll().first())
        }
    }

    /** Inserts a row the way a version-1 app stored it (enums as names, dates as epoch days). */
    private fun SupportSQLiteDatabase.insertV1Subscription(
        id: Long,
        name: String,
        amountCents: Long,
        cycle: String,
        anchorDate: LocalDate,
        category: String,
        status: String,
        currency: String = "EUR",
        notes: String? = null,
    ) {
        val values = ContentValues().apply {
            put("id", id)
            put("name", name)
            putNull("iconKey")
            put("amountCents", amountCents)
            put("currency", currency)
            put("cycle", cycle)
            put("anchorDate", anchorDate.toEpochDay())
            put("category", category)
            put("status", status)
            if (notes == null) putNull("notes") else put("notes", notes)
            put("remindDaysBefore", 3)
            put("notify", 1)
        }
        insert("subscriptions", SQLiteDatabase.CONFLICT_ABORT, values)
    }
}
