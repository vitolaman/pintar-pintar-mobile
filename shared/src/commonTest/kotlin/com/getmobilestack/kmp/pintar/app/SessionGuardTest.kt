package com.getmobilestack.kmp.pintar.app

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionGuardTest {
    @Test fun `reports 401 only for token requests outside sign-in and sign-up`() = runBlocking {
        val rejected = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            if (request.url.encodedPath.endsWith("/ok")) respond("{}") else respond("{}", HttpStatusCode.Unauthorized)
        }).reportRejectedTokens { rejected += it }
        try {
            client.get("https://example.com/api/v1/profile") { header(HttpHeaders.Authorization, "Bearer expired") }
            client.get("https://example.com/api/v1/ok") { header(HttpHeaders.Authorization, "Bearer fine") }
            client.get("https://example.com/api/v1/catalog/items")
            client.post("https://example.com/api/v1/auth/sign-in") { header(HttpHeaders.Authorization, "Bearer old") }
            client.post("https://example.com/api/v1/auth/sign-up/") { header(HttpHeaders.Authorization, "Bearer old") }
            assertEquals(listOf("expired"), rejected)
        } finally {
            client.close()
        }
    }
}
