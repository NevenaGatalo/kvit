package com.owlcoder.kvit.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Local backup/restore of the whole app state to a single `.kvit` JSON file the
 * user picks via the system Storage Access Framework (e.g. a Google Drive
 * folder). No account, no network — the OS handles the destination.
 *
 * A backup carries every subscription plus the user preferences that shape how
 * they're read (currency, language, reminders, convert-totals). Restore is a
 * full replace: it wipes the current subscriptions and writes the file's.
 */
class BackupManager(
    private val repo: SubscriptionRepository,
    private val prefs: AppPrefs,
) {
    /** Bumped only on a breaking schema change; [import] tolerates older files. */
    private val schemaVersion = 1

    sealed interface Result {
        data class Success(val count: Int) : Result
        data class Failure(val cause: Throwable) : Result
        /** File parsed but wasn't a Kvit backup (wrong/foreign JSON). */
        data object NotABackup : Result
    }

    /** Serialize everything to [uri] as pretty JSON. */
    suspend fun export(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            val subs = repo.observeAll().first()
            val root = JSONObject().apply {
                put("app", "kvit")
                put("schema", schemaVersion)
                put("exportedAt", System.currentTimeMillis())
                put("prefs", encodePrefs())
                put("subscriptions", JSONArray().apply { subs.forEach { put(encodeSub(it)) } })
            }
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Could not open destination file")
            Result.Success(subs.size)
        }.getOrElse { Result.Failure(it) }
    }

    /** Replace all subscriptions + restorable prefs with the contents of [uri]. */
    suspend fun import(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error("Could not open the selected file")

            val root = runCatching { JSONObject(text) }.getOrNull()
                ?: return@runCatching Result.NotABackup
            if (root.optString("app") != "kvit" || !root.has("subscriptions")) {
                return@runCatching Result.NotABackup
            }

            val arr = root.getJSONArray("subscriptions")
            val parsed = ArrayList<Subscription>(arr.length())
            for (i in 0 until arr.length()) {
                decodeSub(arr.getJSONObject(i))?.let { parsed.add(it) }
            }

            // Full replace: wipe first so a restore is deterministic (no merge dupes).
            repo.deleteAll()
            parsed.forEach { repo.save(it.copy(id = 0)) }
            root.optJSONObject("prefs")?.let { applyPrefs(it) }

            Result.Success(parsed.size)
        }.getOrElse { Result.Failure(it) }
    }

    private suspend fun encodePrefs(): JSONObject = JSONObject().apply {
        put("currency", prefs.currency.first())
        prefs.language.first()?.let { put("language", it) }
        put("notificationsEnabled", prefs.notificationsEnabled.first())
        put("convertTotals", prefs.convertTotals.first())
    }

    private suspend fun applyPrefs(o: JSONObject) {
        o.optString("currency").takeIf { it.isNotBlank() }?.let { prefs.setCurrency(it) }
        o.optString("language").takeIf { it.isNotBlank() }?.let { prefs.setLanguage(it) }
        if (o.has("notificationsEnabled")) prefs.setNotificationsEnabled(o.getBoolean("notificationsEnabled"))
        if (o.has("convertTotals")) prefs.setConvertTotals(o.getBoolean("convertTotals"))
    }

    private fun encodeSub(s: Subscription): JSONObject = JSONObject().apply {
        put("name", s.name)
        s.iconKey?.let { put("iconKey", it) }
        put("amountCents", s.amountCents)
        put("currency", s.currency)
        put("cycle", s.cycle.name)
        put("anchorDate", s.anchorDate.toString())
        put("category", s.category)
        put("status", s.status.name)
        s.notes?.let { put("notes", it) }
        put("remindDaysBefore", s.remindDaysBefore)
        put("notify", s.notify)
    }

    /** Lenient per-row decode — a single malformed entry is skipped, not fatal. */
    private fun decodeSub(o: JSONObject): Subscription? = runCatching {
        Subscription(
            name = o.getString("name"),
            iconKey = o.optString("iconKey").takeIf { it.isNotBlank() },
            amountCents = o.getLong("amountCents"),
            currency = o.optString("currency", "EUR"),
            cycle = enumOrDefault(o.optString("cycle"), BillingCycle.MONTHLY),
            anchorDate = LocalDate.parse(o.getString("anchorDate")),
            category = o.optString("category", Categories.OTHER),
            status = enumOrDefault(o.optString("status"), SubStatus.ACTIVE),
            notes = o.optString("notes").takeIf { it.isNotBlank() },
            remindDaysBefore = o.optInt("remindDaysBefore", 3),
            notify = o.optBoolean("notify", true),
        )
    }.getOrNull()

    private inline fun <reified E : Enum<E>> enumOrDefault(name: String, default: E): E =
        runCatching { enumValueOf<E>(name) }.getOrDefault(default)
}
