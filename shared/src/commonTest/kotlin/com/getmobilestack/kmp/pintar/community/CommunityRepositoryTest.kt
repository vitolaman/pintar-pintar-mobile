package com.getmobilestack.kmp.pintar.community

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.blockErrorMessage
import com.getmobilestack.kmp.pintar.app.reportErrorMessage
import com.getmobilestack.kmp.pintar.app.userMessage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CommunityRepositoryTest {
    @Test fun `groups and feed are paginated and join reply like use correct contracts`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/community-groups" -> { assertEquals("true", request.url.parameters["joined"]); respond("""{"data":[{"id":"g","name":"Grup","description":"Topik","access":"public","membership":"member","member_count":1,"owner":{"id":"u","name":"Ana"}}],"meta":{"page":1,"total_page":1}}""") }
                "/api/v1/community-threads" -> {
                    if (request.method == HttpMethod.Get) { assertEquals("g", request.url.parameters["group_id"]); respond("""{"data":[{"id":"t","author":{"id":"u","name":"Ana"},"content":"Halo","created_at":"date"}],"meta":{"page":1,"total_page":1}}""") }
                    else { assertEquals("""{"group_id":"g","content":"Halo"}""", (request.body as TextContent).text); respond("{}") }
                }
                "/api/v1/community-groups/g/join" -> respond("{}")
                "/api/v1/community-threads/t/replies" -> { assertEquals("""{"content":"Jawab"}""", (request.body as TextContent).text); respond("{}") }
                "/api/v1/community-threads/t/like" -> { assertEquals(HttpMethod.Put, request.method); respond("{}") }
                else -> error("Unexpected request")
            }
        })
        try {
            val repository = ApiCommunityRepository(client, "https://example.com")
            assertEquals("Grup", repository.groups("token", 1, "", true).data.single().name)
            assertEquals("Halo", repository.threads("token", "g", 1).data.single().content)
            repository.join("token", "g"); repository.createThread("token", "g", " Halo "); repository.reply("token", "t", " Jawab "); repository.like("token", "t", true)
        } finally { client.close() }
    }

    @Test fun `report block list and unblock serialize and decode matching backend contract`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            when {
                request.url.encodedPath == "/api/v1/community-reports" && request.method == HttpMethod.Post -> {
                    assertEquals(
                        """{"target_type":"thread","target_id":"t-1","reason":"spam","details":"Promosi berulang"}""",
                        (request.body as TextContent).text,
                    )
                    respond(
                        """{"data":{"id":"r-1","target_type":"thread","target_id":"t-1","reason":"spam","status":"open","created_at":"2026-12-03T04:00:00.000Z"},"responseMessage":"Create community report success"}""",
                        status = HttpStatusCode.Created,
                    )
                }
                request.url.encodedPath == "/api/v1/community-blocks" && request.method == HttpMethod.Post -> {
                    assertEquals("""{"blocked_user_id":"u-2"}""", (request.body as TextContent).text)
                    respond(
                        """{"data":{"id":"b-1","blocked_user_id":"u-2","created_at":"2026-12-03T04:00:00.000Z"},"responseMessage":"Block user success"}""",
                        status = HttpStatusCode.Created,
                    )
                }
                request.url.encodedPath == "/api/v1/community-blocks" && request.method == HttpMethod.Get -> {
                    respond(
                        """{"data":[{"user_id":"u-2","name":"Budi","avatar_url":"https://cdn.pintarpintar.id/a.png","blocked_at":"2026-12-03T04:00:00.000Z"}],"responseMessage":"Get blocked users success"}""",
                    )
                }
                request.url.encodedPath == "/api/v1/community-blocks/u-2" && request.method == HttpMethod.Delete -> {
                    respond("", status = HttpStatusCode.NoContent)
                }
                request.url.encodedPath == "/api/v1/community-replies/rep-1" && request.method == HttpMethod.Delete -> {
                    respond("", status = HttpStatusCode.NoContent)
                }
                else -> error("Unexpected request ${request.method} ${request.url.encodedPath}")
            }
        })
        try {
            val repository = ApiCommunityRepository(client, "https://example.com")
            val report = repository.reportContent("token", ReportTargetType.THREAD, "t-1", ReportReason.SPAM, "  Promosi berulang  ")
            assertEquals("r-1", report.id)
            assertEquals("open", report.status)
            val block = repository.blockUser("token", "u-2")
            assertEquals("u-2", block.blockedUserId)
            val blocked = repository.blockedUsers("token")
            assertEquals(1, blocked.size)
            assertEquals("Budi", blocked.single().name)
            repository.unblockUser("token", "u-2")
            repository.deleteReply("token", "rep-1")
        } finally { client.close() }
    }

    @Test fun `forbidden business messages map to actionable Indonesian copy`() {
        assertEquals(
            "Gabung ke grup ini dulu untuk mengirim diskusi atau balasan.",
            userMessage(AccountApiException(403, "Join this group to post or reply")),
        )
        assertEquals(
            "Hanya merchant atau mentor kelas yang dapat membuat topik diskusi baru.",
            userMessage(AccountApiException(403, "Only the merchant or class mentors can start a thread")),
        )
        assertEquals(
            "Kamu tidak punya akses ke halaman ini.",
            userMessage(AccountApiException(403, "Unknown permission error")),
        )
    }

    @Test fun `report and block map 400 404 and 409 errors into Indonesian user copy`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/community-reports" -> when {
                    (request.body as TextContent).text.contains("dup") -> respond(
                        """{"responseMessage":"You have already reported this content"}""",
                        status = HttpStatusCode.Conflict,
                    )
                    (request.body as TextContent).text.contains("own") -> respond(
                        """{"responseMessage":"You cannot report your own content"}""",
                        status = HttpStatusCode.BadRequest,
                    )
                    else -> respond(
                        """{"responseMessage":"Target content not found"}""",
                        status = HttpStatusCode.NotFound,
                    )
                }
                "/api/v1/community-blocks" -> when {
                    (request.body as TextContent).text.contains("self") -> respond(
                        """{"responseMessage":"You cannot block yourself"}""",
                        status = HttpStatusCode.BadRequest,
                    )
                    else -> respond(
                        """{"responseMessage":"User not found"}""",
                        status = HttpStatusCode.NotFound,
                    )
                }
                else -> error("Unexpected path")
            }
        })
        try {
            val repository = ApiCommunityRepository(client, "https://example.com")
            val duplicate = assertFailsWith<AccountApiException> {
                repository.reportContent("token", ReportTargetType.DISCUSSION, "dup", ReportReason.SCAM)
            }
            assertEquals(409, duplicate.statusCode)
            assertEquals("Kamu sudah melaporkan konten ini sebelumnya.", reportErrorMessage(duplicate))

            val own = assertFailsWith<AccountApiException> {
                repository.reportContent("token", ReportTargetType.REPLY, "own", ReportReason.HARASSMENT)
            }
            assertEquals(400, own.statusCode)
            assertEquals("Kamu tidak bisa melaporkan konten milikmu sendiri.", reportErrorMessage(own))

            val missing = assertFailsWith<AccountApiException> {
                repository.reportContent("token", ReportTargetType.GROUP, "missing", ReportReason.OTHER)
            }
            assertEquals(404, missing.statusCode)
            assertEquals("Konten tidak ditemukan atau sudah dihapus.", reportErrorMessage(missing))

            val selfBlock = assertFailsWith<AccountApiException> {
                repository.blockUser("token", "self")
            }
            assertEquals(400, selfBlock.statusCode)
            assertEquals("Kamu tidak bisa memblokir akunmu sendiri.", blockErrorMessage(selfBlock))

            val missingUser = assertFailsWith<AccountApiException> {
                repository.blockUser("token", "missing")
            }
            assertEquals(404, missingUser.statusCode)
            assertEquals("Pengguna tidak ditemukan.", blockErrorMessage(missingUser))
        } finally { client.close() }
    }
}
