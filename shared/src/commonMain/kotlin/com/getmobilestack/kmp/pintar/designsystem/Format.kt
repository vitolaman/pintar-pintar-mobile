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

/**
 * ISO 8601 timestamp ("2026-11-25T08:00:00.000Z", "+07:00" offsets) to epoch milliseconds, or null when it
 * cannot be read. The backend sends UTC.
 */
fun isoToEpochMillis(iso: String): Long? {
    val match = Regex("""^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2})(?:\.(\d{1,9}))?)?(Z|[+-]\d{2}:?\d{2})?$""").find(iso.trim()) ?: return null
    val g = match.groupValues
    val days = daysFromCivil(g[1].toInt(), g[2].toInt(), g[3].toInt())
    val seconds = days * 86_400L + g[4].toInt() * 3_600L + g[5].toInt() * 60L + (g[6].toIntOrNull() ?: 0)
    val millis = g[7].takeIf { it.isNotEmpty() }?.padEnd(3, '0')?.take(3)?.toLong() ?: 0L
    val zone = g[8]
    val offsetSeconds = if (zone.isEmpty() || zone == "Z") 0 else {
        val sign = if (zone[0] == '-') -1 else 1
        val digits = zone.drop(1).replace(":", "")
        sign * (digits.take(2).toInt() * 3_600 + digits.drop(2).toInt() * 60)
    }
    return (seconds - offsetSeconds) * 1_000L + millis
}

/** Days since 1970-01-01 for a proleptic Gregorian date (Howard Hinnant's algorithm). */
private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    val y = if (month <= 2) year - 1 else year
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = (month + 9) % 12
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146_097L + doe - 719_468L
}

/**
 * Community times as on the web: "baru saja", "5 menit lalu", "3 jam lalu", "2 hari lalu", then the WIB date
 * after 7 days. Empty when the timestamp cannot be read.
 */
fun formatRelative(iso: String?, nowMillis: Long): String {
    val at = iso?.let(::isoToEpochMillis) ?: return ""
    val seconds = ((nowMillis - at) / 1_000).coerceAtLeast(0)
    return when {
        seconds < 60 -> "baru saja"
        seconds < 3_600 -> "${seconds / 60} menit lalu"
        seconds < 86_400 -> "${seconds / 3_600} jam lalu"
        seconds < 7 * 86_400 -> "${seconds / 86_400} hari lalu"
        else -> formatDate(iso)
    }
}

/** Cart and wishlist counters as on the web: the number, or "99+" above 99. */
fun formatBadgeCount(count: Int): String = if (count > 99) "99+" else count.toString()

/**
 * Heading badge for a store's bundles, as on the web: null when no bundle saves anything, "Hemat X%" when every
 * bundle saves exactly X%, otherwise "Hemat s/d X%" with the highest saving.
 */
fun bundleSavingLabel(discountPercents: List<Int>): String? {
    val known = discountPercents.map { it.coerceAtLeast(0) }
    val highest = known.maxOrNull()?.takeIf { it > 0 } ?: return null
    return if (known.all { it == highest }) "Hemat $highest%" else "Hemat s/d $highest%"
}
