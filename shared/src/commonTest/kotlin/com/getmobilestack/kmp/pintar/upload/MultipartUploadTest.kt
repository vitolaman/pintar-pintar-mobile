package com.getmobilestack.kmp.pintar.upload

import com.getmobilestack.kmp.pintar.account.AccountApiException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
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
}
