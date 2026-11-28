package com.getmobilestack.kmp.pintar.shopping

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.PreferenceStore
import com.getmobilestack.kmp.pintar.designsystem.isoToEpochMillis
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ORDER_JSON = """{"id":"o1","order_number":"ORD-1","status":"pending","created_at":"2026-11-25T01:00:00.000Z","expires_at":"2026-11-25T02:00:00.000Z","paid_at":null,"payment_method_label":null,"items":[{"type":"kelas","item_id":"c1","title":"Kelas","image_url":null,"merchant_id":"m","merchant_name":"Toko","price":100000,"discount_amount":0}],"codes":[],"subtotal":100000,"discount_amount":0,"platform_fee_amount":2500,"total_amount":102500,"payment_reference":"R1","payment_url":"https://sandbox.duitku.com/topup/topupdirectv2.aspx?ref=R1"}"""

private fun HttpRequestData.bodyText() = (body as TextContent).text

class PaymentStatusTest {
    private val now = isoToEpochMillis("2026-11-25T01:30:00.000Z")!!

    @Test fun `maps every backend status to the web labels`() {
        assertEquals("Menunggu pembayaran", paymentStatusView("pending", null, now).label)
        assertEquals("Pembayaran berhasil", paymentStatusView("paid", null, now).label)
        assertEquals("Kedaluwarsa", paymentStatusView("expired", null, now).label)
        assertEquals("Pembayaran gagal", paymentStatusView("failed", null, now).label)
        assertEquals("Dibatalkan", paymentStatusView("cancelled", null, now).label)
        assertEquals("Status belum diketahui", paymentStatusView("weird", null, now).label)
        assertEquals(PaymentTone.Success, paymentStatusView("paid", null, now).tone)
    }

    @Test fun `a pending payment past its deadline reads as expired`() {
        assertEquals(OrderStatus.EXPIRED, paymentStatusView("pending", "2026-11-25T01:29:59.000Z", now).status)
        assertEquals(OrderStatus.PENDING, paymentStatusView("pending", "2026-11-25T02:00:00.000Z", now).status)
        assertEquals(OrderStatus.PENDING, paymentStatusView("pending", "not a date", now).status)
    }

    @Test fun `final statuses stop the checks`() {
        assertFalse(isFinalPaymentStatus("pending"))
        assertTrue(isFinalPaymentStatus("paid"))
        assertTrue(isFinalPaymentStatus("cancelled"))
        assertFalse(isFinalPaymentStatus("weird"))
    }

    @Test fun `recheck schedule matches the web and ends`() {
        assertEquals(listOf(0L, 5_000L, 10_000L, 20_000L, 30_000L, 60_000L, 60_000L), (0..6).map { paymentRecheckDelay(it) })
        assertNull(paymentRecheckDelay(7))
        assertNull(paymentRecheckDelay(-1))
        // At most four checks in any minute (backend limit: 10 a minute).
        val starts = PAYMENT_RECHECK_DELAYS_MS.runningFold(0L) { at, d -> at + d }.drop(1)
        assertTrue(starts.all { start -> starts.count { it in start until start + 60_000 } <= 4 })
    }

    @Test fun `reads ISO timestamps in UTC and with offsets`() {
        assertEquals(0L, isoToEpochMillis("1970-01-01T00:00:00Z"))
        assertEquals(1_798_160_400_123L, isoToEpochMillis("2026-12-25T01:00:00.123Z"))
        assertEquals(isoToEpochMillis("2026-12-25T01:00:00Z"), isoToEpochMillis("2026-12-25T08:00:00+07:00"))
        assertNull(isoToEpochMillis("25 Desember"))
    }
}

class PaymentReturnTest {
    private val web = "https://dev.pintarpintar.id"

    @Test fun `recognises the order return page with Duitku parameters`() {
        assertEquals(PaymentReturn.Order("o-1"), parsePaymentReturn("https://dev.pintarpintar.id/payment?order_id=o-1&merchantOrderId=ORD-1&resultCode=00&reference=R1", web))
        assertEquals(PaymentReturn.Order("o-1"), parsePaymentReturn("https://DEV.pintarpintar.id/payment/?order_id=o-1", web))
    }

