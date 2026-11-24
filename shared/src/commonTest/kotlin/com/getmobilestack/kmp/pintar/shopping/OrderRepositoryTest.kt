package com.getmobilestack.kmp.pintar.shopping

import com.getmobilestack.kmp.pintar.account.AccountApiException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class OrderRepositoryTest {
    @Test fun `lists orders with paging and status filter`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            assertEquals("/api/v1/orders", request.url.encodedPath)
            assertEquals("2", request.url.parameters["page"])
            assertEquals("paid", request.url.parameters["status"])
            respond("""{"data":[{"id":"o1","order_number":"ORD-1","created_at":"2026-11-03T05:00:00.000Z","status":"paid","total_amount":350000,"discount_amount":0,"items":[{"type":"bootcamp","item_id":"b","title":"Bootcamp","image_url":null,"merchant_name":null,"price":350000}]}],"meta":{"page":2,"limit":20,"total":21,"total_page":2},"responseMessage":"ok"}""")
        })
        client.use {
            val page = ApiOrderRepository(it, "https://example.com").list("token", 2, OrderStatus.PAID)
            assertEquals("ORD-1", page.data.single().orderNumber)
            assertNull(page.data.single().items.single().merchantName)
            assertEquals(2, page.meta.totalPages)
        }
    }

    @Test fun `reads order detail and maps errors`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            if (request.url.encodedPath.endsWith("/missing")) respond("""{"statusCode":404,"responseMessage":"Order not found"}""", HttpStatusCode.NotFound)
            else respond("""{"data":{"id":"o1","order_number":"ORD-1","status":"pending","created_at":"2026-11-03T05:00:00.000Z","expires_at":null,"paid_at":null,"payment_method":null,"payment_method_label":null,"items":[],"codes":[{"kind":"voucher","code":"HEMAT"}],"subtotal":100000,"discount_amount":20000,"platform_fee_amount":2000,"total_amount":82000,"payment_reference":null,"payment_url":null},"responseMessage":"ok"}""")
        })
        client.use {
            val repository = ApiOrderRepository(it, "https://example.com")
            val detail = repository.detail("token", "o1")
            assertEquals(2000.0, detail.platformFeeAmount)
            assertEquals("HEMAT", detail.codes.single().code)
            assertEquals(404, assertFailsWith<AccountApiException> { repository.detail("token", "missing") }.statusCode)
        }
    }

    @Test fun `maps known statuses`() {
        assertEquals(OrderStatus.EXPIRED, OrderStatus.of("expired"))
        assertNull(OrderStatus.of("unknown"))
    }
}
