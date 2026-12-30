package com.getmobilestack.kmp.pintar.upload

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.currentEpochMillis
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.timeout
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.coroutines.cancellation.CancellationException

/** A failed upload whose message is Indonesian and meant for the user as it is. */
class UploadException(message: String) : IllegalArgumentException(message)

/** Shown when a part still fails after every retry; the web words it the same way. */
const val CONNECTION_LOST_MESSAGE = "Koneksi terputus saat mengunggah. Periksa internet kamu, lalu coba lagi."

const val MISSING_ETAG_MESSAGE =
    "Unggahan tidak bisa diselesaikan karena penyimpanan file tidak mengirim tanda bagian (ETag). Hubungi tim Pintar Pintar."

// The backend answers 400 "The file must be 500 MB or smaller" at initiate (declared size) and at
// complete (stored size) when a file is over the uploader's cap; the web shows the same Indonesian text.
private val SIZE_LIMIT = Regex("""^The file must be (.+?) or smaller(?: on the .+ merchant level)?$""")

// Backends released before the size cap reject the unknown field (whitelist validation); they check no
// size at initiate, so the upload goes on without it, as on the web.
private const val UNKNOWN_FILE_SIZE_FIELD = "property fileSize should not exist"

/** "Ukuran file maksimal 500 MB. ..." for a backend size-cap message, or null for any other message. */
fun uploadSizeMessage(serverMessages: List<String>): String? =
    serverMessages.firstNotNullOfOrNull { SIZE_LIMIT.matchEntire(it.trim())?.groupValues?.get(1) }
        ?.let { "Ukuran file maksimal $it. Pilih file yang lebih kecil." }

/** The type the backend expects for a file name; the extension and the type must agree on the kind. */
fun uploadContentType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "pdf" -> "application/pdf"
    "doc" -> "application/msword"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "zip" -> "application/zip"
    "txt" -> "text/plain"
    "mp4" -> "video/mp4"
    else -> "application/octet-stream"
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable private data class Initiate(val fileName: String, val contentType: String, @EncodeDefault(EncodeDefault.Mode.NEVER) val fileSize: Long? = null)
@Serializable private data class Initiated(val uploadId: String, val key: String)
@Serializable private data class UrlsRequest(val uploadId: String, val key: String, val partsCount: Int)
@Serializable private data class PartUrl(val partNumber: Int, val url: String)
@Serializable private data class Part(@SerialName("PartNumber") val number: Int, @SerialName("ETag") val etag: String)
@Serializable private data class Complete(val uploadId: String, val key: String, val parts: List<Part>)
@Serializable private data class Completed(@SerialName("asset_id") val assetId: String)

/**
 * Uploads a file through the backend's signed multipart flow and returns the new asset id. Each call starts
 * from initiate: the backend aborts an upload whose completion fails, so nothing is resumed. File names and
 * contents are never logged.
 *
 * Part links are signed for one hour, so they are fetched again once they are [LINK_REFRESH_MILLIS] old and after a
 * failed part, and each part is tried up to 6 times ([RETRY_DELAYS_MILLIS]), as the web does since 2026-12-29
 * (`lib/multipart-upload.ts`). A missing ETag is a storage setting, not a network problem, and is never retried.
 */