    @Test fun `recognises the Pro return page`() {
        assertEquals(PaymentReturn.Pro("t-9"), parsePaymentReturn("https://dev.pintarpintar.id/payment?type=pro&subscription_id=t-9&resultCode=01", web))
        assertEquals(PaymentReturn.Unknown, parsePaymentReturn("https://dev.pintarpintar.id/payment?type=pro", web))
        assertEquals(PaymentReturn.Unknown, parsePaymentReturn("https://dev.pintarpintar.id/payment", web))
    }

    @Test fun `ignores Duitku pages, other hosts and other paths`() {
        assertNull(parsePaymentReturn("https://sandbox.duitku.com/topup/topupdirectv2.aspx?ref=R1", web))
        assertNull(parsePaymentReturn("https://pintarpintar.id/payment?order_id=o-1", web))
        assertNull(parsePaymentReturn("https://evil.example/dev.pintarpintar.id/payment?order_id=o-1", web))
        assertNull(parsePaymentReturn("https://dev.pintarpintar.id/payments?order_id=o-1", web))
        assertNull(parsePaymentReturn("https://dev.pintarpintar.id/orders?order_id=o-1", web))
        assertNull(parsePaymentReturn("gojek://gopay/merchanttransfer?tref=1", web))
        assertNull(parsePaymentReturn("not a url", web))
    }
}

class OrderCheckoutTest {
    @Test fun `creates an order with the preview body and reads its payment page`() = runBlocking {
        var sent: String? = null
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/orders", request.url.encodedPath)
            sent = request.bodyText()
            respond("""{"data":$ORDER_JSON,"responseMessage":"Checkout success"}""", HttpStatusCode.Created)
        })
        client.use {
            val order = ApiOrderRepository(it, "https://example.com").create("token", listOf("c1"), listOf("HEMAT"))
            assertEquals("""{"items":[{"id":"c1"}],"codes":["HEMAT"]}""", sent)
            assertEquals("https://sandbox.duitku.com/topup/topupdirectv2.aspx?ref=R1", order.paymentUrl)
            assertEquals(2500.0, order.platformFeeAmount)
        }
    }

    @Test fun `409 points to the order still waiting for payment`() = runBlocking {
        val client = HttpClient(MockEngine {
            respond("""{"statusCode":409,"error":"CONFLICT","responseMessage":"Item c1 is awaiting payment in order o-9","details":{"order_id":"o-9"}}""", HttpStatusCode.Conflict)
        })
        client.use {
            val error = assertFailsWith<OrderAwaitingPaymentException> { ApiOrderRepository(it, "https://example.com").create("token", listOf("c1"), emptyList()) }
            assertEquals("o-9", error.orderId)
            assertFalse(checkoutErrorMessage(error).contains("awaiting"))
        }
    }

    @Test fun `check-payment and cancel use their routes`() = runBlocking {
        val paths = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            paths += "${request.method.value} ${request.url.encodedPath}"
            when {
                request.url.encodedPath.endsWith("/cancel") && request.url.encodedPath.contains("paid") ->
                    respond("""{"statusCode":400,"responseMessage":"Only an unpaid order can be cancelled"}""", HttpStatusCode.BadRequest)
                request.url.encodedPath.endsWith("/cancel") -> respond("""{"responseMessage":"Order cancelled"}""")
                else -> respond("""{"data":${ORDER_JSON.replace("\"pending\"", "\"paid\"")},"responseMessage":"ok"}""")
            }
        })
        client.use {
            val repository = ApiOrderRepository(it, "https://example.com")
            assertEquals("paid", repository.checkPayment("token", "o1").status)
            repository.cancel("token", "o1")
            val error = assertFailsWith<AccountApiException> { repository.cancel("token", "paid-1") }
            assertEquals(ORDER_NOT_CANCELLABLE, error.message)
            assertEquals(listOf("POST /api/v1/orders/o1/check-payment", "POST /api/v1/orders/o1/cancel", "POST /api/v1/orders/paid-1/cancel"), paths)
        }
    }

    @Test fun `checkout errors read as Indonesian without backend text`() {
        assertEquals("Total pembayaran minimal Rp 10.000. Tambah produk atau ubah kode diskon.", checkoutErrorMessage(AccountApiException(400, "The minimum payment is Rp10000")))
        assertTrue(checkoutErrorMessage(AccountApiException(400, "You already own item c1")).startsWith("Kamu sudah memiliki"))
        assertTrue(checkoutErrorMessage(AccountApiException(400, "Item c1 is not available")).startsWith("Salah satu produk"))
        assertEquals("Pembayaran sedang tidak tersedia. Coba lagi beberapa saat lagi.", checkoutErrorMessage(AccountApiException(503, "Payment gateway is not configured")))
        assertEquals("Pesanan belum bisa dibuat. Periksa pesananmu lalu coba lagi.", checkoutErrorMessage(AccountApiException(400, "items must be an array")))
    }
}

