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
import kotlin.test.assertTrue

class ProRepositoryTest {
    @Test
    fun `loads read-only Pro subscription status and period history`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/merchant/pro-subscription", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            respond(
                """{"data":{"is_pro":true,"pro_until":"2027-01-01T00:00:00.000Z","in_grace":false,"grace_until":null,"current":{"id":"p1","plan_name":"Pro 3 Bulan","starts_at":"2026-10-01T00:00:00.000Z","ends_at":"2027-01-01T00:00:00.000Z","status":"active"},"upcoming":[],"history":[{"id":"p0","plan_name":"Pro 1 Bulan","starts_at":"2026-09-01T00:00:00.000Z","ends_at":"2026-10-01T00:00:00.000Z","status":"expired"}]}}""",
            )
        })
        try {
            val status = ApiProRepository(client, "https://example.com").subscription("token")
            assertTrue(status.isPro)
            assertEquals("Pro 3 Bulan", status.current?.planName)
            assertEquals(1, status.history.size)
        } finally { client.close() }
    }

    @Test
    fun `maps 404 on Pro subscription to Indonesian message`() = runBlocking {
        val client = HttpClient(MockEngine { respond("""{"responseMessage":"Not found"}""", HttpStatusCode.NotFound) })
        try {
            val error = assertFailsWith<AccountApiException> { ApiProRepository(client, "https://example.com").subscription("token") }
            assertEquals(404, error.statusCode)
            assertEquals("Toko tidak ditemukan.", error.message)
        } finally { client.close() }
    }
}
