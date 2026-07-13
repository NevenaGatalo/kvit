package rs.tapizlabs.kvit.data

/**
 * Single source of truth for supported currencies. Each entry carries the ISO
 * code, a display symbol, and whether the symbol goes before the amount.
 *
 * Add a currency here and it shows up everywhere (Settings default picker,
 * per-subscription picker, and [rs.tapizlabs.kvit.util.Money] formatting).
 */
object Currencies {
    data class Currency(
        val code: String,
        val symbol: String,
        /** true → "€12.99", false → "12.99 din". */
        val symbolLeads: Boolean,
    ) {
        /** Picker label, e.g. "€ · EUR" or "din · RSD". */
        val label: String get() = "$symbol · $code"
    }

    val ALL: List<Currency> = listOf(
        Currency("EUR", "€", true),
        Currency("USD", "$", true),
        Currency("RSD", "din", false),
        Currency("GBP", "£", true),
        Currency("CHF", "CHF", false),
        Currency("BAM", "KM", false),
        Currency("JPY", "¥", true),
        Currency("AUD", "A$", true),
        Currency("CAD", "C$", true),
        Currency("SEK", "kr", false),
        Currency("NOK", "kr", false),
        Currency("PLN", "zł", false),
        Currency("CZK", "Kč", false),
        Currency("TRY", "₺", true),
    )

    val CODES: List<String> = ALL.map { it.code }

    /** Code → picker-label pairs for [rs.tapizlabs.kvit.ui.components.KvitPickerSheet]. */
    val PICKER_OPTIONS: List<Pair<String, String>> = ALL.map { it.code to it.label }

    private val byCode = ALL.associateBy { it.code }

    fun of(code: String): Currency =
        byCode[code.uppercase()] ?: Currency(code.uppercase(), code.uppercase(), true)

    const val DEFAULT = "EUR"
}
