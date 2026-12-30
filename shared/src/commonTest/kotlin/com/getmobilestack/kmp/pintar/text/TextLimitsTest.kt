package com.getmobilestack.kmp.pintar.text

import com.getmobilestack.kmp.pintar.community.ApiCommunityRepository
import com.getmobilestack.kmp.pintar.learning.ApiClassWorkspaceRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Each request accepts exactly what its form lets people type, which is what the backend accepts. */
class TextLimitsTest {
    @Test fun `community posts and replies are sent up to the backend limit`() = runBlocking {
        var sent = 0
        HttpClient(MockEngine { sent++; respond("""{"data":{}}""", HttpStatusCode.Created) }).use {
            val repo = ApiCommunityRepository(it, "https://example.com")
            repo.createThread("t", "g", "a".repeat(20_000))
            repo.reply("t", "thread", "a".repeat(10_000))
            assertFailsWith<IllegalArgumentException> { repo.createThread("t", "g", "a".repeat(20_001)) }
            assertFailsWith<IllegalArgumentException> { repo.reply("t", "thread", "a".repeat(10_001)) }
        }
        assertEquals(2, sent)
    }

    @Test fun `session feedback stays at the 2000 the backend kept`() = runBlocking {
        HttpClient(MockEngine { respond("{}", HttpStatusCode.OK) }).use {
            assertFailsWith<IllegalArgumentException> { ApiClassWorkspaceRepository(it, "https://example.com").checkIn("t", "m", "a".repeat(2_001)) }
        }
        assertEquals(2_000, TextLimits.SHORT_FORM_TEXT)
    }
}
