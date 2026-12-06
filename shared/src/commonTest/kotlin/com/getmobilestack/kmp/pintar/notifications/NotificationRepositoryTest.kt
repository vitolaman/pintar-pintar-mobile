package com.getmobilestack.kmp.pintar.notifications

import com.getmobilestack.kmp.pintar.account.AccountApiException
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationRepositoryTest {
    @Test
    fun `lists notifications with clamped limit and parses meta and nullable fields`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer jwt-token", request.headers[HttpHeaders.Authorization])
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/notifications", request.url.encodedPath)
            assertEquals("2", request.url.parameters["page"])
            assertEquals("50", request.url.parameters["limit"])
            assertEquals("true", request.url.parameters["unread_only"])
            respond(
                """
                {
                  "data": [
                    {
                      "id": "n-1",
                      "type": "certificate_issued",
                      "title": "Sertifikat kamu sudah terbit",
                      "body": "Sertifikat kelas AutoCAD sudah tersedia.",
                      "deep_link_path": "/profile?tab=sertifikat",
                      "ref_type": "certificate",
                      "ref_id": "cert-1",
                      "is_read": false,
                      "created_at": "2026-12-06T07:00:00.000Z"
                    },
                    {
                      "id": "n-2",
                      "type": "order_paid",
                      "title": "Akses belajar baru tersedia",
                      "body": "Materi kelas baru kamu sudah bisa dibuka di Portal Saya.",
                      "deep_link_path": "/portal-saya",
                      "ref_type": null,
                      "ref_id": null,
                      "is_read": true,
                      "created_at": "2026-12-05T07:00:00.000Z"
                    }
                  ],
                  "meta": {
                    "page": 2,
                    "limit": 50,
                    "total": 2,
                    "total_page": 3,
                    "unread_count": 1
                  },
                  "responseMessage": "Notifications retrieved successfully"
                }
                """.trimIndent(),
            )
        })
        try {
            val repo = ApiNotificationRepository(client, "https://api.example.com")
            val page = repo.list("jwt-token", page = 2, limit = 100, unreadOnly = true)
            assertEquals(2, page.items.size)
            assertEquals("n-1", page.items[0].id)
            assertEquals("/profile?tab=sertifikat", page.items[0].deepLinkPath)
            assertFalse(page.items[0].isRead)
            assertNull(page.items[1].refType)
            assertNull(page.items[1].refId)
            assertTrue(page.items[1].isRead)
            assertEquals(NotificationMeta(page = 2, limit = 50, total = 2, totalPage = 3, unreadCount = 1), page.meta)
        } finally {
            client.close()
        }
    }

    @Test
    fun `reads unread count, marks single and all notifications read`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer jwt-token", request.headers[HttpHeaders.Authorization])
            when {
                request.method == HttpMethod.Get && request.url.encodedPath == "/api/v1/notifications/unread-count" ->
                    respond("""{"data":{"unread_count":7},"responseMessage":"ok"}""")
                request.method == HttpMethod.Patch && request.url.encodedPath == "/api/v1/notifications/notif-1/read" ->
                    respond("""{"data":{"id":"notif-1","is_read":true,"read_at":"2026-12-06T07:05:00.000Z"},"responseMessage":"ok"}""")
                request.method == HttpMethod.Post && request.url.encodedPath == "/api/v1/notifications/read-all" ->
                    respond("""{"data":{"updated":7},"responseMessage":"ok"}""")
                else -> error("Unexpected request: ${request.method} ${request.url.encodedPath}")
            }
        })
        try {
            val repo = ApiNotificationRepository(client, "https://api.example.com")
            assertEquals(7, repo.unreadCount("jwt-token"))
            assertTrue(repo.markRead("jwt-token", "notif-1"))
            assertEquals(7, repo.markAllRead("jwt-token"))
        } finally {
            client.close()
        }
    }

    @Test
    fun `registers and unregisters push tokens including colon tokens and 204 responses`() = runBlocking {
        val fcmToken = "dK9x2_abc:APA91bExampleTokenWithColon"
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer jwt-token", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/profile/push-tokens" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals(
                        """{"token":"$fcmToken","platform":"android","device_id":"dev-01","app_id":"id.pintarpintar.companion.dev"}""",
                        (request.body as TextContent).text,
                    )
                    respond("""{"data":{"id":"pt-1","platform":"android","updated_at":"2026-12-06T07:00:00.000Z"},"responseMessage":"ok"}""")
                }
                "/api/v1/profile/push-tokens/unregister" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals("""{"token":"$fcmToken"}""", (request.body as TextContent).text)
                    respond("", HttpStatusCode.NoContent)
                }
                else -> error("Unexpected path: ${request.url.encodedPath}")
            }
        })
        try {
            val repo = ApiNotificationRepository(client, "https://api.example.com")
            val registered = repo.registerPushToken(
                "jwt-token",
                PushTokenRegistration(
                    token = fcmToken,
                    platform = PushPlatform.Android,
                    deviceId = "dev-01",
                    appId = "id.pintarpintar.companion.dev",
                ),
            )
            assertEquals(RegisteredPushToken("pt-1", "android", "2026-12-06T07:00:00.000Z"), registered)
            repo.unregisterPushToken("jwt-token", fcmToken)
        } finally {
            client.close()
        }
    }

    @Test
    fun `propagates 404 when marking foreign or missing notification read`() = runBlocking {
        val client = HttpClient(MockEngine {
            respond("""{"responseMessage":"Notification not found"}""", HttpStatusCode.NotFound)
        })
        try {
            val repo = ApiNotificationRepository(client, "https://api.example.com")
            val ex = assertFailsWith<AccountApiException> { repo.markRead("jwt-token", "missing-id") }
            assertEquals(404, ex.statusCode)
        } finally {
            client.close()
        }
    }
}