class MultipartUploader(
    private val client: HttpClient,
    private val baseUrl: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val now: () -> Long = ::currentEpochMillis,
    private val sleep: suspend (Long) -> Unit = { delay(it) },
) {
    private var sendsFileSize = true

    suspend fun upload(token: String, name: String, bytes: ByteArray, failureMessage: String = "File belum dapat diunggah."): String {
        require(name.isNotBlank() && bytes.isNotEmpty())
        val type = uploadContentType(name)
        val started = initiate(token, name, type, bytes.size.toLong(), failureMessage)
        val count = (bytes.size + PART_BYTES - 1) / PART_BYTES
        var links = emptyMap<Int, String>()
        var linksFetchedAt: Long? = null
        suspend fun refreshLinks() {
            val urls = json.decodeFromString<List<PartUrl>>(post(token, "presigned-urls", json.encodeToString(UrlsRequest(started.uploadId, started.key, count)), failureMessage))
            require(urls.size == count && urls.map { it.partNumber }.toSet() == (1..count).toSet()) { "Invalid upload URLs" }
            links = urls.associate { it.partNumber to it.url }
            linksFetchedAt = now()
        }
        refreshLinks()
        suspend fun sendWithRetries(number: Int): Part {
            val chunk = bytes.copyOfRange((number - 1) * PART_BYTES, minOf(number * PART_BYTES, bytes.size))
            var attempt = 0
            while (true) {
                try {
                    val fetchedAt = linksFetchedAt
                    if (fetchedAt == null || now() - fetchedAt >= LINK_REFRESH_MILLIS) refreshLinks()
                    return Part(number, sendPart(links.getValue(number), chunk))
                } catch (error: Exception) {
                    // Retried: a failed part, or a dropped connection while fetching links. A server refusal of the
                    // links (401, size cap), a missing ETag and cancellation stop the upload.
                    if (error !is PartFailed && error !is IOException && error !is HttpRequestTimeoutException) throw error
                    if (attempt >= RETRY_DELAYS_MILLIS.size) throw UploadException(CONNECTION_LOST_MESSAGE)
                    sleep(RETRY_DELAYS_MILLIS[attempt])
                    attempt++
                    // A refused part usually means an expired link; if fetching new ones fails too, the next try asks again.
                    try {
                        refreshLinks()
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        linksFetchedAt = null
                    }
                }
            }
        }
        val parts = (1..count).map { sendWithRetries(it) }
        val asset = json.decodeFromString<Completed>(post(token, "complete", json.encodeToString(Complete(started.uploadId, started.key, parts)), failureMessage))
        check(asset.assetId.isNotBlank())
        return asset.assetId
    }

    /** Sends one part and returns its ETag; a timeout, a dropped connection or a refusal is a [PartFailed] to retry. */
    private suspend fun sendPart(url: String, chunk: ByteArray): String {
        require(runCatching { Url(url).protocol.name == "https" }.getOrDefault(false)) { "Invalid upload URL" }
        val response = try {
            withTimeoutOrNull(PART_TIMEOUT_MILLIS) { client.put(url) { timeout { socketTimeoutMillis = PART_IDLE_MILLIS }; setBody(chunk) } }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: IOException) {
            throw PartFailed()
        } catch (_: HttpRequestTimeoutException) {
            throw PartFailed()
        } ?: throw PartFailed()
        if (!response.status.isSuccess()) throw PartFailed()
        return response.headers[HttpHeaders.ETag]?.takeIf { it.isNotBlank() } ?: throw UploadException(MISSING_ETAG_MESSAGE)
    }

    private class PartFailed : Exception()

    private suspend fun initiate(token: String, name: String, type: String, size: Long, failureMessage: String): Initiated {
        val body = try {
            if (sendsFileSize) {
                try {
                    postRaw(token, "initiate", json.encodeToString(Initiate(name, type, size)))
                } catch (error: RejectedUpload) {
                    if (UNKNOWN_FILE_SIZE_FIELD !in error.messages) throw error
                    sendsFileSize = false
                    postRaw(token, "initiate", json.encodeToString(Initiate(name, type)))
                }
            } else {
                postRaw(token, "initiate", json.encodeToString(Initiate(name, type)))
            }
        } catch (error: RejectedUpload) {
            throw error.toUserError(failureMessage)
        }
        return json.decodeFromString(body)
    }

    private suspend fun post(token: String, path: String, body: String, failureMessage: String): String = try {
        postRaw(token, path, body)
    } catch (error: RejectedUpload) {
        throw error.toUserError(failureMessage)
    }

    private suspend fun postRaw(token: String, path: String, body: String): String {
        val response = client.post("${baseUrl.trimEnd('/')}/api/v1/upload/$path") {
            header(HttpHeaders.Authorization, "Bearer $token"); contentType(ContentType.Application.Json); setBody(body)
        }
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) throw RejectedUpload(response.status.value, serverMessages(text))
        return text
    }

    private fun serverMessages(body: String): List<String> = runCatching {
        val root = json.parseToJsonElement(body) as JsonObject
        listOfNotNull((root["responseMessage"] as? JsonPrimitive)?.contentOrNull) +
            ((root["errors"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList())
    }.getOrDefault(emptyList())

    private class RejectedUpload(val status: Int, val messages: List<String>) : Exception() {
        fun toUserError(fallback: String): Exception =
            uploadSizeMessage(messages)?.let(::UploadException) ?: AccountApiException(status, fallback)
    }

    companion object {
        /** Signed parts of 5 MiB, the smallest part size the storage accepts. */
        const val PART_BYTES = 5 * 1024 * 1024

        /** Links are signed for an hour; new ones well before that leave room for a part still being sent. */
        const val LINK_REFRESH_MILLIS = 45 * 60 * 1000L
        const val PART_TIMEOUT_MILLIS = 5 * 60 * 1000L

        /**
         * How long a part may go without network progress. Android's client gives up after 10 seconds by default, which
         * a slow connection passes while the last bytes of a part are still leaving the phone.
         */
        const val PART_IDLE_MILLIS = 60_000L

        /** Waits between the 6 tries of a part, about a minute in all, enough to ride out a short drop. */
        val RETRY_DELAYS_MILLIS = listOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L)
    }
}
