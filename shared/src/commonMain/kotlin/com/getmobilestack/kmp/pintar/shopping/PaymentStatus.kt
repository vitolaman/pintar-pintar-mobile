package com.getmobilestack.kmp.pintar.shopping

import io.ktor.http.Url

/** How a payment state reads to the buyer; mirrors the web's `lib/payment-status.ts`. */
enum class PaymentTone { Waiting, Success, Ended }

data class PaymentStatusView(val status: OrderStatus?, val label: String, val description: String, val tone: PaymentTone)

private val views = mapOf(
    OrderStatus.PENDING to PaymentStatusView(
        OrderStatus.PENDING, "Menunggu pembayaran",
        "Kami sedang memeriksa status pembayaranmu. Kalau kamu sudah membayar, halaman ini akan diperbarui otomatis.",
        PaymentTone.Waiting,
    ),
    OrderStatus.PAID to PaymentStatusView(OrderStatus.PAID, "Pembayaran berhasil", "Pembayaranmu sudah kami terima.", PaymentTone.Success),
    OrderStatus.EXPIRED to PaymentStatusView(
        OrderStatus.EXPIRED, "Kedaluwarsa",
        "Batas waktu pembayaran sudah lewat. Buat pesanan baru kalau kamu masih ingin membeli.",
        PaymentTone.Ended,
    ),
    OrderStatus.FAILED to PaymentStatusView(
        OrderStatus.FAILED, "Pembayaran gagal",
        "Pembayaran tidak berhasil diproses. Buat pesanan baru untuk mencoba lagi.",
        PaymentTone.Ended,
    ),
    OrderStatus.CANCELLED to PaymentStatusView(OrderStatus.CANCELLED, "Dibatalkan", "Pembayaran ini sudah dibatalkan.", PaymentTone.Ended),
)

private val unknownView = PaymentStatusView(null, "Status belum diketahui", "Muat ulang halaman ini untuk melihat status terbaru.", PaymentTone.Waiting)

/** Shown while automatic checks fail; the next scheduled check still runs. */
const val PAYMENT_CHECK_FAILED_TEXT = "Status pembayaran belum bisa dipastikan. Kami akan mencoba lagi otomatis."

/** Shown once the automatic schedule is used up and the payment is still pending. */
const val PAYMENT_CHECKS_EXHAUSTED_TEXT = "Status pembayaran belum berubah. Kalau kamu sudah membayar, tunggu beberapa menit lalu periksa lagi."

/**
 * Label and explanation for a backend payment status (orders and Pro share them). A pending payment whose
 * deadline has passed reads as expired: the backend no longer accepts it.
 */
fun paymentStatusView(status: String, expiresAt: String?, nowMillis: Long): PaymentStatusView {
    val known = OrderStatus.of(status) ?: return unknownView
    if (known == OrderStatus.PENDING && isPastDeadline(expiresAt, nowMillis)) return views.getValue(OrderStatus.EXPIRED)
    return views.getValue(known)
}

/** True when the backend will not change the status any more. */
fun isFinalPaymentStatus(status: String): Boolean = OrderStatus.of(status).let { it != null && it != OrderStatus.PENDING }

fun isPastDeadline(expiresAt: String?, nowMillis: Long): Boolean {
    val deadline = expiresAt?.let(::isoToEpochMillis) ?: return false
    return deadline <= nowMillis
}

/**
 * Delays before each automatic status check on a pending payment, as on the web: the first runs at once and the
 * schedule ends after about three minutes, at most four checks a minute (the backend allows 10 check-payment
 * calls a minute).
 */
val PAYMENT_RECHECK_DELAYS_MS: List<Long> = listOf(0, 5_000, 10_000, 20_000, 30_000, 60_000, 60_000)

/** Delay before automatic check number [attempt] (0-based), or null once the schedule is used up. */
fun paymentRecheckDelay(attempt: Int): Long? = PAYMENT_RECHECK_DELAYS_MS.getOrNull(attempt)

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

/** Where Duitku sends the buyer back: the web's /payment page with the backend's own parameters. */
sealed interface PaymentReturn {
    data class Order(val orderId: String) : PaymentReturn
    data class Pro(val subscriptionId: String) : PaymentReturn
    /** The return page without an id the app can use; the caller falls back to what it already knows. */
    data object Unknown : PaymentReturn
}

/**
 * Recognises the backend's PAYMENT_RETURN_URL: same host as [webBaseUrl], path `/payment`. Orders carry
 * `order_id`; Pro carries `type=pro&subscription_id`. Duitku adds its own parameters (`merchantOrderId`,
 * `resultCode`, `reference`), which are ignored because the result is always read from the backend.
 * Returns null for any other page, including the Duitku payment pages themselves.
 */
fun parsePaymentReturn(url: String, webBaseUrl: String): PaymentReturn? {
    val target = runCatching { Url(url) }.getOrNull() ?: return null
    val web = runCatching { Url(webBaseUrl) }.getOrNull() ?: return null
    if (target.protocol.name !in setOf("http", "https")) return null
    if (!target.host.equals(web.host, ignoreCase = true)) return null
    if (target.encodedPath.trimEnd('/') != "/payment") return null
    val params = target.parameters
    val subscription = params["subscription_id"]?.takeIf { it.isNotBlank() }
    if (params["type"] == "pro" || subscription != null) return subscription?.let { PaymentReturn.Pro(it) } ?: PaymentReturn.Unknown
    return params["order_id"]?.takeIf { it.isNotBlank() }?.let { PaymentReturn.Order(it) } ?: PaymentReturn.Unknown
}
