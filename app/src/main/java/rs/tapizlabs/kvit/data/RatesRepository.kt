package rs.tapizlabs.kvit.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches daily FX rates from frankfurter.dev (free, no API key) and persists
 * them via [AppPrefs]. Manual overrides live in the same [ExchangeRates] and are
 * never touched by a refresh. The app works fully offline with manual rates only.
 */
class RatesRepository(private val prefs: AppPrefs) {

    sealed interface Result {
        data object Success : Result
        data object NoNetwork : Result
        data class Error(val message: String) : Result
    }

    /**
     * Refresh auto rates for [base]. frankfurter returns "X per 1 base"; we store
     * the inverse ("base per 1 X") to match [ExchangeRates.rateOf].
     */
    suspend fun refresh(base: String, current: ExchangeRates): Result = withContext(Dispatchers.IO) {
        val symbols = Currencies.CODES.filter { !it.equals(base, ignoreCase = true) }
        val url = URL(
            "https://api.frankfurter.dev/v1/latest?base=${base.uppercase()}" +
                "&symbols=${symbols.joinToString(",")}",
        )
        runCatching {
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        }.fold(
            onSuccess = { body ->
                runCatching {
                    val rates = JSONObject(body).getJSONObject("rates")
                    val auto = LinkedHashMap<String, Double>()
                    rates.keys().forEach { code ->
                        val perBase = rates.optDouble(code, 0.0)
                        if (perBase > 0.0) auto[code] = 1.0 / perBase // base units per 1 X
                    }
                    val updated = current.copy(
                        base = base.uppercase(),
                        auto = auto,
                        fetchedAt = System.currentTimeMillis(),
                    )
                    prefs.setRates(updated)
                    Result.Success
                }.getOrElse { Result.Error(it.message ?: "parse error") }
            },
            onFailure = { e ->
                if (e is java.net.UnknownHostException || e is java.net.ConnectException) {
                    Result.NoNetwork
                } else {
                    Result.Error(e.message ?: "network error")
                }
            },
        )
    }

    suspend fun setManualRate(current: ExchangeRates, code: String, rate: Double?) {
        prefs.setRates(current.withManual(code, rate))
    }

    /** Re-base existing rates when the user changes their main currency. */
    suspend fun rebase(current: ExchangeRates, newBase: String) {
        if (current.base.equals(newBase, ignoreCase = true)) return
        prefs.setRates(current.copy(base = newBase.uppercase()))
    }
}
