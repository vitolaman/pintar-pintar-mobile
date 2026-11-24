package com.getmobilestack.kmp.pintar

import com.getmobilestack.kmp.pintar.catalog.ApiBundleRepository
import com.getmobilestack.kmp.pintar.community.ApiCommunityRepository
import com.getmobilestack.kmp.pintar.dashboard.ApiDashboardRepository
import com.getmobilestack.kmp.pintar.jobs.ApiJobsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.encodedPath
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** Fields the backend may return as null must not fail decoding of the whole response. */
class NullableResponseFieldsTest {
    private fun client(body: String) = HttpClient(MockEngine { respond(body) })

    @Test fun `bundle without description decodes`() = runBlocking {
        client("""{"data":[{"id":"b","title":"Paket","description":null,"merchant":{"id":"m","name":"Toko"},"items":[],"price":80,"original_price":100,"cover_url":null,"discount_percent":20}],"meta":{"page":1,"total_page":1}}""").use {
            assertNull(ApiBundleRepository(it, "https://example.com").list(1).data.single().description)
        }
    }

    @Test fun `job without location or salary decodes`() = runBlocking {
        client("""{"data":{"jobs":[{"id":"1","title":"Guru","location":null,"salary":null,"requirements":"-","merchant":{"name":"Toko"},"contract_type":"full_time","work_type":"remote"}],"active_jobs":1},"meta":{"page":1,"total_page":1}}""").use {
            val job = ApiJobsRepository(it, "https://example.com").search("", 1).data.jobs.single()
            assertNull(job.location)
            assertNull(job.salary)
        }
    }

    @Test fun `community group without description decodes`() = runBlocking {
        client("""{"data":{"id":"g","name":"Grup","description":null,"access":"public","membership":"none","member_count":1,"image_url":null,"owner":{"id":"u","name":"Ani"}}}""").use {
            assertNull(ApiCommunityRepository(it, "https://example.com").group(null, "g").description)
        }
    }

    @Test fun `unfinished mentor profile decodes`() = runBlocking {
        val http = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/mentor/profile", request.url.encodedPath)
            respond("""{"data":{"id":"m","name":"Ani","phone":null,"headline":null,"bio":null,"expertise_list":[],"experience_years":null,"education":null,"portfolio_url":null,"linkedin_url":null,"registration_complete":false}}""")
        })
        http.use {
            val profile = ApiDashboardRepository(it, "https://example.com").mentorProfile("token")
            assertNull(profile.phone)
            assertNull(profile.experienceYears)
            assertFalse(profile.registrationComplete)
        }
    }
}
