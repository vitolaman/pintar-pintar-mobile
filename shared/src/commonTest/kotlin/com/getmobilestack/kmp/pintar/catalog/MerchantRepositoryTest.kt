package com.getmobilestack.kmp.pintar.catalog

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.encodedPath
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class MerchantRepositoryTest {
    @Test fun `loads merchant storefront`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/merchants/toko" -> respond("""{"data":{"id":"m1","store_name":"Toko","average_rating":4.5,"skills":["Desain"]}}""")
                else -> error("Unexpected path")
            }
        })
        try {
            val merchant = ApiMerchantRepository(client, "https://example.com").storefront("toko")
            assertEquals("Toko", merchant.name)
            assertEquals("m1", merchant.id)
            assertEquals(listOf("Desain"), merchant.skills)
        } finally { client.close() }
    }
}
