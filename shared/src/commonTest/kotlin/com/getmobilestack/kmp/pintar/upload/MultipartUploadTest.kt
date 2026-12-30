package com.getmobilestack.kmp.pintar.upload

import com.getmobilestack.kmp.pintar.account.AccountApiException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import io.ktor.utils.io.InternalAPI
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MultipartUploadTest {
    private fun uploader(handler: (path: String, body: String) -> Pair<HttpStatusCode, String>, etag: String? = "etag"): Pair<HttpClient, MultipartUploader> {
        val client = HttpClient(MockEngine { request ->
            if (request.url.host == "storage.example.com") {
                respond("", HttpStatusCode.OK, if (etag == null) headersOf() else headersOf(HttpHeaders.ETag, etag))
            } else {
                val (status, body) = handler(request.url.encodedPath.removePrefix("/api/v1/upload/"), (request.body as? TextContent)?.text ?: "")
                respond(body, status)
            }
        })
        return client to MultipartUploader(client, "https://example.com")
    }

    private val urls = HttpStatusCode.OK to """[{"partNumber":1,"url":"https://storage.example.com/part"}]"""

    @Test fun `declares the file size when starting`() = runBlocking {
        val bodies = mutableListOf<String>()
        val (client, upload) = uploader({ path, body ->
            bodies += body
            when (path) {
                "initiate" -> HttpStatusCode.OK to """{"uploadId":"u","key":"k"}"""
                "presigned-urls" -> urls
                else -> HttpStatusCode.OK to """{"asset_id":"asset"}"""
            }
        })
        client.use { assertEquals("asset", upload.upload("t", "tugas.pdf", ByteArray(3))) }
        assertEquals("""{"fileName":"tugas.pdf","contentType":"application/pdf","fileSize":3}""", bodies.first())
    }

    @Test fun `size cap at initiate becomes the Indonesian message`() = runBlocking {
        val (client, upload) = uploader({ _, _ -> HttpStatusCode.BadRequest to """{"responseMessage":"The file must be 500 MB or smaller"}""" })
        client.use {
            val error = assertFailsWith<UploadException> { upload.upload("t", "big.zip", ByteArray(1)) }
            assertEquals("Ukuran file maksimal 500 MB. Pilih file yang lebih kecil.", error.message)
        }
    }

    @Test fun `size cap at complete uses the merchant level message`() = runBlocking {
        val (client, upload) = uploader({ path, _ ->
            when (path) {
                "initiate" -> HttpStatusCode.OK to """{"uploadId":"u","key":"k"}"""
                "presigned-urls" -> urls
                else -> HttpStatusCode.BadRequest to """{"responseMessage":"The file must be 1 GB or smaller on the Basic merchant level"}"""
            }
        })
        client.use {
            assertEquals("Ukuran file maksimal 1 GB. Pilih file yang lebih kecil.", assertFailsWith<UploadException> { upload.upload("t", "a.mp4", ByteArray(1)) }.message)
        }
    }

    @Test fun `older backend without the size field still uploads`() = runBlocking {
        val bodies = mutableListOf<String>()
        val (client, upload) = uploader({ path, body ->
            bodies += body
            when {
                path == "initiate" && "fileSize" in body -> HttpStatusCode.BadRequest to """{"responseMessage":"Validation failed","errors":["property fileSize should not exist"]}"""
                path == "initiate" -> HttpStatusCode.OK to """{"uploadId":"u","key":"k"}"""
                path == "presigned-urls" -> urls
                else -> HttpStatusCode.OK to """{"asset_id":"asset"}"""
            }
        })
        client.use {
            assertEquals("asset", upload.upload("t", "a.pdf", ByteArray(1)))
            upload.upload("t", "b.pdf", ByteArray(1))
        }
        assertEquals(1, bodies.count { "fileSize" in it })
    }

    @Test fun `missing part tag stops with a clear message`() = runBlocking {
        val (client, upload) = uploader({ path, _ ->
            if (path == "initiate") HttpStatusCode.OK to """{"uploadId":"u","key":"k"}""" else urls
        }, etag = null)
        client.use { assertEquals(MISSING_ETAG_MESSAGE, assertFailsWith<UploadException> { upload.upload("t", "a.pdf", ByteArray(1)) }.message) }
    }

    @Test fun `other rejections keep their status with the fallback text`() = runBlocking {
        val (client, upload) = uploader({ _, _ -> HttpStatusCode.Unauthorized to """{"responseMessage":"Unauthorized"}""" })
        client.use {
            val error = assertFailsWith<AccountApiException> { upload.upload("t", "a.pdf", ByteArray(1), failureMessage = "Gagal") }
            assertEquals(401, error.statusCode)
            assertEquals("Gagal", error.message)
        }
    }

    @Test fun `size message ignores other texts`() {
        assertNull(uploadSizeMessage(listOf("Bad Request")))
        assertEquals("application/octet-stream", uploadContentType("gambar.dwg"))
    }

    /* ---------------- Retries and fresh links (web, 2026-12-29) ---------------- */

    private class Storage(val answers: MutableList<HttpStatusCode>) {
        var presigns = 0
        val sleeps = mutableListOf<Long>()
        var clock = 0L
    }

    private fun retrying(storage: Storage, parts: Int = 1, onPart: () -> Unit = {}): Pair<HttpClient, MultipartUploader> {
        val client = HttpClient(MockEngine { request ->
            if (request.url.host == "storage.example.com") {
                onPart()
                val status = if (storage.answers.isEmpty()) HttpStatusCode.OK else storage.answers.removeAt(0)
                respond("", status, if (status == HttpStatusCode.OK) headersOf(HttpHeaders.ETag, "etag") else headersOf())
            } else {
                when (request.url.encodedPath.removePrefix("/api/v1/upload/")) {
                    "initiate" -> respond("""{"uploadId":"u","key":"k"}""", HttpStatusCode.OK)
                    "presigned-urls" -> {
                        storage.presigns++
                        respond((1..parts).joinToString(",", "[", "]") { """{"partNumber":$it,"url":"https://storage.example.com/p$it"}""" }, HttpStatusCode.OK)
                    }
                    else -> respond("""{"asset_id":"asset"}""", HttpStatusCode.OK)
                }
            }
        })
        return client to MultipartUploader(client, "https://example.com", now = { storage.clock }, sleep = { storage.sleeps += it })
    }

    @Test fun `a refused part is retried after a wait with fresh links`() = runBlocking {
        val storage = Storage(mutableListOf(HttpStatusCode.Forbidden))
        val (client, upload) = retrying(storage)
        client.use { assertEquals("asset", upload.upload("t", "tugas.pdf", ByteArray(3))) }
        assertEquals(listOf(2_000L), storage.sleeps)
        assertEquals(2, storage.presigns)
    }

    @Test fun `links are fetched again once they are 45 minutes old`() = runBlocking {
        val storage = Storage(mutableListOf())
        val (client, upload) = retrying(storage, parts = 2) { storage.clock += 46 * 60 * 1000L }
        client.use { assertEquals("asset", upload.upload("t", "video.mp4", ByteArray(MultipartUploader.PART_BYTES + 1))) }
        assertEquals(2, storage.presigns)
        assertEquals(emptyList(), storage.sleeps)
    }

    @Test fun `a part that keeps failing gives up after six tries`() = runBlocking {
        val storage = Storage(MutableList(6) { HttpStatusCode.InternalServerError })
        val (client, upload) = retrying(storage)
        client.use {
            val error = assertFailsWith<UploadException> { upload.upload("t", "tugas.pdf", ByteArray(3)) }
            assertEquals(CONNECTION_LOST_MESSAGE, error.message)
        }
        assertEquals(listOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L), storage.sleeps)
    }

    @Test fun `a missing ETag is not retried`() = runBlocking {
        val storage = Storage(mutableListOf())
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host == "storage.example.com" -> respond("", HttpStatusCode.OK, headersOf())
                request.url.encodedPath.endsWith("initiate") -> respond("""{"uploadId":"u","key":"k"}""", HttpStatusCode.OK)
                else -> {
                    storage.presigns++
                    respond("""[{"partNumber":1,"url":"https://storage.example.com/p1"}]""", HttpStatusCode.OK)
                }
            }
        })
        client.use {
            val upload = MultipartUploader(it, "https://example.com", now = { 0L }, sleep = { ms -> storage.sleeps += ms })
            assertEquals(MISSING_ETAG_MESSAGE, assertFailsWith<UploadException> { upload.upload("t", "tugas.pdf", ByteArray(3)) }.message)
        }
        assertEquals(1, storage.presigns)
        assertEquals(emptyList(), storage.sleeps)
    }

    @OptIn(InternalAPI::class)
    @Test fun `a part may wait a minute for a slow connection`() = runBlocking {
        val idleLimits = mutableListOf<Long?>()
        val client = HttpClient(MockEngine { request ->
            when {
                request.url.host == "storage.example.com" -> {
                    idleLimits += request.getCapabilityOrNull(HttpTimeoutCapability)?.socketTimeoutMillis
                    respond("", HttpStatusCode.OK, headersOf(HttpHeaders.ETag, "etag"))
                }
                request.url.encodedPath.endsWith("initiate") -> respond("""{"uploadId":"u","key":"k"}""")
                request.url.encodedPath.endsWith("presigned-urls") -> respond(urls.second)
                else -> respond("""{"asset_id":"asset"}""")
            }
        })
        client.use { MultipartUploader(it, "https://example.com").upload("t", "tugas.pdf", ByteArray(3)) }
        assertEquals(listOf<Long?>(60_000L), idleLimits)
    }
}
