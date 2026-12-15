package com.getmobilestack.kmp.pintar.jobs

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.account.isValidEmail
import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import com.getmobilestack.kmp.pintar.upload.MultipartUploader
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

const val MAX_CV_BYTES = 10 * 1024 * 1024
fun cvFileError(name: String, size: Long): String? = when {
    name.substringAfterLast('.', "").lowercase() !in setOf("pdf", "doc", "docx") -> "CV harus PDF, DOC, atau DOCX."
    size <= 0 || size > MAX_CV_BYTES -> "Ukuran CV harus lebih dari 0 dan maksimal 10 MB."
    else -> null
}

@Serializable data class ApplicationJob(val id: String, val title: String)
@Serializable data class JobApplication(val id: String, val status: String, val job: ApplicationJob, val merchant: JobMerchant, @SerialName("created_at") val createdAt: String, @SerialName("interview_at") val interviewAt: String? = null, @SerialName("interview_url") val interviewUrl: String? = null, @SerialName("decided_at") val decidedAt: String? = null)
@Serializable data class ApplicationPage(val data: ApplicationContentWrapper, val meta: CatalogMeta)
@Serializable data class ApplicationContentWrapper(val applications: List<JobApplication>)
@Serializable private data class ApplicationResponse(val data: JobApplication)
@Serializable data class ApplyJob(val name: String, val email: String, val phone: String, @SerialName("linkedin_url") val linkedinUrl: String? = null, @SerialName("cv_asset_id") val cvAssetId: String, val note: String? = null)

interface JobApplicationRepository {
    suspend fun applications(token: String, page: Int): ApplicationPage
    suspend fun uploadCv(token: String, name: String, bytes: ByteArray): String
    suspend fun uploadMentorCertificate(token: String, name: String, bytes: ByteArray): String
    suspend fun apply(token: String, jobId: String, application: ApplyJob): JobApplication
}

class ApiJobApplicationRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL, private val json: Json = Json { ignoreUnknownKeys = true }) : JobApplicationRepository {
    private val uploader = MultipartUploader(client, baseUrl, json)
    private fun api(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"
    override suspend fun applications(token: String, page: Int): ApplicationPage {
        require(page > 0)
        return json.decodeFromString(client.get(api("job-applications")) { header(HttpHeaders.Authorization, "Bearer $token"); parameter("page", page); parameter("limit", 20) }.checked())
    }
    override suspend fun apply(token: String, jobId: String, application: ApplyJob): JobApplication {
        require(jobId.isNotBlank() && application.name.isNotBlank() && application.name.length <= 150 && isValidEmail(application.email) && application.phone.isNotBlank() && application.phone.length <= 32 && (application.linkedinUrl?.length ?: 0) <= 500 && application.cvAssetId.isNotBlank() && (application.note?.length ?: 0) <= 2000)
        return json.decodeFromString<ApplicationResponse>(client.post(api("job-postings/${jobId.encodeURLPathPart()}/apply")) {
            header(HttpHeaders.Authorization, "Bearer $token"); contentType(ContentType.Application.Json); setBody(json.encodeToString(application))
        }.checked()).data
    }
    override suspend fun uploadCv(token: String, name: String, bytes: ByteArray): String {
        require(cvFileError(name, bytes.size.toLong()) == null)
        return uploadDocument(token, name, bytes)
    }
    override suspend fun uploadMentorCertificate(token: String, name: String, bytes: ByteArray): String {
        require(mentorCertificateFileError(name, bytes.size.toLong()) == null)
        return uploadDocument(token, name, bytes)
    }
    private suspend fun uploadDocument(token: String, name: String, bytes: ByteArray): String =
        uploader.upload(token, name, bytes, failureMessage = "File belum dapat diunggah.")
    private suspend fun HttpResponse.checked(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            val message = runCatching { (json.parseToJsonElement(body).jsonObject["responseMessage"] as? JsonPrimitive)?.contentOrNull }.getOrNull()
            throw AccountApiException(status.value, message ?: "Lamaran belum dapat diproses.")
        }
        return body
    }
}

fun mentorCertificateFileError(name: String, size: Long): String? = when {
    name.substringAfterLast('.', "").lowercase() !in setOf("pdf", "png", "jpg", "jpeg") -> "Sertifikat harus PDF, PNG, JPG, atau JPEG."
    size <= 0 || size > MAX_CV_BYTES -> "Ukuran sertifikat harus lebih dari 0 dan maksimal 10 MB."
    else -> null
}
