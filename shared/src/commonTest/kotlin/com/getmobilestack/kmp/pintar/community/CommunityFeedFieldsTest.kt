package com.getmobilestack.kmp.pintar.community

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.encodedPath
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CommunityFeedFieldsTest {
    @Test fun `feed without group id lists threads with their group and author badge`() = runBlocking {
        HttpClient(MockEngine { request ->
            assertEquals("/api/v1/community-threads", request.url.encodedPath)
            assertFalse(request.url.parameters.contains("group_id"))
            respond("""{"data":[{"id":"t","group":{"id":"g","name":"Komunitas Sipil"},"author":{"id":"u","name":"Studio","avatar_url":null,"badge":"Merchant"},"content":"Halo","attachment":null,"item":null,"like_count":2,"liked":false,"reply_count":1,"created_at":"2026-11-20T01:00:00.000Z"}],"meta":{"page":1,"total_page":1}}""")
        }).use { client ->
            val thread = ApiCommunityRepository(client, "https://example.com").threads(null, null, 1).data.single()
            assertEquals("Komunitas Sipil", thread.group?.name)
            assertEquals("Merchant", thread.author.badge)
        }
    }
}
