package com.getmobilestack.kmp.pintar.designsystem

import kotlin.math.roundToLong

/** "Rp 150.000" (Indonesian grouping, no decimals), as on the web. */
fun formatRupiah(amount: Double): String {
    val rounded = amount.roundToLong()
    val digits = kotlin.math.abs(rounded).toString()
    val grouped = digits.reversed().chunked(3).joinToString(".").reversed()
    return (if (rounded < 0) "-Rp " else "Rp ") + grouped
}

/** Product price: 0 is shown as "Gratis". */
fun formatPrice(amount: Double): String = if (amount <= 0.0) "Gratis" else formatRupiah(amount)

/** One decimal with a comma, e.g. 4,5; whole numbers without decimals. */
fun formatDecimal(value: Double): String {
    val tenths = (value * 10).roundToLong()
    return if (tenths % 10 == 0L) (tenths / 10).toString() else "${tenths / 10},${kotlin.math.abs(tenths % 10)}"
}

/** Compact counts: 1.250 → "1,2 rb". */
fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> formatDecimal(value / 1_000_000.0) + " jt"
    value >= 1_000 -> formatDecimal(value / 1_000.0) + " rb"
    else -> value.toString()
}

private val monthsShort = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

/** ISO 8601 UTC timestamp → "7 Okt 2026" in WIB (UTC+7), the zone the web uses. Returns the input when unparseable. */
fun formatDate(iso: String?, withTime: Boolean = false): String {
    if (iso.isNullOrBlank()) return ""
    val match = Regex("""(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2}))?""").find(iso) ?: return iso
    val (y, m, d, hh, mm) = match.destructured
    var year = y.toInt(); var month = m.toInt(); var day = d.toInt()
    var hour = hh.toIntOrNull()
    val minute = mm.toIntOrNull() ?: 0
    if (hour != null && (iso.endsWith("Z") || iso.contains("+00"))) {
        hour += 7
        if (hour >= 24) {
            hour -= 24; day += 1
            val dim = daysInMonth(year, month)
            if (day > dim) { day = 1; month += 1; if (month > 12) { month = 1; year += 1 } }
        }
    }
    val date = "$day ${monthsShort[month - 1]} $year"
    return if (withTime && hour != null) "$date, ${hour.toString().padStart(2, '0')}.${minute.toString().padStart(2, '0')} WIB" else date
}

private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** Discount percentage between an original and a selling price, or null when there is no discount. */
fun discountPercent(price: Double, original: Double?): Int? =
    if (original != null && original > 0 && price < original) ((1 - price / original) * 100).roundToLong().toInt() else null

/** A WIB wall-clock time from the API ("19:00") shown like the web: "19.00 WIB". */
fun formatWibTime(time: String): String = time.trim().take(5).replace(':', '.') + " WIB"