class ProPaymentTest {
    private class MemoryPreferences : PreferenceStore {
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun set(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
    }

    private val checkout = ProCheckout("t1", "PRO-1", 49_000.0, 0.0, 49_000.0, "pending", "https://sandbox.duitku.com/x", "2026-11-25T01:00:00.000Z", "2026-11-25T02:00:00.000Z")

    @Test fun `checkout sends only the plan and maps 409`() = runBlocking {
        var sent: String? = null
        var conflict = false
        val client = HttpClient(MockEngine { request ->
            sent = request.bodyText()
            if (conflict) respond("""{"statusCode":409,"responseMessage":"A Pro payment is still waiting. Finish or cancel it first."}""", HttpStatusCode.Conflict)
            else respond("""{"data":{"transaction_id":"t1","transaction_number":"PRO-1","amount":49000,"discount_amount":0,"total_amount":49000,"status":"pending","payment_reference":"R","payment_url":"https://sandbox.duitku.com/x","created_at":"2026-11-25T01:00:00.000Z","expires_at":"2026-11-25T02:00:00.000Z","paid_at":null},"responseMessage":"ok"}""", HttpStatusCode.Created)
        })
        client.use {
            val repository = ApiProRepository(it, "https://example.com")
            assertEquals("t1", repository.checkout("token", "plan-1").transactionId)
            assertEquals("""{"plan_id":"plan-1"}""", sent)
            conflict = true
            val error = assertFailsWith<ProPaymentWaitingException> { repository.checkout("token", "plan-1") }
            assertEquals(PRO_PAYMENT_WAITING_MESSAGE, error.message)
        }
    }

    @Test fun `receipts persist per account`() {
        val store = ProReceiptStore(MemoryPreferences())
        store.save("u1", ProReceipt(checkout, "Pro Bulanan", 1, proUntilBefore = null, wasPro = false))
        assertEquals("PRO-1", store.load("u1")?.checkout?.transactionNumber)
        assertNull(store.load("u2"))
        store.updateStatus("u1", "cancelled")
        assertEquals("cancelled", store.load("u1")?.checkout?.status)
    }

    @Test fun `payment counts as applied only when the subscription changed`() {
        val renewal = ProReceipt(checkout, "Pro Bulanan", 1, proUntilBefore = "2026-12-01T00:00:00.000Z", wasPro = true, currentIdBefore = "p1")
        val unchanged = ProSubscription(isPro = true, proUntil = "2026-12-01T00:00:00.000Z", current = ProPeriod("p1", null, "2026-11-01T00:00:00.000Z", "2026-12-01T00:00:00.000Z"))
        assertFalse(proPaymentApplied(renewal, unchanged))
        assertTrue(proPaymentApplied(renewal, unchanged.copy(proUntil = "2027-01-01T00:00:00.000Z")))
        val first = renewal.copy(wasPro = false, proUntilBefore = null, currentIdBefore = null)
        assertTrue(proPaymentApplied(first, unchanged))
        assertFalse(proPaymentApplied(first, unchanged.copy(isPro = false)))
        assertIs<ProReceipt>(first)
    }
}
