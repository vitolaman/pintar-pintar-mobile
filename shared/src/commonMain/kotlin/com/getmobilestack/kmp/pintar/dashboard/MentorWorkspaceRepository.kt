package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

@Serializable data class MentorClassMerchant(val id: String, val name: String)

/** A class the mentor teaches (`GET mentor/classes`); `role` is `lead` or `assistant`. */
@Serializable data class MentorClass(
    val id: String,
    val title: String,
    val type: String,
    val status: String,
    val role: String,
    @SerialName("cover_url") val coverUrl: String? = null,
    val merchant: MentorClassMerchant,
    @SerialName("students_count") val studentsCount: Int? = null,
    @SerialName("thread_count") val threadCount: Int? = null,
)

@Serializable private data class MentorClassesResponse(val data: List<MentorClass>)

/** Mentor workspace reads that need more fields than [DashboardRepository] exposes. */
interface MentorWorkspaceRepository {
    suspend fun classes(token: String, search: String = ""): List<MentorClass>
}

class ApiMentorWorkspaceRepository(
    private val client: HttpClient,
    private val baseUrl: String = ApiConfig.BASE_URL,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : MentorWorkspaceRepository {
    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    override suspend fun classes(token: String, search: String): List<MentorClass> {
        val response = client.get(url("mentor/classes")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            search.trim().takeIf { it.isNotEmpty() }?.let { parameter("search", it.take(100)) }
        }
        return json.decodeFromString<MentorClassesResponse>(response.checked()).data
    }

    private suspend fun HttpResponse.checked(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            val message = runCatching { (json.parseToJsonElement(body).jsonObject["responseMessage"] as? JsonPrimitive)?.contentOrNull }.getOrNull()
            throw AccountApiException(status.value, message ?: "Kelas mentor belum dapat dimuat.")
        }
        return body
    }
}
