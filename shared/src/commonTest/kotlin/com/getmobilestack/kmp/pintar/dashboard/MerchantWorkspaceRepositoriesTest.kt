package com.getmobilestack.kmp.pintar.dashboard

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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MerchantWorkspaceRepositoriesTest {
    @Test fun `wallet, history, payout accounts and store decode`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("Bearer t", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/merchant/wallet" -> respond("""{"data":{"merchant_id":"m","storage_level":"basic","earning_balance":1229000,"settled_balance":1000000,"clearing_balance":229000,"lifetime_earnings":1329000,"total_withdrawn":100000}}""")
                "/api/v1/merchant/balance-history" -> {
                    assertEquals("income", request.url.parameters["type"])
                    respond("""{"data":[{"id":"1","type":"income","amount":570000,"description":"Penjualan Bootcamp","occurred_at":"2026-10-20T03:00:00.000Z","status":"success"}],"meta":{"page":1,"total_page":1}}""")
                }
                "/api/v1/merchant/payout-accounts" -> respond("""{"data":[{"id":"p","bank_name":"BCA","account_holder_name":"Enrico","masked_account_number":"****1234","is_primary":true,"verification_status":"verified","created_at":"2026-10-01T00:00:00.000Z"}]}""")
                "/api/v1/merchant/profile" -> respond("""{"data":{"id":"m","store_name":"Studio Uji Enrico","store_description":null,"status":"active","storage_level":"basic","level":{"current":"basic","current_month_revenue":0,"silver_threshold":2500000,"gold_threshold":5000000,"max_upload_bytes":1073741824,"storage_quota_bytes":32212254720,"storage_used_bytes":0,"last_evaluated_month":null,"next_evaluation_at":"2026-12-01T00:30:00+07:00"},"is_pro":false}}""")
                else -> error("Unexpected ${request.url.encodedPath}")
            }
        })
        client.use {
            val repo = ApiMerchantWalletRepository(it, "https://example.com")
            val wallet = repo.wallet("t")
            assertEquals(1_000_000.0, wallet.settledBalance)
            assertEquals(229_000.0, wallet.clearingBalance)
            assertEquals("income", repo.history("t", 1, "income").data.single().type)
            assertTrue(repo.payoutAccounts("t").single().isPrimary)
            val store = repo.store("t")
            assertEquals("Studio Uji Enrico", store.storeName)
            assertEquals(2_500_000.0, store.level.silverThreshold)
        }
    }

    @Test fun `withdrawal sends whole rupiah and the chosen account`() = runBlocking {
        var body = ""
        val client = HttpClient(MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/v1/merchant/withdrawals", request.url.encodedPath)
            body = (request.body as TextContent).text
            respond("""{"data":{"id":"w","status":"pending","amount":500000,"fee_amount":5000,"transfer_amount":495000,"destination":"BCA ****1234","requested_at":"2026-11-24T10:00:00.000Z"}}""", HttpStatusCode.Created)
        })
        client.use {
            val result = ApiMerchantWalletRepository(it, "https://example.com").withdraw("t", 500_000, "p")
            assertEquals("""{"amount":500000,"payout_account_id":"p"}""", body)
            assertEquals(495_000.0, result.transferAmount)
            assertFailsWith<IllegalArgumentException> { ApiMerchantWalletRepository(it, "https://example.com").withdraw("t", 99_999, null) }
            Unit
        }
    }

    @Test fun `withdrawal without account omits the field`() = runBlocking {
        var body = ""
        val client = HttpClient(MockEngine { request ->
            body = (request.body as TextContent).text
            respond("""{"data":{"id":"w","status":"pending","amount":100000}}""", HttpStatusCode.Created)
        })
        client.use { ApiMerchantWalletRepository(it, "https://example.com").withdraw("t", 100_000, null) }
        assertEquals("""{"amount":100000}""", body)
    }

    @Test fun `backend error message reaches the caller`() = runBlocking {
        val client = HttpClient(MockEngine { respond("""{"statusCode":400,"responseMessage":"Insufficient settled balance","error":"Bad Request"}""", HttpStatusCode.BadRequest) })
        client.use {
            val error = assertFailsWith<AccountApiException> { ApiMerchantWalletRepository(it, "https://example.com").withdraw("t", 200_000, null) }
            assertEquals(400, error.statusCode)
            assertEquals("Insufficient settled balance", error.message)
        }
    }

    @Test fun `overview decodes period metrics and ignores buyer contact data`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("30", request.url.parameters["period_days"])
            respond("""{"data":{"period_days":30,"balance":1229000,"storage_level":"basic","level":{"current":"basic","current_month_revenue":0,"silver_threshold":2500000,"gold_threshold":5000000},"lifetime_earnings":1329000,"revenue":{"current":0,"previous":600000,"change_percent":-100},"transactions":{"current":0,"previous":1,"change_percent":-100},"students":{"current":1,"previous":11,"change_percent":-90.9},"catalog_total":6,"catalog_new_in_period":0,"rating_average":null,"review_count":0,"latest_review":null,"chart":[{"date":"2026-11-24","transactions":0,"revenue":0}],"activities":[{"type":"review","actor_name":"Ani","item_title":"Kelas","rating":4,"occurred_at":"2026-11-01T00:00:00.000Z"}],"unpaid_transactions":[{"order_id":"o","item_title":"x","price":1,"checkout_at":"2026-11-01T00:00:00.000Z","buyer_name":"B","buyer_email":"b@example.com","buyer_phone":null,"payment_link":null}]}}""")
        })
        client.use {
            val overview = ApiMerchantInsightsRepository(it, "https://example.com").overview("t", 30)
            assertEquals(-90.9, overview.students.changePercent)
            assertNull(overview.ratingAverage)
            assertEquals(4, overview.activities.single().rating)
            assertFailsWith<IllegalArgumentException> { ApiMerchantInsightsRepository(it, "https://example.com").overview("t", 14) }
            Unit
        }
    }

    @Test fun `sales send the status filter and decode fees`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            assertEquals("paid", request.url.parameters["status"])
            assertEquals("revit", request.url.parameters["search"])
            respond("""{"data":[{"id":"s","order_id":"o","ordered_at":"2026-10-20T03:00:00.000Z","buyer_name":"Ani","buyer_phone":"0812","type":"bootcamp","item_id":"i","item_title":"Bootcamp BIM Revit","amount":600000,"payment_method":"BC","payment_method_label":"BCA Virtual Account","coupon_code":null,"platform_fee":30000,"platform_fee_paid_by":"merchant","transaction_fee":null,"net_amount":570000,"status":"paid"}],"meta":{"page":1,"total_page":2}}""")
        })
        client.use {
            val page = ApiMerchantInsightsRepository(it, "https://example.com").sales("t", 1, " revit ", "paid")
            assertEquals(570_000.0, page.data.single().netAmount)
            assertEquals(2, page.meta.totalPages)
        }
    }

    @Test fun `class lists use class workspace endpoints`() = runBlocking {
        val client = HttpClient(MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/merchant/classes" -> respond("""{"data":[{"id":"c","merchant_id":"m","title":"Bootcamp BIM Revit","description":null,"status":"published","type":"bootcamp","original_price":750000,"discount_price":600000,"cover_url":null,"covers":[],"skill_category":"Teknik Sipil","level":"Pemula","learning_outcomes":[]}],"meta":{"page":1,"total_page":1}}""")
                "/api/v1/classes/c/meetings" -> respond("""{"data":[{"id":"mt","class_id":"c","title":"Sesi 1","content":null,"date":"2026-11-28","time":"19:00","live_url":null,"status":"upcoming","duration_minutes":90,"mentor":{"id":"u","name":"Tester Mentor"}}],"meta":{"page":1,"total_page":1}}""")
                "/api/v1/classes/c/students" -> respond("""{"data":[{"id":"e","user_id":"u","class_id":"c","join_date":"2026-10-07","progress":25,"user":{"id":"u","name":"Ani","email":"ani@example.com"}}],"meta":{"page":1,"total_page":1}}""")
                "/api/v1/classes/c/assignments" -> respond("""{"data":[{"id":"a","class_id":"c","title":"Unggah CV","description":null,"due":"2026-10-17T04:27:00.000Z","type":"file_upload","resource":null,"resources":[],"submission_count":2,"questions":[]}],"meta":{"page":1,"total_page":1}}""")
                else -> error("Unexpected ${request.url.encodedPath}")
            }
        })
        client.use {
            val repo = ApiMerchantCatalogRepository(it, "https://example.com")
            val cls = repo.classes("t", 1).data.single()
            assertEquals(600_000.0, cls.sellingPrice)
            assertEquals("Tester Mentor", repo.meetings("t", "c", 1).data.single().mentor?.name)
            assertEquals(25.0, repo.students("t", "c", 1).data.single().progress)
            assertEquals(2, repo.assignments("t", "c", 1).data.single().submissionCount)
        }
    }

    @Test fun `product lists ask for published items only when told to`() = runBlocking {
        val statuses = mutableListOf<Pair<String, String?>>()
        val client = HttpClient(MockEngine { request ->
            statuses += request.url.encodedPath to request.url.parameters["status"]
            respond("""{"data":[],"meta":{"page":1,"total_page":1}}""")
        })
        client.use {
            val repo = ApiMerchantCatalogRepository(it, "https://example.com")
            repo.classes("t", 1)
            repo.classes("t", 1, publishedOnly = true)
            repo.digitalProducts("t", 1)
            repo.digitalProducts("t", 2, publishedOnly = true)
        }
        assertEquals(
            listOf(
                "/api/v1/merchant/classes" to null,
                "/api/v1/merchant/classes" to "published",
                "/api/v1/merchant/digital-products" to null,
                "/api/v1/merchant/digital-products" to "published",
            ),
            statuses,
        )
    }

    @Test fun `platform fee payer is saved and read back`() = runBlocking {
        var patched = ""
        val client = HttpClient(MockEngine { request ->
            assertEquals("/api/v1/merchant/profile", request.url.encodedPath)
            if (request.method == HttpMethod.Patch) {
                patched = (request.body as TextContent).text
                respond("""{"data":{}}""")
            } else {
                respond("""{"data":{"id":"m","store_name":"Toko","platform_fee_paid_by":"buyer"}}""")
            }
        })
        client.use {
            val repo = ApiMerchantWalletRepository(it, "https://example.com")
            assertEquals("buyer", repo.setPlatformFeePayer("t", "buyer").platformFeePaidBy)
            assertEquals("""{"platform_fee_paid_by":"buyer"}""", patched)
            assertFailsWith<IllegalArgumentException> { repo.setPlatformFeePayer("t", "admin") }
        }
        Unit
    }
}
