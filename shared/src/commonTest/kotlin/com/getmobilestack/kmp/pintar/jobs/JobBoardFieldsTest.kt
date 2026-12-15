package com.getmobilestack.kmp.pintar.jobs

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JobBoardFieldsTest {
    @Test fun `job board exposes category, posted time and merchant id`() = runBlocking {
        HttpClient(MockEngine {
            respond("""{"data":{"jobs":[{"id":"1","title":"Asisten Mentor AutoCAD","category":"Teknik Sipil","location":"Surabaya","salary":"Rp 2-3 jt","requirements":"AutoCAD","skills":[],"merchant":{"id":"m1","name":"Studio","slug":null,"logo_url":null},"class":null,"contract_type":"Part-Time","work_type":"Remote","status":"active","applicants_count":3,"is_new":true,"created_at":"2026-10-07T03:00:00.000Z","closed_at":null,"is_saved":false}],"active_jobs":1,"recruiting_merchants":1},"meta":{"page":1,"total_page":1}}""")
        }).use { client ->
            val job = ApiJobsRepository(client, "https://example.com").search("", 1).data.jobs.single()
            assertEquals("Teknik Sipil", job.category)
            assertEquals("m1", job.merchant.id)
            assertEquals(3, job.applicantsCount)
            assertTrue(job.isNew)
            assertEquals("2026-10-07T03:00:00.000Z", job.createdAt)
        }
    }
}
