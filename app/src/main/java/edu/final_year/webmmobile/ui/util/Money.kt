package edu.final_year.webmmobile.ui.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

// BIF has no practical subunit, so it reads as whole, space-grouped amounts (e.g. "14 100 BIF"),
// matching how amounts are written locally. USD/EUR keep cents and comma grouping.
private val bifFormat = DecimalFormat(
    "#,##0",
    DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' }
)
private val decimalFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

/** Formats the number only, grouped per currency convention, e.g. formatAmount(14100.0, "BIF") -> "14 100". */
fun formatAmount(value: Double, currency: String): String =
    (if (currency == "BIF") bifFormat else decimalFormat).format(value)

/** Formats an amount with the store's currency, e.g. formatMoney(14100.0, "BIF") -> "14 100 BIF". */
fun formatMoney(value: Double, currency: String): String {
    val amount = formatAmount(value, currency)
    return if (currency.isBlank()) amount else "$amount $currency"
}
