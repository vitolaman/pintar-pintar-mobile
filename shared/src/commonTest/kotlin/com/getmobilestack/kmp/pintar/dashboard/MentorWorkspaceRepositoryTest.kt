package com.getmobilestack.kmp.pintar.dashboard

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

class MentorWorkspaceRepositoryTest {
    @Test fun `lists mentor classes with role and counts`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/mentor/classes", request.url.encodedPath)
            assertEquals("Bearer token", request.headers[HttpHeaders.Authorization])
            assertEquals("revit", request.url.parameters["search"])
            respond("""{"data":[{"id":"c","title":"Bootcamp BIM Revit","type":"bootcamp","status":"published","role":"assistant","image":null,"cover_url":null,"merchant":{"id":"m","name":"Studio"},"students_count":2,"thread_count":1}]}""")
        })
        client.use {
            val item = ApiMentorWorkspaceRepository(it, "https://example.com").classes("token", " revit ").single()
            assertEquals("assistant", item.role)
            assertEquals(2, item.studentsCount)
            assertNull(item.coverUrl)
        }
    }

    @Test fun `omits blank search and reports errors`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertNull(request.url.parameters["search"])
            respond("""{"responseMessage":"Mentor not found"}""", HttpStatusCode.NotFound)
        })
        client.use {
            val error = assertFailsWith<AccountApiException> { ApiMentorWorkspaceRepository(it, "https://example.com").classes("token") }
            assertEquals(404, error.statusCode)
        }
    }
}
